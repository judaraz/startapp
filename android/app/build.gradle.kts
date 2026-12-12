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

// Automatically copy built APKs into apk/ folder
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
