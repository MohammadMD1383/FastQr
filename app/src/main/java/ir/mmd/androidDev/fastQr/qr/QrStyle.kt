package ir.mmd.androidDev.fastQr.qr

import kotlinx.serialization.Serializable

/** How the individual data modules are drawn. */
enum class ModuleShape { SQUARE, ROUNDED, DOTS, FLUID, DIAMOND, SPARKLE, BARS_VERTICAL, BARS_HORIZONTAL }

/** The outer ring of the three finder patterns. */
enum class EyeFrameShape { SQUARE, ROUNDED, CIRCLE, LEAF, SQUIRCLE }

/** The filled center of the three finder patterns. */
enum class EyeBallShape { SQUARE, ROUNDED, CIRCLE, LEAF, COOKIE }

enum class GradientKind { NONE, DIAGONAL, VERTICAL, RADIAL }

enum class LogoKind { NONE, AUTO, IMAGE }

/** Ordered from the least to the most redundant. */
enum class ErrorCorrection { LOW, MEDIUM, QUARTILE, HIGH }

@Serializable
data class QrStyle(
	val module: ModuleShape = ModuleShape.FLUID,
	val eyeFrame: EyeFrameShape = EyeFrameShape.ROUNDED,
	val eyeBall: EyeBallShape = EyeBallShape.ROUNDED,
	/** When true the colors follow the app theme and [foreground] and friends are ignored. */
	val themeColors: Boolean = true,
	val foreground: Int = BLACK,
	val gradientEnd: Int = BLACK,
	val eyeColor: Int = BLACK,
	val background: Int = WHITE,
	val gradient: GradientKind = GradientKind.NONE,
	val logo: LogoKind = LogoKind.NONE,
	val errorCorrection: ErrorCorrection = ErrorCorrection.MEDIUM,
	/** Width of the empty border, in modules. */
	val quietZone: Int = 3
) {
	companion object {
		const val BLACK = 0xFF000000.toInt()
		const val WHITE = 0xFFFFFFFF.toInt()
		val QUIET_ZONE_RANGE = 0..6
	}
}

/** The colors a code is actually painted with, after the theme has been taken into account. */
data class QrColors(
	val foreground: Int,
	val gradientEnd: Int,
	val eye: Int,
	val background: Int
)

fun QrStyle.resolveColors(theme: QrColors) =
	if (themeColors) theme else QrColors(foreground, gradientEnd, eyeColor, background)

/** A ready-made color combination. Every one of them is dark on light or has been checked to decode. */
enum class QrPalette(foreground: Long, gradientEnd: Long, eye: Long, background: Long, val gradient: GradientKind) {
	INK(0xFF000000, 0xFF000000, 0xFF000000, 0xFFFFFFFF, GradientKind.NONE),
	GRAPE(0xFF5B21B6, 0xFFBE185D, 0xFF4C1D95, 0xFFFDF4FF, GradientKind.DIAGONAL),
	LAGOON(0xFF0F766E, 0xFF1D4ED8, 0xFF0C4A6E, 0xFFF0FDFA, GradientKind.DIAGONAL),
	EMBER(0xFFB91C1C, 0xFFB45309, 0xFF7F1D1D, 0xFFFFF7ED, GradientKind.VERTICAL),
	FOREST(0xFF166534, 0xFF3F6212, 0xFF14532D, 0xFFF7FEE7, GradientKind.RADIAL),
	BERRY(0xFF9D174D, 0xFF9D174D, 0xFF500724, 0xFFFFE4E6, GradientKind.NONE),
	COCOA(0xFF5D4037, 0xFF5D4037, 0xFF3E2723, 0xFFFBE9D7, GradientKind.NONE),
	COBALT(0xFF1E3A8A, 0xFF6D28D9, 0xFF172554, 0xFFE0E7FF, GradientKind.RADIAL),
	NIGHT(0xFFF5F3FF, 0xFFF5F3FF, 0xFFC4B5FD, 0xFF1B1530, GradientKind.NONE);
	
	val colors = QrColors(foreground.toInt(), gradientEnd.toInt(), eye.toInt(), background.toInt())
}

fun QrStyle.with(palette: QrPalette) = copy(
	themeColors = false,
	foreground = palette.colors.foreground,
	gradientEnd = palette.colors.gradientEnd,
	eyeColor = palette.colors.eye,
	background = palette.colors.background,
	gradient = palette.gradient
)

/** Complete looks offered at the top of the style screen. */
enum class StylePreset(val style: QrStyle) {
	FLUID(QrStyle()),
	CLASSIC(
		QrStyle(ModuleShape.SQUARE, EyeFrameShape.SQUARE, EyeBallShape.SQUARE, quietZone = 4).with(QrPalette.INK)
	),
	BUBBLE(QrStyle(ModuleShape.DOTS, EyeFrameShape.CIRCLE, EyeBallShape.CIRCLE).with(QrPalette.LAGOON)),
	COOKIE(QrStyle(ModuleShape.ROUNDED, EyeFrameShape.SQUIRCLE, EyeBallShape.COOKIE).with(QrPalette.GRAPE)),
	LEAF(QrStyle(ModuleShape.FLUID, EyeFrameShape.LEAF, EyeBallShape.LEAF).with(QrPalette.FOREST)),
	RAIN(QrStyle(ModuleShape.BARS_VERTICAL, EyeFrameShape.ROUNDED, EyeBallShape.CIRCLE).with(QrPalette.COBALT)),
	STARLIGHT(
		QrStyle(
			ModuleShape.SPARKLE, EyeFrameShape.SQUIRCLE, EyeBallShape.CIRCLE,
			errorCorrection = ErrorCorrection.QUARTILE
		).with(QrPalette.BERRY)
	),
	MIDNIGHT(QrStyle(ModuleShape.FLUID, EyeFrameShape.CIRCLE, EyeBallShape.COOKIE).with(QrPalette.NIGHT))
}

/** A random look that keeps to palettes known to scan. The logo and margin stay as they are. */
fun QrStyle.shuffled(random: kotlin.random.Random = kotlin.random.Random): QrStyle {
	val shuffled = copy(
		module = ModuleShape.entries.random(random),
		eyeFrame = EyeFrameShape.entries.random(random),
		eyeBall = EyeBallShape.entries.random(random)
	).with((QrPalette.entries - QrPalette.NIGHT).random(random))
	return if (shuffled == this) shuffled(random) else shuffled
}
