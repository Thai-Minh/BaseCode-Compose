package com.looper.base.screen.widget.worldclock

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.looper.base.R
import com.looper.base.screen.widget.WidgetTopBar
import com.looper.base.widget.worldclock.WorldCity
import com.looper.base.widget.worldclock.WorldCityCatalog
import com.looper.base.widget.worldclock.WorldClockFormat
import com.looper.base.widget.worldclock.WorldClockWidgetUpdater
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun WorldClockCitiesScreen(
    onBack: () -> Unit,
    viewModel: WorldClockCitiesViewModel = koinViewModel(),
) {
    val context = LocalContext.current
    val selected by viewModel.selected.collectAsStateWithLifecycle()
    val results by viewModel.results.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()

    val limitMessage = stringResource(R.string.widget_clock_limit, WorldClockWidgetUpdater.MAX_CITIES)
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                WorldClockCitiesEffect.LimitReached ->
                    Toast.makeText(context, limitMessage, Toast.LENGTH_SHORT).show()
            }
        }
    }

    Scaffold(
        topBar = {
            WidgetTopBar(title = stringResource(R.string.widget_clock_cities_screen_title), onBack = onBack)
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = innerPadding,
        ) {
            item(key = "selected_header") {
                SectionTitle(
                    stringResource(R.string.widget_clock_selected, selected.size, WorldClockWidgetUpdater.MAX_CITIES),
                )
            }
            items(items = selected, key = { "selected_${it.zoneId}" }) { city ->
                CityRow(
                    city = city,
                    trailing = {
                        IconButton(onClick = { viewModel.remove(city) }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_close),
                                contentDescription = stringResource(R.string.widget_clock_remove, city.name),
                            )
                        }
                    },
                )
            }
            item(key = "hint") {
                Text(
                    text = stringResource(R.string.widget_clock_cities_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
            item(key = "search") {
                OutlinedTextField(
                    value = query,
                    onValueChange = viewModel::onQueryChange,
                    singleLine = true,
                    leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
                    placeholder = { Text(stringResource(R.string.widget_clock_search_hint)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
            if (results.isEmpty() && query.isNotBlank()) {
                item(key = "no_results") {
                    Text(
                        text = stringResource(R.string.widget_clock_no_results),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
            items(items = results, key = { it.zoneId }) { city ->
                CityRow(
                    city = city,
                    modifier = Modifier.clickable { viewModel.add(city) },
                    trailing = {
                        Icon(
                            painter = painterResource(R.drawable.ic_add),
                            contentDescription = stringResource(R.string.widget_clock_add, city.name),
                        )
                    },
                )
                HorizontalDivider()
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
    )
}

/** City, country, then "UTC+9 · +2h". */
@Composable
private fun CityRow(
    city: WorldCity,
    trailing: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val now = remember { System.currentTimeMillis() }
    val offsets = "${WorldClockFormat.utcOffsetText(context, city.zoneId, now)} · " +
        WorldClockFormat.differenceText(context, city.zoneId, now)

    ListItem(
        headlineContent = { Text(city.name) },
        supportingContent = {
            Text(listOfNotNull(city.country, offsets).joinToString(" · "))
        },
        trailingContent = trailing,
        modifier = modifier,
    )
}

/** Shown on the World Clock detail screen: which cities the widgets display, and a way to edit them. */
@Composable
fun WorldClockCitiesCard(onEditCities: () -> Unit) {
    LaunchedEffect(Unit) { WorldClockWidgetUpdater.ensureZonesLoaded() }
    val zones by WorldClockWidgetUpdater.zones.collectAsStateWithLifecycle()
    val names = remember(zones) { zones.orEmpty().map { WorldCityCatalog.cityOf(it).name } }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = stringResource(R.string.widget_clock_cities_title), style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = names.joinToString(" · ").ifEmpty { stringResource(R.string.widget_clock_no_cities) },
                style = MaterialTheme.typography.bodyLarge,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.widget_clock_cities_hint),
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(onClick = onEditCities) {
                Text(text = stringResource(R.string.widget_clock_edit_cities))
            }
        }
    }
}
