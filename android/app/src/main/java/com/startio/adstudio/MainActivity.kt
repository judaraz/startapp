package com.startio.adstudio

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.startapp.sdk.ads.banner.Banner
import com.startapp.sdk.ads.banner.Cover
import com.startapp.sdk.ads.banner.Mrec
import com.startapp.sdk.ads.nativead.NativeAdDetails
import com.startapp.sdk.ads.nativead.NativeAdPreferences
import com.startapp.sdk.ads.nativead.StartAppNativeAd
import com.startapp.sdk.adsbase.Ad
import com.startapp.sdk.adsbase.StartAppAd
import com.startapp.sdk.adsbase.StartAppAd.AdMode
import com.startapp.sdk.adsbase.StartAppSDK
import com.startapp.sdk.adsbase.adlisteners.AdEventListener
import com.startapp.sdk.adsbase.adlisteners.VideoListener

class MainActivity : AppCompatActivity() {

    private lateinit var etAppId: EditText
    private lateinit var etUserAgents: EditText
    private lateinit var btnInitializeSdk: Button
    private lateinit var actionButtonsRow: LinearLayout
    private lateinit var btnInterstitial: Button
    private lateinit var btnReward: Button
    private lateinit var btnAuto: Button
    private lateinit var tvStatus: TextView
    private lateinit var tvRewardCoins: TextView

    private lateinit var bannerContainer: RelativeLayout
    private lateinit var mrecContainer: RelativeLayout
    private lateinit var coverContainer: RelativeLayout
    private lateinit var nativeAdCard: LinearLayout
    private lateinit var tvNativeTitle: TextView
    private lateinit var tvNativeDesc: TextView
    private lateinit var ivNativeIcon: ImageView
    private lateinit var btnNativeCta: Button

    private var startAppAd: StartAppAd? = null
    private var rewardedAd: StartAppAd? = null
    private var nativeAd: StartAppNativeAd? = null

    private var isSdkInitialized = false
    private var autoTurnIsReward = false
    private var rewardCoins = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        bindViews()
        prefillDefaults()
        setupListeners()
    }

    private fun bindViews() {
        etAppId = findViewById(R.id.etAppId)
        etUserAgents = findViewById(R.id.etUserAgents)
        btnInitializeSdk = findViewById(R.id.btnInitializeSdk)
        actionButtonsRow = findViewById(R.id.actionButtonsRow)
        btnInterstitial = findViewById(R.id.btnInterstitial)
        btnReward = findViewById(R.id.btnReward)
        btnAuto = findViewById(R.id.btnAuto)
        tvStatus = findViewById(R.id.tvStatus)
        tvRewardCoins = findViewById(R.id.tvRewardCoins)

        bannerContainer = findViewById(R.id.bannerContainer)
        mrecContainer = findViewById(R.id.mrecContainer)
        coverContainer = findViewById(R.id.coverContainer)
        nativeAdCard = findViewById(R.id.nativeAdCard)
        tvNativeTitle = findViewById(R.id.tvNativeTitle)
        tvNativeDesc = findViewById(R.id.tvNativeDesc)
        ivNativeIcon = findViewById(R.id.ivNativeIcon)
        btnNativeCta = findViewById(R.id.btnNativeCta)
    }

    private fun prefillDefaults() {
        etUserAgents.setText(
            "Mozilla/5.0 (Linux; Android 15; Pixel 9 Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.6778.135 Mobile Safari/537.36, " +
            "Mozilla/5.0 (Linux; Android 14; SM-S928B) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.6723.102 Mobile Safari/537.36"
        )
        actionButtonsRow.visibility = View.GONE
    }

    private fun setupListeners() {
        btnInitializeSdk.setOnClickListener {
            val appId = etAppId.text.toString().trim()
            if (appId.isEmpty()) {
                Toast.makeText(this, "Please enter a valid Start.io App ID", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            UserAgentRotator.updateFromCommaSeparated(etUserAgents.text.toString())
            initializeStartIoSdk(appId)
        }

        btnInterstitial.setOnClickListener {
            showRotatedInterstitial()
        }

        btnReward.setOnClickListener {
            showRotatedRewardedVideo()
        }

        btnAuto.setOnClickListener {
            if (autoTurnIsReward) {
                showRotatedRewardedVideo()
            } else {
                showRotatedInterstitial()
            }
            autoTurnIsReward = !autoTurnIsReward
        }
    }

    private fun initializeStartIoSdk(appId: String) {
        val initUa = UserAgentRotator.nextUserAgent(this)
        StartAppSDK.initParams(this, appId)
            .setReturnAdsEnabled(true)
            .init()

        StartAppSDK.setUserConsent(
            this,
            "pas",
            System.currentTimeMillis(),
            true
        )

        StartAppSDK.getExtras(this)
            .edit()
            .putString("IABUSPrivacy_String", "1YNN")
            .apply()

        isSdkInitialized = true
        actionButtonsRow.visibility = View.VISIBLE
        tvStatus.text = "Initialized App ID: $appId | Active UA: ${initUa.take(48)}..."

        loadAutomaticPlacements()
        preloadInterstitial()
        preloadRewardedVideo()
    }

    private fun loadAutomaticPlacements() {
        UserAgentRotator.nextUserAgent(this)
        bannerContainer.removeAllViews()
        bannerContainer.addView(Banner(this))

        UserAgentRotator.nextUserAgent(this)
        mrecContainer.removeAllViews()
        mrecContainer.addView(Mrec(this))

        UserAgentRotator.nextUserAgent(this)
        coverContainer.removeAllViews()
        coverContainer.addView(Cover(this))

        val nativeUa = UserAgentRotator.nextUserAgent(this)
        nativeAd = StartAppNativeAd(this).apply {
            setPreferences(
                NativeAdPreferences()
                    .setAdsNumber(1)
                    .setAutoBitmapDownload(true)
                    .setPrimaryImageSize(4)
            )
            loadAd(object : AdEventListener {
            override fun onReceiveAd(ad: Ad) {
                val ads = nativeAd?.nativeAds
                if (!ads.isNullOrEmpty()) {
                    bindNativeAd(ads[0])
                }
            }

            override fun onFailedToReceiveAd(ad: Ad?) {
                tvStatus.text = "Native ad failed: ${ad?.errorMessage}"
            }
            })
        }

        tvStatus.text = "Loaded Banner, MRec, Cover & Native (Pool: ${UserAgentRotator.getPoolSize()} UAs, Last UA: ${nativeUa.take(36)}...)"
    }

    private fun bindNativeAd(details: NativeAdDetails) {
        nativeAdCard.visibility = View.VISIBLE
        tvNativeTitle.text = details.title
        tvNativeDesc.text = details.description
        details.imageBitmap?.let { ivNativeIcon.setImageBitmap(it) }
        btnNativeCta.text = if (details.campaignAction?.toString() == "LAUNCH_APP") "Open" else "Install"
        details.registerViewForInteraction(nativeAdCard)
    }

    private fun preloadInterstitial() {
        UserAgentRotator.nextUserAgent(this)
        startAppAd = StartAppAd(this).apply {
            loadAd(AdMode.AUTOMATIC)
        }
    }

    private fun preloadRewardedVideo() {
        UserAgentRotator.nextUserAgent(this)
        rewardedAd = StartAppAd(this).apply {
            setVideoListener(object : VideoListener {
                override fun onVideoCompleted() {
                    rewardCoins += 50
                    tvRewardCoins.text = "Reward Balance: $rewardCoins Coins"
                    Toast.makeText(this@MainActivity, "+50 Reward Coins Granted!", Toast.LENGTH_SHORT).show()
                }
            })
            loadAd(AdMode.REWARDED_VIDEO)
        }
    }

    private fun showRotatedInterstitial() {
        if (!isSdkInitialized) return
        val ua = UserAgentRotator.nextUserAgent(this)
        tvStatus.text = "Requesting Interstitial | UA: ${ua.take(44)}..."
        StartAppAd.disableAutoInterstitial()
        val shown = startAppAd?.showAd() ?: StartAppAd.showAd(this)
        if (!shown) {
            StartAppAd.showAd(this)
        }
        preloadInterstitial()
    }

    private fun showRotatedRewardedVideo() {
        if (!isSdkInitialized) return
        val ua = UserAgentRotator.nextUserAgent(this)
        tvStatus.text = "Requesting Rewarded Video | UA: ${ua.take(44)}..."
        val ad = rewardedAd ?: StartAppAd(this)
        ad.setVideoListener(object : VideoListener {
            override fun onVideoCompleted() {
                rewardCoins += 50
                tvRewardCoins.text = "Reward Balance: $rewardCoins Coins"
                Toast.makeText(this@MainActivity, "+50 Reward Coins Granted!", Toast.LENGTH_SHORT).show()
            }
        })
        if (!ad.showAd()) {
            ad.loadAd(AdMode.REWARDED_VIDEO, object : AdEventListener {
                override fun onReceiveAd(loadedAd: Ad) {
                    ad.showAd()
                }
                override fun onFailedToReceiveAd(failedAd: Ad?) {
                    tvStatus.text = "Rewarded video unavailable"
                }
            })
        }
        preloadRewardedVideo()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        StartAppAd.onBackPressed(this)
        super.onBackPressed()
    }
}
