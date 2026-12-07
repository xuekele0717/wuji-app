package com.wuji.app.ui.theme

import android.os.Build
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** 玻璃质感：半透明白渐变 + 顶部高光 + 细描边 + 柔和投影。 */
fun Modifier.frost(
    shape: Shape,
    palette: Palette,
    elevation: Dp = 16.dp,
    borderWidth: Dp = 0.9.dp,
): Modifier = this
    .shadow(
        elevation = elevation,
        shape = shape,
        clip = false,
        ambientColor = Color.Black.copy(alpha = if (palette.isDarkPage) 0.5f else 0.16f),
        spotColor = Color.Black.copy(alpha = if (palette.isDarkPage) 0.45f else 0.14f),
    )
    .clip(shape)
    .drawBehind {
        drawRect(
            Brush.linearGradient(
                colors = listOf(palette.glassTop, palette.glassBottom),
                start = Offset.Zero,
                end = Offset(size.width, size.height),
            )
        )
        // 顶部 1px 高光（inset 0 1px 0 rgba(255,255,255,.35) 的等价物）
        drawRect(
            Brush.verticalGradient(
                colors = listOf(Color.White.copy(alpha = 0.34f), Color.Transparent),
                startY = 0f,
                endY = 2.5f,
            )
        )
    }
    .border(borderWidth, palette.stroke, shape)

/**
 * 页面底色：饱和渐变 + 三团缓慢漂浮的柔光（对应第一版 .bg 与 .b1/.b2/.b3）。
 * 柔光层做真实模糊（API31+ RenderEffect），页面因此有「雾面体积」而不是一块平色。
 */
@Composable
fun WujiBackdrop(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val p = LocalPalette.current
    val inf = rememberInfiniteTransition(label = "backdrop")
    val d1 by inf.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(26000, easing = LinearEasing), RepeatMode.Reverse),
        label = "d1",
    )
    val d2 by inf.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(19000, easing = LinearEasing), RepeatMode.Reverse),
        label = "d2",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                // 160deg 线性底
                drawRect(
                    Brush.linearGradient(
                        colors = listOf(p.bgA, p.bgB, p.bgC),
                        start = Offset(size.width * 0.12f, 0f),
                        end = Offset(size.width * 0.88f, size.height),
                    )
                )
                // 三团径向光（与 CSS radial-gradient 一一对应）
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(p.radA.copy(alpha = 0.95f), Color.Transparent),
                        center = Offset(size.width * 0.18f, size.height * 0.06f),
                        radius = size.width * 1.25f,
                    )
                )
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(p.radB.copy(alpha = 0.8f), Color.Transparent),
                        center = Offset(size.width * 0.92f, size.height * 0.16f),
                        radius = size.width * 1.0f,
                    )
                )
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(p.radC.copy(alpha = 0.9f), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 1.08f),
                        radius = size.width * 1.15f,
                    )
                )
            },
    ) {
        // 漂浮光斑层（独立 layer 才能整体模糊）
        Box(
            Modifier
                .fillMaxSize()
                .then(if (Build.VERSION.SDK_INT >= 31) Modifier.blur(64.dp) else Modifier)
                .drawBehind {
                    val w = size.width
                    val h = size.height
                    drawCircle(
                        color = p.blob1.copy(alpha = p.blobAlpha * 0.85f),
                        radius = w * 0.40f,
                        center = Offset(w * (0.02f + 0.05f * d1), h * 0.04f + 26f * d1),
                    )
                    drawCircle(
                        color = p.blob2.copy(alpha = p.blobAlpha * 0.75f),
                        radius = w * 0.33f,
                        center = Offset(w * (1.02f - 0.06f * d2), h * 0.22f + 18f * d2),
                    )
                    drawCircle(
                        color = p.blob3.copy(alpha = p.blobAlpha * 0.7f),
                        radius = w * 0.42f,
                        center = Offset(w * (0.28f + 0.04f * d2), h * 0.96f - 20f * d1),
                    )
                }
        )
        content()
    }
}

/** 磨砂玻璃卡：白色半透明渐变 + 细白描边 + 大圆角 + 柔和投影。 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    corner: Int = 28,
    contentPadding: Int = 18,
    elevation: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(corner.dp)
    var m = modifier
        .fillMaxWidth()
        .frost(shape = shape, palette = p, elevation = elevation)
    if (onClick != null) m = m.clickable(onClick = onClick)
    Column(modifier = m.padding(contentPadding.dp), content = content)
}

/** 卡内的一行：左图标 / 标题副标题 / 右值 + 箭头。 */
@Composable
fun GlassRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    value: String? = null,
    onClick: (() -> Unit)? = null,
    showDivider: Boolean = false,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val p = LocalPalette.current
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (icon != null) {
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(p.onFill)
                        .border(0.7.dp, p.stroke, RoundedCornerShape(11.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, null, Modifier.size(19.dp), tint = p.accentInk)
                }
            }
            Column(Modifier.weight(1f)) {
                Text(title, color = p.ink, fontSize = 16.sp)
                if (subtitle != null) {
                    Text(subtitle, color = p.inkSub, fontSize = 12.5.sp, modifier = Modifier.padding(top = 2.dp))
                }
            }
            if (value != null) {
                Text(value, color = p.ink, fontSize = 14.5.sp)
            }
            trailing?.invoke(this)
        }
        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 18.dp),
                thickness = 0.6.dp,
                color = p.stroke.copy(alpha = 0.6f),
            )
        }
    }
}

/** 分组小标题 */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    Box(
        modifier = modifier.padding(start = 24.dp, top = 18.dp, bottom = 8.dp)
    ) {
        Text(
            text = text,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(p.onFill)
                .border(0.8.dp, p.stroke.copy(alpha = 0.7f), RoundedCornerShape(50))
                .padding(horizontal = 11.dp, vertical = 4.dp),
            color = if (p.isDarkPage) p.ink.copy(alpha = 0.92f) else p.ink.copy(alpha = 0.8f),
            fontSize = 12.sp,
        )
    }
}

/** 玻璃胶囊（筛选/排序按钮） */
@Composable
fun GlassPill(
    text: String,
    selected: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(50)
    Row(
        modifier = modifier
            .then(
                if (selected) {
                    Modifier
                        .shadow(10.dp, shape, clip = false, ambientColor = Color.Black.copy(alpha = 0.25f), spotColor = Color.Black.copy(alpha = 0.22f))
                        .clip(shape)
                        .background(p.accent)
                        .border(0.9.dp, p.strokeHi, shape)
                } else {
                    Modifier.frost(shape = shape, palette = p, elevation = 8.dp)
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        val contentColor = if (selected) p.onAccent else p.ink
        if (icon != null) Icon(icon, null, Modifier.size(15.dp), tint = contentColor.copy(alpha = 0.8f))
        Text(text, fontSize = 13.5.sp, color = contentColor)
    }
}

/**
 * 输入框：浮动标签 + 输入文字。
 *
 * 布局要点（避免标签压住文字）：
 * - 标签与文字**各有固定位置、永不重叠**：标签固定在框内上沿（未输入时距顶 18dp、15sp；
 *   聚焦/有内容后上移到距顶 9dp、11.5sp），文字固定在下半部分（单行贴底、多行从 27dp 起）；
 * - 整个框可点，点哪里都聚焦；
 * - 标签不加任何背景色块（否则在玻璃卡上会露出与卡片不同的灰矩形）。
 * 不用 OutlinedTextField 的原因：它浮起时要在边框上挖缺口并填 containerColor，玻璃卡上必然出色块。
 */
@Composable
fun WujiField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    minLines: Int = 1,
) {
    val p = LocalPalette.current
    var focused by remember { mutableStateOf(false) }
    val multiline = !singleLine || minLines > 1
    val floated = multiline || focused || value.isNotEmpty()
    val prog by animateFloatAsState(
        targetValue = if (floated) 1f else 0f,
        animationSpec = tween(170, easing = FastOutSlowInEasing),
        label = "floatLabel",
    )
    val shape = RoundedCornerShape(16.dp)
    val focus = remember { FocusRequester() }
    val labelTop = (18f - 9f * prog).dp
    val labelSize = (15f - 3.5f * prog).sp

    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = if (multiline) 88.dp else 58.dp)
            .clip(shape)
            .background(p.field)
            .border(
                if (focused) 1.4.dp else 0.9.dp,
                if (focused) p.accent else p.stroke,
                shape,
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { focus.requestFocus() },
    ) {
        Text(
            text = label,
            color = if (focused) p.accentInk else p.inkSub,
            fontSize = labelSize,
            maxLines = 1,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 15.dp)
                .offset(y = labelTop),
        )
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxWidth()
                .align(if (multiline) Alignment.TopStart else Alignment.BottomStart)
                .padding(
                    start = 15.dp,
                    end = 15.dp,
                    top = if (multiline) 27.dp else 0.dp,
                    bottom = if (multiline) 13.dp else 9.dp,
                )
                .focusRequester(focus)
                .onFocusChanged { focused = it.isFocused },
            singleLine = singleLine,
            minLines = minLines,
            textStyle = TextStyle(color = p.ink, fontSize = 16.sp),
            cursorBrush = SolidColor(p.accent),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        )
    }
}

/** 圆形图标按钮（玻璃底） */
@Composable
fun CircleIconButton(
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
) {
    val p = LocalPalette.current
    val shape = CircleShape
    Box(
        modifier = modifier
            .size(40.dp)
            .then(
                if (filled) {
                    Modifier
                        .shadow(12.dp, shape, clip = false, ambientColor = Color.Black.copy(alpha = 0.3f), spotColor = Color.Black.copy(alpha = 0.25f))
                        .clip(shape)
                        .background(p.accent)
                } else {
                    Modifier.frost(shape = shape, palette = p, elevation = 8.dp, borderWidth = 0.8.dp)
                }
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, Modifier.size(19.dp), tint = if (filled) p.onAccent else p.ink)
    }
}
