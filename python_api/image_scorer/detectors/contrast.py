import cv2
import numpy as np

class Contrast:
    def __init__(self):
        pass

    def midtone_contrast_score(self, image):
        gray = cv2.cvtColor(image, cv2.COLOR_BGR2GRAY) / 255.0

        # Focus on midtones
        midtones = gray[(gray > 0.2) & (gray < 0.8)]

        if len(midtones) == 0:
            return 0.0

        std = np.std(midtones)

        score = std / 0.2

        return float(np.clip(score, 0, 1))

    def iqr_score_contrast(self, image):
        gray = cv2.cvtColor(image, cv2.COLOR_BGR2GRAY) / 255.0

        p75 = np.percentile(gray, 75)
        p25 = np.percentile(gray, 25)

        iqr = p75 - p25

        score = iqr / 0.4

        return float(np.clip(score, 0, 1))