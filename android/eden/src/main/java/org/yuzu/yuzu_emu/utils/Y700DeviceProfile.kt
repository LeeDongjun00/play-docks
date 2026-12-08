// SPDX-FileCopyrightText: Copyright 2026 Y700 local fork contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package org.yuzu.yuzu_emu.utils

import android.os.Build
import android.system.Os
import android.system.OsConstants
import org.yuzu.yuzu_emu.edenPreferences
import org.yuzu.yuzu_emu.YuzuApplication
import org.yuzu.yuzu_emu.features.settings.model.BooleanSetting
import org.yuzu.yuzu_emu.features.settings.model.IntSetting
import org.yuzu.yuzu_emu.features.settings.model.ShortSetting

object Y700DeviceProfile {
    private const val APPLIED_KEY = "y700_profile_v1_applied"

    fun applyForFreshInstall(configExists: Boolean) {
        val supported = Y700ProfilePolicy.isSupported(
            Build.MANUFACTURER, Build.MODEL, Build.DEVICE,
            Build.VERSION.SDK_INT, Build.SUPPORTED_ABIS.toList()
        )
        Log.info(
            "[Y700] model=${Build.MODEL}, device=${Build.DEVICE}, " +
                "soc=${Build.SOC_MODEL}, pageSize=${Os.sysconf(OsConstants._SC_PAGESIZE)}, " +
                "profileSupported=$supported"
        )
        val preferences = edenPreferences(YuzuApplication.appContext)
        if (!Y700ProfilePolicy.shouldApply(
                supported, configExists, preferences.getBoolean(APPLIED_KEY, false)
            )
        ) {
            Log.info("[Y700] Keeping existing settings or upstream defaults")
            return
        }

        // Values follow settings_enums.h; preserve accurate rendering for the initial baseline.
        IntSetting.CPU_BACKEND.setInt(1) // NCE
        IntSetting.CPU_ACCURACY.setInt(1) // Accurate
        IntSetting.RENDERER_BACKEND.setInt(1) // Vulkan
        IntSetting.RENDERER_ACCURACY.setInt(1) // High
        IntSetting.RENDERER_RESOLUTION.setInt(3) // 1x
        IntSetting.RENDERER_ASPECT_RATIO.setInt(0) // 16:9
        IntSetting.RENDERER_VSYNC.setInt(2) // FIFO
        IntSetting.RENDERER_VRAM_USAGE_MODE.setInt(0) // Conservative
        IntSetting.MEMORY_LAYOUT.setInt(0) // Standard 4 GiB guest memory
        BooleanSetting.USE_DOCKED_MODE.setBoolean(false)
        BooleanSetting.RENDERER_USE_SPEED_LIMIT.setBoolean(true)
        ShortSetting.RENDERER_SPEED_LIMIT.setShort(100)
        BooleanSetting.RENDERER_USE_DISK_SHADER_CACHE.setBoolean(true)
        BooleanSetting.RENDERER_ASYNCHRONOUS_SHADERS.setBoolean(false)
        BooleanSetting.RENDERER_FORCE_MAX_CLOCK.setBoolean(false)
        BooleanSetting.RENDERER_FRAME_GEN.setBoolean(false)
        BooleanSetting.ENABLE_UPDATE_CHECKS.setBoolean(false)
        NativeConfig.saveGlobalConfig()
        preferences.edit().putBoolean(APPLIED_KEY, true).apply()
        Log.info("[Y700] Applied initial compatibility profile v1; settings remain editable")
    }
}
