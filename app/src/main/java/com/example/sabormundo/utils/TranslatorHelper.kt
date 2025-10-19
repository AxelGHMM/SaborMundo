package com.example.sabormundo.utils

import android.util.Log
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.translate.* // Import * for TranslateLanguage, Translation, Translator, TranslatorOptions, TranslateRemoteModel
import kotlinx.coroutines.tasks.await // Import await specifically for Tasks
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine

object TranslatorHelper {

    // Translator instances
    private var englishSpanishTranslator: Translator? = null
    private var spanishEnglishTranslator: Translator? = null

    // Flags to track model download status
    private var isEnEsModelDownloaded = false
    private var isEsEnModelDownloaded = false

    // Options for English -> Spanish
    private val enEsOptions = TranslatorOptions.Builder()
        .setSourceLanguage(TranslateLanguage.ENGLISH)
        .setTargetLanguage(TranslateLanguage.SPANISH)
        .build()

    // Options for Spanish -> English
    private val esEnOptions = TranslatorOptions.Builder()
        .setSourceLanguage(TranslateLanguage.SPANISH)
        .setTargetLanguage(TranslateLanguage.ENGLISH)
        .build()

    /**
     * Initializes both translators and downloads necessary language models if needed.
     * Checks download status before attempting downloads.
     * @return Boolean indicating whether BOTH models are ready.
     */
    suspend fun initialize(): Boolean {
        // Initialize translator clients if they don't exist
        if (englishSpanishTranslator == null) {
            englishSpanishTranslator = Translation.getClient(enEsOptions)
        }
        if (spanishEnglishTranslator == null) {
            spanishEnglishTranslator = Translation.getClient(esEnOptions)
        }

        val modelManager = RemoteModelManager.getInstance()
        // Define the remote models we need to check/download
        val esModel = TranslateRemoteModel.Builder(TranslateLanguage.SPANISH).build() // Target Spanish
        val enModel = TranslateRemoteModel.Builder(TranslateLanguage.ENGLISH).build() // Target English (needed for ES->EN)

        // Check current download status using await() safely
        isEnEsModelDownloaded = try { modelManager.isModelDownloaded(esModel).await() } catch (e: Exception) {
            Log.e("TranslatorHelper", "Error checking Spanish model status", e)
            false
        }
        isEsEnModelDownloaded = try { modelManager.isModelDownloaded(enModel).await() } catch (e: Exception) {
            Log.e("TranslatorHelper", "Error checking English model status", e)
            false
        }

        var esReady = isEnEsModelDownloaded
        var enReady = isEsEnModelDownloaded

        // Default download conditions (can be modified, e.g., requireWifi)
        val conditions = DownloadConditions.Builder().build()

        // Attempt to download Spanish model if not ready
        if (!esReady) {
            Log.d("TranslatorHelper", "Spanish model not downloaded. Attempting download...")
            esReady = downloadModel(englishSpanishTranslator, conditions)
            if (esReady) isEnEsModelDownloaded = true // Update flag on success
        } else {
            Log.d("TranslatorHelper", "Spanish model already downloaded.")
        }

        // Attempt to download English model if not ready
        if (!enReady) {
            Log.d("TranslatorHelper", "English model not downloaded. Attempting download...")
            enReady = downloadModel(spanishEnglishTranslator, conditions) // Use the correct translator instance
            if (enReady) isEsEnModelDownloaded = true // Update flag on success
        } else {
            Log.d("TranslatorHelper", "English model already downloaded.")
        }

        // Return true only if both models are confirmed ready
        return esReady && enReady
    }

    /**
     * Helper suspend function to download a model for a given translator.
     * Uses suspendCoroutine to bridge the callback-based API.
     * @param translator The Translator instance responsible for the model.
     * @param conditions The DownloadConditions to use.
     * @return Boolean indicating download success.
     */
    private suspend fun downloadModel(translator: Translator?, conditions: DownloadConditions): Boolean {
        return try {
            suspendCoroutine { continuation ->
                translator?.downloadModelIfNeeded(conditions)
                    ?.addOnSuccessListener {
                        Log.d("TranslatorHelper", "Model downloaded successfully via helper.")
                        continuation.resume(true) // Signal success
                    }
                    ?.addOnFailureListener { exception ->
                        Log.e("TranslatorHelper", "Model download failed via helper.", exception)
                        // Resume with exception to allow catching it in initialize()
                        continuation.resumeWithException(exception)
                    }
                // Handle case where translator instance itself is null
                    ?: continuation.resume(false)
            }
        } catch (e: Exception) {
            // Catch exceptions from download failure (including resumeWithException)
            Log.e("TranslatorHelper", "Exception during model download.", e)
            false // Signal failure
        }
    }

    /**
     * Translates English text to Spanish using the EN->ES model.
     * Ensures the model is ready before attempting translation.
     * @param text The English text.
     * @return Translated Spanish text, or null on failure.
     */
    suspend fun translate(text: String): String? {
        if (text.isBlank()) return text

        // Check EN->ES model status; try initializing if needed
        if (!isEnEsModelDownloaded) {
            Log.w("TranslatorHelper", "EN->ES model not downloaded. Attempting init.")
            val initialized = initialize()
            if (!initialized || !isEnEsModelDownloaded) { // Re-check after attempt
                Log.e("TranslatorHelper", "EN->ES init failed. Cannot translate.")
                return null
            }
        }

        // Perform translation
        return suspendCoroutine { continuation ->
            englishSpanishTranslator?.translate(text)
                ?.addOnSuccessListener { translatedText ->
                    // Log.d("TranslatorHelper", "EN->ES Translated: '$text' -> '$translatedText'") // Verbose log
                    continuation.resume(translatedText)
                }
                ?.addOnFailureListener { exception ->
                    Log.e("TranslatorHelper", "EN->ES Translation failed for '$text'", exception)
                    continuation.resume(null)
                }
                ?: continuation.resume(null) // Handle null translator instance
        }
    }

    /**
     * Translates Spanish text to English using the ES->EN model.
     * Ensures the model is ready before attempting translation.
     * @param text The Spanish text.
     * @return Translated English text, or null on failure.
     */
    suspend fun translateSpanishToEnglish(text: String): String? {
        if (text.isBlank()) return text

        // Check ES->EN model status; try initializing if needed
        if (!isEsEnModelDownloaded) {
            Log.w("TranslatorHelper", "ES->EN model not downloaded. Attempting init.")
            val initialized = initialize()
            if (!initialized || !isEsEnModelDownloaded) { // Re-check after attempt
                Log.e("TranslatorHelper", "ES->EN init failed. Cannot translate.")
                return null
            }
        }

        // Perform translation
        return suspendCoroutine { continuation ->
            spanishEnglishTranslator?.translate(text)
                ?.addOnSuccessListener { translatedText ->
                    // Log.d("TranslatorHelper", "ES->EN Translated: '$text' -> '$translatedText'") // Verbose log
                    continuation.resume(translatedText)
                }
                ?.addOnFailureListener { exception ->
                    Log.e("TranslatorHelper", "ES->EN Translation failed for '$text'", exception)
                    continuation.resume(null)
                }
                ?: continuation.resume(null) // Handle null translator instance
        }
    }

    /**
     * Releases resources used by both translators.
     * Should be called when the translators are no longer needed (e.g., in onDestroy).
     */
    fun close() {
        englishSpanishTranslator?.close()
        spanishEnglishTranslator?.close() // Close the second translator
        englishSpanishTranslator = null
        spanishEnglishTranslator = null
        isEnEsModelDownloaded = false // Reset flags
        isEsEnModelDownloaded = false
        Log.d("TranslatorHelper", "Translators closed.")
    }
}