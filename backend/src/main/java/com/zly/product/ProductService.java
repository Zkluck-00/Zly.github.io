package com.zly.product;

import com.zly.common.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class ProductService {
    private final ProductRepository products;
    public ProductService(ProductRepository products) { this.products = products; }
    public List<ProductDtos.View> list(String query, boolean all) { return products.search(query == null ? "" : query.trim(), all).stream().map(ProductDtos.View::from).toList(); }
    @Transactional public ProductDtos.View create(ProductDtos.Request r) {
        Product p = new Product(); apply(p, r); return ProductDtos.View.from(products.save(p));
    }
    @Transactional public ProductDtos.View update(Long id, ProductDtos.Request r) {
        Product p = products.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "PRODUCT_NOT_FOUND", "No se encontró el producto."));
        apply(p, r); return ProductDtos.View.from(p);
    }
    @Transactional public void deactivate(Long id) {
        Product p = products.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "PRODUCT_NOT_FOUND", "No se encontró el producto."));
        p.setActive(false);
    }
    private void apply(Product p, ProductDtos.Request r) {
        p.setSku(r.sku().trim().toUpperCase()); p.setName(r.name().trim()); p.setCategory(r.category().trim());
        p.setDescription(r.description() == null ? "" : r.description().trim()); p.setPrice(r.price()); p.setStock(r.stock()); p.setActive(true);
    }
}
