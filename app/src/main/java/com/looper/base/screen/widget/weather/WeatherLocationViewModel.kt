package com.looper.base.screen.widget.weather

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.looper.base.api.data.WeatherLocation
import com.looper.base.repository.IWeatherRepository
import com.looper.base.widget.weather.WeatherWidgetUpdater
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.time.Duration.Companion.milliseconds

data class WeatherLocationUiState(
    val isSearching: Boolean = false,
    val results: List<WeatherLocation> = emptyList(),
    val searchFailed: Boolean = false,
)

sealed interface WeatherLocationEffect {
    data object LocationSaved : WeatherLocationEffect
}

class WeatherLocationViewModel(
    private val application: Application,
    private val repository: IWeatherRepository,
) : ViewModel() {

    val query: StateFlow<String>
        field = MutableStateFlow("")

    val uiState: StateFlow<WeatherLocationUiState>
        field = MutableStateFlow(WeatherLocationUiState())

    val effects: SharedFlow<WeatherLocationEffect>
        field = MutableSharedFlow(extraBufferCapacity = 1)

    init {
        observeQuery()
    }

    fun onQueryChange(value: String) {
        query.value = value
    }

    fun select(location: WeatherLocation) {
        WeatherWidgetUpdater.setLocation(application, location)
        effects.tryEmit(WeatherLocationEffect.LocationSaved)
    }

    /** Waits for the user to stop typing, and cancels a running search when the query changes. */
    @OptIn(FlowPreview::class)
    private fun observeQuery() {
        viewModelScope.launch {
            query.debounce(400.milliseconds).distinctUntilChanged().collectLatest { text ->
                val name = text.trim()
                if (name.length < 2) {
                    uiState.value = WeatherLocationUiState()
                    return@collectLatest
                }
                uiState.update { it.copy(isSearching = true, searchFailed = false) }
                repository.searchLocation(name = name, language = Locale.getDefault().language)
                    .onSuccess { response ->
                        uiState.value = WeatherLocationUiState(results = response.results.orEmpty())
                    }
                    .onFailure {
                        uiState.value = WeatherLocationUiState(searchFailed = true)
                    }
            }
        }
    }
}
