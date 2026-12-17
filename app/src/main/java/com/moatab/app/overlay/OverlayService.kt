package com.moatab.app.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.moatab.app.R
import com.moatab.app.data.TaskRepository
import com.moatab.app.data.local.TaskType
import com.moatab.app.data.local.TaskWebViewEntity
import com.moatab.app.data.local.TaskWithWebViews
import com.moatab.app.data.settings.QuickBarSide
import com.moatab.app.data.settings.SettingsRepository
import com.moatab.app.split.SplitScreenService
import com.moatab.app.ui.theme.MoaTabTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 오버레이 창(퀵 작업 바 등)을 유지하는 포그라운드 서비스.
 * 퀵 작업 바와 웹뷰 창을 띄우고, 화면 분할 작업은 접근성 서비스로 분할을 켜서 실행한다.
 */
@AndroidEntryPoint
class OverlayService : LifecycleService() {

    @Inject lateinit var taskRepository: TaskRepository

    @Inject lateinit var settings: SettingsRepository

    private val quickTasks = MutableStateFlow<List<TaskWithWebViews>>(emptyList())
    private val runningTaskIds = MutableStateFlow<Set<Long>>(emptySet())
    private val collapsed = MutableStateFlow(false)
    private val barSide = MutableStateFlow(QuickBarSide.RIGHT)

    private var quickBar: OverlayWindow? = null

    /** 실행 중인 웹뷰 작업의 창들. 작업 id → (웹뷰 id → 창). */
    private val webViewWindows = mutableMapOf<Long, MutableMap<Long, OverlayWindow>>()

    override fun onCreate() {
        super.onCreate()
        lifecycleScope.launch {
            settings.quickBarSide.collect { side ->
                barSide.value = side
                quickBar?.setGravity(side.gravity())
            }
        }
        lifecycleScope.launch {
            taskRepository.observeTasks().collect { all ->
                quickTasks.value = all.filter { it.task.quickSlot != null }.sortedBy { it.task.quickSlot }
                // 지워진 작업이 실행 중으로 남지 않게 한다.
                val existing = all.map { it.task.id }.toSet()
                runningTaskIds.update { it.intersect(existing) }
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

        if (quickBar == null) quickBar = showQuickBar()
        return START_STICKY
    }

    override fun onDestroy() {
        webViewWindows.keys.toList().forEach(::closeTask)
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
        }

        return addOverlayWindow(params) {
            MoaTabTheme {
                val tasks by quickTasks.collectAsState()
                val running by runningTaskIds.collectAsState()
                val isCollapsed by collapsed.collectAsState()
                val side by barSide.collectAsState()
                QuickBar(
                    side = side,
                    tasks = tasks,
                    runningTaskIds = running,
                    collapsed = isCollapsed,
                    onToggleCollapsed = { collapsed.update { !it } },
                    onTaskClick = ::onQuickTaskClick,
                )
            }
        }
    }

    /**
     * 웹뷰 작업은 URL마다 오버레이 창을 띄우고, 이미 실행 중이면 창을 모두 닫는다.
     * 화면 분할 작업은 누를 때마다 새로 실행한다([launchSplit]).
     */
    private fun onQuickTaskClick(item: TaskWithWebViews) {
        if (item.task.type == TaskType.SPLIT) {
            launchSplit(item)
            return
        }
        val id = item.task.id
        val running = id in runningTaskIds.value
        if (running) closeTask(id) else openTask(item)
        runningTaskIds.update { if (running) it - id else it + id }
    }

    private var splitJob: Job? = null

    /**
     * 화면 분할 작업 실행: 위쪽 앱을 연 뒤 시스템 화면 분할을 켜고, 아래쪽 앱을 옆 칸(LAUNCH_ADJACENT)에 연다.
     * 비율은 시스템이 정하므로 저장한 비율은 쓰지 못한다(기본 반반, 사용자가 경계선을 끌어 바꾼다).
     * 오버레이 권한이 있어서 서비스에서도 액티비티를 열 수 있다.
     */
    private fun launchSplit(item: TaskWithWebViews) {
        if (!SplitScreenService.isEnabled) {
            toast(getString(R.string.split_need_service))
            SplitScreenService.openAccessibilitySettings(this)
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
        splitJob = lifecycleScope.launch {
            startActivity(top.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            delay(SPLIT_STEP_DELAY_MS)
            if (!SplitScreenService.toggleSplitScreen()) {
                toast(getString(R.string.split_failed))
                return@launch
            }
            delay(SPLIT_STEP_DELAY_MS)
            startActivity(
                bottom.addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_MULTIPLE_TASK or
                        Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT,
                ),
            )
        }
    }

    private fun launchIntentFor(packageName: String): Intent? = packageManager.getLaunchIntentForPackage(packageName)

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()


    private fun openTask(item: TaskWithWebViews) {
        if (!OverlayPermission.isGranted(this)) return
        val windows = mutableMapOf<Long, OverlayWindow>()
        webViewWindows[item.task.id] = windows
        item.webViews.sortedBy { it.position }.forEach { webView ->
            windows[webView.id] = showWebViewWindow(item.task.id, webView)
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

    private fun showWebViewWindow(taskId: Long, webView: TaskWebViewEntity): OverlayWindow {
        val bounds = getSystemService(WindowManager::class.java).currentWindowMetrics.bounds
        val rect = windowRect(
            webView.x, webView.y, webView.width, webView.height,
            bounds.width(), bounds.height(),
        )
        val params = WindowManager.LayoutParams(
            rect.width,
            rect.height,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            // 포커스는 받아서 웹 페이지의 입력창을 쓸 수 있게 하고, 창 바깥 터치는 아래 앱이 받는다.
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = rect.x
            y = rect.y
        }
        var current = rect
        var window: OverlayWindow? = null
        val density = resources.displayMetrics.density
        val minSize = (MIN_WINDOW_DP * density).toInt()
        window = addOverlayWindow(params) {
            MoaTabTheme {
                WebViewPanel(
                    url = webView.url,
                    onOpenInBrowser = { openInBrowser(webView.url) },
                    onCopyLink = { copyLink(webView.url) },
                    onClose = { closeWebView(taskId, webView.id) },
                    onMove = { dx, dy ->
                        current = moved(current, dx, dy, bounds.width(), bounds.height())
                        window?.update(current)
                    },
                    onResize = { dx, dy ->
                        current = resized(current, dx, dy, minSize, minSize, bounds.width(), bounds.height())
                        window?.update(current)
                    },
                )
            }
        }
        return requireNotNull(window)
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
        private const val CHANNEL_ID = "overlay"
        private const val NOTIFICATION_ID = 1
        private const val MIN_WINDOW_DP = 160
        private const val SPLIT_STEP_DELAY_MS = 800L

        fun start(context: Context) {
            ContextCompat.startForegroundService(context, Intent(context, OverlayService::class.java))
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, OverlayService::class.java))
        }
    }
}
