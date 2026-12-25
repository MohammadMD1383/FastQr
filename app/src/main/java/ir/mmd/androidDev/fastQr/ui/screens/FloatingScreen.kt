package ir.mmd.androidDev.fastQr.ui.screens

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ir.mmd.androidDev.fastQr.R
import ir.mmd.androidDev.fastQr.content.QrContent
import ir.mmd.androidDev.fastQr.data.AppSettings
import ir.mmd.androidDev.fastQr.ui.components.EmptyState
import ir.mmd.androidDev.fastQr.ui.components.QrState
import ir.mmd.androidDev.fastQr.ui.components.QrToolbar
import ir.mmd.androidDev.fastQr.ui.components.QrView
import ir.mmd.androidDev.fastQr.ui.components.ShapedIcon
import ir.mmd.androidDev.fastQr.ui.components.ToolbarButton
import ir.mmd.androidDev.fastQr.ui.components.copyText
import ir.mmd.androidDev.fastQr.ui.components.openUri
import ir.mmd.androidDev.fastQr.ui.components.rememberQrActions
import ir.mmd.androidDev.fastQr.ui.components.rememberQrState
import ir.mmd.androidDev.fastQr.ui.icon
import ir.mmd.androidDev.fastQr.ui.label
import kotlinx.coroutines.launch

sealed interface FloatingContent {
	data object Loading : FloatingContent
	data class Text(val text: String, val isSensitive: Boolean = false, val isNew: Boolean = true) : FloatingContent
	data class Problem(@StringRes val message: Int) : FloatingContent
}

@Composable
fun FloatingScreen(
	content: FloatingContent,
	settings: AppSettings,
	onMessage: (String) -> Unit,
	onEdit: (String) -> Unit,
	onDismissed: () -> Unit
) {
	val motion = MaterialTheme.motionScheme
	val fade = remember { Animatable(0f) }
	val rise = remember { Animatable(0f) }
	var leaving by remember { mutableStateOf(false) }
	LaunchedEffect(leaving) {
		val target = if (leaving) 0f else 1f
		val moving = launch { rise.animateTo(target, if (leaving) motion.fastEffectsSpec() else motion.slowSpatialSpec()) }
		fade.animateTo(target, motion.fastEffectsSpec())
		moving.join()
		if (leaving) onDismissed()
	}
	val dismiss = { leaving = true }
	BackHandler(onBack = dismiss)
	
	BoxWithConstraints(
		contentAlignment = Alignment.Center,
		modifier = Modifier
			.fillMaxSize()
			.drawBehind { drawRect(Color.Black, alpha = .5f * fade.value) }
			.pointerInput(Unit) { detectTapGestures { dismiss() } }
			.safeDrawingPadding()
			.padding(16.dp)
	) {
		val sideBySide = maxWidth > maxHeight && maxHeight < 560.dp
		val height = maxHeight
		Surface(
			shape = MaterialTheme.shapes.extraLargeIncreased,
			color = MaterialTheme.colorScheme.surfaceContainerHigh,
			modifier = Modifier
				.widthIn(max = if (sideBySide) 720.dp else 440.dp)
				.graphicsLayer {
					alpha = fade.value.coerceIn(0f, 1f)
					translationY = (1 - rise.value) * 80.dp.toPx()
					scaleX = .8f + .2f * rise.value
					scaleY = scaleX
				}
				// Taps on the card must not reach the scrim.
				.pointerInput(Unit) { detectTapGestures { } }
		) {
			when (content) {
				FloatingContent.Loading -> ContainedLoadingIndicator(Modifier.padding(32.dp).size(72.dp))
				is FloatingContent.Problem -> EmptyState(
					R.drawable.ic_content_paste,
					stringResource(R.string.clipboard_empty_title),
					stringResource(content.message)
				) { WriteButton { onEdit("") } }
				
				is FloatingContent.Text -> Code(content.text, settings, sideBySide, height, onMessage, onEdit)
			}
		}
	}
}

@Composable
private fun WriteButton(onClick: () -> Unit) {
	Button(onClick = onClick, shapes = ButtonDefaults.shapes(), modifier = Modifier.padding(top = 12.dp)) {
		Icon(
			painterResource(R.drawable.ic_edit), null,
			Modifier.padding(end = ButtonDefaults.IconSpacing).size(ButtonDefaults.IconSize)
		)
		Text(stringResource(R.string.write_something))
	}
}

@Composable
private fun Code(
	text: String,
	settings: AppSettings,
	sideBySide: Boolean,
	maxHeight: Dp,
	onMessage: (String) -> Unit,
	onEdit: (String) -> Unit
) {
	val content = remember(text) { QrContent.parse(text) }
	val state = rememberQrState(text, settings.style)
	
	if (state.tooLong) {
		EmptyState(
			R.drawable.ic_error,
			stringResource(R.string.too_long_title),
			stringResource(R.string.too_long_body)
		)
		return
	}
	
	if (sideBySide) {
		Row(
			Modifier.padding(16.dp),
			horizontalArrangement = Arrangement.spacedBy(20.dp),
			verticalAlignment = Alignment.CenterVertically
		) {
			Picture(state, content, Modifier.size(maxHeight - 32.dp))
			Column(
				verticalArrangement = Arrangement.spacedBy(20.dp),
				horizontalAlignment = Alignment.CenterHorizontally,
				modifier = Modifier.weight(1f)
			) {
				if (settings.showContent) Header(content)
				Actions(state, content, settings, onMessage, onEdit)
			}
		}
	} else {
		Column(
			Modifier
				.verticalScroll(rememberScrollState())
				.padding(16.dp),
			verticalArrangement = Arrangement.spacedBy(16.dp),
			horizontalAlignment = Alignment.CenterHorizontally
		) {
			if (settings.showContent) Header(content)
			Picture(state, content, Modifier.fillMaxWidth())
			Actions(state, content, settings, onMessage, onEdit)
		}
	}
}

@Composable
private fun Header(content: QrContent) {
	Row(
		verticalAlignment = Alignment.CenterVertically,
		horizontalArrangement = Arrangement.spacedBy(14.dp),
		modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
	) {
		ShapedIcon(content.type.icon, size = 52.dp)
		Column {
			Text(
				content.title,
				style = MaterialTheme.typography.titleLargeEmphasized,
				maxLines = 2,
				overflow = TextOverflow.Ellipsis
			)
			Text(
				stringResource(content.type.label),
				style = MaterialTheme.typography.bodyMedium,
				color = MaterialTheme.colorScheme.onSurfaceVariant
			)
		}
	}
}

@Composable
private fun Picture(state: QrState, content: QrContent, modifier: Modifier) {
	// Square from the start, so that the card does not grow once the code is ready.
	Box(modifier.aspectRatio(1f), contentAlignment = Alignment.Center) {
		state.scene?.let {
			QrView(
				it, state.colors, state.style,
				description = stringResource(R.string.qr_code) + ": " + content.title,
				shape = MaterialTheme.shapes.extraLarge
			)
		}
	}
}

@Composable
private fun Actions(
	state: QrState,
	content: QrContent,
	settings: AppSettings,
	onMessage: (String) -> Unit,
	onEdit: (String) -> Unit
) {
	val context = LocalContext.current
	// The activity has remembered the content already, unless it is sensitive.
	val actions = rememberQrActions(state, settings, onUsed = {}, onMessage = onMessage)
	QrToolbar(actions) {
		ToolbarButton(R.drawable.ic_content_copy, R.string.action_copy_text) { context.copyText(content.raw, onMessage) }
		content.uri?.let { uri ->
			ToolbarButton(R.drawable.ic_open_in_new, R.string.action_open) { context.openUri(uri, onMessage) }
		}
		ToolbarButton(R.drawable.ic_edit, R.string.action_edit) { onEdit(content.raw) }
	}
}
