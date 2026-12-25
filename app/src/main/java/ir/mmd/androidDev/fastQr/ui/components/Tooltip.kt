package ir.mmd.androidDev.fastQr.ui.components

import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable

/** Names an icon-only button on long press or hover. */
@Composable
fun WithTooltip(text: String, content: @Composable () -> Unit) {
	TooltipBox(
		positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
		tooltip = { PlainTooltip { Text(text) } },
		state = rememberTooltipState(),
		content = content
	)
}
