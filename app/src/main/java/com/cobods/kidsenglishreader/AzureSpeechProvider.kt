package com.cobods.kidsenglishreader

import com.microsoft.cognitiveservices.speech.AudioConfig
import com.microsoft.cognitiveservices.speech.CancellationDetails
import com.microsoft.cognitiveservices.speech.PronunciationAssessmentConfig
import com.microsoft.cognitiveservices.speech.PronunciationAssessmentGranularity
import com.microsoft.cognitiveservices.speech.PronunciationAssessmentGradingSystem
import com.microsoft.cognitiveservices.speech.PronunciationAssessmentResult
import com.microsoft.cognitiveservices.speech.ResultReason
import com.microsoft.cognitiveservices.speech.SpeechConfig
import com.microsoft.cognitiveservices.speech.SpeechRecognizer
import com.microsoft.cognitiveservices.speech.SpeechSynthesizer
import com.microsoft.cognitiveservices.speech.SpeechSynthesisCancellationDetails
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URI

/**
 * Azure Speech 实现：文本转语音 + 发音评估。
 * 配置来自 [SpeechSettings]，密钥不写死在代码里。
 */
class AzureSpeechProvider(val settings: SpeechSettings) :
    TextSpeechProvider, PronunciationAssessmentProvider {

    private fun buildConfig(): SpeechConfig {
        val config = if (settings.endpoint.isNotBlank()) {
            SpeechConfig.fromEndpoint(URI(settings.endpoint.trim()), settings.key)
        } else {
            SpeechConfig.fromSubscription(settings.key, settings.region)
        }
        config.speechSynthesisVoiceName = settings.voiceName
        return config
    }

    override suspend fun synthesize(text: String, voice: SpeechVoice): Result<ByteArray> =
        withContext(Dispatchers.IO) {
            if (!settings.isConfigured) {
                return@withContext Result.failure(IllegalStateException("未配置 Azure 语音"))
            }
            var config: SpeechConfig? = null
            var synthesizer: SpeechSynthesizer? = null
            try {
                config = buildConfig()
                synthesizer = SpeechSynthesizer(config, AudioConfig.fromDefaultSpeakerOutput())
                val result = synthesizer.speakTextAsync(text).get()
                when (result.reason) {
                    ResultReason.SynthesizingAudioCompleted -> Result.success(result.audioData)
                    ResultReason.SynthesisCanceled -> {
                        val details = SpeechSynthesisCancellationDetails.fromResult(result)
                        Result.failure(IllegalStateException("朗读被取消：" + (details.errorDetails ?: details.reason.toString())))
                    }
                    else -> Result.failure(IllegalStateException("朗读失败：${result.reason}"))
                }
            } catch (e: Exception) {
                Result.failure(e)
            } finally {
                synthesizer?.close()
                config?.close()
            }
        }

    override suspend fun assess(
        audio: ByteArray,
        referenceText: String,
        locale: String,
    ): Result<PronunciationResult> = withContext(Dispatchers.IO) {
        if (!settings.isConfigured) {
            return@withContext Result.failure(IllegalStateException("未配置 Azure 语音"))
        }
        var config: SpeechConfig? = null
        var audioConfig: AudioConfig? = null
        var recognizer: SpeechRecognizer? = null
        var tempFile: File? = null
        try {
            config = buildConfig()
            config.speechRecognitionLanguage = locale
            tempFile = File(System.getProperty("java.io.tmpdir"), "assess-${System.nanoTime()}.m4a")
            tempFile.writeBytes(audio)
            audioConfig = AudioConfig.fromWavFileInput(tempFile.absolutePath)
            recognizer = SpeechRecognizer(config, audioConfig)

            val assessmentConfig = PronunciationAssessmentConfig(
                referenceText,
                PronunciationAssessmentGradingSystem.HundredMark,
                PronunciationAssessmentGranularity.Phoneme,
                true
            )
            assessmentConfig.applyTo(recognizer)

            val result = recognizer.recognizeOnceAsync().get()
            when (result.reason) {
                ResultReason.RecognizedSpeech -> {
                    val pa = PronunciationAssessmentResult.fromResult(result)
                    val words = pa.words.map { w ->
                        WordAssessment(
                            word = w.word,
                            accuracyScore = w.accuracyScore,
                            errorType = w.errorType
                        )
                    }
                    Result.success(
                        PronunciationResult(
                            overallScore = pa.pronunciationScore,
                            words = words,
                            providerMessage = null
                        )
                    )
                }
                ResultReason.NoMatch -> Result.failure(IllegalStateException("没识别到有效发音，请再读一次"))
                ResultReason.RecognitionCanceled -> {
                    val details = CancellationDetails.fromResult(result)
                    Result.failure(IllegalStateException("评测被取消：" + (details.errorDetails ?: details.reason.toString())))
                }
                else -> Result.failure(IllegalStateException("评测失败：${result.reason}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            recognizer?.close()
            audioConfig?.close()
            config?.close()
            tempFile?.delete()
        }
    }
}
