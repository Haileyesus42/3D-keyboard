package et.fidel.keyboard

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import et.fidel.engine.Clip

/**
 * What was copied, in place of the keys. Tapping a row types it. Pinned rows
 * come first. The header selects, copies and cuts text in the app, so text can
 * be moved without the small selection handles.
 */
class ClipboardPanel(
    private val context: Context,
    private val palette: KeyboardPalette,
    private val history: ClipboardHistory,
    amharic: Boolean,
    /** As tall as the keys and the bar it replaces, so nothing jumps. */
    heightPx: Int,
    private val onPaste: (String) -> Unit,
    /** Runs one of android.R.id.selectAll, copy or cut in the app. */
    private val onEdit: (Int) -> Unit,
    private val onTurnOn: () -> Unit,
    private val onClose: () -> Unit,
) : KeyboardPanel {
    private class Words(
        val title: String, val selectAll: String, val copy: String, val cut: String, val back: String,
        val paste: String, val hidden: String, val pin: String, val unpin: String, val delete: String,
        val offer: String, val turnOn: String, val empty: String, val kept: String, val clear: String,
    )

    private val words = if (amharic) {
        Words(
            title = "ቅንጥብ ሰሌዳ", selectAll = "ሁሉንም ምረጥ", copy = "ቅዳ", cut = "ቁረጥ", back = "ወደ ቁልፎች ተመለስ",
            paste = "ለጥፍ", hidden = "የተደበቀ ጽሑፍ", pin = "ሰካ", unpin = "ንቀል", delete = "ሰርዝ",
            offer = "የቀዱት ጽሑፍ ለ1 ሰዓት እዚህ ይቆያል። ተመስጥሮ በዚህ ስልክ ላይ ብቻ ይቀመጣል።", turnOn = "አብራ",
            empty = "እስካሁን ምንም የለም። የቀዱት ጽሑፍ እዚህ ይታያል።",
            kept = "ለ1 ሰዓት ይቆያል። ለረጅም ጊዜ ለማቆየት ይሰኩት።", clear = "ያልተሰኩትን አጽዳ",
        )
    } else {
        Words(
            title = "Clipboard", selectAll = "Select all", copy = "Copy", cut = "Cut", back = "Back to keys",
            paste = "Paste", hidden = "hidden text", pin = "Pin", unpin = "Unpin", delete = "Delete",
            offer = "Keep what you copy here for 1 hour. It stays on this phone, encrypted.", turnOn = "Turn on",
            empty = "Nothing here yet. Text you copy shows up here.",
            kept = "Kept for 1 hour. Pin an item to keep it longer.", clear = "Clear unpinned",
        )
    }

    override val view: View
    private val rows: LinearLayout

    init {
        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), 0, dp(4), 0)
        }
        header.addView(TextView(context).apply {
            text = words.title
            textSize = 16f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(palette.keyText)
            gravity = Gravity.CENTER_VERTICAL
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setPadding(dp(12), 0, dp(8), 0)
        }, LinearLayout.LayoutParams(0, dp(TOUCH), 1f))
        header.addView(icon(R.drawable.ic_key_select_all, words.selectAll) { onEdit(android.R.id.selectAll) }, square())
        header.addView(icon(R.drawable.ic_key_copy, words.copy) { onEdit(android.R.id.copy) }, square())
        header.addView(icon(R.drawable.ic_key_cut, words.cut) { onEdit(android.R.id.cut) }, square())
        header.addView(icon(R.drawable.ic_key_keyboard, words.back) { onClose() }, square())

        rows = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        view = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(palette.panelBackground)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, heightPx)
            addView(header)
            addView(rule())
            addView(ScrollView(context).apply { addView(rows) }, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f,
            ))
        }
        refresh()
    }

    /** Shows the list again after something was copied, pinned or removed. */
    fun refresh() {
        rows.removeAllViews()
        if (!history.isOn) {
            // What is on the phone's clipboard can be pasted without keeping anything.
            history.current()?.let {
                rows.addView(row(it.text, it.sensitive, clip = null))
                rows.addView(rule(dp(16)))
            }
            rows.addView(note(words.offer))
            rows.addView(turnOnButton())
            return
        }
        val items = history.items()
        if (items.isEmpty()) {
            rows.addView(note(words.empty))
            return
        }
        for (clip in items) {
            rows.addView(row(clip.text, hidden = false, clip = clip))
            rows.addView(rule(dp(16)))
        }
        rows.addView(note(words.kept))
        if (items.any { !it.pinned }) rows.addView(clearButton())
    }

    private fun row(text: String, hidden: Boolean, clip: Clip?): View = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        // One line of a long text says enough to recognise it; two fit a short address.
        val preview = if (hidden) MASK else text.take(200).trim().replace(SPACES, " ")
        addView(TextView(context).apply {
            this.text = preview
            textSize = 16f
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
            minHeight = dp(52)
            gravity = Gravity.CENTER_VERTICAL
            setTextColor(palette.keyText)
            setPadding(dp(16), dp(6), dp(8), dp(6))
            background = pressable()
            contentDescription = "${words.paste}: ${if (hidden) words.hidden else preview}"
            setOnClickListener { onPaste(text) }
        }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        if (clip != null) {
            addView(
                icon(
                    if (clip.pinned) R.drawable.ic_key_pin else R.drawable.ic_key_pin_outline,
                    if (clip.pinned) words.unpin else words.pin,
                    if (clip.pinned) palette.accent else palette.hint,
                ) {
                    history.setPinned(clip, !clip.pinned)
                    refresh()
                },
                square(),
            )
            addView(icon(R.drawable.ic_key_delete, words.delete, palette.hint) {
                history.remove(clip)
                refresh()
            }, square())
        }
    }

    private fun note(text: String): TextView = TextView(context).apply {
        this.text = text
        textSize = 14f
        setTextColor(palette.hint)
        setPadding(dp(16), dp(12), dp(16), dp(8))
    }

    private fun turnOnButton(): View = button(
        words.turnOn,
        fill = palette.accent,
        ink = if (ColorUtils.calculateLuminance(palette.accent) > 0.3) Color.parseColor("#0D0F0E") else Color.WHITE,
        stroke = 0,
    ) {
        onTurnOn()
        refresh()
    }

    private fun clearButton(): View =
        button(words.clear, fill = palette.panelCard, ink = palette.keyText, stroke = palette.divider) {
            history.clearUnpinned()
            refresh()
        }

    private fun button(label: String, fill: Int, ink: Int, stroke: Int, onClick: () -> Unit): TextView =
        TextView(context).apply {
            text = label
            textSize = 15f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(ink)
            gravity = Gravity.CENTER
            setPadding(dp(24), 0, dp(24), 0)
            background = StateListDrawable().apply {
                addState(intArrayOf(android.R.attr.state_pressed), shape(ColorUtils.blendARGB(fill, palette.keyText, 0.12f), stroke))
                addState(intArrayOf(), shape(fill, stroke))
            }
            setOnClickListener { onClick() }
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(TOUCH)).apply {
                setMargins(dp(16), dp(4), dp(16), dp(16))
            }
        }

    private fun icon(drawable: Int, description: String, tint: Int = palette.keyText, onClick: () -> Unit): TextView =
        TextView(context).apply {
            contentDescription = description
            foreground = ContextCompat.getDrawable(context, drawable)?.mutate()?.apply { setTintList(ColorStateList.valueOf(tint)) }
            foregroundGravity = Gravity.CENTER
            background = pressable()
            setOnClickListener { onClick() }
        }

    private fun square() = LinearLayout.LayoutParams(dp(TOUCH), dp(TOUCH))

    private fun rule(inset: Int = 0): View = View(context).apply {
        setBackgroundColor(palette.divider)
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1)).apply {
            marginStart = inset
        }
    }

    private fun pressable() = StateListDrawable().apply {
        addState(intArrayOf(android.R.attr.state_pressed), shape(palette.keyPressed, 0))
        addState(intArrayOf(), ColorDrawable(Color.TRANSPARENT))
    }

    private fun shape(fill: Int, stroke: Int) = GradientDrawable().apply {
        cornerRadius = dp(8).toFloat()
        setColor(fill)
        if (stroke != 0) setStroke(dp(1), stroke)
    }

    private fun dp(value: Int): Int = (value * context.resources.displayMetrics.density + 0.5f).toInt()

    companion object {
        private const val TOUCH = 48
        private val SPACES = Regex("\\s+")

        /** Stands in for text an app marked as sensitive. */
        const val MASK = "••••••••"
    }
}
