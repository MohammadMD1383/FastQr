@file:OptIn(ExperimentalTextApi::class)

package ir.mmd.androidDev.fastQr.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import ir.mmd.androidDev.fastQr.R

private fun googleSansFlex(roundness: Float) = FontFamily(
	listOf(400, 500, 600, 700, 800).map { weight ->
		Font(
			R.font.google_sans_flex,
			FontWeight(weight),
			variationSettings = FontVariation.Settings(
				FontVariation.weight(weight),
				FontVariation.Setting("ROND", roundness)
			)
		)
	}
)

private val Plain = googleSansFlex(roundness = 0f)

/** Fully rounded letters, for anything large enough to show them off. */
private val Brand = googleSansFlex(roundness = 100f)

val Typography = Typography().run {
	fun TextStyle.brand(weight: FontWeight) = copy(fontFamily = Brand, fontWeight = weight)
	fun TextStyle.plain() = copy(fontFamily = Plain)
	
	copy(
		displayLarge = displayLarge.brand(FontWeight.Bold),
		displayMedium = displayMedium.brand(FontWeight.Bold),
		displaySmall = displaySmall.brand(FontWeight.Bold),
		headlineLarge = headlineLarge.brand(FontWeight.Bold),
		headlineMedium = headlineMedium.brand(FontWeight.Bold),
		headlineSmall = headlineSmall.brand(FontWeight.Bold),
		titleLarge = titleLarge.brand(FontWeight.SemiBold),
		titleMedium = titleMedium.brand(FontWeight.SemiBold),
		titleSmall = titleSmall.brand(FontWeight.SemiBold),
		bodyLarge = bodyLarge.plain(),
		bodyMedium = bodyMedium.plain(),
		bodySmall = bodySmall.plain(),
		labelLarge = labelLarge.plain(),
		labelMedium = labelMedium.plain(),
		labelSmall = labelSmall.plain(),
		displayLargeEmphasized = displayLargeEmphasized.brand(FontWeight.ExtraBold),
		displayMediumEmphasized = displayMediumEmphasized.brand(FontWeight.ExtraBold),
		displaySmallEmphasized = displaySmallEmphasized.brand(FontWeight.ExtraBold),
		headlineLargeEmphasized = headlineLargeEmphasized.brand(FontWeight.ExtraBold),
		headlineMediumEmphasized = headlineMediumEmphasized.brand(FontWeight.ExtraBold),
		headlineSmallEmphasized = headlineSmallEmphasized.brand(FontWeight.ExtraBold),
		titleLargeEmphasized = titleLargeEmphasized.brand(FontWeight.Bold),
		titleMediumEmphasized = titleMediumEmphasized.brand(FontWeight.Bold),
		titleSmallEmphasized = titleSmallEmphasized.brand(FontWeight.Bold),
		bodyLargeEmphasized = bodyLargeEmphasized.plain(),
		bodyMediumEmphasized = bodyMediumEmphasized.plain(),
		bodySmallEmphasized = bodySmallEmphasized.plain(),
		labelLargeEmphasized = labelLargeEmphasized.plain(),
		labelMediumEmphasized = labelMediumEmphasized.plain(),
		labelSmallEmphasized = labelSmallEmphasized.plain()
	)
}
