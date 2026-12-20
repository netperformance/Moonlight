import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("io.github.takahirom.roborazzi")
    id("org.jlleitschuh.gradle.ktlint")
}

ktlint {
    version.set("1.5.0")
    android.set(true)
    // Never lint/format third-party code inside the whisper.cpp submodule
    filter { exclude { it.file.path.contains("whisper.cpp") } }
}

/*
 * Release signing is optional and never committed. Provide either
 *   keystore/keystore.properties  (storeFile, storePassword, keyAlias, keyPassword)
 * or the environment variables MOONLIGHT_STORE_FILE, MOONLIGHT_STORE_PASSWORD,
 * MOONLIGHT_KEY_ALIAS, MOONLIGHT_KEY_PASSWORD. Without them the release APK is unsigned.
 */
val keystoreProps = Properties().apply {
    val f = rootProject.file("keystore/keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
fun signingValue(prop: String, env: String): String? = keystoreProps.getProperty(prop) ?: System.getenv(env)
val releaseStoreFile = signingValue("storeFile", "MOONLIGHT_STORE_FILE") ?: "keystore/release.jks"
val hasReleaseSigning = file(releaseStoreFile).let { if (it.isAbsolute) it else rootProject.file(releaseStoreFile) }.exists() && signingValue("storePassword", "MOONLIGHT_STORE_PASSWORD") != null

android {
    namespace = "de.aaron.moonlight"
    compileSdk = 35
    ndkVersion = "27.2.12479018"

    defaultConfig {
        applicationId = "de.aaron.moonlight"
        minSdk = 26
        targetSdk = 35
        versionCode = 9
        versionName = "0.0.9"
        ndk { abiFilters += listOf("arm64-v8a") }
        externalNativeBuild {
            cmake {
                arguments += listOf(
                    "-DANDROID_STL=c++_static",
                    "-DANDROID_SUPPORT_FLEXIBLE_PAGE_SIZES=ON"
                )
            }
        }
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(releaseStoreFile).let { if (it.isAbsolute) it else rootProject.file(releaseStoreFile) }
                storePassword = signingValue("storePassword", "MOONLIGHT_STORE_PASSWORD")
                keyAlias = signingValue("keyAlias", "MOONLIGHT_KEY_ALIAS")
                keyPassword = signingValue("keyPassword", "MOONLIGHT_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("release")
            externalNativeBuild {
                cmake {
                    // volle Optimierung für whisper.cpp (nicht RelWithDebInfo)
                    arguments += listOf("-DCMAKE_BUILD_TYPE=Release")
                }
            }
        }
        debug {
            applicationIdSuffix = ".debug"
        }
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }

    androidResources {
        noCompress += listOf("tflite", "bin", "onnx")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
    testOptions { unitTests { isIncludeAndroidResources = true } }
    packaging {
        jniLibs { useLegacyPackaging = false }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.core:core-ktx:1.15.0")
    // LiteRT (Nachfolger von TF Lite, 16-KB-Seiten-kompatibel) für YAMNet
    implementation("com.google.ai.edge.litert:litert:1.4.2")
    // ONNX Runtime für EfficientAT mn40_as_ext
    implementation("com.microsoft.onnxruntime:onnxruntime-android:1.22.0")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
    // Screenshot-Tests am PC (Robolectric + Roborazzi), nicht Teil der App
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation("io.github.takahirom.roborazzi:roborazzi:1.40.1")
    testImplementation("io.github.takahirom.roborazzi:roborazzi-compose:1.40.1")
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
