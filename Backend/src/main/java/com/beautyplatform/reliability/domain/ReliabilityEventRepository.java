package com.beautyplatform.reliability.domain;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReliabilityEventRepository extends JpaRepository<ReliabilityEvent, Long> {
    List<ReliabilityEvent> findByProfessionalIdOrderByOccurredAtDesc(Long professionalId);
    boolean existsByProfessionalIdAndEventTypeAndSourceId(
            Long professionalId, ReliabilityEventType type, String sourceId);
}
