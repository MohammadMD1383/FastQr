package ir.mmd.androidDev.fastQr.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import ir.mmd.androidDev.fastQr.data.Accent
import ir.mmd.androidDev.fastQr.data.AppSettings
import ir.mmd.androidDev.fastQr.data.ThemeMode
import ir.mmd.androidDev.fastQr.qr.QrColors

/** The colors of codes that match the app theme. */
val LocalQrColors = staticCompositionLocalOf<QrColors> { error("No FastQrTheme") }

@Composable
fun AppSettings.isDark() = when (themeMode) {
	ThemeMode.SYSTEM -> isSystemInDarkTheme()
	ThemeMode.LIGHT -> false
	ThemeMode.DARK -> true
}

@Composable
fun FastQrTheme(settings: AppSettings, content: @Composable () -> Unit) {
	val dark = settings.isDark()
	val light = colorScheme(settings, dark = false)
	// Codes stay dark on light even in the dark theme, because many scanners cannot read the opposite.
	val qrColors = remember(light) {
		QrColors(
			foreground = light.primary.toArgb(),
			gradientEnd = light.tertiary.toArgb(),
			eye = light.onPrimaryContainer.toArgb(),
			background = light.surfaceContainerLowest.toArgb()
		)
	}
	
	CompositionLocalProvider(LocalQrColors provides qrColors) {
		MaterialExpressiveTheme(
			colorScheme = when {
				!dark -> light
				settings.pureBlack -> colorScheme(settings, dark = true).pureBlack()
				else -> colorScheme(settings, dark = true)
			},
			motionScheme = MotionScheme.expressive(),
			typography = Typography,
			content = content
		)
	}
}

@Composable
private fun colorScheme(settings: AppSettings, dark: Boolean): ColorScheme {
	if (settings.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
		val context = LocalContext.current
		return if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
	}
	return settings.accent.scheme(dark)
}

fun Accent.scheme(dark: Boolean) = when (this) {
	Accent.VIOLET -> if (dark) VioletDarkScheme else VioletLightScheme
	Accent.OCEAN -> if (dark) OceanDarkScheme else OceanLightScheme
	Accent.MINT -> if (dark) MintDarkScheme else MintLightScheme
	Accent.SUNSET -> if (dark) SunsetDarkScheme else SunsetLightScheme
}

private fun ColorScheme.pureBlack() = copy(
	background = Color.Black,
	surface = Color.Black,
	surfaceDim = Color.Black,
	surfaceContainerLowest = Color.Black
)
