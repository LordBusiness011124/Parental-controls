package com.hackathon.parentalcontrols.data.ai

import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import com.hackathon.parentalcontrols.BuildConfig
import com.hackathon.parentalcontrols.domain.ai.AiExplanationProvider
import com.hackathon.parentalcontrols.domain.ai.QuotaExceededException

/**
 * Gemini through Firebase AI Logic with App Check. No secret key lives in the APK. Needs network and
 * Firebase configuration (gradle properties firebase.projectId / firebase.appId / firebase.apiKey /
 * gemini.model); without them [isConfigured] is false and the app uses the offline explainer.
 * Only text the caller supplies is sent; callers send public evidence and an age band only.
 */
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
        FirebaseAppCheck.getInstance(a).installAppCheckProviderFactory(
            if (BuildConfig.DEBUG) DebugAppCheckProviderFactory.getInstance() else PlayIntegrityAppCheckProviderFactory.getInstance(),
        )
        a
    }

    override suspend fun generate(prompt: String, system: String, grounded: Boolean): String {
        val firebase = checkNotNull(app) { "AI is not configured" }
        try {
            return call(firebase, prompt, system, grounded)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            // Quota/rate-limit responses must not be retried; map them so the guard can pause AI.
            val text = (e::class.java.simpleName + " " + e.message).lowercase()
            if ("quota" in text || "429" in text || "resource_exhausted" in text || "rate limit" in text) throw QuotaExceededException(e.message)
            throw e
        }
    }

    private suspend fun call(firebase: FirebaseApp, prompt: String, system: String, grounded: Boolean): String {
        val model = Firebase.ai(firebase, backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = BuildConfig.GEMINI_MODEL,
            generationConfig = generationConfig { if (!grounded) responseMimeType = "application/json"; temperature = 0.2f; maxOutputTokens = 1500 },
            systemInstruction = content { text(system) },
            tools = if (grounded) listOf(Tool.googleSearch()) else null,
        )
        return model.generateContent(prompt).text ?: error("Empty response")
    }
}
