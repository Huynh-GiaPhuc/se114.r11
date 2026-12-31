package com.smartnote.app.ui

import android.content.Context
import android.media.*
import android.net.Uri
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.nio.ByteOrder
import java.util.zip.ZipInputStream

internal object LectureAudio {
    private const val MODEL = "vosk-model-small-vn-0.4"
    private val lock = Mutex()
    suspend fun recognizeSaved(ctx: Context, source: LectureArchive, mode: SpeechMode, filter: Boolean,
        onPart: (String)->Unit, progress: (Int)->Unit): String = withContext(Dispatchers.IO) {
        lock.withLock { SpeechSession(ctx,mode,filter,onPart).use { source.playInto(it,progress) } }
    }

    internal fun unpack(ctx: Context): File {
        val dest = File(ctx.noBackupFilesDir,MODEL)
        if (dest.isDirectory) return dest
        val temp = File.createTempFile("speech",".tmp",ctx.noBackupFilesDir)
        check(temp.delete() && temp.mkdir())
        try {
            ZipInputStream(ctx.assets.open("$MODEL.zip").buffered()).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    if (entry.isDirectory) continue
                    val out = File(temp,entry.name.removePrefix("$MODEL/"))
                    require(out.canonicalPath.startsWith(temp.canonicalPath+File.separator))
                    out.parentFile?.mkdirs()
                    out.outputStream().use { zip.copyTo(it) }
                }
            }
            check(File(temp,"am/final.mdl").isFile && temp.renameTo(dest))
        } finally { temp.deleteRecursively() }
        return dest
    }

    suspend fun recognize(ctx: Context, uri: Uri, progress: (Int)->Unit): String =
        recognizeWith(ctx,uri,SpeechMode.VOSK,false,{},progress)

    suspend fun recognizeWith(ctx: Context, uri: Uri, mode: SpeechMode, filter: Boolean,
        onPart: (String)->Unit, progress: (Int)->Unit): String =
        withContext(Dispatchers.IO) {
            lock.withLock {
                val extractor = MediaExtractor()
                try {
                    extractor.setDataSource(ctx,uri,null)
                    val track = (0 until extractor.trackCount).first { extractor.getTrackFormat(it)
                        .getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true }
                    extractor.selectTrack(track)
                    val format = extractor.getTrackFormat(track)
                    val mime = requireNotNull(format.getString(MediaFormat.KEY_MIME))
                    val decoder = MediaCodec.createDecoderByType(mime)
                    try {
                        decoder.configure(format,null,null,0)
                        decoder.start()
                        SpeechSession(ctx,mode,filter,onPart).use { engine ->
                            decode(extractor,format,decoder,engine,progress)
                        }
                    } finally { decoder.release() }
                } finally { extractor.release() }
            }
        }

    private suspend fun decode(extractor: MediaExtractor, format: MediaFormat, decoder: MediaCodec,
        engine: SpeechSession, progress: (Int)->Unit): String {
        val info = MediaCodec.BufferInfo()
        var inputDone = false
        var rate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
        var channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
        val samples = ShortArray(4000)
        var used = 0
        var seconds = 0
        var phase = 0
        var sum = 0L
        var frames = 0
        var chunks = 0
        while (true) {
            currentCoroutineContext().ensureActive()
            if (!inputDone) {
                val index = decoder.dequeueInputBuffer(5000)
                if (index >= 0) {
                    val size = extractor.readSampleData(checkNotNull(decoder.getInputBuffer(index)),0)
                    inputDone = size < 0
                    if (inputDone) decoder.queueInputBuffer(index,0,0,0,MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                    else {
                        decoder.queueInputBuffer(index,0,size,extractor.sampleTime,0)
                        extractor.advance()
                    }
                }
            }
            val out = decoder.dequeueOutputBuffer(info,if (inputDone) 5000 else 0)
            if (out == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                val actual = decoder.outputFormat
                rate = actual.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                channels = actual.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                require(rate in 8000..192000 && channels in 1..16)
                require(!actual.containsKey(MediaFormat.KEY_PCM_ENCODING) ||
                    actual.getInteger(MediaFormat.KEY_PCM_ENCODING) == AudioFormat.ENCODING_PCM_16BIT)
            }
            if (out < 0) continue
            try {
                if (info.size > 0) {
                    val data = checkNotNull(decoder.getOutputBuffer(out)).order(ByteOrder.LITTLE_ENDIAN)
                    data.position(info.offset)
                    data.limit(info.offset+info.size)
                    while (data.remaining() >= channels*2) {
                        repeat(channels) { sum += data.short.toInt() }
                        frames += channels
                        phase += 16000
                        if (phase < rate) continue
                        val sample = (sum/frames).toShort()
                        frames = 0
                        sum = 0
                        while (phase >= rate) {
                            phase -= rate
                            samples[used++] = sample
                            if (used == samples.size) {
                                currentCoroutineContext().ensureActive()
                                engine.feed(samples,used)
                                used = 0
                                if (++chunks%4 == 0) progress(++seconds)
                            }
                        }
                    }
                }
            } finally { decoder.releaseOutputBuffer(out,false) }
            if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
        }
        if (used > 0) engine.feed(samples,used)
        return engine.finish()
    }
}
