package com.beautyplatform.portfolios.domain;

import com.beautyplatform.services.domain.ServiceCategory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PortfolioItemRepository extends JpaRepository<PortfolioItem, Long> {
    Page<PortfolioItem> findByProfessionalProfileId(Long profileId, Pageable pageable);
    Page<PortfolioItem> findByProfessionalProfileIdAndCategory(Long profileId, ServiceCategory category, Pageable pageable);
}
