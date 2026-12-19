package com.inputoverlay

import android.accessibilityservice.AccessibilityService
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.TextView

class InputAccessibilityService : AccessibilityService() {

    private var windowManager: WindowManager? = null
    private var label: TextView? = null
    private val handler = Handler(Looper.getMainLooper())
    private val recent = ArrayDeque<String>()
    private val hideRunnable = Runnable {
        recent.clear()
        label?.visibility = View.GONE
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        windowManager = wm

        val density = resources.displayMetrics.density
        val tv = TextView(this).apply {
            textSize = 22f
            setTextColor(Color.WHITE)
            val h = (16 * density).toInt()
            val v = (10 * density).toInt()
            setPadding(h, v, h, v)
            background = GradientDrawable().apply {
                setColor(Color.argb(200, 20, 20, 20))
                cornerRadius = 16 * density
            }
            visibility = View.GONE
        }
        label = tv

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            y = (80 * density).toInt()
        }
        wm.addView(tv, params)
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            val name = KeyEvent.keyCodeToString(event.keyCode).removePrefix("KEYCODE_")
            recent.addLast(name)
            while (recent.size > 5) recent.removeFirst()

            label?.apply {
                text = recent.joinToString("   ")
                visibility = View.VISIBLE
            }
            handler.removeCallbacks(hideRunnable)
            handler.postDelayed(hideRunnable, 1500)
        }
        // false = tombol tetap diteruskan ke aplikasi di bawahnya
        return false
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {}

    override fun onDestroy() {
        handler.removeCallbacks(hideRunnable)
        label?.let { windowManager?.removeView(it) }
        label = null
        super.onDestroy()
    }
}
