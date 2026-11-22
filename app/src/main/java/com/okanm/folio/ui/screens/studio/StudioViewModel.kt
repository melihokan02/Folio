package com.okanm.folio.ui.screens.studio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.okanm.folio.data.NotebookRepository
import com.okanm.folio.data.settings.Settings
import com.okanm.folio.data.settings.SettingsRepository
import com.okanm.folio.data.settings.WidgetId
import com.okanm.folio.domain.model.CoverVariant
import com.okanm.folio.domain.model.Notebook
import com.okanm.folio.domain.model.Paper
import com.okanm.folio.ui.theme.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class StudioState(
    val notebooks: List<Notebook> = emptyList(),
    val settings: Settings? = null,
) {
    val active: Notebook? get() = notebooks.firstOrNull { it.id == settings?.activeNotebookId } ?: notebooks.firstOrNull()
}

/** Şablon Stüdyosu: kapak, kâğıt, yazı tipi, çıkartmalar, görünüm ve pano bileşenleri. Değişiklikler anında uygulanır. */
@HiltViewModel
class StudioViewModel @Inject constructor(
    private val notebooks: NotebookRepository,
    private val settings: SettingsRepository,
) : ViewModel() {
    val state: StateFlow<StudioState> = combine(notebooks.notebooks, settings.settings) { nbs, s -> StudioState(nbs, s) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StudioState())

    fun select(id: String) = viewModelScope.launch { settings.setActiveNotebook(id) }

    fun update(nb: Notebook) = viewModelScope.launch { notebooks.updateNotebook(nb) }
    fun setTitle(nb: Notebook, title: String) = update(nb.copy(title = title.take(16)))
    fun setCover(nb: Notebook, cover: CoverVariant) = update(nb.copy(cover = cover))
    fun setPaper(nb: Notebook, paper: Paper) = update(nb.copy(paper = paper))

    fun togglePack(id: String) = viewModelScope.launch { settings.toggleStickerPack(id) }
    fun setWidget(id: WidgetId, on: Boolean) = viewModelScope.launch { settings.setWidget(id, on) }
    fun resetWidgets() = viewModelScope.launch { settings.resetWidgets() }
    fun setTheme(mode: ThemeMode) = viewModelScope.launch { settings.setTheme(mode) }
}
