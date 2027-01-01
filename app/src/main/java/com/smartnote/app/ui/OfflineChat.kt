package com.smartnote.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.*

internal fun chatPrompt(note: String, history: List<Pair<String,String>>, request: String) = buildString {
    appendLine("Trả lời ngắn gọn bằng tiếng Việt nếu không yêu cầu khác.")
    if (note.isNotBlank()) appendLine("Ghi chú tham khảo:\n${note.take(1500)}")
    if (history.isNotEmpty()) {
        val last = history.last()
        appendLine("Lượt trước: ${last.first.take(200)}\n${last.second.take(400)}")
    }
    append("Yêu cầu: $request /no_think")
}

@Composable
internal fun OfflineChat(note: String, enabled: Boolean, insert: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    FilledTonalButton(onClick = { open = true }, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
        Text("Chat với AI trên máy")
    }
    if (!open) return
    val c = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    var ready by remember { mutableStateOf(ChatModel.ready(c)) }
    var question by remember { mutableStateOf("") }
    var include by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var running by remember { mutableStateOf<Job?>(null) }
    var partial by remember { mutableStateOf<String?>(null) }
    var removing by remember { mutableStateOf(false) }
    val turns = remember { mutableStateListOf<Pair<String,String>>() }
    val scroll = rememberLazyListState()
    fun execute(hint: String, failure: String, action: suspend () -> Unit) {
        busy = true
        status = hint
        running = scope.launch {
            try { action(); status = "" }
            catch (e: CancellationException) { status = "Đã dừng"; throw e }
            catch (_: LinkageError) { status = "Thiết bị chưa hỗ trợ bộ chạy AI này." }
            catch (_: Exception) { status = failure }
            finally { partial = null; running = null; busy = false }
        }
    }
    LaunchedEffect(turns.size) { if (turns.isNotEmpty()) scroll.scrollToItem(turns.lastIndex) }
    LaunchedEffect(partial) {
        if (partial != null) scroll.scrollToItem(turns.size, 100000)
    }
    if (removing) AlertDialog(onDismissRequest = { removing = false },
        title = { Text("Xóa mô hình khỏi máy?") },
        text = { Text("Ghi chú vẫn được giữ. Bạn cần tải lại mô hình để chat.") },
        confirmButton = { TextButton(onClick = {
            removing = false
            execute("Đang xóa…","Không xóa được mô hình.") { ChatModel.remove(c); ready = false; turns.clear() }
        }) { Text("Xóa") } },
        dismissButton = { TextButton(onClick = { removing = false }) { Text("Hủy") } })
    Dialog(onDismissRequest = { open = false }, properties = DialogProperties(
        usePlatformDefaultWidth = false,
        decorFitsSystemWindows = false
    )) {
        Surface(Modifier.fillMaxSize()) {
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Chat ngoại tuyến", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = { open = false }) { Text("Đóng") }
                }
                HorizontalDivider()
                if (!ready) {
                    Column(
                        Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                            .padding(vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text("Tải Qwen3 0.6B", style = MaterialTheme.typography.headlineSmall)
                        Text("Tải một lần từ Hugging Face, nên dùng Wi-Fi. Cần 1,5 GB trống cho mô hình và bộ nhớ đệm. Giữ màn hình này mở khi tải. Sau đó, câu hỏi và nội dung ghi chú được xử lý trên máy.")
                        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                        if (status.isNotBlank()) Text(status, style = MaterialTheme.typography.bodyMedium)
                        Button(
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                execute("Đang kết nối…", "Tải chưa thành công. Kiểm tra mạng và dung lượng trống.") {
                                    ChatModel.download(c) { n -> scope.launch { status = "Đang tải $n%" } }
                                    ready = ChatModel.ready(c)
                                }
                            }
                        ) { Text("Tải mô hình • 614 MB") }
                    }
                } else {
                    LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = scroll,
                        contentPadding = PaddingValues(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        if (turns.isEmpty() && partial == null) item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Bạn muốn mình giúp gì?", style = MaterialTheme.typography.headlineSmall)
                                Text("Ví dụ: Soạn 5 câu hỏi ôn tập, sau đó giải thích đáp án. AI có thể sai. Chỉ lượt gần nhất được dùng để trả lời tiếp. Đóng sẽ xóa cuộc trò chuyện.")
                                TextButton(enabled = !busy, onClick = { removing = true }) { Text("Xóa mô hình 614 MB") }
                            }
                        }
                        items(turns) { turn ->
                            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Surface(Modifier.align(Alignment.End).fillMaxWidth(.9f), shape = MaterialTheme.shapes.large,
                                    color = MaterialTheme.colorScheme.primaryContainer) {
                                    Text(turn.first, Modifier.padding(14.dp))
                                }
                                SelectionContainer { Text(turn.second) }
                                TextButton(enabled = !busy, onClick = { insert(turn.second); open = false }) { Text("Chèn vào cuối ghi chú") }
                            }
                        }
                        partial?.let { current ->
                            item {
                                Column {
                                    Text(question, color = MaterialTheme.colorScheme.primary)
                                    if (current.isNotEmpty()) Text(current, Modifier.padding(top = 12.dp))
                                }
                            }
                        }
                    }
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                    ) {
                        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                        if (status.isNotBlank()) Text(status, Modifier.padding(vertical = 6.dp), style = MaterialTheme.typography.bodyMedium)
                        if (partial != null) {
                            OutlinedButton(onClick = { running?.cancel() }, modifier = Modifier.fillMaxWidth()) { Text("Dừng trả lời") }
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (note.isNotBlank()) {
                                    Checkbox(include, { include = it; turns.clear() }, enabled = !busy)
                                    Text(if (note.length > 1500) "Dùng 1.500 ký tự đầu" else "Dùng ghi chú", Modifier.weight(1f),
                                        style = MaterialTheme.typography.labelLarge)
                                }
                                if (turns.isNotEmpty()) TextButton(enabled = !busy, onClick = { turns.clear() }) { Text("Chat mới") }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(question,{ if (it.length <= 600) question = it }, Modifier.weight(1f),
                                    enabled = !busy, placeholder = { Text("Nhập yêu cầu…") }, maxLines = 4)
                                Button(enabled = !busy && question.isNotBlank(), onClick = {
                                    val q = question.trim()
                                    val prompt = chatPrompt(if (include) note else "", turns, q)
                                    execute("Đang trả lời trên máy…","Chưa tạo được câu trả lời. Thử câu ngắn hơn hoặc tắt dùng ghi chú.") {
                                        partial = ""
                                        val owner = currentCoroutineContext().job
                                        val answer = ChatModel.answer(c,prompt) { text ->
                                            scope.launch {
                                                if (owner.isActive && running === owner) {
                                                    partial = text
                                                    status = ""
                                                }
                                            }
                                        }
                                        turns.add(q to answer)
                                        question = ""
                                    }
                                }) { Text("Gửi") }
                            }
                        }
                    }
                }
            }
        }
    }
}
