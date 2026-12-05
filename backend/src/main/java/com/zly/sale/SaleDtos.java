package com.zly.sale;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class SaleDtos {
    private SaleDtos() {}
    public record ItemRequest(@NotNull @Positive Long productId, @Min(1) @Max(10000) int quantity) {}
    public record PaymentRequest(@NotNull PaymentMethod paymentMethod, @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal amount) {}
    public record CreateRequest(@Size(max = 140) String customerName, CustomerDocumentType customerDocumentType,
            @Size(max = 20) String customerDocumentNumber, List<@Valid PaymentRequest> payments,
            PaymentMethod paymentMethod, @AssertTrue boolean paymentConfirmed,
            @NotEmpty @Size(max = 100) List<@Valid ItemRequest> items) {}
    public record ItemView(Long productId, String productName, int quantity, BigDecimal unitPrice, BigDecimal subtotal) {}
    public record PaymentView(PaymentMethod paymentMethod, BigDecimal amount) {}
    public record View(Long id, Instant soldAt, String customerName, CustomerDocumentType customerDocumentType,
            String customerDocumentNumber, PaymentMethod paymentMethod, boolean paymentConfirmed, String sellerName,
            String sellerEmail, BigDecimal total, List<ItemView> items, List<PaymentView> payments) {
        public static View from(Sale s) { return new View(s.getId(), s.getSoldAt(), s.getCustomerName(), s.getCustomerDocumentType(),
                s.getCustomerDocumentNumber(), s.getPaymentMethod(), s.isPaymentConfirmed(), s.getSeller().getName(), s.getSeller().getEmail(),
                s.getTotal(), s.getItems().stream().map(i -> new ItemView(i.getProduct().getId(), i.getProductName(), i.getQuantity(), i.getUnitPrice(), i.getSubtotal())).toList(),
                s.getPayments().stream().map(p -> new PaymentView(p.getPaymentMethod(), p.getAmount())).toList()); }
    }
    public record Dashboard(long products, long lowStock, long sales, BigDecimal revenue, long salesToday,
            BigDecimal revenueToday, long salesThisMonth, BigDecimal revenueThisMonth, BigDecimal averageTicketToday) {}
}
