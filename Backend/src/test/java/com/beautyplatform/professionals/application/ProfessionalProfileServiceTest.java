package com.beautyplatform.professionals.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.beautyplatform.common.exception.BusinessException;
import com.beautyplatform.professionals.domain.ProfessionalProfile;
import com.beautyplatform.professionals.domain.ProfessionalProfileRepository;
import com.beautyplatform.professionals.domain.ProfessionalStatus;
import com.beautyplatform.professionals.domain.VerificationStatus;
import com.beautyplatform.professionals.presentation.dto.CreateProfessionalProfileRequest;
import com.beautyplatform.professionals.presentation.dto.ProfessionalProfileResponse;
import com.beautyplatform.professionals.presentation.dto.UpdateProfessionalProfileRequest;
import com.beautyplatform.users.domain.Role;
import com.beautyplatform.users.domain.User;
import com.beautyplatform.users.domain.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ProfessionalProfileServiceTest {

    @Mock private ProfessionalProfileRepository profileRepository;
    @Mock private UserRepository userRepository;

    private ProfessionalProfileService service;

    @BeforeEach
    void setUp() {
        service = new ProfessionalProfileService(profileRepository, userRepository);
    }

    private User createUser(long id) {
        User user = new User();
        user.setId(id);
        user.setEmail("alice@example.com");
        user.setRole(Role.CLIENT);
        user.setActive(true);
        return user;
    }

    @Test
    void create_createsProfile_andSetsRoleToProfessional() {
        User user = createUser(1L);
        CreateProfessionalProfileRequest req = new CreateProfessionalProfileRequest(
                "Alice Pro", "Bio", null, "Yaoundé", null, ProfessionalStatus.STUDENT, 2);

        when(profileRepository.existsByUserId(1L)).thenReturn(false);
        when(profileRepository.save(any(ProfessionalProfile.class))).thenAnswer(inv -> {
            ProfessionalProfile p = inv.getArgument(0);
            p.setId(1L);
            return p;
        });
        when(userRepository.save(user)).thenReturn(user);

        ProfessionalProfileResponse response = service.create(user, req);

        assertThat(response.displayName()).isEqualTo("Alice Pro");
        assertThat(response.professionalStatus()).isEqualTo("STUDENT");
        assertThat(user.getRole()).isEqualTo(Role.PROFESSIONAL);
        verify(userRepository).save(user);
    }

    @Test
    void create_throwsConflict_whenProfileExists() {
        User user = createUser(1L);
        CreateProfessionalProfileRequest req = new CreateProfessionalProfileRequest(
                "Alice Pro", null, null, "Yaoundé", null, ProfessionalStatus.STUDENT, null);

        when(profileRepository.existsByUserId(1L)).thenReturn(true);

        assertThatThrownBy(() -> service.create(user, req))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getMessageKey()).isEqualTo("auth.profile_already_exists"));
    }

    @Test
    void transitionStatus_studentToIndependent_succeeds() {
        User user = createUser(1L);
        ProfessionalProfile profile = new ProfessionalProfile();
        profile.setId(1L);
        profile.setUserId(1L);
        profile.setProfessionalStatus(ProfessionalStatus.STUDENT);

        when(profileRepository.findByUserId(1L)).thenReturn(Optional.of(profile));
        when(profileRepository.save(any())).thenReturn(profile);

        service.updateStatus(user, ProfessionalStatus.INDEPENDENT);

        assertThat(profile.getProfessionalStatus()).isEqualTo(ProfessionalStatus.INDEPENDENT);
    }

    @Test
    void transitionStatus_independentToStudent_throwsException() {
        User user = createUser(1L);
        ProfessionalProfile profile = new ProfessionalProfile();
        profile.setId(1L);
        profile.setUserId(1L);
        profile.setProfessionalStatus(ProfessionalStatus.INDEPENDENT);

        when(profileRepository.findByUserId(1L)).thenReturn(Optional.of(profile));

        assertThatThrownBy(() -> service.updateStatus(user, ProfessionalStatus.STUDENT))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getMessageKey()).isEqualTo("auth.invalid_status_transition"));
    }

    @Test
    void update_throwsForbidden_whenNotOwner() {
        User user = createUser(1L);
        ProfessionalProfile profile = new ProfessionalProfile();
        profile.setId(2L);
        profile.setUserId(99L);

        when(profileRepository.findById(2L)).thenReturn(Optional.of(profile));

        UpdateProfessionalProfileRequest req = new UpdateProfessionalProfileRequest(
                "New Name", null, null, "Douala", null, null);

        assertThatThrownBy(() -> service.update(user, 2L, req))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getMessageKey()).isEqualTo("auth.not_profile_owner"));
    }
}
