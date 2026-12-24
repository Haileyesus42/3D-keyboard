package et.fidel.keyboard

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.util.TypedValue
import android.view.View
import android.widget.ImageView
import androidx.core.content.ContextCompat

/** What the emoji panel and the emoji search have in common. */
internal class EmojiLook(val context: Context, val palette: KeyboardPalette) {
    private val metrics = context.resources.displayMetrics
    val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 27f, metrics)
        // Only for the few emoji a font draws as plain symbols.
        color = palette.keyText
    }

    fun dp(value: Int): Int = (value * metrics.density + 0.5f).toInt()

    fun icon(iconRes: Int, description: String, color: Int = palette.keyText, onClick: () -> Unit): ImageView =
        ImageView(context).apply {
            setImageDrawable(drawable(iconRes, color))
            scaleType = ImageView.ScaleType.CENTER
            contentDescription = description
            background = pressable()
            setOnClickListener { onClick() }
        }

    fun drawable(iconRes: Int, color: Int): Drawable? =
        ContextCompat.getDrawable(context, iconRes)?.mutate()?.apply { setTint(color) }

    fun rule(): View = View(context).apply { setBackgroundColor(palette.divider) }

    fun pressable(): Drawable = StateListDrawable().apply {
        addState(intArrayOf(android.R.attr.state_pressed), rounded(palette.keyPressed))
        addState(intArrayOf(), ColorDrawable(Color.TRANSPARENT))
    }

    fun rounded(color: Int, stroke: Int = 0): GradientDrawable = GradientDrawable().apply {
        cornerRadius = dp(8).toFloat()
        setColor(color)
        if (stroke != 0) setStroke(dp(2), stroke)
    }
}

/** One emoji. Drawn directly, without a TextView's layout, so whole rows appear at once while scrolling. */
internal class EmojiCell(private val look: EmojiLook) : View(look.context) {
    /** Marks emoji that have skin tones, reached by holding them. */
    var hasMore = false

    var emoji: String = ""
        set(value) {
            if (field == value) return
            field = value
            contentDescription = value
            invalidate()
        }

    init {
        background = look.pressable()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val ink = look.ink
        canvas.drawText(emoji, width / 2f, height / 2f - (ink.ascent() + ink.descent()) / 2f, ink)
        if (hasMore) {
            val size = look.dp(5).toFloat()
            val right = width - look.dp(5).toFloat()
            val bottom = height - look.dp(5).toFloat()
            corner.color = look.palette.hint
            path.rewind()
            path.moveTo(right, bottom - size)
            path.lineTo(right, bottom)
            path.lineTo(right - size, bottom)
            path.close()
            canvas.drawPath(path, corner)
        }
    }

    private companion object {
        val corner = Paint(Paint.ANTI_ALIAS_FLAG)
        val path = android.graphics.Path()
    }
}
