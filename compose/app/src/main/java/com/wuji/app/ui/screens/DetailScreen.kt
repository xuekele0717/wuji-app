package com.wuji.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wuji.app.data.ImageStore
import com.wuji.app.data.Item
import com.wuji.app.data.ItemStore
import com.wuji.app.data.daysSince
import com.wuji.app.data.useDays
import com.wuji.app.data.money
import com.wuji.app.data.money2
import com.wuji.app.data.perDayCost
import com.wuji.app.ui.components.KpiTile
import com.wuji.app.ui.theme.CircleIconButton
import com.wuji.app.ui.theme.GlassCard
import com.wuji.app.ui.theme.GlassRow
import com.wuji.app.ui.theme.LocalPalette
import com.wuji.app.ui.theme.SectionLabel
import com.wuji.app.ui.theme.errorColor

@Composable
fun DetailScreen(
    id: String,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDeleted: () -> Unit,
) {
    val p = LocalPalette.current
    val ctx = LocalContext.current
    val item = ItemStore.find(id)
    var viewerIndex by remember { mutableStateOf<Int?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    if (item == null) {
        onBack()
        return
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircleIconButton(Icons.AutoMirrored.Outlined.ArrowBack, onBack)
            Box(Modifier.weight(1f))
            CircleIconButton(Icons.Outlined.Edit, onEdit)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 28.dp),
        ) {
            // 封面 + 标题
            item {
                GlassCard(modifier = Modifier.padding(12.dp), contentPadding = 0) {
                    val bmp = remember(item.cover) { ImageStore.load(item.cover)?.asImageBitmap() }
                    if (bmp != null) {
                        Image(
                            bmp, null,
                            Modifier.fillMaxWidth().height(190.dp)
                                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)),
                            contentScale = ContentScale.Crop,
                        )
                    }
                    Column(Modifier.padding(18.dp)) {
                        Text(item.name, color = p.onCard, fontSize = 24.sp)
                        Text(
                            "${item.category} · ${item.state} · ${item.date}",
                            color = p.onCardSub,
                            fontSize = 12.5.sp,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                        if (item.note.isNotBlank()) {
                            Text(
                                item.note,
                                color = p.onCardSub,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(top = 10.dp),
                            )
                        }
                    }
                }
            }

            // KPI 四卡
            item {
                Column(Modifier.padding(horizontal = 12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiTile(
                            "当前库存", "${item.qty} 件",
                            modifier = Modifier.weight(1f),
                        )
                        KpiTile(
                            "购入总价", money(item.line),
                            modifier = Modifier.weight(1f), highlight = true,
                        )
                    }
                    Row(
                        Modifier.padding(top = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        KpiTile(
                            "使用天数", "${useDays(item.date, item.useStart, item.useEnd)} 天",
                            modifier = Modifier.weight(1f),
                        )
                        KpiTile(
                            "日均成本", money2(perDayCost(item.netCost, item.date, item.useStart, item.useEnd)),
                            "净成本 / 天",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // 核心档案
            item { SectionLabel("核心档案") }
            item {
                GlassCard(modifier = Modifier.padding(horizontal = 12.dp), contentPadding = 0) {
                    ArchiveRow("购买日期", item.date.ifBlank { "—" })
                    if (item.useStart.isNotBlank() || item.useEnd.isNotBlank()) {
                        ArchiveRow(
                            "使用时间",
                            listOf(item.useStart.ifBlank { "—" }, item.useEnd.ifBlank { "至今" }).joinToString(" → "),
                        )
                    }
                    ArchiveRow("单价", money(item.price))
                    ArchiveRow("总支出", money(item.line + item.spend), divider = true)
                    ArchiveRow("累计收入", money(item.income), divider = true)
                    ArchiveRow(
                        "原始价值",
                        if (item.orig > 0) "${item.currency} ${money(item.orig)}" else "${item.currency} ${money(item.price)}",
                        divider = true,
                    )
                    ArchiveRow("生产日期", item.prodDate.ifBlank { "—" }, divider = false)
                }
            }

            // 设备规格
            item { SectionLabel("设备规格") }
            item {
                GlassCard(modifier = Modifier.padding(horizontal = 12.dp), contentPadding = 0) {
                    ArchiveRow("序列号 / SN", item.sn.ifBlank { "—" })
                    ArchiveRow("保修状态", item.warranty, divider = true)
                    ArchiveRow("当前状态", item.state, divider = false)
                }
            }

            // 渠道
            item { SectionLabel("渠道与权益") }
            item {
                GlassCard(modifier = Modifier.padding(horizontal = 12.dp), contentPadding = 0) {
                    ArchiveRow("来源渠道", item.source.ifBlank { "—" })
                    ArchiveRow("官方详情", item.link.ifBlank { "—" }, divider = false)
                    if (item.link.isNotBlank()) {
                        GlassRow(
                            "打开链接",
                            subtitle = item.link,
                            onClick = {
                                runCatching {
                                    ctx.startActivity(
                                        android.content.Intent(
                                            android.content.Intent.ACTION_VIEW,
                                            android.net.Uri.parse(item.link),
                                        )
                                    )
                                }
                            },
                        )
                    }
                }
            }

            // 凭证
            item { SectionLabel("发票与购买记录 · ${item.proofs.size} 张") }
            item {
                GlassCard(modifier = Modifier.padding(horizontal = 12.dp)) {
                    if (item.proofs.isEmpty()) {
                        Text(
                            "还没有上传凭证。点右上角编辑，可添加发票或购买记录截图。",
                            color = p.onCardSub,
                            fontSize = 12.5.sp,
                        )
                    } else {
                        ProofGrid(item.proofs) { viewerIndex = it }
                    }
                }
            }

            item {
                GlassCard(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                    contentPadding = 0,
                ) {
                    GlassRow(
                        "删除这件物品",
                        subtitle = "连同它的凭证一起删除",
                        icon = Icons.Outlined.DeleteOutline,
                        onClick = { confirmDelete = true },
                    )
                }
            }
        }
    }

    viewerIndex?.let { idx ->
        ProofViewer(
            paths = item.proofs,
            index = idx,
            name = item.name,
            onIndexChange = { viewerIndex = it },
            onClose = { viewerIndex = null },
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = p.panel,
            titleContentColor = p.onCard,
            textContentColor = p.onCardSub,
            title = { Text("删除「${item.name}」？") },
            text = { Text("这条记录和它的 ${item.proofs.size} 张凭证都会被删除，无法撤销。") },
            confirmButton = {
                TextButton(onClick = {
                    item.proofs.forEach { ImageStore.delete(it) }
                    ImageStore.delete(item.cover)
                    ItemStore.remove(item.id)
                    confirmDelete = false
                    onDeleted()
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

@Composable
private fun ArchiveRow(label: String, value: String, divider: Boolean = true) {
    GlassRow(title = label, value = value, showDivider = divider)
}

@Composable
private fun ProofGrid(paths: List<String>, onOpen: (Int) -> Unit) {
    val p = LocalPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        paths.chunked(3).forEachIndexed { rowIdx, row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEachIndexed { colIdx, path ->
                    val index = rowIdx * 3 + colIdx
                    val bmp = remember(path) { ImageStore.load(path)?.asImageBitmap() }
                    Box(
                        Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(p.cardAlt)
                            .clickable { onOpen(index) },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (bmp != null) {
                            Image(bmp, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        } else {
                            Text("图", color = p.onCardSub, fontSize = 12.sp, textAlign = TextAlign.Center)
                        }
                    }
                }
                repeat(3 - row.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}
