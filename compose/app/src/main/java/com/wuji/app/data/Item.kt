package com.wuji.app.data

import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToLong

val CATEGORIES = listOf("数码", "家电", "家具", "厨具", "服饰", "出行", "收藏", "其他")
val ITEM_STATES = listOf("在用", "闲置", "已出", "已坏")
val WARRANTY_STATES = listOf("保修中", "已过保", "未填")

data class Item(
    val id: String,
    val name: String,
    val price: Double = 0.0,
    val qty: Int = 1,
    val date: String = "",
    val category: String = "其他",
    val cover: String? = null,
    val proofs: List<String> = emptyList(),
    val note: String = "",
    val prodDate: String = "",
    val sn: String = "",
    val warranty: String = "未填",
    val source: String = "",
    val link: String = "",
    val income: Double = 0.0,
    val spend: Double = 0.0,
    val orig: Double = 0.0,
    val currency: String = "CNY",
    val state: String = "在用",
    /** 使用时间区间（起 / 止，yyyy-MM-dd）；为空表示按购买日→今天计算 */
    val useStart: String = "",
    val useEnd: String = "",
) {
    /** 购入总价：单价 × 数量 */
    val line: Double get() = price * qty

    /** 净成本：购入总价 + 其它支出 − 累计收入 */
    val netCost: Double get() = line + spend - income

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id); put("name", name); put("price", price); put("qty", qty)
        put("date", date); put("category", category); put("cover", cover ?: "")
        put("proofs", JSONArray(proofs)); put("note", note)
        put("prodDate", prodDate); put("sn", sn); put("warranty", warranty)
        put("source", source); put("link", link); put("income", income)
        put("spend", spend); put("orig", orig); put("currency", currency); put("state", state)
        put("useStart", useStart); put("useEnd", useEnd)
    }

    companion object {
        fun fromJson(o: JSONObject): Item {
            val arr = o.optJSONArray("proofs")
            val proofs = buildList {
                if (arr != null) for (i in 0 until arr.length()) add(arr.optString(i))
            }
            return Item(
                id = o.optString("id"),
                name = o.optString("name"),
                price = o.optDouble("price", 0.0),
                qty = max(1, o.optInt("qty", 1)),
                date = o.optString("date"),
                category = o.optString("category", "其他"),
                cover = o.optString("cover").ifBlank { null },
                proofs = proofs,
                note = o.optString("note"),
                prodDate = o.optString("prodDate"),
                sn = o.optString("sn"),
                warranty = o.optString("warranty", "未填"),
                source = o.optString("source"),
                link = o.optString("link"),
                income = o.optDouble("income", 0.0),
                spend = o.optDouble("spend", 0.0),
                orig = o.optDouble("orig", 0.0),
                currency = o.optString("currency", "CNY"),
                state = o.optString("state", "在用"),
                useStart = o.optString("useStart"),
                useEnd = o.optString("useEnd"),
            )
        }
    }
}

// ---------- 格式化 ----------

private val dayFmt = SimpleDateFormat("yyyy-MM-dd", Locale.CHINA)

fun today(): String = dayFmt.format(Date())

private fun parseDay(s: String): Date? = runCatching { dayFmt.parse(s) }.getOrNull()

/** 已经使用了多少天（不足一天按 1 天算） */
fun daysSince(date: String): Int {
    val d = parseDay(date) ?: return 0
    val ms = System.currentTimeMillis() - d.time
    if (ms <= 0) return 1
    return max(1, (ms / 86_400_000.0).roundToLong().toInt())
}

/** 使用天数：有使用区间用区间，否则购买日→今天 */
fun useDays(date: String, useStart: String, useEnd: String): Int {
    if (useStart.isNotBlank() && useEnd.isNotBlank()) {
        val a = parseDay(useStart)
        val b = parseDay(useEnd)
        if (a != null && b != null) {
            val d = ((b.time - a.time) / 86_400_000.0).roundToLong().toInt() + 1
            return max(1, d)
        }
    }
    return daysSince(date)
}

fun perDayCost(netCost: Double, date: String, useStart: String = "", useEnd: String = ""): Double {
    val days = useDays(date, useStart, useEnd)
    if (days <= 0) return 0.0
    return netCost / days
}

/** ¥12,345 / ¥12,345.67（整数不显示小数） */
fun money(v: Double): String {
    val neg = v < 0
    val a = kotlin.math.abs(v)
    val whole = a.toLong()
    val cents = ((a - whole) * 100).roundToLong().toInt()
    val s = StringBuilder()
    val ws = whole.toString()
    for ((i, c) in ws.withIndex()) {
        if (i > 0 && (ws.length - i) % 3 == 0) s.append(',')
        s.append(c)
    }
    if (cents > 0) s.append('.').append(String.format(Locale.US, "%02d", cents))
    return (if (neg) "-¥" else "¥") + s
}

/** 保留两位小数（日均展示用） */
fun money2(v: Double): String = "¥" + String.format(Locale.US, "%.2f", v)

fun monthKey(date: String): String = if (date.length >= 7) date.substring(0, 7) else "未知"

fun recentMonths(n: Int): List<String> {
    val out = ArrayList<String>()
    val cal = java.util.Calendar.getInstance()
    val f = SimpleDateFormat("yyyy-MM", Locale.CHINA)
    repeat(n) {
        out.add(f.format(cal.time))
        cal.add(java.util.Calendar.MONTH, -1)
    }
    return out.reversed()
}
