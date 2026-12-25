package ir.mmd.androidDev.fastQr.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import ir.mmd.androidDev.fastQr.R
import ir.mmd.androidDev.fastQr.content.ContentType
import ir.mmd.androidDev.fastQr.data.Accent
import ir.mmd.androidDev.fastQr.data.ThemeMode
import ir.mmd.androidDev.fastQr.content.WifiSecurity
import ir.mmd.androidDev.fastQr.qr.ErrorCorrection
import ir.mmd.androidDev.fastQr.qr.EyeBallShape
import ir.mmd.androidDev.fastQr.qr.EyeFrameShape
import ir.mmd.androidDev.fastQr.qr.GradientKind
import ir.mmd.androidDev.fastQr.qr.LogoKind
import ir.mmd.androidDev.fastQr.qr.ModuleShape
import ir.mmd.androidDev.fastQr.qr.QrPalette
import ir.mmd.androidDev.fastQr.qr.StylePreset

@get:StringRes
val ContentType.label
	get() = when (this) {
		ContentType.TEXT -> R.string.type_text
		ContentType.LINK -> R.string.type_link
		ContentType.WIFI -> R.string.type_wifi
		ContentType.CONTACT -> R.string.type_contact
		ContentType.EMAIL -> R.string.type_email
		ContentType.PHONE -> R.string.type_phone
		ContentType.SMS -> R.string.type_sms
		ContentType.LOCATION -> R.string.type_location
		ContentType.EVENT -> R.string.type_event
	}

@get:DrawableRes
val ContentType.icon
	get() = when (this) {
		ContentType.TEXT -> R.drawable.ic_text_fields
		ContentType.LINK -> R.drawable.ic_link
		ContentType.WIFI -> R.drawable.ic_wifi
		ContentType.CONTACT -> R.drawable.ic_person
		ContentType.EMAIL -> R.drawable.ic_mail
		ContentType.PHONE -> R.drawable.ic_call
		ContentType.SMS -> R.drawable.ic_sms
		ContentType.LOCATION -> R.drawable.ic_location_on
		ContentType.EVENT -> R.drawable.ic_event
	}

@get:StringRes
val WifiSecurity.label
	get() = when (this) {
		WifiSecurity.WPA -> R.string.wifi_wpa
		WifiSecurity.WEP -> R.string.wifi_wep
		WifiSecurity.NONE -> R.string.wifi_none
	}

@get:StringRes
val ModuleShape.label
	get() = when (this) {
		ModuleShape.SQUARE -> R.string.module_square
		ModuleShape.ROUNDED -> R.string.module_rounded
		ModuleShape.DOTS -> R.string.module_dots
		ModuleShape.FLUID -> R.string.module_fluid
		ModuleShape.DIAMOND -> R.string.module_diamond
		ModuleShape.SPARKLE -> R.string.module_sparkle
		ModuleShape.BARS_VERTICAL -> R.string.module_bars_vertical
		ModuleShape.BARS_HORIZONTAL -> R.string.module_bars_horizontal
	}

@get:StringRes
val EyeFrameShape.label
	get() = when (this) {
		EyeFrameShape.SQUARE -> R.string.shape_square
		EyeFrameShape.ROUNDED -> R.string.shape_rounded
		EyeFrameShape.CIRCLE -> R.string.shape_circle
		EyeFrameShape.LEAF -> R.string.shape_leaf
		EyeFrameShape.SQUIRCLE -> R.string.shape_squircle
	}

@get:StringRes
val EyeBallShape.label
	get() = when (this) {
		EyeBallShape.SQUARE -> R.string.shape_square
		EyeBallShape.ROUNDED -> R.string.shape_rounded
		EyeBallShape.CIRCLE -> R.string.shape_circle
		EyeBallShape.LEAF -> R.string.shape_leaf
		EyeBallShape.COOKIE -> R.string.shape_cookie
	}

@get:StringRes
val GradientKind.label
	get() = when (this) {
		GradientKind.NONE -> R.string.gradient_none
		GradientKind.DIAGONAL -> R.string.gradient_diagonal
		GradientKind.VERTICAL -> R.string.gradient_vertical
		GradientKind.RADIAL -> R.string.gradient_radial
	}

@get:StringRes
val LogoKind.label
	get() = when (this) {
		LogoKind.NONE -> R.string.logo_none
		LogoKind.AUTO -> R.string.logo_auto
		LogoKind.IMAGE -> R.string.logo_image
	}

@get:StringRes
val ErrorCorrection.label
	get() = when (this) {
		ErrorCorrection.LOW -> R.string.error_correction_low
		ErrorCorrection.MEDIUM -> R.string.error_correction_medium
		ErrorCorrection.QUARTILE -> R.string.error_correction_quartile
		ErrorCorrection.HIGH -> R.string.error_correction_high
	}

@get:StringRes
val StylePreset.label
	get() = when (this) {
		StylePreset.FLUID -> R.string.preset_fluid
		StylePreset.CLASSIC -> R.string.preset_classic
		StylePreset.BUBBLE -> R.string.preset_bubble
		StylePreset.COOKIE -> R.string.preset_cookie
		StylePreset.LEAF -> R.string.preset_leaf
		StylePreset.RAIN -> R.string.preset_rain
		StylePreset.STARLIGHT -> R.string.preset_starlight
		StylePreset.MIDNIGHT -> R.string.preset_midnight
	}

@get:StringRes
val QrPalette.label
	get() = when (this) {
		QrPalette.INK -> R.string.palette_ink
		QrPalette.GRAPE -> R.string.palette_grape
		QrPalette.LAGOON -> R.string.palette_lagoon
		QrPalette.EMBER -> R.string.palette_ember
		QrPalette.FOREST -> R.string.palette_forest
		QrPalette.BERRY -> R.string.palette_berry
		QrPalette.COCOA -> R.string.palette_cocoa
		QrPalette.COBALT -> R.string.palette_cobalt
		QrPalette.NIGHT -> R.string.palette_night
	}

@get:StringRes
val ThemeMode.label
	get() = when (this) {
		ThemeMode.SYSTEM -> R.string.theme_system
		ThemeMode.LIGHT -> R.string.theme_light
		ThemeMode.DARK -> R.string.theme_dark
	}

@get:StringRes
val Accent.label
	get() = when (this) {
		Accent.VIOLET -> R.string.accent_violet
		Accent.OCEAN -> R.string.accent_ocean
		Accent.MINT -> R.string.accent_mint
		Accent.SUNSET -> R.string.accent_sunset
	}
