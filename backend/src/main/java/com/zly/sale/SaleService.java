package com.zly.sale;

import com.zly.common.ApiException;
import com.zly.product.*;
import com.zly.user.UserAccount;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@Service
public class SaleService {
    private final SaleRepository sales; private final ProductRepository products;
    public SaleService(SaleRepository sales, ProductRepository products) { this.sales = sales; this.products = products; }
    @Transactional public SaleDtos.View create(SaleDtos.CreateRequest request, UserAccount seller) {
        validateCustomerDocument(request);
        Set<Long> seen = new HashSet<>(); Sale sale = new Sale(); sale.setSeller(seller);
        sale.setCustomerName(request.customerName() == null || request.customerName().isBlank() ? null : request.customerName().trim());
        sale.setCustomerDocumentType(request.customerDocumentType());
        sale.setCustomerDocumentNumber(request.customerDocumentNumber() == null || request.customerDocumentNumber().isBlank() ? null : request.customerDocumentNumber().trim());
        List<SaleDtos.PaymentRequest> payments = normalizePayments(request);
        sale.setPaymentMethod(payments.isEmpty() ? request.paymentMethod() : payments.get(0).paymentMethod()); sale.setPaymentConfirmed(true);
        BigDecimal total = BigDecimal.ZERO;
        for (SaleDtos.ItemRequest line : request.items().stream().sorted(Comparator.comparing(SaleDtos.ItemRequest::productId)).toList()) {
            if (!seen.add(line.productId())) throw new ApiException(HttpStatus.BAD_REQUEST, "DUPLICATE_PRODUCT", "Cada producto debe aparecer una sola vez en la venta.");
            Product p = products.findLockedById(line.productId()).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "PRODUCT_NOT_FOUND", "No se encontró uno de los productos."));
            if (!p.isActive()) throw new ApiException(HttpStatus.CONFLICT, "PRODUCT_INACTIVE", "Uno de los productos ya no está disponible.");
            if (p.getStock() < line.quantity()) throw new ApiException(HttpStatus.CONFLICT, "INSUFFICIENT_STOCK", "Existencias insuficientes para: " + p.getName());
            p.setStock(p.getStock() - line.quantity());
            BigDecimal subtotal = p.getPrice().multiply(BigDecimal.valueOf(line.quantity())).setScale(2, RoundingMode.HALF_UP);
            SaleItem item = new SaleItem(); item.setProduct(p); item.setProductName(p.getName()); item.setQuantity(line.quantity()); item.setUnitPrice(p.getPrice()); item.setSubtotal(subtotal); sale.addItem(item);
            total = total.add(subtotal);
        }
        sale.setTotal(total.setScale(2, RoundingMode.HALF_UP));
        if (payments.isEmpty()) payments = List.of(new SaleDtos.PaymentRequest(request.paymentMethod(), sale.getTotal()));
        BigDecimal paymentsTotal = payments.stream().map(SaleDtos.PaymentRequest::amount).reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP);
        if (paymentsTotal.compareTo(sale.getTotal()) != 0)
            throw new ApiException(HttpStatus.BAD_REQUEST, "PAYMENT_TOTAL_MISMATCH", "La suma de los pagos debe coincidir con el total de la venta.");
        for (SaleDtos.PaymentRequest payment : payments) {
            SalePayment salePayment = new SalePayment();
            salePayment.setPaymentMethod(payment.paymentMethod());
            salePayment.setAmount(payment.amount().setScale(2, RoundingMode.UNNECESSARY));
            sale.addPayment(salePayment);
        }
        return SaleDtos.View.from(sales.save(sale));
    }
    private List<SaleDtos.PaymentRequest> normalizePayments(SaleDtos.CreateRequest request) {
        if (request.payments() != null && !request.payments().isEmpty()) {
            if (request.payments().size() > 6) throw new ApiException(HttpStatus.BAD_REQUEST, "TOO_MANY_PAYMENTS", "Se permiten hasta seis métodos de pago por venta.");
            Set<PaymentMethod> methods = new HashSet<>();
            for (SaleDtos.PaymentRequest payment : request.payments()) {
                if (payment == null || payment.paymentMethod() == null || payment.amount() == null || payment.amount().signum() <= 0 || payment.amount().scale() > 2)
                    throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PAYMENT", "Cada método debe tener un importe positivo con máximo dos decimales.");
                if (!methods.add(payment.paymentMethod())) throw new ApiException(HttpStatus.BAD_REQUEST, "DUPLICATE_PAYMENT_METHOD", "Cada método de pago debe aparecer una sola vez.");
            }
            return request.payments();
        }
        // Backward compatibility for clients that still send one payment method.
        if (request.paymentMethod() == null) throw new ApiException(HttpStatus.BAD_REQUEST, "PAYMENT_REQUIRED", "Agrega al menos un método de pago.");
        return List.of();
    }
    private void validateCustomerDocument(SaleDtos.CreateRequest request) {
        String number = request.customerDocumentNumber() == null ? "" : request.customerDocumentNumber().trim();
        if (request.customerDocumentType() == null && !number.isBlank()) throw new ApiException(HttpStatus.BAD_REQUEST, "DOCUMENT_TYPE_REQUIRED", "Selecciona DNI o RUC para el número de documento.");
        if (request.customerDocumentType() == null) return;
        int requiredLength = request.customerDocumentType() == CustomerDocumentType.DNI ? 8 : 11;
        if (!number.matches("\\d{" + requiredLength + "}")) throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_CUSTOMER_DOCUMENT", "El " + request.customerDocumentType() + " debe tener " + requiredLength + " dígitos.");
    }
    @Transactional(readOnly = true) public List<SaleDtos.View> list(UserAccount current) {
        List<Sale> list = "ADMIN".equals(current.getRole()) ? sales.findAllByOrderBySoldAtDesc() : sales.findBySeller_IdOrderBySoldAtDesc(current.getId());
        return list.stream().map(SaleDtos.View::from).toList();
    }
}
