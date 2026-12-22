package com.okanm.folio.ui.shell

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.okanm.folio.data.SampleData
import com.okanm.folio.data.account.Account
import com.okanm.folio.data.account.AccountStore
import com.okanm.folio.data.account.AppRestart
import com.okanm.folio.data.local.FolioDatabase
import com.okanm.folio.data.settings.SettingsRepository
import com.okanm.folio.domain.model.Profile
import com.okanm.folio.focus.FocusTimer
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Oturum durumu. */
sealed interface Session {
    data object Loading : Session

    /**
     * Giriş ekranı. [accounts] cihazdaki diğer hesaplar (seçilip açılabilir);
     * [completing] true ise hesap açık ama profili eksik — form yalnızca profili tamamlar.
     */
    data class SignedOut(val accounts: List<Account>, val completing: Boolean) : Session

    data class SignedIn(val profile: Profile) : Session
}

@HiltViewModel
class ProfileViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settings: SettingsRepository,
    private val accounts: AccountStore,
    private val sampleData: SampleData,
    private val timer: FocusTimer,
    db: FolioDatabase,
) : ViewModel() {
    val session: StateFlow<Session> = combine(settings.settings, accounts.accounts, accounts.activeId) { s, list, active ->
        when {
            active == null -> Session.SignedOut(list.filter { it.profile != null }, completing = false)
            s.profile == null -> Session.SignedOut(emptyList(), completing = true)
            else -> Session.SignedIn(s.profile)
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, Session.Loading)

    /** Hesap değiştirilirken (yeniden başlatma öncesi) gösterilecek ad. */
    val switching = MutableStateFlow<String?>(null)

    /** Silinebilecek örnek kayıt sayısı. */
    val sampleCount: StateFlow<Int> = db.tasks().observeSampleTotal()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    /** Açık hesabın profilini kaydeder ya da (oturum yoksa) yeni hesap açar. */
    fun save(profile: Profile, withSamples: Boolean = false) {
        if (accounts.activeId.value != null) {
            settings.setProfile(profile)
        } else {
            open(accounts.create(profile, withSamples))
        }
    }

    /**
     * Hesabı açar. Bu süreçte yüklü olan veri o hesabınki değilse uygulama yeniden
     * başlar; böylece önceki hesabın defterleri, görevleri ve dosyaları asla görünmez.
     */
    fun open(id: String) = viewModelScope.launch {
        val name = accounts.account(id)?.profile?.name
        timer.shutdown()
        accounts.setActive(id)
        if (id != accounts.dataKey) {
            switching.value = name ?: ""
            delay(650) // geçiş animasyonu görünsün
            AppRestart.restart(context)
        }
    }

    /** Oturumu kapatır; hesap ve verisi cihazda kalır, giriş ekranından yeniden açılabilir. */
    fun signOut() = viewModelScope.launch {
        timer.shutdown()
        accounts.setActive(null)
    }

    /** Hesabı ve tüm verisini cihazdan kaldırır. */
    fun removeAccount(id: String) = accounts.remove(id)

    fun clearSamples() = viewModelScope.launch { sampleData.clear() }
    fun restoreSamples() = viewModelScope.launch { sampleData.seed() }
}
