package com.hackathon.parentalcontrols.data.ai

import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.ai.DownloadStatus
import com.google.firebase.ai.InferenceMode
import com.google.firebase.ai.InferenceSource
import com.google.firebase.ai.OnDeviceConfig
import com.google.firebase.ai.OnDeviceModelStatus
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.appcheck.FirebaseAppCheck
import com.hackathon.parentalcontrols.BuildConfig
import com.hackathon.parentalcontrols.domain.ai.AiExplanationProvider
import com.hackathon.parentalcontrols.domain.ai.LocalFirstResult
import com.hackathon.parentalcontrols.domain.ai.ModelLocation
import com.hackathon.parentalcontrols.domain.ai.OnDeviceState
import com.hackathon.parentalcontrols.domain.ai.QuotaExceededException

/**
 * Gemini through Firebase AI Logic with App Check. No secret key lives in the APK. Needs network and
 * Firebase configuration (gradle properties firebase.projectId / firebase.appId / firebase.apiKey /
 * gemini.model); without them [isConfigured] is false and the app uses the offline explainer.
 * Only text the caller supplies is sent; callers send public evidence and an age band only.
 */
@OptIn(PublicPreviewAPI::class)
class FirebaseGeminiProvider(private val context: Context) : AiExplanationProvider {
    override val modelVersion: String = BuildConfig.GEMINI_MODEL
    override val isConfigured: Boolean = listOf(BuildConfig.FIREBASE_PROJECT_ID, BuildConfig.FIREBASE_APP_ID,
        BuildConfig.FIREBASE_API_KEY, BuildConfig.GEMINI_MODEL).none { it.isBlank() }

    private val app: FirebaseApp? by lazy {
        if (!isConfigured) return@lazy null
        val a = FirebaseApp.getApps(context).firstOrNull() ?: FirebaseApp.initializeApp(
            context,
            FirebaseOptions.Builder().setProjectId(BuildConfig.FIREBASE_PROJECT_ID).setApplicationId(BuildConfig.FIREBASE_APP_ID)
                .setApiKey(BuildConfig.FIREBASE_API_KEY).build(),
        )
        FirebaseAppCheck.getInstance(a).installAppCheckProviderFactory(AppCheckProviders.factory())
        a
    }

    override suspend fun generate(prompt: String, system: String, grounded: Boolean): String {
        val firebase = checkNotNull(app) { "AI is not configured" }
        return mapErrors { call(firebase, prompt, system, grounded) }
    }

    // Quota/rate-limit responses must not be retried; map them so the guard can pause AI.
    private inline fun <T> mapErrors(block: () -> T): T {
        try {
            return block()
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            val text = (e::class.java.simpleName + " " + e.message).lowercase()
            if ("quota" in text || "429" in text || "resource_exhausted" in text || "rate limit" in text) throw QuotaExceededException(e.message)
            throw e
        }
    }

    /** Hybrid model: Gemini Nano on the device when supported, the same cloud model otherwise. */
    private fun hybridModel(firebase: FirebaseApp, system: String) =
        Firebase.ai(firebase, backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = BuildConfig.GEMINI_MODEL,
            generationConfig = generationConfig { responseMimeType = "application/json"; temperature = 0.2f; maxOutputTokens = 6000 },
            systemInstruction = content { text(system) },
            onDeviceConfig = OnDeviceConfig(mode = InferenceMode.PREFER_ON_DEVICE, maxOutputTokens = 600, temperature = 0.2f),
        )

    override suspend fun generateLocalFirst(prompt: String, system: String): LocalFirstResult {
        val firebase = checkNotNull(app) { "AI is not configured" }
        return mapErrors {
            // The on-device model may ignore systemInstruction, so the rules are also placed in the prompt.
            val r = hybridModel(firebase, system).generateContent(system + "\n\n" + prompt)
            val where = if (r.inferenceSource == InferenceSource.ON_DEVICE) ModelLocation.ON_DEVICE else ModelLocation.CLOUD
            LocalFirstResult(r.text ?: error("Empty response"), where)
        }
    }

    override suspend fun onDeviceStatus(): OnDeviceState {
        val firebase = app ?: return OnDeviceState.UNSUPPORTED
        return try {
            when (hybridModel(firebase, "").onDeviceExtension?.checkStatus()) {
                OnDeviceModelStatus.AVAILABLE -> OnDeviceState.AVAILABLE
                OnDeviceModelStatus.DOWNLOADING -> OnDeviceState.DOWNLOADING
                OnDeviceModelStatus.DOWNLOADABLE -> OnDeviceState.DOWNLOADABLE
                else -> OnDeviceState.UNSUPPORTED
            }
        } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (_: Exception) { OnDeviceState.UNSUPPORTED }
    }

    override suspend fun prepareOnDevice() {
        val firebase = app ?: return
        try {
            val ext = hybridModel(firebase, "").onDeviceExtension ?: return
            if (ext.checkStatus() == OnDeviceModelStatus.DOWNLOADABLE) {
                ext.download().collect { st -> if (st is DownloadStatus.DownloadFailed) android.util.Log.w("OnDevice", "download failed") }
            }
        } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (_: Exception) { /* cloud fallback keeps working */ }
    }

    private suspend fun call(firebase: FirebaseApp, prompt: String, system: String, grounded: Boolean): String {
        val model = Firebase.ai(firebase, backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = BuildConfig.GEMINI_MODEL,
            generationConfig = generationConfig { if (!grounded) responseMimeType = "application/json"; temperature = 0.2f; maxOutputTokens = 6000 },
            systemInstruction = content { text(system) },
            tools = if (grounded) listOf(Tool.googleSearch()) else null,
        )
        return model.generateContent(prompt).text ?: error("Empty response")
    }
}
