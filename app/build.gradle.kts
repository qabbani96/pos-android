plugins {
    id("com.android.application")
}

android {
    namespace   = "com.pos.cashier"
    compileSdk  = 34

    defaultConfig {
        applicationId = "com.pos.cashier"
        minSdk        = 26          // Android 8.0 — covers all modern POS devices
        targetSdk     = 34
        versionCode   = 1
        versionName   = "1.0.0"

        // ⚠️ Change to your server IP before installing on device
        buildConfigField("String", "BASE_URL", "\"http://10.0.2.2:8080/\"")
    }

    buildTypes {
        getByName("debug") {
            isDebuggable   = true
            isMinifyEnabled = false
        }
        getByName("release") {
            isDebuggable    = false
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    buildFeatures {
        viewBinding = true
        buildConfig = true      // required in AGP 8+ to generate BuildConfig class
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    // ── Android core (Java — no -ktx variants) ────────────────────────────────
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("com.google.android.material:material:1.11.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("androidx.cardview:cardview:1.0.0")

    // ── Lifecycle: ViewModel + LiveData (Java API, no -ktx) ───────────────────
    implementation("androidx.lifecycle:lifecycle-viewmodel:2.7.0")
    implementation("androidx.lifecycle:lifecycle-livedata:2.7.0")
    implementation("androidx.activity:activity:1.8.2")

    // ── Network ───────────────────────────────────────────────────────────────
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")

    // ── Secure JWT storage ────────────────────────────────────────────────────
    implementation("androidx.security:security-crypto:1.1.0-alpha06")

    // ── Camera barcode scanning (ZXing — used for the in-app scan button) ─────
    implementation("com.journeyapps:zxing-android-embedded:4.3.0")
}
