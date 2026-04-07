package com.lusan.inventory.service;

import com.lusan.inventory.entity.StockItem;
import com.lusan.inventory.repository.StockRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("dev")
@Transactional
class InventoryServiceTest {

    @Autowired InventoryService inventoryService;
    @Autowired StockRepository  stockRepo;

    @org.junit.jupiter.api.BeforeEach
    void seed() {
        stockRepo.save(StockItem.builder()
            .skuId("TEST-A").nombre("Test A")
            .locationId(0L).cantidad(20)
            .precioVenta(BigDecimal.TEN).build());
    }

    @Test
    @DisplayName("decrementStock reduces available quantity")
    void decrementReducesStock() {
        inventoryService.decrementStock(
            List.of(new InventoryService.StockDecrement("TEST-A", 5)), 0L);

        int remaining = inventoryService.getAvailableStock("TEST-A", 0L);
        assertThat(remaining).isEqualTo(15);
    }

    @Test
    @DisplayName("decrementStock throws when quantity is insufficient")
    void throwsOnInsufficientStock() {
        assertThatThrownBy(() ->
            inventoryService.decrementStock(
                List.of(new InventoryService.StockDecrement("TEST-A", 999)), 0L))
            .isInstanceOf(InventoryService.InsufficientStockException.class)
            .hasMessageContaining("TEST-A");
    }

    @Test
    @DisplayName("decrementStock throws for unknown SKU")
    void throwsForUnknownSku() {
        assertThatThrownBy(() ->
            inventoryService.decrementStock(
                List.of(new InventoryService.StockDecrement("GHOST-SKU", 1)), 0L))
            .isInstanceOf(InventoryService.InsufficientStockException.class);
    }
}
