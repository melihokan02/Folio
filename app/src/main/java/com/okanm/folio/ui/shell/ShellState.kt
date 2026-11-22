package com.okanm.folio.ui.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import com.okanm.folio.ui.components.Tab
import com.okanm.folio.ui.components.ToastMessage

/**
 * Kabuğun yalnızca arayüze ait durumu: etkin sekme, açık katmanlar, bildirim balonu.
 * Kalıcı veriler ViewModel/repository'lerde; bu sınıf sadece "hangi ekran açık" bilgisini tutar.
 */
@Stable
class ShellState(tab: Tab, profileOpen: Boolean, editingProfile: Boolean, showcase: Boolean) {
    var tab by mutableStateOf(tab)
    var profileOpen by mutableStateOf(profileOpen)
    var editingProfile by mutableStateOf(editingProfile)
    var showcase by mutableStateOf(showcase)
    var toast by mutableStateOf<ToastMessage?>(null)
        private set

    fun notify(text: String) {
        toast = ToastMessage(System.nanoTime(), text)
    }

    fun dismissToast() {
        toast = null
    }

    companion object {
        val Saver = Saver<ShellState, List<Any>>(
            save = { listOf(it.tab.ordinal, it.profileOpen, it.editingProfile, it.showcase) },
            restore = { ShellState(Tab.entries[it[0] as Int], it[1] as Boolean, it[2] as Boolean, it[3] as Boolean) },
        )
    }
}

@Composable
fun rememberShellState(): ShellState =
    rememberSaveable(saver = ShellState.Saver) { ShellState(Tab.Today, false, false, false) }

/** Ekranların kabuğa erişimi (sekme değiştirme, bildirim gösterme…). */
val LocalShell = staticCompositionLocalOf<ShellState> { error("ShellState sağlanmadı") }
