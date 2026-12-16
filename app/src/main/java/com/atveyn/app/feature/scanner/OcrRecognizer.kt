package com.atveyn.app.feature.scanner

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri

data class OcrResult(
    val items: List<TimetableParser.TextItemWithBox>,
    val rawLines: List<String>,
    val isSupported: Boolean = true,
    val unsupportedMessage: String? = null
)

interface OcrRecognizer {
    val isAvailable: Boolean
    suspend fun recognizeUri(context: Context, uri: Uri): OcrResult
    suspend fun recognizeBitmap(bitmap: Bitmap): OcrResult
    fun close()
}
