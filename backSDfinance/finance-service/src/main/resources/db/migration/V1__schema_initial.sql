-- Schéma initial (état du schéma généré par Hibernate avant l'introduction de Flyway)
SET FOREIGN_KEY_CHECKS = 0;

CREATE TABLE IF NOT EXISTS `finance_records` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `caisse_id` varchar(255) NOT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `date_operation` date NOT NULL,
  `description` varchar(512) DEFAULT NULL,
  `groupe_id` bigint DEFAULT NULL,
  `membre_groupe_id` bigint DEFAULT NULL,
  `membre_nom` varchar(255) DEFAULT NULL,
  `montant` decimal(19,4) NOT NULL,
  `type_record` varchar(30) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_finance_groupe` (`groupe_id`),
  KEY `idx_finance_caisse` (`caisse_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

SET FOREIGN_KEY_CHECKS = 1;
