package ir.mmd.androidDev.fastQr

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

class QrCodeGeneratorTile : TileService() {
	override fun onStartListening() {
		val tile = qsTile ?: return
		// It opens something rather than switching something on, so it never lights up.
		tile.state = Tile.STATE_INACTIVE
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) tile.subtitle = getString(R.string.tile_subtitle)
		tile.updateTile()
	}
	
	override fun onClick() {
		// Neither the clipboard nor the card is available over a secure lock screen.
		if (isSecure && isLocked) unlockAndRun(::open) else open()
	}
	
	@SuppressLint("StartActivityAndCollapseDeprecated")
	private fun open() {
		val intent = Intent(this, FloatingQrCodeActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
			startActivityAndCollapse(PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE))
		} else {
			@Suppress("DEPRECATION")
			startActivityAndCollapse(intent)
		}
	}
}
