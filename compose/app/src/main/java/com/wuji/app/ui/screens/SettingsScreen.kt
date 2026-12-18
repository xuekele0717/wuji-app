package com.wuji.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlaylistAdd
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wuji.app.data.ImportPlan
import com.wuji.app.data.ItemStore
import com.wuji.app.data.ProjectStore
import com.wuji.app.data.Updater
import com.wuji.app.ui.components.PageHeader
import com.wuji.app.ui.theme.AllPalettes
import com.wuji.app.ui.theme.GlassCard
import com.wuji.app.ui.theme.GlassRow
import com.wuji.app.ui.theme.LocalPalette
import com.wuji.app.ui.theme.SectionLabel
import com.wuji.app.ui.theme.errorColor
import com.wuji.app.ui.util.Prefs

@Composable
fun SettingsScreen(
    paletteKey: String,
    onPaletteChange: (String) -> Unit,
    onOpenItem: (String) -> Unit,
) {
    val p = LocalPalette.current
    val ctx = LocalContext.current
    var confirmClear by remember { mutableStateOf(false) }
    var tip by remember { mutableStateOf<String?>(null) }
    var checking by remember { mutableStateOf(false) }
    var pendingImport by remember { mutableStateOf<List<com.wuji.app.data.Item>?>(null) }
    var confirmReplace by remember { mutableStateOf(false) }
    var ledgerPlan by remember { mutableStateOf<ImportPlan?>(null) }

    // 项目账本导出：SAF 选保存位置，写 UTF-8 JSON
    val ledgerExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                ctx.contentResolver.openOutputStream(uri)?.use {
                    it.write(ProjectStore.exportJson().toByteArray(Charsets.UTF_8))
                } ?: error("无法写入所选位置")
            }.onSuccess {
                tip = "已导出 ${ProjectStore.projects.size} 个项目、${ProjectStore.entries.size} 笔流水"
            }.onFailure {
                tip = "导出失败：${it.message ?: "未知原因"}"
            }
        }
    }

    // 项目账本导入：解析后展示摘要，确认后合并（按订单号去重）
    val ledgerImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val text = ctx.contentResolver.openInputStream(uri)?.use {
                    it.readBytes().toString(Charsets.UTF_8)
                } ?: error("无法读取所选文件")
                ProjectStore.parseJson(text)
            }.onSuccess {
                ledgerPlan = it
            }.onFailure {
                tip = "账本导入失败：${it.message ?: "文件格式不正确"}"
            }
        }
    }

    // 导出：SAF 选保存位置，写 UTF-8 JSON
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                ctx.contentResolver.openOutputStream(uri)?.use {
                    it.write(ItemStore.exportJson().toByteArray(Charsets.UTF_8))
                } ?: error("无法写入所选位置")
            }.onSuccess {
                tip = "已导出 ${ItemStore.items.size} 件物品"
            }.onFailure {
                tip = "导出失败：${it.message ?: "未知原因"}"
            }
        }
    }

    // 导入：SAF 选文件，解析后弹窗让用户选合并/替换
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val text = ctx.contentResolver.openInputStream(uri)?.use {
                    it.readBytes().toString(Charsets.UTF_8)
                } ?: error("无法读取所选文件")
                ItemStore.parseJson(text)
            }.onSuccess {
                pendingImport = it
            }.onFailure {
                tip = "导入失败：${it.message ?: "文件格式不正确"}"
            }
        }
    }
    var updateState by remember { mutableStateOf<Updater.Result?>(null) }

    Column(Modifier.fillMaxSize()) {
        PageHeader("设置")
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 108.dp),
        ) {
            item { SectionLabel("主题配色") }
            item {
                GlassCard(modifier = Modifier.padding(horizontal = 12.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AllPalettes.forEach { pal ->
                            val on = pal.key == paletteKey
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable {
                                        if (pal.key != paletteKey) {
                                            onPaletteChange(pal.key)
                                            tip = "已换成「${pal.label}」· 桌面图标同步更新"
                                        }
                                    }
                                    .padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                Box(
                                    Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(
                                                listOf(pal.pageTop, pal.pageMid, pal.pageBottom)
                                            )
                                        )
                                        .border(
                                            if (on) 2.dp else 0.8.dp,
                                            if (on) p.accent else p.border,
                                            CircleShape,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (on) {
                                        Box(
                                            Modifier.size(18.dp).clip(CircleShape).background(pal.accent),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                Icons.Outlined.Check, null,
                                                Modifier.size(12.dp),
                                                tint = pal.onAccent,
                                            )
                                        }
                                    }
                                }
                                Text(
                                    pal.label,
                                    color = if (on) p.accentInk else p.onCardSub,
                                    fontSize = 12.sp,
                                )
                            }
                        }
                    }
                }
            }

            item { SectionLabel("数据") }
            item {
                GlassCard(modifier = Modifier.padding(horizontal = 12.dp), contentPadding = 0) {
                    GlassRow(
                        "导出为 JSON",
                        subtitle = "选择保存位置，导出全部 ${ItemStore.items.size} 件物品",
                        icon = Icons.Outlined.FileDownload,
                        showDivider = true,
                        onClick = {
                            val d = java.text.SimpleDateFormat("yyyyMMdd-HHmm", java.util.Locale.getDefault())
                                .format(java.util.Date())
                            exportLauncher.launch("物记备份-$d.json")
                        },
                    )
                    GlassRow(
                        "从 JSON 导入",
                        subtitle = "选择备份文件，恢复物品记录",
                        icon = Icons.Outlined.FileUpload,
                        showDivider = true,
                        onClick = {
                            importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                    )
                    GlassRow(
                        "清空全部数据",
                        subtitle = "${ItemStore.items.size} 项 · 共 ${ItemStore.units()} 件",
                        icon = Icons.Outlined.DeleteOutline,
                        onClick = { confirmClear = true },
                    )
                }
            }

            item { SectionLabel("项目账本") }
            item {
                GlassCard(modifier = Modifier.padding(horizontal = 12.dp), contentPadding = 0) {
                    GlassRow(
                        "导出项目账本",
                        subtitle = "${ProjectStore.projects.size} 个项目 · ${ProjectStore.entries.size} 笔流水（JSON，含项目名）",
                        icon = Icons.Outlined.FileDownload,
                        showDivider = true,
                        onClick = {
                            val d = java.text.SimpleDateFormat("yyyyMMdd-HHmm", java.util.Locale.getDefault())
                                .format(java.util.Date())
                            ledgerExportLauncher.launch("项目账本-$d.json")
                        },
                    )
                    GlassRow(
                        "导入项目账本",
                        subtitle = "从 JSON 合并导入，按订单号去重，可给其他 AI 生成的文件用",
                        icon = Icons.Outlined.FileUpload,
                        showDivider = true,
                        onClick = {
                            ledgerImportLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                    )
                    GlassRow(
                        "清空项目账本",
                        subtitle = "${ProjectStore.projects.size} 个项目 · ${ProjectStore.entries.size} 笔流水",
                        icon = Icons.Outlined.DeleteOutline,
                        onClick = {
                            if (ProjectStore.projects.isNotEmpty() || ProjectStore.entries.isNotEmpty()) {
                                ProjectStore.clear()
                                tip = "已清空项目账本"
                            } else {
                                tip = "项目账本已经是空的"
                            }
                        },
                    )
                }
            }

            item { SectionLabel("关于") }
            item {
                GlassCard(modifier = Modifier.padding(horizontal = 12.dp), contentPadding = 0) {
                    val curVer = Updater.currentVersionName(ctx)
                    val silent = com.wuji.app.data.UpdateCenter.available
                    GlassRow(
                        "检查更新",
                        subtitle = when (val r = updateState) {
                            null -> silent?.let { "发现新版本 v${it.latestName}" } ?: "当前 v$curVer"
                            is Updater.Result.Failed -> r.message
                            is Updater.Result.UpToDate -> "已是最新版本 v$curVer"
                            is Updater.Result.Available -> "发现新版本 v${r.latestName}"
                        },
                        icon = Icons.Outlined.Refresh,
                        value = if (checking) "检查中…" else "",
                        showDivider = true,
                        trailing = if (silent != null || updateState is Updater.Result.Available) {
                            {
                                Box(
                                    Modifier
                                        .padding(start = 6.dp)
                                        .size(7.5.dp)
                                        .clip(CircleShape)
                                        .background(androidx.compose.ui.graphics.Color(0xFFE14B36))
                                )
                            }
                        } else null,
                        onClick = {
                            if (checking) return@GlassRow
                            checking = true
                            Updater.check(ctx) { r ->
                                checking = false
                                updateState = r
                                com.wuji.app.data.UpdateCenter.update(r)
                            }
                        },
                    )
                    GlassRow("物记", subtitle = "记录物品价值 · 发票购买记录", icon = Icons.Outlined.Info, value = "v$curVer")
                    GlassRow("本地存储", subtitle = "数据仅保存在本机，不上传", icon = Icons.Outlined.Palette, value = "离线可用")
                }
            }

            if (tip != null) {
                item {
                    Text(
                        tip!!,
                        color = p.accentInk,
                        fontSize = 12.5.sp,
                        modifier = Modifier.padding(start = 26.dp, top = 12.dp, end = 26.dp),
                    )
                }
            }

            if (ItemStore.items.isNotEmpty()) {
                item { SectionLabel("最近添加") }
                item {
                    GlassCard(modifier = Modifier.padding(horizontal = 12.dp), contentPadding = 0) {
                        val recent = ItemStore.items.takeLast(3).reversed()
                        recent.forEachIndexed { i, it ->
                            GlassRow(
                                title = it.name,
                                subtitle = "${it.category} · ${it.date}",
                                value = com.wuji.app.data.money(it.line),
                                showDivider = i != recent.lastIndex,
                                onClick = { onOpenItem(it.id) },
                            )
                        }
                    }
                }
            }
        }
    }

    // 发现新版本：弹窗确认后走系统 DownloadManager 下载并调起安装器
    val avail = updateState as? Updater.Result.Available
    if (avail != null) {
        AlertDialog(
            onDismissRequest = { updateState = null },
            containerColor = p.panel,
            titleContentColor = p.onCard,
            textContentColor = p.onCardSub,
            title = { Text("发现新版本 v${avail.latestName}") },
            text = {
                Text(
                    buildString {
                        append(avail.notes)
                        if (avail.sizeMb > 0) append("\n\n安装包约 %.1f MB".format(avail.sizeMb))
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    updateState = null
                    val id = Updater.download(ctx, avail.apkUrl, "wuji-${avail.latestName}.apk")
                    tip = if (id > 0) {
                        "正在后台下载，完成后会自动弹出安装"
                    } else {
                        "下载失败：无法写入文件或网络异常"
                    }
                }) { Text("下载并安装", color = p.accentInk) }
            },
            dismissButton = {
                TextButton(onClick = { updateState = null }) {
                    Text("稍后", color = p.onCardSub)
                }
            },
        )
    }

    // 导入确认：先选合并还是替换
    val imp = pendingImport
    if (imp != null && !confirmReplace) {
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            containerColor = p.panel,
            titleContentColor = p.onCard,
            textContentColor = p.onCardSub,
            title = { Text("导入 ${imp.size} 件物品") },
            text = {
                Text(
                    "合并：保留现有 ${ItemStore.items.size} 件，只添加不重复的。\n" +
                        "替换全部：清空现有记录，只保留文件里的内容。\n\n" +
                        "注意：备份文件只含文字记录，照片与发票图片不在其中。"
                )
            },
            confirmButton = {
                Row {
                    TextButton(onClick = {
                        val n = ItemStore.merge(imp)
                        pendingImport = null
                        tip = if (n == 0) "没有新增，全部已存在" else "已合并 $n 件物品"
                    }) { Text("合并", color = p.accentInk) }
                    TextButton(onClick = {
                        confirmReplace = true
                    }) { Text("替换全部", color = p.errorColor) }
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingImport = null }) {
                    Text("取消", color = p.onCardSub)
                }
            },
        )
    }

    if (confirmReplace) {
        AlertDialog(
            onDismissRequest = { confirmReplace = false },
            containerColor = p.panel,
            titleContentColor = p.onCard,
            textContentColor = p.onCardSub,
            title = { Text("确认替换全部？") },
            text = { Text("现有 ${ItemStore.items.size} 件物品将被删除，无法撤销。") },
            confirmButton = {
                TextButton(onClick = {
                    pendingImport?.let { ItemStore.replaceAll(it) }
                    pendingImport = null
                    confirmReplace = false
                    tip = "已替换为 ${ItemStore.items.size} 件物品"
                }) { Text("替换", color = p.errorColor) }
            },
            dismissButton = {
                TextButton(onClick = { confirmReplace = false }) {
                    Text("取消", color = p.onCardSub)
                }
            },
        )
    }

    // 项目账本导入确认
    val plan = ledgerPlan
    if (plan != null) {
        AlertDialog(
            onDismissRequest = { ledgerPlan = null },
            containerColor = p.panel,
            titleContentColor = p.onCard,
            textContentColor = p.onCardSub,
            title = { Text("导入项目账本") },
            text = {
                Text(
                    "解析到 ${plan.projects.size} 个项目、${plan.entries.size} 笔流水" +
                        (if (plan.skipped > 0) "，跳过重复 ${plan.skipped} 笔" else "") +
                        "。\n导入后与现有数据合并（同名项目合并、订单号重复的流水跳过）。"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val p0 = plan
                    ledgerPlan = null
                    ProjectStore.applyImport(p0)
                    tip = "已导入项目账本"
                }) { Text("导入", color = p.accentInk) }
            },
            dismissButton = {
                TextButton(onClick = { ledgerPlan = null }) {
                    Text("取消", color = p.onCardSub)
                }
            },
        )
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = p.panel,
            titleContentColor = p.onCard,
            textContentColor = p.onCardSub,
            title = { Text("清空全部数据？") },
            text = { Text("将删除 ${ItemStore.items.size} 件物品及其全部凭证，无法撤销。") },
            confirmButton = {
                TextButton(onClick = {
                    ItemStore.clear()
                    confirmClear = false
                    tip = "已清空全部数据"
                }) { Text("清空", color = p.errorColor) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) {
                    Text("取消", color = p.onCardSub)
                }
            },
        )
    }
}
