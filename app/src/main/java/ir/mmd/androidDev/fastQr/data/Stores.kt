package ir.mmd.androidDev.fastQr.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Shader
import android.net.Uri
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.Serializer
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStoreFile
import ir.mmd.androidDev.fastQr.qr.ImageLoader
import ir.mmd.androidDev.fastQr.qr.QrMatrix
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import kotlin.math.min

/** Everything the app remembers. There is one instance, owned by the application. */
class Stores(private val context: Context) {
	private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
	
	private val settingsStore = jsonStore("settings.json", AppSettings.serializer(), AppSettings())
	
	// The name is also listed in the backup rules: history can hold passwords and stays on the device.
	private val historyStore = jsonStore("history.json", History.serializer(), History())
	
	/** Null until the file has been read, which takes a few milliseconds after launch. */
	val settings: StateFlow<AppSettings?> = settingsStore.data.stateIn(scope, SharingStarted.Eagerly, null)
	val history: Flow<History> = historyStore.data
	
	private val logoFile = File(context.filesDir, "logo.png")
	private val mutableLogo = MutableStateFlow<Bitmap?>(null)
	
	/** The picture the user has chosen for the middle of the code. */
	val logo = mutableLogo.asStateFlow()
	
	init {
		scope.launch {
			if (logoFile.exists()) mutableLogo.value = BitmapFactory.decodeFile(logoFile.path)
		}
	}
	
	fun updateSettings(transform: (AppSettings) -> AppSettings) {
		scope.launch { settingsStore.updateData(transform) }
	}
	
	fun updateHistory(transform: (History) -> History) {
		scope.launch { historyStore.updateData(transform) }
	}
	
	/** Remembers [content] unless the user has turned history off. */
	fun remember(content: String) {
		if (content.isEmpty() || content.length > QrMatrix.MAX_LENGTH) return
		scope.launch {
			if (settingsStore.data.first().keepHistory) {
				historyStore.updateData { it.add(content, System.currentTimeMillis()) }
			}
		}
	}
	
	/** Copies the picture at [uri] into the app, cropped to a square. Returns false if it cannot be read. */
	suspend fun setLogo(uri: Uri): Boolean = withContext(Dispatchers.IO) {
		val source = ImageLoader.load(context, uri, LOGO_SIZE * 2) ?: return@withContext false
		val side = min(source.width, source.height)
		val square = Bitmap.createBitmap(source, (source.width - side) / 2, (source.height - side) / 2, side, side)
			.scale(LOGO_SIZE, LOGO_SIZE)
		val rounded = createBitmap(LOGO_SIZE, LOGO_SIZE).also { target ->
			val paint = Paint(Paint.ANTI_ALIAS_FLAG)
			paint.shader = BitmapShader(
				square, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP
			)
			val radius = LOGO_SIZE * .25f
			Canvas(target)
				.drawRoundRect(0f, 0f, LOGO_SIZE.toFloat(), LOGO_SIZE.toFloat(), radius, radius, paint)
		}
		logoFile.outputStream().use { rounded.compress(Bitmap.CompressFormat.PNG, 100, it) }
		mutableLogo.value = rounded
		true
	}
	
	private fun <T> jsonStore(name: String, serializer: KSerializer<T>, default: T): DataStore<T> =
		DataStoreFactory.create(
			serializer = JsonSerializer(serializer, default),
			corruptionHandler = ReplaceFileCorruptionHandler { default },
			scope = scope,
			produceFile = { context.dataStoreFile(name) }
		)
	
	private class JsonSerializer<T>(private val serializer: KSerializer<T>, override val defaultValue: T) :
		Serializer<T> {
		override suspend fun readFrom(input: InputStream): T =
			try {
				json.decodeFromString(serializer, input.readBytes().decodeToString())
			} catch (e: SerializationException) {
				throw CorruptionException("Unreadable file", e)
			}
		
		override suspend fun writeTo(t: T, output: OutputStream) =
			output.write(json.encodeToString(serializer, t).encodeToByteArray())
	}
	
	private companion object {
		const val LOGO_SIZE = 256
		
		// Lenient about unknown names, so that settings survive both upgrades and downgrades.
		val json = Json {
			ignoreUnknownKeys = true
			coerceInputValues = true
		}
	}
}
