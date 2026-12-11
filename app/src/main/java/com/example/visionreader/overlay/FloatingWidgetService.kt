package com.example.visionreader.overlay

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.*
import android.widget.ImageButton
import android.widget.TextView
import com.example.visionreader.*
import com.example.visionreader.accessibility.TapToReadAccessibilityService

class FloatingWidgetService : Service() {
    private lateinit var wm: WindowManager
    private lateinit var root: View
    private lateinit var bubble: TextView
    private lateinit var radial: View

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        root = LayoutInflater.from(this).inflate(com.example.visionreader.R.layout.overlay_widget, null)
        bubble = root.findViewById(com.example.visionreader.R.id.bubble)
        radial = root.findViewById(com.example.visionreader.R.id.radial)

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else WindowManager.LayoutParams.TYPE_PHONE
        val params = WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            type, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT)
        params.gravity = Gravity.TOP or Gravity.START
        params.x = -16
        params.y = 220
        wm.addView(root, params)

        fun refresh() {
            val on = TapToReadAccessibilityService.enabled == true
            root.findViewById<TextView>(com.example.visionreader.R.id.tvStatus).text = if (on) "Tap: ON" else "Tap: OFF"
        }
        fun show(show: Boolean) { radial.visibility = if (show) View.VISIBLE else View.GONE; refresh() }

        bubble.setOnClickListener { show(radial.visibility != View.VISIBLE) }

        root.findViewById<ImageButton>(com.example.visionreader.R.id.btnToggle).setOnClickListener {
            TapToReadAccessibilityService.enabled = !(TapToReadAccessibilityService.enabled ?: true); refresh()
        }
        root.findViewById<ImageButton>(com.example.visionreader.R.id.btnReadPage).setOnClickListener { TapToReadAccessibilityService.get()?.readPage(); show(false) }
        root.findViewById<ImageButton>(com.example.visionreader.R.id.btnPauseResume).setOnClickListener { TapToReadAccessibilityService.get()?.pauseResume() }
        root.findViewById<ImageButton>(com.example.visionreader.R.id.btnRestart).setOnClickListener { TapToReadAccessibilityService.get()?.restart() }
        root.findViewById<ImageButton>(com.example.visionreader.R.id.btnCamera).setOnClickListener { startActivity(Intent(this, CameraReaderActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); show(false) }
        root.findViewById<ImageButton>(com.example.visionreader.R.id.btnImage).setOnClickListener { startActivity(Intent(this, ImageReaderActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); show(false) }
        root.findViewById<ImageButton>(com.example.visionreader.R.id.btnDoc).setOnClickListener { startActivity(Intent(this, DocumentReaderActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); show(false) }
        root.findViewById<ImageButton>(com.example.visionreader.R.id.btnMic).setOnClickListener { startActivity(Intent(this, SpeechToTextActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); show(false) }
        root.findViewById<ImageButton>(com.example.visionreader.R.id.btnTextSize).setOnClickListener { TapToReadAccessibilityService.get()?.openBigText(); show(false) }
        root.findViewById<ImageButton>(com.example.visionreader.R.id.btnHide).setOnClickListener { show(false) }

        bubble.setOnTouchListener(object : View.OnTouchListener {
            var lastX = 0; var lastY = 0; var tx = 0f; var ty = 0f; var moved = false
            override fun onTouch(v: View, e: MotionEvent): Boolean {
                when(e.action){
                    MotionEvent.ACTION_DOWN -> { moved = false; lastX = params.x; lastY = params.y; tx = e.rawX; ty = e.rawY; return true }
                    MotionEvent.ACTION_MOVE -> { moved = true; params.x = lastX + (e.rawX - tx).toInt(); params.y = lastY + (e.rawY - ty).toInt(); wm.updateViewLayout(root, params); return true }
                    MotionEvent.ACTION_UP -> {
                        if(moved){
                            val w = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                wm.currentWindowMetrics.bounds.width()
                            } else {
                                val metrics = android.util.DisplayMetrics()
                                @Suppress("DEPRECATION")
                                wm.defaultDisplay.getMetrics(metrics)
                                metrics.widthPixels
                            }
                            val bw = bubble.width.takeIf{it>0} ?: 48
                            params.x = if(params.x + bw/2 > w/2) (w - bw/3) else -(bw*2/3)
                            wm.updateViewLayout(root, params); show(false); return true
                        }
                        v.performClick()
                        return true
                    }
                }
                return false
            }
        })
    }

    override fun onDestroy() { super.onDestroy(); try { wm.removeView(root) } catch (_: Exception) {} }
    override fun onBind(intent: Intent?): IBinder? = null
}
