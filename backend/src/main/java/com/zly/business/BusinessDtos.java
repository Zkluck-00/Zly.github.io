package com.zly.business;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class BusinessDtos {
    private BusinessDtos() {}
    public record OpenCash(BigDecimal amount,String note) {}
    public record CashMove(String kind,BigDecimal amount,String reason) {}
    public record CloseCash(BigDecimal counted,String note) {}
    public record Adjustment(Long productId,BigDecimal delta,String reason) {}
    public record Category(String name) {}
    public record Customer(String documentType,String documentNumber,String name,String phone,String email,String address,String kind) {}
    public record Supplier(String ruc,String name,String phone,String email,String address,String contact,Boolean active) {}
    public record PurchaseLine(Long productId,BigDecimal quantity,BigDecimal unitCost) {}
    public record Purchase(Long supplierId,String document,String note,List<PurchaseLine> items) {}
    public record QuoteLine(Long productId,BigDecimal quantity,BigDecimal discountPercent) {}
    public record Quote(String customerName,String documentType,String documentNumber,LocalDate validUntil,String note,BigDecimal discountPercent,List<QuoteLine> items) {}
    public record State(String status) {}
    public record ReturnLine(Long saleItemId,BigDecimal quantity,Boolean restock) {}
    public record ReturnPayment(String paymentMethod,BigDecimal amount) {}
    public record ReturnRequest(String requestKey,String reason,Boolean confirmed,List<ReturnLine> items,BigDecimal expectedTotal,List<ReturnPayment> expectedPayments) {}
    public record Settings(String businessName,String legalName,String ruc,String address,String phone,String email,String logoPath,BigDecimal sellerDiscountLimit,Boolean requireCash) {}
}
