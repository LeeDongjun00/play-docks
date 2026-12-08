package me.magnum.melonds.playdock

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.system.Os
import android.system.OsConstants

object SwitchSupport {
    fun reason(context: Context): String? = when {
        Build.VERSION.SDK_INT < 33 -> "Eden에 Android 13 이상 필요"
        Os.sysconf(OsConstants._SC_PAGESIZE) != 4096L -> "Eden에 4KB 시스템 페이지 필요"
        !context.packageManager.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_VERSION, 0x401000) ->
            "Eden에 Vulkan 1.1 이상 필요"
        else -> null
    }
}
