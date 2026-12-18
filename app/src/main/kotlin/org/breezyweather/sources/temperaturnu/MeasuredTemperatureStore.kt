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
import breezyweather.domain.location.model.Location
import kotlinx.serialization.json.Json
import org.breezyweather.domain.settings.SourceConfigStore

class MeasuredTemperatureStore(context: Context) {
    private val config = SourceConfigStore(context, SOURCE_ID)
    private val json = Json { ignoreUnknownKeys = true }

    fun getHistory(location: Location): MeasuredTemperatureHistory? {
        return config.getString(historyKey(location), null)?.let {
            runCatching { json.decodeFromString<MeasuredTemperatureHistory>(it) }.getOrNull()
        }
    }

    fun saveHistory(location: Location, history: MeasuredTemperatureHistory) {
        config.edit()
            .putString(historyKey(location), json.encodeToString(history))
            .apply()
    }

    // Preserve the old global setting for locations that have no provider yet.
    fun getLegacyProvider(): String? = config.getString(PROVIDER, null)

    private fun historyKey(location: Location): String {
        return "history_${location.formattedId}"
    }

    companion object {
        const val SOURCE_ID = "temperaturnu"
        const val STATION_ID = "stationId"
        const val PROVIDER = "provider"
        const val TEMPERATUR_NU = "temperatur.nu"
        const val HOME_ASSISTANT = "home_assistant"
        const val HOME_ASSISTANT_URL = "homeAssistantUrl"
        const val HOME_ASSISTANT_TOKEN = "homeAssistantToken"
        const val HOME_ASSISTANT_ENTITY = "homeAssistantEntity"
    }
}
