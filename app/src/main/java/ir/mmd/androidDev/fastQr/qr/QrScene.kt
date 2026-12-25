package ir.mmd.androidDev.fastQr.qr

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.util.Base64
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withScale
import androidx.core.graphics.withTranslation
import ir.mmd.androidDev.fastQr.qr.VectorPath.Companion.svg
import java.io.ByteArrayOutputStream
import kotlin.math.hypot

/**
 * A styled QR code, laid out in module units and ready to be drawn at any size.
 *
 * Building one is the expensive part, so do it off the main thread and keep the result.
 */
class QrScene private constructor(
	val content: String,
	val matrix: QrMatrix,
	private val style: QrStyle,
	private val logo: Bitmap?
) {
	private val body = buildBody()
	private val eyes = buildEyes()
	private val bodyPath = body.toAndroidPath()
	private val eyesPath = eyes.toAndroidPath()
	
	/** Side of the whole picture in modules, including the border. */
	val side = matrix.size + 2 * style.quietZone
	
	val hasLogo get() = logo != null
	
	fun draw(canvas: Canvas, sizePx: Float, colors: QrColors, transparent: Boolean = false) {
		val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
		canvas.withScale(sizePx / side, sizePx / side) {
			if (!transparent) {
				paint.color = colors.background
				drawRect(0f, 0f, side.toFloat(), side.toFloat(), paint)
			}
			withTranslation(style.quietZone.toFloat(), style.quietZone.toFloat()) {
				paint.color = colors.foreground
				paint.shader = shader(colors)
				drawPath(bodyPath, paint)
				paint.shader = null
				paint.color = colors.eye
				drawPath(eyesPath, paint)
				if (logo != null) {
					paint.color = QrStyle.BLACK
					drawBitmap(logo, null, logoRect(), paint)
				}
			}
		}
	}
	
	/** Draws only the [count] modules from ([x], [y]) on, without a background. Used for close-ups of a style. */
	fun drawRegion(canvas: Canvas, sizePx: Float, x: Float, y: Float, count: Float, ink: Int) {
		val paint = Paint(Paint.ANTI_ALIAS_FLAG)
		paint.color = ink
		canvas.withScale(sizePx / count, sizePx / count) {
			clipRect(0f, 0f, count, count)
			translate(-x, -y)
			drawPath(bodyPath, paint)
			drawPath(eyesPath, paint)
		}
	}
	
	fun toBitmap(sizePx: Int, colors: QrColors, transparent: Boolean = false): Bitmap =
		createBitmap(sizePx, sizePx).also { draw(Canvas(it), sizePx.toFloat(), colors, transparent) }
	
	fun toSvg(sizePx: Int, colors: QrColors, transparent: Boolean = false) = buildString {
		val size = matrix.size
		append("""<svg xmlns="http://www.w3.org/2000/svg" width="$sizePx" height="$sizePx" """)
		append("""viewBox="${-style.quietZone} ${-style.quietZone} $side $side">""")
		val fill = when (style.gradient) {
			GradientKind.NONE -> colors.foreground.hex()
			else -> "url(#g)"
		}
		val stops =
			"""<stop offset="0" stop-color="${colors.foreground.hex()}"/><stop offset="1" stop-color="${colors.gradientEnd.hex()}"/>"""
		when (style.gradient) {
			GradientKind.NONE -> Unit
			GradientKind.DIAGONAL ->
				append("""<defs><linearGradient id="g" gradientUnits="userSpaceOnUse" x1="0" y1="0" x2="$size" y2="$size">$stops</linearGradient></defs>""")
			GradientKind.VERTICAL ->
				append("""<defs><linearGradient id="g" gradientUnits="userSpaceOnUse" x1="0" y1="0" x2="0" y2="$size">$stops</linearGradient></defs>""")
			GradientKind.RADIAL ->
				append("""<defs><radialGradient id="g" gradientUnits="userSpaceOnUse" cx="${size / 2f}" cy="${size / 2f}" r="${radialRadius().svg()}">$stops</radialGradient></defs>""")
		}
		if (!transparent) {
			append("""<rect x="${-style.quietZone}" y="${-style.quietZone}" width="$side" height="$side" fill="${colors.background.hex()}"/>""")
		}
		append("""<path fill="$fill" d="${body.toSvg()}"/>""")
		append("""<path fill="${colors.eye.hex()}" d="${eyes.toSvg()}"/>""")
		if (logo != null) {
			val png = ByteArrayOutputStream().also { logo.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
			val rect = logoRect()
			append("""<image x="${rect.left.svg()}" y="${rect.top.svg()}" width="${rect.width().svg()}" height="${rect.height().svg()}" """)
			append("""href="data:image/png;base64,${Base64.encodeToString(png, Base64.NO_WRAP)}"/>""")
		}
		append("</svg>")
	}
	
	private fun shader(colors: QrColors): Shader? {
		val size = matrix.size.toFloat()
		val start = colors.foreground
		val end = colors.gradientEnd
		return when (style.gradient) {
			GradientKind.NONE -> null
			GradientKind.DIAGONAL -> LinearGradient(0f, 0f, size, size, start, end, Shader.TileMode.CLAMP)
			GradientKind.VERTICAL -> LinearGradient(0f, 0f, 0f, size, start, end, Shader.TileMode.CLAMP)
			GradientKind.RADIAL ->
				RadialGradient(size / 2, size / 2, radialRadius(), start, end, Shader.TileMode.CLAMP)
		}
	}
	
	private fun radialRadius() = hypot(matrix.size / 2f, matrix.size / 2f)
	
	// The logo covers about a fifth of the width, which the two highest correction levels can make up for.
	private val holeSide = logo?.let { (matrix.size * LOGO_FRACTION).toInt().let { side -> if (side % 2 == 0) side + 1 else side } } ?: 0
	
	private fun inHole(x: Int, y: Int): Boolean {
		val start = (matrix.size - holeSide) / 2
		return x in start until start + holeSide && y in start until start + holeSide
	}
	
	private fun logoRect(): RectF {
		val start = (matrix.size - holeSide) / 2f + LOGO_PADDING
		return RectF(start, start, matrix.size - start, matrix.size - start)
	}
	
	private fun isData(x: Int, y: Int) = matrix[x, y] && !matrix.isEye(x, y) && !inHole(x, y)
	
	private fun buildBody() = VectorPath().apply {
		for (y in 0 until matrix.size) for (x in 0 until matrix.size) {
			val left = x.toFloat()
			val top = y.toFloat()
			if (!isData(x, y)) {
				if (style.module == ModuleShape.FLUID && !matrix.isEye(x, y) && !inHole(x, y)) fillets(x, y)
				continue
			}
			when (style.module) {
				ModuleShape.SQUARE -> roundRect(left, top, left + 1, top + 1, 0f)
				ModuleShape.ROUNDED -> roundRect(left + .04f, top + .04f, left + .96f, top + .96f, .28f)
				ModuleShape.DOTS -> circle(left + .5f, top + .5f, .46f)
				ModuleShape.DIAMOND -> diamond(left + .5f, top + .5f, .62f)
				ModuleShape.SPARKLE -> sparkle(left + .5f, top + .5f, .68f)
				ModuleShape.FLUID -> {
					val up = isData(x, y - 1)
					val down = isData(x, y + 1)
					val before = isData(x - 1, y)
					val after = isData(x + 1, y)
					fun corner(a: Boolean, b: Boolean) = if (a || b) 0f else .5f
					roundRect(
						left, top, left + 1, top + 1,
						corner(up, before), corner(up, after), corner(down, after), corner(down, before)
					)
				}
				// A bar is drawn once, from its first module.
				ModuleShape.BARS_VERTICAL -> if (!isData(x, y - 1)) {
					var end = y + 1
					while (isData(x, end)) end++
					roundRect(left + .1f, top + .04f, left + .9f, end - .04f, .4f)
				}
				ModuleShape.BARS_HORIZONTAL -> if (!isData(x - 1, y)) {
					var end = x + 1
					while (isData(end, y)) end++
					roundRect(left + .04f, top + .1f, end - .04f, top + .9f, .4f)
				}
			}
		}
	}
	
	/** Softens the inner corners between neighbors so that connected modules look poured rather than stacked. */
	private fun VectorPath.fillets(x: Int, y: Int) {
		val up = isData(x, y - 1)
		val down = isData(x, y + 1)
		val before = isData(x - 1, y)
		val after = isData(x + 1, y)
		val left = x.toFloat()
		val top = y.toFloat()
		val r = .3f
		if (up && before && isData(x - 1, y - 1)) fillet(left, top, r, r)
		if (up && after && isData(x + 1, y - 1)) fillet(left + 1, top, -r, r)
		if (down && after && isData(x + 1, y + 1)) fillet(left + 1, top + 1, -r, -r)
		if (down && before && isData(x - 1, y + 1)) fillet(left, top + 1, r, -r)
	}
	
	private fun buildEyes() = VectorPath().apply {
		val far = (matrix.size - QrMatrix.EYE).toFloat()
		eye(0f, 0f, flipX = false, flipY = false)
		eye(far, 0f, flipX = true, flipY = false)
		eye(0f, far, flipX = false, flipY = true)
	}
	
	private fun VectorPath.eye(x: Float, y: Float, flipX: Boolean, flipY: Boolean) {
		fun leaf(inset: Float, radius: Float, tip: Float, hole: Boolean) {
			// The sharp corner points towards the middle of the code.
			fun corner(right: Boolean, bottom: Boolean) = if (right != flipX && bottom != flipY) tip else radius
			roundRect(
				x + inset, y + inset, x + 7 - inset, y + 7 - inset,
				corner(right = false, bottom = false), corner(right = true, bottom = false),
				corner(right = true, bottom = true), corner(right = false, bottom = true),
				hole
			)
		}
		
		fun ring(outer: Float, inner: Float) {
			roundRect(x, y, x + 7, y + 7, outer)
			roundRect(x + 1, y + 1, x + 6, y + 6, inner, hole = true)
		}
		when (style.eyeFrame) {
			EyeFrameShape.SQUARE -> ring(0f, 0f)
			EyeFrameShape.ROUNDED -> ring(1.6f, .8f)
			EyeFrameShape.SQUIRCLE -> ring(2.5f, 1.6f)
			EyeFrameShape.CIRCLE -> ring(3.5f, 2.5f)
			EyeFrameShape.LEAF -> {
				leaf(0f, 2.6f, .3f, hole = false)
				leaf(1f, 1.7f, .1f, hole = true)
			}
		}
		when (style.eyeBall) {
			EyeBallShape.SQUARE -> {
				// Readers also look for the gap along the diagonal, where a full square would nearly touch a round ring.
				val inset = if (style.eyeFrame == EyeFrameShape.CIRCLE) 2.2f else 2f
				roundRect(x + inset, y + inset, x + 7 - inset, y + 7 - inset, 0f)
			}
			EyeBallShape.ROUNDED -> roundRect(x + 2, y + 2, x + 5, y + 5, .8f)
			EyeBallShape.CIRCLE -> circle(x + 3.5f, y + 3.5f, 1.55f)
			EyeBallShape.LEAF -> leaf(2f, 1.3f, .1f, hole = false)
			EyeBallShape.COOKIE -> cookie(x + 3.5f, y + 3.5f, 1.75f, 8, .18f)
		}
	}
	
	companion object {
		private const val LOGO_FRACTION = .22f
		private const val LOGO_PADDING = .6f
		
		/** Returns null when [content] is empty or does not fit into a QR code. */
		fun create(content: String, style: QrStyle, logo: Bitmap? = null): QrScene? {
			val level = if (logo != null) ErrorCorrection.HIGH else style.errorCorrection
			val matrix = QrMatrix.encode(content, level) ?: return null
			// Without enough redundancy a logo would destroy the code, so very long content goes without one.
			val safeLogo = logo.takeIf { matrix.errorCorrection >= ErrorCorrection.QUARTILE }
			return QrScene(content, matrix, style, safeLogo)
		}
		
		private fun Int.hex() = "#%06X".format(this and 0xFFFFFF)
	}
}
