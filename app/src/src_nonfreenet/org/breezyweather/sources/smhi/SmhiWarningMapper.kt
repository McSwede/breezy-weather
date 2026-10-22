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

package org.breezyweather.sources.smhi

import breezyweather.domain.location.model.Location
import breezyweather.domain.weather.model.Alert
import breezyweather.domain.weather.reference.AlertSeverity
import org.breezyweather.sources.smhi.json.SmhiWarning
import org.breezyweather.sources.smhi.json.SmhiWarningArea
import java.util.Locale

internal object SmhiWarningMapper {
    fun getAlerts(
        location: Location,
        warnings: List<SmhiWarning>,
    ): List<Alert>? {
        val alerts = warnings.flatMap { warning ->
            warning.warningAreas
                .filter { it.matchesLocation(location) }
                .map { area ->
                    val severity = getSeverity(area.warningLevel?.code)
                    Alert(
                        alertId = "${warning.id}-${area.id}",
                        startDate = area.approximateStart,
                        endDate = area.approximateEnd,
                        headline = area.eventDescription?.sv ?: warning.event?.sv,
                        description = getDescription(warning, area),
                        source = "SMHI",
                        severity = severity,
                        color = Alert.colorFromSeverity(severity)
                    )
                }
        }
        return alerts.takeIf { it.isNotEmpty() }
    }

    private fun SmhiWarningArea.matchesLocation(location: Location): Boolean {
        val locationCounty = areaAliases(location.admin1)
        val locationMunicipality = areaAliases(location.admin2)
        val areas = listOfNotNull(areaName?.sv) + affectedAreas.mapNotNull { it.sv }
        val countyAreas = areas.filter(::isCountyArea)
        val municipalityAreas = areas.filterNot(::isCountyArea)

        if (locationMunicipality.isNotEmpty() && municipalityAreas.isNotEmpty()) {
            return municipalityAreas.any { areaAliases(it).any(locationMunicipality::contains) }
        }

        return locationCounty.isNotEmpty() &&
            countyAreas.any { areaAliases(it).any(locationCounty::contains) }
    }

    private fun getDescription(warning: SmhiWarning, area: SmhiWarningArea): String? {
        return (area.descriptions.ifEmpty { warning.descriptions })
            .mapNotNull { it.text?.sv ?: it.text?.en }
            .joinToString("\n\n")
            .takeIf { it.isNotEmpty() }
    }

    private fun getSeverity(code: String?): AlertSeverity {
        return when (code?.uppercase(Locale.ROOT)) {
            "RED" -> AlertSeverity.EXTREME
            "ORANGE" -> AlertSeverity.SEVERE
            "YELLOW" -> AlertSeverity.MODERATE
            "MESSAGE" -> AlertSeverity.MINOR
            else -> AlertSeverity.UNKNOWN
        }
    }

    private fun areaAliases(value: String?): Set<String> {
        val area = value
            ?.lowercase(Locale.ROOT)
            ?.replace(Regex("\\s+(län|county|kommun|municipality)$"), "")
            ?.replace(Regex("[^\\p{L}\\p{N}]"), "")
            ?.takeIf { it.isNotEmpty() }
            ?: return emptySet()

        return setOf(area, area.removeSuffix("s"))
    }

    private fun isCountyArea(value: String): Boolean {
        return value.trim().endsWith("län", ignoreCase = true) ||
            value.trim().endsWith("county", ignoreCase = true)
    }
}
