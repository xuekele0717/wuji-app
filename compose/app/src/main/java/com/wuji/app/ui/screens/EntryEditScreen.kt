package com.wuji.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wuji.app.data.ENTRY_EXPENSE
import com.wuji.app.data.ENTRY_INCOME
import com.wuji.app.data.Entry
import com.wuji.app.data.PLATFORMS
import com.wuji.app.data.ProjectStore
import com.wuji.app.data.entryCategories
import com.wuji.app.data.money
import com.wuji.app.data.normTime
import com.wuji.app.data.today
import com.wuji.app.ui.components.WheelDateField
import com.wuji.app.ui.components.WheelTimeField
import com.wuji.app.ui.theme.CircleIconButton
import com.wuji.app.ui.theme.GlassCard
import com.wuji.app.ui.theme.GlassPill
import com.wuji.app.ui.theme.LocalPalette
import com.wuji.app.ui.theme.errorColor
import com.wuji.app.ui.theme.WujiField

/** 一笔收支的新增/编辑 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EntryEditScreen(entry: Entry?, projectId: String, onClose: () -> Unit) {
    val p = LocalPalette.current
    val editing = entry != null
    val project = ProjectStore.findProject(entry?.projectId ?: projectId)

    var type by remember { mutableStateOf(entry?.type ?: ENTRY_EXPENSE) }
    var amount by remember { mutableStateOf(if (entry != null && entry.amount > 0) trimNum2(entry.amount) else "") }
    var date by remember { mutableStateOf(entry?.date?.ifBlank { today() } ?: today()) }
    var time by remember { mutableStateOf(entry?.time ?: "") }
    var category by remember {
        mutableStateOf(
            entry?.category?.ifBlank {
                entryCategories(entry?.type ?: ENTRY_EXPENSE).first()
            } ?: entryCategories(entry?.type ?: ENTRY_EXPENSE).first()
        )
    }
    var platform by remember { mutableStateOf(entry?.platform ?: PLATFORMS.first()) }
    var orderNo by remember { mutableStateOf(entry?.orderNo ?: "") }
    var note by remember { mutableStateOf(entry?.note ?: "") }
    var tip by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    var showCats by remember { mutableStateOf(false) }

    fun save() {
        val amt = amount.trim().toDoubleOrNull()
        if (amt == null || amt <= 0) { tip = "先填一个大于 0 的金额"; return }
        val data = (entry ?: Entry(id = ProjectStore.newId(), projectId = projectId)).copy(
            projectId = entry?.projectId ?: projectId,
            type = type,
            amount = amt,
            date = date.trim().ifBlank { today() },
            time = normTime(time),
            category = category,
            platform = platform,
            orderNo = orderNo.trim(),
            note = note.trim(),
        )
        if (editing) ProjectStore.updateEntry(data) else ProjectStore.addEntry(data)
        onClose()
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircleIconButton(Icons.AutoMirrored.Outlined.ArrowBack, onClose)
            Text(
                if (editing) "编辑流水" else "记一笔",
                color = p.ink,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 14.dp),
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                GlassCard(contentPadding = 16) {
                    if (project != null) {
                        Text("项目 · ${project.name}", color = p.onCardSub, fontSize = 12.sp)
                    }
                    Row(
                        Modifier.padding(top = if (project != null) 10.dp else 0.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        GlassPill("支出", selected = type == ENTRY_EXPENSE, onClick = {
                            if (type != ENTRY_EXPENSE) {
                                type = ENTRY_EXPENSE
                                category = entryCategories(ENTRY_EXPENSE).first()
                            }
                        }, modifier = Modifier.weight(1f))
                        GlassPill("收入", selected = type == ENTRY_INCOME, onClick = {
                            if (type != ENTRY_INCOME) {
                                type = ENTRY_INCOME
                                category = entryCategories(ENTRY_INCOME).first()
                            }
                        }, modifier = Modifier.weight(1f))
                    }
                    WujiField(
                        value = amount,
                        onValueChange = { s ->
                            if (s.isEmpty() || s.matches(Regex("^\\d{0,9}(\\.\\d{0,2})?$"))) amount = s
                        },
                        label = "金额（元）",
                        modifier = Modifier.padding(top = 12.dp),
                        keyboardType = KeyboardType.Decimal,
                    )
                    WheelDateField(
                        label = "日期",
                        value = date,
                        onValueChange = { date = it },
                        modifier = Modifier.padding(top = 12.dp),
                    )
                    WheelTimeField(
                        label = "时间（选填）",
                        value = time,
                        onValueChange = { time = it },
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
            }

            item {
                GlassCard(contentPadding = 16) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("分类", color = p.onCardSub, fontSize = 11.5.sp, modifier = Modifier.weight(1f))
                        Text(
                            "管理",
                            color = p.accentInk,
                            fontSize = 12.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { showCats = true }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    val cats = entryCategories(type).let { list ->
                        if (category.isNotBlank() && category !in list) list + category else list
                    }
                    FlowRow(
                        Modifier.fillMaxWidth().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        cats.forEach { c ->
                            GlassPill(c, selected = category == c, onClick = { category = c })
                        }
                    }
                    Text("来源平台", color = p.onCardSub, fontSize = 11.5.sp, modifier = Modifier.padding(top = 14.dp))
                    FlowRow(
                        Modifier.fillMaxWidth().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PLATFORMS.forEach { pf ->
                            GlassPill(pf, selected = platform == pf, onClick = { platform = pf })
                        }
                    }
                    WujiField(
                        value = orderNo,
                        onValueChange = { orderNo = it },
                        label = "订单号（导入去重用，选填）",
                        modifier = Modifier.padding(top = 14.dp),
                    )
                    WujiField(
                        value = note,
                        onValueChange = { note = it },
                        label = "备注",
                        modifier = Modifier.padding(top = 12.dp),
                        singleLine = false,
                        minLines = 2,
                    )
                }
            }

            if (tip != null) {
                item {
                    Text(tip!!, color = p.accentInk, fontSize = 12.5.sp, modifier = Modifier.padding(start = 6.dp))
                }
            }

            item {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(p.accent)
                        .clickable { save() },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("保存", color = p.onAccent, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            if (editing) {
                item {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .border(0.9.dp, p.errorColor.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                            .clickable { confirmDelete = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("删除这笔流水", color = p.errorColor, fontSize = 14.5.sp)
                    }
                }
            }
        }
    }

    if (showCats) {
        CategoryManagerDialog(
            type = type,
            selected = category,
            onSelect = { category = it },
            onDismiss = {
                showCats = false
                val list = entryCategories(type)
                if (category !in list) category = list.first()
            },
        )
    }

    if (confirmDelete && entry != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = p.panel,
            titleContentColor = p.onCard,
            textContentColor = p.onCardSub,
            title = { Text("删除这笔流水？") },
            text = {
                Text(
                    "${if (entry.isIncome) "收入" else "支出"} ${money(entry.amount)} · ${entry.date}" + (if (entry.time.isNotBlank()) " ${entry.time}" else "") +
                        (if (entry.note.isNotBlank()) "\n${entry.note}" else "")
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    ProjectStore.removeEntry(entry.id)
                    confirmDelete = false
                    onClose()
                }) { Text("删除", color = p.errorColor) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("取消", color = p.onCardSub)
                }
            },
        )
    }
}

/** 分类管理弹窗：添加 / 改名 / 删除，点分类名即选中 */
@Composable
private fun CategoryManagerDialog(
    type: String,
    selected: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val p = LocalPalette.current
    val cats = entryCategories(type)
    var input by remember { mutableStateOf("") }
    var editingOld by remember { mutableStateOf<String?>(null) }
    var editText by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.panel,
        titleContentColor = p.onCard,
        textContentColor = p.onCardSub,
        title = { Text(if (type == ENTRY_INCOME) "管理收入分类" else "管理支出分类") },
        text = {
            Column(Modifier.heightIn(max = 420.dp)) {
                Column(
                    Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                ) {
                    cats.forEach { c ->
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (editingOld == c) {
                                WujiField(
                                    value = editText,
                                    onValueChange = { editText = it },
                                    label = "分类名称",
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(onClick = {
                                    val n = editText.trim()
                                    when {
                                        n.isBlank() -> msg = "名称不能为空"
                                        n != c && n in cats -> msg = "已经有同名分类了"
                                        else -> {
                                            val ok = ProjectStore.renameCategory(type, c, n)
                                            if (ok) {
                                                if (selected == c) onSelect(n)
                                                msg = null
                                            }
                                            editingOld = null
                                        }
                                    }
                                }) { Text("保存", color = p.accentInk) }
                                TextButton(onClick = { editingOld = null }) {
                                    Text("取消", color = p.onCardSub)
                                }
                            } else {
                                Row(
                                    Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onSelect(c) }
                                        .padding(vertical = 6.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        c,
                                        color = if (c == selected) p.accentInk else p.onCard,
                                        fontSize = 15.sp,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (c == selected) {
                                        Text("当前", color = p.accentInk, fontSize = 11.sp)
                                    }
                                }
                                Text(
                                    "改名",
                                    color = p.accentInk,
                                    fontSize = 12.5.sp,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            editingOld = c
                                            editText = c
                                            msg = null
                                        }
                                        .padding(horizontal = 6.dp, vertical = 4.dp),
                                )
                                if (cats.size > 1) {
                                    Text(
                                        "删除",
                                        color = p.errorColor,
                                        fontSize = 12.5.sp,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                if (ProjectStore.removeCategory(type, c)) {
                                                    msg = "已删除「$c」，相关流水改归到剩余分类"
                                                    if (selected == c) {
                                                        val left = entryCategories(type)
                                                        if (left.isNotEmpty()) onSelect(left.first())
                                                    }
                                                } else {
                                                    msg = "至少保留一个分类"
                                                }
                                            }
                                            .padding(horizontal = 6.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                if (msg != null) {
                    Text(msg!!, color = p.accentInk, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                }
                Row(
                    Modifier.fillMaxWidth().padding(top = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    WujiField(
                        value = input,
                        onValueChange = { input = it },
                        label = "新分类名称",
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = {
                        val n = input.trim()
                        when {
                            n.isBlank() -> msg = "名称不能为空"
                            n in cats -> msg = "已经有同名分类了"
                            ProjectStore.addCategory(type, n) -> {
                                input = ""
                                msg = null
                                onSelect(n)
                            }
                            else -> msg = "添加失败"
                        }
                    }) { Text("添加", color = p.accentInk) }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("完成", color = p.accentInk) }
        },
    )
}

/** 去掉多余小数位：12.50 → 12.5，12.00 → 12 */
private fun trimNum2(v: Double): String {
    val s = String.format(java.util.Locale.US, "%.2f", v)
    return s.trimEnd('0').trimEnd('.')
}
