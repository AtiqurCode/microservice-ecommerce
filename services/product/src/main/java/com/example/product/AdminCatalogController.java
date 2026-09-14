package com.example.product;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
public class AdminCatalogController {

    private final CategoryRepository categories;
    private final ProductRepository products;
    private final CatalogQueryService catalog;
    private final ProductEventPublisher events;
    private final ObjectMapper mapper = new ObjectMapper();

    public AdminCatalogController(
            CategoryRepository categories,
            ProductRepository products,
            CatalogQueryService catalog,
            ProductEventPublisher events
    ) {
        this.categories = categories;
        this.products = products;
        this.catalog = catalog;
        this.events = events;
    }

    @GetMapping("/products")
    public List<ProductResponse> products() {
        return products.findAll().stream().map(ProductResponse::from).toList();
    }

    @PostMapping("/products")
    public ResponseEntity<?> create(@RequestBody ProductWriteRequest request) {
        String error = validate(request);
        if (error != null) {
            return ResponseEntity.badRequest().body(Map.of("message", error));
        }

        Category category = categories.findById(request.categoryId()).orElse(null);
        if (category == null) {
            return ResponseEntity.badRequest().body(Map.of("message", "Unknown category"));
        }

        Product product = new Product(
                request.name().trim(),
                request.description(),
                request.price(),
                request.imageUrl().trim(),
                category
        );
        applyExtras(product, request);
        products.save(product);
        catalog.evict();
        events.productUpdated(product);
        return ResponseEntity.status(HttpStatus.CREATED).body(ProductResponse.from(product));
    }

    @PutMapping("/products/{id}")
    public ResponseEntity<?> update(@PathVariable Long id, @RequestBody ProductWriteRequest request) {
        Product product = products.findById(id).orElse(null);
        if (product == null) {
            return ResponseEntity.notFound().build();
        }

        String error = validate(request);
        if (error != null) {
            return ResponseEntity.badRequest().body(Map.of("message", error));
        }

        Category category = categories.findById(request.categoryId()).orElse(null);
        if (category == null) {
            return ResponseEntity.badRequest().body(Map.of("message", "Unknown category"));
        }

        product.setName(request.name().trim());
        product.setDescription(request.description());
        product.setPrice(request.price());
        product.setImageUrl(request.imageUrl().trim());
        product.setCategory(category);
        applyExtras(product, request);
        products.save(product);
        catalog.evict();
        events.productUpdated(product);
        return ResponseEntity.ok(ProductResponse.from(product));
    }

    @DeleteMapping("/products/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        Product product = products.findById(id).orElse(null);
        if (product == null) {
            return ResponseEntity.notFound().build();
        }
        events.productDeleted(product.getId());
        products.deleteById(id);
        catalog.evict();
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/categories")
    public ResponseEntity<?> createCategory(@RequestBody Map<String, String> body) {
        String name = body.get("name");
        if (name == null || name.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("message", "name is required"));
        }
        if (categories.findByName(name.trim()).isPresent()) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message", "Category exists"));
        }
        Category saved = categories.save(new Category(name.trim()));
        events.categoryUpdated(saved);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    private String validate(ProductWriteRequest request) {
        if (request == null || request.name() == null || request.name().isBlank()) {
            return "name is required";
        }
        if (request.price() == null || request.price().compareTo(BigDecimal.ZERO) < 0) {
            return "price must be 0 or more";
        }
        if (request.imageUrl() == null || request.imageUrl().isBlank()) {
            return "imageUrl is required";
        }
        if (request.categoryId() == null) {
            return "categoryId is required";
        }
        return null;
    }

    private void applyExtras(Product product, ProductWriteRequest request) {
        product.setCompareAtPrice(request.compareAtPrice());
        product.setRating(request.rating());
        product.setReviewCount(request.reviewCount());
        if (request.description() == null) {
            product.setDescription("");
        }
        product.setActive(request.active() == null || request.active());
        if (request.variants() != null) {
            try {
                product.setVariants(mapper.writeValueAsString(request.variants()));
            } catch (Exception ignored) {
                product.setVariants("[]");
            }
        }
    }
}
