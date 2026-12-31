package com.smartnote.app.ui

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.security.crypto.EncryptedFile
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.*
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

/** Opt-in local recovery. Filenames contain no title or transcript. */
internal class LectureArchive(private val context: Context, val directory: File) {
    companion object {
        private fun root(c: Context) = File(c.noBackupFilesDir,"lecture-recovery")
        fun create(c: Context): LectureArchive {
            val dir = File(root(c), UUID.randomUUID().toString())
            check(dir.mkdirs())
            return LectureArchive(c.applicationContext,dir)
        }
        fun list(c: Context) = root(c).listFiles().orEmpty().filter { it.isDirectory }
            .map { LectureArchive(c.applicationContext,it) }.filter { it.parts("pcm").isNotEmpty() || it.parts("txt").isNotEmpty() }
            .sortedByDescending { it.directory.lastModified() }
    }

    private val key by lazy { MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build() }
    private fun encrypted(file: File) = EncryptedFile.Builder(context,file,key,
        EncryptedFile.FileEncryptionScheme.AES256_GCM_HKDF_4KB).build()
    fun parts(ext: String) = directory.listFiles().orEmpty().filter { it.extension == ext }.sortedBy { it.name }
    private val stage = File(directory,"stage")
    private var sequence = 0
    private fun write(ext: String,bytes: ByteArray) {
        // EncryptedFile binds ciphertext to the filename, so retain it across the atomic move.
        stage.mkdirs()
        val temp = File(stage,(sequence++).toString().padStart(8,'0')+"."+ext)
        encrypted(temp).openFileOutput().use { it.write(bytes) }
        check(temp.renameTo(File(directory,temp.name)))
    }
    fun append(text: String) = write("txt",text.toByteArray())
    fun text() = parts("txt").joinToString("\n") { encrypted(it).openFileInput().bufferedReader().use { it.readText() } }
    fun delete() {
        check(directory.parentFile == root(context) && directory.name == UUID.fromString(directory.name).toString())
        check(directory.deleteRecursively())
    }

    @SuppressLint("MissingPermission")
    suspend fun capture(stop: AtomicBoolean) = withContext(Dispatchers.IO) {
        val channel = AudioFormat.CHANNEL_IN_MONO
        val format = AudioFormat.ENCODING_PCM_16BIT
        val recorder = AudioRecord(MediaRecorder.AudioSource.MIC,16000,channel,format,
            maxOf(64000,AudioRecord.getMinBufferSize(16000,channel,format)*2))
        try {
            recorder.startRecording()
            check(recorder.recordingState == AudioRecord.RECORDSTATE_RECORDING)
            val chunk = ByteArray(16000*2*15)
            var size = 0
            while (isActive && !stop.get()) {
                val n = recorder.read(chunk,size,minOf(3200,chunk.size-size))
                check(n > 0)
                size += n
                if (size == chunk.size) { write("pcm",chunk); size = 0 }
            }
            if (size > 0) write("pcm",chunk.copyOf(size))
        } finally { recorder.release() }
    }

    suspend fun playInto(session: SpeechSession, progress: (Int)->Unit): String {
        val samples = ShortArray(4000)
        var count = 0
        for (part in parts("pcm")) {
            val bytes = encrypted(part).openFileInput().use { it.readBytes() }
            val data = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
            while (data.hasRemaining()) {
                currentCoroutineContext().ensureActive()
                val used = minOf(samples.size,data.remaining())
                data.get(samples,0,used)
                session.feed(samples,used)
                if (++count%4 == 0) progress(count/4)
            }
        }
        return session.finish()
    }
}
