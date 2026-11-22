package com.okanm.folio

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.okanm.folio.ui.FolioRoot
import com.okanm.folio.ui.theme.ContentFont
import com.okanm.folio.ui.theme.FolioTheme
import com.okanm.folio.ui.theme.ThemeMode
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            // Geçici durum — Adım 2'de DataStore'a taşınacak.
            val systemDark = isSystemInDarkTheme()
            var mode by rememberSaveable { mutableStateOfMode(if (systemDark) ThemeMode.Dark else ThemeMode.Light) }
            var font by rememberSaveable { mutableStateOfFont(ContentFont.Serif) }

            LaunchedEffect(mode) {
                val style = if (mode == ThemeMode.Dark) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            FolioTheme(mode, font) {
                FolioRoot(
                    onToggleTheme = { mode = if (mode == ThemeMode.Dark) ThemeMode.Light else ThemeMode.Dark },
                    contentFont = font,
                    onContentFont = { font = it },
                )
            }
        }
    }
}

private fun mutableStateOfMode(v: ThemeMode) = androidx.compose.runtime.mutableStateOf(v)
private fun mutableStateOfFont(v: ContentFont) = androidx.compose.runtime.mutableStateOf(v)
