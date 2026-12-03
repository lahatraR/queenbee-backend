SET search_path TO queenbee, public;

-- =====================================================================
-- 2. JEU D'ESSAI
-- Identifiants fixes : le préfixe indique la table
-- (a1 = site, a5 = ruche, a8 = paramètre, b0 = utilisateur, c2 = visite, d0 = alerte, e0 = appareil, f0 = environnement…)
-- =====================================================================

-- 2.1 Référentiel
INSERT INTO pays (id_pays, code_iso, nom_pays, fuseau_horaire) VALUES
 ('a0000000-0000-4000-8000-000000000001', 'SN', 'Sénégal', 'Africa/Dakar'),
 ('a0000000-0000-4000-8000-000000000002', 'CI', 'Côte d''Ivoire', 'Africa/Abidjan'),
 ('a0000000-0000-4000-8000-000000000003', 'CM', 'Cameroun', 'Africa/Douala');

INSERT INTO site (id_site, code_site, nom_site, region, localisation_site, altitude_m, profil_climatique, id_pays) VALUES
 ('a1000000-0000-4000-8000-000000000001', 'SN-CASA', 'Rucher de Casamance', 'Ziguinchor', geo(-16.2833, 12.5833), 20, 'SOUDANO_SAHELIEN', 'a0000000-0000-4000-8000-000000000001'),
 ('a1000000-0000-4000-8000-000000000002', 'CI-MAN', 'Rucher de Man', 'Tonkpi', geo(-7.5536, 7.4125), 340, 'TROPICAL_HUMIDE', 'a0000000-0000-4000-8000-000000000002'),
 ('a1000000-0000-4000-8000-000000000003', 'CM-BAF', 'Rucher de Bafoussam', 'Ouest', geo(10.4167, 5.4667), 1450, 'TROPICAL_ALTITUDE', 'a0000000-0000-4000-8000-000000000003');

INSERT INTO cooperative (id_cooperative, nom_cooperative, localite, telephone_cooperative, email_cooperative, date_adhesion) VALUES
 ('a2000000-0000-4000-8000-000000000001', 'Coopérative des apicultrices de Ziguinchor', 'Ziguinchor', '+221 33 000 00 01', 'contact@coop-ziguinchor.example', '2025-03-01'),
 ('a2000000-0000-4000-8000-000000000002', 'Miel de Man', 'Man', '+225 27 00 00 00 02', NULL, '2025-06-15');

INSERT INTO passerelle (id_passerelle, gateway_eui, nom_passerelle, dernier_heartbeat, id_site) VALUES
 ('a3000000-0000-4000-8000-000000000001', 'B827EBFFFE0A1C01', 'GW-SN-CASA-1', now() - interval '3 minutes', 'a1000000-0000-4000-8000-000000000001'),
 ('a3000000-0000-4000-8000-000000000002', 'B827EBFFFE0A1C02', 'GW-CI-MAN-1', now() - interval '40 minutes', 'a1000000-0000-4000-8000-000000000002');

INSERT INTO type_ruche (id_type_ruche, libelle_type_ruche) VALUES
 ('a4000000-0000-4000-8000-000000000001', 'Kényane'),
 ('a4000000-0000-4000-8000-000000000002', 'Langstroth'),
 ('a4000000-0000-4000-8000-000000000003', 'Traditionnelle');

INSERT INTO parametre (id_parametre, code_parametre, libelle_parametre, unite, valeur_defaut) VALUES
 ('a8000000-0000-4000-8000-000000000001', 'CHUTE_POIDS_2H', 'Chute de poids en moins de 2 h', 'kg', 0.5),
 ('a8000000-0000-4000-8000-000000000002', 'BAISSE_ACTIVITE_72H', 'Baisse d''activité acoustique sur 72 h', '%', 30),
 ('a8000000-0000-4000-8000-000000000003', 'ECART_TEMP_COUVAIN_6H', 'Écart de température du couvain sur 6 h', '°C', 3),
 ('a8000000-0000-4000-8000-000000000004', 'IMMOBILITE_24H', 'Activité quasi nulle', 'h', 24),
 ('a8000000-0000-4000-8000-000000000005', 'TEMP_EXTERNE_MAX', 'Température externe maximale', '°C', 38),
 ('a8000000-0000-4000-8000-000000000006', 'BATTERIE_MIN', 'Batterie minimale du boîtier', '%', 15);

-- 2.2 Utilisateurs : utilisateur et ligne de rôle dans la même transaction (contrainte XT vérifiée au COMMIT)
-- Gestionnaires et administrateurs n'ont pas de table propre : la colonne role suffit.
INSERT INTO utilisateur (id_utilisateur, email, telephone, mot_de_passe_hash, nom, prenom, role, mfa_secret_chiffre, mfa_activee_le, consentement_le) VALUES
 ('b0000000-0000-4000-8000-000000000001', 'awa.diatta@example.org', '+221 77 000 00 01', '$argon2id$v=19$m=65536,t=3,p=4$exemple$hash1', 'Diatta', 'Awa', 'APICULTEUR', NULL, NULL, now() - interval '60 days'),
 ('b0000000-0000-4000-8000-000000000002', 'moussa.sane@example.org', '+221 77 000 00 02', '$argon2id$v=19$m=65536,t=3,p=4$exemple$hash2', 'Sané', 'Moussa', 'COORDINATEUR', 'chiffre:totp:exemple2', now() - interval '89 days', now() - interval '90 days'),
 ('b0000000-0000-4000-8000-000000000003', 'claire.kouame@example.org', '+225 07 00 00 00 03', '$argon2id$v=19$m=65536,t=3,p=4$exemple$hash3', 'Kouamé', 'Claire', 'GESTIONNAIRE', 'chiffre:totp:exemple3', now() - interval '119 days', now() - interval '120 days'),
 ('b0000000-0000-4000-8000-000000000004', 'admin@beeafrica.example', NULL, '$argon2id$v=19$m=65536,t=3,p=4$exemple$hash4', 'Mbarga', 'Paul', 'ADMINISTRATEUR', 'chiffre:totp:exemple4', now() - interval '199 days', now() - interval '200 days'),
 ('b0000000-0000-4000-8000-000000000005', 'fatou.badji@example.org', '+221 77 000 00 05', '$argon2id$v=19$m=65536,t=3,p=4$exemple$hash5', 'Badji', 'Fatou', 'APICULTEUR', NULL, NULL, now() - interval '10 days');
INSERT INTO apiculteur (id_utilisateur, genre, date_entree_cooperative, id_cooperative) VALUES
 ('b0000000-0000-4000-8000-000000000001', 'FEMME', '2025-03-01', 'a2000000-0000-4000-8000-000000000001'),
 ('b0000000-0000-4000-8000-000000000005', 'FEMME', '2026-10-01', 'a2000000-0000-4000-8000-000000000001');
INSERT INTO coordinateur (id_utilisateur, id_site) VALUES
 ('b0000000-0000-4000-8000-000000000002', 'a1000000-0000-4000-8000-000000000001');

-- 2.3 Ruches, capteurs, mesures, prédictions, seuils
INSERT INTO ruche (id_ruche, code_ruche, position_reference, rayon_tolerance, date_installation_ruche, id_site, id_type_ruche, id_apiculteur) VALUES
 ('a5000000-0000-4000-8000-000000000001', 'SN-CASA-014', geo(-16.2833, 12.5833), 50, '2026-11-01', 'a1000000-0000-4000-8000-000000000001', 'a4000000-0000-4000-8000-000000000001', 'b0000000-0000-4000-8000-000000000001'),
 ('a5000000-0000-4000-8000-000000000002', 'SN-CASA-015', geo(-16.2841, 12.5839), 50, '2026-11-02', 'a1000000-0000-4000-8000-000000000001', 'a4000000-0000-4000-8000-000000000001', 'b0000000-0000-4000-8000-000000000005'),
 ('a5000000-0000-4000-8000-000000000003', 'SN-CASA-016', geo(-16.2850, 12.5845), 80, '2026-11-02', 'a1000000-0000-4000-8000-000000000001', 'a4000000-0000-4000-8000-000000000002', 'b0000000-0000-4000-8000-000000000005');

INSERT INTO capteur (id_capteur, dev_eui, type_capteur, date_installation_capteur, id_ruche) VALUES
 ('a6000000-0000-4000-8000-000000000001', '70B3D57ED0050001', 'POIDS', '2026-11-02', 'a5000000-0000-4000-8000-000000000001'),
 ('a6000000-0000-4000-8000-000000000002', '70B3D57ED0050002', 'TEMPERATURE', '2026-11-02', 'a5000000-0000-4000-8000-000000000001'),
 ('a6000000-0000-4000-8000-000000000003', '70B3D57ED0050003', 'ACOUSTIQUE', '2026-11-02', 'a5000000-0000-4000-8000-000000000001'),
 ('a6000000-0000-4000-8000-000000000004', '70B3D57ED0050004', 'GPS', '2026-11-02', 'a5000000-0000-4000-8000-000000000001'),
 ('a6000000-0000-4000-8000-000000000005', '70B3D57ED0050005', 'POIDS', '2026-11-03', 'a5000000-0000-4000-8000-000000000002');

INSERT INTO mesure (horodatage_mesure, compteur_trame, position_mesure, poids_kg, temp_interne_c, temp_externe_c, humidite_pct, score_acoustique, batterie_pct, id_ruche) VALUES
 ('2027-03-14 07:45:00+00', 1001, geo(-16.2833, 12.5833), 34.6, 34.7, 26.4, 57, 0.74, 92, 'a5000000-0000-4000-8000-000000000001'),
 ('2027-03-14 08:00:00+00', 1002, geo(-16.2833, 12.5833), 34.4, 34.8, 26.8, 58, 0.73, 91, 'a5000000-0000-4000-8000-000000000001'),
 ('2027-03-14 08:15:00+00', 1003, geo(-16.2833, 12.5833), 34.2, 34.8, 27.1, 58, 0.72, 91, 'a5000000-0000-4000-8000-000000000001'),
 ('2027-03-14 08:15:00+00', 2001, geo(-16.2841, 12.5839), 29.8, 34.5, 27.1, 61, 0.81, 88, 'a5000000-0000-4000-8000-000000000002');

INSERT INTO prediction (id_prediction, type_prediction, valeur_prediction, confiance, version_modele, calculee_le, id_ruche) VALUES
 (1, 'RENDEMENT', 18.5, 0.82, 'rendement-v1.3', '2027-03-01 06:00:00+00', 'a5000000-0000-4000-8000-000000000001'),
 (2, 'RISQUE_ESSAIMAGE', 0.78, 0.71, 'essaimage-v2.0', '2027-03-14 09:00:00+00', 'a5000000-0000-4000-8000-000000000001'),
 (3, 'SCORE_SANTE', 64, 0.80, 'sante-v1.1', '2027-03-14 09:00:00+00', 'a5000000-0000-4000-8000-000000000001'),
 (4, 'SCORE_SANTE', 88, 0.84, 'sante-v1.1', '2027-03-14 09:00:00+00', 'a5000000-0000-4000-8000-000000000002'),
 (5, 'RISQUE_ESSAIMAGE', 0.12, 0.77, 'essaimage-v2.0', '2027-03-14 09:00:00+00', 'a5000000-0000-4000-8000-000000000002');
SELECT setval(pg_get_serial_sequence('queenbee.prediction', 'id_prediction'), (SELECT max(id_prediction) FROM prediction));

INSERT INTO seuil_alerte (id_seuil, valeur_seuil, id_type_ruche, id_site, id_parametre) VALUES
 ('a7000000-0000-4000-8000-000000000001', 40, 'a4000000-0000-4000-8000-000000000001', 'a1000000-0000-4000-8000-000000000001', 'a8000000-0000-4000-8000-000000000005'),
 ('a7000000-0000-4000-8000-000000000002', 0.6, 'a4000000-0000-4000-8000-000000000001', 'a1000000-0000-4000-8000-000000000001', 'a8000000-0000-4000-8000-000000000001');

-- 2.4 Exploitation DevOps
INSERT INTO environnement (id_environnement, nom_environnement, type_environnement, url_supervision, id_site) VALUES
 ('f0000000-0000-4000-8000-000000000001', 'central', 'CENTRAL', 'https://grafana.queenbee.example/d/central', NULL),
 ('f0000000-0000-4000-8000-000000000002', 'site-sn-casa', 'SITE_EDGE', 'https://grafana.queenbee.example/d/sn-casa', 'a1000000-0000-4000-8000-000000000001'),
 ('f0000000-0000-4000-8000-000000000003', 'site-ci-man', 'SITE_EDGE', 'https://grafana.queenbee.example/d/ci-man', 'a1000000-0000-4000-8000-000000000002');

INSERT INTO service (id_service, nom_service, type_service, depot_git) VALUES
 ('f1000000-0000-4000-8000-000000000001', 'api', 'API', 'https://github.com/queenbee/api'),
 ('f1000000-0000-4000-8000-000000000002', 'sync-worker', 'SYNCHRONISATION', 'https://github.com/queenbee/sync-worker'),
 ('f1000000-0000-4000-8000-000000000003', 'simulateur', 'SIMULATEUR', 'https://github.com/queenbee/simulateur');

INSERT INTO version_image (id_version, tag_image, digest_image, commit_sha, url_execution_ci, construite_le, id_service) VALUES
 ('f4000000-0000-4000-8000-000000000001', '1.4.0', 'sha256:3f9a3f9a3f9a3f9a3f9a3f9a3f9a3f9a3f9a3f9a3f9a3f9a3f9a3f9a3f9a3f9a', '9c1e4b7a2d9c1e4b7a2d9c1e4b7a2d9c1e4b7a2d', 'https://github.com/queenbee/api/actions/runs/1001', now() - interval '3 hours', 'f1000000-0000-4000-8000-000000000001'),
 ('f4000000-0000-4000-8000-000000000002', '0.9.2', 'sha256:7b2c7b2c7b2c7b2c7b2c7b2c7b2c7b2c7b2c7b2c7b2c7b2c7b2c7b2c7b2c7b2c', 'a1b2c3d4e5a1b2c3d4e5a1b2c3d4e5a1b2c3d4e5', 'https://github.com/queenbee/sync-worker/actions/runs/88', now() - interval '2 days', 'f1000000-0000-4000-8000-000000000002');

INSERT INTO deploiement (id_deploiement, declencheur_deploiement, debut_deploiement, fin_deploiement, resultat_deploiement, motif_echec, id_version, id_environnement) VALUES
 ('f5000000-0000-4000-8000-000000000001', 'AUTOMATIQUE', now() - interval '2 hours 50 minutes', now() - interval '2 hours 46 minutes', 'REUSSI', NULL, 'f4000000-0000-4000-8000-000000000001', 'f0000000-0000-4000-8000-000000000001'),
 ('f5000000-0000-4000-8000-000000000002', 'AUTOMATIQUE', now() - interval '2 hours 45 minutes', now() - interval '2 hours 30 minutes', 'ECHOUE', 'Délai dépassé : liaison VPN instable', 'f4000000-0000-4000-8000-000000000001', 'f0000000-0000-4000-8000-000000000003'),
 ('f5000000-0000-4000-8000-000000000003', 'MANUEL', now() - interval '2 days', now() - interval '2 days' + interval '3 minutes', 'REUSSI', NULL, 'f4000000-0000-4000-8000-000000000002', 'f0000000-0000-4000-8000-000000000002');

INSERT INTO incident (id_incident, type_incident, gravite_incident, composant_concerne, description_incident, ouvert_le, cloture_le, action_corrective, id_environnement, id_traite_par) VALUES
 ('fb000000-0000-4000-8000-000000000001', 'DEPLOIEMENT_ECHOUE', 'ELEVEE', 'api', 'Déploiement 1.4.0 échoué sur site-ci-man', now() - interval '2 hours 29 minutes', NULL, NULL, 'f0000000-0000-4000-8000-000000000003', 'b0000000-0000-4000-8000-000000000004'),
 ('fb000000-0000-4000-8000-000000000002', 'PASSERELLE_HORS_LIGNE', 'MOYENNE', 'GW-CI-MAN-1', 'Passerelle silencieuse depuis 40 min (signalée par le coordinateur)', now() - interval '25 minutes', NULL, NULL, 'f0000000-0000-4000-8000-000000000003', NULL);

INSERT INTO scenario (id_scenario, nom_scenario, type_scenario, code_cible, fichier_definition) VALUES
 ('f8000000-0000-4000-8000-000000000001', 'essaimage_ruche_014', 'ESSAIMAGE', 'SN-CASA-014', 'scenarios/essaimage_ruche_014.yaml');

INSERT INTO execution_scenario (id_execution_scenario, debut_exec_scenario, fin_exec_scenario, facteur_acceleration, mode_execution, id_scenario, id_environnement) VALUES
 ('f9000000-0000-4000-8000-000000000001', now() - interval '2 days', now() - interval '2 days' + interval '6 hours', 60, 'LOCAL', 'f8000000-0000-4000-8000-000000000001', 'f0000000-0000-4000-8000-000000000002');

INSERT INTO evenement_injecte (id_evenement, type_evenement, instant_simule, instant_reel, valeur_injectee, id_execution_scenario) VALUES
 ('fa000000-0000-4000-8000-000000000001', 'CHUTE_POIDS', '2027-03-15 10:00:00+00', now() - interval '2 days' + interval '15 minutes', -0.8, 'f9000000-0000-4000-8000-000000000001');

-- 2.5 Alertes, activité terrain, notifications
INSERT INTO alerte (id_alerte, type_alerte, source_alerte, gravite_alerte, niveau_confiance, message_alerte, recommandation, declenchee_le, prise_en_charge_le, id_ruche, id_pris_en_charge_par) VALUES
 ('d0000000-0000-4000-8000-000000000001', 'ESSAIMAGE', 'MODELE_IA', 'ELEVEE', 0.71, 'Risque d''essaimage élevé sur SN-CASA-014', 'Inspecter la ruche sous 48 h', '2027-03-14 09:00:00+00', '2027-03-14 09:30:00+00', 'a5000000-0000-4000-8000-000000000001', 'b0000000-0000-4000-8000-000000000003'),
 ('d0000000-0000-4000-8000-000000000002', 'CAPTEUR_SILENCIEUX', 'SUPERVISION', 'MOYENNE', NULL, 'Aucune trame de SN-CASA-016 depuis 2 cycles', 'Vérifier la batterie du boîtier', now() - interval '30 minutes', NULL, 'a5000000-0000-4000-8000-000000000003', NULL);

INSERT INTO visite (id_visite, origine_visite, date_prevue, priorite_visite, motif_visite, date_realisation, etat_general, reine_presente, comportement, reserves_miel, observations, anomalie_signalee, id_ruche) VALUES
 ('c2000000-0000-4000-8000-000000000001', 'SUITE_ALERTE', '2027-03-16', 'HAUTE', 'Risque d''essaimage', '2027-03-16 08:30:00+00', 'MOYEN', 'OUI', 'NERVEUX', 'MOYEN', 'Cellules royales observées sur deux cadres', true, 'a5000000-0000-4000-8000-000000000001'),
 ('c2000000-0000-4000-8000-000000000002', 'DEMANDE_APICULTEUR', NULL, 'NORMALE', 'Ruche agitée', NULL, NULL, NULL, NULL, NULL, NULL, false, 'a5000000-0000-4000-8000-000000000002'),
 ('c2000000-0000-4000-8000-000000000003', 'PLANIFICATION', '2027-03-25', 'NORMALE', 'Contrôle mensuel', NULL, NULL, NULL, NULL, NULL, NULL, false, 'a5000000-0000-4000-8000-000000000003'),
 ('c2000000-0000-4000-8000-000000000004', 'SPONTANEE', NULL, 'NORMALE', NULL, '2027-03-12 07:10:00+00', 'BON', 'OUI', 'CALME', 'ABONDANT', 'Colonie forte', false, 'a5000000-0000-4000-8000-000000000002');

INSERT INTO photo_visite (id_photo, cle_stockage, taille_octets, prise_le, televersee_le, id_visite) VALUES
 ('c1000000-0000-4000-8000-000000000001', 'visites/c2000000-0000-4000-8000-000000000001/cadre-3.jpg', 245000, '2027-03-16 08:41:00+00', '2027-03-16 12:00:12+00', 'c2000000-0000-4000-8000-000000000001'),
 ('c1000000-0000-4000-8000-000000000002', 'visites/c2000000-0000-4000-8000-000000000001/cadre-5.jpg', 231000, '2027-03-16 08:43:00+00', NULL, 'c2000000-0000-4000-8000-000000000001');

INSERT INTO recolte (id_recolte, date_recolte, quantite_kg, decision_recolte, date_decision, commentaire_decision, id_ruche) VALUES
 ('c3000000-0000-4000-8000-000000000001', '2027-03-10', 17.2, 'VALIDEE', '2027-03-11 10:00:00+00', 'Cohérent avec la courbe de poids', 'a5000000-0000-4000-8000-000000000001'),
 ('c3000000-0000-4000-8000-000000000002', '2027-03-12', 9.0, NULL, NULL, NULL, 'a5000000-0000-4000-8000-000000000002');

INSERT INTO deplacement (id_deplacement, date_debut_deplacement, date_fin_deplacement, position_destination, id_ruche) VALUES
 ('c4000000-0000-4000-8000-000000000001', '2027-04-01 06:00:00+00', '2027-05-15 18:00:00+00', geo(-16.1000, 12.7000), 'a5000000-0000-4000-8000-000000000002');

INSERT INTO notification (id_notification, canal, titre_notification, message_notification, lien_profond, emise_le, envoyee_le, lue_le, id_alerte, id_destinataire) VALUES
 ('d1000000-0000-4000-8000-000000000001', 'PUSH', 'Risque d''essaimage', 'SN-CASA-014 : risque élevé (confiance 71 %)', 'queenbee://alertes/d0000000-0000-4000-8000-000000000001', '2027-03-14 09:01:00+00', '2027-03-14 09:01:02+00', '2027-03-14 09:20:00+00', 'd0000000-0000-4000-8000-000000000001', 'b0000000-0000-4000-8000-000000000001'),
 ('d1000000-0000-4000-8000-000000000002', 'IN_APP', 'Anomalie signalée', 'Visite de SN-CASA-014 : anomalie à vérifier', 'queenbee://visites/c2000000-0000-4000-8000-000000000001', '2027-03-16 12:00:15+00', '2027-03-16 12:00:15+00', NULL, NULL, 'b0000000-0000-4000-8000-000000000002');

-- 2.6 Appareils (avec la session en cours), synchronisations, audit
INSERT INTO appareil (id_appareil, plateforme, version_app, jeton_push, enregistre_le, refresh_token_hash, session_ouverte_le, session_expire_le, id_utilisateur) VALUES
 ('e0000000-0000-4000-8000-000000000001', 'ANDROID', '1.4.0', 'fcm-jeton-exemple-awa', now() - interval '60 days', 'sha256:exemple-session-awa', now() - interval '1 day', now() + interval '29 days', 'b0000000-0000-4000-8000-000000000001'),
 ('e0000000-0000-4000-8000-000000000002', 'WEB', NULL, NULL, now() - interval '100 days', 'sha256:exemple-session-claire', now() - interval '5 hours', now() + interval '7 days', 'b0000000-0000-4000-8000-000000000003'),
 ('e0000000-0000-4000-8000-000000000003', 'ANDROID', '1.4.0', 'fcm-jeton-exemple-moussa', now() - interval '80 days', 'sha256:exemple-session-moussa', now() - interval '2 hours', now() + interval '29 days', 'b0000000-0000-4000-8000-000000000002');

INSERT INTO synchronisation (id_synchronisation, debut_synchro, fin_synchro, nb_recus, nb_rejetes, id_appareil, id_environnement) VALUES
 ('e2000000-0000-4000-8000-000000000001', '2027-03-16 12:00:00+00', '2027-03-16 12:00:30+00', 12, 1, 'e0000000-0000-4000-8000-000000000001', NULL),
 ('e2000000-0000-4000-8000-000000000002', '2027-03-16 12:05:00+00', '2027-03-16 12:06:10+00', 4800, 0, NULL, 'f0000000-0000-4000-8000-000000000002');

INSERT INTO conflit_sync (id_conflit, type_objet_conflit, id_objet_conflit, version_client, version_serveur, detecte_le, resolution, resolu_le, id_synchronisation) VALUES
 ('e3000000-0000-4000-8000-000000000001', 'VISITE', 'c2000000-0000-4000-8000-000000000001', 1, 2, '2027-03-16 12:00:20+00', 'FUSION_MANUELLE', '2027-03-16 14:00:00+00', 'e2000000-0000-4000-8000-000000000001');

INSERT INTO journal_audit (action, type_objet_audit, id_objet_audit, details_audit, adresse_ip, id_utilisateur) VALUES
 ('CREATION_COMPTE', 'UTILISATEUR', 'b0000000-0000-4000-8000-000000000001', '{"role": "APICULTEUR"}', '10.10.2.15', 'b0000000-0000-4000-8000-000000000004'),
 ('PLANIFICATION_VISITE', 'VISITE', 'c2000000-0000-4000-8000-000000000003', '{"date_prevue": "2027-03-25"}', '10.10.2.20', 'b0000000-0000-4000-8000-000000000002'),
 ('VALIDATION_RECOLTE', 'RECOLTE', 'c3000000-0000-4000-8000-000000000001', '{"decision": "VALIDEE"}', '10.10.2.20', 'b0000000-0000-4000-8000-000000000002'),
 ('ARBITRAGE_CONFLIT', 'CONFLIT_SYNC', 'e3000000-0000-4000-8000-000000000001', '{"resolution": "FUSION_MANUELLE"}', '10.10.2.20', 'b0000000-0000-4000-8000-000000000002'),
 ('SIGNALEMENT_INCIDENT', 'INCIDENT', 'fb000000-0000-4000-8000-000000000002', '{"composant": "GW-CI-MAN-1"}', '10.10.2.20', 'b0000000-0000-4000-8000-000000000002'),
 ('CONFIGURATION_SEUIL', 'SEUIL_ALERTE', 'a7000000-0000-4000-8000-000000000001', '{"valeur": 40}', '10.10.3.4', 'b0000000-0000-4000-8000-000000000004');

