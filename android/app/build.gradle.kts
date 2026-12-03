plugins {
    id("com.android.application")
    id("com.google.gms.google-services")
    // The Flutter Gradle Plugin must be applied after the Android and Kotlin Gradle plugins.
    id("dev.flutter.flutter-gradle-plugin")
}

android {
    namespace = "com.aistudio.doctorcare.kxmpzq"
    compileSdk = 36
    ndkVersion = flutter.ndkVersion

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    defaultConfig {
        applicationId = "com.aistudio.doctorcare.kxmpzq"
        minSdk = 24
        targetSdk = 36
        versionCode = flutter.versionCode
        versionName = flutter.versionName
    }

    signingConfigs {
        val releaseStorePath = providers.environmentVariable("ANDROID_KEYSTORE_PATH").orNull
        val releaseStorePassword = providers.environmentVariable("ANDROID_KEYSTORE_PASSWORD").orNull
        val releaseKeyAlias = providers.environmentVariable("ANDROID_KEY_ALIAS").orNull
        val releaseKeyPassword = providers.environmentVariable("ANDROID_KEY_PASSWORD").orNull
        val releaseSigningValues = listOf(
            releaseStorePath,
            releaseStorePassword,
            releaseKeyAlias,
            releaseKeyPassword,
        )
        val hasReleaseSigningValues = releaseSigningValues.any { !it.isNullOrBlank() }

        if (hasReleaseSigningValues) {
            if (releaseSigningValues.any { it.isNullOrBlank() }) {
                throw GradleException(
                    "Set ANDROID_KEYSTORE_PATH, ANDROID_KEYSTORE_PASSWORD, " +
                        "ANDROID_KEY_ALIAS, and ANDROID_KEY_PASSWORD together.",
                )
            }
            create("releaseSigning") {
                storeFile = rootProject.file(requireNotNull(releaseStorePath))
                storePassword = requireNotNull(releaseStorePassword)
                keyAlias = requireNotNull(releaseKeyAlias)
                keyPassword = requireNotNull(releaseKeyPassword)
            }
        } else {
            val repoDebugKeystore = rootProject.file("../debug.keystore")
            if (repoDebugKeystore.exists()) {
                create("releaseSigning") {
                    storeFile = repoDebugKeystore
                    storePassword = "android"
                    keyAlias = "androiddebugkey"
                    keyPassword = "android"
                }
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("releaseSigning")
                ?: signingConfigs.getByName("debug")
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17
    }
}

flutter {
    source = "../.."
}
