package com.livingbuddy.launcher

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class LauncherActivity : ComponentActivity() {
    private val vm: LauncherViewModel by viewModels()
    private var crashTrace by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        CrashGuard.install(this)
        super.onCreate(savedInstanceState)
        crashTrace = CrashGuard.pending(this)
        enableEdgeToEdge()
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                // A launcher never closes; Back just dismisses overlays.
                when {
                    vm.panelOpen -> vm.panelOpen = false
                    vm.chatTarget != null -> vm.chatTarget = null
                    vm.menuTarget != null -> vm.menuTarget = null
                }
            }
        })
        setContent {
            val dark = isSystemInDarkTheme()
            MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
                val trace = crashTrace ?: vm.errorTrace
                if (trace != null) {
                    CrashScreen(
                        trace = trace,
                        onCopy = {
                            val cm = getSystemService(ClipboardManager::class.java)
                            cm?.setPrimaryClip(ClipData.newPlainText("Living Buddy log", trace))
                            Toast.makeText(this, "Log copy à¤à¤¾à¤²à¤¾", Toast.LENGTH_SHORT).show()
                        },
                        onShare = {
                            val i = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, trace)
                            startActivity(Intent.createChooser(i, "Share log"))
                        },
                        onStartAnyway = { dismissError() },
                        onSafeMode = { vm.settings.enabled.set(false); dismissError() },
                        onHomeSettings = {
                            try { startActivity(Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                            catch (e: Exception) { startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                        },
                    )
                } else {
                    LauncherScreen(vm)
                }
            }
        }
    }

    private fun dismissError() {
        CrashGuard.clear(this)
        crashTrace = null
        vm.errorTrace = null
    }

    override fun onResume() {
        super.onResume()
        vm.refreshApps()
        vm.updateHomeVisible(true)      // buddies appear / resume
    }

    override fun onPause() {
        vm.updateHomeVisible(false)     // buddies disappear, render loop stops, speech stops
        super.onPause()
    }
}
