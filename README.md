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
docker compose -f deploy/docker/compose.yml up -d
```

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
