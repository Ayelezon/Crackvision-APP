package com.example.myapplication.ml

import android.content.Context
import android.graphics.Bitmap
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import kotlin.math.exp

data class ModelOutput(
    val hasCrack: Boolean,
    val confidence: Float,
    val crackType: String? = null,
    val severity: String? = null
)

class TensorFlowLiteModel(private val context: Context) {
    
    private var interpreter: Interpreter? = null
    private val modelFileName = "yolov8_crack_detection.tflite" // Your YOLOv8 model file name
    
    // YOLOv8 model specifications
    private val inputSize = 640 // YOLOv8 typically uses 640x640 input
    private val numClasses = 2 // crack/no-crack
    
    init {
        loadModel()
    }
    
    private fun loadModel() {
        try {
            val modelBuffer = loadModelFile()
            val options = Interpreter.Options().apply {
                setNumThreads(4) // Use 4 threads for inference
                setUseNNAPI(true) // Use Android Neural Networks API if available
            }
            interpreter = Interpreter(modelBuffer, options)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    private fun loadModelFile(): MappedByteBuffer {
        val assetManager = context.assets
        val fileDescriptor = assetManager.openFd(modelFileName)
        val inputStream = FileInputStream(fileDescriptor.fileDescriptor)
        val fileChannel = inputStream.channel
        val startOffset = fileDescriptor.startOffset
        val declaredLength = fileDescriptor.declaredLength
        return fileChannel.map(FileChannel.MapMode.READ_ONLY, startOffset, declaredLength)
    }
    
    /**
     * Run inference on the provided bitmap
     */
    fun predict(bitmap: Bitmap): ModelOutput {
        val interpreter = this.interpreter ?: return ModelOutput(false, 0f)
        
        try {
            // Preprocess the image
            val inputBuffer = preprocessImage(bitmap)
            
            // Prepare output buffer
            val outputBuffer = Array(1) { FloatArray(numClasses) }
            
            // Run inference
            interpreter.run(inputBuffer, outputBuffer)
            
            // Process results
            val probabilities = outputBuffer[0]
            val crackProbability = probabilities[1] // Assuming index 1 is "crack" class
            val noCrackProbability = probabilities[0] // Assuming index 0 is "no-crack" class
            
            val hasCrack = crackProbability > noCrackProbability
            val confidence = if (hasCrack) crackProbability else noCrackProbability
            
            return ModelOutput(
                hasCrack = hasCrack,
                confidence = confidence,
                crackType = if (hasCrack) "Wall Crack" else null,
                severity = if (hasCrack) determineSeverity(confidence) else null
            )
            
        } catch (e: Exception) {
            e.printStackTrace()
            return ModelOutput(false, 0f)
        }
    }
    
    private fun preprocessImage(bitmap: Bitmap): ByteBuffer {
        // Resize bitmap to YOLOv8 input size (640x640)
        val resizedBitmap = Bitmap.createScaledBitmap(bitmap, inputSize, inputSize, true)
        
        // Convert to ByteBuffer for YOLOv8
        val byteBuffer = ByteBuffer.allocateDirect(4 * inputSize * inputSize * 3) // 4 bytes per float, RGB
        byteBuffer.order(ByteOrder.nativeOrder())
        
        val pixels = IntArray(inputSize * inputSize)
        resizedBitmap.getPixels(pixels, 0, inputSize, 0, 0, inputSize, inputSize)
        
        for (pixel in pixels) {
            // Extract RGB values and normalize to [0, 1] for YOLOv8
            val r = ((pixel shr 16) and 0xFF) / 255.0f
            val g = ((pixel shr 8) and 0xFF) / 255.0f
            val b = (pixel and 0xFF) / 255.0f
            
            byteBuffer.putFloat(r)
            byteBuffer.putFloat(g)
            byteBuffer.putFloat(b)
        }
        
        return byteBuffer
    }
    
    private fun determineSeverity(confidence: Float): String {
        return when {
            confidence >= 0.9f -> "High"
            confidence >= 0.7f -> "Medium"
            confidence >= 0.5f -> "Low"
            else -> "Very Low"
        }
    }
    
    /**
     * Check if model is loaded successfully
     */
    fun isModelLoaded(): Boolean {
        return interpreter != null
    }
    
    /**
     * Clean up resources
     */
    fun close() {
        interpreter?.close()
        interpreter = null
    }
}
