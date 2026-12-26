package com.rio.board

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.security.MessageDigest

/**
 * Copied pictures. Each one is copied into the app's private folder straight away, because the
 * permission to read the original ends when something else is copied.
 */
object ClipImages {
    private const val MAX_COUNT = 10
    private const val MAX_BYTES = 10 * 1024 * 1024
    const val PREFIX = "clip_"

    fun dir(ctx: Context): File = File(ctx.filesDir, "clipimg").apply { mkdirs() }

    /** Newest first. */
    fun all(ctx: Context): List<File> =
        dir(ctx).listFiles { f -> f.name.startsWith(PREFIX) && !f.name.endsWith(".tmp") }
            ?.sortedByDescending { it.lastModified() } ?: emptyList()

    fun mimeOf(f: File): String = when (f.extension) {
        "png" -> "image/png"
        "gif" -> "image/gif"
        "webp" -> "image/webp"
        else -> "image/jpeg"
    }

    /** Copies the picture at [uri]; false if it cannot be read or is too big. Call off the main thread. */
    @Synchronized
    fun add(ctx: Context, uri: Uri, mime: String): Boolean {
        val tmp = File(dir(ctx), PREFIX + "new.tmp")
        return try {
            val hash = MessageDigest.getInstance("SHA-1")
            var total = 0
            ctx.contentResolver.openInputStream(uri)?.use { input ->
                tmp.outputStream().use { out ->
                    val buf = ByteArray(16 * 1024)
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        total += n
                        if (total > MAX_BYTES) return@use
                        hash.update(buf, 0, n)
                        out.write(buf, 0, n)
                    }
                }
            } ?: return false
            if (total == 0 || total > MAX_BYTES) return false
            val ext = when (mime) {
                "image/png" -> "png"
                "image/gif" -> "gif"
                "image/webp" -> "webp"
                "image/jpeg", "image/jpg" -> "jpg"
                else -> null
            }
            val name = PREFIX + hash.digest().joinToString("") { "%02x".format(it) }.take(20)
            val dest = File(dir(ctx), name + "." + (ext ?: "png"))
            if (ext != null) {
                tmp.renameTo(dest)
            } else {
                // other formats (HEIC, BMP ...) are turned into PNG, which chat apps accept
                val bmp = BitmapFactory.decodeFile(tmp.path) ?: return false
                dest.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
            dest.setLastModified(System.currentTimeMillis())      // copied again: back to the top
            all(ctx).drop(MAX_COUNT).forEach { it.delete() }
            true
        } catch (e: Exception) {
            false
        } catch (e: OutOfMemoryError) {
            false
        } finally {
            tmp.delete()
        }
    }

    fun thumb(f: File, width: Int): Bitmap? = try {
        val size = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.path, size)
        var sample = 1
        while (size.outWidth / (sample * 2) >= width) sample *= 2
        BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = sample })
    } catch (e: Exception) {
        null
    } catch (e: OutOfMemoryError) {
        null
    }

    fun clear(ctx: Context) {
        all(ctx).forEach { it.delete() }
    }
}
