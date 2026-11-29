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
        // El workflow de releases puede inyectar la versión sin modificar el código fuente.
        // Las compilaciones de desarrollo conservan estos valores predeterminados.
        versionCode = providers.gradleProperty("appVersionCode").orElse("1").get().toInt()
        versionName = providers.gradleProperty("appVersionName").orElse("0.1.0").get()
    }

    // Firma fija de depuración: todas las compilaciones llevan la misma firma,
    // así Android permite instalar una versión encima de otra sin perder datos.
    // (Solo para pruebas. Para publicar en Play Store se usará otra clave privada.)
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
            // Conserva la misma firma que las APK de pruebas para permitir actualizar
            // la instalación existente sin desinstalar ni perder los datos locales.
            // Esta clave es de pruebas; para distribución pública/Play Store debe
            // migrarse a una clave privada protegida en GitHub Secrets.
            signingConfig = signingConfigs.getByName("debug")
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
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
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
