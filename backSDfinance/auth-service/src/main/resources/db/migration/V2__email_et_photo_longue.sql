-- Adresse e-mail des comptes (destinataires du rapport mensuel pour les leaders)
ALTER TABLE users ADD COLUMN email VARCHAR(255) NULL;

-- Les photos sont envoyées en data-URL base64 : 255 caractères ne suffisaient pas
ALTER TABLE users MODIFY photo_url MEDIUMTEXT NULL;
