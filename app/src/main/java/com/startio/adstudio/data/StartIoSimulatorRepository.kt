package com.startio.adstudio.data

import com.startio.adstudio.domain.UserAgentParser
import com.startio.adstudio.model.AdCreativePayload
import com.startio.adstudio.model.AdFormat
import com.startio.adstudio.model.AdRequestLogEntry
import com.startio.adstudio.model.RequestStatus
import com.startio.adstudio.model.StartIoConfig
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import kotlin.random.Random

class StartIoSimulatorRepository {

    companion object {
        const val STARTIO_ENDPOINT = "https://req.startappservice.com/1.5/getads"
        const val SDK_VERSION = "5.3.1"

        private val CREATIVES_BY_FORMAT: Map<AdFormat, AdCreativePayload> = mapOf(
            AdFormat.BANNER to AdCreativePayload(
                headline = "TrailSync GPS · Offline Topo Maps & Elevation",
                advertiser = "TrailSync Mobile",
                cta = "Install Free",
                eCpm = "$1.85"
            ),
            AdFormat.MREC to AdCreativePayload(
                headline = "AcoustiCore Studio ANC Wireless Headphones",
                advertiser = "AcoustiCore Audio",
                cta = "Shop Now",
                eCpm = "$4.40"
            ),
            AdFormat.NATIVE to AdCreativePayload(
                headline = "NorthStar Weather & Barometric Compass",
                advertiser = "NorthStar Labs",
                cta = "Open App",
                eCpm = "$3.20"
            ),
            AdFormat.COVER to AdCreativePayload(
                headline = "ClearVault Metal Card · Zero FX Travel Account",
                advertiser = "ClearVault Financial",
                cta = "Learn More",
                eCpm = "$5.10"
            ),
            AdFormat.INTERSTITIAL to AdCreativePayload(
                headline = "Alpine Ridge Expedition — Play Chapter 1 Free",
                advertiser = "Summit Interactive",
                cta = "Download Now",
                eCpm = "$9.75"
            ),
            AdFormat.REWARDED_VIDEO to AdCreativePayload(
                headline = "Alpine Ridge Expedition · Watch Full Clip for +50 Coins",
                advertiser = "Summit Interactive",
                cta = "Claim Reward",
                eCpm = "$14.60"
            ),
            AdFormat.SPLASH to AdCreativePayload(
                headline = "ClearVault Travel — Instant Virtual Cards",
                advertiser = "ClearVault Financial",
                cta = "Continue to App",
                eCpm = "$11.20"
            ),
            AdFormat.EXIT to AdCreativePayload(
                headline = "NorthStar Compass Pro — Before You Leave",
                advertiser = "NorthStar Labs",
                cta = "Try Free",
                eCpm = "$6.30"
            )
        )
    }

    suspend fun dispatchAdRequest(
        config: StartIoConfig,
        adFormat: AdFormat,
        selectedUserAgent: String,
        rotationIndex: Int,
        totalUserAgents: Int,
        sequence: Int
    ): AdRequestLogEntry {
        val simulatedLatencyMs = Random.nextLong(18L, 43L)
        delay(simulatedLatencyMs)

        val profile = UserAgentParser.extractUaSummary(selectedUserAgent, browserPrefix = "WebView/Chrome")
        val creative = CREATIVES_BY_FORMAT[adFormat] ?: CREATIVES_BY_FORMAT.getValue(AdFormat.BANNER)
        val randomSuffix = (10000..99999).random().toString(36)
        val requestId = "sio_${System.currentTimeMillis().toString(36)}_$randomSuffix"

        val headers = mapOf(
            "User-Agent" to selectedUserAgent,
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
            adFormat = adFormat,
            appId = config.appId.trim(),
            userAgent = selectedUserAgent,
            rotationIndex = rotationIndex,
            totalUserAgents = totalUserAgents,
            targetingProfile = profile,
            creative = creative,
            latencyMs = simulatedLatencyMs,
            status = RequestStatus.FILLED,
            endpoint = STARTIO_ENDPOINT,
            headersApplied = headers
        )
    }
}
