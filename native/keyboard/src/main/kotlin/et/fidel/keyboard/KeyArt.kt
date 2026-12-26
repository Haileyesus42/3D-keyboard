package et.fidel.keyboard

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.StateListDrawable
import android.widget.TextView

/**
 * A key whose label and icon follow its face. On raised keys the face sits
 * [depthPx] above the bottom and drops when pressed, so the content moves
 * with it. With a depth of 0 it behaves like a plain TextView.
 */
class KeyView(context: Context, private val depthPx: Int) : TextView(context) {
    /** What holding the key types, small in its corner. */
    private var corner: String? = null
    private val cornerPaint by lazy { Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.RIGHT } }

    fun setCorner(text: String, color: Int, sizePx: Float) {
        corner = text
        cornerPaint.color = color
        cornerPaint.textSize = sizePx
        invalidate()
    }

    private fun contentOffset(): Float = when {
        depthPx == 0 -> 0f
        isPressed -> depthPx / 6f
        else -> -depthPx / 2f
    }

    override fun drawableStateChanged() {
        super.drawableStateChanged()
        if (depthPx > 0) invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val offset = contentOffset()
        canvas.save()
        canvas.translate(0f, offset)
        super.onDraw(canvas)
        corner?.let { canvas.drawText(it, width - cornerPaint.textSize * 0.2f, cornerPaint.textSize * 1.35f, cornerPaint) }
        canvas.restore()
    }

    override fun onDrawForeground(canvas: Canvas) {
        val offset = contentOffset()
        canvas.save()
        canvas.translate(0f, offset)
        super.onDrawForeground(canvas)
        canvas.restore()
    }
}

object KeyArt {
    /**
     * Raised key: a soft shadow, a darker side, a face lit from above and a
     * thin light rim. Pressed, the face drops two thirds of the depth and the
     * shadow disappears.
     */
    fun raisedKey(
        face: Int,
        highlight: Int,
        pressedFace: Int,
        edge: Int,
        radiusPx: Float,
        depthPx: Int,
        onePx: Int,
        rimAlpha: Int = 90,
        grain: Bitmap? = null,
        /** Drawn around the face while the key is activated. */
        ring: Int? = null,
        ringPx: Int = 0,
    ): StateListDrawable {
        fun shape(color: Int) = GradientDrawable().apply {
            cornerRadius = radiusPx
            setColor(color)
        }

        val shadow = shape(Color.argb(46, 40, 20, 10))
        val normalFace = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(highlight, face)).apply {
            cornerRadius = radiusPx
        }
        val rim = GradientDrawable().apply {
            cornerRadius = radiusPx
            setColor(Color.TRANSPARENT)
            setStroke(onePx, Color.argb(rimAlpha, 255, 255, 255))
        }
        val normalLayers = mutableListOf<Drawable>(shadow, shape(edge), normalFace)
        if (grain != null) normalLayers += GrainDrawable(grain, radiusPx)
        normalLayers += rim
        val normal = LayerDrawable(normalLayers.toTypedArray()).apply {
            setLayerInset(0, 0, depthPx, 0, 0)
            setLayerInset(1, 0, 0, 0, onePx)
            for (i in 2 until numberOfLayers) setLayerInset(i, 0, 0, 0, depthPx)
        }

        val pressedTop = depthPx * 2 / 3
        val pressedLayers = mutableListOf<Drawable>(shape(edge), shape(pressedFace))
        if (grain != null) pressedLayers += GrainDrawable(grain, radiusPx)
        val pressed = LayerDrawable(pressedLayers.toTypedArray()).apply {
            setLayerInset(0, 0, pressedTop, 0, 0)
            for (i in 1 until numberOfLayers) setLayerInset(i, 0, pressedTop, 0, depthPx - pressedTop)
        }

        return StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_pressed), pressed)
            if (ring != null) {
                val edgeLine = GradientDrawable().apply {
                    cornerRadius = radiusPx
                    setColor(Color.TRANSPARENT)
                    setStroke(ringPx, ring)
                }
                val marked = LayerDrawable((normalLayers + edgeLine).toTypedArray()).apply {
                    setLayerInset(0, 0, depthPx, 0, 0)
                    setLayerInset(1, 0, 0, 0, onePx)
                    for (i in 2 until numberOfLayers) setLayerInset(i, 0, 0, 0, depthPx)
                }
                addState(intArrayOf(android.R.attr.state_activated), marked)
            }
            addState(intArrayOf(), normal)
        }
    }
}

/**
 * Woven ground for the Genna theme: a fine cross-hatch over the ground colour,
 * drawn once into a small tile and repeated.
 */
class WeaveDrawable(base: Int, thread: Int, tilePx: Int) : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    init {
        val size = tilePx.coerceAtLeast(4)
        val tile = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(tile)
        canvas.drawColor(base)
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = thread
            strokeWidth = size / 6f
        }
        canvas.drawLine(0f, 0f, size.toFloat(), size.toFloat(), line)
        canvas.drawLine(0f, size.toFloat(), size.toFloat(), 0f, line)
        paint.shader = BitmapShader(tile, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
    }

    override fun draw(canvas: Canvas) {
        canvas.drawRect(bounds, paint)
    }

    override fun setAlpha(alpha: Int) {
        paint.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.OPAQUE
}

/**
 * A tibeb band, the woven border of a holiday dress: green edges, then a row
 * of red diamonds with gold beads between them, in the soft colours of cloth by
 * candlelight.
 */
class TibebBandDrawable(private val unitPx: Float) : Drawable() {
    private val ground = Paint().apply { color = Color.parseColor("#3A2A20") }
    private val green = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#3E7F57") }
    private val red = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#B9503F") }
    private val gold = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#D6A547") }
    private val path = Path()

    override fun draw(canvas: Canvas) {
        val b = bounds
        val h = b.height().toFloat()
        val edge = (h / 7f).coerceAtLeast(1f)
        canvas.drawRect(b, ground)
        canvas.drawRect(b.left.toFloat(), b.top.toFloat(), b.right.toFloat(), b.top + edge, green)
        canvas.drawRect(b.left.toFloat(), b.bottom - edge, b.right.toFloat(), b.bottom.toFloat(), green)

        val cy = b.top + h / 2f
        val half = (h / 2f - edge * 1.5f).coerceAtLeast(1f)
        var x = b.left + unitPx / 2f
        while (x - unitPx < b.right) {
            path.reset()
            path.moveTo(x, cy - half)
            path.lineTo(x + half * 1.3f, cy)
            path.lineTo(x, cy + half)
            path.lineTo(x - half * 1.3f, cy)
            path.close()
            canvas.drawPath(path, red)
            canvas.drawCircle(x + unitPx / 2f, cy, half / 2.6f, gold)
            x += unitPx
        }
    }

    override fun setAlpha(alpha: Int) = Unit

    override fun setColorFilter(colorFilter: ColorFilter?) = Unit

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.OPAQUE
}

/**
 * Coarse grain: a tile of blocky light and dark specks, made once per
 * density and theme and repeated. It gives the keys and the ground the feel
 * of a matte, slightly rough surface instead of flat plastic.
 */
object Grain {
    private val cache = HashMap<String, Bitmap>()

    fun tile(density: Float, dark: Boolean): Bitmap {
        val key = "$density-$dark"
        return cache.getOrPut(key) { build(density, dark) }
    }

    private fun build(density: Float, dark: Boolean): Bitmap {
        val cell = density.toInt().coerceAtLeast(2)
        val cells = 64
        val size = cell * cells
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint()
        val random = java.util.Random(0x0F1DE1L)
        val strength = if (dark) 13 else 16
        for (y in 0 until cells) {
            for (x in 0 until cells) {
                // Roughly normal values, so most specks are faint and a few stand out.
                val v = (random.nextGaussian() * 0.6).coerceIn(-1.0, 1.0)
                val alpha = (kotlin.math.abs(v) * strength).toInt()
                if (alpha == 0) continue
                paint.color = if (v > 0) Color.argb(alpha, 255, 255, 255) else Color.argb(alpha, 0, 0, 0)
                canvas.drawRect(
                    (x * cell).toFloat(), (y * cell).toFloat(),
                    ((x + 1) * cell).toFloat(), ((y + 1) * cell).toFloat(), paint,
                )
            }
        }
        return bitmap
    }
}

/** Draws the grain tile inside a rounded rectangle, over a key face. */
class GrainDrawable(private val tile: Bitmap, private val radiusPx: Float) : Drawable() {
    /**
     * Lets Android copy the drawable when it puts a key's layers together.
     * Without it, every key logged an error with its whole call stack, and
     * showing the keys took 100 to 200 ms on the reference phone.
     */
    private val state = object : ConstantState() {
        override fun newDrawable(): Drawable = GrainDrawable(tile, radiusPx)
        override fun getChangingConfigurations(): Int = 0
    }

    override fun getConstantState(): ConstantState = state

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = BitmapShader(tile, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
    }
    private val rect = android.graphics.RectF()

    override fun draw(canvas: Canvas) {
        rect.set(bounds)
        canvas.drawRoundRect(rect, radiusPx, radiusPx, paint)
    }

    override fun setAlpha(alpha: Int) {
        paint.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/** A flat ground colour with the grain over it. */
class GrainyGround(private val base: Int, tile: Bitmap) : Drawable() {
    private val paint = Paint().apply {
        shader = BitmapShader(tile, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
    }

    override fun draw(canvas: Canvas) {
        canvas.drawColor(base)
        canvas.drawRect(bounds, paint)
    }

    override fun setAlpha(alpha: Int) = Unit

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.OPAQUE
}
