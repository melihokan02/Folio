package com.okanm.folio.weather

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class WeatherUi(
    val data: WeatherData? = null,
    val permission: Boolean = false,
    val loading: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class WeatherViewModel @Inject constructor(private val repo: WeatherRepository) : ViewModel() {
    private val _ui = MutableStateFlow(WeatherUi(data = repo.cached(), permission = repo.hasPermission()))
    val ui: StateFlow<WeatherUi> = _ui.asStateFlow()
    private var job: Job? = null

    /** Ekran açıldığında: veri 20 dakikadan eskiyse yenile. */
    fun onShown() {
        val fresh = _ui.value.data?.let { System.currentTimeMillis() - it.updatedAt < 20 * 60_000L } == true
        if (!fresh) refresh()
    }

    fun onPermission(granted: Boolean) {
        _ui.update { it.copy(permission = granted || repo.hasPermission()) }
        if (_ui.value.permission) refresh()
    }

    fun refresh() {
        if (!repo.hasPermission()) {
            _ui.update { it.copy(permission = false) }
            return
        }
        if (job?.isActive == true) return
        job = viewModelScope.launch {
            _ui.update { it.copy(permission = true, loading = true, error = null) }
            val r = runCatching { repo.refresh() }
            _ui.update {
                it.copy(
                    loading = false,
                    data = r.getOrNull() ?: it.data,
                    error = r.exceptionOrNull()?.let { e -> (e as? WeatherException)?.message ?: "Güncellenemedi" },
                )
            }
        }
    }
}
