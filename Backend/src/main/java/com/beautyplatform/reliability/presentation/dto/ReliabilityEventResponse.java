package com.beautyplatform.reliability.presentation.dto;

import com.beautyplatform.reliability.domain.ReliabilityEvent;
import java.math.BigDecimal;
import java.time.Instant;

public record ReliabilityEventResponse(
        Long id,
        Long professionalId,
        String eventType,
        String sourceId,
        BigDecimal scoreImpact,
        Instant occurredAt
) {
    public static ReliabilityEventResponse from(ReliabilityEvent e) {
        return new ReliabilityEventResponse(
                e.getId(), e.getProfessionalId(), e.getEventType().name(),
                e.getSourceId(), e.getScoreImpact(), e.getOccurredAt()
        );
    }
}
