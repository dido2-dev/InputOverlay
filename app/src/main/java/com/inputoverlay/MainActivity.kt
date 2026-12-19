package com.inputoverlay

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val pad = (24 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(pad, pad, pad, pad)
        }

        val info = TextView(this).apply {
            textSize = 16f
            text = "Input Overlay\n\n" +
                "1. Tekan tombol di bawah.\n" +
                "2. Cari \"Input Overlay\" di daftar, lalu aktifkan.\n" +
                "3. Sambungkan keyboard (OTG/Bluetooth) dan coba ketik.\n\n" +
                "Tombol yang ditekan akan muncul di bagian bawah layar."
        }

        val btn = Button(this).apply {
            text = "Buka pengaturan Aksesibilitas"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }

        root.addView(info)
        root.addView(btn)
        setContentView(root)
    }
}
