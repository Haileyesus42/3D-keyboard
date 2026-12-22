package et.fidel.keyboard

import android.graphics.Color

/** How keys are drawn: flat tiles, or raised keys with a side that press down. */
enum class KeyStyle { FLAT, RAISED }

/**
 * Keyboard colours. The default look matches the app's "Manuscript ink"
 * tokens in src/lib/theme.ts. "Raised" keeps those colours on 3D keys, and
 * "Genna" is the seasonal theme: cream keys, red function keys, a woven
 * tibeb band and a gold star.
 */
data class KeyboardPalette(
    val dark: Boolean,
    val background: Int,
    val keyboardBackground: Int,
    val key: Int,
    val keyPressed: Int,
    val functionKey: Int,
    val functionKeyPressed: Int,
    val keyText: Int,
    val accent: Int,
    val rubric: Int,
    val candidateBackground: Int,
    val candidateText: Int,
    val hint: Int,
    val divider: Int,
    val panelBackground: Int,
    val panelCard: Int,
    val style: KeyStyle = KeyStyle.FLAT,
    /** The visible side of a raised key, below its face. */
    val keyEdge: Int = key,
    val functionKeyEdge: Int = functionKey,
    /** Top of the face gradient on raised keys. */
    val keyHighlight: Int = key,
    val functionKeyHighlight: Int = functionKey,
    /** Label and icon colour on function keys. */
    val functionKeyText: Int = keyText,
    /** Genna only: woven band and gold star. */
    val festive: Boolean = false,
)

object KeyboardTheme {
    private val lightPalette = KeyboardPalette(
        dark = false,
        background = Color.parseColor("#E9EBE8"),
        keyboardBackground = Color.parseColor("#E9EBE8"),
        key = Color.parseColor("#FFFFFF"),
        keyPressed = Color.parseColor("#D5D9D6"),
        functionKey = Color.parseColor("#D3D7D4"),
        functionKeyPressed = Color.parseColor("#BFC4C0"),
        keyText = Color.parseColor("#121513"),
        accent = Color.parseColor("#0B6B3A"),
        rubric = Color.parseColor("#BE3226"),
        candidateBackground = Color.parseColor("#E9EBE8"),
        candidateText = Color.parseColor("#121513"),
        hint = Color.parseColor("#5A605C"),
        divider = Color.parseColor("#C6CBC7"),
        panelBackground = Color.parseColor("#E9EBE8"),
        panelCard = Color.parseColor("#FFFFFF"),
    )

    private val darkPalette = KeyboardPalette(
        dark = true,
        background = Color.parseColor("#1A1D1B"),
        keyboardBackground = Color.parseColor("#1A1D1B"),
        key = Color.parseColor("#2E322F"),
        keyPressed = Color.parseColor("#444A46"),
        functionKey = Color.parseColor("#242725"),
        functionKeyPressed = Color.parseColor("#3B403D"),
        keyText = Color.parseColor("#F1F2EF"),
        accent = Color.parseColor("#5EC18C"),
        rubric = Color.parseColor("#F2735F"),
        candidateBackground = Color.parseColor("#1A1D1B"),
        candidateText = Color.parseColor("#F1F2EF"),
        hint = Color.parseColor("#A3A9A5"),
        divider = Color.parseColor("#3B403D"),
        panelBackground = Color.parseColor("#1A1D1B"),
        panelCard = Color.parseColor("#2E322F"),
    )

    /**
     * The default look: stone-grey 3D keys, dimmer than the flat white keys
     * so a long typing session is easier on the eyes. Ink and rubric keep
     * AA contrast on these faces.
     */
    private val raisedLight = lightPalette.copy(
        style = KeyStyle.RAISED,
        background = Color.parseColor("#C7CCC7"),
        keyboardBackground = Color.parseColor("#C7CCC7"),
        candidateBackground = Color.parseColor("#C7CCC7"),
        panelBackground = Color.parseColor("#C7CCC7"),
        panelCard = Color.parseColor("#DCDFDB"),
        key = Color.parseColor("#DCDFDB"),
        keyHighlight = Color.parseColor("#E5E8E4"),
        keyPressed = Color.parseColor("#CDD1CC"),
        keyEdge = Color.parseColor("#9AA29C"),
        functionKey = Color.parseColor("#B3BAB4"),
        functionKeyHighlight = Color.parseColor("#BEC4BF"),
        functionKeyPressed = Color.parseColor("#A6ADA7"),
        functionKeyEdge = Color.parseColor("#7F8781"),
        hint = Color.parseColor("#474E49"),
        divider = Color.parseColor("#A3AAA4"),
        rubric = Color.parseColor("#A82A1F"),
    )

    private val raisedDark = darkPalette.copy(
        style = KeyStyle.RAISED,
        keyboardBackground = Color.parseColor("#151816"),
        background = Color.parseColor("#151816"),
        candidateBackground = Color.parseColor("#151816"),
        panelBackground = Color.parseColor("#151816"),
        key = Color.parseColor("#353A36"),
        keyPressed = Color.parseColor("#3F4540"),
        keyEdge = Color.parseColor("#0B0D0C"),
        keyHighlight = Color.parseColor("#444A45"),
        functionKey = Color.parseColor("#272B28"),
        functionKeyPressed = Color.parseColor("#2F3430"),
        functionKeyEdge = Color.parseColor("#070808"),
        functionKeyHighlight = Color.parseColor("#323733"),
    )

    /** One look for day and night, like a holiday dress. */
    private val genna = KeyboardPalette(
        dark = false,
        background = Color.parseColor("#F3E6D3"),
        keyboardBackground = Color.parseColor("#F3E6D3"),
        key = Color.parseColor("#FBF1E2"),
        keyPressed = Color.parseColor("#F1E2CB"),
        functionKey = Color.parseColor("#B4231C"),
        functionKeyPressed = Color.parseColor("#9C1C16"),
        keyText = Color.parseColor("#3B1D12"),
        accent = Color.parseColor("#0B6B3A"),
        rubric = Color.parseColor("#B4231C"),
        candidateBackground = Color.parseColor("#F3E6D3"),
        candidateText = Color.parseColor("#3B1D12"),
        hint = Color.parseColor("#7A5B48"),
        divider = Color.parseColor("#D9C2A3"),
        panelBackground = Color.parseColor("#F3E6D3"),
        panelCard = Color.parseColor("#FBF1E2"),
        style = KeyStyle.RAISED,
        keyEdge = Color.parseColor("#D4B48C"),
        keyHighlight = Color.parseColor("#FFFBF4"),
        functionKeyEdge = Color.parseColor("#6E0F0B"),
        functionKeyHighlight = Color.parseColor("#D6463A"),
        functionKeyText = Color.parseColor("#FFF6E8"),
        festive = true,
    )

    fun palette(dark: Boolean, style: String = "raised"): KeyboardPalette = when (style) {
        "genna" -> genna
        "default" -> if (dark) darkPalette else lightPalette
        else -> if (dark) raisedDark else raisedLight
    }
}
