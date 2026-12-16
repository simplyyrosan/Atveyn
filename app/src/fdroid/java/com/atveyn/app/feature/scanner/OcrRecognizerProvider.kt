package com.atveyn.app.feature.scanner

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri

object OcrRecognizerProvider {
    fun create(): OcrRecognizer = FossNoOpOcrRecognizer()
}

private class FossNoOpOcrRecognizer : OcrRecognizer {
    override val isAvailable: Boolean = false

    override suspend fun recognizeUri(context: Context, uri: Uri): OcrResult = OcrResult(
        items = emptyList(),
        rawLines = emptyList(),
        isSupported = false,
        unsupportedMessage = "Image/PDF OCR uses Google ML Kit and is excluded from the 100% FOSS F-Droid build. Please use Enter Manually or Timetable Presets."
    )

    override suspend fun recognizeBitmap(bitmap: Bitmap): OcrResult = OcrResult(
        items = emptyList(),
        rawLines = emptyList(),
        isSupported = false,
        unsupportedMessage = "Image/PDF OCR uses Google ML Kit and is excluded from the 100% FOSS F-Droid build. Please use Enter Manually or Timetable Presets."
    )

    override fun close() = Unit
}
