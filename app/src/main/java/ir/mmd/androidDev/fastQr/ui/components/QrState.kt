package ir.mmd.androidDev.fastQr.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.createBitmap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.mmd.androidDev.fastQr.content.ContentType
import ir.mmd.androidDev.fastQr.content.QrContent
import ir.mmd.androidDev.fastQr.qr.LogoKind
import ir.mmd.androidDev.fastQr.qr.QrColors
import ir.mmd.androidDev.fastQr.qr.QrScene
import ir.mmd.androidDev.fastQr.qr.QrStyle
import ir.mmd.androidDev.fastQr.qr.Scannability
import ir.mmd.androidDev.fastQr.qr.checkScannability
import ir.mmd.androidDev.fastQr.qr.resolveColors
import ir.mmd.androidDev.fastQr.stores
import ir.mmd.androidDev.fastQr.ui.icon
import ir.mmd.androidDev.fastQr.ui.theme.LocalQrColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Immutable
data class QrState(
	/** Null while there is nothing to show, or when the content is [tooLong]. */
	val scene: QrScene?,
	val colors: QrColors,
	val style: QrStyle,
	val tooLong: Boolean
)

/** Lays out [content] in the background and keeps showing the previous code until the new one is ready. */
@Composable
fun rememberQrState(content: String, style: QrStyle): QrState {
	val context = LocalContext.current
	val colors = style.resolveColors(LocalQrColors.current)
	val picture by context.stores.logo.collectAsStateWithLifecycle()
	val type = remember(content) { QrContent.parse(content).type }
	val logo = remember(style.logo, picture, type, colors.eye, colors.background) {
		when (style.logo) {
			LogoKind.NONE -> null
			LogoKind.AUTO -> typeLogo(context, type, colors)
			LogoKind.IMAGE -> picture
		}
	}
	
	var state by remember { mutableStateOf(QrState(null, colors, style, false)) }
	// Colors only matter when painting, so they are left out of the key and applied right away below.
	val geometry = style.copy(themeColors = true, foreground = 0, gradientEnd = 0, eyeColor = 0, background = 0)
	LaunchedEffect(content, geometry, logo) {
		val scene = withContext(Dispatchers.Default) { QrScene.create(content, style, logo) }
		state = QrState(scene, colors, style, scene == null && content.isNotEmpty())
	}
	return state.copy(colors = colors, style = style)
}

/** Null while the check is running. */
@Composable
fun rememberScannability(state: QrState): Scannability? {
	val result by produceState<Scannability?>(null, state.scene, state.colors) {
		value = null
		val scene = state.scene ?: return@produceState
		// Wait for a pause in typing or dragging a slider.
		delay(250)
		value = withContext(Dispatchers.Default) { scene.checkScannability(state.style, state.colors) }
	}
	return result
}

private fun typeLogo(context: Context, type: ContentType, colors: QrColors): Bitmap {
	val size = 256
	val bitmap = createBitmap(size, size)
	val canvas = Canvas(bitmap)
	val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colors.eye }
	canvas.drawRoundRect(0f, 0f, size.toFloat(), size.toFloat(), size * .32f, size * .32f, paint)
	val icon = ResourcesCompat.getDrawable(context.resources, type.icon, null)!!.mutate()
	icon.setTint(colors.background)
	val inset = size / 5
	icon.setBounds(inset, inset, size - inset, size - inset)
	icon.draw(canvas)
	return bitmap
}
