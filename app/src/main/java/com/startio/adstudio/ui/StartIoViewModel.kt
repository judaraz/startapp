package com.startio.adstudio.ui

import android.app.Activity
import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.startio.adstudio.data.ConfigDataStore
import com.startio.adstudio.data.StartIoLiveSdkManager
import com.startio.adstudio.domain.AndroidProjectGenerator
import com.startio.adstudio.domain.UserAgentParser
import com.startio.adstudio.model.AdFormat
import com.startio.adstudio.model.AdRequestLogEntry
import com.startio.adstudio.model.AutoNextMode
import com.startio.adstudio.model.CcpaOption
import com.startio.adstudio.model.FullscreenFormat
import com.startio.adstudio.model.GeneratedAndroidFile
import com.startio.adstudio.model.LiveNativeAdState
import com.startio.adstudio.model.RequestStatus
import com.startio.adstudio.model.StartIoConfig
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.OutputStream
import java.util.concurrent.atomic.AtomicInteger

data class StartIoUiState(
    val config: StartIoConfig = StartIoConfig(userAgentsRaw = UserAgentParser.DEFAULT_USER_AGENTS),
    val parsedUserAgents: List<String> = UserAgentParser.parseCommaSeparatedUserAgents(UserAgentParser.DEFAULT_USER_AGENTS),
    val nextRotationIdx: Int = 0,
    val isInitialized: Boolean = false,
    val placementReloadKey: Int = 0,
    val bannerUserAgent: String = UserAgentParser.FALLBACK_USER_AGENT,
    val mrecUserAgent: String = UserAgentParser.FALLBACK_USER_AGENT,
    val coverUserAgent: String = UserAgentParser.FALLBACK_USER_AGENT,
    val liveNativeAd: LiveNativeAdState? = null,
    val isLoadingNativeAd: Boolean = false,
    val rewardCoins: Int = 0,
    val autoNextMode: AutoNextMode = AutoNextMode.INTERSTITIAL,
    val autoCycleEnabled: Boolean = false,
    val logs: List<AdRequestLogEntry> = emptyList(),
    val lastSdkCallback: String = "Ready. Enter your Start.io App ID to load live ads.",
    val generatedFiles: List<GeneratedAndroidFile> = emptyList(),
    val isExportingZip: Boolean = false
)

class StartIoViewModel(application: Application) : AndroidViewModel(application) {

    private val configStore = ConfigDataStore(application.applicationContext)
    private val liveSdkManager = StartIoLiveSdkManager(application.applicationContext)

    private val rotationPointer = AtomicInteger(0)
    private val sequenceCounter = AtomicInteger(0)
    private var autoCycleJob: Job? = null

    private val _uiState = MutableStateFlow(
        StartIoUiState(
            generatedFiles = AndroidProjectGenerator.generateFiles(
                StartIoConfig(userAgentsRaw = UserAgentParser.DEFAULT_USER_AGENTS)
            )
        )
    )
    val uiState: StateFlow<StartIoUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val savedConfig = configStore.configFlow.first()
            applyConfigUpdate(savedConfig, persist = false)
        }
    }

    fun updateAppId(appId: String) {
        applyConfigUpdate(_uiState.value.config.copy(appId = appId))
    }

    fun updateUserAgentsRaw(raw: String) {
        applyConfigUpdate(_uiState.value.config.copy(userAgentsRaw = raw))
    }

    fun loadDefaultUserAgents() {
        applyConfigUpdate(_uiState.value.config.copy(userAgentsRaw = UserAgentParser.DEFAULT_USER_AGENTS))
    }

    fun clearUserAgents() {
        applyConfigUpdate(_uiState.value.config.copy(userAgentsRaw = ""))
    }

    fun setConsentPas(enabled: Boolean) {
        applyConfigUpdate(_uiState.value.config.copy(consentPas = enabled))
    }

    fun setSplashEnabled(enabled: Boolean) {
        applyConfigUpdate(_uiState.value.config.copy(splashEnabled = enabled))
    }

    fun setReturnAdsEnabled(enabled: Boolean) {
        applyConfigUpdate(_uiState.value.config.copy(returnAdsEnabled = enabled))
    }

    fun setAutoInterstitialEnabled(enabled: Boolean) {
        applyConfigUpdate(_uiState.value.config.copy(autoInterstitialEnabled = enabled))
    }

    fun setMixedAudience(enabled: Boolean) {
        applyConfigUpdate(_uiState.value.config.copy(mixedAudience = enabled))
    }

    fun setChildDirected(enabled: Boolean) {
        applyConfigUpdate(_uiState.value.config.copy(childDirected = enabled))
    }

    fun setCcpaString(option: CcpaOption) {
        applyConfigUpdate(_uiState.value.config.copy(ccpaString = option))
    }

    private fun applyConfigUpdate(newConfig: StartIoConfig, persist: Boolean = true) {
        val parsed = UserAgentParser.parseCommaSeparatedUserAgents(newConfig.userAgentsRaw)
        val currentNext = if (parsed.isEmpty()) {
            rotationPointer.set(0)
            0
        } else {
            val idx = rotationPointer.get()
            if (idx >= parsed.size) {
                rotationPointer.set(0)
                0
            } else {
                idx
            }
        }

        _uiState.update {
            it.copy(
                config = newConfig,
                parsedUserAgents = parsed,
                nextRotationIdx = currentNext,
                generatedFiles = AndroidProjectGenerator.generateFiles(newConfig)
            )
        }

        if (persist) {
            viewModelScope.launch {
                configStore.saveConfig(newConfig)
            }
        }
    }

    fun useDemoAndInitialize() {
        val demoConfig = _uiState.value.config.copy(appId = "204891734")
        applyConfigUpdate(demoConfig)
        initializeSdk("204891734")
    }

    fun initializeSdk(enteredAppId: String? = null) {
        val idToUse = (enteredAppId ?: _uiState.value.config.appId).trim()
        if (idToUse.isEmpty()) return

        val updatedConfig = if (idToUse != _uiState.value.config.appId) {
            _uiState.value.config.copy(appId = idToUse).also { applyConfigUpdate(it) }
        } else {
            _uiState.value.config
        }

        val (initUa, _, _) = acquireNextUserAgent()
        liveSdkManager.initializeSdk(
            context = getApplication<Application>().applicationContext,
            config = updatedConfig,
            initialUserAgent = initUa
        )

        _uiState.update {
            it.copy(
                isInitialized = true,
                lastSdkCallback = "StartAppSDK initialized for App ID $idToUse. Loading live placements..."
            )
        }

        loadAutomaticPlacements(idToUse)
    }

    fun loadAutomaticPlacements(overrideAppId: String? = null) {
        val targetAppId = (overrideAppId ?: _uiState.value.config.appId).trim()
        if (targetAppId.isEmpty()) return

        val currentConfig = _uiState.value.config.copy(appId = targetAppId)

        val (bannerUa, _, _) = acquireNextUserAgent()
        val (mrecUa, _, _) = acquireNextUserAgent()
        val (coverUa, _, _) = acquireNextUserAgent()
        val (nativeUa, nativeIdx, nativeTotal) = acquireNextUserAgent()
        val nativeSeq = sequenceCounter.incrementAndGet()

        _uiState.update {
            it.copy(
                placementReloadKey = it.placementReloadKey + 1,
                bannerUserAgent = bannerUa,
                mrecUserAgent = mrecUa,
                coverUserAgent = coverUa,
                isLoadingNativeAd = true,
                lastSdkCallback = "Requesting live Banner, MRec, Cover & Native from Start.io..."
            )
        }

        liveSdkManager.loadNativeAd(
            context = getApplication<Application>().applicationContext,
            config = currentConfig,
            userAgent = nativeUa,
            rotationIndex = nativeIdx,
            totalUserAgents = nativeTotal,
            sequence = nativeSeq
        ) { nativeState, logEntry ->
            appendLog(logEntry)
            _uiState.update {
                it.copy(
                    liveNativeAd = nativeState,
                    isLoadingNativeAd = false,
                    lastSdkCallback = if (nativeState != null) {
                        "Live Native Ad received: ${nativeState.title}"
                    } else {
                        "Live placements active (Native: ${logEntry.errorReason ?: "No-Fill"})"
                    }
                )
            }
        }
    }

    fun onSdkViewAdEvent(
        format: AdFormat,
        userAgent: String,
        filled: Boolean,
        startTimeMs: Long,
        errorReason: String? = null
    ) {
        val pool = _uiState.value.parsedUserAgents
        val total = pool.size.coerceAtLeast(1)
        val idx = pool.indexOf(userAgent).coerceAtLeast(0)
        val seq = sequenceCounter.incrementAndGet()
        val latency = (SystemClock.elapsedRealtime() - startTimeMs).coerceAtLeast(1L)

        liveSdkManager.applyUserAgent(userAgent)

        val entry = liveSdkManager.buildLogEntry(
            sequence = seq,
            format = format,
            config = _uiState.value.config,
            userAgent = userAgent,
            rotationIndex = idx,
            totalUserAgents = total,
            latencyMs = latency,
            status = if (filled) RequestStatus.FILLED else RequestStatus.FAILED,
            headline = if (filled) "Live ${format.label} View Loaded" else "${format.label} No-Fill (${errorReason ?: "NO_FILL"})",
            advertiser = "Start.io Live SDK",
            cta = "Live",
            errorReason = errorReason
        )
        appendLog(entry)
    }

    fun triggerFullscreenFormat(activity: Activity?, format: FullscreenFormat) {
        if (!_uiState.value.isInitialized) return
        if (activity == null) {
            _uiState.update { it.copy(lastSdkCallback = "Activity unavailable to show ${format.adFormat.apiKey}") }
            return
        }

        val (ua, idx, total) = acquireNextUserAgent()
        val seq = sequenceCounter.incrementAndGet()

        _uiState.update {
            it.copy(lastSdkCallback = "Loading live ${format.adFormat.apiKey} (UA #${idx + 1}/$total)...")
        }

        liveSdkManager.showFullscreenAd(
            activity = activity,
            format = format,
            config = _uiState.value.config,
            userAgent = ua,
            rotationIndex = idx,
            totalUserAgents = total,
            sequence = seq,
            onStatusUpdate = { msg ->
                _uiState.update { it.copy(lastSdkCallback = msg) }
            },
            onRewardCompleted = {
                onRewardCompleted()
            },
            onLogRecorded = { entry ->
                appendLog(entry)
            }
        )
    }

    fun triggerAuto(activity: Activity?) {
        val state = _uiState.value
        if (!state.isInitialized) return
        val currentMode = state.autoNextMode
        val nextMode = if (currentMode == AutoNextMode.INTERSTITIAL) {
            AutoNextMode.REWARDED_VIDEO
        } else {
            AutoNextMode.INTERSTITIAL
        }
        _uiState.update { it.copy(autoNextMode = nextMode) }
        triggerFullscreenFormat(activity, currentMode.fullscreenFormat)
    }

    fun toggleAutoCycle(activity: Activity?) {
        val newValue = !_uiState.value.autoCycleEnabled
        _uiState.update { it.copy(autoCycleEnabled = newValue) }
        autoCycleJob?.cancel()
        if (newValue) {
            autoCycleJob = viewModelScope.launch {
                while (isActive) {
                    delay(10_000L)
                    val current = _uiState.value
                    if (!current.autoCycleEnabled || !current.isInitialized) break
                    triggerAuto(activity)
                }
            }
        }
    }

    fun onRewardCompleted() {
        _uiState.update {
            it.copy(
                rewardCoins = it.rewardCoins + 50,
                lastSdkCallback = "VideoListener.onVideoCompleted() -> +50 Coins rewarded"
            )
        }
    }

    fun resetSession() {
        autoCycleJob?.cancel()
        _uiState.update {
            it.copy(
                isInitialized = false,
                autoCycleEnabled = false,
                liveNativeAd = null,
                lastSdkCallback = "SDK reset. Enter App ID to re-initialize."
            )
        }
    }

    fun clearLogs() {
        _uiState.update { it.copy(logs = emptyList()) }
    }

    fun exportProjectZip(outputStream: OutputStream, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isExportingZip = true) }
            val success = runCatching {
                AndroidProjectGenerator.exportToZip(_uiState.value.generatedFiles, outputStream)
            }.isSuccess
            _uiState.update { it.copy(isExportingZip = false) }
            onComplete(success)
        }
    }

    private fun acquireNextUserAgent(): Triple<String, Int, Int> {
        val pool = _uiState.value.parsedUserAgents
        val total = pool.size.coerceAtLeast(1)
        return if (pool.isNotEmpty()) {
            val rawPointer = rotationPointer.getAndIncrement()
            val currentIdx = Math.floorMod(rawPointer, pool.size)
            val selectedUa = pool[currentIdx]
            val nextIdx = (currentIdx + 1) % pool.size
            _uiState.update { it.copy(nextRotationIdx = nextIdx) }
            Triple(selectedUa, currentIdx, total)
        } else {
            Triple(UserAgentParser.FALLBACK_USER_AGENT, 0, 1)
        }
    }

    private fun appendLog(entry: AdRequestLogEntry) {
        _uiState.update { state ->
            state.copy(logs = (listOf(entry) + state.logs).take(100))
        }
    }
}
