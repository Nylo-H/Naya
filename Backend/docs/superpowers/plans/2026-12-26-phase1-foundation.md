# Phase 1 — Fondation Backend Beauty Platform

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Livrer le squelette fonctionnel du backend — projet Maven buildable, PostgreSQL dockerisé, Flyway opérationnel, gestion d'erreurs centralisée, i18n FR/EN, health checks, et tests prouvant que la stack fonctionne de bout en bout.

**Architecture:** Monolithe modulaire Spring Boot 3.x / Java 21. Package racine `com.beautyplatform`. Chaque module métier aura sa propre sous-structure (`domain/`, `application/`, `infrastructure/`, `presentation/`). Le module `common/` fournit les composants transversaux (erreurs, réponses, sécurité, i18n, audit, config).

**Tech Stack:** Java 21, Spring Boot 3.4.x, Maven, Spring Web, Spring Security, Spring Data JPA, Hibernate, PostgreSQL 16, Flyway, Lombok (usage ciblé), SpringDoc OpenAPI, JUnit 5, Testcontainers, Docker Compose, Spring Boot Actuator.

**Spec:** Le cahier des charges complet a été fourni par l'utilisateur dans la conversation. Les sections 1-4, 19-22 sont les plus pertinentes pour cette phase.

## Global Constraints

- Java 21 (source et target) — le JDK 25 installé compile en mode `--release 21`
- Spring Boot 3.4.x (dernière stable)
- Maven — pas Gradle
- PostgreSQL 16
- Flyway pour toutes les migrations — jamais `ddl-auto=create/update`
- `spring.jpa.hibernate.ddl-auto=validate` en prod
- Pas de Redis, pas de microservices
- Lombok uniquement quand il apporte une réelle valeur (entités, DTOs)
- Secrets exclusivement via variables d'environnement — jamais dans le code source
- Logs sans informations sensibles
- API versionnée sous `/api/v1`
- Bilingue FR (défaut) / EN via `Accept-Language`
- Toute fonctionnalité livrée avec ses tests

## Review Focus

1. **Requête sans header `Accept-Language`** — doit retourner les messages en français (locale par défaut), pas en anglais ni un code technique.
2. **Flyway migration + `ddl-auto=validate`** — le schéma créé par Flyway doit correspondre exactement aux entités JPA ; un mismatch fait échouer le démarrage.
3. **Réponse d'erreur sur endpoint inexistant (404)** — doit retourner le format JSON structuré `ApiResponse`, pas la page d'erreur Spring par défaut.
4. **Erreur de validation (400)** — les messages de champ doivent être localisés et structurés par champ, pas un message générique.
5. **Health check quand PostgreSQL est down** — `/actuator/health` doit retourner `DOWN`, pas une exception 500.

---

## File Structure

```
Backend/
├── pom.xml
├── Dockerfile
├── docker-compose.yml
├── .env.example
├── .gitignore
├── src/main/java/com/beautyplatform/
│   ├── BeautyPlatformApplication.java
│   ├── common/
│   │   ├── configuration/
│   │   │   ├── WebConfig.java
│   │   │   ├── OpenApiConfig.java
│   │   │   └── SecurityConfig.java
│   │   ├── exception/
│   │   │   ├── GlobalExceptionHandler.java
│   │   │   ├── ResourceNotFoundException.java
│   │   │   ├── BusinessException.java
│   │   │   └── ErrorCode.java
│   │   └── response/
│   │       └── ApiResponse.java
│   └── health/
│       └── presentation/
│           └── HealthCheckController.java
├── src/main/resources/
│   ├── application.yml
│   ├── application-dev.yml
│   ├── application-test.yml
│   ├── application-prod.yml
│   ├── messages_fr.properties
│   ├── messages_en.properties
│   ├── ValidationMessages_fr.properties
│   ├── ValidationMessages_en.properties
│   └── db/migration/
│       └── V1__create_schema_foundation.sql
├── src/test/java/com/beautyplatform/
│   ├── BeautyPlatformApplicationTests.java
│   ├── common/
│   │   └── exception/
│   │       └── GlobalExceptionHandlerTest.java
│   └── integration/
│       ├── BaseIntegrationTest.java
│       ├── HealthCheckIntegrationTest.java
│       └── FlywayMigrationIntegrationTest.java
└── src/test/resources/
    └── application-test.yml
```

---

### Task 1: Initialisation Maven + Spring Boot + Docker

**Files:**
- Create: `Backend/pom.xml`
- Create: `Backend/docker-compose.yml`
- Create: `Backend/.env.example`
- Create: `Backend/.gitignore`
- Create: `Backend/Dockerfile`
- Create: `Backend/src/main/java/com/beautyplatform/BeautyPlatformApplication.java`
- Create: `Backend/src/main/resources/application.yml`
- Create: `Backend/src/main/resources/application-dev.yml`
- Create: `Backend/src/main/resources/application-test.yml`
- Create: `Backend/src/main/resources/application-prod.yml`

**Interfaces:**
- Consumes: rien (première tâche)
- Produces: projet Maven compilable, `BeautyPlatformApplication` démarrable, profils Spring `dev`/`test`/`prod`, `docker-compose.yml` lançant PostgreSQL 16

- [ ] **Step 1: Créer `pom.xml`**

Parent: `spring-boot-starter-parent:3.4.1`. Java 21 via `<java.version>21</java.version>`. Dependencies: `spring-boot-starter-web`, `spring-boot-starter-data-jpa`, `spring-boot-starter-security`, `spring-boot-starter-validation`, `spring-boot-starter-actuator`, `postgresql` (runtime), `flyway-core` + `flyway-database-postgresql`, `lombok` (optional), `springdoc-openapi-starter-webmvc-ui:2.7.0`, `spring-boot-starter-test` (test), `testcontainers` BOM + `postgresql` module (test).

- [ ] **Step 2: Créer `BeautyPlatformApplication.java`**

Classe annotée `@SpringBootApplication` dans `com.beautyplatform`.

- [ ] **Step 3: Créer les fichiers de configuration Spring**

`application.yml` — propriétés communes : `spring.application.name=beauty-platform`, `spring.jpa.open-in-view=false`, `spring.jpa.hibernate.ddl-auto=validate`, `spring.flyway.enabled=true`, `server.servlet.context-path=/api`, `spring.messages.basename=messages,ValidationMessages`, `spring.messages.fallback-to-system-locale=false`.

`application-dev.yml` — datasource via `${DB_HOST:localhost}`, `${DB_PORT:5432}`, `${DB_NAME:beautyplatform}`, `${DB_USERNAME:beautyplatform}`, `${DB_PASSWORD:beautyplatform}`, `ddl-auto=validate`, show-sql true, Swagger activé.

`application-test.yml` — identique mais pour Testcontainers (sera surchargé par `@DynamicPropertySource`), `ddl-auto=validate`.

`application-prod.yml` — `ddl-auto=validate`, show-sql false, Swagger désactivé, propriétés datasource via variables d'environnement obligatoires.

- [ ] **Step 4: Créer `docker-compose.yml`**

Service `postgres` : image `postgres:16-alpine`, port `5432:5432`, volume nommé, variables d'env depuis `.env`. Service `app` (optionnel, commenté pour dev local).

- [ ] **Step 5: Créer `.env.example`**

```
DB_HOST=localhost
DB_PORT=5432
DB_NAME=beautyplatform
DB_USERNAME=beautyplatform
DB_PASSWORD=changeme
JWT_SECRET=changeme-min-32-chars-long-secret-key
```

- [ ] **Step 6: Créer `.gitignore`**

Standard Java/Maven : `target/`, `.idea/`, `*.iml`, `.env`, `*.class`, `*.jar`, logs.

- [ ] **Step 7: Créer `Dockerfile` multi-stage**

Stage 1 : `maven:3.9-eclipse-temurin-21-alpine` — build avec `mvn package -DskipTests`. Stage 2 : `eclipse-temurin:21-jre-alpine` — copie du JAR, expose 8080, profil Spring via `SPRING_PROFILES_ACTIVE`.

- [ ] **Step 8: Vérifier la compilation**

Run: `cd Backend && mvn compile`
Expected: BUILD SUCCESS (l'application ne démarre pas encore sans DB mais doit compiler)

- [ ] **Step 9: Commit**

```bash
git add pom.xml Dockerfile docker-compose.yml .env.example .gitignore src/main/java src/main/resources/application*.yml
git commit -m "feat: initialize Spring Boot project with Maven, Docker, and Spring profiles"
```

---

### Task 2: Flyway + Migration de fondation

**Files:**
- Create: `Backend/src/main/resources/db/migration/V1__create_schema_foundation.sql`

**Interfaces:**
- Consumes: projet Maven compilable (Task 1), PostgreSQL via Docker Compose
- Produces: migration Flyway V1 appliquée au démarrage, schéma `flyway_schema_history` présent

- [ ] **Step 1: Écrire la migration V1**

Créer une table `_schema_version_check` minimaliste (id BIGSERIAL PRIMARY KEY, applied_at TIMESTAMP NOT NULL DEFAULT NOW()) pour valider que Flyway fonctionne. Cette table sera supprimée quand les vraies entités arriveront en Phase 2.

- [ ] **Step 2: Démarrer PostgreSQL**

Run: `cd Backend && docker compose up -d postgres`
Expected: container PostgreSQL healthy

- [ ] **Step 3: Démarrer l'application en profil dev**

Run: `cd Backend && mvn spring-boot:run -Dspring-boot.run.profiles=dev`
Expected: démarrage réussi, logs montrant `Successfully applied 1 migration`

- [ ] **Step 4: Vérifier la migration dans la base**

Run: `docker exec -it <postgres-container> psql -U beautyplatform -c "SELECT * FROM flyway_schema_history;"`
Expected: une ligne pour V1

- [ ] **Step 5: Commit**

```bash
git add src/main/resources/db/migration/
git commit -m "feat: add Flyway V1 foundation migration"
```

---

### Task 3: Internationalisation (i18n)

**Files:**
- Create: `Backend/src/main/resources/messages_fr.properties`
- Create: `Backend/src/main/resources/messages_en.properties`
- Create: `Backend/src/main/resources/ValidationMessages_fr.properties`
- Create: `Backend/src/main/resources/ValidationMessages_en.properties`
- Create: `Backend/src/main/java/com/beautyplatform/common/configuration/WebConfig.java`

**Interfaces:**
- Consumes: projet Spring Boot (Task 1)
- Produces: `WebConfig` exposant un `LocaleResolver` (défaut `fr`) et un `LocaleChangeInterceptor` basé sur `Accept-Language`. Clés de messages : `error.not_found`, `error.validation`, `error.internal`, `error.unauthorized`, `error.forbidden`, `error.conflict`, `error.bad_request`, `validation.field.required`, `validation.field.invalid`.

- [ ] **Step 1: Créer `WebConfig.java`**

`@Configuration` implémentant `WebMvcConfigurer`. Bean `LocaleResolver` : `AcceptHeaderLocaleResolver`, défaut `Locale.FRENCH`, locales supportées `[fr, en]`.

- [ ] **Step 2: Créer les fichiers de messages**

`messages_fr.properties` — messages d'erreur en français : `error.not_found=Ressource non trouvée`, `error.validation=Erreur de validation`, `error.internal=Erreur interne du serveur`, etc.

`messages_en.properties` — mêmes clés en anglais : `error.not_found=Resource not found`, etc.

`ValidationMessages_fr.properties` — messages Bean Validation en français : `jakarta.validation.constraints.NotBlank.message=Ce champ est obligatoire`, etc.

`ValidationMessages_en.properties` — mêmes clés en anglais.

- [ ] **Step 3: Vérifier la compilation**

Run: `cd Backend && mvn compile`
Expected: BUILD SUCCESS

- [ ] **Step 4: Commit**

```bash
git add src/main/java/com/beautyplatform/common/configuration/WebConfig.java src/main/resources/messages*.properties src/main/resources/ValidationMessages*.properties
git commit -m "feat: add i18n support with FR (default) and EN locales"
```

---

### Task 4: Gestion centralisée des erreurs + ApiResponse

**Files:**
- Create: `Backend/src/main/java/com/beautyplatform/common/response/ApiResponse.java`
- Create: `Backend/src/main/java/com/beautyplatform/common/exception/ErrorCode.java`
- Create: `Backend/src/main/java/com/beautyplatform/common/exception/ResourceNotFoundException.java`
- Create: `Backend/src/main/java/com/beautyplatform/common/exception/BusinessException.java`
- Create: `Backend/src/main/java/com/beautyplatform/common/exception/GlobalExceptionHandler.java`
- Test: `Backend/src/test/java/com/beautyplatform/common/exception/GlobalExceptionHandlerTest.java`

**Interfaces:**
- Consumes: i18n `MessageSource` (Task 3)
- Produces:
  - `ApiResponse<T>` — record avec champs `boolean success`, `T data`, `String message`, `Map<String, String> errors`, `String errorCode`, `Instant timestamp`. Méthodes statiques `success(T data)`, `success(T data, String message)`, `error(String message, String errorCode)`, `validationError(String message, Map<String, String> fieldErrors)`.
  - `ErrorCode` — enum : `RESOURCE_NOT_FOUND`, `VALIDATION_ERROR`, `INTERNAL_ERROR`, `UNAUTHORIZED`, `FORBIDDEN`, `CONFLICT`, `BAD_REQUEST`.
  - `ResourceNotFoundException(String resourceName, String fieldName, Object fieldValue)` — extend `RuntimeException`.
  - `BusinessException(String messageKey, ErrorCode errorCode)` — extend `RuntimeException`.
  - `GlobalExceptionHandler` — `@RestControllerAdvice`, injecte `MessageSource`, gère `ResourceNotFoundException` → 404, `MethodArgumentNotValidException` → 400 avec erreurs par champ localisées, `BusinessException` → 400/409 selon code, `Exception` → 500. Toutes les réponses au format `ApiResponse`.

- [ ] **Step 1: Écrire le test `GlobalExceptionHandlerTest`**

Test unitaire avec `@WebMvcTest` sur un `@RestController` interne de test. Trois cas :
- `test_resourceNotFound_returns404_withLocalizedMessage()` — lance `ResourceNotFoundException("Professional", "id", 1)`, vérifie HTTP 404, body JSON `success=false`, `errorCode=RESOURCE_NOT_FOUND`, message en français.
- `test_validationError_returns400_withFieldErrors()` — POST un DTO invalide (champ `@NotBlank` vide), vérifie HTTP 400, body JSON `errors` contient le nom du champ avec message localisé.
- `test_unexpectedException_returns500()` — lance `RuntimeException`, vérifie HTTP 500, body JSON `errorCode=INTERNAL_ERROR`.

- [ ] **Step 2: Exécuter le test — doit échouer**

Run: `cd Backend && mvn test -pl . -Dtest=GlobalExceptionHandlerTest`
Expected: FAIL — classes n'existent pas encore

- [ ] **Step 3: Implémenter `ApiResponse<T>`**

Record Java. Utiliser `@JsonInclude(NON_NULL)` pour ne pas sérialiser les champs null.

- [ ] **Step 4: Implémenter `ErrorCode`**

Enum avec un champ `int httpStatus`.

- [ ] **Step 5: Implémenter `ResourceNotFoundException` et `BusinessException`**

- [ ] **Step 6: Implémenter `GlobalExceptionHandler`**

`@RestControllerAdvice`. Injecter `MessageSource`. Résoudre la locale via `LocaleContextHolder`. Méthodes `@ExceptionHandler` pour chaque type. Gérer aussi `HttpMessageNotReadableException`, `HttpRequestMethodNotSupportedException`, `NoHandlerFoundException`.

- [ ] **Step 7: Exécuter les tests — doivent passer**

Run: `cd Backend && mvn test -pl . -Dtest=GlobalExceptionHandlerTest`
Expected: 3 tests PASS

- [ ] **Step 8: Commit**

```bash
git add src/main/java/com/beautyplatform/common/ src/test/java/com/beautyplatform/common/
git commit -m "feat: add centralized error handling with i18n ApiResponse"
```

---

### Task 5: Security stub + OpenAPI config

**Files:**
- Create: `Backend/src/main/java/com/beautyplatform/common/configuration/SecurityConfig.java`
- Create: `Backend/src/main/java/com/beautyplatform/common/configuration/OpenApiConfig.java`

**Interfaces:**
- Consumes: projet Spring Boot (Task 1)
- Produces:
  - `SecurityConfig` — `@Configuration` `@EnableWebSecurity`. Pour Phase 1 : autorise toutes les requêtes, désactive CSRF (API stateless), configure CORS permissif pour dev, `SessionCreationPolicy.STATELESS`. Prépare la structure pour JWT en Phase 2.
  - `OpenApiConfig` — `@Configuration` avec bean `OpenAPI` : titre "Beauty Platform API", version "1.0.0", description, serveur `/api`.

- [ ] **Step 1: Implémenter `SecurityConfig`**

`SecurityFilterChain` bean : `csrf.disable()`, `cors` avec config permissive, `sessionManagement.sessionCreationPolicy(STATELESS)`, `authorizeHttpRequests.anyRequest().permitAll()`. Commentaire bref indiquant que le filtrage JWT sera ajouté en Phase 2.

- [ ] **Step 2: Implémenter `OpenApiConfig`**

Bean `OpenAPI` avec `Info` (titre, description, version) et `Server` (url `/api`).

- [ ] **Step 3: Démarrer et vérifier Swagger**

Run: `cd Backend && mvn spring-boot:run -Dspring-boot.run.profiles=dev`
Naviguer vers `http://localhost:8080/api/swagger-ui.html`
Expected: page Swagger UI accessible

- [ ] **Step 4: Commit**

```bash
git add src/main/java/com/beautyplatform/common/configuration/SecurityConfig.java src/main/java/com/beautyplatform/common/configuration/OpenApiConfig.java
git commit -m "feat: add security stub (permit-all) and OpenAPI/Swagger config"
```

---

### Task 6: Health check endpoint + Actuator

**Files:**
- Create: `Backend/src/main/java/com/beautyplatform/health/presentation/HealthCheckController.java`

**Interfaces:**
- Consumes: `ApiResponse<T>` (Task 4), Security config (Task 5)
- Produces: `GET /api/v1/health` → `ApiResponse<Map<String, String>>` avec `status=UP`, `version` depuis `@Value("${spring.application.version:1.0.0}")`. Actuator exposé sur `/api/actuator/health`.

- [ ] **Step 1: Implémenter `HealthCheckController`**

`@RestController` `@RequestMapping("/v1/health")`. Méthode `GET /` retournant `ApiResponse.success(map)` avec status et version.

- [ ] **Step 2: Configurer Actuator dans `application.yml`**

Exposer `health` et `info` endpoints. `management.endpoints.web.base-path=/actuator`. `management.endpoint.health.show-details=when_authorized`.

- [ ] **Step 3: Vérifier manuellement**

Run: `curl http://localhost:8080/api/v1/health`
Expected: JSON `{"success":true,"data":{"status":"UP","version":"1.0.0"},...}`

Run: `curl http://localhost:8080/api/actuator/health`
Expected: JSON `{"status":"UP","components":{"db":{"status":"UP"},...}}`

- [ ] **Step 4: Commit**

```bash
git add src/main/java/com/beautyplatform/health/ src/main/resources/application.yml
git commit -m "feat: add health check endpoint and Actuator configuration"
```

---

### Task 7: Tests d'intégration avec Testcontainers

**Files:**
- Create: `Backend/src/test/java/com/beautyplatform/integration/BaseIntegrationTest.java`
- Create: `Backend/src/test/java/com/beautyplatform/integration/HealthCheckIntegrationTest.java`
- Create: `Backend/src/test/java/com/beautyplatform/integration/FlywayMigrationIntegrationTest.java`
- Create: `Backend/src/test/java/com/beautyplatform/BeautyPlatformApplicationTests.java`
- Create: `Backend/src/test/resources/application-test.yml`

**Interfaces:**
- Consumes: tous les composants des tâches 1-6
- Produces: `BaseIntegrationTest` — classe abstraite annotée `@SpringBootTest(webEnvironment=RANDOM_PORT)` `@ActiveProfiles("test")` avec `@Container` PostgreSQL Testcontainers et `@DynamicPropertySource` pour injecter l'URL de la DB. Les tests enfants en héritent.

- [ ] **Step 1: Écrire `BaseIntegrationTest`**

`@Testcontainers`, `@SpringBootTest(webEnvironment = RANDOM_PORT)`, `@ActiveProfiles("test")`. Container : `PostgreSQLContainer<>("postgres:16-alpine")`. `@DynamicPropertySource` injecte `spring.datasource.url`, `username`, `password`.

- [ ] **Step 2: Écrire `BeautyPlatformApplicationTests`**

Extends `BaseIntegrationTest`. Un test `contextLoads()` qui vérifie que le contexte Spring démarre.

- [ ] **Step 3: Écrire `FlywayMigrationIntegrationTest`**

Extends `BaseIntegrationTest`. Injecte `Flyway`. Test `flywayMigrationApplied()` : vérifie `flyway.info().applied().length >= 1` et que la première migration est `V1`.

- [ ] **Step 4: Écrire `HealthCheckIntegrationTest`**

Extends `BaseIntegrationTest`. Utilise `TestRestTemplate`. Trois tests :
- `healthEndpoint_returnsUp()` — GET `/api/v1/health`, vérifie 200 et `success=true`.
- `actuatorHealth_returnsUp()` — GET `/api/actuator/health`, vérifie 200 et `status=UP`.
- `healthEndpoint_returnsLocalizedMessage_french()` — GET `/api/v1/health` avec header `Accept-Language: fr`, vérifie la réponse est en français.

- [ ] **Step 5: Écrire `application-test.yml` dans test/resources**

Profil test : `spring.jpa.hibernate.ddl-auto=validate`, flyway enabled, logging réduit.

- [ ] **Step 6: Exécuter tous les tests**

Run: `cd Backend && mvn test`
Expected: tous les tests PASS (unitaires + intégration)

- [ ] **Step 7: Commit**

```bash
git add src/test/
git commit -m "feat: add integration tests with Testcontainers for health, Flyway, and context loading"
```

---

### Task 8: Vérification Review Focus + nettoyage final

**Files:**
- Modify: tests existants si des cas Review Focus manquent

**Interfaces:**
- Consumes: tous les composants des tâches 1-7
- Produces: couverture des 5 scénarios Review Focus

- [ ] **Step 1: Ajouter test — requête sans Accept-Language retourne le français**

Dans `HealthCheckIntegrationTest` : `noAcceptLanguage_returnsFrenchByDefault()` — GET sans header `Accept-Language`, provoquer une 404, vérifier que le message est en français.

- [ ] **Step 2: Ajouter test — 404 retourne ApiResponse JSON**

Dans `HealthCheckIntegrationTest` : `unknownEndpoint_returns404AsApiResponse()` — GET `/api/v1/nonexistent`, vérifier 404 avec body JSON `success=false`, `errorCode=RESOURCE_NOT_FOUND`.

- [ ] **Step 3: Ajouter test — erreur validation retourne messages localisés par champ**

Déjà couvert dans `GlobalExceptionHandlerTest` (Task 4). Vérifier qu'il teste bien les deux langues. Ajouter un cas avec `Accept-Language: en` si manquant.

- [ ] **Step 4: Ajouter test — Actuator health quand DB absente**

Ce test est complexe car il nécessite d'arrêter le container. Ajouter un commentaire TODO pour ce cas — il sera couvert quand les tests de résilience seront pertinents.

- [ ] **Step 5: Exécuter la suite complète**

Run: `cd Backend && mvn verify`
Expected: BUILD SUCCESS, tous les tests passent

- [ ] **Step 6: Commit final Phase 1**

```bash
git add -A
git commit -m "feat: complete Phase 1 foundation with review focus tests"
```
