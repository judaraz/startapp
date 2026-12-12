package com.startio.adstudio.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.RotateLeft
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.startio.adstudio.R
import com.startio.adstudio.domain.UserAgentParser
import com.startio.adstudio.model.CcpaOption
import com.startio.adstudio.model.FullscreenFormat
import com.startio.adstudio.model.RequestStatus
import com.startio.adstudio.ui.StartIoUiState
import com.startio.adstudio.ui.StartIoViewModel
import com.startio.adstudio.ui.components.DeviceSimulatorCard
import com.startio.adstudio.ui.theme.JetBrainsMonoFamily
import com.startio.adstudio.ui.theme.LocalExtendedColors

@Composable
fun SimulatorScreen(
    uiState: StartIoUiState,
    viewModel: StartIoViewModel,
    onNavigateToLogs: () -> Unit,
    onNavigateToCode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        val isWide = maxWidth >= 880.dp

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 1280.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            ConfigurationCard(uiState = uiState, viewModel = viewModel)
                            MetricsStrip(uiState = uiState, isWide = true)
                        }
                        DeviceSimulatorCard(
                            appId = uiState.config.appId,
                            isInitialized = uiState.isInitialized,
                            placementReloadKey = uiState.placementReloadKey,
                            bannerUserAgent = uiState.bannerUserAgent,
                            mrecUserAgent = uiState.mrecUserAgent,
                            coverUserAgent = uiState.coverUserAgent,
                            liveNativeAd = uiState.liveNativeAd,
                            isLoadingNativeAd = uiState.isLoadingNativeAd,
                            autoNextMode = uiState.autoNextMode,
                            autoCycleEnabled = uiState.autoCycleEnabled,
                            rewardCoins = uiState.rewardCoins,
                            lastSdkCallback = uiState.lastSdkCallback,
                            onQuickInitialize = { viewModel.initializeSdk(it) },
                            onTriggerInterstitial = { act -> viewModel.triggerFullscreenFormat(act ?: activity, FullscreenFormat.INTERSTITIAL) },
                            onTriggerRewarded = { act -> viewModel.triggerFullscreenFormat(act ?: activity, FullscreenFormat.REWARDED_VIDEO) },
                            onTriggerAuto = { act -> viewModel.triggerAuto(act ?: activity) },
                            onTriggerSplash = { act -> viewModel.triggerFullscreenFormat(act ?: activity, FullscreenFormat.SPLASH) },
                            onTriggerExit = { act -> viewModel.triggerFullscreenFormat(act ?: activity, FullscreenFormat.EXIT) },
                            onReloadAutoPlacements = { viewModel.loadAutomaticPlacements() },
                            onToggleAutoCycle = { act -> viewModel.toggleAutoCycle(act ?: activity) },
                            onSdkViewAdEvent = { format, ua, filled, startMs, err ->
                                viewModel.onSdkViewAdEvent(format, ua, filled, startTimeMs = startMs, errorReason = err)
                            },
                            modifier = Modifier.widthIn(max = 410.dp)
                        )
                    }
                } else {
                    ConfigurationCard(uiState = uiState, viewModel = viewModel)
                    MetricsStrip(uiState = uiState, isWide = false)
                    DeviceSimulatorCard(
                        appId = uiState.config.appId,
                        isInitialized = uiState.isInitialized,
                        placementReloadKey = uiState.placementReloadKey,
                        bannerUserAgent = uiState.bannerUserAgent,
                        mrecUserAgent = uiState.mrecUserAgent,
                        coverUserAgent = uiState.coverUserAgent,
                        liveNativeAd = uiState.liveNativeAd,
                        isLoadingNativeAd = uiState.isLoadingNativeAd,
                        autoNextMode = uiState.autoNextMode,
                        autoCycleEnabled = uiState.autoCycleEnabled,
                        rewardCoins = uiState.rewardCoins,
                        lastSdkCallback = uiState.lastSdkCallback,
                        onQuickInitialize = { viewModel.initializeSdk(it) },
                        onTriggerInterstitial = { act -> viewModel.triggerFullscreenFormat(act ?: activity, FullscreenFormat.INTERSTITIAL) },
                        onTriggerRewarded = { act -> viewModel.triggerFullscreenFormat(act ?: activity, FullscreenFormat.REWARDED_VIDEO) },
                        onTriggerAuto = { act -> viewModel.triggerAuto(act ?: activity) },
                        onTriggerSplash = { act -> viewModel.triggerFullscreenFormat(act ?: activity, FullscreenFormat.SPLASH) },
                        onTriggerExit = { act -> viewModel.triggerFullscreenFormat(act ?: activity, FullscreenFormat.EXIT) },
                        onReloadAutoPlacements = { viewModel.loadAutomaticPlacements() },
                        onToggleAutoCycle = { act -> viewModel.toggleAutoCycle(act ?: activity) },
                        onSdkViewAdEvent = { format, ua, filled, startMs, err ->
                            viewModel.onSdkViewAdEvent(format, ua, filled, startTimeMs = startMs, errorReason = err)
                        }
                    )
                }

                // Recent Outgoing Requests Summary
                RecentRequestsSummaryCard(
                    uiState = uiState,
                    onNavigateToLogs = onNavigateToLogs,
                    onNavigateToCode = onNavigateToCode
                )
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConfigurationCard(
    uiState: StartIoUiState,
    viewModel: StartIoViewModel
) {
    val extendedColors = LocalExtendedColors.current
    val config = uiState.config

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Android Start.io SDK 5.3.1 & User-Agent Rotation",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Enter your Start.io App ID to auto-load Banner, MRec, Native, and Cover placements, then test Interstitial, Rewarded Video, and alternating Auto rotation.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                if (uiState.isInitialized) {
                    OutlinedButton(
                        onClick = { viewModel.resetSession() },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("reset_session_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.RotateLeft,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.action_reset_session), style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // App ID Field
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Start.io App ID",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.action_use_demo_id),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clickable { viewModel.useDemoAndInitialize() }
                            .padding(vertical = 6.dp, horizontal = 4.dp)
                            .testTag("demo_app_id_button")
                    )
                }

                OutlinedTextField(
                    value = config.appId,
                    onValueChange = { viewModel.updateAppId(it) },
                    placeholder = {
                        Text(
                            text = "Enter your Start.io App ID (e.g. 204891734)",
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.bodySmall
                        )
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("startio_app_id_input")
                )

                Button(
                    onClick = { viewModel.initializeSdk() },
                    enabled = config.appId.isNotBlank(),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("initialize_sdk_button")
                ) {
                    Text(
                        text = if (uiState.isInitialized) {
                            stringResource(R.string.action_reload_sdk)
                        } else {
                            stringResource(R.string.action_initialize_sdk)
                        }
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // User-Agent Rotation Pool
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "User-Agent Rotation Pool",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Separate multiple User-Agents with commas. Parentheses like (KHTML, like Gecko) stay intact.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = { viewModel.loadDefaultUserAgents() },
                            modifier = Modifier.testTag("load_presets_button")
                        ) {
                            Text(stringResource(R.string.action_load_presets), style = MaterialTheme.typography.labelMedium)
                        }
                        TextButton(
                            onClick = { viewModel.clearUserAgents() },
                            modifier = Modifier.testTag("clear_presets_button")
                        ) {
                            Text(
                                text = stringResource(R.string.action_clear),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = config.userAgentsRaw,
                    onValueChange = { viewModel.updateUserAgentsRaw(it) },
                    placeholder = {
                        Text(
                            text = "Mozilla/5.0 (Linux; Android 15; Pixel 9 Pro)...",
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.bodySmall
                        )
                    },
                    minLines = 3,
                    maxLines = 5,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("user_agent_pool_input")
                )

                // Active Rotation Queue
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Active Rotation Queue (${uiState.parsedUserAgents.size} User-Agents)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val slotNum = if (uiState.parsedUserAgents.isNotEmpty()) uiState.nextRotationIdx + 1 else 0
                    Text(
                        text = "Next slot: #$slotNum",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = JetBrainsMonoFamily,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (uiState.parsedUserAgents.isEmpty()) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = extendedColors.amberContainer,
                        border = BorderStroke(1.dp, extendedColors.amber.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No custom User-Agents configured. Requests will fall back to the default Android WebView User-Agent.",
                            style = MaterialTheme.typography.bodySmall,
                            color = extendedColors.onAmberContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                } else {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            uiState.parsedUserAgents.forEachIndexed { idx, ua ->
                                val summary = UserAgentParser.extractUaSummary(ua)
                                val isNext = idx == uiState.nextRotationIdx
                                Surface(
                                    color = if (isNext) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 9.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "#${idx + 1}",
                                                    fontFamily = JetBrainsMonoFamily,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    text = "${summary.deviceModel} · ${summary.osVersion}",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                            Text(
                                                text = ua,
                                                fontFamily = JetBrainsMonoFamily,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = if (isNext) "Next Request" else "Queued",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isNext) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                }
                                if (idx < uiState.parsedUserAgents.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // SDK 5.3.1 Manifest & Privacy Parameters
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "SDK 5.3.1 Manifest & Privacy Parameters",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    PrivacyCheckboxRow(
                        label = "GDPR Consent (pas)",
                        checked = config.consentPas,
                        onCheckedChange = { viewModel.setConsentPas(it) },
                        testTag = "cb_gdpr_pas"
                    )
                    PrivacyCheckboxRow(
                        label = "Splash Ad Enabled",
                        checked = config.splashEnabled,
                        onCheckedChange = { viewModel.setSplashEnabled(it) },
                        testTag = "cb_splash_enabled"
                    )
                    PrivacyCheckboxRow(
                        label = "Return Ads Enabled",
                        checked = config.returnAdsEnabled,
                        onCheckedChange = { viewModel.setReturnAdsEnabled(it) },
                        testTag = "cb_return_ads"
                    )
                    PrivacyCheckboxRow(
                        label = "Autostitials Enabled",
                        checked = config.autoInterstitialEnabled,
                        onCheckedChange = { viewModel.setAutoInterstitialEnabled(it) },
                        testTag = "cb_autostitials"
                    )
                    PrivacyCheckboxRow(
                        label = "Mixed Audience",
                        checked = config.mixedAudience,
                        onCheckedChange = { viewModel.setMixedAudience(it) },
                        testTag = "cb_mixed_audience"
                    )
                    PrivacyCheckboxRow(
                        label = "Child Directed",
                        checked = config.childDirected,
                        onCheckedChange = { viewModel.setChildDirected(it) },
                        testTag = "cb_child_directed"
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "CCPA:",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    CcpaOption.entries.forEach { option ->
                        FilterChip(
                            selected = config.ccpaString == option,
                            onClick = { viewModel.setCcpaString(option) },
                            label = {
                                Text(
                                    text = option.code,
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            modifier = Modifier.testTag("ccpa_chip_${option.code}")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PrivacyCheckboxRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clickable { onCheckedChange(!checked) }
            .minimumInteractiveComponentSize()
            .padding(end = 8.dp)
            .testTag(testTag)
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun MetricsStrip(
    uiState: StartIoUiState,
    isWide: Boolean
) {
    val extendedColors = LocalExtendedColors.current

    if (isWide) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MetricTile(
                label = "SDK Status",
                value = if (uiState.isInitialized) "Initialized" else "Waiting App ID",
                modifier = Modifier.weight(1f)
            )
            MetricTile(
                label = "Ad Requests Sent",
                value = "${uiState.logs.size}",
                modifier = Modifier.weight(1f)
            )
            MetricTile(
                label = "User-Agent Pool",
                value = "${uiState.parsedUserAgents.size} Devices",
                modifier = Modifier.weight(1f)
            )
            MetricTile(
                label = "Reward Coins",
                value = "${uiState.rewardCoins} Coins",
                valueColor = extendedColors.emerald,
                modifier = Modifier.weight(1f)
            )
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    label = "SDK Status",
                    value = if (uiState.isInitialized) "Initialized" else "Waiting App ID",
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Ad Requests Sent",
                    value = "${uiState.logs.size}",
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    label = "User-Agent Pool",
                    value = "${uiState.parsedUserAgents.size} Devices",
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Reward Coins",
                    value = "${uiState.rewardCoins} Coins",
                    valueColor = extendedColors.emerald,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = valueColor,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun RecentRequestsSummaryCard(
    uiState: StartIoUiState,
    onNavigateToLogs: () -> Unit,
    onNavigateToCode: () -> Unit
) {
    val extendedColors = LocalExtendedColors.current

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Outgoing Start.io Request Log",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clickable(onClick = onNavigateToCode)
                        .padding(vertical = 4.dp, horizontal = 6.dp)
                        .testTag("view_android_code_link")
                ) {
                    Text(
                        text = "Android Kotlin Source",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            if (uiState.logs.isEmpty()) {
                Text(
                    text = "No Start.io ad requests recorded yet. Initialize your App ID above to inspect outgoing requests and rotated User-Agent headers.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                uiState.logs.take(4).forEach { entry ->
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = "#${entry.sequence.toString().padStart(2, '0')} · ${entry.adFormat.apiKey} · UA ${entry.rotationIndex + 1}/${entry.totalUserAgents}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${entry.targetingProfile.deviceModel} · ${entry.targetingProfile.osVersion} · ${entry.latencyMs}ms",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = entry.status.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (entry.status == RequestStatus.FILLED) {
                                    extendedColors.emerald
                                } else {
                                    MaterialTheme.colorScheme.error
                                }
                            )
                        }
                    }
                }
                if (uiState.logs.size > 4) {
                    TextButton(
                        onClick = onNavigateToLogs,
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("View all ${uiState.logs.size} requests")
                    }
                }
            }
        }
    }
}
