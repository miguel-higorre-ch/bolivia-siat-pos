package com.lusan.inventory.service;

import com.lusan.inventory.entity.StockItem;
import com.lusan.inventory.repository.StockRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Inventory domain service.
 *
 * Key guarantee: {@code decrementStock} is called ONLY after the
 * InvoicingService has returned a successful InvoiceResponse.
 * The CheckoutService orchestrates this sequence inside a single
 * {@code @Transactional} boundary — if either step fails the whole
 * transaction rolls back, leaving stock untouched.
 *
 * Concurrency strategy:
 *   - Virtual threads handle I/O concurrency (100+ POS terminals cheaply)
 *   - {@code @Version} on StockItem provides optimistic locking baseline
 *   - {@code decrementIfSufficient} uses a WHERE clause atomic check
 *     eliminating the read-then-write race condition
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class InventoryService {

    private final StockRepository stockRepo;

    /**
     * Decrement stock for a list of (skuId, quantity) pairs.
     *
     * IMPORTANT: This method must ONLY be called after a successful
     * InvoiceResponse has been received from InvoicingService.
     * The CheckoutService enforces this contract.
     *
     * @param decrements  list of stock decrements to apply atomically
     * @param locationId  store/warehouse location
     * @throws InsufficientStockException if any SKU has insufficient stock
     */
    @Transactional
    public void decrementStock(List<StockDecrement> decrements, Long locationId) {
        log.debug("Decrementing stock for {} SKUs at location={}", decrements.size(), locationId);

        for (StockDecrement decrement : decrements) {
            int updated = stockRepo.decrementIfSufficient(
                decrement.skuId(), locationId, decrement.quantity()
            );

            if (updated == 0) {
                // Either stock was 0 or concurrently depleted — check which
                StockItem item = stockRepo
                    .findBySkuIdAndLocationId(decrement.skuId(), locationId)
                    .orElseThrow(() -> new InsufficientStockException(
                        "SKU not found: " + decrement.skuId()
                    ));

                throw new InsufficientStockException(
                    "Insufficient stock for SKU=%s: requested=%d available=%d"
                        .formatted(decrement.skuId(), decrement.quantity(), item.getCantidad())
                );
            }
            log.debug("Stock decremented: SKU={} qty={}", decrement.skuId(), decrement.quantity());
        }
    }

    /**
     * Check current stock without locking — for cart validation / UI display.
     */
    @Transactional(readOnly = true)
    public int getAvailableStock(String skuId, Long locationId) {
        return stockRepo.findBySkuIdAndLocationId(skuId, locationId)
            .map(StockItem::getCantidad)
            .orElse(0);
    }

    @Transactional(readOnly = true)
    public List<StockItem> listAll() {
        return stockRepo.findAll();
    }

    // ── Value types ───────────────────────────────────────────────────────────

    /** Immutable record — amount of a SKU to decrement */
    public record StockDecrement(String skuId, int quantity) {}

    public static class InsufficientStockException extends RuntimeException {
        public InsufficientStockException(String msg) { super(msg); }
    }
}
