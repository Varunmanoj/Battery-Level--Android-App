package com.varunmanojkumar.batterylevel.wear

import android.content.ComponentName
import android.content.Context
import androidx.wear.protolayout.ActionBuilders.launchAction
import androidx.wear.protolayout.ResourceBuilders
import androidx.wear.protolayout.TimelineBuilders.Timeline
import androidx.wear.protolayout.material3.Typography
import androidx.wear.protolayout.material3.materialScope
import androidx.wear.protolayout.material3.primaryLayout
import androidx.wear.protolayout.material3.text
import androidx.wear.protolayout.modifiers.clickable
import androidx.wear.protolayout.types.layoutString
import androidx.wear.tiles.RequestBuilders
import androidx.wear.tiles.TileBuilders.Tile
import androidx.wear.tiles.TileService
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.Futures

class BatteryTileService : TileService() {
    override fun onTileRequest(
        requestParams: RequestBuilders.TileRequest,
    ): ListenableFuture<Tile> {
        val state = WearBatteryStateReader.read(this)
        val status = when {
            state.level == null -> getString(R.string.battery_unavailable)
            state.isCharging -> getString(R.string.charging)
            else -> getString(R.string.not_charging)
        }
        val percentage = state.level?.let { getString(R.string.battery_percentage, it) }
            ?: getString(R.string.battery_percentage_unavailable)
        val openApp = clickable(
            action = launchAction(ComponentName(this, MainActivity::class.java)),
            id = "open-battery-app",
        )

        val layout = materialScope(
            context = this,
            deviceConfiguration = requestParams.deviceConfiguration,
        ) {
            primaryLayout(
                titleSlot = {
                    text(
                        text = getString(R.string.watch_battery).layoutString,
                        typography = Typography.TITLE_SMALL,
                    )
                },
                mainSlot = {
                    text(
                        text = percentage.layoutString,
                        typography = Typography.DISPLAY_LARGE,
                    )
                },
                bottomSlot = {
                    text(
                        text = status.layoutString,
                        typography = Typography.LABEL_LARGE,
                    )
                },
                onClick = openApp,
            )
        }

        return Futures.immediateFuture(
            Tile.Builder()
                .setResourcesVersion(RESOURCES_VERSION)
                .setFreshnessIntervalMillis(FRESHNESS_INTERVAL_MILLIS)
                .setTileTimeline(Timeline.fromLayoutElement(layout))
                .build(),
        )
    }

    override fun onTileResourcesRequest(
        requestParams: RequestBuilders.ResourcesRequest,
    ): ListenableFuture<ResourceBuilders.Resources> = Futures.immediateFuture(
        ResourceBuilders.Resources.Builder()
            .setVersion(RESOURCES_VERSION)
            .build(),
    )

    companion object {
        private const val RESOURCES_VERSION = "1"
        private const val FRESHNESS_INTERVAL_MILLIS = 60_000L

        fun requestUpdate(context: Context) {
            getUpdater(context).requestUpdate(BatteryTileService::class.java)
        }
    }
}
