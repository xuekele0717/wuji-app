package com.wuji.app.data

import android.content.Context
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import org.json.JSONArray
import java.util.UUID

/**
 * 物品仓库：内存里一份列表 + SharedPreferences 落盘。
 * 写入是同步提交（commit），避免「改完立刻杀进程丢数据」这个老坑。
 */
object ItemStore {

    private const val PREFS = "wuji_items"
    private const val KEY = "items_v3"

    var items by mutableStateOf<List<Item>>(emptyList())
        private set

    private var appContext: Context? = null
    private var loaded = false

    fun init(context: Context) {
        if (loaded) return
        appContext = context.applicationContext
        items = read(context)
        loaded = true
    }

    private fun read(context: Context): List<Item> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
            ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList { for (i in 0 until arr.length()) add(Item.fromJson(arr.getJSONObject(i))) }
        }.getOrDefault(emptyList())
    }

    private fun persist() {
        val ctx = appContext ?: return
        val arr = JSONArray()
        items.forEach { arr.put(it.toJson()) }
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY, arr.toString()).commit()
    }

    fun add(item: Item) {
        items = items + item
        persist()
    }

    fun update(item: Item) {
        items = items.map { if (it.id == item.id) item else it }
        persist()
    }

    fun remove(id: String) {
        items = items.filterNot { it.id == id }
        persist()
    }

    fun clear() {
        items = emptyList()
        persist()
    }

    fun find(id: String?): Item? = items.firstOrNull { it.id == id }

    fun newId(): String = UUID.randomUUID().toString()

    // ---------- 汇总 ----------

    fun total(): Double = items.sumOf { it.line }

    fun netTotal(): Double = items.sumOf { it.netCost }

    fun units(): Int = items.sumOf { it.qty }

    fun byCategory(): List<Pair<String, Double>> =
        items.groupBy { it.category }
            .map { (k, v) -> k to v.sumOf { it.line } }
            .sortedByDescending { it.second }

    fun top(n: Int): List<Item> = items.sortedByDescending { it.line }.take(n)

    fun proofCount(): Int = items.sumOf { it.proofs.size }

    fun noProofCount(): Int = items.count { it.proofs.isEmpty() }

    fun exportJson(): String {
        val arr = JSONArray()
        items.forEach { arr.put(it.toJson()) }
        return arr.toString(2)
    }

    // ---------- 示例数据 ----------

    fun seedDemo() {
        val demo = listOf(
            Item(newId(), "机械键盘", 1280.0, 1, "2023-03-12", "数码",
                note = "青轴，办公用", sn = "KB-A75-2023", warranty = "已过保",
                source = "官方旗舰店", spend = 120.0),
            Item(newId(), "降噪耳机", 1999.0, 1, "2023-11-02", "数码",
                note = "通勤主力", sn = "HP-1000XM4", warranty = "已过保", source = "京东自营"),
            Item(newId(), "升降桌", 2399.0, 1, "2024-05-20", "家具",
                note = "1.4m 双电机", warranty = "保修中", source = "线下门店"),
            Item(newId(), "半自动咖啡机", 3680.0, 1, "2024-09-08", "厨具",
                note = "每天一杯", warranty = "保修中", spend = 380.0),
            Item(newId(), "机械腕表", 8600.0, 1, "2022-06-18", "收藏",
                note = "自动机械", sn = "W-8800", warranty = "已过保", source = "专柜"),
            Item(newId(), "微单相机", 4980.0, 1, "2023-08-30", "数码",
                note = "旅行拍照", warranty = "已过保", income = 600.0, source = "二手购入"),
            Item(newId(), "平板电脑", 3299.0, 1, "2024-02-14", "数码",
                note = "看剧 + 笔记", warranty = "保修中"),
        )
        items = demo
        persist()
    }
}
