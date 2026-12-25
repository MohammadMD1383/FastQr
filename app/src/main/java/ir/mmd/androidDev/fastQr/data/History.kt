package ir.mmd.androidDev.fastQr.data

import kotlinx.serialization.Serializable

@Serializable
data class HistoryEntry(
	val content: String,
	val time: Long,
	val pinned: Boolean = false
)

/** Newest first. The content identifies an entry, so showing the same thing again moves it to the top. */
@Serializable
data class History(val entries: List<HistoryEntry> = emptyList()) {
	fun add(content: String, time: Long): History {
		val pinned = entries.any { it.content == content && it.pinned }
		val updated = listOf(HistoryEntry(content, time, pinned)) + entries.filter { it.content != content }
		var room = MAX_UNPINNED
		return History(updated.filter { it.pinned || room-- > 0 })
	}
	
	fun togglePin(content: String) =
		History(entries.map { if (it.content == content) it.copy(pinned = !it.pinned) else it })
	
	fun remove(content: String) = History(entries.filter { it.content != content })
	
	/** Puts a removed entry back where it was. */
	fun restore(entry: HistoryEntry) =
		if (entries.any { it.content == entry.content }) this
		else History((entries + entry).sortedByDescending { it.time })
	
	fun clearUnpinned() = History(entries.filter { it.pinned })
	
	companion object {
		const val MAX_UNPINNED = 200
	}
}
