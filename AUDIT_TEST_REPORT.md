# Addendum — correction Spring AMQP (2026-12-19)

The RabbitMQ converter issue identified in the audit below has since been corrected in Booking, Car, Flight, Hotel, and Payment. The original findings and results are retained as the historical audit snapshot; current validation is:

| Microservice | `mvnw.cmd -U clean compile` | Focused Rabbit tests | `mvnw.cmd clean test` |
|---|---|---|---|
| Booking | PASS (rc 0) | PASS (2 tests, including a real RabbitMQ round trip) | FAIL (rc 1): existing Hibernate `booking_events.id` CHAR vs BINARY(16) mismatch |
| Car | PASS (rc 0) | PASS (1 JSON converter test) | FAIL (rc 1): existing Hibernate `car_providers.id` CHAR vs BINARY(16) mismatch |
| Flight | PASS (rc 0) | PASS (1 JSON converter test) | FAIL (rc 1): existing Hibernate `flight_providers.id` CHAR vs BINARY(16) mismatch |
| Hotel | PASS (rc 0) | PASS (1 JSON converter test) | FAIL (rc 1): existing Hibernate `hotel_providers.id` CHAR vs BINARY(16) mismatch |
| Payment | PASS (rc 0) | PASS (1 JSON converter test) | FAIL (rc 1): existing Hibernate `exchange_rates.id` CHAR vs BINARY(16) mismatch |

All five POMs resolve Spring Boot 3.5.6 and Spring AMQP 3.2.7, and already include `spring-boot-starter-amqp`; no Maven dependency or version changes were needed. The supported API is `org.springframework.amqp.support.converter.Jackson2JsonMessageConverter`. A new JSON round-trip test was added to each service. Booking's broker test connected to the running RabbitMQ at `localhost:5672` using the Compose credentials, routed a JSON message through `travelbook.events`, and received it successfully from a temporary queue.

The five service properties now use `${RABBITMQ_USERNAME:travelbook}` and `${RABBITMQ_PASSWORD:travelbook123}`, retaining environment overrides while matching the Compose defaults.

This verifies converter serialization and broker routing, not end-to-end Saga processing. The existing provider-side reservation/payment queues still lack service consumers (`@RabbitListener`); full interservice processing remains unverified. The full test suites remain blocked by the pre-existing Hibernate/MySQL identifier-type mismatch and the project is not thereby validated as fully operational.

# Rapport d'audit et de tests TravelBook

**Date de l'audit :** 2026-12-19  
**Périmètre :** dépôt TravelBook, sept modules de services, configuration Docker Compose et schémas MySQL réellement présents.  
**Verdict :** **FAIL — le projet ne peut pas être déclaré fonctionnel.**

## Résumé exécutif

L'API Gateway compile, démarre et répond à son healthcheck. MySQL et RabbitMQ sont joignables et les six schémas attendus existent. En revanche, aucun des six microservices métier n'est opérationnel avec le code et les schémas présents :

- Auth et Hôtel échouent à la validation Hibernate : les identifiants JPA UUID sont attendus en `BINARY(16)`, alors que les colonnes SQL existantes sont en `CHAR(36)`.
- Booking, Flight, Car et Payment ne compilent pas après un build propre : leur `RabbitConfig` référence `JacksonJsonMessageConverter`, absent des versions Spring AMQP gérées par leurs POM.
- Les entités des six services ne correspondent pas aux colonnes réelles au-delà du type d'identifiant. Les détails sont listés ci-dessous.
- Le port 8081 est déjà publié par phpMyAdmin alors qu'Auth Service est configuré sur le même port.
- Aucun consommateur RabbitMQ n'a créé ses queues; le processus Saga n'est donc pas testable.

Trois nouveaux tests unitaires isolés Auth (cinq cas) passent. Ils ne remplacent ni les tests d'intégration ni les tests E2E, qui restent bloqués par les erreurs de compilation et de mapping SQL.

## Architecture et environnement audités

| Module | Port prévu | Base | Spring Boot / Java déclarés |
|---|---:|---|---|
| API Gateway | 8080 | — | 3.5.6 / 17 |
| Auth Service | 8081 | `db_auth` | 4.2.0 / 17 |
| Booking Service | 8082 | `db_booking` | 3.5.6 / 17 |
| Flight Service | 8083 | `db_flight` | 3.5.6 / 17 |
| Hotel Service | 8084 | `db_hotel` | 4.2.1 / 17 |
| Car Service | 8085 | `db_car` | 3.5.6 / 17 |
| Payment Service | 8086 | `db_payment` | 3.5.6 / 17 |

Environnement constaté : Java 21.0.12.1, Maven Wrapper présent dans les sept modules, pas de commande `mvn` globale, Docker 29.8.2 avec daemon actif, Docker Compose 5.5.1, Node.js 24.18.0. Le projet est une API sans interface web; Playwright n'est donc pas pertinent pour ce contrôle.

Les versions Spring Boot déclarées ne sont pas uniformes (3.5.6, 4.2.0 et 4.2.1); la propriété Java déclarée dans les POM est 17, pas 21. Elles n'ont pas été changées. Aucun POM ni dépendance n'a été modifié.

Un répertoire `spring-boot-starter-parent/` contient également un POM et un code d'exemple hors des sept services; il n'a ni wrapper Maven ni rôle de microservice identifiable.

## Résultats récapitulatifs

| Composant | Test | Résultat | Problème |
|---|---|---|---|
| API Gateway | `mvnw clean test` | PASS — rc 0, 1 test | Test existant limité au chargement du contexte |
| API Gateway | Démarrage + `/actuator/health` | PASS — HTTP 200 | Les clés de configuration de routes Spring Cloud sont dépréciées |
| Auth Service | `mvnw clean test` et démarrage | FAIL — rc 1 | Mapping de `users.id`: SQL `CHAR(36)`, Hibernate attend `BINARY(16)` |
| Booking Service | `mvnw clean test` | FAIL — rc 1 | `JacksonJsonMessageConverter` introuvable à la compilation propre |
| Flight Service | `mvnw clean test` | FAIL — rc 1 | Même incompatibilité de convertisseur RabbitMQ |
| Hotel Service | `mvnw clean test` | FAIL — rc 1 | Mapping de `hotel_providers.id`: SQL `CHAR(36)`, Hibernate attend `BINARY(16)` |
| Car Service | `mvnw clean test` | FAIL — rc 1 | Même incompatibilité de convertisseur RabbitMQ |
| Payment Service | `mvnw clean test` | FAIL — rc 1 | Même incompatibilité de convertisseur RabbitMQ |
| MySQL | Compose + schémas/colonnes/clés | PASS partiel | Serveur accessible et six bases présentes; mapping des services incompatible |
| RabbitMQ | API de gestion | PASS partiel | Broker accessible, mais exchange `travelbook.events` et queues applicatives absents |
| Docker Compose | `docker compose config` | PASS | Compose ne contient que MySQL, RabbitMQ et phpMyAdmin, aucun conteneur applicatif |
| REST API | Probes via Gateway | FAIL | `/api/auth/me` → 404; `/api/flights` → 500 |
| JWT | Tests unitaires isolés | PASS — 4 cas | Parcours Auth HTTP non testable tant que Auth ne démarre pas |
| Sécurité | Accès, rôles, propagation Gateway | UNVERIFIED | Pas d'intégration HTTP/Auth opérationnelle; les autres services n'ont pas de chaîne de sécurité |
| Saga/E2E | Flux réservation → paiement → confirmation | UNVERIFIED | Services/consommateurs non opérationnels; aucune queue RabbitMQ active |

## Erreurs constatées et causes

### 1. Compilation à froid

La commande `mvnw.cmd clean test` échoue pour Booking, Flight, Car et Payment. Le code importe `org.springframework.amqp.support.converter.JacksonJsonMessageConverter`; cette classe n'est pas présente dans l'API Spring AMQP fournie par les POM de ces modules (Spring Boot 3.5.6). Un ancien répertoire `target/` avait permis des compilations incrémentales antérieures sans détecter cette divergence. Le build propre confirme qu'il s'agit d'une erreur de compilation réelle.

**Correction effectuée :** aucune correction de production appliquée pendant cet audit. Les POM et dépendances ont été laissés inchangés. Le code RabbitMQ doit être aligné sur l'API de conversion JSON fournie par la version Spring AMQP déjà gérée.

### 2. Validation JPA et schémas préexistants

Les identifiants observés dans les six bases sont stockés en `CHAR(36)`; les entités UUID utilisent le mapping Hibernate par défaut en `BINARY(16)`. Auth échoue explicitement sur `users.id`, et Hôtel sur `hotel_providers.id`. `ddl-auto=validate` empêche le démarrage sans modifier le schéma.

Les schémas existants ont été inspectés via `information_schema`; aucune table, base ou donnée n'a été créée, modifiée ou supprimée pendant l'audit. Aucun fichier SQL de définition/migration n'a été trouvé.

### 3. Incompatibilités de colonnes relevées

| Service / table | Schéma existant | Mapping/contrat de code observé |
|---|---|---|
| Auth `users` | `enabled`, `first_name` et `last_name` obligatoires, `email` longueur 150 | Entité `active`; aucun mapping explicite vers `enabled`; UUID binaire; longueur email différente |
| Flight `flights` | `arrival_city`, horaires DATETIME départ/arrivée, prix, devise, sièges disponibles; pas de `destination`, `departure_date`, `total_seats` | Entité `destination`, date/heure séparées, capacité totale, sans devise ni arrivée |
| Flight `flight_reservations` | `passenger_name`, prix/devise obligatoires | Entité utilise sièges/statut et ne fournit pas ces colonnes requises |
| Hotel `rooms` | `currency` obligatoire; aucun `room_number` | Entité ne mappe pas la devise, ajoute `room_number` |
| Hotel `hotel_reservations` | `guests`, `rooms_count`, `reserved_price`, `currency` | Entité `rooms`, `total_price`, `user_id` |
| Car `cars` | `pickup_city`, devise obligatoire, pas de `city`/lieux de prise et retour | Entité mappe `city`, lieux pickup/return, pas de devise |
| Car `car_reservations` | dates DATETIME, `reserved_price`, devise obligatoire | Entité dates LocalDate, `total_price`, `user_id`, aucune devise |
| Payment `exchange_rates` | `base_currency`, `target_currency`, `exchange_rate` | Entité `from_currency`, `to_currency`, `rate` |
| Payment `payments` | `provider_transaction_id`; pas de `idempotency_key` | Entité exige une clé d'idempotence absente du schéma |
| Payment `transactions` | `transaction_reference`, devise, statuts `SUCCESS`/`PENDING`/`FAILED` | Entité `type`, statut libre, aucune devise |
| Payment `refunds` | devise obligatoire, statut ENUM, reason nullable | Entité sans devise, statut texte |
| Booking `bookings` | référence unique obligatoire, itinéraire/dates, ENUM de statuts existant | Entité n'a pas de référence; utilise le statut `PROCESSING` absent de l'ENUM SQL |
| Booking `booking_items` | `item_type`, `service_reservation_id`, nom/description/prix/devise; ENUM de statuts | Entité `type`, `reference_id`, quantité, `unit_price`, `provider_reservation_id` |
| Booking `booking_events` | JSON `event_data` | Entité écrit `payload` texte |

Il faut adapter chaque entité et ses services au schéma existant avant de retenter les tests d'intégration. Aucune migration SQL n'a été proposée ni exécutée.

### 4. Docker, ports et configuration

- `docker compose config` passe.
- MySQL était sain; RabbitMQ était en cours d'exécution. `docker compose up -d mysql rabbitmq` n'a pas supprimé ni recréé de volume.
- Les six schémas attendus (`db_auth`, `db_booking`, `db_flight`, `db_hotel`, `db_car`, `db_payment`) existent et leurs tables sont présentes.
- Le fichier Compose ne construit/démarre aucun microservice; il ne démarre que les trois outils d'infrastructure.
- phpMyAdmin publie le port hôte 8081, identique au port Auth Service. Une exécution normale locale ne peut pas faire écouter Auth sur ce port tant que ce conflit n'est pas résolu.
- RabbitMQ est créé avec le compte applicatif Compose, alors que les services de messagerie déclarent `guest/guest`. Le broker est joignable, mais aucune connexion de consommateur n'a pu être démontrée.
- La console RabbitMQ répond; son endpoint de métadonnées confirme RabbitMQ 4.4.2. L'API ne contient aucune queue applicative et ne trouve pas `travelbook.events` tant qu'un service ne peut pas démarrer.
- Spring Cloud charge les routes Gateway mais affiche un avertissement de migration des propriétés `spring.cloud.gateway.routes` vers `spring.cloud.gateway.server.webflux.routes`.

### 5. Routes, sécurité et Saga

- Gateway expose `/api/auth/**`, `/api/bookings/**`, `/api/flights/**`, `/api/hotels/**`, `/api/cars/**` et `/api/payments/**`.
- `GET /api/exchange-rates` n'a pas de route dédiée dans la configuration Gateway.
- Probe HTTP réelle : `/actuator/health` retourne 200; `/api/auth/me` retourne 404 car la cible 8081 actuellement occupée est phpMyAdmin; `/api/flights` retourne 500 car Flight Service n'est pas démarré.
- Le démarrage réel d'Auth sur le port de test 18081 échoue avant l'ouverture HTTP pendant la validation JPA.
- Aucun appel REST interservice n'a été trouvé pour la Saga; Booking publie des événements RabbitMQ.
- Les configurations Flight/Hotel/Car/Payment déclarent des queues, mais aucun `@RabbitListener` de réservation n'est présent dans ces services. Booking ne peut donc pas obtenir de confirmations de réservation.
- Le Booking listener traite une partie des événements, mais l'architecture complète de corrélation, paiement et compensation n'est pas prouvée.
- L'idempotence des événements n'est pas globale: le modèle d'événement requiert un UUID unique mais les événements internes en génèrent un nouveau.
- La Gateway ne valide pas les JWT. Les services métiers n'ont pas de configuration Spring Security; les endpoints ne sont pas protégés par rôle.
- Dans Auth, la configuration fournit `jwt.expiration=86400000`, tandis que `JwtService` lit `jwt.expiration-minutes` (défaut 60). La durée souhaitée par la configuration n'est donc pas utilisée.
- Le statut de désactivation du compte n'est pas revalidé lors de chaque authentification JWT.

## Tests ajoutés et exécutés

Nouveaux fichiers de test:

- `auth-service/src/test/java/com/travelbook/auth_service/JwtServiceTest.java`
- `auth-service/src/test/java/com/travelbook/auth_service/AuthRequestValidationTest.java`
- `auth-service/src/test/java/com/travelbook/auth_service/PasswordEncodingTest.java`

Commande exécutée:

```powershell
.\mvnw.cmd '-Dtest=JwtServiceTest,AuthRequestValidationTest,PasswordEncodingTest' test
```

Résultat réel : rc 0, 5 tests passés, 0 échec, 0 erreur, 0 ignoré. Les cas couvrent la lecture des claims JWT, la signature altérée, le token expiré, la validation d'inscription et BCrypt.

Ces tests sont unitaires et ne prouvent pas le démarrage du service, la persistance MySQL, les contrats HTTP, ni la Saga.

## Tests demandés non exécutables

| Parcours/endpoints | Statut | Motif |
|---|---|---|
| Auth register/login/me/change-password et JWT par HTTP | Non exécutés | Auth ne démarre pas (validation SQL) |
| CRUD Flight/Hotel/Car et réservations | Non exécutés | Build propre bloqué ou mapping SQL incompatible |
| Payment, idempotence, transactions, refund | Non exécutés | Build propre bloqué et colonnes différentes |
| Booking, événements et compensation | Non exécutés | Build propre bloqué; événements/queues incohérents |
| Accès sans authentification/autorisation | Non vérifié | Les services ciblés ne sont pas disponibles; la Gateway seule ne fournit pas de preuve |
| RabbitMQ producteurs/consommateurs et DLQ | Non exécutés | Aucun exchange/queue applicatif déclaré; les consommateurs sont absents |
| Persistance après redémarrage | Non exécutée | Aucun test d'écriture métier possible |
| E2E complet interservices | Non exécuté | Les services ne compilent/démarrent pas ensemble |

## Corrections appliquées pendant cet audit

- Ajout de trois classes de tests unitaires Auth (cinq cas), toutes exécutées avec succès.
- Aucun POM, dépendance, schéma SQL, volume ou source de production n'a été modifié pendant cette passe.
- Les erreurs de compilation, mappings JPA et contrats interservices restent à corriger; l'état du projet est donc **non fonctionnel** jusqu'à leur résolution et à une nouvelle validation complète.

## Instructions de démarrage (après corrections)

1. Démarrer l'infrastructure sans supprimer les volumes :

   ```powershell
   docker compose up -d mysql rabbitmq
   docker compose ps
   ```

2. Résoudre le conflit de port 8081 entre phpMyAdmin et Auth, et aligner la configuration RabbitMQ des applications avec Compose.
3. Mapper les entités au schéma SQL existant (ne pas désactiver `ddl-auto=validate`).
4. Corriger le convertisseur AMQP dans les modules concernés sans changer les dépendances, sauf décision explicite.
5. Pour chaque module, exécuter :

   ```powershell
   .\mvnw.cmd clean test
   .\mvnw.cmd spring-boot:run
   ```

6. Après réussite de tous les tests de contexte et migrations/mappings validés, exécuter les tests HTTP, sécurité, RabbitMQ puis E2E. Ces commandes ne signifient pas que les services démarrent actuellement.

## Conclusion

L'infrastructure MySQL/RabbitMQ est présente, mais l'application n'est pas encore exécutable de bout en bout. Le seul composant validé au niveau démarrage est l'API Gateway; le seul nouveau lot de tests réussi est le lot unitaire isolé d'Auth. Les six services métier, la sécurité distribuée, les échanges RabbitMQ et le parcours E2E doivent être corrigés puis retestés avant de considérer TravelBook comme fonctionnel.
