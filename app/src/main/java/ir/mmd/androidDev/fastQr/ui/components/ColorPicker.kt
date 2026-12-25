package ir.mmd.androidDev.fastQr.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import ir.mmd.androidDev.fastQr.R

@Composable
fun ColorPickerSheet(title: String, color: Int, onColorChange: (Int) -> Unit, onDismiss: () -> Unit) {
	ModalBottomSheet(onDismissRequest = onDismiss) {
		ColorPicker(
			title, color, onColorChange,
			Modifier
				.verticalScroll(rememberScrollState())
				.navigationBarsPadding()
				.padding(start = 24.dp, end = 24.dp, bottom = 24.dp)
		)
	}
}

@Composable
fun ColorPicker(title: String, color: Int, onColorChange: (Int) -> Unit, modifier: Modifier = Modifier) {
	// Kept apart from the color itself, which forgets the hue of grays and the saturation of black.
	val initial = remember { FloatArray(3).also { android.graphics.Color.colorToHSV(color, it) } }
	val hue = remember { SliderState(value = initial[0], trackRange = 0f..360f) }
	val saturation = remember { SliderState(value = initial[1]) }
	val brightness = remember { SliderState(value = initial[2]) }
	var hex by remember { mutableStateOf(color.toHex()) }
	
	fun publish() {
		val picked = Color.hsv(hue.value.coerceIn(0f, 360f), saturation.value, brightness.value).toArgb()
		hex = picked.toHex()
		onColorChange(picked)
	}
	
	Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
		Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
			Box(
				Modifier
					.size(64.dp)
					.background(Color(color), MaterialShapes.Cookie9Sided.toShape())
					.border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialShapes.Cookie9Sided.toShape())
			)
			Text(title, style = MaterialTheme.typography.headlineSmallEmphasized)
		}
		val pureHue = Color.hsv(hue.value.coerceIn(0f, 360f), 1f, 1f)
		GradientSlider(
			stringResource(R.string.color_hue), hue, List(7) { Color.hsv(it * 60f, 1f, 1f) }, ::publish
		)
		GradientSlider(
			stringResource(R.string.color_saturation), saturation,
			listOf(
				Color.hsv(0f, 0f, brightness.value),
				Color.hsv(hue.value.coerceIn(0f, 360f), 1f, brightness.value)
			),
			::publish
		)
		GradientSlider(
			stringResource(R.string.color_brightness), brightness, listOf(Color.Black, pureHue), ::publish
		)
		OutlinedTextField(
			value = hex,
			onValueChange = { typed ->
				hex = typed.filter { it.isLetterOrDigit() }.take(6).uppercase()
				val rgb = hex.takeIf { it.length == 6 }?.toIntOrNull(16) ?: return@OutlinedTextField
				val picked = rgb or 0xFF000000.toInt()
				val hsv = FloatArray(3).also { android.graphics.Color.colorToHSV(picked, it) }
				hue.value = hsv[0]
				saturation.value = hsv[1]
				brightness.value = hsv[2]
				onColorChange(picked)
			},
			prefix = { Text("#") },
			label = { Text(stringResource(R.string.color_hex)) },
			isError = hex.length != 6 || hex.toIntOrNull(16) == null,
			singleLine = true,
			keyboardOptions = KeyboardOptions(
				capitalization = KeyboardCapitalization.Characters,
				autoCorrectEnabled = false
			),
			modifier = Modifier.fillMaxWidth()
		)
	}
}

@Composable
private fun GradientSlider(label: String, state: SliderState, colors: List<Color>, onChange: () -> Unit) {
	Column {
		Text(label, style = MaterialTheme.typography.labelLarge)
		Slider(
			state = state,
			onValueChange = {
				state.value = it
				onChange()
			},
			track = {
				Box(
					Modifier
						.fillMaxWidth()
						.height(24.dp)
						.background(Brush.horizontalGradient(colors), CircleShape)
				)
			},
			modifier = Modifier.semantics { contentDescription = label }
		)
	}
}

private fun Int.toHex() = "%06X".format(this and 0xFFFFFF)
