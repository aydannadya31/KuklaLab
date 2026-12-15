package com.example.engine

import android.graphics.Bitmap
import android.graphics.Color
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

/**
 * Pure Kotlin Animated GIF89a encoder (6x6x6 color cube + grayscale 256-color global palette
 * and standard variable-width LZW compression). Requires zero native dependencies and works
 * reliably across all Android API 24+ devices to export animated KuklaLab clips!
 */
object GifClipRecorder {

    fun encodeAnimatedGif(
        frames: List<Bitmap>,
        delayMs: Int = 90,
        outputFile: File
    ): Boolean {
        if (frames.isEmpty()) return false
        return try {
            val w = frames.first().width
            val h = frames.first().height
            val out = ByteArrayOutputStream(frames.size * w * h / 3)

            // 1. GIF89a Header
            out.write("GIF89a".toByteArray(Charsets.US_ASCII))

            // 2. Logical Screen Descriptor (Global Color Table = 256 entries -> 0xF7)
            writeShortLE(out, w)
            writeShortLE(out, h)
            out.write(0xF7) // Global Color Table Flag=1, Color Res=7, Sort=0, Size=7 (256 colors)
            out.write(0x00) // Background color index
            out.write(0x00) // Pixel aspect ratio

            // 3. Global Color Table (216 web-safe 6x6x6 cube + 40 grayscale levels = 256 colors)
            val palette = buildPalette256()
            out.write(palette)

            // 4. Netscape 2.0 Application Extension (Infinite Loop)
            out.write(0x21)
            out.write(0xFF)
            out.write(11)
            out.write("NETSCAPE2.0".toByteArray(Charsets.US_ASCII))
            out.write(3)
            out.write(1)
            writeShortLE(out, 0) // loop count = infinite
            out.write(0)

            val delayCentis = (delayMs / 10).coerceIn(2, 50)
            val pixels = IntArray(w * h)
            val indexed = ByteArray(w * h)

            for (frame in frames) {
                val bmp = if (frame.width == w && frame.height == h) {
                    frame
                } else {
                    Bitmap.createScaledBitmap(frame, w, h, true)
                }
                bmp.getPixels(pixels, 0, w, 0, 0, w, h)
                if (bmp !== frame) bmp.recycle()

                // Map ARGB pixels to 6x6x6 color cube indices (0..215) or grayscale (216..255)
                for (i in pixels.indices) {
                    val c = pixels[i]
                    val r = (c ushr 16) and 0xFF
                    val g = (c ushr 8) and 0xFF
                    val b = c and 0xFF
                    val maxDiff = maxOf(kotlin.math.abs(r - g), kotlin.math.abs(g - b), kotlin.math.abs(r - b))
                    val idx = if (maxDiff < 14) {
                        val lum = (r * 77 + g * 150 + b * 29) ushr 8
                        216 + ((lum * 39) / 255).coerceIn(0, 39)
                    } else {
                        val ri = (r * 5 + 127) / 255
                        val gi = (g * 5 + 127) / 255
                        val bi = (b * 5 + 127) / 255
                        (ri * 36 + gi * 6 + bi).coerceIn(0, 215)
                    }
                    indexed[i] = idx.toByte()
                }

                // Graphic Control Extension
                out.write(0x21)
                out.write(0xF9)
                out.write(4)
                out.write(0x04) // disposal = do not dispose
                writeShortLE(out, delayCentis)
                out.write(0x00) // transparent index (unused)
                out.write(0x00)

                // Image Descriptor
                out.write(0x2C)
                writeShortLE(out, 0)
                writeShortLE(out, 0)
                writeShortLE(out, w)
                writeShortLE(out, h)
                out.write(0x00) // No local color table

                // LZW Image Data (minCodeSize = 8)
                writeLzwData(out, indexed)
            }

            // 5. GIF Trailer
            out.write(0x3B)

            FileOutputStream(outputFile).use { fos ->
                out.writeTo(fos)
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun buildPalette256(): ByteArray {
        val pal = ByteArray(256 * 3)
        var p = 0
        for (r in 0..5) {
            for (g in 0..5) {
                for (b in 0..5) {
                    pal[p++] = (r * 51).toByte()
                    pal[p++] = (g * 51).toByte()
                    pal[p++] = (b * 51).toByte()
                }
            }
        }
        for (i in 0 until 40) {
            val v = ((i * 255) / 39).toByte()
            pal[p++] = v
            pal[p++] = v
            pal[p++] = v
        }
        return pal
    }

    private fun writeShortLE(out: ByteArrayOutputStream, value: Int) {
        out.write(value and 0xFF)
        out.write((value ushr 8) and 0xFF)
    }

    private fun writeLzwData(out: ByteArrayOutputStream, indices: ByteArray) {
        val minCodeSize = 8
        out.write(minCodeSize)

        val clearCode = 1 shl minCodeSize // 256
        val eoiCode = clearCode + 1       // 257
        var nextCode = eoiCode + 1        // 258
        var codeSize = minCodeSize + 1    // 9

        // Compact open-addressed hash table for LZW (prefix << 8 | suffix) -> code
        val tableSize = 8192
        val keys = IntArray(tableSize) { -1 }
        val vals = IntArray(tableSize)

        fun clearTable() {
            keys.fill(-1)
            nextCode = eoiCode + 1
            codeSize = minCodeSize + 1
        }

        val subBlock = ByteArray(256)
        var subLen = 0
        var bitBuf = 0
        var bitCount = 0

        fun flushSubBlock() {
            if (subLen > 0) {
                out.write(subLen)
                out.write(subBlock, 0, subLen)
                subLen = 0
            }
        }

        fun emitCode(code: Int) {
            bitBuf = bitBuf or (code shl bitCount)
            bitCount += codeSize
            while (bitCount >= 8) {
                subBlock[subLen++] = (bitBuf and 0xFF).toByte()
                if (subLen == 255) flushSubBlock()
                bitBuf = bitBuf ushr 8
                bitCount -= 8
            }
        }

        emitCode(clearCode)
        var prefix = indices[0].toInt() and 0xFF

        for (i in 1 until indices.size) {
            val suffix = indices[i].toInt() and 0xFF
            val key = (prefix shl 8) or suffix
            var slot = ((key * 2654435761L).toInt() ushr 19) and (tableSize - 1)
            var found = -1
            while (true) {
                val k = keys[slot]
                if (k == -1) break
                if (k == key) {
                    found = vals[slot]
                    break
                }
                slot = (slot + 1) and (tableSize - 1)
            }

            if (found != -1) {
                prefix = found
            } else {
                emitCode(prefix)
                if (nextCode < 4096) {
                    keys[slot] = key
                    vals[slot] = nextCode
                    if (nextCode == (1 shl codeSize) && codeSize < 12) {
                        codeSize++
                    }
                    nextCode++
                } else {
                    emitCode(clearCode)
                    clearTable()
                }
                prefix = suffix
            }
        }

        emitCode(prefix)
        emitCode(eoiCode)
        if (bitCount > 0) {
            subBlock[subLen++] = (bitBuf and 0xFF).toByte()
        }
        flushSubBlock()
        out.write(0x00) // Block terminator
    }
}
