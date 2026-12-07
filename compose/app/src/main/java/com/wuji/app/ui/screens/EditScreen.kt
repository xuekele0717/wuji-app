package com.wuji.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wuji.app.data.CATEGORIES
import com.wuji.app.ui.components.RangeDateField
import com.wuji.app.ui.components.WheelDateField
import com.wuji.app.data.ImageStore
import com.wuji.app.data.Item
import com.wuji.app.data.ItemStore
import com.wuji.app.data.ITEM_STATES
import com.wuji.app.data.WARRANTY_STATES
import com.wuji.app.data.today
import com.wuji.app.ui.theme.CircleIconButton
import com.wuji.app.ui.theme.GlassCard
import com.wuji.app.ui.theme.GlassPill
import com.wuji.app.ui.theme.LocalPalette
import com.wuji.app.ui.theme.SectionLabel
import com.wuji.app.ui.theme.WujiField
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditScreen(item: Item?, onClose: () -> Unit) {
    val p = LocalPalette.current
    val ctx = LocalContext.current
    val editing = item != null

    var name by remember { mutableStateOf(item?.name ?: "") }
    var price by remember { mutableStateOf(if (item != null) trimNum(item.price) else "") }
    var qty by remember { mutableStateOf((item?.qty ?: 1).toString()) }
    var date by remember { mutableStateOf(item?.date?.ifBlank { today() } ?: today()) }
    var category by remember { mutableStateOf(item?.category ?: CATEGORIES.first()) }
    var state by remember { mutableStateOf(item?.state ?: ITEM_STATES.first()) }
    var note by remember { mutableStateOf(item?.note ?: "") }
    var prodDate by remember { mutableStateOf(item?.prodDate ?: "") }
    var sn by remember { mutableStateOf(item?.sn ?: "") }
    var warranty by remember { mutableStateOf(item?.warranty ?: "未填") }
    var source by remember { mutableStateOf(item?.source ?: "") }
    var link by remember { mutableStateOf(item?.link ?: "") }
    var income by remember { mutableStateOf(if ((item?.income ?: 0.0) > 0) trimNum(item!!.income) else "") }
    var spend by remember { mutableStateOf(if ((item?.spend ?: 0.0) > 0) trimNum(item!!.spend) else "") }
    var orig by remember { mutableStateOf(if ((item?.orig ?: 0.0) > 0) trimNum(item!!.orig) else "") }
    var currency by remember { mutableStateOf(item?.currency ?: "CNY") }
    var useStart by remember { mutableStateOf(item?.useStart ?: "") }
    var useEnd by remember { mutableStateOf(item?.useEnd ?: "") }

    var cover by remember { mutableStateOf(item?.cover) }
    val proofs = remember { mutableStateListOf<String>().apply { addAll(item?.proofs ?: emptyList()) } }
    var tips by remember { mutableStateOf<String?>(null) }

    val pickCover = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val path = ImageStore.import(ctx, uri)
            if (path != null) cover = path else tips = "封面读取失败，换一张试试"
        }
    }
    val pickProofs = rememberLauncherForActivityResult(
        ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        var ok = 0
        uris.forEach { uri ->
            val path = ImageStore.import(ctx, uri)
            if (path != null) { proofs.add(path); ok++ }
        }
        tips = if (ok > 0) "已添加 $ok 张凭证" else "没有读取到图片"
    }

    fun save() {
        val n = name.trim()
        if (n.isEmpty()) { tips = "先给物品起个名字"; return }
        val pr = price.toDoubleOrNull() ?: 0.0
        val q = qty.toIntOrNull()?.coerceAtLeast(1) ?: 1
        val data = (item ?: Item(id = ItemStore.newId(), name = n)).copy(
            name = n,
            price = pr,
            qty = q,
            date = date.trim(),
            category = category,
            cover = cover,
            proofs = proofs.toList(),
            note = note.trim(),
            prodDate = prodDate.trim(),
            sn = sn.trim(),
            warranty = warranty,
            source = source.trim(),
            link = link.trim(),
            income = income.toDoubleOrNull() ?: 0.0,
            spend = spend.toDoubleOrNull() ?: 0.0,
            orig = orig.toDoubleOrNull() ?: 0.0,
            currency = currency.trim().ifBlank { "CNY" },
            state = state,
            useStart = useStart,
            useEnd = useEnd,
        )
        if (editing) ItemStore.update(data) else ItemStore.add(data)
        onClose()
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircleIconButton(Icons.AutoMirrored.Outlined.ArrowBack, onClose)
            Text(
                if (editing) "编辑物品" else "新增物品",
                color = if (p.isDarkPage) p.onCard else androidx.compose.ui.graphics.Color(0xFF2B211C),
                fontSize = 22.sp,
                modifier = Modifier.padding(start = 14.dp),
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 40.dp),
        ) {
            // 封面 + 凭证
            item {
                GlassCard(modifier = Modifier.padding(12.dp)) {
                    Text("封面图", color = p.onCardSub, fontSize = 12.5.sp)
                    Row(
                        Modifier.padding(top = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        val bmp = remember(cover) { ImageStore.load(cover)?.asImageBitmap() }
                        Box(
                            Modifier
                                .size(96.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(p.cardAlt)
                                .clickable { pickCover.launch("image/*") },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (bmp != null) {
                                Image(bmp, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                            } else {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        Icons.Outlined.AddPhotoAlternate, null,
                                        Modifier.size(26.dp), tint = p.onCardSub,
                                    )
                                    Text("选封面", color = p.onCardSub, fontSize = 11.sp)
                                }
                            }
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (bmp != null) {
                                Box(
                                    Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(p.cardAlt)
                                        .clickable { ImageStore.delete(cover); cover = null }
                                        .padding(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.Close, null, Modifier.size(14.dp), tint = p.onCardSub)
                                        Text(
                                            "移除封面", color = p.onCardSub, fontSize = 12.sp,
                                            modifier = Modifier.padding(start = 4.dp),
                                        )
                                    }
                                }
                            }
                            Text(
                                "选一张能认出它的图，列表里会显示缩略图",
                                color = p.onCardSub, fontSize = 11.5.sp,
                            )
                        }
                    }
                }
            }

            item { SectionLabel("基本信息") }
            item {
                GlassCard(modifier = Modifier.padding(horizontal = 12.dp)) {
                    WujiField(name, { name = it }, "名称（必填）")
                    Row(
                        Modifier.padding(top = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        WujiField(
                            price, { price = it.filter { c -> c.isDigit() || c == '.' } },
                            "单价 ¥",
                            modifier = Modifier.weight(1.35f),
                            keyboardType = KeyboardType.Decimal,
                        )
                        WujiField(
                            qty, { qty = it.filter { c -> c.isDigit() }.take(4) },
                            "数量",
                            modifier = Modifier.weight(0.75f),
                            keyboardType = KeyboardType.Number,
                        )
                    }
                    Box(Modifier.padding(top = 12.dp)) {
                        WheelDateField("购买日期", date, { date = it })
                    }
                    Box(Modifier.padding(top = 10.dp)) {
                        RangeDateField("使用时间（可留空）", useStart, useEnd, { s0, e0 ->
                            useStart = s0
                            useEnd = e0
                        })
                    }
                }
            }

            item { SectionLabel("分类") }
            item {
                GlassCard(modifier = Modifier.padding(horizontal = 12.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CATEGORIES.forEach { c -> GlassPill(c, category == c, { category = c }) }
                    }
                    FlowRow(
                        Modifier.padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ITEM_STATES.forEach { s -> GlassPill(s, state == s, { state = s }) }
                    }
                }
            }

            item { SectionLabel("凭证 · 发票与购买记录") }
            item {
                GlassCard(modifier = Modifier.padding(horizontal = 12.dp)) {
                    if (proofs.isNotEmpty()) {
                        proofs.chunked(3).forEach { row ->
                            Row(
                                Modifier.padding(bottom = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                row.forEach { path ->
                                    val bmp = remember(path) { ImageStore.load(path)?.asImageBitmap() }
                                    Box(
                                        Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(p.cardAlt)
                                    ) {
                                        if (bmp != null) {
                                            Image(bmp, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                        }
                                        Box(
                                            Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(5.dp)
                                                .size(22.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(androidx.compose.ui.graphics.Color(0xB3000000))
                                                .clickable {
                                                    proofs.remove(path)
                                                    ImageStore.delete(path)
                                                },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                Icons.Outlined.Close, null,
                                                Modifier.size(13.dp),
                                                tint = androidx.compose.ui.graphics.Color.White,
                                            )
                                        }
                                    }
                                }
                                repeat(3 - row.size) { Box(Modifier.weight(1f)) }
                            }
                        }
                    }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(p.field)
                            .clickable { pickProofs.launch("image/*") }
                            .padding(vertical = 14.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.ReceiptLong, null, Modifier.size(18.dp), tint = p.accentInk)
                        Text(
                            if (proofs.isEmpty()) "上传发票 / 购买记录" else "继续添加（可多选）",
                            color = p.accentInk, fontSize = 13.5.sp,
                            modifier = Modifier.padding(start = 7.dp),
                        )
                    }
                }
            }

            item { SectionLabel("更多档案（可不填）") }
            item {
                GlassCard(modifier = Modifier.padding(horizontal = 12.dp)) {
                    WujiField(note, { note = it }, "备注", singleLine = false, minLines = 2)
                    Box(Modifier.padding(top = 10.dp)) {
                        WujiField(spend, { spend = it.filter { c -> c.isDigit() || c == '.' } }, "其它支出 ¥", keyboardType = KeyboardType.Decimal)
                    }
                    Box(Modifier.padding(top = 10.dp)) {
                        WujiField(income, { income = it.filter { c -> c.isDigit() || c == '.' } }, "累计收入 ¥", keyboardType = KeyboardType.Decimal)
                    }
                    Box(Modifier.padding(top = 10.dp)) {
                        WujiField(orig, { orig = it.filter { c -> c.isDigit() || c == '.' } }, "原始价值（可留空）", keyboardType = KeyboardType.Decimal)
                    }
                    Box(Modifier.padding(top = 10.dp)) {
                        WujiField(sn, { sn = it }, "序列号 / SN")
                    }
                    Box(Modifier.padding(top = 12.dp)) {
                        WheelDateField("生产日期（可留空）", prodDate, { prodDate = it }, allowClear = true)
                    }
                    Box(Modifier.padding(top = 10.dp)) {
                        WujiField(source, { source = it }, "来源渠道（京东/线下…）")
                    }
                    Box(Modifier.padding(top = 10.dp)) {
                        WujiField(link, { link = it }, "官方详情链接")
                    }
                    Text(
                        "保修状态",
                        color = p.onCardSub, fontSize = 12.5.sp,
                        modifier = Modifier.padding(top = 12.dp, bottom = 8.dp),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WARRANTY_STATES.forEach { w ->
                            GlassPill(w, warranty == w, { warranty = w })
                        }
                    }
                }
            }

            if (tips != null) {
                item {
                    Text(
                        tips!!, color = p.accentInk, fontSize = 12.5.sp,
                        modifier = Modifier.padding(start = 26.dp, top = 10.dp),
                    )
                }
            }

            item {
                Box(
                    Modifier
                        .padding(horizontal = 12.dp, vertical = 12.dp)
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(p.accent)
                        .clickable { save() },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        if (editing) "保存修改" else "保存物品",
                        color = p.onAccent,
                        fontSize = 16.sp,
                    )
                }
            }
        }
    }
}

private fun trimNum(v: Double): String =
    if (v == v.toLong().toDouble()) v.toLong().toString() else v.toString()
