package com.wuji.app.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.util.UUID

/** 导入预览：只包含要新增的项目与流水 */
data class ImportPlan(
    val projects: List<Project>,
    val entries: List<Entry>,
    val skipped: Int,
)

/**
 * 项目账本仓库：项目 + 收支流水，SharedPreferences 同步落盘（与 ItemStore 一致）。
 */
object ProjectStore {

    private const val PREFS = "wuji_projects"
    private const val KEY = "ledger_v1"

    var projects by mutableStateOf<List<Project>>(emptyList())
        private set
    var entries by mutableStateOf<List<Entry>>(emptyList())
        private set
    /** 自定义分类：type -> 分类列表；未设置时用默认列表 */
    var customCategories by mutableStateOf<Map<String, List<String>>>(emptyMap())
        private set

    private var appContext: Context? = null
    private var loaded = false

    fun init(context: Context) {
        if (loaded) return
        appContext = context.applicationContext
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
        if (!raw.isNullOrBlank()) {
            runCatching {
                val root = JSONObject(raw)
                val pArr = root.optJSONArray("projects") ?: JSONArray()
                val eArr = root.optJSONArray("entries") ?: JSONArray()
                projects = buildList {
                    for (i in 0 until pArr.length()) {
                        val o = pArr.optJSONObject(i) ?: continue
                        val p = Project.fromJson(o)
                        if (p.name.isNotBlank()) add(if (p.id.isBlank()) p.copy(id = newId()) else p)
                    }
                }
                entries = buildList {
                    for (i in 0 until eArr.length()) {
                        val o = eArr.optJSONObject(i) ?: continue
                        val e = Entry.fromJson(o)
                        if (e.projectId.isNotBlank()) add(if (e.id.isBlank()) e.copy(id = newId()) else e)
                    }
                }
                val cObj = root.optJSONObject("categories")
                if (cObj != null) {
                    val map = HashMap<String, List<String>>()
                    for (t in listOf(ENTRY_EXPENSE, ENTRY_INCOME)) {
                        val arr = cObj.optJSONArray(t) ?: continue
                        val list = ArrayList<String>()
                        for (i in 0 until arr.length()) {
                            val s = arr.optString(i).trim()
                            if (s.isNotBlank() && s !in list) list.add(s)
                        }
                        if (list.isNotEmpty()) map[t] = list
                    }
                    customCategories = map
                }
            }
        }
        loaded = true
    }

    private fun persist() {
        val ctx = appContext ?: return
        val root = JSONObject()
        val pArr = JSONArray(); projects.forEach { pArr.put(it.toJson()) }
        val eArr = JSONArray(); entries.forEach { eArr.put(it.toJson()) }
        root.put("projects", pArr); root.put("entries", eArr)
        if (customCategories.isNotEmpty()) {
            val cObj = JSONObject()
            customCategories.forEach { (t, list) ->
                val arr = JSONArray(); list.forEach { arr.put(it) }
                cObj.put(t, arr)
            }
            root.put("categories", cObj)
        }
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY, root.toString()).commit()
    }

    // ---------- 分类 ----------

    private fun defaultCategories(type: String): List<String> =
        if (type == ENTRY_INCOME) INCOME_CATEGORIES else EXPENSE_CATEGORIES

    /** 当前分类（自定义优先，否则默认） */
    fun categoriesOf(type: String): List<String> {
        val custom = customCategories[type]
        return if (!custom.isNullOrEmpty()) custom else defaultCategories(type)
    }

    private fun saveCategories(type: String, list: List<String>) {
        customCategories = customCategories + (type to list)
        persist()
    }

    fun addCategory(type: String, name: String): Boolean {
        val n = name.trim()
        if (n.isBlank()) return false
        val cur = categoriesOf(type)
        if (cur.any { it == n }) return false
        saveCategories(type, cur + n)
        return true
    }

    /** 改名：该分类下的流水一并改成新名字 */
    fun renameCategory(type: String, old: String, new: String): Boolean {
        val n = new.trim()
        if (n.isBlank() || n == old) return false
        val cur = categoriesOf(type)
        if (cur.any { it == n }) return false
        if (old !in cur) return false
        saveCategories(type, cur.map { if (it == old) n else it })
        entries = entries.map { e ->
            if (e.type == type && e.category == old) e.copy(category = n) else e
        }
        persist()
        return true
    }

    /** 删除分类：该分类下的流水改为「其他」或剩余的第一个分类 */
    fun removeCategory(type: String, name: String): Boolean {
        val cur = categoriesOf(type)
        if (name !in cur) return false
        val left = cur.filterNot { it == name }
        if (left.isEmpty()) return false
        val fallback = left.firstOrNull { it == "其他" } ?: left.first()
        entries = entries.map { e ->
            if (e.type == type && e.category == name) e.copy(category = fallback) else e
        }
        saveCategories(type, left)
        return true
    }

    fun newId(): String = UUID.randomUUID().toString()

    // ---------- 项目 ----------

    fun addProject(p: Project) {
        projects = projects + p
        persist()
    }

    fun updateProject(p: Project) {
        projects = projects.map { if (it.id == p.id) p else it }
        persist()
    }

    /** 删除项目并连带删除其全部流水 */
    fun removeProject(id: String) {
        projects = projects.filterNot { it.id == id }
        entries = entries.filterNot { it.projectId == id }
        persist()
    }

    fun findProject(id: String?): Project? = projects.firstOrNull { it.id == id }

    // ---------- 流水 ----------

    fun addEntry(e: Entry) {
        entries = entries + e
        persist()
    }

    fun updateEntry(e: Entry) {
        entries = entries.map { if (it.id == e.id) e else it }
        persist()
    }

    fun removeEntry(id: String) {
        entries = entries.filterNot { it.id == id }
        persist()
    }

    fun findEntry(id: String?): Entry? = entries.firstOrNull { it.id == id }

    fun entriesOf(projectId: String): List<Entry> =
        entries.filter { it.projectId == projectId }
            .sortedWith(compareByDescending<Entry> { it.date }.thenByDescending { it.id })

    fun clear() {
        projects = emptyList()
        entries = emptyList()
        customCategories = emptyMap()
        persist()
    }

    // ---------- 统计 ----------

    fun statsOf(project: Project): ProjectStats {
        val list = entries.filter { it.projectId == project.id }
        val income = list.filter { it.isIncome }.sumOf { it.amount }
        val expense = list.filter { !it.isIncome }.sumOf { it.amount }
        val months = projectMonthCount(project.start, list)
        val mk = monthKey(today())
        val mIncome = list.filter { it.isIncome && monthKey(it.date) == mk }.sumOf { it.amount }
        val mExpense = list.filter { !it.isIncome && monthKey(it.date) == mk }.sumOf { it.amount }
        return ProjectStats(
            income = income,
            expense = expense,
            profit = income - expense,
            months = months,
            avgIncome = income / months,
            monthIncome = mIncome,
            monthExpense = mExpense,
            monthProfit = mIncome - mExpense,
        )
    }

    /** 自然月账本：从项目开始月到本月，每月一行（含无流水的月份），最近月份在前 */
    fun ledgerMonths(project: Project): List<MonthRow> {
        val list = entries.filter { it.projectId == project.id }
        val base = normDate(project.start).let { if (it.length >= 7) it else "" }.ifBlank {
            list.minOfOrNull { normDate(it.date) }?.takeIf { it.length >= 7 } ?: today()
        }
        val sy = base.substring(0, 4).toIntOrNull() ?: return emptyList()
        val sm = base.substring(5, 7).toIntOrNull() ?: return emptyList()
        val now = today()
        val ty = now.substring(0, 4).toIntOrNull() ?: return emptyList()
        val tm = now.substring(5, 7).toIntOrNull() ?: return emptyList()
        val total = ((ty - sy) * 12 + (tm - sm) + 1).coerceAtLeast(1)
        val rows = ArrayList<MonthRow>(total)
        for (back in 0 until total) {
            var m = tm - back
            var y = ty
            while (m <= 0) { m += 12; y -= 1 }
            val key = "%04d-%02d".format(y, m)
            val monthEntries = list.filter { monthKey(it.date) == key }
            val inc = monthEntries.filter { it.isIncome }.sumOf { it.amount }
            val exp = monthEntries.filter { !it.isIncome }.sumOf { it.amount }
            rows.add(MonthRow(key, inc, exp, inc - exp))
        }
        return rows
    }

    // ---------- 导入 / 导出 ----------

    fun exportJson(): String {
        val root = JSONObject()
        val pArr = JSONArray()
        projects.forEach { p ->
            pArr.put(JSONObject().apply {
                put("id", p.id); put("name", p.name); put("start", p.start); put("note", p.note)
            })
        }
        val eArr = JSONArray()
        entries.forEach { e ->
            val pname = projects.firstOrNull { it.id == e.projectId }?.name ?: ""
            eArr.put(JSONObject().apply {
                put("id", e.id); put("projectId", e.projectId); put("project", pname)
                put("type", e.type); put("amount", e.amount); put("date", e.date); put("time", e.time)
                put("category", e.category); put("platform", e.platform)
                put("orderNo", e.orderNo); put("note", e.note)
            })
        }
        root.put("projects", pArr); root.put("entries", eArr)
        return root.toString(2)
    }

    private data class RawEntry(val entry: Entry, val projectName: String)

    /**
     * 解析外部 agent 约定格式的 JSON，并做预览计划：
     * - 同名项目合并到已有项目；找不到项目的流水按名称自动建项目
     * - 同一项目内订单号相同（或 id 已存在）的流水跳过，计入 skipped
     * 格式不对或没有任何可用内容时抛异常。
     */
    fun parseJson(text: String): ImportPlan {
        val t = text.trim()
        require(t.isNotEmpty()) { "内容为空" }
        val rawProjects = ArrayList<Project>()
        val rawEntries = ArrayList<RawEntry>()
        var badEntries = 0

        fun readProject(o: JSONObject) {
            val p = Project.fromJson(o)
            if (p.name.isNotBlank()) rawProjects.add(p)
        }

        fun readEntry(o: JSONObject) {
            val e = Entry.fromJson(o)
            val name = o.optString("project").ifBlank { o.optString("projectName") }.trim()
            if (name.isBlank() && e.projectId.isBlank()) { badEntries++; return }
            rawEntries.add(RawEntry(e, name))
        }

        val root = runCatching { JSONTokener(t).nextValue() }.getOrNull()
            ?: throw IllegalArgumentException("不是有效的 JSON 文件")
        when (root) {
            is JSONObject -> {
                val ps = root.optJSONArray("projects") ?: root.optJSONArray("项目")
                val es = root.optJSONArray("entries") ?: root.optJSONArray("流水") ?: root.optJSONArray("records")
                ps?.forEachObject { readProject(it) }
                es?.forEachObject { readEntry(it) }
            }
            is JSONArray -> {
                // 兼容纯数组：元素含 amount/type 视为流水，否则视为项目
                var entriesLike = 0
                var projectsLike = 0
                for (i in 0 until root.length()) {
                    val o = root.optJSONObject(i) ?: continue
                    if (o.has("amount") || o.has("type")) entriesLike++ else projectsLike++
                }
                if (entriesLike > 0 && entriesLike >= projectsLike) root.forEachObject { readEntry(it) }
                else root.forEachObject { readProject(it) }
            }
            else -> throw IllegalArgumentException("无法识别的 JSON 结构")
        }

        val nameToId = HashMap<String, String>()
        val idToId = HashMap<String, String>()
        projects.forEach { p ->
            nameToId[p.name.trim()] = p.id
            idToId[p.id] = p.id
        }
        val outProjects = ArrayList<Project>()

        fun register(p: Project, dateHint: String): String {
            val name = p.name.trim().ifBlank { "未命名项目" }
            val existing = nameToId[name]
            if (existing != null) {
                if (p.id.isNotBlank()) idToId[p.id] = existing
                return existing
            }
            val id = if (p.id.isNotBlank() && !idToId.containsKey(p.id)) p.id else newId()
            val np = p.copy(
                id = id,
                name = name,
                start = normDate(p.start, dateHint.ifBlank { today() }),
            )
            outProjects.add(np)
            nameToId[name] = id
            idToId[id] = id
            if (p.id.isNotBlank()) idToId[p.id] = id
            return id
        }

        rawProjects.forEach { register(it, today()) }

        val resolved = ArrayList<Entry>()
        rawEntries.forEach { raw ->
            val e = raw.entry
            val date = normDate(e.date, today())
            val pid: String? = when {
                e.projectId.isNotBlank() && idToId.containsKey(e.projectId) -> idToId[e.projectId]
                raw.projectName.isNotBlank() -> register(Project(id = "", name = raw.projectName), date)
                e.projectId.isNotBlank() -> register(Project(id = "", name = e.projectId), date)
                else -> null
            }
            if (pid == null) { badEntries++; return@forEach }
            resolved.add(
                e.copy(
                    projectId = pid,
                    date = date,
                    category = e.category.ifBlank { entryCategories(e.type).first() },
                )
            )
        }

        val seenOrders = HashSet<Pair<String, String>>()
        entries.forEach { e ->
            if (e.orderNo.isNotBlank()) seenOrders.add(e.projectId to e.orderNo.trim())
        }
        val seenIds = entries.map { it.id }.toHashSet()
        val outEntries = ArrayList<Entry>()
        var skipped = badEntries
        resolved.forEach { e ->
            val orderKey = if (e.orderNo.isNotBlank()) e.projectId to e.orderNo.trim() else null
            val dupOrder = orderKey != null && !seenOrders.add(orderKey)
            val dupId = e.id.isNotBlank() && e.id in seenIds
            if (dupOrder || dupId) { skipped++; return@forEach }
            val id = if (e.id.isNotBlank() && e.id !in seenIds) e.id else newId()
            seenIds.add(id)
            outEntries.add(e.copy(id = id))
        }

        require(outProjects.isNotEmpty() || outEntries.isNotEmpty()) { "文件里没有可导入的项目或流水" }
        return ImportPlan(outProjects, outEntries, skipped)
    }

    fun applyImport(plan: ImportPlan) {
        if (plan.projects.isEmpty() && plan.entries.isEmpty()) return
        projects = projects + plan.projects
        entries = entries + plan.entries
        // 导入流水里出现的未知分类自动补进当前分类表，避免显示成分离的孤立项
        for (t in listOf(ENTRY_EXPENSE, ENTRY_INCOME)) {
            val cur = categoriesOf(t).toMutableList()
            var changed = false
            plan.entries.filter { it.type == t }.forEach { e ->
                val c = e.category.trim()
                if (c.isNotBlank() && c !in cur) { cur.add(c); changed = true }
            }
            if (changed) customCategories = customCategories + (t to cur.toList())
        }
        persist()
    }
}

private inline fun JSONArray.forEachObject(block: (JSONObject) -> Unit) {
    for (i in 0 until length()) {
        val o = optJSONObject(i) ?: continue
        block(o)
    }
}
