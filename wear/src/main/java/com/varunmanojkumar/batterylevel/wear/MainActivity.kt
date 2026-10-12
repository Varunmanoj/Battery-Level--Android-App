package com.varunmanojkumar.batterylevel.wear

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.CircularProgressIndicatorDefaults
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ProgressIndicatorDefaults
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.dynamicColorScheme
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import androidx.wear.compose.ui.tooling.preview.WearPreviewFontScales

class MainActivity : ComponentActivity() {
    private var batteryState by mutableStateOf(WearBatteryState())
    private var receiverRegistered = false

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            batteryState = if (intent.action == Intent.ACTION_BATTERY_CHANGED) {
                WearBatteryStateReader.fromIntent(intent)
            } else {
                WearBatteryStateReader.read(context)
            }
            BatteryTileService.requestUpdate(context)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        batteryState = WearBatteryStateReader.read(this)
        setContent {
            BatteryWearTheme {
                AppScaffold {
                    ScreenScaffold(contentPadding = PaddingValues(10.dp)) { contentPadding ->
                        BatteryScreen(
                            state = batteryState,
                            modifier = Modifier.padding(contentPadding),
                        )
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (!receiverRegistered) {
            ContextCompat.registerReceiver(
                this,
                batteryReceiver,
                IntentFilter().apply {
                    addAction(Intent.ACTION_BATTERY_CHANGED)
                    addAction(Intent.ACTION_POWER_CONNECTED)
                    addAction(Intent.ACTION_POWER_DISCONNECTED)
                },
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            receiverRegistered = true
        }
        batteryState = WearBatteryStateReader.read(this)
    }

    override fun onResume() {
        super.onResume()
        batteryState = WearBatteryStateReader.read(this)
    }

    override fun onStop() {
        if (receiverRegistered) {
            unregisterReceiver(batteryReceiver)
            receiverRegistered = false
        }
        super.onStop()
    }
}

@Composable
private fun BatteryScreen(
    state: WearBatteryState,
    modifier: Modifier = Modifier,
) {
    val status = when {
        state.level == null -> stringResource(R.string.battery_unavailable)
        state.isCharging -> stringResource(R.string.charging)
        else -> stringResource(R.string.not_charging)
    }
    val announcement = state.level?.let {
        stringResource(R.string.battery_status_description, it, status)
    } ?: stringResource(R.string.battery_unavailable_description)
    val levelColor = when {
        state.level == null -> MaterialTheme.colorScheme.outline
        state.level <= 15 -> MaterialTheme.colorScheme.error
        state.level <= 50 -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.primary
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clearAndSetSemantics { contentDescription = announcement },
        contentAlignment = Alignment.Center,
    ) {
        val horizontalContentPadding = maxWidth * 0.16f

        CircularProgressIndicator(
            progress = { (state.level ?: 0) / 100f },
            modifier = Modifier
                .fillMaxSize()
                .padding(CircularProgressIndicatorDefaults.FullScreenPadding),
            startAngle = 120f,
            endAngle = 60f,
            colors = ProgressIndicatorDefaults.colors(
                indicatorColor = levelColor,
                trackColor = MaterialTheme.colorScheme.surfaceContainer,
            ),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalContentPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = stringResource(R.string.watch_battery),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    text = state.level?.let { stringResource(R.string.battery_percentage, it) }
                        ?: stringResource(R.string.battery_percentage_unavailable),
                    modifier = Modifier.fillMaxSize(),
                    style = TextStyle(
                        color = MaterialTheme.colorScheme.onBackground,
                        fontFamily = BatteryNumberFont,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    ),
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(
                        minFontSize = 48.sp,
                        maxFontSize = 96.sp,
                        stepSize = 2.sp,
                    ),
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                if (state.isCharging && state.level != null) {
                    Icon(
                        painter = painterResource(R.drawable.symbol_bolt),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = levelColor,
                    )
                    Spacer(Modifier.size(4.dp))
                }
                Text(
                    text = status,
                    color = if (state.level == null) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onBackground
                    },
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private val BatteryNumberFont = FontFamily(
    Font(R.font.roboto_condensed_variable, weight = FontWeight.Bold),
)

@Composable
private fun BatteryWearTheme(content: @Composable () -> Unit) {
    val systemColorScheme = dynamicColorScheme(LocalContext.current)
    MaterialTheme(
        colorScheme = systemColorScheme ?: ColorScheme(),
        content = content,
    )
}

@WearPreviewDevices
@WearPreviewFontScales
@Composable
private fun BatteryScreenPreview() {
    BatteryWearTheme {
        AppScaffold {
            ScreenScaffold(contentPadding = PaddingValues(10.dp)) { contentPadding ->
                BatteryScreen(
                    state = WearBatteryState(level = 72, isCharging = true),
                    modifier = Modifier.padding(contentPadding),
                )
            }
        }
    }
}
