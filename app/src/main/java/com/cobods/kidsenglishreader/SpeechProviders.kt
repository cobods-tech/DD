package com.cobods.kidsenglishreader

/**
 * Speech services are deliberately separated from the reader UI.
 * Production cloud credentials must be short-lived tokens issued by a backend;
 * never put a permanent Azure subscription key in the APK.
 */
data class SpeechVoice(
    val locale: String = "en-US",
    val voiceName: String = "en-US-JennyNeural",
    val rate: Float = 1.0f
)

data class WordAssessment(
    val word: String,
    val accuracyScore: Double?,
    val errorType: String?
)

data class PronunciationResult(
    val overallScore: Double?,
    val words: List<WordAssessment>,
    val providerMessage: String? = null
)

interface TextSpeechProvider {
    suspend fun synthesize(text: String, voice: SpeechVoice): Result<ByteArray>
}

interface PronunciationAssessmentProvider {
    suspend fun assess(audio: ByteArray, referenceText: String, locale: String = "en-US"): Result<PronunciationResult>
}

/**
 * Safe placeholder until the backend token exchange and Azure Speech flow
 * are configured. UI can detect unavailable cloud assessment explicitly.
 */
class CloudSpeechNotConfigured : TextSpeechProvider, PronunciationAssessmentProvider {
    override suspend fun synthesize(text: String, voice: SpeechVoice): Result<ByteArray> =
        Result.failure(IllegalStateException("云端美式语音尚未配置"))

    override suspend fun assess(audio: ByteArray, referenceText: String, locale: String): Result<PronunciationResult> =
        Result.failure(IllegalStateException("发音评估服务尚未配置"))
}
