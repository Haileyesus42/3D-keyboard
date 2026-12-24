package et.fidel.keyboard

import android.content.Context
import android.text.Editable
import android.text.Selection
import android.text.SpannableStringBuilder
import android.text.TextUtils
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.BaseInputConnection
import android.view.inputmethod.InputConnection
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

/**
 * Looks up emoji and stickers while the keys stay in place. The keyboard types
 * into [connection] instead of the app, so the search box takes Amharic,
 * Tigrinya, Oromo and English exactly like any other text field.
 */
class EmojiSearch(
    private val context: Context,
    private val palette: KeyboardPalette,
    private val recent: RecentItems,
    private val amharic: Boolean,
    private val stickersFirst: Boolean,
    private val actions: Actions,
) {
    interface Actions {
        fun feedback()
        fun typeEmoji(emoji: String)
        fun sendSticker(sticker: StickerItem)
        fun closeSearch()
    }

    private val look = EmojiLook(context, palette)
    private val typed = SpannableStringBuilder().also { Selection.setSelection(it, 0) }
    private val field = TextView(context)
    private val caret = View(context)
    private val hint = TextView(context)
    private val clear: ImageView
    private val results = LinearLayout(context)
    private val scroll = HorizontalScrollView(context)
    private var shown = 0
    private var firstEmoji: String? = null
    val view: View

    /** Where the keys type. */
    val connection: InputConnection

    init {
        for (text in listOf(field, hint)) text.apply {
            textSize = 17f
            maxLines = 1
            includeFontPadding = false
            gravity = Gravity.CENTER_VERTICAL
        }
        field.setTextColor(palette.keyText)
        // The end of a long search is what is being typed.
        field.ellipsize = TextUtils.TruncateAt.START
        field.maxWidth = context.resources.displayMetrics.widthPixels - look.dp(48 * 2 + 16)
        // Fills the box behind the caret, so the ✕ stays at the end.
        hint.setTextColor(palette.hint)
        hint.ellipsize = TextUtils.TruncateAt.END
        caret.setBackgroundColor(palette.accent)
        clear = look.icon(R.drawable.ic_key_close, if (amharic) "አጽዳ" else "Clear", palette.hint) {
            actions.feedback()
            typed.clear()
            BaseInputConnection.removeComposingSpans(typed)
            Selection.setSelection(typed, 0)
            onCleared()
        }
        val box = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(look.dp(4), 0, look.dp(4), 0)
            addView(look.icon(R.drawable.ic_key_back, if (amharic) "ተመለስ" else "Back") {
                actions.feedback()
                actions.closeSearch()
            }, LinearLayout.LayoutParams(look.dp(48), look.dp(44)))
            addView(field, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, look.dp(44)))
            addView(caret, LinearLayout.LayoutParams(look.dp(2), look.dp(20)))
            addView(hint, LinearLayout.LayoutParams(0, look.dp(44), 1f))
            addView(clear, LinearLayout.LayoutParams(look.dp(48), look.dp(44)))
        }
        results.apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(look.dp(4), 0, look.dp(4), 0)
        }
        scroll.apply {
            isHorizontalScrollBarEnabled = false
            isFillViewport = true
            addView(results)
        }
        view = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            addView(box)
            addView(scroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, look.dp(56)))
        }
        connection = object : BaseInputConnection(view, true) {
            override fun getEditable(): Editable = typed

            // Keys that are not text have nothing to do here.
            override fun sendKeyEvent(event: KeyEvent?): Boolean = true
            override fun performContextMenuAction(id: Int): Boolean = true
            override fun performEditorAction(actionCode: Int): Boolean = true
        }
        update(emptyList())
    }

    /** Set by the keyboard, to forget a half-typed word when the box is emptied. */
    var onCleared: () -> Unit = {}

    /** Shows what fits the text typed. [readings] are the ways the last word may be read. */
    fun update(readings: List<String>) {
        val text = typed.toString()
        val empty = text.isBlank()
        field.text = text
        hint.text = if (text.isNotEmpty()) "" else if (amharic) "ኢሞጂ ወይም ስቲከር ይፈልጉ" else "Search emoji and stickers"
        clear.visibility = if (text.isEmpty()) View.INVISIBLE else View.VISIBLE

        val request = ++shown
        if (empty) {
            val own = recent.emoji()
            val popular = EmojiData.catalog?.popular.orEmpty().map { it.withTone(recent.tone) }.filter { it !in own }
            show((own + popular).take(40), emptyList())
            return
        }
        val start = BaseInputConnection.getComposingSpanStart(typed)
        val before = if (start >= 0) text.substring(0, start) else ""
        val queries = (listOf(text) + if (start >= 0) readings.map { before + it } else emptyList()).distinct()
        EmojiData.search(context, queries) { found ->
            // A newer search is on its way.
            if (request == shown) show(found.emoji.map { it.withTone(recent.tone) }, found.stickers)
        }
    }

    /** What the enter key does: type the first emoji found. */
    fun pickFirst() {
        firstEmoji?.let(actions::typeEmoji)
    }

    private fun show(emoji: List<String>, stickers: List<StickerItem>) {
        results.removeAllViews()
        firstEmoji = emoji.firstOrNull()
        if (emoji.isEmpty() && stickers.isEmpty()) {
            results.addView(TextView(context).apply {
                text = if (amharic) "ምንም አልተገኘም" else "Nothing found"
                textSize = 15f
                setTextColor(palette.hint)
                setPadding(look.dp(12), 0, look.dp(12), 0)
            })
            return
        }
        val addEmoji = {
            for (item in emoji) {
                results.addView(EmojiCell(look).apply {
                    this.emoji = item
                    setOnClickListener {
                        actions.feedback()
                        actions.typeEmoji(item)
                    }
                }, LinearLayout.LayoutParams(look.dp(48), look.dp(48)))
            }
        }
        val addStickers = {
            for (item in stickers) {
                results.addView(ImageView(context).apply {
                    val inset = look.dp(3)
                    setPadding(inset, inset, inset, inset)
                    background = look.pressable()
                    contentDescription = if (amharic) item.nameAm else item.nameEn
                    StickerImages.show(this, item, look.dp(50))
                    setOnClickListener {
                        actions.feedback()
                        actions.sendSticker(item)
                    }
                }, LinearLayout.LayoutParams(look.dp(56), look.dp(56)))
            }
        }
        if (stickersFirst) { addStickers(); addEmoji() } else { addEmoji(); addStickers() }
        scroll.scrollTo(0, 0)
    }
}
