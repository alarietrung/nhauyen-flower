package com.nhauyen.flower.repository;

import com.nhauyen.flower.entity.Order;
import com.nhauyen.flower.entity.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    @EntityGraph(attributePaths = {"orderDetails", "orderDetails.product"})
    @Query("SELECT DISTINCT o FROM Order o WHERE o.user.id = :userId OR o.accountUsername = :username ORDER BY o.id DESC")
    List<Order> findUserOrderHistory(@Param("userId") Long userId, @Param("username") String username);

    @EntityGraph(attributePaths = {"orderDetails", "orderDetails.product"})
    Optional<Order> findDetailedById(Long id);

    @Query("SELECT COALESCE(SUM(o.totalAmount), 0) FROM Order o WHERE o.status <> :excludedStatus")
    BigDecimal sumRevenueExcludingStatus(@Param("excludedStatus") OrderStatus excludedStatus);

    long countByStatus(OrderStatus status);

    @Query("""
            SELECT o FROM Order o
            WHERE (:status IS NULL OR o.status = :status)
              AND (:keyword IS NULL OR :keyword = ''
                   OR LOWER(o.customerName) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(o.customerPhone) LIKE LOWER(CONCAT('%', :keyword, '%')))
            """)
    Page<Order> searchOrders(@Param("status") OrderStatus status,
                             @Param("keyword") String keyword,
                             Pageable pageable);
}
