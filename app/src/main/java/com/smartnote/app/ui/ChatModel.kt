package com.smartnote.app.ui

import android.content.Context
import com.smartnote.localchat.LocalEngine
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.net.URL
import java.security.MessageDigest
import javax.net.ssl.HttpsURLConnection

internal object ChatModel {
    private const val url = "https://huggingface.co/litert-community/Qwen3-0.6B/resolve/8d42ab5f1db14cad987fac57aeb17d070f9e180d/Qwen3-0.6B.litertlm"
    private const val size = 613722264L
    private const val digest = "c5f39b4191926786c3e6668b62af4d6eb15248dfc7a5348252a9b406f33f2108"
    private val lock = Mutex()
    private fun model(c: Context) = File(c.noBackupFilesDir, "qwen3-0.6b-8d42ab5.litertlm")
    fun ready(c: Context) = model(c).length() == size
    private fun cache(c: Context) = File(c.cacheDir,"qwen-offline-v1")
    suspend fun remove(c: Context) = withContext(Dispatchers.IO) {
        lock.withLock {
            LocalEngine.release()
            check(cache(c).deleteRecursively())
            check(model(c).delete())
        }
    }
    suspend fun download(c: Context, progress: (Int) -> Unit) = withContext(Dispatchers.IO) {
        lock.withLock {
            if (ready(c)) return@withLock
            val target = model(c)
            val tmp = File(c.noBackupFilesDir, "qwen-download.part")
            tmp.delete()
            require(c.noBackupFilesDir.usableSpace >= 1_500_000_000L)
            val hash = MessageDigest.getInstance("SHA-256")
            val conn = URL(url).openConnection() as HttpsURLConnection
            conn.connectTimeout = 20000
            conn.readTimeout = 30000
            try {
                check(conn.responseCode == 200)
                var total = 0L
                var percent = -1
                conn.inputStream.buffered().use { input ->
                    tmp.outputStream().buffered().use { out ->
                        val buf = ByteArray(65536)
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val count = input.read(buf)
                            if (count < 0) break
                            total += count
                            check(total <= size)
                            hash.update(buf,0,count)
                            out.write(buf,0,count)
                            val next = (total*100/size).toInt()
                            if (next != percent) { progress(next); percent = next }
                        }
                    }
                }
                check(total == size && hash.digest().joinToString("") { "%02x".format(it) } == digest)
                check(tmp.renameTo(target))
            } finally { conn.disconnect(); tmp.delete() }
        }
    }

    suspend fun answer(c: Context, prompt: String, progress: (String) -> Unit): String = withContext(Dispatchers.IO) {
        lock.withLock {
            check(ready(c))
            val folder = cache(c)
            check(folder.isDirectory || folder.mkdirs())
            val job = currentCoroutineContext().job
            val reply = LocalEngine.answer(model(c).path,folder.path,prompt,{ progress(it) },{ !job.isActive })
            reply.substringAfterLast("</think>").trim().also { check(it.isNotBlank() && !it.startsWith("<think>")) }
        }
    }
}
