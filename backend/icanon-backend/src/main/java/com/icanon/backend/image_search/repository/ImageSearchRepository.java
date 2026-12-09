package com.icanon.backend.image_search.repository;

import com.icanon.backend.image_search.dto.SearchHistoryDto;
import com.icanon.backend.image_search.entity.ImageSearch;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface ImageSearchRepository extends JpaRepository<ImageSearch, Long> {

    @Query("""
                SELECT new com.icanon.backend.image_search.dto.SearchHistoryDto(
                    s.id,
                    s.message,
                    s.status,
                    s.createdAt,
                    SIZE(s.images)
                )
                FROM ImageSearch s
                WHERE s.customer.id = :customerId
                ORDER BY s.createdAt DESC
            """)
    Page<SearchHistoryDto> findSearchHistory(UUID customerId, Pageable pageable);

    @Query("""
                SELECT new com.icanon.backend.image_search.dto.SearchHistoryDto(
                    s.id,
                    s.message,
                    s.status,
                    s.createdAt,
                    SIZE(s.images)
                )
                FROM ImageSearch s
                WHERE s.id = :id AND s.customer.id = :customerId
                ORDER BY s.createdAt DESC
            """)
    Optional<SearchHistoryDto> findSearch(long id, UUID customerId);
}
