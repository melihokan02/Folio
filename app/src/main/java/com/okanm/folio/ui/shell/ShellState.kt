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
class ShellState(tab: Tab, profileOpen: Boolean, editingProfile: Boolean, showcase: Boolean, openNoteId: String? = null) {
    var tab by mutableStateOf(tab)
    var profileOpen by mutableStateOf(profileOpen)
    var editingProfile by mutableStateOf(editingProfile)
    var showcase by mutableStateOf(showcase)

    /** Defterler sekmesinde düzenleyicide açık not (null → defter listesi). */
    var openNoteId by mutableStateOf(openNoteId)

    fun openNote(id: String?) {
        openNoteId = id
        if (id != null) tab = Tab.Notebooks
    }
    var toast by mutableStateOf<ToastMessage?>(null)
        private set

    /** Açık Şablon Stüdyosu bölümü (null → kapalı). */
    var studio by mutableStateOf<StudioTab?>(null)

    fun openStudio(tab: StudioTab = StudioTab.Cover) {
        studio = tab
    }

    /** Açık Hızlı Ekle sayfası (null → kapalı). */
    var quickAdd by mutableStateOf<QuickAddPreset?>(null)

    /** Hızlı Ekle → Belge ile seçilip İçe Aktar sekmesine devredilen dosya. */
    var incomingDoc by mutableStateOf<android.net.Uri?>(null)

    /** Hızlı Ekle → Belge'de seçilen örnek dosyanın kimliği. */
    var incomingSample by mutableStateOf<String?>(null)

    fun openQuickAdd(preset: QuickAddPreset) {
        quickAdd = preset
    }

    fun notify(text: String, action: String? = null, onAction: (() -> Unit)? = null) {
        toast = ToastMessage(System.nanoTime(), text, action, onAction)
    }

    fun dismissToast() {
        toast = null
    }

    companion object {
        val Saver = Saver<ShellState, List<Any>>(
            save = { listOf(it.tab.ordinal, it.profileOpen, it.editingProfile, it.showcase, it.openNoteId ?: "") },
            restore = {
                ShellState(
                    Tab.entries[it[0] as Int], it[1] as Boolean, it[2] as Boolean, it[3] as Boolean,
                    (it[4] as String).ifEmpty { null },
                )
            },
        )
    }
}

enum class StudioTab(val label: String) { Cover("Kapak"), Paper("Kâğıt"), Stickers("Çıkartma"), Board("Pano") }

enum class QuickAddMode(val label: String) { Task("Görev"), Sketch("Eskiz"), Note("Ders Notu"), Doc("Belge") }

/** Hızlı Ekle'nin hangi sekmeyle ve (Ajanda'dan açıldıysa) hangi gün/saatle açılacağı. */
data class QuickAddPreset(
    val mode: QuickAddMode,
    val date: java.time.LocalDate? = null,
    val startMin: Int? = null,
)

@Composable
fun rememberShellState(): ShellState =
    rememberSaveable(saver = ShellState.Saver) { ShellState(Tab.Today, false, false, false) }

/** Ekranların kabuğa erişimi (sekme değiştirme, bildirim gösterme…). */
val LocalShell = staticCompositionLocalOf<ShellState> { error("ShellState sağlanmadı") }
