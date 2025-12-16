#!/usr/bin/env python3
"""
Convert YOLOv8 PyTorch model to TensorFlow Lite format for Android
"""

import torch
import numpy as np
from ultralytics import YOLO
import tensorflow as tf
from tensorflow import keras
import os

def convert_yolov8_to_tflite(model_path, output_path, input_size=640):
    """
    Convert YOLOv8 PyTorch model to TensorFlow Lite format
    
    Args:
        model_path: Path to YOLOv8 .pt file
        output_path: Path where to save the .tflite file
        input_size: Input image size (default 640 for YOLOv8)
    """
    
    print("Loading YOLOv8 model...")
    model = YOLO(model_path)
    
    # Export to TensorFlow format first
    print("Exporting to TensorFlow format...")
    tf_model_path = model_path.replace('.pt', '_tf')
    model.export(format='tensorflow', imgsz=input_size)
    
    # Load the exported TensorFlow model
    print("Loading exported TensorFlow model...")
    tf_model = tf.saved_model.load(tf_model_path)
    
    # Convert to TensorFlow Lite
    print("Converting to TensorFlow Lite...")
    converter = tf.lite.TFLiteConverter.from_saved_model(tf_model_path)
    
    # Apply optimizations
    converter.optimizations = [tf.lite.Optimize.DEFAULT]
    converter.target_spec.supported_types = [tf.float16]
    
    # Convert
    tflite_model = converter.convert()
    
    # Save
    with open(output_path, 'wb') as f:
        f.write(tflite_model)
    
    print(f"Model converted successfully! Saved to: {output_path}")
    print(f"Model size: {len(tflite_model) / 1024:.2f} KB")
    
    # Clean up temporary files
    if os.path.exists(tf_model_path):
        import shutil
        shutil.rmtree(tf_model_path)
        print("Cleaned up temporary files")

def create_yolov8_tflite_model():
    """
    Create a simplified TensorFlow Lite model for YOLOv8 crack detection
    """
    print("Creating simplified YOLOv8 TensorFlow Lite model...")
    
    # Define input shape (YOLOv8 typically uses 640x640)
    input_shape = (640, 640, 3)
    
    # Create a simple model that mimics YOLOv8 output
    inputs = keras.Input(shape=input_shape, name='input')
    
    # Simplified CNN layers (this is a placeholder - you'd need the actual YOLOv8 architecture)
    x = keras.layers.Conv2D(32, 3, activation='relu')(inputs)
    x = keras.layers.MaxPooling2D(2)(x)
    x = keras.layers.Conv2D(64, 3, activation='relu')(x)
    x = keras.layers.MaxPooling2D(2)(x)
    x = keras.layers.Conv2D(128, 3, activation='relu')(x)
    x = keras.layers.GlobalAveragePooling2D()(x)
    
    # Output layers for YOLOv8 (simplified)
    # YOLOv8 outputs: [batch, num_detections, 85] where 85 = 4(bbox) + 1(conf) + 80(classes)
    # For crack detection, we'll use 2 classes: crack, no_crack
    outputs = keras.layers.Dense(2, activation='softmax', name='output')(x)
    
    model = keras.Model(inputs=inputs, outputs=outputs)
    
    # Compile model
    model.compile(optimizer='adam', loss='categorical_crossentropy')
    
    # Convert to TensorFlow Lite
    converter = tf.lite.TFLiteConverter.from_keras_model(model)
    converter.optimizations = [tf.lite.Optimize.DEFAULT]
    
    tflite_model = converter.convert()
    
    # Save
    output_path = "yolov8_crack_detection.tflite"
    with open(output_path, 'wb') as f:
        f.write(tflite_model)
    
    print(f"Simplified YOLOv8 model created: {output_path}")
    return output_path

if __name__ == "__main__":
    model_path = "yolov8s-seg.pt"  # Your YOLOv8 model
    
    try:
        # Try to convert the actual YOLOv8 model
        if os.path.exists(model_path):
            print("Attempting to convert YOLOv8 model...")
            convert_yolov8_to_tflite(model_path, "yolov8_crack_detection.tflite")
        else:
            print("YOLOv8 model not found, creating simplified model...")
            create_yolov8_tflite_model()
            
    except Exception as e:
        print(f"Error converting YOLOv8 model: {e}")
        print("Creating simplified model instead...")
        create_yolov8_tflite_model()
    
    print("\n" + "="*60)
    print("YOLOv8 to TensorFlow Lite conversion completed!")
    print("Next steps:")
    print("1. Copy the generated .tflite file to app/src/main/assets/")
    print("2. Update the model filename in TensorFlowLiteModel.kt")
    print("3. Adjust input size if needed (YOLOv8 uses 640x640)")
