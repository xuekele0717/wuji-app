package com.wuji.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.wuji.app.data.ItemStore
import com.wuji.app.data.ProjectStore
import com.wuji.app.data.LauncherIcon
import com.wuji.app.data.UpdateCenter
import com.wuji.app.ui.screens.CommandPalette
import com.wuji.app.ui.screens.DetailScreen
import com.wuji.app.ui.screens.EditScreen
import com.wuji.app.ui.screens.EntryEditScreen
import com.wuji.app.ui.screens.ItemsScreen
import com.wuji.app.ui.screens.OverviewScreen
import com.wuji.app.ui.screens.ProjectDetailScreen
import com.wuji.app.ui.screens.ProjectEditScreen
import com.wuji.app.ui.screens.ProjectScreen
import com.wuji.app.ui.screens.SettingsScreen
import com.wuji.app.ui.screens.StatsScreen
import com.wuji.app.ui.theme.LiquidDock
import com.wuji.app.ui.theme.LocalPalette
import com.wuji.app.ui.theme.WujiBackdrop
import com.wuji.app.ui.theme.WujiTheme
import com.wuji.app.ui.theme.paletteOf
import com.wuji.app.ui.util.Prefs

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ItemStore.init(applicationContext)
        ProjectStore.init(applicationContext)
        Prefs.init(applicationContext)
        // 升级安装会把 activity-alias 状态重置，冷启动时只确保目标图标处于启用状态，
        // 绝不在前台禁用当前启动入口（部分 ROM 会因此结束任务，表现为闪退）；
        // 多余的旧别名等退到后台（onStop）再清理，详见 LauncherIcon.sync 注释。
        LauncherIcon.ensureEnabled(applicationContext, Prefs.paletteKey)
        // 静默查一次新版本，有新版本给「设置」点红点
        UpdateCenter.silentCheck(applicationContext)
        setContent {
            var paletteKey by remember { mutableStateOf(Prefs.paletteKey) }
            val palette = paletteOf(paletteKey)
            WujiTheme(palette = palette) {
                WujiApp(
                    paletteKey = paletteKey,
                    onPaletteChange = {
                        paletteKey = it
                        Prefs.savePalette(it)
                    },
                )
            }
        }
    }

    override fun onStop() {
        super.onStop()
        // 退到后台后再真正切换 activity-alias（启用目标图标、清理旧图标），
        // 避免在前台调用 setComponentEnabledSetting 导致系统结束当前任务而闪退。
        LauncherIcon.sync(applicationContext, Prefs.paletteKey)
    }
}

@Composable
private fun WujiApp(paletteKey: String, onPaletteChange: (String) -> Unit) {
    // 底部标签：0 物品 / 1 项目 / 2 设置；物品页内可切到「总览」「统计」子页
    var tab by remember { mutableIntStateOf(0) }
    var itemsSub by remember { mutableStateOf<String?>(null) }
    var detailId by remember { mutableStateOf<String?>(null) }
    var editing by remember { mutableStateOf(false) }
    var editId by remember { mutableStateOf<String?>(null) }
    var projectOpenId by remember { mutableStateOf<String?>(null) }
    var projEditing by remember { mutableStateOf(false) }
    var projEditId by remember { mutableStateOf<String?>(null) }
    var entryEditing by remember { mutableStateOf(false) }
    var entryEditId by remember { mutableStateOf<String?>(null) }
    var entryProjectId by remember { mutableStateOf<String?>(null) }
    var showPalette by remember { mutableStateOf(false) }

    val level = when {
        entryEditing -> "entryEdit"
        projEditing -> "projEdit"
        projectOpenId != null -> "projectDetail"
        editing -> "edit"
        detailId != null -> "detail"
        else -> "tabs"
    }

    WujiBackdrop {
        Box(Modifier.fillMaxSize().statusBarsPadding()) {
            // 模块原位放大：详情/编辑不是「跳页」，而是从列表处放大进入、收回时缩小归位
            AnimatedContent(
                targetState = level,
                transitionSpec = {
                    if (targetState != "tabs") {
                        (scaleIn(initialScale = 0.93f, animationSpec = tween(240)) + fadeIn(tween(200))) togetherWith
                            (scaleOut(targetScale = 1.03f, animationSpec = tween(200)) + fadeOut(tween(150)))
                    } else {
                        (scaleIn(initialScale = 1.03f, animationSpec = tween(240)) + fadeIn(tween(200))) togetherWith
                            (scaleOut(targetScale = 0.93f, animationSpec = tween(200)) + fadeOut(tween(150)))
                    }
                },
                label = "inplace",
            ) { lv ->
                when (lv) {
                    "entryEdit" -> {
                        val close = { entryEditing = false; entryEditId = null }
                        BackHandler { close() }
                        EntryEditScreen(
                            entry = ProjectStore.findEntry(entryEditId),
                            projectId = entryProjectId ?: "",
                            onClose = close,
                        )
                    }

                    "projEdit" -> {
                        val close = { projEditing = false; projEditId = null }
                        BackHandler { close() }
                        ProjectEditScreen(
                            projectId = projEditId,
                            onClose = {
                                close()
                                // 删除或保存后若详情里的项目已不存在，退回项目列表
                                if (ProjectStore.findProject(projectOpenId) == null) projectOpenId = null
                            },
                        )
                    }

                    "projectDetail" -> {
                        BackHandler { projectOpenId = null }
                        ProjectDetailScreen(
                            projectId = projectOpenId ?: "",
                            onBack = { projectOpenId = null },
                            onEditProject = { projEditId = projectOpenId; projEditing = true },
                            onAddEntry = {
                                entryEditId = null
                                entryProjectId = projectOpenId
                                entryEditing = true
                            },
                            onEditEntry = { id ->
                                entryEditId = id
                                entryProjectId = projectOpenId
                                entryEditing = true
                            },
                        )
                    }

                    "edit" -> {
                        BackHandler { editing = false; editId = null }
                        EditScreen(
                            item = ItemStore.find(editId),
                            onClose = { editing = false; editId = null },
                        )
                    }

                    "detail" -> {
                        BackHandler { detailId = null }
                        DetailScreen(
                            id = detailId ?: "",
                            onBack = { detailId = null },
                            onEdit = { editId = detailId; editing = true },
                            onDeleted = { detailId = null },
                        )
                    }

                    else -> {
                        BackHandler(enabled = itemsSub != null) { itemsSub = null }
                        Column(Modifier.fillMaxSize()) {
                            AnimatedContent(
                                targetState = tab,
                                modifier = Modifier.weight(1f),
                                transitionSpec = {
                                    val forward = targetState > initialState
                                    if (forward) {
                                        (slideInHorizontally(animationSpec = tween(320, easing = FastOutSlowInEasing)) { it / 5 } +
                                            fadeIn(tween(260))) togetherWith
                                            (slideOutHorizontally(animationSpec = tween(220, easing = FastOutSlowInEasing)) { -it / 9 } +
                                                fadeOut(tween(160)))
                                    } else {
                                        (slideInHorizontally(animationSpec = tween(320, easing = FastOutSlowInEasing)) { -it / 5 } +
                                            fadeIn(tween(260))) togetherWith
                                            (slideOutHorizontally(animationSpec = tween(220, easing = FastOutSlowInEasing)) { it / 9 } +
                                                fadeOut(tween(160)))
                                    }
                                },
                                label = "tab",
                            ) { t ->
                                when (t) {
                                    0 -> when (itemsSub) {
                                        "overview" -> OverviewScreen(
                                            onOpenItem = { detailId = it },
                                            onGoItems = { itemsSub = null },
                                            onSearch = { showPalette = true },
                                        )
                                        "stats" -> StatsScreen()
                                        else -> ItemsScreen(
                                            onOpenItem = { detailId = it },
                                            onAdd = { editId = null; editing = true },
                                            onSearch = { showPalette = true },
                                            onOpenOverview = { itemsSub = "overview" },
                                            onOpenStats = { itemsSub = "stats" },
                                        )
                                    }
                                    1 -> ProjectScreen(
                                        onOpenProject = { projectOpenId = it },
                                        onAddProject = { projEditId = null; projEditing = true },
                                        onOpenItemsMenu = { tab = 0 },
                                        onOpenSettings = { tab = 2 },
                                    )
                                    else -> SettingsScreen(
                                        paletteKey = paletteKey,
                                        onPaletteChange = onPaletteChange,
                                        onOpenItem = { detailId = it },
                                    )
                                }
                            }
                            DockBar(
                                selected = tab,
                                onSelect = { newTab ->
                                    tab = newTab
                                    itemsSub = null
                                },
                                badge = UpdateCenter.available != null,
                            )
                        }
                    }
                }
            }

            if (showPalette) {
                CommandPalette(
                    onClose = { showPalette = false },
                    onOpenItem = { detailId = it },
                    onOpenProject = { projectOpenId = it },
                    onGoto = { key ->
                        itemsSub = null
                        when (key) {
                            "overview" -> { tab = 0; itemsSub = "overview" }
                            "items" -> tab = 0
                            "stats" -> { tab = 0; itemsSub = "stats" }
                            "projects" -> tab = 1
                            else -> tab = 2
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun DockBar(selected: Int, onSelect: (Int) -> Unit, badge: Boolean = false) {
    val tabs = listOf(
        "物品" to Icons.Outlined.Inventory2,
        "项目" to Icons.Outlined.AccountBalanceWallet,
        "设置" to Icons.Outlined.Settings,
    )
    Box(
        Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        LiquidDock(items = tabs, selected = selected, onSelect = onSelect, badgeIndex = if (badge) 2 else -1)
    }
}

/** 备用：需要时给物品页加一个悬浮新增按钮 */
@Composable
fun FloatingAdd(onClick: () -> Unit) {
    val p = LocalPalette.current
    Surface(
        modifier = Modifier.size(56.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = p.accent,
        contentColor = p.onAccent,
        shadowElevation = 10.dp,
    ) {
        Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Transparent), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.Add, null, Modifier.size(26.dp))
        }
    }
}

@Suppress("unused")
private val unusedImageVector: ImageVector? = null
