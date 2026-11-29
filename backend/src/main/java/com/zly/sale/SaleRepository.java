package com.zly.sale;

import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.util.List;

public interface SaleRepository extends JpaRepository<Sale, Long> {
    List<Sale> findAllByOrderBySoldAtDesc();
    List<Sale> findBySeller_IdOrderBySoldAtDesc(Long sellerId);
    @Query("select coalesce(sum(s.total), 0) from Sale s where (:sellerId is null or s.seller.id = :sellerId)") BigDecimal revenue(@Param("sellerId") Long sellerId);
    @Query("select count(s) from Sale s where (:sellerId is null or s.seller.id = :sellerId)") long salesCount(@Param("sellerId") Long sellerId);
}
