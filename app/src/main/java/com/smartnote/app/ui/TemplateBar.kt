package com.smartnote.app.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.dp
import com.smartnote.app.data.local.dao.TemplateDao
import com.smartnote.app.data.local.entity.NoteTemplate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun TemplateBar(dao: TemplateDao, title: String, body: StyledBody, canApply: Boolean,
    apply: (String, StyledBody) -> Unit) {
    val items by remember(dao) { dao.observe() }.collectAsState(emptyList())
    var managing by rememberSaveable { mutableStateOf(false) }
    var selected by rememberSaveable { mutableLongStateOf(0L) }
    var originalTitle by rememberSaveable { mutableStateOf("") }
    var appliedTitle by rememberSaveable { mutableStateOf("") }
    var appliedContent by rememberSaveable { mutableStateOf("") }
    var choosing by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<(() -> Unit)?>(null) }
    fun select(entry: NoteTemplate?) {
        choosing = false
        val changed = if (selected == 0L) body.text.isNotBlank()
            else title != appliedTitle || body != StyledBody.read(appliedContent)
        val replace: () -> Unit = {
            if (selected == 0L) originalTitle = title
            selected = entry?.id ?: 0L
            appliedContent = entry?.content.orEmpty()
            appliedTitle = when {
                entry == null || originalTitle.isNotBlank() -> originalTitle
                else -> {
                    val base = entry.title.ifBlank { entry.name }
                    if (entry.dated) "$base " + java.time.LocalDate.now()
                        .format(java.time.format.DateTimeFormatter.ofPattern("dd-MM-yyyy")) else base
                }
            }
            apply(appliedTitle, StyledBody.read(appliedContent))
        }
        if (changed) pending = replace else replace()
    }
    pending?.let { replace ->
        AlertDialog(onDismissRequest = { pending = null },
            title = { Text("Thay nội dung đang soạn?") },
            text = { Text("Các chỉnh sửa trong tiêu đề và nội dung có thể bị mất. Ảnh đính kèm vẫn được giữ.") },
            dismissButton = { TextButton(onClick = { pending = null }) { Text("Hủy") } },
            confirmButton = { Button(onClick = { pending = null; replace() }) { Text("Thay nội dung") } })
    }
    var editing by remember { mutableStateOf<NoteTemplate?>(null) }
    var deleting by remember { mutableStateOf<NoteTemplate?>(null) }
    var error by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    fun change(action: suspend () -> Unit) {
        if (busy) return
        busy = true
        scope.launch {
            try {
                action()
                editing = null
                deleting = null
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                error = true
            } finally { busy = false }
        }
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (canApply && selected != 0L) {
            Box {
                OutlinedButton(onClick = { choosing = true }, enabled = items.isNotEmpty()) { Text("Đổi mẫu") }
                DropdownMenu(expanded = choosing, onDismissRequest = { choosing = false }) {
                    items.forEach { entry ->
                        DropdownMenuItem(text = { Text(if (entry.id == selected) "✓ ${entry.name}" else entry.name) },
                            onClick = { select(entry) })
                    }
                }
            }
            TextButton(onClick = { select(null) }) { Text("Bỏ chọn mẫu") }
        } else if (canApply && items.isNotEmpty()) {
            Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items.forEach { entry ->
                    OutlinedButton(onClick = { select(entry) }) { Text(entry.name) }
                }
            }
        }
        TextButton(onClick = { managing = true }) { Text("Quản lý mẫu") }
    }
    if (!managing) return
    if (error) AlertDialog(onDismissRequest = { error = false }, title = { Text("Không cập nhật được mẫu") },
        confirmButton = { TextButton(onClick = { error = false }) { Text("Đóng") } })
    val target = deleting
    val draft = editing
    if (target != null) {
        AlertDialog(onDismissRequest = { if (!busy) deleting = null },
            title = { Text("Xóa mẫu “${target.name}”?") },
            text = { Text("Các ghi chú đã tạo từ mẫu này vẫn được giữ.") },
            dismissButton = { TextButton(enabled = !busy, onClick = { deleting = null }) { Text("Hủy") } },
            confirmButton = { TextButton(enabled = !busy, onClick = {
                change { check(dao.delete(target) == 1) }
            }) { Text("Xóa mẫu") } })
    } else if (draft != null) {
        TemplateForm(draft, items, busy, { editing = null }) { entry ->
            change {
                if (entry.id == 0L) dao.add(entry) else check(dao.edit(entry) == 1)
            }
        }
    } else {
        AlertDialog(onDismissRequest = { managing = false }, title = { Text("Quản lý mẫu") },
            text = {
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                    if (body.text.isNotBlank()) {
                        OutlinedButton(onClick = {
                            editing = NoteTemplate(name = title, title = title, content = body.encode())
                        }) { Text("Tạo mẫu từ ghi chú này") }
                        Text("Chỉ sao chép tiêu đề và nội dung chữ.", style = MaterialTheme.typography.bodySmall)
                    }
                    if (items.isEmpty()) Text("Chưa có mẫu. Nhấn Thêm mẫu để tạo.")
                    items.forEach { entry ->
                        HorizontalDivider(Modifier.padding(vertical = 8.dp))
                        Text(entry.name, style = MaterialTheme.typography.titleMedium)
                        Text(StyledBody.read(entry.content).text, maxLines = 2, style = MaterialTheme.typography.bodySmall)
                        Row(Modifier.horizontalScroll(rememberScrollState())) {
                            TextButton(onClick = { editing = entry }) { Text("Sửa") }
                            TextButton(onClick = { editing = entry.copy(id = 0, name = entry.name + " (bản sao)") }) { Text("Sao chép") }
                            TextButton(onClick = { deleting = entry }) { Text("Xóa", color = MaterialTheme.colorScheme.error) }
                        }
                    }
                }
            },
            dismissButton = { TextButton(onClick = { managing = false }) { Text("Đóng") } },
            confirmButton = { Button(onClick = { editing = NoteTemplate() }) { Text("Thêm mẫu") } })
    }
}

@Composable
private fun TemplateForm(draft: NoteTemplate, items: List<NoteTemplate>, busy: Boolean,
    cancel: () -> Unit, save: (NoteTemplate) -> Unit) {
    var name by rememberSaveable { mutableStateOf(draft.name) }
    var title by rememberSaveable { mutableStateOf(draft.title) }
    var dated by rememberSaveable { mutableStateOf(draft.dated) }
    val initial = remember { StyledBody.read(draft.content) }
    var value by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue(initial.text)) }
    var masks by rememberSaveable { mutableStateOf(initial.masks) }
    val duplicate = items.any { it.id != draft.id && it.name.equals(name.trim(),ignoreCase = true) }
    val display = remember(value.text,masks) { StyledBody(value.text,masks).display() }
    AlertDialog(onDismissRequest = { if (!busy) cancel() },
        title = { Text(if (draft.id == 0L) "Thêm mẫu" else "Sửa mẫu") },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Tên mẫu") }, singleLine = true, isError = duplicate)
                if (duplicate) Text("Tên mẫu đã tồn tại", color = MaterialTheme.colorScheme.error)
                OutlinedTextField(title, { title = it }, label = { Text("Tiêu đề (tùy chọn)") }, singleLine = true)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(dated, { dated = it })
                    Text("Thêm ngày vào tiêu đề")
                }
                OutlinedTextField(value, { next ->
                    val style = masks.getOrNull(value.selection.min-1)?.code ?: 0
                    masks = StyledBody(value.text,masks).edit(value,next,style)
                    value = next
                }, label = { Text("Nội dung mẫu") }, minLines = 4, maxLines = 9,
                    visualTransformation = VisualTransformation {
                        TransformedText(if (it.text == display.text) display else it, OffsetMapping.Identity)
                    })
            }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = cancel) { Text("Hủy") } },
        confirmButton = {
            Button(enabled = !busy && !duplicate && name.isNotBlank() && value.text.isNotBlank(), onClick = {
                save(draft.copy(name = name.trim(), title = title.trim(), dated = dated,
                    content = StyledBody(value.text,masks).encode()))
            }) { Text("Lưu mẫu") }
        })
}
