package com.wuji.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.wuji.app.data.ImageStore
import com.wuji.app.ui.theme.CircleIconButton

/**
 * 凭证查看：全屏、可双指缩放 / 双击放大、左右翻页、保存到相册。
 * 用 Dialog 而不是页面跳转 —— 返回键天然关闭，不会把用户带出应用。
 */
@Composable
fun ProofViewer(
    paths: List<String>,
    index: Int,
    name: String,
    onIndexChange: (Int) -> Unit,
    onClose: () -> Unit,
) {
    if (paths.isEmpty()) return
    val ctx = LocalContext.current
    val safeIndex = index.coerceIn(0, paths.lastIndex)
    val path = paths[safeIndex]
    var scale by remember(path) { mutableFloatStateOf(1f) }
    var offsetX by remember(path) { mutableFloatStateOf(0f) }
    var offsetY by remember(path) { mutableFloatStateOf(0f) }

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color(0xF2100C0A))
        ) {
            val bmp = remember(path) { ImageStore.load(path)?.asImageBitmap() }
            val transformState = rememberTransformableState { zoom, pan, _ ->
                scale = (scale * zoom).coerceIn(1f, 5f)
                if (scale > 1f) {
                    offsetX += pan.x
                    offsetY += pan.y
                } else {
                    offsetX = 0f; offsetY = 0f
                }
            }

            Box(
                Modifier
                    .fillMaxSize()
                    .padding(bottom = 96.dp, top = 60.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (bmp != null) {
                    Image(
                        bmp, null,
                        Modifier
                            .fillMaxSize()
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationX = offsetX,
                                translationY = offsetY,
                            )
                            .pointerInput(path) {
                                detectTapGestures(
                                    onDoubleTap = {
                                        if (scale > 1f) {
                                            scale = 1f; offsetX = 0f; offsetY = 0f
                                        } else scale = 2.5f
                                    }
                                )
                            }
                            .transformable(transformState),
                        contentScale = ContentScale.Fit,
                    )
                } else {
                    Text("图片已丢失", color = Color(0xFFC6B4A6), fontSize = 14.sp)
                }
            }

            // 顶部：关闭 + 页码
            Row(
                Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircleIconButton(Icons.Outlined.Close, onClose)
                Box(Modifier.weight(1f))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0x33FFFFFF),
                ) {
                    Text(
                        "${safeIndex + 1} / ${paths.size}",
                        color = Color.White,
                        fontSize = 12.5.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }

            // 底部操作条
            Row(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (paths.size > 1) {
                    CircleIconButton(
                        Icons.Outlined.ChevronLeft,
                        { onIndexChange((safeIndex - 1 + paths.size) % paths.size) },
                    )
                }
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50)),
                    shape = RoundedCornerShape(50),
                    color = Color(0x33FFFFFF),
                    onClick = {
                        val ok = ImageStore.saveToGallery(ctx, path, "物记-$name-凭证${safeIndex + 1}")
                        ImageStore.toastSaved(ctx, ok)
                    },
                ) {
                    Row(
                        Modifier.padding(vertical = 13.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.Download, null, Modifier.size(18.dp), tint = Color.White)
                        Text(
                            "保存到相册",
                            color = Color.White,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(start = 7.dp),
                        )
                    }
                }
                if (paths.size > 1) {
                    CircleIconButton(
                        Icons.Outlined.ChevronRight,
                        { onIndexChange((safeIndex + 1) % paths.size) },
                    )
                }
            }
        }
    }
}
