package com.lusan;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Lusan POS — Spring Boot 4 / Java 25
 *
 * Package-by-feature layout:
 *   com.lusan.pos        → POS (sales, checkout, cart)
 *   com.lusan.inventory  → Inventory (SKUs, stock, locations)
 *   com.lusan.fiscal     → Fiscal / SIAT (invoicing, CUFD, contingency)
 *
 * Virtual threads enabled via spring.threads.virtual.enabled=true
 * — each POS terminal request runs on its own cheap virtual thread.
 */
@SpringBootApplication
@EnableScheduling
public class LusanPosApplication {
    public static void main(String[] args) {
        SpringApplication.run(LusanPosApplication.class, args);
    }
}
