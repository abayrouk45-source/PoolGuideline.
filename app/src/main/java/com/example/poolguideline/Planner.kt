package com.example.poolguideline

import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.hypot

data class Pt(val x: Float, val y: Float)

data class Ball(val c: Pt, val r: Float)

/** Felt bounds in screen pixels. */
data class Table(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    fun pockets(): List<Pt> {
        val mx = (left + right) / 2f
        return listOf(
            Pt(left, top), Pt(mx, top), Pt(right, top),
            Pt(left, bottom), Pt(mx, bottom), Pt(right, bottom)
        )
    }
}

data class Shot(
    val cue: Pt,
    val ghost: Pt,
    val target: Ball,
    val pocket: Pt,
    val cutAngleDeg: Float,
    val score: Float
)

/**
 * Idealized geometry only: ghost-ball aim for each (ball, pocket) pair.
 * Ignores obstruction, spin, speed and cushions.
 */
object Planner {

    fun best(cue: Ball, others: List<Ball>, table: Table): Shot? {
        var best: Shot? = null
        for (b in others) {
            for (p in table.pockets()) {
                val shot = evaluate(cue, b, p, others) ?: continue
                if (best == null || shot.score > best.score) best = shot
            }
        }
        return best
    }

    private fun evaluate(cue: Ball, b: Ball, pocket: Pt, all: List<Ball>): Shot? {
        val dx = pocket.x - b.c.x
        val dy = pocket.y - b.c.y
        val dist = hypot(dx, dy)
        if (dist < 1f) return null
        val ux = dx / dist
        val uy = dy / dist
        val gr = cue.r + b.r
        val ghost = Pt(b.c.x - ux * gr, b.c.y - uy * gr)

        val ax = ghost.x - cue.c.x
        val ay = ghost.y - cue.c.y
        val aLen = hypot(ax, ay)
        if (aLen < 1f) return null

        // Cut angle between cue->ghost direction and ball->pocket direction.
        val cos = ((ax / aLen) * ux + (ay / aLen) * uy).coerceIn(-1f, 1f)
        val angle = Math.toDegrees(acos(cos).toDouble()).toFloat()
        if (angle > 75f) return null

        // Reject if another ball sits on the cue->ghost path.
        for (o in all) {
            if (o === b) continue
            if (distToSegment(o.c, cue.c, ghost) < o.r + cue.r) return null
        }

        val score = 100f - angle - (aLen + dist) * 0.01f
        return Shot(cue.c, ghost, b, pocket, angle, score)
    }

    private fun distToSegment(p: Pt, a: Pt, b: Pt): Float {
        val vx = b.x - a.x
        val vy = b.y - a.y
        val len2 = vx * vx + vy * vy
        if (len2 == 0f) return hypot(p.x - a.x, p.y - a.y)
        val t = (((p.x - a.x) * vx + (p.y - a.y) * vy) / len2).coerceIn(0f, 1f)
        return abs(hypot(p.x - (a.x + t * vx), p.y - (a.y + t * vy)))
    }
}
