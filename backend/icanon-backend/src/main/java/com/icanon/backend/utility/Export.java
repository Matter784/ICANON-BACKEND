package com.icanon.backend.utility;

import com.icanon.backend.image.entity.Image;
import com.icanon.backend.service.StorageService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@Service
@RequiredArgsConstructor
public class Export {
    private static final int BUFFER_SIZE = 64 * 1024;

    private final StorageService storageService;

    public void export(List<Image> images, boolean includeUpscale, HttpServletResponse response) throws IOException {
        try (ZipOutputStream zipOut = new ZipOutputStream(
                new BufferedOutputStream(response.getOutputStream(), BUFFER_SIZE))) {
            Set<String> usedNames = new HashSet<>();

            for (Image image : images) {
                String entryName = uniqueName(image.getOriginalFileName(), usedNames);
                writeEntry(zipOut, storageService.downloadFile(image.getRawFilePath()), entryName);

                if (includeUpscale && image.isUpscaled() && image.getUpscaledFilePath() != null) {
                    String upscaledName = uniqueName(upscaledFileName(image.getOriginalFileName()), usedNames);
                    writeEntry(zipOut, storageService.downloadFile(image.getUpscaledFilePath()), upscaledName);
                }
            }

            zipOut.finish();
        }
    }

    private String upscaledFileName(String original) {
        int dot = original.lastIndexOf('.');
        if (dot < 0) return original + "_upscale";
        return original.substring(0, dot) + "_upscale" + original.substring(dot);
    }

    private String uniqueName(String desired, Set<String> used) {
        if (used.add(desired)) return desired;

        int dot = desired.lastIndexOf('.');
        String base = dot >= 0 ? desired.substring(0, dot) : desired;
        String ext = dot >= 0 ? desired.substring(dot) : "";

        int counter = 1;
        String candidate;
        do {
            candidate = base + "(" + counter++ + ")" + ext;
        }
        while (!used.add(candidate));

        return candidate;
    }

    private void writeEntry(ZipOutputStream zipOut, InputStream in, String entryName) throws IOException {
        try (in) {
            zipOut.putNextEntry(new ZipEntry(entryName));
            in.transferTo(zipOut);
            zipOut.closeEntry();
        } catch (IOException e) {
            throw new IllegalArgumentException("Export failed for entry: " + entryName, e);
        }
    }
}
