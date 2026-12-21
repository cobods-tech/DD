package com.cobods.kidsenglishreader

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.speechDataStore by preferencesDataStore(name = "speech_settings")

/**
 * 朗读与评测的可调配置。密钥只保存在本机设备上，不写入 APK、不提交 Git；
 * 首次启动用 BuildConfig（来自被忽略的 local.properties）作为默认值。
 */
data class SpeechSettings(
    val key: String = "",
    val region: String = "",
    val endpoint: String = "",
    val voiceName: String = "",
    val rate: Float = 1.0f,
) {
    val isConfigured: Boolean
        get() = key.isNotBlank() && (region.isNotBlank() || endpoint.isNotBlank())
}

object SpeechSettingsStore {
    private val KEY = stringPreferencesKey("azure_key")
    private val REGION = stringPreferencesKey("azure_region")
    private val ENDPOINT = stringPreferencesKey("azure_endpoint")
    private val VOICE = stringPreferencesKey("voice_name")
    private val RATE = stringPreferencesKey("speech_rate")

    fun flow(context: Context): Flow<SpeechSettings> = context.speechDataStore.data.map { p ->
        SpeechSettings(
            key = p[KEY] ?: BuildConfig.DEFAULT_AZURE_KEY,
            region = p[REGION] ?: BuildConfig.DEFAULT_AZURE_REGION,
            endpoint = p[ENDPOINT] ?: BuildConfig.DEFAULT_AZURE_ENDPOINT,
            voiceName = (p[VOICE] ?: BuildConfig.DEFAULT_VOICE_NAME).ifBlank { "en-US-JennyNeural" },
            rate = p[RATE]?.toFloatOrNull() ?: BuildConfig.DEFAULT_SPEECH_RATE.toFloatOrNull() ?: 1.0f,
        )
    }

    suspend fun get(context: Context): SpeechSettings = flow(context).first()

    suspend fun save(context: Context, settings: SpeechSettings) {
        context.speechDataStore.edit { p ->
            p[KEY] = settings.key.trim()
            p[REGION] = settings.region.trim()
            p[ENDPOINT] = settings.endpoint.trim()
            p[VOICE] = settings.voiceName.trim()
            p[RATE] = settings.rate.toString()
        }
    }
}
