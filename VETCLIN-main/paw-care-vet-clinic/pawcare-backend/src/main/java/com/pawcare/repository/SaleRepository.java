package com.pawcare.repository;

import com.pawcare.entity.Sale;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface SaleRepository extends JpaRepository<Sale, Long> {

    @Query("SELECT DATE(s.occurredAt), SUM(s.amount) FROM Sale s " +
           "WHERE s.occurredAt BETWEEN :start AND :end " +
           "GROUP BY DATE(s.occurredAt) ORDER BY DATE(s.occurredAt)")
    List<Object[]> sumTotalsBetween(@Param("start") LocalDateTime start,
                                    @Param("end") LocalDateTime end);
}

