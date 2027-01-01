package com.sameerasw.essentials.island.service

import android.content.Context
import pl.nes0x.nesland.compatibility.CompatibilityRuntime
import android.graphics.PixelFormat
import android.graphics.Rect
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.DisplayMetrics
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner

object SharedOverlayWindow {
    enum class Layer { Island, Duo }

    private class Entry(val view: View, var rect: Rect?)

    private var wm: WindowManager? = null
    private var context: Context? = null
    private var root: FrameLayout? = null
    private var owner: OverlayLifecycleOwner? = null
    private var params: WindowManager.LayoutParams? = null
    private var focusable = false
    private var windowRect: Rect? = null
    private var softInputMode = WindowManager.LayoutParams.SOFT_INPUT_STATE_UNSPECIFIED
    private val entries = LinkedHashMap<Layer, Entry>()
    private val handler = Handler(Looper.getMainLooper())
    private var rootAddedAt = 0L
    private var verifyAttempts = 0

    private var verifyPending = false
    private val verify = Runnable {
        verifyPending = false
        verifyWindow()
    }

    /**
     * Recover only an already requested layer. Wake and configuration changes renew
     * the bounded recovery budget. Ordinary refreshes leave it untouched.
     */
    fun revalidate(resetAttempts: Boolean = false) {
        if (entries.isEmpty()) return
        val ctx = context ?: return
        if (CompatibilityRuntime.isPaused(ctx)) return
        if (root?.isAttachedToWindow == true) return
        if (resetAttempts) verifyAttempts = 0
        if (rootAlive()) return
        if (verifyAttempts < MAX_VERIFY_ATTEMPTS && !verifyPending) scheduleVerify(0L)
    }

    private fun rootAlive(): Boolean {
        val host = root ?: return false
        return host.isAttachedToWindow || SystemClock.uptimeMillis() - rootAddedAt < ADD_GRACE_MS
    }

    private fun rebuild(context: Context, wm: WindowManager): Boolean {
        // Keep desired children, layout and focus across a transient failed WindowManager.addView.
        // Destroying the physical root is not the same as unregistering the logical layer.
        dropRoot()
        if (!createWindow(context, wm)) return false
        val host = root ?: return false
        entries.forEach { (layer, entry) ->
            val index = if (layer == Layer.Island) 0 else host.childCount
            host.addView(entry.view, index, childParams(entry))
        }
        return true
    }

    private fun scheduleVerify(delay: Long = VERIFY_DELAY_MS) {
        handler.removeCallbacks(verify)
        verifyPending = handler.postDelayed(verify, delay)
    }

    private fun verifyWindow() {
        val ctx = context ?: return
        val manager = wm ?: return
        if (entries.isEmpty() || CompatibilityRuntime.isPaused(ctx)) return
        if (root?.isAttachedToWindow == true) {
            verifyAttempts = 0
            return
        }
        if (verifyAttempts >= MAX_VERIFY_ATTEMPTS) return
        verifyAttempts++
        if (!rebuild(ctx, manager) && verifyAttempts < MAX_VERIFY_ATTEMPTS) scheduleVerify()
    }

    fun attach(context: Context, wm: WindowManager, layer: Layer, view: View, rect: Rect? = null): Boolean {
        if (CompatibilityRuntime.isPaused(context)) return false
        // Never revive children belonging to a former accessibility-service connection.
        if (this.context !== context) dropWindow()
        detach(layer)
        this.context = context
        this.wm = wm
        if (!ensureWindow(context, wm)) {
            if (entries.isNotEmpty()) scheduleVerify() else dropWindow()
            return false
        }
        val host = root ?: return false
        val entry = Entry(view, rect)
        entries[layer] = entry
        val index = if (layer == Layer.Island) 0 else host.childCount
        host.addView(view, index, childParams(entry))
        return true
    }

    fun detach(layer: Layer, view: View? = null) {
        val current = entries[layer]
        if (current == null) return
        if (view != null && current.view !== view) return
        val entry = entries.remove(layer) ?: return
        try {
            root?.removeView(entry.view)
        } catch (_: Exception) {
        }
        if (entries.isEmpty()) dropWindow()
    }

    /** Logical registration may outlive a temporarily detached physical overlay. */
    fun isAttached(layer: Layer): Boolean = entries.containsKey(layer)

    fun setRect(layer: Layer, rect: Rect?) {
        val entry = entries[layer] ?: return
        if (entry.rect == rect) return
        entry.rect = rect
        applyChild(entry)
    }

    fun setWindowRect(rect: Rect?, focusable: Boolean, softInputMode: Int = WindowManager.LayoutParams.SOFT_INPUT_STATE_UNSPECIFIED) {
        windowRect = rect
        this.focusable = focusable
        this.softInputMode = softInputMode
        val lp = params ?: return
        val view = root ?: return
        applyWindowParams(lp)
        try {
            wm?.updateViewLayout(view, lp)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to update shared overlay window", e)
            revalidate()
        }
        entries.values.forEach(::applyChild)
    }

    private fun screenSize(): Pair<Int, Int> {
        val manager = wm
        if (manager != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = manager.maximumWindowMetrics.bounds
            return bounds.width() to bounds.height()
        }
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        manager?.defaultDisplay?.getRealMetrics(metrics)
        return metrics.widthPixels to metrics.heightPixels
    }

    private fun childParams(entry: Entry): FrameLayout.LayoutParams {
        val shifted = windowRect
        val rect = entry.rect
        val lp = FrameLayout.LayoutParams(0, 0)
        lp.gravity = Gravity.TOP or Gravity.START
        if (rect == null && shifted == null) {
            lp.width = FrameLayout.LayoutParams.MATCH_PARENT
            lp.height = FrameLayout.LayoutParams.MATCH_PARENT
            return lp
        }
        val screen = if (rect == null) screenSize() else null
        val target = rect ?: Rect(0, 0, screen!!.first, screen.second)
        lp.width = target.width()
        lp.height = target.height()
        lp.leftMargin = target.left - (shifted?.left ?: 0)
        lp.topMargin = target.top - (shifted?.top ?: 0)
        return lp
    }

    private fun applyChild(entry: Entry) {
        entry.view.layoutParams = childParams(entry)
    }

    private fun ensureWindow(context: Context, wm: WindowManager): Boolean =
        if (rootAlive()) true else rebuild(context, wm)

    private fun createWindow(context: Context, wm: WindowManager): Boolean {
        if (CompatibilityRuntime.isPaused(context)) return false
        val lifecycle = OverlayLifecycleOwner().also { it.onCreate() }
        val frame = FrameLayout(context).apply {
            setViewTreeLifecycleOwner(lifecycle)
            setViewTreeSavedStateRegistryOwner(lifecycle)
            setViewTreeViewModelStoreOwner(lifecycle)
            clipChildren = true
            com.sameerasw.essentials.utils.ForceInvertUtils.optOut(this)
            addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
                override fun onViewAttachedToWindow(v: View) {
                    if (root === v) {
                        verifyAttempts = 0
                        cancelVerify()
                    }
                }

                override fun onViewDetachedFromWindow(v: View) {
                    // Ignore deliberate removal and callbacks from replaced windows.
                    if (root === v && entries.isNotEmpty()) scheduleVerify()
                }
            })
        }
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            0,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        applyWindowParams(lp)
        return try {
            wm.addView(frame, lp)
            root = frame
            owner = lifecycle
            params = lp
            if (this.wm !== wm) this.wm = wm
            rootAddedAt = SystemClock.uptimeMillis()
            scheduleVerify()
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to add shared overlay window", e)
            runCatching { wm.removeViewImmediate(frame) }
            lifecycle.onDestroy()
            false
        }
    }

    private fun applyWindowParams(lp: WindowManager.LayoutParams) {
        val inert = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        var flags = WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
        if (!focusable) flags = flags or inert
        lp.flags = flags
        lp.softInputMode = softInputMode
        val shifted = windowRect
        if (shifted != null) {
            lp.width = shifted.width()
            lp.height = shifted.height()
            lp.x = shifted.left
            lp.y = shifted.top
        } else {
            lp.width = WindowManager.LayoutParams.MATCH_PARENT
            lp.height = WindowManager.LayoutParams.MATCH_PARENT
            lp.x = 0
            lp.y = 0
        }
    }

    private fun dropRoot() {
        val host = root
        // Retire this identity before removing it to prevent its detach callback from re-adding it.
        root = null
        params = null
        if (host != null) {
            runCatching { host.removeAllViews() }
            runCatching { wm?.removeViewImmediate(host) }
        }
        owner?.onDestroy()
        owner = null
    }

    private fun cancelVerify() {
        handler.removeCallbacks(verify)
        verifyPending = false
    }

    private fun dropWindow() {
        cancelVerify()
        dropRoot()
        context = null
        wm = null
        focusable = false
        windowRect = null
        softInputMode = WindowManager.LayoutParams.SOFT_INPUT_STATE_UNSPECIFIED
        verifyAttempts = 0
        entries.clear()
    }

    private const val TAG = "SharedOverlayWindow"
    private const val ADD_GRACE_MS = 600L
    private const val VERIFY_DELAY_MS = 800L
    private const val MAX_VERIFY_ATTEMPTS = 12
}
