package com.okanm.folio.data.account

import android.content.Context
import android.content.Intent
import com.okanm.folio.domain.model.Profile
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/** Cihazdaki yerel hesap. [profile] yalnızca eski sürümden taşınan hesapta bir süre boş olabilir. */
@Serializable
data class Account(
    val id: String,
    val profile: Profile? = null,
    val createdAt: Long = 0,
    /** Hesap ilk açılışta örnek içerikle doldurulsun mu? */
    val seedSamples: Boolean = false,
)

/**
 * Cihazdaki hesaplar ve hangisinin açık olduğu.
 *
 * Her hesabın verisi ayrıdır: kendi Room veritabanı, kendi ayar dosyası ve kendi
 * içe aktarma klasörü vardır. Hangi dosyaların kullanılacağı süreç başlarken
 * [dataKey] ile belirlenir ve süreç boyunca değişmez; başka bir hesaba geçmek
 * uygulamayı yeniden başlatır ([AppRestart]). Böylece hiçbir ekran ya da arka
 * plan işi yanlışlıkla önceki hesabın verisini görmez.
 *
 * Tema ve not yazı tipi cihaz düzeyindedir (giriş ekranı da aynı temayla açılır).
 */
@Singleton
class AccountStore @Inject constructor(@ApplicationContext private val context: Context) {
    private val prefs = context.getSharedPreferences("folio_accounts", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    private val _accounts = MutableStateFlow<List<Account>>(emptyList())
    private val _activeId = MutableStateFlow<String?>(null)
    private val _theme = MutableStateFlow(prefs.getString(K_THEME, null))
    private val _font = MutableStateFlow(prefs.getString(K_FONT, null))

    val accounts: StateFlow<List<Account>> = _accounts.asStateFlow()
    val activeId: StateFlow<String?> = _activeId.asStateFlow()
    val theme: StateFlow<String?> = _theme.asStateFlow()
    val font: StateFlow<String?> = _font.asStateFlow()

    /** Bu süreçte açık olan verinin anahtarı: hesap kimliği ya da (oturum yoksa) [GUEST]. */
    val dataKey: String

    init {
        migrateLegacy()
        _accounts.value = readAccounts()
        _activeId.value = prefs.getString(K_ACTIVE, null)?.takeIf { id -> _accounts.value.any { it.id == id } }
        dataKey = _activeId.value ?: GUEST
        purgeRemoved()
    }

    val active: Flow<Account?> = combine(_accounts, _activeId) { list, id -> list.firstOrNull { it.id == id } }

    fun account(id: String?): Account? = _accounts.value.firstOrNull { it.id == id }

    /* ---------- Hesaba özel dosyalar ---------- */

    fun dbName(key: String = dataKey): String = if (key == LEGACY) "folio.db" else "folio_$key.db"

    fun settingsName(key: String = dataKey): String = if (key == LEGACY) "folio_settings" else "folio_settings_$key"

    /** İçe aktarılan belgelerin görselleri. */
    fun importsDir(key: String = dataKey): File =
        if (key == LEGACY) File(context.filesDir, "imports") else File(context.filesDir, "accounts/$key/imports")

    /* ---------- Hesap işlemleri ---------- */

    /** Yeni hesap oluşturur (henüz açmaz). */
    fun create(profile: Profile, seedSamples: Boolean): String {
        val id = "a" + java.util.UUID.randomUUID().toString().replace("-", "").take(12)
        write(_accounts.value + Account(id, profile, System.currentTimeMillis(), seedSamples))
        return id
    }

    fun updateProfile(id: String, profile: Profile) {
        write(_accounts.value.map { if (it.id == id) it.copy(profile = profile) else it })
    }

    /** Açık hesabı değiştirir (null → oturum kapalı). Diske hemen yazılır; ardından süreç yeniden başlayabilir. */
    fun setActive(id: String?) {
        prefs.edit().apply { if (id == null) remove(K_ACTIVE) else putString(K_ACTIVE, id) }.commit()
        _activeId.value = id
    }

    /**
     * Hesabı cihazdan kaldırır. Dosyaları, kullanımda olmadıkları bir sonraki
     * açılışta silinir (o an açık veritabanına dokunulmaz).
     */
    fun remove(id: String) {
        if (_activeId.value == id) setActive(null)
        val pending = prefs.getStringSet(K_REMOVED, emptySet()).orEmpty() + id
        prefs.edit().putStringSet(K_REMOVED, pending).commit()
        write(_accounts.value.filterNot { it.id == id })
        if (id != dataKey) purgeRemoved()
    }

    fun setTheme(name: String) {
        prefs.edit().putString(K_THEME, name).apply()
        _theme.value = name
    }

    fun setFont(name: String) {
        prefs.edit().putString(K_FONT, name).apply()
        _font.value = name
    }

    /* ---------- İç işler ---------- */

    private fun readAccounts(): List<Account> =
        prefs.getString(K_ACCOUNTS, null)?.let { runCatching { json.decodeFromString<List<Account>>(it) }.getOrNull() }.orEmpty()

    private fun write(list: List<Account>) {
        prefs.edit().putString(K_ACCOUNTS, json.encodeToString(list)).commit()
        _accounts.value = list
    }

    /**
     * Hesapsız eski sürümden gelen cihaz: mevcut veritabanı tek bir hesaba bağlanır,
     * profil eski ayar dosyasından ilk okumada alınır.
     */
    private fun migrateLegacy() {
        if (prefs.getBoolean(K_MIGRATED, false)) return
        val edit = prefs.edit().putBoolean(K_MIGRATED, true)
        if (context.getDatabasePath("folio.db").exists()) {
            val legacy = Account(LEGACY, null, System.currentTimeMillis(), seedSamples = false)
            edit.putString(K_ACCOUNTS, json.encodeToString(listOf(legacy))).putString(K_ACTIVE, LEGACY)
        }
        edit.commit()
    }

    private fun purgeRemoved() {
        val pending = prefs.getStringSet(K_REMOVED, emptySet()).orEmpty()
        if (pending.isEmpty()) return
        val left = pending.filter { id ->
            if (id == dataKey) return@filter true
            context.deleteDatabase(dbName(id))
            File(context.filesDir, "datastore/${settingsName(id)}.preferences_pb").delete()
            if (id == LEGACY) importsDir(id).deleteRecursively() else File(context.filesDir, "accounts/$id").deleteRecursively()
            false
        }.toSet()
        prefs.edit().putStringSet(K_REMOVED, left).commit()
    }

    companion object {
        /** Hesap sisteminden önceki verinin anahtarı (folio.db). */
        const val LEGACY = "legacy"

        /** Oturum yokken kullanılan boş veri alanı. */
        const val GUEST = "guest"

        private const val K_ACCOUNTS = "accounts"
        private const val K_ACTIVE = "active"
        private const val K_REMOVED = "removed"
        private const val K_MIGRATED = "migrated_v1"
        private const val K_THEME = "theme"
        private const val K_FONT = "content_font"
    }
}

/** Uygulamayı yeni bir süreçle yeniden başlatır (hesap değişince tüm veri katmanı yeniden kurulsun diye). */
object AppRestart {
    fun restart(context: Context) {
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            ?: return
        context.startActivity(intent)
        android.os.Process.killProcess(android.os.Process.myPid())
    }
}
