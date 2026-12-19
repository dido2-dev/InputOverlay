package com.inputoverlay

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.LinearLayout
import android.widget.TextView

class InputAccessibilityService : AccessibilityService() {

    private class Key(val label: String, val codes: List<Int>, val unit: Float)

    private fun k(label: String, vararg codes: Int, unit: Float = 1f) =
        Key(label, codes.toList(), unit)

    private class MouseView(context: Context) : View(context) {
        var leftDown = false
            set(value) { field = value; invalidate() }
        var rightDown = false
            set(value) { field = value; invalidate() }

        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val path = Path()
        private var bodyShader: Shader? = null
        private var goldShader: Shader? = null

        override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
            super.onSizeChanged(w, h, oldw, oldh)
            bodyShader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                Color.rgb(58, 44, 10), Color.rgb(14, 10, 2),
                Shader.TileMode.CLAMP
            )
            goldShader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                Color.rgb(255, 232, 150), Color.rgb(190, 140, 20),
                Shader.TileMode.CLAMP
            )
        }

        override fun onDraw(c: Canvas) {
            val w = width.toFloat()
            val h = height.toFloat()
            val s = 2f * resources.displayMetrics.density
            val body = RectF(s, s, w - s, h - s)
            val top = (w - 2 * s) / 2f
            val bot = top * 0.8f
            val btnBottom = h * 0.40f

            path.reset()
            path.addRoundRect(
                body,
                floatArrayOf(top, top, top, top, bot, bot, bot, bot),
                Path.Direction.CW
            )

            // bodi
            paint.style = Paint.Style.FILL
            paint.shader = bodyShader
            c.drawPath(path, paint)
            paint.shader = null

            c.save()
            c.clipPath(path)
            // tombol kiri/kanan menyala emas saat ditekan
            paint.color = Color.argb(230, 255, 200, 60)
            if (leftDown) c.drawRect(0f, 0f, w / 2, btnBottom, paint)
            if (rightDown) c.drawRect(w / 2, 0f, w, btnBottom, paint)
            // kilau tipis di bagian atas
            paint.color = Color.argb(28, 255, 255, 255)
            c.drawRect(0f, 0f, w, btnBottom * 0.5f, paint)
            c.restore()

            // garis emas
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = s
            paint.shader = goldShader
            c.drawPath(path, paint)
            c.drawLine(w / 2, s, w / 2, btnBottom, paint)
            c.drawLine(s * 1.5f, btnBottom, w - s * 1.5f, btnBottom, paint)

            // roda scroll
            paint.style = Paint.Style.FILL
            c.drawRoundRect(
                RectF(w / 2 - s * 0.9f, h * 0.10f, w / 2 + s * 0.9f, h * 0.27f),
                s, s, paint
            )
            paint.shader = null
        }
    }

    private val rows = listOf(
        listOf(
            k("Esc", KeyEvent.KEYCODE_ESCAPE, unit = 1.3f),
            k("1", KeyEvent.KEYCODE_1), k("2", KeyEvent.KEYCODE_2),
            k("3", KeyEvent.KEYCODE_3), k("4", KeyEvent.KEYCODE_4),
            k("5", KeyEvent.KEYCODE_5)
        ),
        listOf(
            k("Tab", KeyEvent.KEYCODE_TAB, unit = 1.3f),
            k("Q", KeyEvent.KEYCODE_Q), k("W", KeyEvent.KEYCODE_W),
            k("E", KeyEvent.KEYCODE_E), k("R", KeyEvent.KEYCODE_R),
            k("T", KeyEvent.KEYCODE_T)
        ),
        listOf(
            k("Caps", KeyEvent.KEYCODE_CAPS_LOCK, unit = 1.3f),
            k("A", KeyEvent.KEYCODE_A), k("S", KeyEvent.KEYCODE_S),
            k("D", KeyEvent.KEYCODE_D), k("F", KeyEvent.KEYCODE_F),
            k("G", KeyEvent.KEYCODE_G)
        ),
        listOf(
            k("Shift", KeyEvent.KEYCODE_SHIFT_LEFT, KeyEvent.KEYCODE_SHIFT_RIGHT, unit = 1.3f),
            k("Z", KeyEvent.KEYCODE_Z), k("X", KeyEvent.KEYCODE_X),
            k("C", KeyEvent.KEYCODE_C), k("V", KeyEvent.KEYCODE_V),
            k("B", KeyEvent.KEYCODE_B)
        ),
        listOf(
            k("Ctrl", KeyEvent.KEYCODE_CTRL_LEFT, KeyEvent.KEYCODE_CTRL_RIGHT, unit = 1.3f),
            k("Alt", KeyEvent.KEYCODE_ALT_LEFT, KeyEvent.KEYCODE_ALT_RIGHT, unit = 1.3f),
            k("Space", KeyEvent.KEYCODE_SPACE, unit = 3.7f)
        )
    )

    private var windowManager: WindowManager? = null
    private var root: View? = null
    private var density = 1f
    private val keyViews = HashMap<Int, TextView>()

    private fun keyBackground(pressed: Boolean) = GradientDrawable().apply {
        setColor(
            if (pressed) Color.rgb(255, 200, 60)
            else Color.argb(215, 22, 16, 4)
        )
        setStroke((1.5f * density).toInt().coerceAtLeast(1), Color.rgb(212, 175, 55))
        cornerRadius = 4 * density
    }

    private fun setKeyState(view: TextView, pressed: Boolean) {
        view.background = keyBackground(pressed)
        view.setTextColor(
            if (pressed) Color.rgb(26, 18, 0) else Color.rgb(255, 215, 106)
        )
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        windowManager = wm
        density = resources.displayMetrics.density

        val keyW = 30 * density
        val keyH = (26 * density).toInt()
        val m = (1.5f * density).toInt()

        val keyboard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        for (row in rows) {
            val line = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
            }
            for (key in row) {
                val tv = TextView(this).apply {
                    text = key.label
                    textSize = 10f
                    gravity = Gravity.CENTER
                    setTypeface(typeface, Typeface.BOLD)
                }
                setKeyState(tv, false)
                val lp = LinearLayout.LayoutParams((keyW * key.unit).toInt(), keyH)
                lp.setMargins(m, m, m, m)
                line.addView(tv, lp)
                for (code in key.codes) keyViews[code] = tv
            }
            keyboard.addView(line)
        }

        val mouse = MouseView(this)
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(keyboard)
            addView(
                mouse,
                LinearLayout.LayoutParams((44 * density).toInt(), (70 * density).toInt())
                    .apply { marginStart = (6 * density).toInt() }
            )
        }
        root = container

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.START
            x = (8 * density).toInt()
            y = (24 * density).toInt()
        }
        wm.addView(container, params)
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        val view = keyViews[event.keyCode]
        if (view != null) {
            when (event.action) {
                KeyEvent.ACTION_DOWN -> setKeyState(view, true)
                KeyEvent.ACTION_UP -> setKeyState(view, false)
            }
        }
        // false = tombol tetap diteruskan ke aplikasi di bawahnya
        return false
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {}

    override fun onDestroy() {
        root?.let { windowManager?.removeView(it) }
        root = null
        super.onDestroy()
    }
}
