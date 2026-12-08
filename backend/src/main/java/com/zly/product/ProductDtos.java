package com.zly.product;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;

public final class ProductDtos {
    private ProductDtos() {}
    public record Request(@NotBlank @Pattern(regexp = "[A-Za-z0-9][A-Za-z0-9._-]{0,39}") String sku, @NotBlank @Size(max = 140) String name,
            @NotBlank @Size(max = 80) String category, @Size(max = 500) String description,
            @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal price,
            @NotNull @DecimalMin("0") @Digits(integer=11,fraction=3) BigDecimal stock, @Size(max = 80) String brand, @Size(max = 30) String unit,
            @DecimalMin("0.00") @Digits(integer = 10, fraction = 2) BigDecimal costPrice,
            @NotNull @DecimalMin("0") @Digits(integer=11,fraction=3) BigDecimal minimumStock, @Pattern(regexp = "^$|[A-Za-z0-9._-]{1,80}") String barcode,
            @Size(max = 140) String supplierName, @DecimalMin("0.01") @Digits(integer=10,fraction=2) BigDecimal wholesalePrice, @DecimalMin("0.001") @Digits(integer=11,fraction=3) BigDecimal wholesaleMinQty) {}
    public record View(Long id, String sku, String name, String category, String description,
            BigDecimal price, BigDecimal stock, boolean active, Instant createdAt, String brand, String unit,
            BigDecimal costPrice, BigDecimal minimumStock, String barcode, String supplierName, BigDecimal wholesalePrice, BigDecimal wholesaleMinQty) {
        public static View from(Product p,boolean showCost) { return new View(p.getId(), p.getSku(), p.getName(), p.getCategory(), p.getDescription(), p.getPrice(), p.getStock(), p.isActive(), p.getCreatedAt(), p.getBrand(), p.getUnit(), showCost?p.getCostPrice():null, p.getMinimumStock(), p.getBarcode(), p.getSupplierName(),p.getWholesalePrice(),p.getWholesaleMinQty()); }
    }
}
