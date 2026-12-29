package com.moatab.app.overlay

import android.os.Looper
import android.os.Handler
import android.os.SystemClock
import kotlin.math.hypot
import com.moatab.app.MainActivity
import com.moatab.app.data.settings.DEFAULT_BAR_TRANSPARENCY
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.Density
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.CompositionLocalProvider
import kotlin.math.abs
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.graphics.Point
import android.net.Uri
import android.os.Build
import android.view.Gravity
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.AndroidUiDispatcher
import androidx.compose.ui.unit.IntOffset
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.moatab.app.R
import com.moatab.app.data.TaskRepository
import com.moatab.app.data.local.OverlayDisplay
import com.moatab.app.data.local.TaskType
import com.moatab.app.data.local.TaskWebViewEntity
import com.moatab.app.data.local.TaskWithWebViews
import com.moatab.app.data.settings.QuickBarSide
import com.moatab.app.billing.PremiumRepository
import com.moatab.app.data.settings.SettingsRepository
import com.moatab.app.split.SplitScreenService
import com.moatab.app.split.needsDividerDrag
import com.moatab.app.ui.theme.MoaTabTheme
import com.moatab.app.ui.theme.Radii
import com.moatab.app.ui.theme.Sizes
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * 오버레이 창(퀵 작업 바 등)을 유지하는 포그라운드 서비스.
 * 퀵 작업 바와 웹뷰 창을 띄우고, 화면 분할 작업은 두 앱을 나란히 열어 실행한다.
 */
@AndroidEntryPoint
class OverlayService : LifecycleService() {

    @Inject lateinit var taskRepository: TaskRepository

    @Inject lateinit var settings: SettingsRepository
    @Inject lateinit var premiumRepository: PremiumRepository

    private val quickTasks = MutableStateFlow<List<TaskWithWebViews>>(emptyList())
    private val runningTaskIds = MutableStateFlow<Set<Long>>(emptySet())

    /** 지금 띄워 둔 화면 분할 작업. 끝난 것을 알 수 있게 접근성 서비스가 켜져 있을 때만 표시한다. */
    private val activeSplitId = MutableStateFlow<Long?>(null)

    /** 분할을 띄우기 전에 보던 앱. 분할을 끄면 여기로 돌아간다. */
    private var beforeSplit: String? = null
    private val collapsed = MutableStateFlow(false)

    /** 퀵 바의 목록이 넘쳐 안에서 넘길 수 있는지. */
    private var barScrollable = false

    /** 설정에서 고른 퀵 바의 크기 배율과 투명도. */
    private val barScale = MutableStateFlow(1f)
    private val desktopMode = mutableStateOf(false)
    private val adBlock = mutableStateOf(false)
    private val keepMedia = mutableStateOf(true)
    private val barTransparency = MutableStateFlow(DEFAULT_BAR_TRANSPARENCY)
    private val barSide = MutableStateFlow(QuickBarSide.RIGHT)

    private var quickBar: OverlayWindow? = null

    /** 퀵 바의 세로 위치([SettingsRepository.quickBarOffset]). */
    private var barOffset = 0f

    /** 붙은 가장자리에서 안쪽으로 떨어진 거리(px). 끄는 동안과 붙는 동안에만 0이 아니다. */
    private var barInward = 0

    /** 퀵 바가 가장자리에서 떨어진 정도(0..1). 거리에 따라 접힌 손잡이가 반원에서 원으로 바뀐다. */
    private val barLift = MutableStateFlow(0f)
    private var snapJob: Job? = null

    /** 실행 중인 웹뷰 작업의 창들. 작업 id → (웹뷰 id → 창 묶음). */
    private val webViewWindows = mutableMapOf<Long, MutableMap<Long, WebViewWindows>>()

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        lifecycleScope.launch {
            combine(settings.quickBarSide, settings.quickBarOffset, ::Pair).collect { (side, offset) ->
                barSide.value = side
                barOffset = offset
                placeQuickBar()
            }
        }
        lifecycleScope.launch { settings.desktopMode.collect { desktopMode.value = it } }
        lifecycleScope.launch { settings.keepMedia.collect { keepMedia.value = it } }
        lifecycleScope.launch {
            combine(premiumRepository.premium, settings.adBlock) { premium, on -> premium && on }.collect { adBlock.value = it }
        }
        lifecycleScope.launch { settings.quickBarScale.collect { barScale.value = it } }
        lifecycleScope.launch { settings.quickBarTransparency.collect { barTransparency.value = it } }
        lifecycleScope.launch {
            taskRepository.observeTasks().collect { all ->
                quickTasks.value = all.filter { it.task.quickSlot != null }.sortedBy { it.task.quickSlot }
                // 지워진 작업이 실행 중으로 남지 않게 한다.
                val existing = all.map { it.task.id }.toSet()
                runningTaskIds.update { it.intersect(existing) }
                activeSplitId.update { id -> id?.takeIf { it in existing } }
                webViewWindows.keys.filter { it !in existing }.forEach(::closeTask)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        // startForegroundService 후 5초 안에 불러야 해서 권한 확인보다 먼저 한다.
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            buildNotification(),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
        )

        if (!OverlayPermission.isGranted(this)) {
            // 그 사이 권한이 회수됐다. 켜짐 상태를 되돌리고 멈춘다.
            lifecycleScope.launch { settings.setOverlayEnabled(false) }
            stopSelf()
            return START_NOT_STICKY
        }

        // 서비스가 뜨기 전에(시스템이 되살리거나 부팅 직후) 앱이 꺼짐으로 맞췄을 수 있어 켜짐으로 남긴다.
        lifecycleScope.launch { settings.setOverlayEnabled(true) }

        if (quickBar == null) quickBar = showQuickBar()
        val taskId = intent?.getLongExtra(EXTRA_RUN_TASK, 0L) ?: 0L
        if (taskId != 0L) runTask(taskId)
        return START_STICKY
    }

    override fun onDestroy() {
        isRunning = false
        webViewWindows.keys.toList().forEach(::closeTask)
        snapJob?.cancel()
        hideRemoveTarget()
        quickBar?.remove()
        quickBar = null
        super.onDestroy()
    }

    private fun showQuickBar(): OverlayWindow {
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            // 포커스를 가져가지 않고, 바 바깥을 누르면 아래 앱이 받는다.
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = barSide.value.gravity()
            y = (barOffset * screenAndUsableArea().second.height).roundToInt()
            disableMoveAnimation()
        }

        return addOverlayWindow(params, windowDrag = quickBarDrag) {
            MoaTabTheme {
                val tasks by quickTasks.collectAsState()
                val running by runningTaskIds.collectAsState()
                val split by activeSplitId.collectAsState()
                val isCollapsed by collapsed.collectAsState()
                val side by barSide.collectAsState()
                val lift by barLift.collectAsState()
                val scale by barScale.collectAsState()
                val transparency by barTransparency.collectAsState()
                val density = LocalDensity.current
                // 접힌 손잡이는 밀도를 배율만큼 바꿔 통째로 키우고 줄인다. 펼친 바는 칸과 글자의 하한이 있어 QuickBar 가 배율을 직접 쓴다.
                val barDensity = if (isCollapsed) density.density * scale else density.density
                CompositionLocalProvider(LocalDensity provides Density(barDensity, density.fontScale)) {
                QuickBar(
                    modifier = Modifier.alpha(1f - transparency),
                    scale = scale,
                    side = side,
                    lift = lift,
                    tasks = tasks,
                    runningTaskIds = running + listOfNotNull(split),
                    collapsed = isCollapsed,
                    onScrollableChange = { barScrollable = it },
                    onToggleCollapsed = { collapsed.update { !it } },
                    onTaskClick = ::onQuickTaskClick,
                )
                }
            }
        }
    }

    private fun placeQuickBar() {
        quickBar?.place(barSide.value.gravity(), barInward, (barOffset * screenAndUsableArea().second.height).roundToInt())
    }

    /**
     * 퀵 바를 끌면 손가락을 따라오고, 놓으면 가까운 쪽 가장자리로 미끄러져 붙는다. 높이와 방향은 저장한다.
     * 안쪽으로 끌면 끈 만큼 바로 떨어지고, [liftDistance] 만큼 떨어지는 동안 손잡이 모양이 따라 바뀐다.
     */
    /** 퀵 바를 끄는 동안 뜨는 끄기 영역과, 손가락이 그 위에 있는지. */
    private var removeTarget: OverlayWindow? = null
    private val removeArmed = MutableStateFlow(false)

    private fun showRemoveTarget(
        label: Int = R.string.overlay_remove,
        armedLabel: Int = R.string.overlay_remove_armed,
    ) {
        removeArmed.value = false
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            y = (REMOVE_MARGIN_DP * resources.displayMetrics.density).roundToInt()
        }
        removeTarget = addOverlayWindow(params) {
            MoaTabTheme {
                val armed by removeArmed.collectAsState()
                RemoveTarget(armed, label, armedLabel)
            }
        }
    }

    private fun hideRemoveTarget() {
        removeTarget?.remove()
        removeTarget = null
    }

    /** 오버레이를 끈다. 앱의 전원 버튼을 끈 것과 같다. */
    private fun turnOff() {
        quickBar?.setVisible(false)
        toast(getString(R.string.overlay_removed))
        lifecycleScope.launch {
            settings.setOverlayEnabled(false)
            stopSelf()
        }
    }

    private fun overRemoveTarget(rawX: Float, rawY: Float): Boolean {
        val area = screenAndUsableArea().second
        val density = resources.displayMetrics.density
        val centerX = area.x + area.width / 2f
        val centerY = area.y + area.height - (REMOVE_MARGIN_DP + REMOVE_WINDOW_DP / 2f) * density
        return hypot(rawX - centerX, rawY - centerY) <= REMOVE_REACH_DP * density
    }

    private val quickBarDrag = object : WindowDragListener {
        private var startInward = 0
        private var startY = 0
        private var y = 0

        private fun clamp(value: Int): Int =
            clampBarOffset(value, screenAndUsableArea().second.height, quickBar?.height ?: 0)

        private var grabX = 0f
        private var grabY = 0f

        override fun onGrab(x: Float, y: Float) {
            grabX = x
            grabY = y
        }

        // 바 안의 목록을 넘길 수 있을 때 위아래로 미는 손짓은 목록에 맡긴다. 바는 옆으로 끌어 옮긴다.
        override fun canStart(dx: Float, dy: Float) = !barScrollable || abs(dx) > abs(dy)

        override fun onPointer(rawX: Float, rawY: Float) {
            val armed = overRemoveTarget(rawX, rawY)
            if (armed != removeArmed.value) {
                removeArmed.value = armed
                if (armed) quickBar?.tick()
            }
        }

        override fun onStart() {
            showRemoveTarget()
            snapJob?.cancel()
            startInward = barInward
            startY = clamp((barOffset * screenAndUsableArea().second.height).roundToInt())
            y = startY
        }

        override fun onDrag(dx: Int, dy: Int) {
            val area = screenAndUsableArea().second
            // 붙은 가장자리에서 안쪽으로 떨어진 거리.
            val inward = startInward + if (barSide.value == QuickBarSide.RIGHT) -dx else dx
            // 접힌 손잡이는 떨어지는 만큼 원의 가운데가 손가락 밑으로 온다.
            val density = resources.displayMetrics.density
            // 접힌 손잡이는 설정한 배율만큼 크다.
            val handleDensity = density * barScale.value
            val handleW = HandleClosedWidth.value * handleDensity
            val handleH = HandleHeight.value * handleDensity
                        val pull = if (collapsed.value) (inward / (LIFT_DISTANCE_DP * density)).coerceIn(0f, 1f) else 0f
            val fromEdge = if (barSide.value == QuickBarSide.RIGHT) handleW - grabX else grabX
            val x = inward - ((HandleLiftedSize.value * handleDensity / 2f - fromEdge) * pull).roundToInt()
            moveBarInward(x.coerceIn(0, (area.width - (quickBar?.width ?: 0)).coerceAtLeast(0)))
            y = clamp(startY + dy + ((grabY - handleH / 2f) * pull).roundToInt())
            barOffset = y.toFloat() / area.height
            placeQuickBar()
        }

        override fun onEnd(rawX: Float) {
            val armed = removeArmed.value
            hideRemoveTarget()
            // 끄기 영역에 놓았으면 바의 자리는 저장하지 않는다.
            if (armed) return turnOff()
            val (screen, area) = screenAndUsableArea()
            val side = if (rawX < screen.width / 2f) QuickBarSide.LEFT else QuickBarSide.RIGHT
            if (side != barSide.value) {
                // 같은 자리를 반대쪽 가장자리에서 잰 거리로 바꾼다.
                barInward = (area.width - barInward - (quickBar?.width ?: 0)).coerceAtLeast(0)
                barSide.value = side
                placeQuickBar()
            }
            snapToEdge()
            val offset = barOffset
            lifecycleScope.launch { settings.setQuickBarPosition(side, offset) }
        }
    }

    private fun moveBarInward(inward: Int) {
        barInward = inward
        barLift.value = (inward / (LIFT_DISTANCE_DP * resources.displayMetrics.density)).coerceIn(0f, 1f)
    }

    /** 떠 있는 바를 용수철처럼 가장자리로 당긴다. 모양은 남은 거리를 따라 돌아온다. */
    private fun snapToEdge() {
        snapJob?.cancel()
        snapJob = lifecycleScope.launch(AndroidUiDispatcher.Main) {
            animate(
                initialValue = barInward.toFloat(),
                targetValue = 0f,
                animationSpec = spring(dampingRatio = SNAP_DAMPING, stiffness = Spring.StiffnessMediumLow),
            ) { value, _ ->
                moveBarInward(value.roundToInt().coerceAtLeast(0))
                placeQuickBar()
            }
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        placeQuickBar()
    }

    /**
     * 웹뷰 작업은 URL마다 오버레이 창을 띄우고, 이미 실행 중이면 창을 모두 닫는다.
     * 화면 분할 작업도 같아서, 띄워 둔 것을 다시 누르면 내린다([stopSplit]).
     */
    private fun onQuickTaskClick(item: TaskWithWebViews) {
        if (item.task.type == TaskType.SPLIT) {
            if (activeSplitId.value == item.task.id) stopSplit(item) else launchSplit(item)
            return
        }
        val id = item.task.id
        val running = id in runningTaskIds.value
        if (running) closeTask(id) else openTask(item)
        runningTaskIds.update { if (running) it - id else it + id }
    }

    /** 앱의 작업 목록에서 고른 작업을 실행한다. 이미 떠 있는 웹뷰 작업은 그대로 둔다. */
    private fun runTask(taskId: Long) {
        lifecycleScope.launch {
            val item = taskRepository.observeTasks().first().firstOrNull { it.task.id == taskId } ?: return@launch
            when {
                item.task.type == TaskType.SPLIT -> launchSplit(item)
                item.task.id !in runningTaskIds.value -> onQuickTaskClick(item)
            }
        }
    }

    private var splitJob: Job? = null
    private val isSamsung = Build.MANUFACTURER.equals("samsung", ignoreCase = true)

    /**
     * 화면 분할 작업 실행. 시스템은 늘 반반으로 나누므로, 켜진 뒤에 분할선을 끌어 저장한 비율로 맞춘다.
     * 오버레이 권한이 있어서 서비스에서도 액티비티를 열 수 있다.
     */
    private fun launchSplit(item: TaskWithWebViews) {
        if (SplitScreenService.isRequired && !SplitScreenService.isEnabled) {
            startActivity(MainActivity.splitGuideIntent(this))
            return
        }
        val top = item.task.splitTopPackage?.let(::launchIntentFor)
        val bottom = item.task.splitBottomPackage?.let(::launchIntentFor)
        if (top == null || bottom == null) {
            val missing = if (top == null) item.task.splitTopLabel else item.task.splitBottomLabel
            toast(getString(R.string.split_app_not_found, missing.orEmpty()))
            return
        }
        splitJob?.cancel()
        // 분할에서 다른 분할로 바꾸면 처음 보던 앱을 그대로 둔다.
        if (activeSplitId.value == null) beforeSplit = SplitScreenService.lastApp
        activeSplitId.value = item.task.id.takeIf { SplitScreenService.isEnabled }
        splitJob = lifecycleScope.launch {
            val launched = if (SplitScreenService.isRequired) {
                launchSplitWithToggle(top, bottom)
            } else {
                launchSplitAdjacent(top, bottom)
                true
            }
            if (!launched) {
                activeSplitId.value = null
                return@launch
            }
            applySplitRatio(item.task.splitRatio)
            // 홈이나 다른 앱이 앞에 오면 분할은 끝난 것이다.
            val pair = setOf(top.component?.packageName, bottom.component?.packageName)
            SplitScreenService.appScreens.first { it !in pair }
            activeSplitId.value = null
        }
    }

    /**
     * 띄워 둔 분할을 내리고 그 전에 보던 곳으로 돌아간다. 분할을 닫는 API 가 없어서,
     * 홈으로 나가 두 앱을 내린 뒤 보던 앱을 다시 앞에 연다.
     */
    private fun stopSplit(item: TaskWithWebViews) {
        splitJob?.cancel()
        activeSplitId.value = null
        val back = beforeSplit?.takeUnless {
            it == SplitScreenService.homePackage(this) ||
                it == item.task.splitTopPackage || it == item.task.splitBottomPackage
        }
        startActivity(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        val intent = back?.let(::launchIntentFor) ?: return
        splitJob = lifecycleScope.launch {
            // 홈으로 나가는 전환이 끝나기 전에 열면 홈에 덮인다.
            delay(SPLIT_CLOSE_DELAY_MS)
            startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    /** 분할이 켜지기를 기다렸다가 분할선을 옮긴다. 접근성 서비스가 꺼져 있으면 반반으로 두고 안내한다. */
    private suspend fun applySplitRatio(ratio: Float?) {
        if (ratio == null || !needsDividerDrag(ratio)) return
        if (!SplitScreenService.isEnabled) {
            toast(getString(R.string.split_ratio_need_service))
            return
        }
        delay(SPLIT_SETTLE_MS)
        val screen = screenAndUsableArea().first
        // 분할선이 아직 준비되지 않아 놓칠 때가 있어 다시 끈다. 잡았는지 알 수 있는 건 삼성에서만 확인했다.
        val attempts = if (isSamsung) SPLIT_DRAG_ATTEMPTS else 1
        repeat(attempts) {
            if (SplitScreenService.dragDivider(screen.width, screen.height, ratio)) return
        }
    }

    /**
     * Android 12L 이상: 전체 화면 앱 옆에 LAUNCH_ADJACENT로 열면 시스템이 분할을 켠다.
     * 나중에 연 앱이 삼성에서는 위 칸, 그 밖의 기기에서는 아래 칸으로 간다.
     * 이미 분할 중이면 엉뚱한 칸이 바뀌므로 홈으로 나갔다가 연다.
     */
    private suspend fun launchSplitAdjacent(top: Intent, bottom: Intent) {
        val first = if (isSamsung) bottom else top
        val second = if (isSamsung) top else bottom
        startActivity(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        delay(SPLIT_HOME_DELAY_MS)
        SplitScreenService.awaitWindow(first.component?.packageName, SPLIT_STEP_DELAY_MS) {
            startActivity(first.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        SplitScreenService.awaitWindow(second.component?.packageName, SPLIT_WINDOW_TIMEOUT_MS) {
            startActivity(second.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT))
        }
    }

    /** Android 12 이하: 위쪽 앱을 연 뒤 접근성 서비스로 분할을 켜고, 아래쪽 앱을 옆 칸에 연다. 켜지 못하면 false. */
    private suspend fun launchSplitWithToggle(top: Intent, bottom: Intent): Boolean {
        SplitScreenService.awaitWindow(top.component?.packageName, SPLIT_STEP_DELAY_MS) {
            startActivity(top.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        delay(SPLIT_SETTLE_MS)
        if (!SplitScreenService.toggleSplitScreen()) {
            toast(getString(R.string.split_failed))
            return false
        }
        delay(SPLIT_STEP_DELAY_MS)
        SplitScreenService.awaitWindow(bottom.component?.packageName, SPLIT_WINDOW_TIMEOUT_MS) {
            startActivity(
                bottom.addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_MULTIPLE_TASK or
                        Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT,
                ),
            )
        }
        return true
    }

    private fun launchIntentFor(packageName: String): Intent? = packageManager.getLaunchIntentForPackage(packageName)

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()


    private fun openTask(item: TaskWithWebViews) {
        if (!OverlayPermission.isGranted(this)) return
        // 웹뷰 작업은 한 번에 하나만 띄운다. 떠 있던 다른 작업은 새 것으로 바꾼다.
        webViewWindows.keys.toList().forEach { taskId ->
            closeTask(taskId)
            runningTaskIds.update { it - taskId }
        }
        val windows = mutableMapOf<Long, WebViewWindows>()
        webViewWindows[item.task.id] = windows
        // 만들 때 앞에 둔 창이 가장 나중에 떠서 위에 온다.
        item.webViews.sortedWith(compareBy({ it.layer }, { it.position })).forEach { webView ->
            val window = showWebViewWindow(item.task.id, webView)
            windows[webView.id] = window
            window.onTouched(
                press = { liftForward(item.task.id, webView.id) },
                release = { bringForward(item.task.id, webView.id) },
            )
            frontWebViewId = webView.id
        }
        // 켜진 버튼을 다시 눌러 끌 수 있게 퀵 바는 새로 뜬 창에 가리지 않는다.
        OverlayWindow.raise(listOfNotNull(quickBar))
    }

    /** 가장 앞에 있는 웹 창. */
    private var frontWebViewId: Long? = null

    /** 누른 웹 창을 손을 떼기 전에 먼저 앞에 보이게 한다. */
    private fun liftForward(taskId: Long, webViewId: Long) {
        val windows = webViewWindows[taskId] ?: return
        val window = windows[webViewId] ?: return
        if (windows.size < 2 || frontWebViewId == webViewId) return
        OverlayWindow.lift(window.panel, windows.values.filter { it !== window }.flatMap { it.all })
    }

    /** 만진 웹 창을 다른 웹 창들 앞으로 올린다. 퀵 바는 늘 그 위에 둔다. */
    private fun bringForward(taskId: Long, webViewId: Long) {
        val windows = webViewWindows[taskId] ?: return
        val window = windows[webViewId] ?: return
        if (windows.size < 2 || frontWebViewId == webViewId) return
        // 크기를 맞추거나 접히는 움직임이 끝난 뒤에 올린다.
        window.panel.whenSettled {
            // 가리는 창이 없으면 옮길 것도 없다.
            if (windows.none { (id, other) -> id != webViewId && window.overlaps(other) }) {
                OverlayWindow.settle(window.panel)
                return@whenSettled
            }
            frontWebViewId = webViewId
            OverlayWindow.raise(window.all + listOfNotNull(quickBar?.takeIf(window::overlaps))) {
                OverlayWindow.settle(window.panel)
            }
        }
    }

    private fun closeTask(taskId: Long) {
        webViewWindows.remove(taskId)?.values?.forEach { it.remove() }
    }

    private fun closeWebView(taskId: Long, webViewId: Long) {
        val windows = webViewWindows[taskId] ?: return
        windows.remove(webViewId)?.remove()
        if (windows.isEmpty()) {
            webViewWindows.remove(taskId)
            runningTaskIds.update { it - taskId }
        }
    }

    private fun showWebViewWindow(taskId: Long, webView: TaskWebViewEntity): WebViewWindows {
        val (screen, area) = screenAndUsableArea()
        val density = resources.displayMetrics.density
        val saved = windowRect(webView.x, webView.y, webView.width, webView.height, area.width, area.height)
        return when (webView.display) {
            OverlayDisplay.BOTTOM_SHEET -> showSheet(taskId, webView, saved, area, density)
            OverlayDisplay.DRAWER -> showDrawer(taskId, webView, saved.within(area), screen.width, screen.height, density)
            OverlayDisplay.POPUP -> showPopup(taskId, webView, saved, area, density)
        }
    }

    /**
     * 화면 전체와, 시스템 바·컷아웃을 뺀 영역. 창 좌표는 화면 전체 기준이고 저장한 비율은 뺀 영역에 맞춘다.
     * Android 10 이하는 시스템이 창을 바 안쪽에 놓으므로 둘 다 앱 영역이다([overlayParams]).
     */
    private fun screenAndUsableArea(): Pair<WindowRect, WindowRect> {
        val windowManager = getSystemService(WindowManager::class.java)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            val size = Point()
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay.getSize(size)
            val app = WindowRect(0, 0, size.x, size.y)
            return app to app
        }
        val metrics = windowManager.currentWindowMetrics
        val bars = metrics.windowInsets.getInsets(
            WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout(),
        )
        val screen = WindowRect(0, 0, metrics.bounds.width(), metrics.bounds.height())
        return screen to WindowRect(
            x = bars.left,
            y = bars.top,
            width = (screen.width - bars.left - bars.right).coerceAtLeast(1),
            height = (screen.height - bars.top - bars.bottom).coerceAtLeast(1),
        )
    }

    /** [area] 안의 좌표를 화면 전체 좌표로 바꾼다. */
    private fun WindowRect.within(area: WindowRect) = copy(x = x + area.x, y = y + area.y)

    /** 화면 전체를 기준으로 놓이는 창 설정. 키보드가 뜰 때만 그만큼 밀린다. */
    private fun overlayParams(rect: WindowRect, flags: Int) = WindowManager.LayoutParams(
        rect.width,
        rect.height,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        flags,
        PixelFormat.TRANSLUCENT,
    ).apply {
        gravity = Gravity.TOP or Gravity.START
        x = rect.x
        y = rect.y
        disableMoveAnimation()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            fitInsetsTypes = WindowInsets.Type.ime()
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        }
    }

    /**
     * 창을 옮길 때 시스템이 끼워 넣는 이동 애니메이션을 끈다. 켜 두면 손가락이나 앱의 애니메이션을 뒤늦게 따라가며 일그러진다.
     * Android 13 이하에는 공개 API 가 없어 숨은 플래그(PRIVATE_FLAG_NO_MOVE_ANIMATION)를 쓰고, 막혀 있으면 그대로 둔다.
     */
    private fun WindowManager.LayoutParams.disableMoveAnimation() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            setCanPlayMoveAnimation(false)
            return
        }
        try {
            val field = WindowManager.LayoutParams::class.java.getField("privateFlags")
            field.setInt(this, field.getInt(this) or PRIVATE_FLAG_NO_MOVE_ANIMATION)
        } catch (_: ReflectiveOperationException) {
            // 끌 수 없는 기기에서는 시스템 애니메이션이 남는다.
        }
    }

    /** 패널 창 설정. 창 바깥 터치는 뒤 앱이 받고, 포커스는 받아서 웹 페이지의 입력창을 쓸 수 있게 한다. */
    private fun panelParams(rect: WindowRect) = overlayParams(rect, WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL)

    /** 바텀시트: 가로 전체, 아래에 붙음, 위쪽 12dp 둥근 모서리. 위에 흰색 드래그 핸들이 뜬다. 뒤 앱을 어둡게 하지 않고 함께 쓸 수 있다. */
    /** 최소 크기를 넘어 끄는 동안을 따라간다. 접는 기준을 지날 때 [panel] 이 짧게 떨린다. */
    private inner class FoldArm(private val panel: OverlayWindow) {
        private val tracker = FoldTracker()
        private val reach get() = FOLD_REACH_DP * resources.displayMetrics.density

        private val travel get() = FOLD_TRAVEL_DP * resources.displayMetrics.density

        /** 지금 접힌 정도(0..1). */
        val progress get() = foldProgress(tracker.over, travel)

        /** 마지막으로 끌던 속도(접힌 정도/초). 접히는 스프링이 이어받는다. */
        val velocity get() = tracker.velocity / travel

        fun start() {
            tracker.reset()
            tracker.move(0f, SystemClock.uptimeMillis())
        }

        fun update(over: Float) {
            val was = tracker.over > reach
            tracker.move(over, SystemClock.uptimeMillis())
            if (!was && over > reach) panel.tick()
        }

        /** 손을 뗐다. 접어야 하면 true. */
        fun release(): Boolean = tracker.shouldFold(
            reach = reach,
            fling = FOLD_FLING_DP * resources.displayMetrics.density,
            atMs = SystemClock.uptimeMillis(),
        )
    }

    /** 숨긴 바텀시트의 손잡이들. 내비게이션 바로 위에 8dp 간격으로 가운데에 놓는다. */
    private val sheetTabs = mutableListOf<OverlayWindow>()

    private val foldSpring = spring<Float>(stiffness = Spring.StiffnessMediumLow, visibilityThreshold = 0.001f)

    /** 살짝 튕기며 자리 잡는 스프링. 화면 밖으로 빈틈이 보이지 않는 움직임에만 쓴다. */
    private val bounceSpring = spring<Float>(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow, visibilityThreshold = 0.001f)

    private fun placeSheetTabs() {
        val area = screenAndUsableArea().second
        val density = resources.displayMetrics.density
        val width = (SheetTabWidth.value * density).toInt()
        val height = (SheetTabHeight.value * density).toInt()
        val step = width + (8 * density).toInt()
        val left = area.x + (area.width - (step * sheetTabs.size - (step - width))) / 2
        sheetTabs.forEachIndexed { index, tab ->
            tab.update(WindowRect(left + step * index, area.y + area.height - height, width, height))
        }
    }

    private fun showSheet(
        taskId: Long,
        webView: TaskWebViewEntity,
        saved: WindowRect,
        area: WindowRect,
        density: Float,
    ): WebViewWindows {
        val gw = (GrabberTouchWidth.value * density).toInt()
        val gh = (GrabberTouchHeight.value * density).toInt()
        // 저장한 높이만 쓰고 항상 아래에 붙인다. 위쪽 핸들을 잡을 자리는 남긴다.
        val height = saved.height.coerceAtMost((area.height - gh).coerceAtLeast(1))
        var rect = WindowRect(0, area.height - height, area.width, height).within(area)
        val bottom = rect.y + rect.height
        // 0 = 펼침, 1 = 아래로 숨음.
        var hidden = 0f
        val panel = addOverlayWindow(
            panelParams(rect),
        ) {
            MoaTabTheme {
                WebViewPanel(
                    url = webView.url,
                    display = OverlayDisplay.BOTTOM_SHEET,
                    onOpenInBrowser = { openInBrowser(webView.url) },
                    onCopyLink = { copyLink(webView.url) },
                    onClose = { closeWebView(taskId, webView.id) },
                    desktop = desktopMode.value,
                    adBlock = adBlock.value,
                    keepMedia = keepMedia.value,
                    onMove = null,
                )
            }
        }
        fun grabberRect() = WindowRect(rect.x + (rect.width - gw) / 2, rect.y - gh, gw, gh)
        // 핸들까지 화면 안에 남는 높이가 최대, 창 최소 크기가 최소.
        val minTop = area.y + gh
        val maxTop = (bottom - (Sizes.floatingMinHeight.value * density).toInt()).coerceAtLeast(minTop)
        var grabber: OverlayWindow? = null
        var tab: OverlayWindow? = null
        var slide: Job? = null
        val fold = FoldArm(panel)
        panel.corners = Radii.sheet.value * density to Radii.sheet.value * density

        fun setHidden(value: Float) {
            hidden = value
            val down = value * rect.height
            panel.slide(0f, down)
            if (panel.staged) grabber?.update(grabberRect().let { it.copy(y = it.y + down.toInt()) })
        }

        fun slideTo(target: Float, velocity: Float = 0f, onDone: () -> Unit = {}) {
            slide?.cancel()
            slide = lifecycleScope.launch(AndroidUiDispatcher.Main) {
                animate(hidden, target, initialVelocity = velocity, animationSpec = foldSpring) { value, _ -> setHidden(value) }
                onDone()
            }
        }

        fun foldSheet(velocity: Float = 0f, then: () -> Unit = {}) {
            val handle = tab ?: return
            panel.openStage(screenAndUsableArea().first, listOfNotNull(grabber))
            slideTo(1f, velocity) {
                panel.setVisible(false)
                grabber?.setVisible(false)
                then()
                grabber?.update(grabberRect())
                panel.closeStage()
                handle.setVisible(true)
                sheetTabs += handle
                placeSheetTabs()
            }
        }

        fun unfoldSheet() {
            val handle = tab ?: return
            handle.setVisible(false)
            sheetTabs -= handle
            placeSheetTabs()
            panel.setVisible(true)
            slideTo(0f) { grabber?.setVisible(true) }
        }

        val start = grabberRect()
        grabber = addOverlayWindow(
            decorParams(gw, gh, start.x, start.y),
            windowDrag = object : WindowDragListener {
                private var startRect = rect

                override fun onStart() {
                    slide?.cancel()
                    setHidden(0f)
                    startRect = rect
                    panel.openStage(screenAndUsableArea().first, listOfNotNull(grabber))
                    fold.start()
                }

                override fun onDrag(dx: Int, dy: Int) {
                    val wanted = startRect.y + dy
                    val top = wanted.coerceIn(minTop, maxTop)
                    rect = rect.copy(y = top, height = bottom - top)
                    panel.update(rect)
                    // 최소 높이부터는 시트가 손가락을 따라 아래로 내려간다.
                    val over = (wanted - maxTop).coerceAtLeast(0)
                    fold.update(over.toFloat())
                    setHidden(fold.progress)
                }

                override fun onEnd(rawX: Float) {
                    if (!fold.release()) {
                        if (hidden == 0f) panel.closeStage() else slideTo(0f) { panel.closeStage() }
                        return
                    }
                    // 다 내려간 뒤에 줄이기 전의 크기로 돌려 두어, 펼치면 그 크기로 열린다.
                    foldSheet(fold.velocity) {
                        rect = startRect
                        panel.update(rect)
                    }
                }
            },
        ) {
            MoaTabTheme { SheetGrabber(onFold = { foldSheet() }) }
        }
        tab = addOverlayWindow(
            decorParams((SheetTabWidth.value * density).toInt(), (SheetTabHeight.value * density).toInt(), 0, 0),
            // 위로 밀어도 열린다.
            windowDrag = object : WindowDragListener {
                override fun canStart(dx: Float, dy: Float) = dy < 0
                override fun onStart() = unfoldSheet()
                override fun onDrag(dx: Int, dy: Int) = Unit
                override fun onEnd(rawX: Float) = Unit
            },
        ) { MoaTabTheme { SheetTab(onExpand = ::unfoldSheet) } }
        tab.setVisible(false)
        if (webView.folded) {
            setHidden(1f)
            panel.setVisible(false)
            grabber.setVisible(false)
            tab.setVisible(true)
            sheetTabs += tab
            placeSheetTabs()
        }
        return WebViewWindows(panel, listOf(grabber, tab)) {
            slide?.cancel()
            if (sheetTabs.remove(tab)) placeSheetTabs()
        }
    }

    /**
     * 엣지 드로어: 저장한 위치가 화면 오른쪽 절반이면 오른쪽, 아니면 왼쪽 가장자리에 붙고
     * 위쪽 끝과 높이는 저장한 배치를 따른다(기본은 위아래 96dp 비움). 안쪽 위 모서리 12dp. 접으면 가장자리에 28x84dp 손잡이만 남는다.
     */
    private fun showDrawer(
        taskId: Long,
        webView: TaskWebViewEntity,
        saved: WindowRect,
        screenW: Int,
        screenH: Int,
        density: Float,
    ): WebViewWindows {
        var onRight = saved.x + saved.width / 2 > screenW / 2
        val side = MutableStateFlow(onRight)
        val gap = (RESIZE_OUTSIDE_DP * density).toInt()
        val minH = (Sizes.floatingMinHeight.value * density).toInt()
        val minW = (Sizes.floatingMinWidth.value * density).toInt()
        val openW = (HandleOpenWidth.value * density).toInt()
        // 손잡이가 패널 바깥에 다 보이게 폭을 제한한다.
        val maxW = (screenW - openW).coerceAtLeast(minW)
        val startW = saved.width.coerceAtMost(maxW)
        // 상태 표시줄은 덮지 않는다.
        val area = screenAndUsableArea().second
        val minTop = area.y
        var rect = WindowRect(
            x = if (onRight) screenW - startW else 0,
            y = saved.y.coerceIn(minTop, (screenH - minH - gap).coerceAtLeast(minTop)),
            width = startW,
            height = saved.height,
        )
        // 아래쪽은 크기 조절 표시가 화면 안에 남을 만큼 비운다.
        val maxH = (screenH - rect.y - gap).coerceAtLeast(minH)
        rect = rect.copy(height = rect.height.coerceIn(minH, maxH))
        val expanded = MutableStateFlow(true)
        var panel: OverlayWindow? = null
        var handle: OverlayWindow? = null
        var resizer: ResizeWindow? = null
        val handleH = (HandleHeight.value * density).toInt()
        val closedW = (HandleClosedWidth.value * density).toInt()
        // 접힌 손잡이는 드로어 가운데 높이에서 시작한다. 여닫을 때 옆으로만 움직인다.
        fun centeredHandleTop() = rect.y + (rect.height - handleH) / 2
        var closedTop = centeredHandleTop()

        // 옮긴 자리를 작업의 배치에 남긴다. 다음에 실행해도 그 자리에서 열린다.
        fun savePosition() {
            val x = if (onRight) (1f - webView.width).coerceAtLeast(0f) else 0f
            val y = ((rect.y - area.y).toFloat() / area.height).coerceIn(0f, 1f)
            lifecycleScope.launch { taskRepository.setWebViewPosition(webView.id, x, y) }
        }

        // 접힌 손잡이를 끌어 떼는 동안: 가장자리에서 떨어진 거리, 손잡이 창 너비, 동그래진 정도.
        val liftedW = (HandleLiftedSize.value * density).toInt()
        var inward = 0
        var handleW = closedW
        val lift = MutableStateFlow(0f)
        var snap: Job? = null

        fun moveInward(value: Int) {
            inward = value
            handleW = if (value > 0) liftedW else closedW
            lift.value = (value / (LIFT_DISTANCE_DP * density)).coerceIn(0f, 1f)
        }

        // 0 = 닫힘, 1 = 열림. 패널은 창 안에서 밀려 들어오고 손잡이 창은 그 가장자리를 따라간다.
        var progress = 0f
        val openness = MutableStateFlow(0f)
        var slide: Job? = null

        /** 닫힌 만큼 가장자리로 밀린 거리. */
        fun shift(p: Float) = (if (onRight) 1f else -1f) * (1f - p) * rect.width

        fun setProgress(value: Float) {
            progress = value
            openness.value = value
            panel?.slide(shift(value), 0f)
        }

        fun handleRect(p: Float): WindowRect {
            // 창 크기는 그대로 두고 옮기기만 한다. 크기까지 바꾸면 움직이는 동안 그림이 늘어나 깨진다.
            val closedX = if (onRight) screenW - handleW - inward else inward
            val openX = if (onRight) rect.x - closedW else rect.width
            val openY = rect.y + (rect.height - handleH) / 2
            return WindowRect(
                x = closedX + ((openX - closedX) * p).roundToInt(),
                y = closedTop + ((openY - closedTop) * p).roundToInt(),
                width = handleW,
                height = handleH,
            )
        }

        fun setExpanded(open: Boolean, velocity: Float = 0f, then: () -> Unit = {}) {
            expanded.value = open
            snap?.cancel()
            moveInward(0)
            if (open) panel?.setVisible(true)
            if (!open && progress > 0f) panel?.openStage(screenAndUsableArea().first, listOfNotNull(handle, resizer?.window))
            val staged = panel?.staged == true
            if (!staged) resizer?.window?.setVisible(false)
            slide?.cancel()
            slide = lifecycleScope.launch(AndroidUiDispatcher.Main) {
                animate(
                    initialValue = progress,
                    targetValue = if (open) 1f else 0f,
                    initialVelocity = velocity,
                    animationSpec = foldSpring,
                ) { value, _ ->
                    // 창 위치는 그림보다 한 프레임 먼저 반영되므로, 따로 움직이는 손잡이는 직전 값을 따라가야 가장자리에서 안 벌어진다.
                    if (!staged) handle?.update(handleRect(progress))
                    setProgress(value)
                    if (staged) {
                        handle?.update(handleRect(value))
                        resizer?.follow(rect.copy(x = rect.x + shift(value).roundToInt()))
                        resizer?.window?.setFade(foldFade(1f - value))
                    }
                }
                resizer?.window?.setVisible(open)
                if (!open) panel?.setVisible(false)
                then()
                handle?.update(handleRect(progress))
                resizer?.follow(rect)
                resizer?.window?.setFade(1f)
                panel?.closeStage()
            }
        }

        panel = addOverlayWindow(
            panelParams(rect),
        ) {
            MoaTabTheme {
                val right by side.collectAsState()
                WebViewPanel(
                    url = webView.url,
                    display = OverlayDisplay.DRAWER,
                    drawerOnRight = right,
                    onOpenInBrowser = { openInBrowser(webView.url) },
                    onCopyLink = { copyLink(webView.url) },
                    onClose = { closeWebView(taskId, webView.id) },
                    desktop = desktopMode.value,
                    adBlock = adBlock.value,
                    keepMedia = keepMedia.value,
                    onMove = null,
                )
            }
        }
        fun roundInner() {
            val radius = Radii.sheet.value * density
            panel.corners = if (onRight) radius to 0f else 0f to radius
        }
        roundInner()
        val drag = object : WindowDragListener {
            private var startInward = 0
            private var startTop = 0
            private var grabX = 0f
            private var grabY = 0f
            private var moved = false

            override fun onGrab(x: Float, y: Float) {
                grabX = x
                grabY = y
            }

            override fun onStart() {
                snap?.cancel()
                startInward = inward
                moved = false
                if (expanded.value) {
                    slide?.cancel()
                    setProgress(1f)
                    startTop = rect.y
                    resizer?.follow(rect)
                    panel.openStage(screenAndUsableArea().first, listOfNotNull(handle, resizer?.window))
                } else {
                    slide?.cancel()
                    setProgress(0f)
                    panel.setVisible(false)
                    panel.closeStage()
                    startTop = closedTop
                    // 끄는 도중에 창 크기가 바뀌면 버벅이므로 처음부터 원이 들어갈 너비로 넓힌다.
                    handleW = liftedW
                    handle?.update(handleRect(0f))
                }
            }

            // 펼친 상태에서는 위아래로 옮기고, 접힌 상태에서는 퀵 바처럼 떼어 어디로든 옮긴다.
            override fun onDrag(dx: Int, dy: Int) {
                if (expanded.value) {
                    val top = (startTop + dy).coerceIn(minTop, (area.y + area.height - rect.height - gap).coerceAtLeast(minTop))
                    moved = moved || top != rect.y
                    rect = rect.copy(y = top)
                    panel.update(rect)
                    resizer?.follow(rect)
                } else {
                    moved = true
                    val pulled = startInward + if (onRight) -dx else dx
                    val pull = (pulled / (LIFT_DISTANCE_DP * density)).coerceIn(0f, 1f)
                    // 떨어지는 만큼 원의 가운데가 손가락 밑으로 온다.
                    val fromEdge = if (onRight) closedW - grabX else grabX
                    val x = pulled - ((liftedW / 2f - fromEdge) * pull).roundToInt()
                    moveInward(x.coerceIn(0, (screenW - liftedW).coerceAtLeast(0)))
                    handleW = liftedW
                    closedTop = (startTop + dy + ((grabY - handleH / 2f) * pull).roundToInt()).coerceIn(minTop, (screenH - handleH).coerceAtLeast(minTop))
                }
                handle?.update(handleRect(progress))
            }

            override fun onEnd(rawX: Float) {
                if (expanded.value) {
                    resizer?.follow(rect)
                    resizer?.window?.setVisible(true)
                    panel.closeStage()
                    closedTop = centeredHandleTop()
                    if (moved) savePosition()
                    return
                }
                val toRight = rawX >= screenW / 2f
                if (toRight != onRight) {
                    // 같은 자리를 반대쪽 가장자리에서 잰 거리로 바꾼다.
                    moveInward((screenW - inward - handleW).coerceAtLeast(0))
                    onRight = toRight
                    side.value = toRight
                    roundInner()
                    handle?.update(handleRect(0f))
                }
                // 드로어도 손잡이를 놓은 높이와 가장자리로 옮긴다.
                rect = rect.copy(
                    x = if (onRight) screenW - rect.width else 0,
                    y = (closedTop + (handleH - rect.height) / 2)
                        .coerceIn(minTop, (area.y + area.height - rect.height - gap).coerceAtLeast(minTop)),
                )
                panel.update(rect)
                resizer?.follow(rect)
                savePosition()
                snap = lifecycleScope.launch(AndroidUiDispatcher.Main) {
                    animate(
                        initialValue = inward.toFloat(),
                        targetValue = 0f,
                        animationSpec = spring(dampingRatio = SNAP_DAMPING, stiffness = Spring.StiffnessMediumLow),
                    ) { value, _ ->
                        moveInward(value.roundToInt().coerceAtLeast(0))
                        handleW = liftedW
                        handle?.update(handleRect(0f))
                    }
                    handleW = closedW
                    handle?.update(handleRect(0f))
                }
            }
        }
        handle = addOverlayWindow(
            decorParams(closedW, handleH, x = 0, y = 0),
            windowDrag = drag,
        ) {
            MoaTabTheme {
                val p by openness.collectAsState()
                val right by side.collectAsState()
                val pull by lift.collectAsState()
                DrawerHandle(progress = p, onRight = right, pull = pull, onClick = { setExpanded(!expanded.value) })
            }
        }
        handle.update(handleRect(0f))
        var start = rect
        val fold = FoldArm(panel)
        val resize = addResizeWindow(
            flip = { onRight },
            rect = rect,
            screenW = screenW,
            screenH = screenH,
            onStart = {
                slide?.cancel()
                start = rect
                setProgress(1f)
                panel.openStage(screenAndUsableArea().first, listOfNotNull(handle, resizer?.window))
                fold.start()
            },
            onEnd = {
                if (fold.release()) {
                    // 옆으로 마저 숨긴다. 다 닫힌 뒤에 줄이기 전의 크기로 돌려 두어, 펼치면 그 크기로 열린다.
                    closedTop = start.y + (start.height - handleH) / 2
                    setExpanded(false, -fold.velocity) {
                        rect = start
                        panel?.update(rect)
                        setProgress(0f)
                    }
                } else if (progress < 1f) {
                    setExpanded(true)
                } else {
                    panel.closeStage()
                }
            },
        ) { dx, dy ->
            // 안쪽 모서리를 끌어 너비와 높이를 따로 바꾼다. 오른쪽 드로어는 왼쪽으로 끌면 넓어진다.
            val width = (start.width + if (onRight) -dx else dx).coerceIn(minW, maxW)
            val height = (start.height + dy).coerceIn(minH, (screenH - rect.y - gap).coerceAtLeast(minH))
            rect = rect.copy(width = width, height = height, x = if (onRight) screenW - width else 0)
            panel.update(rect)
            val wantedW = start.width + if (onRight) -dx else dx
            // 저장한 창이 이미 최소보다 작을 수 있어 시작 크기에서도 잰다.
            // 최소 크기부터는 드로어가 손가락을 따라 가장자리로 밀려 들어간다. 저장한 창이 이미 최소보다 작을 수 있어 시작 크기에서도 잰다.
            val over = maxOf(minOf(minW, start.width) - wantedW, minOf(minH, start.height) - (start.height + dy), 0)
            fold.update(over.toFloat())
            setProgress(1f - fold.progress)
            handle.update(handleRect(progress))
            // 접히기 시작하면 조절 표시만 사라지고 손잡이는 끝까지 남는다.
            resizer?.follow(rect.copy(x = rect.x + shift(progress).roundToInt()))
            resizer?.window?.setFade(foldFade(fold.progress))
        }
        resizer = resize
        setExpanded(!webView.folded)
        return WebViewWindows(panel, listOf(handle, resize.window))
    }

    /** 팝업: 저장한 위치·크기의 떠 있는 창. 머리줄을 끌어 옮기고 아래 모서리를 끌어 크기를 바꾼다. */
    private fun showPopup(
        taskId: Long,
        webView: TaskWebViewEntity,
        rect: WindowRect,
        area: WindowRect,
        density: Float,
    ): WebViewWindows {
        // 창 밖의 크기 조절 표시가 화면 안에 남도록 오른쪽과 아래를 그만큼 비운다.
        val gap = (RESIZE_OUTSIDE_DP * density).toInt()
        val roomW = area.width - gap
        val roomH = area.height - gap
        var current = rect.copy(width = rect.width.coerceAtMost(roomW), height = rect.height.coerceAtMost(roomH))
            .let { moved(it, 0, 0, roomW, roomH) }
        var window: OverlayWindow? = null
        var resizer: ResizeWindow? = null
        // 머리줄을 끌기 시작한 시각과 그때의 자리.
        var movedAt = 0L
        var movedFrom = current
        // 접힌 정도(0..1).
        val morph = MutableStateFlow(0f)
        val minW = (Sizes.floatingMinWidth.value * density).toInt()
        val minH = (Sizes.floatingMinHeight.value * density).toInt()
        window = addOverlayWindow(
            panelParams(current.within(area)),
        ) {
            MoaTabTheme {
                val now by morph.collectAsState()
                PopupMorph(webView.url, progress = { now }) {
                WebViewPanel(
                    url = webView.url,
                    display = OverlayDisplay.POPUP,
                    onOpenInBrowser = { openInBrowser(webView.url) },
                    onCopyLink = { copyLink(webView.url) },
                    onClose = { closeWebView(taskId, webView.id) },
                    desktop = desktopMode.value,
                    adBlock = adBlock.value,
                    keepMedia = keepMedia.value,
                    onMove = { _, _ ->
                        // 창이 함께 움직여 창 안에서 잰 거리는 흔들린다. 누른 곳부터 화면에서 잰다.
                        val touched = window
                        if (touched != null) {
                            if (movedAt != touched.touchedAt) {
                                movedAt = touched.touchedAt
                                movedFrom = current
                            }
                            current = moved(movedFrom, touched.touchDx, touched.touchDy, roomW, roomH)
                        }
                        window?.update(current.within(area))
                        resizer?.follow(current.within(area))
                    },
                )
                }
            }
        }
        val screen = screenAndUsableArea().first
        var start = current
        val panel = requireNotNull(window)
        val fold = FoldArm(panel)
        val iconSize = (PopupIconSize.value * density).toInt()
        val margin = (PopupIconMargin.value * density).toInt()
        var icon: OverlayWindow? = null
        var at = WindowRect(0, 0, iconSize, iconSize)

        fun iconX(centerX: Int) =
            if (centerX < screen.width / 2) area.x + margin else area.x + area.width - iconSize - margin

        var motion: Job? = null
        panel.corners = Radii.sheet.value * density to Radii.sheet.value * density

        fun setMorph(value: Float) {
            morph.value = value
            panel.setShrink(value, iconSize.toFloat())
            if (panel.staged) resizer?.window?.setFade(foldFade(value))
        }

        fun moveIcon(toX: Int) {
            val from = at.x
            motion = lifecycleScope.launch(AndroidUiDispatcher.Main) {
                animate(0f, 1f, animationSpec = bounceSpring) { t, _ ->
                    at = at.copy(x = from + ((toX - from) * t).roundToInt())
                    icon?.update(at)
                }
            }
        }

        fun animateMorph(to: Float, velocity: Float = 0f, then: () -> Unit) {
            motion?.cancel()
            motion = lifecycleScope.launch(AndroidUiDispatcher.Main) {
                animate(morph.value, to, initialVelocity = velocity, animationSpec = foldSpring) { value, _ ->
                    setMorph(value.coerceIn(0f, 1f))
                }
                then()
            }
        }

        /** 창이 오므라든 바로 그 자리(왼쪽 위)에서 아이콘이 되어 가까운 가장자리로 간다. [then] 은 창이 사라진 뒤에 부른다. */
        fun foldPopup(animated: Boolean = true, velocity: Float = 0f, then: () -> Unit = {}) {
            val handle = icon ?: return
            val shown = current.within(area)
            if (!panel.staged) resizer?.window?.setVisible(false)
            val edge = iconX(shown.x + shown.width / 2)
            fun hide() {
                panel.setVisible(false)
                resizer?.window?.setVisible(false)
                setMorph(0f)
                then()
            }
            fun finish() {
                at = at.copy(
                    x = if (animated) shown.x else edge,
                    y = shown.y.coerceIn(area.y, area.y + area.height - iconSize),
                )
                handle.update(at)
                handle.setVisible(true)
                if (!animated) return hide()
                motion = lifecycleScope.launch(AndroidUiDispatcher.Main) {
                    // 아이콘 창이 그려진 뒤에 오므라든 창을 감춘다. 먼저 감추면 잠깐 사라져 보인다.
                    delay(ICON_DRAW_MS)
                    hide()
                    moveIcon(edge)
                }
            }
            if (animated) animateMorph(1f, velocity, ::finish) else finish()
        }

        fun unfoldPopup() {
            motion?.cancel()
            setMorph(1f)
            icon?.setVisible(false)
            panel.setVisible(true)
            animateMorph(0f) {
                resizer?.window?.setVisible(true)
                panel.closeStage()
            }
        }

        val resize = addResizeWindow(
            flip = { false },
            rect = current.within(area),
            screenW = screen.width,
            screenH = screen.height,
            onStart = {
                motion?.cancel()
                setMorph(0f)
                start = current
                panel.openStage(screenAndUsableArea().first, listOfNotNull(resizer?.window))
                fold.start()
            },
            onEnd = {
                if (fold.release()) {
                    // 사라진 뒤에 줄이기 전의 크기로 돌려 두어, 펼치면 그 크기로 열린다.
                    foldPopup(velocity = fold.velocity) {
                        current = start
                        panel.update(current.within(area))
                        resizer?.follow(current.within(area))
                        resizer?.window?.setFade(1f)
                        panel.closeStage()
                    }
                } else if (morph.value > 0f) {
                    animateMorph(0f) { panel.closeStage() }
                } else {
                    panel.closeStage()
                }
            },
        ) { dx, dy ->
            current = resized(start, dx, dy, minW, minH, roomW, roomH)
            panel.update(current.within(area))
            // 최소 크기부터는 창이 손가락을 따라 아이콘으로 바뀐다.
            val over = maxOf(minOf(minW, start.width) - (start.width + dx), minOf(minH, start.height) - (start.height + dy), 0)
            fold.update(over.toFloat())
            resizer?.follow(current.within(area))
            setMorph(fold.progress)
        }
        resizer = resize
        // 아이콘은 끌어 옮기면 가까운 가장자리에 붙고, 아래 ✕ 에 놓으면 이 창만 닫힌다.
        icon = addOverlayWindow(
            decorParams(iconSize, iconSize, 0, 0),
            windowDrag = object : WindowDragListener {
                private var from = at

                override fun onStart() {
                    motion?.cancel()
                    from = at
                    showRemoveTarget(R.string.overlay_remove_webview, R.string.overlay_remove_webview_armed)
                }

                override fun onPointer(rawX: Float, rawY: Float) {
                    val armed = overRemoveTarget(rawX, rawY)
                    if (armed != removeArmed.value) {
                        removeArmed.value = armed
                        if (armed) icon?.tick()
                    }
                }

                override fun onDrag(dx: Int, dy: Int) {
                    at = at.copy(x = from.x + dx, y = (from.y + dy).coerceIn(area.y, area.y + area.height - iconSize))
                    icon?.update(at)
                }

                override fun onEnd(rawX: Float) {
                    val close = removeArmed.value
                    hideRemoveTarget()
                    if (close) return closeWebView(taskId, webView.id)
                    moveIcon(iconX(rawX.toInt()))
                }
            },
        ) { MoaTabTheme { PopupIcon(webView.url, onClick = ::unfoldPopup) } }
        icon.setVisible(false)
        if (webView.folded) foldPopup(animated = false)
        return WebViewWindows(panel, listOf(resize.window, icon)) {
            motion?.cancel()
        }
    }

    /** 접힌 정도(0..1)에 따른 크기 조절 표시의 진하기. 접힘의 앞부분에서 다 사라진다. */
    private fun foldFade(progress: Float) = (1f - progress * 3f).coerceIn(0f, 1f)

    /** 창 밖 크기 조절 손잡이 창. [follow] 로 본체 창을 따라 옮긴다. */
    private class ResizeWindow(
        val window: OverlayWindow,
        val follow: (WindowRect) -> Unit,
    )

    /**
     * [rect] 창의 아래 안쪽 모서리 바깥에 손잡이를 띄운다. [flip] 이면 왼쪽 아래(오른쪽 드로어).
     * 표시는 모서리 바깥에 놓이고, 터치 영역은 화면 밖으로 나가지 않게 안으로 당긴다.
     */
    private fun addResizeWindow(
        flip: () -> Boolean,
        rect: WindowRect,
        screenW: Int,
        screenH: Int,
        onStart: () -> Unit,
        onEnd: () -> Unit = {},
        onDrag: (dx: Int, dy: Int) -> Unit,
    ): ResizeWindow {
        val density = resources.displayMetrics.density
        val size = (RESIZE_BOX_DP * density).toInt()
        val corner = (RESIZE_CORNER_DP * density).toInt()
        val markOffset = MutableStateFlow(IntOffset.Zero)
        val flipped = MutableStateFlow(flip())

        /** 손잡이 창의 자리를 구하고, 화면 안으로 당긴 만큼을 [markOffset] 에 둔다. */
        fun place(body: WindowRect): WindowRect {
            val left = flip()
            flipped.value = left
            val wantedX = if (left) body.x - (size - corner) else body.x + body.width - corner
            val wantedY = body.y + body.height - corner
            val x = wantedX.coerceIn(0, (screenW - size).coerceAtLeast(0))
            val y = wantedY.coerceAtMost(screenH - size)
            markOffset.value = IntOffset(wantedX - x, wantedY - y)
            return WindowRect(x, y, size, size)
        }

        val first = place(rect)
        val window = addOverlayWindow(
            decorParams(first.width, first.height, first.x, first.y),
            windowDrag = object : WindowDragListener {
                override fun onStart() = onStart()
                override fun onDrag(dx: Int, dy: Int) = onDrag(dx, dy)
                override fun onEnd(rawX: Float) = onEnd()
            },
        ) {
            MoaTabTheme {
                val offset by markOffset.collectAsState()
                val left by flipped.collectAsState()
                ResizeHandle(left, offset.x, offset.y)
            }
        }
        return ResizeWindow(window, follow = {
            val at = place(it)
            window.insetX = markOffset.value.x
            window.insetY = markOffset.value.y
            window.update(at)
        }).also { it.follow(rect) }
    }

    /**
     * 패널 곁의 작은 장식 창(드래그 핸들, 손잡이) 설정. 포커스는 받지 않는다.
     * 터치를 안 받게 하면 Android 12+ 가 창을 80% 로 흐리게 하므로 터치는 켜 둔다.
     */
    private fun decorParams(width: Int, height: Int, x: Int, y: Int) = overlayParams(
        WindowRect(x, y, width, height),
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
    ).apply {
        // 본체는 직접 맞추고 다른 창은 그 자리에 두므로, 장식도 키보드에 밀리지 않는다.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) fitInsetsTypes = 0
    }

    /** 웹뷰 하나의 창 묶음: 본체 패널과 곁에 붙는 장식(핸들·손잡이). */
    private class WebViewWindows(
        val panel: OverlayWindow,
        private val extras: List<OverlayWindow>,
        private val onRemove: () -> Unit = {},
    ) {
        private val handler = Handler(Looper.getMainLooper())

        fun onTouched(press: () -> Unit, release: () -> Unit) {
            all.forEach { window ->
                window.onPressed = if (window === panel) {
                    press
                } else {
                    {
                        press()
                        // 손잡이를 누르면 본체는 바깥 터치로 알고 초점을 놓으므로, 그 뒤에 다시 준다.
                        handler.post { panel.takeFocus() }
                    }
                }
                window.onTouched = release
            }
        }

        init {
            panel.followFocus()
            // 키보드에 맞춰 본체를 옮긴 동안은 따라가지 못하는 장식 창을 감춘다.
            panel.fitKeyboard { lifted -> extras.forEach { it.setCovered(lifted) } }
        }

        /** 본체와 장식 창. 앞에 적은 것이 아래다. */
        val all: List<OverlayWindow> get() = listOf(panel) + extras

        fun overlaps(window: OverlayWindow): Boolean = all.any { it.overlaps(window) }

        fun overlaps(other: WebViewWindows): Boolean = other.all.any(::overlaps)

        fun remove() {
            onRemove()
            panel.remove()
            extras.forEach { it.remove() }
        }
    }

    private fun openInBrowser(url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            startActivity(intent)
        } catch (_: android.content.ActivityNotFoundException) {
            // 브라우저가 없으면 할 수 있는 게 없다.
        }
    }

    private fun copyLink(url: String) {
        getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("url", url))
        Toast.makeText(this, R.string.overlay_link_copied, Toast.LENGTH_SHORT).show()
    }

    private fun QuickBarSide.gravity(): Int =
        (if (this == QuickBarSide.LEFT) Gravity.START else Gravity.END) or Gravity.CENTER_VERTICAL

    private fun buildNotification(): Notification {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_overlay),
                NotificationManager.IMPORTANCE_LOW,
            ),
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_power)
            .setContentTitle(getString(R.string.notification_overlay_running))
            .setOngoing(true)
            .build()
    }

    companion object {
        /** 이만큼 떨어지면 손잡이가 완전히 원이 된다. */
        private const val LIFT_DISTANCE_DP = 48

        /** 접힌 아이콘 창이 그려지기까지 넉넉한 시간. */
        private const val ICON_DRAW_MS = 48L
        private const val SNAP_DAMPING = 0.8f
        private const val CHANNEL_ID = "overlay"
        private const val NOTIFICATION_ID = 1
        private const val EXTRA_RUN_TASK = "run_task"

        /** 숨기고 펼치는 시간. */

        /** 크기 조절: 터치 영역, 표시 크기, 표시가 창 모서리 밖으로 나가는 거리(디자인 8dp). */
        private const val RESIZE_OUTSIDE_DP = 12

        private const val PRIVATE_FLAG_NO_MOVE_ANIMATION = 0x40
        private const val SPLIT_STEP_DELAY_MS = 800L
        private const val SPLIT_HOME_DELAY_MS = 200L
        private const val SPLIT_CLOSE_DELAY_MS = 700L
        private const val SPLIT_WINDOW_TIMEOUT_MS = 1500L

        /** 창이 뜬 뒤 분할 애니메이션이 끝나기를 기다리는 시간. */
        private const val SPLIT_SETTLE_MS = 600L
        private const val SPLIT_DRAG_ATTEMPTS = 4

        /** 이 프로세스에서 서비스가 떠 있는지. 저장된 켜짐 상태가 맞는지 확인할 때 쓴다. */
        @Volatile
        var isRunning = false
            private set

        fun start(context: Context) {
            ContextCompat.startForegroundService(context, Intent(context, OverlayService::class.java))
        }

        /** 서비스를 켜고(이미 켜져 있으면 그대로) 작업 하나를 실행한다. */
        fun run(context: Context, taskId: Long) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, OverlayService::class.java).putExtra(EXTRA_RUN_TASK, taskId),
            )
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, OverlayService::class.java))
        }
    }
}
