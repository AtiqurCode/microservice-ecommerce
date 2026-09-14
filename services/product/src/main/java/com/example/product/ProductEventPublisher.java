package com.example.product;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.AMQP;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.ConnectionFactory;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class ProductEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(ProductEventPublisher.class);
    private final ObjectMapper mapper = new ObjectMapper();

    @Value("${spring.rabbitmq.host:rabbitmq}")
    private String host;

    @Value("${spring.rabbitmq.username:ecommerce}")
    private String username;

    @Value("${spring.rabbitmq.password:ecommerce}")
    private String password;

    public void productUpdated(Product product) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", product.getId());
        data.put("name", product.getName());
        data.put("description", product.getDescription() == null ? "" : product.getDescription());
        data.put("price", product.getPrice());
        data.put("imageUrl", product.getImageUrl());
        data.put("categoryId", product.getCategory().getId());
        data.put("categoryName", product.getCategory().getName());
        data.put("active", product.isActive());
        data.put("variants", product.getVariants());
        publish("product.updated", "ProductUpdated", data);
    }

    public void productDeleted(Long id) {
        publish("product.updated", "ProductUpdated", Map.of(
                "id", id,
                "active", false,
                "deleted", true
        ));
    }

    public void categoryUpdated(Category category) {
        publish("category.updated", "CategoryUpdated", Map.of(
                "id", category.getId(),
                "name", category.getName()
        ));
    }

    private void publish(String routingKey, String eventType, Map<String, Object> data) {
        try {
            ConnectionFactory factory = new ConnectionFactory();
            factory.setHost(host);
            factory.setUsername(username);
            factory.setPassword(password);
            try (var connection = factory.newConnection(); Channel channel = connection.createChannel()) {
                channel.exchangeDeclare("product.events", "topic", true);
                channel.queueDeclare("search.product-updated", true, false, false, null);
                channel.queueBind("search.product-updated", "product.events", "product.updated");
                Map<String, Object> payload = Map.of(
                        "event_id", UUID.randomUUID().toString(),
                        "event_type", eventType,
                        "source", "product-service",
                        "version", 1,
                        "data", data
                );
                channel.basicPublish(
                        "product.events",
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
