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

package org.breezyweather.ui.main.adapters.trend.temperaturnu

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import breezyweather.domain.location.model.Location
import org.breezyweather.R
import org.breezyweather.common.activities.BreezyActivity
import org.breezyweather.common.extensions.formatMeasure
import org.breezyweather.common.extensions.getHour
import org.breezyweather.common.extensions.getFormattedTime
import org.breezyweather.common.extensions.getThemeColor
import org.breezyweather.common.extensions.is12Hour
import org.breezyweather.sources.temperaturnu.MeasuredTemperatureHistory
import org.breezyweather.sources.temperaturnu.MeasuredTemperaturePoint
import org.breezyweather.ui.common.widgets.trend.TrendRecyclerView
import org.breezyweather.ui.common.widgets.trend.TrendRecyclerViewAdapter
import org.breezyweather.ui.common.widgets.trend.chart.PolylineAndHistogramView
import org.breezyweather.ui.common.widgets.trend.item.HourlyTrendItemView
import org.breezyweather.ui.theme.ThemeManager
import org.breezyweather.ui.theme.weatherView.WeatherViewController
import org.breezyweather.unit.formatting.UnitWidth
import org.breezyweather.unit.temperature.Temperature.Companion.celsius
import org.breezyweather.domain.settings.SettingsManager
import java.util.Date
import kotlin.math.max

class MeasuredTemperatureTrendAdapter(
    private val activity: BreezyActivity,
    location: Location,
    private val history: MeasuredTemperatureHistory,
) : TrendRecyclerViewAdapter<MeasuredTemperatureTrendAdapter.ViewHolder>(location) {
    private val points = history.points
    private val temperatures = buildTemperatureArray(points)
    private val highest = max(points.maxOfOrNull { it.temperatureCelsius } ?: 0.0, 1.0).toFloat()
    private val lowest = minOf(points.minOfOrNull { it.temperatureCelsius } ?: 0.0, -1.0).toFloat()
    private val temperatureUnit = SettingsManager.getInstance(activity).getTemperatureUnit(activity)

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val item: HourlyTrendItemView = itemView.findViewById(R.id.item_trend_hourly)
        private val chart = PolylineAndHistogramView(itemView.context)

        init {
            item.chartItemView = chart
        }

        fun bind(position: Int) {
            val point = points[position]
            val temp = point.temperatureCelsius.celsius
            item.setHourText(
                if (position == points.lastIndex) {
                    Date(point.timestamp).getFormattedTime(location, activity, activity.is12Hour)
                } else {
                    Date(point.timestamp).getHour(location, activity)
                }
            )
            val lightTheme = ThemeManager.isLightTheme(itemView.context, location)
            item.setTextColor(
                itemView.context.getThemeColor(
                    if (position == points.lastIndex) R.attr.colorTitleText else R.attr.colorBodyText
                )
            )
            chart.setData(
                buildTemperatureArrayForItem(temperatures, position),
                null,
                temp.formatMeasure(
                    activity,
                    temperatureUnit,
                    valueWidth = UnitWidth.SHORT,
                    unitWidth = UnitWidth.NARROW
                ),
                null,
                highest,
                lowest,
                null,
                null,
                100f,
                0f
            )
            val themeColors = ThemeManager
                .getInstance(itemView.context)
                .weatherThemeDelegate
                .getThemeColors(
                    itemView.context,
                    WeatherViewController.getWeatherKind(location),
                    WeatherViewController.isDaylight(location)
                )
            chart.setLineColors(
                themeColors[if (lightTheme) 1 else 2],
                themeColors[2],
                activity.getThemeColor(com.google.android.material.R.attr.colorOutline)
            )
            chart.setShadowColors(themeColors[if (lightTheme) 1 else 2], themeColors[2], lightTheme)
            chart.setTextColors(
                activity.getThemeColor(R.attr.colorTitleText),
                activity.getThemeColor(R.attr.colorBodyText),
                activity.getThemeColor(R.attr.colorPrecipitationProbability)
            )
            chart.setHistogramAlpha(if (lightTheme) 0.2f else 0.5f)
            item.contentDescription = activity.getString(R.string.measured_temperature) + ": " +
                temp.formatMeasure(activity, temperatureUnit, unitWidth = UnitWidth.LONG)
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return ViewHolder(LayoutInflater.from(parent.context).inflate(R.layout.item_trend_hourly, parent, false))
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(position)
    }

    override fun getItemCount() = points.size

    fun bindBackgroundForHost(host: TrendRecyclerView) {
        host.setData(emptyList(), highest, lowest)
    }

    private fun buildTemperatureArray(points: List<MeasuredTemperaturePoint>): Array<Float?> {
        val result = arrayOfNulls<Float>(max(0, points.size * 2 - 1))
        points.forEachIndexed { index, point ->
            result[index * 2] = point.temperatureCelsius.toFloat()
        }
        for (i in 1 until result.size step 2) {
            if (result[i - 1] != null && result[i + 1] != null) {
                result[i] = (result[i - 1]!! + result[i + 1]!!) * 0.5f
            }
        }
        return result
    }

    private fun buildTemperatureArrayForItem(
        temperatures: Array<Float?>,
        position: Int,
    ): Array<Float?> = arrayOf(
        temperatures.getOrNull(2 * position - 1),
        temperatures.getOrNull(2 * position),
        temperatures.getOrNull(2 * position + 1)
    )
}
