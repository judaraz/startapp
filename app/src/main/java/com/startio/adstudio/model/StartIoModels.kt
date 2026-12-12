package com.startio.adstudio.model

import android.graphics.Bitmap
import com.startapp.sdk.ads.nativead.NativeAdDetails

enum class AdFormat(val apiKey: String, val label: String) {
    BANNER("BANNER", "Banner"),
    MREC("MREC", "MRec"),
    NATIVE("NATIVE", "Native"),
    COVER("COVER", "Cover"),
    INTERSTITIAL("INTERSTITIAL", "Interstitial"),
    REWARDED_VIDEO("REWARDED_VIDEO", "Rewarded"),
    SPLASH("SPLASH", "Splash"),
    EXIT("EXIT", "Exit")
}

enum class FullscreenFormat(val adFormat: AdFormat) {
    INTERSTITIAL(AdFormat.INTERSTITIAL),
    REWARDED_VIDEO(AdFormat.REWARDED_VIDEO),
    SPLASH(AdFormat.SPLASH),
    EXIT(AdFormat.EXIT)
}

enum class AutoNextMode(val label: String, val fullscreenFormat: FullscreenFormat) {
    INTERSTITIAL("Interstitial", FullscreenFormat.INTERSTITIAL),
    REWARDED_VIDEO("Rewarded Video", FullscreenFormat.REWARDED_VIDEO)
}

enum class CcpaOption(val code: String) {
    NONE("1---"),
    OPT_OUT("1YNN"),
    NO_OPT_OUT("1YYN");

    companion object {
        fun fromCode(code: String): CcpaOption =
            entries.firstOrNull { it.code == code } ?: OPT_OUT
    }
}

data class StartIoConfig(
    val appId: String = "",
    val userAgentsRaw: String = "",
    val consentPas: Boolean = true,
    val ccpaString: CcpaOption = CcpaOption.OPT_OUT,
    val splashEnabled: Boolean = true,
    val returnAdsEnabled: Boolean = true,
    val autoInterstitialEnabled: Boolean = false,
    val mixedAudience: Boolean = false,
    val childDirected: Boolean = false
)

data class AdCreativePayload(
    val headline: String,
    val advertiser: String,
    val cta: String,
    val eCpm: String
)

data class LiveNativeAdState(
    val title: String,
    val description: String,
    val rating: Float,
    val cta: String,
    val iconBitmap: Bitmap?,
    val details: NativeAdDetails?
)

data class TargetingProfile(
    val osVersion: String,
    val deviceModel: String,
    val browserEngine: String
)

data class AdRequestLogEntry(
    val id: String,
    val sequence: Int,
    val timestamp: String,
    val adFormat: AdFormat,
    val appId: String,
    val userAgent: String,
    val rotationIndex: Int,
    val totalUserAgents: Int,
    val targetingProfile: TargetingProfile,
    val creative: AdCreativePayload,
    val latencyMs: Long,
    val status: RequestStatus,
    val endpoint: String,
    val headersApplied: Map<String, String> = emptyMap(),
    val errorReason: String? = null
)

enum class RequestStatus {
    FILLED,
    FAILED
}

data class ActiveFullscreenAd(
    val format: FullscreenFormat,
    val creative: AdCreativePayload,
    val userAgent: String,
    val deviceSummary: String,
    val rotationStep: Int
)

data class GeneratedAndroidFile(
    val path: String,
    val language: String,
    val description: String,
    val content: String
)
