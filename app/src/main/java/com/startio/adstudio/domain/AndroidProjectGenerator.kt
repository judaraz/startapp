package com.startio.adstudio.domain

import com.startio.adstudio.model.GeneratedAndroidFile
import com.startio.adstudio.model.StartIoConfig
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object AndroidProjectGenerator {

    private fun escapeKotlinString(value: String): String =
        value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n")

    private fun escapeXmlAttr(value: String): String =
        value.replace("&", "&amp;")
            .replace("\"", "&quot;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")

    private fun escapeJsonString(value: String): String =
        value.replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
            .replace("\t", "\\t")

    fun exportToZip(files: List<GeneratedAndroidFile>, outputStream: OutputStream) {
        ZipOutputStream(outputStream.buffered()).use { zip ->
            files.forEach { file ->
                zip.putNextEntry(ZipEntry(file.path))
                zip.write(file.content.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
        }
    }

    fun generateFiles(config: StartIoConfig): List<GeneratedAndroidFile> {
        val effectiveAppId = config.appId.trim().ifEmpty { "YOUR_STARTIO_APP_ID" }
        val parsedUas = UserAgentParser.parseCommaSeparatedUserAgents(config.userAgentsRaw)
        val effectiveUasRaw = parsedUas.joinToString(", ")

        val buildGradle = """
            plugins {
                id("com.android.application")
                id("org.jetbrains.kotlin.android")
            }

            base {
                archivesName.set("StartIoAdStudio")
            }

            android {
                namespace = "com.startio.adstudio"
                compileSdk = 35

                defaultConfig {
                    applicationId = "com.startio.adstudio"
                    minSdk = 24
                    targetSdk = 35
                    versionCode = 1
                    versionName = "1.0.0"
                }

                buildTypes {
                    release {
                        isMinifyEnabled = true
                        proguardFiles(
                            getDefaultProguardFile("proguard-android-optimize.txt"),
                            "proguard-rules.pro"
                        )
                    }
                }

                compileOptions {
                    sourceCompatibility = JavaVersion.VERSION_17
                    targetCompatibility = JavaVersion.VERSION_17
                }

                kotlinOptions {
                    jvmTarget = "17"
                }
            }

            dependencies {
                implementation("androidx.core:core-ktx:1.13.1")
                implementation("androidx.appcompat:appcompat:1.7.0")
                implementation("com.google.android.material:material:1.12.0")
                implementation("androidx.constraintlayout:constraintlayout:2.1.4")

                // Start.io In-App Ads SDK 5.3.1 (Maven)
                implementation("com.startapp:inapp-sdk:5.+")
            }

            // Automatically copy built APKs into the project's apk/ folder
            val copyApksToApkFolder = tasks.register("copyApksToApkFolder") {
                doLast {
                    val apkOutDir = rootProject.file("apk")
                    apkOutDir.mkdirs()
                    layout.buildDirectory.dir("outputs/apk").get().asFile
                        .walkTopDown()
                        .filter { it.isFile && it.extension == "apk" }
                        .forEach { apkFile ->
                            apkFile.copyTo(apkOutDir.resolve(apkFile.name), overwrite = true)
                        }
                }
            }

            tasks.matching { it.name == "assembleDebug" || it.name == "assembleRelease" }
                .configureEach { finalizedBy(copyApksToApkFolder) }
        """.trimIndent() + "\n"

        val settingsGradle = """
            pluginManagement {
                repositories {
                    google()
                    mavenCentral()
                    gradlePluginPortal()
                }
            }

            dependencyResolutionManagement {
                repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
                repositories {
                    google()
                    mavenCentral()
                }
            }

            rootProject.name = "StartIoAdStudio"
            include(":app")
        """.trimIndent() + "\n"

        val androidManifest = """
            <?xml version="1.0" encoding="utf-8"?>
            <manifest xmlns:android="http://schemas.android.com/apk/res/android"
                xmlns:tools="http://schemas.android.com/tools">

                <uses-permission android:name="android.permission.INTERNET" />
                <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
                <uses-permission android:name="android.permission.BLUETOOTH" />
                <!-- Required for API 31+ (Android 12+) to access Advertising ID -->
                <uses-permission android:name="android.permission.AD_ID" />

                <application
                    android:allowBackup="true"
                    android:label="Start.io Ad Studio"
                    android:supportsRtl="true"
                    android:theme="@style/Theme.Material3.DayNight.NoActionBar">

                    <!-- Start.io Application ID -->
                    <meta-data
                        android:name="com.startapp.sdk.APPLICATION_ID"
                        android:value="${escapeXmlAttr(effectiveAppId)}" />

                    <!-- Return Ads toggle -->
                    <meta-data
                        android:name="com.startapp.sdk.RETURN_ADS_ENABLED"
                        android:value="${if (config.returnAdsEnabled) "true" else "false"}" />

                    <!-- Splash Ad toggle -->
                    <meta-data
                        android:name="com.startapp.sdk.SPLASH_ENABLED"
                        android:value="${if (config.splashEnabled) "true" else "false"}" />

                    <!-- Google Play Families / Mixed Audience flags -->
                    <meta-data
                        android:name="com.startapp.sdk.MIXED_AUDIENCE"
                        android:value="${if (config.mixedAudience) "true" else "false"}" />
                    <meta-data
                        android:name="com.startapp.sdk.CHILD_DIRECTED"
                        android:value="${if (config.childDirected) "true" else "false"}" />

                    <activity
                        android:name=".MainActivity"
                        android:exported="true">
                        <intent-filter>
                            <action android:name="android.intent.action.MAIN" />
                            <category android:name="android.intent.category.LAUNCHER" />
                        </intent-filter>
                    </activity>
                </application>
            </manifest>
        """.trimIndent() + "\n"

        val userAgentRotatorKt = """
            package com.startio.adstudio

            import android.content.Context
            import android.webkit.WebSettings
            import java.util.concurrent.atomic.AtomicInteger

            /**
             * Thread-safe round-robin User-Agent rotator.
             * Parses comma-separated User-Agent strings safely (ignoring commas inside parentheses
             * like "(KHTML, like Gecko)") and applies the rotated User-Agent before each ad request.
             */
            object UserAgentRotator {
                private val rotationCounter = AtomicInteger(0)
                @Volatile
                private var userAgents: List<String> = emptyList()

                fun updateFromCommaSeparated(rawInput: String) {
                    userAgents = parseCommaSeparated(rawInput)
                    rotationCounter.set(0)
                }

                fun getPoolSize(): Int = userAgents.size

                fun nextUserAgent(context: Context): String {
                    if (userAgents.isEmpty()) {
                        return WebSettings.getDefaultUserAgent(context)
                    }
                    val idx = Math.floorMod(rotationCounter.getAndIncrement(), userAgents.size)
                    val selected = userAgents[idx]
                    applyToRuntime(selected)
                    return selected
                }

                fun peekNextIndex(): Int {
                    if (userAgents.isEmpty()) return 0
                    return Math.floorMod(rotationCounter.get(), userAgents.size)
                }

                private fun applyToRuntime(userAgent: String) {
                    // Applies rotated User-Agent to JVM/Android HttpURLConnection & SDK HTTP stack
                    System.setProperty("http.agent", userAgent)
                }

                fun parseCommaSeparated(raw: String): List<String> {
                    if (raw.isBlank()) return emptyList()
                    val result = mutableListOf<String>()
                    val current = StringBuilder()
                    var depth = 0

                    for (ch in raw) {
                        when {
                            ch == '(' -> {
                                depth++
                                current.append(ch)
                            }
                            ch == ')' -> {
                                if (depth > 0) depth--
                                current.append(ch)
                            }
                            (ch == ',' || ch == '\n') && depth == 0 -> {
                                val candidate = current.toString().trim()
                                if (candidate.isNotEmpty()) result.add(candidate)
                                current.clear()
                            }
                            else -> current.append(ch)
                        }
                    }

                    val tail = current.toString().trim()
                    if (tail.isNotEmpty()) result.add(tail)
                    return result
                }
            }
        """.trimIndent() + "\n"

        val autoInterstitialCall = if (config.autoInterstitialEnabled) {
            "StartAppAd.enableAutoInterstitial()"
        } else {
            "StartAppAd.disableAutoInterstitial()"
        }

        val mainActivityKt = """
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
                    etAppId.setText("${escapeKotlinString(effectiveAppId)}")
                    etUserAgents.setText("${escapeKotlinString(effectiveUasRaw)}")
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
                        // Alternates Interstitial and Rewarded Video by rotation on each trigger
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
                        .setReturnAdsEnabled(${config.returnAdsEnabled})
                        .init()

                    // GDPR Consent (Start.io SDK 5.3.1)
                    StartAppSDK.setUserConsent(
                        this,
                        "pas",
                        System.currentTimeMillis(),
                        ${config.consentPas}
                    )

                    // CCPA Privacy String
                    StartAppSDK.getExtras(this)
                        .edit()
                        .putString("IABUSPrivacy_String", "${config.ccpaString.code}")
                        .apply()

                    $autoInterstitialCall

                    isSdkInitialized = true
                    actionButtonsRow.visibility = View.VISIBLE
                    tvStatus.text = "Initialized App ID: ${'$'}appId | Active UA: ${'$'}{initUa.take(48)}..."

                    // Automatically load Banner, MRec, Cover, and Native ads
                    loadAutomaticPlacements()
                    preloadInterstitial()
                    preloadRewardedVideo()
                }

                private fun loadAutomaticPlacements() {
                    // 1. Automatic Banner Ad (rotated User-Agent applied)
                    UserAgentRotator.nextUserAgent(this)
                    bannerContainer.removeAllViews()
                    bannerContainer.addView(Banner(this))

                    // 2. Automatic MRec 300x250 Ad (rotated User-Agent applied)
                    UserAgentRotator.nextUserAgent(this)
                    mrecContainer.removeAllViews()
                    mrecContainer.addView(Mrec(this))

                    // 3. Automatic Cover 1200x628 Ad (rotated User-Agent applied)
                    UserAgentRotator.nextUserAgent(this)
                    coverContainer.removeAllViews()
                    coverContainer.addView(Cover(this))

                    // 4. Automatic Native Ad (rotated User-Agent applied)
                    val nativeUa = UserAgentRotator.nextUserAgent(this)
                    nativeAd = StartAppNativeAd(this).apply {
                        setPreferences(
                            NativeAdPreferences()
                                .setAdsNumber(1)
                                .setAutoBitmapDownload(true)
                        )
                        loadAd(object : AdEventListener {
                            override fun onReceiveAd(ad: Ad) {
                                val ads = nativeAd?.nativeAds
                                if (!ads.isNullOrEmpty()) {
                                    bindNativeAd(ads[0])
                                }
                            }

                            override fun onFailedToReceiveAd(ad: Ad?) {
                                tvStatus.text = "Native ad failed: ${'$'}{ad?.errorMessage}"
                            }
                        })
                    }

                    tvStatus.text = "Loaded Banner, MRec, Cover & Native (Pool: ${'$'}{UserAgentRotator.getPoolSize()} UAs, Last UA: ${'$'}{nativeUa.take(36)}...)"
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
                                tvRewardCoins.text = "Reward Balance: ${'$'}rewardCoins Coins"
                                Toast.makeText(this@MainActivity, "+50 Reward Coins Granted!", Toast.LENGTH_SHORT).show()
                            }
                        })
                        loadAd(AdMode.REWARDED_VIDEO)
                    }
                }

                private fun showRotatedInterstitial() {
                    if (!isSdkInitialized) return
                    val ua = UserAgentRotator.nextUserAgent(this)
                    tvStatus.text = "Requesting Interstitial | UA: ${'$'}{ua.take(44)}..."
                    StartAppAd.disableAutoInterstitial()
                    val shown = startAppAd?.showAd() ?: false
                    if (!shown) {
                        StartAppAd.showAd(this)
                    }
                    preloadInterstitial()
                }

                private fun showRotatedRewardedVideo() {
                    if (!isSdkInitialized) return
                    val ua = UserAgentRotator.nextUserAgent(this)
                    tvStatus.text = "Requesting Rewarded Video | UA: ${'$'}{ua.take(44)}..."
                    val ad = rewardedAd ?: StartAppAd(this)
                    ad.setVideoListener(object : VideoListener {
                        override fun onVideoCompleted() {
                            rewardCoins += 50
                            tvRewardCoins.text = "Reward Balance: ${'$'}rewardCoins Coins"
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
        """.trimIndent() + "\n"

        val activityMainXml = """
            <?xml version="1.0" encoding="utf-8"?>
            <LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
                android:id="@+id/mainLayout"
                android:layout_width="match_parent"
                android:layout_height="match_parent"
                android:orientation="vertical"
                android:background="#F8FAFC">

                <ScrollView
                    android:layout_width="match_parent"
                    android:layout_height="0dp"
                    android:layout_weight="1"
                    android:padding="16dp">

                    <LinearLayout
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:orientation="vertical">

                        <TextView
                            android:layout_width="wrap_content"
                            android:layout_height="wrap_content"
                            android:text="Start.io Ad Studio"
                            android:textColor="#0F172A"
                            android:textSize="20sp"
                            android:textStyle="bold" />

                        <TextView
                            android:id="@+id/tvRewardCoins"
                            android:layout_width="wrap_content"
                            android:layout_height="wrap_content"
                            android:layout_marginTop="4dp"
                            android:text="Reward Balance: 0 Coins"
                            android:textColor="#16A34A"
                            android:textSize="14sp"
                            android:textStyle="bold" />

                        <EditText
                            android:id="@+id/etAppId"
                            android:layout_width="match_parent"
                            android:layout_height="wrap_content"
                            android:layout_marginTop="12dp"
                            android:hint="Enter Start.io App ID"
                            android:inputType="text"
                            android:padding="12dp" />

                        <EditText
                            android:id="@+id/etUserAgents"
                            android:layout_width="match_parent"
                            android:layout_height="wrap_content"
                            android:layout_marginTop="8dp"
                            android:gravity="top"
                            android:hint="Comma-separated User-Agents for rotation"
                            android:inputType="textMultiLine"
                            android:minLines="3"
                            android:padding="12dp" />

                        <Button
                            android:id="@+id/btnInitializeSdk"
                            android:layout_width="match_parent"
                            android:layout_height="wrap_content"
                            android:layout_marginTop="10dp"
                            android:text="Initialize SDK &amp; Load Ads" />

                        <TextView
                            android:id="@+id/tvStatus"
                            android:layout_width="match_parent"
                            android:layout_height="wrap_content"
                            android:layout_marginTop="8dp"
                            android:text="Enter App ID to start automatic ad placements."
                            android:textColor="#475569"
                            android:textSize="12sp" />

                        <!-- Visible only after App ID is initialized -->
                        <LinearLayout
                            android:id="@+id/actionButtonsRow"
                            android:layout_width="match_parent"
                            android:layout_height="wrap_content"
                            android:layout_marginTop="12dp"
                            android:orientation="horizontal"
                            android:visibility="gone">

                            <Button
                                android:id="@+id/btnInterstitial"
                                android:layout_width="0dp"
                                android:layout_height="wrap_content"
                                android:layout_marginEnd="6dp"
                                android:layout_weight="1"
                                android:text="Interstitial" />

                            <Button
                                android:id="@+id/btnReward"
                                android:layout_width="0dp"
                                android:layout_height="wrap_content"
                                android:layout_marginEnd="6dp"
                                android:layout_weight="1"
                                android:text="Reward" />

                            <Button
                                android:id="@+id/btnAuto"
                                android:layout_width="0dp"
                                android:layout_height="wrap_content"
                                android:layout_weight="1"
                                android:text="Auto" />
                        </LinearLayout>

                        <!-- Native Ad Container -->
                        <LinearLayout
                            android:id="@+id/nativeAdCard"
                            android:layout_width="match_parent"
                            android:layout_height="wrap_content"
                            android:layout_marginTop="16dp"
                            android:background="#FFFFFF"
                            android:orientation="horizontal"
                            android:padding="12dp"
                            android:visibility="gone">

                            <ImageView
                                android:id="@+id/ivNativeIcon"
                                android:layout_width="48dp"
                                android:layout_height="48dp"
                                android:contentDescription="Native ad icon" />

                            <LinearLayout
                                android:layout_width="0dp"
                                android:layout_height="wrap_content"
                                android:layout_marginStart="12dp"
                                android:layout_weight="1"
                                android:orientation="vertical">

                                <TextView
                                    android:id="@+id/tvNativeTitle"
                                    android:layout_width="wrap_content"
                                    android:layout_height="wrap_content"
                                    android:textColor="#0F172A"
                                    android:textStyle="bold" />

                                <TextView
                                    android:id="@+id/tvNativeDesc"
                                    android:layout_width="wrap_content"
                                    android:layout_height="wrap_content"
                                    android:textColor="#475569"
                                    android:textSize="12sp" />
                            </LinearLayout>

                            <Button
                                android:id="@+id/btnNativeCta"
                                android:layout_width="wrap_content"
                                android:layout_height="wrap_content"
                                android:text="Install" />
                        </LinearLayout>

                        <!-- MRec 300x250 Container -->
                        <RelativeLayout
                            android:id="@+id/mrecContainer"
                            android:layout_width="match_parent"
                            android:layout_height="wrap_content"
                            android:layout_marginTop="16dp"
                            android:gravity="center" />

                        <!-- Cover 1200x628 Container -->
                        <RelativeLayout
                            android:id="@+id/coverContainer"
                            android:layout_width="match_parent"
                            android:layout_height="wrap_content"
                            android:layout_marginTop="16dp"
                            android:gravity="center" />
                    </LinearLayout>
                </ScrollView>

                <!-- Automatic Bottom Banner Container -->
                <RelativeLayout
                    android:id="@+id/bannerContainer"
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:gravity="center" />
            </LinearLayout>
        """.trimIndent() + "\n"

        val proguardRules = """
            -keep class com.startapp.** {
                *;
            }
            -keep class com.truenet.** {
                *;
            }
            -keepattributes Exceptions, InnerClasses, Signature, Deprecated, SourceFile, LineNumberTable, *Annotation*, EnclosingMethod
            -dontwarn android.webkit.JavascriptInterface
            -dontwarn com.startapp.**
            -dontwarn com.truenet.**
            -dontwarn org.jetbrains.annotations.**
            -dontwarn com.google.android.gms.**
            -dontwarn org.apache.http.**
            -dontwarn android.net.http.**
        """.trimIndent() + "\n"

        val apkReadme = """
            APK Output Folder (apk/)
            ========================

            Gradle is configured in app/build.gradle.kts (copyApksToApkFolder task) to copy
            compiled APKs directly into this apk/ directory after assembleDebug or
            assembleRelease completes:

              apk/StartIoAdStudio-debug.apk
              apk/StartIoAdStudio-release.apk
        """.trimIndent() + "\n"

        val uaJsonItems = parsedUas.joinToString(",\n    ") { "\"${escapeJsonString(it)}\"" }
        val bundledConfigJson = """
            {
              "appId": "${escapeJsonString(effectiveAppId)}",
              "sdkVersion": "5.3.1",
              "apkOutputDir": "apk/",
              "userAgents": [
                $uaJsonItems
              ],
              "consentPas": ${config.consentPas},
              "ccpaString": "${config.ccpaString.code}",
              "splashEnabled": ${config.splashEnabled},
              "returnAdsEnabled": ${config.returnAdsEnabled}
            }
        """.trimIndent() + "\n"

        val rootBuildGradle = """
            plugins {
                id("com.android.application") version "8.7.3" apply false
                id("org.jetbrains.kotlin.android") version "2.0.21" apply false
            }
        """.trimIndent() + "\n"

        val gradleProperties = """
            org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8
            android.useAndroidX=true
            kotlin.code.style=official
            android.nonTransitiveRClass=true
        """.trimIndent() + "\n"

        val cloudBuildWorkflow = """
            name: Build Android APK

            on:
              push:
                branches: [ main, master ]
              workflow_dispatch:

            jobs:
              build-apk:
                runs-on: ubuntu-latest
                steps:
                  - name: Checkout repository
                    uses: actions/checkout@v4

                  - name: Set up JDK 17
                    uses: actions/setup-java@v5
                    with:
                      distribution: temurin
                      java-version: '17'

                  - name: Accept preinstalled Android SDK licenses
                    run: |
                      mkdir -p "${'$'}ANDROID_HOME/licenses"
                      printf "\n24333f8a63b6825ea9c5514f83c2829b004d1fee" > "${'$'}ANDROID_HOME/licenses/android-sdk-license"
                      printf "\n84831b9409646a918e30573bab4c9c91346d8abd" > "${'$'}ANDROID_HOME/licenses/android-sdk-preview-license"
                      yes | "${'$'}ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" --licenses || true

                  - name: Set up Gradle
                    uses: gradle/actions/setup-gradle@v4
                    with:
                      gradle-version: '8.11.1'

                  - name: Build Debug & Release APKs (outputs to apk/)
                    run: |
                      set -o pipefail
                      if [ -f "settings.gradle.kts" ]; then
                        GRADLE_ARGS=""
                      elif [ -f "android/settings.gradle.kts" ]; then
                        GRADLE_ARGS="-p android"
                      else
                        echo "Error: No Android Gradle project found at repo root or android/." >> "${'$'}GITHUB_STEP_SUMMARY"
                        exit 1
                      fi

                      if ! gradle ${'$'}GRADLE_ARGS assembleDebug --console=plain --stacktrace 2>&1 | tee gradle-debug.log; then
                        echo "### Debug APK Build Error Log" >> "${'$'}GITHUB_STEP_SUMMARY"
                        tail -n 80 gradle-debug.log | sed 's/^/    /' >> "${'$'}GITHUB_STEP_SUMMARY"
                        exit 1
                      fi

                      gradle ${'$'}GRADLE_ARGS assembleRelease --console=plain --stacktrace || true
                      if [ -d "android/apk" ]; then
                        mkdir -p apk
                        cp -f android/apk/*.apk apk/ 2>/dev/null || true
                      fi

                  - name: Upload APK artifacts from apk/
                    uses: actions/upload-artifact@v4
                    with:
                      name: StartIoAdStudio-APKs
                      path: apk/*.apk
        """.trimIndent() + "\n"

        return listOf(
            GeneratedAndroidFile(
                path = "app/src/main/java/com/startio/adstudio/MainActivity.kt",
                language = "kotlin",
                description = "Main Android activity with App ID init, UA rotation, automatic Banner/MRec/Cover/Native, Interstitial, Reward & Auto buttons",
                content = mainActivityKt
            ),
            GeneratedAndroidFile(
                path = "app/src/main/java/com/startio/adstudio/UserAgentRotator.kt",
                language = "kotlin",
                description = "Thread-safe round-robin User-Agent rotation utility parsing comma-separated UAs",
                content = userAgentRotatorKt
            ),
            GeneratedAndroidFile(
                path = "app/src/main/res/layout/activity_main.xml",
                language = "xml",
                description = "Android layout XML containing Banner, MRec, Cover, Native container, and Interstitial/Reward/Auto controls",
                content = activityMainXml
            ),
            GeneratedAndroidFile(
                path = "app/src/main/AndroidManifest.xml",
                language = "xml",
                description = "Manifest with Start.io APPLICATION_ID meta-data, AD_ID permission, and compliance flags",
                content = androidManifest
            ),
            GeneratedAndroidFile(
                path = "build.gradle.kts",
                language = "gradle",
                description = "Root Gradle build file declaring Android Gradle Plugin and Kotlin plugin versions",
                content = rootBuildGradle
            ),
            GeneratedAndroidFile(
                path = "app/build.gradle.kts",
                language = "gradle",
                description = "App-level Gradle config with Maven Central, Start.io SDK 5.+, and copyApksToApkFolder output to apk/",
                content = buildGradle
            ),
            GeneratedAndroidFile(
                path = "settings.gradle.kts",
                language = "gradle",
                description = "Project repositories configuration including mavenCentral()",
                content = settingsGradle
            ),
            GeneratedAndroidFile(
                path = "gradle.properties",
                language = "text",
                description = "Gradle properties enabling AndroidX and JVM build memory",
                content = gradleProperties
            ),
            GeneratedAndroidFile(
                path = "app/proguard-rules.pro",
                language = "proguard",
                description = "Mandatory Start.io ProGuard keep rules for SDK 5.3.1",
                content = proguardRules
            ),
            GeneratedAndroidFile(
                path = "app/src/main/assets/startio_config.json",
                language = "json",
                description = "Bundled Android assets configuration with App ID and User-Agent rotation pool",
                content = bundledConfigJson
            ),
            GeneratedAndroidFile(
                path = ".github/workflows/build-apk.yml",
                language = "yaml",
                description = "Cloud GitHub Actions workflow to compile Debug and Release APKs into apk/",
                content = cloudBuildWorkflow
            ),
            GeneratedAndroidFile(
                path = "apk/README.md",
                language = "text",
                description = "Target APK output folder (apk/) populated automatically by Gradle copyApksToApkFolder",
                content = apkReadme
            )
        )
    }
}
