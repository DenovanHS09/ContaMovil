import java.util.Base64
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

// Evita el worker de agregación Hilt que falla por conflicto de JavaPoet en su classloader.
// Hilt mantiene el procesamiento KSP sin la tarea agregadora experimental.
hilt {
    enableAggregatingTask = false
}

// Recuperar la nueva firma desde los secretos de GitHub Actions.
val releaseKeystoreBase64 = System.getenv("KEYSTORE_BASE64")
val releaseKeystorePassword = System.getenv("KEYSTORE_PASSWORD")
val releaseKeyAlias = System.getenv("KEY_ALIAS")
val releaseKeyPassword = System.getenv("KEY_PASSWORD")

// La clave se almacena únicamente dentro del directorio build.
val releaseKeystoreFile =
    layout.buildDirectory.file("secure-signing/contamovil-release.p12")
        .get().asFile

if (!releaseKeystoreBase64.isNullOrBlank()) {
    val contenido = releaseKeystoreBase64
        .replace("\\s".toRegex(), "")

    val bytes = Base64.getDecoder().decode(contenido)

    releaseKeystoreFile.parentFile.mkdirs()
    releaseKeystoreFile.writeBytes(bytes)
}

android {
    namespace = "com.contamovil"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.contamovil"
        minSdk = 26
        targetSdk = 35

        versionCode = providers.gradleProperty("appVersionCode")
            .orElse("1")
            .get()
            .toInt()

        versionName = providers.gradleProperty("appVersionName")
            .orElse("0.1.0")
            .get()
    }

    signingConfigs {
        create("release") {
            storeFile = releaseKeystoreFile
            storePassword = releaseKeystorePassword.orEmpty()
            keyAlias = releaseKeyAlias.orEmpty()
            keyPassword = releaseKeyPassword.orEmpty()
            storeType = "pkcs12"
        }
    }

    buildTypes {
        debug {
            // Aislar datos y Android Keystore de la instalación de producción.
            applicationIdSuffix = ".debug"
        }

        release {
            signingConfig = signingConfigs.getByName("release")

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

    buildFeatures {
        compose = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
    }
}

dependencies {
    implementation(project(":core:database"))
    // La actividad de transferencia Debug usa SQLCipher directamente para validar la importación.
    debugImplementation(libs.sqlcipher.android)
    implementation(project(":feature:contabilidad"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)

    implementation(libs.hilt.android)
    implementation(libs.hilt.navigation.compose)
    ksp(libs.hilt.compiler)

    debugImplementation(libs.androidx.compose.ui.tooling)
}
