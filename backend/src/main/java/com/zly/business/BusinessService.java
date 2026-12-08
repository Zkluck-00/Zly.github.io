package com.zly.business;

import com.zly.product.*;
import com.zly.user.UserAccount;
import com.zly.sale.PaymentMethod;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.*;
import java.time.*;
import java.sql.Timestamp;
import java.util.*;
import static com.zly.business.BusinessRules.*;
import static com.zly.business.BusinessDtos.*;

@Service
public class BusinessService {
    private final JdbcTemplate db;
    private final ProductRepository products;
    public BusinessService(JdbcTemplate db, ProductRepository products) { this.db=db; this.products=products; }
    public boolean admin(UserAccount u) { return "ADMIN".equals(u.getRole()); }
    public boolean warehouse(UserAccount u) { return "WAREHOUSE".equals(u.getRole()); }
    public Map<String,Object> one(String sql,Object... args) {
        List<Map<String,Object>> rows=db.queryForList(sql,args); if(rows.isEmpty())throw missing("No se encontró el registro."); return rows.get(0);
    }
    private Map<String,Object> maybe(String sql,Object... args) { return db.queryForList(sql,args).stream().findFirst().orElse(null); }
    private long insert(String sql,Object... args) { return Objects.requireNonNull(db.queryForObject(sql,Long.class,args)); }
    public void audit(UserAccount u,String action,String entity,Long entityId,String detail) { db.update("insert into zly_audit(user_id,action,entity,entity_id,detail) values(?,?,?,?,?)",u.getId(),action,entity,entityId,optional(detail,500)); }
    public void lockActor(UserAccount u){var row=one("select id,role,enabled,token_version from users where id=? for update",u.getId());if(!Boolean.TRUE.equals(row.get("enabled"))||!u.getRole().equals(row.get("role"))||((Number)row.get("token_version")).intValue()!=u.getTokenVersion())throw denied();}
    public void lockUser(long userId) { one("select id from users where id=? for update",userId); }
    public Map<String,Object> settings() { return one("select * from zly_settings where id=1"); }
    @Transactional public Map<String,Object> updateSettings(Settings s,UserAccount u) {
        String ruc=clean(s.ruc()); if(ruc!=null)document("RUC",ruc);
        String logo=optional(s.logoPath(),500); if(logo!=null&&!(logo.startsWith("https://")||logo.startsWith("/")&&!logo.startsWith("//")))throw bad("El logo debe ser una URL HTTPS o ruta local.");
        if(s.requireCash()==null||s.sellerDiscountLimit()==null)throw bad("Completa las opciones de caja y descuentos.");
        db.update("update zly_settings set business_name=?,legal_name=?,ruc=?,address=?,phone=?,email=?,logo_path=?,seller_discount_limit=?,require_cash=? where id=1",optional(s.businessName(),140),optional(s.legalName(),140),ruc,optional(s.address(),200),optional(s.phone(),40),email(s.email()),logo,pct(s.sellerDiscountLimit()),s.requireCash());
        audit(u,"UPDATE","SETTINGS",1L,"Configuración comercial actualizada");return settings();
    }
    private String email(String value){String v=optional(value,180);if(v!=null&&!v.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+"))throw bad("Correo electrónico inválido.");return v;}
    public BigDecimal discountLimit(UserAccount u) { return admin(u)?new BigDecimal("99"):decimal(settings().get("seller_discount_limit")); }
    public void checkDiscount(UserAccount u,BigDecimal line,BigDecimal general,BigDecimal limit) { if(effectiveDiscount(line,general).compareTo(limit)>0)throw bad("El descuento supera el límite autorizado de "+limit+"%."); }
    public BigDecimal price(Product p,BigDecimal qty) { return p.getWholesalePrice()!=null&&p.getWholesaleMinQty()!=null&&qty.compareTo(p.getWholesaleMinQty())>=0?p.getWholesalePrice():p.getPrice(); }
    public void checkProduct(Product p,BigDecimal qty) { if(!p.isActive())throw conflict("Producto inactivo: "+p.getName()); quantity(qty,p.getUnit(),false); }
    public Product lockProduct(long productId) { return products.findLockedById(productId).orElseThrow(()->missing("Producto no encontrado.")); }
    public void inventory(UserAccount u,Product p,String kind,BigDecimal before,BigDecimal after,Long ref,String reason) {
        db.update("insert into zly_inventory(product_id,user_id,kind,quantity,stock_before,stock_after,reference_id,reason) values(?,?,?,?,?,?,?,?)",p.getId(),u.getId(),kind,after.subtract(before),before,after,ref,reason);
    }
    public Long activeCash(UserAccount u) {
        Map<String,Object> row=maybe("select id from zly_cash_sessions where user_id=? and closed_at is null for update",u.getId());
        if(row==null&&Boolean.TRUE.equals(settings().get("require_cash")))throw conflict("Debes abrir una caja antes de registrar esta operación.");
        return row==null?null:id(row.get("id"));
    }
    @Transactional(readOnly=true) public Map<String,Object> cashCurrent(UserAccount u) {
        Map<String,Object> row=maybe("select id from zly_cash_sessions where user_id=? and closed_at is null",u.getId());return row==null?Map.of():cashDetail(id(row.get("id")),u);
    }
    @Transactional public Map<String,Object> openCash(OpenCash r,UserAccount u) {
        lockActor(u); if(maybe("select id from zly_cash_sessions where user_id=? and closed_at is null",u.getId())!=null)throw conflict("Ya tienes una caja abierta.");
        long cash=insert("insert into zly_cash_sessions(user_id,opening_amount,opening_note) values(?,?,?) returning id",u.getId(),amount(r.amount(),true),optional(r.note(),500));
        audit(u,"OPEN","CASH",cash,"Apertura de caja");return cashDetail(cash,u);
    }
    public Map<String,Object> cashDetail(long cash,UserAccount u) {
        Map<String,Object> row=one("select c.*,u.name as seller_name,cl.name as closed_by_name from zly_cash_sessions c join users u on u.id=c.user_id left join users cl on cl.id=c.closed_by where c.id=?",cash);
        if(!admin(u)&&id(row.get("user_id"))!=u.getId())throw denied();
        List<Map<String,Object>> paymentRows=db.queryForList("""
          select method,coalesce(sum(sales),0) sales,coalesce(sum(refunds),0) refunds,coalesce(sum(sales-refunds),0) net from (
           select sp.payment_method method,sp.amount sales,0::numeric refunds from sale_payments sp join sales s on s.id=sp.sale_id where s.cash_session_id=?
           union all select rp.payment_method,0::numeric,rp.amount from zly_return_payments rp join zly_returns r on r.id=rp.return_id where r.cash_session_id=?
          ) x group by method order by method
          """,cash,cash);
        List<Map<String,Object>> moves=db.queryForList("select m.*,u.name as user_name from zly_cash_movements m join users u on u.id=m.user_id where session_id=? order by m.id desc",cash);
        BigDecimal income=ZERO,out=ZERO;for(var m:moves){if("IN".equals(m.get("kind")))income=income.add(decimal(m.get("amount")));else out=out.add(decimal(m.get("amount")));}
        BigDecimal netCash=paymentRows.stream().filter(p->"CASH".equals(p.get("method"))).map(p->decimal(p.get("net"))).reduce(ZERO,BigDecimal::add);
        BigDecimal expected=decimal(row.get("opening_amount")).add(netCash).add(income).subtract(out);
        if(row.get("closed_at")!=null)expected=decimal(row.get("expected_amount"));
        row.put("expected",money(expected));row.put("income",income);row.put("outgoing",out);row.put("payments",paymentRows);row.put("movements",moves);
        row.put("difference",row.get("counted_amount")==null?null:decimal(row.get("counted_amount")).subtract(expected));return row;
    }
    @Transactional(readOnly=true) public List<Map<String,Object>> cashHistory(UserAccount u,int page) {
        return db.queryForList("select c.*,u.name seller_name,case when c.closed_at is null then null else c.counted_amount-c.expected_amount end difference from zly_cash_sessions c join users u on u.id=c.user_id where (? or c.user_id=?) order by c.id desc limit 50 offset ?",admin(u),u.getId(),offset(page));
    }
    @Transactional public Map<String,Object> moveCash(CashMove r,UserAccount u) {
        lockActor(u);Long cash=activeCash(u);if(cash==null)throw conflict("Abre una caja para registrar movimientos.");
        if(!Set.of("IN","OUT").contains(r.kind()==null?"":r.kind()))throw bad("Selecciona ingreso o egreso.");
        BigDecimal a=amount(r.amount(),false);String reason=required(r.reason(),500,"Motivo");
        if("OUT".equals(r.kind())&&a.compareTo(decimal(cashDetail(cash,u).get("expected")))>0)throw conflict("El egreso supera el efectivo disponible.");
        long movement=insert("insert into zly_cash_movements(session_id,user_id,kind,amount,reason) values(?,?,?,?,?) returning id",cash,u.getId(),r.kind(),a,reason);audit(u,r.kind(),"CASH_MOVEMENT",movement,reason);return cashDetail(cash,u);
    }
    @Transactional public Map<String,Object> closeCash(long cash,CloseCash r,UserAccount u) {
        Map<String,Object> owner=one("select user_id from zly_cash_sessions where id=?",cash);long ownerId=id(owner.get("user_id"));if(!admin(u)&&ownerId!=u.getId())throw denied();lockUser(ownerId);
        Map<String,Object> locked=one("select * from zly_cash_sessions where id=? for update",cash);if(locked.get("closed_at")!=null)throw conflict("La caja ya está cerrada.");
        BigDecimal counted=amount(r.counted(),true),expected=decimal(cashDetail(cash,u).get("expected"));String note=optional(r.note(),500);
        if(counted.compareTo(expected)!=0&&note==null)throw bad("Indica un motivo para la diferencia de caja.");
        db.update("update zly_cash_sessions set closed_at=now(),closed_by=?,counted_amount=?,expected_amount=?,closing_note=? where id=?",u.getId(),counted,expected,note,cash);audit(u,"CLOSE","CASH",cash,"Diferencia: "+counted.subtract(expected));return cashDetail(cash,u);
    }
    @Transactional(readOnly=true) public List<Map<String,Object>> kardex(Long productId,int page) {
        return db.queryForList("select i.*,p.sku,p.name product_name,p.unit_name,u.name user_name from zly_inventory i join products p on p.id=i.product_id left join users u on u.id=i.user_id where (cast(? as bigint) is null or i.product_id=?) order by i.id desc limit 100 offset ?",productId,productId,offset100(page));
    }
    @Transactional public Map<String,Object> adjust(Adjustment r,UserAccount u) {
        if(r.productId()==null||r.delta()==null||r.delta().signum()==0)throw bad("Selecciona producto y una cantidad distinta de cero.");
        Product p=lockProduct(r.productId());quantity(r.delta().abs(),p.getUnit(),false);BigDecimal before=p.getStock(),after=before.add(r.delta());quantity(after,p.getUnit(),true);String reason=required(r.reason(),500,"Motivo del ajuste");
        p.setStock(after);inventory(u,p,"ADJUSTMENT",before,after,null,reason);audit(u,"ADJUST","PRODUCT",p.getId(),reason);return Map.of("productId",p.getId(),"stock",after);
    }
    public List<Map<String,Object>> categories() { return db.queryForList("select * from zly_categories order by name"); }
    public void ensureCategory(String name) { db.update("insert into zly_categories(name) values(?) on conflict do nothing",name); }
    @Transactional public Map<String,Object> addCategory(Category r,UserAccount u) { String name=required(r.name(),80,"Categoría");ensureCategory(name);var row=one("select * from zly_categories where name=?",name);audit(u,"SAVE","CATEGORY",id(row.get("id")),name);return row; }
    @Transactional public Map<String,Object> renameCategory(long category,Category r,UserAccount u) { String name=required(r.name(),80,"Categoría");String old=one("select name from zly_categories where id=? for update",category).get("name").toString();db.update("update zly_categories set name=? where id=?",name,category);db.update("update products set category=? where category=?",name,old);audit(u,"UPDATE","CATEGORY",category,old+" -> "+name);return one("select * from zly_categories where id=?",category); }
    @Transactional(readOnly=true) public List<Map<String,Object>> customers(String q,int page) { String s="%"+(q==null?"":q.trim())+"%";return db.queryForList("select * from zly_customers where name ilike ? or document_number ilike ? order by name,id limit 50 offset ?",s,s,offset(page)); }
    public Map<String,Object> customerLookup(String type,String number) { document(type,number);var row=maybe("select * from zly_customers where document_type=? and document_number=?",type,number);return row==null?Map.of():row; }
    public void rememberCustomer(String type,String number,String name) { if(type!=null&&number!=null&&clean(name)!=null)db.update("insert into zly_customers(document_type,document_number,name) values(?,?,?) on conflict do nothing",type,number,name.trim()); }
    @Transactional public Map<String,Object> saveCustomer(Long customerId,Customer r,UserAccount u) {
        document(required(r.documentType(),10,"Tipo de documento"),r.documentNumber());String name=required(r.name(),140,"Nombre");String kind=r.kind()==null?"RETAIL":r.kind();if(!Set.of("RETAIL","WHOLESALE","FREQUENT").contains(kind))throw bad("Tipo de cliente inválido.");
        if(customerId==null)customerId=insert("insert into zly_customers(document_type,document_number,name,phone,email,address,kind) values(?,?,?,?,?,?,?) returning id",r.documentType(),r.documentNumber(),name,optional(r.phone(),40),email(r.email()),optional(r.address(),200),kind);
        else {var existing=one("select document_type,document_number from zly_customers where id=? for update",customerId);if(!r.documentType().equals(existing.get("document_type"))||!r.documentNumber().equals(existing.get("document_number")))throw bad("No se puede cambiar el documento de un cliente con historial. Registra el documento correcto por separado.");db.update("update zly_customers set name=?,phone=?,email=?,address=?,kind=? where id=?",name,optional(r.phone(),40),email(r.email()),optional(r.address(),200),kind,customerId);}
        audit(u,"SAVE","CUSTOMER",customerId,"Ficha comercial actualizada");return one("select * from zly_customers where id=?",customerId);
    }
    @Transactional(readOnly=true) public Map<String,Object> customerHistory(long customer,UserAccount u,int page) {
        Map<String,Object> row=one("select * from zly_customers where id=?",customer);Object type=row.get("document_type"),number=row.get("document_number");
        row.put("stats",one("select count(*) sales,coalesce(sum(total-refunded_total),0) total,max(sold_at) last_purchase from sales where customer_document_type=? and customer_document_number=? and (? or seller_id=?)",type,number,admin(u),u.getId()));
        row.put("sales",db.queryForList("select id,sold_at,total,refunded_total from sales where customer_document_type=? and customer_document_number=? and (? or seller_id=?) order by sold_at desc limit 50 offset ?",type,number,admin(u),u.getId(),offset(page)));return row;
    }
    public List<Map<String,Object>> suppliers(String q,int page) {String s="%"+(q==null?"":q.trim())+"%";return db.queryForList("select * from zly_suppliers where name ilike ? or ruc ilike ? order by name limit 50 offset ?",s,s,offset(page));}
    @Transactional public Map<String,Object> saveSupplier(Long supplier,Supplier r,UserAccount u) {
        document("RUC",r.ruc());String name=required(r.name(),140,"Razón social");boolean active=r.active()==null||r.active();
        if(supplier==null)supplier=insert("insert into zly_suppliers(ruc,name,phone,email,address,contact,active) values(?,?,?,?,?,?,?) returning id",r.ruc(),name,optional(r.phone(),40),email(r.email()),optional(r.address(),200),optional(r.contact(),120),active);
        else {one("select id from zly_suppliers where id=? for update",supplier);db.update("update zly_suppliers set ruc=?,name=?,phone=?,email=?,address=?,contact=?,active=? where id=?",r.ruc(),name,optional(r.phone(),40),email(r.email()),optional(r.address(),200),optional(r.contact(),120),active,supplier);}
        audit(u,"SAVE","SUPPLIER",supplier,name);return one("select * from zly_suppliers where id=?",supplier);
    }
    public List<Map<String,Object>> purchases(int page) {return db.queryForList("select p.*,s.name supplier_name,u.name user_name from zly_purchases p join zly_suppliers s on s.id=p.supplier_id join users u on u.id=p.user_id order by p.id desc limit 50 offset ?",offset(page));}
    public Map<String,Object> purchaseDetail(long id) {var row=one("select p.*,s.name supplier_name from zly_purchases p join zly_suppliers s on s.id=p.supplier_id where p.id=?",id);row.put("items",db.queryForList("select * from zly_purchase_items where purchase_id=? order by id",id));return row;}
    @Transactional public Map<String,Object> createPurchase(Purchase r,UserAccount u) {
        if(r.supplierId()==null||r.items()==null||r.items().isEmpty()||r.items().size()>100)throw bad("Selecciona proveedor y entre 1 y 100 productos.");
        if(!Boolean.TRUE.equals(one("select active from zly_suppliers where id=?",r.supplierId()).get("active")))throw conflict("El proveedor está inactivo.");
        Set<Long> seen=new HashSet<>();List<Map<String,Object>> lines=new ArrayList<>();BigDecimal total=ZERO;
        for(var l:r.items()){if(l==null||l.productId()==null||!seen.add(l.productId()))throw bad("Los productos no pueden repetirse.");Product p=products.findById(l.productId()).orElseThrow(()->missing("Producto no encontrado."));checkProduct(p,l.quantity());BigDecimal qty=quantity(l.quantity(),p.getUnit(),false),cost=amount(l.unitCost(),false),subtotal=amount(money(qty.multiply(cost)),false);total=total.add(subtotal);lines.add(Map.of("id",p.getId(),"name",p.getName(),"qty",qty,"cost",cost,"subtotal",subtotal));}
        long purchase=insert("insert into zly_purchases(supplier_id,user_id,document,note,total) values(?,?,?,?,?) returning id",r.supplierId(),u.getId(),optional(r.document(),80),optional(r.note(),500),amount(total,false));
        for(var l:lines)db.update("insert into zly_purchase_items(purchase_id,product_id,product_name,quantity,unit_cost,subtotal) values(?,?,?,?,?,?)",purchase,l.get("id"),l.get("name"),l.get("qty"),l.get("cost"),l.get("subtotal"));audit(u,"CREATE","PURCHASE",purchase,"Orden de compra pendiente");return purchaseDetail(purchase);
    }
    @Transactional public Map<String,Object> purchaseState(long purchase,State r,UserAccount u) {
        var row=one("select * from zly_purchases where id=? for update",purchase);if(!"PENDING".equals(row.get("status")))throw conflict("La compra ya fue procesada.");
        if("CANCELLED".equals(r.status()))db.update("update zly_purchases set status='CANCELLED' where id=?",purchase);
        else if("RECEIVED".equals(r.status())){
            for(var l:db.queryForList("select * from zly_purchase_items where purchase_id=? order by product_id",purchase)){
                Product p=lockProduct(id(l.get("product_id")));BigDecimal qty=decimal(l.get("quantity"));checkProduct(p,qty);BigDecimal before=p.getStock(),after=quantity(before.add(qty),p.getUnit(),true),cost=decimal(l.get("unit_cost"));
                if(before.signum()==0)p.setCostPrice(cost);else if(p.getCostPrice()!=null)p.setCostPrice(money(before.multiply(p.getCostPrice()).add(qty.multiply(cost)).divide(after,12,RoundingMode.HALF_UP)));
                p.setStock(after);inventory(u,p,"PURCHASE",before,after,purchase,"Recepción de mercadería");
            }db.update("update zly_purchases set status='RECEIVED',received_at=now(),received_by=? where id=?",u.getId(),purchase);
        }else throw bad("Estado de compra no válido.");audit(u,r.status(),"PURCHASE",purchase,"Estado de compra actualizado");return purchaseDetail(purchase);
    }
    public List<Map<String,Object>> quotes(UserAccount u,int page) {return db.queryForList("select q.*,u.name seller_name,case when q.status in ('PENDING','APPROVED') and q.valid_until < (now() at time zone 'America/Lima')::date then 'EXPIRED' else q.status end display_status from zly_quotes q join users u on u.id=q.seller_id where (? or q.seller_id=?) order by q.id desc limit 50 offset ?",admin(u),u.getId(),offset(page));}
    public Map<String,Object> quoteDetail(long quote,UserAccount u) {var row=one("select q.*,u.name seller_name,case when q.status in ('PENDING','APPROVED') and q.valid_until < (now() at time zone 'America/Lima')::date then 'EXPIRED' else q.status end display_status from zly_quotes q join users u on u.id=q.seller_id where q.id=?",quote);if(!admin(u)&&id(row.get("seller_id"))!=u.getId())throw denied();row.put("items",db.queryForList("select * from zly_quote_items where quote_id=? order by product_id",quote));return row;}
    @Transactional public Map<String,Object> createQuote(Quote r,UserAccount u) {
        if(r.validUntil()==null||r.validUntil().isBefore(LocalDate.now(LIMA))||r.validUntil().isAfter(LocalDate.now(LIMA).plusYears(1)))throw bad("Indica una fecha de validez entre hoy y un año.");document(r.documentType(),r.documentNumber());
        if(r.items()==null||r.items().isEmpty()||r.items().size()>100)throw bad("Incluye entre 1 y 100 productos.");BigDecimal total=ZERO,limit=discountLimit(u);Set<Long> seen=new HashSet<>();List<Map<String,Object>> lines=new ArrayList<>();
        for(var l:r.items()) {if(l==null||l.productId()==null||!seen.add(l.productId()))throw bad("Los productos no pueden repetirse.");Product p=products.findById(l.productId()).orElseThrow(()->missing("Producto no encontrado."));checkProduct(p,l.quantity());checkDiscount(u,l.discountPercent(),r.discountPercent(),limit);BigDecimal qty=quantity(l.quantity(),p.getUnit(),false),price=price(p,qty),gross=money(qty.multiply(price)),discount=lineDiscount(gross,l.discountPercent(),r.discountPercent()),subtotal=amount(gross.subtract(discount),false);total=total.add(subtotal);lines.add(Map.of("id",p.getId(),"name",p.getName(),"qty",qty,"price",price,"discount",discount,"subtotal",subtotal));}
        String name=optional(r.customerName(),140);long quote=insert("insert into zly_quotes(seller_id,valid_until,customer_name,customer_document_type,customer_document_number,note,total) values(?,?,?,?,?,?,?) returning id",u.getId(),r.validUntil(),name,r.documentType(),clean(r.documentNumber()),optional(r.note(),500),amount(total,false));
        for(var l:lines)db.update("insert into zly_quote_items(quote_id,product_id,product_name,quantity,unit_price,discount,subtotal) values(?,?,?,?,?,?,?)",quote,l.get("id"),l.get("name"),l.get("qty"),l.get("price"),l.get("discount"),l.get("subtotal"));rememberCustomer(r.documentType(),r.documentNumber(),name);audit(u,"CREATE","QUOTE",quote,"Cotización sin reserva de stock");return quoteDetail(quote,u);
    }
    @Transactional public Map<String,Object> quoteState(long quote,State r,UserAccount u) {
        one("select id from zly_quotes where id=? for update",quote);var row=quoteDetail(quote,u);String current=row.get("display_status").toString();if(!Set.of("PENDING","APPROVED").contains(current)||!Set.of("APPROVED","REJECTED").contains(r.status()==null?"":r.status()))throw conflict("No se puede cambiar el estado de esta cotización.");
        db.update("update zly_quotes set status=? where id=?",r.status(),quote);audit(u,r.status(),"QUOTE",quote,"Estado actualizado");return quoteDetail(quote,u);
    }
    public Map<String,Object> lockQuote(long quote,UserAccount u) {one("select id from zly_quotes where id=? for update",quote);var q=quoteDetail(quote,u);if(!"APPROVED".equals(q.get("display_status")))throw conflict("La cotización debe estar aprobada y vigente.");return q;}
    public void convertQuote(long quote,long sale,UserAccount u) {db.update("update zly_quotes set status='CONVERTED',sale_id=? where id=?",sale,quote);audit(u,"CONVERT","QUOTE",quote,"Venta ZL-"+sale);}
    @Transactional(readOnly=true) public Map<String,Object> returnable(long sale) {
        var row=one("select id,total,refunded_total,sold_at,customer_name from sales where id=?",sale);
        row.put("items",db.queryForList("""
          select si.id,si.product_id,si.product_name,si.quantity,si.subtotal,coalesce(si.unit_snapshot,p.unit_name) unit_snapshot,si.cost_snapshot,coalesce(sum(ri.quantity),0) returned_quantity,coalesce(sum(ri.amount),0) returned_amount,coalesce(sum(ri.quantity) filter(where ri.restock),0) restocked_quantity,coalesce(sum(ri.cost_reversal),0) reversed_cost
          from sale_items si join products p on p.id=si.product_id left join zly_return_items ri on ri.sale_item_id=si.id where si.sale_id=? group by si.id,p.unit_name order by si.product_id
          """,sale));row.put("payments",remainingPayments(sale));return row;
    }
    private List<Map<String,Object>> remainingPayments(long sale) {return db.queryForList("""
        select sp.payment_method,sp.amount-coalesce((select sum(rp.amount) from zly_return_payments rp join zly_returns r on r.id=rp.return_id where r.sale_id=sp.sale_id and rp.payment_method=sp.payment_method),0) available
        from sale_payments sp where sp.sale_id=? order by case when sp.payment_method='CASH' then 0 else 1 end,sp.id
        """,sale);}
    @Transactional public Map<String,Object> createReturn(long sale,ReturnRequest r,UserAccount u) {
        if(!Boolean.TRUE.equals(r.confirmed()))throw bad("Confirma que realizaste el reembolso indicado.");String key=required(r.requestKey(),80,"Clave de operación"),reason=required(r.reason(),500,"Motivo"),hash=hashText(r.toString());lockActor(u);
        var previous=maybe("select id,sale_id,request_hash from zly_returns where user_id=? and request_key=?",u.getId(),key);if(previous!=null){if(id(previous.get("sale_id"))!=sale||!hash.equals(previous.get("request_hash")))throw conflict("La clave ya se utilizó para otra devolución. Consulta el historial antes de volver a registrar.");return returnDetail(id(previous.get("id")));}
        Long cash=activeCash(u);one("select id from sales where id=? for update",sale);var data=returnable(sale);
        if(r.items()==null||r.items().isEmpty()||r.items().size()>100)throw bad("Selecciona los productos que serán devueltos.");
        @SuppressWarnings("unchecked") List<Map<String,Object>> sold=(List<Map<String,Object>>)data.get("items");Map<Long,Map<String,Object>> indexed=new HashMap<>();sold.forEach(l->indexed.put(id(l.get("id")),l));
        List<ReturnLine> requested=new ArrayList<>(r.items());if(requested.stream().anyMatch(l->l==null||l.saleItemId()==null||l.restock()==null))throw bad("Detalle de devolución inválido.");
        Set<Long> seen=new HashSet<>();List<Map<String,Object>> lines=new ArrayList<>();BigDecimal total=ZERO;
        for(var l:requested){var item=indexed.get(l.saleItemId());if(item==null||!seen.add(l.saleItemId()))throw bad("Detalle de devolución inválido.");BigDecimal qty=l.quantity();if(qty==null||qty.signum()<=0||qty.stripTrailingZeros().scale()>3)throw bad("Cantidad de devolución inválida.");BigDecimal orig=decimal(item.get("quantity")),prev=decimal(item.get("returned_quantity"));if(prev.add(qty).compareTo(orig)>0)throw conflict("La cantidad supera las unidades pendientes de devolución.");String unit=(String)item.get("unit_snapshot");quantity(qty,unit,false);BigDecimal refund=refund(decimal(item.get("subtotal")),orig,prev,qty,decimal(item.get("returned_amount")));total=total.add(refund);lines.add(Map.of("item",l.saleItemId(),"product",id(item.get("product_id")),"qty",qty,"refund",refund,"restock",l.restock(),"costKnown",item.get("cost_snapshot")!=null,"cost",decimal(item.get("cost_snapshot")),"costReversal",l.restock()&&item.get("cost_snapshot")!=null?money(decimal(item.get("cost_snapshot")).multiply(decimal(item.get("restocked_quantity")).add(qty))).subtract(decimal(item.get("reversed_cost"))):ZERO));}
        List<Map<String,Object>> payments=new ArrayList<>();BigDecimal left=total;for(var payment:remainingPayments(sale)){BigDecimal part=decimal(payment.get("available")).min(left);if(part.signum()>0){payments.add(Map.of("method",payment.get("payment_method"),"amount",part));left=left.subtract(part);}}
        if(left.signum()!=0)throw conflict("Los pagos originales no cubren el reembolso.");
        if(r.expectedTotal()==null||total.compareTo(r.expectedTotal())!=0||r.expectedPayments()==null||r.expectedPayments().size()!=payments.size())throw conflict("El reembolso ha cambiado. Consulta la venta y confirma nuevamente los importes.");
        Map<String,BigDecimal> expected=new HashMap<>();for(var payment:r.expectedPayments()){if(payment==null||payment.paymentMethod()==null||payment.amount()==null||expected.putIfAbsent(payment.paymentMethod(),payment.amount())!=null)throw bad("Desglose de reembolso inválido.");}
        for(var payment:payments){var value=expected.get(payment.get("method"));if(value==null||value.compareTo(decimal(payment.get("amount")))!=0)throw conflict("El desglose de reembolso ha cambiado. Consulta la venta nuevamente.");}
        BigDecimal cashRefund=payments.stream().filter(p->"CASH".equals(p.get("method"))).map(p->decimal(p.get("amount"))).reduce(ZERO,BigDecimal::add);
        if(cashRefund.signum()>0&&(cash==null||cashRefund.compareTo(decimal(cashDetail(cash,u).get("expected")))>0))throw conflict("No hay suficiente efectivo en tu caja para el reembolso.");
        long ret=insert("insert into zly_returns(sale_id,user_id,cash_session_id,reason,total,request_key,request_hash) values(?,?,?,?,?,?,?) returning id",sale,u.getId(),cash,reason,total,key,hash);
        lines.sort(Comparator.comparingLong(l->id(l.get("product"))));for(var l:lines){db.update("insert into zly_return_items(return_id,sale_item_id,quantity,amount,restock,cost_reversal) values(?,?,?,?,?,?)",ret,l.get("item"),l.get("qty"),l.get("refund"),l.get("restock"),Boolean.TRUE.equals(l.get("costKnown"))?l.get("costReversal"):null);if(Boolean.TRUE.equals(l.get("restock"))){Product p=lockProduct(id(l.get("product")));BigDecimal before=p.getStock(),after=quantity(before.add(decimal(l.get("qty"))),p.getUnit(),true);if(!Boolean.TRUE.equals(l.get("costKnown")))p.setCostPrice(null);
                else if(before.signum()==0)p.setCostPrice(decimal(l.get("cost")));
                else if(p.getCostPrice()!=null)p.setCostPrice(money(before.multiply(p.getCostPrice()).add(decimal(l.get("qty")).multiply(decimal(l.get("cost")))).divide(after,12,RoundingMode.HALF_UP)));
                p.setStock(after);inventory(u,p,"RETURN",before,after,ret,reason);}}
        for(var payment:payments)db.update("insert into zly_return_payments(return_id,payment_method,amount) values(?,?,?)",ret,payment.get("method"),payment.get("amount"));db.update("update sales set refunded_total=refunded_total+? where id=?",total,sale);audit(u,"REFUND","SALE",sale,"Devolución "+ret+": "+total);return returnDetail(ret);
    }
    public List<Map<String,Object>> returns(int page) {return db.queryForList("select r.*,u.name user_name from zly_returns r join users u on u.id=r.user_id order by r.id desc limit 50 offset ?",offset(page));}
    public Map<String,Object> returnDetail(long ret){var row=one("select * from zly_returns where id=?",ret);row.put("items",db.queryForList("select ri.*,si.product_name from zly_return_items ri join sale_items si on si.id=ri.sale_item_id where return_id=?",ret));row.put("payments",db.queryForList("select * from zly_return_payments where return_id=? order by id",ret));return row;}
    public List<Map<String,Object>> auditList(int page) {return db.queryForList("select a.*,u.name user_name from zly_audit a left join users u on u.id=a.user_id order by a.id desc limit 100 offset ?",offset100(page));}
    private int offset(int page){if(page<0||page>100000)throw bad("Página inválida.");return page*50;}
    private int offset100(int page){if(page<0||page>100000)throw bad("Página inválida.");return page*100;}
}
