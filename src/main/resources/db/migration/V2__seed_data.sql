SET search_path TO queenbee, public;

-- =====================================================================
-- 2. DONNÉES DE RÉFÉRENCE, chargées dans tous les environnements.
-- Le jeu d'essai (sites, comptes, ruches, mesures…) est dans
-- db/dev-data/V2_1__demo_data.sql, chargé seulement avec les profils dev et test.
-- Identifiants fixes : le préfixe indique la table (a0 = pays, a4 = type de ruche, a8 = paramètre)
-- =====================================================================

INSERT INTO pays (id_pays, code_iso, nom_pays, fuseau_horaire) VALUES
 ('a0000000-0000-4000-8000-000000000001', 'SN', 'Sénégal', 'Africa/Dakar'),
 ('a0000000-0000-4000-8000-000000000002', 'CI', 'Côte d''Ivoire', 'Africa/Abidjan'),
 ('a0000000-0000-4000-8000-000000000003', 'CM', 'Cameroun', 'Africa/Douala');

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
