package com.startio.adstudio.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private data class SdkGuideSection(
    val title: String,
    val detail: String
)

private val SDK_GUIDE_SECTIONS = listOf(
    SdkGuideSection(
        title = "01. Maven & Manifest Setup (SDK 5.3.1)",
        detail = "Include mavenCentral() and implementation(\"com.startapp:inapp-sdk:5.+\"). Declare com.startapp.sdk.APPLICATION_ID and android.permission.AD_ID for Android 12+ (API 31+)."
    ),
    SdkGuideSection(
        title = "02. Automatic Banner, MRec, Cover & Native",
        detail = "Banner (320×50), MRec (300×250), Cover (1200×628), and StartAppNativeAd initialize immediately after App ID configuration, applying the next rotated User-Agent per placement request."
    ),
    SdkGuideSection(
        title = "03. Interstitial, Rewarded Video & Auto Rotation",
        detail = "Standard Interstitials call StartAppAd.showAd(this). Rewarded Ads load with AdMode.REWARDED_VIDEO and grant rewards inside VideoListener.onVideoCompleted(). Auto alternates both formats sequentially."
    ),
    SdkGuideSection(
        title = "04. Privacy & Compliance (GDPR, CCPA, COPPA)",
        detail = "Report GDPR consent with StartAppSDK.setUserConsent(this, \"pas\", timestamp, true/false) and California privacy string via StartAppSDK.getExtras(this) with IABUSPrivacy_String (\"1---\", \"1YNN\", \"1YYN\")."
    )
)

@Composable
fun SdkGuideScreen(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 1280.dp)
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Start.io Android SDK 5.3.1 Integration Reference",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Every flag and ad format in the simulator maps directly to the exported Kotlin Android Studio files.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    SDK_GUIDE_SECTIONS.forEach { section ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = section.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = section.detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
