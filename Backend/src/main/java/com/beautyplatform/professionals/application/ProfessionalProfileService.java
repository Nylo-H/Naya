package com.beautyplatform.professionals.application;

import com.beautyplatform.common.exception.BusinessException;
import com.beautyplatform.common.exception.ErrorCode;
import com.beautyplatform.common.exception.ResourceNotFoundException;
import com.beautyplatform.professionals.domain.ProfessionalProfile;
import com.beautyplatform.professionals.domain.ProfessionalProfileRepository;
import com.beautyplatform.professionals.domain.ProfessionalStatus;
import com.beautyplatform.professionals.presentation.dto.CreateProfessionalProfileRequest;
import com.beautyplatform.professionals.presentation.dto.ProfessionalProfileResponse;
import com.beautyplatform.professionals.presentation.dto.UpdateProfessionalProfileRequest;
import com.beautyplatform.users.domain.Role;
import com.beautyplatform.users.domain.User;
import com.beautyplatform.users.domain.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ProfessionalProfileService {

    private final ProfessionalProfileRepository profileRepository;
    private final UserRepository userRepository;

    public ProfessionalProfileService(ProfessionalProfileRepository profileRepository,
                                       UserRepository userRepository) {
        this.profileRepository = profileRepository;
        this.userRepository = userRepository;
    }

    public ProfessionalProfileResponse create(User user, CreateProfessionalProfileRequest request) {
        if (profileRepository.existsByUserId(user.getId())) {
            throw new BusinessException("auth.profile_already_exists", ErrorCode.CONFLICT);
        }

        ProfessionalProfile profile = new ProfessionalProfile();
        profile.setUserId(user.getId());
        profile.setDisplayName(request.displayName());
        profile.setBiography(request.biography());
        profile.setProfilePhoto(request.profilePhoto());
        profile.setCity(request.city());
        profile.setNeighborhood(request.neighborhood());
        profile.setProfessionalStatus(request.professionalStatus());
        profile.setExperienceYears(request.experienceYears());

        profile = profileRepository.save(profile);

        user.setRole(Role.PROFESSIONAL);
        userRepository.save(user);

        return ProfessionalProfileResponse.from(profile);
    }

    @Transactional(readOnly = true)
    public ProfessionalProfileResponse getById(Long id) {
        return profileRepository.findById(id)
                .map(ProfessionalProfileResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("ProfessionalProfile", "id", id));
    }

    @Transactional(readOnly = true)
    public ProfessionalProfileResponse getByUserId(Long userId) {
        return profileRepository.findByUserId(userId)
                .map(ProfessionalProfileResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("ProfessionalProfile", "userId", userId));
    }

    @Transactional(readOnly = true)
    public Page<ProfessionalProfileResponse> list(Pageable pageable) {
        return profileRepository.findAll(pageable).map(ProfessionalProfileResponse::from);
    }

    public ProfessionalProfileResponse update(User user, Long profileId, UpdateProfessionalProfileRequest request) {
        ProfessionalProfile profile = profileRepository.findById(profileId)
                .orElseThrow(() -> new ResourceNotFoundException("ProfessionalProfile", "id", profileId));

        if (!profile.getUserId().equals(user.getId())) {
            throw new BusinessException("auth.not_profile_owner", ErrorCode.FORBIDDEN);
        }

        profile.setDisplayName(request.displayName());
        profile.setBiography(request.biography());
        profile.setProfilePhoto(request.profilePhoto());
        profile.setCity(request.city());
        profile.setNeighborhood(request.neighborhood());
        profile.setExperienceYears(request.experienceYears());

        return ProfessionalProfileResponse.from(profileRepository.save(profile));
    }

    public void updateStatus(User user, ProfessionalStatus newStatus) {
        ProfessionalProfile profile = profileRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("ProfessionalProfile", "userId", user.getId()));
        profile.transitionStatus(newStatus);
        profileRepository.save(profile);
    }
}
