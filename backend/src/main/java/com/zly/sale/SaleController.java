package com.zly.sale;

import com.zly.user.UserAccount;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController @RequestMapping("/api/sales")
public class SaleController {
    private final SaleService sales;
    public SaleController(SaleService sales) { this.sales = sales; }
    @GetMapping public List<SaleDtos.View> list(@AuthenticationPrincipal UserAccount user) { return sales.list(user); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public SaleDtos.View create(@Valid @RequestBody SaleDtos.CreateRequest request, @AuthenticationPrincipal UserAccount user) { return sales.create(request, user); }
}
