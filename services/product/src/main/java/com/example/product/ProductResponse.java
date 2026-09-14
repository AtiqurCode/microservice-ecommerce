package com.example.product;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record ProductResponse(
        Long id,
        String name,
        String description,
        BigDecimal price,
        BigDecimal compareAtPrice,
        String imageUrl,
        Double rating,
        Integer reviewCount,
        Long categoryId,
        String categoryName,
        boolean active,
        List<Map<String, Object>> variants
) implements java.io.Serializable {
    private static final ObjectMapper MAPPER = new ObjectMapper();

    public static ProductResponse from(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getDescription(),
                product.getPrice(),
                product.getCompareAtPrice(),
                product.getImageUrl(),
                product.getRating(),
                product.getReviewCount(),
                product.getCategory().getId(),
                product.getCategory().getName(),
                product.isActive(),
                parseVariants(product.getVariants())
        );
    }

    private static List<Map<String, Object>> parseVariants(String json) {
        try {
            return MAPPER.readValue(json, new TypeReference<>() {
            });
        } catch (Exception exception) {
            return List.of();
        }
    }
}
