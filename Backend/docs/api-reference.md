# Référence API

Base URL: `/api/v1`

Toutes les réponses sont enveloppées dans `ApiResponse<T>` :
```json
{ "success": true, "data": {...}, "message": null, "errorCode": null, "timestamp": "..." }
```

## Authentification

| Méthode | Route | Auth | Description |
|---------|-------|------|-------------|
| POST | `/auth/register` | — | Inscription |
| POST | `/auth/login` | — | Connexion |
| POST | `/auth/refresh` | — | Renouveler les tokens |
| POST | `/auth/logout` | — | Déconnexion |
| POST | `/auth/forgot-password` | — | Demande de reset |
| POST | `/auth/reset-password` | — | Changer le mot de passe |
| POST | `/auth/send-verification` | — | Envoyer email vérification |
| POST | `/auth/verify-email` | — | Vérifier l'email |

## Utilisateurs

| Méthode | Route | Auth | Description |
|---------|-------|------|-------------|
| GET | `/users/me` | JWT | Profil courant |
| PUT | `/users/me` | JWT | Modifier profil |

## Professionnelles

| Méthode | Route | Auth | Description |
|---------|-------|------|-------------|
| POST | `/professionals` | JWT | Créer un profil |
| GET | `/professionals/{id}` | — | Voir un profil |
| GET | `/professionals` | — | Liste (paginée) |
| PUT | `/professionals/{id}` | JWT | Modifier (owner) |
| PATCH | `/professionals/me/status` | JWT | Changer statut |
| POST | `/professionals/me/kyc` | JWT | Soumettre KYC |
| GET | `/professionals/me/kyc` | JWT | Ma dernière soumission KYC |
| GET | `/professionals/{id}/reviews` | — | Avis du profil |
| GET | `/professionals/{id}/reviews/average` | — | Note moyenne |
| GET | `/professionals/{id}/reliability` | — | Score fiabilité |
| GET | `/professionals/{id}/reliability/history` | JWT | Historique événements |
| GET | `/professionals/{id}/portfolio` | — | Portfolio (paginé) |

## Salons

| Méthode | Route | Auth | Description |
|---------|-------|------|-------------|
| POST | `/salons` | JWT | Créer un salon |
| GET | `/salons/{id}` | — | Voir un salon |
| GET | `/salons` | — | Liste (paginée) |
| PUT | `/salons/{id}` | JWT | Modifier (owner) |
| GET | `/salons/me` | JWT | Mes salons |
| POST | `/salons/{id}/members` | JWT | Ajouter un membre |
| GET | `/salons/{id}/members` | — | Liste des membres |
| PATCH | `/salons/{id}/members/{memberId}/role` | JWT | Changer le rôle |
| DELETE | `/salons/{id}/members/{memberId}` | JWT | Retirer un membre |
| POST | `/salons/{id}/members/accept` | JWT | Accepter l'invitation |

## Services

| Méthode | Route | Auth | Description |
|---------|-------|------|-------------|
| POST | `/services` | JWT | Créer un service |
| GET | `/services/{id}` | — | Voir un service |
| GET | `/services` | — | Liste (filtres: providerType, providerId, category) |
| PUT | `/services/{id}` | JWT | Modifier |
| DELETE | `/services/{id}` | JWT | Désactiver |

## Portfolios

| Méthode | Route | Auth | Description |
|---------|-------|------|-------------|
| POST | `/portfolios` | JWT | Ajouter une réalisation |
| GET | `/portfolios/{id}` | — | Voir une réalisation |
| PUT | `/portfolios/{id}` | JWT | Modifier |
| DELETE | `/portfolios/{id}` | JWT | Supprimer |

## Disponibilités

| Méthode | Route | Auth | Description |
|---------|-------|------|-------------|
| PUT | `/availability/{type}/{id}/schedule` | JWT | Définir le planning |
| GET | `/availability/{type}/{id}/schedule` | — | Voir le planning |
| POST | `/availability/{type}/{id}/exceptions` | JWT | Ajouter exception |
| GET | `/availability/{type}/{id}/slots` | — | Créneaux disponibles |

## Réservations

| Méthode | Route | Auth | Description |
|---------|-------|------|-------------|
| POST | `/bookings` | JWT | Créer |
| GET | `/bookings/me` | JWT | Mes réservations |
| GET | `/bookings/{ref}` | JWT | Détail (client ou pro) |
| GET | `/bookings/professional/me` | JWT | Réservations pro |
| PATCH | `/bookings/{ref}/confirm` | JWT | Confirmer (pro) |
| PATCH | `/bookings/{ref}/complete` | JWT | Terminer (pro) |
| POST | `/bookings/{ref}/cancel` | JWT | Annuler (client ou pro) |
| PATCH | `/bookings/{ref}/no-show` | JWT | Absence (pro) |

## Avis

| Méthode | Route | Auth | Description |
|---------|-------|------|-------------|
| POST | `/reviews` | JWT | Créer (booking COMPLETED) |

## Notifications

| Méthode | Route | Auth | Description |
|---------|-------|------|-------------|
| GET | `/notifications` | JWT | Mes notifications |
| GET | `/notifications/unread-count` | JWT | Nombre non lus |
| PATCH | `/notifications/{id}/read` | JWT | Marquer comme lu |
| PATCH | `/notifications/read-all` | JWT | Tout marquer comme lu |

## Administration (ADMIN/SUPER_ADMIN)

| Méthode | Route | Description |
|---------|-------|-------------|
| GET | `/admin/users` | Liste utilisateurs |
| PATCH | `/admin/users/{id}/status` | Suspendre/réactiver |
| PATCH | `/admin/professionals/{id}/verification` | Vérifier profil |
| PATCH | `/admin/salons/{id}/verification` | Vérifier salon |
| PATCH | `/admin/reviews/{id}/status` | Modérer avis |
| GET | `/admin/kyc` | Soumissions KYC en attente |
| PATCH | `/admin/kyc/{id}/review` | Approuver/rejeter KYC |
| GET | `/admin/bookings` | Liste réservations |
| GET | `/admin/audit-logs` | Journal d'audit |

Documentation Swagger disponible en profil dev : `GET /api/swagger-ui.html`
