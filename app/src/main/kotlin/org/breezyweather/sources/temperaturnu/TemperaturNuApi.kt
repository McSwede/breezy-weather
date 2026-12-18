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

import io.reactivex.rxjava3.core.Observable
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Path
import retrofit2.http.Query

interface TemperaturNuApi {
    @GET("tnu_1.20.php")
    fun getStations(
        @Query("p") stationId: String? = null,
        @Query("lat") latitude: Double? = null,
        @Query("lon") longitude: Double? = null,
        @Query("num") number: Int? = null,
        @Query("sensor_type") sensorType: String = "air",
        @Query("verbose") verbose: String? = "",
        @Query("data") data: String? = null,
        @Query("span") span: String? = null,
        @Query("cli") client: String = "breezy_weather",
    ): Observable<TemperaturNuResponse>
}

interface HomeAssistantApi {
    @GET("api/states/{entityId}")
    fun getState(
        @Path("entityId", encoded = true) entityId: String,
        @Header("Authorization") authorization: String,
    ): Observable<HomeAssistantState>

    @GET("api/history/period/{startTime}")
    fun getHistory(
        @Path("startTime", encoded = true) startTime: String,
        @Query("filter_entity_id") entityId: String,
        @Query("end_time") endTime: String,
        @Header("Authorization") authorization: String,
    ): Observable<List<List<HomeAssistantState>>>
}
