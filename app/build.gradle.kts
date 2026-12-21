import java.util.Properties
import java.io.File

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// 本地配置（local.properties 已被 .gitignore 忽略，不提交密钥）。
// 设备上也可在应用内“语音设置”里随时修改并保存。
val localProperties = Properties().apply {
    val localFile = File(rootDir, "local.properties")
    if (localFile.exists()) localFile.inputStream().use { load(it) }
}

android {
    namespace = "com.cobods.kidsenglishreader"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.cobods.kidsenglishreader"
        minSdk = 26
        targetSdk = 35
        versionCode = 3
        versionName = "1.2.0"

        buildConfigField("String", "DEFAULT_AZURE_KEY", "\"${localProperties.getProperty("AZURE_SPEECH_KEY", "")}\"")
        buildConfigField("String", "DEFAULT_AZURE_REGION", "\"${localProperties.getProperty("AZURE_SPEECH_REGION", "")}\"")
        buildConfigField("String", "DEFAULT_AZURE_ENDPOINT", "\"${localProperties.getProperty("AZURE_SPEECH_ENDPOINT", "")}\"")
        buildConfigField("String", "DEFAULT_VOICE_NAME", "\"${localProperties.getProperty("AZURE_VOICE_NAME", "en-US-JennyNeural")}\"")
        buildConfigField("String", "DEFAULT_SPEECH_RATE", "\"${localProperties.getProperty("AZURE_SPEECH_RATE", "1.0")}\"")
    }

    signingConfigs {
        create("release") {
            storeFile = file(System.getenv("ANDROID_KEYSTORE_PATH") ?: "missing-keystore.jks")
            storePassword = System.getenv("ANDROID_KEYSTORE_PASSWORD") ?: ""
            keyAlias = System.getenv("ANDROID_KEY_ALIAS") ?: "xiaoduobao"
            keyPassword = System.getenv("ANDROID_KEY_PASSWORD") ?: ""
        }
    }

    buildTypes {
        getByName("release") {
            signingConfig = signingConfigs.getByName("release")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.navigation:navigation-compose:2.8.5")
    implementation("androidx.documentfile:documentfile:1.0.1")
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.microsoft.cognitiveservices.speech:client-sdk:1.42.0")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
