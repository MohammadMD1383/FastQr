package ir.mmd.androidDev.fastQr.qr

import com.google.zxing.EncodeHintType
import com.google.zxing.WriterException
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.google.zxing.qrcode.encoder.Encoder

/** The modules of a QR code without any border. */
class QrMatrix(val size: Int, val errorCorrection: ErrorCorrection, private val modules: BooleanArray) {
	operator fun get(x: Int, y: Int) = x in 0 until size && y in 0 until size && modules[y * size + x]
	
	/** True for the three 7x7 finder patterns, which are drawn separately. */
	fun isEye(x: Int, y: Int) =
		(x < EYE && y < EYE) || (x >= size - EYE && y < EYE) || (x < EYE && y >= size - EYE)
	
	companion object {
		const val EYE = 7
		
		/** No QR code holds more characters than this, and only if they are all digits. */
		const val MAX_LENGTH = 7089
		
		/**
		 * Encodes [content], or returns null when it is empty or too long for any QR code.
		 *
		 * Long content that does not fit at the [requested] level falls back to a lower one rather than failing.
		 */
		fun encode(content: String, requested: ErrorCorrection): QrMatrix? {
			if (content.isEmpty() || content.length > MAX_LENGTH) return null
			val hints = buildMap<EncodeHintType, Any> {
				// Plain ASCII needs no charset marker, and some older readers choke on it.
				if (content.any { it.code > 127 }) put(EncodeHintType.CHARACTER_SET, "UTF-8")
			}
			for (level in ErrorCorrection.entries.filter { it <= requested }.reversed()) {
				val matrix = try {
					Encoder.encode(content, level.toZxing(), hints).matrix
				} catch (_: WriterException) {
					continue
				}
				val size = matrix.width
				return QrMatrix(size, level, BooleanArray(size * size) { matrix[it % size, it / size].toInt() == 1 })
			}
			return null
		}
		
		private fun ErrorCorrection.toZxing() = when (this) {
			ErrorCorrection.LOW -> ErrorCorrectionLevel.L
			ErrorCorrection.MEDIUM -> ErrorCorrectionLevel.M
			ErrorCorrection.QUARTILE -> ErrorCorrectionLevel.Q
			ErrorCorrection.HIGH -> ErrorCorrectionLevel.H
		}
	}
}
