package com.moatab.app.icon

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/** 저장하는 아이콘 한 변(px). 가장 큰 쓰임(퀵 바 원형 아이콘)보다 넉넉하게. */
const val ICON_STORE_SIZE = 256

/** 원본 이미지를 이 크기보다 작게는 줄여 읽지 않는다(메모리 절약용 샘플링 목표). */
private const val DECODE_TARGET = 1024

/** 가운데를 정사각형으로 자를 때의 왼쪽·위·한 변. */
data class SquareCrop(val left: Int, val top: Int, val size: Int)

fun centerSquareCrop(width: Int, height: Int): SquareCrop {
    val size = minOf(width, height).coerceAtLeast(1)
    return SquareCrop(left = (width - size) / 2, top = (height - size) / 2, size = size)
}

/** 긴 변이 [target] 이하가 되는 가장 큰 2의 거듭제곱 샘플링 값. */
fun sampleSizeFor(width: Int, height: Int, target: Int): Int {
    var sample = 1
    var longest = maxOf(width, height)
    while (longest / 2 >= target) {
        sample *= 2
        longest /= 2
    }
    return sample
}

/** 사용자가 고른 아이콘 이미지를 앱 내부 저장소에 복사해 두고 지운다. 원본 경로는 저장하지 않는다. */
@Singleton
class TaskIconStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    /** [uri] 이미지를 가운데 정사각형으로 잘라 줄여 저장하고 파일 이름을 돌려준다. 읽지 못하면 null. */
    suspend fun saveFromUri(uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

            val options = BitmapFactory.Options().apply {
                inSampleSize = sampleSizeFor(bounds.outWidth, bounds.outHeight, DECODE_TARGET)
            }
            val decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
                ?: return@withContext null

            val crop = centerSquareCrop(decoded.width, decoded.height)
            val square = Bitmap.createBitmap(decoded, crop.left, crop.top, crop.size, crop.size)
            val scaled = Bitmap.createScaledBitmap(square, ICON_STORE_SIZE, ICON_STORE_SIZE, true)

            val name = "${UUID.randomUUID()}.png"
            TaskIconFiles.file(context, name).also { it.parentFile?.mkdirs() }.outputStream().use {
                scaled.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
            name
        } catch (_: Exception) {
            null
        }
    }

    fun delete(name: String?) {
        if (name == null) return
        TaskIconFiles.file(context, name).delete()
    }
}

/** 저장된 아이콘 이미지 파일 위치. */
object TaskIconFiles {
    fun file(context: Context, name: String): File = File(File(context.filesDir, "task_icons"), name)
}
