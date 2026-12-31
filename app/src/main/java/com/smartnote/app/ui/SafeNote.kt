package com.smartnote.app.ui

import android.app.Activity
import android.Manifest
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import androidx.navigation.NavType
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartnote.app.domain.model.Category
import com.smartnote.app.domain.model.Note
import com.smartnote.app.MainActivity
import com.smartnote.app.NoteAlarm
import com.smartnote.app.ReminderTime
import com.smartnote.app.AlarmPrompt
import com.smartnote.app.R
import com.smartnote.app.ui.theme.SmartNoteTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private val noteColors = listOf(
    "#FFF59D", // Vàng
    "#FFD6E7", // Hồng
    "#D1E8FF", // Xanh dương
    "#CDEED9", // Xanh lá
    "#E6DAFF", // Tím
    "#FFE0B2", // Cam
    "#B2DFDB", // Xanh ngọc
    "#ECEFF1", // Xám
    "#FFCDD2"  // Đỏ nhạt
)
private val colorNames = listOf(
    "Vàng",
    "Hồng",
    "Xanh dương",
    "Xanh lá",
    "Tím",
    "Cam",
    "Xanh ngọc",
    "Xám",
    "Đỏ nhạt"
)
private val speechLanguages = listOf(
    "Tiếng Việt" to "vi-VN",
    "English (US)" to "en-US",
    "English (UK)" to "en-GB",
    "Español" to "es-ES",
    "Français" to "fr-FR",
)

@Composable
fun SafeNote(activity: MainActivity) {
    val preferences = remember { activity.getSharedPreferences("appearance", 0) }
    var theme by remember { mutableStateOf(preferences.getString("theme", "Hệ thống")) }
    val unlocked by activity.security.isUnlocked.collectAsState()
    val navigationState = rememberSaveableStateHolder()
    val biometrics = activity.biometrics
    val biometricAvailable = biometrics.isBiometricAvailable()
    val darkTheme = when (theme) {
        "Tối" -> true
        "Sáng" -> false
        else -> isSystemInDarkTheme()
    }
    SideEffect {
        val insets = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
        insets.isAppearanceLightStatusBars = !darkTheme
        insets.isAppearanceLightNavigationBars = !darkTheme
    }
    SmartNoteTheme(darkTheme = darkTheme, dynamicColor = false) {
        Surface(Modifier.fillMaxSize()) {
            if (unlocked) {
                AlarmPrompt(activity)
                navigationState.SaveableStateProvider("notes") {
                    NotesNavigation(activity, theme.orEmpty(), biometricAvailable) {
                        theme = it
                        preferences.edit().putString("theme", it).apply()
                    }
                }
            } else {
                var error by remember { mutableStateOf("") }
                var pin by remember { mutableStateOf("") }
                Column(
                    Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    BrandMark(68)
                    Spacer(Modifier.height(16.dp))
                    Text("SafeNote", style = MaterialTheme.typography.headlineLarge)
                    Text("Nhập PIN để mở sổ ghi chú")
                    Spacer(Modifier.height(16.dp))
                    PinField(pin, "PIN") { pin = it; error = "" }
                    if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
                    Button(enabled = pin.length >= 4, onClick = {
                        if (!activity.security.unlockWithPin(pin)) error = "PIN không đúng"
                        pin = ""
                    }) { Text("Mở khóa") }
                    if (activity.crypto.isBiometricLockEnabled() && biometricAvailable) {
                        TextButton(onClick = {
                            biometrics.promptBiometricAuth(
                                activity, "Mở khóa SafeNote", "Xác thực để mở ghi chú",
                                activity.security::unlockWithBiometrics, { error = it }
                            )
                        }) { Text("Dùng sinh trắc học") }
                    }
                }
            }
        }
    }
}

@Composable
private fun PinField(value: String, label: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value, { onChange(it.filter { char -> char in '0'..'9' }.take(8)) },
        label = { Text(label) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        visualTransformation = PasswordVisualTransformation()
    )
}

@Composable
private fun NotesNavigation(activity: MainActivity, theme: String, biometricAvailable: Boolean, setTheme: (String) -> Unit) {
    val nav = rememberNavController()
    val allCategories by remember { activity.categories.getAllCategories() }.collectAsState(emptyList())
    val back: () -> Unit = { nav.popBackStack() }
    NavHost(nav, startDestination = "home", enterTransition = { fadeIn() }, exitTransition = { fadeOut() }) {
        composable("home") {
            Home(activity, allCategories, { nav.navigate(if (it == 0L) "edit/0" else "note/$it") }, { nav.navigate(it) })
        }
        composable("note/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
            val id = requireNotNull(entry.arguments).getLong("id")
            LoadNote(activity, id, back) { note ->
                NoteDetails(activity, note, back) { nav.navigate("edit/$id") }
            }
        }
        composable("edit/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
            val id = requireNotNull(entry.arguments).getLong("id")
            if (id == 0L) {
                Editor(activity, Note(title = "", content = ""), allCategories, back)
            } else {
                LoadNote(activity, id, back) { note -> Editor(activity, note, allCategories, back) }
            }
        }
        composable("categories") { Categories(activity, allCategories, back) }
        composable("trash") { Trash(activity, back) }
        composable("settings") { Settings(activity, theme, biometricAvailable, setTheme, back) }
    }
}

private data class NoteLookup(val note: Note?)

@Composable
private fun LoadNote(activity: MainActivity, id: Long, back: () -> Unit, content: @Composable (Note) -> Unit) {
    val result by remember(id) { activity.notes.getNoteById(id).map(::NoteLookup) }.collectAsState(null)
    val note = result?.note
    if (note != null && !note.isTrashed) {
        content(note)
    } else {
        Screen("Ghi chú", back) {
            Text(if (result == null) "Đang mở ghi chú…" else "Ghi chú không còn khả dụng", Modifier.padding(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Screen(
    title: String,
    back: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    floatingAction: @Composable () -> Unit = {},
    content: @Composable () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    if (back != null) IconButton(onClick = back) { NoteIcon(R.drawable.ic_back, "Quay lại") }
                },
                actions = actions
            )
        },
        floatingActionButton = floatingAction
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) { content() }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Home(activity: MainActivity, categories: List<Category>, open: (Long) -> Unit, navigate: (String) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var categoryId by rememberSaveable { mutableStateOf<Long?>(null) }
    var grid by rememberSaveable { mutableStateOf(true) }
    var menu by remember { mutableStateOf(false) }
    var layoutDialog by remember { mutableStateOf(false) }
    var noteToTrash by remember { mutableStateOf<Note?>(null) }
    val scope = rememberCoroutineScope()
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val activeCategory = categories.firstOrNull { it.id == categoryId }
    val flow = remember(query, activeCategory?.id) {
        activity.notes.searchNotes(query, activeCategory?.id)
    }
    val notes by flow.collectAsState(emptyList())
    val visible = notes.sortedWith(compareByDescending<Note> { it.isPinned }.thenByDescending { it.updatedAt })
    val colors = MaterialTheme.colorScheme

    noteToTrash?.let { note ->
        Confirmation("Chuyển ghi chú vào thùng rác?", "Chuyển", { noteToTrash = null }) {
            noteToTrash = null
            scope.launch(Dispatchers.Main.immediate) {
                activity.perform("Không chuyển được ghi chú") {
                    activity.trash(note.id)
                }
            }
        }
    }

    if (layoutDialog) {
        AlertDialog(
            onDismissRequest = { layoutDialog = false },
            title = { Text("Sắp xếp ghi chú") },
            text = {
                Column {
                    listOf(true to "Lưới", false to "Danh sách").forEach { (isGrid, label) ->
                        Row(
                            Modifier.fillMaxWidth().combinedClickable(
                                onClick = { grid = isGrid; layoutDialog = false }
                            ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = grid == isGrid,
                                onClick = { grid = isGrid; layoutDialog = false }
                            )
                            Text(label)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { layoutDialog = false }) { Text("Đóng") } }
        )
    }

    Scaffold(floatingActionButton = {
        ExtendedFloatingActionButton(onClick = { open(0) }, containerColor = colors.primary,
            contentColor = colors.onPrimary, icon = { Icon(painterResource(R.drawable.ic_add), null) },
            text = { Text("Tạo ghi chú") })
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                BrandMark(38)
                Text("SafeNote", Modifier.weight(1f).padding(start = 10.dp), style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = { grid = !grid }) {
                    NoteIcon(if (grid) R.drawable.ic_list else R.drawable.ic_grid, if (grid) "Chế độ danh sách" else "Chế độ lưới")
                }
                    Box {
                        IconButton(onClick = { menu = true }) { NoteIcon(R.drawable.ic_menu, "Menu") }
                        DropdownMenu(menu, { menu = false }) {
                            DropdownMenuItem(
                                text = { Text("Sắp xếp ghi chú") },
                                onClick = { layoutDialog = true; menu = false }
                            )
                            listOf("Danh mục" to "categories", "Thùng rác" to "trash", "Cài đặt" to "settings").forEach { (label, route) ->
                                DropdownMenuItem(text = { Text(label) }, onClick = { menu = false; navigate(route) })
                            }

                        }
                    }

            }
            Surface(color = colors.surfaceVariant, shape = RoundedCornerShape(18.dp)) {
                Row(Modifier.fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { focus.requestFocus(); keyboard?.show() }) { NoteIcon(R.drawable.ic_search, "Tìm kiếm") }
                    BasicTextField(
                        value = query, onValueChange = { query = it },
                        modifier = Modifier.weight(1f).focusRequester(focus).semantics { contentDescription = "Tìm ghi chú" },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
                        cursorBrush = SolidColor(colors.tertiary),
                        decorationBox = { field ->
                            Box {
                                if (query.isEmpty()) Text("Tìm ghi chú", color = colors.onSurfaceVariant)
                                field()
                            }
                        }
                    )
                    if (query.isNotEmpty()) TextButton(onClick = { query = "" }) { Text("Xóa") }
                }
            }
            if (categories.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()).padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(activeCategory == null, { categoryId = null }, label = { Text("Tất cả") })
                categories.forEach { item ->
                    FilterChip(item.id == activeCategory?.id, { categoryId = item.id }, label = { Text(item.name) })
                }
            }
            if (visible.isEmpty()) {
                val filtered = query.isNotEmpty() || activeCategory != null
                Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(top = 48.dp, bottom = 96.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (filtered) Icon(painterResource(R.drawable.ic_search), null, Modifier.size(44.dp), tint = colors.primary)
                    else androidx.compose.foundation.Image(painterResource(R.drawable.empty_notebook), null, Modifier.size(148.dp))
                    Text(if (filtered) "Không tìm thấy ghi chú" else "Trang đầu tiên của bạn", style = MaterialTheme.typography.titleLarge)
                    if (filtered) TextButton(onClick = { query = ""; categoryId = null }) { Text("Xem tất cả ghi chú") }
                    else Text("Nhấn Tạo ghi chú để viết, chụp ảnh hoặc ghi lại bài giảng.", color = colors.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.widthIn(max = 264.dp))
                }
            } else Row(Modifier.fillMaxWidth().padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(if (query.isBlank()) "Ghi chú" else "Kết quả", style = MaterialTheme.typography.titleMedium)
                Text("  ${visible.size}", color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            }
            if (visible.isNotEmpty()) LazyVerticalGrid(
                columns = if (grid) GridCells.Adaptive(156.dp) else GridCells.Fixed(1),
                contentPadding = PaddingValues(top = 12.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(visible, key = { it.id }) { note ->
                    val accent = runCatching { Color(AndroidColor.parseColor(note.colorHex)) }.getOrDefault(colors.outline)
                    var cardMenuExpanded by remember { mutableStateOf(false) }
                    Box {
                        OutlinedCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = if (grid) 156.dp else 88.dp)
                                .combinedClickable(
                                    onClick = { open(note.id) },
                                    onLongClick = { cardMenuExpanded = true }
                                ),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.outlinedCardColors(containerColor = lerp(colors.surface,accent,if (colors.surface.luminance() < 0.5f) 0.13f else 0.56f), contentColor = colors.onSurface),
                            border = BorderStroke(1.dp, colors.onSurface.copy(alpha = 0.055f))
                        ) {
                            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (note.isPinned) Icon(painterResource(R.drawable.ic_bookmark_filled), "Đã ghim", Modifier.size(18.dp), tint = colors.primary)
                                    Text(note.title.ifBlank { "Không tiêu đề" }, color = colors.onSurface,
                                        style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }

                                if (note.content.isNotBlank()) {
                                    val progress = remember(note.content) { calculateChecklistProgress(note.content) }
                                    if (progress.total > 0) {
                                        LinearProgressIndicator(
                                            progress = { progress.percentage },
                                            modifier = Modifier.fillMaxWidth().height(4.dp),
                                            color = colors.primary,
                                            trackColor = colors.surfaceVariant
                                        )
                                    }
                                    Text(formatNote(note.content), style = MaterialTheme.typography.bodyMedium, color = colors.onSurface.copy(alpha = .8f), maxLines = if (grid) 4 else 2, overflow = TextOverflow.Ellipsis)
                                }
                                Text(remember(note.updatedAt) { java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault()).format(java.util.Date(note.updatedAt)) }, color = colors.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                                if (note.categories.isNotEmpty()) Text(note.categories.joinToString(" · ") { it.name },
                                    style = MaterialTheme.typography.labelMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        DropdownMenu(
                            expanded = cardMenuExpanded,
                            onDismissRequest = { cardMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Xem ghi chú") },
                                onClick = {
                                    cardMenuExpanded = false
                                    open(note.id)
                                },
                                leadingIcon = { NoteIcon(R.drawable.ic_back, "Xem ghi chú") }
                            )
                            DropdownMenuItem(
                                text = { Text("Chỉnh sửa") },
                                onClick = {
                                    cardMenuExpanded = false
                                    navigate("edit/${note.id}")
                                },
                                leadingIcon = { NoteIcon(R.drawable.ic_edit, "Chỉnh sửa") }
                            )
                            DropdownMenuItem(
                                text = { Text(if (note.isPinned) "Bỏ ghim" else "Ghim") },
                                onClick = {
                                    cardMenuExpanded = false
                                    scope.launch(Dispatchers.Main.immediate) {
                                        activity.perform("Không đổi được trạng thái ghim") {
                                            activity.notes.updateNote(note.copy(isPinned = !note.isPinned), note.categories.map { it.id })
                                        }
                                    }
                                },
                                leadingIcon = {
                                    NoteIcon(
                                        if (note.isPinned) R.drawable.ic_bookmark_filled else R.drawable.ic_bookmark,
                                        if (note.isPinned) "Bỏ ghim" else "Ghim"
                                    )
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Chia sẻ") },
                                onClick = {
                                    cardMenuExpanded = false
                                    activity.shareNote(note.title, note.content)
                                },
                                leadingIcon = { NoteIcon(R.drawable.ic_share, "Chia sẻ") }
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Chuyển vào thùng rác") },
                                onClick = {
                                    cardMenuExpanded = false
                                    noteToTrash = note
                                },
                                leadingIcon = { NoteIcon(R.drawable.ic_trash, "Chuyển vào thùng rác") }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BrandMark(size: Int) {
    Surface(shape = RoundedCornerShape(28)) {
        androidx.compose.foundation.Image(painterResource(R.drawable.ic_safenote),null,Modifier.size(size.dp))
    }
}

@Composable
private fun NoteIcon(id: Int, description: String) {
    Icon(painterResource(id), contentDescription = description)
}

@Composable
private fun NoteDetails(activity: MainActivity, note: Note, back: () -> Unit, edit: () -> Unit) {
    var export by remember { mutableStateOf(false) }
    if (export) Confirmation("PDF chứa nội dung và ảnh, không có mật khẩu. Tiếp tục?", "Chọn nơi lưu", { export = false }) {
        export = false
        activity.exportReport(note.id)
    }
    val photos by remember(note.id) { activity.notes.observePhotos(note.id) }.collectAsState(emptyList())
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var confirmTrash by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    if (confirmTrash) Confirmation("Chuyển ghi chú vào thùng rác?", "Chuyển", { confirmTrash = false }) {
        confirmTrash = false
        if (!busy) {
            busy = true
            scope.launch(Dispatchers.Main.immediate) {
                try {
                    if (activity.perform("Không chuyển được ghi chú") { activity.trash(note.id) }) back()
                } finally { busy = false }
            }
        }
    }

    Scaffold(topBar = {
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(start = 8.dp, top = 12.dp, end = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(color = colors.surfaceVariant) {
                IconButton(onClick = back) { NoteIcon(R.drawable.ic_back, "Quay lại") }
            }
            Row(Modifier.background(colors.surfaceVariant)) {
                IconButton(onClick = edit, enabled = !busy) { NoteIcon(R.drawable.ic_edit, "Sửa ghi chú") }
                IconButton(enabled = !busy, onClick = {
                    busy = true
                    scope.launch(Dispatchers.Main.immediate) {
                        try {
                            activity.perform("Không đổi được trạng thái ghim") {
                                activity.notes.updateNote(note.copy(isPinned = !note.isPinned), note.categories.map { it.id })
                            }
                        } finally { busy = false }
                    }
                }) {
                    NoteIcon(if (note.isPinned) R.drawable.ic_bookmark_filled else R.drawable.ic_bookmark,
                        if (note.isPinned) "Bỏ ghim" else "Ghim")
                }
                IconButton(onClick = { activity.shareNote(note.title, note.content) }) { NoteIcon(R.drawable.ic_share, "Chia sẻ") }
                IconButton(onClick = { confirmTrash = true }, enabled = !busy) { NoteIcon(R.drawable.ic_trash, "Chuyển vào thùng rác") }
            }
        }
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp)) {
            val date = remember(note.updatedAt) {
                java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault()).format(java.util.Date(note.updatedAt))
            }
            Text(date, style = MaterialTheme.typography.labelMedium, color = colors.tertiary)
            var alarm by remember(note.id) { mutableLongStateOf(NoteAlarm.time(activity,note.id)) }
            if (alarm > System.currentTimeMillis()) {
                TextButton(onClick = { NoteAlarm.cancel(activity,note.id); alarm = 0 }) {
                    Text("Hủy báo thức " + java.time.Instant.ofEpochMilli(alarm).atZone(java.time.ZoneId.systemDefault()).format(NoteAlarm.format))
                }
            }
            OutlinedButton(onClick = { export = true }, enabled = !busy) { Text("Xuất PDF có ảnh") }
            Spacer(Modifier.height(12.dp))
            Text(note.title.ifBlank { "Không tiêu đề" }, color = colors.tertiary, style = MaterialTheme.typography.titleLarge)
            if (note.categories.isNotEmpty()) Text(note.categories.joinToString(" · ") { it.name }, style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(16.dp))
            HorizontalDivider(color = colors.outline)
            Spacer(Modifier.height(8.dp))
            val progress = remember(note.content) { calculateChecklistProgress(note.content) }
            if (progress.total > 0) {
                LinearProgressIndicator(
                    progress = { progress.percentage },
                    modifier = Modifier.fillMaxWidth().height(6.dp),
                    color = colors.primary,
                    trackColor = colors.surfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Đã hoàn thành ${progress.completed}/${progress.total} (${(progress.percentage * 100).toInt()}%)",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.tertiary
                )
                Spacer(Modifier.height(8.dp))
            }
            Text(formatNote(note.content), style = MaterialTheme.typography.bodyLarge)
            photos.forEach { (id, jpeg) ->
                key(id) { NotePhotoPreview(jpeg) }
            }
        }
    }
}

private fun MainActivity.shareNote(title: String, content: String) {
    val intent = Intent(Intent.ACTION_SEND).setType("text/plain")
        .putExtra(Intent.EXTRA_TEXT, listOf(title, formatNote(content).text).filter { it.isNotBlank() }.joinToString("\n\n"))
    startActivity(Intent.createChooser(intent, "Chia sẻ ghi chú"))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Editor(activity: MainActivity, note: Note, categories: List<Category>, back: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val draftPhotos = viewModel { NotePhotoDraft() }
    val templateState = rememberSaveableStateHolder()
    val savedPhotos by remember(note.id) { activity.notes.observePhotos(note.id) }.collectAsState(emptyList())
    var cameraOpen by rememberSaveable { mutableStateOf(false) }
    var speechLanguageTag by rememberSaveable { mutableStateOf("vi-VN") }
    var speechLanguageExpanded by rememberSaveable { mutableStateOf(false) }

    var title by rememberSaveable(note.id) { mutableStateOf(note.title) }
    val initial = remember(note.id) { StyledBody.read(note.content) }
    var body by rememberSaveable(note.id, stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue(initial.text)) }
    var masks by rememberSaveable(note.id) { mutableStateOf(initial.masks) }
    var active by rememberSaveable(note.id) { mutableIntStateOf(0) }
    val styled = remember(body.text,masks) { StyledBody(body.text,masks) }
    fun updateBody(next: TextFieldValue) {
        if (body.text == next.text && body.selection != next.selection) {
            active = masks.getOrNull(if (next.selection.collapsed) next.selection.start-1 else next.selection.min)?.code ?: 0
        }
        // Multiple IME callbacks can arrive before Compose renders another frame.
        val updated = continueList(body, next)
        masks = StyledBody(body.text, masks).edit(body,updated,if (updated === next) active else 0)
        body = updated
    }
    val speechRecognizerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spokenText = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spokenText.isNullOrBlank()) {
                val currentText = body.text
                val cursor = body.selection.min.coerceIn(0, currentText.length)
                val prefix = if (currentText.isNotEmpty() && cursor > 0 && !currentText[cursor - 1].isWhitespace()) " " else ""
                val suffix = if (cursor < currentText.length && !currentText[cursor].isWhitespace()) " " else ""
                val newText = currentText.substring(0, cursor) + prefix + spokenText + suffix + currentText.substring(cursor)
                updateBody(TextFieldValue(newText, TextRange(cursor + prefix.length + spokenText.length + suffix.length)))
                activity.message("Đã thêm văn bản từ giọng nói")
            } else {
                activity.message("Không nhận diện được giọng nói")
            }
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            try {
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, speechLanguageTag)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, speechLanguageTag)
                }
                speechRecognizerLauncher.launch(intent)
            } catch (_: Exception) {
                activity.message("Thiết bị không hỗ trợ nhận diện giọng nói")
            }
        } else {
            activity.message("Cần cấp quyền ghi âm để sử dụng tính năng này")
        }
    }
    var color by rememberSaveable(note.id) { mutableStateOf(note.colorHex) }
    var pinned by rememberSaveable(note.id) { mutableStateOf(note.isPinned) }
    var selected by rememberSaveable(note.id) { mutableStateOf(ArrayList(note.categories.map { it.id })) }
    var busy by remember { mutableStateOf(false) }
    var discard by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val dirty = title != note.title || styled != initial || color != note.colorHex ||
        pinned != note.isPinned || selected.toSet() != note.categories.map { it.id }.toSet() ||
        draftPhotos.newPhotos.isNotEmpty() || draftPhotos.removed.isNotEmpty() || draftPhotos.edits.isNotEmpty()
    val pickedPhoto by activity.pickedNotePhoto
    LaunchedEffect(pickedPhoto) {
        val uri = pickedPhoto ?: return@LaunchedEffect
        busy = true
        try {
            draftPhotos.newPhotos.add(importNotePhoto(activity, uri))
            activity.pickedNotePhoto.value = null
        } catch (failure: CancellationException) {
            throw failure
        } catch (_: Exception) {
            activity.pickedNotePhoto.value = null
            activity.message("Không đọc được ảnh đã chọn")
        } finally {
            busy = false
        }
    }
    var editing by remember { mutableStateOf<Pair<Long?, ByteArray>?>(null) }
    val target = editing
    if (target != null) {
        AnnotatePhoto(target.second, { editing = null }) { bytes ->
            val id = target.first
            if (id != null) {
                draftPhotos.edits[id] = bytes
            } else {
                val index = draftPhotos.newPhotos.indexOf(target.second)
                if (index >= 0) draftPhotos.newPhotos[index] = bytes
            }
            editing = null
        }
        return
    }
    if (cameraOpen) {
        NoteCamera(activity, onClose = { cameraOpen = false }) {
            draftPhotos.newPhotos.add(it)
            cameraOpen = false
        }
        return
    }
    val leave: () -> Unit = { if (!busy) { if (dirty) discard = true else back() } }
    BackHandler(onBack = leave)
    if (discard) Confirmation("Bỏ thay đổi?", "Bỏ thay đổi", { discard = false }, back)

    Screen(if (note.id == 0L) "Ghi chú mới" else "Ghi chú", leave, actions = {
        Button(enabled = !busy && (title.isNotBlank() || body.text.isNotBlank() ||
            draftPhotos.newPhotos.isNotEmpty() || savedPhotos.any { it.first !in draftPhotos.removed }), onClick = {
            busy = true
            scope.launch(Dispatchers.Main.immediate) {
                try {
                    val draft = note.copy(title = title.trim(), content = if (styled == initial) note.content else styled.encode(), colorHex = color, isPinned = pinned, updatedAt = System.currentTimeMillis())
                    val ids = selected.filter { id -> categories.any { it.id == id } }
                    val savedId = activity.notes.saveWithPhotos(
                        draft.copy(createdAt = draft.createdAt.takeIf { it != 0L } ?: draft.updatedAt),
                        ids, draftPhotos.newPhotos.toList(), draftPhotos.removed.toList(), draftPhotos.edits.toMap()
                    )
                    val at = ReminderTime.detect(title+"\n"+body.text)?.atZone(java.time.ZoneId.systemDefault())?.toInstant()?.toEpochMilli()
                    val old = NoteAlarm.time(activity,savedId)
                    if (old != at) {
                        if (old > 0) {
                            NoteAlarm.cancel(activity,savedId)
                            activity.message("Đã hủy báo thức cũ vì lịch thay đổi")
                        }
                        if (at != null) activity.pendingReminder.value = savedId to at
                    }
                    back()
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    activity.message("Không lưu được ghi chú")
                } finally {
                    busy = false
                }
            }
        }) { Text("Lưu") }
    }) {
        Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val palette = MaterialTheme.colorScheme
            val paper = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent)
            TextField(title, { title = it }, Modifier.fillMaxWidth(), placeholder = {
                Text("Tiêu đề", style = MaterialTheme.typography.headlineLarge)
            }, textStyle = MaterialTheme.typography.headlineLarge, singleLine = true, colors = paper)
            val bodyFocus = remember { FocusRequester() }
            val keyboard = LocalSoftwareKeyboardController.current
            Row(
                modifier = Modifier.fillMaxWidth().background(palette.surfaceVariant, RoundedCornerShape(16.dp)).padding(horizontal = 10.dp).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                typeTools.forEachIndexed { index,label ->
                    val bit = 1 shl index
                    val enabled = active and bit != 0
                    FilterChip(selected = enabled, label = { Text(label) }, onClick = {
                        active = active xor bit
                        if (!body.selection.collapsed) {
                            val start = body.selection.min
                            val end = body.selection.max
                            val updated = masks.toCharArray()
                            for (i in start until end) {
                                val old = updated[i].code
                                updated[i] = (if (enabled) old and bit.inv() else old or bit).toChar()
                            }
                            masks = updated.concatToString()
                        }
                        bodyFocus.requestFocus()
                        keyboard?.show()
                    })
                }
            }
            val transformation = remember(styled) {
                val rendered = styled.display()
                VisualTransformation { input ->
                    TransformedText(if (input.text == rendered.text) rendered else input, OffsetMapping.Identity)
                }
            }
            TextField(body, ::updateBody, Modifier.fillMaxWidth().focusRequester(bodyFocus),
                placeholder = { Text("Nội dung ghi chú") }, colors = paper, textStyle = MaterialTheme.typography.bodyLarge,
                visualTransformation = transformation, minLines = 6)
            HorizontalDivider()
            Text("Mẫu ghi chú", style = MaterialTheme.typography.titleMedium)
            templateState.SaveableStateProvider(note.id) {
                TemplateBar(activity.templates, title, styled, note.id == 0L) { newTitle, value ->
                    title = newTitle
                    val cursor = value.text.indexOf('\n').takeIf { it >= 0 } ?: value.text.length
                    body = TextFieldValue(value.text, TextRange(cursor))
                    masks = value.masks
                    active = 0
                }
            }
            val visiblePhotos = savedPhotos.filter { it.first !in draftPhotos.removed }
            val assistantPhotos = visiblePhotos.map { (id, jpeg) -> draftPhotos.edits[id] ?: jpeg } + draftPhotos.newPhotos
            HorizontalDivider()
            Text("Ảnh đính kèm", style = MaterialTheme.typography.titleMedium)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(modifier = Modifier.weight(1f),
                enabled = !busy && visiblePhotos.size + draftPhotos.newPhotos.size < 5,
                onClick = { cameraOpen = true }
            ) { Text("Chụp ảnh") }
            OutlinedButton(modifier = Modifier.weight(1f),
                enabled = !busy && visiblePhotos.size + draftPhotos.newPhotos.size < 5,
                onClick = activity::pickNotePhoto
            ) { Text("Chọn ảnh") }
            }
            visiblePhotos.forEach { (id, original) ->
                val jpeg = draftPhotos.edits[id] ?: original
                key(id) {
                    NotePhotoPreview(jpeg)
                    OutlinedButton(enabled = !busy, onClick = { editing = id to jpeg }) { Text("Khoanh vùng và chú thích") }
                    TextButton(enabled = !busy, onClick = { draftPhotos.removed.add(id) }) { Text("Gỡ ảnh") }
                }
            }
            draftPhotos.newPhotos.forEach { jpeg ->
                key(jpeg) {
                    NotePhotoPreview(jpeg)
                    OutlinedButton(enabled = !busy, onClick = { editing = null to jpeg }) { Text("Khoanh vùng và chú thích") }
                    TextButton(enabled = !busy, onClick = { draftPhotos.newPhotos.remove(jpeg) }) { Text("Gỡ ảnh") }
                }
            }
            Text("Công cụ học tập", style = MaterialTheme.typography.titleMedium)
            LectureTool(assistantPhotos, !busy) { value ->
                val addition = (if (body.text.isBlank()) "" else "\n\n") + value
                masks += "\u0000".repeat(addition.length)
                body = TextFieldValue(body.text + addition, TextRange(body.text.length + addition.length))
                active = 0
            }
            AssistantTools(body.text, assistantPhotos, !busy) { value, replace ->
                val append = !replace && body.text.isNotBlank()
                val prefix = if (append) body.text + "\n\n" else ""
                val next = prefix + value
                masks = (if (append) masks else "") + "\u0000".repeat(next.length - if (append) body.text.length else 0)
                body = TextFieldValue(next, TextRange(next.length))
                active = 0
            }
            var voiceOpen by rememberSaveable { mutableStateOf(false) }
            var organizeOpen by rememberSaveable { mutableStateOf(false) }
            HorizontalDivider()
            EditorSection("Nhập bằng giọng nói", voiceOpen) { voiceOpen = !voiceOpen }
            if (voiceOpen) {
            ExposedDropdownMenuBox(
                expanded = speechLanguageExpanded,
                onExpandedChange = { speechLanguageExpanded = it },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = speechLanguages.firstOrNull { it.second == speechLanguageTag }?.first ?: "Tiếng Việt",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Ngôn ngữ nhận dạng") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = speechLanguageExpanded) },
                    modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = speechLanguageExpanded,
                    onDismissRequest = { speechLanguageExpanded = false }
                ) {
                    speechLanguages.forEach { (label, languageTag) ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            onClick = {
                                speechLanguageTag = languageTag
                                speechLanguageExpanded = false
                            }
                        )
                    }
                }
            }
            OutlinedButton(
                enabled = !busy,
                onClick = {
                    audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            ) { Text("Bắt đầu nói") }
            }
            HorizontalDivider()
            EditorSection("Màu, danh mục và ghim", organizeOpen) { organizeOpen = !organizeOpen }
            if (organizeOpen) {
            Text("Màu ghi chú", style = MaterialTheme.typography.titleSmall)
            var colorExpanded by remember { mutableStateOf(false) }
            val currentColorName = colorNames.getOrNull(noteColors.indexOf(color)) ?: "Vàng"
            ExposedDropdownMenuBox(
                expanded = colorExpanded,
                onExpandedChange = { colorExpanded = it },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = currentColorName,
                    onValueChange = {},
                    readOnly = true,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = colorExpanded) },
                    modifier = Modifier.menuAnchor().fillMaxWidth(),
                    leadingIcon = {
                        val parsedColor = runCatching { Color(AndroidColor.parseColor(color)) }.getOrDefault(Color.Yellow)
                        Box(
                            Modifier
                                .size(24.dp)
                                .background(parsedColor, CircleShape)
                        )
                    }
                )
                ExposedDropdownMenu(
                    expanded = colorExpanded,
                    onDismissRequest = { colorExpanded = false }
                ) {
                    noteColors.indices.forEach { index ->
                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    val itemColor = runCatching { Color(AndroidColor.parseColor(noteColors[index])) }.getOrDefault(Color.Yellow)
                                    Box(
                                        Modifier
                                            .size(20.dp)
                                            .background(itemColor, CircleShape)
                                    )
                                    Text(colorNames[index])
                                }
                            },
                            onClick = {
                                color = noteColors[index]
                                colorExpanded = false
                            }
                        )
                    }
                }
            }
            Text("Danh mục", style = MaterialTheme.typography.titleSmall)
            if (categories.isEmpty()) Text("Tạo danh mục từ menu trên trang chủ.")
            categories.forEach { category ->
                FilterChip(category.id in selected, {
                    selected = ArrayList(if (category.id in selected) selected - category.id else selected + category.id)
                }, label = { Text(category.name) })
            }
            FilterChip(pinned, { pinned = !pinned }, label = { Text("Ghim ghi chú") })
            }
            HorizontalDivider()
            if (title.isNotBlank() || body.text.isNotBlank()) TextButton(onClick = {
                val intent = Intent(Intent.ACTION_SEND).setType("text/plain")
                    .putExtra(Intent.EXTRA_TEXT, listOf(title, formatNote(styled.encode()).text).filter { it.isNotBlank() }.joinToString("\n\n"))
                activity.startActivity(Intent.createChooser(intent, "Chia sẻ ghi chú"))
            }) { Text("Chia sẻ") }
            if (note.id != 0L) TextButton(enabled = !busy, onClick = {
                busy = true
                scope.launch(Dispatchers.Main.immediate) {
                    try {
                        if (activity.perform("Không chuyển được ghi chú vào thùng rác") { activity.trash(note.id) }) back()
                    } finally {
                        busy = false
                    }
                }
            }) { Text("Chuyển vào thùng rác") }
        }
    }
}

@Composable
private fun EditorSection(label: String, open: Boolean, toggle: () -> Unit) {
    TextButton(onClick = toggle, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        Text(if (open) "Thu gọn" else "Mở")
    }
}

internal data class ChecklistProgress(val total: Int, val completed: Int) {
    val percentage: Float get() = if (total > 0) completed.toFloat() / total else 0f
}

internal fun calculateChecklistProgress(text: String): ChecklistProgress {
    var total = 0
    var completed = 0
    text.lineSequence().forEach { line ->
        val trimmed = line.trimStart()
        if (trimmed.startsWith("- [ ] ")) {
            total++
        } else if (trimmed.startsWith("- [x] ") || trimmed.startsWith("- [X] ")) {
            total++
            completed++
        }
    }
    return ChecklistProgress(total, completed)
}

internal class NotePhotoDraft : ViewModel() {
    val edits = androidx.compose.runtime.mutableStateMapOf<Long, ByteArray>()
    val newPhotos = mutableStateListOf<ByteArray>()
    val removed = mutableStateListOf<Long>()
}

internal enum class InlineStyle {
    BOLD, ITALIC, UNDERLINE, STRIKETHROUGH, MONOSPACE
}

internal fun markdownToAnnotatedString(text: String): androidx.compose.ui.text.AnnotatedString {
    val builder = androidx.compose.ui.text.AnnotatedString.Builder()
    val pattern = Regex("""\*\*([^\r\n]+?)\*\*|(?<![\p{L}\p{N}_])_([^_\r\n]+)_(?![\p{L}\p{N}_])|<u>([^\r\n]+?)<\/u>|~~([^\r\n]+?)~~|`([^`\r\n]+)`""")

    fun parseSegment(segment: String) {
        var offset = 0
        for (match in pattern.findAll(segment)) {
            builder.append(segment.substring(offset, match.range.first))
            val matchedGroupIndex = (1..5).firstOrNull { match.groups[it] != null } ?: 0
            val innerText = match.groupValues[matchedGroupIndex]

            val style = when (matchedGroupIndex) {
                1 -> androidx.compose.ui.text.SpanStyle(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                2 -> androidx.compose.ui.text.SpanStyle(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)
                3 -> androidx.compose.ui.text.SpanStyle(textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline)
                4 -> androidx.compose.ui.text.SpanStyle(textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough)
                5 -> androidx.compose.ui.text.SpanStyle(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
                else -> null
            }

            if (style != null) {
                val start = builder.length
                parseSegment(innerText)
                val end = builder.length
                builder.addStyle(style, start, end)
            } else {
                builder.append(match.value)
            }
            offset = match.range.last + 1
        }
        builder.append(segment.substring(offset))
    }

    parseSegment(text)
    return builder.toAnnotatedString()
}

internal fun annotatedStringToMarkdown(annotatedString: androidx.compose.ui.text.AnnotatedString): String {
    val text = annotatedString.text
    if (text.isEmpty()) return ""

    val len = text.length

    fun getStylesAtIndex(index: Int): Set<InlineStyle> {
        val styles = mutableSetOf<InlineStyle>()
        for (range in annotatedString.spanStyles) {
            if (index >= range.start && index < range.end) {
                val item = range.item
                if (item.fontWeight == androidx.compose.ui.text.font.FontWeight.Bold) styles.add(InlineStyle.BOLD)
                if (item.fontStyle == androidx.compose.ui.text.font.FontStyle.Italic) styles.add(InlineStyle.ITALIC)
                if (item.textDecoration?.contains(androidx.compose.ui.text.style.TextDecoration.Underline) == true) styles.add(InlineStyle.UNDERLINE)
                if (item.textDecoration?.contains(androidx.compose.ui.text.style.TextDecoration.LineThrough) == true) styles.add(InlineStyle.STRIKETHROUGH)
                if (item.fontFamily == androidx.compose.ui.text.font.FontFamily.Monospace) styles.add(InlineStyle.MONOSPACE)
            }
        }
        return styles
    }

    val sb = StringBuilder()
    val currentOpenStyles = mutableListOf<InlineStyle>()

    fun closeStyle(style: InlineStyle) {
        when (style) {
            InlineStyle.BOLD -> sb.append("**")
            InlineStyle.ITALIC -> sb.append("_")
            InlineStyle.UNDERLINE -> sb.append("</u>")
            InlineStyle.STRIKETHROUGH -> sb.append("~~")
            InlineStyle.MONOSPACE -> sb.append("`")
        }
    }

    fun openStyle(style: InlineStyle) {
        when (style) {
            InlineStyle.BOLD -> sb.append("**")
            InlineStyle.ITALIC -> sb.append("_")
            InlineStyle.UNDERLINE -> sb.append("<u>")
            InlineStyle.STRIKETHROUGH -> sb.append("~~")
            InlineStyle.MONOSPACE -> sb.append("`")
        }
    }

    for (i in 0 until len) {
        val nextStyles = getStylesAtIndex(i)

        var j = currentOpenStyles.size - 1
        while (j >= 0) {
            val style = currentOpenStyles[j]
            if (style !in nextStyles) {
                for (k in currentOpenStyles.size - 1 downTo j) {
                    closeStyle(currentOpenStyles[k])
                }
                val closed = currentOpenStyles.subList(j, currentOpenStyles.size).toList()
                currentOpenStyles.subList(j, currentOpenStyles.size).clear()
                for (styleToReopen in closed) {
                    if (styleToReopen != style && styleToReopen in nextStyles) {
                        openStyle(styleToReopen)
                        currentOpenStyles.add(styleToReopen)
                    }
                }
                break
            }
            j--
        }

        val desiredOrder = listOf(InlineStyle.UNDERLINE, InlineStyle.STRIKETHROUGH, InlineStyle.MONOSPACE, InlineStyle.BOLD, InlineStyle.ITALIC)
        for (style in desiredOrder) {
            if (style in nextStyles && style !in currentOpenStyles) {
                openStyle(style)
                currentOpenStyles.add(style)
            }
        }

        sb.append(text[i])
    }

    for (k in currentOpenStyles.size - 1 downTo 0) {
        closeStyle(currentOpenStyles[k])
    }

    return sb.toString()
}

internal fun getStylesFromAnnotatedString(annotatedString: androidx.compose.ui.text.AnnotatedString, index: Int): Set<InlineStyle> {
    val styles = mutableSetOf<InlineStyle>()
    for (range in annotatedString.spanStyles) {
        if (index >= range.start && index < range.end) {
            val item = range.item
            if (item.fontWeight == androidx.compose.ui.text.font.FontWeight.Bold) styles.add(InlineStyle.BOLD)
            if (item.fontStyle == androidx.compose.ui.text.font.FontStyle.Italic) styles.add(InlineStyle.ITALIC)
            if (item.textDecoration?.contains(androidx.compose.ui.text.style.TextDecoration.Underline) == true) styles.add(InlineStyle.UNDERLINE)
            if (item.textDecoration?.contains(androidx.compose.ui.text.style.TextDecoration.LineThrough) == true) styles.add(InlineStyle.STRIKETHROUGH)
            if (item.fontFamily == androidx.compose.ui.text.font.FontFamily.Monospace) styles.add(InlineStyle.MONOSPACE)
        }
    }
    return styles
}

internal fun toggleInlineStyleForSelection(
    value: TextFieldValue,
    style: InlineStyle
): TextFieldValue {
    val start = value.selection.min
    val end = value.selection.max
    val annotated = value.annotatedString

    if (start == end) return value

    val isStylePresentAcrossSelection = (start until end).all { i ->
        style in getStylesFromAnnotatedString(annotated, i)
    }

    val targetSpanStyle = when (style) {
        InlineStyle.BOLD -> androidx.compose.ui.text.SpanStyle(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
        InlineStyle.ITALIC -> androidx.compose.ui.text.SpanStyle(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)
        InlineStyle.UNDERLINE -> androidx.compose.ui.text.SpanStyle(textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline)
        InlineStyle.STRIKETHROUGH -> androidx.compose.ui.text.SpanStyle(textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough)
        InlineStyle.MONOSPACE -> androidx.compose.ui.text.SpanStyle(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
    }

    val newSpans = mutableListOf<androidx.compose.ui.text.AnnotatedString.Range<androidx.compose.ui.text.SpanStyle>>()

    for (range in annotated.spanStyles) {
        val rStart = range.start
        val rEnd = range.end
        val matchesTarget = when (style) {
            InlineStyle.BOLD -> range.item.fontWeight == androidx.compose.ui.text.font.FontWeight.Bold
            InlineStyle.ITALIC -> range.item.fontStyle == androidx.compose.ui.text.font.FontStyle.Italic
            InlineStyle.UNDERLINE -> range.item.textDecoration?.contains(androidx.compose.ui.text.style.TextDecoration.Underline) == true
            InlineStyle.STRIKETHROUGH -> range.item.textDecoration?.contains(androidx.compose.ui.text.style.TextDecoration.LineThrough) == true
            InlineStyle.MONOSPACE -> range.item.fontFamily == androidx.compose.ui.text.font.FontFamily.Monospace
        }

        if (!matchesTarget) {
            newSpans.add(range)
        } else {
            if (rEnd <= start || rStart >= end) {
                newSpans.add(range)
            } else {
                if (rStart < start) {
                    newSpans.add(androidx.compose.ui.text.AnnotatedString.Range(range.item, rStart, start))
                }
                if (rEnd > end) {
                    newSpans.add(androidx.compose.ui.text.AnnotatedString.Range(range.item, end, rEnd))
                }
            }
        }
    }

    if (!isStylePresentAcrossSelection) {
        newSpans.add(androidx.compose.ui.text.AnnotatedString.Range(targetSpanStyle, start, end))
    }

    val builder = androidx.compose.ui.text.AnnotatedString.Builder(annotated.text)
    newSpans.forEach { builder.addStyle(it.item, it.start, it.end) }
    return value.copy(annotatedString = builder.toAnnotatedString())
}

internal fun formatNote(text: String): androidx.compose.ui.text.AnnotatedString =
    androidx.compose.ui.text.buildAnnotatedString {
        val lines = text.split("\n")
        lines.forEachIndexed { lineIndex, line ->
            if (lineIndex > 0) append("\n")
            val trimmed = line.trimStart()
            val indent = line.takeWhile { it.isWhitespace() }
            append(indent)

            when {
                trimmed.startsWith("- [ ] ") -> {
                    pushStyle(androidx.compose.ui.text.SpanStyle(color = Color.Gray))
                    append("☐ ")
                    pop()
                    append(markdownToAnnotatedString(trimmed.removePrefix("- [ ] ")))
                }
                trimmed.startsWith("- [x] ") || trimmed.startsWith("- [X] ") -> {
                    pushStyle(androidx.compose.ui.text.SpanStyle(color = Color.Green, textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough))
                    append("☑ ")
                    pop()
                    val content = trimmed.removePrefix("- [x] ").removePrefix("- [X] ")
                    pushStyle(androidx.compose.ui.text.SpanStyle(textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough))
                    append(StyledBody.read(content).display())
                    pop()
                }
                trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                    pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = Color.Gray))
                    append("• ")
                    pop()
                    append(markdownToAnnotatedString(trimmed.removePrefix("- ").removePrefix("* ")))
                }
                trimmed.matches(Regex("""^\d+\.\s+.*""")) -> {
                    val match = Regex("""^(\d+\.\s+)""").find(trimmed)
                    if (match != null) {
                        pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold))
                        append(match.value)
                        pop()
                        append(markdownToAnnotatedString(trimmed.removePrefix(match.value)))
                    } else {
                        append(markdownToAnnotatedString(trimmed))
                    }
                }
                else -> append(StyledBody.read(trimmed).display())
            }
        }
    }

private fun MainActivity.message(text: String) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()

private suspend fun MainActivity.perform(failure: String, action: suspend () -> Unit): Boolean = try {
    action()
    true
} catch (error: CancellationException) {
    throw error
} catch (_: Exception) {
    message(failure)
    false
}

@Composable
private fun Confirmation(title: String, action: String, dismiss: () -> Unit, accept: () -> Unit) {
    AlertDialog(
        onDismissRequest = dismiss, title = { Text(title) },
        dismissButton = { TextButton(onClick = dismiss) { Text("Hủy") } },
        confirmButton = { TextButton(onClick = accept) { Text(action) } }
    )
}

@Composable
private fun Categories(activity: MainActivity, categories: List<Category>, back: () -> Unit) {
    val scope = rememberCoroutineScope()
    var editing by remember { mutableStateOf<Category?>(null) }
    var deleting by remember { mutableStateOf<Category?>(null) }
    var busy by remember { mutableStateOf(false) }
    Screen("Danh mục", back, floatingAction = {
        ExtendedFloatingActionButton(onClick = { editing = Category(name = "") }) { Text("+ Danh mục") }
    }) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 88.dp)) {
            if (categories.isEmpty()) Text("Chưa có danh mục")
            categories.forEach { category ->
                ListItem(headlineContent = { Text(category.name) }, trailingContent = {
                    Row {
                        TextButton(onClick = { editing = category }) { Text("Sửa") }
                        TextButton(onClick = { deleting = category }) { Text("Xóa") }
                    }
                })
                HorizontalDivider()
            }
        }
    }
    editing?.let { category ->
        var name by remember(category) { mutableStateOf(category.name) }
        val duplicate = categories.any { it.id != category.id && it.name.equals(name.trim(), ignoreCase = true) }
        AlertDialog(
            onDismissRequest = { if (!busy) editing = null }, title = { Text("Tên danh mục") },
            text = {
                OutlinedTextField(name, { name = it }, singleLine = true, isError = duplicate,
                    supportingText = { if (duplicate) Text("Tên danh mục đã tồn tại") })
            },
            dismissButton = { TextButton(enabled = !busy, onClick = { editing = null }) { Text("Hủy") } },
            confirmButton = {
                TextButton(enabled = !busy && name.isNotBlank() && !duplicate, onClick = {
                    busy = true
                    scope.launch(Dispatchers.Main.immediate) {
                        try {
                            if (activity.perform("Không lưu được danh mục") {
                                val updated = category.copy(name = name.trim())
                                if (category.id == 0L) activity.categories.insertCategory(updated)
                                else activity.categories.updateCategory(updated)
                            }) editing = null
                        } finally {
                            busy = false
                        }
                    }
                }) { Text("Lưu") }
            }
        )
    }
    deleting?.let { category ->
        Confirmation("Xóa danh mục ${category.name}?", "Xóa", { deleting = null }) {
            deleting = null
            scope.launch(Dispatchers.Main.immediate) { activity.perform("Không xóa được danh mục") { activity.categories.deleteCategory(category) } }
        }
    }
}

@Composable
private fun Trash(activity: MainActivity, back: () -> Unit) {
    val notes by remember { activity.notes.getTrashedNotes() }.collectAsState(emptyList())
    val scope = rememberCoroutineScope()
    var deleteId by remember { mutableStateOf<Long?>(null) }
    Screen("Thùng rác", back, actions = {
        TextButton(enabled = notes.isNotEmpty(), onClick = { deleteId = 0 }) { Text("Dọn sạch") }
    }) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            if (notes.isEmpty()) Text("Thùng rác trống")
            notes.forEach { note ->
                ListItem(headlineContent = { Text(note.title.ifBlank { "Không tiêu đề" }) }, supportingContent = {
                    Text(formatNote(note.content), maxLines = 2, overflow = TextOverflow.Ellipsis)
                })
                Row {
                    TextButton(
                        modifier = Modifier.semantics { contentDescription = "Khôi phục ghi chú ${note.title}" },
                        onClick = {
                            scope.launch(Dispatchers.Main.immediate) { activity.perform("Không khôi phục được ghi chú") { activity.notes.restoreNote(note.id) } }
                        }
                    ) { Text("Khôi phục") }
                    TextButton(onClick = { deleteId = note.id }) { Text("Xóa vĩnh viễn") }
                }
                HorizontalDivider()
            }
        }
    }
    deleteId?.let { id ->
        Confirmation(if (id == 0L) "Xóa vĩnh viễn mọi ghi chú trong thùng rác?" else "Xóa vĩnh viễn ghi chú này?",
            "Xóa vĩnh viễn", { deleteId = null }) {
            deleteId = null
            scope.launch(Dispatchers.Main.immediate) {
                activity.perform("Không xóa được ghi chú") {
                    if (id == 0L) activity.notes.emptyTrash() else activity.notes.deleteNotePermanently(id)
                }
            }
        }
    }
}

@Composable
private fun Settings(activity: MainActivity, theme: String, biometricAvailable: Boolean, setTheme: (String) -> Unit, back: () -> Unit) {
    var hasPin by remember { mutableStateOf(activity.crypto.isAppLockEnabled()) }
    var biometric by remember { mutableStateOf(activity.crypto.isBiometricLockEnabled()) }
    var changePin by remember { mutableStateOf(false) }
    Screen("Cài đặt", back) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Giao diện", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Hệ thống", "Sáng", "Tối").forEach {
                    FilterChip(theme == it, { setTheme(it) }, label = { Text(it) })
                }
            }
            HorizontalDivider()
            Text("Khóa ứng dụng", style = MaterialTheme.typography.titleMedium)
            OutlinedButton(onClick = { changePin = true }) { Text(if (hasPin) "Đổi PIN" else "Thiết lập PIN") }
            ListItem(headlineContent = { Text("Mở khóa sinh trắc học") }, supportingContent = {
                if (!biometricAvailable) Text("Thiết bị chưa hỗ trợ hoặc chưa đăng ký xác thực")
                else if (!hasPin) Text("Thiết lập PIN trước khi bật")
            }, trailingContent = {
                Switch(biometric, {
                    activity.crypto.setBiometricLockEnabled(it)
                    biometric = it
                }, enabled = hasPin && biometricAvailable)
            })
            if (hasPin) TextButton(onClick = { activity.security.lockApp() }) { Text("Khóa ngay") }
            HorizontalDivider()
            BackupSettings(activity)
            HorizontalDivider()
            Text("Giới thiệu", style = MaterialTheme.typography.titleMedium)
            Text("SafeNote · Phiên bản 1.0")
            Text("Sổ ghi chú cá nhân có danh mục, tìm kiếm, ghim và khóa ứng dụng.")
        }
    }
    if (changePin) {
        var current by remember { mutableStateOf("") }
        var next by remember { mutableStateOf("") }
        var confirmation by remember { mutableStateOf("") }
        var error by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { changePin = false },
            title = { Text(if (hasPin) "Đổi PIN" else "Thiết lập PIN") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (hasPin) PinField(current, "PIN hiện tại") { current = it }
                    PinField(next, "PIN mới (4–8 chữ số)") { next = it }
                    PinField(confirmation, "Nhập lại PIN mới") { confirmation = it }
                    if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { changePin = false }) { Text("Hủy") } },
            confirmButton = {
                TextButton(enabled = next.length >= 4, onClick = {
                    when {
                        hasPin && !activity.crypto.verifyPin(current) -> error = "PIN hiện tại không đúng"
                        next != confirmation -> error = "Hai PIN mới không khớp"
                        else -> {
                            activity.security.setupPin(next)
                            hasPin = true
                            changePin = false
                        }
                    }
                }) { Text("Lưu PIN") }
            }
        )
    }
}

@Composable
private fun BackupSettings(activity: MainActivity) {
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    val document by activity.backupDocument
    Text("Sao lưu dữ liệu", style = MaterialTheme.typography.titleMedium)
    OutlinedButton(enabled = !busy, onClick = { activity.pickBackup(false) }) { Text("Tạo bản sao lưu") }
    OutlinedButton(enabled = !busy, onClick = { activity.pickBackup(true) }) { Text("Khôi phục từ tệp") }
    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())

    document?.let { (uri, restore) ->
        var password by remember(uri) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { activity.backupDocument.value = null },
            title = { Text(if (restore) "Khôi phục ghi chú" else "Mã hóa bản sao lưu") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (restore) "Thao tác này thay thế toàn bộ ghi chú và danh mục hiện tại, kể cả thùng rác."
                        else "Đặt mật khẩu ít nhất 12 ký tự. Bạn cần mật khẩu này khi khôi phục.")
                    OutlinedTextField(
                        password, { password = it }, label = { Text("Mật khẩu bản sao lưu") },
                        singleLine = true, visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { activity.backupDocument.value = null }) { Text("Hủy") }
            },
            confirmButton = {
                TextButton(enabled = password.length >= 12, onClick = {
                    val enteredPassword = password
                    activity.backupDocument.value = null
                    busy = true
                    scope.launch {
                        try {
                            val failure = if (restore) "Không thể khôi phục. Hãy kiểm tra tệp và mật khẩu."
                                else "Không thể ghi bản sao lưu"
                            if (activity.perform(failure) {
                                    if (restore) {
                                        activity.backup.restoreFrom(uri, enteredPassword)
                                        NoteAlarm.clear(activity)
                                    }
                                    else activity.backup.exportTo(uri, enteredPassword)
                                }) {
                                activity.message(if (restore) "Đã khôi phục dữ liệu" else "Đã tạo bản sao lưu")
                            }
                        } finally {
                            busy = false
                        }
                    }
                }) { Text(if (restore) "Thay thế dữ liệu" else "Lưu bản sao") }
            }
        )
    }
}
