package et.fidel.keyboard

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.AbsListView
import android.widget.BaseAdapter
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import et.fidel.engine.Emoji

/**
 * Every emoji and sticker, in place of the keys and as tall as them. Groups
 * run on one after another; the strip on top shows where you are and jumps.
 * The bar below goes back to the keys, searches, switches between emoji and
 * stickers, and deletes.
 *
 * Holding a hand or a person lays its skin tones across the strip, the way the
 * Fidel keys lay out the orders of a letter. The tone picked stays for all.
 */
class EmojiStickerPanel(
    private val context: Context,
    private val palette: KeyboardPalette,
    private val recent: RecentItems,
    private val amharic: Boolean,
    heightPx: Int,
    private val actions: Actions,
) : KeyboardPanel {
    interface Actions {
        fun feedback()
        fun typeEmoji(emoji: String)
        fun sendSticker(sticker: StickerItem)
        fun search(stickersFirst: Boolean)
        fun backspace(pressed: Boolean)
        fun closePanel()
    }

    private sealed class Row {
        class Title(val text: String) : Row()
        class Note(val text: String) : Row()

        /** Either emoji as typed (recent ones) or [Emoji] that take the chosen skin tone. */
        class Emojis(val items: List<Any>) : Row()
        class Stickers(val items: List<StickerItem>) : Row()
    }

    private class Tab(val view: View, val icon: Int?, val firstRow: Int)

    private val look = EmojiLook(context, palette)
    private val columns = (context.resources.displayMetrics.widthPixels / look.dp(48)).coerceAtLeast(6)
    private val stickerColumns = (context.resources.displayMetrics.widthPixels / look.dp(96)).coerceAtLeast(3)
    private val stickerSize = context.resources.displayMetrics.widthPixels / stickerColumns

    private var stickersOpen = recent.stickersOpen
    private var rows: List<Row> = emptyList()
    private var tabs: List<Tab> = emptyList()
    private var activeTab = -1

    /** A tab tapped near the end of the list stays marked even if the list cannot scroll that far. */
    private var tappedTab = -1

    private val strip = FrameLayout(context)
    private val list = ListView(context)
    private val emojiSwitch: ImageView
    private val stickerSwitch: ImageView
    override val view: View

    private val adapter = object : BaseAdapter() {
        override fun getCount() = rows.size
        override fun getItem(position: Int): Any = rows[position]
        override fun getItemId(position: Int) = position.toLong()
        override fun getViewTypeCount() = 4
        override fun isEnabled(position: Int) = false
        override fun areAllItemsEnabled() = false
        override fun getItemViewType(position: Int) = when (rows[position]) {
            is Row.Title -> 0
            is Row.Note -> 1
            is Row.Emojis -> 2
            is Row.Stickers -> 3
        }

        override fun getView(position: Int, old: View?, parent: ViewGroup): View = when (val row = rows[position]) {
            is Row.Title -> (old as? TextView ?: titleView()).apply { text = row.text }
            is Row.Note -> (old as? TextView ?: noteView()).apply { text = row.text }
            is Row.Emojis -> (old as? LinearLayout ?: emojiRow()).also { fill(it, row.items) }
            is Row.Stickers -> (old as? LinearLayout ?: stickerRow()).also { fillStickers(it, row.items) }
        }
    }

    init {
        list.apply {
            divider = null
            selector = android.graphics.drawable.ColorDrawable(Color.TRANSPARENT)
            isFocusable = false
            isVerticalScrollBarEnabled = false
            cacheColorHint = Color.TRANSPARENT
            clipToPadding = false
            setPadding(0, 0, 0, look.dp(8))
            adapter = this@EmojiStickerPanel.adapter
            setOnScrollListener(object : AbsListView.OnScrollListener {
                override fun onScrollStateChanged(view: AbsListView, state: Int) {
                    if (state == AbsListView.OnScrollListener.SCROLL_STATE_TOUCH_SCROLL) {
                        tappedTab = -1
                        showTabs()
                    }
                }

                override fun onScroll(view: AbsListView, first: Int, visible: Int, total: Int) {
                    if (total > 0) mark(if (tappedTab >= 0) tappedTab else tabs.indexOfLast { it.firstRow <= first })
                }
            })
        }

        emojiSwitch = look.icon(R.drawable.ic_key_emoji, if (amharic) "ኢሞጂ" else "Emoji") { switchTo(stickers = false) }
        stickerSwitch = look.icon(R.drawable.ic_key_sticker, if (amharic) "ስቲከሮች" else "Stickers") { switchTo(stickers = true) }
        val bar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(look.dp(4), 0, look.dp(4), 0)
            val square = { LinearLayout.LayoutParams(look.dp(TOUCH), look.dp(BAR)) }
            addView(look.icon(R.drawable.ic_key_keyboard, if (amharic) "ወደ ቁልፎች ተመለስ" else "Back to keys") {
                actions.feedback()
                actions.closePanel()
            }, square())
            addView(look.icon(R.drawable.ic_key_search, if (amharic) "ፈልግ" else "Search") {
                actions.feedback()
                actions.search(stickersOpen)
            }, square())
            addView(View(context), LinearLayout.LayoutParams(0, 1, 1f))
            addView(emojiSwitch, LinearLayout.LayoutParams(look.dp(64), look.dp(36)))
            addView(stickerSwitch, LinearLayout.LayoutParams(look.dp(64), look.dp(36)))
            addView(View(context), LinearLayout.LayoutParams(0, 1, 1f))
            // Keeps the switch in the middle, across from the search button.
            addView(View(context), LinearLayout.LayoutParams(look.dp(TOUCH), 1))
            addView(backspace(), square())
        }

        view = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(palette.panelBackground)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, heightPx)
            addView(strip, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, look.dp(STRIP)))
            addView(look.rule(), LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, look.dp(1)))
            addView(list, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
            addView(look.rule(), LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, look.dp(1)))
            addView(bar, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, look.dp(BAR)))
        }
        show()
    }

    private fun switchTo(stickers: Boolean) {
        actions.feedback()
        if (stickers == stickersOpen) {
            list.setSelection(0)
            return
        }
        stickersOpen = stickers
        recent.stickersOpen = stickers
        show()
    }

    private fun show() {
        for ((button, on, icon) in listOf(
            Triple(emojiSwitch, !stickersOpen, R.drawable.ic_key_emoji),
            Triple(stickerSwitch, stickersOpen, R.drawable.ic_key_sticker),
        )) {
            button.background = if (on) look.rounded(palette.panelCard) else look.pressable()
            button.setImageDrawable(look.drawable(icon, if (on) palette.accent else palette.hint))
            button.isSelected = on
        }
        tappedTab = -1
        activeTab = -1
        if (stickersOpen) showStickers() else showEmoji()
        adapter.notifyDataSetChanged()
        list.setSelection(0)
        showTabs()
        mark(0)
    }

    // ---- What is in the list ----------------------------------------------

    private fun showEmoji() {
        val catalog = EmojiData.catalog
        if (catalog == null) {
            // Only right after the very first start.
            rows = listOf(Row.Note("…"))
            tabs = emptyList()
            EmojiData.whenReady(context) { if (EmojiData.catalog != null && !stickersOpen) show() }
            return
        }
        val content = ArrayList<Row>()
        val starts = ArrayList<Tab>()
        fun group(icon: Int, title: String, items: List<Any>) {
            starts += Tab(tabIcon(icon, title, starts.size), icon, content.size)
            content += Row.Title(title)
            items.chunked(columns).forEach { content += Row.Emojis(it) }
        }
        // The user's own first; what everyone uses fills the rest of the rows.
        val own = recent.emoji()
        val others = catalog.popular.filter { emoji -> own.none { it == emoji.text || it == emoji.withTone(recent.tone) } }
        val wanted = maxOf(columns * 2, (own.size + columns - 1) / columns * columns)
        val title = when {
            own.isEmpty() -> if (amharic) "በብዛት የሚላኩ" else "Popular"
            else -> if (amharic) "በቅርቡ" else "Recent"
        }
        group(R.drawable.ic_key_recent, title, (own + others).take(wanted))
        for (group in catalog.groups) {
            val (icon, am, en) = EMOJI_GROUPS[group.id] ?: continue
            group(icon, if (amharic) am else en, group.emoji)
        }
        rows = content
        tabs = starts
    }

    private fun showStickers() {
        val all = EmojiData.stickers(context)
        val content = ArrayList<Row>()
        val starts = ArrayList<Tab>()
        fun add(title: String, items: List<StickerItem>, tab: View, icon: Int?) {
            starts += Tab(tab, icon, content.size)
            content += Row.Title(title)
            items.chunked(stickerColumns).forEach { content += Row.Stickers(it) }
        }
        val byFile = all.associateBy { it.file }
        val own = recent.stickers().mapNotNull { byFile[it] }
        if (own.isNotEmpty()) {
            val title = if (amharic) "በቅርቡ" else "Recent"
            add(title, own, tabIcon(R.drawable.ic_key_recent, title, 0), R.drawable.ic_key_recent)
        }
        for ((id, items) in all.groupBy { it.group }) {
            val title = STICKER_GROUPS[id]?.let { if (amharic) it.first else it.second } ?: id
            add(title, items, tabPicture(items.first(), title, starts.size), null)
        }
        if (content.isEmpty()) content += Row.Note(if (amharic) "ምንም ስቲከር የለም" else "No stickers")
        rows = content
        tabs = starts
    }

    // ---- The strip on top ---------------------------------------------------

    private fun tabIcon(icon: Int, title: String, index: Int): View = tab(title, index).apply {
        scaleType = ImageView.ScaleType.CENTER
        setImageDrawable(look.drawable(icon, palette.hint))
    }

    private fun tabPicture(sticker: StickerItem, title: String, index: Int): View = tab(title, index).apply {
        scaleType = ImageView.ScaleType.FIT_CENTER
        val inset = look.dp(7)
        setPadding(inset, inset, inset, inset)
        StickerImages.show(this, sticker, look.dp(STRIP) - 2 * inset)
    }

    private fun tab(title: String, index: Int) = ImageView(context).apply {
        contentDescription = title
        setOnClickListener {
            actions.feedback()
            tappedTab = index
            list.setSelectionFromTop(tabs[index].firstRow, 0)
            mark(index)
        }
    }

    private fun showTabs() {
        if (strip.tag === tabs && strip.childCount > 0) return
        strip.removeAllViews()
        strip.tag = tabs
        if (tabs.isEmpty()) return
        val line = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        for (tab in tabs) {
            (tab.view.parent as? ViewGroup)?.removeView(tab.view)
            // Emoji groups share the width; sticker groups are more, and scroll.
            val width = if (stickersOpen) LinearLayout.LayoutParams(look.dp(TOUCH), look.dp(STRIP))
            else LinearLayout.LayoutParams(0, look.dp(STRIP), 1f)
            line.addView(tab.view, width)
        }
        if (stickersOpen) {
            strip.addView(HorizontalScrollView(context).apply {
                isHorizontalScrollBarEnabled = false
                addView(line)
            })
        } else {
            strip.addView(line)
        }
    }

    private fun mark(index: Int) {
        if (index == activeTab || index !in tabs.indices) return
        activeTab = index
        tabs.forEachIndexed { at, tab ->
            val on = at == index
            tab.view.isSelected = on
            tab.view.background = if (on) Underline(palette.accent, look.dp(3), look.dp(8)) else null
            if (tab.icon != null) (tab.view as ImageView).setImageDrawable(look.drawable(tab.icon, if (on) palette.keyText else palette.hint))
            else tab.view.alpha = if (on) 1f else 0.6f
        }
        // Bring the tab into view, but only if it is not: a strip on the move takes a tap as a drag.
        val scroll = strip.getChildAt(0) as? HorizontalScrollView ?: return
        val tab = tabs[index].view
        scroll.post {
            if (tab.left < scroll.scrollX || tab.right > scroll.scrollX + scroll.width) {
                scroll.smoothScrollTo(tab.left - (scroll.width - tab.width) / 2, 0)
            }
        }
    }

    /** Lays the skin tones of [emoji] across the strip; the one in use has a ring. */
    private fun showTones(emoji: Emoji) {
        strip.removeAllViews()
        strip.tag = null
        val line = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        for (tone in 0..Emoji.TONES.size) {
            line.addView(EmojiCell(look).apply {
                this.emoji = emoji.withTone(tone)
                if (tone == recent.tone) background = look.rounded(Color.TRANSPARENT, palette.keyText)
                setOnClickListener {
                    actions.feedback()
                    recent.tone = tone
                    actions.typeEmoji(emoji.withTone(tone))
                    showTabs()
                    adapter.notifyDataSetChanged()
                }
            }, LinearLayout.LayoutParams(0, look.dp(STRIP), 1f))
        }
        strip.addView(line)
    }

    // ---- Rows ------------------------------------------------------------------

    private fun titleView() = TextView(context).apply {
        textSize = 14f
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        setTextColor(palette.hint)
        gravity = Gravity.BOTTOM
        setPadding(look.dp(12), look.dp(8), look.dp(12), look.dp(4))
    }

    private fun noteView() = TextView(context).apply {
        textSize = 16f
        setTextColor(palette.hint)
        gravity = Gravity.CENTER
        setPadding(look.dp(16), look.dp(32), look.dp(16), look.dp(32))
    }

    private fun emojiRow() = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        setPadding(look.dp(4), 0, look.dp(4), 0)
        repeat(columns) { addView(EmojiCell(look), LinearLayout.LayoutParams(0, look.dp(46), 1f)) }
    }

    private fun fill(row: LinearLayout, items: List<Any>) {
        for (index in 0 until row.childCount) {
            val cell = row.getChildAt(index) as EmojiCell
            val item = items.getOrNull(index)
            cell.visibility = if (item == null) View.INVISIBLE else View.VISIBLE
            val emoji = item as? Emoji
            val tones = emoji?.takesTone == true
            cell.hasMore = tones
            cell.emoji = emoji?.withTone(recent.tone) ?: item as? String ?: ""
            cell.setOnClickListener {
                actions.feedback()
                if (strip.tag !== tabs) showTabs()
                actions.typeEmoji(cell.emoji)
            }
            if (tones) {
                cell.setOnLongClickListener {
                    actions.feedback()
                    showTones(emoji!!)
                    true
                }
            } else {
                cell.setOnLongClickListener(null)
                cell.isLongClickable = false
            }
        }
    }

    private fun stickerRow() = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        repeat(stickerColumns) {
            addView(ImageView(context).apply {
                val inset = look.dp(6)
                setPadding(inset, inset, inset, inset)
                background = look.pressable()
            }, LinearLayout.LayoutParams(0, stickerSize, 1f))
        }
    }

    private fun fillStickers(row: LinearLayout, items: List<StickerItem>) {
        for (index in 0 until row.childCount) {
            val cell = row.getChildAt(index) as ImageView
            val item = items.getOrNull(index)
            cell.visibility = if (item == null) View.INVISIBLE else View.VISIBLE
            if (item == null) continue
            cell.contentDescription = if (amharic) item.nameAm else item.nameEn
            StickerImages.show(cell, item, stickerSize - look.dp(12))
            cell.setOnClickListener {
                actions.feedback()
                actions.sendSticker(item)
            }
        }
    }

    /** Deletes when touched and keeps deleting while held, like the key. */
    @SuppressLint("ClickableViewAccessibility")
    private fun backspace(): View = look.icon(R.drawable.ic_key_backspace, if (amharic) "አጥፋ" else "Delete") {
        // Screen readers click instead of touching.
        actions.feedback()
        actions.backspace(pressed = true)
        actions.backspace(pressed = false)
    }.apply {
        setOnTouchListener { view, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    view.isPressed = true
                    actions.feedback()
                    actions.backspace(pressed = true)
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    view.isPressed = false
                    actions.backspace(pressed = false)
                }
            }
            true
        }
    }

    /** The mark under the open group's tab. */
    private class Underline(color: Int, private val thick: Int, private val inset: Int) : android.graphics.drawable.Drawable() {
        private val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        override fun draw(canvas: android.graphics.Canvas) {
            val b = bounds
            canvas.drawRoundRect(
                (b.left + inset).toFloat(), (b.bottom - thick).toFloat(), (b.right - inset).toFloat(), b.bottom.toFloat() + thick,
                thick.toFloat(), thick.toFloat(), paint,
            )
        }
        override fun setAlpha(alpha: Int) = Unit
        override fun setColorFilter(filter: android.graphics.ColorFilter?) = Unit
        @Deprecated("Deprecated in Java")
        override fun getOpacity() = android.graphics.PixelFormat.TRANSLUCENT
    }

    private companion object {
        const val TOUCH = 48
        const val STRIP = 44
        const val BAR = 46

        val EMOJI_GROUPS = mapOf(
            "smileys" to Triple(R.drawable.ic_key_smileys, "ፊቶች እና ስሜቶች", "Smileys and feelings"),
            "people" to Triple(R.drawable.ic_key_people, "እጆች እና ሰዎች", "Hands and people"),
            "nature" to Triple(R.drawable.ic_key_nature, "እንስሳት እና ተፈጥሮ", "Animals and nature"),
            "food" to Triple(R.drawable.ic_key_food, "ምግብ እና መጠጥ", "Food and drink"),
            "travel" to Triple(R.drawable.ic_key_travel, "ጉዞ እና ቦታዎች", "Travel and places"),
            "activities" to Triple(R.drawable.ic_key_activities, "ስፖርት እና በዓላት", "Sport and celebrations"),
            "objects" to Triple(R.drawable.ic_key_objects, "ዕቃዎች", "Objects"),
            "symbols" to Triple(R.drawable.ic_key_symbols, "ምልክቶች", "Symbols"),
            "flags" to Triple(R.drawable.ic_key_flags, "ባንዲራዎች", "Flags"),
        )

        /** Groups the server adds later show under their own name. */
        val STICKER_GROUPS = mapOf(
            "buni" to ("ቡኒ" to "Buni"),
            "anbessa" to ("አንበሳ" to "Anbessa"),
            "people" to ("ሰዎች" to "People"),
            "words" to ("አማርኛ" to "Amharic words"),
            "love" to ("ፍቅር" to "Love"),
            "holidays" to ("በዓላት" to "Holidays"),
            "food" to ("ምግብ እና መጠጥ" to "Food and drink"),
            "places" to ("ሀገር እና ባህል" to "Places and culture"),
            "animals" to ("እንስሳት" to "Animals"),
            "life" to ("የዕለት ኑሮ" to "Daily life"),
            "tigrinya" to ("ትግርኛ" to "Tigrinya"),
            "oromo" to ("Afaan Oromoo" to "Afaan Oromoo"),
            "english" to ("English" to "English"),
        )
    }
}
