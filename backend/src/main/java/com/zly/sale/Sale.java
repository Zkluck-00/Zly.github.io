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
    @Enumerated(EnumType.STRING) @Column(name = "customer_document_type", length = 10) private CustomerDocumentType customerDocumentType;
    @Column(name = "customer_document_number", length = 20) private String customerDocumentNumber;
    @Enumerated(EnumType.STRING) @Column(name = "payment_method", nullable = false, length = 30) private PaymentMethod paymentMethod;
    @Column(name = "payment_confirmed", nullable = false) private boolean paymentConfirmed = true;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal total;
    @Column(name="cash_session_id") private Long cashSessionId;
    @Column(name="quote_id") private Long quoteId;
    @Column(name="request_key",length=80) private String requestKey;
    @Column(name="request_hash",length=64) private String requestHash;
    @Column(name="refunded_total",nullable=false,precision=12,scale=2) private BigDecimal refundedTotal=BigDecimal.ZERO;
    @Column(name="cash_received",precision=12,scale=2) private BigDecimal cashReceived;
    @Column(name="cash_change",precision=12,scale=2) private BigDecimal cashChange;
    @OneToMany(mappedBy = "sale", cascade = CascadeType.ALL, orphanRemoval = true) private List<SaleItem> items = new ArrayList<>();
    @OneToMany(mappedBy = "sale", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC") private List<SalePayment> payments = new ArrayList<>();
    @PrePersist void created() { if (soldAt == null) soldAt = Instant.now(); }
    public void addItem(SaleItem item) { items.add(item); item.setSale(this); }
    public void addPayment(SalePayment payment) { payments.add(payment); payment.setSale(this); }
    public Long getId() { return id; } public UserAccount getSeller() { return seller; } public void setSeller(UserAccount seller) { this.seller = seller; }
    public Instant getSoldAt() { return soldAt; } public String getCustomerName() { return customerName; } public void setCustomerName(String name) { this.customerName = name; }
    public CustomerDocumentType getCustomerDocumentType() { return customerDocumentType; } public void setCustomerDocumentType(CustomerDocumentType type) { this.customerDocumentType = type; }
    public String getCustomerDocumentNumber() { return customerDocumentNumber; } public void setCustomerDocumentNumber(String number) { this.customerDocumentNumber = number; }
    public PaymentMethod getPaymentMethod() { return paymentMethod; } public void setPaymentMethod(PaymentMethod method) { this.paymentMethod = method; }
    public boolean isPaymentConfirmed() { return paymentConfirmed; } public void setPaymentConfirmed(boolean confirmed) { this.paymentConfirmed = confirmed; }
    public BigDecimal getTotal() { return total; } public void setTotal(BigDecimal total) { this.total = total; } public List<SaleItem> getItems() { return items; }
    public List<SalePayment> getPayments() { return payments; }
    public Long getCashSessionId(){return cashSessionId;} public void setCashSessionId(Long value){cashSessionId=value;}
    public Long getQuoteId(){return quoteId;} public void setQuoteId(Long value){quoteId=value;}
    public String getRequestKey(){return requestKey;} public void setRequestKey(String value){requestKey=value;}
    public String getRequestHash(){return requestHash;} public void setRequestHash(String value){requestHash=value;}
    public BigDecimal getRefundedTotal(){return refundedTotal;}
    public BigDecimal getCashReceived(){return cashReceived;} public void setCashReceived(BigDecimal value){cashReceived=value;}
    public BigDecimal getCashChange(){return cashChange;} public void setCashChange(BigDecimal value){cashChange=value;}
}
