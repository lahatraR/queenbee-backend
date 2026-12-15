# 🐝 QueenBee — Backend & DevOps

API centrale de QueenBee, base de données, simulateur de ruches et tout le DevOps du projet : conteneurs, CI/CD, provisioning des sites, supervision et workflows n8n.

Fait partie de la plateforme **QueenBee**, qui aide les coopératives apicoles d'Afrique de l'Ouest et centrale à suivre 400 ruches connectées sur 8 sites, même sans réseau.

| Dépôt | Contenu |
|---|---|
| [queenbee-backend](https://github.com/lahatraR/queenbee-backend) | API Spring Boot, base PostgreSQL/PostGIS, simulateur, infrastructure et déploiement |
| [queenbee-frontend](https://github.com/lahatraR/queenbee-frontend) | Application web Angular |
| [queenbee-mobile](https://github.com/lahatraR/queenbee-mobile) | Application mobile Flutter hors ligne |

📋 Backlog : [Trello QueenBee — Dev & DevOps](https://trello.com/b/lfFjpVWK)

## Stack

- **API** : Java 21, Spring Boot 3, Flyway
- **Base** : PostgreSQL 16 + PostGIS
- **Messagerie** : MQTT
- **DevOps** : Docker, GitHub Actions, Ansible, K3s, Prometheus, Grafana, n8n, Snyk

## Structure

```
queenbee-backend/
├── src/                    # Code Spring Boot (créé par QB-005)
│   └── main/resources/db/migration/   # Migrations Flyway (QB-004)
├── contracts/
│   ├── openapi/            # Contrat de l'API, utilisé par le web et le mobile (QB-008)
│   └── mqtt/               # Format des messages capteurs (QB-012)
├── simulator/              # Simulateur de ruches (QB-014)
├── deploy/
│   ├── docker/             # docker-compose local et central (QB-016)
│   ├── ansible/            # Provisioning des sites (QB-046)
│   ├── k3s/                # Manifests de déploiement edge (QB-047)
│   ├── monitoring/         # Prometheus et dashboards Grafana (QB-048)
│   └── n8n/                # Workflows exportés (QB-079)
├── docs/
│   └── adr/                # Choix techniques (QB-011)
└── .github/workflows/      # CI, sécurité, conventions de PR, release
```

## Démarrer en local

> À compléter par la carte QB-016. L'objectif : cloner, puis lancer le projet en une ou deux commandes.

```bash
git clone https://github.com/lahatraR/queenbee-backend.git
cd queenbee-backend
git switch develop
cp .env.example .env
docker compose --env-file .env -f deploy/docker/compose.yml up -d
```

### Comptes de démo (dev uniquement)

Avec les profils `dev` et `test`, Flyway charge aussi le jeu d'essai de `src/main/resources/db/dev-data` : sites, coopératives, ruches, mesures et comptes. Ces données ne sont jamais chargées en production.

| Compte | Rôle | MFA |
|---|---|---|
| `awa.diatta@example.org` | Apicultrice | non |
| `fatou.badji@example.org` | Apicultrice | non |
| `moussa.sane@example.org` | Coordinateur (Casamance) | oui |
| `claire.kouame@example.org` | Gestionnaire | oui |
| `admin@beeafrica.example` | Administrateur | oui |

- Mot de passe de tous les comptes : `QueenBee2026!`
- Secret TOTP des comptes avec MFA : `BAOAAXBI7B2RTI7SAEYQ35IJCKUR6JRN`, à ajouter dans une application d'authentification (Google Authenticator, Aegis…). Il n'est déchiffrable qu'avec la `MFA_ENCRYPTION_KEY` de `.env.example`.

Après une modification du jeu d'essai ou des migrations V1 à V4, recréer la base locale une fois : `docker compose --env-file .env -f deploy/docker/compose.yml down -v`.

## Branches et environnements

| Branche | Environnement | Déploiement |
|---|---|---|
| `main` | Production | À chaque tag `vX.Y.Z` |
| `preprod` | Préproduction (recette) | À chaque merge |
| `develop` | Développement (intégration) | À chaque merge |

Tout changement passe par une Pull Request relue et une CI verte. Les règles complètes sont dans **[CONTRIBUTING.md](CONTRIBUTING.md)** : à lire avant ta première PR.

## Équipe

Clément · Brice · Aimé-Césaire · Riantsoa — Master 1, INGETIS / ITIS, projet fil rouge 2026-2027.

## Licence

Code publié pour consultation uniquement, tous droits réservés : voir [LICENSE](LICENSE).
