package com.icanon.backend.redis.controller;

import com.icanon.backend.redis.dto.ProgressDto;
import com.icanon.backend.redis.service.RedisService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@AllArgsConstructor
@Tag(name = "Batches")
@RequestMapping("/api/batches")
public class ProgressController {

    private RedisService redisService;

    @GetMapping("/{batchId}/progress")
    @Operation(summary = "get batch process progress")
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "progress details",
                    content = @Content(schema = @Schema(implementation = ProgressDto.class))
            ),

            @ApiResponse(
                    responseCode = "404",
                    description = "batchId nor found"
            )
    })
    public ResponseEntity<?> getProgress(@PathVariable("batchId") String batchId) {
        return ResponseEntity.ok(redisService.getBatchProgress(batchId));
    }
}
