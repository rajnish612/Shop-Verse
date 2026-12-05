package com.server.server.repository;

import com.server.server.entity.CartItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

// Repository for CartItem entity, extending JpaRepository to provide CRUD operations
@Repository
public interface CartItemRepo extends JpaRepository<CartItem, Long> {
    List<CartItem> findAllByCartId(Long cartId);
    @Query("""
    SELECT DISTINCT ci
    FROM CartItem ci
    LEFT JOIN FETCH ci.product
    LEFT JOIN FETCH ci.selectedAttributes sa
    LEFT JOIN FETCH sa.attribute
    LEFT JOIN FETCH sa.attributeValue
    WHERE ci.cart.id = :cartId
    """)
    List<CartItem> findAllByCartIdWithDetails(@Param("cartId") Long cartId);
    Optional<CartItem> findByCartIdAndProductIdAndConfigurationKey(
            Long cartId,
            Long productId,
            String configurationKey
    );
    Optional<CartItem> findByIdAndCartUserId(
            Long cartItemId,
            Long userId
    );

    Integer countByCartId(Long cartNotFound);
}
