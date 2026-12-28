package com.beautyplatform.services.application;

import com.beautyplatform.common.exception.BusinessException;
import com.beautyplatform.common.exception.ErrorCode;
import com.beautyplatform.common.exception.ResourceNotFoundException;
import com.beautyplatform.professionals.domain.ProfessionalProfile;
import com.beautyplatform.professionals.domain.ProfessionalProfileRepository;
import com.beautyplatform.salons.domain.SalonMember;
import com.beautyplatform.salons.domain.SalonMemberRepository;
import com.beautyplatform.salons.domain.SalonMemberRole;
import com.beautyplatform.services.domain.HaircareService;
import com.beautyplatform.services.domain.HaircareServiceRepository;
import com.beautyplatform.services.domain.ServiceCategory;
import com.beautyplatform.services.domain.ServiceProviderType;
import com.beautyplatform.services.presentation.dto.CreateServiceRequest;
import com.beautyplatform.services.presentation.dto.ServiceResponse;
import com.beautyplatform.services.presentation.dto.UpdateServiceRequest;
import com.beautyplatform.users.domain.User;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class HaircareServiceService {

    private final HaircareServiceRepository serviceRepository;
    private final ProfessionalProfileRepository profileRepository;
    private final SalonMemberRepository salonMemberRepository;

    public HaircareServiceService(HaircareServiceRepository serviceRepository,
                                   ProfessionalProfileRepository profileRepository,
                                   SalonMemberRepository salonMemberRepository) {
        this.serviceRepository = serviceRepository;
        this.profileRepository = profileRepository;
        this.salonMemberRepository = salonMemberRepository;
    }

    public ServiceResponse create(User user, CreateServiceRequest request) {
        validatePriceAndDuration(request.price(), request.durationMinutes());
        checkOwnership(user, request.providerType(), request.providerId());

        HaircareService svc = new HaircareService();
        svc.setName(request.name());
        svc.setDescription(request.description());
        svc.setCategory(request.category());
        svc.setPrice(request.price());
        svc.setCurrency(request.currency() != null ? request.currency() : "XAF");
        svc.setDurationMinutes(request.durationMinutes());
        svc.setImageUrl(request.imageUrl());
        svc.setProviderType(request.providerType());
        svc.setProviderId(request.providerId());
        return ServiceResponse.from(serviceRepository.save(svc));
    }

    public ServiceResponse update(User user, Long serviceId, UpdateServiceRequest request) {
        HaircareService svc = serviceRepository.findById(serviceId)
                .orElseThrow(() -> new ResourceNotFoundException("Service", "id", serviceId));
        validatePriceAndDuration(request.price(), request.durationMinutes());
        checkOwnership(user, svc.getProviderType(), svc.getProviderId());

        svc.setName(request.name());
        svc.setDescription(request.description());
        svc.setCategory(request.category());
        svc.setPrice(request.price());
        if (request.currency() != null) svc.setCurrency(request.currency());
        svc.setDurationMinutes(request.durationMinutes());
        svc.setImageUrl(request.imageUrl());
        return ServiceResponse.from(serviceRepository.save(svc));
    }

    public void delete(User user, Long serviceId) {
        HaircareService svc = serviceRepository.findById(serviceId)
                .orElseThrow(() -> new ResourceNotFoundException("Service", "id", serviceId));
        checkOwnership(user, svc.getProviderType(), svc.getProviderId());
        svc.setActive(false);
        serviceRepository.save(svc);
    }

    @Transactional(readOnly = true)
    public Page<ServiceResponse> listByProvider(ServiceProviderType type, Long providerId, Pageable pageable) {
        return serviceRepository.findByProviderTypeAndProviderIdAndActiveTrue(type, providerId, pageable)
                .map(ServiceResponse::from);
    }

    @Transactional(readOnly = true)
    public Page<ServiceResponse> listByCategory(ServiceCategory category, Pageable pageable) {
        return serviceRepository.findByCategoryAndActiveTrue(category, pageable).map(ServiceResponse::from);
    }

    @Transactional(readOnly = true)
    public ServiceResponse getById(Long id) {
        return serviceRepository.findById(id)
                .map(ServiceResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Service", "id", id));
    }

    private void validatePriceAndDuration(Long price, Integer duration) {
        if (price != null && price <= 0) {
            throw new BusinessException("service.invalid_price", ErrorCode.BAD_REQUEST);
        }
        if (duration != null && duration <= 0) {
            throw new BusinessException("service.invalid_duration", ErrorCode.BAD_REQUEST);
        }
    }

    private void checkOwnership(User user, ServiceProviderType providerType, Long providerId) {
        if (providerType == ServiceProviderType.PROFESSIONAL) {
            ProfessionalProfile profile = profileRepository.findById(providerId)
                    .orElseThrow(() -> new ResourceNotFoundException("ProfessionalProfile", "id", providerId));
            if (!profile.getUserId().equals(user.getId())) {
                throw new BusinessException("auth.not_service_owner", ErrorCode.FORBIDDEN);
            }
        } else {
            Optional<ProfessionalProfile> userProfile = profileRepository.findByUserId(user.getId());
            boolean isAuthorized = userProfile.isPresent() &&
                    salonMemberRepository.findBySalonIdAndProfessionalProfileId(providerId, userProfile.get().getId())
                            .map(m -> m.getStatus() == com.beautyplatform.salons.domain.MembershipStatus.ACTIVE
                                    && (m.getRole() == SalonMemberRole.OWNER || m.getRole() == SalonMemberRole.MANAGER))
                            .orElse(false);
            if (!isAuthorized) {
                throw new BusinessException("auth.not_service_owner", ErrorCode.FORBIDDEN);
            }
        }
    }
}
