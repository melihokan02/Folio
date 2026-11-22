package com.okanm.folio.ui.screens.quickadd

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.okanm.folio.data.NotebookRepository
import com.okanm.folio.data.SketchRepository
import com.okanm.folio.data.TaskRepository
import com.okanm.folio.data.TimeProvider
import com.okanm.folio.data.newId
import com.okanm.folio.data.settings.SettingsRepository
import com.okanm.folio.data.settings.WidgetId
import com.okanm.folio.domain.model.BlockType
import com.okanm.folio.domain.model.Kind
import com.okanm.folio.domain.model.NoteBlock
import com.okanm.folio.domain.model.Notebook
import com.okanm.folio.domain.model.Paper
import com.okanm.folio.domain.model.Priority
import com.okanm.folio.domain.model.Sketch
import com.okanm.folio.domain.model.SketchPath
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class NotebookChoice(val notebooks: List<Notebook> = emptyList(), val activeId: String? = null)

@HiltViewModel
class QuickAddViewModel @Inject constructor(
    private val tasks: TaskRepository,
    private val sketches: SketchRepository,
    private val notebooks: NotebookRepository,
    private val settings: SettingsRepository,
    private val time: TimeProvider,
) : ViewModel() {
    val today: LocalDate get() = time.today()

    val notebookChoice: StateFlow<NotebookChoice> =
        combine(notebooks.notebooks, settings.settings) { nbs, s -> NotebookChoice(nbs, s.activeNotebookId) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), NotebookChoice())

    /**
     * Görev ekler. Ajandaya yerleştirildiyse o güne ve saate; değilse [onToday] ise bugünün listesine,
     * aksi halde planlanmamışlar havuzuna gider.
     */
    fun addTask(
        title: String, kind: Kind, priority: Priority?, mins: Int,
        scheduledDay: LocalDate?, startMin: Int?, onToday: Boolean,
    ) = viewModelScope.launch {
        val date = scheduledDay ?: if (onToday) time.today() else null
        tasks.add(title, kind, mins, priority, date, if (scheduledDay != null) startMin else null)
    }

    /** Eskizi kaydeder, panoya sabitler ve Bugün panosunda eskiz bileşenini açar. */
    fun saveSketch(title: String, w: Float, h: Float, paths: List<SketchPath>) = viewModelScope.launch {
        sketches.add(Sketch(newId(), title.trim().ifEmpty { "Hızlı eskiz" }, time.now(), w, h, paths))
        settings.setWidget(WidgetId.Sketch, true)
    }

    /** Ders notu oluşturur; hiç defter yoksa önce "Genel" defterini açar. */
    fun createNote(notebookId: String?, title: String, paper: Paper, firstLine: String, onCreated: (String) -> Unit) =
        viewModelScope.launch {
            val nbId = notebookId ?: notebooks.addNotebook("Genel")
            val blocks = listOf(NoteBlock(newId(), BlockType.P, firstLine.trim()))
            val id = notebooks.addNote(nbId, title.trim().ifEmpty { "Adsız not" }, paper, blocks)
            settings.setActiveNotebook(nbId)
            onCreated(id)
        }
}
