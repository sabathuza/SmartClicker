package com.touchflow.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var statusOverlayText: TextView
    private lateinit var statusAccessText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 48, 48, 48)
        }

        val title = TextView(this).apply {
            text = "TouchFlow Auto"
            textSize = 24f
            setPadding(0, 0, 0, 24)
        }

        statusOverlayText = TextView(this).apply {
            textSize = 16f
            setPadding(0, 12, 0, 12)
        }

        val btnOverlay = Button(this).apply {
            text = "1. Izinkan Tampil di Atas Aplikasi"
            setOnClickListener {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
                startActivity(intent)
            }
        }

        statusAccessText = TextView(this).apply {
            textSize = 16f
            setPadding(0, 32, 0, 12)
        }

        val btnAccess = Button(this).apply {
            text = "2. Aktifkan Layanan Aksesibilitas"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }

        val btnStart = Button(this).apply {
            text = "3. Munculkan Panel Kontrol Melayang"
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    Toast.makeText(this@MainActivity, "Aktifkan izin Overlay dulu!", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                if (!isAccessibilityEnabled()) {
                    Toast.makeText(this@MainActivity, "Aktifkan Layanan Aksesibilitas dulu!", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                AutoTouchService.instance?.showFloatingPanel()
                Toast.makeText(this@MainActivity, "Panel melayang aktif!", Toast.LENGTH_SHORT).show()
                moveTaskToBack(true)
            }
        }

        layout.addView(title)
        layout.addView(statusOverlayText)
        layout.addView(btnOverlay)
        layout.addView(statusAccessText)
        layout.addView(btnAccess)
        layout.addView(btnStart)
        setContentView(layout)
    }

    override fun onResume() {
        super.onResume()
        val overlayOk = Settings.canDrawOverlays(this)
        val accessOk = isAccessibilityEnabled()
        statusOverlayText.text = if (overlayOk) "Izin Overlay: AKTIF" else "Izin Overlay: BELUM AKTIF"
        statusAccessText.text = if (accessOk) "Layanan Aksesibilitas: AKTIF" else "Layanan Aksesibilitas: BELUM AKTIF"
    }

    private fun isAccessibilityEnabled(): Boolean {
        val expectedService = "$packageName/${AutoTouchService::class.java.canonicalName}"
        val enabledServices = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(enabledServices)
        while (splitter.hasNext()) {
            if (splitter.next().equals(expectedService, ignoreCase = true)) return true
        }
        return false
    }
}
