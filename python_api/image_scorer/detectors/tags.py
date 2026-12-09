import cv2
import torch
from PIL import Image
from ultralytics import YOLO
from transformers import CLIPProcessor, CLIPModel

SCENE_EVENT_LABELS = [
    # ── Natural landscapes ───────────────────────────────────────────────────
    "a photo of a beach",
    "a photo of an ocean",
    "a photo of a lake",
    "a photo of a river",
    "a photo of a waterfall",
    "a photo of a mountain",
    "a photo of a snow-covered mountain",
    "a photo of a forest",
    "a photo of a jungle",
    "a photo of a desert",
    "a photo of a field or meadow",
    "a photo of a sunset",
    "a photo of a sunrise",
    "a photo of a starry night sky",
    "a photo of a rainbow",
    "a photo of fog or mist",
    "a photo of snow",
    "a photo of rain",

    # ── Urban / built environment ─────────────────────────────────────────────
    "a photo of a city skyline",
    "a photo of a street",
    "a photo of a busy market or bazaar",
    "a photo of an alley",
    "a photo of a bridge",
    "a photo of a building or architecture",
    "a photo of a church or cathedral",
    "a photo of a mosque",
    "a photo of a temple",
    "a photo of a park",
    "a photo of a garden",
    "a photo of a graveyard or cemetery",
    "a photo of a farm",
    "a photo of a lighthouse",

    # ── Indoor scenes ─────────────────────────────────────────────────────────
    "an indoor scene",
    "a photo of a living room",
    "a photo of a kitchen",
    "a photo of a bedroom",
    "a photo of a bathroom",
    "a photo of an office",
    "a photo of a restaurant or cafe",
    "a photo of a bar or pub",
    "a photo of a gym or fitness center",
    "a photo of a library",
    "a photo of a museum",
    "a photo of a hospital or clinic",
    "a photo of a school or classroom",
    "a photo of a shop or store",
    "a photo of a hotel lobby",

    # ── Outdoor general ───────────────────────────────────────────────────────
    "an outdoor scene",
    "a photo of a backyard",
    "a photo of a rooftop",
    "a photo of a swimming pool",
    "a photo of a playground",

    # ── Life events / celebrations ────────────────────────────────────────────
    "a wedding ceremony",
    "a wedding reception",
    "a photo of a bride",
    "a photo of a groom",
    "a photo of a couple",
    "a birthday party",
    "a baby shower",
    "a graduation ceremony",
    "an anniversary celebration",
    "a family reunion",
    "a funeral or memorial service",
    "a religious ceremony or ritual",
    "a baptism or christening",

    # ── Social / nightlife ────────────────────────────────────────────────────
    "a concert or music festival",
    "a nightclub or party",
    "people dancing",
    "a photo of fireworks",
    "a carnival or fair",
    "a parade",
    "a protest or demonstration",

    # ── Sports / fitness ─────────────────────────────────────────────────────
    "a sports game or match",
    "a photo of someone running",
    "a photo of someone cycling",
    "a photo of someone swimming",
    "a photo of someone surfing",
    "a photo of someone skiing or snowboarding",
    "a photo of someone rock climbing",
    "a photo of someone playing football or soccer",
    "a photo of someone playing basketball",
    "a photo of someone playing tennis",
    "a photo of someone doing yoga",
    "a photo of someone lifting weights at the gym",
    "a photo of a marathon or road race",

    # ── Outdoor activities ────────────────────────────────────────────────────
    "a photo of someone hiking",
    "a photo of someone camping",
    "a photo of someone fishing",
    "a photo of someone kayaking or canoeing",
    "a photo of someone skydiving",
    "a photo of a picnic",
    "a photo of a road trip",

    # ── Food & drink ─────────────────────────────────────────────────────────
    "someone cooking in a kitchen",
    "a photo of a meal or dish of food",
    "a photo of a barbecue or grill",
    "a photo of a coffee or tea",
    "a photo of a cocktail or wine",
    "a photo of a dessert or cake",
    "a photo of street food",

    # ── Work & professional ───────────────────────────────────────────────────
    "a photo of people in a business meeting",
    "a photo of someone working on a laptop",
    "a photo of a construction site",
    "a photo of a factory or warehouse",
    "a photo of a medical professional",
    "a photo of a chef in a kitchen",
    "a photo of a musician performing",
    "a photo of an artist painting",

    # ── Travel & transport ────────────────────────────────────────────────────
    "a photo of an airport",
    "a photo of a train station",
    "a photo of a harbour or marina",
    "a photo of a tourist attraction",
    "a photo of someone on a boat or cruise",

    # ── Animals & nature close-ups ────────────────────────────────────────────
    "a photo of a pet dog or cat",
    "a photo of wildlife in nature",
    "a photo of flowers or plants",
    "a photo of a tree",
    "a photo of an insect or butterfly",
    "a photo of a bird in flight",

    # ── Portrait / people ─────────────────────────────────────────────────────
    "a portrait of a person",
    "a photo of a group of people",
    "a photo of children playing",
    "a photo of an elderly person",
    "a selfie",
    "a photo of someone reading",
    "a photo of someone sleeping",
]

# ---------------------------------------------------------------------------
# Verb extraction: maps a cleaned label to explicit action tags.
# Run BEFORE or-splitting so the full phrase is still intact for lookup.
# ---------------------------------------------------------------------------
VERB_TAGS: dict[str, list[str]] = {
    "musician performing":                  ["music", "performing"],
    "artist painting":                      ["art", "painting"],
    "chef in a kitchen":                    ["cooking"],
    "someone cooking in a kitchen":         ["cooking"],
    "people dancing":                       ["dancing"],
    "someone running":                      ["running"],
    "someone cycling":                      ["cycling"],
    "someone swimming":                     ["swimming"],
    "someone surfing":                      ["surfing"],
    "someone skiing or snowboarding":       ["skiing", "snowboarding"],
    "someone rock climbing":                ["climbing"],
    "someone playing football or soccer":   ["playing", "football", "soccer"],
    "someone playing basketball":           ["playing", "basketball"],
    "someone playing tennis":               ["playing", "tennis"],
    "someone doing yoga":                   ["yoga"],
    "someone lifting weights at the gym":   ["weightlifting"],
    "someone hiking":                       ["hiking"],
    "someone camping":                      ["camping"],
    "someone fishing":                      ["fishing"],
    "someone kayaking or canoeing":         ["kayaking", "canoeing"],
    "someone skydiving":                    ["skydiving"],
    "someone working on a laptop":          ["working"],
    "someone reading":                      ["reading"],
    "someone sleeping":                     ["sleeping"],
    "someone on a boat or cruise":          ["sailing"],
    "children playing":                     ["playing"],
    "people in a business meeting":         ["meeting"],
}

# ---------------------------------------------------------------------------
# Taxonomy: specific (normalised) tag → broader parent tags.
# ---------------------------------------------------------------------------
TAXONOMY: dict[str, list[str]] = {
    # ── Animals ──────────────────────────────────────────────────────────────
    "cat":           ["animal", "pet"],
    "dog":           ["animal", "pet"],
    "bird":          ["animal", "wildlife"],
    "horse":         ["animal", "wildlife", "livestock"],
    "cow":           ["animal", "wildlife", "livestock"],
    "sheep":         ["animal", "wildlife", "livestock"],
    "elephant":      ["animal", "wildlife"],
    "bear":          ["animal", "wildlife"],
    "zebra":         ["animal", "wildlife"],
    "giraffe":       ["animal", "wildlife"],
    "lion":          ["animal", "wildlife"],
    "tiger":         ["animal", "wildlife"],
    "monkey":        ["animal", "wildlife"],
    "rabbit":        ["animal", "pet", "wildlife"],
    "fish":          ["animal", "wildlife"],
    "insect":        ["animal", "wildlife", "nature"],
    "butterfly":     ["animal", "wildlife", "nature", "insect"],
    "pet":           ["animal"],
    "wildlife":      ["animal", "nature", "outdoor"],

    # ── Vehicles ─────────────────────────────────────────────────────────────
    "car":           ["vehicle", "road vehicle"],
    "truck":         ["vehicle", "road vehicle"],
    "bus":           ["vehicle", "road vehicle"],
    "motorcycle":    ["vehicle", "road vehicle"],
    "bicycle":       ["vehicle", "road vehicle"],
    "boat":          ["vehicle", "watercraft"],
    "airplane":      ["vehicle", "aircraft", "travel"],
    "train":         ["vehicle", "rail"],
    "ship":          ["vehicle", "watercraft", "travel"],
    "cruise":        ["vehicle", "watercraft", "travel", "leisure"],

    # ── People ───────────────────────────────────────────────────────────────
    "person":        ["people"],
    "portrait":      ["people"],
    "group":         ["people", "social"],
    "children":      ["people"],
    "elderly":       ["people"],
    "selfie":        ["people", "portrait"],
    "couple":        ["people", "social"],

    # ── Food & drink ─────────────────────────────────────────────────────────
    "pizza":         ["food", "meal"],
    "sandwich":      ["food", "meal"],
    "cake":          ["food", "dessert", "celebration"],
    "donut":         ["food", "dessert"],
    "apple":         ["food", "fruit"],
    "orange":        ["food", "fruit"],
    "banana":        ["food", "fruit"],
    "broccoli":      ["food", "vegetable"],
    "carrot":        ["food", "vegetable"],
    "meal":          ["food"],
    "dish":          ["food"],
    "barbecue":      ["food", "outdoor", "cooking"],
    "grill":         ["food", "outdoor", "cooking"],
    "coffee":        ["drink"],
    "tea":           ["drink"],
    "cocktail":      ["drink", "alcohol", "social"],
    "wine":          ["drink", "alcohol", "social"],
    "beer":          ["drink", "alcohol", "social"],
    "dessert":       ["food"],
    "cake":          ["food", "dessert"],
    "street food":   ["food", "outdoor", "travel"],
    "cooking":       ["food", "indoor"],

    # ── Natural landscapes ────────────────────────────────────────────────────
    "beach":         ["outdoor", "nature", "travel", "water"],
    "ocean":         ["outdoor", "nature", "water", "travel"],
    "lake":          ["outdoor", "nature", "water"],
    "river":         ["outdoor", "nature", "water"],
    "waterfall":     ["outdoor", "nature", "water"],
    "mountain":      ["outdoor", "nature", "travel"],
    "forest":        ["outdoor", "nature"],
    "jungle":        ["outdoor", "nature", "forest"],
    "desert":        ["outdoor", "nature", "travel"],
    "meadow":        ["outdoor", "nature"],
    "field":         ["outdoor", "nature"],
    "sunset":        ["outdoor", "nature", "sky"],
    "sunrise":       ["outdoor", "nature", "sky"],
    "night sky":     ["outdoor", "nature", "night", "sky"],
    "rainbow":       ["outdoor", "nature", "sky", "weather"],
    "fog":           ["outdoor", "nature", "weather"],
    "mist":          ["outdoor", "nature", "weather"],
    "snow":          ["outdoor", "nature", "winter", "weather"],
    "rain":          ["outdoor", "weather"],
    "flowers":       ["nature", "outdoor"],
    "plants":        ["nature", "outdoor"],
    "tree":          ["nature", "outdoor"],

    # ── Urban ─────────────────────────────────────────────────────────────────
    "city":          ["outdoor", "urban"],
    "skyline":       ["outdoor", "urban", "city", "travel"],
    "street":        ["outdoor", "urban"],
    "market":        ["outdoor", "urban", "travel", "shopping"],
    "bazaar":        ["outdoor", "urban", "travel", "shopping"],
    "alley":         ["outdoor", "urban"],
    "bridge":        ["outdoor", "urban", "architecture"],
    "building":      ["architecture"],
    "architecture":  ["architecture"],
    "church":        ["architecture", "religion", "travel"],
    "cathedral":     ["architecture", "religion", "travel"],
    "mosque":        ["architecture", "religion", "travel"],
    "temple":        ["architecture", "religion", "travel"],
    "park":          ["outdoor", "nature", "urban"],
    "garden":        ["outdoor", "nature"],
    "graveyard":     ["outdoor", "memorial"],
    "cemetery":      ["outdoor", "memorial"],
    "farm":          ["outdoor", "nature", "rural"],
    "lighthouse":    ["outdoor", "architecture", "coastal", "travel"],

    # ── Indoor ────────────────────────────────────────────────────────────────
    "indoor":        ["indoor"],
    "living room":   ["indoor", "home"],
    "kitchen":       ["indoor", "home"],
    "bedroom":       ["indoor", "home"],
    "bathroom":      ["indoor", "home"],
    "office":        ["indoor", "work"],
    "restaurant":    ["indoor", "food", "social"],
    "cafe":          ["indoor", "food", "social"],
    "bar":           ["indoor", "social", "drink", "nightlife"],
    "pub":           ["indoor", "social", "drink", "nightlife"],
    "gym":           ["indoor", "sports", "fitness"],
    "library":       ["indoor", "education"],
    "museum":        ["indoor", "culture", "travel"],
    "hospital":      ["indoor", "medical"],
    "clinic":        ["indoor", "medical"],
    "school":        ["indoor", "education"],
    "classroom":     ["indoor", "education"],
    "shop":          ["indoor", "shopping"],
    "store":         ["indoor", "shopping"],
    "hotel":         ["indoor", "travel"],

    # ── Outdoor general ───────────────────────────────────────────────────────
    "outdoor":       ["outdoor"],
    "backyard":      ["outdoor", "home"],
    "rooftop":       ["outdoor", "urban"],
    "pool":          ["outdoor", "water", "leisure"],
    "playground":    ["outdoor", "children"],

    # ── Events ────────────────────────────────────────────────────────────────
    "wedding":       ["event", "celebration"],
    "ceremony":      ["event"],
    "reception":     ["event", "social"],
    "bride":         ["event", "wedding", "celebration", "people"],
    "groom":         ["event", "wedding", "celebration", "people"],
    "birthday":      ["event", "celebration", "social"],
    "graduation":    ["event", "celebration", "education"],
    "anniversary":   ["event", "celebration"],
    "reunion":       ["event", "celebration", "family", "social"],
    "funeral":       ["event", "memorial"],
    "memorial":      ["event", "memorial"],
    "baptism":       ["event", "religion", "celebration"],
    "christening":   ["event", "religion", "celebration"],
    "concert":       ["event", "music", "social"],
    "festival":      ["event", "music", "outdoor", "social"],
    "nightclub":     ["event", "nightlife", "social", "indoor"],
    "party":         ["event", "social", "celebration"],
    "fireworks":     ["event", "celebration", "outdoor", "night"],
    "carnival":      ["event", "outdoor", "social"],
    "fair":          ["event", "outdoor", "social"],
    "parade":        ["event", "outdoor", "social"],
    "protest":       ["event", "outdoor", "social"],
    "demonstration": ["event", "outdoor", "social"],

    # ── Sports ────────────────────────────────────────────────────────────────
    "sports":        ["sports"],
    "match":         ["sports", "event"],
    "game":          ["sports", "event"],
    "running":       ["sports", "fitness", "outdoor"],
    "cycling":       ["sports", "fitness", "outdoor"],
    "swimming":      ["sports", "fitness", "water sport", "outdoor"],
    "surfing":       ["sports", "outdoor", "water sport"],
    "skiing":        ["sports", "outdoor", "winter sport"],
    "snowboarding":  ["sports", "outdoor", "winter sport"],
    "climbing":      ["sports", "outdoor", "adventure"],
    "football":      ["sports", "team sport"],
    "soccer":        ["sports", "team sport", "football"],
    "basketball":    ["sports", "team sport"],
    "tennis":        ["sports"],
    "yoga":          ["sports", "fitness", "wellness"],
    "weightlifting": ["sports", "fitness", "indoor"],
    "marathon":      ["sports", "fitness", "outdoor", "running"],
    "hiking":        ["outdoor", "sports", "nature", "adventure"],
    "camping":       ["outdoor", "nature", "adventure"],
    "fishing":       ["outdoor", "nature", "leisure"],
    "kayaking":      ["outdoor", "water sport", "adventure"],
    "canoeing":      ["outdoor", "water sport", "adventure"],
    "skydiving":     ["outdoor", "adventure", "extreme sport"],
    "picnic":        ["outdoor", "social", "food"],
    "sports ball":   ["sports"],
    "tennis racket": ["sports", "tennis"],
    "skis":          ["sports", "outdoor", "winter sport", "skiing"],
    "snowboard":     ["sports", "outdoor", "winter sport", "snowboarding"],
    "surfboard":     ["sports", "outdoor", "water sport", "surfing"],
    "skateboard":    ["sports", "outdoor"],

    # ── Actions / verbs ───────────────────────────────────────────────────────
    "performing":    ["music", "event"],
    "painting":      ["art"],
    "playing":       ["sports", "leisure"],
    "working":       ["work"],
    "reading":       ["indoor", "leisure"],
    "sleeping":      ["indoor"],
    "sailing":       ["water sport", "outdoor", "travel"],
    "meeting":       ["work", "indoor"],
    "dancing":       ["social", "event", "music"],

    # ── Travel ────────────────────────────────────────────────────────────────
    "airport":       ["travel", "indoor", "transport"],
    "train station": ["travel", "indoor", "transport"],
    "harbour":       ["travel", "outdoor", "water", "transport"],
    "marina":        ["travel", "outdoor", "water", "transport"],
    "attraction":    ["travel", "outdoor"],

    # ── Work ─────────────────────────────────────────────────────────────────
    "construction":  ["work", "outdoor"],
    "factory":       ["work", "indoor"],
    "warehouse":     ["work", "indoor"],
    "medical":       ["indoor", "medical"],
    "music":         ["music"],
    "art":           ["art"],
}


# ---------------------------------------------------------------------------
# Normalisation pipeline
# ---------------------------------------------------------------------------

_STRIP_PREFIXES = [
    "a photo of people ",
    "a photo of someone ",
    "a photo of a ",
    "a photo of an ",
    "a photo of ",
    "a scene of ",
    "an ",
    "a ",
    "someone ",
    "people ",
    "person ",
]

_STRIP_SUFFIXES = [
    " in a kitchen",
    " in nature",
    " scene",
    " of food",       # "meal or dish of food" -> "meal or dish"
    " site",          # "construction site" -> "construction"
    " lobby",         # "hotel lobby" -> "hotel"
    " center",        # "fitness center" -> "fitness"
    " professional",  # "medical professional" -> "medical"
]


def _clean_clip_label(label: str) -> str:
    result = label.strip().lower()
    for prefix in _STRIP_PREFIXES:
        if result.startswith(prefix):
            result = result[len(prefix):]
            break
    for suffix in _STRIP_SUFFIXES:
        if result.endswith(suffix):
            result = result[: -len(suffix)]
    return result.strip()


def _split_or(tag: str) -> list[str]:
    """'cocktail or wine' → ['cocktail', 'wine']"""
    return [part.strip() for part in tag.split(" or ") if part.strip()]


# ---------------------------------------------------------------------------
# Phrase normalisation: multi-word noun phrases that survive cleaning and
# or-splitting but should be broken into discrete searchable tags.
# Maps cleaned phrase → list of canonical tags to emit instead.
# ---------------------------------------------------------------------------
PHRASE_TAGS: dict[str, list[str]] = {
    # ── People phrases ────────────────────────────────────────────────────────
    "group of people":          ["group", "people"],
    "portrait of a person":     ["portrait", "people"],
    "elderly person":           ["elderly", "people"],
    "children playing":         ["children", "people", "playing"],
    "business meeting":         ["meeting", "work"],
    "medical professional":     ["medical"],

    # ── Wedding / events ─────────────────────────────────────────────────────
    "wedding ceremony":         ["wedding", "ceremony"],
    "wedding reception":        ["wedding", "reception"],
    "birthday party":           ["birthday", "party"],
    "baby shower":              ["celebration"],
    "graduation ceremony":      ["graduation", "ceremony"],
    "anniversary celebration":  ["anniversary", "celebration"],
    "family reunion":           ["reunion", "family"],
    "funeral memorial service": ["funeral", "memorial"],   # after or-split "funeral" and "memorial service"
    "memorial service":         ["memorial"],
    "religious ceremony":       ["ceremony", "religion"],
    "baptism":                  ["baptism"],
    "christening":              ["christening"],

    # ── Music / performance ───────────────────────────────────────────────────
    "concert music festival":   ["concert", "festival", "music"],  # after or-split
    "music festival":           ["festival", "music"],
    "nightclub":                ["nightclub", "party"],

    # ── Sports / activities ───────────────────────────────────────────────────
    "sports game":              ["sports", "game"],
    "road race":                ["running", "marathon"],
    "rock climbing":            ["climbing", "sports"],
    "road trip":                ["travel"],
    "swimming pool":            ["pool", "swimming"],
    "night sky":                ["night", "sky"],
    "starry night sky":         ["night", "sky"],
    "snow-covered mountain":    ["mountain", "snow", "winter"],

    # ── Food / drink ─────────────────────────────────────────────────────────
    "street food":              ["street food", "food"],
    "meal dish":                ["meal", "food"],   # after " of food" suffix strip → "meal or dish"
    "barbecue grill":           ["barbecue", "grill"],   # after or-split

    # ── Urban / built environment ─────────────────────────────────────────────
    "city skyline":             ["city", "skyline"],
    "busy market":              ["market"],   # after "or bazaar" or-split
    "building architecture":    ["building", "architecture"],  # after or-split
    "church cathedral":         ["church", "cathedral"],       # after or-split
    "graveyard cemetery":       ["graveyard", "cemetery"],     # after or-split

    # ── Indoor ────────────────────────────────────────────────────────────────
    "living room":              ["living room", "indoor", "home"],
    "hotel lobby":              ["hotel"],
    "gym fitness":              ["gym", "fitness"],
    "hospital clinic":          ["hospital", "clinic"],
    "school classroom":         ["school", "classroom"],
    "shop store":               ["shop", "store"],
    "restaurant cafe":          ["restaurant", "cafe"],
    "bar pub":                  ["bar", "pub"],
    "factory warehouse":        ["factory", "warehouse"],

    # ── Travel ────────────────────────────────────────────────────────────────
    "train station":            ["train station", "transport", "travel"],
    "harbour marina":           ["harbour", "marina"],
    "tourist attraction":       ["attraction", "travel"],

    # ── Nature ────────────────────────────────────────────────────────────────
    "fog mist":                 ["fog", "mist"],          # after or-split
    "field meadow":             ["field", "meadow"],      # after or-split
    "flowers plants":           ["flowers", "plants"],    # after or-split
    "insect butterfly":         ["insect", "butterfly"],  # after or-split
    "bird in flight":           ["bird"],
    "pet dog":                  ["dog", "pet"],           # after or-split "pet dog or cat"
    "cat":                      ["cat", "pet"],
    "wildlife in nature":       ["wildlife", "nature"],

    # ── Work ─────────────────────────────────────────────────────────────────
    "construction site":        ["construction"],
    "someone working on laptop":["working"],
    "artist painting":          ["art", "painting"],
    "musician performing":      ["music", "performing"],
    "chef kitchen":             ["cooking", "chef"],
}


def _resolve_phrase(tag: str) -> list[str]:
    """
    Look up a cleaned, or-split tag in PHRASE_TAGS.
    Returns the replacement list if found, or a single-item list with the
    original tag if not (passthrough for already-clean single-word tags).
    """
    return PHRASE_TAGS.get(tag, [tag])


def normalise_clip_label(raw_label: str, confidence: float) -> dict[str, float]:
    """
    Full pipeline for one CLIP label:
      1. Extract verb/action tags from the raw label
      2. Clean boilerplate prefixes/suffixes
      3. Split on ' or '
      4. Resolve multi-word noun phrases → discrete tags
    """
    result: dict[str, float] = {}

    # Step 1 — verb tags (needs the original label for accurate lookup)
    cleaned_for_verb = (
        raw_label
        .replace("a photo of ", "")
        .replace("an ", "")
        .replace("a ", "")
        .strip()
    )
    for verb in VERB_TAGS.get(cleaned_for_verb, []):
        result[verb] = confidence

    # Step 2 — clean boilerplate
    cleaned = _clean_clip_label(raw_label)

    # Step 3 — split on ' or '
    parts = _split_or(cleaned)

    # Step 4 — resolve each part through PHRASE_TAGS
    for part in parts:
        for resolved in _resolve_phrase(part):
            result[resolved] = confidence

    return result


def expand_tags(tags: dict[str, float]) -> dict[str, float]:
    """Add every parent implied by TAXONOMY; parent conf = max child conf."""
    expanded = dict(tags)
    for tag, confidence in tags.items():
        for parent in TAXONOMY.get(tag, []):
            expanded[parent] = max(expanded.get(parent, 0.0), confidence)
    return expanded


class Tags:
    def __init__(self):
        self.device = "cuda" if torch.cuda.is_available() else "cpu"
        self.yolo_model   = YOLO("yolov8n.pt")
        self.clip_model   = CLIPModel.from_pretrained("openai/clip-vit-base-patch32").to(self.device)
        self.clip_processor = CLIPProcessor.from_pretrained("openai/clip-vit-base-patch32")

    def _get_object_tags(self, image, confidence_threshold=0.25) -> dict[str, float]:
        results = self.yolo_model(image)[0]
        tags: dict[str, float] = {}
        for box in results.boxes:
            cls_id, confidence = int(box.cls[0]), float(box.conf[0])
            if confidence >= confidence_threshold:
                label = results.names[cls_id]
                tags[label] = max(tags.get(label, 0.0), confidence)
        return tags

    def _get_clip_tags(self, image, labels, confidence_threshold=0.25) -> dict[str, float]:
        pil_image = Image.fromarray(cv2.cvtColor(image, cv2.COLOR_BGR2RGB))
        inputs = self.clip_processor(
            text=labels, images=pil_image, return_tensors="pt", padding=True
        ).to(self.device)

        with torch.no_grad():
            outputs = self.clip_model(**inputs)

        probs = outputs.logits_per_image.softmax(dim=1)[0]

        tags: dict[str, float] = {}
        for label, score in zip(labels, probs):
            score_val = score.item()
            if score_val >= confidence_threshold:
                for tag, conf in normalise_clip_label(label, score_val).items():
                    tags[tag] = max(tags.get(tag, 0.0), conf)
        return tags

    def generate_tags(self, image, confidence_threshold=0.25) -> dict[str, float]:
        object_tags = self._get_object_tags(image, confidence_threshold)
        clip_tags   = self._get_clip_tags(image, SCENE_EVENT_LABELS)

        merged = dict(clip_tags)
        for tag, conf in object_tags.items():
            merged[tag] = max(merged.get(tag, 0.0), conf)

        return expand_tags(merged)