package com.beautyplatform.reliability.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "reliability_events")
public class ReliabilityEvent {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "professional_id", nullable = false)
    private Long professionalId;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false, length = 40)
    private ReliabilityEventType eventType;

    @Column(name = "source_id", nullable = false, length = 100)
    private String sourceId;

    @Column(name = "score_impact", nullable = false, precision = 4, scale = 2)
    private BigDecimal scoreImpact;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(name = "occurred_at", nullable = false, updatable = false)
    private Instant occurredAt = Instant.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getProfessionalId() { return professionalId; }
    public void setProfessionalId(Long professionalId) { this.professionalId = professionalId; }
    public ReliabilityEventType getEventType() { return eventType; }
    public void setEventType(ReliabilityEventType eventType) { this.eventType = eventType; }
    public String getSourceId() { return sourceId; }
    public void setSourceId(String sourceId) { this.sourceId = sourceId; }
    public BigDecimal getScoreImpact() { return scoreImpact; }
    public void setScoreImpact(BigDecimal scoreImpact) { this.scoreImpact = scoreImpact; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public Instant getOccurredAt() { return occurredAt; }
}
