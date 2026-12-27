package com.beautyplatform.salons.application;

import com.beautyplatform.common.exception.BusinessException;
import com.beautyplatform.common.exception.ErrorCode;
import com.beautyplatform.common.exception.ResourceNotFoundException;
import com.beautyplatform.salons.domain.Salon;
import com.beautyplatform.salons.domain.SalonRepository;
import com.beautyplatform.salons.presentation.dto.CreateSalonRequest;
import com.beautyplatform.salons.presentation.dto.SalonResponse;
import com.beautyplatform.salons.presentation.dto.UpdateSalonRequest;
import com.beautyplatform.users.domain.User;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class SalonService {

    private final SalonRepository salonRepository;

    public SalonService(SalonRepository salonRepository) {
        this.salonRepository = salonRepository;
    }

    public SalonResponse create(User owner, CreateSalonRequest request) {
        Salon salon = new Salon();
        salon.setOwnerId(owner.getId());
        salon.setName(request.name());
        salon.setDescription(request.description());
        salon.setLogo(request.logo());
        salon.setCity(request.city());
        salon.setNeighborhood(request.neighborhood());
        salon.setAddress(request.address());
        salon.setPhoneNumber(request.phoneNumber());
        return SalonResponse.from(salonRepository.save(salon));
    }

    @Transactional(readOnly = true)
    public SalonResponse getById(Long id) {
        return salonRepository.findById(id)
                .map(SalonResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Salon", "id", id));
    }

    @Transactional(readOnly = true)
    public Page<SalonResponse> list(Pageable pageable) {
        return salonRepository.findAll(pageable).map(SalonResponse::from);
    }

    @Transactional(readOnly = true)
    public List<SalonResponse> getByOwner(User user) {
        return salonRepository.findByOwnerId(user.getId()).stream()
                .map(SalonResponse::from).toList();
    }

    public SalonResponse update(User user, Long salonId, UpdateSalonRequest request) {
        Salon salon = salonRepository.findById(salonId)
                .orElseThrow(() -> new ResourceNotFoundException("Salon", "id", salonId));
        if (!salon.getOwnerId().equals(user.getId())) {
            throw new BusinessException("auth.not_salon_owner", ErrorCode.FORBIDDEN);
        }
        salon.setName(request.name());
        salon.setDescription(request.description());
        salon.setLogo(request.logo());
        salon.setCity(request.city());
        salon.setNeighborhood(request.neighborhood());
        salon.setAddress(request.address());
        salon.setPhoneNumber(request.phoneNumber());
        return SalonResponse.from(salonRepository.save(salon));
    }
}
