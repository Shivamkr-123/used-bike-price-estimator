package com.bikevalue.valuation;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ValuationRepository extends JpaRepository<ValuationEntity, Long> {
    List<ValuationEntity> findByUserIdOrderByCreatedAtDesc(Long userId);

    Optional<ValuationEntity> findByIdAndUserId(Long id, Long userId);
}
