package com.smartnote.app.ui

import android.net.Uri
import android.os.Debug
import android.os.SystemClock
import android.util.Log
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

class LongLectureTest {
    @Test fun transcription() = runBlocking {
        val args = InstrumentationRegistry.getArguments()
        val mode = SpeechMode.valueOf(args.getString("mode") ?: "VOSK")
        val seconds = (args.getString("minutes") ?: "5").toInt().also { require(it in 1..60) } * 60
        val test = InstrumentationRegistry.getInstrumentation()
        val ctx = test.targetContext
        fun clip(i: Int) = test.context.assets.open("long$i.wav").use { it.readBytes() }
        val body = clip(0)
        val end = clip(1)
        val wav = File.createTempFile("long-test-", ".wav", ctx.cacheDir)
        try {
            val bytes = seconds * 32000
            val header = ByteBuffer.wrap(body).order(ByteOrder.LITTLE_ENDIAN)
            header.putInt(4,bytes + 38)
            header.putInt(42,bytes)
            wav.outputStream().buffered().use { out ->
                out.write(body,0,46)
                var left = bytes - (end.size - 46) - 32000
                while (left > 0) {
                    val n = minOf(left,body.size - 46)
                    out.write(body,46,n)
                    left -= n
                }
                out.write(ByteArray(32000))
                out.write(end,46,end.size - 46)
            }
            val start = SystemClock.elapsedRealtime()
            var peak = Debug.getPss()
            var last = 0
            var parts = 0
            fun report(msg: String) = Log.i("LongLecture","$mode $seconds elapsed=${SystemClock.elapsedRealtime()-start} $msg")
            report("start")
            val text = LectureAudio.recognizeWith(ctx,Uri.fromFile(wav),mode,true,{ parts++ }) {
                last = it
                if (it%15 == 0) peak = maxOf(peak,Debug.getPss())
                if (it%60 == 0) report("audio=$it parts=$parts maxPssKB=$peak")
            }
            val summary = LocalAssistant.lecture("Mạch điện và điện áp",text)
            val tail = text.takeLast(220).replace('\n',' ')
            report("done chars=${text.length} summary=${summary.length} tail=$tail")
            check(last == seconds && parts > 0 && summary.isNotBlank())
            check(listOf("hẹn gặp","xin chào","thứ hai","về nhà").any { tail.contains(it,true) })
        } finally { wav.delete() }
        Unit
    }
}
