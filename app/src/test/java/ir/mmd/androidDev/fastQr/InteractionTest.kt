package ir.mmd.androidDev.fastQr

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.PersistableBundle
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import ir.mmd.androidDev.fastQr.qr.GradientKind
import ir.mmd.androidDev.fastQr.qr.ModuleShape
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Walks through the app the way a person would, starting from the real activities. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [37], qualifiers = "w412dp-h915dp-420dpi")
class InteractionTest {
	@get:Rule
	val compose = createEmptyComposeRule()
	
	private val app = ApplicationProvider.getApplicationContext<FastQrApp>()
	private val history get() = runBlocking { app.stores.history.first().entries.map { it.content } }
	
	private fun waitFor(condition: () -> Boolean) = compose.waitUntil(10_000, condition)
	private fun code(description: String) = compose.onNodeWithContentDescription(description, substring = true)
	
	@Test
	fun typedTextBecomesACodeThatCanBeSaved() {
		ActivityScenario.launch(MainActivity::class.java).use {
			waitFor { compose.onNodeWithText("What shall we encode?").isDisplayed() }
			compose.onNode(hasSetTextAction() and hasText("Text")).performTextInput("hello 42")
			waitFor { code("QR code").isDisplayed() && compose.onNodeWithContentDescription("Save").isDisplayed() }
			assertEquals(emptyList<String>(), history)
			
			compose.onNodeWithContentDescription("Save").performClick()
			waitFor { history == listOf("hello 42") }
		}
	}
	
	@Test
	fun styleChangesAreKept() {
		ActivityScenario.launch(MainActivity::class.java).use {
			waitFor { compose.onNodeWithText("Style").isDisplayed() }
			compose.onNodeWithText("Style").performClick()
			waitFor { compose.onNodeWithContentDescription("Dots").isDisplayed() }
			compose.onNodeWithContentDescription("Dots").performClick()
			waitFor { app.stores.settings.value?.style?.module == ModuleShape.DOTS }
			compose.onNodeWithText("Radial").performScrollTo().performClick()
			waitFor { app.stores.settings.value?.style?.gradient == GradientKind.RADIAL }
			
			compose.onNodeWithContentDescription("Save this look").performClick()
			waitFor { app.stores.settings.value?.savedStyles?.size == 1 }
			val before = app.stores.settings.value?.style
			compose.onNodeWithText("Surprise me").performClick()
			waitFor { app.stores.settings.value?.style != before }
		}
	}
	
	@Test
	fun sharedTextShowsUpAndIsRemembered() {
		val share = Intent(app, FloatingQrCodeActivity::class.java)
			.setAction(Intent.ACTION_SEND).setType("text/plain")
			.putExtra(Intent.EXTRA_TEXT, "https://example.com")
		// Not closed: a scenario loses track of an activity that takes on a new intent, and would wait for it in vain.
		val scenario = ActivityScenario.launch<FloatingQrCodeActivity>(share)
		waitFor { code("example.com").isDisplayed() }
		waitFor { history == listOf("https://example.com") }
		
		// A second request while the first is still showing replaces it.
		val second = FloatingQrCodeActivity.showIntent(app, "second")
		scenario.onActivity { InstrumentationRegistry.getInstrumentation().callActivityOnNewIntent(it, second) }
		waitFor { code("second").isDisplayed() }
		scenario.onActivity { it.finish() }
	}
	
	@Test
	fun sensitiveClipboardIsShownButNotRemembered() {
		val clip = ClipData.newPlainText("", "hunter2")
		clip.description.extras = PersistableBundle().apply { putBoolean("android.content.extra.IS_SENSITIVE", true) }
		app.getSystemService(ClipboardManager::class.java).setPrimaryClip(clip)
		ActivityScenario.launch<FloatingQrCodeActivity>(Intent(app, FloatingQrCodeActivity::class.java)).use {
			it.onActivity { activity -> activity.onWindowFocusChanged(true) }
			waitFor { code("hunter2").isDisplayed() }
			assertFalse(history.contains("hunter2"))
		}
	}
}
