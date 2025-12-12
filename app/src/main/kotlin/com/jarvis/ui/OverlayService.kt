package com.jarvis.ui

import android.animation.ObjectAnimator
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import android.view.GestureDetector
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

enum class VoiceState {
    IDLE,
    LISTENING,
    PROCESSING,
    ERROR
}

interface VoiceStateListener {
    fun onVoiceStateChanged(state: VoiceState)
    fun onAudioLevelChanged(level: Float)
    fun onRecognizedText(text: String)
    fun onProcessingComplete(result: String)
}

class OverlayService : Service() {
    companion object {
        private const val TAG = "OverlayService"
        private const val BREATHING_DURATION_MS = 2000L
        private const val HUD_LOG_MAX_LINES = 8
        private const val HUD_FADE_OUT_DELAY_MS = 5000L
        private const val VORTEX_ROTATION_DURATION_MS = 1200L
    }

    private lateinit var windowManager: WindowManager
    private var overlayView: OverlayView? = null
    private var hudOverlayView: HUDOverlayView? = null
    private var currentState: VoiceState = VoiceState.IDLE
    private val stateListeners = mutableListOf<VoiceStateListener>()
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        createOverlay()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    override fun onDestroy() {
        super.onDestroy()
        removeOverlay()
    }

    private fun createOverlay() {
        try {
            overlayView = OverlayView(this)
            overlayView?.setVoiceStateListener { state ->
                setVoiceState(state)
            }

            val params = WindowManager.LayoutParams().apply {
                type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                } else {
                    WindowManager.LayoutParams.TYPE_PHONE
                }
                format = PixelFormat.TRANSLUCENT
                flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                width = WindowManager.LayoutParams.WRAP_CONTENT
                height = WindowManager.LayoutParams.WRAP_CONTENT
                gravity = Gravity.BOTTOM or Gravity.RIGHT
                x = 0
                y = 0
            }

            windowManager.addView(overlayView, params)
            Log.d(TAG, "Overlay created successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Error creating overlay: ${e.message}", e)
        }
    }

    private fun removeOverlay() {
        try {
            if (overlayView != null) {
                windowManager.removeView(overlayView)
                overlayView = null
            }
            if (hudOverlayView != null) {
                windowManager.removeView(hudOverlayView)
                hudOverlayView = null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error removing overlay: ${e.message}")
        }
    }

    fun setVoiceState(state: VoiceState) {
        currentState = state
        overlayView?.setState(state)
        stateListeners.forEach { it.onVoiceStateChanged(state) }

        when (state) {
            VoiceState.IDLE -> hideHUDOverlay()
            VoiceState.LISTENING -> hideHUDOverlay()
            VoiceState.PROCESSING -> hideHUDOverlay()
            VoiceState.ERROR -> showErrorOverlay()
        }
    }

    fun updateAudioLevel(level: Float) {
        overlayView?.updateAudioLevel(level)
        stateListeners.forEach { it.onAudioLevelChanged(level) }
    }

    fun updateRecognizedText(text: String) {
        overlayView?.updateRecognizedText(text)
        stateListeners.forEach { it.onRecognizedText(text) }
    }

    fun showHUDLog(logLines: List<String>) {
        if (hudOverlayView == null) {
            createHUDOverlay()
        }
        hudOverlayView?.updateLogs(logLines)
    }

    fun addHUDLog(line: String) {
        if (hudOverlayView == null) {
            createHUDOverlay()
        }
        hudOverlayView?.addLog(line)
    }

    fun clearHUDLogs() {
        hudOverlayView?.clearLogs()
    }

    fun showError(errorMessage: String, retryCount: Int = 0) {
        setVoiceState(VoiceState.ERROR)
        overlayView?.showError(errorMessage, retryCount)
    }

    fun registerVoiceStateListener(listener: VoiceStateListener) {
        stateListeners.add(listener)
    }

    fun unregisterVoiceStateListener(listener: VoiceStateListener) {
        stateListeners.remove(listener)
    }

    private fun createHUDOverlay() {
        try {
            hudOverlayView = HUDOverlayView(this)

            val params = WindowManager.LayoutParams().apply {
                type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                } else {
                    WindowManager.LayoutParams.TYPE_PHONE
                }
                format = PixelFormat.TRANSLUCENT
                flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                width = (resources.displayMetrics.widthPixels * 0.9).toInt()
                height = WindowManager.LayoutParams.WRAP_CONTENT
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                x = 0
                y = 100
            }

            windowManager.addView(hudOverlayView, params)
            Log.d(TAG, "HUD Overlay created successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Error creating HUD overlay: ${e.message}", e)
        }
    }

    private fun hideHUDOverlay() {
        try {
            if (hudOverlayView != null && hudOverlayView?.parent != null) {
                windowManager.removeView(hudOverlayView)
                hudOverlayView = null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error hiding HUD overlay: ${e.message}")
        }
    }

    private fun showErrorOverlay() {
        // Error state is handled directly in overlay view
    }
}

class OverlayView(private val context: Context) : FrameLayout(context) {
    private val handler = Handler(Looper.getMainLooper())
    private var stateListener: ((VoiceState) -> Unit)? = null
    private var currentState = VoiceState.IDLE
    private var audioLevel = 0f
    private var recognizedText = ""

    private val orbView = View(context).apply {
        setBackgroundColor(Color.CYAN)
        isClickable = true
    }

    private val waveformView = WaveformView(context)
    private val vortexView = VortexView(context)
    private val textView = TextView(context).apply {
        setTextColor(Color.CYAN)
        textSize = 12f
        setBackgroundColor(Color.argb(200, 0, 0, 0))
    }

    private val errorOverlay = FrameLayout(context).apply {
        setBackgroundColor(Color.argb(220, 255, 0, 0))
    }

    private val errorTextView = TextView(context).apply {
        text = "ERROR"
        setTextColor(Color.WHITE)
        textSize = 16f
        gravity = android.view.Gravity.CENTER
    }

    private var breathingAnimator: ObjectAnimator? = null
    private var vortexAnimator: ObjectAnimator? = null
    private var retryCount = 0

    init {
        setupLayout()
        setupGestureDetector()
    }

    private fun setupLayout() {
        layoutParams = FrameLayout.LayoutParams(
            200,
            200,
            Gravity.BOTTOM or Gravity.RIGHT
        )

        addView(orbView, FrameLayout.LayoutParams(200, 200))
        addView(waveformView, FrameLayout.LayoutParams(200, 200))
        addView(vortexView, FrameLayout.LayoutParams(200, 200))
        addView(textView, FrameLayout.LayoutParams(
            200,
            50,
            Gravity.BOTTOM
        ))

        errorOverlay.addView(errorTextView, FrameLayout.LayoutParams(
            200,
            200,
            Gravity.CENTER
        ))
        addView(errorOverlay, FrameLayout.LayoutParams(200, 200))

        waveformView.visibility = GONE
        vortexView.visibility = GONE
        errorOverlay.visibility = GONE
    }

    private fun setupGestureDetector() {
        val gestureDetector = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
            override fun onSingleTapUp(e: MotionEvent?): Boolean {
                if (currentState == VoiceState.IDLE) {
                    setState(VoiceState.LISTENING)
                    stateListener?.invoke(VoiceState.LISTENING)
                }
                return true
            }
        })

        setOnTouchListener { _, event ->
            gestureDetector.onTouchEvent(event)
        }
    }

    fun setState(state: VoiceState) {
        currentState = state
        handler.post {
            when (state) {
                VoiceState.IDLE -> showIdleState()
                VoiceState.LISTENING -> showListeningState()
                VoiceState.PROCESSING -> showProcessingState()
                VoiceState.ERROR -> showErrorState()
            }
        }
    }

    private fun showIdleState() {
        stopAnimations()
        orbView.visibility = VISIBLE
        waveformView.visibility = GONE
        vortexView.visibility = GONE
        errorOverlay.visibility = GONE
        textView.text = ""

        orbView.alpha = 0.7f
        orbView.setBackgroundColor(Color.CYAN)

        startBreathingAnimation()
    }

    private fun showListeningState() {
        stopAnimations()
        orbView.visibility = GONE
        waveformView.visibility = VISIBLE
        vortexView.visibility = GONE
        errorOverlay.visibility = GONE
        textView.text = recognizedText

        waveformView.reset()
    }

    private fun showProcessingState() {
        stopAnimations()
        orbView.visibility = GONE
        waveformView.visibility = GONE
        vortexView.visibility = VISIBLE
        errorOverlay.visibility = GONE
        textView.text = "Processing..."

        startVortexAnimation()
    }

    private fun showErrorState() {
        stopAnimations()
        orbView.visibility = GONE
        waveformView.visibility = GONE
        vortexView.visibility = GONE
        errorOverlay.visibility = VISIBLE
        errorTextView.text = "Emergency Reset\nTriggered\nRetry: $retryCount"
    }

    fun updateAudioLevel(level: Float) {
        audioLevel = level
        if (currentState == VoiceState.LISTENING) {
            waveformView.updateLevel(level)
        }
    }

    fun updateRecognizedText(text: String) {
        recognizedText = text
        if (currentState == VoiceState.LISTENING) {
            textView.text = text
        }
    }

    fun showError(errorMessage: String, retryCount: Int) {
        this.retryCount = retryCount
        setState(VoiceState.ERROR)
        errorTextView.text = "$errorMessage\nRetry: $retryCount"
    }

    private fun startBreathingAnimation() {
        breathingAnimator = ObjectAnimator.ofFloat(orbView, "alpha", 0.3f, 1f).apply {
            duration = BREATHING_DURATION_MS
            repeatMode = ObjectAnimator.REVERSE
            repeatCount = ObjectAnimator.INFINITE
            start()
        }
    }

    private fun startVortexAnimation() {
        vortexAnimator = ObjectAnimator.ofFloat(vortexView, "rotation", 0f, 360f).apply {
            duration = VORTEX_ROTATION_DURATION_MS
            repeatCount = ObjectAnimator.INFINITE
            start()
        }
    }

    private fun stopAnimations() {
        breathingAnimator?.cancel()
        vortexAnimator?.cancel()
    }

    fun setVoiceStateListener(listener: (VoiceState) -> Unit) {
        stateListener = listener
    }
}

class WaveformView(context: Context) : View(context) {
    private val bars = FloatArray(8)
    private val barWidth = 15f
    private val barSpacing = 5f
    private val paint = android.graphics.Paint().apply {
        isAntiAlias = true
    }

    init {
        setBackgroundColor(Color.TRANSPARENT)
        bars.fill(0.5f)
    }

    fun updateLevel(level: Float) {
        val normalizedLevel = level.coerceIn(0f, 1f)
        for (i in bars.indices) {
            bars[i] = (Math.random() * 0.3f + normalizedLevel * 0.7f).toFloat()
        }
        invalidate()
    }

    fun reset() {
        bars.fill(0.2f)
        invalidate()
    }

    override fun onDraw(canvas: android.graphics.Canvas?) {
        super.onDraw(canvas)
        if (canvas == null) return

        val centerX = width / 2f
        val centerY = height / 2f
        val maxBarHeight = height * 0.7f

        for (i in bars.indices) {
            val barHeight = bars[i] * maxBarHeight
            val x = centerX - (bars.size * (barWidth + barSpacing)) / 2f + i * (barWidth + barSpacing)
            val startY = centerY - barHeight / 2f
            val endY = centerY + barHeight / 2f

            val hue = (150f + i * 20f) % 360f
            paint.color = android.graphics.Color.HSVToColor(floatArrayOf(hue, 1f, 1f))
            canvas.drawRect(x, startY, x + barWidth, endY, paint)
        }
    }
}

class VortexView(context: Context) : View(context) {
    private val paint = android.graphics.Paint().apply {
        isAntiAlias = true
        strokeWidth = 4f
        style = android.graphics.Paint.Style.STROKE
    }

    override fun onDraw(canvas: android.graphics.Canvas?) {
        super.onDraw(canvas)
        if (canvas == null) return

        val centerX = width / 2f
        val centerY = height / 2f
        val maxRadius = minOf(width, height) / 2f * 0.7f

        canvas.save()
        canvas.rotate(rotation, centerX, centerY)

        for (i in 0..3) {
            val radius = maxRadius * (0.3f + i * 0.15f)
            val hue = (200f + i * 40f) % 360f
            paint.color = android.graphics.Color.HSVToColor(floatArrayOf(hue, 1f, 1f))
            canvas.drawCircle(centerX, centerY, radius, paint)
        }

        canvas.restore()
    }
}

class HUDOverlayView(private val context: Context) : LinearLayout(context) {
    private val logs = mutableListOf<String>()
    private val handler = Handler(Looper.getMainLooper())
    private val logTextView = TextView(context).apply {
        setTextColor(Color.GREEN)
        setBackgroundColor(Color.argb(220, 0, 0, 0))
        textSize = 10f
        setTypeface(android.graphics.Typeface.MONOSPACE)
        setPadding(8, 8, 8, 8)
    }

    init {
        orientation = VERTICAL
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        addView(logTextView, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ))
    }

    fun addLog(line: String) {
        logs.add(line)
        if (logs.size > HUD_LOG_MAX_LINES) {
            logs.removeAt(0)
        }
        updateDisplay()

        handler.removeCallbacksAndMessages(null)
        handler.postDelayed({
            fadeOut()
        }, 5000)
    }

    fun updateLogs(newLogs: List<String>) {
        logs.clear()
        logs.addAll(newLogs.takeLast(HUD_LOG_MAX_LINES))
        updateDisplay()

        handler.removeCallbacksAndMessages(null)
        handler.postDelayed({
            fadeOut()
        }, 5000)
    }

    fun clearLogs() {
        logs.clear()
        logTextView.text = ""
    }

    private fun updateDisplay() {
        handler.post {
            logTextView.text = logs.joinToString("\n")
        }
    }

    private fun fadeOut() {
        val animator = ObjectAnimator.ofFloat(this, "alpha", 1f, 0f).apply {
            duration = 500
            start()
        }
    }
}
