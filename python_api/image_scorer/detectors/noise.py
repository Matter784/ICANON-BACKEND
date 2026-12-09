import cv2
import numpy as np

class Noise:
    def __init__(self):
        pass

    def noise_score(self, image, blur_ksize=5):
        """
        Returns noise level between 0–1
        Higher = noisier
        """
        gray = cv2.cvtColor(image, cv2.COLOR_BGR2GRAY).astype(np.float32) / 255.0

        # Slight blur to remove structure
        blurred = cv2.GaussianBlur(gray, (blur_ksize, blur_ksize), 0)

        # Residual (high frequency component)
        residual = gray - blurred

        # Noise estimate = variance of residual
        noise_var = np.var(residual)

        # Log compress for stability
        noise_log = np.log1p(noise_var)

        # Normalize (tune divisor if needed)
        score = noise_log / (noise_log + 0.02)

        # Normalize score 0.01 -> 0.1
        score *= 100

        return float(np.clip(score, 0, 1))

    def advanced_noise_score(self, image, blur_ksize=5):
        gray = cv2.cvtColor(image, cv2.COLOR_BGR2GRAY).astype(np.float32) / 255.0

        # Edge detection
        lap = cv2.Laplacian(gray, cv2.CV_32F)
        edge_mask = np.abs(lap) < 0.02  # flat areas only

        blurred = cv2.GaussianBlur(gray, (blur_ksize, blur_ksize), 0)
        residual = gray - blurred

        noise_var = np.var(residual[edge_mask])

        noise_log = np.log1p(noise_var)
        score = noise_log / (noise_log + 0.02)
        score *=100
        return float(np.clip(score, 0, 1))