package com.example.ai

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.util.Log
import com.example.model.OutfitPreset
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import kotlin.math.max
import kotlin.math.roundToInt

private const val TAG = "AiPuppetRepository"
private const val IMAGE_TIMEOUT_MS = 60_000L
private const val MAX_INPUT_DIM = 960

sealed interface AiImageResult {
    data class Success(val bitmap: Bitmap) : AiImageResult
    data class Error(val message: String) : AiImageResult
}

/**
 * Runtime Gemini image editing repository powered by Firebase AI Logic (`gemini-nano-banana-2.1`).
 * Handles:
 * 1) Re-rendering newly uploaded user photos into clean, symmetrical front-facing A-pose ragdoll sprites
 *    with strict facial identity preservation and flat studio backdrop for effortless cutout.
 * 2) Changing a puppet's outfit into safe, fully clothed styles while preserving face identity & A-pose.
 */
object AiPuppetRepository {

    private val imageEditModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                // Omitting thinkingConfig uses the model's supported default (never ThinkingLevel.LOW).
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    private val blockedPromptTerms = listOf(
        "nude", "naked", "undress", "lingerie", "bikini", "underwear", "topless", "nsfw",
        "çıplak", "soy", "iç çamaşırı", "sütyen", "külot", "mayo", "bikini", "erotik"
    )

    /**
     * Re-renders any uploaded photo of a person into a full-body, front-facing symmetrical A-pose
     * on a solid flat light gray (#F2F4F8) backdrop so it slices into a crisp 2D ragdoll.
     */
    suspend fun renderRagdollAPose(sourceBitmap: Bitmap): AiImageResult {
        val prepared = prepareBitmapForModel(sourceBitmap)
        val prompt = """
            Re-render the exact same person from this photo as a full-body 2D ragdoll game sprite in a clean, neutral front-facing A-pose.
            CRITICAL RULES:
            - Strictly preserve the person's exact facial identity, facial features, expression, skin tone, hairstyle, body proportions, and clothing from the original photo.
            - Show the ENTIRE person from the top of the head down to the soles of both shoes/feet with generous margin around all edges.
            - Pose: standing straight upright facing directly forward, head centered, both arms straight and angled slightly outward (~28 degrees away from torso) with hands open and separated from the hips, both legs straight and uncrossed with a clear vertical gap between the knees and ankles.
            - Background: completely uniform, flat, solid light cool-gray studio color (#F2F4F8) everywhere with NO props, NO floor shadows, NO gradients, NO text, and NO objects.
            - Sharp, clean studio lighting matching the person's natural photographic look so the silhouette edges separate cleanly from the #F2F4F8 background.
        """.trimIndent()

        return runImageEdit(prepared, prompt, "Kukla A-poz dönüştürme")
    }

    /**
     * Changes the puppet's clothing into a selected safe outfit preset (or optional custom clothed description)
     * while preserving exact face identity, hairstyle, proportions, A-pose, and flat #F2F4F8 backdrop.
     */
    suspend fun changePuppetOutfit(
        sourceBitmap: Bitmap,
        preset: OutfitPreset,
        customOutfitText: String = ""
    ): AiImageResult {
        val cleanCustom = customOutfitText.trim()
        if (cleanCustom.isNotEmpty() && containsBlockedTerms(cleanCustom)) {
            return AiImageResult.Error("Güvenlik politikası gereği yalnızca tam ve uygun kıyafet stilleri desteklenir.")
        }

        val outfitDescription = if (cleanCustom.isNotEmpty()) {
            "a stylish, fully clothed, appropriate everyday or costume outfit inspired by: \"$cleanCustom\" (must be modest, complete top and bottom garments plus matching footwear)"
        } else {
            preset.promptDescription
        }

        val prepared = prepareBitmapForModel(sourceBitmap)
        val prompt = """
            Edit this person's image so they are wearing $outfitDescription.
            CRITICAL RULES:
            - Keep the EXACT same person: identical face, facial identity, eyes, nose, lips, hair color/style, skin tone, and body proportions.
            - Keep the person in a clean, upright, front-facing symmetrical A-pose from head to shoes: both arms slightly angled outward away from the waist (~28 degrees), both legs straight and uncrossed with a clean gap between them, full footwear visible.
            - The outfit MUST be fully clothed, complete, neat, and family-friendly.
            - Background: completely uniform, flat, solid light cool-gray (#F2F4F8) everywhere with NO props, NO shadows, NO floor lines, and NO text.
            - Photorealistic studio lighting with crisp edges around the person and new clothing.
        """.trimIndent()

        return runImageEdit(prepared, prompt, "Kıyafet değiştirme")
    }

    private suspend fun runImageEdit(
        inputBitmap: Bitmap,
        instruction: String,
        actionLabelTr: String
    ): AiImageResult {
        return try {
            val resultBitmap = withTimeout(IMAGE_TIMEOUT_MS) {
                val response = imageEditModel.generateContent(
                    content {
                        image(inputBitmap)
                        text(instruction)
                    }
                )
                response.candidates.firstOrNull()
                    ?.content?.parts?.filterIsInstance<ImagePart>()
                    ?.firstOrNull()?.image
            }

            if (resultBitmap != null) {
                AiImageResult.Success(resultBitmap)
            } else {
                AiImageResult.Error("$actionLabelTr sırasında model görsel döndürmedi. Lütfen tekrar deneyin.")
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "$actionLabelTr timed out after ${IMAGE_TIMEOUT_MS}ms", e)
            AiImageResult.Error("$actionLabelTr zaman aşımına uğradı (60 sn). Tekrar deneyin.")
        } catch (e: QuotaExceededException) {
            Log.e(TAG, "$actionLabelTr quota exceeded", e)
            AiImageResult.Error("Yapay zeka kullanım kotası doldu. Lütfen biraz sonra tekrar deneyin.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "$actionLabelTr failed", e)
            AiImageResult.Error(e.localizedMessage ?: "$actionLabelTr başarısız oldu.")
        }
    }

    private fun containsBlockedTerms(text: String): Boolean {
        val lower = text.lowercase()
        return blockedPromptTerms.any { term -> lower.contains(term) }
    }

    /**
     * Scales down large bitmaps cleanly and composites transparent cutouts onto flat #F2F4F8
     * so the image model receives clean RGB pixels well under the 20MB payload limit.
     */
    private fun prepareBitmapForModel(source: Bitmap): Bitmap {
        val largest = max(source.width, source.height)
        val scale = if (largest > MAX_INPUT_DIM) MAX_INPUT_DIM.toFloat() / largest else 1f
        val targetW = (source.width * scale).roundToInt().coerceAtLeast(64)
        val targetH = (source.height * scale).roundToInt().coerceAtLeast(64)

        val out = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(Color.rgb(242, 244, 248))
        val scaled = if (scale < 1f) Bitmap.createScaledBitmap(source, targetW, targetH, true) else source
        canvas.drawBitmap(scaled, 0f, 0f, null)
        if (scaled !== source) scaled.recycle()
        return out
    }
}
