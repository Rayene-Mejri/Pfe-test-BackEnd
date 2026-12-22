# Architecture

## Backend (`com.helpdesk`)

| Package | Rôle |
|---|---|
| `controllers` | Routes REST, validation des entrées, contrôle des rôles (`@PreAuthorize`) |
| `services` / `serviceimpl` | Règles métier et transactions |
| `repositories` | Accès aux données (Spring Data JPA) |
| `entities`, `enums` | Modèle persistant |
| `dto`, `mappers` | Contrat de l'API, distinct des entités |
| `security`, `config` | JWT, Spring Security, OpenAPI, amorçage |
| `exceptions` | Erreurs au format `application/problem+json` |
| `integration` | Contrats des futurs connecteurs |

Le schéma appartient à Flyway (`resources/db/migration`) ; Hibernate le valide au démarrage. Ne modifiez pas
une migration déjà appliquée : ajoutez `V7__…sql`.

## Règles métier

**Statuts d'un ticket** (définis dans `TicketStatus`, renvoyés par l'API dans `allowedStatuses`)

| Depuis | Équipe IT | Demandeur |
|---|---|---|
| Open (`OUVERT`) | In progress, On hold, Resolved, Closed | Closed (annulation) |
| In progress (`EN_COURS`) | Open, On hold, Resolved | |
| On hold (`EN_ATTENTE`) | In progress, Resolved, Closed | |
| Resolved (`RESOLU`) | Open, In progress, Closed | Open (problème persistant), Closed |
| Closed (`FERME`) | définitif | définitif |

**Droits**

| Action | ADMIN | TECHNICIEN | UTILISATEUR |
|---|---|---|---|
| Voir et commenter les tickets | tous | tous | les siens |
| Attribuer, changer la priorité, écrire une note interne | oui | oui | non |
| Inventaire : consulter, créer, modifier, attribuer | oui | oui | non |
| Supprimer un ticket ou un équipement | oui | non | non |
| Utilisateurs, catégories, localisations : gérer | oui | non | non |

Un utilisateur ne peut associer à un ticket que les équipements qui lui sont attribués.

**Inscription.** `/signup` crée toujours un compte `UTILISATEUR`. Une demande d'accès technicien est signalée à
l'administrateur (`technician_requested`), qui l'accepte ou la refuse en enregistrant la fiche.

**Sécurité.** Le JWT ne contient que l'identifiant et une version de session. Le compte est relu à chaque requête :
désactivation, changement de rôle ou de mot de passe prennent effet immédiatement.

**Agent Windows.** `POST /api/agent/reports` est protégé par l'en-tête `X-Agent-Key`, sans compte utilisateur ; cette clé
n'ouvre aucune lecture. Un poste est reconnu par `external_id`, sinon par son numéro de série : une fiche saisie à la main
est alors rattachée, et garde son type, sa marque, son modèle et son état. L'agent met à jour nom d'hôte, IP et système.
Le détail est stocké en JSON dans `equipment_details`. Dans l'historique, un auteur nul désigne l'agent.

**Analyse lancée par un utilisateur.** `POST /api/my-computer/scans` crée un code à usage unique (10 minutes, seule son
empreinte SHA-256 est stockée). Le site ouvre `helpdesk-agent://scan/CODE` ; l'agent envoie son rapport à
`/api/agent/scans` avec l'en-tête `X-Scan-Code`, et le poste est attribué à l'utilisateur. Un poste déjà attribué à quelqu'un
d'autre est refusé. Le lien ne contient jamais l'adresse du serveur : une page malveillante ne peut pas la détourner.

## Extensions prévues

Rien de ce qui suit n'est implémenté : seuls les colonnes et les contrats existent.

| Module | Déjà en place | À écrire |
|---|---|---|
| Active Directory | `users.source`, `external_id` ; `integration.directory.DirectoryClient` | Un `AuthenticationProvider` LDAP ajouté à la configuration, une synchronisation planifiée, et une migration rendant `password_hash` facultatif |
| Datacenter | `locations` hiérarchiques avec types `DATACENTER` et `BAIE` ; `integration.datacenter.DatacenterClient` | Position en U, alimentation et câblage, dans de nouvelles tables liées à `equipment` et `locations` |

Dans l'historique de l'inventaire, un auteur nul désigne déjà l'agent Windows : un autre connecteur devra s'en distinguer.
