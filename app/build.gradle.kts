
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

android {
    namespace = "com.contamovil"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.contamovil"
        minSdk = 26
        targetSdk = 35

        // VersionCode configurable desde GitHub Actions
        versionCode = providers.gradleProperty("appVersionCode")
            .orElse("1")
            .get()
            .toInt()

        // VersionName configurable desde GitHub Actions
        versionName = providers.gradleProperty("appVersionName")
            .orElse("0.1.0")
            .get()
    }

    signingConfigs {
        getByName("debug") {
            storeFile = file("contamovil-debug.p12")
            storePassword = "android"
            keyAlias = "contamovil"
            keyPassword = "android"
            storeType = "pkcs12"
        }
    }

    buildTypes {
        release {
            // Firma de prueba para distribución controlada
            signingConfig = signingConfigs.getByName("debug")

            isMinifyEnabled = true

            proguardFiles(
                getDefaultProguardFile(
                    "proguard-android-optimize.txt"
                ),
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

    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(project(":core:database"))
    implementation(project(":feature:contabilidad"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    debugImplementation(libs.androidx.compose.ui.tooling)
}
