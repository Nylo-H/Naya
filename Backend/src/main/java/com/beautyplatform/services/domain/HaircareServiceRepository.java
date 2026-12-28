package com.beautyplatform.services.domain;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HaircareServiceRepository extends JpaRepository<HaircareService, Long> {
    Page<HaircareService> findByProviderTypeAndProviderIdAndActiveTrue(ServiceProviderType type, Long id, Pageable pageable);
    Page<HaircareService> findByCategoryAndActiveTrue(ServiceCategory category, Pageable pageable);
    Page<HaircareService> findByActiveTrue(Pageable pageable);
}
