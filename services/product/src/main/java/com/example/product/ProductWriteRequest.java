package com.example.product;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record ProductWriteRequest(
        String name,
        String description,
        BigDecimal price,
        BigDecimal compareAtPrice,
        String imageUrl,
        Long categoryId,
        Double rating,
        Integer reviewCount,
        Boolean active,
        List<Map<String, Object>> variants
) {
}
