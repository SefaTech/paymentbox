package com.example.paymentbox.fraud.repository;

import com.example.paymentbox.fraud.domain.FraudEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;

public interface FraudEventRepository extends JpaRepository<FraudEvent, Long> {

    /**
     * Belirli bir kullanıcının son N dakika içindeki işlem sayısını döner (velocity check için).
     */
    @Query("SELECT COUNT(f) FROM FraudEvent f WHERE f.userId = :userId " +
           "AND f.eventType = :eventType AND f.createdAt >= :since")
    long countEventsByUserAndTypeSince(@Param("userId") String userId,
                                       @Param("eventType") String eventType,
                                       @Param("since") OffsetDateTime since);

    /**
     * Belirli bir kullanıcının son N dakika içindeki toplam tutarını döner.
     */
    @Query("SELECT COALESCE(SUM(f.amount), 0) FROM FraudEvent f WHERE f.userId = :userId " +
           "AND f.eventType = :eventType AND f.createdAt >= :since")
    BigDecimal sumAmountByUserAndTypeSince(@Param("userId") String userId,
                                           @Param("eventType") String eventType,
                                           @Param("since") OffsetDateTime since);

    /**
     * Belirli bir kullanıcının son N dakika içindeki yüksek riskli işlemlerini döner.
     */
    @Query("SELECT f FROM FraudEvent f WHERE f.userId = :userId " +
           "AND f.riskLevel IN ('HIGH', 'CRITICAL') AND f.createdAt >= :since")
    List<FraudEvent> findHighRiskEventsByUserSince(@Param("userId") String userId,
                                                    @Param("since") OffsetDateTime since);

    /**
     * Belirli bir hedef kullanıcıya son N dakika içinde yapılan transfer sayısını döner.
     */
    @Query("SELECT COUNT(f) FROM FraudEvent f WHERE f.details LIKE :pattern " +
           "AND f.eventType = 'TRANSFER' AND f.createdAt >= :since")
    long countTransfersToTargetSince(@Param("pattern") String pattern,
                                     @Param("since") OffsetDateTime since);
}
