package et.fidel.keyboard

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.util.LruCache
import android.widget.ImageView
import java.io.File
import java.io.InputStream
import java.util.concurrent.Executors

/** Sticker pictures at the size they are shown, decoded in the background so lists scroll smoothly. */
object StickerImages {
    private const val CACHE_KB = 12 * 1024
    private val cache = object : LruCache<String, Bitmap>(CACHE_KB) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount / 1024 + 1
    }
    internal val workers = Executors.newFixedThreadPool(2) { task ->
        Thread(task, "fidel-stickers").apply { isDaemon = true }
    }

    fun show(view: ImageView, item: StickerItem, sizePx: Int) {
        val key = "${item.path ?: item.file}@$sizePx"
        if (view.tag == key && view.drawable != null) return
        view.tag = key
        val ready = cache.get(key)
        view.setImageBitmap(ready)
        if (ready != null) return
        val app = view.context.applicationContext
        workers.execute {
            // Scrolled away before its turn came.
            if (view.tag != key) return@execute
            val bitmap = runCatching { decode(app, item, sizePx) }.getOrNull() ?: return@execute
            cache.put(key, bitmap)
            Handler(Looper.getMainLooper()).post { if (view.tag == key) view.setImageBitmap(bitmap) }
        }
    }

    /** Gives the memory back when the keyboard closes. */
    fun clear() = cache.evictAll()

    fun open(context: Context, item: StickerItem): InputStream =
        item.path?.let { File(it).inputStream() } ?: context.assets.open("stickers/${item.file}")

    /** Reads the picture at [sizePx], in steps, so even a large file cannot exhaust memory. */
    private fun decode(context: Context, item: StickerItem, sizePx: Int): Bitmap? {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open(context, item).use { BitmapFactory.decodeStream(it, null, options) }
        val side = maxOf(options.outWidth, options.outHeight)
        if (side <= 0) return null
        var sample = 1
        while (side / (sample * 2) >= sizePx) sample *= 2
        options.inJustDecodeBounds = false
        options.inSampleSize = sample
        // The rest of the way is scaled while decoding.
        options.inScaled = true
        options.inDensity = side / sample
        options.inTargetDensity = sizePx
        return open(context, item).use { BitmapFactory.decodeStream(it, null, options) }?.apply { density = Bitmap.DENSITY_NONE }
    }
}
