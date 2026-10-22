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

package org.breezyweather.sources.smhi.json

import kotlinx.serialization.Serializable
import org.breezyweather.common.serializer.DateSerializer
import java.util.Date

@Serializable
data class SmhiWarning(
    val id: Int,
    val event: SmhiWarningText? = null,
    val descriptions: List<SmhiWarningDescription> = emptyList(),
    val warningAreas: List<SmhiWarningArea> = emptyList(),
)

@Serializable
data class SmhiWarningArea(
    val id: Int,
    @Serializable(DateSerializer::class) val approximateStart: Date? = null,
    @Serializable(DateSerializer::class) val approximateEnd: Date? = null,
    val areaName: SmhiWarningText? = null,
    val warningLevel: SmhiWarningText? = null,
    val eventDescription: SmhiWarningText? = null,
    val affectedAreas: List<SmhiWarningText> = emptyList(),
    val descriptions: List<SmhiWarningDescription> = emptyList(),
)

@Serializable
data class SmhiWarningDescription(
    val title: SmhiWarningText? = null,
    val text: SmhiWarningText? = null,
)

@Serializable
data class SmhiWarningText(
    val sv: String? = null,
    val en: String? = null,
    val code: String? = null,
)
