package com.atveyn.app.feature.scanner

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import com.atveyn.app.core.util.ImageUtils
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

object OcrRecognizerProvider {
    fun create(): OcrRecognizer = MlKitOcrRecognizer()
}

private class MlKitOcrRecognizer : OcrRecognizer {
    private val textRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    override val isAvailable: Boolean = true

    override suspend fun recognizeUri(context: Context, uri: Uri): OcrResult {
        val image = try {
            InputImage.fromFilePath(context, uri)
        } catch (_: Exception) {
            val bitmap = ImageUtils.decodeAndNormalizeBitmap(context, uri, maxDimension = 1800)
                ?: return OcrResult(
                    items = emptyList(),
                    rawLines = emptyList(),
                    isSupported = false,
                    unsupportedMessage = "Failed to decode image safely. You can enter classes manually."
                )
            InputImage.fromBitmap(bitmap, 0)
        }
        val result = Tasks.await(textRecognizer.process(image))
        return convertMlKitText(result)
    }

    override suspend fun recognizeBitmap(bitmap: Bitmap): OcrResult {
        val image = InputImage.fromBitmap(bitmap, 0)
        val result = Tasks.await(textRecognizer.process(image))
        return convertMlKitText(result)
    }

    override fun close() {
        textRecognizer.close()
    }

    private fun convertMlKitText(mlKitText: Text): OcrResult {
        val items = mutableListOf<TimetableParser.TextItemWithBox>()
        val rawLines = mutableListOf<String>()

        for (block in mlKitText.textBlocks) {
            for (line in block.lines) {
                val box = line.boundingBox
                if (box != null && line.text.isNotBlank()) {
                    items.add(
                        TimetableParser.TextItemWithBox(
                            text = line.text.trim(),
                            rect = box,
                            left = box.left.toFloat(),
                            top = box.top.toFloat(),
                            right = box.right.toFloat(),
                            bottom = box.bottom.toFloat()
                        )
                    )
                }
                rawLines.add(line.text)
            }
        }
        return OcrResult(items = items, rawLines = rawLines, isSupported = true)
    }
}
