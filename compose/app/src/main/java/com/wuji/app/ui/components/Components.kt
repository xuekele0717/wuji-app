package com.wuji.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wuji.app.ui.theme.GlassCard
import com.wuji.app.ui.theme.LocalPalette

/** 小指标块：卡内一个数字 + 说明 */
@Composable
fun KpiTile(
    label: String,
    value: String,
    hint: String? = null,
    modifier: Modifier = Modifier,
    highlight: Boolean = false,
) {
    val p = LocalPalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(p.onFill)
            .border(0.8.dp, p.stroke.copy(alpha = 0.75f), RoundedCornerShape(18.dp))
            .padding(13.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(label, color = p.inkSub, fontSize = 11.5.sp)
        Text(
            value,
            color = if (highlight) p.ink else p.ink,
            fontSize = if (highlight) 21.sp else 18.sp,
            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
        )
        if (hint != null) Text(hint, color = p.inkFaint, fontSize = 11.sp)
    }
}

/** 横向占比条 */
@Composable
fun RatioBar(label: String, value: Double, ratio: Float, count: Int) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("$label · $count 件", color = p.onCard, fontSize = 13.5.sp)
            Box(Modifier.weight(1f))
            Text(
                "${(ratio * 100).toInt()}%",
                color = p.onCardSub,
                fontSize = 11.5.sp,
                modifier = Modifier.padding(end = 8.dp),
            )
            Text(com.wuji.app.data.money(value), color = p.onCard, fontSize = 13.5.sp)
        }
        Box(
            Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
                .height(6.dp)
                .clip(RoundedCornerShape(50))
                .background(p.onFill)
        ) {
            Box(
                Modifier
                    .fillMaxWidth(ratio.coerceIn(0.02f, 1f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(p.accent)
            )
        }
    }
}

/** 空状态：玻璃卡 + 说明 + 主按钮 */
@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val p = LocalPalette.current
    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(icon, null, Modifier.size(44.dp), tint = p.onCardSub)
            Text(
                title,
                color = p.onCard,
                fontSize = 16.sp,
                modifier = Modifier.padding(top = 14.dp),
            )
            Text(
                subtitle,
                color = p.onCardSub,
                fontSize = 12.5.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp, start = 24.dp, end = 24.dp),
            )
            if (actionText != null && onAction != null) {
                Box(
                    Modifier
                        .padding(top = 18.dp)
                        .clip(RoundedCornerShape(50))
                        .background(p.accent)
                        .clickable(onClick = onAction)
                        .padding(horizontal = 22.dp, vertical = 11.dp)
                ) {
                    Text(actionText, color = p.onAccent, fontSize = 14.sp)
                }
            }
        }
    }
}

/** 页面大标题栏：leading（左槽，菜单/返回）+ 标题 + 右侧操作 */
@Composable
fun PageHeader(
    title: String,
    modifier: Modifier = Modifier,
    leading: (@Composable androidx.compose.foundation.layout.RowScope.() -> Unit)? = null,
    actions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {},
) {
    val p = LocalPalette.current
    Row(
        modifier = modifier.fillMaxWidth().padding(start = if (leading != null) 14.dp else 24.dp, end = 18.dp, top = 10.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                content = leading,
            )
            androidx.compose.foundation.layout.Spacer(Modifier.size(6.dp))
        }
        Text(
            title,
            color = p.ink,
            fontSize = 32.sp,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
            letterSpacing = 1.sp,
        )
        Box(Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), content = actions)
    }
}
