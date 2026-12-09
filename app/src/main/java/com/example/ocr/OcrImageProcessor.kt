package com.example.ocr

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

object OcrImageProcessor {

  suspend fun recognizeFromUri(context: Context, uri: Uri): Result<ParsedReceiptData> {
    return try {
      val image = InputImage.fromFilePath(context, uri)
      val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
      val text =
        suspendCancellableCoroutine { continuation ->
          recognizer
            .process(image)
            .addOnSuccessListener { visionText ->
              if (continuation.isActive) {
                continuation.resume(visionText.text)
              }
            }
            .addOnFailureListener { e ->
              if (continuation.isActive) {
                continuation.resumeWithException(e)
              }
            }
          continuation.invokeOnCancellation { recognizer.close() }
        }
      recognizer.close()
      if (text.isBlank()) {
        Result.failure(IllegalStateException("Tidak ada teks yang terbaca pada gambar."))
      } else {
        Result.success(ReceiptOcrParser.parseOcrText(text))
      }
    } catch (e: Exception) {
      Result.failure(e)
    }
  }
}
