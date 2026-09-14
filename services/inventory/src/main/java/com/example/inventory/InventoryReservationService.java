package com.example.inventory;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InventoryReservationService {

    private final InventoryItemRepository items;
    private final StockReservationRepository reservations;
    private final StockMovementRepository movements;

    @Autowired(required = false)
    private StringRedisTemplate redis;

    public InventoryReservationService(
            InventoryItemRepository items,
            StockReservationRepository reservations,
            StockMovementRepository movements
    ) {
        this.items = items;
        this.reservations = reservations;
        this.movements = movements;
    }

    @Transactional
    public String reserve(Long orderId, List<ReserveRequest.ReserveItem> lines) {
        if (orderId == null || lines == null || lines.isEmpty()) {
            return "invalid";
        }
        if (reservations.existsById(orderId)) {
            return "already_reserved";
        }

        List<ReserveRequest.ReserveItem> ordered = new ArrayList<>(lines);
        ordered.sort(Comparator.comparing(ReserveRequest.ReserveItem::productId));
        List<String> locks = new ArrayList<>();
        try {
            for (ReserveRequest.ReserveItem line : ordered) {
                if (!lock(line.productId(), orderId, locks)) {
                    return "lock_failed";
                }
            }

            for (ReserveRequest.ReserveItem line : ordered) {
                InventoryItem stock = items.findForUpdate(line.productId()).orElse(null);
                if (stock == null || stock.getQuantity() < line.quantity()) {
                    return "insufficient";
                }
            }

            for (ReserveRequest.ReserveItem line : ordered) {
                InventoryItem stock = items.findForUpdate(line.productId()).orElseThrow();
                stock.setQuantity(stock.getQuantity() - line.quantity());
                items.save(stock);
                movements.save(new StockMovement(line.productId(), -line.quantity(), "reserve", orderId));
            }

            reservations.save(new StockReservation(orderId, "reserved"));
            return "reserved";
        } finally {
            unlock(locks);
        }
    }

    @Transactional
    public String release(Long orderId, List<ReserveRequest.ReserveItem> lines) {
        StockReservation reservation = reservations.findById(orderId).orElse(null);
        if (reservation == null) {
            return "noop";
        }
        if ("released".equals(reservation.getStatus())) {
            return "already_released";
        }
        if (lines != null) {
            for (ReserveRequest.ReserveItem line : lines) {
                InventoryItem stock = items.findForUpdate(line.productId()).orElse(null);
                if (stock == null) {
                    continue;
                }
                int qty = Math.max(line.quantity(), 0);
                stock.setQuantity(stock.getQuantity() + qty);
                items.save(stock);
                movements.save(new StockMovement(line.productId(), qty, "release", orderId));
            }
        }
        reservation.setStatus("released");
        reservations.save(reservation);
        return "released";
    }

    @Transactional
    public void recordAdjustment(Long productId, int previous, int next) {
        int delta = next - previous;
        if (delta != 0) {
            movements.save(new StockMovement(productId, delta, "admin_adjust", null));
        }
    }

    private boolean lock(Long productId, Long orderId, List<String> held) {
        if (redis == null) {
            return true;
        }
        String key = "lock:stock:" + productId;
        Boolean ok = redis.opsForValue().setIfAbsent(key, String.valueOf(orderId), Duration.ofSeconds(8));
        if (!Boolean.TRUE.equals(ok)) {
            return false;
        }
        held.add(key);
        return true;
    }

    private void unlock(List<String> keys) {
        if (redis == null) {
            return;
        }
        for (String key : keys) {
            redis.delete(key);
        }
    }
}
