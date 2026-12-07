package com.looper.base.widget.weather

import android.content.Context
import android.util.Log
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.looper.base.api.data.WeatherData
import com.looper.base.api.data.WeatherLocation
import com.looper.base.base.storage.updateWeatherData
import com.looper.base.base.storage.updateWeatherLocation
import com.looper.base.base.storage.weatherData
import com.looper.base.base.storage.weatherLocation
import com.looper.base.repository.IWeatherRepository
import com.squareup.moshi.Moshi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.util.concurrent.TimeUnit

/** What the Weather widgets render. */
data class WeatherWidgetState(
    /** Null until the user picks a location in the app. */
    val location: WeatherLocation?,
    /** Latest weather, possibly cached from an earlier refresh. */
    val data: WeatherData?,
    /** The last refresh failed (offline, server error...). */
    val lastRefreshFailed: Boolean,
)

/**
 * Fetches the weather for the saved location: every 5 hours while online, on app start, on tap and when
 * the location changes. The location and the last result are kept in AppDataStore (as JSON), so the
 * widgets still show something offline and background refreshes never need the location permission.
 */
object WeatherWidgetUpdater : KoinComponent {

    private const val TAG = "WeatherWidgetUpdater"
    private const val PERIODIC_WORK_NAME = "weather_widget_refresh"
    private const val REFRESH_INTERVAL_HOURS = 5L
    private const val FRESH_FOR_MS = 30 * 60_000L

    private val repository: IWeatherRepository by inject()
    private val moshi: Moshi by inject()
    private val locationAdapter by lazy { moshi.adapter(WeatherLocation::class.java) }
    private val dataAdapter by lazy { moshi.adapter(WeatherData::class.java) }

    private val scope = CoroutineScope(
        SupervisorJob() + Dispatchers.Default + CoroutineExceptionHandler { _, error ->
            Log.w(TAG, "Weather widget update failed", error)
        },
    )
    private val mutex = Mutex()

    private val _state = MutableStateFlow<WeatherWidgetState?>(null)

    /** Null until loaded from the store. */
    val state: StateFlow<WeatherWidgetState?> = _state.asStateFlow()

    /** The location every Weather widget shows; null until the user picks one. */
    val location: Flow<WeatherLocation?> = weatherLocation
        .map { json -> parseLocation(json) }
        .distinctUntilChanged()

    /** Saves the location picked in the app (dropping the old cached weather) and fetches its weather. */
    fun setLocation(context: Context, location: WeatherLocation) {
        updateWeatherLocation(locationAdapter.toJson(location))
        // The store write is asynchronous: pass the new location so the fetch can't read the old one.
        val appContext = context.applicationContext
        scope.launch { refreshNow(appContext, force = true, newLocation = location) }
    }

    fun onAppCreate(context: Context) {
        if (!hasWidgets(context)) return
        schedulePeriodicRefresh(context)
        refreshAsync(context, force = false)
    }

    fun onWidgetEnabled(context: Context) = schedulePeriodicRefresh(context)

    fun onWidgetDisabled(context: Context) {
        if (!hasWidgets(context)) {
            WorkManager.getInstance(context).cancelUniqueWork(PERIODIC_WORK_NAME)
        }
    }

    fun refreshAsync(context: Context, force: Boolean) {
        val appContext = context.applicationContext
        scope.launch { refreshNow(appContext, force) }
    }

    /** Fetches (unless the cache is still fresh and [force] is false) and redraws the widgets. */
    suspend fun refreshNow(context: Context, force: Boolean, newLocation: WeatherLocation? = null) {
        val appContext = context.applicationContext
        fetch(force, newLocation)
        if (hasWidgets(appContext)) {
            WeatherWidget.updatePlacedWidgets(appContext)
        }
    }

    /** Used by the widget itself before its first render: no redraw request from here. */
    suspend fun ensureLoaded() {
        val current = _state.value
        if (current == null || (current.location != null && current.data == null)) {
            fetch(force = false)
        }
    }

    /** [newLocation]: a location just picked, which may not be in the store yet. */
    private suspend fun fetch(force: Boolean, newLocation: WeatherLocation? = null) = mutex.withLock {
        val location = newLocation ?: this.location.first()
        if (location == null) {
            _state.value = WeatherWidgetState(location = null, data = null, lastRefreshFailed = false)
            return@withLock
        }

        val cached = (_state.value?.data ?: parseData(weatherData.first()))
            ?.takeIf { it.location.latitude == location.latitude && it.location.longitude == location.longitude }
        val isFresh = cached != null && System.currentTimeMillis() - cached.fetchedAtMillis < FRESH_FOR_MS
        if (!force && isFresh) {
            _state.value = WeatherWidgetState(location, cached, lastRefreshFailed = false)
            return@withLock
        }

        _state.value = try {
            val fresh = repository.getWeather(location)
            updateWeatherData(dataAdapter.toJson(fresh))
            WeatherWidgetState(location, fresh, lastRefreshFailed = false)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Weather refresh failed", e)
            WeatherWidgetState(location, cached, lastRefreshFailed = true)
        }
    }

    private fun parseLocation(json: String): WeatherLocation? =
        json.takeIf { it.isNotEmpty() }?.let { runCatching { locationAdapter.fromJson(it) }.getOrNull() }

    private fun parseData(json: String): WeatherData? =
        json.takeIf { it.isNotEmpty() }?.let { runCatching { dataAdapter.fromJson(it) }.getOrNull() }

    fun hasWidgets(context: Context): Boolean = WeatherWidget.hasWidgets(context)

    private fun schedulePeriodicRefresh(context: Context) {
        val request = PeriodicWorkRequestBuilder<WeatherRefreshWorker>(REFRESH_INTERVAL_HOURS, TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        // UPDATE (not KEEP) so devices that already scheduled the old 1-hour work switch to the new interval.
        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }
}

class WeatherRefreshWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        if (WeatherWidgetUpdater.hasWidgets(applicationContext)) {
            WeatherWidgetUpdater.refreshNow(applicationContext, force = true)
        }
        return Result.success()
    }
}

/** Tap on a Weather widget: fetch now. Needs a public no-arg constructor. */
class RefreshWeatherAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        WeatherWidgetUpdater.refreshNow(context, force = true)
    }
}
