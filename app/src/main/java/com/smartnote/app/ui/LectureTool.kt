package com.smartnote.app.ui

import android.Manifest
import android.content.Context
import android.media.MediaRecorder
import android.net.Uri
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.*
import java.io.File

private class Clip(val context: Context) {
    var file: File? = null
    private var recorder: MediaRecorder? = null
    fun start() {
        val out = File.createTempFile("lecture-", ".m4a",context.cacheDir)
        file = out
        @Suppress("DEPRECATION")
        val mic = MediaRecorder()
        recorder = mic
        mic.setAudioSource(MediaRecorder.AudioSource.MIC)
        mic.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        mic.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
        mic.setAudioSamplingRate(16000)
        mic.setAudioChannels(1)
        mic.setAudioEncodingBitRate(48000)
        mic.setOutputFile(out.path)
        mic.prepare()
        mic.start()
    }
    fun stop(): Uri {
        val mic = checkNotNull(recorder)
        try { mic.stop() } finally { mic.release(); recorder = null }
        return Uri.fromFile(checkNotNull(file))
    }
    fun clear() {
        recorder?.release()
        recorder = null
        file?.delete()
        file = null
    }
}

@Composable
internal fun LectureTool(photos: List<ByteArray>,enabled: Boolean, insert: (String)->Unit) {
    val ctx = LocalContext.current
    val view = LocalView.current
    val owner = LocalLifecycleOwner.current
    val clip = remember { Clip(ctx) }
    val scope = rememberCoroutineScope()
    var open by rememberSaveable { mutableStateOf(false) }
    var board by rememberSaveable { mutableStateOf("") }
    var speech by rememberSaveable { mutableStateOf("") }
    var draft by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf("") }
    var recording by remember { mutableStateOf(false) }
    var job by remember { mutableStateOf<Job?>(null) }
    var elapsed by remember { mutableIntStateOf(0) }
    var mode by rememberSaveable { mutableStateOf(SpeechMode.VOSK) }
    var filter by rememberSaveable { mutableStateOf(true) }
    var retain by rememberSaveable { mutableStateOf(false) }
    var saved by remember { mutableStateOf(emptyList<LectureArchive>()) }
    var showSaved by remember { mutableStateOf(false) }
    var remove by remember { mutableStateOf<LectureArchive?>(null) }
    var stopping by remember { mutableStateOf<java.util.concurrent.atomic.AtomicBoolean?>(null) }
    val busy = job != null
    fun refresh() {
        scope.launch { saved = withContext(Dispatchers.IO) { LectureArchive.list(ctx) } }
    }
    LaunchedEffect(open,busy) { if (open && !busy) refresh() }
    fun transcribe(uri: Uri?,local: Boolean, recordingSource: LectureArchive? = null, replay: Boolean = false) {
        status = "Đang mở mô hình tiếng Việt…"
        job = scope.launch {
            try {
                val started = SystemClock.elapsedRealtime()
                val target = if (replay || !retain) null else recordingSource ?: withContext(Dispatchers.IO) { LectureArchive.create(ctx) }
                val progress: (Int) -> Unit = { seconds ->
                    launch(Dispatchers.Main.immediate) { status = "Đã xử lý $seconds giây âm thanh" }
                }
                val line = if (recordingSource != null)
                    LectureAudio.recognizeSaved(ctx,recordingSource,mode,filter,{ target?.append(it) },progress)
                else LectureAudio.recognizeWith(ctx,requireNotNull(uri),mode,filter,{ target?.append(it) },progress)
                val duration = (SystemClock.elapsedRealtime()-started)/1000.0
                if (line.isBlank()) status = "Chưa nghe rõ lời. Hãy thử bản ghi khác."
                else {
                    speech = listOf(speech,line).filter { it.isNotBlank() }.joinToString("\n")
                    status = "Đã xử lý trong ${"%.1f".format(duration)} giây. Hãy kiểm tra lời giảng."
                }
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { status = "Không đọc được âm thanh. Thử WAV PCM, MP3 hoặc M4A." }
            catch (_: LinkageError) { status = "Thiết bị không hỗ trợ bộ nhận dạng này." }
            finally {
                if (local) clip.clear()
                job = null
            }
        }
    }
    fun startRecoverable() {
        val flag = java.util.concurrent.atomic.AtomicBoolean(false)
        stopping = flag
        recording = true
        status = ""
        job = scope.launch {
            try {
                val archive = withContext(Dispatchers.IO) { LectureArchive.create(ctx) }
                archive.capture(flag)
                recording = false
                stopping = null
                transcribe(null,false,archive)
            } catch (e: CancellationException) {
                stopping = null
                recording = false
                job = null
                throw e
            } catch (_: Exception) {
                status = "Không thể ghi. Kiểm tra micro và dung lượng trống."
                stopping = null
                recording = false
                job = null
            }
        }
    }
    fun stop() {
        stopping?.let { it.set(true); recording = false; return }
        recording = false
        try { transcribe(clip.stop(),true) }
        catch (_: Exception) { clip.clear(); status = "Bản ghi quá ngắn hoặc micro không khả dụng." }
    }
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _,event ->
            if (event == Lifecycle.Event.ON_STOP && recording) stop()
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer); clip.clear() }
    }
    LaunchedEffect(recording) {
        if (recording) {
            elapsed = 0
            val start = SystemClock.elapsedRealtime()
            while (recording) {
                elapsed = ((SystemClock.elapsedRealtime()-start)/1000).toInt()
                delay(500)
            }
        }
    }
    // Prevent screen timeout from ending an in-progress foreground lecture recording.
    // Restore the previous setting when stopping or leaving the tool.
    DisposableEffect(view,recording) {
        val previous = view.keepScreenOn
        if (recording) view.keepScreenOn = true
        onDispose { if (recording) view.keepScreenOn = previous }
    }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        if (it != null) transcribe(it,false)
    }
    val mic = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) status = "Hãy cấp quyền micro hoặc chọn tệp ghi âm."
        else if (retain) startRecoverable()
        else try { clip.start(); recording = true; status = "" }
        catch (_: Exception) { clip.clear(); status = "Không thể mở micro." }
    }
    fun readBoard() {
        status = "Đang đọc ảnh bảng…"
        job = scope.launch {
            try {
                val lines = photos.map { readPhoto(it) }.filter { it.isNotBlank() }
                if (lines.isNotEmpty()) board = lines.joinToString("\n")
                status = "Đọc được ${lines.size}/${photos.size} ảnh. Hãy kiểm tra lại chữ và số."
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { status = "Không đọc được ảnh. Hãy chụp lại hoặc nhập chữ." }
            finally { job = null }
        }
    }
    Button(modifier = Modifier.fillMaxWidth(), enabled = enabled,onClick = {
        open = true
        if (board.isEmpty() && photos.isNotEmpty()) readBoard()
    }) { Text("Tổng hợp bài giảng") }
    if (!open) return
    if (showSaved) {
        AlertDialog(onDismissRequest = { showSaved = false },title = { Text("Bản phục hồi trên máy") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text("Bản lưu riêng, không tự xóa khi xóa ghi chú.",style = MaterialTheme.typography.bodySmall)
                    saved.forEach { item ->
                        Text(java.text.SimpleDateFormat("dd/MM/yyyy HH:mm:ss",java.util.Locale.getDefault()).format(java.util.Date(item.directory.lastModified())))
                        if (item.parts("txt").isNotEmpty()) TextButton(onClick = {
                            showSaved = false
                            job = scope.launch {
                                try {
                                    val previous = withContext(Dispatchers.IO) { item.text() }
                                    speech = listOf(speech,previous).filter { it.isNotBlank() }.joinToString("\n")
                                    status = "Đã nối phần chép lời đã lưu."
                                } catch (e: CancellationException) { throw e }
                                catch (_: Exception) { status = "Không đọc được bản lưu." }
                                finally { job = null }
                            }
                        }) { Text("Nối lời đã lưu") }
                        if (item.parts("pcm").isNotEmpty()) TextButton(onClick = {
                            showSaved = false; transcribe(null,false,item,true)
                        }) { Text("Chép lại bản thu") }
                        TextButton(onClick = { remove = item }) { Text("Xóa bản phục hồi") }
                        HorizontalDivider()
                    }
                }
            },confirmButton = { TextButton(onClick = { showSaved = false }) { Text("Đóng") } })
        remove?.let { item ->
            AlertDialog(onDismissRequest = { remove = null },title = { Text("Xóa bản thu và lời đã lưu?") },
                dismissButton = { TextButton(onClick = { remove = null }) { Text("Hủy") } },
                confirmButton = { Button(onClick = {
                    remove = null
                    showSaved = false
                    job = scope.launch {
                        try { withContext(Dispatchers.IO) { item.delete() }; status = "Đã xóa bản phục hồi." }
                        catch (e: CancellationException) { throw e }
                        catch (_: Exception) { status = "Chưa xóa được bản phục hồi." }
                        finally { job = null }
                    }
                }) { Text("Xóa") } })
        }
        return
    }
    val preview = draft
    if (preview != null) {
        AlertDialog(onDismissRequest = { draft = null }, title = { Text("Ghi chú bài giảng") },
            text = { OutlinedTextField(preview,{ draft = it },minLines = 6,maxLines = 14) },
            dismissButton = { TextButton(onClick = { draft = null }) { Text("Quay lại") } },
            confirmButton = { Button(enabled = preview.isNotBlank(),onClick = {
                insert(preview); open = false; draft = null; board = ""; speech = ""; status = ""
            }) { Text("Chèn ghi chú") } })
        return
    }
    AlertDialog(onDismissRequest = { if (!recording && !busy) open = false },
        title = { Text("Bài giảng ngoại tuyến") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("1. Nội dung trên bảng", style = MaterialTheme.typography.titleMedium)
                if (photos.isEmpty()) Text("Nhập nội dung hoặc quay lại ghi chú để thêm ảnh bảng.")
                else TextButton(enabled = !busy && !recording,onClick = ::readBoard) { Text("Đọc lại ${photos.size} ảnh") }
                OutlinedTextField(board,{ board = it },enabled = !busy && !recording,label = { Text("Nội dung trên bảng") },maxLines = 4)
                Text("2. Lời giảng", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(mode == SpeechMode.VOSK,{ mode = SpeechMode.VOSK },enabled = !busy && !recording,label = { Text("Vosk") })
                    FilterChip(mode == SpeechMode.WHISPER,{ mode = SpeechMode.WHISPER },enabled = !busy && !recording,label = { Text("Whisper Tiny") })
                }
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Checkbox(filter,{ filter = it },enabled = !busy && !recording)
                    Text("Lọc ù và bỏ khoảng lặng",style = MaterialTheme.typography.bodySmall)
                }
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Checkbox(retain,{ retain = it },enabled = !busy && !recording)
                    Text("Lưu phục hồi mã hóa",style = MaterialTheme.typography.bodySmall)
                }
                Text(if (retain) "Lưu lời từng phần. Thu trực tiếp lưu cả âm thanh mỗi 15 giây (~2 MB/phút) đến khi bạn xóa."
                    else "Bản thu tạm sẽ xóa sau xử lý. Chỉ ghi khi được đồng ý, giữ màn hình mở.",style = MaterialTheme.typography.bodySmall)
                if (saved.isNotEmpty()) TextButton(enabled = !busy && !recording,onClick = { showSaved = true }) { Text("Bản phục hồi (${saved.size})") }
                if (recording) Button(modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error), onClick = ::stop) { Text("Dừng ghi • $elapsed giây") }
                else {
                    Row {
                        TextButton(enabled = !busy,onClick = { mic.launch(Manifest.permission.RECORD_AUDIO) }) { Text("Ghi âm") }
                        TextButton(enabled = !busy,onClick = { pick.launch(arrayOf("audio/*")) }) { Text("Chọn tệp âm thanh") }
                    }
                }

                if (status.isNotBlank()) Text(status,style = MaterialTheme.typography.bodySmall)
                Text("3. Kiểm tra bản chép", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(speech,{ speech = it },enabled = !busy && !recording,label = { Text("Lời giảng") },maxLines = 5)
            }
        },
        dismissButton = { TextButton(enabled = !recording,onClick = { if (busy) job?.cancel() else open = false }) {
            Text(if (busy) "Hủy xử lý" else "Đóng")
        } },
        confirmButton = { Button(enabled = !busy && !recording && speech.isNotBlank(),onClick = {
            job = scope.launch {
                try { draft = withContext(Dispatchers.Default) { LocalAssistant.lecture(board,speech) } }
                finally { job = null }
            }
        }) { Text("Tổng hợp") } })
}
