package com.teamdrishty.cashguard.analysis

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import org.tensorflow.lite.support.image.TensorImage
import org.tensorflow.lite.task.vision.classifier.ImageClassifier
import org.tensorflow.lite.task.vision.classifier.Classifications
import java.io.BufferedReader
import java.io.InputStreamReader

class TFLiteCurrencyClassifier(private val context: Context, private val noteType: String = "200") {

    private val classifier: ImageClassifier?
    private val labels: List<String>

    init {
        // Load labels based on note type
        labels = loadLabels(context, noteType)

        // Initialize classifier with error handling
        classifier = try {
            val options = ImageClassifier.ImageClassifierOptions.builder()
                .setMaxResults(1)
                .build()

            val modelFileName = if (noteType == "500") "model_500.tflite" else "model_200.tflite"

            ImageClassifier.createFromFileAndOptions(
                context,
                modelFileName,
                options
            )
        } catch (e: Exception) {
            Log.e("TFLiteCurrencyClassifier", "Failed to initialize classifier for $noteType tk note", e)
            null
        }

        if (classifier != null) {
            Log.d("TFLiteCurrencyClassifier", "Model for $noteType tk loaded successfully")
            Log.d("TFLiteCurrencyClassifier", "Available labels: $labels")
        } else {
            Log.e("TFLiteCurrencyClassifier", "Model for $noteType tk failed to load")
        }
    }

    private fun loadLabels(context: Context, noteType: String): List<String> {
        val fileName = if (noteType == "500") "labels_500.txt" else "labels_200.txt"

        return try {
            val inputStream = context.assets.open(fileName)
            val reader = BufferedReader(InputStreamReader(inputStream))
            val labels = mutableListOf<String>()
            reader.useLines { lines ->
                lines.forEach { label ->
                    // For labels like "0 Real 500 Notes", extract "Real 500 Notes"
                    val cleanedLabel = label.substringAfter(" ").trim()
                    labels.add(cleanedLabel)
                }
            }
            Log.d("TFLiteCurrencyClassifier", "Successfully loaded ${labels.size} labels from $fileName: $labels")
            labels
        } catch (e: Exception) {
            Log.e("TFLiteCurrencyClassifier", "Failed to load $fileName", e)
            // Fallback labels
            if (noteType == "500") {
                listOf("Real 500 Notes", "Fake 500 Notes")
            } else {
                listOf("Real 200 Notes", "Fake 200 Notes")
            }
        }
    }

    fun classify(bitmap: Bitmap): Pair<String, Float> {
        if (classifier == null) {
            Log.e("TFLiteCurrencyClassifier", "Classifier not initialized")
            return Pair("Error", 0f)
        }

        return try {
            // Resize bitmap to expected input size
            val resizedBitmap = Bitmap.createScaledBitmap(bitmap, 224, 224, true)
            val tensorImage = TensorImage.fromBitmap(resizedBitmap)

            val results: List<Classifications> = classifier.classify(tensorImage)

            if (results.isNotEmpty() && results[0].categories.isNotEmpty()) {
                val category = results[0].categories[0]

                val labelIndex = category.label.toIntOrNull()
                val labelName = if (labelIndex != null && labelIndex < labels.size) {
                    labels[labelIndex]
                } else {
                    category.label
                }

                Log.d("TFLiteCurrencyClassifier", "Detection for $noteType tk: '$labelName' (${(category.score * 100).toInt()}%)")

                Pair(labelName, category.score)
            } else {
                Pair("Unknown", 0f)
            }
        } catch (e: Exception) {
            Log.e("TFLiteCurrencyClassifier", "Classification error", e)
            Pair("Error", 0f)
        }
    }
}