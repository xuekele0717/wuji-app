package com.wuji.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.wuji.app.data.ItemStore
import com.wuji.app.data.money
import com.wuji.app.ui.theme.LocalPalette

/**
 * 命令面板（桌面 Command+K 的触屏等效物）：
 * 中央玻璃搜索框 + 背景压暗；输入实时过滤并高亮命中片段；回车打开第一条。
 */
@Composable
fun CommandPalette(
    onClose: () -> Unit,
    onOpenItem: (String) -> Unit,
    onGoto: (String) -> Unit,
    onOpenProject: (String) -> Unit = {},
) {
    val p = LocalPalette.current
    var q by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }

    data class Row2(val title: String, val hint: String, val action: () -> Unit)

    val pages = listOf(
        Triple("概览", "查看总价值与分类占比", "overview"),
        Triple("物品", "全部物品列表", "items"),
        Triple("统计", "分类、月度与凭证统计", "stats"),
        Triple("项目", "项目账本、收支与盈亏", "projects"),
        Triple("设置", "主题配色与数据", "settings"),
    )

    val items = ItemStore.items
    val pageRows = pages.filter { q.isBlank() || it.first.contains(q, true) }
        .map { Row2(it.first, it.second) { onGoto(it.third) } }
    val itemRows = items.filter { q.isBlank() || it.name.contains(q, true) || it.category.contains(q, true) }
        .take(20)
        .map { Row2(it.name, "${it.category} · ${money(it.line)}") { onOpenItem(it.id) } }
    val projectRows = com.wuji.app.data.ProjectStore.projects
        .filter { q.isNotBlank() && it.name.contains(q, true) }
        .take(10)
        .map {
            val s = com.wuji.app.data.ProjectStore.statsOf(it)
            Row2(it.name, "项目 · 净利 ${money(s.profit)}") { onOpenProject(it.id) }
        }

    val all = pageRows + projectRows + itemRows
    val first = all.firstOrNull()

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color(0x99201612))
                .clickable(indication = null, interactionSource = androidx.compose.foundation.interaction.MutableInteractionSource()) { onClose() },
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                Modifier
                    .padding(top = 90.dp, start = 16.dp, end = 16.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(p.card)
                    .clickable(enabled = false) {}
                    .padding(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Search, null, Modifier.padding(start = 6.dp), tint = p.onCardSub)
                    TextField(
                        value = q,
                        onValueChange = { q = it },
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 6.dp)
                            .focusRequester(focus),
                        placeholder = { Text("搜索物品、项目或跳转页面…", color = p.onCardSub, fontSize = 14.sp) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(onGo = { first?.action?.invoke(); onClose() }),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            focusedTextColor = p.onCard,
                            unfocusedTextColor = p.onCard,
                            cursorColor = p.accent,
                        ),
                    )
                }
                Box(Modifier.padding(horizontal = 12.dp).fillMaxWidth().heightIn(min = 1.dp)
                    .clip(RoundedCornerShape(1.dp)).background(Color.White.copy(alpha = 0.08f))
                    .padding(top = 1.dp))
                if (all.isEmpty()) {
                    Text(
                        "没有匹配的结果",
                        color = p.onCardSub, fontSize = 13.sp,
                        modifier = Modifier.padding(18.dp),
                    )
                } else {
                    LazyColumn(Modifier.heightIn(max = 380.dp)) {
                        items(all) { row ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { row.action(); onClose() }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    buildAnnotatedString {
                                        val i = if (q.isBlank()) -1 else row.title.indexOf(q, ignoreCase = true)
                                        if (i >= 0) {
                                            append(row.title.substring(0, i))
                                            withStyle(SpanStyle(background = p.accent.copy(alpha = 0.35f), color = p.onCard)) {
                                                append(row.title.substring(i, i + q.length))
                                            }
                                            append(row.title.substring(i + q.length))
                                        } else append(row.title)
                                    },
                                    color = p.onCard, fontSize = 15.sp,
                                )
                                Text(row.hint, color = p.onCardSub, fontSize = 11.5.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
