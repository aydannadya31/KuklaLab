package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.net.Uri
import com.example.model.BodyPartId
import com.example.model.CutoutPart
import com.example.model.JointId
import com.example.model.NormalizedRig
import com.example.model.PuppetAssets
import com.example.model.Vec2
import java.util.ArrayDeque
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

object PhotoRigProcessor {

    private const val MAX_DIMENSION = 900

    private data class BoneRegion(
        val id: BodyPartId,
        val start: Vec2,
        val end: Vec2,
        val halfWidth: Float,
        val padStart: Float,
        val padEnd: Float,
        val featherFraction: Float,
        val connectedNeighbors: Set<BodyPartId>
    )

    fun decodeDrawable(context: Context, resId: Int): Bitmap {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, resId, opts)
        val scaleOpts = BitmapFactory.Options().apply {
            inSampleSize = calculateSampleSize(opts.outWidth, opts.outHeight, MAX_DIMENSION)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val raw = BitmapFactory.decodeResource(context.resources, resId, scaleOpts)
        return scaleDownIfNeeded(raw, MAX_DIMENSION)
    }

    fun decodeUri(context: Context, uri: Uri): Bitmap? {
        return try {
            val orientation = context.contentResolver.openInputStream(uri)?.use { stream ->
                android.media.ExifInterface(stream).getAttributeInt(
                    android.media.ExifInterface.TAG_ORIENTATION,
                    android.media.ExifInterface.ORIENTATION_NORMAL
                )
            } ?: android.media.ExifInterface.ORIENTATION_NORMAL

            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = calculateSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, MAX_DIMENSION)
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return null

            val rotated = applyExifOrientation(raw, orientation)
            scaleDownIfNeeded(rotated, MAX_DIMENSION)
        } catch (_: Exception) {
            null
        }
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val degrees = when (orientation) {
            android.media.ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            android.media.ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            android.media.ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> return bitmap
        }
        val m = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, m, true)
    }

    private fun calculateSampleSize(w: Int, h: Int, maxDim: Int): Int {
        var sample = 1
        val largest = max(w, h)
        while (largest / (sample * 2) >= maxDim) {
            sample *= 2
        }
        return sample
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val largest = max(bitmap.width, bitmap.height)
        if (largest <= maxDim) {
            return if (bitmap.config == Bitmap.Config.ARGB_8888) bitmap
            else bitmap.copy(Bitmap.Config.ARGB_8888, false)
        }
        val ratio = maxDim.toFloat() / largest.toFloat()
        val targetW = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
        val targetH = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    /** Returns true if the source bitmap already contains a pre-cut transparent background */
    private fun hasTransparentCorners(bitmap: Bitmap): Boolean {
        if (!bitmap.hasAlpha()) return false
        val w = bitmap.width
        val h = bitmap.height
        val samples = listOf(
            bitmap.getPixel(0, 0),
            bitmap.getPixel(w - 1, 0),
            bitmap.getPixel(0, h - 1),
            bitmap.getPixel(w - 1, h - 1)
        )
        return samples.count { Color.alpha(it) < 25 } >= 3
    }

    /**
     * Removes uniform or lightly shaded backgrounds via border-seeded color distance flood fill
     * with feathered anti-aliased edges. Preserves already-transparent PNG cutouts untouched.
     */
    fun removeUniformBackground(source: Bitmap): Bitmap {
        if (hasTransparentCorners(source)) {
            return source
        }
        val w = source.width
        val h = source.height
        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)

        var rSum = 0L
        var gSum = 0L
        var bSum = 0L
        var count = 0
        val stepX = max(1, w / 24)
        val stepY = max(1, h / 24)
        for (x in 0 until w step stepX) {
            for (y in listOf(0, 1, h - 2, h - 1)) {
                val c = pixels[y * w + x]
                rSum += Color.red(c)
                gSum += Color.green(c)
                bSum += Color.blue(c)
                count++
            }
        }
        for (y in 0 until h step stepY) {
            for (x in listOf(0, 1, w - 2, w - 1)) {
                val c = pixels[y * w + x]
                rSum += Color.red(c)
                gSum += Color.green(c)
                bSum += Color.blue(c)
                count++
            }
        }
        val bgR = (rSum / max(1, count)).toInt()
        val bgG = (gSum / max(1, count)).toInt()
        val bgB = (bSum / max(1, count)).toInt()

        var varSum = 0.0
        for (x in 0 until w step stepX) {
            val c = pixels[x]
            val dr = Color.red(c) - bgR
            val dg = Color.green(c) - bgG
            val db = Color.blue(c) - bgB
            varSum += sqrt((dr * dr + dg * dg + db * db).toDouble())
        }
        val avgBorderDev = (varSum / max(1, w / stepX)).toFloat()
        val hardThreshold = if (avgBorderDev < 24f) 46f else 28f
        val softThreshold = hardThreshold * 1.48f

        val visited = BooleanArray(w * h)
        val isBg = BooleanArray(w * h)
        val queue = ArrayDeque<Int>(w * 4)

        fun colorDist(idx: Int): Float {
            val c = pixels[idx]
            val dr = Color.red(c) - bgR
            val dg = Color.green(c) - bgG
            val db = Color.blue(c) - bgB
            return sqrt((dr * dr + dg * dg + db * db).toFloat())
        }

        fun tryEnqueue(x: Int, y: Int) {
            val idx = y * w + x
            if (!visited[idx] && colorDist(idx) <= softThreshold) {
                visited[idx] = true
                queue.add(idx)
            }
        }

        for (x in 0 until w) {
            tryEnqueue(x, 0)
            tryEnqueue(x, h - 1)
        }
        for (y in 0 until h) {
            tryEnqueue(0, y)
            tryEnqueue(w - 1, y)
        }

        while (queue.isNotEmpty()) {
            val idx = queue.removeFirst()
            val d = colorDist(idx)
            if (d <= hardThreshold) {
                isBg[idx] = true
                val x = idx % w
                val y = idx / w
                if (x > 0) tryEnqueue(x - 1, y)
                if (x < w - 1) tryEnqueue(x + 1, y)
                if (y > 0) tryEnqueue(x, y - 1)
                if (y < h - 1) tryEnqueue(x, y + 1)
            } else {
                val alphaFactor = ((d - hardThreshold) / (softThreshold - hardThreshold)).coerceIn(0f, 1f)
                val c = pixels[idx]
                val newAlpha = (Color.alpha(c) * alphaFactor).roundToInt().coerceIn(0, 255)
                pixels[idx] = (newAlpha shl 24) or (c and 0x00FFFFFF)
            }
        }

        for (i in pixels.indices) {
            if (isBg[i]) {
                pixels[i] = pixels[i] and 0x00FFFFFF
            }
        }

        // Also clear enclosed studio-colored background pockets (e.g., triangle gap between arms/hips or between legs)
        if (avgBorderDev < 22f) {
            val tightThreshold = (hardThreshold * 0.76f).coerceIn(18f, 34f)
            val interiorSoft = tightThreshold * 1.35f
            for (y in 2 until h - 2) {
                val row = y * w
                for (x in 2 until w - 2) {
                    val idx = row + x
                    if (isBg[idx]) continue
                    val d = colorDist(idx)
                    if (d <= tightThreshold) {
                        pixels[idx] = pixels[idx] and 0x00FFFFFF
                        isBg[idx] = true
                    } else if (d <= interiorSoft) {
                        val f = ((d - tightThreshold) / (interiorSoft - tightThreshold)).coerceIn(0f, 1f)
                        val c = pixels[idx]
                        val newA = (Color.alpha(c) * f).roundToInt().coerceIn(0, 255)
                        pixels[idx] = (newA shl 24) or (c and 0x00FFFFFF)
                    }
                }
            }
        }

        val out = pixels.copyOf()
        for (y in 1 until h - 1) {
            val row = y * w
            for (x in 1 until w - 1) {
                val idx = row + x
                val a = (pixels[idx] ushr 24) and 0xFF
                if (a > 0) {
                    val neighborsZero =
                        (((pixels[idx - 1] ushr 24) and 0xFF) == 0) ||
                        (((pixels[idx + 1] ushr 24) and 0xFF) == 0) ||
                        (((pixels[idx - w] ushr 24) and 0xFF) == 0) ||
                        (((pixels[idx + w] ushr 24) and 0xFF) == 0)
                    if (neighborsZero) {
                        val avgA = (
                            ((pixels[idx] ushr 24) and 0xFF) * 2 +
                            ((pixels[idx - 1] ushr 24) and 0xFF) +
                            ((pixels[idx + 1] ushr 24) and 0xFF) +
                            ((pixels[idx - w] ushr 24) and 0xFF) +
                            ((pixels[idx + w] ushr 24) and 0xFF)
                        ) / 6
                        out[idx] = (avgA shl 24) or (pixels[idx] and 0x00FFFFFF)
                    }
                }
            }
        }

        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(out, 0, w, 0, 0, w, h)
        }
    }

    /**
     * Silhouette-aware automatic joint estimation for full-body cutouts (especially AI A-pose renders).
     * Scans horizontal foreground bands at anatomical heights (head, shoulders, hands, knees, feet)
     * to snap the 13 ragdoll joints onto the subject's true silhouette proportions.
     */
    fun autoEstimateRig(source: Bitmap): NormalizedRig {
        val cut = removeUniformBackground(source)
        val w = cut.width
        val h = cut.height
        val pixels = IntArray(w * h)
        cut.getPixels(pixels, 0, w, 0, 0, w, h)

        var minX = w
        var maxX = 0
        var minY = h
        var maxY = 0
        var fgCount = 0

        val step = 2
        for (y in 0 until h step step) {
            val row = y * w
            for (x in 0 until w step step) {
                val alpha = (pixels[row + x] ushr 24) and 0xFF
                if (alpha > 120) {
                    fgCount++
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }

        val totalSampled = ((w / step) * (h / step)).coerceAtLeast(1)
        val fgRatio = fgCount.toFloat() / totalSampled.toFloat()

        if (fgRatio !in 0.06f..0.90f || (maxX - minX) < w * 0.16f || (maxY - minY) < h * 0.28f) {
            return NormalizedRig.defaultForBounds(0.16f, 0.08f, 0.84f, 0.93f)
        }

        val bboxH = (maxY - minY).toFloat().coerceAtLeast(1f)
        val bboxW = (maxX - minX).toFloat().coerceAtLeast(1f)

        // Helper: find leftmost, rightmost, and center X of foreground pixels at a vertical fraction of bbox
        fun scanBand(vFrac: Float): Triple<Float, Float, Float>? {
            val yCenter = (minY + bboxH * vFrac).roundToInt().coerceIn(0, h - 1)
            val yLo = (yCenter - 3).coerceAtLeast(0)
            val yHi = (yCenter + 3).coerceAtMost(h - 1)
            var bMinX = w
            var bMaxX = 0
            var sumX = 0L
            var cnt = 0
            for (y in yLo..yHi) {
                val row = y * w
                for (x in minX..maxX) {
                    if (((pixels[row + x] ushr 24) and 0xFF) > 120) {
                        if (x < bMinX) bMinX = x
                        if (x > bMaxX) bMaxX = x
                        sumX += x
                        cnt++
                    }
                }
            }
            if (cnt < 6 || bMaxX <= bMinX) return null
            return Triple(bMinX.toFloat() / w, bMaxX.toFloat() / w, (sumX.toFloat() / cnt) / w)
        }

        val topNorm = (minY.toFloat() / h).coerceIn(0.02f, 0.30f)
        val bottomNorm = (maxY.toFloat() / h).coerceIn(0.65f, 0.98f)
        val hNorm = (bottomNorm - topNorm).coerceAtLeast(0.35f)
        val wNorm = (bboxW / w).coerceIn(0.22f, 0.92f)

        val headBand = scanBand(0.09f)
        val cx = (headBand?.third ?: ((minX + maxX) * 0.5f / w)).coerceIn(0.25f, 0.75f)

        val shoulderBand = scanBand(0.22f)
        val elbowBand = scanBand(0.37f)
        val handBand = scanBand(0.50f)
        val kneeBand = scanBand(0.71f)
        val footBand = scanBand(0.92f)

        val shHalf = if (shoulderBand != null) {
            ((shoulderBand.second - shoulderBand.first) * 0.36f).coerceIn(wNorm * 0.16f, wNorm * 0.28f)
        } else wNorm * 0.21f

        val elbowLeftX = if (elbowBand != null) {
            (elbowBand.first + (cx - elbowBand.first) * 0.18f).coerceIn(0.06f, cx - shHalf)
        } else cx - wNorm * 0.33f
        val elbowRightX = if (elbowBand != null) {
            (elbowBand.second - (elbowBand.second - cx) * 0.18f).coerceIn(cx + shHalf, 0.94f)
        } else cx + wNorm * 0.33f

        val handLeftX = if (handBand != null) {
            (handBand.first + 0.025f).coerceIn(0.05f, elbowLeftX + 0.04f)
        } else cx - wNorm * 0.43f
        val handRightX = if (handBand != null) {
            (handBand.second - 0.025f).coerceIn(elbowRightX - 0.04f, 0.95f)
        } else cx + wNorm * 0.43f

        val kneeHalf = if (kneeBand != null) {
            ((kneeBand.second - kneeBand.first) * 0.29f).coerceIn(wNorm * 0.08f, wNorm * 0.22f)
        } else wNorm * 0.14f

        val footHalf = if (footBand != null) {
            ((footBand.second - footBand.first) * 0.30f).coerceIn(wNorm * 0.07f, wNorm * 0.26f)
        } else wNorm * 0.16f

        return NormalizedRig(
            mapOf(
                JointId.HEAD to Vec2(cx, topNorm + hNorm * 0.105f),
                JointId.NECK to Vec2(cx, topNorm + hNorm * 0.195f),
                JointId.LEFT_SHOULDER to Vec2(cx - shHalf, topNorm + hNorm * 0.235f),
                JointId.RIGHT_SHOULDER to Vec2(cx + shHalf, topNorm + hNorm * 0.235f),
                JointId.LEFT_ELBOW to Vec2(elbowLeftX, topNorm + hNorm * 0.375f),
                JointId.RIGHT_ELBOW to Vec2(elbowRightX, topNorm + hNorm * 0.375f),
                JointId.LEFT_HAND to Vec2(handLeftX, topNorm + hNorm * 0.515f),
                JointId.RIGHT_HAND to Vec2(handRightX, topNorm + hNorm * 0.515f),
                JointId.PELVIS to Vec2(cx, topNorm + hNorm * 0.495f),
                JointId.LEFT_KNEE to Vec2(cx - kneeHalf, topNorm + hNorm * 0.705f),
                JointId.RIGHT_KNEE to Vec2(cx + kneeHalf, topNorm + hNorm * 0.705f),
                JointId.LEFT_FOOT to Vec2(cx - footHalf, topNorm + hNorm * 0.935f),
                JointId.RIGHT_FOOT to Vec2(cx + footHalf, topNorm + hNorm * 0.935f)
            )
        )
    }

    /**
     * Builds articulated ragdoll sprites using Voronoi closest-bone ownership masking so
     * adjacent limbs (hands near waist, crossed ankles, inner thighs) separate cleanly
     * without ghost pixels while preserving smooth organic joint overlaps.
     */
    fun buildPuppetAssets(
        sourceBitmap: Bitmap,
        rig: NormalizedRig,
        removeBackground: Boolean
    ): PuppetAssets {
        val workingBitmap = if (removeBackground) removeUniformBackground(sourceBitmap) else sourceBitmap
        val w = workingBitmap.width.toFloat()
        val h = workingBitmap.height.toFloat()

        fun px(v: Vec2) = Vec2(v.x * w, v.y * h)

        val head = px(rig[JointId.HEAD])
        val neck = px(rig[JointId.NECK])
        val lShoulder = px(rig[JointId.LEFT_SHOULDER])
        val rShoulder = px(rig[JointId.RIGHT_SHOULDER])
        val lElbow = px(rig[JointId.LEFT_ELBOW])
        val rElbow = px(rig[JointId.RIGHT_ELBOW])
        val lHand = px(rig[JointId.LEFT_HAND])
        val rHand = px(rig[JointId.RIGHT_HAND])
        val pelvis = px(rig[JointId.PELVIS])
        val lHip = px(rig.leftHip())
        val rHip = px(rig.rightHip())
        val lKnee = px(rig[JointId.LEFT_KNEE])
        val rKnee = px(rig[JointId.RIGHT_KNEE])
        val lFoot = px(rig[JointId.LEFT_FOOT])
        val rFoot = px(rig[JointId.RIGHT_FOOT])

        val shoulderSpan = lShoulder.distanceTo(rShoulder).coerceAtLeast(w * 0.14f)
        val torsoLen = neck.distanceTo(pelvis).coerceAtLeast(h * 0.18f)

        val armHalfW = shoulderSpan * 0.27f
        val forearmHalfW = shoulderSpan * 0.25f
        val thighHalfW = shoulderSpan * 0.36f
        val shinHalfW = shoulderSpan * 0.31f

        val regions = listOf(
            BoneRegion(
                id = BodyPartId.HEAD,
                start = neck,
                end = head,
                halfWidth = (shoulderSpan * 0.56f).coerceAtLeast(torsoLen * 0.34f),
                padStart = neck.distanceTo(head) * 0.30f,
                padEnd = neck.distanceTo(head) * 1.45f,
                featherFraction = 0.12f,
                connectedNeighbors = setOf(BodyPartId.TORSO)
            ),
            BoneRegion(
                id = BodyPartId.TORSO,
                start = neck,
                end = pelvis,
                halfWidth = shoulderSpan * 0.64f,
                padStart = torsoLen * 0.14f,
                padEnd = torsoLen * 0.30f,
                featherFraction = 0.13f,
                connectedNeighbors = setOf(
                    BodyPartId.HEAD,
                    BodyPartId.LEFT_UPPER_ARM,
                    BodyPartId.RIGHT_UPPER_ARM,
                    BodyPartId.LEFT_THIGH,
                    BodyPartId.RIGHT_THIGH
                )
            ),
            BoneRegion(
                id = BodyPartId.LEFT_UPPER_ARM,
                start = lShoulder,
                end = lElbow,
                halfWidth = armHalfW,
                padStart = armHalfW * 0.90f,
                padEnd = armHalfW * 0.70f,
                featherFraction = 0.16f,
                connectedNeighbors = setOf(BodyPartId.TORSO, BodyPartId.LEFT_FOREARM)
            ),
            BoneRegion(
                id = BodyPartId.RIGHT_UPPER_ARM,
                start = rShoulder,
                end = rElbow,
                halfWidth = armHalfW,
                padStart = armHalfW * 0.90f,
                padEnd = armHalfW * 0.70f,
                featherFraction = 0.16f,
                connectedNeighbors = setOf(BodyPartId.TORSO, BodyPartId.RIGHT_FOREARM)
            ),
            BoneRegion(
                id = BodyPartId.LEFT_FOREARM,
                start = lElbow,
                end = lHand,
                halfWidth = forearmHalfW,
                padStart = forearmHalfW * 0.72f,
                padEnd = lElbow.distanceTo(lHand) * 0.54f,
                featherFraction = 0.14f,
                connectedNeighbors = setOf(BodyPartId.LEFT_UPPER_ARM)
            ),
            BoneRegion(
                id = BodyPartId.RIGHT_FOREARM,
                start = rElbow,
                end = rHand,
                halfWidth = forearmHalfW,
                padStart = forearmHalfW * 0.72f,
                padEnd = rElbow.distanceTo(rHand) * 0.54f,
                featherFraction = 0.14f,
                connectedNeighbors = setOf(BodyPartId.RIGHT_UPPER_ARM)
            ),
            BoneRegion(
                id = BodyPartId.LEFT_THIGH,
                start = lHip,
                end = lKnee,
                halfWidth = thighHalfW,
                padStart = thighHalfW * 0.88f,
                padEnd = thighHalfW * 0.68f,
                featherFraction = 0.16f,
                connectedNeighbors = setOf(BodyPartId.TORSO, BodyPartId.LEFT_SHIN)
            ),
            BoneRegion(
                id = BodyPartId.RIGHT_THIGH,
                start = rHip,
                end = rKnee,
                halfWidth = thighHalfW,
                padStart = thighHalfW * 0.88f,
                padEnd = thighHalfW * 0.68f,
                featherFraction = 0.16f,
                connectedNeighbors = setOf(BodyPartId.TORSO, BodyPartId.RIGHT_SHIN)
            ),
            BoneRegion(
                id = BodyPartId.LEFT_SHIN,
                start = lKnee,
                end = lFoot,
                halfWidth = shinHalfW,
                padStart = shinHalfW * 0.70f,
                padEnd = lKnee.distanceTo(lFoot) * 0.44f,
                featherFraction = 0.12f,
                connectedNeighbors = setOf(BodyPartId.LEFT_THIGH)
            ),
            BoneRegion(
                id = BodyPartId.RIGHT_SHIN,
                start = rKnee,
                end = rFoot,
                halfWidth = shinHalfW,
                padStart = shinHalfW * 0.70f,
                padEnd = rKnee.distanceTo(rFoot) * 0.44f,
                featherFraction = 0.12f,
                connectedNeighbors = setOf(BodyPartId.RIGHT_THIGH)
            )
        )

        val parts = mutableMapOf<BodyPartId, CutoutPart>()
        for (region in regions) {
            parts[region.id] = extractOwnedPartSprite(
                region = region,
                allRegions = regions,
                source = workingBitmap
            )
        }

        return PuppetAssets(
            sourceBitmap = sourceBitmap,
            processedBitmap = workingBitmap,
            rig = rig,
            parts = parts,
            removeBackground = removeBackground
        )
    }

    /**
     * Extracts a limb sprite along its bone axis and applies both a feathered capsule mask
     * AND a soft Voronoi closest-bone ownership mask against non-neighbor limbs so
     * nearby/crossed limbs never leave ghost copies on other body parts.
     */
    private fun extractOwnedPartSprite(
        region: BoneRegion,
        allRegions: List<BoneRegion>,
        source: Bitmap
    ): CutoutPart {
        val start = region.start
        val end = region.end
        val boneLen = start.distanceTo(end).coerceAtLeast(14f)
        val angleRad = atan2((end.y - start.y).toDouble(), (end.x - start.x).toDouble())
        val angleDeg = Math.toDegrees(angleRad).toFloat()
        val cosA = cos(angleRad).toFloat()
        val sinA = sin(angleRad).toFloat()

        val spriteW = (region.padStart + boneLen + region.padEnd).roundToInt().coerceIn(24, 560)
        val spriteH = (region.halfWidth * 2f).roundToInt().coerceIn(24, 560)
        val pivotX = region.padStart
        val pivotY = spriteH * 0.5f

        val output = Bitmap.createBitmap(spriteW, spriteH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)

        val matrix = Matrix().apply {
            postTranslate(-start.x, -start.y)
            postRotate(-angleDeg)
            postTranslate(pivotX, pivotY)
        }
        val drawPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(source, matrix, drawPaint)

        // Apply capsule soft feather mask first
        val mask = Bitmap.createBitmap(spriteW, spriteH, Bitmap.Config.ARGB_8888)
        val maskCanvas = Canvas(mask)
        val blurRadius = (min(spriteW, spriteH) * region.featherFraction).coerceIn(2f, 22f)
        val inset = blurRadius * 0.80f
        val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            maskFilter = BlurMaskFilter(blurRadius, BlurMaskFilter.Blur.NORMAL)
        }
        val rect = RectF(
            inset,
            inset,
            (spriteW - inset).coerceAtLeast(inset + 4f),
            (spriteH - inset).coerceAtLeast(inset + 4f)
        )
        val cornerRadius = min(rect.width(), rect.height()) * 0.48f
        maskCanvas.drawRoundRect(rect, cornerRadius, cornerRadius, maskPaint)

        val maskComposite = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        }
        canvas.drawBitmap(mask, 0f, 0f, maskComposite)
        mask.recycle()

        // Apply soft Voronoi closest-bone ownership fade against non-connected body parts
        val competing = allRegions.filter { it.id != region.id && it.id !in region.connectedNeighbors }
        if (competing.isNotEmpty()) {
            val pixels = IntArray(spriteW * spriteH)
            output.getPixels(pixels, 0, spriteW, 0, 0, spriteW, spriteH)

            val ownRadius = region.halfWidth.coerceAtLeast(10f)
            for (sy in 0 until spriteH) {
                val ly = sy - pivotY
                val rowOff = sy * spriteW
                for (sx in 0 until spriteW) {
                    val idx = rowOff + sx
                    val c = pixels[idx]
                    val origA = (c ushr 24) and 0xFF
                    if (origA == 0) continue

                    val lx = sx - pivotX
                    // Map local sprite pixel back to source-image coordinates
                    val wx = start.x + lx * cosA - ly * sinA
                    val wy = start.y + lx * sinA + ly * cosA

                    val ownDist = pointToSegmentDist(wx, wy, start, end) / ownRadius
                    var bestOther = Float.MAX_VALUE
                    for (other in competing) {
                        val d = pointToSegmentDist(wx, wy, other.start, other.end) / other.halfWidth.coerceAtLeast(10f)
                        if (d < bestOther) bestOther = d
                    }

                    // Keep full alpha where this bone is clearly closer; smoothly fade out across the boundary
                    val margin = bestOther - ownDist
                    if (margin < 0.14f) {
                        val factor = ((margin + 0.18f) / 0.32f).coerceIn(0f, 1f)
                        val newA = (origA * factor).roundToInt().coerceIn(0, 255)
                        pixels[idx] = (newA shl 24) or (c and 0x00FFFFFF)
                    }
                }
            }
            output.setPixels(pixels, 0, spriteW, 0, 0, spriteW, spriteH)
        }

        return CutoutPart(
            id = region.id,
            bitmap = output,
            pivotX = pivotX,
            pivotY = pivotY,
            restLengthPx = boneLen,
            sourceWidthPx = source.width,
            sourceHeightPx = source.height
        )
    }

    private fun pointToSegmentDist(px: Float, py: Float, a: Vec2, b: Vec2): Float {
        val abx = b.x - a.x
        val aby = b.y - a.y
        val lenSq = abx * abx + aby * aby
        if (lenSq < 1e-4f) return hypot(px - a.x, py - a.y)
        val t = (((px - a.x) * abx + (py - a.y) * aby) / lenSq).coerceIn(0f, 1f)
        val projX = a.x + t * abx
        val projY = a.y + t * aby
        return hypot(px - projX, py - projY)
    }
}
