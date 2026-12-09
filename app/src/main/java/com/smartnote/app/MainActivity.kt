package com.smartnote.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import com.smartnote.app.domain.repository.CategoryRepository
import com.smartnote.app.domain.repository.NoteRepository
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

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.Theme_SafeNote)
        super.onCreate(savedInstanceState)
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
