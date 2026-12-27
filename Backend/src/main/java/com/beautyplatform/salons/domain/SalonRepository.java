package com.beautyplatform.salons.domain;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SalonRepository extends JpaRepository<Salon, Long> {
    Page<Salon> findByCity(String city, Pageable pageable);
    List<Salon> findByOwnerId(Long ownerId);
    boolean existsByNameAndCity(String name, String city);
}
