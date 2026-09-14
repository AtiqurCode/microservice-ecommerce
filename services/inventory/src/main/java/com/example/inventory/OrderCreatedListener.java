package com.example.inventory;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.ConnectionFactory;
import com.rabbitmq.client.DeliverCallback;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class OrderCreatedListener implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(OrderCreatedListener.class);
    private final ObjectMapper mapper = new ObjectMapper();
    private final InventoryReservationService reservations;
    private final InventoryEventPublisher events;

    @Value("${spring.rabbitmq.host:rabbitmq}")
    private String host;

    @Value("${spring.rabbitmq.username:ecommerce}")
    private String username;

    @Value("${spring.rabbitmq.password:ecommerce}")
    private String password;

    public OrderCreatedListener(InventoryReservationService reservations, InventoryEventPublisher events) {
        this.reservations = reservations;
        this.events = events;
    }

    @Override
    public void run(ApplicationArguments args) {
        Thread thread = new Thread(this::consume, "inventory-order-created");
        thread.setDaemon(true);
        thread.start();
    }

    private void consume() {
        while (true) {
            try {
                ConnectionFactory factory = new ConnectionFactory();
                factory.setHost(host);
                factory.setUsername(username);
                factory.setPassword(password);
                factory.setAutomaticRecoveryEnabled(true);
                var connection = factory.newConnection();
                Channel channel = connection.createChannel();
                channel.exchangeDeclare("order.events", "topic", true);
                channel.queueDeclare("inventory.order-created", true, false, false, null);
                channel.queueBind("inventory.order-created", "order.events", "order.created");
                channel.basicQos(1);
                DeliverCallback callback = (tag, delivery) -> {
                    try {
                        handle(new String(delivery.getBody(), StandardCharsets.UTF_8));
                        channel.basicAck(delivery.getEnvelope().getDeliveryTag(), false);
                    } catch (Exception exception) {
                        log.error("Failed to handle OrderCreated: {}", exception.getMessage());
                        channel.basicNack(delivery.getEnvelope().getDeliveryTag(), false, false);
                    }
                };
                channel.basicConsume("inventory.order-created", false, callback, tag -> { });
                while (connection.isOpen()) {
                    Thread.sleep(1000);
                }
            } catch (Exception exception) {
                log.warn("Inventory consumer retrying: {}", exception.getMessage());
                try {
                    Thread.sleep(3000);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }
    }

    private void handle(String body) throws Exception {
        JsonNode data = mapper.readTree(body).path("data");
        long orderId = data.path("order_id").asLong();
        List<ReserveRequest.ReserveItem> lines = new ArrayList<>();
        for (JsonNode item : data.path("items")) {
            long productId = item.path("product_id").asLong(item.path("productId").asLong());
            int quantity = item.path("quantity").asInt();
            if (productId > 0 && quantity > 0) {
                lines.add(new ReserveRequest.ReserveItem(productId, quantity));
            }
        }
        String result = reservations.reserve(orderId, lines);
        if ("reserved".equals(result) || "already_reserved".equals(result)) {
            events.reserved(orderId);
        } else {
            events.failed(orderId, result);
        }
    }
}
