package com.zly.sale;

import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.util.List;
import java.time.Instant;

public interface SaleRepository extends JpaRepository<Sale, Long> {
    List<Sale> findAllByOrderBySoldAtDesc();
    List<Sale> findBySeller_IdOrderBySoldAtDesc(Long sellerId);
    @Query("select coalesce(sum(s.total), 0) from Sale s where (:sellerId is null or s.seller.id = :sellerId)") BigDecimal revenue(@Param("sellerId") Long sellerId);
    @Query("select count(s) from Sale s where (:sellerId is null or s.seller.id = :sellerId)") long salesCount(@Param("sellerId") Long sellerId);
    @Query("select count(s) from Sale s where s.soldAt >= :start and s.soldAt < :end and (:sellerId is null or s.seller.id = :sellerId)") long salesCountBetween(@Param("sellerId") Long sellerId, @Param("start") Instant start, @Param("end") Instant end);
    @Query("select coalesce(sum(s.total), 0) from Sale s where s.soldAt >= :start and s.soldAt < :end and (:sellerId is null or s.seller.id = :sellerId)") BigDecimal revenueBetween(@Param("sellerId") Long sellerId, @Param("start") Instant start, @Param("end") Instant end);
}
