package com.jluqgon214.circlerush.ui.game

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import com.jluqgon214.circlerush.domain.model.DrawingPoint
import kotlin.math.hypot
import kotlin.math.min

/**
 * Captures one continuous single-finger stroke and hands normalized points to
 * the listener when the gesture ends. Coordinates are divided by the shortest
 * side of the view so scoring is independent of device size and density.
 */
class CircleDrawingView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    interface OnDrawingCompleteListener {
        fun onDrawStarted()
        fun onDrawingCompleted(points: List<DrawingPoint>)
        fun onDrawingCancelled()
    }

    private val path = Path()
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(229, 231, 235)
        style = Paint.Style.STROKE
        strokeWidth = 8f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val guidePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(42, 52, 68)
        style = Paint.Style.STROKE
        strokeWidth = 2f
    }
    private val points = mutableListOf<PointF>()
    private var listener: OnDrawingCompleteListener? = null
    private var activePointerId = MotionEvent.INVALID_POINTER_ID
    private var drawing = false

    fun setOnDrawingCompleteListener(listener: OnDrawingCompleteListener?) {
        this.listener = listener
    }

    fun clearDrawing() {
        points.clear()
        path.reset()
        activePointerId = MotionEvent.INVALID_POINTER_ID
        drawing = false
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val centerX = width / 2f
        val centerY = height / 2f
        val radius = min(width, height) / 3f
        canvas.drawCircle(centerX, centerY, radius, guidePaint)
        canvas.drawLine(0f, centerY, width.toFloat(), centerY, guidePaint)
        canvas.drawLine(centerX, 0f, centerX, height.toFloat(), guidePaint)

        if (points.size > 1) {
            canvas.drawPath(path, strokePaint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                points.clear()
                path.reset()
                drawing = true
                activePointerId = event.getPointerId(0)
                addPoint(event.x, event.y, startNewPath = true)
                listener?.onDrawStarted()
                invalidate()
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                if (!drawing) return true
                val pointerIndex = event.findPointerIndex(activePointerId)
                if (pointerIndex < 0) return true

                for (historyIndex in 0 until event.historySize) {
                    addPoint(
                        event.getHistoricalX(pointerIndex, historyIndex),
                        event.getHistoricalY(pointerIndex, historyIndex)
                    )
                }
                addPoint(event.getX(pointerIndex), event.getY(pointerIndex))
                invalidate()
                return true
            }

            MotionEvent.ACTION_POINTER_UP -> {
                val pointerId = event.getPointerId(event.actionIndex)
                if (drawing && pointerId == activePointerId) {
                    addCurrentPointerPoint(event)
                    finishDrawing()
                }
                return true
            }

            MotionEvent.ACTION_UP -> {
                if (drawing && event.getPointerId(event.actionIndex) == activePointerId) {
                    addPoint(event.x, event.y)
                    finishDrawing()
                }
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                if (drawing) {
                    clearDrawing()
                    listener?.onDrawingCancelled()
                }
                return true
            }
        }

        return super.onTouchEvent(event)
    }

    private fun addCurrentPointerPoint(event: MotionEvent) {
        val pointerIndex = event.findPointerIndex(activePointerId)
        if (pointerIndex >= 0) {
            addPoint(event.getX(pointerIndex), event.getY(pointerIndex))
        }
    }

    private fun finishDrawing() {
        if (!drawing) return
        drawing = false
        activePointerId = MotionEvent.INVALID_POINTER_ID
        val normalizedPoints = normalizePoints()
        listener?.onDrawingCompleted(normalizedPoints)
    }

    private fun addPoint(x: Float, y: Float, startNewPath: Boolean = false) {
        if (!x.isFinite() || !y.isFinite()) return
        val last = points.lastOrNull()
        if (!startNewPath && last != null) {
            val dx = x - last.x
            val dy = y - last.y
            if (dx * dx + dy * dy < MIN_POINT_DISTANCE_SQUARED) return
        }
        if (points.size >= MAX_POINTS) return

        points.add(PointF(x, y))
        if (startNewPath) {
            path.moveTo(x, y)
        } else {
            path.lineTo(x, y)
        }
    }

    private fun normalizePoints(): List<DrawingPoint> {
        val scale = min(width, height).toFloat()
        if (scale <= 0f) return emptyList()
        return points.map { DrawingPoint(it.x / scale, it.y / scale) }
    }

    private companion object {
        const val MIN_POINT_DISTANCE_SQUARED = 0.25f
        const val MAX_POINTS = 5_000
    }
}
