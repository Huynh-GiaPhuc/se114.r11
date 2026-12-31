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

class SpeechPerformanceTest {
    private fun benchmark(mode: String) = runBlocking {
        val test = InstrumentationRegistry.getInstrumentation()
        val ctx = test.targetContext
        val file = File.createTempFile("speech-test",".wav",ctx.cacheDir)
        try {
            val original = test.context.assets.open("lecture.wav").use { it.readBytes() }
            val offset = original.toString(Charsets.ISO_8859_1).indexOf("data") + 8
            require(offset >= 12)
            val withPause = original.copyOf(original.size + 32000*12)
            val header = ByteBuffer.wrap(withPause).order(ByteOrder.LITTLE_ENDIAN)
            header.putInt(4,withPause.size-8)
            header.putInt(offset-4,withPause.size-offset)
            for ((kind,data) in listOf("speech" to original,"pause" to withPause)) {
                file.writeBytes(data)
                var samplePss = 0L
                val started = SystemClock.elapsedRealtime()
                val uri = Uri.fromFile(file)
                val progress: (Int)->Unit = { second -> if(second==3) samplePss = Debug.getPss() }
                val result = if (mode=="baseline") LectureAudio.recognize(ctx,uri,progress)
                    else LectureAudio.recognizeWith(ctx,uri,SpeechMode.valueOf(mode),true,{},progress)
                val ms = SystemClock.elapsedRealtime()-started
                Log.i("SafeNoteBench","$mode $kind ms=$ms sampleKB=$samplePss text=$result")
                check(result.isNotBlank())
            }
        } finally { file.delete() }
        Unit
    }
    @Test fun baseline() = benchmark("baseline")
    @Test fun vosk() = benchmark("VOSK")
    @Test fun whisper() = benchmark("WHISPER")
    @Test fun archive() {
        val store = LectureArchive.create(InstrumentationRegistry.getInstrumentation().targetContext)
        try {
            store.append("lecture-recovery-test")
            store.append("second")
            check(store.text()=="lecture-recovery-test\nsecond")
            check(!store.parts("txt").first().readText().contains("lecture-recovery-test"))
        } finally { store.delete() }
    }
}
