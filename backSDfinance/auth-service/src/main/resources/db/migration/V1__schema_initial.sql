-- Schéma initial (état du schéma généré par Hibernate avant l'introduction de Flyway)
SET FOREIGN_KEY_CHECKS = 0;

CREATE TABLE IF NOT EXISTS `user_groupes` (
  `user_id` bigint NOT NULL,
  `groupe_id` bigint DEFAULT NULL,
  KEY `FKkyfteus7ta1x20w8unt98p5is` (`user_id`),
  CONSTRAINT `FKkyfteus7ta1x20w8unt98p5is` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE IF NOT EXISTS `users` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `enabled` bit(1) NOT NULL,
  `password_hash` varchar(255) NOT NULL,
  `photo_url` varchar(255) DEFAULT NULL,
  `role` enum('ADMIN','LEADER','PRESIDENT','TRESORIER_CAISSIER','MEMBRE','COLLABORATOR') NOT NULL,
  `username` varchar(255) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK_r43af9ap4edm43mmtq01oddj6` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

SET FOREIGN_KEY_CHECKS = 1;
