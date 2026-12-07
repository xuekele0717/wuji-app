package com.wuji.app.data

import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Environment
import android.os.Handler
import android.os.Looper
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

/**
 * 检查更新：从 GitHub Releases 读取最新版本，比对 versionCode，
 * 有新版本就用系统 DownloadManager 下载并通过 FileProvider 调起安装器。
 *
 * 之所以走 GitHub Releases 而不是自建服务器：
 * 手机在任何网络下都能访问，不需要电脑开着、也不要求同一个 Wi-Fi。
 */
object Updater {

    /** GitHub 公开仓库（不含密钥，Anyone 可读 Releases API） */
    private const val OWNER = "xuekele0717"
    private const val REPO = "wuji-app"
    private const val API = "https://api.github.com/repos/$OWNER/$REPO/releases/latest"

    sealed interface Result {
        /** 已是最新 */
        data class UpToDate(val current: String) : Result
        /** 有新版本，可下载 */
        data class Available(
            val latestName: String,
            val latestCode: Int,
            val apkUrl: String,
            val notes: String,
            val sizeMb: Double,
        ) : Result
        /** 失败（网络 / 解析 / 无 release） */
        data class Failed(val message: String) : Result
    }

    private val io = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    /** 当前 App 的 versionCode / versionName */
    fun currentVersionCode(ctx: Context): Int = try {
        ctx.packageManager.getPackageInfo(ctx.packageName, 0).longVersionCode.toInt()
    } catch (e: Exception) {
        0
    }

    fun currentVersionName(ctx: Context): String = try {
        ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "?"
    } catch (e: Exception) {
        "?"
    }

    /**
     * 异步检查更新。回调在主线程。
     * 不要在 IO 线程直接跑网络，避免 StrictMode / ANR。
     */
    fun check(ctx: Context, callback: (Result) -> Unit) {
        val app = ctx.applicationContext
        io.execute {
            val r = try {
                fetch(app)
            } catch (e: Exception) {
                Result.Failed(
                    when {
                        e is java.net.UnknownHostException -> "无法连接，请检查网络"
                        e is java.net.SocketTimeoutException -> "连接超时，请稍后重试"
                        else -> e.message ?: "检查失败"
                    }
                )
            }
            main.post { callback(r) }
        }
    }

    private fun fetch(ctx: Context): Result {
        val conn = (URL(API).openConnection() as HttpURLConnection).apply {
            connectTimeout = 12000
            readTimeout = 15000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "Wuji-App")
        }
        try {
            val code = conn.responseCode
            if (code == 404) return Result.Failed("仓库还没有发布任何版本")
            if (code != 200) return Result.Failed("服务器返回 $code")

            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)

            // Release 的 tag 形如 v3.4；versionCode 取 tag 里数字部分，
            // 或者从 asset 名 wuji-3.4-b7.apk 的 bN 解析。
            val tag = json.optString("tag_name", "").trimStart('v', 'V')
            val body2 = json.optString("body", "").ifBlank { "优化与修复" }

            val assets = json.optJSONArray("assets")
            if (assets == null || assets.length() == 0) return Result.Failed("该版本没有附带安装包")

            var apkUrl = ""
            var apkName = ""
            var apkSize = 0L
            for (i in 0 until assets.length()) {
                val a = assets.getJSONObject(i)
                val n = a.optString("name", "")
                if (n.endsWith(".apk")) {
                    apkUrl = a.optString("browser_download_url", "")
                    apkName = n
                    apkSize = a.optLong("size", 0L)
                    break
                }
            }
            if (apkUrl.isEmpty()) return Result.Failed("该版本没有 .apk 文件")

            val latestCode = parseVersionCode(apkName, tag)
            val cur = currentVersionCode(ctx)

            return if (latestCode > cur) {
                Result.Available(
                    latestName = tag.ifBlank { "?" },
                    latestCode = latestCode,
                    apkUrl = apkUrl,
                    notes = body2,
                    sizeMb = apkSize / 1048576.0,
                )
            } else {
                Result.UpToDate(currentVersionName(ctx))
            }
        } finally {
            conn.disconnect()
        }
    }

    /**
     * 解析 versionCode：优先 asset 名里的 bN（如 wuji-3.4-b7.apk 的 7），
     * 没有就用 tag 的 major*10000+minor*100+patch 兜底。
     */
    private fun parseVersionCode(apkName: String, tag: String): Int {
        Regex("""-b(\d+)\.apk$""").find(apkName)?.let {
            return it.groupValues[1].toIntOrNull() ?: 0
        }
        val nums = Regex("""\d+""").findAll(tag).map { it.value.toIntOrNull() ?: 0 }.toList()
        return when (nums.size) {
            0 -> 0
            1 -> nums[0] * 10000
            2 -> nums[0] * 10000 + nums[1] * 100
            else -> nums[0] * 10000 + nums[1] * 100 + nums[2]
        }
    }

    /**
     * 用系统 DownloadManager 下载 APK，下载完自动调起安装器。
     * 返回下载任务 id（可用于进度查询），失败返回 -1。
     */
    fun download(ctx: Context, url: String, fileName: String): Long {
        return try {
            val dm = ctx.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            // 每次都删掉旧文件，否则 DownloadManager 会存成 xxx-1.apk
            val dir = File(ctx.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "")
            dir.listFiles()?.forEach { it.delete() }

            val req = DownloadManager.Request(Uri.parse(url))
                .setTitle(fileName)
                .setDescription("正在下载新版本")
                .setNotificationVisibility(
                    DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
                )
                .setDestinationInExternalFilesDir(
                    ctx, Environment.DIRECTORY_DOWNLOADS, fileName
                )
                .setMimeType("application/vnd.android.package-archive")
                .setAllowedOverMetered(true)
                .setAllowedOverRoaming(true)

            val id = dm.enqueue(req)

            // 下载完成后调起安装器
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(c: Context, intent: Intent) {
                    if (intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1) != id) return
                    c.unregisterReceiver(this)
                    val f = File(
                        c.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS),
                        fileName
                    )
                    if (f.exists()) install(c, f)
                }
            }
            ctx.registerReceiver(
                receiver,
                IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE),
                Context.RECEIVER_EXPORTED
            )
            id
        } catch (e: Exception) {
            -1
        }
    }

    /** 用 FileProvider 把文件交给系统安装器（Android 7+ 不允许直接 file:// ） */
    fun install(ctx: Context, apk: File) {
        try {
            val uri = FileProvider.getUriForFile(
                ctx, "${ctx.packageName}.fileprovider", apk
            )
            val i = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            ctx.startActivity(i)
        } catch (e: Exception) {
            // 兜底：直接用系统意图打开下载好的文件
            try {
                val i = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(
                        Uri.parse("content://downloads/all_downloads/" + 0),
                        "application/vnd.android.package-archive"
                    )
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                ctx.startActivity(i)
            } catch (_: Exception) {
            }
        }
    }
}
