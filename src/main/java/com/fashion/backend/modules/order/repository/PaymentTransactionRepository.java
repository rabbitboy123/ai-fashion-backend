package com.fashion.backend.modules.order.repository;

import com.fashion.backend.modules.order.entity.PaymentTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, Long> {

    // Transaction-scoped PostgreSQL lock serializes concurrent deliveries of the same SePay ID.
    @Query(value = "select 1 from pg_advisory_xact_lock(:transactionId)", nativeQuery = true)
    Integer lockSepayTransactionId(@Param("transactionId") Long transactionId);

    boolean existsBySepayTransactionId(Long sepayTransactionId);

    List<PaymentTransaction> findTop100ByReviewRequiredTrueOrderByReceivedAtDesc();
}
