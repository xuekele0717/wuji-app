package com.wuji.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wuji.app.data.Entry
import com.wuji.app.data.MonthRow
import com.wuji.app.data.Project
import com.wuji.app.data.ProjectStore
import com.wuji.app.data.money
import com.wuji.app.ui.components.EmptyState
import com.wuji.app.ui.theme.CircleIconButton
import com.wuji.app.ui.theme.GlassCard
import com.wuji.app.ui.theme.LocalPalette
import com.wuji.app.ui.theme.errorColor
import com.wuji.app.ui.theme.SectionLabel

/** 项目详情：盈亏概览 + 月度趋势 + 自然月账本 + 流水 */
@Composable
fun ProjectDetailScreen(
    projectId: String,
    onBack: () -> Unit,
    onEditProject: () -> Unit,
    onAddEntry: () -> Unit,
    onEditEntry: (String) -> Unit,
) {
    val p = LocalPalette.current
    val project: Project? = ProjectStore.findProject(projectId)
    if (project == null) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.padding(start = 18.dp, top = 10.dp)) {
                CircleIconButton(Icons.AutoMirrored.Outlined.ArrowBack, onBack)
            }
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("项目已不存在", color = p.onCardSub, fontSize = 14.sp)
            }
        }
        return
    }

    val stats = ProjectStore.statsOf(project)
    val entries = ProjectStore.entriesOf(project.id)
    val months = ProjectStore.ledgerMonths(project)
    var menuOpen by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircleIconButton(Icons.AutoMirrored.Outlined.ArrowBack, onBack)
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(
                    project.name,
                    color = p.ink,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
                Text(
                    "开始 ${project.start.ifBlank { "未填" }} · 已 ${stats.months} 个月",
                    color = p.ink.copy(alpha = 0.62f),
                    fontSize = 11.5.sp,
                )
            }
            Box {
                CircleIconButton(Icons.Outlined.MoreVert, { menuOpen = true })
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false },
                    containerColor = p.panel,
                ) {
                    DropdownMenuItem(
                        text = { Text("编辑项目", color = p.onCard, fontSize = 14.sp) },
                        onClick = { menuOpen = false; onEditProject() },
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                GlassCard(contentPadding = 16) {
                    Text("累计盈亏", color = p.onCardSub, fontSize = 11.5.sp)
                    Text(
                        money(stats.profit),
                        color = profitColor(stats.profit),
                        fontSize = 30.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                    Text(
                        "总营收 ${money(stats.income)} · 总支出 ${money(stats.expense)}",
                        color = p.onCardSub,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    Row(
                        Modifier.fillMaxWidth().padding(top = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DetailStat("月均营收", money(stats.avgIncome), Modifier.weight(1f))
                        DetailStat("本月收入", money(stats.monthIncome), Modifier.weight(1f))
                        DetailStat("本月净利", money(stats.monthProfit), Modifier.weight(1f), profitColor(stats.monthProfit))
                    }
                    Row(
                        Modifier.fillMaxWidth().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DetailStat("本月支出", money(stats.monthExpense), Modifier.weight(1f))
                        DetailStat("已运营", "${stats.months} 个月", Modifier.weight(1f))
                        DetailStat("流水笔数", "${entries.size} 笔", Modifier.weight(1f))
                    }
                }
            }

            if (months.size >= 2) {
                item {
                    GlassCard(contentPadding = 16) {
                        Text("月度净利趋势", color = p.onCardSub, fontSize = 11.5.sp)
                        Sparkline(
                            values = months.reversed().map { it.profit },
                            labels = months.reversed().map { it.month },
                            modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(56.dp),
                        )
                        val total = months.sumOf { it.profit }
                        Text(
                            "近 ${months.size} 个月累计净利 ${money(total)}",
                            color = p.onCardSub,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                }
            }

            item { SectionLabel("自然月账本") }
            if (months.isEmpty()) {
                item {
                    Text(
                        "还没有流水，先记一笔收入和支出",
                        color = p.onCardSub,
                        fontSize = 12.5.sp,
                        modifier = Modifier.padding(horizontal = 14.dp),
                    )
                }
            } else {
                item {
                    GlassCard(contentPadding = 0) {
                        months.forEachIndexed { i, row ->
                            MonthLedgerRow(row, showDivider = i != months.lastIndex)
                        }
                    }
                }
            }

            item { SectionLabel("流水明细") }
            if (entries.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Filled.Add,
                        title = "还没有流水",
                        subtitle = "每笔收入、推广费、佣金都记下来，盈亏才算得准",
                        actionText = "记一笔",
                        onAction = onAddEntry,
                    )
                }
            } else {
                items(entries, key = { it.id }) { e ->
                    EntryRow(e) { onEditEntry(e.id) }
                }
            }
        }
    }

    // 悬浮记一笔
    Box(
        Modifier
            .fillMaxSize()
            .padding(end = 20.dp, bottom = 24.dp),
        contentAlignment = Alignment.BottomEnd,
    ) {
        CircleIconButton(Icons.Filled.Add, onAddEntry, filled = true)
    }
}

@Composable
private fun DetailStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color? = null,
) {
    val p = LocalPalette.current
    Column(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(p.onFill)
            .border(0.7.dp, p.stroke.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
            .padding(horizontal = 9.dp, vertical = 8.dp),
    ) {
        Text(label, color = p.onCardSub, fontSize = 10.5.sp)
        Text(
            value,
            color = valueColor ?: p.onCard,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 2.dp),
            maxLines = 1,
        )
    }
}

@Composable
private fun MonthLedgerRow(row: MonthRow, showDivider: Boolean) {
    val p = LocalPalette.current
    Column(Modifier.padding(horizontal = 14.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(row.month, color = p.onCard, fontSize = 13.5.sp, modifier = Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    money(row.profit),
                    color = if (row.profit < 0) p.errorColor else p.accentInk,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    "收 ${money(row.income)} · 支 ${money(row.expense)}",
                    color = p.onCardSub,
                    fontSize = 10.5.sp,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        if (showDivider) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(0.7.dp)
                    .background(p.stroke.copy(alpha = 0.55f))
            )
        }
    }
}

@Composable
private fun EntryRow(e: Entry, onClick: () -> Unit) {
    val p = LocalPalette.current
    Column(Modifier.padding(horizontal = 14.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onClick)
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (e.isIncome) p.accent.copy(alpha = 0.16f) else p.errorColor.copy(alpha = 0.12f)
                    )
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(
                    if (e.isIncome) "收" else "支",
                    color = if (e.isIncome) p.accentInk else p.errorColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text(
                    listOf(e.category, e.platform).filter { it.isNotBlank() }.joinToString(" · "),
                    color = p.onCard,
                    fontSize = 13.5.sp,
                )
                Text(
                    listOf(e.date + (if (e.time.isNotBlank()) " ${e.time}" else ""), e.note, e.orderNo.takeIf { it.isNotBlank() }?.let { "单号 $it" })
                        .filter { !it.isNullOrBlank() }
                        .joinToString(" · "),
                    color = p.onCardSub,
                    fontSize = 11.sp,
                    maxLines = 1,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            Text(
                (if (e.isIncome) "+" else "-") + money(e.amount),
                color = if (e.isIncome) p.accentInk else p.onCard,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(0.6.dp)
                .background(p.stroke.copy(alpha = 0.45f))
        )
    }
}

/**
 * 迷你趋势线（7 点以内）：高 56、PAD=6，三次贝塞尔平滑（cx 取相邻中点），
 * 面积渐变 30%→0，末点 r3 圆点 + r5 halo 26%，按住显示读数气泡。
 */
@Composable
fun Sparkline(
    values: List<Double>,
    labels: List<String> = emptyList(),
    modifier: Modifier = Modifier,
) {
    if (values.isEmpty()) return
    val p = LocalPalette.current
    val lineColor = p.accentInk
    val bgColor = p.panel
    val textColor = p.onCard
    var pressed by remember { mutableStateOf<Int?>(null) }

    val desc = "趋势图，共 ${values.size} 个点，" +
        values.mapIndexed { i, v ->
            (labels.getOrNull(i)?.let { "$it " } ?: "") + "¥%.2f".format(v)
        }.joinToString("，")

    Box(modifier.semantics { contentDescription = desc }) {
        Canvas(
            Modifier
                .fillMaxSize()
                .pointerInput(values) {
                    detectTapGestures(
                        onPress = { off ->
                            fun idx(x: Float): Int {
                                if (values.size == 1) return 0
                                val step = size.width / (values.size - 1).toFloat()
                                return ((off.x + step / 2) / step).toInt().coerceIn(0, values.lastIndex)
                            }
                            pressed = idx(off.x)
                            tryAwaitRelease()
                            pressed = null
                        },
                    )
                }
        ) {
            val pad = 6.dp.toPx()
            val h = size.height
            val w = size.width
            val minV = values.minOrNull() ?: 0.0
            val maxV = values.maxOrNull() ?: 0.0
            val span = (maxV - minV).takeIf { it > 0.000001 } ?: 1.0
            val pts = values.mapIndexed { i, v ->
                val x = if (values.size == 1) w / 2f else pad + i * (w - pad * 2) / (values.size - 1)
                val y = h - pad - ((v - minV) / span * (h - pad * 2 - 4f)).toFloat()
                Offset(x, y)
            }
            if (pts.size == 1) {
                drawCircle(lineColor, radius = 4.dp.toPx(), center = pts[0])
                return@Canvas
            }
            val path = Path()
            path.moveTo(pts[0].x, pts[0].y)
            for (i in 1 until pts.size) {
                val prev = pts[i - 1]
                val cur = pts[i]
                val cx = (prev.x + cur.x) / 2f
                path.cubicTo(cx, prev.y, cx, cur.y, cur.x, cur.y)
            }
            val area = Path().apply {
                addPath(path)
                lineTo(pts.last().x, h)
                lineTo(pts.first().x, h)
                close()
            }
            drawPath(
                area,
                Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.30f), lineColor.copy(alpha = 0f)),
                    startY = 0f,
                    endY = h,
                ),
            )
            drawPath(
                path,
                lineColor,
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            val last = pts.last()
            drawCircle(lineColor.copy(alpha = 0.26f), radius = 5.dp.toPx(), center = last)
            drawCircle(lineColor, radius = 3.dp.toPx(), center = last)

            pressed?.let { i ->
                val pt = pts[i.coerceIn(0, pts.lastIndex)]
                drawLine(
                    p.stroke.copy(alpha = 0.35f),
                    Offset(pt.x, 0f),
                    Offset(pt.x, h),
                    strokeWidth = 1.dp.toPx(),
                )
                drawCircle(lineColor, radius = 3.5.dp.toPx(), center = pt)
            }
        }

        // 读数气泡：底色 text，字色 bg，圆角 6，padding 3/7，字号 8.5
        pressed?.let { i ->
            val idx = i.coerceIn(0, values.lastIndex)
            val stepFrac = if (values.size <= 1) 0.5f else idx / (values.size - 1f)
            Column(
                Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 0.dp)
                    .fillMaxWidth(),
                horizontalAlignment = if (stepFrac < 0.34f) Alignment.Start
                else if (stepFrac > 0.66f) Alignment.End else Alignment.CenterHorizontally,
            ) {
                Column(
                    Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(textColor)
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                ) {
                    val label = labels.getOrNull(idx)
                    if (!label.isNullOrBlank()) {
                        Text(
                            label,
                            color = bgColor.copy(alpha = 0.72f),
                            fontSize = 8.5.sp,
                            lineHeight = 10.sp,
                        )
                    }
                    Text(
                        money(values[idx]),
                        color = bgColor,
                        fontSize = 8.5.sp,
                        lineHeight = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}
