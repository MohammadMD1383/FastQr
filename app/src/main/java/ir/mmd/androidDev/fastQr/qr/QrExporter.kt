package ir.mmd.androidDev.fastQr.qr

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import androidx.core.content.FileProvider
import ir.mmd.androidDev.fastQr.R
import ir.mmd.androidDev.fastQr.data.AppSettings
import ir.mmd.androidDev.fastQr.data.ExportFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.io.OutputStream

/** Turns a scene into files. */
class QrExporter(private val context: Context) {
	val ExportFormat.mimeType get() = if (this == ExportFormat.PNG) "image/png" else "image/svg+xml"
	
	fun fileName(settings: AppSettings) =
		"FastQr_${System.currentTimeMillis()}.${settings.exportFormat.name.lowercase()}"
	
	/** Saves into the shared Pictures or Download folder. */
	@RequiresApi(Build.VERSION_CODES.Q)
	suspend fun save(scene: QrScene, colors: QrColors, settings: AppSettings) = withContext(Dispatchers.IO) {
		val png = settings.exportFormat == ExportFormat.PNG
		val collection =
			if (png) MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
			else MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
		val folder = if (png) Environment.DIRECTORY_PICTURES else Environment.DIRECTORY_DOWNLOADS
		val values = ContentValues().apply {
			put(MediaStore.MediaColumns.DISPLAY_NAME, fileName(settings))
			put(MediaStore.MediaColumns.MIME_TYPE, settings.exportFormat.mimeType)
			put(MediaStore.MediaColumns.RELATIVE_PATH, "$folder/FastQr")
			put(MediaStore.MediaColumns.IS_PENDING, 1)
		}
		val resolver = context.contentResolver
		val uri = resolver.insert(collection, values) ?: throw IOException("No place to save to")
		try {
			saveTo(uri, scene, colors, settings)
			values.clear()
			values.put(MediaStore.MediaColumns.IS_PENDING, 0)
			resolver.update(uri, values, null, null)
		} catch (e: IOException) {
			resolver.delete(uri, null, null)
			throw e
		}
	}
	
	/** Saves to a place the user has picked. */
	suspend fun saveTo(uri: Uri, scene: QrScene, colors: QrColors, settings: AppSettings) =
		withContext(Dispatchers.IO) {
			val stream = context.contentResolver.openOutputStream(uri) ?: throw IOException("Cannot write to $uri")
			stream.use { write(it, scene, colors, settings) }
		}
	
	suspend fun shareIntent(scene: QrScene, colors: QrColors, settings: AppSettings): Intent {
		val uri = cache(scene, colors, settings)
		val send = Intent(Intent.ACTION_SEND)
			.setType(settings.exportFormat.mimeType)
			.putExtra(Intent.EXTRA_STREAM, uri)
			.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
		// The clip data gives the share sheet its preview.
		send.clipData = ClipData.newRawUri(null, uri)
		return Intent.createChooser(send, null)
	}
	
	suspend fun copy(scene: QrScene, colors: QrColors, settings: AppSettings) {
		// Nothing accepts a pasted SVG, so the clipboard always gets a PNG.
		val uri = cache(scene, colors, settings.copy(exportFormat = ExportFormat.PNG))
		context.getSystemService(ClipboardManager::class.java)
			.setPrimaryClip(ClipData.newUri(context.contentResolver, context.getString(R.string.qr_code), uri))
	}
	
	private suspend fun cache(scene: QrScene, colors: QrColors, settings: AppSettings): Uri =
		withContext(Dispatchers.IO) {
			val folder = File(context.cacheDir, "shared").apply { mkdirs() }
			val dayAgo = System.currentTimeMillis() - 24 * 60 * 60 * 1000
			folder.listFiles()?.forEach { if (it.lastModified() < dayAgo) it.delete() }
			val file = File(folder, fileName(settings))
			file.outputStream().use { write(it, scene, colors, settings) }
			FileProvider.getUriForFile(context, "${context.packageName}.files", file)
		}
	
	private fun write(stream: OutputStream, scene: QrScene, colors: QrColors, settings: AppSettings) {
		when (settings.exportFormat) {
			ExportFormat.PNG -> {
				val bitmap = scene.toBitmap(settings.exportSize, colors, settings.transparentExport)
				bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
				bitmap.recycle()
			}
			
			ExportFormat.SVG ->
				stream.write(scene.toSvg(settings.exportSize, colors, settings.transparentExport).toByteArray())
		}
	}
}
