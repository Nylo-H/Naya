package com.beautyplatform.professionals.domain;

import com.beautyplatform.common.audit.BaseEntity;
import com.beautyplatform.common.exception.BusinessException;
import com.beautyplatform.common.exception.ErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

@Entity
@Table(name = "professional_profiles")
public class ProfessionalProfile extends BaseEntity {

    private static final Map<ProfessionalStatus, Set<ProfessionalStatus>> ALLOWED_TRANSITIONS = Map.of(
            ProfessionalStatus.STUDENT, EnumSet.of(ProfessionalStatus.INDEPENDENT, ProfessionalStatus.SALON_MEMBER),
            ProfessionalStatus.INDEPENDENT, EnumSet.of(ProfessionalStatus.SALON_MEMBER, ProfessionalStatus.SALON_OWNER),
            ProfessionalStatus.SALON_MEMBER, EnumSet.of(ProfessionalStatus.INDEPENDENT, ProfessionalStatus.SALON_OWNER),
            ProfessionalStatus.SALON_OWNER, EnumSet.noneOf(ProfessionalStatus.class)
    );

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false, unique = true)
    private Long userId;

    @Column(name = "display_name", nullable = false, length = 150)
    private String displayName;

    @Column(columnDefinition = "TEXT")
    private String biography;

    @Column(name = "profile_photo", length = 500)
    private String profilePhoto;

    @Column(nullable = false, length = 100)
    private String city;

    @Column(length = 100)
    private String neighborhood;

    @Enumerated(EnumType.STRING)
    @Column(name = "professional_status", nullable = false, length = 30)
    private ProfessionalStatus professionalStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "verification_status", nullable = false, length = 30)
    private VerificationStatus verificationStatus = VerificationStatus.UNVERIFIED;

    @Column(name = "experience_years")
    private Integer experienceYears;

    @Column(name = "reliability_score", precision = 3, scale = 2)
    private BigDecimal reliabilityScore;

    @Column(name = "completed_bookings_count", nullable = false)
    private Integer completedBookingsCount = 0;

    public void transitionStatus(ProfessionalStatus newStatus) {
        Set<ProfessionalStatus> allowed = ALLOWED_TRANSITIONS.getOrDefault(this.professionalStatus, EnumSet.noneOf(ProfessionalStatus.class));
        if (!allowed.contains(newStatus)) {
            throw new BusinessException("auth.invalid_status_transition", ErrorCode.BAD_REQUEST);
        }
        this.professionalStatus = newStatus;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }

    public String getBiography() { return biography; }
    public void setBiography(String biography) { this.biography = biography; }

    public String getProfilePhoto() { return profilePhoto; }
    public void setProfilePhoto(String profilePhoto) { this.profilePhoto = profilePhoto; }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public String getNeighborhood() { return neighborhood; }
    public void setNeighborhood(String neighborhood) { this.neighborhood = neighborhood; }

    public ProfessionalStatus getProfessionalStatus() { return professionalStatus; }
    public void setProfessionalStatus(ProfessionalStatus professionalStatus) { this.professionalStatus = professionalStatus; }

    public VerificationStatus getVerificationStatus() { return verificationStatus; }
    public void setVerificationStatus(VerificationStatus verificationStatus) { this.verificationStatus = verificationStatus; }

    public Integer getExperienceYears() { return experienceYears; }
    public void setExperienceYears(Integer experienceYears) { this.experienceYears = experienceYears; }

    public BigDecimal getReliabilityScore() { return reliabilityScore; }
    public void setReliabilityScore(BigDecimal reliabilityScore) { this.reliabilityScore = reliabilityScore; }

    public Integer getCompletedBookingsCount() { return completedBookingsCount; }
    public void setCompletedBookingsCount(Integer completedBookingsCount) { this.completedBookingsCount = completedBookingsCount; }
}
