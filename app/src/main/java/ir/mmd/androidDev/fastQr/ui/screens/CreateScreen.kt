package ir.mmd.androidDev.fastQr.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ir.mmd.androidDev.fastQr.FloatingQrCodeActivity
import ir.mmd.androidDev.fastQr.R
import ir.mmd.androidDev.fastQr.content.ContentDraft
import ir.mmd.androidDev.fastQr.content.ContentType
import ir.mmd.androidDev.fastQr.data.AppSettings
import ir.mmd.androidDev.fastQr.qr.ImageLoader
import ir.mmd.androidDev.fastQr.qr.QrReader
import ir.mmd.androidDev.fastQr.qr.Scannability
import ir.mmd.androidDev.fastQr.stores
import ir.mmd.androidDev.fastQr.ui.components.EmptyState
import ir.mmd.androidDev.fastQr.ui.components.QrState
import ir.mmd.androidDev.fastQr.ui.components.QrToolbar
import ir.mmd.androidDev.fastQr.ui.components.QrView
import ir.mmd.androidDev.fastQr.ui.components.ScannabilityPill
import ir.mmd.androidDev.fastQr.ui.components.ToolbarButton
import ir.mmd.androidDev.fastQr.ui.components.WithTooltip
import ir.mmd.androidDev.fastQr.ui.components.rememberQrActions
import ir.mmd.androidDev.fastQr.ui.components.rememberQrState
import ir.mmd.androidDev.fastQr.ui.components.rememberScannability
import ir.mmd.androidDev.fastQr.ui.icon
import ir.mmd.androidDev.fastQr.ui.label
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun CreateScreen(
	settings: AppSettings,
	draft: ContentDraft,
	onDraftChange: (ContentDraft) -> Unit,
	onMessage: (String) -> Unit
) {
	val context = LocalContext.current
	val resources = LocalResources.current
	val scope = rememberCoroutineScope()
	val payload = draft.toPayload()
	val state = rememberQrState(payload, settings.style)
	val actions = rememberQrActions(state, settings, onUsed = { context.stores.remember(payload) }, onMessage)
	val show = { context.startActivity(FloatingQrCodeActivity.showIntent(context, payload)) }
	
	val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
		if (uri != null) scope.launch {
			val picture = withContext(Dispatchers.IO) {
				ImageLoader.load(context, uri, FloatingQrCodeActivity.MAX_PICTURE_SIDE)
			}
			val text = picture?.let { withContext(Dispatchers.Default) { QrReader.read(it) } }
			when {
				picture == null -> onMessage(resources.getString(R.string.message_picture_unreadable))
				text == null -> onMessage(resources.getString(R.string.message_no_code_found))
				else -> context.startActivity(FloatingQrCodeActivity.showIntent(context, text))
			}
		}
	}
	
	Column {
		TopAppBar(
			title = { Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMediumEmphasized) },
			actions = {
				WithTooltip(stringResource(R.string.action_read_image)) {
					FilledTonalIconButton(
						onClick = {
							picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
						},
						shapes = IconButtonDefaults.shapes()
					) {
						Icon(painterResource(R.drawable.ic_qr_code_scanner), stringResource(R.string.action_read_image))
					}
				}
			},
			contentPadding = PaddingValues(start = 4.dp, end = 12.dp)
		)
		BoxWithConstraints(Modifier.weight(1f).imePadding()) {
			if (maxWidth >= 720.dp) Row(
				Modifier.fillMaxSize().padding(horizontal = 16.dp),
				horizontalArrangement = Arrangement.spacedBy(24.dp)
			) {
				Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
					Preview(state, show, Modifier.widthIn(max = 480.dp))
				}
				Column(
					Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 104.dp),
					verticalArrangement = Arrangement.spacedBy(16.dp)
				) {
					TypeChooser(draft.type, { onDraftChange(draft.copy(type = it)) }, PaddingValues(0.dp))
					Form(draft, onDraftChange)
				}
			} else Column(
				Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 104.dp),
				horizontalAlignment = Alignment.CenterHorizontally,
				verticalArrangement = Arrangement.spacedBy(16.dp)
			) {
				Preview(state, show, Modifier.padding(horizontal = 16.dp).widthIn(max = 420.dp))
				TypeChooser(draft.type, { onDraftChange(draft.copy(type = it)) }, PaddingValues(horizontal = 16.dp))
				Form(draft, onDraftChange, Modifier.padding(horizontal = 16.dp))
			}
			
			val motion = MaterialTheme.motionScheme
			androidx.compose.animation.AnimatedVisibility(
				visible = state.scene != null,
				enter = slideInVertically(motion.defaultSpatialSpec()) { it * 2 } + scaleIn(motion.defaultSpatialSpec(), .6f),
				exit = slideOutVertically(motion.fastSpatialSpec()) { it * 2 } + scaleOut(motion.fastSpatialSpec(), .6f),
				modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)
			) {
				QrToolbar(actions) {
					ToolbarButton(R.drawable.ic_open_in_full, R.string.action_full_screen, show)
				}
			}
		}
	}
}

private enum class PreviewKind { EMPTY, TOO_LONG, CODE }

@Composable
private fun Preview(state: QrState, onShow: () -> Unit, modifier: Modifier = Modifier) {
	val scannability = rememberScannability(state)
	val motion = MaterialTheme.motionScheme
	Surface(
		shape = MaterialTheme.shapes.extraLargeIncreased,
		color = MaterialTheme.colorScheme.surfaceContainer,
		modifier = modifier.fillMaxWidth().aspectRatio(1f)
	) {
		AnimatedContent(
			targetState = when {
				state.scene != null -> PreviewKind.CODE
				state.tooLong -> PreviewKind.TOO_LONG
				else -> PreviewKind.EMPTY
			},
			transitionSpec = {
				(fadeIn(motion.defaultEffectsSpec()) + scaleIn(motion.defaultSpatialSpec(), .8f))
					.togetherWith(fadeOut(motion.fastEffectsSpec()))
			},
			label = "preview"
		) { kind ->
			when (kind) {
				PreviewKind.EMPTY -> EmptyState(
					R.drawable.ic_qr_code_2,
					stringResource(R.string.create_empty_title),
					stringResource(R.string.create_empty_body),
					Modifier.fillMaxSize()
				)
				
				PreviewKind.TOO_LONG -> EmptyState(
					R.drawable.ic_error,
					stringResource(R.string.too_long_title),
					stringResource(R.string.too_long_body),
					Modifier.fillMaxSize()
				)
				
				PreviewKind.CODE -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
					state.scene?.let {
						QrView(
							it, state.colors, state.style,
							description = stringResource(R.string.qr_code),
							shape = MaterialTheme.shapes.extraLarge,
							modifier = Modifier
								.padding(20.dp)
								.clip(MaterialTheme.shapes.extraLarge)
								.clickable(onClickLabel = stringResource(R.string.action_full_screen), onClick = onShow)
						)
					}
					// Only speak up when there is something wrong. The style screen always shows the verdict.
					androidx.compose.animation.AnimatedVisibility(
						visible = scannability != null && scannability != Scannability.GOOD,
						enter = fadeIn() + scaleIn(motion.defaultSpatialSpec()),
						exit = fadeOut(),
						modifier = Modifier.align(Alignment.BottomCenter).padding(4.dp)
					) {
						ScannabilityPill(scannability)
					}
				}
			}
		}
	}
}

@Composable
private fun TypeChooser(selected: ContentType, onSelect: (ContentType) -> Unit, padding: PaddingValues) {
	val list = rememberLazyListState()
	LaunchedEffect(selected) { list.animateScrollToItem((selected.ordinal - 1).coerceAtLeast(0)) }
	LazyRow(state = list, contentPadding = padding, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
		items(ContentType.entries) { type ->
			ToggleButton(
				checked = type == selected,
				onCheckedChange = { onSelect(type) },
				icon = { Icon(painterResource(type.icon), null, Modifier.size(ToggleButtonDefaults.IconSize)) },
				modifier = Modifier.semantics { role = Role.RadioButton }
			) {
				Text(stringResource(type.label))
			}
		}
	}
}
