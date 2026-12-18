package com.wuji.app.data

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/**
 * 桌面图标跟随主题。
 *
 * AndroidManifest 里注册了 4 个 activity-alias（MainWarm / MainWhite / MainBlue / MainDark），
 * 都指向同一个 MainActivity，只是 android:icon 不同。
 * 切主题时只启用当前主题那一个、禁用其余三个 —— 桌面上看到的图标就跟着换了。
 *
 * 注意：
 * 1. 用 DONT_KILL_APP，切图标不会把正在运行的界面杀掉。
 * 2. 部分国产桌面（ColorOS / MIUI）在组件被禁用后会把桌面图标当作「已卸载」短暂移除，
 *    需要用户回桌面刷新或从应用列表重新拖一次。切换后 App 会给出提示。
 * 3. 升级安装会把别名状态重置回 manifest 默认值，所以每次冷启动都调一次 sync() 兜底。
 */
object LauncherIcon {

    private val MAP = linkedMapOf(
        "warm" to ".MainWarm",
        "white" to ".MainWhite",
        "blue" to ".MainBlue",
        "dark" to ".MainDark",
    )

    fun aliasOf(key: String): String = MAP[key] ?: MAP.getValue("warm")

    private val DEFAULT_ENABLED = setOf(".MainWarm")

    /** 组件当前是否有效启用：未显式设置过(DEFAULT)时按 manifest 默认值算 */
    private fun effectiveEnabled(pm: PackageManager, comp: ComponentName, suffix: String): Boolean {
        return when (pm.getComponentEnabledSetting(comp)) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED -> false
            else -> suffix in DEFAULT_ENABLED
        }
    }

    /** 只启用目标别名，不禁用任何其它别名（冷启动/应用前台时用，绝不会动到当前运行任务） */
    fun ensureEnabled(ctx: Context, key: String): Boolean {
        val pm = ctx.packageManager
        val suffix = aliasOf(key)
        val comp = ComponentName(ctx.packageName, ctx.packageName + suffix)
        return runCatching {
            if (!effectiveEnabled(pm, comp, suffix)) {
                pm.setComponentEnabledSetting(comp, PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP)
                true
            } else false
        }.getOrDefault(false)
    }

    /**
     * 把桌面图标同步到 key 对应的一套。
     *
     * 注意顺序：先启用目标别名，再禁用其余别名，避免出现「所有别名瞬时都被禁用」的空窗
     * （部分 ROM 会因此结束当前任务）。DEFAULT 状态按 manifest 默认值解释，未真的变化时
     * 不调用 setComponentEnabledSetting —— 避免每次冷启动/每次切主题都触发一次包状态变更。
     * 调用时机：应用程序退到后台（onStop）后，避免系统在应用处于前台时结束当前任务。
     *
     * @return true 表示这次真的改动了组件状态（即图标换过）
     */
    fun sync(ctx: Context, key: String): Boolean {
        val pm = ctx.packageManager
        val wantSuffix = aliasOf(key)
        var changed = false

        // 1) 先启用目标别名
        runCatching {
            val comp = ComponentName(ctx.packageName, ctx.packageName + wantSuffix)
            if (!effectiveEnabled(pm, comp, wantSuffix)) {
                pm.setComponentEnabledSetting(comp, PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP)
                changed = true
            }
        }

        // 2) 再禁用其它别名
        MAP.values.forEach { suffix ->
            if (suffix == wantSuffix) return@forEach
            runCatching {
                val comp = ComponentName(ctx.packageName, ctx.packageName + suffix)
                if (effectiveEnabled(pm, comp, suffix)) {
                    pm.setComponentEnabledSetting(comp, PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
                    changed = true
                }
            }
        }
        return changed
    }
}
