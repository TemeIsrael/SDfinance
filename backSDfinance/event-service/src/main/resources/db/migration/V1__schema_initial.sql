-- Schéma initial (état du schéma généré par Hibernate avant l'introduction de Flyway)
SET FOREIGN_KEY_CHECKS = 0;

CREATE TABLE IF NOT EXISTS `events` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `description` varchar(2048) DEFAULT NULL,
  `groupe_id` bigint DEFAULT NULL,
  `location` varchar(255) DEFAULT NULL,
  `start_date` datetime(6) DEFAULT NULL,
  `title` varchar(255) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_event_groupe` (`groupe_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE IF NOT EXISTS `expenses` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `amount` decimal(12,2) NOT NULL,
  `date` datetime(6) DEFAULT NULL,
  `description` varchar(255) NOT NULL,
  `event_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKtoennhkii1r06gysijeakx2ue` (`event_id`),
  CONSTRAINT `FKtoennhkii1r06gysijeakx2ue` FOREIGN KEY (`event_id`) REFERENCES `events` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

SET FOREIGN_KEY_CHECKS = 1;
