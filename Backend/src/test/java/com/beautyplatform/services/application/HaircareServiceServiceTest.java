package com.beautyplatform.services.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.beautyplatform.common.exception.BusinessException;
import com.beautyplatform.professionals.domain.ProfessionalProfile;
import com.beautyplatform.professionals.domain.ProfessionalProfileRepository;
import com.beautyplatform.salons.domain.SalonMember;
import com.beautyplatform.salons.domain.SalonMemberRepository;
import com.beautyplatform.salons.domain.SalonMemberRole;
import com.beautyplatform.salons.domain.MembershipStatus;
import com.beautyplatform.services.domain.HaircareService;
import com.beautyplatform.services.domain.HaircareServiceRepository;
import com.beautyplatform.services.domain.ServiceCategory;
import com.beautyplatform.services.domain.ServiceProviderType;
import com.beautyplatform.services.presentation.dto.CreateServiceRequest;
import com.beautyplatform.services.presentation.dto.ServiceResponse;
import com.beautyplatform.users.domain.Role;
import com.beautyplatform.users.domain.User;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class HaircareServiceServiceTest {

    @Mock private HaircareServiceRepository serviceRepository;
    @Mock private ProfessionalProfileRepository profileRepository;
    @Mock private SalonMemberRepository salonMemberRepository;

    private HaircareServiceService service;

    @BeforeEach
    void setUp() {
        service = new HaircareServiceService(serviceRepository, profileRepository, salonMemberRepository);
    }

    private User createUser(long id) {
        User user = new User(); user.setId(id); user.setRole(Role.PROFESSIONAL); return user;
    }

    private ProfessionalProfile createProfile(long profileId, long userId) {
        ProfessionalProfile p = new ProfessionalProfile(); p.setId(profileId); p.setUserId(userId); return p;
    }

    private CreateServiceRequest validRequest(ServiceProviderType type, Long providerId) {
        return new CreateServiceRequest("Tresses Box", "Description", ServiceCategory.TRESSES,
                5000L, "XAF", 120, null, type, providerId);
    }

    @Test
    void create_forProfessional_success() {
        User user = createUser(1L);
        ProfessionalProfile profile = createProfile(10L, 1L);

        when(profileRepository.findById(10L)).thenReturn(Optional.of(profile));
        when(serviceRepository.save(any(HaircareService.class))).thenAnswer(inv -> {
            HaircareService s = inv.getArgument(0); s.setId(1L); return s;
        });

        ServiceResponse resp = service.create(user, validRequest(ServiceProviderType.PROFESSIONAL, 10L));

        assertThat(resp.name()).isEqualTo("Tresses Box");
        assertThat(resp.price()).isEqualTo(5000L);
    }

    @Test
    void create_throwsForbidden_whenProfessionalOwnsOtherProfile() {
        User user = createUser(1L);
        ProfessionalProfile otherProfile = createProfile(99L, 42L); // belongs to user 42

        when(profileRepository.findById(99L)).thenReturn(Optional.of(otherProfile));

        assertThatThrownBy(() -> service.create(user, validRequest(ServiceProviderType.PROFESSIONAL, 99L)))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getMessageKey()).isEqualTo("auth.not_service_owner"));
    }

    @Test
    void create_throwsForbidden_whenNonMemberCreatesForSalon() {
        User user = createUser(1L);

        // User has no profile → not a salon member
        when(profileRepository.findByUserId(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(user, validRequest(ServiceProviderType.SALON, 5L)))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getMessageKey()).isEqualTo("auth.not_service_owner"));
    }

    @Test
    void create_throwsBadRequest_withNegativePrice() {
        User user = createUser(1L);
        CreateServiceRequest badRequest = new CreateServiceRequest("Tresses", null,
                ServiceCategory.TRESSES, -100L, "XAF", 60, null, ServiceProviderType.PROFESSIONAL, 10L);

        assertThatThrownBy(() -> service.create(user, badRequest))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getMessageKey()).isEqualTo("service.invalid_price"));
    }

    @Test
    void delete_throwsForbidden_whenNotOwner() {
        User user = createUser(1L);
        HaircareService svc = new HaircareService();
        svc.setId(1L); svc.setProviderType(ServiceProviderType.PROFESSIONAL); svc.setProviderId(99L);
        ProfessionalProfile otherProfile = createProfile(99L, 42L);

        when(serviceRepository.findById(1L)).thenReturn(Optional.of(svc));
        when(profileRepository.findById(99L)).thenReturn(Optional.of(otherProfile));

        assertThatThrownBy(() -> service.delete(user, 1L))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getMessageKey()).isEqualTo("auth.not_service_owner"));
    }
}
