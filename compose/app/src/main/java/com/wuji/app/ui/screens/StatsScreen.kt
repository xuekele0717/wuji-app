package com.wuji.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wuji.app.data.ItemStore
import com.wuji.app.data.monthKey
import com.wuji.app.data.money
import com.wuji.app.data.money2
import com.wuji.app.data.perDayCost
import com.wuji.app.data.recentMonths
import com.wuji.app.ui.components.KpiTile
import com.wuji.app.ui.components.PageHeader
import com.wuji.app.ui.components.RatioBar
import com.wuji.app.ui.theme.GlassCard
import com.wuji.app.ui.theme.GlassRow
import com.wuji.app.ui.theme.LocalPalette
import com.wuji.app.ui.theme.SectionLabel

@Composable
fun StatsScreen() {
    val p = LocalPalette.current
    val items = ItemStore.items

    Column(Modifier.fillMaxSize()) {
        PageHeader("统计")
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 108.dp),
        ) {
            item {
                GlassCard(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    contentPadding = 12,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiTile(
                            "净成本", money(ItemStore.netTotal()), "含支出、减去收入",
                            modifier = Modifier.weight(1f), highlight = true,
                        )
                        KpiTile(
                            "物品数", "${items.size} 项",
                            "共 ${ItemStore.units()} 件",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            item { SectionLabel("按分类") }
            item {
                GlassCard(modifier = Modifier.padding(horizontal = 12.dp)) {
                    val total = ItemStore.total().coerceAtLeast(1.0)
                    val byCat = ItemStore.byCategory()
                    if (byCat.isEmpty()) {
                        Text("还没有数据", color = p.onCardSub, fontSize = 13.sp)
                    }
                    byCat.forEach { (cat, v) ->
                        RatioBar(cat, v, (v / total).toFloat(), items.count { it.category == cat })
                    }
                }
            }

            item { SectionLabel("近 6 个月购入") }
            item {
                GlassCard(modifier = Modifier.padding(horizontal = 12.dp)) {
                    val months = recentMonths(6)
                    val sums = months.map { m -> items.filter { monthKey(it.date) == m }.sumOf { it.line } }
                    val peak = (sums.maxOrNull() ?: 0.0).coerceAtLeast(1.0)
                    Row(
                        Modifier.fillMaxWidth().height(130.dp).padding(top = 8.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        months.forEachIndexed { i, m ->
                            val h = (sums[i] / peak * 88).coerceAtLeast(if (sums[i] > 0) 4.0 else 2.0).toFloat()
                            Column(
                                Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom,
                            ) {
                                Text(
                                    if (sums[i] > 0) money(sums[i]).removePrefix("¥") else "",
                                    color = p.onCardSub,
                                    fontSize = 9.5.sp,
                                    maxLines = 1,
                                )
                                Box(
                                    Modifier
                                        .padding(top = 3.dp)
                                        .fillMaxWidth()
                                        .height(h.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (sums[i] > 0) p.accent else p.cardAlt)
                                )
                                Text(
                                    m.substring(5) + "月",
                                    color = p.onCardSub,
                                    fontSize = 10.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                            }
                        }
                    }
                }
            }

            item { SectionLabel("凭证与成本") }
            item {
                GlassCard(modifier = Modifier.padding(horizontal = 12.dp), contentPadding = 0) {
                    GlassRow(
                        "凭证总数", value = "${ItemStore.proofCount()} 张",
                        subtitle = "${items.count { it.proofs.isNotEmpty() }} 件物品已上传",
                        showDivider = true,
                    )
                    GlassRow(
                        "缺凭证", value = "${ItemStore.noProofCount()} 件",
                        subtitle = "还没有上传发票或购买记录",
                        showDivider = true,
                    )
                    val perDay = items.sumOf { perDayCost(it.netCost, it.date, it.useStart, it.useEnd) }
                    GlassRow("合计日均", value = money2(perDay))
                }
            }
        }
    }
}
