package com.lusan.pos.dto;

import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data @Builder
public class SalesReportDto {
    private LocalDate        date;
    private long             totalSales;
    private BigDecimal       totalRevenue;
    private long             successfulInvoices;
    private long             pendingInvoices;
    private long             failedInvoices;
    private List<TopProduct> topProducts;

    @Data @Builder
    public static class TopProduct {
        private String     skuId;
        private String     nombre;
        private long       unitsSold;
        private BigDecimal revenue;
    }
}
