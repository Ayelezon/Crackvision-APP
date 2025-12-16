# Wall Crack Detection App

An Android application that uses machine learning to detect wall cracks from camera images.

## Features

- **Camera Integration**: Take photos directly within the app
- **ML-Powered Detection**: Uses Google ML Kit and custom image processing algorithms
- **Real-time Analysis**: Instant crack detection with confidence scores
- **User-friendly Interface**: Clean, modern UI built with Jetpack Compose
- **Permission Handling**: Proper camera permission management

## How It Works

1. **Launch the App**: Open the Wall Crack Detection app
2. **Grant Permissions**: Allow camera access when prompted
3. **Point and Shoot**: Aim the camera at a wall crack and tap the capture button
4. **View Results**: Get instant analysis showing:
   - Whether a crack was detected
   - Confidence percentage
   - Crack type and severity (if detected)

## Technical Implementation

### Architecture
- **UI**: Jetpack Compose with Material 3 design
- **Camera**: CameraX for camera functionality
- **ML**: Google ML Kit + custom image processing
- **Permissions**: Accompanist Permissions library

### Key Components

#### 1. Camera Management (`CameraManager.kt`)
- Handles camera initialization and lifecycle
- Manages image capture functionality
- Provides preview and capture controls

#### 2. ML Detection (`CrackDetectionModel.kt`)
- Integrates Google ML Kit for initial analysis
- Implements custom edge detection algorithms
- Provides fallback detection using image processing techniques
- Returns confidence scores and crack characteristics

#### 3. Image Processing (`ImageUtils.kt`)
- Bitmap manipulation and optimization
- EXIF orientation handling
- Image normalization for ML models
- Memory-efficient image loading

#### 4. UI Components (`CrackDetectionScreen.kt`)
- Camera preview interface
- Results display with visual feedback
- Permission handling dialogs
- Loading states and error handling

### Detection Algorithm

The app uses a two-tier detection approach:

1. **ML Kit Integration**: Uses Google's pre-trained models for general object detection
2. **Custom Algorithm**: Implements edge detection and pattern analysis:
   - Converts images to grayscale
   - Applies Sobel edge detection
   - Analyzes linear patterns characteristic of cracks
   - Calculates confidence scores based on edge density and patterns

### Permissions Required

- `CAMERA`: Required for taking photos
- `WRITE_EXTERNAL_STORAGE`: For saving captured images
- `READ_EXTERNAL_STORAGE`: For accessing saved images

## Usage Instructions

1. **First Launch**: Grant camera permission when prompted
2. **Taking Photos**: 
   - Point camera at wall surface
   - Ensure good lighting
   - Hold device steady
   - Tap the capture button
3. **Viewing Results**: 
   - Results appear automatically after capture
   - Green checkmark = No crack detected
   - Red X = Crack detected with details
4. **Taking New Photos**: Use "New Photo" or "Retake" buttons

## Technical Requirements

- **Minimum SDK**: 24 (Android 7.0)
- **Target SDK**: 36 (Android 14)
- **Camera**: Required hardware feature
- **Storage**: For saving captured images

## Dependencies

- CameraX for camera functionality
- Google ML Kit for machine learning
- TensorFlow Lite for custom models
- Accompanist Permissions for permission handling
- Jetpack Compose for UI

## Future Enhancements

- Custom trained models for better accuracy
- Batch processing of multiple images
- Export results to reports
- Integration with cloud services
- Advanced image preprocessing options

## Troubleshooting

**Camera not working**: Ensure camera permission is granted
**Poor detection accuracy**: Try better lighting and hold device steady
**App crashes**: Check available storage space
**Slow performance**: Close other apps to free up memory

## Development Notes

The app is built with modern Android development practices:
- Kotlin with coroutines for async operations
- Jetpack Compose for reactive UI
- MVVM architecture pattern
- Proper lifecycle management
- Memory-efficient image handling
