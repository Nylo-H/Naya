package com.beautyplatform.portfolios.application;

import com.beautyplatform.common.exception.BusinessException;
import com.beautyplatform.common.exception.ErrorCode;
import com.beautyplatform.common.exception.ResourceNotFoundException;
import com.beautyplatform.portfolios.domain.PortfolioItem;
import com.beautyplatform.portfolios.domain.PortfolioItemRepository;
import com.beautyplatform.portfolios.presentation.dto.CreatePortfolioItemRequest;
import com.beautyplatform.portfolios.presentation.dto.PortfolioItemResponse;
import com.beautyplatform.portfolios.presentation.dto.UpdatePortfolioItemRequest;
import com.beautyplatform.professionals.domain.ProfessionalProfile;
import com.beautyplatform.professionals.domain.ProfessionalProfileRepository;
import com.beautyplatform.services.domain.ServiceCategory;
import com.beautyplatform.users.domain.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class PortfolioService {

    private final PortfolioItemRepository portfolioRepository;
    private final ProfessionalProfileRepository profileRepository;

    public PortfolioService(PortfolioItemRepository portfolioRepository,
                             ProfessionalProfileRepository profileRepository) {
        this.portfolioRepository = portfolioRepository;
        this.profileRepository = profileRepository;
    }

    public PortfolioItemResponse create(User user, CreatePortfolioItemRequest request) {
        ProfessionalProfile profile = getProfileForUser(user);

        PortfolioItem item = new PortfolioItem();
        item.setProfessionalProfileId(profile.getId());
        item.setTitle(request.title());
        item.setDescription(request.description());
        item.setImageUrl(request.imageUrl());
        item.setCategory(request.category());
        return PortfolioItemResponse.from(portfolioRepository.save(item));
    }

    public PortfolioItemResponse update(User user, Long itemId, UpdatePortfolioItemRequest request) {
        PortfolioItem item = portfolioRepository.findById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("PortfolioItem", "id", itemId));
        checkOwnership(user, item);

        item.setTitle(request.title());
        item.setDescription(request.description());
        item.setImageUrl(request.imageUrl());
        item.setCategory(request.category());
        return PortfolioItemResponse.from(portfolioRepository.save(item));
    }

    public void delete(User user, Long itemId) {
        PortfolioItem item = portfolioRepository.findById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("PortfolioItem", "id", itemId));
        checkOwnership(user, item);
        portfolioRepository.delete(item);
    }

    @Transactional(readOnly = true)
    public Page<PortfolioItemResponse> listByProfile(Long profileId, ServiceCategory category, Pageable pageable) {
        if (category != null) {
            return portfolioRepository.findByProfessionalProfileIdAndCategory(profileId, category, pageable)
                    .map(PortfolioItemResponse::from);
        }
        return portfolioRepository.findByProfessionalProfileId(profileId, pageable)
                .map(PortfolioItemResponse::from);
    }

    @Transactional(readOnly = true)
    public PortfolioItemResponse getById(Long id) {
        return portfolioRepository.findById(id)
                .map(PortfolioItemResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("PortfolioItem", "id", id));
    }

    private ProfessionalProfile getProfileForUser(User user) {
        return profileRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("ProfessionalProfile", "userId", user.getId()));
    }

    private void checkOwnership(User user, PortfolioItem item) {
        ProfessionalProfile ownProfile = getProfileForUser(user);
        if (!item.getProfessionalProfileId().equals(ownProfile.getId())) {
            throw new BusinessException("auth.not_portfolio_owner", ErrorCode.FORBIDDEN);
        }
    }
}
