package com.deliverynotes.app.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import com.deliverynotes.app.R
import com.deliverynotes.app.ui.BriefActivity
import com.deliverynotes.app.ui.MainActivity
import kotlin.math.abs

/**
 * Foreground service that draws a draggable, semi-transparent button on top of
 * every app. Tapping it opens [BriefActivity], which reads the current location
 * and shows / saves the note for here.
 */
class OverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private var buttonView: View? = null
    private lateinit var layoutParams: WindowManager.LayoutParams

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        startAsForeground()
        addButton()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    private fun startAsForeground() {
        val channelId = "overlay"
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(
                    channelId,
                    getString(R.string.overlay_channel_name),
                    NotificationManager.IMPORTANCE_LOW,
                ),
            )
        }
        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val notification: Notification = Notification.Builder(this, channelId)
            .setContentTitle(getString(R.string.overlay_running_title))
            .setContentText(getString(R.string.overlay_running_text))
            .setSmallIcon(R.drawable.ic_note)
            .setContentIntent(openApp)
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun addButton() {
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        val button = ImageView(this).apply {
            setImageResource(R.drawable.ic_note)
            setBackgroundResource(R.drawable.bg_overlay_button)
            alpha = 0.6f // semi-transparent so it doesn't block the map underneath
            val pad = (12 * resources.displayMetrics.density).toInt()
            setPadding(pad, pad, pad, pad)
        }

        val type =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            }

        layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 24
            y = 300
        }

        button.setOnTouchListener(DragClickListener())
        windowManager.addView(button, layoutParams)
        buttonView = button
    }

    /** Distinguishes a tap (open briefing) from a drag (reposition the button). */
    private inner class DragClickListener : View.OnTouchListener {
        private var initialX = 0
        private var initialY = 0
        private var touchX = 0f
        private var touchY = 0f

        override fun onTouch(view: View, event: MotionEvent): Boolean {
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = layoutParams.x
                    initialY = layoutParams.y
                    touchX = event.rawX
                    touchY = event.rawY
                    view.animate().alpha(0.9f).setDuration(80).start()
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    layoutParams.x = initialX + (event.rawX - touchX).toInt()
                    layoutParams.y = initialY + (event.rawY - touchY).toInt()
                    windowManager.updateViewLayout(view, layoutParams)
                    return true
                }
                MotionEvent.ACTION_UP -> {
                    view.animate().alpha(0.6f).setDuration(120).start()
                    val moved = abs(event.rawX - touchX) + abs(event.rawY - touchY)
                    if (moved < CLICK_SLOP) onButtonTapped()
                    return true
                }
            }
            return false
        }
    }

    private fun onButtonTapped() {
        startActivity(
            Intent(this, BriefActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        )
    }

    override fun onDestroy() {
        super.onDestroy()
        buttonView?.let { runCatching { windowManager.removeView(it) } }
        buttonView = null
    }

    companion object {
        private const val NOTIFICATION_ID = 42
        private const val CLICK_SLOP = 16f

        fun start(context: android.content.Context) {
            val intent = Intent(context, OverlayService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: android.content.Context) {
            context.stopService(Intent(context, OverlayService::class.java))
        }
    }
}
