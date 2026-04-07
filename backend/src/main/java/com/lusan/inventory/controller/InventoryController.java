package com.lusan.inventory.controller;

import com.lusan.inventory.entity.StockItem;
import com.lusan.inventory.repository.StockRepository;
import com.lusan.inventory.service.InventoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController @RequestMapping("/api/inventory")
@RequiredArgsConstructor
@Tag(name = "Inventory", description = "Stock management")
@CrossOrigin(origins = {"http://localhost:5173", "http://localhost:3000"})
public class InventoryController {

    private final InventoryService inventoryService;
    private final StockRepository  stockRepo;

    @GetMapping("/stock")
    @Operation(summary = "List all products")
    public ResponseEntity<List<StockItem>> listStock() {
        return ResponseEntity.ok(inventoryService.listAll());
    }

    @GetMapping("/stock/barcode/{barcode}")
    @Operation(summary = "Find product by barcode")
    public ResponseEntity<?> findByBarcode(@PathVariable String barcode) {
        return stockRepo.findByCodigoBarra(barcode)
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/stock/categories")
    @Operation(summary = "List all categories")
    public ResponseEntity<List<String>> getCategories() {
        return ResponseEntity.ok(stockRepo.findAll().stream()
            .map(StockItem::getCategoria).filter(c -> c != null && !c.isBlank())
            .distinct().sorted().collect(Collectors.toList()));
    }

    @GetMapping("/stock/category/{cat}")
    @Operation(summary = "List products by category")
    public ResponseEntity<List<StockItem>> byCategory(@PathVariable String cat) {
        return ResponseEntity.ok(stockRepo.findByCategoriaIgnoreCase(cat));
    }

    @GetMapping("/stock/{skuId}")
    @Operation(summary = "Get stock level for a SKU")
    public ResponseEntity<Integer> getStock(@PathVariable String skuId,
                                            @RequestParam(defaultValue = "0") Long locationId) {
        return ResponseEntity.ok(inventoryService.getAvailableStock(skuId, locationId));
    }

    @PutMapping("/stock/{skuId}/adjust")
    @Operation(summary = "Manually adjust stock (admin)")
    public ResponseEntity<?> adjustStock(@PathVariable String skuId,
                                         @RequestParam int newQuantity,
                                         @RequestParam(defaultValue = "0") Long locationId) {
        stockRepo.findBySkuIdAndLocationId(skuId, locationId).ifPresent(item -> {
            item.setCantidad(newQuantity);
            stockRepo.save(item);
        });
        return ResponseEntity.ok(Map.of("message", "Stock updated for " + skuId));
    }
}
