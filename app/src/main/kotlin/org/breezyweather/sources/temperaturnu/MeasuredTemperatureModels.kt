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

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName
import kotlinx.serialization.json.JsonObject

@Serializable
data class TemperaturNuResponse(
    val stations: List<TemperaturNuStation> = emptyList(),
)

@Serializable
data class TemperaturNuStation(
    val title: String? = null,
    val id: String? = null,
    val temp: String? = null,
    val lastUpdate: String? = null,
    val sensorType: String? = null,
    val url: String? = null,
    val dist: String? = null,
    val active: Int? = null,
    val felmeddelande: String? = null,
    val data: List<TemperaturNuData>? = null,
)

@Serializable
data class HomeAssistantState(
    val state: String? = null,
    val attributes: JsonObject = JsonObject(emptyMap()),
    @kotlinx.serialization.SerialName("last_changed") val lastChanged: String? = null,
    @kotlinx.serialization.SerialName("last_updated") val lastUpdated: String? = null,
)

@Serializable
data class TemperaturNuData(
    @SerialName("datetime") val dateTime: String? = null,
    val temperatur: String? = null,
)

@Serializable
data class MeasuredTemperatureHistory(
    val sourceId: String = MeasuredTemperatureStore.SOURCE_ID,
    val sourceName: String = "Temperatur.nu",
    val stationId: String,
    val stationTitle: String,
    val stationUrl: String? = null,
    val distanceKm: Double? = null,
    val stationLastUpdate: String? = null,
    val points: List<MeasuredTemperaturePoint> = emptyList(),
)

@Serializable
data class MeasuredTemperaturePoint(
    val timestamp: Long,
    val temperatureCelsius: Double,
)
