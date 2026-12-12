package com.startio.adstudio.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.startio.adstudio.R
import com.startio.adstudio.model.ActiveFullscreenAd
import com.startio.adstudio.model.FullscreenFormat
import com.startio.adstudio.ui.theme.JetBrainsMonoFamily
import com.startio.adstudio.ui.theme.LocalExtendedColors
import kotlinx.coroutines.delay

@Composable
fun FullscreenAdDialog(
    ad: ActiveFullscreenAd,
    onRewardCompleted: () -> Unit,
    onDismiss: () -> Unit
) {
    val extendedColors = LocalExtendedColors.current
    val isRewarded = ad.format == FullscreenFormat.REWARDED_VIDEO
    var secondsLeft by remember(ad) { mutableIntStateOf(5) }
    var rewardGranted by remember(ad) { mutableStateOf(false) }

    LaunchedEffect(ad) {
        if (!isRewarded) return@LaunchedEffect
        secondsLeft = 5
        rewardGranted = false
        while (secondsLeft > 0) {
            delay(1000L)
            secondsLeft -= 1
        }
        if (!rewardGranted) {
            rewardGranted = true
            onRewardCompleted()
        }
    }

    Dialog(
        onDismissRequest = {
            if (!isRewarded || secondsLeft == 0) {
                onDismiss()
            }
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = !isRewarded || secondsLeft == 0,
            dismissOnClickOutside = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF020617))
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_ad_interstitial_poster),
                contentDescription = stringResource(R.string.cd_interstitial_poster),
                contentScale = ContentScale.Crop,
                alpha = 0.85f,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xCC020617),
                                Color(0x55020617),
                                Color(0xEE020617)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val topLabel = when {
                        isRewarded && secondsLeft > 0 -> "Reward in ${secondsLeft}s"
                        isRewarded -> "Reward Earned (+50 Coins)"
                        else -> "${ad.format.adFormat.apiKey} · Start.io SDK"
                    }
                    Text(
                        text = topLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFFE2E8F0)
                    )

                    if (isRewarded && secondsLeft > 0) {
                        Surface(
                            color = Color(0xBF0F172A),
                            shape = MaterialTheme.shapes.small
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "0:0$secondsLeft",
                                    color = Color.White,
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    } else {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .background(Color(0xD90F172A))
                                .testTag("fullscreen_ad_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(R.string.cd_close_ad),
                                tint = Color.White
                            )
                        }
                    }
                }

                // Center Video Indicator for Rewarded Video
                if (isRewarded) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (secondsLeft > 0) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(Color(0x26FFFFFF))
                                    .border(1.dp, Color(0x4DFFFFFF), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(extendedColors.emerald),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                        Text(
                            text = if (secondsLeft > 0) {
                                "Playing AdMode.REWARDED_VIDEO..."
                            } else {
                                "VideoListener.onVideoCompleted()"
                            },
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFE2E8F0),
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.height(1.dp))
                }

                // Bottom Creative Info & CTA
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (isRewarded) {
                        LinearProgressIndicator(
                            progress = { (5 - secondsLeft) / 5f },
                            color = extendedColors.emerald,
                            trackColor = Color(0x33FFFFFF),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VerifiedUser,
                            contentDescription = null,
                            tint = Color(0xFF34D399),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${ad.deviceSummary} · Req #${ad.rotationStep}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFCBD5E1)
                        )
                    }

                    Text(
                        text = ad.creative.headline,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )

                    Text(
                        text = "${ad.creative.advertiser} · Estimated ${ad.creative.eCpm} eCPM",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFCBD5E1)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                if (!isRewarded || secondsLeft == 0) onDismiss()
                            },
                            enabled = !isRewarded || secondsLeft == 0,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("fullscreen_ad_cta_button")
                        ) {
                            Text(ad.creative.cta)
                        }

                        if (isRewarded && secondsLeft == 0) {
                            Button(
                                onClick = onDismiss,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0x33FFFFFF),
                                    contentColor = Color.White
                                ),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("fullscreen_ad_claim_button")
                            ) {
                                Text("Claim & Close")
                            }
                        }
                    }
                }
            }
        }
    }
}
