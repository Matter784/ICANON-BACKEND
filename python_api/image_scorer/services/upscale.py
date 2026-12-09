"""
Upscale service using Real-ESRGAN's RealESRNet_x4plus model.
Expects the model file at models/RealESRNet_x4plus.pth (download from
https://github.com/xinntao/Real-ESRGAN/releases/download/v0.1.1/RealESRNet_x4plus.pth).
"""

import os
import cv2
import torch
from basicsr.archs.rrdbnet_arch import RRDBNet
from realesrgan import RealESRGANer


class UpscaleService:
    """Upscale images using RealESRNet_x4plus (4x super-resolution)."""

    DEFAULT_MODEL_PATH = os.path.join("image_scorer", "models", "RealESRNet_x4plus.pth")
    NET_SCALE = 4

    # Resize input if either dimension exceeds this before upscaling
    MAX_INPUT_DIM = 512
    
    def __init__(
        self,
        model_path=None,
        tile=256,
        tile_pad=10,
        pre_pad=0,
        half=None,
        gpu_id=None,
        num_threads=None
    ):
        """
        Args:
            model_path: Path to RealESRNet_x4plus.pth. Defaults to models/RealESRNet_x4plus.pth.
            tile: Tile size for inference (0 = no tiling). Use e.g. 256 to reduce VRAM.
            tile_pad: Padding per tile.
            pre_pad: Pre-padding at borders.
            half: Auto detect
            gpu_id: GPU device id (None for default).
        """
        self._model_path = model_path or self.DEFAULT_MODEL_PATH
        self._tile = tile
        self._tile_pad = tile_pad
        self._pre_pad = pre_pad
        self._half = torch.cuda.is_available() if half is None else half
        self._gpu_id = gpu_id
        self._upsampler = None
        
        threads = num_threads or os.cpu_count() or 2
        torch.set_num_threads(threads)
        torch.set_num_interop_threads(1)

    def _get_upsampler(self):
        if self._upsampler is None:
            if not os.path.isfile(self._model_path):
                raise FileNotFoundError(
                    f"Model not found: {self._model_path}. "
                    "Download from https://github.com/xinntao/Real-ESRGAN/releases/download/v0.1.1/RealESRNet_x4plus.pth "
                    f"and place it at {os.path.abspath(self._model_path)}"
                )

            state_dict = torch.load(
                self._model_path, 
                map_location=torch.device("cpu"),
                weights_only=True
            )['params_ema']

            model = RRDBNet(
                num_in_ch=3,
                num_out_ch=3,
                num_feat=64,
                num_block=23,
                num_grow_ch=32,
                scale=self.NET_SCALE,
            )
            model.load_state_dict(state_dict, strict=False)

            self._upsampler = RealESRGANer(
                scale=self.NET_SCALE,
                model_path=self._model_path,
                model=model,
                tile=self._tile,
                tile_pad=self._tile_pad,
                pre_pad=self._pre_pad,
                half=self._half,
                gpu_id=self._gpu_id,
            )
        return self._upsampler
    
    def _maybe_downscale_input(self, image):
        """
        Shrink oversized inputs before upscaling so the model processes
        fewer pixels. The upscaler still outputs at outscale × original size.
        """
        h, w = image.shape[:2]
        if max(h, w) > self.MAX_INPUT_DIM:
            scale = self.MAX_INPUT_DIM / max(h, w)
            new_w = max(1, int(w * scale))
            new_h = max(1, int(h * scale))
            image = cv2.resize(image, (new_w, new_h), interpolation=cv2.INTER_AREA)
        return image

    def upscale(self, image, outscale=4, limit_input_size=True):
        """
        Upscale a BGR image (numpy array, HWC, uint8).

        Args:
            image: Input image as numpy array (OpenCV BGR format).
            outscale: Output scale factor (default 4 for 4x). Can be 2 or 4 for this model.
            limit_input_size: Pre-shrink large inputs to MAX_INPUT_DIM before
                            upscaling. Trades some fidelity for speed on CPU.

        Returns:
            Upscaled BGR image as numpy array (uint8).
        """
        if limit_input_size:
            image = self._maybe_downscale_input(image)

        upsampler = self._get_upsampler()

        with torch.inference_mode():
            output, _ = upsampler.enhance(image, outscale=outscale)

        return output
