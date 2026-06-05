package com.challenge.inventory.repository;

import com.challenge.inventory.entity.PurchaseEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;
public interface PurchaseRepository extends JpaRepository<PurchaseEntity, UUID> {
	List<PurchaseEntity> findByProductIdOrderByPurchaseDateDesc(UUID productId);
}
