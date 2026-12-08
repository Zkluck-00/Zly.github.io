package com.zly.business;

import com.zly.user.UserAccount;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.*;
import static com.zly.business.BusinessDtos.*;

@RestController @RequestMapping("/api/business")
public class BusinessController {
    private final BusinessService b;private final ReportService reports;
    public BusinessController(BusinessService b,ReportService reports){this.b=b;this.reports=reports;}
    @GetMapping("/settings") public Map<String,Object> settings(){return b.settings();}
    @PutMapping("/settings") @PreAuthorize("hasRole('ADMIN')") public Map<String,Object> settings(@RequestBody Settings r,@AuthenticationPrincipal UserAccount u){return b.updateSettings(r,u);}
    @GetMapping("/cash/current") @PreAuthorize("hasAnyRole('ADMIN','SELLER')") public Map<String,Object> current(@AuthenticationPrincipal UserAccount u){return b.cashCurrent(u);}
    @PostMapping("/cash/open") @PreAuthorize("hasAnyRole('ADMIN','SELLER')") public Map<String,Object> open(@RequestBody OpenCash r,@AuthenticationPrincipal UserAccount u){return b.openCash(r,u);}
    @PostMapping("/cash/movements") @PreAuthorize("hasAnyRole('ADMIN','SELLER')") public Map<String,Object> move(@RequestBody CashMove r,@AuthenticationPrincipal UserAccount u){return b.moveCash(r,u);}
    @GetMapping("/cash") @PreAuthorize("hasAnyRole('ADMIN','SELLER')") public List<Map<String,Object>> cash(@AuthenticationPrincipal UserAccount u,@RequestParam(defaultValue="0") int page){return b.cashHistory(u,page);}
    @GetMapping("/cash/{id}") @PreAuthorize("hasAnyRole('ADMIN','SELLER')") public Map<String,Object> cashDetail(@PathVariable long id,@AuthenticationPrincipal UserAccount u){return b.cashDetail(id,u);}
    @PostMapping("/cash/{id}/close") @PreAuthorize("hasAnyRole('ADMIN','SELLER')") public Map<String,Object> close(@PathVariable long id,@RequestBody CloseCash r,@AuthenticationPrincipal UserAccount u){return b.closeCash(id,r,u);}
    @GetMapping("/inventory") @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE')") public List<Map<String,Object>> kardex(@RequestParam(required=false) Long productId,@RequestParam(defaultValue="0") int page){return b.kardex(productId,page);}
    @PostMapping("/inventory/adjust") @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE')") public Map<String,Object> adjust(@RequestBody Adjustment r,@AuthenticationPrincipal UserAccount u){return b.adjust(r,u);}
    @GetMapping("/categories") public List<Map<String,Object>> categories(){return b.categories();}
    @PostMapping("/categories") @PreAuthorize("hasRole('ADMIN')") public Map<String,Object> category(@RequestBody Category r,@AuthenticationPrincipal UserAccount u){return b.addCategory(r,u);}
    @PutMapping("/categories/{id}") @PreAuthorize("hasRole('ADMIN')") public Map<String,Object> rename(@PathVariable long id,@RequestBody Category r,@AuthenticationPrincipal UserAccount u){return b.renameCategory(id,r,u);}
    @GetMapping("/customers") @PreAuthorize("hasAnyRole('ADMIN','SELLER')") public List<Map<String,Object>> customers(@RequestParam(defaultValue="") String q,@RequestParam(defaultValue="0") int page){return b.customers(q,page);}
    @GetMapping("/customers/lookup") @PreAuthorize("hasAnyRole('ADMIN','SELLER')") public Map<String,Object> lookup(@RequestParam String type,@RequestParam String number){return b.customerLookup(type,number);}
    @PostMapping("/customers") @PreAuthorize("hasAnyRole('ADMIN','SELLER')") public Map<String,Object> customer(@RequestBody Customer r,@AuthenticationPrincipal UserAccount u){return b.saveCustomer(null,r,u);}
    @PutMapping("/customers/{id}") @PreAuthorize("hasAnyRole('ADMIN','SELLER')") public Map<String,Object> customer(@PathVariable long id,@RequestBody Customer r,@AuthenticationPrincipal UserAccount u){return b.saveCustomer(id,r,u);}
    @GetMapping("/customers/{id}") @PreAuthorize("hasAnyRole('ADMIN','SELLER')") public Map<String,Object> customerHistory(@PathVariable long id,@AuthenticationPrincipal UserAccount u,@RequestParam(defaultValue="0") int page){return b.customerHistory(id,u,page);}
    @GetMapping("/suppliers") @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE')") public List<Map<String,Object>> suppliers(@RequestParam(defaultValue="") String q,@RequestParam(defaultValue="0") int page){return b.suppliers(q,page);}
    @PostMapping("/suppliers") @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE')") public Map<String,Object> supplier(@RequestBody Supplier r,@AuthenticationPrincipal UserAccount u){return b.saveSupplier(null,r,u);}
    @PutMapping("/suppliers/{id}") @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE')") public Map<String,Object> supplier(@PathVariable long id,@RequestBody Supplier r,@AuthenticationPrincipal UserAccount u){return b.saveSupplier(id,r,u);}
    @GetMapping("/purchases") @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE')") public List<Map<String,Object>> purchases(@RequestParam(defaultValue="0") int page){return b.purchases(page);}
    @GetMapping("/purchases/{id}") @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE')") public Map<String,Object> purchase(@PathVariable long id){return b.purchaseDetail(id);}
    @PostMapping("/purchases") @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE')") public Map<String,Object> purchase(@RequestBody Purchase r,@AuthenticationPrincipal UserAccount u){return b.createPurchase(r,u);}
    @PostMapping("/purchases/{id}/state") @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE')") public Map<String,Object> purchaseState(@PathVariable long id,@RequestBody State r,@AuthenticationPrincipal UserAccount u){return b.purchaseState(id,r,u);}
    @GetMapping("/quotes") @PreAuthorize("hasAnyRole('ADMIN','SELLER')") public List<Map<String,Object>> quotes(@AuthenticationPrincipal UserAccount u,@RequestParam(defaultValue="0") int page){return b.quotes(u,page);}
    @GetMapping("/quotes/{id}") @PreAuthorize("hasAnyRole('ADMIN','SELLER')") public Map<String,Object> quote(@PathVariable long id,@AuthenticationPrincipal UserAccount u){return b.quoteDetail(id,u);}
    @PostMapping("/quotes") @PreAuthorize("hasAnyRole('ADMIN','SELLER')") public Map<String,Object> quote(@RequestBody Quote r,@AuthenticationPrincipal UserAccount u){return b.createQuote(r,u);}
    @PostMapping("/quotes/{id}/state") @PreAuthorize("hasAnyRole('ADMIN','SELLER')") public Map<String,Object> quoteState(@PathVariable long id,@RequestBody State r,@AuthenticationPrincipal UserAccount u){return b.quoteState(id,r,u);}
    @GetMapping("/returns") @PreAuthorize("hasRole('ADMIN')") public List<Map<String,Object>> returns(@RequestParam(defaultValue="0") int page){return b.returns(page);}
    @GetMapping("/returns/sale/{id}") @PreAuthorize("hasRole('ADMIN')") public Map<String,Object> returnable(@PathVariable long id){return b.returnable(id);}
    @PostMapping("/returns/sale/{id}") @PreAuthorize("hasRole('ADMIN')") public Map<String,Object> refund(@PathVariable long id,@RequestBody ReturnRequest r,@AuthenticationPrincipal UserAccount u){return b.createReturn(id,r,u);}
    @GetMapping("/returns/{id}") @PreAuthorize("hasRole('ADMIN')") public Map<String,Object> returnDetail(@PathVariable long id){return b.returnDetail(id);}
    @GetMapping("/reports") @PreAuthorize("hasAnyRole('ADMIN','SELLER')") public Map<String,Object> reports(@RequestParam(required=false) @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE) LocalDate from,@RequestParam(required=false) @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE) LocalDate to,@AuthenticationPrincipal UserAccount u){return reports.report(from,to,u);}
    @GetMapping("/audit") @PreAuthorize("hasRole('ADMIN')") public List<Map<String,Object>> audit(@RequestParam(defaultValue="0") int page){return b.auditList(page);}
}
