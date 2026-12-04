plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.munish.batterybuddy"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.munish.batterybuddy"
        minSdk = 26
        targetSdk = 35
        versionCode = 3
        versionName = "1.2"
        // English only; drops library translations to keep the APK small.
        resourceConfigurations += "en"
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
    }

    signingConfigs {
        create("release") {
            // Key comes from CI secrets (BB_KEYSTORE_B64 etc.) or a throwaway key made at build time.
            val ks = System.getenv("BB_KEYSTORE_PATH")
            if (ks != null) {
                storeFile = file(ks)
                storePassword = System.getenv("BB_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("BB_KEY_ALIAS")
                keyPassword = System.getenv("BB_KEY_PASSWORD")
            } else {
                initWith(getByName("debug"))
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("release")
            vcsInfo { include = false }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
        freeCompilerArgs += listOf("-Xno-param-assertions", "-Xno-call-assertions", "-Xno-receiver-assertions")
    }
    buildFeatures { compose = true; buildConfig = false }
    dependenciesInfo { includeInApk = false; includeInBundle = false }
    lint {
        // Report problems without failing the release build.
        abortOnError = false
        checkReleaseBuilds = true
    }
    packaging {
        resources.excludes += setOf(
            "META-INF/*.version",
            "DebugProbesKt.bin",
            "kotlin/**",
            "kotlin-tooling-metadata.json",
            "META-INF/*.kotlin_module",
        )
    }
}

dependencies {
    val bom = platform("androidx.compose:compose-bom:2025.04.00")
    implementation(bom)
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    debugImplementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.core:core-ktx:1.15.0")
}
