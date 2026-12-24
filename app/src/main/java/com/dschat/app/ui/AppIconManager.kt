package com.dschat.app.ui

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.annotation.DrawableRes
import com.dschat.app.R

data class AppIconOption(val id: String, val name: String, @DrawableRes val res: Int)

/**
 * 桌面图标切换：Android 只能为每个图标预注册一个 activity-alias，再通过 PackageManager
 * 启用其中一个。这里只管理内置图标（含原版图标）；自定义图片无法成为原生 launcher 图标资源。
 */
object AppIconManager {
    val options = listOf(
        AppIconOption("0", "小鲸鱼", R.drawable.ic_choice_0),
        AppIconOption("1", "克鲁小姐", R.drawable.ic_choice_1),
        AppIconOption("2", "祢墨", R.drawable.ic_choice_2),
        AppIconOption("3", "熙雨", R.drawable.ic_choice_3),
        AppIconOption("4", "基米喵", R.drawable.ic_choice_4),
        AppIconOption("5", "格洛克", R.drawable.ic_choice_5),
        AppIconOption("6", "龙姐", R.drawable.ic_choice_6),
        AppIconOption("7", "菜包", R.drawable.ic_choice_7),
        AppIconOption("8", "莉莉", R.drawable.ic_choice_8),
        AppIconOption("9", "瑶瑶绫仙", R.drawable.ic_choice_9),
        AppIconOption("old", "原版图标", R.drawable.ic_choice_old),
    )

    private val aliasIds = listOf("0", "1", "2", "3", "4", "5", "6", "7", "8", "9", "old")
    private const val MANIFEST_PACKAGE = "com.dschat.app"

    private fun aliasComponent(context: Context, id: String): ComponentName =
        // Activity-alias 的类名由 manifest 的 namespace 决定，不随 applicationId 的调试后缀变化；
        // 用 context.packageName 拼类名会导致 .test 测试包切换图标时找不到 alias。
        ComponentName(context.packageName, MANIFEST_PACKAGE + ".Icon" + if (id == "old") "Old" else id)

    fun apply(context: Context, choice: String): Boolean {
        val target = options.firstOrNull { it.id == choice }?.id ?: "0"
        return try {
            val pm = context.packageManager
            for (id in aliasIds) {
                pm.setComponentEnabledSetting(
                    aliasComponent(context, id),
                    if (id == target) PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                    else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP,
                )
            }
            true
        } catch (e: Throwable) {
            com.dschat.app.util.AppLog.log("icon", "apply icon failed: ${e.message}")
            false
        }
    }
}
