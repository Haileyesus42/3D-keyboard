package et.fidel.keyboard

import android.content.Context
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import et.fidel.engine.FidelAlphabet

/**
 * The top row of the Fidel keys. Between words it has the digits. As soon as
 * a letter is typed it has that letter's forms instead (ሰ ሱ ሲ ሳ ሴ ስ ሶ ሷ),
 * always in the same places, with the one on the screen marked.
 *
 * Both rows are built once and lie on top of each other, so a tap changes
 * eight labels and nothing has to be laid out again.
 */
class FormsRow(
    context: Context,
    private val digits: LinearLayout,
    private val forms: LinearLayout,
) : FrameLayout(context) {
    private val keys = List(forms.childCount) { forms.getChildAt(it) as TextView }
    private var base = 0

    init {
        for (row in listOf(digits, forms)) addView(row, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        forms.visibility = View.INVISIBLE
    }

    /**
     * Shows the forms of the letter key [tapped], [written] being the one now in
     * the text, or the digits when there is none. True when the two rows changed
     * places, so touches have to look for the keys again.
     */
    fun show(tapped: Char?, written: Char?): Boolean {
        if (tapped != null && written != null) label(FidelAlphabet.baseOf(tapped), written)
        val showForms = tapped != null
        if (showForms == (forms.visibility == View.VISIBLE)) return false
        forms.visibility = if (showForms) View.VISIBLE else View.INVISIBLE
        digits.visibility = if (showForms) View.INVISIBLE else View.VISIBLE
        return true
    }

    private fun label(row: Int, written: Char) {
        keys.forEachIndexed { order, key ->
            val form = FidelAlphabet.syllable(row, order)
            if (row != base) {
                key.text = form
                // ወ, የ, ዐ and ፀ have no eighth form; the others keep their places.
                key.visibility = if (order == FidelAlphabet.ORDER_WA && !FidelAlphabet.hasWa(row)) View.INVISIBLE else View.VISIBLE
            }
            val current = form[0] == written
            key.isActivated = current
            val latin = FidelAlphabet.spelling(row, order)
            key.contentDescription = if (current) "$form, $latin, typed" else "Change to $form, $latin"
        }
        base = row
    }
}
