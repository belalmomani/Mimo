package com.mimo.companion

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.view.MotionEvent
import android.view.WindowManager
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import androidx.compose.ui.platform.ComposeView
import com.mimo.companion.ui.FloatingOverlay

class FloatingService : Service(), LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    override val lifecycle: Lifecycle get() = lifecycleRegistry

    private val _viewModelStore = ViewModelStore()
    override val viewModelStore: ViewModelStore get() = _viewModelStore

    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    override val savedStateRegistry: SavedStateRegistry get() = savedStateRegistryController.savedStateRegistry

    private var composeView: ComposeView? = null

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.currentState = Lifecycle.State.CREATED
        Graph.init(this)
        Graph.isServiceRunning = true
        startForeground(1, buildNotification())
        showOverlay()
        lifecycleRegistry.currentState = Lifecycle.State.RESUMED
    }

    private fun showOverlay() {
        val params = Graph.defaultLayoutParams()
        Graph.restorePosition(params)
        Graph.layoutParams = params

        val view = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@FloatingService)
            setViewTreeViewModelStoreOwner(this@FloatingService)
            setViewTreeSavedStateRegistryOwner(this@FloatingService)
            setContent {
                val bubbleText by Graph.bubbleText
                val isBubbleVisible by Graph.isBubbleVisible
                val activeShapeId by Graph.storeRepo.activeShapeId.collectAsState()
                val expression by Graph.characterExpression
                val sizeDp by Graph.charSizeDp
                val alpha by Graph.charAlpha
                val hiddenManual by Graph.manuallyHidden
                val hiddenAuto by Graph.autoHidden
                if (!hiddenManual && !hiddenAuto) {
                    FloatingOverlay(
                        bubbleText = bubbleText,
                        isBubbleVisible = isBubbleVisible,
                        activeShapeId = activeShapeId,
                        expression = expression,
                        sizeDp = sizeDp,
                        alpha = alpha,
                        onLongPress = { Graph.hideFor(30) },
                        onTap = { Graph.onTapped() }
                    )
                }
            }
        }

        // ── سحب سلس: لا نحدّث النافذة إلا بعد تجاوز حد اللمس، ونحفظ الموضع عند الإفلات ──
        val slop = android.view.ViewConfiguration.get(this).scaledTouchSlop
        var downX = 0f; var downY = 0f; var startX = 0; var startY = 0; var dragging = false
        view.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX; downY = event.rawY
                    startX = params.x; startY = params.y; dragging = false
                    false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downX
                    val dy = event.rawY - downY
                    if (!dragging && (kotlin.math.abs(dx) > slop || kotlin.math.abs(dy) > slop)) dragging = true
                    if (dragging) {
                        params.x = startX + dx.toInt()
                        params.y = startY + dy.toInt()
                        Graph.windowManager.updateViewLayout(view, params)
                        true
                    } else false
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (dragging) {
                        Graph.savePosition(params.x, params.y)
                        Graph.snapToEdge(view, params)
                        dragging = false
                        true
                    } else false
                }
                else -> false
            }
        }

        composeView = view
        Graph.windowManager.addView(view, params)
    }

    private fun buildNotification(): Notification {
        val channelId = "mimo_floating"
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel(channelId, "Mimo يعمل في الخلفية", NotificationManager.IMPORTANCE_LOW)
        )
        return android.app.Notification.Builder(this, channelId)
            .setContentTitle("Mimo نشط")
            .setContentText("اضغط لفتح الإعدادات")
            .setSmallIcon(R.mipmap.ic_launcher)
            .build()
    }

    override fun onDestroy() {
        super.onDestroy()
        Graph.isServiceRunning = false
        composeView?.let { Graph.windowManager.removeView(it) }
        lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
        _viewModelStore.clear()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
