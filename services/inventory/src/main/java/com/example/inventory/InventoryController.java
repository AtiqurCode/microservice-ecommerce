package com.example.inventory;

import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class InventoryController {

    private final InventoryItemRepository items;
    private final InventoryReservationService reservations;

    public InventoryController(InventoryItemRepository items, InventoryReservationService reservations) {
        this.items = items;
        this.reservations = reservations;
    }

    @GetMapping("/inventory/{productId}")
    public ResponseEntity<Map<String, Object>> show(@PathVariable Long productId) {
        return items.findByProductId(productId)
                .map(item -> ResponseEntity.ok(Map.<String, Object>of(
                        "productId", item.getProductId(),
                        "quantity", item.getQuantity()
                )))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping("/inventory/reserve")
    public ResponseEntity<Map<String, String>> reserve(@RequestBody ReserveRequest request) {
        String status = reservations.reserve(request.orderId(), request.items());
        if ("insufficient".equals(status) || "lock_failed".equals(status) || "invalid".equals(status)) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message", "Not enough stock", "status", status));
        }
        return ResponseEntity.ok(Map.of("status", status));
    }

    @PostMapping("/inventory/release")
    public ResponseEntity<Map<String, String>> release(@RequestBody ReserveRequest request) {
        String status = reservations.release(request.orderId(), request.items());
        return ResponseEntity.ok(Map.of("status", status));
    }

    @GetMapping("/inventory")
    public List<Map<String, Object>> index() {
        return items.findAll().stream()
                .map(item -> Map.<String, Object>of(
                        "productId", item.getProductId(),
                        "quantity", item.getQuantity()
                ))
                .toList();
    }
}
