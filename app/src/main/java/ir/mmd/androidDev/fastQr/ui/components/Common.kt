package ir.mmd.androidDev.fastQr.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.toPath
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import ir.mmd.androidDev.fastQr.R
import ir.mmd.androidDev.fastQr.qr.Scannability

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
	Text(
		text = text,
		style = MaterialTheme.typography.titleMediumEmphasized,
		color = MaterialTheme.colorScheme.primary,
		modifier = modifier
			.padding(start = 8.dp, end = 8.dp, top = 20.dp, bottom = 8.dp)
			.semantics { heading() }
	)
}

/** Segmented lists in the color of the other cards, so that they stand out from the page. */
@Composable
fun cardListColors() =
	ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)

/** One choice out of a few, as a row of connected buttons that change shape when picked. */
@Composable
fun <T> ConnectedChoice(
	options: List<T>,
	selected: T,
	onSelect: (T) -> Unit,
	label: @Composable (T) -> String,
	modifier: Modifier = Modifier
) {
	Row(
		modifier = modifier
			.fillMaxWidth()
			.selectableGroup(),
		horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
	) {
		options.forEachIndexed { index, option ->
			ToggleButton(
				checked = option == selected,
				onCheckedChange = { onSelect(option) },
				shapes = when (index) {
					0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
					options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
					else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
				},
				// The default container is the color of the cards these sit on.
				colors = ToggleButtonDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
				contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
				modifier = Modifier
					.weight(1f)
					.semantics { role = Role.RadioButton }
			) {
				Text(label(option), maxLines = 1, overflow = TextOverflow.Ellipsis)
			}
		}
	}
}

/** An icon in one of the Material shapes. */
@Composable
fun ShapedIcon(
	@DrawableRes icon: Int,
	modifier: Modifier = Modifier,
	size: Dp = 44.dp,
	shape: Shape = MaterialShapes.Cookie9Sided.toShape()
) {
	Surface(
		shape = shape,
		color = MaterialTheme.colorScheme.tertiaryContainer,
		contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
		modifier = modifier.size(size)
	) {
		Box(contentAlignment = Alignment.Center) {
			Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(size * .5f))
		}
	}
}

/** Fills a place that has no content yet with a slowly turning, morphing shape and a few words. */
@Composable
fun EmptyState(
	@DrawableRes icon: Int,
	title: String,
	body: String,
	modifier: Modifier = Modifier,
	action: @Composable () -> Unit = {}
) {
	Column(
		modifier = modifier.padding(24.dp),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
	) {
		MorphingIcon(icon)
		Text(
			text = title,
			style = MaterialTheme.typography.headlineSmallEmphasized,
			textAlign = TextAlign.Center,
			modifier = Modifier.padding(top = 12.dp)
		)
		Text(
			text = body,
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
			textAlign = TextAlign.Center
		)
		action()
	}
}

@Composable
private fun MorphingIcon(@DrawableRes icon: Int) {
	val morph = remember { Morph(MaterialShapes.Cookie9Sided, MaterialShapes.SoftBurst) }
	val transition = rememberInfiniteTransition(label = "idle")
	val progress = transition.animateFloat(
		0f, 1f, infiniteRepeatable(tween(2600), RepeatMode.Reverse), label = "morph"
	)
	val rotation = transition.animateFloat(
		0f, 360f, infiniteRepeatable(tween(24_000, easing = LinearEasing)), label = "rotation"
	)
	val color = MaterialTheme.colorScheme.primaryContainer
	val path = remember { Path() }
	Box(
		contentAlignment = Alignment.Center,
		modifier = Modifier
			.size(112.dp)
			.drawBehind {
				morph.toPath(progress.value, path)
				path.transform(
					Matrix().apply {
						translate(center.x, center.y)
						rotateZ(rotation.value)
						scale(size.width, size.height)
						translate(-.5f, -.5f)
					}
				)
				drawPath(path, color)
			}
	) {
		Icon(
			painterResource(icon),
			contentDescription = null,
			tint = MaterialTheme.colorScheme.onPrimaryContainer,
			modifier = Modifier.size(48.dp)
		)
	}
}

/** Tells whether the code could be read back. A null [result] means that is still being found out. */
@Composable
fun ScannabilityPill(result: Scannability?, modifier: Modifier = Modifier) {
	val colors = MaterialTheme.colorScheme
	val container by animateColorAsState(
		when (result) {
			null -> colors.surfaceContainerHighest
			Scannability.GOOD -> colors.secondaryContainer
			Scannability.LOW_CONTRAST, Scannability.INVERTED -> colors.tertiaryContainer
			Scannability.UNREADABLE -> colors.errorContainer
		},
		label = "container"
	)
	val content = when (result) {
		null -> colors.onSurface
		Scannability.GOOD -> colors.onSecondaryContainer
		Scannability.LOW_CONTRAST, Scannability.INVERTED -> colors.onTertiaryContainer
		Scannability.UNREADABLE -> colors.onErrorContainer
	}
	Surface(shape = CircleShape, color = container, contentColor = content, modifier = modifier) {
		AnimatedContent(result, label = "scannability") { shown ->
			Row(
				verticalAlignment = Alignment.CenterVertically,
				horizontalArrangement = Arrangement.spacedBy(6.dp),
				modifier = Modifier.padding(start = 8.dp, end = 14.dp, top = 6.dp, bottom = 6.dp)
			) {
				if (shown == null) LoadingIndicator(Modifier.size(20.dp), color = content)
				else Icon(
					painterResource(
						when (shown) {
							Scannability.GOOD -> R.drawable.ic_check_circle
							Scannability.UNREADABLE -> R.drawable.ic_error
							else -> R.drawable.ic_warning
						}
					),
					contentDescription = null,
					modifier = Modifier.size(20.dp)
				)
				Text(
					stringResource(
						when (shown) {
							null -> R.string.scan_checking
							Scannability.GOOD -> R.string.scan_good
							Scannability.LOW_CONTRAST -> R.string.scan_low_contrast
							Scannability.INVERTED -> R.string.scan_inverted
							Scannability.UNREADABLE -> R.string.scan_unreadable
						}
					),
					style = MaterialTheme.typography.labelLargeEmphasized
				)
			}
		}
	}
}
