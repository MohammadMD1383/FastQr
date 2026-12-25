package ir.mmd.androidDev.fastQr.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.WideNavigationRail
import androidx.compose.material3.WideNavigationRailItem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ir.mmd.androidDev.fastQr.R
import ir.mmd.androidDev.fastQr.content.ContentDraft
import ir.mmd.androidDev.fastQr.data.AppSettings
import ir.mmd.androidDev.fastQr.ui.screens.CreateScreen
import ir.mmd.androidDev.fastQr.ui.screens.HistoryScreen
import ir.mmd.androidDev.fastQr.ui.screens.SettingsScreen
import ir.mmd.androidDev.fastQr.ui.screens.StyleScreen
import kotlinx.coroutines.launch

enum class Tab(@StringRes val label: Int, @DrawableRes val icon: Int, @DrawableRes val selectedIcon: Int) {
	CREATE(R.string.nav_create, R.drawable.ic_qr_code_2, R.drawable.ic_qr_code_2_fill),
	STYLE(R.string.nav_style, R.drawable.ic_palette, R.drawable.ic_palette_fill),
	HISTORY(R.string.nav_history, R.drawable.ic_history, R.drawable.ic_history_fill),
	SETTINGS(R.string.nav_settings, R.drawable.ic_settings, R.drawable.ic_settings_fill)
}

@Composable
fun MainScreen(
	settings: AppSettings,
	tab: Tab,
	onTabChange: (Tab) -> Unit,
	draft: ContentDraft,
	onDraftChange: (ContentDraft) -> Unit
) {
	val snackbars = remember { SnackbarHostState() }
	val scope = rememberCoroutineScope()
	val showMessage: (String) -> Unit = remember {
		{ text ->
			scope.launch {
				snackbars.currentSnackbarData?.dismiss()
				snackbars.showSnackbar(text)
			}
		}
	}
	BackHandler(enabled = tab != Tab.CREATE) { onTabChange(Tab.CREATE) }
	
	BoxWithConstraints(Modifier.fillMaxSize()) {
		// Tablets, unfolded phones and phones on their side have width to spare rather than height.
		val wide = maxWidth >= 600.dp
		Row {
			if (wide) WideNavigationRail {
				Tab.entries.forEach {
					WideNavigationRailItem(
						selected = it == tab,
						onClick = { onTabChange(it) },
						icon = { TabIcon(it, it == tab) },
						label = { Text(stringResource(it.label)) },
						railExpanded = false
					)
				}
			}
			Scaffold(
				modifier = Modifier.weight(1f),
				snackbarHost = { SnackbarHost(snackbars) },
				bottomBar = {
					if (!wide) ShortNavigationBar {
						Tab.entries.forEach {
							ShortNavigationBarItem(
								selected = it == tab,
								onClick = { onTabChange(it) },
								icon = { TabIcon(it, it == tab) },
								label = { Text(stringResource(it.label)) }
							)
						}
					}
				},
				contentWindowInsets = WindowInsets(0)
			) { padding ->
				val screens = rememberSaveableStateHolder()
				val motion = MaterialTheme.motionScheme
				AnimatedContent(
					targetState = tab,
					transitionSpec = {
						val direction = if (targetState > initialState) 1 else -1
						(fadeIn(motion.defaultEffectsSpec()) +
							slideInHorizontally(motion.defaultSpatialSpec()) { direction * it / 6 })
							.togetherWith(fadeOut(motion.fastEffectsSpec()))
							.using(SizeTransform(clip = false))
					},
					label = "tab",
					modifier = Modifier.padding(padding).consumeWindowInsets(padding)
				) { shown ->
					Box(Modifier.fillMaxSize()) {
						screens.SaveableStateProvider(shown) {
							when (shown) {
								Tab.CREATE -> CreateScreen(settings, draft, onDraftChange, showMessage)
								Tab.STYLE -> StyleScreen(settings, draft.toPayload(), snackbars)
								Tab.HISTORY -> HistoryScreen(settings, snackbars)
								Tab.SETTINGS -> SettingsScreen(settings, showMessage)
							}
						}
					}
				}
			}
		}
	}
}

@Composable
private fun TabIcon(tab: Tab, selected: Boolean) =
	Icon(painterResource(if (selected) tab.selectedIcon else tab.icon), contentDescription = null)
