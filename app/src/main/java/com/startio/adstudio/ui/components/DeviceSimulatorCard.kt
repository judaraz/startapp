package com.startio.adstudio.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.SystemClock
import android.view.View
import android.widget.FrameLayout
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.startapp.sdk.ads.banner.Banner
import com.startapp.sdk.ads.banner.BannerListener
import com.startapp.sdk.ads.banner.Cover
import com.startapp.sdk.ads.banner.Mrec
import com.startio.adstudio.R
import com.startio.adstudio.model.AdFormat
import com.startio.adstudio.model.AutoNextMode
import com.startio.adstudio.model.LiveNativeAdState
import com.startio.adstudio.ui.theme.JetBrainsMonoFamily
import com.startio.adstudio.ui.theme.LocalExtendedColors

@Composable
fun DeviceSimulatorCard(
    appId: String,
    isInitialized: Boolean,
    placementReloadKey: Int,
    bannerUserAgent: String,
    mrecUserAgent: String,
    coverUserAgent: String,
    liveNativeAd: LiveNativeAdState?,
    isLoadingNativeAd: Boolean,
    autoNextMode: AutoNextMode,
    autoCycleEnabled: Boolean,
    rewardCoins: Int,
    lastSdkCallback: String,
    onQuickInitialize: (String) -> Unit,
    onTriggerInterstitial: (Activity?) -> Unit,
    onTriggerRewarded: (Activity?) -> Unit,
    onTriggerAuto: (Activity?) -> Unit,
    onTriggerSplash: (Activity?) -> Unit,
    onTriggerExit: (Activity?) -> Unit,
    onReloadAutoPlacements: () -> Unit,
    onToggleAutoCycle: (Activity?) -> Unit,
    onSdkViewAdEvent: (AdFormat, String, Boolean, Long, String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = LocalExtendedColors.current
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    var inlineAppId by remember { mutableStateOf(appId) }
    LaunchedEffect(appId) {
        inlineAppId = appId
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = extendedColors.deviceBezel,
        shadowElevation = 6.dp
    ) {
        Column(
            modifier = Modifier
                .padding(6.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Simulated Device Status Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF020617))
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "LIVE SDK",
                    color = extendedColors.emerald,
                    fontSize = 11.sp,
                    fontFamily = JetBrainsMonoFamily
                )
                Box(
                    modifier = Modifier
                        .width(56.dp)
                        .height(10.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1E293B))
                )
                Text(
                    text = "5.3.1",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontFamily = JetBrainsMonoFamily
                )
            }

            // App Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Start.io Live AdTester",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (isInitialized) "App ID $appId" else "SDK Not Initialized",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = JetBrainsMonoFamily,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.MonetizationOn,
                        contentDescription = null,
                        tint = extendedColors.amber,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "$rewardCoins Coins",
                        style = MaterialTheme.typography.labelLarge,
                        color = extendedColors.emerald
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Body
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!isInitialized) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Smartphone,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Initialize Start.io SDK 5.3.1",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = "Enter your Start.io Application ID to fetch real Banner, MRec, Native, and Cover ads and launch live Interstitial and Rewarded Video placements.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = inlineAppId,
                                onValueChange = { inlineAppId = it },
                                placeholder = { Text("e.g. 204891734", fontFamily = JetBrainsMonoFamily) },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sim_inline_appid_input")
                            )
                            Button(
                                onClick = {
                                    if (inlineAppId.isNotBlank()) {
                                        onQuickInitialize(inlineAppId.trim())
                                    }
                                },
                                enabled = inlineAppId.isNotBlank(),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("sim_inline_init_button")
                            ) {
                                Text("Initialize & Load Live Ads")
                            }
                        }
                    }
                } else {
                    // Interstitial, Reward, Auto Controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onTriggerInterstitial(activity) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            ),
                            shape = MaterialTheme.shapes.small,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("sim_interstitial_button")
                        ) {
                            Text("Interstitial", maxLines = 1, fontSize = 12.sp)
                        }

                        Button(
                            onClick = { onTriggerRewarded(activity) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = extendedColors.emerald,
                                contentColor = Color.White
                            ),
                            shape = MaterialTheme.shapes.small,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("sim_reward_button")
                        ) {
                            Text("Reward", maxLines = 1, fontSize = 12.sp)
                        }

                        Button(
                            onClick = { onTriggerAuto(activity) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = MaterialTheme.shapes.small,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("sim_auto_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Repeat,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Auto", maxLines = 1, fontSize = 12.sp)
                        }
                    }

                    // Auto mode & 10s loop toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Auto next: ${autoNextMode.label}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (autoCycleEnabled) "Stop 10s Auto Loop" else "Start 10s Auto Loop",
                            style = MaterialTheme.typography.labelMedium.copy(
                                textDecoration = TextDecoration.Underline
                            ),
                            color = if (autoCycleEnabled) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .clickable { onToggleAutoCycle(activity) }
                                .padding(horizontal = 6.dp, vertical = 6.dp)
                                .testTag("sim_auto_loop_toggle")
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Secondary format triggers
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Test Splash Ad",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .clickable { onTriggerSplash(activity) }
                                .padding(vertical = 8.dp, horizontal = 4.dp)
                                .testTag("sim_splash_button")
                        )
                        Text("·", color = MaterialTheme.colorScheme.outline)
                        Text(
                            text = "Test Exit Ad",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .clickable { onTriggerExit(activity) }
                                .padding(vertical = 8.dp, horizontal = 4.dp)
                                .testTag("sim_exit_button")
                        )
                        Text("·", color = MaterialTheme.colorScheme.outline)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clickable(onClick = onReloadAutoPlacements)
                                .padding(vertical = 8.dp, horizontal = 4.dp)
                                .testTag("sim_rotate_all_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Rotate All",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    // SDK Callback Readout
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = lastSdkCallback,
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = JetBrainsMonoFamily,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }

                    // Live StartAppNativeAd
                    PlacementHeader(
                        title = "StartAppNativeAd · Live SDK",
                        statusTag = if (liveNativeAd != null) "FILLED" else if (isLoadingNativeAd) "LOADING" else "WAITING"
                    )
                    if (isLoadingNativeAd) {
                        LoadingPlaceholder(heightDp = 76)
                    } else if (liveNativeAd != null) {
                        var boundView by remember { mutableStateOf<View?>(null) }
                        LaunchedEffect(liveNativeAd, boundView) {
                            val targetView = boundView
                            if (targetView != null) {
                                liveNativeAd.details?.registerViewForInteraction(targetView)
                            }
                        }
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Box {
                                AndroidView(
                                    factory = { ctx -> FrameLayout(ctx).also { boundView = it } },
                                    modifier = Modifier.matchParentSize()
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (liveNativeAd.iconBitmap != null) {
                                        Image(
                                            bitmap = liveNativeAd.iconBitmap.asImageBitmap(),
                                            contentDescription = "Native ad icon",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(MaterialTheme.shapes.small)
                                        )
                                    } else {
                                        Image(
                                            painter = painterResource(id = R.drawable.img_ad_native_icon),
                                            contentDescription = "Native ad icon",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(MaterialTheme.shapes.small)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = liveNativeAd.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = liveNativeAd.description,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            Icon(
                                                imageVector = Icons.Filled.Star,
                                                contentDescription = null,
                                                tint = extendedColors.amber,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = "${if (liveNativeAd.rating > 0f) liveNativeAd.rating else 4.5f} · Ad",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = extendedColors.amber
                                            )
                                        }
                                    }
                                    Button(
                                        onClick = { boundView?.performClick() },
                                        shape = RoundedCornerShape(6.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Text(liveNativeAd.cta, fontSize = 11.sp, maxLines = 1)
                                    }
                                }
                            }
                        }
                    } else {
                        EmptyAdSlotBox("No native ad returned yet for App ID $appId")
                    }

                    // Live MRec 300x250 Ad
                    PlacementHeader(
                        title = "Mrec (300×250) · Live SDK",
                        statusTag = "LIVE VIEW"
                    )
                    key(placementReloadKey, appId) {
                        val startTime = remember { SystemClock.elapsedRealtime() }
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 250.dp)
                                    .padding(vertical = 4.dp)
                            ) {
                                AndroidView(
                                    factory = { ctx ->
                                        System.setProperty("http.agent", mrecUserAgent)
                                        Mrec(ctx, object : BannerListener {
                                            override fun onReceiveAd(view: View) {
                                                onSdkViewAdEvent(AdFormat.MREC, mrecUserAgent, true, startTime, null)
                                            }
                                            override fun onFailedToReceiveAd(view: View) {
                                                onSdkViewAdEvent(AdFormat.MREC, mrecUserAgent, false, startTime, "MRec failed")
                                            }
                                            override fun onImpression(view: View) {}
                                            override fun onClick(view: View) {}
                                        }).apply {
                                            loadAd(300, 250)
                                        }
                                    }
                                )
                            }
                        }
                    }

                    // Live Cover 1200x628 Ad
                    PlacementHeader(
                        title = "Cover (1200×628) · Live SDK",
                        statusTag = "LIVE VIEW"
                    )
                    key(placementReloadKey, appId) {
                        val startTime = remember { SystemClock.elapsedRealtime() }
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 157.dp)
                                    .padding(vertical = 4.dp)
                            ) {
                                AndroidView(
                                    factory = { ctx ->
                                        System.setProperty("http.agent", coverUserAgent)
                                        Cover(ctx, object : BannerListener {
                                            override fun onReceiveAd(view: View) {
                                                onSdkViewAdEvent(AdFormat.COVER, coverUserAgent, true, startTime, null)
                                            }
                                            override fun onFailedToReceiveAd(view: View) {
                                                onSdkViewAdEvent(AdFormat.COVER, coverUserAgent, false, startTime, "Cover failed")
                                            }
                                            override fun onImpression(view: View) {}
                                            override fun onClick(view: View) {}
                                        }).apply {
                                            loadAd()
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Live Sticky Bottom Banner (320x50 DP)
            if (isInitialized) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                key(placementReloadKey, appId) {
                    val startTime = remember { SystemClock.elapsedRealtime() }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 56.dp)
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                System.setProperty("http.agent", bannerUserAgent)
                                Banner(ctx, object : BannerListener {
                                    override fun onReceiveAd(view: View) {
                                        onSdkViewAdEvent(AdFormat.BANNER, bannerUserAgent, true, startTime, null)
                                    }
                                    override fun onFailedToReceiveAd(view: View) {
                                        onSdkViewAdEvent(AdFormat.BANNER, bannerUserAgent, false, startTime, "Banner failed")
                                    }
                                    override fun onImpression(view: View) {}
                                    override fun onClick(view: View) {}
                                }).apply {
                                    loadAd(320, 50)
                                }
                            }
                        )
                    }
                }
            }

            // Android Navigation Pill Indicator
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(96.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.outline)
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

@Composable
private fun PlacementHeader(title: String, statusTag: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = statusTag,
            style = MaterialTheme.typography.labelMedium,
            fontFamily = JetBrainsMonoFamily,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun LoadingPlaceholder(heightDp: Int) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceVariant)
    )
}

@Composable
private fun EmptyAdSlotBox(message: String) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(12.dp)
        )
    }
}
