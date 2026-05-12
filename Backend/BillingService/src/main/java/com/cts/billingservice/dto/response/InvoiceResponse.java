package com.cts.billingservice.dto.response;

import com.cts.billingservice.entity.Invoice.InvoiceStatus;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InvoiceResponse {
    private Long id;
    private String invoiceNumber;
    private Long subscriptionId;
    private Long userId;
    private BigDecimal amount;
    private String currency;
    private InvoiceStatus status;
    private LocalDate dueDate;
    private LocalDateTime createdAt;
    private List<LineItemDto> lineItems;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class LineItemDto {
        private String description;
        private BigDecimal amount;
    }
}