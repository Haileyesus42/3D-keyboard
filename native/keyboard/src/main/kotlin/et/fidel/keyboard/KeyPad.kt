package et.fidel.keyboard

import android.content.Context
import android.graphics.Rect
import android.os.SystemClock
import android.util.Log
import android.view.MotionEvent
import android.view.View
import android.view.accessibility.AccessibilityManager
import android.widget.LinearLayout
import et.fidel.engine.KeyTracker

/**
 * The key area. It takes every touch itself and gives it to the nearest key,
 * so a key types the moment it is pressed, a thumb that lands between two keys
 * still types, and two thumbs can overlap (see [KeyTracker]).
 *
 * The key views only draw. They keep click listeners for screen readers, which
 * click a view without touching it; while one is running, touches go to the
 * views as usual. A panel (emoji, calendar, clipboard) registers no keys, so
 * it scrolls and clicks normally.
 */
class KeyPad(context: Context) : LinearLayout(context) {
    class Key(
        val view: View,
        /** The click and the buzz, right after the key has done its work. */
        val feedback: () -> Unit,
        val action: () -> Unit,
        /** Act when the finger lifts: for enter, which can send a message, and for keys that can be held. */
        val actsOnRelease: Boolean = false,
        /** Done instead of [action] when the key is held. */
        val hold: (() -> Unit)? = null,
        /** The finger lifted, or the touch was taken away. */
        val letGo: (() -> Unit)? = null,
    )

    private val keys = ArrayList<Key>()

    /** Left, top, right and bottom of each key; null until the keys have been laid out. */
    private var bounds: IntArray? = null
    private var laidOut = false
    private val accessibility = context.getSystemService(AccessibilityManager::class.java)
    private var justPressed: Key? = null
    private var held: Key? = null
    private val holdTimer: Runnable = Runnable {
        val key = held ?: return@Runnable
        tracker.markDone(key)
        key.feedback()
        key.hold?.invoke()
    }

    private val tracker: KeyTracker<Key> = KeyTracker(object : KeyTracker.Keys<Key> {
        override fun at(x: Float, y: Float): Key? {
            val bounds = bounds ?: measureKeys() ?: return null
            return keys.getOrNull(KeyTracker.nearest(bounds, x, y))
        }

        override fun actsOnRelease(key: Key) = key.actsOnRelease

        override fun down(key: Key) {
            key.view.isPressed = true
            justPressed = key
            if (key.hold != null) {
                held = key
                removeCallbacks(holdTimer)
                postDelayed(holdTimer, HOLD_MS)
            }
        }

        override fun act(key: Key) = key.action()

        override fun up(key: Key) {
            key.view.isPressed = false
            if (held == key) {
                held = null
                removeCallbacks(holdTimer)
            }
            key.letGo?.invoke()
        }
    })

    init {
        orientation = VERTICAL
    }

    fun add(key: Key) {
        keys += key
        bounds = null
        laidOut = false
    }

    /** Forgets the keys. Fingers already down keep the key they pressed until they lift. */
    fun clearKeys() {
        keys.clear()
        bounds = null
        laidOut = false
    }

    /** Some keys were hidden or shown, in the places they already had. */
    fun keysChanged() {
        bounds = null
    }

    fun cancelTouches() = tracker.cancel()

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        super.onLayout(changed, l, t, r, b)
        bounds = null
        laidOut = true
    }

    private fun isHidden(key: Key): Boolean {
        var view: View? = key.view
        while (view != null && view !== this) {
            if (view.visibility != VISIBLE) return true
            view = view.parent as? View
        }
        return false
    }

    private fun measureKeys(): IntArray? {
        if (keys.isEmpty() || !laidOut) return null
        val rect = Rect()
        val measured = IntArray(keys.size * 4)
        keys.forEachIndexed { index, key ->
            if (isHidden(key)) {
                // Out of reach of every finger.
                measured.fill(NOWHERE, index * 4, index * 4 + 4)
                return@forEachIndexed
            }
            rect.set(0, 0, key.view.width, key.view.height)
            offsetDescendantRectToMyCoords(key.view, rect)
            measured[index * 4] = rect.left
            measured[index * 4 + 1] = rect.top
            measured[index * 4 + 2] = rect.right
            measured[index * 4 + 3] = rect.bottom
        }
        bounds = measured
        return measured
    }

    override fun onInterceptTouchEvent(event: MotionEvent): Boolean =
        keys.isNotEmpty() && accessibility?.isTouchExplorationEnabled != true

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val index = event.actionIndex
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                justPressed = null
                tracker.press(event.getPointerId(index), event.getX(index), event.getY(index))
                justPressed?.let {
                    KeyTiming.add(SystemClock.uptimeMillis() - event.eventTime)
                    // The letter goes out first; the click follows within a millisecond or two.
                    it.feedback()
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP ->
                tracker.release(event.getPointerId(index), event.getX(index), event.getY(index))
            MotionEvent.ACTION_CANCEL -> tracker.cancel()
        }
        return true
    }

    private companion object {
        const val HOLD_MS = 400L
        const val NOWHERE = -1_000_000
    }
}

/**
 * How long a key press takes, from the touch to the letter being sent to the
 * app. Logged as numbers only, never what was typed.
 */
object KeyTiming {
    private val times = LongArray(512)
    private var count = 0

    fun add(milliseconds: Long) {
        times[count++ % times.size] = milliseconds
    }

    fun report() {
        val kept = minOf(count, times.size)
        if (kept < 10) return
        val sorted = times.copyOf(kept).apply { sort() }
        Log.i(
            "FidelIME",
            "Typing: $count keys, middle ${sorted[kept / 2]} ms, slow (p95) ${sorted[kept * 95 / 100]} ms, " +
                "worst ${sorted[kept - 1]} ms",
        )
        count = 0
    }
}
