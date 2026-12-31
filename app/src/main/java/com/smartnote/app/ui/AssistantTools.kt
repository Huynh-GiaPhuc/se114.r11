package com.smartnote.app.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.*
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

internal suspend fun readPhoto(bytes: ByteArray): String = withContext(Dispatchers.Default) {
    val bitmap = checkNotNull(BitmapFactory.decodeByteArray(bytes,0,bytes.size))
    val reader = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    suspendCancellableCoroutine { continuation ->
        try {
            reader.process(InputImage.fromBitmap(bitmap,0)).addOnCompleteListener { task ->
                reader.close()
                bitmap.recycle()
                if (task.isSuccessful) continuation.resume(task.result.text.trim())
                else continuation.resumeWithException(task.exception ?: IllegalStateException())
            }
        } catch (e: Exception) {
            reader.close()
            bitmap.recycle()
            continuation.resumeWithException(e)
        }
    }
}

@Composable
internal fun AssistantTools(text: String, photos: List<ByteArray>, enabled: Boolean,
    apply: (String, Boolean) -> Unit) {
    var menu by remember { mutableStateOf(false) }
    var selectPhoto by remember { mutableStateOf(false) }
    var working by remember { mutableStateOf(false) }
    var action by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var replace by remember { mutableStateOf(false) }
    var job by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()
    fun run(label: String, operation: suspend () -> String) {
        menu = false
        selectPhoto = false
        working = true
        action = label
        job = scope.launch {
            try {
                val value = withContext(Dispatchers.Default) { operation() }
                if (value.isBlank()) error = "Không tìm thấy chữ. Hãy thử ảnh rõ hơn, đủ sáng và chụp thẳng."
                else result = value
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { error = "Không xử lý được dữ liệu. Hãy thử lại với ảnh khác hoặc ghi chú ngắn hơn." }
            finally { working = false }
        }
    }
    fun scan(index: Int) = run("Chữ từ ảnh ${index+1}") { readPhoto(photos[index]) }
    OfflineChat(text, enabled) { apply(it, false) }
    Row(Modifier.fillMaxWidth(),horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilledTonalButton(onClick = { menu = true }, enabled = enabled) { Text("Soạn nhanh") }
        OutlinedButton(onClick = {
            if (photos.size == 1) scan(0) else selectPhoto = true
        }, enabled = enabled) { Text("Đọc chữ từ ảnh") }
    }
    if (selectPhoto) AlertDialog(onDismissRequest = { selectPhoto = false },
        title = { Text("Đọc chữ từ ảnh") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (photos.isEmpty()) Text("Chụp hoặc chọn ảnh đính kèm trong mục Ảnh đính kèm, rồi quay lại đây để nhận dạng chữ.")
                photos.forEachIndexed { index, jpeg ->
                    NotePhotoPreview(jpeg)
                    OutlinedButton(onClick = { scan(index) }) { Text("Đọc ảnh ${index+1}") }
                }
            }
        }, confirmButton = { TextButton(onClick = { selectPhoto = false }) { Text("Đóng") } })
    if (menu) AlertDialog(onDismissRequest = { menu = false },
        title = { Text("Trợ lý AI ngoại tuyến") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Xử lý trên thiết bị. Hãy kiểm tra nội dung trước khi dùng.")
                val ready = text.isNotBlank() && text.length <= 30000
                if (!ready) Text(if (text.isBlank()) "Nhập nội dung hoặc đọc chữ từ ảnh trước." else "Giới hạn 30.000 ký tự mỗi lần.")
                OutlinedButton(enabled = ready, onClick = {
                    run("Tóm tắt") { LocalAssistant.summary(text) }
                }) { Text("Tóm tắt ý chính") }
                OutlinedButton(enabled = ready, onClick = {
                    run("Chuẩn hóa văn bản") { LocalAssistant.tidy(text) }
                }) { Text("Chỉnh dấu câu và khoảng trắng") }
                Button(enabled = ready, onClick = {
                    run("Báo cáo thực hành") { LocalAssistant.report(text,photos.size) }
                }) { Text("Tạo báo cáo thực hành") }
                Text("Báo cáo phân loại nội dung đã nhập. Để dùng chữ trong ảnh, hãy đọc và chèn chữ trước.",style = MaterialTheme.typography.bodySmall)
            }
        }, confirmButton = { TextButton(onClick = { menu = false }) { Text("Đóng") } })
    if (working) AlertDialog(onDismissRequest = { job?.cancel() }, title = { Text("Đang xử lý trên máy…") },
        text = { LinearProgressIndicator(Modifier.fillMaxWidth()) },
        confirmButton = { TextButton(onClick = { job?.cancel() }) { Text("Hủy") } })
    error?.let { message ->
        AlertDialog(onDismissRequest = { error = null }, text = { Text(message) },
            confirmButton = { TextButton(onClick = { error = null }) { Text("Đóng") } })
    }
    result?.let { value ->
        if (replace) {
            AlertDialog(onDismissRequest = { replace = false }, title = { Text("Thay nội dung ghi chú?") },
                text = { Text("Văn bản và định dạng hiện tại sẽ được thay bằng kết quả. Ảnh và tiêu đề vẫn được giữ.") },
                dismissButton = { TextButton(onClick = { replace = false }) { Text("Quay lại") } },
                confirmButton = { Button(onClick = { apply(value,true); result = null; replace = false }) { Text("Thay nội dung") } })
        } else AlertDialog(onDismissRequest = { result = null }, title = { Text(action) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    OutlinedTextField(value, { result = it }, Modifier.fillMaxWidth(), minLines = 4, maxLines = 12,
                        label = { Text("Kiểm tra và chỉnh sửa") })
                    if (text.isNotBlank()) TextButton(enabled = value.isNotBlank(), onClick = { replace = true }) { Text("Thay toàn bộ nội dung") }
                }
            },
            dismissButton = { TextButton(onClick = { result = null }) { Text("Hủy") } },
            confirmButton = { Button(enabled = value.isNotBlank(), onClick = { apply(value,false); result = null }) {
                Text(if (text.isBlank()) "Chèn vào ghi chú" else "Thêm vào cuối")
            } })
    }
}
