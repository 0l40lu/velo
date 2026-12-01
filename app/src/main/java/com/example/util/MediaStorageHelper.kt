package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import kotlin.math.max

object MediaStorageHelper {
  private fun mediaDir(context: Context): File =
    File(context.filesDir, "velodrive_media").apply { mkdirs() }

  fun createCaptureFile(context: Context, prefix: String): File =
    File(mediaDir(context), "${prefix}_${UUID.randomUUID()}.jpg")

  suspend fun persistUriLocally(context: Context, sourceUri: Uri, prefix: String): String? =
    withContext(Dispatchers.IO) {
      runCatching {
        if (sourceUri.scheme == "file") return@runCatching sourceUri.toString()
        val destFile = File(mediaDir(context), "${prefix}_${UUID.randomUUID()}.jpg")
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
          destFile.outputStream().use { output ->
            input.copyTo(output)
          }
        }
        if (destFile.exists() && destFile.length() > 0L) {
          Uri.fromFile(destFile).toString()
        } else {
          null
        }
      }.getOrNull()
    }

  /**
   * Produces a compact JPEG Data URL (<= 160 KB) for private admin KYC review
   * in the separate Web Admin Dashboard without requiring Firebase Storage.
   */
  suspend fun encodeCompressedDataUrl(
    context: Context,
    uriString: String,
    maxDimensionPx: Int = 420,
    maxChars: Int = 160_000,
  ): String? = withContext(Dispatchers.IO) {
    runCatching {
      val uri = Uri.parse(uriString)
      val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, bounds)
      }
      if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

      var sampleSize = 1
      val largest = max(bounds.outWidth, bounds.outHeight)
      while (largest / sampleSize > maxDimensionPx * 2) {
        sampleSize *= 2
      }
      val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
      val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, decodeOpts)
      } ?: return@runCatching null

      val scale = maxDimensionPx.toFloat() / max(decoded.width, decoded.height).toFloat()
      val scaled = if (scale < 1f) {
        Bitmap.createScaledBitmap(
          decoded,
          (decoded.width * scale).toInt().coerceAtLeast(1),
          (decoded.height * scale).toInt().coerceAtLeast(1),
          true,
        ).also { decoded.recycle() }
      } else {
        decoded
      }

      var quality = 64
      var dataUrl: String? = null
      while (quality >= 30) {
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
        val encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        val candidate = "data:image/jpeg;base64,$encoded"
        if (candidate.length <= maxChars) {
          dataUrl = candidate
          break
        }
        quality -= 12
      }
      scaled.recycle()
      dataUrl
    }.getOrNull()
  }
}
