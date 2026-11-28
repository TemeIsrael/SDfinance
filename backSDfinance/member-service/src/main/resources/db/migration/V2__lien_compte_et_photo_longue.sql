-- Lien explicite entre une fiche membre et un compte de connexion (auth-service).
-- Remplace la correspondance fragile "nom du membre = nom d'utilisateur".
ALTER TABLE members ADD COLUMN username VARCHAR(255) NULL;
ALTER TABLE members ADD CONSTRAINT uk_members_username UNIQUE (username);

-- Les photos sont envoyées en data-URL base64 : 255 caractères ne suffisaient pas
ALTER TABLE members MODIFY photo_url MEDIUMTEXT NULL;
