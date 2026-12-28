package com.beautyplatform.reliability.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.beautyplatform.reliability.domain.ReliabilityEvent;
import com.beautyplatform.reliability.domain.ReliabilityEventType;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ReliabilityScoreCalculatorTest {

    private ReliabilityScoreCalculator calculator;

    @BeforeEach
    void setUp() {
        calculator = new ReliabilityScoreCalculator();
    }

    private ReliabilityEvent event(ReliabilityEventType type, String sourceId, BigDecimal impact) {
        ReliabilityEvent e = new ReliabilityEvent();
        e.setEventType(type); e.setSourceId(sourceId); e.setScoreImpact(impact);
        return e;
    }

    @Test
    void calculate_returnsNeutralScore_whenNoEvents() {
        BigDecimal score = calculator.calculate(Collections.emptyList());
        assertThat(score).isEqualByComparingTo(new BigDecimal("2.5"));
    }

    @Test
    void calculate_capsAt5_whenManyPositive() {
        List<ReliabilityEvent> events = java.util.stream.IntStream.range(0, 20)
                .mapToObj(i -> event(ReliabilityEventType.BOOKING_COMPLETED, "b" + i, new BigDecimal("0.5")))
                .toList();

        BigDecimal score = calculator.calculate(events);

        assertThat(score).isEqualByComparingTo(new BigDecimal("5.0"));
    }

    @Test
    void calculate_floorsAt0_whenManyNegative() {
        List<ReliabilityEvent> events = java.util.stream.IntStream.range(0, 5)
                .mapToObj(i -> event(ReliabilityEventType.NO_SHOW, "b" + i, new BigDecimal("-2.0")))
                .toList();

        BigDecimal score = calculator.calculate(events);

        assertThat(score).isEqualByComparingTo(new BigDecimal("0.0"));
    }

    @Test
    void calculate_sums_correctlyWithMixedEvents() {
        // 2.5 (base) + 0.5 (completed) - 1.0 (cancelled_late) = 2.0
        List<ReliabilityEvent> events = List.of(
                event(ReliabilityEventType.BOOKING_COMPLETED, "b1", new BigDecimal("0.5")),
                event(ReliabilityEventType.BOOKING_CANCELLED_LATE, "b2", new BigDecimal("-1.0"))
        );

        BigDecimal score = calculator.calculate(events);

        assertThat(score).isEqualByComparingTo(new BigDecimal("2.0"));
    }
}
