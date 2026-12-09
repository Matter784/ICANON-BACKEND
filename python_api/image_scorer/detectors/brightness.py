import cv2 as cv
import numpy as np
class Brightness:
    def __init__(self):
        pass

    def detect(self, image, target=0.5):
        gray = cv.cvtColor(image, cv.COLOR_BGR2GRAY) / 255.0

        mean = np.mean(gray)
        deviation = abs(mean - target)

        balanced = 1 - (deviation * 2)

        dark_clip = np.mean(gray < 0.05)
        bright_clip = np.mean(gray > 0.95)

        clipping_pen = dark_clip + bright_clip

        final = balanced * (1 - clipping_pen)

        return float(np.clip(final, 0, 1))