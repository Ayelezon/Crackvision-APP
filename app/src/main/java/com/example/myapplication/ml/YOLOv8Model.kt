package com.example.myapplication.ml

import android.content.Context
import android.graphics.Bitmap
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel

data class YOLOv8Output(
    val hasCrack: Boolean,
    val confidence: Float,
    val boundingBoxes: List<BoundingBox> = emptyList(),
    val crackType: String? = null,
    val severity: String? = null
)

data class BoundingBox(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val confidence: Float,
    val classId: Int
)

class YOLOv8Model(private val context: Context) {
    
    private var interpreter: Interpreter? = null
    private val modelFileName = "yolov8_crack_detection.tflite"
    
    // YOLOv8 specifications
    private val inputSize = 640
    private val numClasses = 2 // crack, no_crack
    private val confidenceThreshold = 0.5f
    private val nmsThreshold = 0.4f
    
    init {
        loadModel()
    }
    
    private fun loadModel() {
        try {
            val modelBuffer = loadModelFile()
            val options = Interpreter.Options().apply {
                setNumThreads(4)
                setUseNNAPI(true)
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
     * Run YOLOv8 inference on the provided bitmap
     */
    fun predict(bitmap: Bitmap): YOLOv8Output {
        val interpreter = this.interpreter ?: return YOLOv8Output(false, 0f)
        
        try {
            // Preprocess the image for YOLOv8
            val inputBuffer = preprocessImage(bitmap)
            
            // Prepare output buffer for YOLOv8
            // YOLOv8 output format: [batch, num_detections, 6] where 6 = [x, y, w, h, conf, class]
            val outputBuffer = Array(1) { Array(25200) { FloatArray(6) } } // 25200 is typical for YOLOv8
            
            // Run inference
            interpreter.run(inputBuffer, outputBuffer)
            
            // Process YOLOv8 results
            val detections = processYOLOv8Output(outputBuffer[0])
            
            // Filter for crack detections
            val crackDetections = detections.filter { it.classId == 1 && it.confidence > confidenceThreshold }
            
            val hasCrack = crackDetections.isNotEmpty()
            val maxConfidence = crackDetections.maxOfOrNull { it.confidence } ?: 0f
            
            return YOLOv8Output(
                hasCrack = hasCrack,
                confidence = maxConfidence,
                boundingBoxes = crackDetections,
                crackType = if (hasCrack) "Wall Crack" else null,
                severity = if (hasCrack) determineSeverity(maxConfidence) else null
            )
            
        } catch (e: Exception) {
            e.printStackTrace()
            return YOLOv8Output(false, 0f)
        }
    }
    
    private fun preprocessImage(bitmap: Bitmap): ByteBuffer {
        // Resize to YOLOv8 input size (640x640)
        val resizedBitmap = Bitmap.createScaledBitmap(bitmap, inputSize, inputSize, true)
        
        // Convert to ByteBuffer
        val byteBuffer = ByteBuffer.allocateDirect(4 * inputSize * inputSize * 3)
        byteBuffer.order(ByteOrder.nativeOrder())
        
        val pixels = IntArray(inputSize * inputSize)
        resizedBitmap.getPixels(pixels, 0, inputSize, 0, 0, inputSize, inputSize)
        
        for (pixel in pixels) {
            // Normalize to [0, 1] for YOLOv8
            val r = ((pixel shr 16) and 0xFF) / 255.0f
            val g = ((pixel shr 8) and 0xFF) / 255.0f
            val b = (pixel and 0xFF) / 255.0f
            
            byteBuffer.putFloat(r)
            byteBuffer.putFloat(g)
            byteBuffer.putFloat(b)
        }
        
        return byteBuffer
    }
    
    private fun processYOLOv8Output(output: Array<FloatArray>): List<BoundingBox> {
        val detections = mutableListOf<BoundingBox>()
        
        for (detection in output) {
            val confidence = detection[4]
            val classId = detection[5].toInt()
            
            if (confidence > confidenceThreshold) {
                detections.add(
                    BoundingBox(
                        x = detection[0],
                        y = detection[1],
                        width = detection[2],
                        height = detection[3],
                        confidence = confidence,
                        classId = classId
                    )
                )
            }
        }
        
        // Apply Non-Maximum Suppression (NMS)
        return applyNMS(detections)
    }
    
    private fun applyNMS(detections: List<BoundingBox>): List<BoundingBox> {
        // Sort by confidence
        val sortedDetections = detections.sortedByDescending { it.confidence }
        val result = mutableListOf<BoundingBox>()
        
        for (detection in sortedDetections) {
            var shouldAdd = true
            
            for (existing in result) {
                if (calculateIoU(detection, existing) > nmsThreshold) {
                    shouldAdd = false
                    break
                }
            }
            
            if (shouldAdd) {
                result.add(detection)
            }
        }
        
        return result
    }
    
    private fun calculateIoU(box1: BoundingBox, box2: BoundingBox): Float {
        val x1 = maxOf(box1.x, box2.x)
        val y1 = maxOf(box1.y, box2.y)
        val x2 = minOf(box1.x + box1.width, box2.x + box2.width)
        val y2 = minOf(box1.y + box1.height, box2.y + box2.height)
        
        val intersection = maxOf(0f, x2 - x1) * maxOf(0f, y2 - y1)
        val area1 = box1.width * box1.height
        val area2 = box2.width * box2.height
        val union = area1 + area2 - intersection
        
        return if (union > 0) intersection / union else 0f
    }
    
    private fun determineSeverity(confidence: Float): String {
        return when {
            confidence >= 0.9f -> "High"
            confidence >= 0.7f -> "Medium"
            confidence >= 0.5f -> "Low"
            else -> "Very Low"
        }
    }
    
    fun isModelLoaded(): Boolean {
        return interpreter != null
    }
    
    fun close() {
        interpreter?.close()
        interpreter = null
    }
}
