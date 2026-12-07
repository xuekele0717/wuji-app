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
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Dashboard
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
import com.wuji.app.data.LauncherIcon
import com.wuji.app.data.UpdateCenter
import com.wuji.app.ui.screens.CommandPalette
import com.wuji.app.ui.screens.DetailScreen
import com.wuji.app.ui.screens.EditScreen
import com.wuji.app.ui.screens.ItemsScreen
import com.wuji.app.ui.screens.OverviewScreen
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
        Prefs.init(applicationContext)
        // 升级安装会把 activity-alias 状态重置，冷启动时兜底同步一次桌面图标
        LauncherIcon.sync(applicationContext, Prefs.paletteKey)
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
                        LauncherIcon.sync(applicationContext, it)
                    },
                )
            }
        }
    }
}

@Composable
private fun WujiApp(paletteKey: String, onPaletteChange: (String) -> Unit) {
    var tab by remember { mutableIntStateOf(1) }
    var detailId by remember { mutableStateOf<String?>(null) }
    var editing by remember { mutableStateOf(false) }
    var editId by remember { mutableStateOf<String?>(null) }
    var showPalette by remember { mutableStateOf(false) }

    val level = when {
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
                                    0 -> OverviewScreen(
                                        onOpenItem = { detailId = it },
                                        onGoItems = { tab = 1 },
                                        onSearch = { showPalette = true },
                                    )
                                    1 -> ItemsScreen(
                                        onOpenItem = { detailId = it },
                                        onAdd = { editId = null; editing = true },
                                        onSearch = { showPalette = true },
                                    )
                                    2 -> StatsScreen()
                                    else -> SettingsScreen(
                                        paletteKey = paletteKey,
                                        onPaletteChange = onPaletteChange,
                                        onOpenItem = { detailId = it },
                                    )
                                }
                            }
                            DockBar(
                                selected = tab,
                                onSelect = { tab = it },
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
                    onGoto = { key ->
                        tab = when (key) {
                            "overview" -> 0
                            "items" -> 1
                            "stats" -> 2
                            else -> 3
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
        "概览" to Icons.Outlined.Dashboard,
        "物品" to Icons.Outlined.Inventory2,
        "统计" to Icons.Outlined.BarChart,
        "设置" to Icons.Outlined.Settings,
    )
    Box(
        Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        LiquidDock(items = tabs, selected = selected, onSelect = onSelect, badgeIndex = if (badge) 3 else -1)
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
