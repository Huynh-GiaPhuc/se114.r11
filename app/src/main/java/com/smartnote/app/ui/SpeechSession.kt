package com.smartnote.app.ui

import android.content.Context
import com.k2fsa.sherpa.onnx.*
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import java.io.Closeable

internal enum class SpeechMode { VOSK, WHISPER }

internal class SpeechSession(
    private val ctx: Context, private val mode: SpeechMode, filter: Boolean,
    private val onPart: (String)->Unit
) : Closeable {
    private val text = StringBuilder()
    private var model: Model? = null
    private var vosk: Recognizer? = null
    private var whisper: OfflineRecognizer? = null
    private val buffer = ShortArray(if (mode == SpeechMode.VOSK) 4000 else 25*16000)
    private var used = 0
    private var chunks = 0
    private var lastSpeech = 0L
    val gate = SpeechGate(filter,::accept)

    fun feed(samples: ShortArray,count: Int) {
        val before = gate.sent
        gate.feed(samples,count)
        if (gate.sent != before) lastSpeech = gate.total
        if (used > 0 && gate.total-lastSpeech >= 16000 && mode == SpeechMode.WHISPER) flush()
    }

    private fun accept(samples: ShortArray,count: Int) {
        var offset = 0
        while (offset < count) {
            val take = minOf(buffer.size-used,count-offset)
            samples.copyInto(buffer,used,offset,offset+take)
            used += take
            offset += take
            if (used == buffer.size) flush()
        }
    }

    private fun append(line: String) {
        if (line.isBlank()) return
        text.appendLine(line.trim())
        onPart(line.trim())
    }

    private fun flush() {
        if (used == 0) return
        if (mode == SpeechMode.WHISPER) {
            val engine = whisper ?: OfflineRecognizer(ctx.assets, OfflineRecognizerConfig(
                featConfig = FeatureConfig(sampleRate=16000, featureDim=80, dither=0f),
                modelConfig = OfflineModelConfig(
                    whisper = OfflineWhisperModelConfig(encoder="whisper/tiny-encoder.int8.onnx",
                        decoder="whisper/tiny-decoder.int8.onnx",language="vi",task="transcribe"),
                    tokens="whisper/tiny-tokens.txt",modelType="whisper",
                    numThreads=minOf(3,Runtime.getRuntime().availableProcessors())
                )
            )).also { whisper = it }
            val stream = engine.createStream()
            try {
                stream.acceptWaveform(FloatArray(used) { buffer[it]/32768f },16000)
                engine.decode(stream)
                append(engine.getResult(stream).text)
            } finally { stream.release() }
        } else {
            val engine = vosk ?: run {
                val m = Model(LectureAudio.unpack(ctx).path)
                model = m
                Recognizer(m,16000f).also { vosk = it }
            }
            if (engine.acceptWaveForm(buffer,used)) append(JSONObject(engine.result).optString("text"))
            if (++chunks % 120 == 0) {
                append(JSONObject(engine.finalResult).optString("text"))
                engine.reset()
            }
        }
        used = 0
    }

    fun finish(): String {
        gate.finish()
        flush()
        vosk?.let { append(JSONObject(it.finalResult).optString("text")) }
        return text.toString().trim()
    }

    override fun close() {
        vosk?.close()
        model?.close()
        whisper?.release()
    }
}
