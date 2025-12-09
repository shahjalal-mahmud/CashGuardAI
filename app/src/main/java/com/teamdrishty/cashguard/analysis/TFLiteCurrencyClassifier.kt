package com.teamdrishty.cashguard.analysis

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import org.tensorflow.lite.support.image.TensorImage
import org.tensorflow.lite.task.vision.classifier.ImageClassifier
import org.tensorflow.lite.task.vision.classifier.Classifications
import java.io.BufferedReader
import java.io.InputStreamReader

class TFLiteCurrencyClassifier(private val context: Context) {

    private var currentClassifier: ImageClassifier? = null
    private var currentLabels: List<String> = listOf()
    private var currentModelType: String = ""

    fun initializeClassifier(modelType: String) {
        if (currentModelType == modelType && currentClassifier != null) {
            return // Already initialized with this model
        }

        currentModelType = modelType

        // Determine model and label file names based on modelType
        val modelFileName = when (modelType) {
            "200" -> "model_200.tflite"
            "500" -> "model_500.tflite"
            else -> throw IllegalArgumentException("Invalid model type: $modelType")
        }

        val labelFileName = when (modelType) {
            "200" -> "labels_200.txt"
            "500" -> "labels_500.txt"
            else -> throw IllegalArgumentException("Invalid model type: $modelType")
        }

        // Close previous classifier if exists
        currentClassifier?.close()

        // Load new labels
        currentLabels = loadLabels(context, labelFileName)

        // Initialize new classifier
        currentClassifier = try {
            val options = ImageClassifier.ImageClassifierOptions.builder()
                .setMaxResults(1)
                .build()

            ImageClassifier.createFromFileAndOptions(
                context,
                modelFileName,
                options
            )
        } catch (e: Exception) {
            Log.e("TFLiteCurrencyClassifier", "Failed to initialize classifier for $modelType", e)
            null
        }

        if (currentClassifier != null) {
            Log.d("TFLiteCurrencyClassifier", "Model $modelFileName loaded successfully")
            Log.d("TFLiteCurrencyClassifier", "Available labels: ${currentLabels.size}")
        } else {
            Log.e("TFLiteCurrencyClassifier", "Model $modelFileName failed to load")
        }
    }

    private fun loadLabels(context: Context, labelFileName: String): List<String> {
        return try {
            val inputStream = context.assets.open(labelFileName)
            val reader = BufferedReader(InputStreamReader(inputStream))
            val labels = mutableListOf<String>()
            reader.useLines { lines ->
                lines.forEach { label ->
                    // For labels like "0 Real 200 Notes", extract "Real 200 Notes"
                    val cleanedLabel = label.substringAfter(" ").trim()
                    labels.add(cleanedLabel)
                }
            }
            Log.d("TFLiteCurrencyClassifier", "Successfully loaded ${labels.size} labels from $labelFileName")
            labels
        } catch (e: Exception) {
            Log.e("TFLiteCurrencyClassifier", "Failed to load $labelFileName", e)
            when (labelFileName) {
                "labels_200.txt" -> listOf("Real 200 Notes", "Fake 200 Notes")
                "labels_500.txt" -> listOf("Real 500 Notes", "Fake 500 Notes")
                else -> listOf("Real", "Fake") // Fallback
            }
        }
    }

    fun classify(bitmap: Bitmap, modelType: String): Pair<String, Float> {
        if (currentClassifier == null || currentModelType != modelType) {
            initializeClassifier(modelType)
        }

        if (currentClassifier == null) {
            Log.e("TFLiteCurrencyClassifier", "Classifier not initialized")
            return Pair("Error", 0f)
        }

        return try {
            // Resize bitmap to expected input size
            val resizedBitmap = Bitmap.createScaledBitmap(bitmap, 224, 224, true)
            val tensorImage = TensorImage.fromBitmap(resizedBitmap)

            val results: List<Classifications> = currentClassifier!!.classify(tensorImage)

            if (results.isNotEmpty() && results[0].categories.isNotEmpty()) {
                val category = results[0].categories[0]

                val labelIndex = category.label.toIntOrNull()
                val labelName = if (labelIndex != null && labelIndex < currentLabels.size) {
                    currentLabels[labelIndex]
                } else {
                    category.label
                }

                Log.d("TFLiteCurrencyClassifier", "Detection for $modelType: '$labelName' (${(category.score * 100).toInt()}%)")

                Pair(labelName, category.score)
            } else {
                Pair("Unknown", 0f)
            }
        } catch (e: Exception) {
            Log.e("TFLiteCurrencyClassifier", "Classification error", e)
            Pair("Error", 0f)
        }
    }

    fun cleanup() {
        currentClassifier?.close()
        currentClassifier = null
        currentLabels = listOf()
        currentModelType = ""
    }
}