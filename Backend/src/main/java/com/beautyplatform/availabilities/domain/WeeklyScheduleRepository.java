package com.beautyplatform.availabilities.domain;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WeeklyScheduleRepository extends JpaRepository<WeeklySchedule, Long> {
    Optional<WeeklySchedule> findByProviderTypeAndProviderIdAndActiveTrue(String providerType, Long providerId);
}
