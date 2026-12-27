package com.beautyplatform.salons.domain;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SalonMemberRepository extends JpaRepository<SalonMember, Long> {
    List<SalonMember> findBySalonId(Long salonId);
    Optional<SalonMember> findBySalonIdAndProfessionalProfileId(Long salonId, Long profileId);
    boolean existsBySalonIdAndProfessionalProfileId(Long salonId, Long profileId);
}
