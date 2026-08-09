plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "kz.snapar.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "kz.snapar.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 3
        versionName = "0.3.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables.useSupportLibrary = true
        val saiBackendUrl = providers.gradleProperty("SNAPAR_SAI_BACKEND_URL").orElse("").get()
        buildConfigField("String", "SAI_BACKEND_URL", "\"${saiBackendUrl.replace("\"", "\\\"")}\"")

        // Snapar API (Cloudflare Worker + D1). Берілмесе, қосымша толық офлайн деректермен жұмыс істейді.
        val apiBaseUrl = providers.gradleProperty("SNAPAR_API_BASE_URL")
            .orElse("https://snapar-sai.snapar.workers.dev").get()
        buildConfigField("String", "API_BASE_URL", "\"${apiBaseUrl.replace("\"", "\\\"")}\"")

        // Google Sign-In веб-клиент id. Құпия емес (ID token-ның aud-ы ретінде тексеріледі).
        // Бос болса — Google батырмасы жасырылады, құрылғы аккаунты қолданылады.
        val googleWebClientId = providers.gradleProperty("SNAPAR_GOOGLE_WEB_CLIENT_ID").orElse("").get()
        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"${googleWebClientId.replace("\"", "\\\"")}\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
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

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.03.00"))
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.datastore:datastore-preferences:1.1.4")
    implementation("io.coil-kt:coil-compose:2.7.0")

    // Google Sign-In (Credential Manager). google-services.json қажет емес — бұл Firebase емес.
    implementation("androidx.credentials:credentials:1.3.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.3.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
