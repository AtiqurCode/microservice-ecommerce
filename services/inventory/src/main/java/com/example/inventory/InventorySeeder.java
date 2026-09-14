package com.example.inventory;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class InventorySeeder implements ApplicationRunner {

    private final InventoryItemRepository items;

    public InventorySeeder(InventoryItemRepository items) {
        this.items = items;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Map<Long, Integer> stock = new LinkedHashMap<>();
        stock.put(1L, 14);
        stock.put(2L, 26);
        stock.put(3L, 8);
        stock.put(4L, 22);
        stock.put(5L, 4);
        stock.put(6L, 18);
        stock.put(7L, 11);
        stock.put(8L, 0);
        stock.put(9L, 16);
        stock.put(10L, 40);
        stock.put(11L, 9);
        stock.put(12L, 13);
        stock.put(13L, 21);
        stock.put(14L, 30);
        stock.put(15L, 3);
        stock.put(16L, 17);
        stock.put(17L, 9);
        stock.put(18L, 20);
        stock.put(19L, 7);
        stock.put(20L, 15);
        stock.put(21L, 18);
        stock.put(22L, 6);
        stock.put(23L, 12);
        stock.put(24L, 25);

        for (Map.Entry<Long, Integer> entry : stock.entrySet()) {
            if (items.findByProductId(entry.getKey()).isEmpty()) {
                items.save(new InventoryItem(entry.getKey(), entry.getValue()));
            }
        }
    }
}
