package com.travelbook.payment_service.repository;

import com.travelbook.payment_service.entity.Refund;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RefundRepository extends JpaRepository<Refund, UUID> {
}
