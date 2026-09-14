package com.example.product;

import java.util.List;
import java.util.Optional;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

@Service
public class CatalogQueryService {

    private final ProductRepository products;

    public CatalogQueryService(ProductRepository products) {
        this.products = products;
    }

    @Cacheable(cacheNames = "products", key = "'cat=' + #categoryId + ':q=' + #q")
    public List<ProductResponse> listActive(Long categoryId, String q) {
        List<Product> items = categoryId == null
                ? products.findByActiveTrue()
                : products.findByCategoryIdAndActiveTrue(categoryId);

        if (q != null && !q.isBlank()) {
            String needle = q.trim().toLowerCase();
            items = items.stream()
                    .filter(product -> product.getName().toLowerCase().contains(needle)
                            || (product.getDescription() != null && product.getDescription().toLowerCase().contains(needle))
                            || product.getCategory().getName().toLowerCase().contains(needle))
                    .toList();
        }

        return items.stream().map(ProductResponse::from).toList();
    }

    @Cacheable(cacheNames = "product", key = "#id")
    public Optional<ProductResponse> findActive(Long id) {
        return products.findById(id)
                .filter(Product::isActive)
                .map(ProductResponse::from);
    }

    @CacheEvict(cacheNames = {"products", "product"}, allEntries = true)
    public void evict() {
        // annotation does the work
    }
}
