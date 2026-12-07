package com.wuji.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.wuji.app.ui.theme.GlassPill
import com.wuji.app.ui.theme.LocalPalette
import java.time.LocalDate
import java.time.YearMonth

/**
 * 「使用时间」：自绘的单月日历范围选择。
 *
 * 为什么不用 Material3 的 DateRangePicker：它在宽屏上会把两个月日历排成堆叠布局，
 * 高度随内容膨胀，一加宽就撑满整屏、把底部按钮挤出屏幕外；配色也得靠覆盖 colorScheme 才能去掉默认紫。
 * 自绘后尺寸固定（7 列等分、每行 44dp），配色直接取自 Palette。
 *
 * 交互：第一次点选出起点，第二次点选出终点；已选好区间后再点，则以该日为新的起点重开。
 */
@Composable
fun RangeDateField(
    label: String,
    start: String,
    end: String,
    onPick: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalPalette.current
    var open by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(16.dp)
    val text = when {
        start.isBlank() && end.isBlank() -> "未设置（按购买日至今天计算）"
        end.isBlank() -> "$start → 至今"
        else -> "$start → $end"
    }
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
                text,
                color = if (start.isBlank()) p.inkSub else p.ink,
                fontSize = 15.sp,
                modifier = Modifier
                    .weight(1f)
                    .padding(top = 2.dp),
            )
            Icon(Icons.Outlined.DateRange, null, Modifier.size(18.dp), tint = p.inkSub)
        }
    }

    if (open) {
        RangeCalendarDialog(
            initialStart = start,
            initialEnd = end,
            onDismiss = { open = false },
            onConfirm = { s, e -> onPick(s, e); open = false },
            onClear = { onPick("", ""); open = false },
        )
    }
}

/** 单月范围日历弹窗。 */
@Composable
fun RangeCalendarDialog(
    initialStart: String,
    initialEnd: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit,
    onClear: () -> Unit,
) {
    val p = LocalPalette.current
    val today = remember { LocalDate.now() }
    var start by remember { mutableStateOf(parseDay(initialStart)) }
    var end by remember { mutableStateOf(parseDay(initialEnd)) }
    var month by remember {
        mutableStateOf(YearMonth.from(start ?: end ?: today))
    }

    val headTxt = when {
        start == null -> "点选开始日期"
        end == null -> "${start!!.format()} 起 · 再点选结束日期"
        else -> "${start!!.format()} → ${end!!.format()}"
    }
    val dayTxt = if (start != null && end != null) {
        "共 ${rangeDays(start!!.format(), end!!.format())} 天"
    } else ""

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.92f),
            shape = RoundedCornerShape(28.dp),
            color = p.panel,
            border = androidx.compose.foundation.BorderStroke(0.9.dp, p.stroke),
            shadowElevation = 22.dp,
        ) {
            Column(Modifier.padding(horizontal = 18.dp, vertical = 18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("使用时间", color = p.ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            headTxt,
                            color = if (start == null) p.inkSub else p.accentInk,
                            fontSize = 13.sp,
                            maxLines = 1,
                            modifier = Modifier.padding(top = 3.dp),
                        )
                        if (dayTxt.isNotEmpty()) {
                            Text(
                                dayTxt,
                                color = p.accentInk,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(top = 1.dp),
                            )
                        }
                    }
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { onClear() }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    ) { Text("清空", color = p.inkSub, fontSize = 13.sp) }
                }

                // 月份切换
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .clickable { month = month.minusMonths(1) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, null, Modifier.size(20.dp), tint = p.ink)
                    }
                    Text(
                        "${month.year} 年 ${month.monthValue} 月",
                        color = p.ink,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .clickable { month = month.plusMonths(1) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, Modifier.size(20.dp), tint = p.ink)
                    }
                }

                // 星期标题
                Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                    listOf("一", "二", "三", "四", "五", "六", "日").forEach { w ->
                        Text(
                            w,
                            color = p.inkFaint,
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                MonthGrid(
                    month = month,
                    start = start,
                    end = end,
                    today = today,
                    onDay = { d ->
                        when {
                            start == null || end != null -> {
                                start = d; end = null
                            }
                            d.isBefore(start) -> {
                                end = start; start = d
                            }
                            else -> end = d
                        }
                    },
                )

                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GlassPill("今天", false, {
                        month = YearMonth.from(today)
                        start = today; end = null
                    })
                    Box(Modifier.weight(1f))
                    GlassPill("取消", false, onDismiss)
                    GlassPill(
                        "确定", true, {
                            val s = start
                            if (s == null) {
                                onConfirm("", "")
                            } else {
                                onConfirm(s.format(), (end ?: s).format())
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthGrid(
    month: YearMonth,
    start: LocalDate?,
    end: LocalDate?,
    today: LocalDate,
    onDay: (LocalDate) -> Unit,
) {
    val p = LocalPalette.current
    val first = month.atDay(1)
    // 周一为第一列：Monday=1 … Sunday=7 → 前导空格 0..6
    val lead = first.dayOfWeek.value - 1
    val days = month.lengthOfMonth()
    val cells = lead + days
    val rows = (cells + 6) / 7

    Column(Modifier.fillMaxWidth().padding(top = 4.dp)) {
        for (r in 0 until rows) {
            Row(Modifier.fillMaxWidth()) {
                for (c in 0 until 7) {
                    val idx = r * 7 + c
                    val dayNo = idx - lead + 1
                    if (dayNo in 1..days) {
                        val d = month.atDay(dayNo)
                        val isStart = start != null && d == start
                        val isEnd = end != null && d == end
                        val inRange = start != null && end != null && d.isAfter(start) && d.isBefore(end)
                        val isToday = d == today
                        Box(
                            Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .padding(2.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    when {
                                        isStart || isEnd -> p.accent
                                        inRange -> p.accent.copy(alpha = 0.24f)
                                        else -> Color.Transparent
                                    }
                                )
                                .clickable { onDay(d) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                dayNo.toString(),
                                color = when {
                                    isStart || isEnd -> p.onAccent
                                    inRange -> p.ink
                                    isToday -> p.accentInk
                                    else -> p.ink
                                },
                                fontSize = 14.sp,
                                fontWeight = if (isStart || isEnd || isToday) FontWeight.SemiBold else FontWeight.Normal,
                            )
                            if (isToday && !isStart && !isEnd) {
                                Box(
                                    Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = 4.dp)
                                        .size(3.dp)
                                        .clip(CircleShape)
                                        .background(p.accentInk),
                                )
                            }
                        }
                    } else {
                        Box(Modifier.weight(1f).aspectRatio(1f))
                    }
                }
            }
        }
    }
}

private fun LocalDate.format(): String = "%04d-%02d-%02d".format(year, monthValue, dayOfMonth)

private fun parseDay(s: String): LocalDate? =
    if (s.isBlank()) null else runCatching { LocalDate.parse(s) }.getOrNull()

/** 计算区间天数（含首尾）；任一为空返回 0。 */
fun rangeDays(start: String, end: String): Int {
    if (start.isBlank() || end.isBlank()) return 0
    return runCatching {
        val a = LocalDate.parse(start)
        val b = LocalDate.parse(end)
        (b.toEpochDay() - a.toEpochDay()).toInt() + 1
    }.getOrDefault(0)
}
