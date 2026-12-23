package com.freebuff.trafficflow.ui.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.abs

/**
 * Small floating pill with live numbers. Drag moves it, a quick tap opens the app.
 */
class TrafficBubble(
    private val context: Context,
    private val onTap: () -> Unit,
    private val onMoved: (Int, Int) -> Unit
) {
    private val windowManager =
        context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val density = context.resources.displayMetrics.density
    private val touchSlop = (8 * density).toInt()

    private val dot = View(context)
    private val speedText = TextView(context)
    private val detailText = TextView(context)
    private val root = LinearLayout(context)

    private val params = WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else
            @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
        PixelFormat.TRANSLUCENT
    ).apply {
        gravity = Gravity.TOP or Gravity.START
    }

    private var attached = false
    private var downRawX = 0f
    private var downRawY = 0f
    private var startX = 0
    private var startY = 0
    private var moved = false

    private val touchListener = View.OnTouchListener { _, event ->
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downRawX = event.rawX
                downRawY = event.rawY
                startX = params.x
                startY = params.y
                moved = false
                true
            }

            MotionEvent.ACTION_MOVE -> {
                val dx = event.rawX - downRawX
                val dy = event.rawY - downRawY
                if (!moved && (abs(dx) > touchSlop || abs(dy) > touchSlop)) moved = true
                if (moved) {
                    val maxX = maxOf(screenWidth() - maxOf(root.width, dp(120)), 0)
                    val maxY = maxOf(screenHeight() - maxOf(root.height, dp(56)), 0)
                    params.x = (startX + dx).toInt().coerceIn(0, maxX)
                    params.y = (startY + dy).toInt().coerceIn(0, maxY)
                    updateLayout()
                }
                true
            }

            MotionEvent.ACTION_UP -> {
                if (moved) {
                    onMoved(params.x, params.y)
                } else {
                    onTap()
                }
                true
            }

            else -> false
        }
    }

    init {
        root.orientation = LinearLayout.HORIZONTAL
        root.gravity = Gravity.CENTER_VERTICAL
        root.setPadding(dp(14), dp(10), dp(16), dp(10))
        root.elevation = dp(10).toFloat()
        root.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(22).toFloat()
            setColor(0xE60C1222.toInt())
            setStroke(dp(1).coerceAtLeast(1), 0xFF4EF2E2.toInt())
        }

        dot.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(0xFF5CFFA6.toInt())
        }
        root.addView(
            dot,
            LinearLayout.LayoutParams(dp(8), dp(8)).apply { marginEnd = dp(10) }
        )

        val column = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }

        speedText.apply {
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
            setTextColor(Color.WHITE)
            text = "0.0 Мбит/с"
        }
        detailText.apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
            setTextColor(0xFF8A94B3.toInt())
            text = "считаю…"
        }

        column.addView(speedText)
        column.addView(detailText)
        root.addView(column)

        root.setOnTouchListener(touchListener)
    }

    fun place(x: Int, y: Int) {
        params.x = x.coerceAtLeast(0)
        params.y = y.coerceAtLeast(0)
    }

    @SuppressLint("ClickableViewAccessibility")
    fun show() {
        if (attached) return
        runCatching {
            windowManager.addView(root, params)
            attached = true
        }
    }

    fun remove() {
        if (!attached) return
        runCatching { windowManager.removeView(root) }
        attached = false
    }

    fun update(speed: String, detail: String, accent: Int) {
        speedText.text = speed
        detailText.text = detail
        dot.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(accent)
        }
        val shape = root.background as? GradientDrawable
        shape?.setStroke(dp(1).coerceAtLeast(1), accent)
    }

    fun showSpeedOnly(show: Boolean) {
        speedText.visibility = if (show) View.VISIBLE else View.GONE
    }

    fun showDetailOnly(show: Boolean) {
        detailText.visibility = if (show) View.VISIBLE else View.GONE
    }

    private fun updateLayout() {
        if (!attached) return
        runCatching { windowManager.updateViewLayout(root, params) }
    }

    private fun screenWidth(): Int = context.resources.displayMetrics.widthPixels

    private fun screenHeight(): Int = context.resources.displayMetrics.heightPixels

    private fun dp(value: Int): Int = (value * density).toInt()
}
