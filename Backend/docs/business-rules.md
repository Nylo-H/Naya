# Règles Métier

## Authentification

- Mot de passe minimum 8 caractères, hashé BCrypt
- Access token valide 15 minutes, refresh token 7 jours
- Rotation des refresh tokens à chaque renouvellement
- Présenter un token révoqué → tous les tokens de l'utilisateur révoqués (token family rotation)
- Compte suspendu (`active=false`) → 401 sur toutes les requêtes

## Profils Professionnels

**Statuts et transitions autorisées :**
- `STUDENT` → `INDEPENDENT`, `SALON_MEMBER`
- `INDEPENDENT` → `SALON_MEMBER`, `SALON_OWNER`
- `SALON_MEMBER` → `INDEPENDENT`, `SALON_OWNER`
- `SALON_OWNER` → aucune transition

Une étudiante qui devient indépendante conserve son compte, son portfolio, ses réservations passées et ses avis.

**Vérification KYC :**
- 3 documents requis : CNI/Passeport (`NATIONAL_ID`), Certificat professionnel (`PROFESSIONAL_CERTIFICATE`), Photo selfie (`SELFIE_PHOTO`)
- Revue manuelle par un administrateur → `VERIFIED` ou `REJECTED`

## Services

- Prix en FCFA (XAF), entier, strictement positif
- Durée en minutes, strictement positive
- Désactivation logique (`active=false`), pas de suppression physique

## Réservations

1. La date de début doit être dans le futur
2. Le créneau doit être dans les horaires du planning de la professionnelle (si un planning existe)
3. Pas de chevauchement avec une réservation existante (SELECT FOR UPDATE)
4. Le prix et la durée sont snapshot au moment de la réservation
5. Les dates sont stockées en UTC

**Transitions de statut :**
- Client : `PENDING → CANCELLED_BY_CLIENT` (si non COMPLETED)
- Professionnelle : `PENDING → CONFIRMED`, `PENDING → CANCELLED_BY_PROFESSIONAL`, `CONFIRMED → COMPLETED`, `CONFIRMED → NO_SHOW_CLIENT`, `CONFIRMED → NO_SHOW_PROFESSIONAL`
- Une réservation dans un statut terminal ne peut plus changer

## Avis

- Uniquement pour des réservations avec statut `COMPLETED`
- Maximum 1 avis par réservation (contrainte UNIQUE en base)
- Seul le client de la réservation peut laisser un avis
- Note entre 1 et 5

## Score de Fiabilité

- Calculé côté backend uniquement — jamais modifiable directement
- Découplé du statut professionnel et du paiement
- Score de départ : 2.5 (neutre), clamped entre 0 et 5
- Profil sans historique : `NEW_PROFILE` (score = null)
- Événements idempotents : traiter le même événement deux fois → score inchangé

**Pondérations :**
| Événement | Impact |
|-----------|--------|
| BOOKING_COMPLETED | +0.5 |
| CUSTOMER_REVIEW (note 5) | +0.4 |
| CUSTOMER_REVIEW (note 3) | 0.0 |
| CUSTOMER_REVIEW (note 1) | -0.4 |
| BOOKING_CANCELLED_LATE | -1.0 |
| NO_SHOW | -2.0 |
| LATE_ARRIVAL | -0.5 |
| PRICE_COMMITMENT_RESPECTED | +0.3 |

## Administration

- Opérations admin sensibles auditées dans `audit_logs`
- Un admin ne peut pas suspendre un autre admin ou SUPER_ADMIN
- La suspension d'un compte invalide immédiatement toutes ses sessions actives
