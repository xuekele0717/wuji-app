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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wuji.app.data.Project
import com.wuji.app.data.ProjectStore
import com.wuji.app.data.today
import com.wuji.app.ui.components.WheelDateField
import com.wuji.app.ui.theme.CircleIconButton
import com.wuji.app.ui.theme.GlassCard
import com.wuji.app.ui.theme.LocalPalette
import com.wuji.app.ui.theme.errorColor
import com.wuji.app.ui.theme.WujiField

/** 新建 / 编辑项目 */
@Composable
fun ProjectEditScreen(projectId: String?, onClose: () -> Unit) {
    val p = LocalPalette.current
    val editing = projectId != null
    val existing = ProjectStore.findProject(projectId)

    var name by remember { mutableStateOf(existing?.name ?: "") }
    var start by remember { mutableStateOf(existing?.start?.ifBlank { today() } ?: today()) }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var tip by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    fun save() {
        val n = name.trim()
        if (n.isBlank()) { tip = "先给项目起个名字"; return }
        val data = (existing ?: Project(id = ProjectStore.newId(), name = n, start = start.trim(), note = note.trim()))
            .copy(name = n, start = start.trim().ifBlank { today() }, note = note.trim())
        if (editing) ProjectStore.updateProject(data) else ProjectStore.addProject(data)
        onClose()
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircleIconButton(Icons.AutoMirrored.Outlined.ArrowBack, onClose)
            Text(
                if (editing) "编辑项目" else "新建项目",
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
                    WujiField(
                        value = name,
                        onValueChange = { name = it },
                        label = "项目名称",
                    )
                    WheelDateField(
                        label = "开始日期",
                        value = start,
                        onValueChange = { start = it },
                        modifier = Modifier.padding(top = 12.dp),
                    )
                    Text(
                        "月均营收按「从开始月到当前月」的完整自然月计算，不满一个月按 1 个月算",
                        color = p.onCardSub,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    WujiField(
                        value = note,
                        onValueChange = { note = it },
                        label = "备注（选填）",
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

            if (editing && existing != null) {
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
                        Text("删除项目", color = p.errorColor, fontSize = 14.5.sp)
                    }
                }
            }
        }
    }

    if (confirmDelete && existing != null) {
        val count = ProjectStore.entries.count { it.projectId == existing.id }
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = p.panel,
            titleContentColor = p.onCard,
            textContentColor = p.onCardSub,
            title = { Text("删除项目「${existing.name}」？") },
            text = { Text("该项目的 $count 笔流水也会一并删除，无法撤销。") },
            confirmButton = {
                TextButton(onClick = {
                    ProjectStore.removeProject(existing.id)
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
