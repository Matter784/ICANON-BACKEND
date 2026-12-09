def normalize(result: dict):
    return {
        k: float(v) if hasattr(v, "item") else v
        for k, v in result.items()
    }