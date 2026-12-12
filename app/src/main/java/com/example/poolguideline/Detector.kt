package com.example.poolguideline

import android.graphics.Bitmap
import org.opencv.android.Utils
import org.opencv.core.Core
import org.opencv.core.Mat
import org.opencv.core.MatOfPoint
import org.opencv.core.Scalar
import org.opencv.imgproc.Imgproc

data class Detection(val table: Table, val cue: Ball?, val others: List<Ball>)

/** Prototype detector: felt bounds by color, balls by Hough circles. Works on a downscaled frame. */
class Detector {

    private val scale = 0.5f

    fun detect(frame: Bitmap): Detection? {
        val rgba = Mat()
        Utils.bitmapToMat(frame, rgba)
        val small = Mat()
        Imgproc.resize(rgba, small, org.opencv.core.Size(), scale.toDouble(), scale.toDouble(), Imgproc.INTER_AREA)
        rgba.release()

        val bgr = Mat()
        Imgproc.cvtColor(small, bgr, Imgproc.COLOR_RGBA2BGR)
        small.release()
        val hsv = Mat()
        Imgproc.cvtColor(bgr, hsv, Imgproc.COLOR_BGR2HSV)

        val table = findFelt(hsv, bgr.width(), bgr.height())
        if (table == null) {
            bgr.release(); hsv.release()
            return null
        }

        val gray = Mat()
        Imgproc.cvtColor(bgr, gray, Imgproc.COLOR_BGR2GRAY)
        Imgproc.medianBlur(gray, gray, 5)

        val tableW = table.right - table.left
        val estR = (tableW / 40f).coerceAtLeast(6f)
        val circles = Mat()
        Imgproc.HoughCircles(
            gray, circles, Imgproc.HOUGH_GRADIENT,
            1.0, (estR * 1.6).toDouble(), 100.0, 18.0,
            (estR * 0.7).toInt(), (estR * 1.4).toInt()
        )

        val balls = ArrayList<Ball>()
        for (i in 0 until circles.cols()) {
            val d = circles.get(0, i) ?: continue
            val cx = d[0].toFloat()
            val cy = d[1].toFloat()
            // Keep only circles inside the felt.
            if (cx < table.left || cx > table.right || cy < table.top || cy > table.bottom) continue
            balls.add(Ball(Pt(cx, cy), d[2].toFloat()))
        }

        // Cue ball heuristic: lowest saturation, highest brightness near the circle center.
        var cue: Ball? = null
        var bestScore = -1.0
        for (b in balls) {
            val v = meanHsv(hsv, b) ?: continue
            val score = v[2] - v[1] * 1.5
            if (v[1] < 60 && score > bestScore) {
                bestScore = score
                cue = b
            }
        }

        circles.release(); gray.release(); bgr.release(); hsv.release()

        val inv = 1f / scale
        fun up(b: Ball) = Ball(Pt(b.c.x * inv, b.c.y * inv), b.r * inv)
        val t = Table(table.left * inv, table.top * inv, table.right * inv, table.bottom * inv)
        return Detection(t, cue?.let(::up), balls.filter { it !== cue }.map(::up))
    }

    private fun meanHsv(hsv: Mat, b: Ball): DoubleArray? {
        val r = (b.r * 0.5f).toInt().coerceAtLeast(1)
        val x0 = (b.c.x - r).toInt().coerceAtLeast(0)
        val y0 = (b.c.y - r).toInt().coerceAtLeast(0)
        val x1 = (b.c.x + r).toInt().coerceAtMost(hsv.cols() - 1)
        val y1 = (b.c.y + r).toInt().coerceAtMost(hsv.rows() - 1)
        if (x1 <= x0 || y1 <= y0) return null
        val roi = hsv.submat(y0, y1, x0, x1)
        val m = Core.mean(roi)
        roi.release()
        return doubleArrayOf(m.`val`[0], m.`val`[1], m.`val`[2])
    }

    /** Finds the largest blob of typical felt colors (blue or green) and returns its bounding box. */
    private fun findFelt(hsv: Mat, w: Int, h: Int): Table? {
        val mask = Mat()
        val blue = Mat()
        val green = Mat()
        Core.inRange(hsv, Scalar(85.0, 80.0, 50.0), Scalar(125.0, 255.0, 255.0), blue)
        Core.inRange(hsv, Scalar(40.0, 80.0, 40.0), Scalar(85.0, 255.0, 255.0), green)
        Core.bitwise_or(blue, green, mask)
        blue.release(); green.release()

        val kernel = Imgproc.getStructuringElement(Imgproc.MORPH_RECT, org.opencv.core.Size(9.0, 9.0))
        Imgproc.morphologyEx(mask, mask, Imgproc.MORPH_CLOSE, kernel)
        kernel.release()

        val contours = ArrayList<MatOfPoint>()
        Imgproc.findContours(mask, contours, Mat(), Imgproc.RETR_EXTERNAL, Imgproc.CHAIN_APPROX_SIMPLE)
        mask.release()

        var bestArea = 0.0
        var rect: org.opencv.core.Rect? = null
        for (c in contours) {
            val a = Imgproc.contourArea(c)
            if (a > bestArea) {
                bestArea = a
                rect = Imgproc.boundingRect(c)
            }
            c.release()
        }
        if (rect == null || bestArea < w * h * 0.1) return null
        return Table(
            rect.x.toFloat(), rect.y.toFloat(),
            (rect.x + rect.width).toFloat(), (rect.y + rect.height).toFloat()
        )
    }
}
