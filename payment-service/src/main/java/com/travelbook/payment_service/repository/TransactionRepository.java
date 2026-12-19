package com.travelbook.payment_service.repository;

import com.travelbook.payment_service.entity.Transaction;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TransactionRepository extends JpaRepository<Transaction, UUID> {
    List<Transaction> findByPaymentId(UUID paymentId);
    Optional<Transaction> findByTransactionReference(String transactionReference);
}
