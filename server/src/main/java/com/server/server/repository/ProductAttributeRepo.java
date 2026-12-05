package com.server.server.repository;

import com.server.server.entity.ProductAttribute;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ProductAttributeRepo extends JpaRepository<ProductAttribute, Long> {
    @Query("""
    SELECT DISTINCT a
    FROM ProductAttribute a
    LEFT JOIN FETCH a.values
    """)
    List<ProductAttribute> findAllWithValues();
}
