package com.wuji.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wuji.app.data.ItemStore
import com.wuji.app.data.daysSince
import com.wuji.app.data.useDays
import com.wuji.app.data.money
import com.wuji.app.data.money2
import com.wuji.app.data.perDayCost
import com.wuji.app.ui.components.EmptyState
import com.wuji.app.ui.components.KpiTile
import com.wuji.app.ui.components.PageHeader
import com.wuji.app.ui.components.RatioBar
import com.wuji.app.ui.theme.GlassCard
import com.wuji.app.ui.theme.GlassRow
import com.wuji.app.ui.theme.LocalPalette
import com.wuji.app.ui.theme.SectionLabel
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Search
import com.wuji.app.ui.theme.CircleIconButton

@Composable
fun OverviewScreen(onOpenItem: (String) -> Unit, onGoItems: () -> Unit, onSearch: () -> Unit = {}) {
    val p = LocalPalette.current
    val items = ItemStore.items

    Column(Modifier.fillMaxSize()) {
        PageHeader("概览") {
            CircleIconButton(Icons.Outlined.Search, onSearch)
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            if (items.isEmpty()) {
                item {
                    Box(Modifier.padding(horizontal = 12.dp)) {
                        EmptyState(
                            icon = Icons.Outlined.Inventory2,
                            title = "还没有任何物品",
                            subtitle = "记下第一件东西，才知道它每天花你多少钱",
                            actionText = "开始记录",
                            onAction = onGoItems,
                        )
                    }
                }
                return@LazyColumn
            }

            // 总价值
            item {
                GlassCard(modifier = Modifier.padding(12.dp)) {
                    Text("全部物品价值", color = p.onCardSub, fontSize = 13.sp)
                    Text(
                        money(ItemStore.total()),
                        color = p.onCard,
                        fontSize = 34.sp,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    Text(
                        "${items.size} 项 · 共 ${ItemStore.units()} 件 · 净成本 ${money(ItemStore.netTotal())}",
                        color = p.onCardSub,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }

            // 四宫格 KPI
            item {
                val units = ItemStore.units()
                val avg = if (units > 0) ItemStore.total() / units else 0.0
                val best = items.maxByOrNull { it.line }
                val perDay = items.sumOf { perDayCost(it.netCost, it.date, it.useStart, it.useEnd) }
                GlassCard(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    contentPadding = 12,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiTile(
                            "单件均价", money(avg), "按件均摊",
                            modifier = Modifier.weight(1f),
                        )
                        KpiTile(
                            "最高单件", money(best?.line ?: 0.0),
                            best?.name ?: "—",
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        Modifier.padding(top = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        KpiTile(
                            "日均摊薄", money2(perDay),
                            "全部物品合计 / 天",
                            modifier = Modifier.weight(1f),
                            highlight = true,
                        )
                        val oldest = items.filter { it.date.isNotBlank() }.minByOrNull { it.date }
                        KpiTile(
                            "最长使用", if (oldest != null) "${useDays(oldest.date, oldest.useStart, oldest.useEnd)} 天" else "—",
                            oldest?.name ?: "—",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // 分类占比
            item {
                SectionLabel("分类占比")
                GlassCard(modifier = Modifier.padding(horizontal = 12.dp)) {
                    val total = ItemStore.total().coerceAtLeast(1.0)
                    val byCat = ItemStore.byCategory()
                    byCat.forEach { (cat, v) ->
                        val count = items.count { it.category == cat }
                        RatioBar(cat, v, (v / total).toFloat(), count)
                    }
                }
            }

            // 最值钱的几件
            item { SectionLabel("价值 TOP 5") }
            item {
                GlassCard(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    contentPadding = 0,
                ) {
                    val top = ItemStore.top(5)
                    top.forEachIndexed { i, it ->
                        GlassRow(
                            title = "${i + 1}. ${it.name}",
                            subtitle = "${it.category} · ${it.date}",
                            value = money(it.line),
                            showDivider = i != top.lastIndex,
                            onClick = { onOpenItem(it.id) },
                        )
                    }
                }
            }
        }
    }
}
