package com.escaner3d.app

import android.content.Context
import com.escaner3d.core.designsystem.ThemeMode

class AppPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("escaner3d", Context.MODE_PRIVATE)

    var onboardingDone: Boolean
        get() = prefs.getBoolean("onboarding_done", false)
        set(value) = prefs.edit().putBoolean("onboarding_done", value).apply()

    var themeMode: ThemeMode
        get() = runCatching { ThemeMode.valueOf(prefs.getString("theme", null) ?: "SYSTEM") }.getOrDefault(ThemeMode.SYSTEM)
        set(value) = prefs.edit().putString("theme", value.name).apply()
}
