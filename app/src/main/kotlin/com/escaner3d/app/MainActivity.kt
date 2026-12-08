package com.escaner3d.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.escaner3d.core.designsystem.Escaner3DTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val prefs = AppPreferences(this)
        setContent {
            var themeMode by remember { mutableStateOf(prefs.themeMode) }
            var onboarded by remember { mutableStateOf(prefs.onboardingDone) }
            val crashFile = Escaner3DApp.crashFile(application)
            var crashReport by remember { mutableStateOf(crashFile.takeIf { it.exists() }?.readText()) }
            Escaner3DTheme(themeMode) {
                val report = crashReport
                if (report != null) {
                    CrashReportScreen(report, onContinue = {
                        crashFile.delete()
                        crashReport = null
                    })
                } else if (!onboarded) {
                    WelcomeScreen(onStart = {
                        prefs.onboardingDone = true
                        onboarded = true
                    })
                } else {
                    AppNavigation(
                        themeMode = themeMode,
                        onThemeChange = {
                            prefs.themeMode = it
                            themeMode = it
                        },
                    )
                }
            }
        }
    }
}
