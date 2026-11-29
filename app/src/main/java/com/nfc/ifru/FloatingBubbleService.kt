package com.nfc.ifru

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import androidx.activity.setViewTreeOnBackPressedDispatcherOwner
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner

class FloatingBubbleService : Service() {
    private lateinit var windowManager: WindowManager
    private val owners = OverlayLifecycleOwner()
    private var bubbleView: View? = null
    private var bubbleParams: WindowManager.LayoutParams? = null
    private var windowView: View? = null
    private var windowParams: WindowManager.LayoutParams? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification())
        if (!android.provider.Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        addBubble()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_OPEN) openWindow()
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        hideWindow()
        bubbleView?.let { runCatching { windowManager.removeView(it) } }
        bubbleView = null
        owners.destroy()
        super.onDestroy()
    }

    private fun addBubble() {
        val size = dp(64)
        val params = WindowManager.LayoutParams(
            size,
            size,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 16
            y = dp(160)
        }

        val view = ComposeView(this).apply {
            attachOwners(this)
            background = null
            setContent {
                NfcIfruTheme {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .background(Color(0xCC0A84FF), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "N",
                            color = Color(0xFFE6F6FF),
                            style = MaterialTheme.typography.headlineMedium,
                        )
                    }
                }
            }
        }

        var startX = 0f
        var startY = 0f
        var startParamX = 0
        var startParamY = 0
        var moved = false
        view.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = event.rawX
                    startY = event.rawY
                    startParamX = params.x
                    startParamY = params.y
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - startX).toInt()
                    val dy = (event.rawY - startY).toInt()
                    if (kotlin.math.abs(dx) > 8 || kotlin.math.abs(dy) > 8) moved = true
                    params.x = startParamX + dx
                    params.y = startParamY + dy
                    runCatching { windowManager.updateViewLayout(view, params) }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) openWindow()
                    true
                }
                else -> true
            }
        }

        bubbleParams = params
        bubbleView = view
        runCatching { windowManager.addView(view, params) }
    }

    private fun openWindow() {
        if (windowView != null) return
        val metrics = resources.displayMetrics
        val width = (metrics.widthPixels * 0.94).toInt().coerceAtMost(dp(460))
        val height = (metrics.heightPixels * 0.78).toInt()
        val params = WindowManager.LayoutParams(
            width,
            height,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            0,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (metrics.widthPixels - width) / 2
            y = (metrics.heightPixels - height) / 2
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE or
                WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN
        }

        val view = ComposeView(this).apply {
            attachOwners(this)
            background = null
            isFocusable = true
            setContent {
                NfcIfruRoot(
                    onClose = { hideWindow() },
                    onMinimize = { hideWindow() },
                )
            }
        }

        windowParams = params
        windowView = view
        runCatching { windowManager.addView(view, params) }
        installFocusAndClipboard(view, params)
    }

    private fun installFocusAndClipboard(view: View, params: WindowManager.LayoutParams) {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val inputMethod = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager

        AppState.ensureFocus = { view.requestFocus() }
        AppState.readClipboard = {
            view.requestFocus()
            try {
                clipboard.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
            } catch (e: Exception) {
                ""
            }
        }
        AppState.copyToClipboard = { text ->
            clipboard.setPrimaryClip(ClipData.newPlainText("NFC.IFRU reply", text))
            AppState.toast = "Copied"
        }
        AppState.focusInput = {
            params.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE or
                WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE
            runCatching { windowManager.updateViewLayout(view, params) }
            view.requestFocus()
            view.post {
                runCatching {
                    inputMethod.showSoftInput(
                        view.findFocus() ?: view,
                        InputMethodManager.SHOW_IMPLICIT,
                    )
                }
            }
        }
    }

    private fun hideWindow() {
        AppState.focusInput = null
        AppState.ensureFocus = null
        AppState.readClipboard = null
        AppState.copyToClipboard = null
        windowView?.let { runCatching { windowManager.removeView(it) } }
        windowView = null
        windowParams = null
    }

    private fun attachOwners(view: ComposeView) {
        view.setViewTreeLifecycleOwner(owners)
        view.setViewTreeViewModelStoreOwner(owners)
        view.setViewTreeSavedStateRegistryOwner(owners)
        view.setViewTreeOnBackPressedDispatcherOwner(owners)
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun createNotificationChannel() {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        )
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val pendingIntent = android.app.PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText(getString(R.string.notification_text))
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    companion object {
        const val ACTION_OPEN = "com.nfc.ifru.OPEN_WINDOW"
        private const val CHANNEL_ID = "nfc_ifru_floating"
        private const val NOTIFICATION_ID = 1001
    }
}
