package ir.mmd.androidDev.fastQr

import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.IntentCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import ir.mmd.androidDev.fastQr.qr.ImageLoader
import ir.mmd.androidDev.fastQr.qr.QrMatrix
import ir.mmd.androidDev.fastQr.qr.QrReader
import ir.mmd.androidDev.fastQr.ui.screens.FloatingContent
import ir.mmd.androidDev.fastQr.ui.screens.FloatingScreen
import ir.mmd.androidDev.fastQr.ui.theme.FastQrTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Shows a code on a card over whatever is on screen: from the tile, the share sheet or selected text. */
class FloatingQrCodeActivity : ComponentActivity() {
	private var contents by mutableStateOf<FloatingContent>(FloatingContent.Loading)
	
	/** Counts requests, so that a new one gets a card of its own even if the last was on its way out. */
	private var request by mutableIntStateOf(0)
	private var waitingForClipboard = false
	private var reading: Job? = null
	
	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		enableEdgeToEdge()
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
			window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
			window.attributes = window.attributes.apply { blurBehindRadius = 60 }
		}
		
		// After a rotation the text comes back from the saved state, since the clipboard may have changed.
		val saved = savedInstanceState?.getString(STATE_TEXT)
		if (saved != null) contents = FloatingContent.Text(saved, isNew = false) else handle(intent)
		
		setContent {
			val settings = stores.settings.collectAsStateWithLifecycle().value ?: return@setContent
			val current = contents
			LaunchedEffect(settings.boostBrightness, current is FloatingContent.Text) {
				val boost = settings.boostBrightness && current is FloatingContent.Text
				window.attributes = window.attributes.apply {
					screenBrightness =
						if (boost) WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_FULL
						else WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
				}
				if (current is FloatingContent.Text) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
			}
			LaunchedEffect(current) {
				if (current is FloatingContent.Text && current.isNew && !current.isSensitive) {
					stores.remember(current.text)
				}
			}
			
			FastQrTheme(settings) {
				key(request) {
					FloatingScreen(
						content = current,
						settings = settings,
						onMessage = { Toast.makeText(this, it, Toast.LENGTH_SHORT).show() },
						onEdit = {
							startActivity(MainActivity.editIntent(this, it))
							finish()
						},
						onDismissed = ::finish
					)
				}
			}
		}
	}
	
	override fun onNewIntent(intent: Intent) {
		super.onNewIntent(intent)
		setIntent(intent)
		request++
		handle(intent)
		// The window may already have focus, in which case it will not be told again.
		if (hasWindowFocus()) readClipboard()
	}
	
	override fun onSaveInstanceState(outState: Bundle) {
		super.onSaveInstanceState(outState)
		// Saved state has a size limit, and text beyond this has no code to show anyway.
		(contents as? FloatingContent.Text)?.takeIf { it.text.length <= QrMatrix.MAX_LENGTH }
			?.let { outState.putString(STATE_TEXT, it.text) }
	}
	
	/** Android only hands out the clipboard to the window that has focus. */
	override fun onWindowFocusChanged(hasFocus: Boolean) {
		super.onWindowFocusChanged(hasFocus)
		if (hasFocus) readClipboard()
	}
	
	private fun handle(intent: Intent) {
		reading?.cancel()
		waitingForClipboard = false
		contents = FloatingContent.Loading
		val text = when (intent.action) {
			Intent.ACTION_SEND -> {
				val picture = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
				if (picture != null && intent.type?.startsWith("image/") == true) return readPicture(picture)
				intent.getCharSequenceExtra(Intent.EXTRA_TEXT)
			}
			
			Intent.ACTION_PROCESS_TEXT -> intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)
			ACTION_SHOW -> intent.getCharSequenceExtra(Intent.EXTRA_TEXT)
			else -> {
				waitingForClipboard = true
				return
			}
		}
		contents =
			if (text.isNullOrEmpty()) FloatingContent.Problem(R.string.nothing_shared_body)
			else FloatingContent.Text(text.toString())
	}
	
	private fun readClipboard() {
		if (!waitingForClipboard) return
		waitingForClipboard = false
		val clip = getSystemService(ClipboardManager::class.java).primaryClip
		val item = clip?.takeIf { it.itemCount > 0 }?.getItemAt(0)
		val text = item?.text ?: item?.uri?.takeIf { it.scheme == "http" || it.scheme == "https" }?.toString()
		contents =
			if (text.isNullOrBlank()) FloatingContent.Problem(R.string.clipboard_empty_body)
			else FloatingContent.Text(text.toString(), isSensitive = clip?.description?.isSensitive() == true)
	}
	
	private fun readPicture(uri: Uri) {
		reading = lifecycleScope.launch {
			contents = withContext(Dispatchers.Default) {
				val picture = ImageLoader.load(this@FloatingQrCodeActivity, uri, MAX_PICTURE_SIDE)
				if (picture == null) FloatingContent.Problem(R.string.message_picture_unreadable)
				else QrReader.read(picture)?.let { FloatingContent.Text(it) }
					?: FloatingContent.Problem(R.string.message_no_code_found)
			}
		}
	}
	
	/** Password managers mark what they copy. The flag has had this name since before it was in the SDK. */
	private fun ClipDescription.isSensitive() =
		extras?.getBoolean("android.content.extra.IS_SENSITIVE") == true
	
	companion object {
		private const val ACTION_SHOW = "ir.mmd.androidDev.fastQr.SHOW"
		private const val STATE_TEXT = "text"
		const val MAX_PICTURE_SIDE = 1600
		
		fun showIntent(context: Context, text: String): Intent =
			Intent(context, FloatingQrCodeActivity::class.java)
				.setAction(ACTION_SHOW)
				.putExtra(Intent.EXTRA_TEXT, text)
				.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
	}
}
