package com.okanm.folio.ui.screens.showcase

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.okanm.folio.data.SampleData
import com.okanm.folio.data.TaskRepository
import com.okanm.folio.data.TimeProvider
import com.okanm.folio.data.AgendaRepository
import com.okanm.folio.data.local.FolioDatabase
import com.okanm.folio.domain.model.AgendaEvent
import com.okanm.folio.domain.model.Task
import com.okanm.folio.ui.components.Hairline
import com.okanm.folio.ui.components.TaskItem
import com.okanm.folio.ui.components.pressable
import com.okanm.folio.ui.theme.Folio
import com.okanm.folio.ui.theme.FolioFonts
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

/** Veri katmanını cihazda doğrulamak için geçici panel (vitrin ekranında). */
@HiltViewModel
class DataDebugViewModel @Inject constructor(
    db: FolioDatabase,
    private val tasks: TaskRepository,
    agenda: AgendaRepository,
    private val sample: SampleData,
    time: TimeProvider,
) : ViewModel() {
    val counts: StateFlow<List<Pair<String, Int>>> = combine(
        db.tasks().observeCount(), db.events().observeCount(), db.notebooks().observeCount(),
        db.notes().observeCount(), db.sketches().observeCount(),
    ) { t, e, nb, n, s -> listOf("Görev" to t, "Etkinlik" to e, "Defter" to nb, "Not" to n, "Eskiz" to s) }
        .combine(db.sessions().observeCount()) { l, s -> l + ("Oturum" to s) }
        .combine(db.habits().observeCount()) { l, h -> l + ("Alışkanlık" to h) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val today = time.today()
    val todayTasks: StateFlow<List<Task>> = tasks.tasks
        .map { l -> l.filter { it.date == today }.sortedBy { it.startMin ?: Int.MAX_VALUE } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val nextDeadline: StateFlow<AgendaEvent?> = agenda.nextDeadline()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun toggle(id: String) = viewModelScope.launch { tasks.toggle(id) }
    fun clearSamples() = viewModelScope.launch { sample.clear() }
    fun reseed() = viewModelScope.launch { sample.seed() }
}

private val DateFmt = DateTimeFormatter.ofPattern("d MMMM EEEE", Locale.forLanguageTag("tr"))
private fun hhmm(m: Int) = "%02d:%02d".format(m / 60, m % 60)

@Composable
fun DataPanel(onNotify: (String) -> Unit) {
    val vm: DataDebugViewModel = hiltViewModel()
    val counts by vm.counts.collectAsStateWithLifecycle()
    val todays by vm.todayTasks.collectAsStateWithLifecycle()
    val deadline by vm.nextDeadline.collectAsStateWithLifecycle()
    val c = Folio.colors

    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        counts.forEach { (label, n) ->
            Text(
                "$label · $n",
                Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, c.line, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                style = Folio.type.mono,
                color = c.ink,
            )
        }
    }
    Spacer(Modifier.height(12.dp))
    Text(
        deadline?.let { "Sıradaki sınav: ${it.title} · ${it.date.format(DateFmt)} ${hhmm(it.startMin)}" }
            ?: "Yaklaşan sınav yok",
        style = Folio.type.small,
        color = c.muted,
    )
    Spacer(Modifier.height(8.dp))
    Text("Bugünün görevleri (dokun → kalıcı)", style = Folio.type.label, color = c.ink)
    todays.forEachIndexed { i, t ->
        if (i > 0) Hairline()
        TaskItem(
            t.title, t.done, { vm.toggle(t.id) },
            time = t.startMin?.let(::hhmm), priority = t.priority, kind = t.kind,
        )
    }
    if (todays.isEmpty()) Text("bugün için görev yok", style = Folio.type.hand, color = c.muted)
    Spacer(Modifier.height(12.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ActionChip("Örnek verileri sil", Modifier.weight(1f), danger = true) {
            vm.clearSamples(); onNotify("Örnek veriler silindi")
        }
        ActionChip("Yeniden yükle", Modifier.weight(1f)) {
            vm.reseed(); onNotify("Örnek veriler yüklendi")
        }
    }
}

@Composable
private fun ActionChip(text: String, modifier: Modifier, danger: Boolean = false, onClick: () -> Unit) {
    val c = Folio.colors
    Column(
        modifier
            .clip(RoundedCornerShape(50))
            .background(if (danger) c.rose.copy(alpha = 0.12f) else c.accent)
            .pressable(onClick)
            .padding(vertical = 10.dp),
        horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
    ) {
        Text(
            text,
            color = if (danger) c.roseInk else c.onAccent,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = FolioFonts.Sans,
        )
    }
}
