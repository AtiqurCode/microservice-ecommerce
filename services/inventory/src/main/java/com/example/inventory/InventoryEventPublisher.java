package com.example.inventory;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.AMQP;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.ConnectionFactory;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class InventoryEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(InventoryEventPublisher.class);
    private final ObjectMapper mapper = new ObjectMapper();

    @Value("${spring.rabbitmq.host:rabbitmq}")
    private String host;

    @Value("${spring.rabbitmq.username:ecommerce}")
    private String username;

    @Value("${spring.rabbitmq.password:ecommerce}")
    private String password;

    public void reserved(Long orderId) {
        publish("stock.reserved", "StockReserved", Map.of("order_id", orderId, "status", "reserved"));
    }

    public void failed(Long orderId, String reason) {
        publish("stock.reservation.failed", "StockReservationFailed", Map.of(
                "order_id", orderId,
                "status", "failed",
                "reason", reason
        ));
    }

    private void publish(String routingKey, String eventType, Map<String, Object> data) {
        try {
            ConnectionFactory factory = new ConnectionFactory();
            factory.setHost(host);
            factory.setUsername(username);
            factory.setPassword(password);
            try (var connection = factory.newConnection(); Channel channel = connection.createChannel()) {
                channel.exchangeDeclare("inventory.events", "topic", true);
                channel.queueDeclare("order.stock-reserved", true, false, false, null);
                channel.queueDeclare("order.stock-failed", true, false, false, null);
                channel.queueBind("order.stock-reserved", "inventory.events", "stock.reserved");
                channel.queueBind("order.stock-failed", "inventory.events", "stock.reservation.failed");
                Map<String, Object> payload = Map.of(
                        "event_id", UUID.randomUUID().toString(),
                        "event_type", eventType,
                        "source", "inventory-service",
                        "version", 1,
                        "data", data
                );
                channel.basicPublish(
                        "inventory.events",
                        routingKey,
                        new AMQP.BasicProperties.Builder().contentType("application/json").deliveryMode(2).build(),
                        mapper.writeValueAsBytes(payload)
                );
            }
        } catch (Exception exception) {
            log.warn("Failed to publish {}: {}", eventType, exception.getMessage());
        }
    }
}
