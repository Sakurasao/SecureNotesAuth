package com.example.securenotesauth

import android.app.KeyguardManager
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.securenotesauth.ui.NotesScreen
import com.example.securenotesauth.ui.NotesViewModel
import com.example.securenotesauth.ui.theme.SecureNotesAuthTheme

class MainActivity : ComponentActivity() {
    private val vm: NotesViewModel by viewModels()
    private var locked by mutableStateOf(true)
    private val unlock = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (it.resultCode == RESULT_OK) locked = false
    }

    // Kunci layar HP (PIN/sidik jari) diminta tiap aplikasi dibuka lagi
    @Suppress("DEPRECATION")
    private fun askUnlock() {
        val km = getSystemService(KeyguardManager::class.java)
        if (km.isDeviceSecure) unlock.launch(km.createConfirmDeviceCredentialIntent("Catatanku", "Buka kunci catatan"))
        else locked = false
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        setContent {
            SecureNotesAuthTheme {
                Surface(Modifier.fillMaxSize()) {
                    if (locked && vm.loggedIn) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Button(onClick = { askUnlock() }) { Text("Buka kunci") }
                    } else NotesScreen(vm)
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) locked = true
    }
}
