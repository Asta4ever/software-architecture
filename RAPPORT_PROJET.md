# Rapport technique du projet TravelBook

**Date du rapport :** 19 décembre 2026  
**Périmètre :** code source actuel des sept modules applicatifs, leurs POM et fichiers `application.properties`, Docker Compose, rapports d'audit et rapports de tests déjà présents.  
**Nature de la mission :** analyse statique et synthèse des validations antérieures. Aucun code source, schéma SQL, donnée MySQL ou volume Docker n'a été modifié pendant la rédaction de ce rapport. Les tests et le démarrage des applications n'ont pas été relancés pour cette mission.

## Table des matières

1. [Synthèse](#1-synthèse)
2. [Architecture et modules](#2-architecture-et-modules)
3. [Bases de données et mappings JPA](#3-bases-de-données-et-mappings-jpa)
4. [Communications interservices](#4-communications-interservices)
5. [Sécurité](#5-sécurité)
6. [Docker et infrastructure](#6-docker-et-infrastructure)
7. [API REST et Swagger](#7-api-rest-et-swagger)
8. [Installation et lancement sous Windows CMD](#8-installation-et-lancement-sous-windows-cmd)
9. [Tests et état des validations](#9-tests-et-état-des-validations)
10. [Problèmes détectés et solutions recommandées](#10-problèmes-détectés-et-solutions-recommandées)
11. [Diagrammes d'architecture](#11-diagrammes-darchitecture)
12. [État d'avancement](#12-état-davancement)
13. [Recommandations et perspectives](#13-recommandations-et-perspectives)
14. [Conclusion](#14-conclusion)

## 1. Synthèse

TravelBook est un backend de réservation organisé en six microservices métiers et une API Gateway. Les domaines Auth, Booking, Flight, Hotel, Car et Payment possèdent chacun leur propre module Maven et leur propre schéma MySQL. Une Gateway réactive centralise six routes HTTP. RabbitMQ est configuré dans cinq services, principalement pour le flux d'orchestration Booking.

Le code représente les opérations CRUD et les règles métier principales, mais la solution n'est pas démontrée comme un système complet de réservation. Les consommateurs RabbitMQ des services Flight, Hotel, Car et Payment sont absents; la Gateway ne protège pas les routes par JWT; le parcours asynchrone de réservation ne peut donc pas être considéré comme opérationnel de bout en bout. Le paiement est simulé, sans prestataire bancaire.

Les éléments de validation disponibles sont positifs pour les tests de contexte et les mappings JPA après les corrections consignées dans [TRAVELBOOK_DATABASE_AUDIT.md](./TRAVELBOOK_DATABASE_AUDIT.md). Les anciens résultats du [rapport de validation runtime](./runtime-validation-report.md) décrivent un état antérieur aux corrections AMQP et JPA; ils ne doivent pas être lus comme l'état actuel. La tentative de démarrage Auth la plus récente signalée dans l'historique a échoué au build Maven, sans sortie diagnostique exploitable. Les démarrages autonomes des six services ne sont donc pas tous confirmés.

### Périmètre réel du dépôt

- Sept modules applicatifs sont présents : `api-gateway` et les six services métiers.
- Il n'existe pas de POM parent agrégateur à la racine. Les modules sont construits séparément avec leurs Maven Wrappers.
- Le répertoire [spring-boot-starter-parent](./spring-boot-starter-parent/pom.xml) contient un POM d'exemple et une classe `App`; il n'est pas le parent utilisé par les modules TravelBook, qui déclarent un parent Spring Boot avec `<relativePath/>`.
- `backup-m2e-session-scope-20261218`, les archives ZIP, `.metadata` et les répertoires `target` sont des sauvegardes, métadonnées IDE ou artefacts générés; ils ne sont pas des services applicatifs supplémentaires.
- Aucun frontend ou client d'interface graphique n'a été identifié dans les sources examinées.
- Aucun fichier SQL de création ou de migration des six bases n'a été identifié.

## 2. Architecture et modules

### 2.1 Technologies réellement déclarées

| Technologie | Version/configuration observée | Utilisation |
|---|---|---|
| Java | Runtime Java 21 observé dans les validations antérieures; `<java.version>17</java.version>` dans les POM | Compilation des modules avec un niveau de langage déclaré 17 |
| Spring Boot | 3.5.6 dans Gateway, Booking, Car, Flight, Hotel, Payment; 4.2.0 dans Auth | Framework des applications |
| Hibernate | 6.6.29 dans les services Boot 3.5.6 et 7.4.15 dans Auth, d'après les audits antérieurs | ORM/JPA |
| Spring Data JPA | Dépendance dans les six services de données, pas dans Gateway | Repositories et persistance |
| Spring AMQP | `spring-boot-starter-amqp` dans Booking, Car, Flight, Hotel, Payment; version résolue indiquée précédemment : 3.2.7 | RabbitMQ |
| Spring Cloud Gateway | Spring Cloud BOM 2025.0.0; Gateway WebFlux | Proxy HTTP réactif |
| MySQL | Image Compose `mysql:8.4` | Stockage relationnel séparé par service |
| RabbitMQ | Image Compose `rabbitmq:4-management` | Messagerie asynchrone |
| OpenAPI | `springdoc-openapi-starter-webmvc-ui` 2.8.13 déclaré dans Auth, Payment et Gateway | Documentation API potentielle |
| Maven | Maven Wrapper présent dans chacun des sept modules | Build et lancement |
| Docker Compose | Fichier racine `docker-compose.yml` | MySQL, RabbitMQ, phpMyAdmin |

Les dépendances ne sont pas centralisées dans un POM réacteur racine. La version Java déclarée est 17 même si Java 21 est l'environnement visé. Auth utilise un niveau de Spring Boot différent du reste de l'application; cette hétérogénéité augmente le coût d'alignement et de compatibilité.

### 2.2 Inventaire des modules

| Module | Rôle et responsabilités | Port configuré | Base | Communications et dépendances principales |
|---|---|---:|---|---|
| API Gateway | Routage HTTP vers les services; Actuator | 8080 | Aucune | Spring Cloud Gateway WebFlux; destinations locales statiques |
| Auth Service | Inscription, connexion, profil, changement de mot de passe, désactivation, JWT | 8081 | `db_auth` | Spring MVC/WebMVC, Spring Security, JPA, MySQL, Validation |
| Booking Service | Création, consultation, annulation, journalisation et orchestration d'une réservation | 8082 | `db_booking` | Spring Web, JPA, MySQL, RabbitMQ; producteur et listener |
| Flight Service | Catalogue de vols, recherche, capacité et réservations | 8083 | `db_flight` | Spring Web, JPA, MySQL, RabbitMQ configuré |
| Hotel Service | Hôtels, chambres, recherche et réservations | 8084 | `db_hotel` | Spring Web, JPA, MySQL, RabbitMQ configuré |
| Car Service | Catalogue de voitures, recherche et réservations par période | 8085 | `db_car` | Spring Web, JPA, MySQL, RabbitMQ configuré |
| Payment Service | Paiements, transactions, remboursements et consultation des taux | 8086 | `db_payment` | Spring Web, JPA, MySQL, RabbitMQ configuré; paiement simulé |

### 2.3 Composants par service

| Service | Entités | Repositories | Services métier | Controllers et autres composants |
|---|---|---|---|---|
| Auth | `User`, `RefreshToken` | `UserRepository`, `RefreshTokenRepository` | `AuthService` | `AuthController`, `SecurityConfig`, `JwtService`, `JwtAuthenticationFilter`, gestionnaire global d'exceptions |
| Booking | `Booking`, `BookingItem`, `BookingEvent` | `BookingRepository`, `BookingItemRepository`, `BookingEventRepository` | `BookingService` | `BookingController`, `BookingEventListener`, `RabbitConfig`, `EventEnvelope` |
| Flight | `Flight`, `FlightProvider`, `FlightReservation` | `FlightRepository`, `FlightProviderRepository`, `FlightReservationRepository` | `FlightService` | `FlightController`, `RabbitConfig`, gestionnaires d'exceptions |
| Hotel | `Hotel`, `HotelProvider`, `Room`, `HotelReservation` | `HotelRepository`, `HotelProviderRepository`, `RoomRepository`, `HotelReservationRepository` | `HotelService` | `HotelController`, `RabbitConfig`, gestionnaires d'exceptions |
| Car | `Car`, `CarProvider`, `CarReservation` | `CarRepository`, `CarProviderRepository`, `CarReservationRepository` | `CarService` | `CarController`, `RabbitConfig`, gestionnaires d'exceptions |
| Payment | `Payment`, `Transaction`, `Refund`, `ExchangeRate` | `PaymentRepository`, `TransactionRepository`, `RefundRepository`, `ExchangeRateRepository` | `PaymentService` | `PaymentController`, `RabbitConfig`, gestionnaire global d'exceptions |
| API Gateway | Aucune entité métier | Aucun | Aucun service métier | `ApiGatewayApplication`; les routes sont en propriétés, pas en controllers applicatifs |

Les entités `*Provider` sont représentées et référencées par les modèles, mais aucun controller ou service de gestion/intégration fournisseur n'a été identifié. Les URL fournisseurs stockées dans ces entités ne constituent pas, à elles seules, une intégration réelle à une API de fournisseur.

### 2.4 Structure des projets

Chaque module contient sa propre paire `pom.xml` / `mvnw.cmd`, ses sources Java, ses ressources et ses tests. Les fichiers de configuration principaux sont :

- [API Gateway - POM](./api-gateway/pom.xml) et [application.properties](./api-gateway/src/main/resources/application.properties)
- [Auth Service - POM](./auth-service/pom.xml) et [application.properties](./auth-service/src/main/resources/application.properties)
- [Booking Service - POM](./booking-service/pom.xml) et [application.properties](./booking-service/src/main/resources/application.properties)
- [Flight Service - POM](./flight-service/pom.xml) et [application.properties](./flight-service/src/main/resources/application.properties)
- [Hotel Service - POM](./hotel-service/pom.xml) et [application.properties](./hotel-service/src/main/resources/application.properties)
- [Car Service - POM](./car-service/pom.xml) et [application.properties](./car-service/src/main/resources/application.properties)
- [Payment Service - POM](./payment-service/pom.xml) et [application.properties](./payment-service/src/main/resources/application.properties)

## 3. Bases de données et mappings JPA

Les six services utilisent des schémas distincts sur MySQL, configurés sur `localhost:3307`. Les mappings actuels gardent `spring.jpa.hibernate.ddl-auto=validate`. Le rapport de base de données précédent indique que les 19 tables ont été examinées en lecture seule et que les tests de mapping des six services ont validé les contextes Hibernate. La liste ci-dessous résume les colonnes métier importantes; elle n'est pas un substitut aux DDL complets.

### 3.1 Schémas, tables et relations

| Base | Table | Colonnes importantes et relations |
|---|---|---|
| `db_auth` | `users` | `id`, `email` unique, `password`, `first_name`, `last_name`, `phone`, `role`, `enabled`, `created_at`, `updated_at` |
| `db_auth` | `refresh_tokens` | `id`, `user_id`, `token_hash` unique, `expires_at`, `revoked`, `created_at`; `user_id` est indexé et la relation JPA pointe vers `users`; le DDL audité ne déclarait pas de FK physique |
| `db_booking` | `bookings` | `id`, `user_id`, `booking_reference` unique, `departure_city`, `destination_city`, `start_date`, `end_date`, `total_amount`, `currency`, `status`, `failure_reason`, timestamps |
| `db_booking` | `booking_items` | `id`, `booking_id`, `item_type`, `service_reservation_id`, `item_name`, `description`, `price`, `currency`, `status`, `created_at`; FK vers `bookings` |
| `db_booking` | `booking_events` | `id`, `booking_id`, `event_type`, `event_data` JSON, `created_at`; FK vers `bookings` |
| `db_car` | `cars` | `id`, `provider_id`, `brand`, `model`, `category`, `registration_number`, `pickup_city`, `price_per_day`, `currency`, `available`; FK vers `car_providers` |
| `db_car` | `car_providers` | `id`, `name`, `api_url`, `active`, `timeout_seconds` |
| `db_car` | `car_reservations` | `id`, `booking_id`, `car_id`, `pickup_date`, `return_date`, `pickup_location`, `return_location`, `reserved_price`, `currency`, `status`, `created_at`; FK vers `cars` |
| `db_flight` | `flights` | `id`, `provider_id`, `flight_number`, `airline`, `departure_city`, `arrival_city`, aéroports, `departure_time`, `arrival_time`, `price`, `currency`, `available_seats`, `status`; FK vers `flight_providers` |
| `db_flight` | `flight_providers` | `id`, `name`, `api_url`, `active`, `timeout_seconds` |
| `db_flight` | `flight_reservations` | `id`, `booking_id`, `flight_id`, `passenger_name`, `passenger_email`, `seats`, `reserved_price`, `currency`, `status`, `created_at`; FK vers `flights` |
| `db_hotel` | `hotels` | `id`, `provider_id`, `name`, `description`, `city`, `country`, `address`, `stars`, `status`; FK vers `hotel_providers` |
| `db_hotel` | `hotel_providers` | `id`, `name`, `api_url`, `active`, `timeout_seconds` |
| `db_hotel` | `rooms` | `id`, `hotel_id`, `room_type`, `description`, `price_per_night`, `currency`, `capacity`, `available_rooms`; FK vers `hotels` |
| `db_hotel` | `hotel_reservations` | `id`, `booking_id`, `room_id`, `check_in`, `check_out`, `guests`, `rooms_count`, `reserved_price`, `currency`, `status`, `created_at`; FK vers `rooms` |
| `db_payment` | `payments` | `id`, `booking_id`, `amount`, `currency`, `payment_method`, `status`, `provider_transaction_id`, timestamps; `booking_id` est une référence externe sans FK vers `db_booking` |
| `db_payment` | `transactions` | `id`, `payment_id`, `transaction_reference` unique, `amount`, `currency`, `status`, `response_message`, `created_at`; FK vers `payments` |
| `db_payment` | `refunds` | `id`, `payment_id`, `amount`, `currency`, `reason`, `status`, `created_at`; FK vers `payments` |
| `db_payment` | `exchange_rates` | `id`, `base_currency`, `target_currency`, `exchange_rate`, `updated_at`; paire de devises unique |

### 3.2 Clés, types et stratégie d'identifiants

- Les identifiants UUID persistés audités sont stockés sous forme `CHAR(36)`, et non `BINARY(16)`.
- Les entités utilisent `@GeneratedValue(strategy = GenerationType.UUID)` et `@JdbcTypeCode(SqlTypes.CHAR)` avec une colonne de longueur 36. Les UUID scalaires de liaison interservices sont également représentés comme chaînes CHAR dans les bases qui les stockent.
- Les relations physiques restent à l'intérieur d'un même schéma : réservation vers catalogue, détail/événement vers Booking, room vers Hotel, et refund/transaction vers Payment.
- Les références `user_id` et `booking_id` interservices sont des UUID scalaires, sans FK entre bases indépendantes.
- Les montants utilisent des `DECIMAL` de précision monétaire; les statuts sont modélisés par des enums texte. `booking_events.event_data` est JSON.
- Les mappings UUID ont été alignés sur le schéma conservé. La validation Hibernate reste `validate`; aucun `update` ou `create` n'est configuré.

### 3.3 Limites de persistance identifiées

Pour conserver les colonnes existantes, certains champs Java sont `@Transient` ou dérivés :

- Booking : `BookingItem.referenceId`, `quantity` et `unitPrice`; `BookingEvent.eventId` est conservé dans le JSON d'événement plutôt que comme colonne.
- Car, Flight et Hotel : certaines données de demande ou de présentation, notamment `userId`, lieux de prise/retour, capacité totale d'un vol et numéro de chambre, ne sont pas persistées par ces entités.
- Payment : `Payment.idempotencyKey` et `Transaction.type` ne sont pas des colonnes. La clé d'idempotence de paiement est portée par `transactions.transaction_reference`.

Ces champs peuvent être disponibles dans l'objet au cours de la requête mais ne sont pas garantis après relecture de la base ou redémarrage. Pour rendre ces données durables, une migration additive et contrôlée serait nécessaire; aucune migration n'est incluse ou exécutée ici.

## 4. Communications interservices

### 4.1 Communication synchrone

La communication HTTP actuellement évidente dans le code est le proxy de la Gateway. Elle utilise des URLs locales codées dans les propriétés :

| Route Gateway | Destination |
|---|---|
| `/api/auth/**` | Auth Service `localhost:8081` |
| `/api/bookings/**` | Booking Service `localhost:8082` |
| `/api/flights/**` | Flight Service `localhost:8083` |
| `/api/hotels/**` | Hotel Service `localhost:8084` |
| `/api/cars/**` | Car Service `localhost:8085` |
| `/api/payments/**` | Payment Service `localhost:8086` |

Aucun usage de Feign, `RestTemplate`, `RestClient` ou `WebClient` entre services métier n'a été trouvé. Les URL `localhost` conviennent à des processus locaux sur le même hôte; elles ne fonctionneraient pas telles quelles entre conteneurs Docker, où les noms DNS de service devraient être utilisés. La route Payment ne couvre pas `/api/exchange-rates`.

### 4.2 Communication asynchrone RabbitMQ

Les cinq modules Booking, Car, Flight, Hotel et Payment déclarent un topic exchange durable nommé `travelbook.events`, ainsi qu'un `RabbitTemplate` avec `Jackson2JsonMessageConverter`. Les files et clés déclarées sont :

| Producteur/consommateur prévu | Queue | Routing keys configurées | État observé dans le code |
|---|---|---|---|
| Booking | `booking.events.queue` | `trip.#`, `flight.reserved`, `flight.reservation.failed`, `hotel.reserved`, `hotel.reservation.failed`, `car.reserved`, `car.reservation.failed`, `payment.#` | Listener `BookingEventListener` présent |
| Flight | `flight.reservation.requests` | `flight.reservation.requested` | Queue et binding présents; aucun listener Flight |
| Car | `car.reservation.requests` | `car.reservation.requested` | Queue et binding présents; aucun listener Car |
| Hotel | `hotel.reservation.requests` | `hotel.reservation.requested` | Queue et binding présents; aucun listener Hotel |
| Payment | `payment.requests` | `payment.requested` | Queue et binding présents; aucun listener Payment |

Booking publie `trip.requested`, puis des demandes `flight.reservation.requested`, `hotel.reservation.requested` ou `car.reservation.requested`. Son listener attend des confirmations et des échecs, et publie `payment.requested` lorsque les éléments sont réservés. Les services fournisseurs n'ont cependant pas les consommateurs nécessaires pour recevoir ces demandes, et aucun producteur de confirmations métier n'a été identifié. La configuration des queues ne suffit donc pas à établir un échange interservice opérationnel.

Le test `RabbitBrokerRoundTripTest` de Booking a précédemment effectué un aller-retour JSON réel avec RabbitMQ. Cela valide une route et le convertisseur dans ce test, mais ne valide pas le Saga complet. Aucun test de consommation par Flight, Hotel, Car ou Payment n'est présent.

Des contrats de données sont aussi incomplets : l'événement de Booking contient un identifiant et une quantité pour certains items, alors que les API de réservation exigent des dates, voyageurs/passagers ou lieux. Même après ajout de listeners, il faudra compléter et versionner l'enveloppe d'événement.

### 4.3 Cycle de réservation et paiement

Le code Booking crée une réservation `PENDING`, enregistre les items et événements, puis publie des événements RabbitMQ. Le listener est conçu pour basculer les items en réservés, envoyer une demande de paiement, puis confirmer Booking au reçu de `PaymentCompleted`. Les événements réellement produits par les services aval ne sont pas implémentés dans leurs sources actuelles; les statuts finaux du Saga ne peuvent donc pas être tenus pour acquis.

Le chemin d'échec présente un défaut logique : `failService` positionne l'état `FAILED`, puis appelle `cancel`, qui remplace l'état par `CANCELLED`. En outre, l'identifiant d'événement reçu est transmis comme identifiant de réservation dans le chemin d'échec, et le listener ne renseigne pas l'identifiant de réservation fournisseur dans `BookingItem`. Les opérations de compensation à l'annulation ne sont donc pas établies.

Payment expose un flux REST, mais aucune consommation RabbitMQ n'effectue le paiement demandé par Booking. Son code marque immédiatement le paiement comme terminé à l'aide d'une simulation locale; aucun fournisseur de paiement réel n'est appelé et aucune confirmation RabbitMQ n'est émise.

## 5. Sécurité

### 5.1 Authentification et autorisation

- Auth utilise Spring Security avec des sessions `STATELESS`, un filtre JWT maison et `BCryptPasswordEncoder`.
- `POST /api/auth/register`, `POST /api/auth/login` et `/actuator/health` sont configurés comme publics dans Auth. Les autres routes Auth exigent une authentification.
- Le JWT est signé avec HMAC-SHA256 et contient un identifiant sujet, un email, un rôle et une expiration. Les tests unitaires Auth couvrent les claims, une signature altérée et un token expiré.
- Le rôle est transformé en autorité `ROLE_*`, mais aucun `@PreAuthorize` ou contrôle par rôle n'a été trouvé dans les routes métier.
- La Gateway ne déclare pas de Spring Security ni de filtre JWT. Les services Booking, Flight, Hotel, Car et Payment ne déclarent pas non plus de chaîne Spring Security. Leurs routes sont donc dépourvues de protection applicative démontrée lorsqu'elles sont exposées directement ou via la Gateway.
- Les identifiants `userId` et `bookingId` fournis par les clients ne sont pas validés par des appels au service Auth/Booking. Il n'existe pas de vérification générale de propriété d'une réservation.

### 5.2 Points de sécurité à corriger

1. La configuration contient une valeur JWT par défaut de développement; les identifiants MySQL et les valeurs par défaut RabbitMQ sont définis localement dans les fichiers de configuration/Compose. Ils doivent être externalisés et remplacés en production. Les valeurs sensibles ne sont pas reproduites dans ce rapport.
2. `application.properties` expose `jwt.expiration`, tandis que `JwtService` lit `jwt.expiration-minutes` avec une valeur par défaut distincte. La durée déclarée n'est donc pas celle effectivement lue par le service.
3. Le filtre ne vérifie pas l'état `enabled` de l'utilisateur en base lors de chaque requête. Un token déjà émis peut rester utilisable jusqu'à son expiration après désactivation.
4. L'API ne met pas en œuvre de flux de refresh token, révocation ou logout, malgré l'entité et le repository `RefreshToken`.
5. Les routes Swagger Auth ne figurent pas dans les routes explicitement publiques et sont donc soumises à `anyRequest().authenticated()`.
6. Aucun contrôle de fréquence de connexion, rotation de clé, aud/iss, révocation centralisée ou communication interservice authentifiée n'a été identifié.

## 6. Docker et infrastructure

Le [docker-compose.yml](./docker-compose.yml) déclare trois conteneurs :

| Service Compose | Image | Ports hôte | Persistance et dépendances |
|---|---|---|---|
| MySQL | `mysql:8.4` | 3307 vers 3306 | Volume nommé `mysql_data`; healthcheck MySQL |
| RabbitMQ | `rabbitmq:4-management` | 5672 et 15672 | Pas de volume persistant ni de healthcheck défini |
| phpMyAdmin | `phpmyadmin:latest` | 8081 vers 80 | Attend l'état healthy de MySQL |

La configuration Compose ne construit ni ne démarre les sept modules Java. Elle ne contient pas de Dockerfile applicatif. Elle crée `travelbook` comme base initiale via les variables MySQL, tandis que les applications JDBC pointent sur six schémas `db_*`. Sur un volume neuf, ces six bases et leurs tables ne sont pas initialisées par ce Compose. Le fait qu'elles existent dans l'environnement audité dépend donc d'un état MySQL déjà préparé/persistant.

La publication de phpMyAdmin sur le port 8081 entre en conflit avec le port Auth Service 8081. La Gateway cible Auth sur ce même port. Cette collision a été observée dans le rapport runtime antérieur : le proxy Auth atteignait alors le service hôte de phpMyAdmin et retournait 404.

MySQL conserve les données grâce à `mysql_data`. RabbitMQ n'a pas de volume déclaré; la persistance de ses messages/définitions lors de la recréation du conteneur n'est pas garantie par ce fichier. Le healthcheck ne concerne que MySQL.

Les paramètres de connexion utilisent `localhost` pour des services exécutés sur l'hôte. Pour containeriser les applications, il faudra changer les hôtes vers les noms DNS Compose et ajouter services applicatifs, healthchecks, dépendances de démarrage et gestion des secrets. Ne pas utiliser `docker compose down -v` sur un environnement contenant des données à conserver.

## 7. API REST et Swagger

Les routes ci-dessous sont définies par les annotations des controllers. Les réponses exactes n'ont pas toutes fait l'objet de tests HTTP; les types indiqués sont ceux déclarés par le code. Les créations répondent explicitement HTTP 201, les suppressions Car/Flight/Hotel en HTTP 204; les autres réponses suivent le statut standard Spring (généralement 200).

### 7.1 Auth Service

| Méthode et route | Paramètres/requête | Réponse et accès |
|---|---|---|
| `POST /api/auth/register` | JSON `RegisterRequest` : email, mot de passe, prénom, nom, téléphone optionnel | 201, `AuthResponse` avec token et informations du compte; public |
| `POST /api/auth/login` | JSON `LoginRequest` : email et mot de passe | `AuthResponse`; public |
| `GET /api/auth/me` | Aucun paramètre | `UserResponse`; authentifié |
| `PUT /api/auth/me` | JSON `UpdateProfileRequest` | `UserResponse`; authentifié |
| `PUT /api/auth/change-password` | JSON `ChangePasswordRequest` | JSON avec message; authentifié |
| `PUT /api/auth/me/deactivate` | Aucun paramètre | JSON avec message; authentifié |

La validation de l'inscription impose une adresse email et un mot de passe de longueur minimale 8. Aucun endpoint refresh-token ou logout n'est présent.

### 7.2 Booking Service

| Méthode et route | Paramètres/requête | Réponse |
|---|---|---|
| `POST /api/bookings` | JSON `CreateBookingRequest` : `userId`, devise optionnelle, liste non vide d'items (`type`, `referenceId`, quantité, `unitPrice`) | 201, `BookingResponse`; publie les événements |
| `GET /api/bookings` | Paramètres Spring `Pageable` | Page de `BookingResponse` |
| `GET /api/bookings/{id}` | UUID `id` | `BookingResponse` |
| `GET /api/bookings/user/{userId}` | UUID `userId` | Liste de `BookingResponse` |
| `PUT /api/bookings/{id}/cancel` | UUID `id` | `BookingResponse` |
| `GET /api/bookings/{id}/events` | UUID `id` | Liste de `BookingEvent` |

Il n'y a pas de route REST de paiement/confirmation dédiée. Les données de réservation spécifiques aux vols, hôtels ou voitures ne sont pas toutes représentées dans `CreateBookingRequest`.

### 7.3 Flight Service

| Méthode et route | Paramètres/requête | Réponse |
|---|---|---|
| `POST /api/flights` | JSON `FlightRequest` : compagnie, numéro, villes, dates/heures départ-arrivée, sièges, prix, devise | 201, `FlightResponse` |
| `GET /api/flights` | `Pageable` | Page de vols |
| `GET /api/flights/{id}` | UUID `id` | `FlightResponse` |
| `GET /api/flights/search` | Query optionnels `departureCity`, `destination`, `date`, `minPrice`, `maxPrice`, `airline` | Liste de vols |
| `PUT /api/flights/{id}` | UUID `id`, JSON `FlightRequest` | `FlightResponse` |
| `DELETE /api/flights/{id}` | UUID `id` | 204 |
| `POST /api/flights/reservations` | JSON `FlightReservationRequest` : booking, vol, sièges, nom de passager, email optionnel | 201, `FlightReservation` |
| `GET /api/flights/reservations/{id}` | UUID `id` | `FlightReservation` |
| `PUT /api/flights/reservations/{id}/cancel` | UUID de réservation | `FlightReservation` |

### 7.4 Hotel Service

| Méthode et route | Paramètres/requête | Réponse |
|---|---|---|
| `POST /api/hotels` | JSON `HotelRequest` : nom, ville, pays, adresse optionnelle, étoiles | 201, `HotelResponse` |
| `GET /api/hotels` | `Pageable` | Page d'hôtels |
| `GET /api/hotels/{id}` | UUID `id` | `HotelResponse` |
| `GET /api/hotels/search` | Query optionnels `city`, `country`, `stars` | Liste d'hôtels |
| `PUT /api/hotels/{id}` | UUID `id`, JSON `HotelRequest` | `HotelResponse` |
| `DELETE /api/hotels/{id}` | UUID `id` | 204 |
| `GET /api/hotels/{id}/rooms` | UUID d'hôtel | Liste de `RoomResponse` |
| `POST /api/hotels/reservations` | JSON `HotelReservationRequest` : booking, chambre, dates, chambres, voyageurs | 201, `HotelReservation` |
| `GET /api/hotels/reservations/{id}` | UUID de réservation | `HotelReservation` |
| `PUT /api/hotels/reservations/{id}/cancel` | UUID de réservation | `HotelReservation` |

### 7.5 Car Service

| Méthode et route | Paramètres/requête | Réponse |
|---|---|---|
| `POST /api/cars` | JSON `CarRequest` : marque, modèle, catégorie, ville, lieux optionnels, prix/jour, devise | 201, `CarResponse` |
| `GET /api/cars` | `Pageable` | Page de voitures |
| `GET /api/cars/{id}` | UUID `id` | `CarResponse` |
| `GET /api/cars/search` | Query optionnels `city`, `category`, `brand`, `model` | Liste de voitures |
| `PUT /api/cars/{id}` | UUID `id`, JSON `CarRequest` | `CarResponse` |
| `DELETE /api/cars/{id}` | UUID `id` | 204 |
| `POST /api/cars/reservations` | JSON `CarReservationRequest` : booking, voiture, dates pickup/retour, lieux optionnels | 201, `CarReservation` |
| `GET /api/cars/reservations/{id}` | UUID de réservation | `CarReservation` |
| `PUT /api/cars/reservations/{id}/cancel` | UUID de réservation | `CarReservation` |

### 7.6 Payment Service

| Méthode et route | Paramètres/requête | Réponse |
|---|---|---|
| `POST /api/payments` | JSON `PaymentRequest` : booking, montant, devise, moyen de paiement, clé d'idempotence | 201, `PaymentResponse` |
| `GET /api/payments/{id}` | UUID de paiement | Entité `Payment` |
| `GET /api/payments/booking/{bookingId}` | UUID `bookingId` | Liste de `Payment` |
| `POST /api/payments/{id}/refund` | UUID de paiement, JSON `RefundRequest` : montant, motif | Entité `Refund` |
| `GET /api/payments/{id}/transactions` | UUID de paiement | Liste de `Transaction` |
| `GET /api/exchange-rates` | Aucun paramètre | Liste de `ExchangeRate` |

La Gateway ne route que `/api/payments/**`; la route `/api/exchange-rates` n'est pas accessible par ce proxy avec la configuration actuelle.

### 7.7 Swagger/OpenAPI

- Auth et Payment déclarent `springdoc-openapi-starter-webmvc-ui` 2.8.13. Les URLs Springdoc usuelles seraient `http://localhost:8081/swagger-ui/index.html` et `http://localhost:8086/swagger-ui/index.html`, ainsi que `/v3/api-docs`; elles n'ont pas été confirmées par une sonde HTTP actuelle.
- Les routes de documentation Auth ne sont pas explicitement autorisées dans `SecurityConfig`; elles devraient exiger un JWT.
- Les modules Booking, Flight, Hotel et Car ne déclarent pas de dépendance Springdoc dans leurs POM.
- Gateway déclare l'UI Springdoc WebMVC alors qu'elle utilise Spring Cloud Gateway WebFlux. Cette association est un risque de compatibilité; le starter WebFlux est celui à évaluer pour une application réactive. L'URL `http://localhost:8080/swagger-ui/index.html` n'est donc pas considérée comme validée.
- Aucun `@Operation` ou configuration OpenAPI métier spécifique n'a été trouvé.

## 8. Installation et lancement sous Windows CMD

Cette procédure décrit les commandes configurées; elle ne constitue pas une preuve de démarrage réussi. Les bases existantes doivent être conservées.

### 8.1 Prérequis

1. JDK 21 installé et accessible dans le terminal VS Code (`java -version`). Les POM ciblent actuellement Java 17; les deux niveaux doivent être harmonisés dans une évolution dédiée.
2. Docker Desktop démarré avec Docker Compose v2.
3. Maven Wrapper inclus dans chaque module; une installation Maven globale n'est pas requise. L'accès réseau peut être nécessaire au premier téléchargement des dépendances.
4. Les schémas `db_auth`, `db_booking`, `db_car`, `db_flight`, `db_hotel` et `db_payment` doivent déjà exister avec leurs tables. Aucun script de schéma/initialisation n'a été trouvé dans le projet.

### 8.2 Démarrer l'infrastructure

Dans une fenêtre CMD :

```cmd
cd /d "D:\iit\2 anne\architecture logicielle\TravelBookProjet"
docker compose config
docker compose up -d mysql rabbitmq
docker compose ps
docker compose logs --tail=100 mysql rabbitmq
```

Le fichier Compose peut aussi démarrer phpMyAdmin avec `docker compose up -d`; son port hôte 8081 empêche Auth d'écouter sur le même port. Pour démarrer Auth sans modifier ni supprimer de données, arrêter seulement phpMyAdmin :

```cmd
docker compose stop phpmyadmin
```

Ne pas utiliser `docker compose down -v` sur une base à conserver. `docker compose down` arrête les conteneurs sans demander la suppression du volume nommé.

### 8.3 Compiler et tester un module

Chaque module est indépendant. Exemple :

```cmd
cd /d "D:\iit\2 anne\architecture logicielle\TravelBookProjet\auth-service"
mvnw.cmd clean test
```

Répéter dans chacun des répertoires `api-gateway`, `auth-service`, `booking-service`, `flight-service`, `hotel-service`, `car-service` et `payment-service`. Les rapports cités dans ce document proviennent de validations antérieures; aucune commande Maven n'a été relancée pour ce rapport.

### 8.4 Démarrer les applications localement

Ouvrir une fenêtre de terminal par application et lancer, depuis son dossier :

```cmd
mvnw.cmd spring-boot:run
```

Ordre conseillé : Auth, services métiers, puis Gateway. Les ports configurés sont 8081 à 8086 pour les services et 8080 pour la Gateway. Les propriétés Rabbit utilisent `localhost:5672`; les propriétés JDBC utilisent `localhost:3307`. Les applications attendent donc une infrastructure accessible depuis l'hôte et les schémas `db_*` déjà préparés.

Contrôle HTTP de santé de la Gateway, si elle démarre :

```cmd
curl.exe -i http://localhost:8080/actuator/health
```

Actuator est présent dans les modules, mais les états de santé des six services n'ont pas été vérifiés ensemble après les corrections. Pour arrêter une application, utiliser `Ctrl+C` dans son terminal; pour l'infrastructure, utiliser `docker compose down` sans l'option `-v`.

## 9. Tests et état des validations

### 9.1 Tests présents et résultats enregistrés

Les rapports Surefire présents et l'audit base de données indiquent 23 tests réussis dans les six services, sans échec ni erreur, après les corrections décrites dans l'historique. Le rapport runtime antérieur indique également un test de contexte Gateway réussi. Ces résultats proviennent de runs distincts et ne représentent pas une commande globale exécutée pendant la rédaction de ce rapport.

| Module | Tests présents / exemples | Résultats antérieurs documentés | Portée et limites |
|---|---|---|---|
| API Gateway | `ApiGatewayApplicationTests` | 1 test de contexte PASS dans le rapport runtime antérieur | Aucun test de routage ou de sécurité Gateway |
| Auth | `JwtServiceTest`, `PasswordEncodingTest`, `AuthRequestValidationTest`, `DatabaseEntityMappingTest`, test de contexte | 7 tests PASS dans l'audit récent; sous-suite Auth historique : 5 cas PASS | Pas de parcours HTTP d'inscription/login/protection |
| Booking | test de contexte, mapping DB, JSON Rabbit, `RabbitBrokerRoundTripTest` | 4 tests PASS après le correctif de comptage | Le test broker est un round-trip, pas le Saga multi-service |
| Car | test de contexte, mapping DB, JSON Rabbit | 3 tests PASS | Pas de listener Rabbit ni de test HTTP controller |
| Flight | test de contexte, mapping DB, JSON Rabbit | 3 tests PASS | Pas de listener Rabbit ni de test HTTP controller |
| Hotel | test de contexte, mapping DB, JSON Rabbit | 3 tests PASS | Pas de listener Rabbit ni de test HTTP controller |
| Payment | test de contexte, mapping DB, JSON Rabbit | 3 tests PASS | Aucun vrai processeur de paiement ni consommateur Rabbit testé |

Les `DatabaseEntityMappingTest` valident le démarrage du contexte Hibernate et des opérations de persistance ciblées contre les schémas existants. Les tests de conversion couvrent le JSON. Aucun Testcontainers n'a été identifié.

### 9.2 Validations runtime antérieures et prudence d'interprétation

- Le [rapport runtime](./runtime-validation-report.md), généré à 10:36 le 19 décembre 2026, documente `docker compose config` PASS, un démarrage antérieur de Gateway et `/actuator/health` HTTP 200. Il décrit également des erreurs JPA/AMQP et probes HTTP d'avant les corrections.
- L'[addendum AMQP](./AUDIT_TEST_REPORT.md) documente la correction vers `Jackson2JsonMessageConverter`, les tests JSON des cinq services et un round-trip RabbitMQ réel depuis Booking. Il précise que le Saga complet reste non vérifié.
- L'[audit des bases](./TRAVELBOOK_DATABASE_AUDIT.md) documente les mappings JPA validés et 23 tests verts pour les six services après alignement du code sur les schémas.
- Une tentative ultérieure de lancement autonome d'Auth avec l'outil Java a retourné un échec Maven code 1 sans exposer de diagnostic. Les tests de contexte Auth ont toutefois réussi dans l'état corrigé. Ce lancement ne permet pas de conclure à une panne de mapping actuelle, ni de certifier le démarrage.
- Aucun test HTTP, sécurité distribuée, scénario E2E complet, persistance après redémarrage des conteneurs ou démarrage simultané des sept applications n'est attesté comme réussi dans l'état courant.

## 10. Problèmes détectés et solutions recommandées

Les priorités ci-dessous décrivent des risques fondés sur le code et la configuration. Les colonnes « constat » et « recommandation » distinguent le problème observé d'une correction à planifier; aucun code n'est modifié dans ce rapport.

| Priorité | Constat et emplacement | Impact | Solution recommandée |
|---|---|---|---|
| P0 - Sécurité | Les services métier n'ont pas de Spring Security; la Gateway ne valide pas les JWT. Voir [Gateway POM](./api-gateway/pom.xml), [Booking](./booking-service/src/main/java/com/travelbook/booking_service/controller/BookingController.java), et les autres controllers. | Les APIs de réservation, catalogue et paiement peuvent être exposées sans authentification démontrée. | Protéger les routes dans chaque service ou à la Gateway et dans les services; ajouter vérification de propriété utilisateur et tests d'accès anonyme/autorisé. |
| P0 - Saga | Seul Booking possède `@RabbitListener`; les queues Flight, Hotel, Car et Payment n'ont pas de consommateurs. Voir [BookingEventListener](./booking-service/src/main/java/com/travelbook/booking_service/messaging/BookingEventListener.java) et les `RabbitConfig.java`. | Les demandes restent sans traitement; aucune confirmation/compensation de bout en bout. | Ajouter les listeners/producteurs manquants, valider les payloads, corréler les réponses et tester les retries/DLQ et le Saga intégral. |
| P0 - Données de réservation | Le DTO Booking ne contient pas les dates de vol/hôtel/voiture ni les détails passager/voyageur requis par les services aval. Voir [BookingDtos.java](./booking-service/src/main/java/com/travelbook/booking_service/dto/BookingDtos.java). | Une orchestration aval ne peut pas construire les requêtes de réservation requises. | Définir un contrat versionné par type d'item et un schéma de validation complet avant l'envoi des événements. |
| P1 - État Saga | `BookingService.failService` met `FAILED` puis appelle `cancel`, qui met `CANCELLED`; le listener ne renseigne pas `providerReservationId` lors des confirmations. Voir [BookingService.java](./booking-service/src/main/java/com/travelbook/booking_service/service/BookingService.java). | Statut d'échec perdu et annulation compensatoire non fiable. | Séparer l'échec de l'annulation, persister les identifiants retournés et tester chaque branche de transition. |
| P1 - Initialisation DB | Compose crée seulement une base initiale `travelbook`; les services attendent six schémas `db_*`, sans scripts SQL versionnés. Voir [docker-compose.yml](./docker-compose.yml) et les configurations JDBC. | Une installation sur volume neuf n'est pas reproductible et ne peut pas démarrer les services. | Ajouter des migrations versionnées et non destructives ou une procédure d'import documentée pour les six schémas; ne pas basculer `ddl-auto` vers `update`. |
| P1 - Secrets | Les fichiers locaux incluent des valeurs de développement pour MySQL, RabbitMQ et JWT. | Risque de réutilisation en environnement partagé/production et privilèges trop élevés si le compte DB root est utilisé. | Externaliser les secrets, les faire échouer explicitement s'ils sont absents, créer un utilisateur MySQL à privilèges minimaux et faire tourner toutes les valeurs exposées. |
| P1 - JWT | La propriété JWT de durée configurée ne correspond pas au nom lu par `JwtService`; l'état `enabled` n'est pas relu pendant la validation du token. Voir [JwtService.java](./auth-service/src/main/java/com/travelbook/auth_service/security/JwtService.java), [JwtAuthenticationFilter.java](./auth-service/src/main/java/com/travelbook/auth_service/security/JwtAuthenticationFilter.java) et [application.properties](./auth-service/src/main/resources/application.properties). | Durée effective inattendue; les tokens d'un compte désactivé restent valides jusqu'à expiration. | Unifier les propriétés avec durée explicite et tester; introduire révocation/rotation si requise et vérifier l'état utilisateur à une frontière appropriée. |
| P1 - Références non persistées | Plusieurs champs fonctionnels sont `@Transient` ou dérivés dans Booking, Car, Flight, Hotel et Payment. | Une relecture après redémarrage ne restitue pas nécessairement les paramètres envoyés ou les identifiants nécessaires à la compensation. | Distinguer les données éphémères des données métier durables; si elles doivent survivre, concevoir une migration additive après validation du modèle. |
| P1 - Port local | phpMyAdmin publie 8081 et Auth écoute sur 8081. | Collision empêchant le démarrage simultané local; la Gateway peut router vers phpMyAdmin. | Changer l'un des ports dans une configuration locale cohérente ou arrêter phpMyAdmin lors du lancement Auth. |
| P1 - Paiement | `PaymentService` simule une réussite immédiate; le remboursement est marqué terminé sans PSP. Voir [PaymentService.java](./payment-service/src/main/java/com/travelbook/payment_service/service/PaymentService.java). | Les statuts ne reflètent aucune opération financière réelle; remboursements partiels cumulés non contrôlés. | Intégrer un prestataire réel en sandbox, conserver ses références, calculer le cumul remboursé, rendre les opérations idempotentes et auditer les changements. |
| P1 - Idempotence Payment | Une clé déjà enregistrée retourne le paiement existant sans comparer le booking, le montant ou la devise de la nouvelle requête. | Une réutilisation incohérente de clé pourrait renvoyer un résultat inattendu. | Définir la portée de l'idempotence et rejeter toute réutilisation avec un contenu divergent; tester les collisions/concurrences. |
| P2 - Gateway | Le chemin `/api/exchange-rates` n'est pas couvert par les routes Gateway; destinations `localhost` et préfixe de propriétés Gateway ancien. Voir [application.properties](./api-gateway/src/main/resources/application.properties). | Taux inaccessible via Gateway; configuration non adaptée à Docker et potentiellement dépréciée selon la version. | Ajouter la route nécessaire, employer DNS Compose si containerisé et migrer les propriétés vers la forme supportée par la version choisie. |
| P2 - OpenAPI | Gateway réactive déclare le starter UI WebMVC; Auth sous Boot 4.2.0 déclare springdoc 2.8.13; Auth protège les routes Swagger. | Auto-configuration/documentation potentiellement incompatible ou inaccessible. | Aligner les starters Springdoc sur WebFlux/WebMVC et Spring Boot, autoriser Swagger seulement dans les profils contrôlés puis vérifier `/v3/api-docs`. |
| P2 - Versions Java | Les sept POM déclarent `<java.version>17</java.version>` alors que la cible demandée est Java 21. Auth est sur Boot 4.2.0, les autres modules sur Boot 3.5.6. | Le build ne certifie pas une compilation Java 21; divergence de dépendances entre modules. | Décider d'une matrice supportée, mettre à jour le niveau de compilation et tester les compatibilités Spring Cloud/Springdoc/Boot dans une évolution dédiée. |
| P2 - Performance | Les recherches Car et Hotel filtrent `findAll()` en mémoire; Flight peut aussi faire un parcours complet selon les filtres. Voir leurs services métier. | Croissance de latence et mémoire avec le volume; pagination non appliquée aux recherches filtrées. | Déplacer filtres et tris dans des méthodes repository paginées; indexer selon les requêtes réellement observées. |
| P2 - Contrat d'erreur | Les handlers sont différents; Booking et Payment utilisent `IllegalArgumentException` pour des ressources absentes, produisant 400 au lieu d'un 404 ciblé. | Clients API doivent interpréter des erreurs hétérogènes. | Introduire des exceptions métier not-found/conflict/validation et une enveloppe d'erreur commune avec tests HTTP. |
| P2 - Configuration de logs | `spring.jpa.show-sql=true` et le format SQL sont activés dans les propriétés de plusieurs services. | Bruit et possible exposition de valeurs de requête dans les logs en environnement partagé. | Limiter le SQL détaillé au profil local, masquer les valeurs et centraliser les niveaux de journalisation. |
| P2 - Docker | Aucun service Java n'est containerisé; RabbitMQ n'a pas de volume/healthcheck; les images phpMyAdmin sont `latest`. | Déploiement/recréation non reproductibles et dépendances de démarrage non contrôlées. | Ajouter des Dockerfiles, images versionnées, healthchecks, volumes selon la politique retenue et readiness checks; ne pas supprimer le volume MySQL existant. |

### Corrections déjà visibles dans le code

- Les cinq configurations RabbitMQ utilisent `Jackson2JsonMessageConverter`, compatible avec la dépendance AMQP déclarée. L'ancien problème `JacksonJsonMessageConverter` est documenté comme corrigé dans [AUDIT_TEST_REPORT.md](./AUDIT_TEST_REPORT.md); il ne doit pas être signalé comme erreur actuelle.
- Les UUID sont explicitement stockés en `CHAR(36)` et les tests de mapping JPA ont précédemment réussi contre les schémas en place. L'ancien défaut `BINARY(16)` décrit dans les rapports historiques est corrigé dans le code actuel.
- Les POM n'ont pas été modifiés pour résoudre ces problèmes lors de l'audit de base de données antérieur.

## 11. Diagrammes d'architecture

Les diagrammes reflètent les configurations présentes et marquent les chemins asynchrones dont les consommateurs ne sont pas implémentés. Les flèches représentent des relations configurées ou prévues, pas une preuve de disponibilité runtime.

### 11.1 Architecture générale

<!-- mermaid-checked: no \n, no em-dash/en-dash, no {} in labels, subgraphs are id["label"], arrows are -->|"label"|, all subgraphs closed by end, ids unique -->
```mermaid
flowchart TD
    subgraph D1ClientLayer["Clients"]
        D1Client["Client HTTP"]
    end
    subgraph D1EdgeLayer["Edge"]
        D1Gateway["API Gateway 8080"]
    end
    subgraph D1ServiceLayer["Services Spring"]
        D1Auth["Auth 8081"]
        D1Booking["Booking 8082"]
        D1Flight["Flight 8083"]
        D1Hotel["Hotel 8084"]
        D1Car["Car 8085"]
        D1Payment["Payment 8086"]
    end
    subgraph D1DataLayer["Données"]
        D1AuthDb[("db_auth")]
        D1BookingDb[("db_booking")]
        D1FlightDb[("db_flight")]
        D1HotelDb[("db_hotel")]
        D1CarDb[("db_car")]
        D1PaymentDb[("db_payment")]
    end
    D1Rabbit["RabbitMQ"]

    D1Client -->|"HTTP"| D1Gateway
    D1Gateway -->|"proxy local"| D1Auth
    D1Gateway -->|"proxy local"| D1Booking
    D1Gateway -->|"proxy local"| D1Flight
    D1Gateway -->|"proxy local"| D1Hotel
    D1Gateway -->|"proxy local"| D1Car
    D1Gateway -->|"proxy local"| D1Payment
    D1Auth -->|"JPA"| D1AuthDb
    D1Booking -->|"JPA"| D1BookingDb
    D1Flight -->|"JPA"| D1FlightDb
    D1Hotel -->|"JPA"| D1HotelDb
    D1Car -->|"JPA"| D1CarDb
    D1Payment -->|"JPA"| D1PaymentDb
    D1Booking -->|"événements"| D1Rabbit
```

### 11.2 Communications synchrones

<!-- mermaid-checked: no \n, no em-dash/en-dash, no {} in labels, subgraphs are id["label"], arrows are -->|"label"|, all subgraphs closed by end, ids unique -->
```mermaid
flowchart LR
    D2Client["Client HTTP"] -->|"port 8080"| D2Gateway["API Gateway"]
    D2Gateway -->|"api auth"| D2Auth["Auth Service"]
    D2Gateway -->|"api bookings"| D2Booking["Booking Service"]
    D2Gateway -->|"api flights"| D2Flight["Flight Service"]
    D2Gateway -->|"api hotels"| D2Hotel["Hotel Service"]
    D2Gateway -->|"api cars"| D2Car["Car Service"]
    D2Gateway -->|"api payments"| D2Payment["Payment Service"]
    D2Client -.->|"aucun appel métier direct observé"| D2NoDirect["Pas de client HTTP interservice"]
```

### 11.3 Communications asynchrones

<!-- mermaid-checked: no \n, no em-dash/en-dash, no {} in labels, subgraphs are id["label"], arrows are -->|"label"|, all subgraphs closed by end, ids unique -->
```mermaid
flowchart LR
    D3Booking["Booking publisher"] -->|"routing keys trip et reservation"| D3Exchange["travelbook.events"]
    D3Exchange -->|"flight reservation requested"| D3FlightQueue["flight.reservation.requests"]
    D3Exchange -->|"hotel reservation requested"| D3HotelQueue["hotel.reservation.requests"]
    D3Exchange -->|"car reservation requested"| D3CarQueue["car.reservation.requests"]
    D3Exchange -->|"payment requested"| D3PaymentQueue["payment.requests"]
    D3FlightQueue -->|"listener absent"| D3FlightMissing["Flight consumer manquant"]
    D3HotelQueue -->|"listener absent"| D3HotelMissing["Hotel consumer manquant"]
    D3CarQueue -->|"listener absent"| D3CarMissing["Car consumer manquant"]
    D3PaymentQueue -->|"listener absent"| D3PaymentMissing["Payment consumer manquant"]
    D3Exchange -->|"events de retour"| D3BookingQueue["booking.events.queue"]
    D3BookingQueue -->|"listener présent"| D3BookingListener["BookingEventListener"]
```

### 11.4 Bases de données

<!-- mermaid-checked: no \n, no em-dash/en-dash, no {} in labels, subgraphs are id["label"], arrows are -->|"label"|, all subgraphs closed by end, ids unique -->
```mermaid
flowchart TD
    D4Mysql[("MySQL 8.4")]
    D4Volume[("Volume mysql_data")]
    D4Mysql -->|"données persistées"| D4Volume
    D4Auth["Auth Service"] -->|"schéma isolé"| D4AuthDb[("db_auth")]
    D4Booking["Booking Service"] -->|"schéma isolé"| D4BookingDb[("db_booking")]
    D4Car["Car Service"] -->|"schéma isolé"| D4CarDb[("db_car")]
    D4Flight["Flight Service"] -->|"schéma isolé"| D4FlightDb[("db_flight")]
    D4Hotel["Hotel Service"] -->|"schéma isolé"| D4HotelDb[("db_hotel")]
    D4Payment["Payment Service"] -->|"schéma isolé"| D4PaymentDb[("db_payment")]
    D4AuthDb -.->|"sur le même serveur"| D4Mysql
    D4BookingDb -.->|"sur le même serveur"| D4Mysql
    D4CarDb -.->|"sur le même serveur"| D4Mysql
    D4FlightDb -.->|"sur le même serveur"| D4Mysql
    D4HotelDb -.->|"sur le même serveur"| D4Mysql
    D4PaymentDb -.->|"sur le même serveur"| D4Mysql
```

### 11.5 Processus de réservation

<!-- mermaid-checked: no \n, no em-dash/en-dash, no {} in labels, subgraphs are id["label"], arrows are -->|"label"|, all subgraphs closed by end, ids unique -->
```mermaid
flowchart TD
    D5Client["Client"] -->|"POST booking"| D5Create["Booking crée état PENDING"]
    D5Create -->|"persistance"| D5Db["db_booking"]
    D5Create -->|"publie demandes"| D5Exchange["travelbook.events"]
    D5Exchange -->|"requêtes aval"| D5Queues["Queues Flight Hotel Car"]
    D5Queues -->|"consommateurs absents"| D5Blocked["Traitement non démontré"]
    D5Exchange -->|"confirmations reçues"| D5Listener["BookingEventListener"]
    D5Listener -->|"tous items réservés"| D5Payment["Demande de paiement"]
    D5Payment -->|"PaymentCompleted"| D5Confirmed["Booking CONFIRMED"]
    D5Listener -->|"échec"| D5Failed["failService puis cancel"]
    D5Failed -->|"état final dans le code"| D5Cancelled["Booking CANCELLED"]
```

### 11.6 Processus de paiement

<!-- mermaid-checked: no \n, no em-dash/en-dash, no {} in labels, subgraphs are id["label"], arrows are -->|"label"|, all subgraphs closed by end, ids unique -->
```mermaid
flowchart LR
    D6Booking["Booking"] -->|"payment requested"| D6Queue["payment.requests"]
    D6Queue -->|"aucun listener"| D6Missing["Traitement Rabbit absent"]
    D6Client["Client REST"] -->|"POST payments"| D6Service["PaymentService"]
    D6Service -->|"simulation locale"| D6Mock["Succès simulé sans PSP"]
    D6Mock -->|"enregistre"| D6Payment["Payment COMPLETED"]
    D6Payment -->|"crée"| D6Transaction["Transaction SUCCESS"]
    D6Client -->|"POST refund"| D6Refund["Refund marqué COMPLETED"]
```

## 12. État d'avancement

| Composant | État | Observations |
|---|---|---|
| Auth Service | Partiellement implémenté | Inscription, connexion et JWT codés; refresh-token absent, durée configurée incohérente, démarrage autonome courant non confirmé |
| Booking Service | Partiellement implémenté | API et orchestration présentes; consommateurs aval absents, données de réservation incomplètes, bug de statut en échec |
| Flight Service | Partiellement implémenté | CRUD/recherche/réservation codés; queue déclarée mais pas de consumer Rabbit |
| Hotel Service | Partiellement implémenté | CRUD/chambres/réservations codés; queue déclarée mais pas de consumer Rabbit |
| Car Service | Partiellement implémenté | CRUD/recherche/réservations codés; queue déclarée mais pas de consumer Rabbit |
| Payment Service | Partiellement implémenté | API, transaction et remboursement codés; traitement bancaire simulé et consumer Rabbit absent |
| API Gateway | Partiellement implémenté | Six routes codées; absence de sécurité JWT, route exchange-rates absente, compatibilité OpenAPI à vérifier |
| RabbitMQ | Partiellement implémenté | Exchange/queues/converters et listener Booking; listeners métier manquants; un test de round-trip a réussi antérieurement |
| MySQL | Partiellement implémenté | Six bases existantes et mappings testés; Compose ne provisionne pas les six schémas sur une installation vierge |
| Docker | Partiellement implémenté | MySQL, RabbitMQ et phpMyAdmin seulement; aucun microservice conteneurisé |
| Swagger | Partiellement implémenté | Dépendances présentes dans trois modules; autres services sans dépendance et intégration Gateway/Auth à valider |
| Tests | Partiellement implémenté | Tests de contexte, mapping, JWT et JSON; faible couverture REST, sécurité et E2E |

## 13. Recommandations et perspectives

Les recommandations suivantes ne sont pas des fonctionnalités déjà livrées.

### Priorité immédiate

1. Ajouter des tests de sécurité qui couvrent l'accès anonyme, le token valide/invalide/expiré, les rôles et l'accès d'un utilisateur aux seules réservations qui lui appartiennent.
2. Compléter le contrat Booking et les consumers/producers Rabbit, avec événements versionnés, identifiants de corrélation, idempotence, retry borné, DLQ réelle et tests d'intégration par service.
3. Corriger le cycle d'échec/compensation et persister l'identifiant de réservation fournisseur avant d'annoncer un Saga fonctionnel.
4. Ajouter une stratégie de migrations versionnées qui conserve les données et initialise les six bases de façon reproductible; valider chaque migration sur une copie de données avant déploiement.
5. Remplacer les secrets par des valeurs d'environnement obligatoires et des comptes MySQL à privilèges minimaux; ne pas exposer les interfaces d'administration sur les réseaux de production.
6. Définir une matrice de versions Java/Spring cohérente et régler le port Auth/phpMyAdmin avant les tests intégrés.

### Qualité, résilience et exploitation

- Remplacer les recherches `findAll()` suivies de filtres Java par des requêtes repository paginées et indexées.
- Uniformiser erreurs HTTP, validation DTO, codes 404/409 et format d'erreur de tous les services.
- Protéger les endpoints Actuator et Swagger; réserver les détails de santé au réseau d'administration.
- Ajouter des timeouts, retries avec backoff contrôlé, circuit breaker et propagation des identifiants de corrélation aux appels HTTP et messages.
- Implémenter une outbox transactionnelle pour éviter le désalignement entre commit MySQL et publication RabbitMQ; documenter la stratégie de compensation.
- Séparer les profils locaux/test/production, réduire les logs SQL et ne pas renvoyer directement les entités JPA si elles exposent des relations ou champs internes.
- Instrumenter les services avec logs structurés, métriques, traces distribuées et alertes de DLQ/latence.
- Ajouter des Dockerfiles reproductibles, images versionnées, utilisateur non-root, healthchecks applicatifs et procédure de déploiement avec gestion de secrets.
- Établir des tests MockMvc/WebTestClient pour toutes les routes, des tests repository/contraintes, des tests Rabbit avec Testcontainers si approprié et un E2E orchestration/paiement.
- Pour Payment, intégrer un fournisseur de paiement sandbox, vérifier le cumul des remboursements, et rendre l'idempotence résistante aux appels concurrents et aux clés réutilisées avec des données divergentes.
- Revoir le modèle de données et les colonnes transitoires avant d'ajouter de nouvelles fonctions; les migrations doivent être additives et préserver les UUID existants.

## 14. Conclusion

TravelBook possède une base de code microservices identifiable, des endpoints REST pour les six domaines, une Gateway, des mappings JPA alignés sur les schémas MySQL existants et une configuration RabbitMQ partagée. Les versions, ports, bases, routes et entités sont documentés dans ce rapport à partir des fichiers présents.

Le niveau de preuve reste inférieur à une validation de production : les tests antérieurs couvrent principalement le chargement du contexte, les mappings et la conversion/route Rabbit; les appels HTTP, les règles d'autorisation, les consommateurs Rabbit métier et le parcours E2E complet ne sont pas confirmés. Les lacunes de sécurité et l'absence de consommateurs asynchrones sont les risques les plus importants. Le projet doit donc être qualifié de **partiellement implémenté** et non de fonctionnel de bout en bout.

La présente mission n'a créé que ce fichier de rapport; aucune base, donnée, source applicative, dépendance, configuration ou volume n'a été modifié.
