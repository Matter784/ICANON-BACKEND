package com.icanon.backend.image.mapper;

import com.icanon.backend.image.dto.ImageDto;
import com.icanon.backend.image.dto.ImageSocketDto;
import com.icanon.backend.image.entity.Image;
import com.icanon.backend.processing_batch.entity.ProcessingStatus;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Mappings;
import org.mapstruct.Named;

import java.math.BigDecimal;
import java.util.UUID;

@Mapper(componentModel = "spring")
public interface ImageMapper {

    @Mappings({
            @Mapping(source = "id", target = "image_id", qualifiedByName = "uuidToString"),
            @Mapping(source = "batch.id", target = "batchId", qualifiedByName = "uuidToString"),
            @Mapping(source = "originalFileName", target = "originalFilename"),
            @Mapping(source = "viewFilePath", target = "url"),
            @Mapping(source = "upscaledViewFilePath", target = "upscaledUrl"),
            @Mapping(source = "score", target = "score", qualifiedByName = "bigDecimalToDecimal"),
            @Mapping(source = "sharpness", target = "sharpness_score", qualifiedByName = "bigDecimalToDecimal"),
            @Mapping(source = "brightness", target = "brightness_score", qualifiedByName = "bigDecimalToDecimal"),
            @Mapping(source = "composition", target = "composition_score", qualifiedByName = "bigDecimalToDecimal"),
            @Mapping(source = "contrastIqr", target = "contrast_iqr_score", qualifiedByName = "bigDecimalToDecimal"),
            @Mapping(source = "contrastMidtones", target = "contrast_mid_score", qualifiedByName = "bigDecimalToDecimal"),
            @Mapping(source = "noise", target = "noise_score", qualifiedByName = "bigDecimalToDecimal")
    })
    ImageDto toDto(Image image);

    @Mappings({
            @Mapping(source = "batch.status", target = "status"),
            @Mapping(source = ".", target = "image")
    })
    ImageSocketDto toSocketDto(Image image);

    @Mappings({
            @Mapping(source = "status", target = "status"),
            @Mapping(source = "image", target = "image")
    })
    ImageSocketDto toSocketDto(Image image, ProcessingStatus status);

    @Named("uuidToString")
    static String uuidToString(UUID uuid) {
        return (uuid == null) ? null : uuid.toString();
    }

    @Named("bigDecimalToDecimal")
    static double bigDecimalToDecimal(BigDecimal bigDecimal) {
        return (bigDecimal == null) ? 0 : bigDecimal.doubleValue();
    }
}
