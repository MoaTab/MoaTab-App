package com.moatab.app.ui.tasks

import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import com.moatab.app.icon.TaskIconFiles
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** 저장된 아이콘 이미지를 읽는다. 이름이 없거나 파일이 없으면 null(색 아이콘으로 대신 그린다). */
@Composable
internal fun rememberTaskIconBitmap(fileName: String?): ImageBitmap? {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(initialValue = null, fileName) {
        value = if (fileName == null) {
            null
        } else {
            withContext(Dispatchers.IO) {
                BitmapFactory.decodeFile(TaskIconFiles.file(context, fileName).path)?.asImageBitmap()
            }
        }
    }
    return bitmap
}
