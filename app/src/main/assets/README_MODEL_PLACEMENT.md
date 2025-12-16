# Where to Place Your Trained Model

## 📁 Model File Location

Place your trained TensorFlow Lite model file in this directory:
```
app/src/main/assets/
```

## 📄 File Naming

Your model file should be named:
```
crack_detection_model.tflite
```

## 🔧 Model Requirements

### Input Specifications:
- **Input Size**: 224x224 pixels (adjustable in TensorFlowLiteModel.kt)
- **Input Format**: RGB image (3 channels)
- **Data Type**: Float32
- **Normalization**: Values should be normalized to [0, 1] range

### Output Specifications:
- **Output Shape**: [1, 2] (batch_size, num_classes)
- **Classes**: 
  - Index 0: "No Crack"
  - Index 1: "Crack"
- **Data Type**: Float32
- **Output Format**: Probability scores (0.0 to 1.0)

## 🚀 How to Add Your Model

1. **Convert your trained model to TensorFlow Lite format**:
   ```python
   import tensorflow as tf
   
   # Load your trained model
   model = tf.keras.models.load_model('your_model.h5')
   
   # Convert to TensorFlow Lite
   converter = tf.lite.TFLiteConverter.from_keras_model(model)
   converter.optimizations = [tf.lite.Optimize.DEFAULT]
   tflite_model = converter.convert()
   
   # Save the model
   with open('crack_detection_model.tflite', 'wb') as f:
       f.write(tflite_model)
   ```

2. **Place the .tflite file in the assets folder**:
   ```
   app/src/main/assets/crack_detection_model.tflite
   ```

3. **Update model parameters in TensorFlowLiteModel.kt if needed**:
   - `inputSize`: Change if your model expects different input size
   - `numClasses`: Change if your model has different number of classes

## 🔍 Model Integration

The app will automatically:
1. Load your model from assets on startup
2. Use your model for primary detection
3. Fall back to ML Kit if model fails to load
4. Use custom algorithms as final fallback

## 📊 Model Performance Tips

- **Quantization**: Use quantized models for better performance
- **Optimization**: Enable TensorFlow Lite optimizations
- **Input Preprocessing**: Ensure your model expects RGB input
- **Output Postprocessing**: Apply softmax if needed

## 🛠️ Customization

If your model has different specifications, update these parameters in `TensorFlowLiteModel.kt`:

```kotlin
private val inputSize = 224 // Your model's input size
private val numClasses = 2 // Your model's number of classes
```

## 📱 Testing Your Model

1. Build and run the app
2. Take a photo of a wall
3. Check the console logs for model loading status
4. Verify detection accuracy with your test images

## 🔧 Troubleshooting

**Model not loading**: Check file name and location
**Wrong predictions**: Verify input preprocessing matches training
**Slow inference**: Consider model quantization
**Memory issues**: Reduce model size or use smaller input resolution
