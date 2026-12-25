package ir.mmd.androidDev.fastQr.qr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import java.io.IOException
import kotlin.math.max

object ImageLoader {
	/** Loads a picture from another app, shrunk so that its longer side is about [maxSide]. Null if unreadable. */
	fun load(context: Context, uri: Uri, maxSide: Int): Bitmap? =
		try {
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
				ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
					decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
					decoder.setTargetSampleSize(sampleSize(info.size.width, info.size.height, maxSide))
				}
			} else {
				val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
				open(context, uri) { BitmapFactory.decodeStream(it, null, bounds) }
				val options = BitmapFactory.Options()
					.apply { inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, maxSide) }
				open(context, uri) { BitmapFactory.decodeStream(it, null, options) }
			}
		} catch (_: IOException) {
			null
		} catch (_: SecurityException) {
			null
		}
	
	private fun <T> open(context: Context, uri: Uri, block: (java.io.InputStream) -> T) =
		context.contentResolver.openInputStream(uri)?.use(block)
	
	private fun sampleSize(width: Int, height: Int, maxSide: Int): Int {
		var sample = 1
		while (max(width, height) / (sample * 2) >= maxSide) sample *= 2
		return sample
	}
}
