package com.wuji.app.ui.util

import android.content.Context

/**
 * 极简偏好：配色、筛选、排序。
 *
 * 注意：写入必须走 `saveXxx()`（内部 commit 到 SharedPreferences）。
 * 直接给 `paletteKey` 赋值只改内存字段，进程一结束就丢 —— 这正是 v3.2 主题不保存的原因。
 */
object Prefs {
    private const val FILE = "wuji_settings"
    private const val KEY_PALETTE = "palette"
    private const val KEY_FILTER = "filter"
    private const val KEY_SORT = "sort"

    private var ctx: Context? = null

    var paletteKey: String = "warm"
        private set
    var filter: String = "全部"
        private set
    var sort: Int = 0
        private set

    fun init(context: Context) {
        ctx = context.applicationContext
        val sp = ctx!!.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        paletteKey = sp.getString(KEY_PALETTE, "warm") ?: "warm"
        filter = sp.getString(KEY_FILTER, "全部") ?: "全部"
        sort = sp.getInt(KEY_SORT, 0)
    }

    fun savePalette(key: String) {
        paletteKey = key
        put { putString(KEY_PALETTE, key) }
    }

    fun saveFilter(value: String) {
        filter = value
        put { putString(KEY_FILTER, value) }
    }

    fun saveSort(index: Int) {
        sort = index
        put { putInt(KEY_SORT, index) }
    }

    private fun put(block: android.content.SharedPreferences.Editor.() -> android.content.SharedPreferences.Editor) {
        // 用 commit 而不是 apply：与 ItemStore 一致，避免「改完立刻杀进程丢数据」
        ctx?.getSharedPreferences(FILE, Context.MODE_PRIVATE)?.edit()?.block()?.commit()
    }
}
