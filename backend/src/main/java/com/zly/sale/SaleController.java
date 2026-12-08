package com.zly.sale;

import com.zly.user.UserAccount;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController @RequestMapping("/api/sales")
@org.springframework.security.access.prepost.PreAuthorize("hasAnyRole('ADMIN','SELLER')")
public class SaleController {
    private final SaleService sales;
    public SaleController(SaleService sales) { this.sales = sales; }
    @GetMapping public List<SaleDtos.View> list(@AuthenticationPrincipal UserAccount user,@RequestParam(defaultValue="0") int page) { return sales.list(user,page); }
    @GetMapping("/{id}") public SaleDtos.View detail(@PathVariable long id,@AuthenticationPrincipal UserAccount user){return sales.detail(id,user);}
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public SaleDtos.View create(@Valid @RequestBody SaleDtos.CreateRequest request, @AuthenticationPrincipal UserAccount user) { return sales.create(request, user); }
}
