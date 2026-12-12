package com.server.server.repository;

import com.server.server.domain.OrderStatus;
import com.server.server.domain.PaymentMethod;
import com.server.server.domain.PaymentStatus;
import com.server.server.entity.Order;
import com.server.server.projection.RevenueProjection;
import jakarta.persistence.LockModeType;
import org.aspectj.weaver.ast.Or;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

//Repository interface for Order entity, extending JpaRepository to provide CRUD operations
@Repository
public interface OrderRepo extends JpaRepository<Order, Long>, JpaSpecificationExecutor<Order> {
    @Query("""
                SELECT COALESCE(SUM(o.totalPrice), 0)
                FROM Order o
                WHERE o.orderStatus = :status
            """)
    BigDecimal getTotalRevenue(@Param("status") OrderStatus status);

    //Method to get total revenue by payment status

    @Query(value = """
            SELECT
                CAST(date_trunc(CAST(:groupBy AS text), o.order_date) AS date) AS period,
                COALESCE(SUM(o.total_price), 0) AS revenue
            FROM orders o
            WHERE o.order_status = :status
              AND o.order_date >= :startDate
              AND o.order_date < :endDate
            GROUP BY 1
            ORDER BY 1
            """, nativeQuery = true)
    List<RevenueProjection> getRevenueByDateRange(
            @Param("status") String status,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            @Param("groupBy") String groupBy
    );

    Optional<Order> findByIdAndUserId(Long id, Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM Order o WHERE o.id = :orderId AND o.user.id = :userId")
    Optional<Order> findByIdAndUserIdForUpdate(
            @Param("orderId") Long orderId,
            @Param("userId") Long userId
    );
    Optional<Order> findFirstByUserIdAndOrderStatusAndPaymentDetails_PaymentMethodAndPaymentDetails_PaymentStatusOrderByOrderDateDesc(
            Long userId,
            OrderStatus orderStatus,
            PaymentMethod paymentMethod,
            PaymentStatus paymentStatus
    );

    List<Order> findAllByUserIdAndOrderStatusAndPaymentDetails_PaymentMethodAndPaymentDetails_PaymentStatus(
            Long userId,
            OrderStatus orderStatus,
            PaymentMethod paymentMethod,
            PaymentStatus paymentStatus
    );
}
