package et.fidel.keyboard

import android.graphics.Color

data class KeyboardPalette(
    val background: Int,
    val keyboardBackground: Int,
    val key: Int,
    val keyPressed: Int,
    val functionKey: Int,
    val functionKeyPressed: Int,
    val keyText: Int,
    val accent: Int,
    val candidateBackground: Int,
    val candidateText: Int,
    val hint: Int,
    val divider: Int,
    val panelBackground: Int,
    val panelCard: Int,
)

object KeyboardTheme {
    private val lightPalette = KeyboardPalette(
        background = Color.parseColor("#F5F1E7"),
        keyboardBackground = Color.parseColor("#ECE6D8"),
        key = Color.parseColor("#FCFAF5"),
        keyPressed = Color.parseColor("#DDEBE2"),
        functionKey = Color.parseColor("#E3DCCD"),
        functionKeyPressed = Color.parseColor("#CFE0D3"),
        keyText = Color.parseColor("#17221C"),
        accent = Color.parseColor("#155B3D"),
        candidateBackground = Color.parseColor("#FCFAF5"),
        candidateText = Color.parseColor("#155B3D"),
        hint = Color.parseColor("#5F6C63"),
        divider = Color.parseColor("#D7CEBC"),
        panelBackground = Color.parseColor("#F5F1E7"),
        panelCard = Color.parseColor("#FCFAF5"),
    )

    private val darkPalette = KeyboardPalette(
        background = Color.parseColor("#0D1410"),
        keyboardBackground = Color.parseColor("#151E18"),
        key = Color.parseColor("#1E2A22"),
        keyPressed = Color.parseColor("#2E4A39"),
        functionKey = Color.parseColor("#1A261F"),
        functionKeyPressed = Color.parseColor("#2A4433"),
        keyText = Color.parseColor("#F1EEE4"),
        accent = Color.parseColor("#7BCBA0"),
        candidateBackground = Color.parseColor("#1E2A22"),
        candidateText = Color.parseColor("#E7F2EA"),
        hint = Color.parseColor("#A0ACA3"),
        divider = Color.parseColor("#304035"),
        panelBackground = Color.parseColor("#0D1410"),
        panelCard = Color.parseColor("#1E2A22"),
    )

    fun palette(dark: Boolean): KeyboardPalette = if (dark) darkPalette else lightPalette
}
