package com.touchflow.app

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Color
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import kotlin.random.Random

data class TouchAction(
    val type: String, // "CLICK" atau "SWIPE"
    var x1: Float,
    var y1: Float,
    var x2: Float = 0f,
    var y2: Float = 0f,
    var delayAfterMs: Long = 1000L,
    var durationMs: Long = 120L,
    var markerView: View? = null
)

class AutoTouchService : AccessibilityService() {

    companion object {
        var instance: AutoTouchService? = null
    }

    private lateinit var windowManager: WindowManager
    private var controlPanel: LinearLayout? = null
    private val actions = mutableListOf<TouchAction>()
    private var isRunning = false
    private var currentIndex = 0
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var btnPlayPause: Button

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() { stopExecution() }

    override fun onDestroy() {
        super.onDestroy()
        stopExecution()
        removeAllOverlays()
        instance = null
    }

    fun showFloatingPanel() {
        if (controlPanel != null) return

        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 16, 16, 16)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#DD1E1E2E"))
                cornerRadius = 24f
            }
        }

        val dragHandle = TextView(this).apply {
            text = "::: GESER PANEL :::"
            setTextColor(Color.LTGRAY)
            textSize = 11f
            gravity = Gravity.CENTER
            setPadding(0, 4, 0, 12)
        }

        btnPlayPause = Button(this).apply {
            text = "▶ MULAI"
            setOnClickListener {
                if (isRunning) stopExecution() else startExecution()
            }
        }

        val btnAddClick = Button(this).apply {
            text = "+ Klik"
            setOnClickListener { addClickPoint() }
        }

        val btnAddSwipe = Button(this).apply {
            text = "+ Swipe"
            setOnClickListener { addSwipeAction() }
        }

        val btnClear = Button(this).apply {
            text = "Hapus Semua"
            setOnClickListener {
                stopExecution()
                actions.forEach { it.markerView?.let { v -> windowManager.removeView(v) } }
                actions.clear()
                Toast.makeText(this@AutoTouchService, "Semua titik dihapus", Toast.LENGTH_SHORT).show()
            }
        }

        val btnClose = Button(this).apply {
            text = "Tutup Panel"
            setOnClickListener {
                stopExecution()
                removeAllOverlays()
            }
        }

        panel.addView(dragHandle)
        panel.addView(btnPlayPause)
        panel.addView(btnAddClick)
        panel.addView(btnAddSwipe)
        panel.addView(btnClear)
        panel.addView(btnClose)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 40
            y = 250
        }

        makeDraggable(dragHandle, panel, params)
        windowManager.addView(panel, params)
        controlPanel = panel
    }

    private fun addClickPoint() {
        val index = actions.size + 1
        val startX = 450f + (index * 30)
        val startY = 800f + (index * 30)
        val marker = createMarkerView("$index", Color.parseColor("#CC2563EB"))
        val params = createMarkerParams(startX.toInt(), startY.toInt())
        val action = TouchAction("CLICK", startX, startY, delayAfterMs = 1000L, durationMs = 90L, markerView = marker)

        makeMarkerDraggable(marker, params, action)
        windowManager.addView(marker, params)
        actions.add(action)
    }

    private fun addSwipeAction() {
        val index = actions.size + 1
        val startX = 500f
        val startY = 1200f
        val endX = 500f
        val endY = 450f
        val marker = createMarkerView("S$index", Color.parseColor("#CC059669"))
        val params = createMarkerParams(startX.toInt(), startY.toInt())
        val action = TouchAction("SWIPE", startX, startY, endX, endY, delayAfterMs = 1500L, durationMs = 380L, markerView = marker)

        makeMarkerDraggable(marker, params, action)
        windowManager.addView(marker, params)
        actions.add(action)
        Toast.makeText(this, "Titik S$index = awal geser ke atas", Toast.LENGTH_SHORT).show()
    }

    private fun createMarkerView(label: String, colorHex: Int): TextView {
        return TextView(this).apply {
            text = label
            setTextColor(Color.WHITE)
            textSize = 14f
            gravity = Gravity.CENTER
            width = 96
            height = 96
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(colorHex)
                setStroke(4, Color.WHITE)
            }
        }
    }

    private fun createMarkerParams(posX: Int, posY: Int): WindowManager.LayoutParams {
        return WindowManager.LayoutParams(
            96, 96,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = posX
            y = posY
        }
    }

    private fun makeDraggable(handle: View, targetView: View, params: WindowManager.LayoutParams) {
        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        handle.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x; initialY = params.y
                    initialTouchX = event.rawX; initialTouchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = initialX + (event.rawX - initialTouchX).toInt()
                    params.y = initialY + (event.rawY - initialTouchY).toInt()
                    windowManager.updateViewLayout(targetView, params)
                    true
                }
                else -> false
            }
        }
    }

    private fun makeMarkerDraggable(marker: View, params: WindowManager.LayoutParams, action: TouchAction) {
        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        marker.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x; initialY = params.y
                    initialTouchX = event.rawX; initialTouchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = initialX + (event.rawX - initialTouchX).toInt()
                    params.y = initialY + (event.rawY - initialTouchY).toInt()
                    windowManager.updateViewLayout(marker, params)
                    val diffY = action.y2 - action.y1
                    val diffX = action.x2 - action.x1
                    action.x1 = params.x + 48f
                    action.y1 = params.y + 48f
                    if (action.type == "SWIPE") {
                        action.x2 = action.x1 + diffX
                        action.y2 = action.y1 + diffY
                    }
                    true
                }
                else -> false
            }
        }
    }

    private fun startExecution() {
        if (actions.isEmpty()) {
            Toast.makeText(this, "Tambahkan titik Klik atau Swipe dulu!", Toast.LENGTH_SHORT).show()
            return
        }
        isRunning = true
        currentIndex = 0
        btnPlayPause.text = "⏸ BERHENTI"
        setMarkersTouchable(false)
        executeNextAction()
    }

    private fun stopExecution() {
        isRunning = false
        handler.removeCallbacksAndMessages(null)
        if (::btnPlayPause.isInitialized) btnPlayPause.text = "▶ MULAI"
        setMarkersTouchable(true)
    }

    private fun setMarkersTouchable(touchable: Boolean) {
        actions.forEach { action ->
            action.markerView?.let { v ->
                val p = v.layoutParams as WindowManager.LayoutParams
                p.flags = if (touchable) {
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                } else {
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                }
                windowManager.updateViewLayout(v, p)
            }
        }
    }

    private fun executeNextAction() {
        if (!isRunning || actions.isEmpty()) return
        val action = actions[currentIndex]

        // Humanization: geser koordinat acak +-5 piksel 
        val jitterX = Random.nextInt(-5, 6).toFloat()
        val jitterY = Random.nextInt(-5, 6).toFloat()
        val naturalDuration = action.durationMs + Random.nextLong(-15, 25)

        val path = Path()
        if (action.type == "CLICK") {
            path.moveTo(action.x1 + jitterX, action.y1 + jitterY)
        } else {
            val midX = (action.x1 + action.x2) / 2f + Random.nextInt(-18, 19)
            val midY = (action.y1 + action.y2) / 2f
            path.moveTo(action.x1 + jitterX, action.y1 + jitterY)
            path.quadTo(midX, midY, action.x2 + jitterX, action.y2 + jitterY)
        }

        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, naturalDuration.coerceAtLeast(40L)))
            .build()

        dispatchGesture(gesture, null, null)

        currentIndex = (currentIndex + 1) % actions.size
        val naturalDelay = action.delayAfterMs + Random.nextLong(-120, 180)
        handler.postDelayed({ executeNextAction() }, naturalDelay.coerceAtLeast(250L))
    }

    private fun removeAllOverlays() {
        controlPanel?.let { windowManager.removeView(it) }
        controlPanel = null
        actions.forEach { it.markerView?.let { v -> windowManager.removeView(v) } }
        actions.clear()
    }
}
