LensIQ — model assets
=====================

TODO: Place the MediaPipe Object Detector model here:

    efficientdet_lite0.tflite

Download it from MediaPipe's model catalog:
    https://storage.googleapis.com/mediapipe-models/object_detector/efficientdet_lite0/int8/latest/efficientdet_lite0.tflite

The file name must match ObjectDetectorPipeline.MODEL_ASSET
("efficientdet_lite0.tflite"). Until this file is present, the fast on-device
object detection layer stays inert (the app still runs; boxes just won't appear).
