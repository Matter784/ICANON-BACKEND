package com.icanon.backend.service;

import com.icanon.backend.image.dto.ConvertImageEvent;
import com.icanon.backend.image.dto.ImageValidationResult;
import com.icanon.backend.processing_batch.dto.ImagePayload;
import com.icanon.backend.utility.validators.ImageValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.Iterator;

@Slf4j
@Service
@RequiredArgsConstructor
public class ImageConversionService {
    private final ImageValidator imageValidator;
    private final StorageService storageService;
    private final StorageUploadService uploadService;

    public void convertToWebP(ConvertImageEvent event) {

        try (InputStream inputStream =
                     storageService.downloadFile(event.getRawFilePath())) {

            byte[] bytes = inputStream.readAllBytes();

            // Validation stream
            ImageValidationResult vr = imageValidator.validate(
                    new ByteArrayInputStream(bytes)
            );

            // Decode stream
            BufferedImage image = ImageIO.read(
                    new ByteArrayInputStream(bytes)
            );

            if (image == null) {
                throw new IllegalArgumentException("Failed to decode image");
            }

            // Safer RGB conversion
            BufferedImage rgbImage = new BufferedImage(
                    vr.width(),
                    vr.height(),
                    BufferedImage.TYPE_INT_RGB
            );

            Graphics2D g = rgbImage.createGraphics();

            try {
                // TYPE_INT_RGB has no alpha: paint white first so transparent
                // PNG/WebP areas don't turn black in the view image.
                g.setColor(Color.WHITE);
                g.fillRect(0, 0, vr.width(), vr.height());
                g.drawImage(image, 0, 0, null);
            } finally {
                g.dispose();
                image.flush();
            }

            ByteArrayOutputStream baos = new ByteArrayOutputStream();

            Iterator<ImageWriter> writers =
                    ImageIO.getImageWritersByMIMEType("image/webp");

            if (!writers.hasNext()) {
                throw new IllegalStateException("No WebP writer found");
            }

            ImageWriter writer = writers.next();

            ImageWriteParam writeParam = writer.getDefaultWriteParam();

            // Compression settings
            if (writeParam.canWriteCompressed()) {
                writeParam.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);

                String[] types = writeParam.getCompressionTypes();
                if (types != null && types.length > 0) {
                    writeParam.setCompressionType(types[0]);
                }

                writeParam.setCompressionQuality(0.8f);
            }

            try (ImageOutputStream ios = ImageIO.createImageOutputStream(baos)) {

                writer.setOutput(ios);

                writer.write(
                        null,
                        new IIOImage(rgbImage, null, null),
                        writeParam
                );
            } finally {
                writer.dispose();
                rgbImage.flush();
            }

            ImagePayload payload = new ImagePayload(
                    null,
                    "image/webp",
                    baos.toByteArray(),
                    null
            );

            uploadService.uploadImageWithRetry(event.getViewFilePath(), payload);
        } catch (Exception e) {
            // Runs on an @Async thread: anything not caught here is lost, so log
            // which file failed (unsupported format, decode error, storage error...).
            log.error("[convertToWebP] failed to convert {} -> {}",
                    event.getRawFilePath(), event.getViewFilePath(), e);
        }
    }

}
