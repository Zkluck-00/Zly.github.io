package com.zly.product;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;

public final class ProductDtos {
    private ProductDtos() {}
    public record Request(@NotBlank @Size(max = 40) String sku, @NotBlank @Size(max = 140) String name,
            @NotBlank @Size(max = 80) String category, @Size(max = 500) String description,
            @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal price,
            @Min(0) int stock) {}
    public record View(Long id, String sku, String name, String category, String description,
            BigDecimal price, int stock, boolean active, Instant createdAt) {
        public static View from(Product p) { return new View(p.getId(), p.getSku(), p.getName(), p.getCategory(), p.getDescription(), p.getPrice(), p.getStock(), p.isActive(), p.getCreatedAt()); }
    }
}
