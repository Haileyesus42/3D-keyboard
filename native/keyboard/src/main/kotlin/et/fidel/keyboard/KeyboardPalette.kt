package et.fidel.keyboard

import android.graphics.Color

/**
 * Keyboard colours, matching the app's "Manuscript ink" tokens in
 * src/lib/theme.ts: neutral keys, black ink, Fidel green for actions and one
 * rubric red that marks the active typing mode on the space bar.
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

    fun palette(dark: Boolean): KeyboardPalette = if (dark) darkPalette else lightPalette
}
