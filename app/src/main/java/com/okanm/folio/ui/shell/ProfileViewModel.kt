package com.okanm.folio.ui.shell

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.okanm.folio.data.SampleData
import com.okanm.folio.data.local.FolioDatabase
import com.okanm.folio.data.settings.SettingsRepository
import com.okanm.folio.domain.model.Profile
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Oturum (yerel profil) durumu: yüklenmedi / profil yok / profil var. */
sealed interface Session {
    data object Loading : Session
    data object SignedOut : Session
    data class SignedIn(val profile: Profile) : Session
}

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val settings: SettingsRepository,
    private val sampleData: SampleData,
    db: FolioDatabase,
) : ViewModel() {
    val session: StateFlow<Session> = settings.settings
        .map { s -> s.profile?.let { Session.SignedIn(it) } ?: Session.SignedOut }
        .stateIn(viewModelScope, SharingStarted.Eagerly, Session.Loading)

    /** Silinebilecek örnek kayıt sayısı. */
    val sampleCount: StateFlow<Int> = db.tasks().observeSampleTotal()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    fun save(profile: Profile) = viewModelScope.launch { settings.setProfile(profile) }

    /** Profili siler; görev ve notlar cihazda kalır (prototipteki davranış). */
    fun signOut() = viewModelScope.launch { settings.setProfile(null) }

    fun clearSamples() = viewModelScope.launch { sampleData.clear() }
    fun restoreSamples() = viewModelScope.launch { sampleData.seed() }
}
