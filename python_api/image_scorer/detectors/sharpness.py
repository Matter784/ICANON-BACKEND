import cv2
import numpy as np
import mediapipe as mp
from image_scorer.dom import DOM


class Sharpness:
    def __init__(self, face_detector=None, k=5.0):
        self.face_detector = face_detector
        self.k = k  # controls curve steepness for normalization

        # Initialize MediaPipe Face Mesh
        self.mp_face_mesh = mp.solutions.face_mesh
        self.face_mesh = self.mp_face_mesh.FaceMesh(
            static_image_mode=True,
            max_num_faces=10,
            refine_landmarks=True
        )

        # Landmark indexes
        self.LEFT_EYE = [33, 160, 158, 133, 153, 144]
        self.RIGHT_EYE = [362, 385, 387, 263, 373, 380]

        self.MOUTH_LEFT = 61
        self.MOUTH_RIGHT = 291
        self.UPPER_LIP = 13
        self.LOWER_LIP = 14

    def set_face_detector(self, face_detector):
        self.face_detector = face_detector

    # Core Stable Sharpness Function (0–1)
    def normalized_laplacian_score(self, image):
        """"
            :image
        """
        gray = cv2.cvtColor(image, cv2.COLOR_BGR2GRAY)

        lap = cv2.Laplacian(gray, cv2.CV_64F)

        # Energy density (scale invariant)
        energy = np.mean(lap ** 2)

        # Log compression
        energy_log = np.log1p(energy)

        # Smooth bounded normalization (0–1)
        score = energy_log / (energy_log + self.k)

        return float(score)

    def eye_aspect_ratio(self, eye_pts):
        A = np.linalg.norm(eye_pts[1] - eye_pts[5])
        B = np.linalg.norm(eye_pts[2] - eye_pts[4])
        C = np.linalg.norm(eye_pts[0] - eye_pts[3])
        return (A + B) / (2.0 * C)

    def normalize_eye_score(self, ear):
        return np.clip((ear - 0.18) / (0.30 - 0.18), 0, 1)

    def compute_smile_score(self, image, landmarks):
        h, w = image.shape[:2]

        left = landmarks.landmark[self.MOUTH_LEFT]
        right = landmarks.landmark[self.MOUTH_RIGHT]
        top = landmarks.landmark[self.UPPER_LIP]
        bottom = landmarks.landmark[self.LOWER_LIP]

        left = np.array([left.x * w, left.y * h])
        right = np.array([right.x * w, right.y * h])
        top = np.array([top.x * w, top.y * h])
        bottom = np.array([bottom.x * w, bottom.y * h])

        width = np.linalg.norm(left - right)
        height = np.linalg.norm(top - bottom)

        ratio = height / width if width > 0 else 0
        return np.clip(ratio * 4, 0, 1)

    def expression_metrics(self, face_crop):
        rgb = cv2.cvtColor(face_crop, cv2.COLOR_BGR2RGB)
        results = self.face_mesh.process(rgb)

        if not results.multi_face_landmarks:
            return 0.5, 0.0  # neutral fallback

        landmarks = results.multi_face_landmarks[0]

        h, w = face_crop.shape[:2]

        # Eye points
        left_eye_pts = []
        right_eye_pts = []

        for idx in self.LEFT_EYE:
            lm = landmarks.landmark[idx]
            left_eye_pts.append([lm.x * w, lm.y * h])

        for idx in self.RIGHT_EYE:
            lm = landmarks.landmark[idx]
            right_eye_pts.append([lm.x * w, lm.y * h])

        left_eye_pts = np.array(left_eye_pts)
        right_eye_pts = np.array(right_eye_pts)

        left_ear = self.eye_aspect_ratio(left_eye_pts)
        right_ear = self.eye_aspect_ratio(right_eye_pts)

        ear = (left_ear + right_ear) / 2.0
        eyes_score = self.normalize_eye_score(ear)

        smile_score = self.compute_smile_score(face_crop, landmarks)

        return eyes_score, smile_score

    # -----------------------------
    # Portrait / Group Mode
    # -----------------------------
    def score_portrait(self, image):
        if self.face_detector is None:
            return self.normalized_laplacian_score(image)

        faces = self.face_detector.infer(image)

        h_img, w_img = image.shape[:2]
        scores = []

        for det in faces:
            x, y, w_box, h_box = map(int, det[:4])

            # Clamp bounding box
            x = max(0, x)
            y = max(0, y)
            w_box = min(w_box, w_img - x)
            h_box = min(h_box, h_img - y)

            crop = image[y:y + h_box, x:x + w_box]

            if crop.size == 0:
                continue

            sharpness = self.normalized_laplacian_score(crop)
            eyes, smile = self.expression_metrics(crop)

            print('eyes', eyes, 'smile', smile, 'sharpness', sharpness)
            if smile > 0.5:
                eyes = max(eyes, 0.4 + 0.6 * smile)  # scales 0.7–1.0 as smile grows

            portrait_score = (
                    0.5 * sharpness +
                    0.3 * eyes +
                    0.2 * smile
            )

            # Penalize closed eyes heavily
            if eyes < 0.4 and smile < 0.4:
                portrait_score *= 0.6

            scores.append(portrait_score)

        if not scores:
            return self.normalized_laplacian_score(image)

            # Group-safe aggregation
        if len(scores) == 1:
            return scores[0]  # single face, just return the score
        else:
            return float(np.mean(scores))  # multi-face, average

    # -----------------------------
    # Landscape Mode
    # -----------------------------
    def score_landscape(self, image):
        return self.normalized_laplacian_score(image)

    # -----------------------------
    # Technical Mode (DOM based)
    # -----------------------------
    def score_technical(self, image):
        dom = DOM()
        raw_score = dom.get_sharpness(image)

        # Optional: normalize DOM score into 0–1
        return raw_score / (raw_score + 1)

    # -----------------------------
    # Main Interface
    # -----------------------------
    def score(self, image, profile="portrait"):
        if profile == "portrait":
            return self.score_portrait(image)

        elif profile == "group":
            return self.score_portrait(image)

        elif profile == "landscape":
            return self.score_landscape(image)

        elif profile == "technical":
            return self.score_technical(image)

        else:
            raise ValueError("Unknown profile")