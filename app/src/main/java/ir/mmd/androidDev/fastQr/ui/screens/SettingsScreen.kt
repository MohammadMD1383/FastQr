package ir.mmd.androidDev.fastQr.ui.screens

import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Context
import android.graphics.drawable.Icon as SystemIcon
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.annotation.RequiresApi
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ir.mmd.androidDev.fastQr.QrCodeGeneratorTile
import ir.mmd.androidDev.fastQr.R
import ir.mmd.androidDev.fastQr.data.Accent
import ir.mmd.androidDev.fastQr.data.AppSettings
import ir.mmd.androidDev.fastQr.data.ExportFormat
import ir.mmd.androidDev.fastQr.data.ThemeMode
import ir.mmd.androidDev.fastQr.stores
import ir.mmd.androidDev.fastQr.ui.components.ConnectedChoice
import ir.mmd.androidDev.fastQr.ui.components.SectionTitle
import ir.mmd.androidDev.fastQr.ui.components.cardListColors
import ir.mmd.androidDev.fastQr.ui.components.openUri
import ir.mmd.androidDev.fastQr.ui.label
import ir.mmd.androidDev.fastQr.ui.theme.isDark
import ir.mmd.androidDev.fastQr.ui.theme.scheme

private const val SOURCE = "https://github.com/MohammadMD1383/FastQr"

@Composable
fun SettingsScreen(settings: AppSettings, onMessage: (String) -> Unit) {
	val context = LocalContext.current
	val update = context.stores::updateSettings
	val hasDynamicColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
	
	Column {
		TopAppBar(
			title = { Text(stringResource(R.string.nav_settings), style = MaterialTheme.typography.headlineMediumEmphasized) }
		)
		Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
			Column(
				Modifier.widthIn(max = 720.dp).padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
				verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
			) {
				SectionTitle(stringResource(R.string.settings_appearance))
				Choice(0, 3, R.drawable.ic_contrast, R.string.settings_theme) {
					ConnectedChoice(
						ThemeMode.entries, settings.themeMode,
						{ mode -> update { it.copy(themeMode = mode) } },
						{ stringResource(it.label) }
					)
				}
				if (hasDynamicColor) Toggle(
					1, 3, R.drawable.ic_palette, R.string.settings_dynamic_color,
					R.string.settings_dynamic_color_body, settings.dynamicColor
				) { on -> update { it.copy(dynamicColor = on) } }
				AnimatedVisibility(!hasDynamicColor || !settings.dynamicColor) {
					Choice(1, 3, R.drawable.ic_colorize, R.string.settings_accent) {
						Accents(settings) { accent -> update { it.copy(accent = accent) } }
					}
				}
				Toggle(
					2, 3, R.drawable.ic_dark_mode, R.string.settings_pure_black,
					R.string.settings_pure_black_body, settings.pureBlack
				) { on -> update { it.copy(pureBlack = on) } }
				
				SectionTitle(stringResource(R.string.settings_showing))
				Toggle(
					0, 2, R.drawable.ic_brightness_7, R.string.settings_brightness,
					R.string.settings_brightness_body, settings.boostBrightness
				) { on -> update { it.copy(boostBrightness = on) } }
				Toggle(
					1, 2, R.drawable.ic_text_fields, R.string.settings_show_content,
					R.string.settings_show_content_body, settings.showContent
				) { on -> update { it.copy(showContent = on) } }
				
				SectionTitle(stringResource(R.string.settings_export))
				Choice(0, 3, R.drawable.ic_save, R.string.settings_format) {
					ConnectedChoice(
						ExportFormat.entries, settings.exportFormat,
						{ format -> update { it.copy(exportFormat = format) } },
						{ it.name }
					)
				}
				Choice(1, 3, R.drawable.ic_image, R.string.settings_size) {
					ConnectedChoice(
						AppSettings.EXPORT_SIZES, settings.exportSize,
						{ size -> update { it.copy(exportSize = size) } },
						{ it.toString() }
					)
				}
				Toggle(
					2, 3, R.drawable.ic_block, R.string.settings_transparent,
					R.string.settings_transparent_body, settings.transparentExport
				) { on -> update { it.copy(transparentExport = on) } }
				
				SectionTitle(stringResource(R.string.settings_history))
				Toggle(
					0, 1, R.drawable.ic_history, R.string.settings_keep_history,
					R.string.settings_keep_history_body, settings.keepHistory
				) { on -> update { it.copy(keepHistory = on) } }
				
				if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
					SectionTitle(stringResource(R.string.settings_shortcuts))
					Item(
						0, 1, R.drawable.ic_dashboard_customize, stringResource(R.string.settings_add_tile),
						stringResource(R.string.settings_add_tile_body)
					) { context.requestTile() }
				}
				
				SectionTitle(stringResource(R.string.settings_about))
				Item(
					0, 1, R.drawable.ic_info,
					stringResource(R.string.settings_source),
					stringResource(R.string.settings_version) + " " + context.versionName()
				) { context.openUri(SOURCE, onMessage) }
			}
		}
	}
}

@Composable
private fun Item(index: Int, count: Int, @DrawableRes icon: Int, title: String, body: String, onClick: () -> Unit) {
	SegmentedListItem(
		onClick = onClick,
		shapes = ListItemDefaults.segmentedShapes(index, count),
		colors = cardListColors(),
		leadingContent = { Icon(painterResource(icon), null) },
		supportingContent = { Text(body) }
	) { Text(title) }
}

@Composable
private fun Toggle(
	index: Int, count: Int, @DrawableRes icon: Int, title: Int, body: Int, checked: Boolean, onChange: (Boolean) -> Unit
) {
	// Not the checkable list item, whose highlighted state would compete with the switch.
	val label = stringResource(title)
	SegmentedListItem(
		onClick = { onChange(!checked) },
		shapes = ListItemDefaults.segmentedShapes(index, count),
		colors = cardListColors(),
		leadingContent = { Icon(painterResource(icon), null) },
		supportingContent = { Text(stringResource(body)) },
		trailingContent = {
			Switch(checked, onChange, Modifier.semantics { contentDescription = label })
		}
	) { Text(label) }
}

@Composable
private fun Choice(index: Int, count: Int, @DrawableRes icon: Int, title: Int, content: @Composable () -> Unit) {
	SegmentedListItem(
		shapes = ListItemDefaults.segmentedShapes(index, count),
		colors = cardListColors(),
		leadingContent = { Icon(painterResource(icon), null) },
		supportingContent = { Box(Modifier.padding(top = 8.dp)) { content() } }
	) { Text(stringResource(title)) }
}

@Composable
private fun Accents(settings: AppSettings, onSelect: (Accent) -> Unit) {
	val dark = settings.isDark()
	Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
		Accent.entries.forEach { accent ->
			val scheme = accent.scheme(dark)
			val selected = accent == settings.accent
			val label = stringResource(accent.label)
			val shape = (if (selected) MaterialShapes.Cookie9Sided else MaterialShapes.Circle).toShape()
			Box(
				contentAlignment = Alignment.Center,
				modifier = Modifier
					.size(48.dp)
					.clip(shape)
					.background(scheme.primary)
					.selectable(selected, role = Role.RadioButton) { onSelect(accent) }
					.semantics { contentDescription = label }
			) {
				if (selected) Icon(painterResource(R.drawable.ic_check), null, tint = scheme.onPrimary)
			}
		}
	}
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun Context.requestTile() {
	getSystemService(StatusBarManager::class.java).requestAddTileService(
		ComponentName(this, QrCodeGeneratorTile::class.java),
		getString(R.string.generate_qr_code),
		SystemIcon.createWithResource(this, R.drawable.ic_qr_code_2),
		mainExecutor
	) { }
}

private fun Context.versionName() = packageManager.getPackageInfo(packageName, 0).versionName.orEmpty()
