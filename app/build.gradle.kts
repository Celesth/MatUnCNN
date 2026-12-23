plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.matuncnn.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.matuncnn.app"
        minSdk = 24
        targetSdk = 34
        versionCode = 4
        versionName = "2.2.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        ndk { abiFilters += listOf("arm64-v8a") }
    }

    val keystoreFile = rootProject.file("keystore.properties")
    val props = if (keystoreFile.exists()) {
        keystoreFile.readLines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .mapNotNull { line ->
                val idx = line.indexOf('=')
                if (idx > 0) line.substring(0, idx).trim() to line.substring(idx + 1).trim() else null
            }
            .toMap()
    } else emptyMap()

    val storeFilePath = System.getenv("KEYSTORE_FILE")?.takeIf { it.isNotBlank() } ?: props["storeFile"]
    val storePasswordVal = System.getenv("SIGNING_STORE_PASSWORD")?.takeIf { it.isNotBlank() } ?: props["storePassword"]
    val keyAliasVal = System.getenv("SIGNING_KEY_ALIAS")?.takeIf { it.isNotBlank() } ?: props["keyAlias"]
    val keyPasswordVal = System.getenv("SIGNING_KEY_PASSWORD")?.takeIf { it.isNotBlank() } ?: props["keyPassword"]

    val resolvedStoreFile = storeFilePath?.let { path ->
        val f = file(path)
        if (f.isAbsolute) f else rootProject.file(path)
    }
    val hasReleaseSigning = resolvedStoreFile != null &&
        resolvedStoreFile.exists() &&
        storePasswordVal != null &&
        keyAliasVal != null &&
        keyPasswordVal != null

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = resolvedStoreFile
                storePassword = storePasswordVal
                keyAlias = keyAliasVal
                keyPassword = keyPasswordVal
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfigs.findByName("release")?.let { signingConfig = it }
        }
        debug {
            isDebuggable = true
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    // Core
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)

    // Compose
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    debugImplementation(libs.androidx.ui.tooling)

    // Navigation
    implementation(libs.androidx.navigation.compose)

    // Real-time backdrop blur for the liquid-glass navigation bar
    implementation(libs.haze)

    // Coroutines
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.coroutines.android)

    // Image loading
    implementation(libs.coil.compose)

    // Preferences
    implementation(libs.datastore.preferences)

    // EXIF metadata preservation
    implementation(libs.androidx.exifinterface)

    // Testing
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}
