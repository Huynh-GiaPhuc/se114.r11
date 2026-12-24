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
    @Inject lateinit var categories: CategoryRepository
    @Inject lateinit var security: SecurityManager
    @Inject lateinit var crypto: CryptoManager
    @Inject lateinit var biometrics: BiometricAuthManager
    @Inject lateinit var backup: NoteBackup

    val backupDocument = mutableStateOf<Pair<Uri, Boolean>?>(null)
    val pickedNotePhoto = mutableStateOf<Uri?>(null)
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
