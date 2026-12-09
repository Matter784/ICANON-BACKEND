package com.icanon.backend.image_search.service;

import com.icanon.backend.common.custom_exception.AccessDeniedException;
import com.icanon.backend.common.custom_exception.NotFoundException;
import com.icanon.backend.common.records.PaginatedResponse;
import com.icanon.backend.config.rabbit.RabbitConfig;
import com.icanon.backend.config.rabbit.RabbitProducer;
import com.icanon.backend.config.rabbit.RabbitPublishEvent;
import com.icanon.backend.customer.entity.Customer;
import com.icanon.backend.customer.repository.CustomerRepository;
import com.icanon.backend.image.dto.ImageDto;
import com.icanon.backend.image.dto.ImageRecord;
import com.icanon.backend.image.entity.Image;
import com.icanon.backend.image.repository.ImageRepository;
import com.icanon.backend.image_search.dto.*;
import com.icanon.backend.image_search.entity.ImageSearch;
import com.icanon.backend.image_search.repository.ImageSearchRepository;
import com.icanon.backend.processing_batch.entity.ProcessingStatus;
import com.icanon.backend.service.StorageService;
import com.icanon.backend.service.rabbit.event.RabbitEvent;
import com.icanon.backend.tokens.service.TokenService;
import com.icanon.backend.utility.Export;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ImageSearchServiceImpl implements ImageSearchService {

    private final CustomerRepository customerRepository;
    private final ImageSearchRepository imageSearchRepository;
    private final ImageRepository imageRepository;

    private final StorageService storageService;
    private final TokenService tokenService;
    private final Export exportService;

    private final ImageSearchNotifier searchResultNotifier;

    private final ObjectMapper objectMapper;

    private final RabbitProducer producer;

    @Override
    public PaginatedResponse<SearchHistoryDto> getSearchHistory(Authentication auth, int page, int size) {

        Page<SearchHistoryDto> historyDtos = imageSearchRepository
                .findSearchHistory(UUID.fromString(auth.getName()), PageRequest.of(page, size));

        return PaginatedResponse.<SearchHistoryDto>builder()
                .totalElements((int) historyDtos.getNumberOfElements())
                .totalPages(historyDtos.getTotalPages())
                .size(historyDtos.getSize())
                .page(historyDtos.getNumber())
                .content(historyDtos.getContent())
                .build();
    }

    @Override
    public SearchHistoryDto getSearchHistoryDto(Authentication auth, long searchId) {
        return imageSearchRepository.findSearch(searchId, UUID.fromString(auth.getName()))
                .orElseThrow(() -> new NotFoundException("No such Search"));
    }

    @Override
    public PaginatedResponse<ImageRecord> getSearchImages(Authentication auth, long searchId, int page, int size) {
        ImageSearch search = imageSearchRepository.findById(searchId)
                .orElseThrow(() -> new NotFoundException("No such Search"));

        if (!search.getCustomer().getId().equals(UUID.fromString(auth.getName())))
            throw new AccessDeniedException("Access denied");

        Page<ImageRecord> imageRecords = imageRepository.findAllRecords(search.getImages(), PageRequest.of(page, size));
        List<ImageRecord> recs = imageRecords.stream()
                .map(imageRecord -> imageRecord.withUrl(storageService
                        .getPresignedUrl(UUID.fromString(auth.getName()), imageRecord.url())))
                .toList();
        return PaginatedResponse.<ImageRecord>builder()
                .content(recs)
                .page(imageRecords.getNumber())
                .size(imageRecords.getSize())
                .totalElements((int) imageRecords.getNumberOfElements())
                .totalPages(imageRecords.getTotalPages())
                .build();
    }

    @Override
    @Transactional
    public void handleEvent(RabbitEvent event) {
        log.debug("handling event: {}", event.toString());
        AiFilterResponse response = objectMapper.convertValue(event.getPayload(), AiFilterResponse.class);

        UUID customerId = UUID.fromString(response.userId());

        Specification<Image> spec = ImageSpecification.from(customerId, response.filters());

        Pageable pageable = buildPageable(response);

        Page<Image> page = imageRepository.findAll(spec, pageable);

        log.info("Filter matched {} images (page {}/{}) for customer={}",
                page.getNumberOfElements(), page.getNumber(), page.getTotalPages(), customerId);

        ImageSearch searchResult = imageSearchRepository.findById(response.searchResultId())
                .orElseThrow(() -> new NotFoundException("Image Search Result Not Found"));

        searchResult.getImages().addAll(
                page.stream()
                        .map(Image::getId)
                        .toList()
        );

        searchResult.setStatus(ProcessingStatus.COMPLETED);
        imageSearchRepository.save(searchResult);

        tokenService.completeAiTokenTransaction(
                searchResult.getId(),
                customerId,
                searchResult.getMessage(),
                response.tokenUsage()
        );
        notify(customerId, response.searchResultId(), page);
    }

    @Override
    public FilterResponse findMatchingImages(Authentication auth, AiFilterRequest request) {
        log.debug("findMatchingImages: {}", request.toString());
        UUID userid = UUID.fromString(auth.getName());

        Customer customer = customerRepository.findById(userid)
                .orElseThrow(() -> new NotFoundException("Customer Not Found"));

        ImageSearch searchResult = ImageSearch.builder()
                .message(request.message())
                .status(ProcessingStatus.PROCESSING)
                .customer(customer)
                .build();

        imageSearchRepository.save(searchResult);

        tokenService.initiateAiTokenTransaction(searchResult.getId(), customer.getId(), searchResult.getMessage());

        try {
            publishFilterEvent(auth.getName(), request.message(), searchResult.getId());
        } catch (Exception e) {
            log.error(e.getMessage());
        }

        return FilterResponse.builder()
                .searchId(searchResult.getId())
                .status(searchResult.getStatus().name())
                .build();
    }

    @Override
    @Transactional
    public void handleFailEvent(RabbitEvent event) {
        log.info("handleFailEvent: {}", event.toString());
        AiFilterFailResponse response = objectMapper.convertValue(event.getPayload(), AiFilterFailResponse.class);

        UUID customerId = UUID.fromString(response.userId());

        ImageSearch search = imageSearchRepository.findById(response.searchResultId())
                .orElseThrow(() -> new NotFoundException("Image Search Result Not Found"));

        search.setStatus(ProcessingStatus.FAILED);
        imageSearchRepository.save(search);

        tokenService.refundAiTokenTransaction(search.getId(), customerId, search.getMessage());

        searchResultNotifier.notifyError(search.getId());
    }

    @Override
    public void exportSearchImages(Authentication auth, long searchId, HttpServletResponse response) throws Exception {
        ImageSearch imageSearch = imageSearchRepository.findById(searchId)
                .orElseThrow(() -> new NotFoundException("Image Search Result Not Found"));

        if (!imageSearch.getCustomer().getId().equals(UUID.fromString(auth.getName())))
            throw new AccessDeniedException("Access denied");

        String zipName = "search-" + searchId + "-images";
        response.setContentType("application/zip");
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + zipName + ".zip\"");
        response.setBufferSize(0);

        List<Image> images = imageRepository.findAllById(imageSearch.getImages());

        exportService.export(images, false, response);
    }

    private Pageable buildPageable(AiFilterResponse response) {
        AiPagination pagination = response.pagination() != null
                ? response.pagination()
                : AiPagination.defaults();

        ImageSort sort = response.sort() != null
                ? response.sort()
                : ImageSort.defaultSort();

        String jpaField = switch (sort.field()) {
            case score -> "score";
            case sharpness -> "sharpness";
            case brightness -> "brightness";
            case noise -> "noise";
            case composition -> "composition";
            case peopleCount -> "faces";
            case createdAt -> "id";    // UUID v7 encodes time — proxy for createdAt
        };

        Sort.Direction direction = sort.order() == ImageSort.SortOrder.ASC
                ? Sort.Direction.ASC
                : Sort.Direction.DESC;

        return PageRequest.of(
                pagination.page(),
                Math.min(pagination.size(), 100),   // cap at 100
                Sort.by(direction, jpaField)
        );
    }

    private void publishFilterEvent(String userId, String message, long searchResultId) {
        RabbitEvent event = RabbitEvent.builder()
                .type("FILTER_IMAGES")
                .build();

        Map<String, Object> payload = Map.of(
                "userId", userId,
                "message", message,
                "searchResultId", searchResultId
        );

        event.setPayload(payload);

        producer.publish(
                new RabbitPublishEvent(
                        RabbitConfig.APP_EXCHANGE,
                        "ai.event.filter.images",
                        event
                )
        );
    }

    private void notify(UUID customerId, long searchResultId, Page<Image> page) {
        List<ImageDto> images = page.stream()
                .map(image -> {
                    try {
                        return ImageDto.builder()
                                .image_id(image.getId().toString())
                                .url(storageService.getPresignedUrl(customerId, image.getViewFilePath()))
                                .score(image.getScore().doubleValue())
                                .brightness_score(image.getBrightness().doubleValue())
                                .composition_score(image.getComposition().doubleValue())
                                .contrast_iqr_score(image.getContrastIqr().doubleValue())
                                .contrast_mid_score(image.getContrastMidtones().doubleValue())
                                .noise_score(image.getNoise().doubleValue())
                                .sharpness_score(image.getSharpness().doubleValue())
                                .build();
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                })
                .toList();

        searchResultNotifier.notify(
                Map.of(
                        "searchId", searchResultId,
                        "images", images
                )
        );
    }
}
