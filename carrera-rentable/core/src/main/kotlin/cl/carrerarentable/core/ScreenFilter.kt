package cl.carrerarentable.core

/** Una línea reconocida en la captura de pantalla, con su posición (px). */
data class ScreenLine(
    val text: String,
    val top: Int,
    val bottom: Int,
    val left: Int = 0,
    val right: Int = Int.MAX_VALUE,
)

/** Limpieza del texto reconocido por imagen antes de buscar una solicitud. */
object ScreenFilter {

    private val PANEL_TOP = Regex("""\bRENTABLE\b""", RegexOption.IGNORE_CASE)
    /** Lo más bajo del panel: la etiqueta "POR HORA" (fila de etiquetas arriba, última línea en el panel vertical). */
    private val PANEL_BOTTOM = Regex("""POR HORA|(?i:toca para cerrar|arrastra para mover)""")
    /**
     * Textos que solo existen en nuestro panel (en MAYÚSCULAS, como se dibujan). Si quedan después
     * de filtrar, la captura no sirve. Se distingue mayúscula/minúscula para no confundirlos con
     * textos de otras pantallas ("Mínimo por hora" en los ajustes, "$X por hora" en Cabify...).
     */
    private val PANEL_ANY = Regex("""\bRENTABLE\b|KM A MANEJAR|POR HORA|toca para cerrar|arrastra para mover""")

    /** Botón o aviso para aceptar: solo hay una solicitud real si aparece en pantalla. */
    private val ACCEPT = Regex("""\bacept(ar|a)\b|toca para aceptar|desliza para aceptar|\baccept\b""", RegexOption.IGNORE_CASE)

    /**
     * Quita nuestro propio panel de la captura (si quedó en la imagen) para no leer sus números.
     * Devuelve null si se ve parte del panel pero no se puede delimitar: esa captura se descarta.
     */
    fun removeOwnPanel(lines: List<ScreenLine>): List<ScreenLine>? {
        val top = lines.firstOrNull { PANEL_TOP.containsMatchIn(it.text) }
        val bottom = lines.lastOrNull { PANEL_BOTTOM.containsMatchIn(it.text) }
        val cleaned = if (top != null && bottom != null && bottom.bottom >= top.top) {
            // Solo lo que queda DENTRO del panel: con el panel vertical al costado, la tarjeta de la
            // app de conducción está a la misma altura pero a la izquierda y no se debe borrar.
            val pad = 12
            val xL = minOf(top.left, bottom.left).let { if (it == 0) 0 else it - pad * 4 }
            val xR = maxOf(top.right, bottom.right).let { if (it == Int.MAX_VALUE) it else it + pad * 4 }
            lines.filter { l ->
                val insideY = l.bottom >= top.top - 4 && l.top <= bottom.bottom + 4
                val insideX = l.right >= xL && l.left <= xR
                !(insideY && insideX)
            }
        } else lines
        return if (cleaned.any { PANEL_ANY.containsMatchIn(it.text) }) null else cleaned
    }

    fun hasAcceptButton(lines: List<String>): Boolean = lines.any { ACCEPT.containsMatchIn(it) }
}
