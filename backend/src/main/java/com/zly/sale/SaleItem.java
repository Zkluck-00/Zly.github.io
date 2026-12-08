package com.zly.sale;

import com.zly.product.Product;
import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity @Table(name = "sale_items")
public class SaleItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "sale_id", nullable = false) private Sale sale;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "product_id", nullable = false) private Product product;
    @Column(name = "product_name", nullable = false, length = 140) private String productName;
    @Column(nullable = false, precision=14,scale=3) private BigDecimal quantity;
    @Column(name="cost_snapshot", precision=12, scale=2) private BigDecimal costSnapshot;
    @Column(nullable=false,precision=12,scale=2) private BigDecimal discount=BigDecimal.ZERO;
    @Column(name="unit_snapshot",length=30) private String unitSnapshot;
    @Column(name = "unit_price", nullable = false, precision = 12, scale = 2) private BigDecimal unitPrice;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal subtotal;
    public Long getId() { return id; } public Sale getSale() { return sale; } public void setSale(Sale sale) { this.sale = sale; }
    public Product getProduct() { return product; } public void setProduct(Product product) { this.product = product; }
    public String getProductName() { return productName; } public void setProductName(String productName) { this.productName = productName; }
    public BigDecimal getQuantity() { return quantity; } public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }
    public BigDecimal getUnitPrice() { return unitPrice; } public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
    public BigDecimal getSubtotal() { return subtotal; } public void setSubtotal(BigDecimal subtotal) { this.subtotal = subtotal; }
    public BigDecimal getCostSnapshot(){return costSnapshot;} public void setCostSnapshot(BigDecimal value){costSnapshot=value;}
    public BigDecimal getDiscount(){return discount;} public void setDiscount(BigDecimal value){discount=value;}
    public String getUnitSnapshot(){return unitSnapshot;} public void setUnitSnapshot(String value){unitSnapshot=value;}
}
