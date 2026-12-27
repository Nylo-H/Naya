package com.beautyplatform.integration;

import com.beautyplatform.auth.domain.RefreshTokenRepository;
import com.beautyplatform.professionals.domain.KycDocumentRepository;
import com.beautyplatform.professionals.domain.KycSubmissionRepository;
import com.beautyplatform.professionals.domain.ProfessionalProfileRepository;
import com.beautyplatform.salons.domain.SalonMemberRepository;
import com.beautyplatform.salons.domain.SalonRepository;
import com.beautyplatform.availabilities.domain.AvailabilityExceptionRepository;
import com.beautyplatform.availabilities.domain.DayOfWeekSlotRepository;
import com.beautyplatform.availabilities.domain.WeeklyScheduleRepository;
import com.beautyplatform.bookings.domain.BookingRepository;
import com.beautyplatform.administration.domain.AuditLogRepository;
import com.beautyplatform.notifications.domain.NotificationRepository;
import com.beautyplatform.reliability.domain.ReliabilityEventRepository;
import com.beautyplatform.reviews.domain.ReviewRepository;
import com.beautyplatform.portfolios.domain.PortfolioItemRepository;
import com.beautyplatform.services.domain.HaircareServiceRepository;
import com.beautyplatform.users.domain.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
public abstract class BaseIntegrationTest {

    @LocalServerPort
    protected int port;

    @Autowired protected UserRepository userRepository;
    @Autowired protected RefreshTokenRepository refreshTokenRepository;
    @Autowired protected ProfessionalProfileRepository profileRepository;
    @Autowired protected KycSubmissionRepository kycSubmissionRepository;
    @Autowired protected KycDocumentRepository kycDocumentRepository;
    @Autowired protected SalonMemberRepository salonMemberRepository;
    @Autowired protected SalonRepository salonRepository;
    @Autowired protected HaircareServiceRepository haircareServiceRepository;
    @Autowired protected PortfolioItemRepository portfolioItemRepository;
    @Autowired protected WeeklyScheduleRepository weeklyScheduleRepository;
    @Autowired protected DayOfWeekSlotRepository dayOfWeekSlotRepository;
    @Autowired protected AvailabilityExceptionRepository availabilityExceptionRepository;
    @Autowired protected BookingRepository bookingRepository;
    @Autowired protected ReviewRepository reviewRepository;
    @Autowired protected ReliabilityEventRepository reliabilityEventRepository;
    @Autowired protected NotificationRepository notificationRepository;
    @Autowired protected AuditLogRepository auditLogRepository;

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        // Uses the Docker Compose PostgreSQL instance running on port 5433
        // Testcontainers is not used due to Docker Desktop 4.90+ API incompatibility
        // When Testcontainers compatibility is restored, switch back to @Container approach
        String dbPort = System.getenv("DB_PORT") != null ? System.getenv("DB_PORT") : "5433";
        registry.add("spring.datasource.url",
                () -> "jdbc:postgresql://localhost:" + dbPort + "/beautyplatform");
        registry.add("spring.datasource.username", () -> "beautyplatform");
        registry.add("spring.datasource.password", () -> "beautyplatform");
    }

    protected String baseUrl() {
        return "http://localhost:" + port + "/api";
    }

    protected void cleanDatabase() {
        // Notifications, audit logs, reviews, reliability events, bookings first
        auditLogRepository.deleteAll();
        notificationRepository.deleteAll();
        reliabilityEventRepository.deleteAll();
        reviewRepository.deleteAll();
        bookingRepository.deleteAll();
        kycDocumentRepository.deleteAll();
        kycSubmissionRepository.deleteAll();
        haircareServiceRepository.deleteAll();
        portfolioItemRepository.deleteAll();
        availabilityExceptionRepository.deleteAll();
        dayOfWeekSlotRepository.deleteAll();
        weeklyScheduleRepository.deleteAll();
        salonMemberRepository.deleteAll();
        salonRepository.deleteAll();
        profileRepository.deleteAll();
        refreshTokenRepository.deleteAll();
        userRepository.deleteAll();
    }
}
