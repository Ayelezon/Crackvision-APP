#!/usr/bin/env python3
"""
Example script to convert your trained crack detection model to TensorFlow Lite format
"""

import tensorflow as tf
import numpy as np

def convert_model_to_tflite(model_path, output_path):
    """
    Convert a trained Keras model to TensorFlow Lite format
    
    Args:
        model_path: Path to your trained model (.h5 or .keras file)
        output_path: Path where to save the .tflite file
    """
    
    # Load your trained model
    print("Loading trained model...")
    model = tf.keras.models.load_model(model_path)
    
    # Print model summary
    print("\nModel Summary:")
    model.summary()
    
    # Convert to TensorFlow Lite
    print("\nConverting to TensorFlow Lite...")
    converter = tf.lite.TFLiteConverter.from_keras_model(model)
    
    # Optional: Apply optimizations
    converter.optimizations = [tf.lite.Optimize.DEFAULT]
    
    # Optional: Set target specs for better performance
    converter.target_spec.supported_types = [tf.float16]
    
    # Convert the model
    tflite_model = converter.convert()
    
    # Save the model
    with open(output_path, 'wb') as f:
        f.write(tflite_model)
    
    print(f"Model converted successfully! Saved to: {output_path}")
    print(f"Model size: {len(tflite_model) / 1024:.2f} KB")

def test_tflite_model(tflite_path):
    """
    Test the converted TensorFlow Lite model
    """
    print("\nTesting TensorFlow Lite model...")
    
    # Load TFLite model and allocate tensors
    interpreter = tf.lite.Interpreter(model_path=tflite_path)
    interpreter.allocate_tensors()
    
    # Get input and output tensors
    input_details = interpreter.get_input_details()
    output_details = interpreter.get_output_details()
    
    print(f"Input shape: {input_details[0]['shape']}")
    print(f"Output shape: {output_details[0]['shape']}")
    
    # Create dummy input (224x224 RGB image)
    input_shape = input_details[0]['shape']
    dummy_input = np.random.random(input_shape).astype(np.float32)
    
    # Run inference
    interpreter.set_tensor(input_details[0]['index'], dummy_input)
    interpreter.invoke()
    
    # Get output
    output_data = interpreter.get_tensor(output_details[0]['index'])
    print(f"Output: {output_data}")
    print("Model test completed successfully!")

if __name__ == "__main__":
    # Example usage
    model_path = "your_trained_model.h5"  # Replace with your model path
    output_path = "crack_detection_model.tflite"
    
    try:
        # Convert model
        convert_model_to_tflite(model_path, output_path)
        
        # Test the converted model
        test_tflite_model(output_path)
        
        print("\n" + "="*50)
        print("SUCCESS! Your model is ready for Android integration.")
        print("Next steps:")
        print("1. Copy 'crack_detection_model.tflite' to app/src/main/assets/")
        print("2. Build and run your Android app")
        print("3. Test with real wall crack images")
        
    except Exception as e:
        print(f"Error: {e}")
        print("\nTroubleshooting:")
        print("1. Make sure your model is in Keras format (.h5 or .keras)")
        print("2. Check that your model expects 224x224 RGB input")
        print("3. Verify your model has 2 output classes (crack/no-crack)")
        print("4. Ensure TensorFlow version is compatible (>=2.8.0)")
