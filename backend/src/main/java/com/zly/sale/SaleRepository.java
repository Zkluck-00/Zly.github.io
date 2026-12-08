package com.zly.sale;

import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.util.List;
import java.time.Instant;

public interface SaleRepository extends JpaRepository<Sale, Long> {
    List<Sale> findAllByOrderBySoldAtDescIdDesc(org.springframework.data.domain.Pageable page);
    List<Sale> findBySeller_IdOrderBySoldAtDescIdDesc(Long sellerId,org.springframework.data.domain.Pageable page);
    java.util.Optional<Sale> findBySeller_IdAndRequestKey(Long sellerId,String requestKey);
    @Query("select coalesce(sum(s.total-s.refundedTotal), 0) from Sale s where (:sellerId is null or s.seller.id = :sellerId)") BigDecimal revenue(@Param("sellerId") Long sellerId);
    @Query("select count(s) from Sale s where (:sellerId is null or s.seller.id = :sellerId)") long salesCount(@Param("sellerId") Long sellerId);
    @Query("select count(s) from Sale s where s.soldAt >= :start and s.soldAt < :end and (:sellerId is null or s.seller.id = :sellerId)") long salesCountBetween(@Param("sellerId") Long sellerId, @Param("start") Instant start, @Param("end") Instant end);
    @Query("select coalesce(sum(s.total-s.refundedTotal), 0) from Sale s where s.soldAt >= :start and s.soldAt < :end and (:sellerId is null or s.seller.id = :sellerId)") BigDecimal revenueBetween(@Param("sellerId") Long sellerId, @Param("start") Instant start, @Param("end") Instant end);
}
