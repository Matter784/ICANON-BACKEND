import threading
from image_scorer.detectors import (
    Sharpness, Contrast,
    Composition, Brightness,
    Noise, FaceDetector, Tags
)
class QualityAssessment:
    def __init__(self):
        self.contrast_detector = Contrast()
        self.brightness_detector = Brightness()
        self.noise_detector = Noise()
        self.composition_detector = Composition()
        self.tags_generator = Tags()

        self._local = threading.local()

    def _get_local_detectors(self):
        """Return (or lazily create) per-thread face detector and sharpness engine."""
        if not hasattr(self._local, "face_detector"):
            self._local.face_detector   = FaceDetector()
            self._local.sharpness_engine = Sharpness(
                face_detector=self._local.face_detector,
                k=2.0,
            )
        return self._local.face_detector, self._local.sharpness_engine

    def assess(self, image):
        h, w, _ = image.shape
        face_detector, sharpness_engine = self._get_local_detectors()

        face_detector.setInputSize([w, h])
        faces = face_detector.infer(image)

        sharpness = sharpness_engine.score_portrait(image)
        contrast_mid = self.contrast_detector.midtone_contrast_score(image)
        contrast_iqr = self.contrast_detector.iqr_score_contrast(image)
        noise = self.noise_detector.advanced_noise_score(image)
        composition = self.composition_detector.composition_score(image=image, faces=faces)
        brightness = self.brightness_detector.detect(image)
        tags = self.tags_generator.generate_tags(image)

        face_count = 0 if faces is None else len(faces)

        # Define base and group weight profiles
        base_weights = {
            "sharpness": 0.20,
            "contrast_mid": 0.25,
            "contrast_iqr": 0.10,
            "noise": 0.10,
            "composition": 0.25,
            "brightness": 0.10,
        }

        group_weights = {
            "sharpness": 0.30,
            "contrast_mid": 0.10,
            "contrast_iqr": 0.2175,
            "noise": 0.1825,
            "composition": 0.10,
            "brightness": 0.10,
        }

        # Smoothly blend weights using a factor (0 → portrait, 1 → large group)
        factor = min(max((face_count - 2) / 8, 0), 1)  # 0..1

        weights = {
            k: base_weights[k] * (1 - factor) + group_weights[k] * factor
            for k in base_weights
        }

        # compute score
        score = (
                sharpness * weights["sharpness"] +
                contrast_mid * weights["contrast_mid"] +
                contrast_iqr * weights["contrast_iqr"] +
                (1 - noise) * weights["noise"] +
                composition * weights["composition"] +
                brightness * weights["brightness"]
        )

        score = max(0, min(1, score))  # clamp to [0,1]

        return {
            "score": score,
            "face_count": face_count,
            "sharpness": sharpness,
            "contrast_mid": contrast_mid,
            "contrast_iqr": contrast_iqr,
            "noise": noise,
            "composition": composition,
            "brightness": brightness,
            "tags": tags,
        }