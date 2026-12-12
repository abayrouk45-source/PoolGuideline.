package com.example.poolguideline

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View

/** Transparent, non-touchable view that draws the suggested shot. */
class OverlayView(context: Context) : View(context) {

    @Volatile
    var shot: Shot? = null
        set(value) {
            field = value
            postInvalidate()
        }

    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        strokeWidth = 4f
        style = Paint.Style.STROKE
    }
    private val pocketLine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.YELLOW
        strokeWidth = 4f
        style = Paint.Style.STROKE
    }
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.CYAN
        strokeWidth = 4f
        style = Paint.Style.STROKE
    }

    override fun onDraw(canvas: Canvas) {
        val s = shot ?: return
        canvas.drawLine(s.cue.x, s.cue.y, s.ghost.x, s.ghost.y, line)
        canvas.drawCircle(s.ghost.x, s.ghost.y, s.target.r, ring)
        canvas.drawLine(s.target.c.x, s.target.c.y, s.pocket.x, s.pocket.y, pocketLine)
    }
}
