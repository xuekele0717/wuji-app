package com.wuji.app.data

import org.json.JSONObject

/** 支出分类 */
val EXPENSE_CATEGORIES = listOf("推广", "佣金", "素材", "工具", "其他")

/** 收入分类 */
val INCOME_CATEGORIES = listOf("服务收入", "其他")

/** 来源平台 */
val PLATFORMS = listOf("闲鱼", "小红书", "其他")

const val ENTRY_INCOME = "income"
const val ENTRY_EXPENSE = "expense"

/** 一个项目 = 一条长期在做的业务线（如「PPT 代做」） */
data class Project(
    val id: String,
    val name: String,
    /** 开始时间 yyyy-MM-dd，用于计算月均 */
    val start: String = "",
    val note: String = "",
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id); put("name", name); put("start", start); put("note", note)
    }

    companion object {
        fun fromJson(o: JSONObject): Project = Project(
            id = o.optString("id"),
            name = o.optString("name"),
            start = o.optString("start").ifBlank { o.optString("startDate") },
            note = o.optString("note"),
        )
    }
}

/** 一笔收支流水 */
data class Entry(
    val id: String,
    val projectId: String,
    /** income / expense */
    val type: String = ENTRY_EXPENSE,
    val amount: Double = 0.0,
    val date: String = "",
    val category: String = "",
    val platform: String = "",
    val orderNo: String = "",
    val note: String = "",
) {
    val isIncome: Boolean get() = type == ENTRY_INCOME

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id); put("projectId", projectId); put("type", type); put("amount", amount)
        put("date", date); put("category", category); put("platform", platform)
        put("orderNo", orderNo); put("note", note)
    }

    companion object {
        fun fromJson(o: JSONObject): Entry {
            val rawType = o.optString("type").trim()
            val income = rawType == ENTRY_INCOME || rawType == "收入" || rawType == "营收"
            val amount = o.optString("amount", "").toDoubleOrNull() ?: o.optDouble("amount", 0.0)
            return Entry(
                id = o.optString("id"),
                projectId = o.optString("projectId").ifBlank { o.optString("project_id") },
                type = if (income) ENTRY_INCOME else ENTRY_EXPENSE,
                amount = amount,
                date = o.optString("date"),
                category = o.optString("category"),
                platform = o.optString("platform"),
                orderNo = o.optString("orderNo").ifBlank { o.optString("order_no") },
                note = o.optString("note"),
            )
        }
    }
}

/** 某项目的汇总指标 */
data class ProjectStats(
    val income: Double,
    val expense: Double,
    val profit: Double,
    val months: Int,
    val avgIncome: Double,
    val monthIncome: Double,
    val monthExpense: Double,
    val monthProfit: Double,
)

/** 自然月账本的一行 */
data class MonthRow(
    val month: String,
    val income: Double,
    val expense: Double,
    val profit: Double,
)

/** 规范日期：yyyy-MM-dd；解析失败返回 fallback */
fun normDate(raw: String, fallback: String = ""): String {
    val s = raw.trim().replace('/', '-').replace('.', '-')
    if (s.isEmpty()) return fallback
    val parts = s.split("-")
    val y = parts.getOrNull(0)?.toIntOrNull() ?: return fallback
    val m = parts.getOrNull(1)?.toIntOrNull() ?: return fallback
    val d = parts.getOrNull(2)?.toIntOrNull() ?: 1
    if (m !in 1..12) return fallback
    return "%04d-%02d-%02d".format(y, m, d.coerceIn(1, 31))
}

/** 从项目开始月到当月的月数：含当月，不满月算 1 个月，没开单的月也计入 */
fun projectMonthCount(start: String, entries: List<Entry>, now: String = today()): Int {
    val base = normDate(start).ifBlank {
        entries.minOfOrNull { normDate(it.date) }?.takeIf { it.length >= 7 }?.let { normDate(it) } ?: now
    }
    val sy = base.substring(0, 4).toIntOrNull() ?: return 1
    val sm = base.substring(5, 7).toIntOrNull() ?: return 1
    val ty = now.substring(0, 4).toIntOrNull() ?: return 1
    val tm = now.substring(5, 7).toIntOrNull() ?: return 1
    return ((ty - sy) * 12 + (tm - sm) + 1).coerceAtLeast(1)
}

fun entryCategories(type: String): List<String> =
    if (type == ENTRY_INCOME) INCOME_CATEGORIES else EXPENSE_CATEGORIES
