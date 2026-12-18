package com.wuji.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wuji.app.data.Project
import com.wuji.app.data.ProjectStore
import com.wuji.app.data.money
import com.wuji.app.data.monthKey
import com.wuji.app.data.today
import com.wuji.app.ui.components.EmptyState
import com.wuji.app.ui.components.KpiTile
import com.wuji.app.ui.components.PageHeader
import com.wuji.app.ui.theme.CircleIconButton
import com.wuji.app.ui.theme.GlassCard
import com.wuji.app.ui.theme.LocalPalette
import com.wuji.app.ui.theme.errorColor
import com.wuji.app.ui.theme.SectionLabel
import com.wuji.app.ui.theme.TiltGlowOverlay
import com.wuji.app.ui.theme.rememberTiltState
import com.wuji.app.ui.theme.tiltGlowClickable

/** 净利颜色：赚了用品牌色，亏了用错误色 */
@Composable
fun profitColor(v: Double): Color {
    val p = LocalPalette.current
    return if (v < 0) p.errorColor else p.accentInk
}

/** 项目列表页：顶部合计 + 项目卡片列表 */
@Composable
fun ProjectScreen(
    onOpenProject: (String) -> Unit,
    onAddProject: () -> Unit,
    onOpenItemsMenu: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
) {
    val p = LocalPalette.current
    val projects = ProjectStore.projects
    var menuOpen by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        PageHeader(
            "项目",
            leading = {
                Box {
                    CircleIconButton(Icons.Outlined.MoreVert, { menuOpen = true })
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                        containerColor = p.panel,
                    ) {
                        DropdownMenuItem(
                            text = { Text("物品总览", color = p.onCard, fontSize = 14.sp) },
                            onClick = { menuOpen = false; onOpenItemsMenu() },
                        )
                        DropdownMenuItem(
                            text = { Text("设置", color = p.onCard, fontSize = 14.sp) },
                            onClick = { menuOpen = false; onOpenSettings() },
                        )
                    }
                }
            },
        ) {
            CircleIconButton(Icons.Filled.Add, onAddProject, filled = true)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 108.dp),
        ) {
            if (projects.isEmpty()) {
                item {
                    Box(Modifier.padding(horizontal = 12.dp)) {
                        EmptyState(
                            icon = Icons.Outlined.AccountBalanceWallet,
                            title = "还没有项目",
                            subtitle = "每条业务线建一个项目，记下每笔收入和支出，就能看清到底赚不赚钱",
                            actionText = "新建项目",
                            onAction = onAddProject,
                        )
                    }
                }
                return@LazyColumn
            }

            item {
                val all = ProjectStore.projects.map { ProjectStore.statsOf(it) }
                val mk = monthKey(today())
                val allEntries = ProjectStore.entries
                val monthInc = allEntries.filter { it.isIncome && monthKey(it.date) == mk }.sumOf { it.amount }
                val monthExp = allEntries.filter { !it.isIncome && monthKey(it.date) == mk }.sumOf { it.amount }
                GlassCard(modifier = Modifier.padding(horizontal = 12.dp)) {
                    Text("全部项目合计", color = p.onCardSub, fontSize = 12.5.sp)
                    Row(
                        Modifier.fillMaxWidth().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        KpiTile(
                            "总收入", money(all.sumOf { it.income }), "共 ${projects.size} 个项目",
                            modifier = Modifier.weight(1f), highlight = true,
                        )
                        KpiTile("总支出", money(all.sumOf { it.expense }), "含推广/佣金等",
                            modifier = Modifier.weight(1f))
                    }
                    Row(
                        Modifier.fillMaxWidth().padding(top = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        KpiTile(
                            "净利润", money(all.sumOf { it.profit }), "收入 - 支出",
                            modifier = Modifier.weight(1f),
                        )
                        KpiTile(
                            "本月", money(monthInc - monthExp), "收 ${money(monthInc)} · 支 ${money(monthExp)}",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            item { SectionLabel("项目") }

            items(projects, key = { it.id }) { project ->
                ProjectCard(project) { onOpenProject(project.id) }
            }
        }
    }
}

@Composable
private fun ProjectCard(project: Project, onClick: () -> Unit) {
    val p = LocalPalette.current
    val tilt = rememberTiltState()
    val stats = ProjectStore.statsOf(project)
    Box(
        Modifier
            .padding(horizontal = 12.dp, vertical = 5.dp)
            .tiltGlowClickable(tilt, onClick)
    ) {
        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(p.onFill)
                        .border(0.8.dp, p.stroke.copy(alpha = 0.8f), RoundedCornerShape(13.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        project.name.take(1),
                        color = p.ink.copy(alpha = 0.62f),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(project.name, color = p.onCard, fontSize = 16.sp)
                    Text(
                        "开始 ${project.start.ifBlank { "未填" }} · 已 ${stats.months} 个月",
                        color = p.onCardSub,
                        fontSize = 11.5.sp,
                        modifier = Modifier.padding(top = 3.dp),
                    )
                }
                Text(
                    money(stats.profit),
                    color = profitColor(stats.profit),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ProjectMiniStat("总营收", money(stats.income), Modifier.weight(1f))
                ProjectMiniStat("总支出", money(stats.expense), Modifier.weight(1f))
                ProjectMiniStat("月均营收", money(stats.avgIncome), Modifier.weight(1f))
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ProjectMiniStat(
                    "本月收入", money(stats.monthIncome), Modifier.weight(1f),
                )
                ProjectMiniStat(
                    "本月支出", money(stats.monthExpense), Modifier.weight(1f),
                )
                ProjectMiniStat(
                    "本月净利", money(stats.monthProfit), Modifier.weight(1f),
                    valueColor = profitColor(stats.monthProfit),
                )
            }
        }
        TiltGlowOverlay(tilt)
    }
}

@Composable
private fun ProjectMiniStat(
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
            .padding(horizontal = 8.dp, vertical = 7.dp),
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
