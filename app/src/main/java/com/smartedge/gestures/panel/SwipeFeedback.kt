package com.smartedge.gestures.panel

import android.content.Context
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.ImageView
import android.widget.TextView
import com.smartedge.gestures.R
import kotlin.math.atan2
import kotlin.math.hypot

/**
 * Round arrow bubble that follows the finger while an edge handle is being swiped and points in the swipe
 * direction; after release the action name is shown briefly. Always shown, whatever "show indicator" says.
 */
class SwipeFeedback(private val ctx: Context, private val wm: WindowManager) {
    private val handler = Handler(Looper.getMainLooper())
    private var bubble: ImageView? = null
    private var label: TextView? = null
    private var lp: WindowManager.LayoutParams? = null
    private var lastX = 0f
    private var lastY = 0f

    private fun dp(v: Float) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, ctx.resources.displayMetrics).toInt()
    private val size get() = dp(50f)

    private fun params(w: Int, h: Int) = WindowManager.LayoutParams(
        w, h, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT
    ).apply { gravity = Gravity.TOP or Gravity.LEFT }

    fun move(x: Float, y: Float, dx: Float, dy: Float) {
        if (hypot(dx, dy) < dp(8f)) return
        lastX = x; lastY = y
        if (bubble == null) {
            val v = ImageView(ctx).apply {
                setImageResource(R.drawable.ic_arrow); setColorFilter(0xFF1B1F2A.toInt())
                setPadding(dp(12f), dp(12f), dp(12f), dp(12f))
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL; setColor(0xF2EEF2F1.toInt()); setStroke(dp(1f), 0x33000000)
                }
                scaleX = 0.5f; scaleY = 0.5f; alpha = 0f
            }
            val p = params(size, size)
            try { wm.addView(v, p) } catch (_: Throwable) { return }
            bubble = v; lp = p
            v.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(120).start()
        }
        val v = bubble ?: return
        val p = lp ?: return
        val sw = ctx.resources.displayMetrics.widthPixels
        p.x = (x - size / 2f).toInt().coerceIn(0, sw - size)
        p.y = (y - size / 2f).toInt()
        v.rotation = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
        try { wm.updateViewLayout(v, p) } catch (_: Throwable) {}
    }

    /** [text] = name of the action that was triggered (null: gesture not recognised, nothing is shown). */
    fun end(text: String?, left: Boolean) {
        bubble?.let { try { wm.removeView(it) } catch (_: Throwable) {} }
        bubble = null; lp = null
        if (text.isNullOrBlank()) return
        label?.let { try { wm.removeView(it) } catch (_: Throwable) {} }
        val t = TextView(ctx).apply {
            this.text = text; setTextColor(0xFF14665A.toInt()); setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setPadding(dp(14f), dp(9f), dp(14f), dp(9f)); maxLines = 1
            background = GradientDrawable().apply { setColor(0xF2EEF2F1.toInt()); cornerRadius = dp(22f).toFloat(); setStroke(dp(1f), 0x33000000) }
        }
        val p = params(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            gravity = Gravity.TOP or (if (left) Gravity.LEFT else Gravity.RIGHT)
            x = dp(8f); y = (lastY - dp(20f)).toInt().coerceAtLeast(0)
        }
        try { wm.addView(t, p); label = t } catch (_: Throwable) { return }
        handler.postDelayed({ label?.let { try { wm.removeView(it) } catch (_: Throwable) {} }; label = null }, 1000)
    }

    fun clear() {
        handler.removeCallbacksAndMessages(null)
        bubble?.let { try { wm.removeView(it) } catch (_: Throwable) {} }
        label?.let { try { wm.removeView(it) } catch (_: Throwable) {} }
        bubble = null; label = null
    }
}
