package com.beautyplatform.availabilities.domain;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AvailabilityExceptionRepository extends JpaRepository<AvailabilityException, Long> {
    List<AvailabilityException> findByProviderTypeAndProviderIdAndDate(
            String providerType, Long providerId, LocalDate date);
    List<AvailabilityException> findByProviderTypeAndProviderId(
            String providerType, Long providerId);
}
