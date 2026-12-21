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
        background = Color.parseColor("#F6F3EA"),
        keyboardBackground = Color.parseColor("#ECE7DA"),
        key = Color.parseColor("#FFFFFF"),
        keyPressed = Color.parseColor("#D7E8DB"),
        functionKey = Color.parseColor("#D9D2C2"),
        functionKeyPressed = Color.parseColor("#C2D6C8"),
        keyText = Color.parseColor("#1D2421"),
        accent = Color.parseColor("#0B6B3A"),
        candidateBackground = Color.parseColor("#FFFFFF"),
        candidateText = Color.parseColor("#123B26"),
        hint = Color.parseColor("#6B746F"),
        divider = Color.parseColor("#D5CFC0"),
        panelBackground = Color.parseColor("#F6F3EA"),
        panelCard = Color.parseColor("#FFFFFF"),
    )

    private val darkPalette = KeyboardPalette(
        background = Color.parseColor("#111512"),
        keyboardBackground = Color.parseColor("#1B211C"),
        key = Color.parseColor("#2A322B"),
        keyPressed = Color.parseColor("#3B5A45"),
        functionKey = Color.parseColor("#222A23"),
        functionKeyPressed = Color.parseColor("#334C3B"),
        keyText = Color.parseColor("#F1EEE4"),
        accent = Color.parseColor("#67C48A"),
        candidateBackground = Color.parseColor("#242C25"),
        candidateText = Color.parseColor("#E7F3EA"),
        hint = Color.parseColor("#98A39A"),
        divider = Color.parseColor("#313A32"),
        panelBackground = Color.parseColor("#111512"),
        panelCard = Color.parseColor("#242C25"),
    )

    fun palette(dark: Boolean): KeyboardPalette = if (dark) darkPalette else lightPalette
}
