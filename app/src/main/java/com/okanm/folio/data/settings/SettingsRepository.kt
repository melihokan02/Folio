package com.okanm.folio.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.preferencesDataStoreFile
import com.okanm.folio.data.account.AccountStore
import kotlinx.coroutines.flow.combine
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
    Weather(false),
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
    /** Odak: özel süre (dk) ve otomatik Pomodoro döngüsü. */
    val focusCustomMins: Int = 45,
    val focusAutoCycle: Boolean = false,
)

/**
 * Ayarlar. Hesaba özel olanlar (pano bileşenleri, sabit eskiz, odak tercihleri…)
 * açık hesabın kendi DataStore dosyasında; profil ve tema/yazı tipi [AccountStore]'da.
 */
@Singleton
class SettingsRepository @Inject constructor(
    @ApplicationContext context: Context,
    private val accounts: AccountStore,
) {
    private val store: DataStore<Preferences> = PreferenceDataStoreFactory.create(
        produceFile = { context.preferencesDataStoreFile(accounts.settingsName()) },
    )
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
        val focusCustom = androidx.datastore.preferences.core.intPreferencesKey("focus_custom")
        val focusAuto = booleanPreferencesKey("focus_auto")
    }

    val settings: Flow<Settings> = combine(store.data, accounts.active, accounts.theme, accounts.font) { p, acc, theme, font ->
        // Eski sürümden taşınan hesap: profil henüz eski ayar dosyasında.
        val legacyProfile = if (acc?.id == AccountStore.LEGACY && acc.profile == null) {
            p[K.profile]?.let { runCatching { json.decodeFromString<Profile>(it) }.getOrNull() }
                ?.also { accounts.updateProfile(AccountStore.LEGACY, it) }
        } else null
        Settings(
            theme = (theme ?: p[K.theme])?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() },
            contentFont = (font ?: p[K.font])?.let { runCatching { ContentFont.valueOf(it) }.getOrNull() } ?: ContentFont.Serif,
            profile = acc?.profile ?: legacyProfile,
            widgets = p[K.widgets]?.mapNotNull { runCatching { WidgetId.valueOf(it) }.getOrNull() }?.toSet()
                ?: DefaultWidgets,
            stickerPacks = p[K.packs] ?: setOf("exam"),
            pinnedSketchId = p[K.pinnedSketch],
            focusTaskId = p[K.focusTask],
            activeNotebookId = p[K.activeNotebook],
            sampleSeeded = p[K.seeded] ?: false,
            focusCustomMins = p[K.focusCustom] ?: 45,
            focusAutoCycle = p[K.focusAuto] ?: false,
        )
    }

    suspend fun current(): Settings = settings.first()

    fun setTheme(mode: ThemeMode) = accounts.setTheme(mode.name)
    fun setContentFont(font: ContentFont) = accounts.setFont(font.name)

    /** Açık hesabın profilini günceller. */
    fun setProfile(profile: Profile) {
        accounts.activeId.value?.let { accounts.updateProfile(it, profile) }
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
    suspend fun setFocusCustom(mins: Int) = store.edit { it[K.focusCustom] = mins }
    suspend fun setFocusAutoCycle(on: Boolean) = store.edit { it[K.focusAuto] = on }

    private fun setOrRemove(p: androidx.datastore.preferences.core.MutablePreferences, key: Preferences.Key<String>, v: String?) {
        if (v == null) p.remove(key) else p[key] = v
    }
}
