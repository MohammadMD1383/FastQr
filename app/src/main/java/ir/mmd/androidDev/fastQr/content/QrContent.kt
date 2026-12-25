package ir.mmd.androidDev.fastQr.content

import ir.mmd.androidDev.fastQr.qr.QrMatrix
import kotlinx.serialization.Serializable
import java.net.URLDecoder
import java.net.URLEncoder

enum class ContentType { TEXT, LINK, WIFI, CONTACT, EMAIL, PHONE, SMS, LOCATION, EVENT }

enum class WifiSecurity { WPA, WEP, NONE }

/** What the user has typed into the create screen so far. Fields of every type are kept while switching between them. */
@Serializable
data class ContentDraft(
	val type: ContentType = ContentType.TEXT,
	val text: String = "",
	val url: String = "",
	val ssid: String = "",
	val wifiPassword: String = "",
	val wifiSecurity: WifiSecurity = WifiSecurity.WPA,
	val wifiHidden: Boolean = false,
	val name: String = "",
	val organization: String = "",
	val contactPhone: String = "",
	val contactEmail: String = "",
	val website: String = "",
	val email: String = "",
	val subject: String = "",
	val emailBody: String = "",
	val phone: String = "",
	val smsNumber: String = "",
	val smsBody: String = "",
	val latitude: String = "",
	val longitude: String = "",
	val eventTitle: String = "",
	val eventPlace: String = "",
	/** Local wall-clock time as yyyyMMddTHHmm, or empty. */
	val eventStart: String = "",
	val eventEnd: String = ""
) {
	/** The text to put into the QR code, or an empty string while something required is missing. */
	fun toPayload(): String = when (type) {
		ContentType.TEXT -> text
		ContentType.LINK -> url.trim().let {
			if (it.isEmpty() || SCHEME.containsMatchIn(it)) it else "https://$it"
		}
		
		ContentType.WIFI -> if (ssid.isEmpty()) "" else buildString {
			append("WIFI:T:").append(if (wifiSecurity == WifiSecurity.NONE) "nopass" else wifiSecurity.name)
			append(";S:").append(ssid.escapeWifi())
			if (wifiSecurity != WifiSecurity.NONE) append(";P:").append(wifiPassword.escapeWifi())
			if (wifiHidden) append(";H:true")
			append(";;")
		}
		
		ContentType.CONTACT -> if (name.isBlank()) "" else lines(
			"BEGIN:VCARD",
			"VERSION:3.0",
			"N:;${name.trim().escapeText()};;;",
			"FN:${name.trim().escapeText()}",
			organization.trim().ifEmpty { null }?.let { "ORG:${it.escapeText()}" },
			contactPhone.trim().ifEmpty { null }?.let { "TEL;TYPE=CELL:${it.escapeText()}" },
			contactEmail.trim().ifEmpty { null }?.let { "EMAIL:${it.escapeText()}" },
			website.trim().ifEmpty { null }?.let { "URL:${it.escapeText()}" },
			"END:VCARD"
		)
		
		ContentType.EMAIL -> if (email.isBlank()) "" else {
			val query = listOf("subject" to subject, "body" to emailBody)
				.filter { it.second.isNotEmpty() }
				.joinToString("&") { "${it.first}=${it.second.percentEncode()}" }
			"mailto:${email.trim()}" + if (query.isEmpty()) "" else "?$query"
		}
		
		ContentType.PHONE -> phone.dialable().let { if (it.isEmpty()) "" else "tel:$it" }
		ContentType.SMS -> smsNumber.dialable().let { if (it.isEmpty()) "" else "SMSTO:$it:$smsBody" }
		ContentType.LOCATION -> {
			val lat = latitude.toCoordinate(90.0)
			val lon = longitude.toCoordinate(180.0)
			if (lat == null || lon == null) "" else "geo:$lat,$lon"
		}
		
		ContentType.EVENT -> if (eventTitle.isBlank() || eventStart.isEmpty()) "" else lines(
			"BEGIN:VEVENT",
			"SUMMARY:${eventTitle.trim().escapeText()}",
			"DTSTART:${eventStart}00",
			eventEnd.ifEmpty { null }?.let { "DTEND:${it}00" },
			eventPlace.trim().ifEmpty { null }?.let { "LOCATION:${it.escapeText()}" },
			"END:VEVENT"
		)
	}
}

/** What a piece of text is, how to describe it to people and what can be done with it. */
data class QrContent(
	val type: ContentType,
	val raw: String,
	val title: String,
	/** A URI that another app can open, if there is one. */
	val uri: String? = null
) {
	companion object {
		fun parse(raw: String): QrContent {
			// Not worth a look, and slow to look at.
			if (raw.length > QrMatrix.MAX_LENGTH) return QrContent(ContentType.TEXT, raw, raw.take(100))
			val trimmed = raw.trim()
			val scheme = trimmed.substringBefore(':', "").lowercase()
			return when {
				scheme == "wifi" -> QrContent(ContentType.WIFI, raw, wifiField(trimmed, 'S') ?: raw)
				trimmed.startsWith("BEGIN:VCARD", true) || scheme == "mecard" ->
					QrContent(ContentType.CONTACT, raw, contactName(trimmed) ?: raw)
				
				trimmed.startsWith("BEGIN:VEVENT", true) || trimmed.startsWith("BEGIN:VCALENDAR", true) ->
					QrContent(ContentType.EVENT, raw, property(trimmed, "SUMMARY") ?: raw)
				
				scheme == "mailto" -> QrContent(
					ContentType.EMAIL, raw, trimmed.drop(7).substringBefore('?').percentDecode(), trimmed
				)
				
				scheme == "tel" -> QrContent(ContentType.PHONE, raw, trimmed.drop(4), trimmed)
				scheme == "smsto" || scheme == "sms" -> {
					val rest = trimmed.substringAfter(':')
					val number = rest.substringBefore(':').substringBefore('?')
					val body = if (scheme == "smsto") rest.substringAfter(':', "") else ""
					val query = if (body.isEmpty()) "" else "?body=${body.percentEncode()}"
					QrContent(ContentType.SMS, raw, number, "smsto:$number$query")
				}
				
				scheme == "geo" -> QrContent(ContentType.LOCATION, raw, trimmed.drop(4).substringBefore('?'), trimmed)
				LINK.matches(trimmed) -> QrContent(
					ContentType.LINK, raw,
					trimmed.replace(Regex("^https?://(www\\.)?", RegexOption.IGNORE_CASE), "").trimEnd('/'),
					if (scheme == "http" || scheme == "https") trimmed else "https://$trimmed"
				)
				
				EMAIL.matches(trimmed) -> QrContent(ContentType.EMAIL, raw, trimmed, "mailto:$trimmed")
				PHONE.matches(trimmed) && trimmed.count { it.isDigit() } in 7..15 ->
					QrContent(ContentType.PHONE, raw, trimmed, "tel:${trimmed.dialable()}")
				
				else -> QrContent(ContentType.TEXT, raw, trimmed.ifEmpty { raw })
			}
		}
		
		private val LINK = Regex(
			"""(https?://\S+)|(www\.[^\s/]+\.\S+)|([a-z0-9-]+(\.[a-z0-9-]+)*\.(com|org|net|io|dev|app|ir|co|me|info|edu|gov)(/\S*)?)""",
			RegexOption.IGNORE_CASE
		)
		private val EMAIL = Regex("""[^\s@:/]+@[^\s@:/]+\.[^\s@:/]+""")
		private val PHONE = Regex("""\+?[\d\s().-]+""")
		
		private fun wifiField(text: String, key: Char) =
			Regex("""[:;]$key:((?:\\.|[^;\\])*)""").find(text)?.groupValues?.get(1)?.replace(Regex("""\\(.)"""), "$1")
		
		private fun property(text: String, name: String) =
			Regex("""^$name(?:;[^:\r\n]*)?:(.*)$""", setOf(RegexOption.MULTILINE, RegexOption.IGNORE_CASE))
				.find(text)?.groupValues?.get(1)?.trim()?.replace(Regex("""\\(.)"""), "$1")?.ifEmpty { null }
		
		private fun contactName(text: String) =
			property(text, "FN") ?: Regex("""[:;]N:([^;]*)""").find(text)?.groupValues?.get(1)?.ifEmpty { null }
	}
}

private val SCHEME = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*:(//|[^0-9])")

private fun lines(vararg lines: String?) = lines.filterNotNull().joinToString("\r\n")

private fun String.escapeWifi() = replace(Regex("""([\\;,:"])"""), """\\$1""")

private fun String.escapeText() =
	replace(Regex("""([\\;,])"""), """\\$1""").replace("\r\n", "\\n").replace("\n", "\\n")

private fun String.percentEncode() = URLEncoder.encode(this, "UTF-8").replace("+", "%20")

private fun String.percentDecode() =
	try {
		URLDecoder.decode(replace("+", "%2B"), "UTF-8")
	} catch (_: IllegalArgumentException) {
		this
	}

/** Keeps what a dialer understands. Digits of other scripts, such as Persian ones, become ASCII. */
private fun String.dialable() = mapNotNull { char ->
	val digit = Character.digit(char, 10)
	when {
		digit >= 0 -> '0' + digit
		char in "+*#," -> char
		else -> null
	}
}.joinToString("")

private fun String.toCoordinate(limit: Double) = trim().replace(',', '.').toDoubleOrNull()
	?.takeIf { it in -limit..limit }
	?.let { java.math.BigDecimal(it.toString()).stripTrailingZeros().toPlainString() }
