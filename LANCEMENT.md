# Lancer SDfinance en local

## Prérequis

- **Docker Desktop** installé et démarré (attendre « Engine running »).
- Rien d'autre pour lancer l'application : Java 21, Maven et Node sont fournis par Docker.

## Première fois : créer le fichier des secrets

Les mots de passe et clés ne sont plus dans le code : ils sont lus dans `backSDfinance/.env`,
un fichier **non versionné** (ignoré par git). Sur une nouvelle machine, le créer à partir du modèle :

```powershell
cd C:\xampp\htdocs\SDfinance\backSDfinance
copy .env.example .env
notepad .env
```

Puis remplacer chaque valeur `a-remplacer` par une valeur aléatoire (le modèle indique comment en générer une).
Sans ce fichier, `docker compose` refuse de démarrer et indique la variable manquante.

> Sur la machine de développement actuelle, le fichier `.env` existe déjà.

## Démarrer le projet

```powershell
cd C:\xampp\htdocs\SDfinance\backSDfinance
docker compose up -d --build
```

> Tapez bien `C:` en **majuscule** dans le `cd` : depuis `c:\…` en minuscule (le terminal de VS Code s'ouvre souvent ainsi), Docker Compose v5 refuse de construire les images (voir « En cas de problème »).
>
> Le premier lancement prend quelques minutes (téléchargement des dépendances). Les suivants sont rapides.

Attendre environ **1 minute** que les services Spring démarrent, puis ouvrir :

**<http://localhost:8090>**

La base est vide au départ : créer un compte via la page **Inscription**.
Pour recevoir le rapport mensuel, un **Leader** doit renseigner son **e-mail** à l'inscription.

## Rapport financier mensuel

- Généré automatiquement **le 1er de chaque mois à 00h05** (fuseau `REPORT_ZONE` du `.env`) pour le mois écoulé,
  puis envoyé en PDF à tous les leaders ayant une adresse e-mail.
- Si le serveur était éteint ce jour-là, le rapport manquant est produit au démarrage suivant.
- Les leaders retrouvent tous les rapports dans le menu **Rapports mensuels** (téléchargement, renvoi,
  point d'étape sur le mois en cours).
- **En local, aucun e-mail ne part réellement** : ils sont captés par Mailpit → **<http://localhost:8025>**.
  Pour un vrai envoi, renseigner le serveur SMTP dans `.env` (variables `MAIL_…`), puis relancer.

## Mot de passe oublié

- Lien **« Mot de passe oublié ? »** sous le champ mot de passe de la page de connexion.
- Un lien valable **1 heure**, utilisable **une seule fois**, est envoyé à l'adresse e-mail du compte.
  Un compte sans e-mail ne peut pas être réinitialisé ainsi.
- En local, l'e-mail arrive dans Mailpit (<http://localhost:8025>), comme les rapports.
- En production, mettre dans `APP_URL` (fichier `.env`) l'adresse publique de l'application : c'est elle qui sert
  à construire le lien envoyé.

## Commandes utiles

À lancer depuis le dossier `backSDfinance` :

| Action | Commande |
| --- | --- |
| Voir l'état des conteneurs | `docker compose ps` |
| Suivre les logs d'un service | `docker compose logs -f finance-service` |
| Relancer après une modification du code | `docker compose up -d --build` |
| Tout arrêter (données conservées) | `docker compose down` |
| Tout arrêter **et effacer la base** | `docker compose down -v` |

## Lancer les tests

```powershell
# Backend (nécessite le JDK 21 : C:\Program Files\Eclipse Adoptium\jdk-21…)
cd C:\xampp\htdocs\SDfinance\backSDfinance
$env:JAVA_HOME = (Get-ChildItem 'C:\Program Files\Eclipse Adoptium' -Directory -Filter 'jdk-21*')[0].FullName
mvn test

# Frontend
cd C:\xampp\htdocs\SDfinance\frontSDfinance
npm install
npm test
npm run lint
```

## Ports utilisés

| Service | URL / port sur la machine |
| --- | --- |
| Application (frontend + API via Nginx) | <http://localhost:8090> |
| Mailpit (e-mails de test) | <http://localhost:8025> |
| auth-service | 8086 |
| member-service | 8087 |
| event-service | 8083 |
| finance-service | 8084 |
| messaging-service | 8085 |
| MySQL | `localhost:3307` (utilisateur `root`, mot de passe : `MYSQL_ROOT_PASSWORD` dans `.env`) |

> Les ports 8080, 8082 et 3306 ne sont pas utilisés : ils sont déjà pris sur cette machine (autre programme, Jenkins, MySQL de XAMPP).

## Base de données et migrations

Le schéma est géré par **Flyway** : chaque service applique au démarrage les scripts de
`src/main/resources/db/migration` (`V1__…`, `V2__…`). Pour modifier une table, **ajouter un nouveau script**
(`V3__description.sql`) — ne jamais modifier un script déjà appliqué. Hibernate vérifie ensuite que les entités
Java correspondent aux tables et refuse de démarrer sinon.

## Changer le mot de passe MySQL

MySQL ne lit `MYSQL_ROOT_PASSWORD` qu'à la **création** de la base. Pour le changer ensuite :

```powershell
docker exec -it sdfinance-mysql mysql -uroot -p
# (saisir l'ancien mot de passe), puis :
#   ALTER USER 'root'@'%' IDENTIFIED BY 'nouveau'; ALTER USER 'root'@'localhost' IDENTIFIED BY 'nouveau';
```

puis mettre la nouvelle valeur dans `.env` et relancer `docker compose up -d`.

## En cas de problème

- **`failed to connect to the docker API`** : Docker Desktop n'est pas démarré.
- **`required variable … is missing a value`** : le fichier `backSDfinance/.env` est absent ou incomplet (voir plus haut).
- **`port is already allocated`** : un autre programme occupe ce port ; changer le port de gauche (`"XXXX:..."`) dans `backSDfinance/docker-compose.yml`.
- **`additional privileges requested: pass "--allow=fs.read=..."`** ou **`failed to execute bake`** : le terminal est dans `c:\…` (minuscule). Refaire `cd C:\xampp\htdocs\SDfinance\backSDfinance` avec un `C` majuscule, puis relancer la commande.
- **Trop de tentatives de connexion échouées** : après 5 échecs sur un même identifiant (ou 20 depuis une même adresse), la connexion est bloquée 15 minutes. Pour débloquer tout de suite : `docker compose restart auth-service`.
- **`TLS handshake timeout`** pendant le build : coupure réseau passagère, relancer la commande.
- **Une page affiche une erreur juste après le démarrage** : les services ne sont pas encore prêts, attendre un peu et recharger.
- **Un service redémarre en boucle avec `Schema-validation`** : une entité Java a changé sans script de migration Flyway correspondant.
