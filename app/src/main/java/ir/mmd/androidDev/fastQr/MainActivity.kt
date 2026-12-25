package ir.mmd.androidDev.fastQr

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.service.quicksettings.TileService
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.mmd.androidDev.fastQr.content.ContentDraft
import ir.mmd.androidDev.fastQr.content.ContentType
import ir.mmd.androidDev.fastQr.content.QrContent
import ir.mmd.androidDev.fastQr.ui.MainScreen
import ir.mmd.androidDev.fastQr.ui.Tab
import ir.mmd.androidDev.fastQr.ui.theme.FastQrTheme
import ir.mmd.androidDev.fastQr.ui.theme.isDark
import kotlinx.serialization.json.Json

class MainActivity : ComponentActivity() {
	/** What another part of the app or the system asked for, until the screen has picked it up. */
	private var request by mutableStateOf<Request?>(null)
	
	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		enableEdgeToEdge()
		if (savedInstanceState == null) request = intent.toRequest()
		
		setContent {
			// The window background stands in for the few milliseconds until the settings are there.
			val settings = stores.settings.collectAsStateWithLifecycle().value ?: return@setContent
			var tab by rememberSaveable { mutableStateOf(Tab.CREATE) }
			var draft by rememberSaveable(stateSaver = DraftSaver) { mutableStateOf(ContentDraft()) }
			
			val dark = settings.isDark()
			DisposableEffect(dark) {
				val style = SystemBarStyle.auto(
					Color.TRANSPARENT, Color.TRANSPARENT
				) { dark }
				enableEdgeToEdge(style, style)
				onDispose {}
			}
			
			LaunchedEffect(request) {
				request?.let {
					tab = it.tab
					it.edit(draft)?.let { edited -> draft = edited }
					request = null
				}
			}
			
			FastQrTheme(settings) {
				MainScreen(
					settings = settings,
					tab = tab,
					onTabChange = { tab = it },
					draft = draft,
					onDraftChange = { draft = it }
				)
			}
		}
	}
	
	override fun onNewIntent(intent: Intent) {
		super.onNewIntent(intent)
		setIntent(intent)
		request = intent.toRequest()
	}
	
	private class Request(val tab: Tab, val edit: (ContentDraft) -> ContentDraft? = { null })
	
	private fun Intent.toRequest(): Request? {
		if (action == TileService.ACTION_QS_TILE_PREFERENCES) return Request(Tab.SETTINGS)
		getStringExtra(EXTRA_TYPE)?.let { name ->
			val type = ContentType.entries.find { it.name == name } ?: return null
			return Request(Tab.CREATE) { it.copy(type = type) }
		}
		getStringExtra(EXTRA_EDIT)?.let { text ->
			// An empty request just opens the screen, with whatever was being written.
			return Request(Tab.CREATE) {
				if (text.isEmpty()) null
				else if (QrContent.parse(text).type == ContentType.LINK) it.copy(type = ContentType.LINK, url = text)
				else it.copy(type = ContentType.TEXT, text = text)
			}
		}
		return null
	}
	
	companion object {
		private const val EXTRA_TYPE = "ir.mmd.androidDev.fastQr.TYPE"
		private const val EXTRA_EDIT = "ir.mmd.androidDev.fastQr.EDIT"
		
		fun editIntent(context: Context, text: String): Intent =
			Intent(context, MainActivity::class.java)
				.putExtra(EXTRA_EDIT, text)
				.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
		
		private val DraftSaver = Saver<ContentDraft, String>(
			save = { Json.encodeToString(ContentDraft.serializer(), it) },
			restore = { Json.decodeFromString(ContentDraft.serializer(), it) }
		)
	}
}
