package com.zly.sale;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class SaleDtos {
    private SaleDtos() {}
    public record ItemRequest(@NotNull @Positive Long productId,@NotNull @DecimalMin("0.001") @DecimalMax("100000000") @Digits(integer=9,fraction=3) BigDecimal quantity,BigDecimal discountPercent) {}
    public record PaymentRequest(@NotNull PaymentMethod paymentMethod,@NotNull @DecimalMin("0.01") @Digits(integer=10,fraction=2) BigDecimal amount) {}
    public record CreateRequest(@Size(max=140) String customerName,CustomerDocumentType customerDocumentType,@Size(max=20) String customerDocumentNumber,List<@NotNull @Valid PaymentRequest> payments,PaymentMethod paymentMethod,@AssertTrue boolean paymentConfirmed,@NotEmpty @Size(max=100) List<@NotNull @Valid ItemRequest> items,@NotBlank @Size(max=80) String requestKey,BigDecimal discountPercent,BigDecimal cashReceived,Long quoteId) {}
    public record ItemView(Long id,Long productId,String productName,BigDecimal quantity,BigDecimal unitPrice,BigDecimal subtotal,BigDecimal discount,String unit) {}
    public record PaymentView(PaymentMethod paymentMethod,BigDecimal amount) {}
    public record View(Long id,Instant soldAt,String customerName,CustomerDocumentType customerDocumentType,String customerDocumentNumber,PaymentMethod paymentMethod,boolean paymentConfirmed,String sellerName,String sellerEmail,BigDecimal total,List<ItemView> items,List<PaymentView> payments,BigDecimal refundedTotal,BigDecimal cashReceived,BigDecimal cashChange,Long cashSessionId,Long quoteId) {
        public static View from(Sale s){return new View(s.getId(),s.getSoldAt(),s.getCustomerName(),s.getCustomerDocumentType(),s.getCustomerDocumentNumber(),s.getPaymentMethod(),s.isPaymentConfirmed(),s.getSeller().getName(),s.getSeller().getEmail(),s.getTotal(),s.getItems().stream().map(i->new ItemView(i.getId(),i.getProduct().getId(),i.getProductName(),i.getQuantity(),i.getUnitPrice(),i.getSubtotal(),i.getDiscount(),i.getUnitSnapshot())).toList(),s.getPayments().stream().map(p->new PaymentView(p.getPaymentMethod(),p.getAmount())).toList(),s.getRefundedTotal(),s.getCashReceived(),s.getCashChange(),s.getCashSessionId(),s.getQuoteId());}
    }
    public record Dashboard(long products,long lowStock,long sales,BigDecimal revenue,long salesToday,BigDecimal revenueToday,long salesThisMonth,BigDecimal revenueThisMonth,BigDecimal averageTicketToday) {}
}
