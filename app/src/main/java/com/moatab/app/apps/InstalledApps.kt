package com.moatab.app.apps

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.Collator
import javax.inject.Inject
import javax.inject.Singleton

/** 화면 분할로 실행할 수 있는 설치된 앱. */
data class InstalledApp(val packageName: String, val label: String)

/** 검색어가 앱 이름이나 패키지 이름에 들어 있는 앱만 남긴다. 빈 검색어는 전부. */
fun List<InstalledApp>.filterByQuery(query: String): List<InstalledApp> {
    val q = query.trim()
    if (q.isEmpty()) return this
    return filter { it.label.contains(q, ignoreCase = true) || it.packageName.contains(q, ignoreCase = true) }
}

/** 런처에 보이는 앱 목록과 아이콘. 패키지 목록 조회는 매니페스트 `<queries>` 로 허용돼 있다. */
@Singleton
class InstalledAppsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    /** 이름순(가나다·ABC)으로 정렬한 런처 앱. MoaTab 자신은 뺀다. */
    suspend fun load(): List<InstalledApp> = withContext(Dispatchers.Default) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val collator = Collator.getInstance()
        pm.queryIntentActivities(intent, 0)
            .map { InstalledApp(it.activityInfo.packageName, it.loadLabel(pm).toString()) }
            .filter { it.packageName != context.packageName }
            .distinctBy { it.packageName }
            .sortedWith { a, b -> collator.compare(a.label, b.label) }
    }

    /** 앱 아이콘을 비트맵으로 그린다. 없는 앱이면 null. */
    suspend fun icon(packageName: String, sizePx: Int): Bitmap? = withContext(Dispatchers.Default) {
        try {
            context.packageManager.getApplicationIcon(packageName).toBitmapOfSize(sizePx)
        } catch (_: Exception) {
            null
        }
    }
}

private fun Drawable.toBitmapOfSize(size: Int): Bitmap {
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    setBounds(0, 0, size, size)
    draw(canvas)
    return bitmap
}
