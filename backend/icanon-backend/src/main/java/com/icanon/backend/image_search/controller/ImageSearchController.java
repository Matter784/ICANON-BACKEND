package com.icanon.backend.image_search.controller;

import com.icanon.backend.common.records.PaginatedResponse;
import com.icanon.backend.image.dto.ImageRecord;
import com.icanon.backend.image_search.dto.AiFilterRequest;
import com.icanon.backend.image_search.dto.FilterResponse;
import com.icanon.backend.image_search.dto.SearchHistoryDto;
import com.icanon.backend.image_search.service.ImageSearchService;
import com.icanon.backend.utility.annotations.CommonApiResponses;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/image-search")
@Tag(name = "Image Search", description = "Image filtering endpoints")
public class ImageSearchController {

    private final ImageSearchService searchService;

    @GetMapping
    @CommonApiResponses
    @Operation(summary = "get ai search history")
    public ResponseEntity<PaginatedResponse<SearchHistoryDto>> getSearchHistory(
            Authentication auth,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "200") int size
    ) {
        return ResponseEntity.ok(searchService.getSearchHistory(auth, page, size));
    }

    @GetMapping("/{searchId}")
    @CommonApiResponses
    @Operation(summary = "get search summary")
    public ResponseEntity<SearchHistoryDto> getSearch(
            Authentication auth,
            @PathVariable long searchId
    ) {
        return ResponseEntity.ok(searchService.getSearchHistoryDto(auth, searchId));
    }

    @GetMapping("/{searchId}/images")
    @CommonApiResponses
    @Operation(summary = "get images retrieved from search")
    public ResponseEntity<PaginatedResponse<ImageRecord>> getSearchImages(
            Authentication auth,
            @PathVariable long searchId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size
    ) {
        return ResponseEntity.ok(searchService.getSearchImages(auth, searchId, page, size));
    }

    @GetMapping(value = "/{searchId}/images/export", produces = "application/zip")
    @CommonApiResponses
    @Operation(summary = "get images retrieved from search")
    public void exportSearchImages(
            Authentication auth,
            @PathVariable long searchId,
            HttpServletResponse response
    ) throws Exception {
        searchService.exportSearchImages(auth, searchId, response);
    }

    @PostMapping
    @Operation(summary = "Query ai to find matching images")
    @ApiResponses(value = {
            @ApiResponse(
                    description = "return searchId and status",
                    responseCode = "200",
                    content = @Content(schema = @Schema(implementation = FilterResponse.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "insufficient tokens",
                    ref = "#/components/schemas/ErrorResponse"
            )

    })
    public ResponseEntity<FilterResponse> query(Authentication auth, @RequestBody AiFilterRequest request) {
        return ResponseEntity.ok(searchService.findMatchingImages(auth, request));
    }
}
