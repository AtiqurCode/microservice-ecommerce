package com.example.inventory;

import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
public class AdminInventoryController {

    private final InventoryItemRepository items;
    private final StockReservationRepository reservations;
    private final StockMovementRepository movements;
    private final InventoryReservationService reservationService;

    public AdminInventoryController(
            InventoryItemRepository items,
            StockReservationRepository reservations,
            StockMovementRepository movements,
            InventoryReservationService reservationService
    ) {
        this.items = items;
        this.reservations = reservations;
        this.movements = movements;
        this.reservationService = reservationService;
    }

    @GetMapping("/reservations")
    public List<Map<String, Object>> reservations() {
        return reservations.findAll().stream()
                .map(item -> Map.<String, Object>of(
                        "orderId", item.getOrderId(),
                        "status", item.getStatus()
                ))
                .toList();
    }

    @GetMapping("/movements")
    public List<StockMovement> movements() {
        return movements.findTop100ByOrderByCreatedAtDesc();
    }

    @PutMapping("/inventory/{productId}")
    public ResponseEntity<?> upsert(@PathVariable Long productId, @RequestBody Map<String, Integer> body) {
        Integer quantity = body.get("quantity");
        if (quantity == null || quantity < 0) {
            return ResponseEntity.badRequest().body(Map.of("message", "quantity must be 0 or more"));
        }

        InventoryItem item = items.findByProductId(productId)
                .orElseGet(() -> new InventoryItem(productId, 0));
        int previous = item.getQuantity();
        item.setQuantity(quantity);
        items.save(item);
        reservationService.recordAdjustment(productId, previous, quantity);

        return ResponseEntity.ok(Map.of(
                "productId", item.getProductId(),
                "quantity", item.getQuantity()
        ));
    }

    @DeleteMapping("/inventory/{productId}")
    public ResponseEntity<Void> delete(@PathVariable Long productId) {
        return items.findByProductId(productId)
                .map(item -> {
                    items.delete(item);
                    return ResponseEntity.noContent().<Void>build();
                })
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND).build());
    }
}
