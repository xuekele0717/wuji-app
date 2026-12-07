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

    // ---------- 导入 ----------

    /** 解析导入的 JSON 文本；格式不对或内容为空抛异常，由调用方提示 */
    fun parseJson(text: String): List<Item> {
        val t = text.trim()
        require(t.startsWith("[")) { "不是有效的备份文件（应以 [ 开头）" }
        val arr = JSONArray(t)
        val list = buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val it = Item.fromJson(o)
                require(it.name.isNotBlank()) { "第 ${i + 1} 条缺少物品名称" }
                add(it)
            }
        }
        require(list.isNotEmpty()) { "文件里没有物品" }
        return list
    }

    /** 合并导入：id 已存在则跳过，id 为空则重新生成；返回实际新增条数 */
    fun merge(list: List<Item>): Int {
        val seen = items.map { it.id }.toMutableSet()
        val added = mutableListOf<Item>()
        list.forEach {
            val id = it.id.ifBlank { newId() }
            if (seen.add(id)) added += it.copy(id = id)
        }
        if (added.isNotEmpty()) {
            items = items + added
            persist()
        }
        return added.size
    }

    /** 覆盖导入：清空现有物品，全部换成 list */
    fun replaceAll(list: List<Item>) {
        items = list.map { if (it.id.isBlank()) it.copy(id = newId()) else it }
        persist()
    }
}
