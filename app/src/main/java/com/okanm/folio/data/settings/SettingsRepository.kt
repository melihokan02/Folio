package com.okanm.folio.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.okanm.folio.domain.model.Profile
import com.okanm.folio.ui.theme.ContentFont
import com.okanm.folio.ui.theme.ThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

/** Bugün panosundaki bileşenler (sıralama sabit). */
enum class WidgetId(val half: Boolean) {
    Progress(true),
    Countdown(true),
    Sketch(false),
    Tasks(false),
    Habits(true),
    Weather(true),
}

val DefaultWidgets = setOf(WidgetId.Progress, WidgetId.Countdown, WidgetId.Sketch, WidgetId.Tasks)

data class Settings(
    /** null → sistem temasını izle (kullanıcı henüz seçmedi). */
    val theme: ThemeMode?,
    val contentFont: ContentFont,
    val profile: Profile?,
    val widgets: Set<WidgetId>,
    val stickerPacks: Set<String>,
    val pinnedSketchId: String?,
    val focusTaskId: String?,
    val activeNotebookId: String?,
    val sampleSeeded: Boolean,
)

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore("folio_settings")

@Singleton
class SettingsRepository @Inject constructor(@ApplicationContext context: Context) {
    private val store = context.dataStore
    private val json = Json { ignoreUnknownKeys = true }

    private object K {
        val theme = stringPreferencesKey("theme")
        val font = stringPreferencesKey("content_font")
        val profile = stringPreferencesKey("profile")
        val widgets = stringSetPreferencesKey("widgets")
        val packs = stringSetPreferencesKey("sticker_packs")
        val pinnedSketch = stringPreferencesKey("pinned_sketch")
        val focusTask = stringPreferencesKey("focus_task")
        val activeNotebook = stringPreferencesKey("active_notebook")
        val seeded = booleanPreferencesKey("sample_seeded")
    }

    val settings: Flow<Settings> = store.data.map { p ->
        Settings(
            theme = p[K.theme]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() },
            contentFont = p[K.font]?.let { runCatching { ContentFont.valueOf(it) }.getOrNull() } ?: ContentFont.Serif,
            profile = p[K.profile]?.let { runCatching { json.decodeFromString<Profile>(it) }.getOrNull() },
            widgets = p[K.widgets]?.mapNotNull { runCatching { WidgetId.valueOf(it) }.getOrNull() }?.toSet()
                ?: DefaultWidgets,
            stickerPacks = p[K.packs] ?: setOf("exam"),
            pinnedSketchId = p[K.pinnedSketch],
            focusTaskId = p[K.focusTask],
            activeNotebookId = p[K.activeNotebook],
            sampleSeeded = p[K.seeded] ?: false,
        )
    }

    suspend fun current(): Settings = settings.first()

    suspend fun setTheme(mode: ThemeMode) = store.edit { it[K.theme] = mode.name }
    suspend fun setContentFont(font: ContentFont) = store.edit { it[K.font] = font.name }

    suspend fun setProfile(profile: Profile?) = store.edit {
        if (profile == null) it.remove(K.profile) else it[K.profile] = json.encodeToString(profile)
    }

    suspend fun setWidget(id: WidgetId, on: Boolean) = store.edit { p ->
        val cur = p[K.widgets] ?: DefaultWidgets.map { it.name }.toSet()
        p[K.widgets] = if (on) cur + id.name else cur - id.name
    }

    suspend fun resetWidgets() = store.edit { it.remove(K.widgets) }

    suspend fun toggleStickerPack(id: String) = store.edit { p ->
        val cur = p[K.packs] ?: setOf("exam")
        p[K.packs] = if (id in cur) cur - id else cur + id
    }

    suspend fun setPinnedSketch(id: String?) = store.edit { setOrRemove(it, K.pinnedSketch, id) }
    suspend fun setFocusTask(id: String?) = store.edit { setOrRemove(it, K.focusTask, id) }
    suspend fun setActiveNotebook(id: String?) = store.edit { setOrRemove(it, K.activeNotebook, id) }
    suspend fun setSampleSeeded(v: Boolean) = store.edit { it[K.seeded] = v }

    private fun setOrRemove(p: androidx.datastore.preferences.core.MutablePreferences, key: Preferences.Key<String>, v: String?) {
        if (v == null) p.remove(key) else p[key] = v
    }
}
