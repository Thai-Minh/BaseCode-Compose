package com.looper.base.screen.widget.weather

import android.Manifest
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.looper.base.R
import com.looper.base.api.data.WeatherLocation
import com.looper.base.screen.widget.WidgetTopBar
import com.looper.base.widget.weather.WeatherWidgetUpdater
import com.looper.base.widget.weather.currentLocation
import com.looper.base.widget.weather.hasLocationPermission
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

/** City search for the Weather widgets (Open-Meteo geocoding). */
@Composable
fun WeatherLocationScreen(
    onBack: () -> Unit,
    viewModel: WeatherLocationViewModel = koinViewModel(),
) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                WeatherLocationEffect.LocationSaved -> onBack()
            }
        }
    }

    Scaffold(
        topBar = { WidgetTopBar(title = stringResource(R.string.weather_search_screen_title), onBack = onBack) },
    ) { innerPadding ->
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = innerPadding) {
            item(key = "search") {
                OutlinedTextField(
                    value = query,
                    onValueChange = viewModel::onQueryChange,
                    singleLine = true,
                    leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
                    trailingIcon = {
                        if (uiState.isSearching) CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    },
                    placeholder = { Text(stringResource(R.string.weather_search_hint)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                )
            }
            val message = when {
                uiState.searchFailed -> R.string.weather_search_failed
                !uiState.isSearching && uiState.results.isEmpty() && query.trim().length >= 2 -> R.string.weather_search_no_results
                else -> null
            }
            if (message != null) {
                item(key = "message") {
                    Text(
                        text = stringResource(message),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
            items(items = uiState.results, key = { "${it.id}_${it.latitude}_${it.longitude}" }) { location ->
                ListItem(
                    headlineContent = { Text(location.name) },
                    supportingContent = {
                        Text(listOfNotNull(location.admin1, location.country).filter { it.isNotBlank() }.joinToString(", "))
                    },
                    modifier = Modifier.clickable { viewModel.select(location) },
                )
                HorizontalDivider()
            }
        }
    }
}

/** Shown on the Weather detail screen: the place the widgets show, and ways to change it. */
@Composable
fun WeatherLocationCard(onSearchCity: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val location by WeatherWidgetUpdater.location.collectAsStateWithLifecycle(initialValue = null)
    var isLocating by remember { mutableStateOf(false) }
    val unavailableMessage = stringResource(R.string.weather_location_unavailable)
    val deniedMessage = stringResource(R.string.weather_location_permission_denied)

    fun useDeviceLocation() {
        isLocating = true
        scope.launch {
            val found = context.currentLocation()
            if (found != null) {
                WeatherWidgetUpdater.setLocation(context, found)
            } else {
                Toast.makeText(context, unavailableMessage, Toast.LENGTH_LONG).show()
            }
            isLocating = false
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { results ->
        if (results.values.any { it }) {
            useDeviceLocation()
        } else {
            Toast.makeText(context, deniedMessage, Toast.LENGTH_LONG).show()
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = stringResource(R.string.weather_location_title), style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = location?.displayName() ?: stringResource(R.string.weather_location_none),
                style = MaterialTheme.typography.bodyLarge,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = stringResource(R.string.weather_location_hint), style = MaterialTheme.typography.bodyMedium)
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(
                    enabled = !isLocating,
                    onClick = {
                        if (context.hasLocationPermission()) {
                            useDeviceLocation()
                        } else {
                            // Coarse is enough; asking for both lets the user pick "approximate" on Android 12+.
                            permissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_COARSE_LOCATION,
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                ),
                            )
                        }
                    },
                ) {
                    if (isLocating) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Text(text = stringResource(R.string.weather_use_my_location))
                    }
                }
                OutlinedButton(onClick = onSearchCity) {
                    Text(text = stringResource(R.string.weather_search_city))
                }
            }
        }
    }
}

private fun WeatherLocation.displayName(): String =
    listOf(name, country).filter { it.isNotBlank() }.joinToString(", ")
