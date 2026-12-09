package com.icanon.backend.utility.validators;

import com.icanon.backend.image.dto.ImageValidationResult;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Iterator;

@Service
public class ImageValidator {

    private static final int MAX_WIDTH = 10000;
    private static final int MAX_HEIGHT = 10000;
    private static final long MAX_PIXELS = 40_000_000;

    public ImageValidationResult validate(InputStream inputStream) {
        try (InputStream isr = inputStream;
             ImageInputStream iis = ImageIO.createImageInputStream(isr)) {

            Iterator<ImageReader> readers = ImageIO.getImageReaders(iis);

            if (!readers.hasNext()) {
                throw new IllegalStateException("Unsupported image format");
            }

            ImageReader reader = readers.next();
            try {
                reader.setInput(iis, true, true);

                int width = reader.getWidth(0);
                int height = reader.getHeight(0);

                validateImageSize(width, height);

                String formatName = reader.getFormatName();
                if (formatName == null) formatName = "unknown";
                return new ImageValidationResult(
                        formatName,
                        width,
                        height
                );
            } finally {
                reader.dispose();
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private void validateImageSize(int width, int height) {

        long pixels = (long) width * height;

        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Invalid image dimensions");
        }

        if (width > MAX_WIDTH || height > MAX_HEIGHT) {
            throw new IllegalArgumentException("Image dimensions too large");
        }

        if (pixels > MAX_PIXELS) {
            throw new IllegalArgumentException("Image too large (pixel limit exceeded)");
        }
    }

}
