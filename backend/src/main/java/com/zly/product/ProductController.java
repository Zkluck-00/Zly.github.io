package com.zly.product;

import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import com.zly.user.UserAccount;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/products")
public class ProductController {
    private final ProductService service;
    public ProductController(ProductService service) { this.service = service; }
    @GetMapping("/next-sku") @PreAuthorize("hasAnyRole('ADMIN','SELLER','WAREHOUSE')") public java.util.Map<String,String> suggestSku() { return java.util.Map.of("sku", service.suggestSku()); }
    @GetMapping public List<ProductDtos.View> list(@AuthenticationPrincipal UserAccount user, @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "false") boolean all) { return service.list(q, all && ("ADMIN".equals(user.getRole())||"WAREHOUSE".equals(user.getRole())),user); }
    @PostMapping @PreAuthorize("hasAnyRole('ADMIN','SELLER','WAREHOUSE')") public ProductDtos.View create(@Valid @RequestBody ProductDtos.Request request,@AuthenticationPrincipal UserAccount user) { return service.create(request,user); }
    @PutMapping("/{id}") @PreAuthorize("hasRole('ADMIN')") public ProductDtos.View update(@PathVariable Long id, @Valid @RequestBody ProductDtos.Request request,@AuthenticationPrincipal UserAccount user) { return service.update(id, request,user); }
    @DeleteMapping("/{id}") @PreAuthorize("hasRole('ADMIN')") public void deactivate(@PathVariable Long id,@AuthenticationPrincipal UserAccount user) { service.deactivate(id,user); }
    @PatchMapping("/{id}/activate") @PreAuthorize("hasRole('ADMIN')") public ProductDtos.View activate(@PathVariable Long id,@AuthenticationPrincipal UserAccount user){return service.activate(id,user);}
}
