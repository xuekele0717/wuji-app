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

    /**
     * 把桌面图标同步到 key 对应的一套。
     * @return true 表示这次真的改动了组件状态（即图标换过）
     */
    fun sync(ctx: Context, key: String): Boolean {
        val pm = ctx.packageManager
        val want = ctx.packageName + aliasOf(key)
        var changed = false
        MAP.values.forEach { suffix ->
            val full = ctx.packageName + suffix
            val comp = ComponentName(ctx.packageName, full)
            val state = if (full == want) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            if (pm.getComponentEnabledSetting(comp) != state) {
                runCatching {
                    pm.setComponentEnabledSetting(comp, state, PackageManager.DONT_KILL_APP)
                    changed = true
                }
            }
        }
        return changed
    }
}
