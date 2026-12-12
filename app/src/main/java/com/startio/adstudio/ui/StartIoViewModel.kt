package com.startio.adstudio.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.startio.adstudio.data.ConfigDataStore
import com.startio.adstudio.data.StartIoSimulatorRepository
import com.startio.adstudio.domain.AndroidProjectGenerator
import com.startio.adstudio.domain.UserAgentParser
import com.startio.adstudio.model.ActiveFullscreenAd
import com.startio.adstudio.model.AdCreativePayload
import com.startio.adstudio.model.AdFormat
import com.startio.adstudio.model.AdRequestLogEntry
import com.startio.adstudio.model.AutoNextMode
import com.startio.adstudio.model.CcpaOption
import com.startio.adstudio.model.FullscreenFormat
import com.startio.adstudio.model.GeneratedAndroidFile
import com.startio.adstudio.model.StartIoConfig
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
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
    val isLoadingAutoAds: Boolean = false,
    val bannerCreative: AdCreativePayload? = null,
    val mrecCreative: AdCreativePayload? = null,
    val nativeCreative: AdCreativePayload? = null,
    val coverCreative: AdCreativePayload? = null,
    val fullscreenAd: ActiveFullscreenAd? = null,
    val rewardCoins: Int = 0,
    val autoNextMode: AutoNextMode = AutoNextMode.INTERSTITIAL,
    val autoCycleEnabled: Boolean = false,
    val logs: List<AdRequestLogEntry> = emptyList(),
    val lastSdkCallback: String = "Ready. Input App ID to call StartAppSDK.initParams(...)",
    val generatedFiles: List<GeneratedAndroidFile> = emptyList(),
    val isExportingZip: Boolean = false
)

class StartIoViewModel(application: Application) : AndroidViewModel(application) {

    private val configStore = ConfigDataStore(application.applicationContext)
    private val repository = StartIoSimulatorRepository()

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

        if (enteredAppId != null && enteredAppId.trim() != _uiState.value.config.appId) {
            applyConfigUpdate(_uiState.value.config.copy(appId = idToUse))
        }

        _uiState.update { it.copy(isInitialized = true) }
        loadAutomaticPlacements(idToUse)
    }

    fun loadAutomaticPlacements(overrideAppId: String? = null) {
        val targetAppId = (overrideAppId ?: _uiState.value.config.appId).trim()
        if (targetAppId.isEmpty()) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingAutoAds = true,
                    lastSdkCallback = "Loading Banner, MRec, Native & Cover via rotated User-Agents..."
                )
            }

            val results = listOf(
                AdFormat.BANNER,
                AdFormat.MREC,
                AdFormat.NATIVE,
                AdFormat.COVER
            ).map { format ->
                async { dispatchRequestInternal(format, targetAppId) }
            }.awaitAll()

            val banner = results.getOrNull(0)
            val mrec = results.getOrNull(1)
            val native = results.getOrNull(2)
            val cover = results.getOrNull(3)
            val poolCount = (_uiState.value.parsedUserAgents.size).coerceAtLeast(1)

            _uiState.update {
                it.copy(
                    isLoadingAutoAds = false,
                    bannerCreative = banner?.creative ?: it.bannerCreative,
                    mrecCreative = mrec?.creative ?: it.mrecCreative,
                    nativeCreative = native?.creative ?: it.nativeCreative,
                    coverCreative = cover?.creative ?: it.coverCreative,
                    lastSdkCallback = "onReceiveAd(): Banner, MRec, Native & Cover active ($poolCount UA pool)"
                )
            }
        }
    }

    fun triggerFullscreenFormat(format: FullscreenFormat) {
        if (!_uiState.value.isInitialized) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(lastSdkCallback = "Requesting ${format.adFormat.apiKey} with next rotated User-Agent...")
            }
            val entry = dispatchRequestInternal(format.adFormat) ?: return@launch
            _uiState.update {
                it.copy(
                    fullscreenAd = ActiveFullscreenAd(
                        format = format,
                        creative = entry.creative,
                        userAgent = entry.userAgent,
                        deviceSummary = "${entry.targetingProfile.deviceModel} · ${entry.targetingProfile.osVersion}",
                        rotationStep = entry.rotationIndex + 1
                    ),
                    lastSdkCallback = "adDisplayed(${format.adFormat.apiKey}) · UA #${entry.rotationIndex + 1}/${entry.totalUserAgents} (${entry.targetingProfile.deviceModel})"
                )
            }
        }
    }

    fun triggerAuto() {
        val state = _uiState.value
        if (!state.isInitialized) return
        val currentMode = state.autoNextMode
        val nextMode = if (currentMode == AutoNextMode.INTERSTITIAL) {
            AutoNextMode.REWARDED_VIDEO
        } else {
            AutoNextMode.INTERSTITIAL
        }
        _uiState.update { it.copy(autoNextMode = nextMode) }
        triggerFullscreenFormat(currentMode.fullscreenFormat)
    }

    fun toggleAutoCycle() {
        val newValue = !_uiState.value.autoCycleEnabled
        _uiState.update { it.copy(autoCycleEnabled = newValue) }
        autoCycleJob?.cancel()
        if (newValue) {
            autoCycleJob = viewModelScope.launch {
                while (isActive) {
                    delay(10_000L)
                    val current = _uiState.value
                    if (!current.autoCycleEnabled || !current.isInitialized) break
                    if (current.fullscreenAd == null) {
                        triggerAuto()
                    }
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

    fun closeFullscreenAd() {
        _uiState.update { it.copy(fullscreenAd = null) }
    }

    fun resetSession() {
        autoCycleJob?.cancel()
        _uiState.update {
            it.copy(
                isInitialized = false,
                autoCycleEnabled = false,
                fullscreenAd = null,
                bannerCreative = null,
                mrecCreative = null,
                nativeCreative = null,
                coverCreative = null,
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

    private suspend fun dispatchRequestInternal(
        adFormat: AdFormat,
        overrideAppId: String? = null
    ): AdRequestLogEntry? {
        val currentConfig = _uiState.value.config
        val targetAppId = (overrideAppId ?: currentConfig.appId).trim()
        if (targetAppId.isEmpty()) return null

        val pool = _uiState.value.parsedUserAgents
        val total = pool.size.coerceAtLeast(1)
        val currentIdx: Int
        val selectedUa: String
        if (pool.isNotEmpty()) {
            val rawPointer = rotationPointer.getAndIncrement()
            currentIdx = Math.floorMod(rawPointer, pool.size)
            selectedUa = pool[currentIdx]
            val nextIdx = (currentIdx + 1) % pool.size
            _uiState.update { it.copy(nextRotationIdx = nextIdx) }
        } else {
            currentIdx = 0
            selectedUa = UserAgentParser.FALLBACK_USER_AGENT
        }

        val seq = sequenceCounter.incrementAndGet()
        val entry = repository.dispatchAdRequest(
            config = currentConfig.copy(appId = targetAppId),
            adFormat = adFormat,
            selectedUserAgent = selectedUa,
            rotationIndex = currentIdx,
            totalUserAgents = total,
            sequence = seq
        )

        _uiState.update { state ->
            state.copy(logs = (listOf(entry) + state.logs).take(100))
        }
        return entry
    }
}
