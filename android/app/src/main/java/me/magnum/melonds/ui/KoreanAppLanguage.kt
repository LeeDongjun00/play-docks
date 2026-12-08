package me.magnum.melonds.ui

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import java.util.Locale

/** This user build uses Korean regardless of the tablet's system language. */
object KoreanAppLanguage {
    fun wrapContext(base: Context): Context {
        Locale.setDefault(Locale.KOREAN)
        val configuration = Configuration(base.resources.configuration).apply {
            setLocales(LocaleList(Locale.KOREAN))
        }
        return base.createConfigurationContext(configuration)
    }

    fun apply(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val manager = context.getSystemService(LocaleManager::class.java)
            if (manager.applicationLocales.toLanguageTags() != "ko") {
                manager.applicationLocales = LocaleList.forLanguageTags("ko")
            }
        } else {
            // Set before the first AppCompatActivity is created; the application context is wrapped above.
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("ko"))
        }
    }
}
