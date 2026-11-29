package com.nfc.ifru

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {
    private var needsOverlay by mutableStateOf(true)
    private var started by mutableStateOf(false)

    private val requestNotifications = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { checkPermissions() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NfcIfruTheme {
                LauncherScreen(
                    needsOverlay = needsOverlay,
                    started = started,
                    onOverlaySettings = {
                        startActivity(
                            Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:$packageName"),
                            ),
                        )
                    },
                    onStart = { startAssistant() },
                    onOpenWindow = {
                        val intent = Intent(this, FloatingBubbleService::class.java).apply {
                            action = FloatingBubbleService.ACTION_OPEN
                        }
                        ContextCompat.startForegroundService(this, intent)
                    },
                    onBatterySettings = {
                        try {
                            startActivity(
                                Intent(
                                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                    Uri.parse("package:$packageName"),
                                ),
                            )
                        } catch (e: Exception) {
                            // Some skins do not expose this page; README explains the manual path.
                        }
                    },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        checkPermissions()
    }

    private fun checkPermissions() {
        if (!Settings.canDrawOverlays(this)) {
            needsOverlay = true
            started = false
            return
        }
        needsOverlay = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
            return
        }
        startAssistant()
    }

    private fun startAssistant() {
        if (!Settings.canDrawOverlays(this)) return
        ContextCompat.startForegroundService(this, Intent(this, FloatingBubbleService::class.java))
        started = true
    }
}

@Composable
private fun LauncherScreen(
    needsOverlay: Boolean,
    started: Boolean,
    onOverlaySettings: () -> Unit,
    onStart: () -> Unit,
    onOpenWindow: () -> Unit,
    onBatterySettings: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("NFC.IFRU", style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary)
        Text(
            if (needsOverlay) "Display over other apps permission is required."
            else if (started) "The floating bubble is active. Tap it to open the assistant."
            else "Ready to start.",
        )
        if (needsOverlay) Button(onClick = onOverlaySettings) { Text("Open overlay settings") }
        Button(onClick = onStart, enabled = !needsOverlay) { Text("Start assistant") }
        Button(onClick = onOpenWindow, enabled = !needsOverlay) { Text("Open floating window") }
        Button(onClick = onBatterySettings) { Text("Ignore battery optimization") }
        Text(
            "On Funtouch OS, also enable Auto-start for NFC.IFRU in Settings > Apps > " +
                "Permissions / Auto-start, and exclude it from battery saving.",
            style = MaterialTheme.typography.bodySmall,
        )
    }
}
