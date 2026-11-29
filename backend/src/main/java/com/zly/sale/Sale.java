package com.zly.sale;

import com.zly.user.UserAccount;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity @Table(name = "sales")
public class Sale {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "seller_id", nullable = false) private UserAccount seller;
    @Column(name = "sold_at", nullable = false, updatable = false) private Instant soldAt;
    @Column(name = "customer_name", length = 140) private String customerName;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal total;
    @OneToMany(mappedBy = "sale", cascade = CascadeType.ALL, orphanRemoval = true) private List<SaleItem> items = new ArrayList<>();
    @PrePersist void created() { if (soldAt == null) soldAt = Instant.now(); }
    public void addItem(SaleItem item) { items.add(item); item.setSale(this); }
    public Long getId() { return id; } public UserAccount getSeller() { return seller; } public void setSeller(UserAccount seller) { this.seller = seller; }
    public Instant getSoldAt() { return soldAt; } public String getCustomerName() { return customerName; } public void setCustomerName(String name) { this.customerName = name; }
    public BigDecimal getTotal() { return total; } public void setTotal(BigDecimal total) { this.total = total; } public List<SaleItem> getItems() { return items; }
}
