-- Schéma initial (état du schéma généré par Hibernate avant l'introduction de Flyway)
SET FOREIGN_KEY_CHECKS = 0;

CREATE TABLE IF NOT EXISTS `discussions` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `counterpart_username` varchar(255) DEFAULT NULL,
  `is_global` bit(1) DEFAULT NULL,
  `last_message_preview` varchar(255) DEFAULT NULL,
  `owner_username` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK_oju1u1cg9pr99e8l0q5faoayx` (`is_global`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE IF NOT EXISTS `messages` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `content` varchar(2048) NOT NULL,
  `sender_username` varchar(255) DEFAULT NULL,
  `sent_at` datetime(6) DEFAULT NULL,
  `discussion_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKkjpfcbwaxw5ybq3sfcbwvkua2` (`discussion_id`),
  CONSTRAINT `FKkjpfcbwaxw5ybq3sfcbwvkua2` FOREIGN KEY (`discussion_id`) REFERENCES `discussions` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

SET FOREIGN_KEY_CHECKS = 1;
