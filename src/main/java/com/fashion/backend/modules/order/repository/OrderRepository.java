package com.fashion.backend.modules.order.repository;

import com.fashion.backend.common.constant.OrderStatus;
import com.fashion.backend.modules.order.entity.Order;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.Collection;
import java.math.BigDecimal;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {
    boolean existsByUserId(Long userId);
    List<Order> findByUserIdOrderByCreatedAtDesc(Long userId);
    List<Order> findAllByOrderByCreatedAtDesc();
    Page<Order> findByStatusIn(Collection<OrderStatus> statuses, Pageable pageable);

    @Query("select count(o) as orderCount, coalesce(sum(o.totalAmount), 0) as orderValue from Order o")
    OrderTotals sumOrderTotals();

    interface OrderTotals {
        long getOrderCount();
        BigDecimal getOrderValue();
    }

    @Query("select o.user.id as userId, count(o) as orderCount from Order o "
            + "where o.user.id in :userIds group by o.user.id")
    List<CustomerOrderCount> countOrdersByCustomerIds(@Param("userIds") Collection<Long> userIds);

    interface CustomerOrderCount {
        Long getUserId();
        long getOrderCount();
    }

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Order o where o.id = :id")
    Optional<Order> findByIdForUpdate(@Param("id") Long id);
}
