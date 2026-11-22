package com.okanm.folio.ui.screens.notebooks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.okanm.folio.data.NotebookRepository
import com.okanm.folio.data.SketchRepository
import com.okanm.folio.data.settings.SettingsRepository
import com.okanm.folio.data.settings.WidgetId
import com.okanm.folio.domain.model.Note
import com.okanm.folio.domain.model.Notebook
import com.okanm.folio.domain.model.Sketch
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NotebooksState(
    val notebooks: List<Notebook> = emptyList(),
    val notes: List<Note> = emptyList(),
    val sketches: List<Sketch> = emptyList(),
    val activeId: String? = null,
    val pinnedSketchId: String? = null,
) {
    val active: Notebook? get() = notebooks.firstOrNull { it.id == activeId } ?: notebooks.firstOrNull()
    fun count(id: String) = notes.count { it.notebookId == id }
    fun notebook(id: String) = notebooks.firstOrNull { it.id == id }
}

@HiltViewModel
class NotebooksViewModel @Inject constructor(
    private val repo: NotebookRepository,
    private val sketchRepo: SketchRepository,
    private val settings: SettingsRepository,
) : ViewModel() {
    val state: StateFlow<NotebooksState> = combine(
        repo.notebooks, repo.notes, sketchRepo.sketches, settings.settings,
    ) { nbs, notes, sketches, s ->
        NotebooksState(nbs, notes, sketches, s.activeNotebookId, s.pinnedSketchId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), NotebooksState())

    fun note(id: String): Flow<Note?> = repo.note(id)

    fun select(id: String) = viewModelScope.launch { settings.setActiveNotebook(id) }

    fun addNotebook(onCreated: (String) -> Unit = {}) = viewModelScope.launch { onCreated(repo.addNotebook()) }

    fun deleteNotebook(id: String) = viewModelScope.launch { repo.deleteNotebook(id) }

    fun pinSketch(id: String) = viewModelScope.launch {
        sketchRepo.pin(id)
        settings.setWidget(WidgetId.Sketch, true)
    }

    fun deleteSketch(id: String) = viewModelScope.launch { sketchRepo.delete(id) }

    fun saveNote(note: Note) = viewModelScope.launch { repo.updateNote(note.id) { note } }

    fun deleteNote(id: String) = viewModelScope.launch { repo.deleteNote(id) }
}
