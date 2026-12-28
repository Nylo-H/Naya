# Sécurité

## Authentification

- **JWT** : Access token signé HMAC-SHA256, expiration 15 minutes
- **Refresh tokens** : UUID v4, stockés en base, révocables individuellement ou en masse
- **Token family rotation** : présenter un refresh token révoqué → tous les tokens de l'utilisateur révoqués (prévention vol de session)
- **BCrypt** pour les mots de passe (force par défaut : 10 rounds)

## Autorisation

- `@PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")` sur tous les endpoints d'administration
- Vérification IDOR dans chaque service : `resource.getOwnerId().equals(user.getId())`
- Comptes suspendus bloqués par le filtre JWT (`JwtAuthenticationFilter` vérifie `user.isActive()`)

## Tokens de Reset/Vérification

- Tokens UUID hashés (SHA-256) stockés en base
- Expiration : 1h pour le reset de mot de passe, 24h pour la vérification email
- **MVP** : tokens retournés dans la réponse API uniquement quand `app.dev-mode=true`
- **Production** : configurer `app.dev-mode=false` — les tokens doivent être envoyés par email (module notifications à étendre)

## CORS

- Origines configurables via `app.cors.allowed-origins` (propriété Spring)
- Défaut dev : `http://localhost:3000,http://localhost:5173`
- Production : domaines réels uniquement

## Isolation Transactionnelle

- `NotificationService.notify()` et `ReliabilityService.recordEvent()` annotés `@Transactional(propagation = REQUIRES_NEW)` — les erreurs d'idempotence (DataIntegrityViolationException) n'invalident pas la transaction appelante

## Protections Appliquées

| Menace | Protection |
|--------|-----------|
| Double réservation concurrente | SELECT FOR UPDATE (PESSIMISTIC_WRITE) |
| IDOR sur profils/portfolio/services | Vérification userId dans chaque service |
| Faux avis | Vérification COMPLETED + unicité par réservation |
| Manipulation du score | Calculé backend uniquement, jamais exposé en écriture |
| Escalade de privilèges | Admin ne peut pas suspendre un autre admin |
| Tokens volés | Révocation en cascade (token family) |
| Injections SQL | Spring Data JPA + paramètres liés |
| Validation | Bean Validation + contraintes CHECK en base |
