# Help Desk IT : API

Gestion des tickets de support et du parc informatique. L'interface Angular est dans un dépôt séparé.

- **API** : Java 21+, Spring Boot 4.1, Spring Security (JWT, BCrypt), JPA, Flyway, OpenAPI
- **Base** : PostgreSQL 17
- **Agent d'inventaire** : C#, .NET Framework 4.8 (dossier `agent`)

Règles métier, droits et points d'extension : [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

## Lancer en local

Prérequis : un JDK 21 ou plus récent. Aucune base à installer : un PostgreSQL embarqué démarre avec l'application
(port 5433) et conserve ses données dans `local-db`.

Dans IntelliJ, ouvrez ce dossier et lancez `HelpdeskApplication`. En ligne de commande :

```sh
./mvnw spring-boot:run
```

- API : http://localhost:8080
- Swagger : http://localhost:8080/swagger-ui.html

Seul le compte administrateur existe au départ : ses identifiants sont dans `src/main/resources/application-dev.yml`.
Les autres personnes créent leur compte sur `/signup`. Un accès technicien doit être validé par un administrateur (page Users).

Pour utiliser votre propre PostgreSQL, créez une base et un rôle `helpdesk` (ou définissez `DB_URL`, `DB_USERNAME`,
`DB_PASSWORD`), puis lancez avec le seul profil `dev` : `./mvnw spring-boot:run -Dspring-boot.run.profiles=dev`.

## Lancer avec Docker

Clonez le dépôt de l'interface à côté de celui-ci, dans un dossier nommé `FrontEnd` (sinon, indiquez son chemin dans
`FRONTEND_DIR`). Copiez `.env.example` vers `.env`, renseignez `DB_PASSWORD`, `JWT_SECRET`, `ADMIN_EMAIL` et
`ADMIN_PASSWORD`, puis :

```sh
docker compose up -d --build
```

L'application répond sur http://localhost.

En production, placez un reverse proxy HTTPS devant l'application : le JWT ne doit pas circuler en clair.
Swagger est public par défaut ; pour le couper, passez `SPRINGDOC_API_DOCS_ENABLED=false` au backend.
Le jar de production ne contient ni PostgreSQL embarqué ni profil par défaut : sans `JWT_SECRET`, il refuse de démarrer.

## Agent Windows (inventaire automatique)

`agent` contient un programme C# (.NET Framework 4.8, présent sur Windows 10 et 11) qui collecte le matériel, le système,
le stockage, le réseau et les logiciels d'un PC, puis crée ou met à jour sa fiche dans l'inventaire.

```bat
cd agent
.\build.cmd
.\bin\HelpDeskAgent.exe --print
.\bin\HelpDeskAgent.exe
```

`--print` affiche les données sans les envoyer. Sans option, le rapport part vers l'API locale avec la clé de développement.

**Depuis le site** : sur la page My computer, l'utilisateur télécharge l'agent une fois (ZIP à extraire, puis double-clic sur
`HelpDeskAgent.exe`), puis clique sur « Scan my computer ». Le PC lui est attribué et apparaît dans l'inventaire. Derrière un
proxy HTTPS, définissez `PUBLIC_URL`. `build.cmd` met à jour l'exécutable proposé en téléchargement.

**Déploiement par l'équipe IT** : sur les autres postes, copiez `install.ps1` et `bin`, puis lancez en administrateur
`.\install.ps1 -ServerUrl https://votre-serveur`. L'agent s'exécute alors au démarrage et toutes les 4 heures
(`.\install.ps1 -Uninstall` pour le retirer). La clé demandée est la valeur de `AGENT_KEY` sur le serveur.

L'agent relève aussi le nom de l'utilisateur connecté et les logiciels installés : informez les personnes concernées.
Il ne lit ni documents, ni mots de passe, ni historique de navigation.

## Tests

```sh
./mvnw test
```

Les tests passent par l'API complète sur un vrai PostgreSQL embarqué.

## Variables d'environnement du backend

| Variable | Défaut | Rôle |
|---|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | base locale `helpdesk` | Connexion PostgreSQL |
| `LOCAL_DB_PORT` | `5433` | Port du PostgreSQL embarqué (développement) |
| `JWT_SECRET` | aucun, obligatoire | Clé de signature, 32 octets minimum |
| `AGENT_KEY` | aucun | Clé des agents Windows, 24 caractères minimum ; vide : agents désactivés |
| `PUBLIC_URL` | adresse de la requête | Adresse du site écrite dans l'agent téléchargé |
| `JWT_TTL` | `8h` | Durée d'une session |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | aucun | Premier administrateur |
| `APP_TIME_ZONE` | `Europe/Paris` | Regroupement par jour du tableau de bord |
| `SERVER_PORT` | `8080` | Port de l'API |

## Limites connues

- L'adresse e-mail n'est pas vérifiée à l'inscription.
- Pas de limitation des tentatives de connexion ni d'inscription : à mettre en place sur le reverse proxy avant une exposition publique.
- Tous les agents partagent la même clé : si elle fuite, on peut envoyer de faux rapports (mais rien lire). Changez alors `AGENT_KEY` et réinstallez les agents.
- Pas de notification par e-mail ni de pièces jointes.
