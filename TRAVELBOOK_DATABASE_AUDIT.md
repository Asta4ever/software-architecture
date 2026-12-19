# Audit des mappings JPA et des bases MySQL TravelBook

## Périmètre et précautions

Audit réalisé en conservant les six schémas MySQL existants. Aucune base, table,
colonne, donnée ou volume n'a été supprimé ou recréé; aucune migration SQL n'a
été exécutée. Les propriétés Hibernate restent en `ddl-auto=validate`.

Les structures des 19 tables ont été examinées en lecture seule et comparées aux
entités et repositories. Les identifiants UUID persistés dans les schémas audités
sont de type `CHAR(36)`. Les tests de mapping démarrent les contextes Spring et
valident les mappings Hibernate contre les bases configurées.

## Architecture et versions

Six microservices indépendants possèdent chacun leur propre schéma MySQL. Les
références d'un service vers un autre restent des identifiants scalaires; aucune
clé étrangère inter-base n'a été ajoutée.

| Composant | Version observée |
|---|---|
| Java runtime | 21 |
| Niveau de compilation Maven | 17 |
| Auth Service | Spring Boot 4.2.0, Hibernate 7.4.15 |
| Booking, Car, Flight, Hotel, Payment | Spring Boot 3.5.6, Hibernate 6.6.29 |
| MySQL | Schémas MySQL existants; MySQL 8.4 est la version cible déclarée |

## Résultats par microservice

| Microservice | Base MySQL | Tables vérifiées | Mapping JPA | Tests | Démarrage autonome |
|---|---|---|---|---|---|
| auth-service | `db_auth` | `users`, `refresh_tokens` (2) | PASS | PASS — 7 tests | NON VALIDÉ — tentative de lancement échouée au build Maven; détail indisponible |
| booking-service | `db_booking` | `bookings`, `booking_events`, `booking_items` (3) | PASS | PASS — 4 tests | NON TESTÉ |
| car-service | `db_car` | `cars`, `car_providers`, `car_reservations` (3) | PASS | PASS — 3 tests | NON TESTÉ |
| flight-service | `db_flight` | `flights`, `flight_providers`, `flight_reservations` (3) | PASS | PASS — 3 tests | NON TESTÉ |
| hotel-service | `db_hotel` | `hotels`, `hotel_providers`, `hotel_reservations`, `rooms` (4) | PASS | PASS — 3 tests | NON TESTÉ |
| payment-service | `db_payment` | `exchange_rates`, `payments`, `refunds`, `transactions` (4) | PASS | PASS — 3 tests | NON TESTÉ |

**Total : 19 tables auditées et 23 tests réussis, sans échec ni erreur dans les
rapports Surefire.** Booking a été retesté après le correctif de sa requête
d'idempotence.

## Erreurs et corrections

| Domaine | Cause constatée | Correction effectuée |
|---|---|---|
| UUID Auth | Hibernate attendait `BINARY(16)` alors que `users.id` est `CHAR(36)` | Mapping UUID explicite sur `CHAR(36)`; cohérence appliquée aux UUID persistés des six services |
| Auth / refresh tokens | Entité et accès aux tokens ne représentaient pas complètement la table existante | Ajout du mapping `RefreshToken` et de son repository; relation JPA sans création de FK absente du DDL |
| Booking | Entités, statuts et colonnes divergents du schéma; une requête native `EXISTS` était lue comme `Long` et castée en booléen | Entités/statuts alignés sur les colonnes et ENUM existants; idempotence remplacée par un comptage compatible avec le résultat JDBC |
| Car | Noms/types de colonnes de réservation, prix, ville et fournisseur divergents | Entités, DTO et service alignés, notamment `pickup_city`, `reserved_price`, `currency` et dates `DATETIME` |
| Flight | Colonnes d'arrivée, horaires, devise, capacité et réservations divergentes | Mapping et requêtes métier ajustés aux colonnes réelles; données de passager/arrivée obligatoires ajoutées aux requêtes |
| Hotel | Relations et colonnes fournisseur, chambres, voyageurs, prix et statut divergentes | Entités et opérations alignées sur les tables `hotels`, `hotel_providers`, `hotel_reservations` et `rooms` |
| Payment | Devises/statuts divergents; repositories imbriqués non détectés; absence de colonne d'idempotence dédiée | Entités alignées; repositories déplacés en interfaces top-level; référence d'idempotence portée par `transactions.transaction_reference` |

Les UUID des références interservices restent des valeurs scalaires sans relation
JPA imposant une clé étrangère entre bases.

## Validation réellement exécutée

- Tests Maven `clean test` des six services : PASS. Les rapports Surefire
  persistants indiquent 7 tests Auth, 4 Booking, 3 Car, 3 Flight, 3 Hotel et
  3 Payment, tous avec zéro échec/erreur.
- `DatabaseEntityMappingTest` de chaque service : PASS. Les contextes Spring et
  Hibernate ont validé les mappings contre les schémas configurés.
- Booking : test de mapping, test de conversion JSON et round-trip RabbitMQ :
  PASS après le correctif `COUNT(*)`.
- Compilation : exécutée dans les commandes `clean test` réussies; les
  compilations explicites antérieures des six services avaient également réussi.
- Démarrage autonome : non certifié. La tentative de lancement de
  `AuthServiceApplication` via l'outil Java a retourné un échec Maven (code 1),
  sans exposer la sortie diagnostique. L'absence de session de débogage active a
  été vérifiée. Conformément au comportement sûr de l'outil, aucune relance
  automatique n'a été faite; les cinq autres démarrages autonomes n'ont pas été
  tentés.
- Les tests unitaires de mapping ne constituent pas une validation complète des
  parcours REST, JWT ou E2E.

## Limites fonctionnelles induites par le schéma conservé

Certains champs du modèle Java n'ont pas de colonne correspondante et ne peuvent
donc pas être persistés avec le schéma actuel. Ils restent transitoires ou sont
dérivés : notamment `BookingItem.referenceId`, `quantity`, `unitPrice`, la
capacité totale d'un vol, ainsi que certaines références d'utilisateur,
localisation ou numéro de chambre. Leur conservation après redémarrage n'est pas
garantie. Une évolution de ces données nécessiterait une migration additive
distincte, qui n'a pas été créée ni exécutée car le périmètre retenu est de
conserver strictement les schémas existants.

## Fichiers et suites concernés

Les corrections sont dans les entités, repositories, services et DTO de chaque
microservice, ainsi que dans les nouveaux tests
`DatabaseEntityMappingTest.java` de chacun des six services. Aucun `pom.xml`,
fichier de schéma, volume ou donnée MySQL n'a été modifié dans le cadre de cet
alignement.

## Démarrage

Les URLs JDBC conservent les bases `db_auth`, `db_booking`, `db_car`,
`db_flight`, `db_hotel` et `db_payment`, sur `localhost:3307`; la validation
Hibernate reste activée. Le lancement effectif des six applications et les
vérifications HTTP de santé restent à effectuer après diagnostic de l'échec Maven
rencontré lors du lancement d'Auth Service.

## Conclusion

Les mappings et tests ciblés sont alignés et passent contre les six schémas
existants, sans perte de données. Le projet ne peut toutefois pas être déclaré
entièrement démarrable : la tentative d'exécution autonome d'Auth Service a
échoué au stade Maven et aucun démarrage autonome n'a été confirmé. Les parcours
REST/JWT et E2E ne sont pas certifiés par cet audit de base de données.
