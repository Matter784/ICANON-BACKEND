import os
import numpy as np
import cv2 as cv

_DETECTOR_DIR = os.path.dirname(os.path.abspath(__file__))
_DEFAULT_MODEL_PATH = os.path.normpath(
    os.path.join(_DETECTOR_DIR, "..", "models", "face_detection_yunet_2023mar.onnx")
)

class FaceDetector:
    def __init__(
            self, model_path=_DEFAULT_MODEL_PATH, input_size=[320, 320],
            device='cpu', conf_threshold=0.7, nms_threshold=0.3, top_k=5000
    ):
        self._device = device
        self._model_path = model_path
        self._input_size = input_size
        self._conf_threshold = conf_threshold
        self._nms_threshold = nms_threshold
        self._top_k = top_k

        self._model = cv.FaceDetectorYN.create(
            model= model_path,
            config="",
            input_size=input_size,
            score_threshold=conf_threshold,
            nms_threshold=nms_threshold,
            top_k=top_k
        )

    def setInputSize(self, input_size):
        self._model.setInputSize(tuple(input_size))

    def infer(self, image):
        faces = self._model.detect(image)
        return np.empty(shape=(0, 5)) if faces[1] is None else faces[1]