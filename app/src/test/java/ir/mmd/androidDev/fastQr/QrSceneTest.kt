package ir.mmd.androidDev.fastQr

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Path
import androidx.core.graphics.PathParser
import androidx.core.graphics.createBitmap
import ir.mmd.androidDev.fastQr.qr.ErrorCorrection
import ir.mmd.androidDev.fastQr.qr.EyeBallShape
import ir.mmd.androidDev.fastQr.qr.EyeFrameShape
import ir.mmd.androidDev.fastQr.qr.GradientKind
import ir.mmd.androidDev.fastQr.qr.ModuleShape
import ir.mmd.androidDev.fastQr.qr.QrColors
import ir.mmd.androidDev.fastQr.qr.QrPalette
import ir.mmd.androidDev.fastQr.qr.QrReader
import ir.mmd.androidDev.fastQr.qr.QrScene
import ir.mmd.androidDev.fastQr.qr.QrStyle
import ir.mmd.androidDev.fastQr.qr.Scannability
import ir.mmd.androidDev.fastQr.qr.StylePreset
import ir.mmd.androidDev.fastQr.qr.checkScannability
import ir.mmd.androidDev.fastQr.qr.shuffled
import ir.mmd.androidDev.fastQr.qr.with
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [37])
class QrSceneTest {
	private val ink = QrPalette.INK.colors
	private val logo: Bitmap = createBitmap(64, 64).apply { eraseColor(Color.RED) }
	
	private fun verdict(content: String, style: QrStyle, colors: QrColors, logo: Bitmap? = null) =
		QrScene.create(content, style, logo)!!.checkScannability(style, colors)
	
	@Test
	fun `every combination of shapes can be read, with and without a logo`() {
		val broken = buildList {
			for (module in ModuleShape.entries) for (frame in EyeFrameShape.entries) for (ball in EyeBallShape.entries) {
				val style = QrStyle(module, frame, ball)
				if (verdict(LINK, style, ink) != Scannability.GOOD) add("$module $frame $ball")
				if (verdict(LINK, style, ink, logo) != Scannability.GOOD) add("$module $frame $ball + logo")
			}
		}
		assertEquals(emptyList<String>(), broken)
	}
	
	@Test
	fun `every palette and look can be read`() {
		for (palette in QrPalette.entries) for (gradient in GradientKind.entries) {
			val style = QrStyle().with(palette).copy(gradient = gradient)
			val expected = if (palette == QrPalette.NIGHT) Scannability.INVERTED else Scannability.GOOD
			assertEquals("$palette $gradient", expected, verdict(LINK, style, palette.colors))
		}
		for (preset in StylePreset.entries) for (content in listOf("Hi", LINK, "سلام دنیا 👋", "x".repeat(600))) {
			assertTrue("$preset", verdict(content, preset.style, ink) == Scannability.GOOD)
		}
	}
	
	@Test
	fun `shuffling always gives a different look that can be read`() {
		val random = Random(7)
		var style = QrStyle()
		repeat(60) {
			val next = style.shuffled(random)
			assertFalse(next == style)
			val colors = QrColors(next.foreground, next.gradientEnd, next.eyeColor, next.background)
			assertEquals("$next", Scannability.GOOD, verdict(LINK, next, colors))
			style = next
		}
	}
	
	@Test
	fun `bad colors are called out`() {
		val gray = QrColors(0xFFBBBBBB.toInt(), 0xFFBBBBBB.toInt(), 0xFFBBBBBB.toInt(), QrStyle.WHITE)
		assertEquals(Scannability.LOW_CONTRAST, verdict(LINK, QrStyle(), gray))
		val nothing = QrColors(QrStyle.WHITE, QrStyle.WHITE, QrStyle.WHITE, QrStyle.WHITE)
		assertEquals(Scannability.UNREADABLE, verdict(LINK, QrStyle(), nothing))
	}
	
	@Test
	fun `long content lowers error correction, drops the logo and finally gives up`() {
		val style = QrStyle(errorCorrection = ErrorCorrection.HIGH)
		assertEquals(ErrorCorrection.HIGH, QrScene.create("x".repeat(1200), style)!!.matrix.errorCorrection)
		assertEquals(ErrorCorrection.LOW, QrScene.create("x".repeat(2900), style)!!.matrix.errorCorrection)
		assertTrue(QrScene.create(LINK, style, logo)!!.hasLogo)
		assertFalse(QrScene.create("x".repeat(2900), style, logo)!!.hasLogo)
		assertNull(QrScene.create("x".repeat(3000), style))
		assertNull(QrScene.create("", style))
	}
	
	@Test
	fun `svg is well formed and draws the same modules`() {
		for (gradient in GradientKind.entries) for (module in ModuleShape.entries) {
			val style = QrStyle(module, gradient = gradient)
			val scene = QrScene.create(LINK, style, logo)!!
			val svg = scene.toSvg(1024, ink)
			val root = DocumentBuilderFactory.newInstance().newDocumentBuilder()
				.parse(svg.byteInputStream()).documentElement
			val paths = root.getElementsByTagName("path")
			assertEquals(2, paths.length)
			
			// Fill the SVG paths by hand and read the result.
			val scale = 8f
			val bitmap = createBitmap((scene.side * scale).toInt(), (scene.side * scale).toInt())
			bitmap.eraseColor(Color.WHITE)
			val canvas = android.graphics.Canvas(bitmap)
			canvas.scale(scale, scale)
			canvas.translate(style.quietZone.toFloat(), style.quietZone.toFloat())
			repeat(2) {
				val path: Path = PathParser.createPathFromPathData(paths.item(it).attributes.getNamedItem("d").nodeValue)
				assertNotNull(path)
				canvas.drawPath(path, android.graphics.Paint())
			}
			assertEquals("$module", LINK, QrReader.read(bitmap))
		}
	}
	
	@Test
	fun `transparent pictures keep their background clear and stay readable`() {
		val scene = QrScene.create(LINK, QrStyle())!!
		val bitmap = scene.toBitmap(512, ink, transparent = true)
		assertEquals(0, Color.alpha(bitmap.getPixel(0, 0)))
		assertEquals(LINK, QrReader.read(bitmap))
	}
	
	private companion object {
		const val LINK = "https://github.com/MohammadMD1383/FastQr"
	}
}
