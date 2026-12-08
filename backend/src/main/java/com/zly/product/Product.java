package com.zly.product;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "products")
public class Product {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, unique = true, length = 40) private String sku;
    @Column(nullable = false, length = 140) private String name;
    @Column(nullable = false, length = 80) private String category;
    @Column(length = 500) private String description;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal price;
    @Column(nullable = false, precision = 14, scale = 3) private BigDecimal stock;
    @Column(nullable = false) private boolean active = true;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @Column(length = 80) private String brand;
    @Column(name = "unit_name", nullable = false, length = 30) private String unit = "Unidad";
    @Column(name = "cost_price", precision = 12, scale = 2) private BigDecimal costPrice;
    @Column(name = "minimum_stock", nullable = false, precision = 14, scale = 3) private BigDecimal minimumStock;
    @Column(name="wholesale_price", precision=12, scale=2) private BigDecimal wholesalePrice;
    @Column(name="wholesale_min_qty", precision=14, scale=3) private BigDecimal wholesaleMinQty;
    @Column(length = 80) private String barcode;
    @Column(name = "supplier_name", length = 140) private String supplierName;
    @PrePersist void created() { if (createdAt == null) createdAt = Instant.now(); }
    public Long getId() { return id; } public void setId(Long id) { this.id = id; }
    public String getSku() { return sku; } public void setSku(String sku) { this.sku = sku; }
    public String getName() { return name; } public void setName(String name) { this.name = name; }
    public String getCategory() { return category; } public void setCategory(String category) { this.category = category; }
    public String getDescription() { return description; } public void setDescription(String description) { this.description = description; }
    public BigDecimal getPrice() { return price; } public void setPrice(BigDecimal price) { this.price = price; }
    public BigDecimal getStock() { return stock; } public void setStock(BigDecimal stock) { this.stock = stock; }
    public boolean isActive() { return active; } public void setActive(boolean active) { this.active = active; }
    public Instant getCreatedAt() { return createdAt; }
    public String getBrand() { return brand; } public void setBrand(String brand) { this.brand = brand; }
    public String getUnit() { return unit; } public void setUnit(String unit) { this.unit = unit; }
    public BigDecimal getCostPrice() { return costPrice; } public void setCostPrice(BigDecimal costPrice) { this.costPrice = costPrice; }
    public BigDecimal getMinimumStock() { return minimumStock; } public void setMinimumStock(BigDecimal minimumStock) { this.minimumStock = minimumStock; }
    public String getBarcode() { return barcode; } public void setBarcode(String barcode) { this.barcode = barcode; }
    public String getSupplierName() { return supplierName; } public void setSupplierName(String supplierName) { this.supplierName = supplierName; }
    public BigDecimal getWholesalePrice(){return wholesalePrice;} public void setWholesalePrice(BigDecimal value){wholesalePrice=value;}
    public BigDecimal getWholesaleMinQty(){return wholesaleMinQty;} public void setWholesaleMinQty(BigDecimal value){wholesaleMinQty=value;}
}
