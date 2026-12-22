package com.okanm.folio.ui.docs

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.okanm.folio.data.NotebookRepository
import com.okanm.folio.data.settings.SettingsRepository
import com.okanm.folio.docs.DocParser
import com.okanm.folio.docs.ImportedDoc
import com.okanm.folio.docs.SampleDocs
import com.okanm.folio.docs.docToNote
import com.okanm.folio.domain.model.ImportRecord
import com.okanm.folio.domain.model.Note
import com.okanm.folio.domain.model.Notebook
import com.okanm.folio.domain.model.Paper
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** İçe aktarma akışının adımı: seçenekler → okuyucu ya da nota ekle. */
enum class ImportStep { Choose, Read, Import }

data class ImportLibrary(
    val notebooks: List<Notebook> = emptyList(),
    val notes: List<Note> = emptyList(),
    val recent: List<ImportRecord> = emptyList(),
    val activeNotebookId: String? = null,
)

/**
 * İçe Aktar sekmesi ve onun katmanları (seçenek sayfası, okuyucu, nota ekle) aynı örneği paylaşır;
 * katmanlar alt gezinmenin üstünde görünsün diye kabuk tarafından çizilir.
 */
@HiltViewModel
class ImportViewModel @Inject constructor(
    private val parser: DocParser,
    private val notebooks: NotebookRepository,
    private val settings: SettingsRepository,
) : ViewModel() {
    val doc = MutableStateFlow<ImportedDoc?>(null)
    val step = MutableStateFlow<ImportStep?>(null)
    /** Çözümlenen dosyanın adı (null → boşta). */
    val busy = MutableStateFlow<String?>(null)

    val samples = SampleDocs

    val library: StateFlow<ImportLibrary> = combine(
        notebooks.notebooks, notebooks.notes, notebooks.recentImports, settings.settings,
    ) { nbs, notes, recent, s -> ImportLibrary(nbs, notes, recent, s.activeNotebookId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ImportLibrary())

    fun open(d: ImportedDoc) {
        doc.value = d
        step.value = ImportStep.Choose
    }

    fun openSample(id: String) = SampleDocs.firstOrNull { it.id == id }?.let(::open)

    /** Dosyayı arka planda çözümler; bitince seçenek sayfasını açar. */
    fun openFile(uri: Uri, onRemark: (String) -> Unit) {
        if (busy.value != null) return
        viewModelScope.launch {
            busy.value = uri.lastPathSegment ?: "belge"
            try {
                val d = parser.parse(uri)
                d.remark?.let(onRemark)
                open(d)
            } finally {
                busy.value = null
            }
        }
    }

    fun close() {
        step.value = null
    }

    /**
     * Belgeyi nota dönüştürür; [target] null ise [newName] adıyla yeni defter açar.
     * Not ve içe aktarma kaydı oluşturulup not kimliği döner.
     */
    fun importTo(target: String?, newName: String, opts: com.okanm.folio.docs.ImportOptions, onDone: (noteId: String, blocks: Int) -> Unit) {
        val d = doc.value ?: return
        viewModelScope.launch {
            val converted = docToNote(d, opts) // her aktarımda yeni blok kimlikleri
            val nbId = target ?: notebooks.addNotebook(newName.trim().ifEmpty { "İçe Aktarılan" })
            val paper = notebooks.notebooks.first().firstOrNull { it.id == nbId }?.paper ?: Paper.Dotted
            val noteId = notebooks.addNote(nbId, converted.title, paper, converted.blocks)
            notebooks.recordImport(d.name, d.ext, noteId, nbId, converted.blocks.size)
            settings.setActiveNotebook(nbId)
            step.value = null
            doc.value = null
            onDone(noteId, converted.blocks.size)
        }
    }
}
