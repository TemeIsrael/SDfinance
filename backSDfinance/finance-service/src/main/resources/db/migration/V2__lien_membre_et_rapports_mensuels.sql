-- Lien fiable vers la fiche membre (member-service). membre_nom est conservé :
-- il sert toujours à retrouver un paiement à partir d'un nom.
ALTER TABLE finance_records ADD COLUMN membre_id BIGINT NULL;

-- Motif d'une transaction de caisse (factures, transport, dîmes...) : choisi dans le formulaire
-- mais jamais enregistré jusqu'ici.
ALTER TABLE finance_records ADD COLUMN motif VARCHAR(100) NULL;
CREATE INDEX idx_finance_membre ON finance_records (membre_id);
CREATE INDEX idx_finance_date ON finance_records (date_operation);

-- Rapports financiers mensuels envoyés aux leaders
CREATE TABLE IF NOT EXISTS monthly_reports (
  id                BIGINT        NOT NULL AUTO_INCREMENT,
  periode           VARCHAR(7)    NOT NULL,
  generated_at      DATETIME(6)   NOT NULL,
  total_entrees     DECIMAL(19,4) NOT NULL,
  total_sorties     DECIMAL(19,4) NOT NULL,
  nombre_operations INT           NOT NULL,
  statut_envoi      VARCHAR(30)   NOT NULL,
  destinataires     TEXT          NULL,
  erreur            VARCHAR(1000) NULL,
  pdf               LONGBLOB      NOT NULL,
  PRIMARY KEY (id),
  CONSTRAINT uk_monthly_reports_periode UNIQUE (periode)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
