package com.icanon.backend.tokens.mapper;

import com.icanon.backend.tokens.dto.TokenTransactionDto;
import com.icanon.backend.tokens.entity.TokenTransaction;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Mappings;
import org.mapstruct.Named;

@Mapper(componentModel = "spring")
public interface TokenMapper {

    @Mappings({
            @Mapping(target = "transactionType", source = "type", qualifiedByName = "enumToString"),
            @Mapping(target = "referenceType", source = "referenceType", qualifiedByName = "enumToString")
    })
    TokenTransactionDto toTokenTransactionDto(TokenTransaction tokenTransaction);

    @Named("enumToString")
    static String enumToString(Enum<?> e) {
        return e != null ? e.name() : null;
    }
}
