package com.example.product;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ProductSchemaPatch implements ApplicationRunner {

    private final JdbcTemplate jdbc;

    public ProductSchemaPatch(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        jdbc.execute("ALTER TABLE products ADD COLUMN IF NOT EXISTS active boolean");
        jdbc.execute("UPDATE products SET active = true WHERE active IS NULL");
        jdbc.execute("ALTER TABLE products ALTER COLUMN active SET DEFAULT true");
        jdbc.execute("ALTER TABLE products ALTER COLUMN active SET NOT NULL");
        jdbc.execute("ALTER TABLE products ADD COLUMN IF NOT EXISTS variants varchar(2000)");
        jdbc.execute("UPDATE products SET variants = '[]' WHERE variants IS NULL");
    }
}
