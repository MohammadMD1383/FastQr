package ir.mmd.androidDev.fastQr.qr

import android.graphics.Bitmap
import androidx.core.graphics.ColorUtils
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.ReaderException
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer

enum class Scannability {
	/** Decodes, and has the contrast to do so in poor light too. */
	GOOD,
	
	/** Decodes, but the colors are close enough that a weak camera may struggle. */
	LOW_CONTRAST,
	
	/** Decodes, but is light on dark, which some older scanners refuse. */
	INVERTED,
	
	/** This app's own reader could not read it back. */
	UNREADABLE
}

object QrReader {
	private val hints = mapOf(
		DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
		DecodeHintType.TRY_HARDER to true,
		DecodeHintType.ALSO_INVERTED to true
	)
	
	/** The text of the first QR code found in [bitmap], or null. */
	fun read(bitmap: Bitmap): String? {
		val pixels = IntArray(bitmap.width * bitmap.height)
		bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
		// See-through areas would otherwise read as black.
		for (i in pixels.indices) {
			if (pixels[i] ushr 24 != 0xFF) pixels[i] = ColorUtils.compositeColors(pixels[i], QrStyle.WHITE)
		}
		val source = RGBLuminanceSource(bitmap.width, bitmap.height, pixels)
		for (binarizer in listOf(HybridBinarizer(source), GlobalHistogramBinarizer(source))) {
			try {
				return MultiFormatReader().decode(BinaryBitmap(binarizer), hints).text
			} catch (_: ReaderException) {
				// Try the next one.
			}
		}
		return null
	}
}

/** Renders the code the way a camera would see it and tries to read it back. */
fun QrScene.checkScannability(style: QrStyle, colors: QrColors): Scannability {
	// About five pixels per module: small enough to be a real test, large enough to be fair to big codes.
	val bitmap = toBitmap((side * 5).coerceAtLeast(240), colors)
	val decoded = QrReader.read(bitmap)
	bitmap.recycle()
	if (decoded != content) return Scannability.UNREADABLE
	
	val inks = buildList {
		add(colors.foreground)
		add(colors.eye)
		if (style.gradient != GradientKind.NONE) add(colors.gradientEnd)
	}
	val background = ColorUtils.setAlphaComponent(colors.background, 255)
	return when {
		inks.minOf { ColorUtils.calculateContrast(it, background) } < MIN_CONTRAST -> Scannability.LOW_CONTRAST
		inks.any { ColorUtils.calculateLuminance(it) > ColorUtils.calculateLuminance(background) } -> Scannability.INVERTED
		else -> Scannability.GOOD
	}
}

private const val MIN_CONTRAST = 3.0
