package com.server.server.repository;


import com.server.server.entity.Product;
import com.server.server.projection.ProductRatingProjection;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ProductRepo extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {


    boolean existsByCategoryId(Long categoryId);

    boolean existsByProductAttributeValuesProductAttributeId(Long attributeId);

    boolean existsByProductAttributeValuesId(Long attributeValueId);

    @Query("SELECT p FROM Product p WHERE p.discount > 0 AND p.stockQuantity >0 ORDER BY p.discount DESC")
    Page<Product> findDeals(Pageable pageable);

    @Query("""
                SELECT r.product.id AS productId,
                       AVG(r.rating) AS averageRating,
                       COUNT(r.id) AS numRatings
                FROM Review r
                WHERE r.product.id IN :productIds
                GROUP BY r.product.id
            """)
    List<ProductRatingProjection> findProductRatings(
            @Param("productIds") List<Long> productIds
    );

    List<Product> findTop5ByNameContainingIgnoreCase(String name);

    @Query("""
            SELECT p FROM Product p
            WHERE LOWER(REPLACE(p.name, ' ', ''))
            LIKE LOWER(CONCAT('%', REPLACE(:productName, ' ', ''), '%'))
            """)
    List<Product> searchByNormalizedName(
            @Param("productName") String productName,
            Pageable pageable
    );


}
