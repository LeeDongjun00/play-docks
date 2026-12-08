// SPDX-FileCopyrightText: Copyright 2026 Y700 local fork contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package org.yuzu.yuzu_emu.utils

import java.util.Locale

object Y700ProfilePolicy {
    fun isSupported(
        manufacturer: String,
        model: String,
        device: String,
        sdk: Int,
        supportedAbis: List<String>
    ): Boolean {
        if (!manufacturer.trim().equals("lenovo", ignoreCase = true) || sdk < 33 ||
            "arm64-v8a" !in supportedAbis
        ) {
            return false
        }
        val normalizedModel = model.trim().uppercase(Locale.ROOT)
            .removePrefix("LENOVO ").removePrefix("LENOVO_")
        return normalizedModel == "TB323FU" || device.trim().equals("TB323FU", ignoreCase = true)
    }

    fun shouldApply(isSupported: Boolean, configExists: Boolean, alreadyApplied: Boolean): Boolean =
        isSupported && !configExists && !alreadyApplied
}
