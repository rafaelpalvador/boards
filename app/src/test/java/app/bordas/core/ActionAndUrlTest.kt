package app.bordas.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    fun shortcutActionLabelAndPackageExtraction() {
        val intentUri = "intent://pay#Intent;scheme=nubank;package=com.nu.production;end"
        val action = Action(ActionType.OPEN_SHORTCUT, intentUri, "Nubank · Pagar")
        assertEquals(action, Action.deserialize(action.serialize()))
        assertEquals("Nubank · Pagar", action.displayLabel())
        assertEquals("com.nu.production", action.associatedPackageName())

        val componentUri = "#Intent;action=android.intent.action.MAIN;component=com.llamalab.automate/.StartFlowActivity;end"
        assertEquals("com.llamalab.automate", Action.extractPackageFromIntentUri(componentUri))
    }

    @Test
    fun customIntentSpecRoundTripAndExtrasParsing() {
        val spec = CustomIntentSpec(
            mode = IntentLaunchMode.BROADCAST,
            action = "app.bordas.PAGAR_PIX",
            dataUri = "pix://pagar?origem=borda",
            packageName = "com.llamalab.automate",
            className = "",
            mimeType = "text/plain",
            extrasRaw = "valor=50\nconfirmar=true\nnota=str:123\nid=long:9876543210\ntaxa=float:1.5\n# comentario\ntexto=olá mundo"
        )
        assertTrue(spec.isValid())
        val serialized = spec.serialize()
        val parsed = CustomIntentSpec.deserialize(serialized)
        assertEquals(spec, parsed)

        val extras = CustomIntentSpec.parseExtras(spec.extrasRaw)
        assertEquals(6, extras.size)
        assertEquals("valor" to 50, extras[0])
        assertEquals("confirmar" to true, extras[1])
        assertEquals("nota" to "123", extras[2])
        assertEquals("id" to 9876543210L, extras[3])
        assertEquals("taxa" to 1.5f, extras[4])
        assertEquals("texto" to "olá mundo", extras[5])

        val action = Action(ActionType.CUSTOM_INTENT, serialized, "")
        assertEquals("Broadcast: PAGAR_PIX", action.displayLabel())
        assertEquals("com.llamalab.automate", action.associatedPackageName())
        assertEquals(action, Action.deserialize(action.serialize()))

        assertFalse(CustomIntentSpec().isValid())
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
