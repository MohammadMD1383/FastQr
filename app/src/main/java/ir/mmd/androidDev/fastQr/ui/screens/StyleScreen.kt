package ir.mmd.androidDev.fastQr.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ir.mmd.androidDev.fastQr.R
import ir.mmd.androidDev.fastQr.data.AppSettings
import ir.mmd.androidDev.fastQr.qr.ErrorCorrection
import ir.mmd.androidDev.fastQr.qr.EyeBallShape
import ir.mmd.androidDev.fastQr.qr.EyeFrameShape
import ir.mmd.androidDev.fastQr.qr.GradientKind
import ir.mmd.androidDev.fastQr.qr.LogoKind
import ir.mmd.androidDev.fastQr.qr.ModuleShape
import ir.mmd.androidDev.fastQr.qr.QrColors
import ir.mmd.androidDev.fastQr.qr.QrPalette
import ir.mmd.androidDev.fastQr.qr.QrScene
import ir.mmd.androidDev.fastQr.qr.QrStyle
import ir.mmd.androidDev.fastQr.qr.StylePreset
import ir.mmd.androidDev.fastQr.qr.resolveColors
import ir.mmd.androidDev.fastQr.qr.shuffled
import ir.mmd.androidDev.fastQr.qr.with
import ir.mmd.androidDev.fastQr.stores
import ir.mmd.androidDev.fastQr.ui.components.ColorPickerSheet
import ir.mmd.androidDev.fastQr.ui.components.ConnectedChoice
import ir.mmd.androidDev.fastQr.ui.components.QrView
import ir.mmd.androidDev.fastQr.ui.components.ScannabilityPill
import ir.mmd.androidDev.fastQr.ui.components.SectionTitle
import ir.mmd.androidDev.fastQr.ui.components.WithTooltip
import ir.mmd.androidDev.fastQr.ui.components.rememberQrState
import ir.mmd.androidDev.fastQr.ui.components.rememberScannability
import ir.mmd.androidDev.fastQr.ui.label
import ir.mmd.androidDev.fastQr.ui.theme.LocalQrColors
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val SAMPLE = "https://github.com/MohammadMD1383/FastQr"

@Composable
fun StyleScreen(settings: AppSettings, payload: String, snackbars: SnackbarHostState) {
	val context = LocalContext.current
	val resources = LocalResources.current
	val stores = context.stores
	val scope = rememberCoroutineScope()
	val haptics = LocalHapticFeedback.current
	val style = settings.style
	val update = { change: (QrStyle) -> QrStyle -> stores.updateSettings { it.copy(style = change(it.style)) } }
	
	val spin = remember { Animatable(0f) }
	val motion = MaterialTheme.motionScheme
	val shuffle: () -> Unit = {
		haptics.performHapticFeedback(HapticFeedbackType.Confirm)
		update { it.shuffled() }
		scope.launch {
			spin.snapTo(0f)
			spin.animateTo(360f, motion.slowSpatialSpec())
		}
	}
	
	Column {
		TopAppBar(
			title = { Text(stringResource(R.string.nav_style), style = MaterialTheme.typography.headlineMediumEmphasized) },
			actions = {
				WithTooltip(stringResource(R.string.style_save_look)) {
					FilledTonalIconButton(
						enabled = style !in settings.savedStyles,
						onClick = {
							haptics.performHapticFeedback(HapticFeedbackType.Confirm)
							stores.updateSettings {
								it.copy(
									savedStyles = (listOf(it.style) + (it.savedStyles - it.style))
										.take(AppSettings.MAX_SAVED_STYLES)
								)
							}
						},
						shapes = IconButtonDefaults.shapes()
					) {
						Icon(painterResource(R.drawable.ic_bookmark_add), stringResource(R.string.style_save_look))
					}
				}
				FilledTonalButton(
					onClick = shuffle,
					shapes = ButtonDefaults.shapes(),
					contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
					modifier = Modifier.padding(start = 4.dp)
				) {
					Icon(
						painterResource(R.drawable.ic_auto_awesome), null,
						Modifier.size(ButtonDefaults.IconSize).graphicsLayer { rotationZ = spin.value }
					)
					Text(stringResource(R.string.style_surprise), Modifier.padding(start = ButtonDefaults.IconSpacing))
				}
			},
			contentPadding = PaddingValues(start = 4.dp, end = 12.dp)
		)
		
		val options: @Composable ColumnScope.() -> Unit = {
			Looks(settings) { removed ->
				scope.launch {
					val result = snackbars.showSnackbar(
						resources.getString(R.string.style_look_removed), resources.getString(R.string.action_undo)
					)
					if (result == SnackbarResult.ActionPerformed) {
						stores.updateSettings { it.copy(savedStyles = (it.savedStyles + removed).distinct()) }
					}
				}
			}
			Shapes(style, update)
			Colors(style, update)
			Logo(style, update) { message -> scope.launch { snackbars.showSnackbar(message) } }
			Reliability(style, update)
		}
		
		BoxWithConstraints {
			if (maxWidth >= 720.dp) Row(Modifier.fillMaxSize()) {
				Box(Modifier.weight(1f).fillMaxHeight().padding(16.dp), contentAlignment = Alignment.TopCenter) {
					Preview(payload.ifEmpty { SAMPLE }, style, Modifier.widthIn(max = 420.dp))
				}
				Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 32.dp), content = options)
			} else Column(Modifier.fillMaxSize()) {
				// Stays put while the options scroll, so that every change is visible right away.
				Preview(
					payload.ifEmpty { SAMPLE }, style,
					Modifier
						.align(Alignment.CenterHorizontally)
						.padding(horizontal = 16.dp)
						.size(this@BoxWithConstraints.maxHeight.times(.36f).coerceIn(140.dp, 280.dp))
				)
				Column(
					Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 4.dp, bottom = 32.dp),
					content = options
				)
			}
		}
	}
}

@Composable
private fun Preview(content: String, style: QrStyle, modifier: Modifier) {
	val state = rememberQrState(content, style)
	val scannability = rememberScannability(state)
	Box(modifier, contentAlignment = Alignment.Center) {
		state.scene?.let {
			QrView(
				it, state.colors, style,
				description = stringResource(R.string.qr_code),
				shape = MaterialTheme.shapes.extraLarge,
				modifier = Modifier.padding(bottom = 26.dp)
			)
			ScannabilityPill(scannability, Modifier.align(Alignment.BottomCenter))
		}
	}
}

/** Small codes in every ready-made and saved look. */
@Composable
private fun Looks(settings: AppSettings, onRemoved: (QrStyle) -> Unit) {
	val stores = LocalContext.current.stores
	val select = { look: QrStyle ->
		// A look is about shapes and colors. The logo belongs to the user, not to the look.
		stores.updateSettings { it.copy(style = look.copy(logo = it.style.logo)) }
	}
	val isSelected = { look: QrStyle -> settings.style == look.copy(logo = settings.style.logo) }
	
	SectionTitle(stringResource(R.string.style_looks), Modifier.padding(horizontal = 16.dp))
	LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
		items(StylePreset.entries) {
			Look(it.style, stringResource(it.label), isSelected(it.style), { select(it.style) })
		}
	}
	AnimatedVisibility(settings.savedStyles.isNotEmpty()) {
		Column {
			SectionTitle(stringResource(R.string.style_saved_looks), Modifier.padding(horizontal = 16.dp))
			LazyRow(
				contentPadding = PaddingValues(horizontal = 16.dp),
				horizontalArrangement = Arrangement.spacedBy(8.dp)
			) {
				items(settings.savedStyles, key = { it.hashCode() }) { look ->
					Look(
						look, null, isSelected(look), { select(look) },
						onRemove = {
							stores.updateSettings { it.copy(savedStyles = it.savedStyles - look) }
							onRemoved(look)
						},
						modifier = Modifier.animateItem()
					)
				}
			}
		}
	}
}

@Composable
private fun Look(
	style: QrStyle,
	label: String?,
	selected: Boolean,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
	onRemove: (() -> Unit)? = null
) {
	val scene = remember(style) { QrScene.create("FastQr", style.copy(quietZone = 2, logo = LogoKind.NONE)) }
	val colors = style.resolveColors(LocalQrColors.current)
	val corner by animateDpAsState(
		if (selected) 32.dp else 16.dp, MaterialTheme.motionScheme.fastSpatialSpec(), label = "corner"
	)
	val shape = RoundedCornerShape(corner.coerceAtLeast(0.dp))
	val outline by animateColorAsState(
		if (selected) MaterialTheme.colorScheme.primary else Color.Transparent, label = "outline"
	)
	val description = label ?: stringResource(R.string.style_saved_looks)
	Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
		Box(
			Modifier
				.border(3.dp, outline, shape)
				.padding(5.dp)
				.size(88.dp)
				.clip(RoundedCornerShape((corner - 4.dp).coerceAtLeast(0.dp)))
				.combinedClickable(
					onLongClick = onRemove,
					onLongClickLabel = stringResource(R.string.action_delete),
					onClick = onClick
				)
				.semantics {
					contentDescription = description
					this.selected = selected
				}
		) {
			Canvas(Modifier.fillMaxSize()) {
				drawIntoCanvas { scene?.draw(it.nativeCanvas, size.width, colors) }
			}
		}
		if (label != null) Text(
			label,
			style = if (selected) MaterialTheme.typography.labelLargeEmphasized else MaterialTheme.typography.labelLarge,
			modifier = Modifier.padding(top = 2.dp)
		)
	}
}

@Composable
private fun Shapes(style: QrStyle, update: ((QrStyle) -> QrStyle) -> Unit) {
	val base = remember { QrStyle(quietZone = 0) }
	SectionTitle(stringResource(R.string.style_modules), Modifier.padding(horizontal = 16.dp))
	OptionRow(ModuleShape.entries) { shape ->
		ShapeOption(
			base.copy(module = shape), stringResource(shape.label), style.module == shape,
			Region(8f, 11f, 5f)
		) { update { it.copy(module = shape) } }
	}
	SectionTitle(stringResource(R.string.style_eye_frame), Modifier.padding(horizontal = 16.dp))
	OptionRow(EyeFrameShape.entries) { shape ->
		ShapeOption(
			base.copy(eyeFrame = shape, eyeBall = style.eyeBall), stringResource(shape.label),
			style.eyeFrame == shape, Region(0f, 0f, 7f)
		) { update { it.copy(eyeFrame = shape) } }
	}
	SectionTitle(stringResource(R.string.style_eye_ball), Modifier.padding(horizontal = 16.dp))
	OptionRow(EyeBallShape.entries) { shape ->
		ShapeOption(
			base.copy(eyeBall = shape, eyeFrame = style.eyeFrame), stringResource(shape.label),
			style.eyeBall == shape, Region(1.8f, 1.8f, 3.4f)
		) { update { it.copy(eyeBall = shape) } }
	}
}

@Composable
private fun <T> OptionRow(options: List<T>, option: @Composable (T) -> Unit) {
	LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
		items(options) { option(it) }
	}
}

/** The part of the sample code to look at, in modules. */
private data class Region(val x: Float, val y: Float, val count: Float)

/** A close-up of a real code in [style]. */
@Composable
private fun ShapeOption(style: QrStyle, label: String, selected: Boolean, region: Region, onClick: () -> Unit) {
	val scene = remember(style) { QrScene.create("FastQr", style) }
	val colors = MaterialTheme.colorScheme
	val corner by animateDpAsState(
		if (selected) 32.dp else 16.dp, MaterialTheme.motionScheme.fastSpatialSpec(), label = "corner"
	)
	val container by animateColorAsState(if (selected) colors.primary else colors.surfaceContainerHighest, label = "container")
	val ink by animateColorAsState(if (selected) colors.onPrimary else colors.onSurfaceVariant, label = "ink")
	Box(
		contentAlignment = Alignment.Center,
		modifier = Modifier
			.size(64.dp)
			.clip(RoundedCornerShape(corner.coerceAtLeast(0.dp)))
			.background(container)
			.selectable(selected, role = Role.RadioButton, onClick = onClick)
			.semantics { contentDescription = label }
	) {
		Canvas(Modifier.size(32.dp)) {
			drawIntoCanvas {
				scene?.drawRegion(it.nativeCanvas, size.width, region.x, region.y, region.count, ink.toArgb())
			}
		}
	}
}

@Composable
private fun Card(content: @Composable ColumnScope.() -> Unit) {
	Surface(
		shape = MaterialTheme.shapes.extraLarge,
		color = MaterialTheme.colorScheme.surfaceContainer,
		modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
	) {
		Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
	}
}

private enum class Ink(val label: Int) {
	FOREGROUND(R.string.color_foreground),
	GRADIENT_END(R.string.color_gradient_end),
	EYE(R.string.color_eye),
	BACKGROUND(R.string.color_background);
	
	fun of(colors: QrColors) = when (this) {
		FOREGROUND -> colors.foreground
		GRADIENT_END -> colors.gradientEnd
		EYE -> colors.eye
		BACKGROUND -> colors.background
	}
	
	fun set(style: QrStyle, color: Int) = when (this) {
		FOREGROUND -> style.copy(foreground = color)
		GRADIENT_END -> style.copy(gradientEnd = color)
		EYE -> style.copy(eyeColor = color)
		BACKGROUND -> style.copy(background = color)
	}
}

@Composable
private fun Colors(style: QrStyle, update: ((QrStyle) -> QrStyle) -> Unit) {
	val theme = LocalQrColors.current
	val colors = style.resolveColors(theme)
	var editing by rememberSaveable { mutableStateOf<Ink?>(null) }
	/** Starts custom colors from what is on screen, so that changing one leaves the others alone. */
	fun QrStyle.customized() = if (!themeColors) this else copy(
		themeColors = false,
		foreground = theme.foreground,
		gradientEnd = theme.gradientEnd,
		eyeColor = theme.eye,
		background = theme.background
	)
	
	SectionTitle(stringResource(R.string.style_colors), Modifier.padding(horizontal = 16.dp))
	Card {
		Row(
			verticalAlignment = Alignment.CenterVertically,
			modifier = Modifier
				.fillMaxWidth()
				.toggleable(style.themeColors, role = Role.Switch) { on ->
					update { if (on) it.copy(themeColors = true) else it.customized() }
				}
		) {
			Column(Modifier.weight(1f).padding(end = 12.dp)) {
				Text(stringResource(R.string.style_match_theme), style = MaterialTheme.typography.titleMedium)
				Text(
					stringResource(R.string.style_match_theme_body),
					style = MaterialTheme.typography.bodyMedium,
					color = MaterialTheme.colorScheme.onSurfaceVariant
				)
			}
			Switch(style.themeColors, onCheckedChange = null)
		}
		FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
			QrPalette.entries.forEach { palette ->
				Swatch(palette, !style.themeColors && palette.colors == colors) { update { it.with(palette) } }
			}
		}
		Text(stringResource(R.string.style_custom_colors), style = MaterialTheme.typography.titleSmall)
		Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
			Ink.entries.filter { it != Ink.GRADIENT_END || style.gradient != GradientKind.NONE }.forEach { ink ->
				Column(
					horizontalAlignment = Alignment.CenterHorizontally,
					modifier = Modifier
						.weight(1f)
						.clip(MaterialTheme.shapes.large)
						.selectable(false, role = Role.Button) { editing = ink }
						.padding(vertical = 8.dp)
				) {
					Box(
						Modifier
							.size(40.dp)
							.background(Color(ink.of(colors)), CircleShape)
							.border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
					)
					Text(
						stringResource(ink.label),
						style = MaterialTheme.typography.labelMedium,
						maxLines = 1,
						overflow = TextOverflow.Ellipsis,
						modifier = Modifier.padding(top = 4.dp)
					)
				}
			}
		}
		Text(stringResource(R.string.style_gradient), style = MaterialTheme.typography.titleSmall)
		ConnectedChoice(
			GradientKind.entries, style.gradient,
			{ kind -> update { it.copy(gradient = kind) } },
			{ stringResource(it.label) }
		)
	}
	
	editing?.let { ink ->
		ColorPickerSheet(
			stringResource(ink.label), ink.of(colors),
			onColorChange = { color -> update { ink.set(it.customized(), color) } },
			onDismiss = { editing = null }
		)
	}
}

@Composable
private fun Swatch(palette: QrPalette, selected: Boolean, onClick: () -> Unit) {
	val label = stringResource(palette.label)
	val corner by animateDpAsState(
		if (selected) 14.dp else 24.dp, MaterialTheme.motionScheme.fastSpatialSpec(), label = "corner"
	)
	val shape = RoundedCornerShape(corner.coerceAtLeast(0.dp))
	val outline = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
	Canvas(
		Modifier
			.size(48.dp)
			.clip(shape)
			.border(if (selected) 3.dp else 1.dp, outline, shape)
			.selectable(selected, role = Role.RadioButton, onClick = onClick)
			.semantics { contentDescription = label }
	) {
		drawRect(Color(palette.colors.background))
		drawCircle(
			Brush.linearGradient(
				listOf(Color(palette.colors.foreground), Color(palette.colors.gradientEnd))
			),
			radius = size.width * .28f
		)
	}
}

@Composable
private fun Logo(style: QrStyle, update: ((QrStyle) -> QrStyle) -> Unit, onMessage: (String) -> Unit) {
	val context = LocalContext.current
	val resources = LocalResources.current
	val scope = rememberCoroutineScope()
	val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
		if (uri != null) scope.launch {
			if (context.stores.setLogo(uri)) update { it.copy(logo = LogoKind.IMAGE) }
			else onMessage(resources.getString(R.string.message_picture_unreadable))
		}
	}
	val pick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
	
	SectionTitle(stringResource(R.string.style_logo), Modifier.padding(horizontal = 16.dp))
	Card {
		ConnectedChoice(
			LogoKind.entries, style.logo,
			{ kind ->
				if (kind == LogoKind.IMAGE && context.stores.logo.value == null) pick()
				else update { it.copy(logo = kind) }
			},
			{ stringResource(it.label) }
		)
		AnimatedVisibility(style.logo == LogoKind.IMAGE) {
			FilledTonalButton(onClick = pick, shapes = ButtonDefaults.shapes(), modifier = Modifier.fillMaxWidth()) {
				Icon(painterResource(R.drawable.ic_add_photo_alternate), null, Modifier.size(ButtonDefaults.IconSize))
				Text(stringResource(R.string.logo_change), Modifier.padding(start = ButtonDefaults.IconSpacing))
			}
		}
		Text(
			stringResource(R.string.logo_body),
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant
		)
	}
}

@Composable
private fun Reliability(style: QrStyle, update: ((QrStyle) -> QrStyle) -> Unit) {
	SectionTitle(stringResource(R.string.style_reliability), Modifier.padding(horizontal = 16.dp))
	Card {
		Text(stringResource(R.string.style_error_correction), style = MaterialTheme.typography.titleSmall)
		ConnectedChoice(
			ErrorCorrection.entries,
			if (style.logo == LogoKind.NONE) style.errorCorrection else ErrorCorrection.HIGH,
			{ level -> if (style.logo == LogoKind.NONE) update { it.copy(errorCorrection = level) } },
			{ stringResource(it.label) }
		)
		Text(
			stringResource(R.string.style_error_correction_body),
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant
		)
		
		val label = stringResource(R.string.style_quiet_zone)
		val range = QrStyle.QUIET_ZONE_RANGE
		val margin = remember {
			SliderState(
				value = style.quietZone.toFloat(),
				steps = range.last - range.first - 1,
				trackRange = range.first.toFloat()..range.last.toFloat()
			)
		}
		// Follow changes made elsewhere, such as picking a look.
		LaunchedEffect(style.quietZone) { margin.value = style.quietZone.toFloat() }
		Text("$label: ${margin.value.roundToInt()}", style = MaterialTheme.typography.titleSmall)
		Slider(
			state = margin,
			onValueChange = { value ->
				margin.value = value
				update { it.copy(quietZone = value.roundToInt()) }
			},
			modifier = Modifier.semantics { contentDescription = label }
		)
	}
}
