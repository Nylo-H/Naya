# Phase 2 — Authentification, Utilisateurs et Profils Professionnels

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Livrer l'authentification JWT complète (inscription, connexion, refresh tokens, récupération mot de passe, vérification email), la gestion des utilisateurs avec rôles, les profils professionnels avec transitions de statut, et la vérification KYC (upload documents + revue admin).

**Architecture:** Module `auth` (JWT, tokens, controllers auth), module `users` (entité User, rôles, repository, service), module `professionals` (ProfessionalProfile, transitions de statut, KYC). Le JWT filter s'intègre dans le `SecurityConfig` existant. Les refresh tokens sont persistés en base. BCrypt pour le hashage. KYC : upload de métadonnées de documents (CNI, certificat professionnel, photo selfie) avec URLs vers un stockage externe abstrait, revue manuelle par admin.

**Tech Stack:** Spring Security, JJWT 0.12.x (io.jsonwebtoken), BCrypt (PasswordEncoder), Flyway migrations V3-V7, Spring Data JPA.

**Spec:** Cahier des charges sections 5 (Authentification), 6 (Profils professionnels), 19 (Sécurité).

## Global Constraints

- Java 21, Spring Boot 3.4.1, PostgreSQL 16, Flyway
- `spring.jpa.hibernate.ddl-auto=validate` — toute table doit être créée par migration
- API versionnée sous `/api/v1`
- Bilingue FR (défaut) / EN via `Accept-Language`
- JWT Access Token : durée courte (15 min), signé HMAC-SHA256
- Refresh Token : durée longue (7 jours), stocké en base, révocable
- Mots de passe hashés avec BCrypt (minimum 8 caractères)
- Pas de tokens dans les logs
- Toutes les réponses au format `ApiResponse<T>`
- Tests obligatoires pour chaque fonctionnalité

## Review Focus

1. **Refresh token réutilisé après révocation** — doit retourner 401, pas un nouveau access token. Test ajouté à Task 3.
2. **Utilisateur avec email déjà existant s'inscrit** — doit retourner 409 CONFLICT avec message localisé, pas un 500 SQL duplicate key. Test ajouté à Task 2.
3. **JWT expiré présenté sur un endpoint protégé** — doit retourner 401 avec body JSON ApiResponse, pas une page HTML Spring ou un 403. Test ajouté à Task 4.
4. **Transition de statut professionnel invalide (ex: INDEPENDENT → STUDENT)** — doit être refusée avec message d'erreur explicite. Test ajouté à Task 6.
5. **Accès au profil professionnel d'un autre utilisateur en modification** — doit retourner 403, pas permettre la modification (IDOR). Test ajouté à Task 6.
6. **Soumission KYC sans tous les documents requis** — doit retourner 400 avec indication des documents manquants, pas accepter une soumission partielle. Test ajouté à Task 7.
7. **Admin approuve un KYC et le VerificationStatus du profil passe à VERIFIED** — la transition doit être atomique. Test ajouté à Task 7.

---

## File Structure

```
Backend/src/main/java/com/beautyplatform/
├── users/
│   ├── domain/
│   │   ├── User.java                    (entité JPA)
│   │   ├── Role.java                    (enum)
│   │   └── UserRepository.java          (interface Spring Data)
│   ├── application/
│   │   └── UserService.java             (gestion profil utilisateur)
│   └── presentation/
│       ├── UserController.java          (GET/PUT /v1/users/me)
│       └── dto/
│           ├── UserResponse.java
│           └── UpdateUserRequest.java
├── auth/
│   ├── domain/
│   │   ├── RefreshToken.java            (entité JPA)
│   │   └── RefreshTokenRepository.java
│   ├── application/
│   │   ├── AuthService.java             (register, login, refresh, logout)
│   │   └── JwtService.java              (generate, validate, extract claims)
│   ├── infrastructure/
│   │   ├── JwtAuthenticationFilter.java (OncePerRequestFilter)
│   │   └── JwtAuthenticationEntryPoint.java (401 en ApiResponse JSON)
│   └── presentation/
│       ├── AuthController.java          (POST /v1/auth/*)
│       └── dto/
│           ├── RegisterRequest.java
│           ├── LoginRequest.java
│           ├── AuthResponse.java
│           ├── RefreshTokenRequest.java
│           ├── ForgotPasswordRequest.java
│           ├── ResetPasswordRequest.java
│           └── VerifyEmailRequest.java
├── professionals/
│   ├── domain/
│   │   ├── ProfessionalProfile.java     (entité JPA)
│   │   ├── ProfessionalStatus.java      (enum)
│   │   ├── VerificationStatus.java      (enum)
│   │   └── ProfessionalProfileRepository.java
│   ├── application/
│   │   └── ProfessionalProfileService.java
│   └── presentation/
│       ├── ProfessionalProfileController.java
│       └── dto/
│           ├── CreateProfessionalProfileRequest.java
│           ├── UpdateProfessionalProfileRequest.java
│           └── ProfessionalProfileResponse.java
├── professionals/ (suite)
│   ├── domain/
│   │   ├── KycDocument.java             (entité JPA)
│   │   ├── KycDocumentType.java         (enum)
│   │   ├── KycSubmission.java           (entité JPA)
│   │   ├── KycSubmissionStatus.java     (enum)
│   │   ├── KycSubmissionRepository.java
│   │   └── KycDocumentRepository.java
│   ├── application/
│   │   └── KycService.java
│   └── presentation/
│       ├── KycController.java           (POST /v1/professionals/me/kyc)
│       └── dto/
│           ├── KycSubmissionRequest.java
│           ├── KycDocumentRequest.java
│           ├── KycSubmissionResponse.java
│           └── KycReviewRequest.java
├── common/
│   ├── security/
│   │   └── CurrentUser.java             (annotation + resolver)
│   └── audit/
│       └── BaseEntity.java              (createdAt, updatedAt mappedSuperclass)

Backend/src/main/resources/
├── db/migration/
│   ├── V3__create_users_table.sql
│   ├── V4__create_refresh_tokens_table.sql
│   ├── V5__create_professional_profiles_table.sql
│   └── V6__create_kyc_tables.sql

Backend/src/test/java/com/beautyplatform/
├── auth/
│   ├── application/
│   │   ├── JwtServiceTest.java
│   │   └── AuthServiceTest.java
│   └── presentation/
│       └── AuthControllerIntegrationTest.java
├── users/
│   └── presentation/
│       └── UserControllerIntegrationTest.java
└── professionals/
    ├── application/
    │   └── ProfessionalProfileServiceTest.java
    └── presentation/
        └── ProfessionalProfileControllerIntegrationTest.java
```

---

### Task 1: Entité User + migration Flyway + BaseEntity

**Files:**
- Create: `Backend/src/main/java/com/beautyplatform/common/audit/BaseEntity.java`
- Create: `Backend/src/main/java/com/beautyplatform/users/domain/Role.java`
- Create: `Backend/src/main/java/com/beautyplatform/users/domain/User.java`
- Create: `Backend/src/main/java/com/beautyplatform/users/domain/UserRepository.java`
- Create: `Backend/src/main/resources/db/migration/V3__create_users_table.sql`
- Test: `Backend/src/test/java/com/beautyplatform/users/domain/UserRepositoryTest.java`

**Interfaces:**
- Consumes: `BaseIntegrationTest` (Phase 1)
- Produces:
  - `BaseEntity` — `@MappedSuperclass` avec `Instant createdAt` (`@CreationTimestamp`), `Instant updatedAt` (`@UpdateTimestamp`)
  - `Role` — enum : `CLIENT`, `PROFESSIONAL`, `SALON_OWNER`, `SALON_MANAGER`, `ADMIN`, `SUPER_ADMIN`
  - `User` — entité JPA, extends `BaseEntity`. Champs : `Long id`, `String email` (unique), `String password`, `String firstName`, `String lastName`, `String phoneNumber`, `Role role`, `boolean emailVerified`, `boolean active`. Méthodes métier : aucune pour l'instant.
  - `UserRepository` — `Optional<User> findByEmail(String email)`, `boolean existsByEmail(String email)`
  - Migration V3 : table `users` avec contrainte UNIQUE sur `email`, index sur `email`, colonne `role` VARCHAR NOT NULL, `active` BOOLEAN DEFAULT TRUE, `email_verified` BOOLEAN DEFAULT FALSE, `created_at` TIMESTAMPTZ, `updated_at` TIMESTAMPTZ.

- [ ] **Step 1: Écrire le test `UserRepositoryTest`**

Test d'intégration extends `BaseIntegrationTest`. Trois cas :
- `findByEmail_returnsUser_whenExists()` — persist un User, findByEmail retourne le user.
- `findByEmail_returnsEmpty_whenNotExists()` — findByEmail("unknown@test.com") retourne empty.
- `existsByEmail_returnsTrue_whenExists()` — persist un User, existsByEmail retourne true.

- [ ] **Step 2: Exécuter — doit échouer (classes n'existent pas)**

Run: `cd Backend && mvn test -Dtest=UserRepositoryTest`
Expected: FAIL — compilation error

- [ ] **Step 3: Créer la migration V3**

```sql
CREATE TABLE users (
    id              BIGSERIAL       PRIMARY KEY,
    email           VARCHAR(255)    NOT NULL,
    password        VARCHAR(255)    NOT NULL,
    first_name      VARCHAR(100)    NOT NULL,
    last_name       VARCHAR(100)    NOT NULL,
    phone_number    VARCHAR(20),
    role            VARCHAR(30)     NOT NULL,
    email_verified  BOOLEAN         NOT NULL DEFAULT FALSE,
    active          BOOLEAN         NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_users_email UNIQUE (email)
);

CREATE INDEX idx_users_email ON users (email);
```

- [ ] **Step 4: Implémenter `BaseEntity`**

`@MappedSuperclass`. Champs `createdAt` et `updatedAt` de type `Instant`, annotés `@CreationTimestamp`/`@UpdateTimestamp` de Hibernate.

- [ ] **Step 5: Implémenter `Role` enum, `User` entity, `UserRepository` interface**

`User` extends `BaseEntity`. `@Table(name = "users")`. `@Column(unique = true)` sur email. `@Enumerated(EnumType.STRING)` sur role.

- [ ] **Step 6: Exécuter les tests — doivent passer**

Run: `cd Backend && mvn test -Dtest=UserRepositoryTest`
Expected: 3 tests PASS

- [ ] **Step 7: Commit**

```bash
git add Backend/src/main/java/com/beautyplatform/common/audit/ Backend/src/main/java/com/beautyplatform/users/ Backend/src/main/resources/db/migration/V3* Backend/src/test/java/com/beautyplatform/users/
git commit -m "feat: add User entity with roles, BaseEntity, and Flyway V3 migration"
```

---

### Task 2: AuthService — inscription et connexion

**Files:**
- Create: `Backend/src/main/java/com/beautyplatform/auth/application/JwtService.java`
- Create: `Backend/src/main/java/com/beautyplatform/auth/application/AuthService.java`
- Create: `Backend/src/main/java/com/beautyplatform/auth/presentation/dto/RegisterRequest.java`
- Create: `Backend/src/main/java/com/beautyplatform/auth/presentation/dto/LoginRequest.java`
- Create: `Backend/src/main/java/com/beautyplatform/auth/presentation/dto/AuthResponse.java`
- Modify: `Backend/pom.xml` (ajouter dépendance JJWT)
- Modify: `Backend/src/main/resources/application.yml` (propriétés JWT)
- Modify: `Backend/src/main/resources/messages_fr.properties` + `messages_en.properties` + base (messages auth)
- Test: `Backend/src/test/java/com/beautyplatform/auth/application/JwtServiceTest.java`
- Test: `Backend/src/test/java/com/beautyplatform/auth/application/AuthServiceTest.java`

**Interfaces:**
- Consumes: `User` entity, `UserRepository`, `Role` enum (Task 1)
- Produces:
  - `JwtService` — `String generateAccessToken(User user)`, `String generateRefreshTokenValue()`, `Long extractUserId(String token)`, `boolean isTokenValid(String token)`, `String extractEmail(String token)`. Access token contient : `sub` (userId), `email`, `role`. Signé avec `${app.jwt.secret}`, expire après `${app.jwt.access-token-expiration:900000}` ms (15 min).
  - `AuthService` — `AuthResponse register(RegisterRequest request)`, `AuthResponse login(LoginRequest request)`. Register crée un User avec BCrypt password, role CLIENT par défaut, retourne access + refresh tokens. Login vérifie email/password, retourne tokens.
  - `RegisterRequest` — record : `@NotBlank @Email String email`, `@NotBlank @Size(min=8) String password`, `@NotBlank String firstName`, `@NotBlank String lastName`, `String phoneNumber`.
  - `LoginRequest` — record : `@NotBlank @Email String email`, `@NotBlank String password`.
  - `AuthResponse` — record : `String accessToken`, `String refreshToken`, `String tokenType` ("Bearer"), `long expiresIn`, `UserResponse user`.
  - `PasswordEncoder` bean — BCrypt, ajouté dans `SecurityConfig`.

- [ ] **Step 1: Ajouter dépendance JJWT dans `pom.xml`**

```xml
<jjwt.version>0.12.6</jjwt.version>
```
Dépendances : `jjwt-api`, `jjwt-impl` (runtime), `jjwt-jackson` (runtime).

- [ ] **Step 2: Ajouter propriétés JWT dans `application.yml`**

```yaml
app:
  jwt:
    secret: ${JWT_SECRET:default-dev-secret-key-min-32-chars-long-change-in-prod}
    access-token-expiration: 900000
    refresh-token-expiration: 604800000
```

- [ ] **Step 3: Ajouter messages auth dans les fichiers i18n**

Clés : `auth.email_already_exists`, `auth.invalid_credentials`, `auth.account_disabled`, `auth.registration_success`, `auth.login_success`.

- [ ] **Step 4: Écrire `JwtServiceTest`**

Test unitaire (pas d'intégration). Cas :
- `generateAccessToken_containsUserClaims()` — vérifie que le token contient userId, email, role.
- `isTokenValid_returnsFalse_forExpiredToken()` — génère un token avec expiration passée, vérifie invalid.
- `isTokenValid_returnsFalse_forTamperedToken()` — altère un token, vérifie invalid.
- `extractUserId_returnsCorrectId()` — extrait le userId d'un token valide.

- [ ] **Step 5: Exécuter — doit échouer**

Run: `cd Backend && mvn test -Dtest=JwtServiceTest`
Expected: FAIL

- [ ] **Step 6: Implémenter `JwtService`**

`@Service`. Injecte `@Value("${app.jwt.secret}")` et `@Value("${app.jwt.access-token-expiration}")`. Utilise `Jwts.builder()` / `Jwts.parser()` de JJWT 0.12.x. `SecretKey` via `Keys.hmacShaKeyFor(secret.getBytes())`.

- [ ] **Step 7: Exécuter JwtServiceTest — doit passer**

Run: `cd Backend && mvn test -Dtest=JwtServiceTest`
Expected: 4 tests PASS

- [ ] **Step 8: Écrire `AuthServiceTest`**

Test unitaire avec mocks (Mockito). Cas :
- `register_createsUser_andReturnsTokens()` — vérifie user créé avec BCrypt password, tokens retournés.
- `register_throwsConflict_whenEmailExists()` — email existe déjà → `BusinessException` CONFLICT. **(Review Focus #2)**
- `login_returnsTokens_whenCredentialsValid()` — vérifie tokens retournés.
- `login_throwsUnauthorized_whenPasswordWrong()` — mauvais password → `BusinessException` UNAUTHORIZED.
- `login_throwsUnauthorized_whenAccountDisabled()` — `active=false` → `BusinessException` UNAUTHORIZED.

- [ ] **Step 9: Exécuter — doit échouer**

Run: `cd Backend && mvn test -Dtest=AuthServiceTest`
Expected: FAIL

- [ ] **Step 10: Implémenter DTOs** (`RegisterRequest`, `LoginRequest`, `AuthResponse`, `UserResponse`)

Records avec Bean Validation annotations.

- [ ] **Step 11: Ajouter `PasswordEncoder` bean dans `SecurityConfig`**

`@Bean PasswordEncoder passwordEncoder()` retournant `new BCryptPasswordEncoder()`.

- [ ] **Step 12: Implémenter `AuthService`**

`@Service @Transactional`. Injecte `UserRepository`, `PasswordEncoder`, `JwtService`, `MessageSource`. Register vérifie `existsByEmail`, encode password, sauvegarde, génère tokens. Login charge par email, vérifie password, vérifie active, génère tokens.

- [ ] **Step 13: Exécuter AuthServiceTest — doit passer**

Run: `cd Backend && mvn test -Dtest=AuthServiceTest`
Expected: 5 tests PASS

- [ ] **Step 14: Commit**

```bash
git commit -m "feat: add JWT service and auth service with register/login"
```

---

### Task 3: Refresh tokens + déconnexion

**Files:**
- Create: `Backend/src/main/java/com/beautyplatform/auth/domain/RefreshToken.java`
- Create: `Backend/src/main/java/com/beautyplatform/auth/domain/RefreshTokenRepository.java`
- Create: `Backend/src/main/java/com/beautyplatform/auth/presentation/dto/RefreshTokenRequest.java`
- Create: `Backend/src/main/resources/db/migration/V4__create_refresh_tokens_table.sql`
- Modify: `Backend/src/main/java/com/beautyplatform/auth/application/AuthService.java` (ajouter refresh, logout, revokeAll)
- Test: `Backend/src/test/java/com/beautyplatform/auth/application/AuthServiceRefreshTest.java`

**Interfaces:**
- Consumes: `AuthService`, `JwtService`, `User`, `UserRepository` (Task 2)
- Produces:
  - `RefreshToken` — entité JPA : `Long id`, `String token` (UUID, unique, indexed), `Long userId`, `Instant expiresAt`, `boolean revoked`, `Instant createdAt`.
  - `RefreshTokenRepository` — `Optional<RefreshToken> findByToken(String token)`, `void revokeAllByUserId(Long userId)` (custom `@Modifying @Query`).
  - Migration V4 : table `refresh_tokens` avec FK vers users, index sur token, index sur user_id.
  - `AuthService.refresh(RefreshTokenRequest request)` → `AuthResponse` — vérifie token non expiré, non révoqué, génère nouveaux tokens, révoque l'ancien (rotation).
  - `AuthService.logout(String refreshToken)` — révoque le refresh token.
  - `RefreshTokenRequest` — record : `@NotBlank String refreshToken`.

- [ ] **Step 1: Écrire `AuthServiceRefreshTest`**

Test unitaire avec mocks. Cas :
- `refresh_returnsNewTokens_whenValid()` — token valide → nouveaux tokens, ancien révoqué.
- `refresh_throwsUnauthorized_whenTokenRevoked()` — token révoqué → `BusinessException` UNAUTHORIZED. **(Review Focus #1)**
- `refresh_throwsUnauthorized_whenTokenExpired()` — token expiré → `BusinessException` UNAUTHORIZED.
- `logout_revokesToken()` — le token est marqué revoked.

- [ ] **Step 2: Exécuter — doit échouer**

Run: `cd Backend && mvn test -Dtest=AuthServiceRefreshTest`
Expected: FAIL

- [ ] **Step 3: Créer migration V4**

```sql
CREATE TABLE refresh_tokens (
    id          BIGSERIAL       PRIMARY KEY,
    token       VARCHAR(255)    NOT NULL,
    user_id     BIGINT          NOT NULL REFERENCES users(id),
    expires_at  TIMESTAMPTZ     NOT NULL,
    revoked     BOOLEAN         NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_refresh_tokens_token UNIQUE (token)
);

CREATE INDEX idx_refresh_tokens_token ON refresh_tokens (token);
CREATE INDEX idx_refresh_tokens_user_id ON refresh_tokens (user_id);
```

- [ ] **Step 4: Implémenter `RefreshToken` entity et `RefreshTokenRepository`**

- [ ] **Step 5: Implémenter les méthodes refresh/logout dans `AuthService`**

Refresh : cherche token, vérifie `!revoked` et `!expiresAt.isBefore(Instant.now())`, révoque l'ancien, crée un nouveau refresh token + access token. Logout : cherche et révoque.

- [ ] **Step 6: Mettre à jour `register` et `login` dans `AuthService`** pour créer un `RefreshToken` en base au lieu de retourner un simple UUID.

- [ ] **Step 7: Exécuter les tests — doivent passer**

Run: `cd Backend && mvn test -Dtest=AuthServiceRefreshTest`
Expected: 4 tests PASS

- [ ] **Step 8: Commit**

```bash
git commit -m "feat: add refresh token rotation, logout, and session revocation"
```

---

### Task 4: JWT Filter + SecurityConfig + AuthController

**Files:**
- Create: `Backend/src/main/java/com/beautyplatform/auth/infrastructure/JwtAuthenticationFilter.java`
- Create: `Backend/src/main/java/com/beautyplatform/auth/infrastructure/JwtAuthenticationEntryPoint.java`
- Create: `Backend/src/main/java/com/beautyplatform/auth/presentation/AuthController.java`
- Create: `Backend/src/main/java/com/beautyplatform/common/security/CurrentUser.java`
- Modify: `Backend/src/main/java/com/beautyplatform/common/configuration/SecurityConfig.java`
- Test: `Backend/src/test/java/com/beautyplatform/auth/presentation/AuthControllerIntegrationTest.java`

**Interfaces:**
- Consumes: `JwtService`, `AuthService`, `UserRepository`, `ApiResponse`, `GlobalExceptionHandler`, `BaseIntegrationTest` (Phase 1)
- Produces:
  - `JwtAuthenticationFilter` — `OncePerRequestFilter`. Extrait le Bearer token du header `Authorization`, valide via `JwtService`, charge le `User` depuis `UserRepository`, crée un `UsernamePasswordAuthenticationToken` dans le `SecurityContextHolder`.
  - `JwtAuthenticationEntryPoint` — `AuthenticationEntryPoint`. Retourne 401 au format `ApiResponse` JSON (pas HTML).
  - `SecurityConfig` modifié — ajoute `JwtAuthenticationFilter` avant `UsernamePasswordAuthenticationFilter`, configure `authenticationEntryPoint`, routes publiques : `/v1/auth/**`, `/v1/health/**`, `/actuator/**`, `/swagger-ui/**`, `/v3/api-docs/**`. Toutes les autres requêtes : `.authenticated()`.
  - `AuthController` — `@RestController @RequestMapping("/v1/auth")`. Endpoints :
    - `POST /register` → `ApiResponse<AuthResponse>`
    - `POST /login` → `ApiResponse<AuthResponse>`
    - `POST /refresh` → `ApiResponse<AuthResponse>`
    - `POST /logout` → `ApiResponse<Void>`
  - `CurrentUser` — annotation `@AuthenticationPrincipal` custom + `@interface CurrentUser` pour injecter le User dans les controllers.

- [ ] **Step 1: Écrire `AuthControllerIntegrationTest`**

Extends `BaseIntegrationTest`. Utilise `TestRestTemplate`. Cas :
- `register_returns201_withTokens()` — POST `/v1/auth/register` avec body valide → 201, tokens.
- `register_returns409_whenEmailExists()` — même email → 409 CONFLICT. **(Review Focus #2 — integration)**
- `login_returns200_withTokens()` — POST `/v1/auth/login` → 200, tokens.
- `login_returns401_whenBadPassword()` — mauvais mot de passe → 401.
- `refresh_returns200_withNewTokens()` — POST `/v1/auth/refresh` avec refresh token → 200, nouveaux tokens.
- `logout_returns200()` — POST `/v1/auth/logout` → 200.
- `protectedEndpoint_returns401_withoutToken()` — GET `/v1/users/me` sans token → 401, body JSON ApiResponse. **(Review Focus #3)**
- `protectedEndpoint_returns401_withExpiredToken()` — token expiré → 401, body JSON. **(Review Focus #3)**

- [ ] **Step 2: Exécuter — doit échouer**

Run: `cd Backend && mvn test -Dtest=AuthControllerIntegrationTest`
Expected: FAIL

- [ ] **Step 3: Implémenter `JwtAuthenticationEntryPoint`**

Implémente `AuthenticationEntryPoint`. Écrit la réponse 401 au format JSON `ApiResponse` avec `ObjectMapper`. Résout le message via `MessageSource` + locale.

- [ ] **Step 4: Implémenter `JwtAuthenticationFilter`**

`OncePerRequestFilter`. Extrait token du header `Authorization: Bearer <token>`. Si valide, charge `User` par userId (depuis claims), crée `UsernamePasswordAuthenticationToken(user, null, authorities)` avec `SimpleGrantedAuthority("ROLE_" + user.getRole().name())`.

- [ ] **Step 5: Implémenter `CurrentUser` annotation**

```java
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
@AuthenticationPrincipal
public @interface CurrentUser {}
```

- [ ] **Step 6: Modifier `SecurityConfig`**

Injecter `JwtAuthenticationFilter` et `JwtAuthenticationEntryPoint`. Configurer les routes publiques et protégées. Ajouter le filter.

- [ ] **Step 7: Implémenter `AuthController`**

4 endpoints. Register retourne 201 (`HttpStatus.CREATED`). Les autres retournent 200. Logout extrait le User via `@CurrentUser` ou prend le refresh token dans le body.

- [ ] **Step 8: Exécuter les tests — doivent passer**

Run: `cd Backend && mvn test -Dtest=AuthControllerIntegrationTest`
Expected: 8 tests PASS

- [ ] **Step 9: Exécuter toute la suite**

Run: `cd Backend && mvn test`
Expected: tous les tests PASS (anciens + nouveaux)

- [ ] **Step 10: Commit**

```bash
git commit -m "feat: add JWT filter, auth controller, and secured endpoints"
```

---

### Task 5: Gestion du profil utilisateur (GET/PUT /v1/users/me)

**Files:**
- Create: `Backend/src/main/java/com/beautyplatform/users/application/UserService.java`
- Create: `Backend/src/main/java/com/beautyplatform/users/presentation/UserController.java`
- Create: `Backend/src/main/java/com/beautyplatform/users/presentation/dto/UserResponse.java` (si pas créé dans Task 2)
- Create: `Backend/src/main/java/com/beautyplatform/users/presentation/dto/UpdateUserRequest.java`
- Test: `Backend/src/test/java/com/beautyplatform/users/presentation/UserControllerIntegrationTest.java`

**Interfaces:**
- Consumes: `User`, `UserRepository`, `CurrentUser`, `ApiResponse`, `AuthService` (pour obtenir un token dans les tests), JWT filter
- Produces:
  - `UserService` — `UserResponse getCurrentUser(User user)`, `UserResponse updateProfile(User user, UpdateUserRequest request)`.
  - `UserController` — `GET /v1/users/me` → `ApiResponse<UserResponse>`, `PUT /v1/users/me` → `ApiResponse<UserResponse>`. Protégés — nécessitent un JWT valide.
  - `UpdateUserRequest` — record : `@NotBlank String firstName`, `@NotBlank String lastName`, `String phoneNumber`.
  - `UserResponse` — record : `Long id`, `String email`, `String firstName`, `String lastName`, `String phoneNumber`, `String role`, `boolean emailVerified`, `Instant createdAt`.

- [ ] **Step 1: Écrire `UserControllerIntegrationTest`**

Extends `BaseIntegrationTest`. Helper : register + login pour obtenir un token. Cas :
- `getMe_returns200_withUserProfile()` — GET `/v1/users/me` avec Bearer token → 200, UserResponse.
- `getMe_returns401_withoutToken()` — sans token → 401.
- `updateMe_returns200_withUpdatedProfile()` — PUT `/v1/users/me` avec nouveau firstName → 200, profil mis à jour.
- `updateMe_returns400_withInvalidData()` — firstName vide → 400 validation error.

- [ ] **Step 2: Exécuter — doit échouer**

Run: `cd Backend && mvn test -Dtest=UserControllerIntegrationTest`
Expected: FAIL

- [ ] **Step 3: Implémenter `UserResponse`, `UpdateUserRequest`, `UserService`, `UserController`**

- [ ] **Step 4: Exécuter les tests — doivent passer**

Run: `cd Backend && mvn test -Dtest=UserControllerIntegrationTest`
Expected: 4 tests PASS

- [ ] **Step 5: Exécuter toute la suite**

Run: `cd Backend && mvn test`
Expected: tous PASS

- [ ] **Step 6: Commit**

```bash
git commit -m "feat: add user profile endpoints (GET/PUT /v1/users/me)"
```

---

### Task 6: Profils professionnels

**Files:**
- Create: `Backend/src/main/java/com/beautyplatform/professionals/domain/ProfessionalProfile.java`
- Create: `Backend/src/main/java/com/beautyplatform/professionals/domain/ProfessionalStatus.java`
- Create: `Backend/src/main/java/com/beautyplatform/professionals/domain/VerificationStatus.java`
- Create: `Backend/src/main/java/com/beautyplatform/professionals/domain/ProfessionalProfileRepository.java`
- Create: `Backend/src/main/java/com/beautyplatform/professionals/application/ProfessionalProfileService.java`
- Create: `Backend/src/main/java/com/beautyplatform/professionals/presentation/ProfessionalProfileController.java`
- Create: `Backend/src/main/java/com/beautyplatform/professionals/presentation/dto/CreateProfessionalProfileRequest.java`
- Create: `Backend/src/main/java/com/beautyplatform/professionals/presentation/dto/UpdateProfessionalProfileRequest.java`
- Create: `Backend/src/main/java/com/beautyplatform/professionals/presentation/dto/ProfessionalProfileResponse.java`
- Create: `Backend/src/main/resources/db/migration/V5__create_professional_profiles_table.sql`
- Test: `Backend/src/test/java/com/beautyplatform/professionals/application/ProfessionalProfileServiceTest.java`
- Test: `Backend/src/test/java/com/beautyplatform/professionals/presentation/ProfessionalProfileControllerIntegrationTest.java`

**Interfaces:**
- Consumes: `User`, `UserRepository`, `Role`, `AuthService`, `CurrentUser`, `BaseEntity`, `ApiResponse`, `BaseIntegrationTest`
- Produces:
  - `ProfessionalStatus` — enum : `STUDENT`, `INDEPENDENT`, `SALON_MEMBER`, `SALON_OWNER`
  - `VerificationStatus` — enum : `UNVERIFIED`, `PENDING`, `VERIFIED`, `REJECTED`
  - `ProfessionalProfile` — entité JPA, extends `BaseEntity`. Champs : `Long id`, `Long userId` (unique FK), `String displayName`, `String biography`, `String profilePhoto`, `String city`, `String neighborhood`, `ProfessionalStatus professionalStatus`, `VerificationStatus verificationStatus` (default UNVERIFIED), `Integer experienceYears`, `BigDecimal reliabilityScore` (default null), `Integer completedBookingsCount` (default 0). Méthode métier : `void transitionStatus(ProfessionalStatus newStatus)` — valide les transitions autorisées.
  - Transitions autorisées : STUDENT→INDEPENDENT, STUDENT→SALON_MEMBER, INDEPENDENT→SALON_MEMBER, INDEPENDENT→SALON_OWNER, SALON_MEMBER→INDEPENDENT, SALON_MEMBER→SALON_OWNER. INDEPENDENT→STUDENT interdit.
  - `ProfessionalProfileRepository` — `Optional<ProfessionalProfile> findByUserId(Long userId)`, `boolean existsByUserId(Long userId)`, `Page<ProfessionalProfile> findByCity(String city, Pageable pageable)`.
  - Migration V5 : table `professional_profiles`, FK `user_id REFERENCES users(id)`, UNIQUE sur `user_id`, index sur `city`, `professional_status`.
  - `ProfessionalProfileService` — `ProfessionalProfileResponse create(User user, CreateProfessionalProfileRequest request)`, `ProfessionalProfileResponse update(User user, Long profileId, UpdateProfessionalProfileRequest request)`, `ProfessionalProfileResponse getByUserId(Long userId)`, `ProfessionalProfileResponse getById(Long id)`, `Page<ProfessionalProfileResponse> list(Pageable pageable)`, `void updateStatus(User user, ProfessionalStatus newStatus)`.
  - `ProfessionalProfileController` — `POST /v1/professionals`, `GET /v1/professionals/{id}`, `PUT /v1/professionals/{id}`, `GET /v1/professionals`, `PATCH /v1/professionals/me/status`.
  - Lors de la création du profil, le User.role passe automatiquement à `PROFESSIONAL`.
  - `CreateProfessionalProfileRequest` — `@NotBlank String displayName`, `String biography`, `String profilePhoto`, `@NotBlank String city`, `String neighborhood`, `@NotNull ProfessionalStatus professionalStatus`, `Integer experienceYears`.
  - `UpdateProfessionalProfileRequest` — mêmes champs que create, tous optionnels sauf displayName et city.

- [ ] **Step 1: Écrire `ProfessionalProfileServiceTest`**

Test unitaire avec mocks. Cas :
- `create_createsProfile_andSetsRoleToProfessional()` — crée profil, vérifie role User mis à jour.
- `create_throwsConflict_whenProfileExists()` — profil existe → CONFLICT.
- `transitionStatus_studentToIndependent_succeeds()` — transition valide.
- `transitionStatus_independentToStudent_throwsException()` — transition invalide → exception. **(Review Focus #4)**
- `update_throwsForbidden_whenNotOwner()` — tentative de modification du profil d'un autre user → FORBIDDEN. **(Review Focus #5)**

- [ ] **Step 2: Exécuter — doit échouer**

Run: `cd Backend && mvn test -Dtest=ProfessionalProfileServiceTest`
Expected: FAIL

- [ ] **Step 3: Créer migration V5**

```sql
CREATE TABLE professional_profiles (
    id                       BIGSERIAL       PRIMARY KEY,
    user_id                  BIGINT          NOT NULL REFERENCES users(id),
    display_name             VARCHAR(150)    NOT NULL,
    biography                TEXT,
    profile_photo            VARCHAR(500),
    city                     VARCHAR(100)    NOT NULL,
    neighborhood             VARCHAR(100),
    professional_status      VARCHAR(30)     NOT NULL,
    verification_status      VARCHAR(30)     NOT NULL DEFAULT 'UNVERIFIED',
    experience_years         INTEGER,
    reliability_score        DECIMAL(3,2),
    completed_bookings_count INTEGER         NOT NULL DEFAULT 0,
    created_at               TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    updated_at               TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_professional_profiles_user_id UNIQUE (user_id)
);

CREATE INDEX idx_professional_profiles_city ON professional_profiles (city);
CREATE INDEX idx_professional_profiles_status ON professional_profiles (professional_status);
```

- [ ] **Step 4: Implémenter les enums, l'entité, le repository**

`ProfessionalProfile.transitionStatus()` — vérifie la transition via un `EnumSet` ou un `Map<ProfessionalStatus, Set<ProfessionalStatus>>` de transitions autorisées. Lance `BusinessException("auth.invalid_status_transition", ErrorCode.BAD_REQUEST)` si invalide.

- [ ] **Step 5: Implémenter `ProfessionalProfileService`**

Vérification IDOR : `update()` vérifie que `profile.getUserId().equals(user.getId())`.

- [ ] **Step 6: Implémenter DTOs et `ProfessionalProfileController`**

Endpoints paginés pour la liste. Création requiert authentification.

- [ ] **Step 7: Exécuter ProfessionalProfileServiceTest — doit passer**

Run: `cd Backend && mvn test -Dtest=ProfessionalProfileServiceTest`
Expected: 5 tests PASS

- [ ] **Step 8: Écrire `ProfessionalProfileControllerIntegrationTest`**

Extends `BaseIntegrationTest`. Cas :
- `createProfile_returns201()` — crée un profil avec un user authentifié.
- `getProfile_returns200()` — GET par id.
- `listProfiles_returns200_withPagination()` — GET `/v1/professionals?page=0&size=10`.
- `updateProfile_returns200_whenOwner()` — PUT par le propriétaire.
- `updateProfile_returns403_whenNotOwner()` — PUT par un autre user. **(Review Focus #5 — integration)**
- `updateStatus_returns200_forValidTransition()` — STUDENT→INDEPENDENT.
- `updateStatus_returns400_forInvalidTransition()` — INDEPENDENT→STUDENT. **(Review Focus #4 — integration)**

- [ ] **Step 9: Exécuter les tests d'intégration — doivent passer**

Run: `cd Backend && mvn test -Dtest=ProfessionalProfileControllerIntegrationTest`
Expected: 7 tests PASS

- [ ] **Step 10: Exécuter toute la suite**

Run: `cd Backend && mvn test`
Expected: tous PASS

- [ ] **Step 11: Commit**

```bash
git commit -m "feat: add professional profiles with status transitions and IDOR protection"
```

---

### Task 7: Vérification KYC (upload documents + revue admin)

**Files:**
- Create: `Backend/src/main/java/com/beautyplatform/professionals/domain/KycDocument.java`
- Create: `Backend/src/main/java/com/beautyplatform/professionals/domain/KycDocumentType.java`
- Create: `Backend/src/main/java/com/beautyplatform/professionals/domain/KycSubmission.java`
- Create: `Backend/src/main/java/com/beautyplatform/professionals/domain/KycSubmissionStatus.java`
- Create: `Backend/src/main/java/com/beautyplatform/professionals/domain/KycSubmissionRepository.java`
- Create: `Backend/src/main/java/com/beautyplatform/professionals/domain/KycDocumentRepository.java`
- Create: `Backend/src/main/java/com/beautyplatform/professionals/application/KycService.java`
- Create: `Backend/src/main/java/com/beautyplatform/professionals/presentation/KycController.java`
- Create: `Backend/src/main/java/com/beautyplatform/professionals/presentation/dto/KycSubmissionRequest.java`
- Create: `Backend/src/main/java/com/beautyplatform/professionals/presentation/dto/KycDocumentRequest.java`
- Create: `Backend/src/main/java/com/beautyplatform/professionals/presentation/dto/KycSubmissionResponse.java`
- Create: `Backend/src/main/java/com/beautyplatform/professionals/presentation/dto/KycReviewRequest.java`
- Create: `Backend/src/main/resources/db/migration/V6__create_kyc_tables.sql`
- Test: `Backend/src/test/java/com/beautyplatform/professionals/application/KycServiceTest.java`
- Test: `Backend/src/test/java/com/beautyplatform/professionals/presentation/KycControllerIntegrationTest.java`

**Interfaces:**
- Consumes: `ProfessionalProfile`, `ProfessionalProfileRepository`, `VerificationStatus`, `User`, `Role`, `CurrentUser`, `BaseEntity`, `ApiResponse`, `BaseIntegrationTest`
- Produces:
  - `KycDocumentType` — enum : `NATIONAL_ID` (CNI/passeport), `PROFESSIONAL_CERTIFICATE` (diplôme/attestation), `SELFIE_PHOTO` (photo de correspondance)
  - `KycSubmissionStatus` — enum : `PENDING`, `APPROVED`, `REJECTED`
  - `KycSubmission` — entité JPA, extends `BaseEntity`. Champs : `Long id`, `Long professionalProfileId` (FK), `KycSubmissionStatus status` (default PENDING), `String reviewNote` (nullable, commentaire admin), `Long reviewedBy` (nullable, admin userId), `Instant reviewedAt` (nullable). Relation `@OneToMany` vers `KycDocument`.
  - `KycDocument` — entité JPA. Champs : `Long id`, `Long kycSubmissionId` (FK), `KycDocumentType documentType`, `String documentUrl` (URL vers stockage externe), `String originalFileName`, `Instant uploadedAt`.
  - `KycSubmissionRepository` — `Optional<KycSubmission> findTopByProfessionalProfileIdOrderByCreatedAtDesc(Long profileId)`, `Page<KycSubmission> findByStatus(KycSubmissionStatus status, Pageable pageable)`.
  - `KycDocumentRepository` — standard JPA.
  - Migration V6 :
    ```sql
    CREATE TABLE kyc_submissions (
        id                       BIGSERIAL    PRIMARY KEY,
        professional_profile_id  BIGINT       NOT NULL REFERENCES professional_profiles(id),
        status                   VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
        review_note              TEXT,
        reviewed_by              BIGINT       REFERENCES users(id),
        reviewed_at              TIMESTAMPTZ,
        created_at               TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
        updated_at               TIMESTAMPTZ  NOT NULL DEFAULT NOW()
    );
    CREATE TABLE kyc_documents (
        id                 BIGSERIAL    PRIMARY KEY,
        kyc_submission_id  BIGINT       NOT NULL REFERENCES kyc_submissions(id),
        document_type      VARCHAR(30)  NOT NULL,
        document_url       VARCHAR(500) NOT NULL,
        original_file_name VARCHAR(255) NOT NULL,
        uploaded_at        TIMESTAMPTZ  NOT NULL DEFAULT NOW()
    );
    CREATE INDEX idx_kyc_submissions_profile ON kyc_submissions (professional_profile_id);
    CREATE INDEX idx_kyc_submissions_status ON kyc_submissions (status);
    ```
  - `KycService` —
    - `KycSubmissionResponse submit(User user, KycSubmissionRequest request)` — crée une soumission avec 3 documents requis, met le `VerificationStatus` du profil à `PENDING`.
    - `KycSubmissionResponse review(User admin, Long submissionId, KycReviewRequest request)` — admin approuve/rejette. Si approuvé : profil passe à `VERIFIED`. Si rejeté : profil passe à `REJECTED`.
    - `KycSubmissionResponse getMySubmission(User user)` — dernière soumission du profil de l'utilisateur.
    - `Page<KycSubmissionResponse> listPending(Pageable pageable)` — pour les admins.
  - `KycSubmissionRequest` — record : `@NotNull @Size(min=3, max=3) List<KycDocumentRequest> documents`. Validation : doit contenir exactement un document de chaque type.
  - `KycDocumentRequest` — record : `@NotNull KycDocumentType documentType`, `@NotBlank String documentUrl`, `@NotBlank String originalFileName`.
  - `KycReviewRequest` — record : `@NotNull KycSubmissionStatus decision` (APPROVED ou REJECTED), `String reviewNote`.
  - `KycController` —
    - `POST /v1/professionals/me/kyc` → soumettre (authentifié, role PROFESSIONAL)
    - `GET /v1/professionals/me/kyc` → voir ma dernière soumission
    - `GET /v1/admin/kyc?status=PENDING` → lister les soumissions (ADMIN/SUPER_ADMIN)
    - `PATCH /v1/admin/kyc/{id}/review` → approuver/rejeter (ADMIN/SUPER_ADMIN)

- [ ] **Step 1: Écrire `KycServiceTest`**

Test unitaire avec mocks. Cas :
- `submit_createsSubmission_withThreeDocuments()` — vérifie la soumission créée, profil passe à PENDING.
- `submit_throwsBadRequest_whenMissingDocumentType()` — 2 documents au lieu de 3 → BAD_REQUEST. **(Review Focus #6)**
- `submit_throwsBadRequest_whenDuplicateDocumentType()` — 2 CNI + 1 selfie → BAD_REQUEST.
- `submit_throwsConflict_whenPendingSubmissionExists()` — soumission déjà PENDING → CONFLICT.
- `review_approve_setsProfileToVerified()` — admin approuve → profil VERIFIED. **(Review Focus #7)**
- `review_reject_setsProfileToRejected()` — admin rejette → profil REJECTED + note.
- `review_throwsForbidden_whenNotAdmin()` — non-admin → FORBIDDEN.

- [ ] **Step 2: Exécuter — doit échouer**

Run: `cd Backend && mvn test -Dtest=KycServiceTest`
Expected: FAIL

- [ ] **Step 3: Créer migration V6**

- [ ] **Step 4: Implémenter les enums, entités, repositories**

- [ ] **Step 5: Implémenter `KycService`**

Validation custom dans `submit()` : vérifier que les 3 `KycDocumentType` sont présents (un de chaque). Transition atomique : dans `review()`, mise à jour du `KycSubmission.status` et du `ProfessionalProfile.verificationStatus` dans la même transaction.

- [ ] **Step 6: Implémenter DTOs et `KycController`**

Sécurité : les endpoints `/v1/admin/kyc/**` requièrent `ROLE_ADMIN` ou `ROLE_SUPER_ADMIN` (via `@PreAuthorize`). Les endpoints `/v1/professionals/me/kyc` requièrent `ROLE_PROFESSIONAL`.

- [ ] **Step 7: Exécuter KycServiceTest — doit passer**

Run: `cd Backend && mvn test -Dtest=KycServiceTest`
Expected: 7 tests PASS

- [ ] **Step 8: Écrire `KycControllerIntegrationTest`**

Extends `BaseIntegrationTest`. Cas :
- `submitKyc_returns201_withAllDocuments()` — soumission complète.
- `submitKyc_returns400_withMissingDocuments()` — documents manquants.
- `getMyKyc_returns200()` — dernière soumission.
- `adminListPending_returns200()` — admin voit les soumissions pending.
- `adminReview_approve_returns200()` — admin approuve, profil vérifié.
- `adminReview_returns403_whenNotAdmin()` — non-admin → 403.

- [ ] **Step 9: Exécuter les tests d'intégration — doivent passer**

Run: `cd Backend && mvn test -Dtest=KycControllerIntegrationTest`
Expected: 6 tests PASS

- [ ] **Step 10: Exécuter toute la suite**

Run: `cd Backend && mvn test`
Expected: tous PASS

- [ ] **Step 11: Commit**

```bash
git commit -m "feat: add KYC document submission and admin review workflow"
```

---

### Task 8: Récupération de mot de passe + vérification email (stubs)

**Files:**
- Create: `Backend/src/main/java/com/beautyplatform/auth/presentation/dto/ForgotPasswordRequest.java`
- Create: `Backend/src/main/java/com/beautyplatform/auth/presentation/dto/ResetPasswordRequest.java`
- Create: `Backend/src/main/java/com/beautyplatform/auth/presentation/dto/VerifyEmailRequest.java`
- Modify: `Backend/src/main/java/com/beautyplatform/auth/application/AuthService.java`
- Modify: `Backend/src/main/java/com/beautyplatform/auth/presentation/AuthController.java`
- Modify: `Backend/src/main/resources/db/migration/` (V7 — ajout colonnes reset/verification tokens dans users)
- Test: `Backend/src/test/java/com/beautyplatform/auth/presentation/AuthPasswordResetIntegrationTest.java`

**Interfaces:**
- Consumes: `AuthService`, `User`, `UserRepository`, `AuthController`, `BaseIntegrationTest`
- Produces:
  - Migration V7 : `ALTER TABLE users ADD COLUMN email_verification_token VARCHAR(255), ADD COLUMN email_verification_token_expires_at TIMESTAMPTZ, ADD COLUMN password_reset_token VARCHAR(255), ADD COLUMN password_reset_token_expires_at TIMESTAMPTZ;`
  - `AuthService.forgotPassword(ForgotPasswordRequest request)` — génère un token de reset, le stocke (hashé) dans users. Retourne un message de succès (l'envoi email sera ajouté dans le module notifications). Ne révèle pas si l'email existe.
  - `AuthService.resetPassword(ResetPasswordRequest request)` — vérifie le token, change le password, révoque tous les refresh tokens.
  - `AuthService.verifyEmail(VerifyEmailRequest request)` — vérifie le token, met `emailVerified=true`.
  - `ForgotPasswordRequest` — record : `@NotBlank @Email String email`.
  - `ResetPasswordRequest` — record : `@NotBlank String token`, `@NotBlank @Size(min=8) String newPassword`.
  - `VerifyEmailRequest` — record : `@NotBlank String token`.
  - `AuthController` endpoints : `POST /v1/auth/forgot-password`, `POST /v1/auth/reset-password`, `POST /v1/auth/verify-email`.

- [ ] **Step 1: Écrire `AuthPasswordResetIntegrationTest`**

Cas :
- `forgotPassword_returns200_always()` — même pour email inexistant (pas de leak).
- `resetPassword_returns200_withValidToken()` — reset avec token valide.
- `resetPassword_returns400_withExpiredToken()` — token expiré.
- `verifyEmail_returns200_withValidToken()` — email vérifié.

- [ ] **Step 2: Exécuter — doit échouer**

Run: `cd Backend && mvn test -Dtest=AuthPasswordResetIntegrationTest`
Expected: FAIL

- [ ] **Step 3: Créer migration V6**

- [ ] **Step 4: Modifier `User` entity** pour ajouter les 4 nouveaux champs.

- [ ] **Step 5: Implémenter les DTOs et les méthodes dans `AuthService`**

Le token de reset et le token de vérification email sont des UUIDs hashés avec SHA-256 en base. L'UUID non hashé est retourné au "client" (en attendant l'email, retourné dans la réponse pour le développement).

- [ ] **Step 6: Ajouter les endpoints dans `AuthController`**

Routes publiques : ajouter `/v1/auth/forgot-password`, `/v1/auth/reset-password`, `/v1/auth/verify-email` aux permitAll dans `SecurityConfig`.

- [ ] **Step 7: Exécuter les tests — doivent passer**

Run: `cd Backend && mvn test -Dtest=AuthPasswordResetIntegrationTest`
Expected: 4 tests PASS

- [ ] **Step 8: Exécuter toute la suite**

Run: `cd Backend && mvn test`
Expected: tous PASS

- [ ] **Step 9: Commit**

```bash
git commit -m "feat: add password reset and email verification flows"
```
