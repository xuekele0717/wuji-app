package com.wuji.app.ui.theme

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ---------------------------------------------------------------- 1. 液态高亮块

/**
 * 底部玻璃停靠栏 + 液态高亮块。
 * 切换时高亮块先朝切换方向拉长（stretch），到位置后弹性回弹 —— 有流体重量感。
 */
@Composable
fun LiquidDock(
    items: List<Pair<String, ImageVector>>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    /** 在哪个 item 上显示红点（-1 表示不显示） */
    badgeIndex: Int = -1,
) {
    val p = LocalPalette.current
    val dockShape = RoundedCornerShape(30.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 18.dp,
                shape = dockShape,
                clip = false,
                ambientColor = Color.Black.copy(alpha = 0.35f),
                spotColor = Color.Black.copy(alpha = 0.30f),
            )
            .clip(dockShape)
            .drawBehind {
                drawRect(
                    Brush.linearGradient(
                        colors = listOf(p.dockTop, p.dockBottom),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height),
                    )
                )
                drawRect(
                    Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.30f), Color.Transparent),
                        startY = 0f,
                        endY = 2.5f,
                    )
                )
            }
            .border(0.9.dp, p.stroke, dockShape)
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 9.dp)) {
            val itemW = maxWidth / items.size
            val x by animateDpAsState(
                targetValue = itemW * selected,
                animationSpec = spring(dampingRatio = 0.62f, stiffness = 420f),
                label = "dockX",
            )
            val stretch = remember { Animatable(0f) }
            var last by remember { mutableFloatStateOf(selected.toFloat()) }
            LaunchedEffect(selected) {
                if (last != selected.toFloat()) {
                    last = selected.toFloat()
                    stretch.snapTo(0.30f)
                    stretch.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = 520f))
                }
            }
            val s = stretch.value
            Box(
                Modifier
                    .offset(x = x - itemW * (s / 2f))
                    .width(itemW * (1f + s))
                    .height(56.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color.White.copy(alpha = 0.74f), p.accent.copy(alpha = 0.42f)),
                            start = Offset.Zero,
                            end = Offset(400f, 200f),
                        )
                    )
                    .border(0.9.dp, p.strokeHi, RoundedCornerShape(22.dp))
            )
            var pressedIdx by remember { mutableIntStateOf(-1) }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                items.forEachIndexed { index, (label, icon) ->
                    val on = index == selected
                    val near = pressedIdx >= 0 && kotlin.math.abs(pressedIdx - index) == 1
                    val scale by animateFloatAsState(
                        targetValue = when {
                            pressedIdx == index -> 1.24f
                            near -> 1.10f
                            else -> 1f
                        },
                        animationSpec = spring(dampingRatio = 0.40f, stiffness = 620f),
                        label = "dockIcon",
                    )
                    Column(
                        modifier = Modifier
                            .width(itemW)
                            .height(56.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .pointerInput(index) {
                                detectTapGestures(
                                    onPress = {
                                        pressedIdx = index
                                        tryAwaitRelease()
                                        pressedIdx = -1
                                    },
                                    onTap = { onSelect(index) },
                                )
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box {
                            Icon(
                                icon, null,
                                Modifier.size(21.dp).graphicsLayer(scaleX = scale, scaleY = scale),
                                tint = if (on) p.ink else p.inkSub.copy(alpha = 0.85f),
                            )
                            if (index == badgeIndex) {
                                Box(
                                    Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 4.dp, y = (-3).dp)
                                        .size(7.5.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFE14B36))
                                        .border(1.2.dp, Color.White.copy(alpha = 0.92f), CircleShape)
                                )
                            }
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            label,
                            color = if (on) p.ink else p.inkSub.copy(alpha = 0.85f),
                            fontSize = 11.sp,
                            fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- 2. 随光倾斜

class TiltState {
    var rotX by mutableFloatStateOf(0f)
    var rotY by mutableFloatStateOf(0f)
    var glow by mutableFloatStateOf(0f)
    var touch by mutableStateOf(Offset.Unspecified)
}

@Composable
fun rememberTiltState(): TiltState = remember { TiltState() }

/**
 * 磨砂卡片的「随光倾斜」：按住卡片的某个位置，
 * 卡片朝手指方向微 3D 倾斜、边框提亮、指尖处浮出一团柔光；松手弹回。
 * （用 animateFloatAsState 驱动，保证倾斜真的参与重组刷新）
 */
@Composable
fun Modifier.tiltGlow(state: TiltState): Modifier {
    val rx by animateFloatAsState(state.rotX, spring(dampingRatio = 0.45f, stiffness = 600f), label = "rx")
    val ry by animateFloatAsState(state.rotY, spring(dampingRatio = 0.45f, stiffness = 600f), label = "ry")
    val g by animateFloatAsState(state.glow, tween(180), label = "g")
    return this
        .graphicsLayer {
            rotationX = rx
            rotationY = ry
            cameraDistance = 18f * density
            scaleX = 1f + 0.02f * g
            scaleY = 1f + 0.02f * g
        }
        .pointerInput(Unit) { tiltPress(state) }
}

@Composable
fun Modifier.tiltGlowClickable(state: TiltState, onClick: () -> Unit): Modifier {
    val rx by animateFloatAsState(state.rotX, spring(dampingRatio = 0.45f, stiffness = 600f), label = "rx")
    val ry by animateFloatAsState(state.rotY, spring(dampingRatio = 0.45f, stiffness = 600f), label = "ry")
    val g by animateFloatAsState(state.glow, tween(180), label = "g")
    return this
        .graphicsLayer {
            rotationX = rx
            rotationY = ry
            cameraDistance = 18f * density
            scaleX = 1f + 0.02f * g
            scaleY = 1f + 0.02f * g
        }
        .pointerInput(Unit) {
            detectTapGestures(
                onPress = {
                    tiltPressPoint(state, it, size.width.toFloat(), size.height.toFloat())
                    tryAwaitRelease()
                    state.rotX = 0f; state.rotY = 0f; state.glow = 0f
                },
                onTap = { onClick() },
            )
        }
}

private suspend fun androidx.compose.ui.input.pointer.PointerInputScope.tiltPress(state: TiltState) {
    detectTapGestures(
        onPress = {
            tiltPressPoint(state, it, size.width.toFloat(), size.height.toFloat())
            tryAwaitRelease()
            state.rotX = 0f; state.rotY = 0f; state.glow = 0f
        },
    )
}

private fun tiltPressPoint(state: TiltState, pos: Offset, w: Float, h: Float) {
    val cw = w.coerceAtLeast(1f)
    val ch = h.coerceAtLeast(1f)
    val dx = (pos.x / cw - 0.5f) * 2f
    val dy = (pos.y / ch - 0.5f) * 2f
    state.touch = pos
    state.rotY = -dx * 4.6f - (if (dx >= 0) 1f else -1f) * 2.6f
    state.rotX = dy * 4.6f + (if (dy >= 0) 1f else -1f) * 2.6f
    state.glow = 1f
}

/** 卡面柔光层：放在卡片内容之上、不拦截触摸 */
@Composable
fun TiltGlowOverlay(state: TiltState, corner: Int = 28) {
    val p = LocalPalette.current
    val glow by animateFloatAsState(state.glow, tween(220), label = "glow")
    if (glow <= 0.01f) return
    val pos = state.touch
    Box(
        Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(corner.dp))
            .background(
                Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.30f * glow), Color.Transparent),
                    center = if (pos.isSpecified) pos else Offset(180f, 120f),
                    radius = 520f,
                )
            )
            .then(
                Modifier.border(
                    width = 1.dp,
                    color = p.accent.copy(alpha = 0.55f * glow),
                    shape = RoundedCornerShape(corner.dp),
                )
            )
    )
}

// ---------------------------------------------------------------- 4. 水滴筛选

/**
 * 水滴筛选：默认一颗玻璃胶囊；点开时胶囊像水滴一样裂开，
 * 选项依次弹出（错峰）；选中后其余选项融回胶囊。
 */
@Composable
fun WaterDropFilter(
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    allLabel: String = "全部",
) {
    val p = LocalPalette.current
    var open by remember { mutableStateOf(false) }
    val labels = listOf(allLabel) + options

    BoxWithConstraints(modifier.fillMaxWidth()) {
        val full = maxWidth
        val collapsed = 108.dp
        val w by animateDpAsState(
            targetValue = if (open) full else collapsed,
            animationSpec = if (open) tween(280, easing = FastOutSlowInEasing)
            else spring(dampingRatio = 0.78f, stiffness = 420f),
            label = "dropW",
        )
        val radius by animateDpAsState(
            targetValue = if (open) 26.dp else 50.dp,
            animationSpec = tween(280, easing = FastOutSlowInEasing),
            label = "dropR",
        )
        Surface(
            modifier = Modifier.width(w),
            shape = RoundedCornerShape(radius),
            color = p.field,
            contentColor = p.ink,
            border = BorderStroke(0.9.dp, p.stroke),
            shadowElevation = if (open) 10.dp else 0.dp,
        ) {
            AnimatedContent(
                targetState = open,
                transitionSpec = {
                    (fadeIn(tween(210)) + scaleIn(initialScale = 0.95f, animationSpec = tween(240)))
                        .togetherWith(fadeOut(tween(110)) + scaleOut(targetScale = 0.97f, animationSpec = tween(110)))
                },
                label = "dropContent",
            ) { isOpen ->
                if (!isOpen) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .pointerInput(Unit) { detectTapGestures(onTap = { open = true }) }
                            .padding(horizontal = 15.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(selected, color = p.ink, fontSize = 13.5.sp, maxLines = 1)
                        Text("▾", color = p.inkSub, fontSize = 12.sp)
                    }
                } else {
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        labels.chunked(4).forEachIndexed { ri, chunk ->
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                chunk.forEachIndexed { ci, label ->
                                    val i = ri * 4 + ci
                                    val on = label == selected || (i == 0 && selected == allLabel)
                                    var shown by remember { mutableStateOf(false) }
                                    LaunchedEffect(Unit) {
                                        delay(30L + i * 24L)
                                        shown = true
                                    }
                                    val sc by animateFloatAsState(
                                        targetValue = if (shown) 1f else 0.2f,
                                        animationSpec = spring(dampingRatio = 0.52f, stiffness = 680f),
                                        label = "dropItem",
                                    )
                                    val al by animateFloatAsState(if (shown) 1f else 0f, tween(170), label = "dropA")
                                    Surface(
                                        modifier = Modifier
                                            .graphicsLayer(scaleX = sc, scaleY = sc, alpha = al)
                                            .pointerInput(label) {
                                                detectTapGestures(onTap = {
                                                    onSelect(if (i == 0) allLabel else label)
                                                    open = false
                                                })
                                            },
                                        shape = RoundedCornerShape(50),
                                        color = if (on) p.accent else Color.Transparent,
                                        contentColor = if (on) p.onAccent else p.onCardSub,
                                        border = if (on) null else BorderStroke(0.8.dp, p.border),
                                    ) {
                                        Text(
                                            label,
                                            fontSize = 12.5.sp,
                                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- 数字滚动

@Composable
fun NumberRoll(value: Double, modifier: Modifier = Modifier, prefix: String = "¥") {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(value) {
        anim.animateTo(value.toFloat(), tween(520, easing = FastOutSlowInEasing))
    }
    Text(
        prefix + com.wuji.app.data.money(anim.value.toDouble()).removePrefix("¥"),
        modifier = modifier,
        color = LocalPalette.current.onCard,
        fontSize = 30.sp,
        fontWeight = FontWeight.Normal,
    )
}
