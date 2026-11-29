package com.zly.sale;

import com.zly.product.ProductRepository;
import com.zly.user.UserAccount;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;

@RestController @RequestMapping("/api/dashboard")
public class DashboardController {
    private final ProductRepository products; private final SaleRepository sales;
    public DashboardController(ProductRepository products, SaleRepository sales) { this.products = products; this.sales = sales; }
    @GetMapping public SaleDtos.Dashboard summary(@AuthenticationPrincipal UserAccount user) {
        Long sellerId = "ADMIN".equals(user.getRole()) ? null : user.getId();
        return new SaleDtos.Dashboard(products.countByActiveTrue(), products.countByActiveTrueAndStockLessThanEqual(5), sales.salesCount(sellerId), sales.revenue(sellerId).setScale(2));
    }
}
