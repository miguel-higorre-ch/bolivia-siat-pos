package com.lusan.pos.controller;

import com.lusan.fiscal.repository.IssuedInvoiceRepository;
import com.lusan.pos.dto.SalesReportDto;
import com.lusan.pos.entity.Sale;
import com.lusan.pos.repository.SaleRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@RestController @RequestMapping("/api/reports")
@RequiredArgsConstructor
@Tag(name = "Reports", description = "Sales analytics")
@CrossOrigin(origins = {"http://localhost:5173","http://localhost:3000"})
public class ReportsController {

    private final SaleRepository          saleRepo;
    private final IssuedInvoiceRepository invoiceRepo;

    @GetMapping("/today")
    @Operation(summary = "Today's sales summary")
    public ResponseEntity<SalesReportDto> todaySummary() {
        List<Sale> sales = saleRepo.findAll();
        long total    = saleRepo.countByStatus(Sale.SaleStatus.COMPLETED);
        long pending  = saleRepo.countByStatus(Sale.SaleStatus.PENDING);
        long failed   = saleRepo.countByStatus(Sale.SaleStatus.FAILED);
        BigDecimal revenue = sales.stream()
            .filter(s -> s.getStatus() == Sale.SaleStatus.COMPLETED)
            .map(Sale::getMontoTotal).reduce(BigDecimal.ZERO, BigDecimal::add);

        // Top products from sale lines
        Map<String, long[]> productTotals = new HashMap<>();
        sales.stream().filter(s -> s.getStatus() == Sale.SaleStatus.COMPLETED)
            .flatMap(s -> s.getLines().stream()).forEach(line -> {
                productTotals.computeIfAbsent(line.getSkuId(), k -> new long[]{0L, 0L});
                productTotals.get(line.getSkuId())[0] += line.getCantidad().longValue();
                productTotals.get(line.getSkuId())[1] += line.getSubTotal().longValue();
            });

        List<SalesReportDto.TopProduct> top = productTotals.entrySet().stream()
            .sorted((a, b) -> Long.compare(b.getValue()[0], a.getValue()[0]))
            .limit(5)
            .map(e -> SalesReportDto.TopProduct.builder()
                .skuId(e.getKey())
                .nombre(e.getKey())
                .unitsSold(e.getValue()[0])
                .revenue(BigDecimal.valueOf(e.getValue()[1]))
                .build())
            .collect(Collectors.toList());

        return ResponseEntity.ok(SalesReportDto.builder()
            .date(LocalDate.now())
            .totalSales(total)
            .totalRevenue(revenue)
            .successfulInvoices(invoiceRepo.countBySiatStatus("SENT"))
            .pendingInvoices(invoiceRepo.countBySiatStatus("QUEUED_FOR_RETRY"))
            .failedInvoices(invoiceRepo.countBySiatStatus("REJECTED"))
            .topProducts(top)
            .build());
    }

    @GetMapping("/sales/recent")
    @Operation(summary = "Recent sales (paginated)")
    public ResponseEntity<Page<Sale>> recentSales(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(saleRepo.findAll(PageRequest.of(page, size,
            org.springframework.data.domain.Sort.by("createdAt").descending())));
    }
}
