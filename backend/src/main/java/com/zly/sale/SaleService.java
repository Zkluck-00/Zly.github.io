package com.zly.sale;
import com.zly.business.BusinessService;
import com.zly.product.*;
import com.zly.user.UserAccount;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.PageRequest;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import static com.zly.business.BusinessRules.*;

@Service
public class SaleService {
    private final SaleRepository sales; private final BusinessService business;
    public SaleService(SaleRepository sales,BusinessService business){this.sales=sales;this.business=business;}
    private String hash(SaleDtos.CreateRequest r){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(r.toString().getBytes(StandardCharsets.UTF_8)));}catch(java.security.NoSuchAlgorithmException e){throw new IllegalStateException(e);}}
    @Transactional public SaleDtos.View create(SaleDtos.CreateRequest request,UserAccount seller){
        String type=request.customerDocumentType()==null?null:request.customerDocumentType().name(),number=clean(request.customerDocumentNumber());document(type,number);
        String key=clean(request.requestKey()),hash=hash(request);business.lockActor(seller);
        if(key!=null){var prior=sales.findBySeller_IdAndRequestKey(seller.getId(),key);if(prior.isPresent()){if(!hash.equals(prior.get().getRequestHash()))throw conflict("La operación ya se registró con otros datos. Consulta el historial.");return SaleDtos.View.from(prior.get());}}
        Long cash=business.activeCash(seller);Map<Long,Map<String,Object>> quoteItems=new HashMap<>();Map<String,Object> quote=null;
        if(request.quoteId()!=null){quote=business.lockQuote(request.quoteId(),seller);@SuppressWarnings("unchecked") List<Map<String,Object>> rows=(List<Map<String,Object>>)quote.get("items");rows.forEach(l->quoteItems.put(id(l.get("product_id")),l));if(rows.size()!=request.items().size())throw bad("El carrito no coincide con la cotización.");if(!Objects.equals(type,quote.get("customer_document_type"))||!Objects.equals(number,quote.get("customer_document_number"))||!Objects.equals(clean(request.customerName()),quote.get("customer_name")))throw bad("Los datos del cliente deben coincidir con la cotización.");}
        Sale sale=new Sale();sale.setSeller(seller);sale.setCustomerName(clean(request.customerName()));sale.setCustomerDocumentType(request.customerDocumentType());sale.setCustomerDocumentNumber(number);sale.setCashSessionId(cash);sale.setQuoteId(request.quoteId());sale.setRequestKey(key);sale.setRequestHash(key==null?null:hash);sale.setPaymentConfirmed(true);
        List<SaleDtos.PaymentRequest> payments=normalizePayments(request);BigDecimal total=ZERO,limit=business.discountLimit(seller);Set<Long> seen=new HashSet<>();Map<Long,BigDecimal> before=new HashMap<>();
        for(var line:request.items().stream().sorted(Comparator.comparing(SaleDtos.ItemRequest::productId)).toList()){
            if(!seen.add(line.productId()))throw bad("Cada producto debe aparecer una sola vez.");Product p=business.lockProduct(line.productId());business.checkProduct(p,line.quantity());BigDecimal qty=quantity(line.quantity(),p.getUnit(),false);
            if(p.getStock().compareTo(qty)<0)throw conflict("Existencias insuficientes para: "+p.getName());before.put(p.getId(),p.getStock());p.setStock(p.getStock().subtract(qty));
            BigDecimal price=business.price(p,qty),discount,subtotal;
            if(quote!=null){var q=quoteItems.get(p.getId());if(q==null||qty.compareTo(decimal(q.get("quantity")))!=0)throw bad("El carrito no coincide con la cotización.");price=decimal(q.get("unit_price"));discount=decimal(q.get("discount"));subtotal=decimal(q.get("subtotal"));}
            else{business.checkDiscount(seller,line.discountPercent(),request.discountPercent(),limit);BigDecimal gross=money(price.multiply(qty));discount=lineDiscount(gross,line.discountPercent(),request.discountPercent());subtotal=amount(gross.subtract(discount),false);}
            SaleItem item=new SaleItem();item.setProduct(p);item.setProductName(p.getName());item.setQuantity(qty);item.setUnitPrice(price);item.setSubtotal(subtotal);item.setDiscount(discount);item.setCostSnapshot(p.getCostPrice());item.setUnitSnapshot(p.getUnit());sale.addItem(item);total=total.add(subtotal);
        }
        sale.setTotal(amount(total,false));if(payments.isEmpty())payments=List.of(new SaleDtos.PaymentRequest(request.paymentMethod(),sale.getTotal()));sale.setPaymentMethod(payments.get(0).paymentMethod());
        BigDecimal paid=payments.stream().map(SaleDtos.PaymentRequest::amount).reduce(ZERO,BigDecimal::add);if(paid.compareTo(total)!=0)throw bad("La suma de pagos debe coincidir con el total de la venta.");
        BigDecimal cashPaid=payments.stream().filter(p->p.paymentMethod()==PaymentMethod.CASH).map(SaleDtos.PaymentRequest::amount).reduce(ZERO,BigDecimal::add);BigDecimal received=request.cashReceived()==null?cashPaid:amount(request.cashReceived(),true);if(received.compareTo(cashPaid)<0||cashPaid.signum()==0&&received.signum()!=0)throw bad("El efectivo recibido no coincide con el pago en efectivo.");sale.setCashReceived(received);sale.setCashChange(received.subtract(cashPaid));
        for(var payment:payments){SalePayment p=new SalePayment();p.setPaymentMethod(payment.paymentMethod());p.setAmount(amount(payment.amount(),false));sale.addPayment(p);}
        sales.saveAndFlush(sale);for(var item:sale.getItems()){Product p=item.getProduct();business.inventory(seller,p,"SALE",before.get(p.getId()),p.getStock(),sale.getId(),"Venta registrada");}
        business.rememberCustomer(type,number,sale.getCustomerName());if(quote!=null)business.convertQuote(request.quoteId(),sale.getId(),seller);business.audit(seller,"CREATE","SALE",sale.getId(),"Venta confirmada: "+sale.getTotal());return SaleDtos.View.from(sale);
    }
    private List<SaleDtos.PaymentRequest> normalizePayments(SaleDtos.CreateRequest request){if(request.payments()!=null&&!request.payments().isEmpty()){if(request.payments().size()>6)throw bad("Se permiten hasta seis métodos de pago.");Set<PaymentMethod> methods=new HashSet<>();for(var payment:request.payments()){if(payment==null||payment.paymentMethod()==null||!methods.add(payment.paymentMethod()))throw bad("Cada método de pago debe ser único.");amount(payment.amount(),false);}return request.payments();}if(request.paymentMethod()==null)throw bad("Agrega al menos un método de pago.");return List.of();}
    @Transactional(readOnly=true) public List<SaleDtos.View> list(UserAccount u,int page){if(page<0||page>100000)throw bad("Página inválida.");var pageable=PageRequest.of(page,50);return (business.admin(u)?sales.findAllByOrderBySoldAtDescIdDesc(pageable):sales.findBySeller_IdOrderBySoldAtDescIdDesc(u.getId(),pageable)).stream().map(SaleDtos.View::from).toList();}
    @Transactional(readOnly=true) public SaleDtos.View detail(long id,UserAccount u){Sale s=sales.findById(id).orElseThrow(()->missing("Venta no encontrada."));if(!business.admin(u)&&!s.getSeller().getId().equals(u.getId()))throw denied();return SaleDtos.View.from(s);}
}
