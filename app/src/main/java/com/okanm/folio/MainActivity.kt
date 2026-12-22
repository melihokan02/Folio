package com.okanm.folio

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.okanm.folio.ui.FolioRoot
import com.okanm.folio.ui.components.AppActions
import com.okanm.folio.ui.components.LocalAppActions
import com.okanm.folio.ui.theme.FolioTheme
import com.okanm.folio.ui.theme.ThemeMode
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        // Ayarlar okunana kadar açılış ekranında kal — tema yanıp sönmesin.
        val splash = installSplashScreen()
        splash.setKeepOnScreenCondition { vm.state.value == null }
        // Açılış penceresi kısa bir solmayla kalkar; uygulamadaki sahne ancak o zaman başlar
        // (aksi hâlde sahnenin ilk yarısı sistem penceresinin arkasında oynayıp kaybolur).
        splash.setOnExitAnimationListener { provider ->
            provider.view.animate().alpha(0f).setDuration(180L).withEndAction {
                provider.remove()
                vm.splashGone.value = true
            }.start()
        }
        super.onCreate(savedInstanceState)
        val reduceMotion = com.okanm.folio.ui.components.readReduceMotion(this)
        vm.pendingTab.value = intent?.getStringExtra(EXTRA_TAB)
        enableEdgeToEdge()
        setContent {
            val settings by vm.state.collectAsStateWithLifecycle()
            val s = settings ?: return@setContent
            val mode = s.theme ?: if (isSystemInDarkTheme()) ThemeMode.Dark else ThemeMode.Light

            // Sistem açılış ekranı uygulamanın seçili temasıyla açılsın (Android 12+): seçim
            // uygulamaya özel gece modu olarak bildirilir, böylece koyu/açık göz kırpması olmaz.
            LaunchedEffect(s.theme) {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                    val ui = getSystemService(android.app.UiModeManager::class.java)
                    val want = when (s.theme) {
                        ThemeMode.Dark -> android.app.UiModeManager.MODE_NIGHT_YES
                        ThemeMode.Light -> android.app.UiModeManager.MODE_NIGHT_NO
                        null -> android.app.UiModeManager.MODE_NIGHT_AUTO
                    }
                    if (ui != null) runCatching { ui.setApplicationNightMode(want) }
                }
            }

            LaunchedEffect(mode) {
                val style = if (mode == ThemeMode.Dark) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            val actions = remember(mode) {
                AppActions(
                    toggleTheme = { vm.setTheme(if (mode == ThemeMode.Dark) ThemeMode.Light else ThemeMode.Dark) },
                    setContentFont = { vm.setContentFont(it) },
                )
            }
            FolioTheme(mode, s.contentFont) {
                CompositionLocalProvider(
                    LocalAppActions provides actions,
                    com.okanm.folio.ui.components.LocalReduceMotion provides reduceMotion,
                ) {
                    FolioRoot()
                }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        vm.pendingTab.value = intent.getStringExtra(EXTRA_TAB)
    }

    companion object {
        const val EXTRA_TAB = "com.okanm.folio.TAB"
    }
}
