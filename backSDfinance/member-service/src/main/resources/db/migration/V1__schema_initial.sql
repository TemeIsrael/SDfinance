-- Schéma initial (état du schéma généré par Hibernate avant l'introduction de Flyway)
SET FOREIGN_KEY_CHECKS = 0;

CREATE TABLE IF NOT EXISTS `attendance_records` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `heure_pointage` datetime(6) DEFAULT NULL,
  `member_id` bigint NOT NULL,
  `remarque` varchar(255) DEFAULT NULL,
  `session_id` bigint NOT NULL,
  `statut` enum('PRESENT','ABSENT','NON_RENSEIGNE') NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `idx_att_record_session_member` (`session_id`,`member_id`),
  KEY `idx_att_record_session` (`session_id`),
  KEY `idx_att_record_member` (`member_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE IF NOT EXISTS `attendance_sessions` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `cloturee` bit(1) NOT NULL,
  `date_session` datetime(6) NOT NULL,
  `groupe_id` bigint NOT NULL,
  `libelle` varchar(255) DEFAULT NULL,
  `remarque` varchar(255) DEFAULT NULL,
  `titre` varchar(255) NOT NULL,
  `type_culte` enum('CULTE_DIMANCHE','CULTE_MARDI','ETUDE_JEUDI','PRIERE','ETUDE_BIBLIQUE','REPETITION','AUTRE') NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_att_session_groupe` (`groupe_id`),
  KEY `idx_att_session_date` (`date_session`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE IF NOT EXISTS `groupes` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `enfants` bit(1) NOT NULL,
  `nom` varchar(255) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK_rhy17h11yjcsvlxjidvmhx51` (`nom`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE IF NOT EXISTS `members` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `adresse` varchar(255) DEFAULT NULL,
  `date_ajout` date DEFAULT NULL,
  `email` varchar(255) DEFAULT NULL,
  `groupe_id` bigint DEFAULT NULL,
  `nom` varchar(255) NOT NULL,
  `photo_url` varchar(255) DEFAULT NULL,
  `prenom` varchar(255) NOT NULL,
  `sexe` enum('H','F') NOT NULL,
  `statut` enum('ACTIF','INACTIF','SUSPENDU') NOT NULL,
  `telephone` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_member_groupe` (`groupe_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

SET FOREIGN_KEY_CHECKS = 1;
