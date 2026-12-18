/*
 * This file is part of Breezy Weather.
 *
 * Breezy Weather is free software: you can redistribute it and/or modify it
 * under the terms of the GNU Lesser General Public License as published by the
 * Free Software Foundation, version 3 of the License.
 *
 * Breezy Weather is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY
 * or FITNESS FOR A PARTICULAR PURPOSE. See the GNU Lesser General Public
 * License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with Breezy Weather. If not, see <https://www.gnu.org/licenses/>.
 */

package org.breezyweather.sources.temperaturnu

import android.content.Context
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import breezyweather.domain.location.model.Location
import breezyweather.domain.source.SourceFeature
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.rx3.awaitFirstOrElse
import org.breezyweather.R
import org.breezyweather.common.source.PreferencesParametersSource
import org.breezyweather.ui.common.composables.AlertDialogNoPadding
import org.breezyweather.ui.settings.preference.composables.EditTextPreferenceView
import org.breezyweather.ui.settings.preference.composables.ListPreferenceView
import org.breezyweather.ui.settings.preference.composables.PreferenceView
import retrofit2.Retrofit
import java.time.Instant
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Named

class MeasuredTemperatureService @Inject constructor(
    @ApplicationContext context: Context,
    @Named("JsonClient") private val client: Retrofit.Builder,
) : PreferencesParametersSource {
    private val settings = MeasuredTemperatureStore(context)
    private val api = client
        .baseUrl(BASE_URL)
        .build()
        .create(TemperaturNuApi::class.java)

    override val id = MeasuredTemperatureStore.SOURCE_ID
    override val name = "Measured temperature"

    suspend fun update(location: Location, store: MeasuredTemperatureStore) {
        val parameters = location.parameters[id].orEmpty()
        val provider = parameters[MeasuredTemperatureStore.PROVIDER]
            ?: settings.getLegacyProvider()
            ?: MeasuredTemperatureStore.TEMPERATUR_NU
        if (provider == MeasuredTemperatureStore.HOME_ASSISTANT) {
            updateHomeAssistant(location, parameters, store)
            return
        }

        val stationId = parameters[MeasuredTemperatureStore.STATION_ID]
            ?.takeIf { it.isNotBlank() }
        val station = if (stationId != null) {
            getStation(stationId)
        } else {
            val nearest = getNearbyStations(location).firstOrNull()?.id
            nearest?.let { getStation(it) }
        }
        station?.let { measuredStation ->
            MeasuredTemperatureMapper.mapHistory(measuredStation, location)?.let { history ->
                store.saveHistory(location, history)
            }
        }
    }

    private suspend fun getStation(stationId: String): TemperaturNuStation? {
        return api.getStations(
            stationId = stationId,
            verbose = "1",
            data = "1",
            span = "1day"
        ).awaitFirstOrElse { TemperaturNuResponse() }.stations.firstOrNull {
            it.sensorType.equals("air", ignoreCase = true) &&
                it.active != 0 &&
                it.id != null &&
                (it.felmeddelande.isNullOrBlank() || it.felmeddelande.equals("Ok", ignoreCase = true))
        }
    }

    private suspend fun getNearbyStations(location: Location): List<TemperaturNuStation> {
        return api.getStations(
            latitude = location.latitude,
            longitude = location.longitude,
            number = 10,
            verbose = "1"
        ).awaitFirstOrElse { TemperaturNuResponse() }
            .stations
            .filter {
                it.sensorType.equals("air", ignoreCase = true) &&
                    it.id != null &&
                    (it.felmeddelande.isNullOrBlank() || it.felmeddelande.equals("Ok", ignoreCase = true))
            }
    }

    private suspend fun updateHomeAssistant(
        location: Location,
        parameters: Map<String, String>,
        store: MeasuredTemperatureStore,
    ) {
        val baseUrl = parameters[MeasuredTemperatureStore.HOME_ASSISTANT_URL]
            ?.trim()
            ?.trimEnd('/')
            ?.takeIf { it.isNotBlank() }
            ?.plus('/')
            ?: return
        val token = parameters[MeasuredTemperatureStore.HOME_ASSISTANT_TOKEN]
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: return
        val entityId = parameters[MeasuredTemperatureStore.HOME_ASSISTANT_ENTITY]
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: return
        val authorization = if (token.startsWith("Bearer ", ignoreCase = true)) token else "Bearer $token"
        val homeAssistantApi = client
            .baseUrl(baseUrl)
            .build()
            .create(HomeAssistantApi::class.java)
        val now = Instant.now()
        val current = homeAssistantApi.getState(entityId, authorization).awaitFirstOrElse {
            HomeAssistantState()
        }
        val states = homeAssistantApi.getHistory(
            startTime = now.minus(1, ChronoUnit.DAYS).toString(),
            entityId = entityId,
            endTime = now.toString(),
            authorization = authorization
        ).awaitFirstOrElse { emptyList() }.flatten()
        HomeAssistantMapper.mapHistory(entityId, current, states, location)?.let { history ->
            store.saveHistory(location, history)
        }
    }

    override fun hasPreferencesScreen(
        location: Location,
        features: List<SourceFeature>,
    ) = true

    @Composable
    override fun PerLocationPreferences(
        context: Context,
        location: Location,
        features: ImmutableList<SourceFeature>,
        onSave: (Map<String, String>) -> Unit,
    ) {
        var dialogOpen by remember { mutableStateOf(false) }
        val stations = remember { mutableStateListOf<TemperaturNuStation>() }
        var loading by remember { mutableStateOf(true) }
        val parameters = location.parameters[id].orEmpty()
        val provider = parameters[MeasuredTemperatureStore.PROVIDER]
            ?: settings.getLegacyProvider()
            ?: MeasuredTemperatureStore.TEMPERATUR_NU
        val selectedStationId = parameters[MeasuredTemperatureStore.STATION_ID].orEmpty()

        LaunchedEffect(provider, location.latitude, location.longitude) {
            loading = true
            stations.clear()
            if (provider == MeasuredTemperatureStore.TEMPERATUR_NU) {
                runCatching { stations.addAll(getNearbyStations(location)) }
            }
            loading = false
        }

        ListPreferenceView(
            titleId = R.string.settings_temperature_history_source,
            valueArrayId = R.array.measured_temperature_source_values,
            nameArrayId = R.array.measured_temperature_sources,
            selectedKey = provider,
            colors = ListItemDefaults.colors(
                containerColor = Color.Transparent
            ),
            onValueChanged = { onSave(mapOf(MeasuredTemperatureStore.PROVIDER to it)) }
        )

        if (provider == MeasuredTemperatureStore.HOME_ASSISTANT) {
            EditTextPreferenceView(
                title = stringResource(R.string.settings_temperature_history_home_assistant_url),
                summary = { context, value ->
                    value.ifBlank { context.getString(R.string.settings_temperature_history_not_configured) }
                },
                content = parameters[MeasuredTemperatureStore.HOME_ASSISTANT_URL].orEmpty(),
                placeholder = "https://homeassistant.local:8123/",
                keyboardType = KeyboardType.Uri,
                onValueChanged = { onSave(mapOf(MeasuredTemperatureStore.HOME_ASSISTANT_URL to it)) }
            )
            EditTextPreferenceView(
                title = stringResource(R.string.settings_temperature_history_home_assistant_token),
                summary = { _, value -> value.takeIf { it.isNotBlank() }?.let { "••••••" } },
                content = parameters[MeasuredTemperatureStore.HOME_ASSISTANT_TOKEN].orEmpty(),
                keyboardType = KeyboardType.Password,
                onValueChanged = { onSave(mapOf(MeasuredTemperatureStore.HOME_ASSISTANT_TOKEN to it)) }
            )
            EditTextPreferenceView(
                title = stringResource(R.string.settings_temperature_history_home_assistant_entity),
                summary = { context, value ->
                    value.ifBlank { context.getString(R.string.settings_temperature_history_not_configured) }
                },
                content = parameters[MeasuredTemperatureStore.HOME_ASSISTANT_ENTITY].orEmpty(),
                placeholder = "sensor.outdoor_temperature",
                onValueChanged = { onSave(mapOf(MeasuredTemperatureStore.HOME_ASSISTANT_ENTITY to it)) }
            )
        } else {
            PreferenceView(
                title = stringResource(R.string.settings_temperature_history_station),
                summary = if (selectedStationId.isEmpty()) {
                    stringResource(R.string.settings_temperature_history_nearest)
                } else {
                    stations.firstOrNull { it.id == selectedStationId }?.title ?: selectedStationId
                },
                colors = ListItemDefaults.colors(
                    containerColor = Color.Transparent
                ),
                onClick = { dialogOpen = true }
            )
        }

        if (dialogOpen) {
            AlertDialogNoPadding(
                onDismissRequest = { dialogOpen = false },
                title = {
                    Text(
                        text = stringResource(R.string.settings_temperature_history_station),
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.headlineSmall
                    )
                },
                text = {
                    LazyColumn(modifier = Modifier.fillMaxHeight()) {
                        item {
                            PreferenceView(
                                title = stringResource(R.string.settings_temperature_history_nearest),
                                summary = stringResource(R.string.settings_temperature_history_nearest_summary),
                                colors = ListItemDefaults.colors(
                                    containerColor = Color.Transparent
                                ),
                                onClick = { onSave(mapOf(MeasuredTemperatureStore.STATION_ID to "")) }
                            )
                        }
                        items(stations, key = { it.id!! }) { station ->
                            PreferenceView(
                                title = station.title ?: station.id!!,
                                summary = station.dist?.let {
                                    context.getString(R.string.settings_temperature_history_distance, it)
                                },
                                colors = ListItemDefaults.colors(
                                    containerColor = Color.Transparent
                                ),
                                onClick = {
                                    onSave(mapOf(MeasuredTemperatureStore.STATION_ID to station.id!!))
                                }
                            )
                        }
                        if (!loading && stations.isEmpty()) {
                            item {
                                Text(
                                    text = stringResource(R.string.settings_temperature_history_no_stations),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { dialogOpen = false }) {
                        Text(stringResource(R.string.action_close))
                    }
                }
            )
        }
    }

    companion object {
        private const val BASE_URL = "https://api.temperatur.nu/"
    }
}
