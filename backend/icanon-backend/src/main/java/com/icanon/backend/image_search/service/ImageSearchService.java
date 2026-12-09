package com.icanon.backend.image_search.service;

import com.icanon.backend.common.records.PaginatedResponse;
import com.icanon.backend.image.dto.ImageRecord;
import com.icanon.backend.image_search.dto.AiFilterRequest;
import com.icanon.backend.image_search.dto.FilterResponse;
import com.icanon.backend.image_search.dto.SearchHistoryDto;
import com.icanon.backend.service.rabbit.event.RabbitEvent;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;

public interface ImageSearchService {
    FilterResponse findMatchingImages(Authentication auth, AiFilterRequest request);

    void handleEvent(RabbitEvent event);

    void handleFailEvent(RabbitEvent event);

    PaginatedResponse<SearchHistoryDto> getSearchHistory(Authentication auth, int page, int size);

    SearchHistoryDto getSearchHistoryDto(Authentication auth, long searchId);

    PaginatedResponse<ImageRecord> getSearchImages(Authentication auth, long searchId, int page, int size);

    void exportSearchImages(Authentication auth, long searchId, HttpServletResponse response) throws Exception;
}
