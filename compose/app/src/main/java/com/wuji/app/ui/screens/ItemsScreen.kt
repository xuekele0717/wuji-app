package com.wuji.app.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Sort
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wuji.app.data.CATEGORIES
import com.wuji.app.data.ImageStore
import com.wuji.app.data.Item
import com.wuji.app.data.ItemStore
import com.wuji.app.data.money
import com.wuji.app.ui.components.EmptyState
import com.wuji.app.ui.components.PageHeader
import com.wuji.app.ui.theme.CircleIconButton
import com.wuji.app.ui.theme.GlassCard
import com.wuji.app.ui.theme.GlassPill
import com.wuji.app.ui.theme.LocalPalette
import com.wuji.app.ui.theme.NumberRoll
import com.wuji.app.ui.theme.TiltGlowOverlay
import com.wuji.app.ui.theme.WaterDropFilter
import com.wuji.app.ui.theme.rememberTiltState
import com.wuji.app.ui.util.Prefs
import com.wuji.app.ui.theme.tiltGlowClickable

private val SORTS = listOf("默认", "价值 高→低", "价值 低→高", "最近购入", "名称")

@Composable
fun ItemsScreen(
    onOpenItem: (String) -> Unit,
    onAdd: () -> Unit,
    onSearch: () -> Unit = {},
    onOpenOverview: () -> Unit = {},
    onOpenStats: () -> Unit = {},
) {
    val p = LocalPalette.current
    // 筛选与排序从 Prefs 读取并落盘，退出 App 后仍是上次的选择
    var filter by remember { mutableStateOf(Prefs.filter) }
    var sort by remember { mutableIntStateOf(Prefs.sort) }
    var sortOpen by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }

    val all = ItemStore.items
    val filtered = if (filter == "全部") all else all.filter { it.category == filter }
    val shown = when (sort) {
        1 -> filtered.sortedByDescending { it.line }
        2 -> filtered.sortedBy { it.line }
        3 -> filtered.sortedByDescending { it.date }
        4 -> filtered.sortedBy { it.name }
        else -> filtered
    }

    Column(Modifier.fillMaxSize()) {
        PageHeader(
            "物记",
            leading = {
                Box {
                    CircleIconButton(Icons.Outlined.MoreVert, { menuOpen = true })
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                        containerColor = p.panel,
                    ) {
                        DropdownMenuItem(
                            text = { Text("总览", color = p.onCard, fontSize = 14.sp) },
                            onClick = { menuOpen = false; onOpenOverview() },
                        )
                        DropdownMenuItem(
                            text = { Text("统计", color = p.onCard, fontSize = 14.sp) },
                            onClick = { menuOpen = false; onOpenStats() },
                        )
                    }
                }
            },
        ) {
            CircleIconButton(Icons.Outlined.Search, onSearch)
            CircleIconButton(Icons.Filled.Add, onAdd, filled = true)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 108.dp),
        ) {
            // 金额总览（不随筛选变化）
            item {
                GlassCard(modifier = Modifier.padding(horizontal = 12.dp)) {
                    Text("价值合计", color = p.onCardSub, fontSize = 12.5.sp)
                    NumberRoll(
                        value = ItemStore.total(),
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    Text(
                        "${all.size} 项 · 共 ${ItemStore.units()} 件",
                        color = p.onCardSub,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }

            // 筛选 + 排序
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    WaterDropFilter(
                        options = CATEGORIES,
                        selected = filter,
                        onSelect = { filter = it; Prefs.saveFilter(it) },
                        modifier = Modifier.weight(1f).padding(start = 12.dp),
                    )
                    Box(Modifier.padding(end = 12.dp)) {
                        GlassPill(SORTS[sort], false, { sortOpen = true }, icon = Icons.Outlined.Sort)
                        DropdownMenu(
                            expanded = sortOpen,
                            onDismissRequest = { sortOpen = false },
                            containerColor = p.panel,
                        ) {
                            SORTS.forEachIndexed { i, s ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            s,
                                            color = if (i == sort) p.accentInk else p.onCard,
                                            fontSize = 14.sp,
                                        )
                                    },
                                    onClick = {
                                        sort = i
                                        sortOpen = false
                                        Prefs.saveSort(i)
                                    },
                                )
                            }
                        }
                    }
                }
            }

            if (shown.isEmpty()) {
                item {
                    Box(Modifier.padding(horizontal = 12.dp)) {
                        EmptyState(
                            icon = Icons.Outlined.Inventory2,
                            title = if (all.isEmpty()) "还没有记录任何物品" else "这个分类下是空的",
                            subtitle = if (all.isEmpty()) "记录第一件，才能算出它每天花你多少钱"
                            else "换个分类看看，或者添加一件",
                            actionText = "新增物品",
                            onAction = onAdd,
                        )
                    }
                }
            } else {
                items(shown, key = { it.id }) { item ->
                    ItemCard(item) { onOpenItem(item.id) }
                }
            }
        }
    }
}

@Composable
private fun ItemCard(item: Item, onClick: () -> Unit) {
    val p = LocalPalette.current
    val tilt = rememberTiltState()
    Box(
        Modifier
            .padding(horizontal = 12.dp, vertical = 5.dp)
            .tiltGlowClickable(tilt, onClick)
    ) {
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = 14,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val bmp = remember(item.cover) { ImageStore.load(item.cover)?.asImageBitmap() }
                Box(
                    Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(p.onFill)
                        .border(0.8.dp, p.stroke.copy(alpha = 0.8f), RoundedCornerShape(15.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (bmp != null) {
                        Image(bmp, null, Modifier.size(54.dp), contentScale = ContentScale.Crop)
                    } else {
                        Text(
                            item.name.take(1),
                            color = p.ink.copy(alpha = 0.62f),
                            fontSize = 20.sp,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                        )
                    }
                }
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(item.name, color = p.onCard, fontSize = 16.sp)
                        if (item.qty > 1) {
                            Text(
                                "×${item.qty}",
                                color = p.accentInk,
                                fontSize = 11.sp,
                                modifier = Modifier
                                    .padding(start = 6.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(p.accent.copy(alpha = 0.18f))
                                    .padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        }
                    }
                    Text(
                        "${item.category} · ${item.date} · ${item.proofs.size} 张凭证",
                        color = p.onCardSub,
                        fontSize = 11.5.sp,
                        modifier = Modifier.padding(top = 3.dp),
                    )
                }
                Text(money(item.line), color = p.onCard, fontSize = 16.sp)
            }
        }
        TiltGlowOverlay(tilt)
    }
}
