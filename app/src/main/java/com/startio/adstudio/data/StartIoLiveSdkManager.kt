package com.startio.adstudio.data

import android.app.Activity
import android.content.Context
import android.os.SystemClock
import com.startapp.sdk.ads.nativead.NativeAdDetails
import com.startapp.sdk.ads.nativead.NativeAdPreferences
import com.startapp.sdk.ads.nativead.StartAppNativeAd
import com.startapp.sdk.ads.splash.SplashConfig
import com.startapp.sdk.adsbase.Ad
import com.startapp.sdk.adsbase.StartAppAd
import com.startapp.sdk.adsbase.StartAppAd.AdMode
import com.startapp.sdk.adsbase.StartAppSDK
import com.startapp.sdk.adsbase.adlisteners.AdDisplayListener
import com.startapp.sdk.adsbase.adlisteners.AdEventListener
import com.startapp.sdk.adsbase.adlisteners.VideoListener
import com.startio.adstudio.domain.UserAgentParser
import com.startio.adstudio.model.AdCreativePayload
import com.startio.adstudio.model.AdFormat
import com.startio.adstudio.model.AdRequestLogEntry
import com.startio.adstudio.model.FullscreenFormat
import com.startio.adstudio.model.LiveNativeAdState
import com.startio.adstudio.model.RequestStatus
import com.startio.adstudio.model.StartIoConfig
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

class StartIoLiveSdkManager(private val appContext: Context) {

    companion object {
        const val STARTIO_ENDPOINT = "https://req.startappservice.com/1.5/getads"
        const val SDK_VERSION = "5.3.1"
    }

    private var preloadedInterstitial: StartAppAd? = null
    private var preloadedRewarded: StartAppAd? = null
    private var activeNativeAd: StartAppNativeAd? = null

    fun applyUserAgent(userAgent: String) {
        System.setProperty("http.agent", userAgent)
    }

    fun initializeSdk(
        context: Context,
        config: StartIoConfig,
        initialUserAgent: String
    ) {
        val cleanAppId = config.appId.trim()
        if (cleanAppId.isEmpty()) return

        applyUserAgent(initialUserAgent)

        StartAppSDK.initParams(context, cleanAppId)
            .setReturnAdsEnabled(config.returnAdsEnabled)
            .init()

        StartAppSDK.setUserConsent(
            context,
            "pas",
            System.currentTimeMillis(),
            config.consentPas
        )

        StartAppSDK.getExtras(context)
            .edit()
            .putString("IABUSPrivacy_String", config.ccpaString.code)
            .apply()

        if (config.autoInterstitialEnabled) {
            StartAppAd.enableAutoInterstitial()
        } else {
            StartAppAd.disableAutoInterstitial()
        }

        if (!config.splashEnabled) {
            StartAppAd.disableSplash()
        }
    }

    fun loadNativeAd(
        context: Context,
        config: StartIoConfig,
        userAgent: String,
        rotationIndex: Int,
        totalUserAgents: Int,
        sequence: Int,
        onResult: (LiveNativeAdState?, AdRequestLogEntry) -> Unit
    ) {
        applyUserAgent(userAgent)
        val startMs = SystemClock.elapsedRealtime()
        val nativeAd = StartAppNativeAd(context)
        activeNativeAd = nativeAd

        nativeAd.setPreferences(
            NativeAdPreferences()
                .setAdsNumber(1)
                .setAutoBitmapDownload(true)
        )

        nativeAd.loadAd(object : AdEventListener {
            override fun onReceiveAd(ad: Ad) {
                val latency = (SystemClock.elapsedRealtime() - startMs).coerceAtLeast(1L)
                val details: NativeAdDetails? = nativeAd.nativeAds?.firstOrNull()
                val state = if (details != null) {
                    LiveNativeAdState(
                        title = details.title.orEmpty().ifBlank { "Start.io Live Native Ad" },
                        description = details.description.orEmpty().ifBlank { "Sponsored" },
                        rating = details.rating,
                        cta = if (details.campaignAction?.toString() == "LAUNCH_APP") "Open" else "Install",
                        iconBitmap = details.imageBitmap,
                        details = details
                    )
                } else {
                    null
                }

                val entry = buildLogEntry(
                    sequence = sequence,
                    format = AdFormat.NATIVE,
                    config = config,
                    userAgent = userAgent,
                    rotationIndex = rotationIndex,
                    totalUserAgents = totalUserAgents,
                    latencyMs = latency,
                    status = if (state != null) RequestStatus.FILLED else RequestStatus.FAILED,
                    headline = state?.title ?: "Empty Native Response",
                    advertiser = details?.secondaryImageUrl?.take(24)?.ifBlank { "Start.io Network" } ?: "Start.io Network",
                    cta = state?.cta ?: "Install",
                    errorReason = if (state == null) "No native ad returned for App ID" else null
                )
                onResult(state, entry)
            }

            override fun onFailedToReceiveAd(ad: Ad?) {
                val latency = (SystemClock.elapsedRealtime() - startMs).coerceAtLeast(1L)
                val reason = ad?.errorMessage ?: "NO_FILL"
                val entry = buildLogEntry(
                    sequence = sequence,
                    format = AdFormat.NATIVE,
                    config = config,
                    userAgent = userAgent,
                    rotationIndex = rotationIndex,
                    totalUserAgents = totalUserAgents,
                    latencyMs = latency,
                    status = RequestStatus.FAILED,
                    headline = "Native Ad No-Fill ($reason)",
                    advertiser = "Start.io Network",
                    cta = "Retry",
                    errorReason = reason
                )
                onResult(null, entry)
            }
        })
    }

    fun showFullscreenAd(
        activity: Activity,
        format: FullscreenFormat,
        config: StartIoConfig,
        userAgent: String,
        rotationIndex: Int,
        totalUserAgents: Int,
        sequence: Int,
        onStatusUpdate: (String) -> Unit,
        onRewardCompleted: () -> Unit,
        onLogRecorded: (AdRequestLogEntry) -> Unit
    ) {
        applyUserAgent(userAgent)
        val startMs = SystemClock.elapsedRealtime()

        if (format == FullscreenFormat.EXIT) {
            StartAppAd.onBackPressed(activity)
            val entry = buildLogEntry(
                sequence = sequence,
                format = AdFormat.EXIT,
                config = config,
                userAgent = userAgent,
                rotationIndex = rotationIndex,
                totalUserAgents = totalUserAgents,
                latencyMs = (SystemClock.elapsedRealtime() - startMs).coerceAtLeast(1L),
                status = RequestStatus.FILLED,
                headline = "Start.io Exit Ad Triggered",
                advertiser = "Start.io SDK",
                cta = "Exit"
            )
            onStatusUpdate("Exit ad triggered via StartAppAd.onBackPressed()")
            onLogRecorded(entry)
            return
        }

        if (format == FullscreenFormat.SPLASH) {
            StartAppAd.showSplash(
                activity,
                null,
                SplashConfig()
                    .setTheme(SplashConfig.Theme.USER_DEFINED)
            )
            val entry = buildLogEntry(
                sequence = sequence,
                format = AdFormat.SPLASH,
                config = config,
                userAgent = userAgent,
                rotationIndex = rotationIndex,
                totalUserAgents = totalUserAgents,
                latencyMs = (SystemClock.elapsedRealtime() - startMs).coerceAtLeast(1L),
                status = RequestStatus.FILLED,
                headline = "Start.io Splash Ad Requested",
                advertiser = "Start.io SDK",
                cta = "Continue"
            )
            onStatusUpdate("Splash ad launched via StartAppAd.showSplash()")
            onLogRecorded(entry)
            return
        }

        val adMode = if (format == FullscreenFormat.REWARDED_VIDEO) {
            AdMode.REWARDED_VIDEO
        } else {
            AdMode.AUTOMATIC
        }

        val startAppAd = StartAppAd(activity)
        if (format == FullscreenFormat.REWARDED_VIDEO) {
            startAppAd.setVideoListener(object : VideoListener {
                override fun onVideoCompleted() {
                    onRewardCompleted()
                }
            })
        }

        startAppAd.loadAd(adMode, object : AdEventListener {
            override fun onReceiveAd(ad: Ad) {
                val latency = (SystemClock.elapsedRealtime() - startMs).coerceAtLeast(1L)
                val shown = startAppAd.showAd(object : AdDisplayListener {
                    override fun adHidden(ad: Ad) {
                        onStatusUpdate("${format.adFormat.apiKey} closed by user")
                    }

                    override fun adDisplayed(ad: Ad) {
                        onStatusUpdate("Live ${format.adFormat.apiKey} displayed!")
                    }

                    override fun adClicked(ad: Ad) {
                        onStatusUpdate("${format.adFormat.apiKey} clicked")
                    }

                    override fun adNotDisplayed(ad: Ad) {
                        onStatusUpdate("${format.adFormat.apiKey} not displayed: ${ad.notDisplayedReason}")
                    }
                })

                val entry = buildLogEntry(
                    sequence = sequence,
                    format = format.adFormat,
                    config = config,
                    userAgent = userAgent,
                    rotationIndex = rotationIndex,
                    totalUserAgents = totalUserAgents,
                    latencyMs = latency,
                    status = if (shown) RequestStatus.FILLED else RequestStatus.FAILED,
                    headline = "Live ${format.adFormat.label} Ad (App ID ${config.appId.trim()})",
                    advertiser = "Start.io Live Network",
                    cta = if (format == FullscreenFormat.REWARDED_VIDEO) "Watch & Earn" else "Open",
                    errorReason = if (!shown) "showAd() returned false" else null
                )
                onLogRecorded(entry)
            }

            override fun onFailedToReceiveAd(ad: Ad?) {
                val latency = (SystemClock.elapsedRealtime() - startMs).coerceAtLeast(1L)
                val reason = ad?.errorMessage ?: "NO_FILL"
                onStatusUpdate("${format.adFormat.apiKey} failed: $reason")
                val entry = buildLogEntry(
                    sequence = sequence,
                    format = format.adFormat,
                    config = config,
                    userAgent = userAgent,
                    rotationIndex = rotationIndex,
                    totalUserAgents = totalUserAgents,
                    latencyMs = latency,
                    status = RequestStatus.FAILED,
                    headline = "${format.adFormat.label} No-Fill ($reason)",
                    advertiser = "Start.io Live Network",
                    cta = "Retry",
                    errorReason = reason
                )
                onLogRecorded(entry)
            }
        })
    }

    fun buildLogEntry(
        sequence: Int,
        format: AdFormat,
        config: StartIoConfig,
        userAgent: String,
        rotationIndex: Int,
        totalUserAgents: Int,
        latencyMs: Long,
        status: RequestStatus,
        headline: String,
        advertiser: String,
        cta: String,
        errorReason: String? = null
    ): AdRequestLogEntry {
        val profile = UserAgentParser.extractUaSummary(userAgent, browserPrefix = "WebView/Chrome")
        val randomSuffix = (10000..99999).random().toString(36)
        val requestId = "sio_${System.currentTimeMillis().toString(36)}_$randomSuffix"

        val headers = mapOf(
            "User-Agent" to userAgent,
            "X-StartApp-AppId" to config.appId.trim(),
            "X-StartApp-SDK" to SDK_VERSION,
            "X-GDPR-PAS" to if (config.consentPas) "1" else "0",
            "X-CCPA-Privacy" to config.ccpaString.code
        )

        val isoTimestamp = DateTimeFormatter.ISO_INSTANT.format(
            Instant.now().atOffset(ZoneOffset.UTC)
        )

        return AdRequestLogEntry(
            id = requestId,
            sequence = sequence,
            timestamp = isoTimestamp,
            adFormat = format,
            appId = config.appId.trim(),
            userAgent = userAgent,
            rotationIndex = rotationIndex,
            totalUserAgents = totalUserAgents,
            targetingProfile = profile,
            creative = AdCreativePayload(
                headline = headline,
                advertiser = advertiser,
                cta = cta,
                eCpm = if (status == RequestStatus.FILLED) "LIVE" else "$0.00"
            ),
            latencyMs = latencyMs,
            status = status,
            endpoint = STARTIO_ENDPOINT,
            headersApplied = headers,
            errorReason = errorReason
        )
    }
}
