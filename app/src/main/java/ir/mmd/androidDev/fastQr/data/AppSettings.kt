package ir.mmd.androidDev.fastQr.data

import ir.mmd.androidDev.fastQr.qr.QrStyle
import kotlinx.serialization.Serializable

enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class Accent { VIOLET, OCEAN, MINT, SUNSET }

enum class ExportFormat { PNG, SVG }

@Serializable
data class AppSettings(
	val style: QrStyle = QrStyle(),
	/** Looks the user has saved, newest first. */
	val savedStyles: List<QrStyle> = emptyList(),
	
	val themeMode: ThemeMode = ThemeMode.SYSTEM,
	/** Take colors from the wallpaper where the system can, instead of [accent]. */
	val dynamicColor: Boolean = true,
	val accent: Accent = Accent.VIOLET,
	val pureBlack: Boolean = false,
	
	/** Turn the screen up while a code is being shown. */
	val boostBrightness: Boolean = true,
	val showContent: Boolean = true,
	
	val exportFormat: ExportFormat = ExportFormat.PNG,
	val exportSize: Int = 1024,
	val transparentExport: Boolean = false,
	
	val keepHistory: Boolean = true
) {
	companion object {
		val EXPORT_SIZES = listOf(512, 1024, 2048, 4096)
		const val MAX_SAVED_STYLES = 12
	}
}
