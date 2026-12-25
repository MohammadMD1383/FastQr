package ir.mmd.androidDev.fastQr.qr

import android.graphics.Path
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * A small path recorder, so that the screen, PNG and SVG outputs all come from the same geometry.
 *
 * Shapes are wound clockwise. Pass `hole = true` to wind one the other way and cut it out of its surroundings.
 */
class VectorPath {
	private var ops = ByteArray(256)
	private var opCount = 0
	private var values = FloatArray(1024)
	private var valueCount = 0
	
	val isEmpty get() = opCount == 0
	
	private fun op(op: Byte, vararg v: Float) {
		if (opCount == ops.size) ops = ops.copyOf(opCount * 2)
		ops[opCount++] = op
		if (valueCount + v.size > values.size) values = values.copyOf(values.size * 2)
		v.copyInto(values, valueCount)
		valueCount += v.size
	}
	
	fun moveTo(x: Float, y: Float) = op(MOVE, x, y)
	fun lineTo(x: Float, y: Float) = op(LINE, x, y)
	fun cubicTo(x1: Float, y1: Float, x2: Float, y2: Float, x: Float, y: Float) = op(CUBIC, x1, y1, x2, y2, x, y)
	fun close() = op(CLOSE)
	
	/** A rectangle whose corners are rounded individually, starting at the top left and going clockwise. */
	fun roundRect(
		left: Float, top: Float, right: Float, bottom: Float,
		tl: Float, tr: Float = tl, br: Float = tl, bl: Float = tl,
		hole: Boolean = false
	) {
		val k = 1 - KAPPA
		if (!hole) {
			moveTo(left + tl, top)
			lineTo(right - tr, top)
			if (tr > 0) cubicTo(right - tr * k, top, right, top + tr * k, right, top + tr)
			lineTo(right, bottom - br)
			if (br > 0) cubicTo(right, bottom - br * k, right - br * k, bottom, right - br, bottom)
			lineTo(left + bl, bottom)
			if (bl > 0) cubicTo(left + bl * k, bottom, left, bottom - bl * k, left, bottom - bl)
			lineTo(left, top + tl)
			if (tl > 0) cubicTo(left, top + tl * k, left + tl * k, top, left + tl, top)
		} else {
			moveTo(left + tl, top)
			if (tl > 0) cubicTo(left + tl * k, top, left, top + tl * k, left, top + tl)
			lineTo(left, bottom - bl)
			if (bl > 0) cubicTo(left, bottom - bl * k, left + bl * k, bottom, left + bl, bottom)
			lineTo(right - br, bottom)
			if (br > 0) cubicTo(right - br * k, bottom, right, bottom - br * k, right, bottom - br)
			lineTo(right, top + tr)
			if (tr > 0) cubicTo(right, top + tr * k, right - tr * k, top, right - tr, top)
		}
		close()
	}
	
	fun circle(cx: Float, cy: Float, r: Float, hole: Boolean = false) =
		roundRect(cx - r, cy - r, cx + r, cy + r, r, hole = hole)
	
	fun diamond(cx: Float, cy: Float, r: Float) {
		moveTo(cx, cy - r)
		lineTo(cx + r, cy)
		lineTo(cx, cy + r)
		lineTo(cx - r, cy)
		close()
	}
	
	/** A four-pointed star with sides that bow inwards. */
	fun sparkle(cx: Float, cy: Float, r: Float) {
		val c = r * 0.36f
		moveTo(cx, cy - r)
		cubicTo(cx + c * 0.6f, cy - c, cx + c, cy - c * 0.6f, cx + r, cy)
		cubicTo(cx + c, cy + c * 0.6f, cx + c * 0.6f, cy + c, cx, cy + r)
		cubicTo(cx - c * 0.6f, cy + c, cx - c, cy + c * 0.6f, cx - r, cy)
		cubicTo(cx - c, cy - c * 0.6f, cx - c * 0.6f, cy - c, cx, cy - r)
		close()
	}
	
	/** A circle with [bumps] soft waves along its edge. */
	fun cookie(cx: Float, cy: Float, r: Float, bumps: Int, depth: Float) {
		val steps = bumps * 12
		for (i in 0 until steps) {
			val angle = 2 * PI * i / steps - PI / 2
			val radius = r * (1 - depth / 2 + depth / 2 * cos(angle * bumps + PI / 2 * bumps).toFloat())
			val x = cx + radius * cos(angle).toFloat()
			val y = cy + radius * sin(angle).toFloat()
			if (i == 0) moveTo(x, y) else lineTo(x, y)
		}
		close()
	}
	
	/** The little triangle with one concave side that fills an inner corner at ([x], [y]). */
	fun fillet(x: Float, y: Float, dx: Float, dy: Float) {
		val k = 1 - KAPPA
		moveTo(x, y)
		// Keep the winding clockwise whichever corner this is.
		if (dx * dy > 0) {
			lineTo(x + dx, y)
			cubicTo(x + dx * k, y, x, y + dy * k, x, y + dy)
		} else {
			lineTo(x, y + dy)
			cubicTo(x, y + dy * k, x + dx * k, y, x + dx, y)
		}
		close()
	}
	
	fun toAndroidPath() = Path().also { path ->
		forEach { op, v, i ->
			when (op) {
				MOVE -> path.moveTo(v[i], v[i + 1])
				LINE -> path.lineTo(v[i], v[i + 1])
				CUBIC -> path.cubicTo(v[i], v[i + 1], v[i + 2], v[i + 3], v[i + 4], v[i + 5])
				CLOSE -> path.close()
			}
		}
	}
	
	fun toSvg() = buildString {
		forEach { op, v, i ->
			append(
				when (op) {
					MOVE -> 'M'
					LINE -> 'L'
					CUBIC -> 'C'
					else -> 'Z'
				}
			)
			for (j in 0 until argCount(op)) {
				if (j > 0) append(' ')
				append(v[i + j].svg())
			}
		}
	}
	
	private inline fun forEach(block: (op: Byte, values: FloatArray, index: Int) -> Unit) {
		var index = 0
		for (i in 0 until opCount) {
			block(ops[i], values, index)
			index += argCount(ops[i])
		}
	}
	
	private fun argCount(op: Byte) = when (op) {
		MOVE, LINE -> 2
		CUBIC -> 6
		else -> 0
	}
	
	companion object {
		private const val MOVE: Byte = 0
		private const val LINE: Byte = 1
		private const val CUBIC: Byte = 2
		private const val CLOSE: Byte = 3
		
		/** Distance of the control points that make a cubic curve look like a quarter circle. */
		private const val KAPPA = 0.5522848f
		
		internal fun Float.svg(): String =
			String.format(Locale.ROOT, "%.3f", this).trimEnd('0').trimEnd('.').let { if (it == "-0") "0" else it }
		
	}
}
