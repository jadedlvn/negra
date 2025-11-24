package com.pawcare.repository;

import com.pawcare.entity.Owner;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface OwnerRepository extends JpaRepository<Owner, Long> {

    @Query("""
        SELECT o FROM Owner o
        WHERE LOWER(o.fullName) LIKE LOWER(CONCAT('%', :term, '%'))
           OR LOWER(o.phone) LIKE LOWER(CONCAT('%', :term, '%'))
           OR LOWER(o.email) LIKE LOWER(CONCAT('%', :term, '%'))
        ORDER BY o.fullName
        """)
    List<Owner> search(@Param("term") String term);
}

