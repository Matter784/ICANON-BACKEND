package com.icanon.backend.processing_batch.service;

import com.icanon.backend.common.custom_exception.AccessDeniedException;
import com.icanon.backend.common.custom_exception.NotFoundException;
import com.icanon.backend.common.custom_exception.UserNotFoundException;
import com.icanon.backend.customer.entity.Customer;
import com.icanon.backend.customer.repository.CustomerRepository;
import com.icanon.backend.image.dto.ImageDto;
import com.icanon.backend.image.entity.Image;
import com.icanon.backend.image.mapper.ImageMapper;
import com.icanon.backend.image.repository.ImageRepository;
import com.icanon.backend.processing_batch.dto.BatchCreatedEvent;
import com.icanon.backend.processing_batch.dto.BatchDto;
import com.icanon.backend.processing_batch.dto.BatchExportRequest;
import com.icanon.backend.processing_batch.dto.ImagePayload;
import com.icanon.backend.processing_batch.entity.ProcessingBatch;
import com.icanon.backend.processing_batch.mapper.ProcessingBatchMapper;
import com.icanon.backend.processing_batch.repository.ProcessingBatchRepository;
import com.icanon.backend.redis.service.RedisService;
import com.icanon.backend.service.StorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import reactor.core.publisher.Flux;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class BatchServiceImpl implements BatchService {
    private final ProcessingBatchRepository batchRepository;
    private final ImageRepository imageRepository;
    private final CustomerRepository customerRepo;

    private final StorageService storageService;
    private final RedisService redisService;

    private final ImageMapper imageMapper;
    private final ProcessingBatchMapper batchMapper;

    private final ApplicationEventPublisher eventPublisher;

    @Override
    @Transactional
    public BatchDto upload(Authentication auth, MultipartFile[] images, boolean upscale) {
        log.debug("[upload] Customer {} uploading images", auth.getName());
        Customer customer = customerRepo.findById(UUID.fromString(auth.getName()))
                .orElseThrow(() -> new UserNotFoundException("User not found"));

        List<ImagePayload> payloads = Arrays.stream(images)
                .map(f -> {
                    try {
                        return new ImagePayload(
                                f.getOriginalFilename(),
                                f.getContentType(),
                                f.getBytes(),
                                upscale
                        );
                    } catch (IOException e) {
                        throw new RuntimeException("Failed to read file: " + f.getOriginalFilename(), e);
                    }
                })
                .toList();

        ProcessingBatch batch = ProcessingBatch.create(customer, images.length);
        batch = batchRepository.save(batch);
        redisService.initBatchProgress(batch);

        eventPublisher.publishEvent(new BatchCreatedEvent(batch.getId(), payloads));

        return batchMapper.toDto(batch);
    }

    // TODO
    @Override
    public BatchDto[] getBatches(Authentication auth, int page, int size) {
        log.debug("[getBatches] Customer {}", auth.getName());
        Customer customer = customerRepo.findById(UUID.fromString(auth.getName()))
                .orElseThrow(() -> new UserNotFoundException("User not found"));

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "uploadedAt"));
        return batchRepository.findByCustomer_Id(customer.getId(), pageable)
                .stream()
                .map(batchMapper::toDto)
                .toArray(BatchDto[]::new);
    }

    // TODO
    @Override
    public BatchDto getBatch(Authentication auth, String batchId) {
        log.debug("[getBatch] Customer {} getting batch {}", auth.getName(), batchId);
        Customer customer = customerRepo.findById(UUID.fromString(auth.getName()))
                .orElseThrow(() -> new UserNotFoundException("User not found"));

        ProcessingBatch batch = batchRepository.findById(UUID.fromString(batchId))
                .orElseThrow(() -> new NotFoundException("Batch not found"));

        if (!batch.getCustomer().getId().equals(customer.getId())) throw new AccessDeniedException("Access denied");

        return batchMapper.toDto(batch);
    }

    // TODO
    @Override
    public void deleteBatch(Authentication auth, String batchId) {

    }

    @Override
    public ImageDto[] getImages(Authentication auth, String batchId, int page, int size) {
        log.debug("[getImages] Customer {} retrieving images from batch {}", auth.getName(), batchId);
        Customer customer = customerRepo.findById(UUID.fromString(auth.getName()))
                .orElseThrow(() -> new UserNotFoundException("User not found"));

        ProcessingBatch batch = batchRepository.findById(UUID.fromString(batchId))
                .orElseThrow(() -> new NotFoundException("Batch not found"));

        if (!batch.getCustomer().getId().equals(customer.getId())) throw new AccessDeniedException("Access denied");

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "score"));

        int start = page * size;
        ImageDto[] dtos = redisService.getImages(batch.getId(), start, (start + size - 1));
        if (dtos != null && dtos.length > 0) return dtos;

        Page<Image> images = imageRepository.findByBatchIdAndScore(batch.getId(), 0.0, pageable);

        return images.stream().map(image -> {
            try {
                String url = storageService.getPresignedUrl(customer.getId(), image.getViewFilePath());

                String upscaledUrl = storageService.getPresignedUrl(customer.getId(), image.getUpscaledViewFilePath());
                ImageDto dto = imageMapper.toDto(image);
                dto.setUrl(url);
                dto.setUpscaledUrl(upscaledUrl);
                return dto;
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }).toArray(ImageDto[]::new);
    }

    // TODO: @Vutlhari
    @Override
    public Flux<DataBuffer> export(Authentication auth, String batchId, BatchExportRequest request) {
        return null;
    }
}
