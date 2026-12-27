-- Tables of the five business services, one database each.
SET FOREIGN_KEY_CHECKS = 0;

CREATE DATABASE IF NOT EXISTS db_booking;
USE db_booking;
CREATE TABLE `booking_events` (
  `id` char(36) NOT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `event_data` json DEFAULT NULL,
  `event_type` varchar(100) NOT NULL,
  `booking_id` char(36) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_booking_events` (`booking_id`),
  CONSTRAINT `FKhfh31qg112w7vavq44ynov24m` FOREIGN KEY (`booking_id`) REFERENCES `bookings` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE `booking_items` (
  `id` char(36) NOT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `currency` char(3) NOT NULL,
  `description` text,
  `item_name` varchar(255) DEFAULT NULL,
  `price` decimal(12,2) NOT NULL,
  `service_reservation_id` char(36) DEFAULT NULL,
  `status` enum('CANCELLED','FAILED','PENDING','RESERVED') DEFAULT NULL,
  `item_type` enum('CAR','FLIGHT','HOTEL') NOT NULL,
  `booking_id` char(36) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_item_reservation` (`service_reservation_id`),
  KEY `FKrw74irmyat5c39cnjkn02u99m` (`booking_id`),
  CONSTRAINT `FKrw74irmyat5c39cnjkn02u99m` FOREIGN KEY (`booking_id`) REFERENCES `bookings` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE `bookings` (
  `id` char(36) NOT NULL,
  `booking_reference` varchar(50) NOT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `currency` char(3) NOT NULL,
  `departure_city` varchar(100) DEFAULT NULL,
  `destination_city` varchar(100) DEFAULT NULL,
  `end_date` date DEFAULT NULL,
  `failure_reason` text,
  `start_date` date DEFAULT NULL,
  `status` enum('CANCELLED','CAR_RESERVED','CONFIRMED','FAILED','FLIGHT_RESERVED','HOTEL_RESERVED','PAYMENT_PENDING','PENDING') DEFAULT NULL,
  `total_amount` decimal(12,2) NOT NULL,
  `updated_at` datetime(6) DEFAULT NULL,
  `user_id` char(36) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `booking_reference` (`booking_reference`),
  KEY `idx_booking_user` (`user_id`),
  KEY `idx_booking_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE DATABASE IF NOT EXISTS db_flight;
USE db_flight;
CREATE TABLE `flight_providers` (
  `id` char(36) NOT NULL,
  `active` bit(1) DEFAULT NULL,
  `api_url` varchar(255) DEFAULT NULL,
  `name` varchar(150) NOT NULL,
  `timeout_seconds` int DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE `flight_reservations` (
  `id` char(36) NOT NULL,
  `booking_id` char(36) NOT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `currency` char(3) NOT NULL,
  `passenger_email` varchar(150) DEFAULT NULL,
  `passenger_name` varchar(150) NOT NULL,
  `reserved_price` decimal(12,2) NOT NULL,
  `seats` int NOT NULL,
  `status` enum('CANCELLED','FAILED','PENDING','RESERVED') DEFAULT NULL,
  `flight_id` char(36) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_flight_booking` (`booking_id`),
  KEY `FK2kih3wrn3ub1natnutk1y049h` (`flight_id`),
  CONSTRAINT `FK2kih3wrn3ub1natnutk1y049h` FOREIGN KEY (`flight_id`) REFERENCES `flights` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE `flights` (
  `id` char(36) NOT NULL,
  `airline` varchar(150) NOT NULL,
  `arrival_airport` varchar(100) DEFAULT NULL,
  `arrival_time` datetime(6) NOT NULL,
  `arrival_city` varchar(100) NOT NULL,
  `available_seats` int NOT NULL,
  `currency` char(3) NOT NULL,
  `departure_airport` varchar(100) DEFAULT NULL,
  `departure_time` datetime(6) NOT NULL,
  `departure_city` varchar(100) NOT NULL,
  `flight_number` varchar(50) NOT NULL,
  `price` decimal(12,2) NOT NULL,
  `status` enum('AVAILABLE','CANCELLED','FULL') DEFAULT NULL,
  `provider_id` char(36) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_flight_route` (`departure_city`,`arrival_city`),
  KEY `idx_flight_date` (`departure_time`),
  KEY `FK9bk6xlpstfhfx88ymgxb8mdci` (`provider_id`),
  CONSTRAINT `FK9bk6xlpstfhfx88ymgxb8mdci` FOREIGN KEY (`provider_id`) REFERENCES `flight_providers` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE DATABASE IF NOT EXISTS db_hotel;
USE db_hotel;
CREATE TABLE `hotel_providers` (
  `id` char(36) NOT NULL,
  `active` bit(1) DEFAULT NULL,
  `api_url` varchar(255) DEFAULT NULL,
  `name` varchar(150) NOT NULL,
  `timeout_seconds` int DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE `hotel_reservations` (
  `id` char(36) NOT NULL,
  `booking_id` char(36) NOT NULL,
  `check_in` date NOT NULL,
  `check_out` date NOT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `currency` char(3) NOT NULL,
  `guests` int NOT NULL,
  `rooms_count` int NOT NULL,
  `status` enum('CANCELLED','FAILED','PENDING','RESERVED') DEFAULT NULL,
  `reserved_price` decimal(12,2) NOT NULL,
  `room_id` char(36) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_hotel_booking` (`booking_id`),
  KEY `FKbu07omhjd6u25h9v97sq31uy8` (`room_id`),
  CONSTRAINT `FKbu07omhjd6u25h9v97sq31uy8` FOREIGN KEY (`room_id`) REFERENCES `rooms` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE `hotels` (
  `id` char(36) NOT NULL,
  `address` varchar(255) DEFAULT NULL,
  `city` varchar(100) NOT NULL,
  `country` varchar(100) NOT NULL,
  `description` text,
  `name` varchar(150) NOT NULL,
  `stars` int DEFAULT NULL,
  `status` enum('ACTIVE','INACTIVE') DEFAULT NULL,
  `provider_id` char(36) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_hotel_city` (`city`),
  KEY `FKrl8l0wchg0ja6lvp6kvcja3pe` (`provider_id`),
  CONSTRAINT `FKrl8l0wchg0ja6lvp6kvcja3pe` FOREIGN KEY (`provider_id`) REFERENCES `hotel_providers` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE `rooms` (
  `id` char(36) NOT NULL,
  `available_rooms` int DEFAULT NULL,
  `capacity` int NOT NULL,
  `currency` char(3) NOT NULL,
  `description` text,
  `price_per_night` decimal(12,2) NOT NULL,
  `room_type` varchar(100) NOT NULL,
  `hotel_id` char(36) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKp5lufxy0ghq53ugm93hdc941k` (`hotel_id`),
  CONSTRAINT `FKp5lufxy0ghq53ugm93hdc941k` FOREIGN KEY (`hotel_id`) REFERENCES `hotels` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE DATABASE IF NOT EXISTS db_car;
USE db_car;
CREATE TABLE `car_providers` (
  `id` char(36) NOT NULL,
  `active` bit(1) DEFAULT NULL,
  `api_url` varchar(255) DEFAULT NULL,
  `name` varchar(150) NOT NULL,
  `timeout_seconds` int DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE `car_reservations` (
  `id` char(36) NOT NULL,
  `booking_id` char(36) NOT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `currency` char(3) NOT NULL,
  `pickup_date` datetime(6) NOT NULL,
  `pickup_location` varchar(255) DEFAULT NULL,
  `return_date` datetime(6) NOT NULL,
  `return_location` varchar(255) DEFAULT NULL,
  `status` enum('CANCELLED','FAILED','PENDING','RESERVED') DEFAULT NULL,
  `reserved_price` decimal(12,2) NOT NULL,
  `car_id` char(36) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_car_booking` (`booking_id`),
  KEY `FKtdjw4g5f8yhktnkuuqqp1x4l4` (`car_id`),
  CONSTRAINT `FKtdjw4g5f8yhktnkuuqqp1x4l4` FOREIGN KEY (`car_id`) REFERENCES `cars` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE `cars` (
  `id` char(36) NOT NULL,
  `available` bit(1) DEFAULT NULL,
  `brand` varchar(100) NOT NULL,
  `category` varchar(100) DEFAULT NULL,
  `currency` char(3) NOT NULL,
  `model` varchar(100) NOT NULL,
  `pickup_city` varchar(100) NOT NULL,
  `price_per_day` decimal(12,2) NOT NULL,
  `registration_number` varchar(50) DEFAULT NULL,
  `provider_id` char(36) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_car_city` (`pickup_city`),
  KEY `FKb8tmxdutskd400corlajna4rq` (`provider_id`),
  CONSTRAINT `FKb8tmxdutskd400corlajna4rq` FOREIGN KEY (`provider_id`) REFERENCES `car_providers` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE DATABASE IF NOT EXISTS db_payment;
USE db_payment;
CREATE TABLE `exchange_rates` (
  `id` char(36) NOT NULL,
  `base_currency` char(3) NOT NULL,
  `exchange_rate` decimal(18,8) NOT NULL,
  `target_currency` char(3) NOT NULL,
  `updated_at` datetime(6) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_currency_pair` (`base_currency`,`target_currency`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE `payments` (
  `id` char(36) NOT NULL,
  `amount` decimal(12,2) NOT NULL,
  `booking_id` char(36) NOT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `currency` char(3) NOT NULL,
  `payment_method` enum('BANK_TRANSFER','CARD','PAYPAL') NOT NULL,
  `provider_transaction_id` varchar(150) DEFAULT NULL,
  `status` enum('COMPLETED','FAILED','PENDING','PROCESSING','REFUNDED') DEFAULT NULL,
  `updated_at` datetime(6) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_payment_booking` (`booking_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE `refunds` (
  `id` char(36) NOT NULL,
  `amount` decimal(12,2) NOT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `currency` char(3) NOT NULL,
  `reason` text,
  `status` enum('COMPLETED','FAILED','PENDING') DEFAULT NULL,
  `payment_id` char(36) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKpt9ic0j1y6xwlej99wnynvnpy` (`payment_id`),
  CONSTRAINT `FKpt9ic0j1y6xwlej99wnynvnpy` FOREIGN KEY (`payment_id`) REFERENCES `payments` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE `transactions` (
  `id` char(36) NOT NULL,
  `amount` decimal(12,2) NOT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `currency` char(3) NOT NULL,
  `response_message` text,
  `status` enum('FAILED','PENDING','SUCCESS') DEFAULT NULL,
  `transaction_reference` varchar(150) DEFAULT NULL,
  `payment_id` char(36) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK94m9euoxupnom1p8mtwmk9q4g` (`transaction_reference`),
  KEY `FKmt44qv8av8abvaqb5nbhjnmi2` (`payment_id`),
  CONSTRAINT `FKmt44qv8av8abvaqb5nbhjnmi2` FOREIGN KEY (`payment_id`) REFERENCES `payments` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

SET FOREIGN_KEY_CHECKS = 1;
