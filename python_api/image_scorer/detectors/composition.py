import numpy as np
class Composition:
    def __init__(self):
        pass

    def rules_of_thirds_score(self, image, faces):
        h, w = image.shape[:2]

        # Thirds intersection points
        thirds_x = [w / 3, 2 * w / 3]
        thirds_y = [h / 3, 2 * h / 3]

        best_score = 0

        for det in faces:
            x, y, w_box, h_box = map(int, det[:4])
            cx = x + w_box / 2
            cy = y + h_box / 2

            # Distance to closest thirds intersection
            min_dist = float("inf")
            for tx in thirds_x:
                for ty in thirds_y:
                    dist = np.sqrt((cx - tx) ** 2 + (cy - ty) ** 2)
                    min_dist = min(min_dist, dist)

            # Normalize by image diagonal
            diag = np.sqrt(w ** 2 + h ** 2)
            score = 1 - (min_dist / diag)

            best_score = max(best_score, score)

        return np.clip(best_score, 0, 1)

    def subject_dominance_score(self, image, faces):
        h, w = image.shape[:2]
        img_area = h * w

        max_ratio = 0
        for det in faces:
            _, _, w_box, h_box = map(int, det[:4])
            face_area = w_box * h_box
            ratio = face_area / img_area
            max_ratio = max(max_ratio, ratio)

        # Ideal face area ~10–35%
        return np.clip(max_ratio * 3, 0, 1)

    def edge_margin_score(self, image, faces):
        h, w = image.shape[:2]

        scores = []

        for det in faces:
            x, y, w_box, h_box = map(int, det[:4])

            left_margin = x
            right_margin = w - (x + w_box)
            top_margin = y
            bottom_margin = h - (y + h_box)

            min_margin = min(left_margin, right_margin, top_margin, bottom_margin)

            score = np.clip(min_margin / (min(h, w) * 0.1), 0, 1)
            scores.append(score)

        return np.mean(scores) if scores else 0.5

    def composition_score(self, image, faces):

        if faces is None or len(faces) == 0:
            return 0.5  # neutral if no faces

        thirds = self.rules_of_thirds_score(image, faces)
        print("thirds: ", thirds)
        dominance = self.subject_dominance_score(image, faces)
        print("dominance: ", dominance)
        margins = self.edge_margin_score(image, faces)
        print("margins: ", margins)

        return (
                0.4 * thirds +
                0.3 * dominance +
                0.3 * margins
        )