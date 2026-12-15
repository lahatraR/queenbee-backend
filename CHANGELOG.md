# Changelog

Toutes les évolutions notables de ce dépôt sont listées ici.

Format : [Keep a Changelog](https://keepachangelog.com/fr/1.1.0/) · Versionnage : [SemVer](https://semver.org/lang/fr/).

## [Unreleased]

### Added
- Historique d'activité de l'utilisateur connecté : `GET /api/v1/moi/historique` (connexions, modifications du profil…), lu dans le journal d'audit. Les connexions y sont désormais rattachées à l'utilisateur.
- Structure du dépôt, conventions Git, workflows de contrôle des PR, de sécurité et de release.
- Changement du mot de passe par l'utilisateur connecté (`PUT /api/v1/moi/mot-de-passe`) : ancien mot de passe exigé, toutes les sessions fermées ensuite.
