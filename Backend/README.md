# Beauty Platform — Backend MVP

Plateforme SaaS hybride de coiffure pour le marché camerounais. Combine une marketplace (recherche et réservation de professionnelles) et un SaaS de gestion d'activité.

## Stack Technique

- **Java 21** / Spring Boot 3.4.1
- **PostgreSQL 16** + Flyway (migrations V1-V17)
- **Spring Security** + JWT (access 15min, refresh 7j)
- **Maven**, Docker, Docker Compose

## Prérequis

- Java 21+
- Maven 3.9+
- Docker + Docker Compose

## Démarrage Local

```bash
# 1. Copier le fichier d'environnement
cp Backend/.env.example Backend/.env

# 2. Démarrer PostgreSQL
cd Backend && docker compose up -d postgres

# 3. Lancer l'application
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

L'API est disponible sur `http://localhost:8080/api`.  
Swagger UI : `http://localhost:8080/api/swagger-ui.html`

## Structure du Projet

```
Backend/src/main/java/com/beautyplatform/
├── auth/           JWT auth, refresh tokens, password reset, email verification
├── users/          Entité User, profils, rôles
├── professionals/  ProfessionalProfile, KYC, score fiabilité
├── salons/         Salon, SalonMember, invitations
├── services/       HaircareService (8 catégories, prix FCFA)
├── portfolios/     Portfolio photos (URLs uniquement)
├── availabilities/ WeeklySchedule, exceptions, créneaux
├── bookings/       Booking avec SELECT FOR UPDATE anti-conflit
├── reviews/        Avis vérifiés (COMPLETED uniquement)
├── reliability/    Score fiabilité événements idempotents
├── notifications/  Notifications in-app persistantes
└── administration/ Endpoints admin + audit_logs
```

## Phases Implémentées

| Phase | Contenu |
|-------|---------|
| 1 | Fondation (Spring Boot, Flyway, i18n FR/EN, erreurs, health check) |
| 2 | Auth JWT, Users, ProfessionalProfile, KYC |
| 3 | Salons, Services, Portfolio |
| 4 | Disponibilités, Réservations (anti-double-booking) |
| 5 | Avis, Score de fiabilité |
| 6 | Notifications, Administration, Documentation |

## Tests

```bash
cd Backend && mvn test
# 164 tests, BUILD SUCCESS
```

## Documentation

- [Architecture](docs/architecture.md)
- [Référence API](docs/api-reference.md)
- [Règles Métier](docs/business-rules.md)
- [Sécurité](docs/security.md)
- [Déploiement](docs/deployment.md)
