# Lancer SDfinance en local

## Prérequis

- **Docker Desktop** installé et démarré (attendre « Engine running »).
- Rien d'autre : Java 21, Maven et Node sont fournis par Docker.

## Démarrer le projet

```powershell
cd c:\xampp\htdocs\SDfinance\backSDfinance
docker compose up -d --build
```

> Le premier lancement prend quelques minutes (téléchargement des dépendances). Les suivants sont rapides.

Attendre environ **1 minute** que les services Spring démarrent, puis ouvrir :

**http://localhost:8090**

La base est vide au départ : créer un compte via la page **Inscription**.

## Commandes utiles

À lancer depuis le dossier `backSDfinance` :

| Action | Commande |
|---|---|
| Voir l'état des conteneurs | `docker compose ps` |
| Suivre les logs d'un service | `docker compose logs -f finance-service` |
| Relancer après une modification du code | `docker compose up -d --build` |
| Tout arrêter (données conservées) | `docker compose down` |
| Tout arrêter **et effacer la base** | `docker compose down -v` |

## Ports utilisés

| Service | URL / port sur la machine |
|---|---|
| Application (frontend + API via Nginx) | http://localhost:8090 |
| auth-service | 8086 |
| member-service | 8087 |
| event-service | 8083 |
| finance-service | 8084 |
| messaging-service | 8085 |
| MySQL | `localhost:3307` (utilisateur `root`, mot de passe `israelenspy`) |
| Kafka / Zookeeper | 9092 / 2181 |

> Les ports 8080, 8082 et 3306 ne sont pas utilisés : ils sont déjà pris sur cette machine (autre programme, Jenkins, MySQL de XAMPP).

## En cas de problème

- **`failed to connect to the docker API`** : Docker Desktop n'est pas démarré.
- **`port is already allocated`** : un autre programme occupe ce port ; changer le port de gauche (`"XXXX:..."`) dans `backSDfinance/docker-compose.yml`.
- **`TLS handshake timeout`** pendant le build : coupure réseau passagère, relancer la commande.
- **Une page affiche une erreur juste après le démarrage** : les services ne sont pas encore prêts, attendre un peu et recharger.
