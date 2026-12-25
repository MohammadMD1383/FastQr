package ir.mmd.androidDev.fastQr

import ir.mmd.androidDev.fastQr.content.ContentDraft
import ir.mmd.androidDev.fastQr.content.ContentType
import ir.mmd.androidDev.fastQr.content.QrContent
import ir.mmd.androidDev.fastQr.content.WifiSecurity
import ir.mmd.androidDev.fastQr.data.History
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentTest {
	@Test
	fun `nothing is encoded while required fields are missing`() {
		ContentType.entries.forEach { assertEquals(it.name, "", ContentDraft(type = it).toPayload()) }
		assertEquals("", ContentDraft(ContentType.LOCATION, latitude = "95", longitude = "10").toPayload())
		assertEquals("", ContentDraft(ContentType.EVENT, eventTitle = "Party").toPayload())
	}
	
	@Test
	fun `links get a scheme only when they lack one`() {
		fun link(url: String) = ContentDraft(ContentType.LINK, url = url).toPayload()
		assertEquals("https://example.com/a?b=c", link(" example.com/a?b=c "))
		assertEquals("https://localhost:8080", link("localhost:8080"))
		assertEquals("http://example.com", link("http://example.com"))
		assertEquals("ftp://example.com", link("ftp://example.com"))
		assertEquals("mailto:a@b.c", link("mailto:a@b.c"))
	}
	
	@Test
	fun `wifi escapes special characters and reads back`() {
		val payload = ContentDraft(
			ContentType.WIFI, ssid = """Caf;é "5G"""", wifiPassword = """a\b:c,d""", wifiHidden = true
		).toPayload()
		assertEquals("""WIFI:T:WPA;S:Caf\;é \"5G\";P:a\\b\:c\,d;H:true;;""", payload)
		assertEquals("""Caf;é "5G"""", QrContent.parse(payload).title)
		
		val open = ContentDraft(
			ContentType.WIFI, ssid = "Lobby", wifiPassword = "left over", wifiSecurity = WifiSecurity.NONE
		).toPayload()
		assertEquals("WIFI:T:nopass;S:Lobby;;", open)
	}
	
	@Test
	fun `contacts and events read back`() {
		val contact = ContentDraft(
			ContentType.CONTACT, name = "Ada, Countess", contactPhone = "+44 1", organization = "Engine; Co"
		).toPayload()
		assertTrue(contact.contains("ORG:Engine\\; Co"))
		assertEquals("Ada, Countess", QrContent.parse(contact).title)
		assertEquals(ContentType.CONTACT, QrContent.parse(contact).type)
		
		val event = ContentDraft(ContentType.EVENT, eventTitle = "Launch", eventStart = "20270101T0930").toPayload()
		assertTrue(event.contains("DTSTART:20270101T093000"))
		assertEquals("Launch", QrContent.parse(event).title)
	}
	
	@Test
	fun `messages, mail and numbers become what other apps expect`() {
		assertEquals("tel:+989121234567", ContentDraft(ContentType.PHONE, phone = "+98 (912) ۱۲۳-۴۵۶۷").toPayload())
		val sms = ContentDraft(ContentType.SMS, smsNumber = "123 456", smsBody = "On my way: 5 min").toPayload()
		assertEquals("SMSTO:123456:On my way: 5 min", sms)
		assertEquals("smsto:123456?body=On%20my%20way%3A%205%20min", QrContent.parse(sms).uri)
		assertEquals(
			"mailto:a@b.co?subject=Hi%20there&body=1%2B1",
			ContentDraft(ContentType.EMAIL, email = "a@b.co", subject = "Hi there", emailBody = "1+1").toPayload()
		)
		assertEquals(
			"geo:-35.6892,51.389",
			ContentDraft(ContentType.LOCATION, latitude = "-35,6892", longitude = "51.3890").toPayload()
		)
	}
	
	@Test
	fun `plain text is recognized for what it is`() {
		fun type(text: String) = QrContent.parse(text).type
		assertEquals(ContentType.LINK, type("https://github.com/MohammadMD1383"))
		assertEquals(ContentType.LINK, type("example.com"))
		assertEquals(ContentType.EMAIL, type("someone@example.com"))
		assertEquals(ContentType.PHONE, type("+1 (555) 010-9999"))
		assertEquals(ContentType.TEXT, type("See example.com for more"))
		assertEquals(ContentType.TEXT, type("Note: buy milk"))
		assertEquals(ContentType.TEXT, type("12"))
		assertNull(QrContent.parse("just words").uri)
	}
	
	@Test
	fun `history keeps pins, moves repeats up and stays bounded`() {
		var history = History().add("a", 1).add("b", 2).togglePin("a").add("a", 3)
		assertEquals(listOf("a", "b"), history.entries.map { it.content })
		assertTrue(history.entries.first().pinned)
		
		repeat(History.MAX_UNPINNED + 50) { history = history.add("n$it", 10L + it) }
		assertEquals(History.MAX_UNPINNED + 1, history.entries.size)
		assertTrue(history.entries.any { it.content == "a" })
		assertEquals(listOf("a"), history.clearUnpinned().entries.map { it.content })
		
		val removed = history.entries[3]
		assertEquals(history, history.remove(removed.content).restore(removed))
	}
}
