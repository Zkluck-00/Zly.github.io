package com.zly.product;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {
    boolean existsBySkuIgnoreCase(String sku);
    @Query(value = "select nextval('product_sku_seq')", nativeQuery = true) Long nextSkuSequence();
    @Query("select p from Product p where (:includeInactive = true or p.active = true) and (:q = '' or lower(p.name) like lower(concat('%', :q, '%')) or lower(p.sku) like lower(concat('%', :q, '%'))) order by p.name")
    List<Product> search(@Param("q") String query, @Param("includeInactive") boolean includeInactive);
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select p from Product p where p.id = :id") Optional<Product> findLockedById(@Param("id") Long id);
    long countByActiveTrue();
    long countByActiveTrueAndStockLessThanEqual(int stock);
}
