package et.fidel.keyboard

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.BufferedReader
import java.io.InputStreamReader

data class EmojiItem(val emoji: String, val keywords: List<String>)
data class StickerItem(
    val file: String,
    val nameAm: String,
    val nameEn: String,
    val holidaySet: String,
    val keywords: List<String>,
)

/**
 * A simple grid panel that lives inside the IME window. It uses no focusable
 * text field: an EditText inside an IME can steal the input connection and
 * trigger another keyboard session, so Amharic search is provided through
 * keyword chips instead.
 */
class EmojiStickerPanel(
    private val service: FidelInputMethodService,
    private val palette: KeyboardPalette,
    private val onEmoji: (String) -> Unit,
    private val onSticker: (StickerItem) -> Unit,
    private val onClose: () -> Unit,
) : KeyboardPanel {
    override val view: View
    private val emoji = loadEmojis()
    private val stickers = loadStickers()
    private val stickerBitmaps = HashMap<String, Bitmap?>()
    private var selectedTab = 0
    private var activeFilter: String? = null
    private var content: LinearLayout
    private var chips: LinearLayout? = null
    private val tabs = mutableListOf<Pair<TextView, Int>>()
    private val stickerFilters = listOf(
        "ሁሉም" to null,
        "በዓላት" to "holiday",
        "ቡና" to "coffee",
        "ምግብ" to "food",
        "ባህል" to "culture",
        "ሀገር" to "country",
    )

    init {
        val root = LinearLayout(service).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(palette.panelBackground)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
        }

        val header = LinearLayout(service).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(6), dp(2), dp(6), dp(2))
            setBackgroundColor(palette.keyboardBackground)
        }
        val tabEmoji = tab("😀 ኢሞጂ") { selectTab(0) }
        val tabStickers = tab("🖼 ስቲከር") { selectTab(1) }
        val close = action("⌨", "Close emoji panel") { onClose() }
        header.addView(tabEmoji, LinearLayout.LayoutParams(0, dp(44), 1f))
        header.addView(tabStickers, LinearLayout.LayoutParams(0, dp(44), 1f))
        header.addView(close, LinearLayout.LayoutParams(dp(48), dp(44)))
        root.addView(header)

        chips = LinearLayout(service).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(4), 0, dp(4), 0)
        }
        val chipsScroll = HorizontalScrollView(service).apply {
            isHorizontalScrollBarEnabled = false
            addView(chips)
        }
        root.addView(chipsScroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(42),
        ))

        val scroll = ScrollView(service)
        content = LinearLayout(service).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(2), 0, dp(2), dp(2))
        }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(222),
        ))
        view = root
        selectTab(0)
    }

    private fun selectTab(index: Int) {
        selectedTab = index
        tabs.forEach { (text, tabIndex) ->
            text.setTextColor(if (tabIndex == index) palette.accent else palette.keyText)
            text.setTypeface(null, if (tabIndex == index) Typeface.BOLD else Typeface.NORMAL)
        }
        activeFilter = null
        renderChips()
        renderGrid()
    }

    private fun renderChips() {
        chips?.removeAllViews()
        if (selectedTab == 0) {
            val filters = listOf(
                "ሁሉም" to null, "ፍቅር" to "love", "ሳቅ" to "laugh",
                "ምግብ" to "food", "ሰላም" to "greeting", "በዓል" to "celebration",
                "እምነት" to "faith", "ስፖርት" to "sport", "ሙዚቃ" to "music",
                "ቤተሰብ" to "family",
            )
            filters.forEach { (label, keyword) ->
                chips?.addView(chip(label, keyword == activeFilter) { activeFilter = keyword; renderChips(); renderGrid() })
            }
        } else {
            stickerFilters.forEach { (label, keyword) ->
                chips?.addView(chip(label, keyword == activeFilter) { activeFilter = keyword; renderChips(); renderGrid() })
            }
        }
    }

    private fun chip(label: String, selected: Boolean, onClick: () -> Unit): TextView =
        TextView(service).apply {
            text = label
            textSize = 13f
            gravity = Gravity.CENTER
            setTextColor(if (selected) palette.candidateText else palette.functionKeyText)
            background = if (selected) {
                rounded(palette.candidateBackground, palette.accent)
            } else {
                rounded(palette.functionKey, 0)
            }
            setOnClickListener { onClick() }
            contentDescription = "Filter $label"
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, dp(34),
            ).apply { marginEnd = dp(4); topMargin = dp(4); bottomMargin = dp(4) }
            setPadding(dp(10), 0, dp(10), 0)
        }

    private fun renderGrid() {
        content.removeAllViews()
        if (selectedTab == 0) {
            val items = emoji.filter { item ->
                activeFilter == null || item.keywords.any { it.contains(activeFilter!!, ignoreCase = true) }
            }
            if (items.isEmpty()) {
                content.addView(emptyMessage("ምንም አልተገኘም"))
                return
            }
            val columns = 7
            items.chunked(columns).forEach { rowItems ->
                val row = LinearLayout(service).apply { orientation = LinearLayout.HORIZONTAL }
                for (i in 0 until columns) {
                    val item = rowItems.getOrNull(i)
                    val cell = TextView(service).apply {
                        text = item?.emoji.orEmpty()
                        textSize = 25f
                        gravity = Gravity.CENTER
                        isClickable = item != null
                        contentDescription = item?.keywords?.joinToString(", ") ?: ""
                        if (item != null) setOnClickListener { onEmoji(item.emoji) }
                    }
                    row.addView(cell, LinearLayout.LayoutParams(0, dp(44), 1f))
                }
                content.addView(row)
            }
        } else {
            val items = stickers.filter { item ->
                when (activeFilter) {
                    null -> true
                    "holiday" -> item.holidaySet.isNotBlank()
                    else -> item.keywords.any { it.contains(activeFilter!!, ignoreCase = true) }
                }
            }
            if (items.isEmpty()) {
                content.addView(emptyMessage("ስቲከር አልተገኘም"))
                return
            }
            items.chunked(3).forEach { rowItems ->
                val row = LinearLayout(service).apply { orientation = LinearLayout.HORIZONTAL }
                for (i in 0 until 3) {
                    val item = rowItems.getOrNull(i)
                    val cell = LinearLayout(service).apply {
                        orientation = LinearLayout.VERTICAL
                        gravity = Gravity.CENTER
                        setPadding(dp(4), dp(4), dp(4), dp(4))
                        isClickable = item != null
                        contentDescription = item?.let { "${it.nameAm} (${it.nameEn})" } ?: ""
                        if (item != null) setOnClickListener { onSticker(item) }
                    }
                    if (item != null) {
                        val image = ImageView(service).apply {
                            setImageBitmap(loadSticker(item.file))
                            scaleType = ImageView.ScaleType.FIT_CENTER
                            contentDescription = item.nameAm
                        }
                        cell.addView(image, LinearLayout.LayoutParams(dp(88), dp(88)))
                        cell.addView(TextView(service).apply {
                            text = item.nameAm
                            textSize = 12f
                            gravity = Gravity.CENTER
                            setTextColor(palette.keyText)
                        })
                    }
                    row.addView(cell, LinearLayout.LayoutParams(0, dp(126), 1f))
                }
                content.addView(row)
            }
        }
    }

    private fun emptyMessage(message: String): TextView = TextView(service).apply {
        text = message
        textSize = 14f
        gravity = Gravity.CENTER
        setTextColor(palette.hint)
        setPadding(0, dp(24), 0, dp(24))
    }

    private fun loadSticker(file: String): Bitmap? =
        stickerBitmaps.getOrPut(file) {
            runCatching {
                service.assets.open("stickers/$file").use { BitmapFactory.decodeStream(it) }
            }.getOrNull()
        } ?: runCatching {
            service.assets.open("stickers/placeholder.webp").use { BitmapFactory.decodeStream(it) }
        }.getOrNull()

    private fun tab(label: String, onClick: () -> Unit): TextView = TextView(service).apply {
        text = label
        textSize = 14f
        gravity = Gravity.CENTER
        setPadding(dp(4), 0, dp(4), 0)
        setOnClickListener { onClick() }
        tabs += this to tabs.size
    }

    private fun action(label: String, description: String, onClick: () -> Unit): TextView =
        TextView(service).apply {
            text = label
            textSize = 22f
            gravity = Gravity.CENTER
            setTextColor(palette.keyText)
            contentDescription = description
            setOnClickListener { onClick() }
        }

    private fun loadEmojis(): List<EmojiItem> = runCatching {
        service.assets.open("emoji/catalog.tsv").bufferedReader().useLines { lines ->
            lines.filter { it.isNotBlank() && !it.startsWith("#") }.map { line ->
                val columns = line.split('\t')
                EmojiItem(
                    emoji = columns[0].trim(),
                    keywords = columns.getOrNull(1)?.split(',')?.map { it.trim() } ?: emptyList(),
                )
            }.toList()
        }
    }.getOrDefault(emptyList())

    private fun loadStickers(): List<StickerItem> = runCatching {
        service.assets.open("stickers/catalog.tsv").bufferedReader().useLines { lines ->
            lines.filter { it.isNotBlank() && !it.startsWith("#") }.map { line ->
                val columns = line.split('\t')
                StickerItem(
                    file = columns[0].trim(),
                    nameAm = columns.getOrNull(1)?.trim().orEmpty(),
                    nameEn = columns.getOrNull(2)?.trim().orEmpty(),
                    holidaySet = columns.getOrNull(3)?.trim().orEmpty(),
                    keywords = columns.getOrNull(4)?.split(',')?.map { it.trim() } ?: emptyList(),
                )
            }.toList()
        }
    }.getOrDefault(emptyList())

    private fun rounded(color: Int, strokeColor: Int) = android.graphics.drawable.GradientDrawable().apply {
        shape = android.graphics.drawable.GradientDrawable.RECTANGLE
        cornerRadius = dp(16).toFloat()
        setColor(color)
        if (strokeColor != 0) setStroke(dp(1), strokeColor)
    }

    private fun dp(value: Int): Int =
        (value * service.resources.displayMetrics.density + 0.5f).toInt()
}
