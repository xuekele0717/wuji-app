package com.wuji.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.wuji.app.data.today
import com.wuji.app.ui.theme.GlassPill
import com.wuji.app.ui.theme.LocalPalette
import java.util.Calendar

private const val ITEM_H = 48
private const val VISIBLE = 5

/** 只读的“日期域”：标签常显在框内上沿，值在下方；点击弹出年/月/日三列滚动选择。 */
@Composable
fun WheelDateField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    allowClear: Boolean = false,
) {
    val p = LocalPalette.current
    var open by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(p.field)
            .border(0.9.dp, p.stroke, shape)
            .clickable { open = true }
            .padding(horizontal = 16.dp, vertical = 9.dp),
    ) {
        Text(label, color = p.inkSub, fontSize = 11.5.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                value.ifBlank { "选择日期" },
                color = if (value.isBlank()) p.inkSub else p.ink,
                fontSize = 16.sp,
                modifier = Modifier.weight(1f).padding(top = 2.dp),
            )
            Icon(Icons.Outlined.ExpandMore, null, Modifier.size(18.dp), tint = p.inkSub)
        }
    }
    if (open) {
        WheelDateDialog(
            initial = value,
            onDismiss = { open = false },
            onClear = if (allowClear) ({ onValueChange(""); open = false }) else null,
            onConfirm = { onValueChange(it); open = false },
        )
    }
}

/** 年 / 月 / 日 三列滚轮。 */
@Composable
fun WheelDateDialog(
    initial: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
    onClear: (() -> Unit)? = null,
) {
    val p = LocalPalette.current
    val cal = remember { Calendar.getInstance() }
    val parts = initial.split("-")
    val iy = parts.getOrNull(0)?.toIntOrNull() ?: cal.get(Calendar.YEAR)
    val im = parts.getOrNull(1)?.toIntOrNull() ?: (cal.get(Calendar.MONTH) + 1)
    val id = parts.getOrNull(2)?.toIntOrNull() ?: cal.get(Calendar.DAY_OF_MONTH)

    val thisYear = Calendar.getInstance().get(Calendar.YEAR)
    val years = remember { (thisYear - 60..thisYear + 1).toList() }
    var yi by remember { mutableIntStateOf(years.indexOf(iy).coerceAtLeast(0)) }
    var mi by remember { mutableIntStateOf((im - 1).coerceIn(0, 11)) }
    var di by remember { mutableIntStateOf((id - 1).coerceAtLeast(0)) }

    val year = years[yi]
    val month = mi + 1
    val dayCount = remember(year, month) { daysIn(year, month) }
    LaunchedEffect(dayCount) { if (di > dayCount - 1) di = dayCount - 1 }
    val days = remember(dayCount) { (1..dayCount).map { it.toString() } }

    // usePlatformDefaultWidth = false：否则 Dialog 会被限制在约 280dp，三列滚轮挤在一起
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .wrapContentHeight(),
            shape = RoundedCornerShape(28.dp),
            color = p.panel,
            border = androidx.compose.foundation.BorderStroke(0.9.dp, p.stroke),
            shadowElevation = 20.dp,
        ) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 22.dp)) {
                Text("选择日期", color = p.ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Row(
                    Modifier.fillMaxWidth().padding(top = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Wheel(listOf("年").let { _ -> years.map { "$it 年" } }, yi, { yi = it }, Modifier.weight(1.2f))
                    Wheel((1..12).map { "$it 月" }, mi, { mi = it }, Modifier.weight(1f))
                    Wheel(days.map { "$it 日" }, di.coerceIn(0, days.size - 1), { di = it }, Modifier.weight(1f))
                }
                Row(
                    Modifier.fillMaxWidth().padding(top = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    GlassPill("今天", false, {
                        val c = Calendar.getInstance()
                        yi = years.indexOf(c.get(Calendar.YEAR)).coerceAtLeast(0)
                        mi = c.get(Calendar.MONTH)
                        di = c.get(Calendar.DAY_OF_MONTH) - 1
                    })
                    if (onClear != null) GlassPill("清空", false, onClear)
                    Box(Modifier.weight(1f))
                    GlassPill("取消", false, onDismiss)
                    GlassPill(
                        "确定", true,
                        {
                            onConfirm(
                                "%04d-%02d-%02d".format(year, month, di + 1)
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun Wheel(
    items: List<String>,
    index: Int,
    onIndexChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalPalette.current
    // contentPadding 让首项从中间偏上开始，视觉正中就是 firstVisibleItemIndex 本身
    val state = rememberLazyListState(initialFirstVisibleItemIndex = index.coerceIn(0, items.lastIndex))
    val fling = rememberSnapFlingBehavior(lazyListState = state)
    val center by remember {
        derivedStateOf { state.firstVisibleItemIndex.coerceIn(0, items.lastIndex) }
    }
    LaunchedEffect(center) { onIndexChange(center) }

    Box(
        modifier
            .height((ITEM_H * VISIBLE).dp)
            .clip(RoundedCornerShape(14.dp))
            .background(p.field)
            .border(0.8.dp, p.stroke, RoundedCornerShape(14.dp)),
    ) {
        // 中间高亮带
        Box(
            Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .height(ITEM_H.dp)
                .padding(horizontal = 4.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(p.accent.copy(alpha = 0.22f)),
        )
        LazyColumn(
            state = state,
            flingBehavior = fling,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = (ITEM_H * (VISIBLE / 2)).dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(items.size) { i ->
                val on = i == center
                Box(
                    Modifier.fillMaxWidth().height(ITEM_H.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        items[i],
                        color = if (on) p.ink else p.inkSub.copy(alpha = 0.65f),
                        fontSize = if (on) 15.sp else 13.5.sp,
                        fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        // 上下渐隐
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height((ITEM_H * 1.6f).dp)
                .background(
                    Brush.verticalGradient(
                        listOf(p.panel, p.panel.copy(alpha = 0f)),
                    )
                ),
        )
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height((ITEM_H * 1.6f).dp)
                .background(
                    Brush.verticalGradient(
                        listOf(p.panel.copy(alpha = 0f), p.panel),
                    )
                ),
        )
    }
}

/** 可选的“时间域”：点击弹出时/分两列滚轮；可清空表示未填。 */
@Composable
fun WheelTimeField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    allowClear: Boolean = true,
) {
    val p = LocalPalette.current
    var open by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(p.field)
            .border(0.9.dp, p.stroke, shape)
            .clickable { open = true }
            .padding(horizontal = 16.dp, vertical = 9.dp),
    ) {
        Text(label, color = p.inkSub, fontSize = 11.5.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                value.ifBlank { "选择时间" },
                color = if (value.isBlank()) p.inkSub else p.ink,
                fontSize = 16.sp,
                modifier = Modifier.weight(1f).padding(top = 2.dp),
            )
            Icon(Icons.Outlined.ExpandMore, null, Modifier.size(18.dp), tint = p.inkSub)
        }
    }
    if (open) {
        WheelTimeDialog(
            initial = value,
            onDismiss = { open = false },
            onClear = if (allowClear) ({ onValueChange(""); open = false }) else null,
            onConfirm = { onValueChange(it); open = false },
        )
    }
}

/** 时 / 分 两列滚轮。 */
@Composable
fun WheelTimeDialog(
    initial: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
    onClear: (() -> Unit)? = null,
) {
    val p = LocalPalette.current
    val cal = remember { Calendar.getInstance() }
    val parts = initial.trim().split(":")
    val ih = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: cal.get(Calendar.HOUR_OF_DAY)
    val im = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: cal.get(Calendar.MINUTE)
    var hi by remember { mutableIntStateOf(ih) }
    var mi by remember { mutableIntStateOf(im) }
    val hours = remember { (0..23).map { "%02d".format(it) } }
    val minutes = remember { (0..59).map { "%02d".format(it) } }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.72f)
                .wrapContentHeight(),
            shape = RoundedCornerShape(28.dp),
            color = p.panel,
            border = androidx.compose.foundation.BorderStroke(0.9.dp, p.stroke),
            shadowElevation = 20.dp,
        ) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 22.dp)) {
                Text("选择时间", color = p.ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Row(
                    Modifier.fillMaxWidth().padding(top = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Wheel(hours.map { "$it 时" }, hi, { hi = it }, Modifier.weight(1f))
                    Wheel(minutes.map { "$it 分" }, mi, { mi = it }, Modifier.weight(1f))
                }
                Row(
                    Modifier.fillMaxWidth().padding(top = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    GlassPill("现在", false, {
                        val c = Calendar.getInstance()
                        hi = c.get(Calendar.HOUR_OF_DAY)
                        mi = c.get(Calendar.MINUTE)
                    })
                    if (onClear != null) GlassPill("清空", false, onClear)
                    Box(Modifier.weight(1f))
                    GlassPill("取消", false, onDismiss)
                    GlassPill("确定", true, { onConfirm("%02d:%02d".format(hi, mi)) })
                }
            }
        }
    }
}

private fun daysIn(year: Int, month: Int): Int {
    val c = Calendar.getInstance()
    c.set(Calendar.YEAR, year)
    c.set(Calendar.MONTH, month - 1)
    return c.getActualMaximum(Calendar.DAY_OF_MONTH)
}

/** 无界面依赖的默认值，避免调用处重复写。 */
fun defaultDate(): String = today()
