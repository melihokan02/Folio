package com.okanm.folio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.okanm.folio.data.settings.Settings
import com.okanm.folio.data.settings.SettingsRepository
import com.okanm.folio.ui.theme.ContentFont
import com.okanm.folio.ui.theme.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Uygulama geneli görünüm ayarları (tema, not yazı tipi). */
@HiltViewModel
class MainViewModel @Inject constructor(
    private val settings: SettingsRepository,
) : ViewModel() {
    /** Ayarlar yüklenene kadar null — açılış ekranı bu sürede tutulur. */
    val state: StateFlow<Settings?> = settings.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Bildirimden açılınca gidilecek sekme ("focus" gibi); kabuk okuyup temizler. */
    val pendingTab = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)

    /** Sistem açılış penceresi kalktı mı — açılış sahnesi bunu bekleyip öyle başlar. */
    val splashGone = androidx.compose.runtime.mutableStateOf(false)

    /**
     * Açılış sahnesi bu etkinlik için oynadı mı. ViewModel döndürme/tema değişiminde korunur,
     * uygulama kapatılıp yeniden açılınca sıfırlanır — sahne her açılışta bir kez oynar.
     */
    var introPlayed = false

    fun setTheme(mode: ThemeMode) = viewModelScope.launch { settings.setTheme(mode) }
    fun setContentFont(font: ContentFont) = viewModelScope.launch { settings.setContentFont(font) }
}
