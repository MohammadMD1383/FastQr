package ir.mmd.androidDev.fastQr

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollTo
import ir.mmd.androidDev.fastQr.content.ContentDraft
import ir.mmd.androidDev.fastQr.content.ContentType
import ir.mmd.androidDev.fastQr.data.AppSettings
import ir.mmd.androidDev.fastQr.data.ThemeMode
import ir.mmd.androidDev.fastQr.qr.LogoKind
import ir.mmd.androidDev.fastQr.qr.StylePreset
import ir.mmd.androidDev.fastQr.ui.MainScreen
import ir.mmd.androidDev.fastQr.ui.Tab
import ir.mmd.androidDev.fastQr.ui.components.ColorPicker
import ir.mmd.androidDev.fastQr.ui.screens.FloatingContent
import ir.mmd.androidDev.fastQr.ui.screens.FloatingScreen
import ir.mmd.androidDev.fastQr.ui.theme.FastQrTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Opens every screen. With `-Pscreenshots` the pictures end up in docs/screenshots. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [37], qualifiers = "w412dp-h915dp-420dpi")
class ScreenshotTest {
	@get:Rule
	val compose = createAndroidComposeRule<ComponentActivity>()
	
	private val base = AppSettings(dynamicColor = false, themeMode = ThemeMode.LIGHT)
	private val wifi = ContentDraft(ContentType.WIFI, ssid = "Garden Café", wifiPassword = "espresso-2027")
	
	private fun capture(name: String) {
		// Lets the background work finish and the springs settle.
		repeat(8) {
			Thread.sleep(60)
			compose.mainClock.advanceTimeBy(500)
		}
		val picture = compose.onRoot().captureToImage().asAndroidBitmap()
		val folder = System.getProperty("screenshots") ?: return
		File(folder, "$name.png").apply { parentFile?.mkdirs() }.outputStream().use {
			picture.compress(Bitmap.CompressFormat.PNG, 100, it)
		}
	}
	
	private fun main(name: String, tab: Tab, settings: AppSettings = base, draft: ContentDraft = wifi, then: (() -> Unit)? = null) {
		compose.mainClock.autoAdvance = false
		compose.setContent {
			FastQrTheme(settings) { MainScreen(settings, tab, {}, draft, {}) }
		}
		compose.mainClock.advanceTimeBy(500)
		// Scrolling needs a running clock.
		if (then != null) {
			compose.mainClock.autoAdvance = true
			then()
			compose.mainClock.autoAdvance = false
		}
		capture(name)
	}
	
	private fun floating(name: String, content: FloatingContent, settings: AppSettings) {
		compose.mainClock.autoAdvance = false
		compose.setContent {
			FastQrTheme(settings) {
				Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.tertiaryContainer)) {
					FloatingScreen(content, settings, {}, {}, {})
				}
			}
		}
		capture(name)
	}
	
	@Test
	fun create() = main("create", Tab.CREATE)
	
	@Test
	fun createEmpty() = main("create_empty", Tab.CREATE, draft = ContentDraft())
	
	@Test
	fun createEmptyDark() =
		main("create_empty_dark", Tab.CREATE, base.copy(themeMode = ThemeMode.DARK), ContentDraft())
	
	@Test
	fun style() = main("style", Tab.STYLE, base.copy(style = StylePreset.COOKIE.style))
	
	@Test
	fun styleColors() = main("style_colors", Tab.STYLE, base.copy(style = StylePreset.BUBBLE.style)) {
		compose.onNodeWithText("Fine-tune").performScrollTo()
	}
	
	@Test
	fun styleEnd() = main(
		"style_logo", Tab.STYLE,
		base.copy(style = StylePreset.RAIN.style.copy(logo = LogoKind.AUTO), themeMode = ThemeMode.DARK)
	) { compose.onNodeWithContentDescription("Margin").performScrollTo() }
	
	@Test
	fun history() {
		val stores = RuntimeEnvironment.getApplication().stores
		val now = System.currentTimeMillis()
		stores.updateHistory {
			it.add("someone@example.com", now - 90_000_000).add("Meet at the north gate, 18:30", now - 9_000_000)
				.add("tel:+15550109999", now - 4_000_000).add("geo:35.6892,51.389", now - 2_000_000)
				.add("https://github.com/MohammadMD1383/FastQr", now - 300_000).add(wifi.toPayload(), now - 100_000)
				.togglePin(wifi.toPayload())
		}
		Thread.sleep(500)
		main("history", Tab.HISTORY)
	}
	
	@Test
	fun historyEmpty() = main("history_empty", Tab.HISTORY)
	
	@Test
	fun settings() = main("settings", Tab.SETTINGS)
	
	@Test
	fun settingsDark() =
		main("settings_dark", Tab.SETTINGS, base.copy(themeMode = ThemeMode.DARK, pureBlack = true))
	
	@Test
	fun popUp() = floating(
		"popup", FloatingContent.Text("https://github.com/MohammadMD1383/FastQr"),
		base.copy(themeMode = ThemeMode.DARK)
	)
	
	@Test
	fun popUpEmpty() = floating("popup_empty", FloatingContent.Problem(R.string.clipboard_empty_body), base)
	
	@Test
	@Config(qualifiers = "w915dp-h412dp-land-420dpi")
	fun popUpLandscape() = floating("popup_landscape", FloatingContent.Text(wifi.toPayload()), base)
	
	@Test
	@Config(qualifiers = "w1280dp-h800dp-land-240dpi")
	fun tabletStyle() = main("tablet_style", Tab.STYLE, base.copy(style = StylePreset.LEAF.style))
	
	@Test
	@Config(qualifiers = "w1280dp-h800dp-land-240dpi")
	fun tabletCreate() = main("tablet_create", Tab.CREATE)
	
	@Test
	@Config(qualifiers = "ar-w412dp-h915dp-420dpi", fontScale = 1.5f)
	fun rightToLeftWithLargeText() = main("rtl_large_text", Tab.CREATE)
	
	@Test
	fun colorPicker() {
		compose.mainClock.autoAdvance = false
		compose.setContent {
			FastQrTheme(base) { Surface { ColorPicker("Pattern", 0xFF5B21B6.toInt(), {}) } }
		}
		capture("color_picker")
	}
}
