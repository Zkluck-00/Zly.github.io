package com.zly.product;

import com.zly.business.BusinessService;
import com.zly.user.UserAccount;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.List;
import static com.zly.business.BusinessRules.*;

@Service
public class ProductService {
    private final ProductRepository products; private final BusinessService business;
    public ProductService(ProductRepository products,BusinessService business) { this.products=products;this.business=business; }
    public List<ProductDtos.View> list(String query, boolean all,UserAccount u) { return products.search(query==null?"":query.trim(),all).stream().map(p->ProductDtos.View.from(p,business.admin(u)||business.warehouse(u))).toList(); }
    public String suggestSku() { for(int i=0;i<10000;i++){String sku="SKU-%03d".formatted(products.nextSkuSequence());if(!products.existsBySkuIgnoreCase(sku))return sku;}throw conflict("No se pudo sugerir un SKU libre."); }
    @Transactional public ProductDtos.View create(ProductDtos.Request r,UserAccount u) {
        Product p=new Product();apply(p,r,true,u);if(products.existsBySkuIgnoreCase(p.getSku()))throw conflict("Ese SKU ya está registrado.");
        if(p.getBarcode()!=null&&products.existsByBarcode(p.getBarcode()))throw conflict("Ese código de barras ya está registrado.");
        business.ensureCategory(p.getCategory());products.saveAndFlush(p);business.inventory(u,p,"INITIAL",BigDecimal.ZERO,p.getStock(),null,"Alta de producto");business.audit(u,"CREATE","PRODUCT",p.getId(),p.getSku());return ProductDtos.View.from(p,business.admin(u)||business.warehouse(u));
    }
    @Transactional public ProductDtos.View update(Long id,ProductDtos.Request r,UserAccount u) {
        business.ensureCategory(r.category().trim());Product p=business.lockProduct(id);
        if(!p.getSku().equalsIgnoreCase(r.sku().trim())&&products.existsBySkuIgnoreCase(r.sku().trim()))throw conflict("Ese SKU ya está registrado.");
        if(clean(r.barcode())!=null&&products.existsByBarcodeAndIdNot(clean(r.barcode()),id))throw conflict("Ese código de barras ya está registrado.");
        // Never overwrite stock from a stale product form.
        BigDecimal oldPrice=p.getPrice();apply(p,r,false,u);products.flush();business.audit(u,"UPDATE","PRODUCT",id,"Precio: "+oldPrice+" -> "+p.getPrice());return ProductDtos.View.from(p,true);
    }
    @Transactional public void deactivate(Long id,UserAccount u) {Product p=business.lockProduct(id);p.setActive(false);business.audit(u,"DEACTIVATE","PRODUCT",id,p.getSku());}
    @Transactional public ProductDtos.View activate(Long id,UserAccount u){Product p=business.lockProduct(id);p.setActive(true);business.audit(u,"ACTIVATE","PRODUCT",id,p.getSku());return ProductDtos.View.from(p,true);}
    private void apply(Product p,ProductDtos.Request r,boolean creating,UserAccount u){
        String unit=clean(r.unit())==null?"Unidad":r.unit().trim();if(!creating&&!p.getUnit().equals(unit))throw bad("La unidad de medida no se puede cambiar. Crea otro producto para una unidad distinta.");
        p.setSku(r.sku().trim().toUpperCase(java.util.Locale.ROOT));p.setName(r.name().trim());p.setCategory(r.category().trim());p.setDescription(r.description()==null?"":r.description().trim());p.setPrice(amount(r.price(),false));p.setUnit(unit);
        if(creating){p.setStock(quantity(r.stock(),unit,true));p.setActive(true);}
        p.setBrand(clean(r.brand()));p.setCostPrice(r.costPrice()==null?null:amount(r.costPrice(),true));p.setMinimumStock(quantity(r.minimumStock(),unit,true));p.setBarcode(clean(r.barcode()));p.setSupplierName(clean(r.supplierName()));
        if((r.wholesalePrice()==null)!=(r.wholesaleMinQty()==null))throw bad("Completa el precio y cantidad mínima mayorista.");
        if(r.wholesalePrice()!=null&&r.wholesalePrice().compareTo(p.getPrice())>0)throw bad("El precio mayorista no puede superar el precio normal.");
        if(r.wholesalePrice()!=null&&!business.admin(u))throw denied();
        p.setWholesalePrice(r.wholesalePrice()==null?null:amount(r.wholesalePrice(),false));p.setWholesaleMinQty(r.wholesaleMinQty()==null?null:quantity(r.wholesaleMinQty(),unit,false));
    }
}
