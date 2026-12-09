package com.icanon.backend.processing_batch.controller;

import com.icanon.backend.common.custom_exception.AccessDeniedException;
import com.icanon.backend.image.dto.ImageDto;
import com.icanon.backend.image.entity.Image;
import com.icanon.backend.image.repository.ImageRepository;
import com.icanon.backend.processing_batch.dto.BatchDto;
import com.icanon.backend.processing_batch.dto.BatchExportRequest;
import com.icanon.backend.processing_batch.service.BatchService;
import com.icanon.backend.utility.Export;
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
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@Slf4j
@RestController()
@Tag(name = "Batches")
@RequiredArgsConstructor
@RequestMapping("/api/batches")
public class ProcessingBatchController {

    private final ImageRepository imageRepository;
    private final BatchService batchService;
    private final Export exportService;

    @GetMapping
    @Operation(summary = "get users batches")
    @CommonApiResponses
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "return batches",
                    content = @Content(schema = @Schema(implementation = BatchDto[].class))
            ),
    })
    public ResponseEntity<BatchDto[]> getAll(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "200") int size,
            Authentication authentication
    ) {
        log.debug("get batches for user {}", authentication.getName());
        return ResponseEntity.ok(batchService.getBatches(authentication, page, size));
    }

    @GetMapping("/{batchId}")
    @Operation(summary = "get batch")
    @CommonApiResponses
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "return batch",
                    content = @Content(schema = @Schema(implementation = BatchDto.class))
            )
    })
    public ResponseEntity<BatchDto> getBatch(Authentication authentication, @PathVariable(name = "batchId") String batchId) {
        log.debug("get batch {}", batchId);
        return ResponseEntity.ok(batchService.getBatch(authentication, batchId));
    }

    @GetMapping("/{batchId}/images")
    @Operation(summary = "get batch images")
    @CommonApiResponses
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "return batch images",
                    content = @Content(schema = @Schema(implementation = ImageDto[].class))
            )
    })
    public ResponseEntity<ImageDto[]> getBatchImages(
            Authentication auth,
            @PathVariable(name = "batchId") String batchId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size
    ) {
        log.debug("get batch images for batchId {}", batchId);
        return ResponseEntity.ok(batchService.getImages(auth, batchId, page, size));
    }


    @Operation(summary = "upload images")
    @PostMapping(value = "/upload", consumes = "multipart/form-data")
    @CommonApiResponses
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "images uploaded"
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "insufficient tokens",
                    ref = "#/components/schemas/ErrorResponse"
            )
    })
    public ResponseEntity<BatchDto> upload(
            Authentication authentication,
            @RequestPart("images") MultipartFile[] images,
            @RequestParam(defaultValue = "false") boolean upscale
    ) {
        log.info(">>> upload hit, files: {}, user: {}", images.length, authentication.getName());
        return ResponseEntity.ok(batchService.upload(authentication, images, upscale));
    }

    @PostMapping(value = "/{batchId}/export", produces = "application/zip")
    @Operation(summary = "export images to zip file")
    @CommonApiResponses
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "exported zip file",
                    content = @Content(schema = @Schema(implementation = DataBuffer.class))
            ),

    })
    public void export(
            Authentication auth,
            HttpServletResponse response,
            @PathVariable String batchId,
            @RequestBody BatchExportRequest request
    ) throws Exception {

        String zipName = "batch-" + batchId + "-best-shots";
        response.setContentType("application/zip");
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + zipName + ".zip\"");
        response.setBufferSize(0);
        response.setBufferSize(0);

        List<Image> images = imageRepository.findByBatchIdAndScore(UUID.fromString(batchId), request.threshold());

        if (!images.getFirst().getCustomer().getId().equals(UUID.fromString(auth.getName()))) {
            throw new AccessDeniedException("Access denied");
        }

        exportService.export(images, true, response);
    }

    @DeleteMapping("/{batchId}")
    @CommonApiResponses
    public ResponseEntity<?> delete(Authentication authentication, @PathVariable(name = "batchId") String batchId) {
        log.debug("delete batch {}", batchId);
        batchService.deleteBatch(authentication, batchId);
        return ResponseEntity.ok().build();
    }
}
