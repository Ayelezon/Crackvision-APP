package com.example.myapplication.ui

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.camera.view.PreviewView
import com.example.myapplication.camera.CameraManager
import com.example.myapplication.ml.CrackDetectionModel
import com.example.myapplication.ml.CrackDetectionResult
import com.example.myapplication.permissions.PermissionRequired
import com.example.myapplication.permissions.rememberCameraPermissionState
import com.example.myapplication.utils.ImageUtils
import kotlinx.coroutines.launch

@Composable
fun CrackDetectionScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cameraPermission = rememberCameraPermissionState()
    
    var isAnalyzing by remember { mutableStateOf(false) }
    var detectionResult by remember { mutableStateOf<CrackDetectionResult?>(null) }
    var capturedImageUri by remember { mutableStateOf<Uri?>(null) }
    var showResults by remember { mutableStateOf(false) }
    
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraManager = remember {
        CameraManager(context, lifecycleOwner)
    }
    
    val crackDetectionModel = remember {
        CrackDetectionModel(context)
    }
    
    // Handle image capture
    LaunchedEffect(cameraManager) {
        cameraManager.setOnImageCaptured { uri ->
            capturedImageUri = uri
            showResults = true
            isAnalyzing = true
            
            scope.launch {
                try {
                    val bitmap = ImageUtils.createBitmapFromPath(uri.path ?: "")
                    if (bitmap != null) {
                        val result = crackDetectionModel.detectCracks(bitmap)
                        detectionResult = result
                    }
                } catch (e: Exception) {
                    detectionResult = CrackDetectionResult(
                        hasCrack = false,
                        confidence = 0f
                    )
                } finally {
                    isAnalyzing = false
                }
            }
        }
        
        cameraManager.setOnError { _ ->
            isAnalyzing = false
        }
    }
    
    // Cleanup on dispose
    DisposableEffect(Unit) {
        onDispose {
            cameraManager.cleanup()
            crackDetectionModel.close()
        }
    }
    
    PermissionRequired(
        permission = cameraPermission,
        content = {
            Box(modifier = Modifier.fillMaxSize()) {
                if (!showResults) {
                    // Camera Preview
                    CameraPreview(
                        cameraManager = cameraManager,
                        modifier = Modifier.fillMaxSize()
                    )
                    
                    // Camera Controls
                    CameraControls(
                        onCaptureClick = {
                            cameraManager.takePicture()
                        },
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                } else {
                    // Results Screen
                    ResultsScreen(
                        imageUri = capturedImageUri,
                        detectionResult = detectionResult,
                        isAnalyzing = isAnalyzing,
                        onRetakePhoto = {
                            showResults = false
                            capturedImageUri = null
                            detectionResult = null
                        },
                        onNewPhoto = {
                            showResults = false
                            capturedImageUri = null
                            detectionResult = null
                        }
                    )
                }
            }
        }
    )
}

@Composable
fun CameraPreview(
    cameraManager: CameraManager,
    modifier: Modifier = Modifier
) {
    AndroidView(
        factory = { context ->
            PreviewView(context).apply {
                cameraManager.startCamera(this)
            }
        },
        modifier = modifier
    )
}

@Composable
fun CameraControls(
    onCaptureClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Instructions
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
            )
        ) {
            Text(
                text = "Point the camera at a wall crack and tap the capture button",
                modifier = Modifier.padding(16.dp),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        
        // Capture Button
        FloatingActionButton(
            onClick = onCaptureClick,
            modifier = Modifier.size(80.dp),
            containerColor = MaterialTheme.colorScheme.primary
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Capture Photo",
                modifier = Modifier.size(32.dp),
                tint = Color.White
            )
        }
    }
}

@Composable
fun ResultsScreen(
    imageUri: Uri?,
    detectionResult: CrackDetectionResult?,
    isAnalyzing: Boolean,
    onRetakePhoto: () -> Unit,
    onNewPhoto: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Note: imageUri is available for future use (e.g., displaying captured image)
    val hasImage = imageUri != null
    
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header
        Text(
            text = "Crack Detection Results",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 24.dp)
        )
        
        if (isAnalyzing) {
            // Loading State
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(64.dp),
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Analyzing image for cracks...",
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        } else {
            // Results
            detectionResult?.let { result ->
                // Result Card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (result.hasCrack) 
                            MaterialTheme.colorScheme.errorContainer 
                        else 
                            MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = if (result.hasCrack) Icons.Default.Close else Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = if (result.hasCrack) 
                                MaterialTheme.colorScheme.error 
                            else 
                                MaterialTheme.colorScheme.primary
                        )
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        Text(
                            text = if (result.hasCrack) "Crack Detected!" else "No Crack Found",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (result.hasCrack) 
                                MaterialTheme.colorScheme.error 
                            else 
                                MaterialTheme.colorScheme.primary
                        )
                        
                        if (result.hasCrack) {
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            Text(
                                text = "Confidence: ${(result.confidence * 100).toInt()}%",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium
                            )
                            
                            result.crackType?.let { type ->
                                Text(
                                    text = "Type: $type",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            
                            result.severity?.let { severity ->
                                Text(
                                    text = "Severity: $severity",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            }
            
            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                OutlinedButton(
                    onClick = onRetakePhoto,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Retake")
                }
                
                Spacer(modifier = Modifier.width(16.dp))
                
                Button(
                    onClick = onNewPhoto,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("New Photo")
                }
            }
        }
    }
}
