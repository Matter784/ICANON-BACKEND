package com.icanon.backend.processing_batch.mapper;

import com.icanon.backend.processing_batch.dto.BatchDto;
import com.icanon.backend.processing_batch.entity.ProcessingBatch;
import com.icanon.backend.processing_batch.entity.ProcessingStatus;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Mappings;

@Mapper(componentModel = "spring")
public interface ProcessingBatchMapper {

    @Mappings({
            @Mapping(target = "batch_id", source = "id"),
            @Mapping(target = "status", source = "status"),
            @Mapping(target = "uploaded_at", source = "uploadedAt"),
            @Mapping(target = "imageCount", source = "totalImages", defaultValue = "null")
    })
    BatchDto toDto(ProcessingBatch batch);

    default String mapStatus(ProcessingStatus status) {
        return status == null ? null : status.name();
    }
}
