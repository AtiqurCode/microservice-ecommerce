package com.example.product;

import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class CatalogController {

    private final CategoryRepository categories;
    private final CatalogQueryService catalog;

    public CatalogController(CategoryRepository categories, CatalogQueryService catalog) {
        this.categories = categories;
        this.catalog = catalog;
    }

    @GetMapping("/categories")
    public List<Category> categories() {
        return categories.findAll();
    }

    @GetMapping("/products")
    public List<ProductResponse> products(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String q
    ) {
        return catalog.listActive(categoryId, q == null ? "" : q);
    }

    @GetMapping("/products/{id}")
    public ResponseEntity<ProductResponse> product(@PathVariable Long id) {
        return catalog.findActive(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
