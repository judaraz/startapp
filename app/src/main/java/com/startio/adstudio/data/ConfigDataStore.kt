package com.startio.adstudio.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.startio.adstudio.domain.UserAgentParser
import com.startio.adstudio.model.CcpaOption
import com.startio.adstudio.model.StartIoConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.startIoConfigDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "startio_ad_studio_config_v1"
)

class ConfigDataStore(private val context: Context) {

    private object Keys {
        val APP_ID = stringPreferencesKey("app_id")
        val USER_AGENTS_RAW = stringPreferencesKey("user_agents_raw")
        val CONSENT_PAS = booleanPreferencesKey("consent_pas")
        val CCPA_STRING = stringPreferencesKey("ccpa_string")
        val SPLASH_ENABLED = booleanPreferencesKey("splash_enabled")
        val RETURN_ADS_ENABLED = booleanPreferencesKey("return_ads_enabled")
        val AUTO_INTERSTITIAL_ENABLED = booleanPreferencesKey("auto_interstitial_enabled")
        val MIXED_AUDIENCE = booleanPreferencesKey("mixed_audience")
        val CHILD_DIRECTED = booleanPreferencesKey("child_directed")
    }

    val configFlow: Flow<StartIoConfig> = context.startIoConfigDataStore.data.map { prefs ->
        StartIoConfig(
            appId = prefs[Keys.APP_ID] ?: "",
            userAgentsRaw = prefs[Keys.USER_AGENTS_RAW] ?: UserAgentParser.DEFAULT_USER_AGENTS,
            consentPas = prefs[Keys.CONSENT_PAS] ?: true,
            ccpaString = CcpaOption.fromCode(prefs[Keys.CCPA_STRING] ?: CcpaOption.OPT_OUT.code),
            splashEnabled = prefs[Keys.SPLASH_ENABLED] ?: true,
            returnAdsEnabled = prefs[Keys.RETURN_ADS_ENABLED] ?: true,
            autoInterstitialEnabled = prefs[Keys.AUTO_INTERSTITIAL_ENABLED] ?: false,
            mixedAudience = prefs[Keys.MIXED_AUDIENCE] ?: false,
            childDirected = prefs[Keys.CHILD_DIRECTED] ?: false
        )
    }

    suspend fun saveConfig(config: StartIoConfig) {
        context.startIoConfigDataStore.edit { prefs ->
            prefs[Keys.APP_ID] = config.appId
            prefs[Keys.USER_AGENTS_RAW] = config.userAgentsRaw
            prefs[Keys.CONSENT_PAS] = config.consentPas
            prefs[Keys.CCPA_STRING] = config.ccpaString.code
            prefs[Keys.SPLASH_ENABLED] = config.splashEnabled
            prefs[Keys.RETURN_ADS_ENABLED] = config.returnAdsEnabled
            prefs[Keys.AUTO_INTERSTITIAL_ENABLED] = config.autoInterstitialEnabled
            prefs[Keys.MIXED_AUDIENCE] = config.mixedAudience
            prefs[Keys.CHILD_DIRECTED] = config.childDirected
        }
    }
}
