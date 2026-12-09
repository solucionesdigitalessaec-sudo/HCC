package cl.carrerarentable.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ScreenFilterTest {

    private fun l(text: String, top: Int) = ScreenLine(text, top, top + 30)

    /** Nuestro panel arriba y la tarjeta de Uber abajo, como en una captura real. */
    private val screen = listOf(
        l("X NO RENTABLE", 100), l("$358/km", 150), l("faltan $9.102 para llegar a $700/km", 210),
        l("PAGAN", 260), l("$9.518", 290), l("POR HORA", 260), l("$17.305", 290),
        l("KM A MANEJAR", 340), l("26,6 km", 370), l("1,6 + 25,0 km", 400), l("MINUTOS", 340), l("33 min", 370),
        l("toca para cerrar · arrastra para mover", 440),
        l("Uber Priority", 700), l("CLP9,518", 740), l("CLP358/km est.", 790),
        l("4 min • 1.6 km", 900), l("29 min • 25.0 km", 1100), l("Aceptar", 1300),
    )

    @Test
    fun ownPanelIsRemovedAndRealOfferRemains() {
        val cleaned = ScreenFilter.removeOwnPanel(screen)
        assertNotNull(cleaned)
        assertTrue(cleaned.none { it.text.contains("RENTABLE") || it.text == "26,6 km" })
        val offer = OfferParser.parse(cleaned.map { it.text })
        assertNotNull(offer)
        assertEquals(9518.0, offer.price)
        assertTrue(kotlin.math.abs(offer.distanceKm - 26.6) < 0.01)
    }

    @Test
    fun onlyOurPanelVisibleGivesNoOffer() {
        val onlyPanel = screen.take(13)
        val cleaned = ScreenFilter.removeOwnPanel(onlyPanel)
        assertNotNull(cleaned)
        assertNull(OfferParser.parse(cleaned.map { it.text }))
    }

    @Test
    fun partialPanelDiscardsTheCapture() {
        // El panel a medio cerrar: se ve el encabezado pero no el pie.
        assertNull(ScreenFilter.removeOwnPanel(screen.take(5)))
    }

    @Test
    fun mapLabelsDoNotCountWhenLegsAreRequired() {
        // OCR sin el punto separador, y textos del mapa con km y min sueltos.
        val lines = listOf(
            "Santiago", "Lo Barnechea", "5 min", "Autopista 12 km", "CLP9,518",
            "4 min 1.6 km", "Avenida Ossa", "29 min 25.0 km", "Aceptar",
        )
        val offer = OfferParser.parse(lines, requireLegs = true)
        assertNotNull(offer)
        assertEquals(9518.0, offer.price)
        assertTrue(kotlin.math.abs(offer.distanceKm - 26.6) < 0.01)
        assertTrue(kotlin.math.abs(offer.durationMin!! - 33.0) < 0.01)
        assertNull(OfferParser.parse(listOf("CLP9,518", "Autopista 12 km", "5 min", "Aceptar"), requireLegs = true))
    }

    @Test
    fun settingsTextDoesNotDiscardTheCapture() {
        val lines = listOf(l("Mínimo por hora ($) · 0 = no exigir", 100), l("Desliza para conectarte", 900), l("KMRentable", 50))
        assertEquals(3, ScreenFilter.removeOwnPanel(lines)?.size)
    }

    @Test
    fun compactPanelIsRemoved() {
        // Panel compacto arriba y la lista de Cabify abajo.
        val screen = listOf(
            l("X NO RENTABLE $428/km", 100), l("faltan $2.445 para $700/km", 140),
            l("$3.855", 180), l("$7.461", 180), l("9,0 km", 180), l("31 min", 180),
            l("PAGAN", 205), l("POR HORA", 205), l("KM", 205), l("MINUTOS", 205),
            l("Cabify", 500), l("$ 3.855 para ti", 540), l("14 min · 4 km", 600), l("17 min · 5 km", 700),
        )
        val cleaned = ScreenFilter.removeOwnPanel(screen)
        assertNotNull(cleaned)
        assertEquals("Cabify", cleaned.first().text)
        val o = OfferParser.parseRequest(cleaned.map { it.text })
        assertNotNull(o)
        assertEquals(3855.0, o.price)
    }

    @Test
    fun verticalSidePanelOnlyRemovesWhatIsInsideIt() {
        // Pantalla de 1080 px: tarjeta de Uber a la izquierda, panel vertical a la derecha (x 720-1060)
        // a la misma altura.
        fun r(text: String, top: Int, left: Int, right: Int) = ScreenLine(text, top, top + 30, left, right)
        val screen = listOf(
            r("✅ RENTABLE", 600, 760, 1040), r("$801/km", 640, 760, 1040), r("$3.605", 700, 760, 1040),
            r("PAGAN", 730, 760, 1040), r("4,5 km", 760, 760, 1040), r("14 min", 800, 760, 1040),
            r("$11.592", 840, 760, 1040), r("POR HORA", 870, 760, 1040),
            r("Uber Priority", 560, 40, 400), r("CLP3,605", 620, 40, 400), r("4 min • 1.8 km", 720, 40, 500),
            r("14 min • 2.7 km", 860, 40, 500), r("Aceptar", 1600, 40, 1040),
        )
        val cleaned = ScreenFilter.removeOwnPanel(screen)
        assertNotNull(cleaned)
        val texts = cleaned.map { it.text }
        assertTrue("CLP3,605" in texts && "14 min • 2.7 km" in texts, texts.toString())
        assertTrue(texts.none { it.contains("RENTABLE") || it == "$801/km" })
        val o = OfferParser.parseRequest(texts)
        assertNotNull(o)
        assertEquals(3605.0, o.price)
    }

    @Test
    fun acceptButtonIsRequired() {
        assertTrue(ScreenFilter.hasAcceptButton(listOf("$1.847", "Toca para aceptar la solicitud.")))
        assertTrue(ScreenFilter.hasAcceptButton(listOf("Aceptar")))
        assertFalse(ScreenFilter.hasAcceptButton(listOf("CLP45,300", "12 min · 5.3 km", "Navegar")))
    }
}
