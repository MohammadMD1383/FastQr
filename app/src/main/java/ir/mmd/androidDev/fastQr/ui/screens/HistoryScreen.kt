package ir.mmd.androidDev.fastQr.ui.screens

import android.text.format.DateUtils
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxDefaults
import androidx.compose.material3.SwipeToDismissBoxState
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.mmd.androidDev.fastQr.FloatingQrCodeActivity
import ir.mmd.androidDev.fastQr.R
import ir.mmd.androidDev.fastQr.content.QrContent
import ir.mmd.androidDev.fastQr.data.AppSettings
import ir.mmd.androidDev.fastQr.data.HistoryEntry
import ir.mmd.androidDev.fastQr.stores
import ir.mmd.androidDev.fastQr.ui.components.EmptyState
import ir.mmd.androidDev.fastQr.ui.components.SectionTitle
import ir.mmd.androidDev.fastQr.ui.components.cardListColors
import ir.mmd.androidDev.fastQr.ui.components.ShapedIcon
import ir.mmd.androidDev.fastQr.ui.icon
import ir.mmd.androidDev.fastQr.ui.label
import kotlinx.coroutines.launch

@Composable
fun HistoryScreen(settings: AppSettings, snackbars: SnackbarHostState) {
	val context = LocalContext.current
	val resources = LocalResources.current
	val stores = context.stores
	val scope = rememberCoroutineScope()
	// Null until loaded, to keep the empty state from flashing by.
	val history = stores.history.collectAsStateWithLifecycle(null).value ?: return
	var query by rememberSaveable { mutableStateOf("") }
	var confirmClear by rememberSaveable { mutableStateOf(false) }
	
	val matches = remember(history, query) {
		history.entries.filter { it.content.contains(query.trim(), ignoreCase = true) }
	}
	val (pinned, recent) = remember(matches) { matches.partition { it.pinned } }
	
	val delete = { entry: HistoryEntry ->
		stores.updateHistory { it.remove(entry.content) }
		scope.launch {
			snackbars.currentSnackbarData?.dismiss()
			val result = snackbars.showSnackbar(
				resources.getString(R.string.history_deleted), resources.getString(R.string.action_undo)
			)
			if (result == SnackbarResult.ActionPerformed) stores.updateHistory { it.restore(entry) }
		}
		Unit
	}
	
	Column {
		TopAppBar(
			title = { Text(stringResource(R.string.nav_history), style = MaterialTheme.typography.headlineMediumEmphasized) },
			actions = {
				if (history.entries.any { !it.pinned }) IconButton(onClick = { confirmClear = true }) {
					Icon(painterResource(R.drawable.ic_clear_all), stringResource(R.string.history_clear))
				}
			}
		)
		
		if (history.entries.isEmpty()) {
			EmptyState(
				R.drawable.ic_history,
				stringResource(R.string.history_empty_title),
				stringResource(if (settings.keepHistory) R.string.history_empty_body else R.string.history_off_body),
				Modifier.fillMaxSize()
			)
		} else LazyColumn(
			contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
			verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
			horizontalAlignment = Alignment.CenterHorizontally,
			modifier = Modifier.fillMaxSize().imePadding()
		) {
			item(key = "search") { SearchField(query) { query = it } }
			if (matches.isEmpty()) item(key = "none") {
				EmptyState(R.drawable.ic_search, stringResource(R.string.history_no_match), "")
			}
			entries("pinned", R.string.history_pinned, pinned, delete)
			entries("recent", R.string.history_recent, recent, delete)
		}
	}
	
	if (confirmClear) AlertDialog(
		onDismissRequest = { confirmClear = false },
		icon = { Icon(painterResource(R.drawable.ic_delete), null) },
		title = { Text(stringResource(R.string.history_clear_question)) },
		text = { Text(stringResource(R.string.history_clear_body)) },
		confirmButton = {
			TextButton(onClick = {
				stores.updateHistory { it.clearUnpinned() }
				confirmClear = false
			}) { Text(stringResource(R.string.action_clear)) }
		},
		dismissButton = {
			TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.action_cancel)) }
		}
	)
}

private fun LazyListScope.entries(
	key: String,
	title: Int,
	entries: List<HistoryEntry>,
	onDelete: (HistoryEntry) -> Unit
) {
	if (entries.isEmpty()) return
	item(key = key) {
		SectionTitle(stringResource(title), Modifier.fillMaxWidth().widthIn(max = 720.dp).animateItem())
	}
	itemsIndexed(entries, key = { _, entry -> "entry:${entry.content}" }) { index, entry ->
		Entry(entry, index, entries.size, onDelete, Modifier.widthIn(max = 720.dp).animateItem())
	}
}

@Composable
private fun Entry(
	entry: HistoryEntry,
	index: Int,
	count: Int,
	onDelete: (HistoryEntry) -> Unit,
	modifier: Modifier
) {
	val context = LocalContext.current
	val content = remember(entry.content) { QrContent.parse(entry.content) }
	val shapes = ListItemDefaults.segmentedShapes(index, count)
	val threshold = SwipeToDismissBoxDefaults.positionalThreshold
	SwipeToDismissBox(
		// Deliberately not saved: an entry brought back by undo would otherwise return already swiped away.
		state = remember {
			SwipeToDismissBoxState(SwipeToDismissBoxValue.Settled, threshold)
		},
		onDismiss = { if (it != SwipeToDismissBoxValue.Settled) onDelete(entry) },
		backgroundContent = {
			Box(
				Modifier
					.fillMaxSize()
					.background(MaterialTheme.colorScheme.errorContainer, shapes.shape)
					.padding(horizontal = 24.dp)
			) {
				for (side in listOf(Alignment.CenterStart, Alignment.CenterEnd)) Icon(
					painterResource(R.drawable.ic_delete), null,
					tint = MaterialTheme.colorScheme.onErrorContainer,
					modifier = Modifier.align(side)
				)
			}
		},
		modifier = modifier
	) {
		SegmentedListItem(
			onClick = { context.startActivity(FloatingQrCodeActivity.showIntent(context, entry.content)) },
			onLongClick = { onDelete(entry) },
			onLongClickLabel = stringResource(R.string.action_delete),
			shapes = shapes,
			colors = cardListColors(),
			leadingContent = { ShapedIcon(content.type.icon) },
			supportingContent = {
				val time = DateUtils.getRelativeTimeSpanString(
					entry.time, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS, DateUtils.FORMAT_ABBREV_RELATIVE
				)
				Text(stringResource(content.type.label) + " · " + time)
			},
			trailingContent = {
				IconToggleButton(
					checked = entry.pinned,
					onCheckedChange = { context.stores.updateHistory { it.togglePin(entry.content) } }
				) {
					Icon(
						painterResource(if (entry.pinned) R.drawable.ic_keep_fill else R.drawable.ic_keep),
						stringResource(if (entry.pinned) R.string.action_unpin else R.string.action_pin)
					)
				}
			}
		) {
			Text(content.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
		}
	}
}

@Composable
private fun SearchField(query: String, onChange: (String) -> Unit) {
	TextField(
		value = query,
		onValueChange = onChange,
		placeholder = { Text(stringResource(R.string.history_search)) },
		leadingIcon = { Icon(painterResource(R.drawable.ic_search), null) },
		trailingIcon = {
			AnimatedVisibility(query.isNotEmpty()) {
				IconButton(onClick = { onChange("") }) {
					Icon(painterResource(R.drawable.ic_close), stringResource(R.string.action_clear))
				}
			}
		},
		singleLine = true,
		shape = CircleShape,
		colors = TextFieldDefaults.colors(
			focusedIndicatorColor = Color.Transparent,
			unfocusedIndicatorColor = Color.Transparent
		),
		modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)
	)
}
