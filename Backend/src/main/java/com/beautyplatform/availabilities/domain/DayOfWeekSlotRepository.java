package com.beautyplatform.availabilities.domain;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DayOfWeekSlotRepository extends JpaRepository<DayOfWeekSlot, Long> {
    List<DayOfWeekSlot> findByWeeklyScheduleId(Long weeklyScheduleId);
    void deleteByWeeklyScheduleId(Long weeklyScheduleId);
}
