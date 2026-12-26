package com.beautyplatform.users.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.beautyplatform.auth.domain.RefreshTokenRepository;
import com.beautyplatform.integration.BaseIntegrationTest;
import com.beautyplatform.professionals.domain.ProfessionalProfileRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class UserRepositoryTest extends BaseIntegrationTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private ProfessionalProfileRepository profileRepository;

    @BeforeEach
    void setUp() {
        profileRepository.deleteAll();
        refreshTokenRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void findByEmail_returnsUser_whenExists() {
        User user = new User();
        user.setEmail("test@example.com");
        user.setPassword("hashed_password");
        user.setFirstName("Alice");
        user.setLastName("Doe");
        user.setRole(Role.CLIENT);
        userRepository.save(user);

        Optional<User> found = userRepository.findByEmail("test@example.com");

        assertThat(found).isPresent();
        assertThat(found.get().getEmail()).isEqualTo("test@example.com");
        assertThat(found.get().getFirstName()).isEqualTo("Alice");
        assertThat(found.get().getRole()).isEqualTo(Role.CLIENT);
        assertThat(found.get().isActive()).isTrue();
        assertThat(found.get().isEmailVerified()).isFalse();
    }

    @Test
    void findByEmail_returnsEmpty_whenNotExists() {
        Optional<User> found = userRepository.findByEmail("unknown@test.com");

        assertThat(found).isEmpty();
    }

    @Test
    void existsByEmail_returnsTrue_whenExists() {
        User user = new User();
        user.setEmail("exists@example.com");
        user.setPassword("hashed_password");
        user.setFirstName("Bob");
        user.setLastName("Smith");
        user.setRole(Role.PROFESSIONAL);
        userRepository.save(user);

        assertThat(userRepository.existsByEmail("exists@example.com")).isTrue();
        assertThat(userRepository.existsByEmail("nope@example.com")).isFalse();
    }
}
