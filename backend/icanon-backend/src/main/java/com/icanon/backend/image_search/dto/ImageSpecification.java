package com.icanon.backend.image_search.dto;

import com.icanon.backend.image.entity.Image;
import com.icanon.backend.image.entity.ImageTag;
import com.icanon.backend.image.entity.Tag;
import jakarta.persistence.criteria.*;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class ImageSpecification {
    private ImageSpecification() {
    }

    public static Specification<Image> from(UUID userId, ImageFilters filters) {
        return (root, query, cb) -> {

            // Avoid duplicate rows from joins
            query.distinct(true);

            List<Predicate> predicates = new ArrayList<>();

            predicates.add(cb.equal(root.get("customer").get("id"), userId));

            predicates.add(cb.isTrue(root.get("processed")));

            if (filters == null) {
                return cb.and(predicates.toArray(Predicate[]::new));
            }

            addGe(cb, root.get("faces"), filters.minPeople(), predicates);
            addLe(cb, root.get("faces"), filters.maxPeople(), predicates);

            if (filters.dateFrom() != null || filters.dateTo() != null) {
                Join<Image, ?> batch = root.join("batch", JoinType.LEFT);
                Expression<java.time.LocalDate> createdAt =
                        batch.get("createdAt").as(java.time.LocalDate.class);

                if (filters.dateFrom() != null)
                    predicates.add(cb.greaterThanOrEqualTo(createdAt, filters.dateFrom()));
                if (filters.dateTo() != null)
                    predicates.add(cb.lessThanOrEqualTo(createdAt, filters.dateTo()));
            }

            BigDecimal resolvedMinScore = filters.minScore();
            BigDecimal resolvedMaxScore = filters.maxScore();

            if (filters.qualityTier() != null) {
                resolvedMinScore = switch (filters.qualityTier()) {
                    case LOW -> coalesce(resolvedMinScore, BigDecimal.ZERO);
                    case MEDIUM -> coalesce(resolvedMinScore, new BigDecimal("0.4"));
                    case HIGH -> coalesce(resolvedMinScore, new BigDecimal("0.7"));
                };
                resolvedMaxScore = switch (filters.qualityTier()) {
                    case LOW -> coalesce(resolvedMaxScore, new BigDecimal("0.4"));
                    case MEDIUM -> coalesce(resolvedMaxScore, new BigDecimal("0.7"));
                    case HIGH -> coalesce(resolvedMaxScore, BigDecimal.ONE);
                };
            }

            //scores
            addGe(cb, root.get("score"), resolvedMinScore, predicates);
            addLe(cb, root.get("score"), resolvedMaxScore, predicates);
            addGe(cb, root.get("sharpness"), filters.minSharpness(), predicates);
            addLe(cb, root.get("sharpness"), filters.maxSharpness(), predicates);
            addGe(cb, root.get("brightness"), filters.minBrightness(), predicates);
            addLe(cb, root.get("brightness"), filters.maxBrightness(), predicates);
            addGe(cb, root.get("contrastMidtones"), filters.minContrastMidtones(), predicates);
            addLe(cb, root.get("contrastMidtones"), filters.maxContrastMidtones(), predicates);
            addGe(cb, root.get("contrastIqr"), filters.minContrastIqr(), predicates);
            addLe(cb, root.get("contrastIqr"), filters.maxContrastIqr(), predicates);
            addGe(cb, root.get("noise"), filters.minNoise(), predicates);
            addLe(cb, root.get("noise"), filters.maxNoise(), predicates);
            addGe(cb, root.get("composition"), filters.minComposition(), predicates);
            addLe(cb, root.get("composition"), filters.maxComposition(), predicates);

            /*
                WHERE EXISTS (
                    SELECT 1 FROM image_tag it JOIN tag t ON it.tag_id = t.id
                    WHERE it.image_id = image.image_id
                    AND LOWER(t.name) = LOWER(:tagName)
                  )
             */
            List<String> tags = filters.tags();
            if (tags != null && !tags.isEmpty()) {
                for (String tagName : tags) {
                    if (tagName == null || tagName.isBlank()) continue;

                    Subquery<Long> sub = query.subquery(Long.class);
                    Root<ImageTag> itRoot = sub.from(ImageTag.class);
                    Join<ImageTag, Tag> tagJoin = itRoot.join("tag", JoinType.INNER);

                    sub.select(cb.literal(1L))
                            .where(
                                    cb.equal(itRoot.get("image").get("id"), root.get("id")),
                                    cb.equal(
                                            cb.lower(tagJoin.get("name")),
                                            tagName.toLowerCase()
                                    )
                            );

                    predicates.add(cb.exists(sub));
                }
            }

            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static <T extends Comparable<T>> void addGe(
            CriteriaBuilder cb, Path<T> path, T value, List<Predicate> list) {
        if (value != null) list.add(cb.greaterThanOrEqualTo(path, value));
    }

    private static <T extends Comparable<T>> void addLe(
            CriteriaBuilder cb, Path<T> path, T value, List<Predicate> list) {
        if (value != null) list.add(cb.lessThanOrEqualTo(path, value));
    }

    private static <T> T coalesce(T a, T b) {
        return a != null ? a : b;
    }
}