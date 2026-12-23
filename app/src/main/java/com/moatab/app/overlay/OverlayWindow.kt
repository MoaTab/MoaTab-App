package com.moatab.app.overlay

import android.os.SystemClock
import android.window.OnBackInvokedDispatcher
import android.window.OnBackInvokedCallback
import android.view.ViewGroup
import android.view.KeyEvent
import android.view.Choreographer
import android.graphics.Color
import android.view.inputmethod.InputMethodManager
import android.view.WindowInsets
import android.os.Build
import android.webkit.WebView
import android.widget.ImageView
import android.os.Looper
import android.os.Handler
import android.graphics.Rect
import android.graphics.Canvas
import android.graphics.Bitmap
import androidx.compose.ui.platform.ViewCompositionStrategy
import android.widget.FrameLayout
import android.view.HapticFeedbackConstants
import android.content.Context
import android.annotation.SuppressLint
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ComposeView
import com.moatab.app.R

/** 다른 앱 위에 떠 있는 Compose 창 하나. 지울 때는 [remove]. */
internal class OverlayWindow(
    private val windowManager: WindowManager,
    private val view: View,
    private val owner: OverlayViewOwner,
    private val params: WindowManager.LayoutParams,
) {
    /** 키보드 때문에 옮기기 전의 (위쪽, 높이). 옮기지 않았으면 null. */
    private var beforeKeyboard: Pair<Int, Int>? = null

    /**
     * 키보드가 가리는 만큼만 창을 줄여 키보드 위에 붙이고, 키보드가 내려가면 되돌린다.
     * [onChanged] 는 옮기거나 되돌릴 때 부른다. Android 11 이상에서만 동작한다.
     */
    fun fitKeyboard(onChanged: (lifted: Boolean) -> Unit) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        // 시스템이 창을 밀지 않게 하고 직접 맞춘다.
        params.fitInsetsTypes = 0
        params.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING
        apply()
        view.setOnApplyWindowInsetsListener { target, insets ->
            val covered = insets.getInsets(WindowInsets.Type.ime()).bottom
            val before = beforeKeyboard
            if (!insets.isVisible(WindowInsets.Type.ime())) {
                if (before != null) {
                    beforeKeyboard = null
                    params.y = before.first
                    params.height = before.second
                    apply()
                    onChanged(false)
                }
            } else if (before == null && covered > 0 && target.hasWindowFocus()) {
                // 글을 쓰는 창만 맞춘다. 다른 창은 그 자리에 두고 키보드 뒤에 남는다.
                val at = IntArray(2)
                target.getLocationOnScreen(at)
                val areaTop = windowManager.currentWindowMetrics.windowInsets
                    .getInsets(WindowInsets.Type.statusBars()).top
                val (top, height) = keyboardFit(at[1], target.height, at[1] + target.height - covered, areaTop)
                beforeKeyboard = params.y to params.height
                params.y = top
                params.height = height
                apply()
                onChanged(true)
            }
            target.onApplyWindowInsets(insets)
        }
    }

    /** 위치·크기를 바꾼다. */
    fun update(rect: WindowRect) {
        beforeKeyboard = null
        params.x = rect.x
        params.y = rect.y
        params.width = rect.width
        params.height = rect.height
        apply()
    }

    /**
     * 누른 창이 포커스를 갖게 한다. 화면 분할처럼, 다른 곳을 누르면 포커스를 내놓아 뒤로 가기와 글쇠가
     * 그쪽으로 간다. 포커스를 가진 동안의 뒤로 가기는 웹 페이지에서 한 단계 뒤로 간다.
     */
    fun followFocus() {
        val frame = view as? TouchReportFrame ?: return
        params.flags = params.flags or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
        frame.onFocus = ::setFocusable
        apply()
        // Android 16 부터는 뒤로 가기가 키로 오지 않아 콜백으로 받는다. 창을 다시 붙일 때마다 새로 등록한다.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val back = OnBackInvokedCallback { frame.goBack() }
            fun register() {
                frame.findOnBackInvokedDispatcher()
                    ?.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, back)
            }
            frame.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
                override fun onViewAttachedToWindow(v: View) = register()
                override fun onViewDetachedFromWindow(v: View) = Unit
            })
            if (frame.isAttachedToWindow) register()
        }
    }

    private fun setFocusable(focusable: Boolean) {
        val flags = if (focusable) {
            params.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()
        } else {
            params.flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        }
        if (flags == params.flags) return
        params.flags = flags
        apply()
    }

    /** 이 창을 누를 때마다 부른다. */
    var onPressed: (() -> Unit)? = null

    /** 이 창을 만지고 손을 뗄 때마다 부른다. */
    var onTouched: (() -> Unit)? = null

    /** 화면에서 차지하는 자리. 감춰져 있으면 null. */
    private fun bounds(): Rect? {
        if (view.visibility != View.VISIBLE || !view.isAttachedToWindow || view.width == 0 || view.height == 0) return null
        val at = IntArray(2)
        view.getLocationOnScreen(at)
        return Rect(at[0], at[1], at[0] + view.width, at[1] + view.height)
    }

    /** 두 창이 화면에서 겹치는지. */
    fun overlaps(other: OverlayWindow): Boolean {
        val mine = bounds() ?: return false
        return other.bounds()?.let { Rect.intersects(mine, it) } ?: false
    }

    /** 앞에 대신 보이는 임시 창과, 거기 담은 그림. */
    private var ghost: ImageView? = null
    private var picture: Bitmap? = null
    private var drawnAt = 0L

    /** 임시 창을 새로 쓸 때마다 올린다. 먼저 잡아 둔 지우기가 뒤에 쓰는 것을 지우지 않게 한다. */
    private var ghostUse = 0

    /** 지금 모습을 그대로 담은 임시 창을 맨 위에 띄운다. 이미 있으면 그대로 쓴다. */
    private fun showGhost() {
        ghostUse++
        if (ghost != null || bounds() == null) return
        runCatching {
            // 크기가 바뀌는 동안 그림이 늘어나 보이지 않게 왼쪽 위에 그대로 둔다.
            val image = ImageView(view.context).apply { scaleType = ImageView.ScaleType.MATRIX }
            drawInto(image)
            windowManager.addView(image, ghostParams())
            ghost = image
        }
    }

    /** 임시 창의 그림과 자리를 지금 창에 맞춘다. */
    private fun refreshGhost() {
        val image = ghost ?: return
        image.visibility = view.visibility
        if (view.visibility != View.VISIBLE || view.width == 0 || view.height == 0) return
        runCatching {
            drawInto(image)
            val now = image.layoutParams as WindowManager.LayoutParams
            if (now.x != params.x || now.y != params.y || now.width != params.width || now.height != params.height) {
                windowManager.updateViewLayout(image, ghostParams())
            }
        }
    }

    private fun drawInto(image: ImageView) {
        var bitmap = picture
        val resized = bitmap == null || bitmap.width != view.width || bitmap.height != view.height
        // 끌어 크기를 바꾸는 동안 매번 새로 그리면 버벅이므로 띄엄띄엄 그린다.
        if (resized && bitmap != null && SystemClock.uptimeMillis() - drawnAt < RESIZE_DRAW_MS) return
        drawnAt = SystemClock.uptimeMillis()
        if (bitmap == null || resized) {
            bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            picture = bitmap
            image.setImageBitmap(bitmap)
        }
        bitmap.eraseColor(Color.TRANSPARENT)
        view.draw(Canvas(bitmap))
        image.invalidate()
    }

    /**
     * 임시 창은 포커스를 받지 않는다. 터치를 안 받게 하면 Android 12+ 가 흐리게 그리므로 그대로 둔다.
     * 누르고 있던 손짓은 임시 창이 덮어도 원래 창이 계속 받는다.
     */
    private fun ghostParams() = WindowManager.LayoutParams().also {
        it.copyFrom(params)
        it.flags = it.flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        it.alpha = 1f
    }

    private fun hideGhost() {
        val image = ghost ?: return
        ghost = null
        picture = null
        try {
            windowManager.removeViewImmediate(image)
        } catch (_: IllegalArgumentException) {
            // 이미 지워진 창이다.
        }
    }

    /** 나타나고 사라지는 효과를 끈다. 다시 붙이기 전에 불러야 떼는 것도 바로 된다. */
    private fun stopAnimating() {
        if (params.windowAnimations == R.style.Animation_MoaTab_Instant) return
        params.windowAnimations = R.style.Animation_MoaTab_Instant
        apply()
    }

    private fun reattach() {
        try {
            windowManager.removeViewImmediate(view)
            // 새로 붙은 창은 웹 페이지를 다시 그리기 전까지 비어 보이므로 투명하게 두고, 그동안 아래의 임시 창이 보인다.
            params.alpha = 0f
            windowManager.addView(view, params)
        } catch (_: IllegalArgumentException) {
            // 이미 지워진 창이다.
            return
        }
        view.postDelayed({
            params.alpha = 1f
            apply()
        }, REDRAW_MS)
        view.postDelayed({ showKeyboardIfTyping() }, REFOCUS_MS)
    }

    /**
     * 키보드는 맨 위의 창에만 뜬다. 뒤에 있던 창의 입력창을 누른 것이면 올라온 뒤에야 띄울 수 있다.
     * 창을 옮겨 붙이며 끊긴 입력 연결은 포커스를 다시 줘서 잇는다.
     */
    private fun showKeyboardIfTyping() {
        val web = view.findFocus() as? WebView ?: return
        web.evaluateJavascript(EDITING_SCRIPT) { editing ->
            if (editing != "true" || !view.hasWindowFocus()) return@evaluateJavascript
            val keyboard = view.context.getSystemService(InputMethodManager::class.java)
            web.clearFocus()
            web.requestFocus()
            keyboard.restartInput(web)
            web.postDelayed({ keyboard.showSoftInput(web, 0) }, REFOCUS_MS)
        }
    }

    /** 짧은 진동 한 번. */
    fun tick() {
        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }

    /** 지금 그려진 창 너비(px). */
    val width: Int get() = view.width

    /** 지금 그려진 창 높이(px). */
    val height: Int get() = view.height

    /** 붙는 가장자리(gravity)와 거기서 떨어진 거리를 바꾼다. */
    fun place(gravity: Int, x: Int, y: Int) {
        params.gravity = gravity
        params.x = x
        params.y = y
        apply()
    }

    /** 창이 스스로 보이려 하는지. [setAllHidden] 으로 잠시 감춘 것은 여기에 남기지 않는다. */
    private var shown = true

    /** 창을 감추거나 다시 보인다. 감춘 창은 터치도 받지 않는다. 웹뷰는 지우지 않고 그대로 둔다. */
    fun setVisible(visible: Boolean) {
        shown = visible
        applyVisibility()
    }

    /** 다른 이유로 잠깐 가린 창인지. [setVisible] 이 정한 값은 그대로 둔다. */
    private var covered = false

    fun setCovered(value: Boolean) {
        covered = value
        applyVisibility()
    }

    private fun applyVisibility() {
        val visible = shown && !covered && !allHidden
        view.visibility = if (visible) android.view.View.VISIBLE else android.view.View.GONE
        params.flags = if (visible) {
            params.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
        } else {
            params.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        }
        apply()
    }

    private fun apply() {
        try {
            windowManager.updateViewLayout(view, params)
        } catch (_: IllegalArgumentException) {
            // 이미 지워진 창이다.
        }
    }

    fun remove() {
        live -= this
        following -= this
        hideGhost()
        try {
            windowManager.removeViewImmediate(view)
        } catch (_: IllegalArgumentException) {
            // 이미 지워진 창이다.
        }
        owner.destroy()
    }

    /** 창은 모두 메인 스레드에서만 만들고 바꾼다. */
    companion object {
        private val live = mutableSetOf<OverlayWindow>()
        private var allHidden = false

        /** 앱의 전면 광고를 가리지 않게 모든 창을 잠시 감춘다. 되돌리면 저마다의 상태로 돌아온다. */
        fun setAllHidden(hidden: Boolean) {
            allHidden = hidden
            live.forEach { it.applyVisibility() }
        }

        /** 누르고 있는 동안 임시 창이 따라가야 하는 창들. */
        private val following = mutableSetOf<OverlayWindow>()

        private val followFrame = object : Choreographer.FrameCallback {
            override fun doFrame(frameTimeNanos: Long) {
                following.forEach { it.refreshGhost() }
                if (following.isNotEmpty()) Choreographer.getInstance().postFrameCallback(this)
            }
        }

        /**
         * [windows] 를 적힌 순서대로 앞에 보이게 한다(뒤에 적은 것이 더 위). 누르고 있는 창은 옮겨 붙일 수 없어
         * 임시 창으로 대신 보이고, 손을 떼면 [raise] 나 [settle] 을 부른다.
         */
        fun lift(windows: List<OverlayWindow>) {
            windows.forEach {
                it.stopAnimating()
                it.showGhost()
            }
            val idle = following.isEmpty()
            following += windows
            if (idle) Choreographer.getInstance().postFrameCallback(followFrame)
        }

        /** 올릴 필요가 없었던 창들의 임시 창을 지운다. */
        fun settle(windows: List<OverlayWindow>) {
            following -= windows.toSet()
            windows.forEach { it.hideGhost() }
        }

        /**
         * [windows] 를 적힌 순서대로 다른 창들 위로 올린다. 창을 다시 붙이지만 안의 화면(웹 페이지)은 그대로다.
         * 깜빡이지 않게 옮기는 동안은 같은 그림의 임시 창이 자리를 지킨다.
         */
        fun raise(windows: List<OverlayWindow>) {
            following -= windows.toSet()
            windows.forEach {
                it.stopAnimating()
                it.showGhost()
                it.refreshGhost()
            }
            val uses = windows.map { it to it.ghostUse }
            val main = Handler(Looper.getMainLooper())
            // 임시 창이 화면에 그려진 뒤에 옮기고, 옮긴 창이 그려진 뒤에 임시 창을 지운다.
            main.postDelayed({
                windows.filter { it in live }.forEach { it.reattach() }
                main.postDelayed({
                    uses.forEach { (window, use) -> if (window.ghostUse == use) window.hideGhost() }
                }, REDRAW_MS + OVERLAP_MS)
            }, RAISE_DRAW_MS)
        }

        /** 다시 붙인 창의 웹 페이지가 다시 그려지기까지 넉넉한 시간. 그동안 임시 창이 보인다. */
        private const val REDRAW_MS = 300L

        /** 다시 붙인 창이 보이게 한 뒤 임시 창을 지우기까지 겹쳐 두는 시간. */
        private const val OVERLAP_MS = 160L

        private const val RESIZE_DRAW_MS = 120L

        /** 임시 창이 처음 그려지기까지 넉넉한 시간. */
        private const val RAISE_DRAW_MS = 64L

        /** 웹 페이지에서 글을 쓰는 칸에 커서가 있는지. */
        private const val EDITING_SCRIPT = "(function(){var e=document.activeElement;return !!e&&" +
            "(e.isContentEditable||e.tagName==='TEXTAREA'||(e.tagName==='INPUT'&&" +
            "!/^(button|submit|checkbox|radio|range|file|image|reset|color)$/i.test(e.type)))})()"

        /** 다시 붙인 창이 포커스를 받고 입력이 이어지기까지의 시간. */
        private const val REFOCUS_MS = 250L

        fun track(window: OverlayWindow) {
            live += window
            if (allHidden) window.applyVisibility()
        }
    }
}

/**
 * [params] 모양으로 오버레이 창을 만들고 [body] 를 그린다. 오버레이 권한이 있어야 한다.
 * [onVerticalDrag] 는 창을 위아래로 끈 거리. 끄는 동안 창도 움직이므로 화면 좌표로 잰다.
 * [windowDrag] 를 주면 안의 버튼을 누를 수 있으면서 창을 끌 수도 있다.
 */
@SuppressLint("ClickableViewAccessibility")
internal fun Context.addOverlayWindow(
    params: WindowManager.LayoutParams,
    onVerticalDrag: ((dy: Int) -> Unit)? = null,
    windowDrag: WindowDragListener? = null,
    body: @Composable () -> Unit,
): OverlayWindow {
    val windowManager = getSystemService(WindowManager::class.java)
    val owner = OverlayViewOwner()
    val content = ComposeView(this).apply {
        // 순서를 바꾸느라 잠시 떼어도 화면(웹 페이지)을 버리지 않는다. 아래의 재구성기와 함께여야 한다.
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        setContent(body)
        if (onVerticalDrag != null) setOnTouchListener(VerticalDragListener(onVerticalDrag))
    }
    val inner = if (windowDrag != null) DraggableFrame(this, windowDrag).apply { addView(content) } else content
    var window: OverlayWindow? = null
    val view = TouchReportFrame(
        this,
        onPress = { window?.onPressed?.invoke() },
        onRelease = { window?.onTouched?.invoke() },
    ).apply { addView(inner) }
    // 창의 맨 위 뷰에 달아야 Compose가 소유자를 찾는다.
    owner.attachTo(view)
    content.setParentCompositionContext(owner.recomposer)
    owner.resume()
    windowManager.addView(view, params)
    return OverlayWindow(windowManager, view, owner, params).also {
        window = it
        OverlayWindow.track(it)
    }
}

/** 창 안을 누르고 뗀 것을 알려 준다. 터치는 그대로 안으로 보낸다. */
@SuppressLint("ViewConstructor")
private class TouchReportFrame(
    context: Context,
    private val onPress: () -> Unit,
    private val onRelease: () -> Unit,
) : FrameLayout(context) {
    /** 이 창을 눌렀거나(true) 다른 곳을 눌렀을 때(false) 부른다. */
    var onFocus: ((Boolean) -> Unit)? = null

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_BACK && findWebView(this)?.canGoBack() == true) {
            if (event.action == KeyEvent.ACTION_UP && !event.isCanceled) goBack()
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    /** 안의 웹 페이지를 한 단계 뒤로 보낸다. 갈 곳이 없으면 아무것도 하지 않는다. */
    fun goBack() {
        findWebView(this)?.takeIf { it.canGoBack() }?.goBack()
    }

    private fun findWebView(from: View): WebView? = when (from) {
        is WebView -> from
        is ViewGroup -> (0 until from.childCount).firstNotNullOfOrNull { findWebView(from.getChildAt(it)) }
        else -> null
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_OUTSIDE) {
            onFocus?.invoke(false)
            return true
        }
        if (event.actionMasked == MotionEvent.ACTION_DOWN) onFocus?.invoke(true)
        val handled = super.dispatchTouchEvent(event)
        if (event.actionMasked == MotionEvent.ACTION_DOWN) onPress()
        // 누르는 중에 창을 옮겨 붙이면 그 터치가 끊기므로 손을 뗀 다음에 알린다.
        if (event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL) post { onRelease() }
        return handled
    }
}

/** 손가락의 화면 좌표로 위아래 이동량을 알려 준다. */
private class VerticalDragListener(private val onDrag: (dy: Int) -> Unit) : View.OnTouchListener {
    private var lastY = 0f

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouch(view: View, event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> lastY = event.rawY
            MotionEvent.ACTION_MOVE -> {
                val dy = (event.rawY - lastY).toInt()
                if (dy != 0) {
                    lastY += dy
                    onDrag(dy)
                }
            }
        }
        return true
    }
}
