package com.icanon.backend.processing_batch.service;

import com.icanon.backend.image.dto.ImageDto;
import com.icanon.backend.processing_batch.dto.BatchDto;
import com.icanon.backend.processing_batch.dto.BatchExportRequest;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import reactor.core.publisher.Flux;


@Service
public interface BatchService {
    BatchDto upload(Authentication auth, MultipartFile[] images, boolean upscale);

    BatchDto[] getBatches(Authentication auth, int page, int size);

    BatchDto getBatch(Authentication auth, String batchId);

    void deleteBatch(Authentication auth, String batchId);

    ImageDto[] getImages(Authentication auth, String batchId, int page, int size);

    Flux<DataBuffer> export(Authentication auth, String batchId, BatchExportRequest request);
}
