package et.fidel.keyboard

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import et.fidel.engine.EthiopianCalendar
import et.fidel.engine.EthiopianDate
import et.fidel.engine.EthiopianDateFormat
import et.fidel.engine.EthiopianDateFormatter
import et.fidel.engine.FidelAlphabet
import et.fidel.engine.HolidayCalendar
import et.fidel.engine.HolidayCategory

/** A panel shown in place of the keys, like the emoji panel. */
interface KeyboardPanel {
    val view: View
}

/**
 * An Ethiopian month inside the keyboard. Tap a day, then tap one of the
 * date forms below the grid to type it. Feast days are marked in the
 * palette's rubric colour, and today has a ring.
 */
class CalendarPanel(
    private val context: Context,
    private val palette: KeyboardPalette,
    private val onInsert: (String) -> Unit,
    private val onClose: () -> Unit,
) : KeyboardPanel {
    override val view: View
    private val today = EthiopianCalendar.today()
    private var year = today.year
    private var month = today.month
    private var selected = today
    private val title: TextView
    private val grid: LinearLayout
    private val forms: LinearLayout

    init {
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(palette.panelBackground)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
        }

        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), 0, dp(4), 0)
        }
        title = TextView(context).apply {
            textSize = 16f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(palette.keyText)
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), 0, dp(8), 0)
            contentDescription = "Go to today"
            setOnClickListener { showMonth(today.year, today.month, today) }
        }
        header.addView(title, LinearLayout.LayoutParams(0, dp(44), 1f))
        header.addView(iconButton(R.drawable.ic_key_chevron_left, "Previous month") { step(-1) }, square())
        header.addView(iconButton(R.drawable.ic_key_chevron_right, "Next month") { step(1) }, square())
        header.addView(iconButton(R.drawable.ic_key_keyboard, "Back to keys") { onClose() }, square())
        root.addView(header)

        val weekdays = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        FidelAlphabet.dayNames.forEach { name ->
            weekdays.addView(TextView(context).apply {
                text = name.take(2)
                textSize = 12f
                gravity = Gravity.CENTER
                setTextColor(palette.hint)
            }, LinearLayout.LayoutParams(0, dp(18), 1f))
        }
        root.addView(weekdays, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply { setMargins(dp(4), 0, dp(4), 0) })

        grid = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(4), 0, dp(4), 0)
        }
        root.addView(grid)

        forms = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(6), 0, dp(6), 0)
        }
        root.addView(HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            addView(forms)
        }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(44)))

        view = root
        showMonth(year, month, selected)
    }

    private fun step(delta: Int) {
        var m = month + delta
        var y = year
        if (m < 1) {
            m = 13
            y -= 1
        } else if (m > 13) {
            m = 1
            y += 1
        }
        val day = selected.day.coerceAtMost(EthiopianCalendar.monthLength(y, m))
        showMonth(y, m, EthiopianDate(y, m, day))
    }

    private fun showMonth(y: Int, m: Int, pick: EthiopianDate) {
        year = y
        month = m
        selected = pick
        title.text = "${FidelAlphabet.monthNames[m - 1]} $y"

        val feasts = HolidayCalendar.forYear(y)
            .filter { it.category != HolidayCategory.FAST && it.date.month == m }
            .associateBy { it.date.day }
        val length = EthiopianCalendar.monthLength(y, m)
        val lead = EthiopianDate(y, m, 1).weekdayIndex()

        grid.removeAllViews()
        // Always six rows, so the panel keeps its height from month to month.
        for (week in 0 until 6) {
            val row = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
            for (column in 0 until 7) {
                val day = week * 7 + column - lead + 1
                val cell = if (day in 1..length) {
                    dayCell(EthiopianDate(y, m, day), feasts.containsKey(day))
                } else {
                    View(context)
                }
                row.addView(cell, LinearLayout.LayoutParams(0, dp(26), 1f).apply {
                    setMargins(dp(2), dp(1), dp(2), dp(1))
                })
            }
            grid.addView(row)
        }

        forms.removeAllViews()
        val gregorian = EthiopianCalendar.toGregorian(pick)
        listOfNotNull(
            feasts[pick.day]?.nameAm,
            EthiopianDateFormatter.format(pick, EthiopianDateFormat.ARABIC_NUMERALS),
            EthiopianDateFormatter.format(pick, EthiopianDateFormat.GEEZ_NUMERALS),
            "%02d/%02d/%d".format(gregorian.day, gregorian.month, gregorian.year),
        ).forEach { text -> forms.addView(formChip(text)) }
    }

    private fun dayCell(date: EthiopianDate, feast: Boolean): TextView = TextView(context).apply {
        val isSelected = date == selected
        val isToday = date == today
        text = date.day.toString()
        textSize = 14f
        gravity = Gravity.CENTER
        includeFontPadding = false
        typeface = Typeface.create(
            if (feast || isToday) "sans-serif-medium" else "sans-serif",
            Typeface.NORMAL,
        )
        setTextColor(
            when {
                isSelected -> palette.key
                feast -> palette.rubric
                else -> palette.keyText
            },
        )
        background = when {
            isSelected -> shape(palette.keyText, 0)
            isToday -> shape(android.graphics.Color.TRANSPARENT, palette.keyText)
            else -> null
        }
        contentDescription = EthiopianDateFormatter.format(date, includeWeekday = true)
        setOnClickListener { showMonth(year, month, date) }
    }

    private fun formChip(text: String): TextView = TextView(context).apply {
        this.text = text
        textSize = 14f
        setTextColor(palette.keyText)
        gravity = Gravity.CENTER
        setPadding(dp(12), 0, dp(12), 0)
        background = shape(palette.panelCard, palette.divider)
        contentDescription = "Type $text"
        setOnClickListener { onInsert(text) }
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, dp(34),
        ).apply { setMargins(dp(3), 0, dp(3), 0) }
    }

    private fun iconButton(icon: Int, description: String, onClick: () -> Unit): TextView =
        TextView(context).apply {
            contentDescription = description
            foreground = ContextCompat.getDrawable(context, icon)?.mutate()?.apply { setTint(palette.keyText) }
            foregroundGravity = Gravity.CENTER
            isClickable = true
            setOnClickListener { onClick() }
        }

    private fun square() = LinearLayout.LayoutParams(dp(44), dp(44))

    private fun shape(fill: Int, stroke: Int): GradientDrawable = GradientDrawable().apply {
        cornerRadius = dp(8).toFloat()
        setColor(fill)
        if (stroke != 0) setStroke(dp(1), stroke)
    }

    private fun dp(value: Int): Int =
        (value * context.resources.displayMetrics.density + 0.5f).toInt()
}
