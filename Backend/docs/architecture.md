# Architecture

## Monolithe Modulaire

Le backend est un monolithe modulaire Spring Boot. Chaque domaine métier est un package indépendant avec ses propres couches `domain/`, `application/`, `presentation/`.

## Modules et Responsabilités

| Module | Responsabilité |
|--------|---------------|
| `auth` | JWT, refresh tokens, password reset, email verification |
| `users` | Entité User, rôles, profil de base |
| `professionals` | ProfessionalProfile, KYC (3 documents), transitions de statut |
| `salons` | Salon CRUD, SalonMember (rôles OWNER/MANAGER/STYLIST) |
| `services` | HaircareService (catégories, prix FCFA, provider PROFESSIONAL/SALON) |
| `portfolios` | Photos de réalisations (URLs vers stockage externe) |
| `availabilities` | WeeklySchedule, exceptions ponctuelles, calcul créneaux libres |
| `bookings` | Booking avec verrou pessimiste anti-doublon |
| `reviews` | Avis vérifiés sur réservations COMPLETED |
| `reliability` | ReliabilityEvent idempotents, score 0-5, NEW_PROFILE |
| `notifications` | Notifications in-app persistantes, extensibles SMS/PUSH |
| `administration` | Endpoints admin, audit_logs |
| `common` | ApiResponse, GlobalExceptionHandler, SecurityConfig, BaseEntity |

## Dépendances Inter-Modules

```
auth ──────────────────────────> users
professionals ─────────────────> users
salons ────────────────────────> users, professionals
services ──────────────────────> professionals, salons
portfolios ────────────────────> professionals, services
availabilities ────────────────> professionals, salons
bookings ──────────────────────> services, professionals, availabilities
                                  ──> reliability (REQUIRES_NEW)
                                  ──> notifications (optional)
reviews ───────────────────────> bookings
                                  ──> reliability (REQUIRES_NEW)
reliability ───────────────────> professionals, reviews
notifications ─────────────────> users
administration ────────────────> users, professionals, salons, reviews, bookings
```

## Décisions Architecturales Clés

- **UUID pour les références de réservation** — `booking.reference` (UUID v4), jamais exposer l'`id` numérique aux clients
- **SELECT FOR UPDATE** (`@Lock(PESSIMISTIC_WRITE)`) pour l'anti-doublon des réservations
- **REQUIRES_NEW** sur `recordEvent()` et `notify()` — isolation transactionnelle, évite la corruption de la transaction appelante
- **`@Autowired(required=false)`** pour les dépendances circulaires (ReliabilityService, NotificationService injectés dans BookingService/ReviewService)
- **Snapshots prix/durée** dans Booking — le prix au moment de la réservation, insensible aux changements tarifaires ultérieurs
- **i18n FR/EN** via `Accept-Language` header — français par défaut
- **Flyway `validate`** en production — le schéma ne peut pas dériver
