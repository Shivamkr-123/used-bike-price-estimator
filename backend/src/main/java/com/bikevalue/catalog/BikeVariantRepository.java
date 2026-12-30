package com.bikevalue.catalog;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BikeVariantRepository extends JpaRepository<BikeVariantEntity, Long> {
    List<BikeVariantEntity> findByActiveTrueOrderByBrandAscModelAscVariantAsc();
}
