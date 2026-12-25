package ir.mmd.androidDev.fastQr.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toPath
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import ir.mmd.androidDev.fastQr.qr.QrColors
import ir.mmd.androidDev.fastQr.qr.QrScene
import ir.mmd.androidDev.fastQr.qr.QrStyle

/**
 * Shows a code. It opens up out of a turning cookie the first time, hops when its style changes, and
 * fades between colors.
 */
@Composable
fun QrView(
	scene: QrScene,
	colors: QrColors,
	style: QrStyle,
	description: String,
	shape: Shape,
	modifier: Modifier = Modifier
) {
	val reveal = remember { Animatable(0f) }
	LaunchedEffect(Unit) {
		reveal.animateTo(1f, spring(dampingRatio = .8f, stiffness = 90f))
	}
	
	val hop = remember { Animatable(1f) }
	val look = Triple(style.module, style.eyeFrame to style.eyeBall, style.logo)
	var shownLook by remember { mutableStateOf(look) }
	LaunchedEffect(look) {
		if (look == shownLook) return@LaunchedEffect
		shownLook = look
		hop.snapTo(.93f)
		hop.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow))
	}
	
	val foreground by animateColorAsState(Color(colors.foreground), label = "foreground")
	val gradientEnd by animateColorAsState(Color(colors.gradientEnd), label = "gradientEnd")
	val eye by animateColorAsState(Color(colors.eye), label = "eye")
	val background by animateColorAsState(Color(colors.background), label = "background")
	
	val cookie = MaterialShapes.Cookie12Sided.toPath()
	val clip = remember { Path() }
	
	Canvas(
		modifier
			.aspectRatio(1f)
			.graphicsLayer {
				scaleX = hop.value
				scaleY = hop.value
			}
			.clip(shape)
			.semantics {
				contentDescription = description
				role = Role.Image
			}
	) {
		val shown = QrColors(foreground.toArgb(), gradientEnd.toArgb(), eye.toArgb(), background.toArgb())
		val progress = reveal.value
		if (progress >= 1f && !reveal.isRunning) {
			scene.draw(drawContext.canvas.nativeCanvas, size.width, shown)
		} else {
			// The cookie has to outgrow the square, whose corners are 1.41 times as far out as its edges.
			val scale = size.width * 1.6f * progress
			clip.rewind()
			clip.addPath(cookie)
			clip.transform(
				Matrix().apply {
					translate(center.x, center.y)
					rotateZ(120f * (1 - progress))
					scale(scale, scale)
					translate(-.5f, -.5f)
				}
			)
			clipPath(clip) { scene.draw(drawContext.canvas.nativeCanvas, size.width, shown) }
		}
	}
}
