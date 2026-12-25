package com.example.signlanguageapp.ui.view

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.example.signlanguageapp.R

class OverlayView(context: Context, attrs: AttributeSet?) : View(context, attrs) {

    private val strokePaint = Paint().apply {
        style = Paint.Style.STROKE
        strokeWidth = 8f
        isAntiAlias = true
    }

    private val cornerPaint = Paint().apply {
        style = Paint.Style.STROKE
        strokeWidth = 12f
        strokeCap = Paint.Cap.ROUND
        isAntiAlias = true
    }

    private val dimPaint = Paint().apply {
        color = Color.argb(120, 0, 0, 0)
        isAntiAlias = true
    }

    val roiSize get() = (minOf(width, height) * 0.7f).toInt()
    val roiX get() = (width - roiSize) / 2
    val roiY get() = (height - roiSize) / 2

    private val cornerLength = 60f
    private var animationProgress = 0f
    private var isAnimating = false

    init {
        // Update colors from theme
        strokePaint.color = ContextCompat.getColor(context, R.color.primary)
        cornerPaint.color = ContextCompat.getColor(context, R.color.primary)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val left = roiX.toFloat()
        val top = roiY.toFloat()
        val right = (roiX + roiSize).toFloat()
        val bottom = (roiY + roiSize).toFloat()

        // Draw dimmed overlay outside ROI
        val clipPath = Path().apply {
            addRect(left, top, right, bottom, Path.Direction.CW)
        }

        canvas.save()
        canvas.clipOutPath(clipPath)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), dimPaint)
        canvas.restore()

        // Draw corner brackets
        // Top-left corner
        canvas.drawLine(left, top + cornerLength, left, top, cornerPaint)
        canvas.drawLine(left, top, left + cornerLength, top, cornerPaint)

        // Top-right corner
        canvas.drawLine(right - cornerLength, top, right, top, cornerPaint)
        canvas.drawLine(right, top, right, top + cornerLength, cornerPaint)

        // Bottom-left corner
        canvas.drawLine(left, bottom - cornerLength, left, bottom, cornerPaint)
        canvas.drawLine(left, bottom, left + cornerLength, bottom, cornerPaint)

        // Bottom-right corner
        canvas.drawLine(right - cornerLength, bottom, right, bottom, cornerPaint)
        canvas.drawLine(right, bottom, right, bottom - cornerLength, cornerPaint)

        // Draw scanning line animation
        if (isAnimating) {
            val scanPaint = Paint().apply {
                color = ContextCompat.getColor(context, R.color.primary)
                alpha = 100
                strokeWidth = 4f
            }

            val scanY = top + (bottom - top) * animationProgress
            canvas.drawLine(left, scanY, right, scanY, scanPaint)
        }
    }

    fun startScanAnimation() {
        isAnimating = true
        animateScan()
    }

    fun stopScanAnimation() {
        isAnimating = false
        invalidate()
    }

    private fun animateScan() {
        if (!isAnimating) return

        animationProgress += 0.02f
        if (animationProgress > 1f) {
            animationProgress = 0f
        }

        invalidate()
        postDelayed({ animateScan() }, 16) // ~60 FPS
    }
}