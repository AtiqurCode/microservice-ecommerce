package com.example.inventory;

import java.util.List;

public record ReserveRequest(Long orderId, List<ReserveItem> items) {
    public record ReserveItem(Long productId, int quantity) {
    }
}
