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

import breezyweather.domain.location.model.Location
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import java.time.OffsetDateTime
import java.util.Calendar

object HomeAssistantMapper {
    fun mapHistory(
        entityId: String,
        current: HomeAssistantState,
        history: List<HomeAssistantState>,
        location: Location,
    ): MeasuredTemperatureHistory? {
        val states = (history + current).distinctBy { it.lastUpdated ?: it.lastChanged }
        val unit = current.attributes["unit_of_measurement"]?.jsonPrimitive?.contentOrNull
        val points = states.mapNotNull { state ->
            val timestamp = parseTimestamp(state.lastUpdated ?: state.lastChanged) ?: return@mapNotNull null
            state.state?.toDoubleOrNull()?.let { temperature ->
                MeasuredTemperaturePoint(timestamp, if (unit == "°F" || unit == "F") {
                    (temperature - 32.0) * 5.0 / 9.0
                } else {
                    temperature
                })
            }
        }.groupBy { it.timestamp.toHour(location) }
            .map { (timestamp, hourlyPoints) ->
                MeasuredTemperaturePoint(timestamp, hourlyPoints.map { it.temperatureCelsius }.average())
            }
            .sortedBy { it.timestamp }
            .takeLast(24)

        if (points.isEmpty()) return null
        val title = current.attributes["friendly_name"]?.toString()
            ?.trim('"')
            ?.takeUnless { it.isBlank() }
            ?: entityId
        return MeasuredTemperatureHistory(
            sourceId = MeasuredTemperatureStore.HOME_ASSISTANT,
            sourceName = "Home Assistant",
            stationId = entityId,
            stationTitle = title,
            points = points
        )
    }

    fun parseTimestamp(value: String?): Long? = value?.let {
        runCatching { OffsetDateTime.parse(it).toInstant().toEpochMilli() }.getOrNull()
            ?: runCatching { java.time.Instant.parse(it).toEpochMilli() }.getOrNull()
    }

    private fun Long.toHour(location: Location): Long {
        return Calendar.getInstance(location.timeZone).apply {
            timeInMillis = this@toHour
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
}
