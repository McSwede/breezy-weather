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

package org.breezyweather.ui.main.adapters.main.holder

import android.content.Intent
import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import breezyweather.domain.location.model.Location
import org.breezyweather.R
import org.breezyweather.common.activities.BreezyActivity
import org.breezyweather.common.extensions.getThemeColor
import org.breezyweather.domain.settings.SettingsManager
import org.breezyweather.sources.temperaturnu.MeasuredTemperatureStore
import org.breezyweather.ui.common.widgets.trend.TrendLayoutManager
import org.breezyweather.ui.common.widgets.trend.TrendRecyclerView
import org.breezyweather.ui.main.adapters.trend.temperaturnu.MeasuredTemperatureTrendAdapter
import org.breezyweather.ui.main.widgets.TrendRecyclerViewScrollBar
import org.breezyweather.ui.theme.ThemeManager
import org.breezyweather.ui.theme.resource.providers.ResourceProvider

class MeasuredTemperatureViewHolder(parent: ViewGroup) : AbstractMainCardViewHolder(
    LayoutInflater.from(parent.context).inflate(R.layout.container_main_measured_temperature_card, parent, false)
) {
    private val subtitle: TextView = itemView.findViewById(R.id.measured_temperature_block_subtitle)
    private val trendRecyclerView: TrendRecyclerView =
        itemView.findViewById(R.id.measured_temperature_block_trendRecyclerView)
    private val scrollBar = TrendRecyclerViewScrollBar()

    init {
        trendRecyclerView.setHasFixedSize(true)
        trendRecyclerView.addItemDecoration(scrollBar)
    }

    override fun onBindView(
        activity: BreezyActivity,
        location: Location,
        provider: ResourceProvider,
        listAnimationEnabled: Boolean,
        itemAnimationEnabled: Boolean,
    ) {
        super.onBindView(activity, location, provider, listAnimationEnabled, itemAnimationEnabled)

        val history = MeasuredTemperatureStore(context).getHistory(location) ?: return
        subtitle.text = buildString {
            append(history.stationTitle)
            history.distanceKm?.let {
                append(" · ")
                append(activity.getString(R.string.settings_temperature_history_distance, it.toString()))
            }
        }
        subtitle.visibility = View.VISIBLE
        history.stationUrl?.let { url ->
            subtitle.setOnClickListener {
                it.context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            }
        } ?: subtitle.setOnClickListener(null)

        val trendAdapter = MeasuredTemperatureTrendAdapter(activity, location, history)
        trendRecyclerView.layoutManager = TrendLayoutManager(context)
        trendRecyclerView.setLineColor(
            context.getThemeColor(com.google.android.material.R.attr.colorOutline)
        )
        trendRecyclerView.setTextColor(
            ContextCompat.getColor(
                context,
                if (ThemeManager.isLightTheme(context, location)) R.color.colorTextGrey else R.color.colorTextGrey2nd
            )
        )
        trendRecyclerView.adapter = trendAdapter
        trendRecyclerView.post {
            if (history.points.isEmpty()) return@post
            val layoutManager = trendRecyclerView.layoutManager as? LinearLayoutManager ?: return@post
            val itemWidth = context.resources.getDimensionPixelSize(R.dimen.trend_item_width)
            layoutManager.scrollToPositionWithOffset(
                history.points.lastIndex,
                (trendRecyclerView.width - itemWidth).coerceAtLeast(0)
            )
        }
        trendRecyclerView.setKeyLineVisibility(
            SettingsManager.getInstance(context).isTrendHorizontalLinesEnabled
        )
        scrollBar.resetColor(activity)
    }
}
