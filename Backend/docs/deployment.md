# Déploiement

## Prérequis

- Docker 24+ et Docker Compose v2+
- Java 21+ (pour le build)
- Maven 3.9+

## Variables d'Environnement

Toutes les valeurs sensibles sont dans le fichier `.env` (copier depuis `.env.example`) :

| Variable | Description | Exemple |
|----------|-------------|---------|
| `DB_HOST` | Hôte PostgreSQL | `localhost` |
| `DB_PORT` | Port PostgreSQL | `5432` |
| `DB_NAME` | Nom de la base | `beautyplatform` |
| `DB_USERNAME` | Utilisateur DB | `beautyplatform` |
| `DB_PASSWORD` | Mot de passe DB | `changeme` |
| `JWT_SECRET` | Clé secrète JWT (min 32 chars) | `changeme-32chars+` |
| `APP_CORS_ALLOWED_ORIGINS` | Origines CORS autorisées | `https://app.example.com` |

## Démarrage Local

Deux modes disponibles :

### Mode dev (DB seule + app via Maven — rechargement rapide)

```bash
cd Backend
cp .env.example .env     # adapter DB_PORT si conflit (ex: 5433)
docker compose -f docker-compose.dev.yml up -d
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

### Mode conteneur complet (app + DB dans Docker)

```bash
cd Backend
cp .env.example .env     # remplir JWT_SECRET et les mots de passe
docker compose up -d
# API disponible sur http://localhost:8080/api
# Swagger UI : http://localhost:8080/api/swagger-ui.html
```

## Build Docker seul

```bash
cd Backend
docker build -t beauty-platform:latest .
```

## Profils Spring

| Profil | Usage | Comportement |
|--------|-------|-------------|
| `dev` | Développement local | SQL visible, Swagger activé, dev-mode=true |
| `test` | Tests intégration | PostgreSQL sur port 5433, dev-mode=true |
| `prod` | Production | SQL caché, Swagger désactivé, dev-mode=false |

## Migrations Flyway

Les migrations sont appliquées automatiquement au démarrage. Ne jamais modifier une migration déjà appliquée — créer une nouvelle migration (`V{n+1}__description.sql`).

Migrations actuelles :
- V1-V2 : Fondation (schema_version_check, TIMESTAMPTZ fix)
- V3 : Table users
- V4 : Table refresh_tokens
- V5 : Table professional_profiles
- V6 : Tables KYC (kyc_submissions, kyc_documents)
- V7 : Colonnes reset/verification email dans users
- V8 : Tables salons + salon_members
- V9 : Table haircare_services
- V10-V11 : Table portfolio_items + updated_at
- V12 : Tables disponibilités (weekly_schedules, day_of_week_slots, availability_exceptions)
- V13 : Table bookings
- V14-V14_1 : Table reviews (SMALLINT → INTEGER)
- V15 : Table reliability_events
- V16 : Table notifications
- V17 : Table audit_logs

## Health Checks

```bash
# Application
curl http://localhost:8080/api/actuator/health

# API custom
curl http://localhost:8080/api/v1/health
```

## Déploiement Dokploy

1. Configurer les variables d'environnement dans Dokploy
2. Pointer vers le `Dockerfile` multi-stage à la racine de `Backend/`
3. Le conteneur expose le port `8080`
4. Configurer la variable `SPRING_PROFILES_ACTIVE=prod`
5. Vérifier `DB_HOST` pointe vers l'instance PostgreSQL managée

## Logs

Les logs structurés sont configurés par niveau en fonction du profil. En production :
- `com.beautyplatform` → INFO
- Pas de logs SQL
- Pas de tokens dans les logs (BCrypt, JWT, reset tokens)
