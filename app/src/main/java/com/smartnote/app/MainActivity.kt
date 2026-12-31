package com.smartnote.app

import android.os.Bundle
import android.net.Uri
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableStateOf
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.smartnote.app.ui.writeReport
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import com.smartnote.app.domain.repository.CategoryRepository
import com.smartnote.app.domain.repository.NoteRepository
import com.smartnote.app.data.local.database.NoteBackup
import com.smartnote.app.security.BiometricAuthManager
import com.smartnote.app.security.CryptoManager
import com.smartnote.app.security.SecurityManager
import com.smartnote.app.ui.SafeNote
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    @Inject lateinit var notes: NoteRepository
    @Inject lateinit var templates: com.smartnote.app.data.local.dao.TemplateDao
    @Inject lateinit var categories: CategoryRepository
    @Inject lateinit var security: SecurityManager
    @Inject lateinit var crypto: CryptoManager
    @Inject lateinit var biometrics: BiometricAuthManager
    @Inject lateinit var backup: NoteBackup

    val backupDocument = mutableStateOf<Pair<Uri, Boolean>?>(null)
    val pendingReminder = mutableStateOf<Pair<Long,Long>?>(null)
    suspend fun trash(id: Long) {
        notes.moveNoteToTrash(id)
        NoteAlarm.cancel(this,id)
    }
    val pickedNotePhoto = mutableStateOf<Uri?>(null)
    private var reportId = 0L
    private val reportPicker = registerForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        val id = reportId
        reportId = 0L
        if (uri != null && id != 0L) lifecycleScope.launch {
            security.isUnlocked.first { it }
            val result = try {
                withContext(Dispatchers.IO) {
                    val note = checkNotNull(notes.getNoteById(id).first())
                    val photos = notes.observePhotos(id).first()
                    checkNotNull(contentResolver.openOutputStream(uri)).use { out ->
                        writeReport(out, note, photos.map { it.second })
                    }
                }
                "Đã xuất PDF"
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                "Xuất PDF thất bại. Hãy kiểm tra nơi lưu."
            }
            android.widget.Toast.makeText(this@MainActivity, result, android.widget.Toast.LENGTH_LONG).show()
        }
    }

    fun exportReport(id: Long) {
        reportId = id
        reportPicker.launch("SafeNote-$id.pdf")
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putLong("reportId", reportId)
        pendingReminder.value?.let { outState.putLongArray("alarm", longArrayOf(it.first,it.second)) }
        super.onSaveInstanceState(outState)
    }
    private val notePhotoPicker = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) {
        pickedNotePhoto.value = it
    }

    fun pickNotePhoto() {
        notePhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }
    private val createBackup = registerForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) {
        if (it != null) backupDocument.value = it to false
    }
    private val openBackup = registerForActivityResult(ActivityResultContracts.GetContent()) {
        if (it != null) backupDocument.value = it to true
    }

    fun pickBackup(restore: Boolean) {
        if (restore) openBackup.launch("*/*")
        else createBackup.launch("SafeNote.safenote")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.Theme_SafeNote)
        super.onCreate(savedInstanceState)
        savedInstanceState?.getLongArray("alarm")?.let { pendingReminder.value = it[0] to it[1] }
        reportId = savedInstanceState?.getLong("reportId") ?: 0L
        if (BuildConfig.BUILD_TYPE != "demo") {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        enableEdgeToEdge()
        setContent { SafeNote(this) }
    }

    override fun onStart() {
        super.onStart()
        security.onAppForegrounded()
    }

    override fun onStop() {
        if (!isChangingConfigurations) security.onAppBackgrounded()
        super.onStop()
    }
}
