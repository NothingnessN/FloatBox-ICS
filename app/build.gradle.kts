plugins {
    id("com.android.application")
}

android {
    compileSdkVersion(31) // Java 8 uyumlu AGP için yeterli (ICS için targetSdk 15 kullanıyoruz)
    
    // AGP 4.2.2'de namespace yok, package AndroidManifest.xml'de tanımlı
    // NDK kullanmıyoruz (sadece Java/Kotlin)
    // NOT: compileSdk sadece derleme için, targetSdk ve minSdk ayrı (ICS için 15)

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }

    defaultConfig {
        applicationId = "com.floatboxics.nothingnessn"
        minSdkVersion(15)
        targetSdkVersion(15) // ICS (Android 4.0.4) için optimize edildi - Galaxy Trend
        versionCode = 1
        versionName = "1.0.0"

        // Core library desugaring için multidex'i etkinleştir.
        multiDexEnabled = true
    }

    buildTypes {
        getByName("release") {
            // TODO: Add your own signing config for the release build.
            // Signing with the debug keys for now.
            signingConfig = signingConfigs.getByName("debug")
            // ICS (Galaxy Trend) için minify ve shrink kapalı
            // minifyEnabled false olduğu için shrinkResources da false olmalı
            isMinifyEnabled = false
            isShrinkResources = false
        }
        getByName("debug") {
            isMinifyEnabled = false
            isShrinkResources = false
        }
    }

    // Lint ayarları - ICS (API 15) için Google Play gereksinimlerini ignore et
    lintOptions {
        isAbortOnError = false // Lint hatalarında build'i durdurma
        isCheckReleaseBuilds = false // Release build için lint'i tamamen kapat
        isIgnoreWarnings = true // Tüm lint uyarılarını ignore et
        disable("ExpiredTargetSdkVersion") // targetSdk 15 hatasını ignore et
    }
}

// ICS (API 15) için AndroidX kütüphanelerini eski versiyonlara zorla
configurations.all {
    resolutionStrategy {
        force("androidx.lifecycle:lifecycle-runtime:2.6.2")
        force("androidx.lifecycle:lifecycle-livedata:2.6.2")
        force("androidx.lifecycle:lifecycle-livedata-core:2.6.2")
        force("androidx.lifecycle:lifecycle-livedata-core-ktx:2.6.2")
        force("androidx.lifecycle:lifecycle-viewmodel:2.6.2")
        force("androidx.lifecycle:lifecycle-viewmodel-savedstate:2.6.2")
        force("androidx.lifecycle:lifecycle-process:2.6.2")
        force("androidx.fragment:fragment:1.6.2")
        force("androidx.activity:activity:1.8.2")
        force("androidx.core:core:1.12.0")
        force("androidx.core:core-ktx:1.12.0")
        force("androidx.window:window:1.1.0")
        force("androidx.window:window-java:1.1.0")
    }
}

dependencies {
    // Multidex desteği için gerekli bağımlılık.
    implementation("androidx.multidex:multidex:2.0.1")
}
