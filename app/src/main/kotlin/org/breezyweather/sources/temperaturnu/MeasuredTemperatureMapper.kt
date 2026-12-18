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
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object MeasuredTemperatureMapper {
    fun mapHistory(
        station: TemperaturNuStation,
        location: Location,
    ): MeasuredTemperatureHistory? {
        val stationId = station.id ?: return null
        val rawPoints = station.data.orEmpty()
            .mapNotNull { rawData ->
                val timestamp = parseTimestamp(rawData.dateTime, location.timeZone) ?: return@mapNotNull null
                val temperature = rawData.temperatur
                    ?.replace(',', '.')
                    ?.toDoubleOrNull()
                    ?: return@mapNotNull null
                MeasuredTemperaturePoint(timestamp, temperature)
            }
        val latestTimestamp = rawPoints.maxOfOrNull { it.timestamp }
        val points = rawPoints
            .groupBy { it.timestamp.toHour(location.timeZone) }
            .map { (timestamp, hourlyPoints) ->
                MeasuredTemperaturePoint(
                    if (timestamp == latestTimestamp?.toHour(location.timeZone)) {
                        latestTimestamp
                    } else {
                        timestamp
                    },
                    hourlyPoints.map { it.temperatureCelsius }.average()
                )
            }
            .sortedBy { it.timestamp }

        val completePoints = if (points.isEmpty()) {
            val temperature = station.temp?.replace(',', '.')?.toDoubleOrNull()
            val timestamp = station.lastUpdate?.let { value ->
                parseTimestamp(value, location.timeZone)
            }
            if (temperature != null && timestamp != null) {
                listOf(MeasuredTemperaturePoint(timestamp, temperature))
            } else {
                emptyList()
            }
        } else {
            points
        }

        return MeasuredTemperatureHistory(
            stationId = stationId,
            stationTitle = station.title ?: stationId,
            stationUrl = station.url,
            distanceKm = station.dist?.replace(',', '.')?.toDoubleOrNull(),
            stationLastUpdate = station.lastUpdate,
            points = completePoints.takeLast(24)
        )
    }

    fun parseTimestamp(value: String?, timeZone: TimeZone): Long? {
        if (value.isNullOrBlank()) return null
        return listOf("yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd HH:mm")
            .firstNotNullOfOrNull { pattern ->
                runCatching {
                    SimpleDateFormat(pattern, Locale.US).apply {
                        isLenient = false
                        this.timeZone = timeZone
                    }.parse(value)?.time
                }.getOrNull()
            }
    }

    private fun Long.toHour(timeZone: TimeZone): Long {
        return Calendar.getInstance(timeZone).apply {
            timeInMillis = this@toHour
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
}
