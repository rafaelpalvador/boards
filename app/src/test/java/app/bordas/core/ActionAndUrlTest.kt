package app.bordas.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

class ActionAndUrlTest {

    @Test
    fun actionSerializationRoundTrip() {
        val original = Action(ActionType.OPEN_APP, "com.example.app", "Meu App")
        val raw = original.serialize()
        assertEquals(original, Action.deserialize(raw))
        assertEquals("Abrir Meu App", original.displayLabel())
    }

    @Test
    fun invalidSerializedActionReturnsNull() {
        assertNull(Action.deserialize(null))
        assertNull(Action.deserialize(""))
        assertNull(Action.deserialize("UNKNOWN_TYPE\u001Ffoo\u001Fbar"))
    }

    @Test
    fun urlNormalizerAddsHttpsWhenSchemeMissing() {
        assertEquals("https://google.com", UrlNormalizer.normalize("google.com"))
        assertEquals("https://wa.me/5511999999999", UrlNormalizer.normalize("  wa.me/5511999999999  "))
        assertEquals("https://example.org/path", UrlNormalizer.normalize("https://example.org/path"))
        assertEquals("tel:11999999999", UrlNormalizer.normalize("tel:11999999999"))
        assertEquals("mailto:test@example.com", UrlNormalizer.normalize("mailto:test@example.com"))
        assertEquals("", UrlNormalizer.normalize("   "))
    }

    @Test
    fun defaultActionsMatchExpectedSides() {
        assertEquals(ActionType.BACK, Prefs.defaultAction(Side.LEFT, Gesture.STRAIGHT).type)
        assertEquals(ActionType.QUICK_SETTINGS, Prefs.defaultAction(Side.LEFT, Gesture.DIAGONAL_DOWN_LONG).type)
        assertEquals(ActionType.FLASHLIGHT, Prefs.defaultAction(Side.RIGHT, Gesture.DIAGONAL_DOWN_LONG).type)
    }

    @Test
    fun obtainiumRedirectUrlPointsToBoardsRepoWithValidJson() {
        val prefix = "https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/"
        assertTrue(ServiceHelpers.OBTAINIUM_REDIRECT_URL.startsWith(prefix))
        val encodedJson = ServiceHelpers.OBTAINIUM_REDIRECT_URL.removePrefix(prefix)
        val decoded = URLDecoder.decode(encodedJson, StandardCharsets.UTF_8.name())
        assertTrue(decoded.contains("\"id\":\"app.bordas.gestos\""))
        assertTrue(decoded.contains("\"url\":\"https://github.com/rafaelpalvador/boards\""))
        assertTrue(decoded.contains("\\\"apkFilterRegEx\\\":\\\"^Bordas\\\""))
        assertTrue(decoded.contains("\\\"appName\\\":\\\"Bordas\\\""))
    }
}
