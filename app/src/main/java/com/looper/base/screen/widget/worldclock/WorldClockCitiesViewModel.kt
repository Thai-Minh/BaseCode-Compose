package com.looper.base.screen.widget.worldclock

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.looper.base.widget.worldclock.WorldCity
import com.looper.base.widget.worldclock.WorldCityCatalog
import com.looper.base.widget.worldclock.WorldClockWidgetUpdater
import com.looper.base.widget.worldclock.normalizeForSearch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface WorldClockCitiesEffect {
    data object LimitReached : WorldClockCitiesEffect
}

class WorldClockCitiesViewModel(
    private val application: Application,
) : ViewModel() {

    private val allCities: StateFlow<List<WorldCity>> =
        flow { emit(WorldCityCatalog.all()) }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val query: StateFlow<String>
        field = MutableStateFlow("")

    val selected: StateFlow<List<WorldCity>> =
        WorldClockWidgetUpdater.zones
            .filterNotNull()
            .map { zones -> zones.map { WorldCityCatalog.cityOf(it) } }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    /** Cities matching the query, excluding the ones already selected. */
    val results: StateFlow<List<WorldCity>> =
        combine(allCities, query, selected) { cities, text, chosen ->
            val chosenIds = chosen.mapTo(HashSet()) { it.zoneId }
            val key = normalizeForSearch(text.trim())
            cities.asSequence()
                .filter { it.zoneId !in chosenIds }
                .filter { key.isEmpty() || it.searchKey.contains(key) }
                .take(MAX_RESULTS)
                .toList()
        }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val effects: SharedFlow<WorldClockCitiesEffect>
        field = MutableSharedFlow(extraBufferCapacity = 1)

    init {
        viewModelScope.launch { WorldClockWidgetUpdater.ensureZonesLoaded() }
    }

    fun onQueryChange(value: String) {
        query.value = value
    }

    fun add(city: WorldCity) {
        viewModelScope.launch {
            // Read the updater's list, not `selected`, which may not be collected yet.
            WorldClockWidgetUpdater.ensureZonesLoaded()
            val current = WorldClockWidgetUpdater.zones.value.orEmpty()
            // Already added (e.g. a double tap before the results list refreshed): nothing to do.
            if (city.zoneId in current) return@launch
            if (current.size >= WorldClockWidgetUpdater.MAX_CITIES) {
                effects.emit(WorldClockCitiesEffect.LimitReached)
                return@launch
            }
            WorldClockWidgetUpdater.setZones(application, current + city.zoneId)
        }
    }

    fun remove(city: WorldCity) {
        viewModelScope.launch {
            WorldClockWidgetUpdater.ensureZonesLoaded()
            val current = WorldClockWidgetUpdater.zones.value.orEmpty()
            WorldClockWidgetUpdater.setZones(application, current - city.zoneId)
        }
    }

    private companion object {
        const val MAX_RESULTS = 200
    }
}
