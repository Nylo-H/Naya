package com.beautyplatform.salons.application;

import com.beautyplatform.common.exception.BusinessException;
import com.beautyplatform.common.exception.ErrorCode;
import com.beautyplatform.common.exception.ResourceNotFoundException;
import com.beautyplatform.professionals.domain.ProfessionalProfile;
import com.beautyplatform.professionals.domain.ProfessionalProfileRepository;
import com.beautyplatform.salons.domain.MembershipStatus;
import com.beautyplatform.salons.domain.Salon;
import com.beautyplatform.salons.domain.SalonMember;
import com.beautyplatform.salons.domain.SalonMemberRepository;
import com.beautyplatform.salons.domain.SalonMemberRole;
import com.beautyplatform.salons.domain.SalonRepository;
import com.beautyplatform.salons.presentation.dto.AddMemberRequest;
import com.beautyplatform.salons.presentation.dto.SalonMemberResponse;
import com.beautyplatform.salons.presentation.dto.UpdateMemberRoleRequest;
import com.beautyplatform.users.domain.User;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class SalonMemberService {

    private final SalonMemberRepository memberRepository;
    private final SalonRepository salonRepository;
    private final ProfessionalProfileRepository profileRepository;

    public SalonMemberService(SalonMemberRepository memberRepository,
                               SalonRepository salonRepository,
                               ProfessionalProfileRepository profileRepository) {
        this.memberRepository = memberRepository;
        this.salonRepository = salonRepository;
        this.profileRepository = profileRepository;
    }

    public SalonMemberResponse addMember(User owner, Long salonId, AddMemberRequest request) {
        Salon salon = getSalonAndCheckOwner(owner, salonId);

        profileRepository.findById(request.professionalProfileId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "ProfessionalProfile", "id", request.professionalProfileId()));

        if (memberRepository.existsBySalonIdAndProfessionalProfileId(salonId, request.professionalProfileId())) {
            throw new BusinessException("auth.already_salon_member", ErrorCode.CONFLICT);
        }

        SalonMember member = new SalonMember();
        member.setSalonId(salonId);
        member.setProfessionalProfileId(request.professionalProfileId());
        member.setRole(request.role());
        return SalonMemberResponse.from(memberRepository.save(member));
    }

    public SalonMemberResponse updateRole(User owner, Long salonId, Long memberId, UpdateMemberRoleRequest request) {
        getSalonAndCheckOwner(owner, salonId);
        SalonMember member = getMemberAndCheckSalon(salonId, memberId);
        member.setRole(request.role());
        return SalonMemberResponse.from(memberRepository.save(member));
    }

    public void removeMember(User owner, Long salonId, Long memberId) {
        getSalonAndCheckOwner(owner, salonId);
        SalonMember member = getMemberAndCheckSalon(salonId, memberId);
        if (member.getRole() == SalonMemberRole.OWNER) {
            throw new BusinessException("auth.owner_cannot_be_removed", ErrorCode.BAD_REQUEST);
        }
        memberRepository.delete(member);
    }

    @Transactional(readOnly = true)
    public List<SalonMemberResponse> getMembers(Long salonId) {
        return memberRepository.findBySalonId(salonId).stream()
                .map(SalonMemberResponse::from).toList();
    }

    public SalonMemberResponse acceptInvitation(User professional, Long salonId) {
        ProfessionalProfile profile = profileRepository.findByUserId(professional.getId())
                .orElseThrow(() -> new ResourceNotFoundException("ProfessionalProfile", "userId", professional.getId()));
        SalonMember member = memberRepository.findBySalonIdAndProfessionalProfileId(salonId, profile.getId())
                .orElseThrow(() -> new BusinessException("auth.not_salon_member", ErrorCode.FORBIDDEN));
        if (member.getStatus() != MembershipStatus.INVITED) {
            throw new BusinessException("auth.invalid_invitation_status", ErrorCode.BAD_REQUEST);
        }
        member.setStatus(MembershipStatus.ACTIVE);
        member.setJoinedAt(Instant.now());
        return SalonMemberResponse.from(memberRepository.save(member));
    }

    private Salon getSalonAndCheckOwner(User owner, Long salonId) {
        Salon salon = salonRepository.findById(salonId)
                .orElseThrow(() -> new ResourceNotFoundException("Salon", "id", salonId));
        if (!salon.getOwnerId().equals(owner.getId())) {
            throw new BusinessException("auth.not_salon_owner", ErrorCode.FORBIDDEN);
        }
        return salon;
    }

    private SalonMember getMemberAndCheckSalon(Long salonId, Long memberId) {
        SalonMember member = memberRepository.findById(memberId)
                .orElseThrow(() -> new ResourceNotFoundException("SalonMember", "id", memberId));
        if (!member.getSalonId().equals(salonId)) {
            throw new BusinessException("auth.not_salon_member", ErrorCode.FORBIDDEN);
        }
        return member;
    }
}
