package com.example.myapplication.ml

import android.content.Context
import android.graphics.Bitmap
// Removed ML Kit imports to avoid compilation issues
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

data class CrackDetectionResult(
    val hasCrack: Boolean,
    val confidence: Float,
    val crackType: String? = null,
    val severity: String? = null
)

class CrackDetectionModel(private val context: Context) {
    
    // Your trained YOLOv8 TensorFlow Lite model
    private val yolov8Model = YOLOv8Model(context)
    
    /**
     * Detect cracks in the given bitmap using your trained model
     */
    suspend fun detectCracks(bitmap: Bitmap): CrackDetectionResult = withContext(Dispatchers.IO) {
        try {
            // First try your trained YOLOv8 model
            if (yolov8Model.isModelLoaded()) {
                val modelResult = yolov8Model.predict(bitmap)
                return@withContext CrackDetectionResult(
                    hasCrack = modelResult.hasCrack,
                    confidence = modelResult.confidence,
                    crackType = modelResult.crackType,
                    severity = modelResult.severity
                )
            }
            
            // Fallback to custom crack detection algorithm
            return@withContext detectCracksCustom(bitmap)
            
        } catch (e: Exception) {
            // Fallback to custom detection
            return@withContext detectCracksCustom(bitmap)
        }
    }
    
    /**
     * Custom crack detection using image processing techniques
     */
    private fun detectCracksCustom(bitmap: Bitmap): CrackDetectionResult {
        try {
            // Convert to grayscale for analysis
            val grayBitmap = convertToGrayscale(bitmap)
            
            // Apply edge detection (simplified)
            val edges = detectEdges(grayBitmap)
            
            // Analyze edge patterns for crack characteristics
            val crackScore = analyzeCrackPatterns(edges)
            
            val hasCrack = crackScore > 0.3f
            val confidence = crackScore.coerceIn(0f, 1f)
            
            return CrackDetectionResult(
                hasCrack = hasCrack,
                confidence = confidence,
                crackType = if (hasCrack) "Wall Crack" else null,
                severity = if (hasCrack) determineSeverity(confidence) else null
            )
            
        } catch (e: Exception) {
            return CrackDetectionResult(
                hasCrack = false,
                confidence = 0f
            )
        }
    }
    
    private fun convertToGrayscale(bitmap: Bitmap): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        
        for (i in pixels.indices) {
            val pixel = pixels[i]
            val r = (pixel shr 16) and 0xFF
            val g = (pixel shr 8) and 0xFF
            val b = pixel and 0xFF
            val gray = (r * 0.299 + g * 0.587 + b * 0.114).toInt()
            pixels[i] = (0xFF shl 24) or (gray shl 16) or (gray shl 8) or gray
        }
        
        val grayBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        grayBitmap.setPixels(pixels, 0, width, 0, 0, width, height)
        return grayBitmap
    }
    
    private fun detectEdges(bitmap: Bitmap): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        
        val edgePixels = IntArray(width * height)
        
        // Simple Sobel edge detection
        for (y in 1 until height - 1) {
            for (x in 1 until width - 1) {
                val gx = getPixelIntensity(pixels, x - 1, y - 1, width) * -1 +
                        getPixelIntensity(pixels, x + 1, y - 1, width) * 1 +
                        getPixelIntensity(pixels, x - 1, y, width) * -2 +
                        getPixelIntensity(pixels, x + 1, y, width) * 2 +
                        getPixelIntensity(pixels, x - 1, y + 1, width) * -1 +
                        getPixelIntensity(pixels, x + 1, y + 1, width) * 1
                
                val gy = getPixelIntensity(pixels, x - 1, y - 1, width) * -1 +
                        getPixelIntensity(pixels, x, y - 1, width) * -2 +
                        getPixelIntensity(pixels, x + 1, y - 1, width) * -1 +
                        getPixelIntensity(pixels, x - 1, y + 1, width) * 1 +
                        getPixelIntensity(pixels, x, y + 1, width) * 2 +
                        getPixelIntensity(pixels, x + 1, y + 1, width) * 1
                
                val magnitude = kotlin.math.sqrt((gx * gx + gy * gy).toDouble()).toInt()
                val edgeValue = magnitude.coerceIn(0, 255)
                edgePixels[y * width + x] = (0xFF shl 24) or (edgeValue shl 16) or (edgeValue shl 8) or edgeValue
            }
        }
        
        val edgeBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        edgeBitmap.setPixels(edgePixels, 0, width, 0, 0, width, height)
        return edgeBitmap
    }
    
    private fun getPixelIntensity(pixels: IntArray, x: Int, y: Int, width: Int): Int {
        if (x < 0 || x >= width || y < 0 || y >= pixels.size / width) return 0
        val pixel = pixels[y * width + x]
        return (pixel shr 16) and 0xFF // Red channel as intensity
    }
    
    private fun analyzeCrackPatterns(edgeBitmap: Bitmap): Float {
        val width = edgeBitmap.width
        val height = edgeBitmap.height
        val pixels = IntArray(width * height)
        edgeBitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        
        var totalEdges = 0
        var strongEdges = 0
        var linearPatterns = 0
        
        // Analyze edge patterns
        for (y in 1 until height - 1) {
            for (x in 1 until width - 1) {
                val intensity = getPixelIntensity(pixels, x, y, width)
                if (intensity > 50) {
                    totalEdges++
                    if (intensity > 150) {
                        strongEdges++
                    }
                    
                    // Check for linear patterns (crack characteristics)
                    if (isLinearPattern(pixels, x, y, width, height)) {
                        linearPatterns++
                    }
                }
            }
        }
        
        if (totalEdges == 0) return 0f
        
        val edgeDensity = totalEdges.toFloat() / (width * height)
        val strongEdgeRatio = strongEdges.toFloat() / totalEdges
        val linearPatternRatio = linearPatterns.toFloat() / totalEdges
        
        // Combine metrics for crack detection
        return (edgeDensity * 0.3f + strongEdgeRatio * 0.4f + linearPatternRatio * 0.3f)
    }
    
    private fun isLinearPattern(pixels: IntArray, x: Int, y: Int, width: Int, height: Int): Boolean {
        // Check for linear patterns in 8 directions
        val directions = arrayOf(
            intArrayOf(-1, -1), intArrayOf(0, -1), intArrayOf(1, -1),
            intArrayOf(-1, 0), intArrayOf(1, 0),
            intArrayOf(-1, 1), intArrayOf(0, 1), intArrayOf(1, 1)
        )
        
        var linearCount = 0
        for (dir in directions) {
            val nx = x + dir[0]
            val ny = y + dir[1]
            if (nx >= 0 && nx < width && ny >= 0 && ny < height) {
                val neighborIntensity = getPixelIntensity(pixels, nx, ny, width)
                if (neighborIntensity > 100) {
                    linearCount++
                }
            }
        }
        
        return linearCount >= 2 // At least 2 strong neighbors suggest linear pattern
    }
    
    private fun determineSeverity(confidence: Float): String {
        return when {
            confidence >= 0.8f -> "High"
            confidence >= 0.6f -> "Medium"
            confidence >= 0.4f -> "Low"
            else -> "Very Low"
        }
    }
    
    /**
     * Clean up resources
     */
    fun close() {
        yolov8Model.close()
    }
}
