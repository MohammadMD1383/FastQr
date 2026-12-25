package ir.mmd.androidDev.fastQr.ui.components

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import ir.mmd.androidDev.fastQr.R
import ir.mmd.androidDev.fastQr.data.AppSettings
import ir.mmd.androidDev.fastQr.data.ExportFormat
import ir.mmd.androidDev.fastQr.qr.QrColors
import ir.mmd.androidDev.fastQr.qr.QrExporter
import ir.mmd.androidDev.fastQr.qr.QrScene
import kotlinx.coroutines.launch
import java.io.IOException

/** What can be done with a finished code. */
class QrActions(val share: () -> Unit, val save: () -> Unit, val copy: () -> Unit)

/**
 * @param onUsed called when the code is put to use, which is the moment to remember it
 * @param onMessage receives short texts to show to the user
 */
@Composable
fun rememberQrActions(
	state: QrState,
	settings: AppSettings,
	onUsed: () -> Unit,
	onMessage: (String) -> Unit
): QrActions {
	val context = LocalContext.current
	val resources = LocalResources.current
	val haptics = LocalHapticFeedback.current
	val scope = rememberCoroutineScope()
	val exporter = remember(context) { QrExporter(context.applicationContext) }
	val currentState by rememberUpdatedState(state)
	val currentSettings by rememberUpdatedState(settings)
	val used by rememberUpdatedState(onUsed)
	val message by rememberUpdatedState(onMessage)
	
	/** Runs [block] with the code that is on screen now, and reports when writing it fails. */
	fun run(block: suspend (QrScene, QrColors) -> Unit) {
		val scene = currentState.scene ?: return
		val colors = currentState.colors
		used()
		scope.launch {
			try {
				block(scene, colors)
				haptics.performHapticFeedback(HapticFeedbackType.Confirm)
			} catch (_: IOException) {
				haptics.performHapticFeedback(HapticFeedbackType.Reject)
				message(resources.getString(R.string.message_save_failed))
			}
		}
	}
	
	// Before Android 10 writing to a shared folder takes a permission, so let the user pick the place instead.
	val picker = rememberLauncherForActivityResult(
		remember(settings.exportFormat) {
			ActivityResultContracts.CreateDocument(
				if (settings.exportFormat == ExportFormat.PNG) "image/png" else "image/svg+xml"
			)
		}
	) { uri ->
		if (uri != null) run { scene, colors ->
			exporter.saveTo(uri, scene, colors, currentSettings)
			message(resources.getString(R.string.message_saved))
		}
	}
	
	return remember(picker, resources) {
		QrActions(
			share = {
				run { scene, colors ->
					context.startActivity(exporter.shareIntent(scene, colors, currentSettings))
				}
			},
			save = {
				if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) run { scene, colors ->
					exporter.save(scene, colors, currentSettings)
					message(
						resources.getString(
							if (currentSettings.exportFormat == ExportFormat.PNG) R.string.message_saved_pictures
							else R.string.message_saved_downloads
						)
					)
				} else picker.launch(exporter.fileName(currentSettings))
			},
			copy = {
				run { scene, colors ->
					exporter.copy(scene, colors, currentSettings)
					context.confirmCopy(message)
				}
			}
		)
	}
}

fun Context.copyText(text: String, onMessage: (String) -> Unit) {
	getSystemService(ClipboardManager::class.java)
		.setPrimaryClip(ClipData.newPlainText(getString(R.string.type_text), text))
	confirmCopy(onMessage)
}

private fun Context.confirmCopy(onMessage: (String) -> Unit) {
	// Since Android 13 the system shows a confirmation of its own.
	if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) onMessage(getString(R.string.message_copied))
}

fun Context.openUri(uri: String, onMessage: (String) -> Unit) {
	try {
		startActivity(Intent(Intent.ACTION_VIEW, uri.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
	} catch (_: ActivityNotFoundException) {
		onMessage(getString(R.string.message_no_app))
	}
}

/** Share as the main action, with saving, copying and any [extra] actions next to it. */
@Composable
fun QrToolbar(actions: QrActions, modifier: Modifier = Modifier, extra: @Composable RowScope.() -> Unit = {}) {
	HorizontalFloatingToolbar(
		expanded = true,
		floatingActionButton = {
			FloatingToolbarDefaults.VibrantFloatingActionButton(onClick = actions.share) {
				Icon(painterResource(R.drawable.ic_share), stringResource(R.string.action_share))
			}
		},
		colors = FloatingToolbarDefaults.vibrantFloatingToolbarColors(),
		modifier = modifier
	) {
		ToolbarButton(R.drawable.ic_download, R.string.action_save, actions.save)
		ToolbarButton(R.drawable.ic_image, R.string.action_copy_image, actions.copy)
		extra()
	}
}

@Composable
fun ToolbarButton(icon: Int, label: Int, onClick: () -> Unit) {
	WithTooltip(stringResource(label)) {
		IconButton(onClick = onClick, shapes = IconButtonDefaults.shapes()) {
			Icon(painterResource(icon), stringResource(label))
		}
	}
}
