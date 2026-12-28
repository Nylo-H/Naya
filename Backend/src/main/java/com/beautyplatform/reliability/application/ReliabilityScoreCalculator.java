package com.beautyplatform.reliability.application;

import com.beautyplatform.reliability.domain.ReliabilityEvent;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class ReliabilityScoreCalculator {

    private static final BigDecimal BASE_SCORE = new BigDecimal("2.5");
    private static final BigDecimal MAX_SCORE = new BigDecimal("5.0");
    private static final BigDecimal MIN_SCORE = BigDecimal.ZERO;

    public BigDecimal calculate(List<ReliabilityEvent> events) {
        if (events.isEmpty()) {
            return BASE_SCORE;
        }
        BigDecimal sum = events.stream()
                .map(ReliabilityEvent::getScoreImpact)
                .reduce(BASE_SCORE, BigDecimal::add);

        return sum.max(MIN_SCORE).min(MAX_SCORE).setScale(2, RoundingMode.HALF_UP);
    }
}
