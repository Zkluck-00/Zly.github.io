package com.zly.sale;

import com.zly.product.ProductRepository;
import com.zly.user.UserAccount;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.time.*;

@RestController @RequestMapping("/api/dashboard")
@org.springframework.security.access.prepost.PreAuthorize("hasAnyRole('ADMIN','SELLER')")
public class DashboardController {
    private final ProductRepository products; private final SaleRepository sales;
    public DashboardController(ProductRepository products, SaleRepository sales) { this.products = products; this.sales = sales; }
    @GetMapping public SaleDtos.Dashboard summary(@AuthenticationPrincipal UserAccount user) {
        Long sellerId = "ADMIN".equals(user.getRole()) ? null : user.getId();
        ZoneId zone = ZoneId.of("America/Lima"); LocalDate today = LocalDate.now(zone);
        Instant dayStart = today.atStartOfDay(zone).toInstant(); Instant dayEnd = today.plusDays(1).atStartOfDay(zone).toInstant();
        Instant monthStart = today.withDayOfMonth(1).atStartOfDay(zone).toInstant();
        long todayCount = sales.salesCountBetween(sellerId, dayStart, dayEnd);
        BigDecimal todayRevenue = sales.revenueBetween(sellerId, dayStart, dayEnd).setScale(2);
        BigDecimal avg = todayCount == 0 ? BigDecimal.ZERO.setScale(2) : todayRevenue.divide(BigDecimal.valueOf(todayCount), 2, java.math.RoundingMode.HALF_UP);
        return new SaleDtos.Dashboard(products.countByActiveTrue(), products.countLowStock(), sales.salesCount(sellerId), sales.revenue(sellerId).setScale(2),
                todayCount, todayRevenue, sales.salesCountBetween(sellerId, monthStart, dayEnd), sales.revenueBetween(sellerId, monthStart, dayEnd).setScale(2), avg);
    }
}
