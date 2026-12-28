package com.beautyplatform.portfolios.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.beautyplatform.common.exception.BusinessException;
import com.beautyplatform.portfolios.domain.PortfolioItem;
import com.beautyplatform.portfolios.domain.PortfolioItemRepository;
import com.beautyplatform.portfolios.presentation.dto.CreatePortfolioItemRequest;
import com.beautyplatform.portfolios.presentation.dto.PortfolioItemResponse;
import com.beautyplatform.portfolios.presentation.dto.UpdatePortfolioItemRequest;
import com.beautyplatform.professionals.domain.ProfessionalProfile;
import com.beautyplatform.professionals.domain.ProfessionalProfileRepository;
import com.beautyplatform.services.domain.ServiceCategory;
import com.beautyplatform.users.domain.Role;
import com.beautyplatform.users.domain.User;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class PortfolioServiceTest {

    @Mock private PortfolioItemRepository portfolioRepository;
    @Mock private ProfessionalProfileRepository profileRepository;

    private PortfolioService portfolioService;

    @BeforeEach
    void setUp() {
        portfolioService = new PortfolioService(portfolioRepository, profileRepository);
    }

    private User createUser(long id) {
        User user = new User(); user.setId(id); user.setRole(Role.PROFESSIONAL); return user;
    }

    private ProfessionalProfile createProfile(long profileId, long userId) {
        ProfessionalProfile p = new ProfessionalProfile(); p.setId(profileId); p.setUserId(userId); return p;
    }

    @Test
    void create_addsItem_toOwnProfile() {
        User user = createUser(1L);
        ProfessionalProfile profile = createProfile(10L, 1L);
        CreatePortfolioItemRequest req = new CreatePortfolioItemRequest(
                "Tresses Box", "Belle réalisation", "https://cdn/image.jpg", ServiceCategory.TRESSES);

        when(profileRepository.findByUserId(1L)).thenReturn(Optional.of(profile));
        when(portfolioRepository.save(any(PortfolioItem.class))).thenAnswer(inv -> {
            PortfolioItem item = inv.getArgument(0); item.setId(1L); return item;
        });

        PortfolioItemResponse resp = portfolioService.create(user, req);

        assertThat(resp.title()).isEqualTo("Tresses Box");
        assertThat(resp.imageUrl()).isEqualTo("https://cdn/image.jpg");
        verify(portfolioRepository).save(any(PortfolioItem.class));
    }

    @Test
    void update_throwsForbidden_whenNotOwner() {
        User user = createUser(1L);
        ProfessionalProfile ownProfile = createProfile(10L, 1L);
        PortfolioItem item = new PortfolioItem();
        item.setId(5L);
        item.setProfessionalProfileId(99L); // belongs to another profile

        when(portfolioRepository.findById(5L)).thenReturn(Optional.of(item));
        when(profileRepository.findByUserId(1L)).thenReturn(Optional.of(ownProfile));

        UpdatePortfolioItemRequest req = new UpdatePortfolioItemRequest(
                "Updated", null, "https://cdn/new.jpg", null);

        assertThatThrownBy(() -> portfolioService.update(user, 5L, req))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getMessageKey()).isEqualTo("auth.not_portfolio_owner"));
    }

    @Test
    void delete_throwsForbidden_whenNotOwner() {
        User user = createUser(1L);
        ProfessionalProfile ownProfile = createProfile(10L, 1L);
        PortfolioItem item = new PortfolioItem();
        item.setId(5L);
        item.setProfessionalProfileId(99L);

        when(portfolioRepository.findById(5L)).thenReturn(Optional.of(item));
        when(profileRepository.findByUserId(1L)).thenReturn(Optional.of(ownProfile));

        assertThatThrownBy(() -> portfolioService.delete(user, 5L))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getMessageKey()).isEqualTo("auth.not_portfolio_owner"));
    }

    @Test
    void list_filtersByCategory_whenProvided() {
        when(portfolioRepository.findByProfessionalProfileIdAndCategory(10L, ServiceCategory.TRESSES, Pageable.unpaged()))
                .thenReturn(Page.empty());

        Page<PortfolioItemResponse> result = portfolioService.listByProfile(10L, ServiceCategory.TRESSES, Pageable.unpaged());

        assertThat(result).isEmpty();
        verify(portfolioRepository).findByProfessionalProfileIdAndCategory(10L, ServiceCategory.TRESSES, Pageable.unpaged());
    }
}
