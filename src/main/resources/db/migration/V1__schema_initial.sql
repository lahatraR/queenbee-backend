-- =====================================================================
-- QueenBee — script PostgreSQL (MPD) · périmètre Dev · modèle v3
-- Généré depuis le même modèle que le MCD et le MLD.
--
-- Règles du modèle v3 :
--   * une information = un seul chemin (aucune boucle redondante) ;
--   * un statut qui se déduit de dates n'est pas stocké : il est calculé dans les vues v_* ;
--   * GESTIONNAIRE et ADMINISTRATEUR, sans donnée propre, sont absorbés dans utilisateur (colonne role).
--
-- Prérequis : PostgreSQL 13 ou plus. PostGIS est utilisé s'il est installé ;
-- sinon les positions sont stockées dans le type natif point (le script le détecte).
--
-- Exécution :
--   psql -U postgres -d <votre_base> -f QueenBee_PostgreSQL.sql
--   ou pgAdmin : Query Tool, ouvrir le fichier, Exécuter (F5)
--
-- Le script est rejouable : il supprime puis recrée le schéma « queenbee » (et lui seul).
--   1. Schéma (types, tables, contraintes, index, triggers, vues, commentaires)
--   2. Jeu d'essai
--   3. Tests automatiques (transaction annulée à la fin)
--   4. Requêtes d'exemple
-- =====================================================================

SET client_encoding = 'UTF8';
CREATE SCHEMA IF NOT EXISTS queenbee;
SET search_path TO queenbee, public;

-- ---------------------------------------------------------------------
-- 1.1 Positions géographiques : PostGIS si disponible, sinon type point
-- ---------------------------------------------------------------------
DO $$
BEGIN
  BEGIN
    CREATE EXTENSION IF NOT EXISTS postgis SCHEMA public;
    EXECUTE 'CREATE DOMAIN geo_point AS public.geography(Point, 4326)';
    EXECUTE $f$CREATE FUNCTION geo(lon float8, lat float8) RETURNS geo_point LANGUAGE sql IMMUTABLE
               AS 'SELECT public.ST_SetSRID(public.ST_MakePoint(lon, lat), 4326)::public.geography::geo_point'$f$;
    RAISE NOTICE 'PostGIS actif : positions en geography(Point, 4326)';
  EXCEPTION WHEN OTHERS THEN
    EXECUTE 'CREATE DOMAIN geo_point AS point';
    EXECUTE $f$CREATE FUNCTION geo(lon float8, lat float8) RETURNS geo_point LANGUAGE sql IMMUTABLE
               AS 'SELECT point(lon, lat)::geo_point'$f$;
    RAISE NOTICE 'PostGIS indisponible (%) : positions en type point natif', SQLERRM;
  END;
END $$;

-- ---------------------------------------------------------------------
-- 1.2 Énumérations
-- ---------------------------------------------------------------------
CREATE TYPE e_canal AS ENUM ('PUSH', 'EMAIL', 'IN_APP');
CREATE TYPE e_comportement AS ENUM ('CALME', 'NERVEUX', 'AGRESSIF', 'APATHIQUE');
CREATE TYPE e_decision_recolte AS ENUM ('VALIDEE', 'ECART_A_INVESTIGUER', 'REJETEE');
CREATE TYPE e_declencheur AS ENUM ('AUTOMATIQUE', 'MANUEL');
CREATE TYPE e_etat_colonie AS ENUM ('BON', 'MOYEN', 'FAIBLE', 'CRITIQUE');
CREATE TYPE e_genre AS ENUM ('FEMME', 'HOMME', 'NON_PRECISE');
CREATE TYPE e_gravite AS ENUM ('INFO', 'MOYENNE', 'ELEVEE', 'CRITIQUE');
CREATE TYPE e_issue_alerte AS ENUM ('TRAITEE', 'IGNOREE');
CREATE TYPE e_mode_simulation AS ENUM ('LOCAL', 'CENTRAL');
CREATE TYPE e_niveau_reserve AS ENUM ('VIDE', 'FAIBLE', 'MOYEN', 'ABONDANT');
CREATE TYPE e_origine_visite AS ENUM ('SPONTANEE', 'DEMANDE_APICULTEUR', 'PLANIFICATION', 'SUITE_ALERTE');
CREATE TYPE e_plateforme AS ENUM ('ANDROID', 'IOS', 'WEB');
CREATE TYPE e_presence_reine AS ENUM ('OUI', 'NON', 'INCERTAIN');
CREATE TYPE e_priorite AS ENUM ('BASSE', 'NORMALE', 'HAUTE', 'URGENTE');
CREATE TYPE e_profil_climatique AS ENUM ('SOUDANO_SAHELIEN', 'TROPICAL_HUMIDE', 'TROPICAL_ALTITUDE');
CREATE TYPE e_resolution AS ENUM ('CLIENT_GAGNE', 'SERVEUR_GAGNE', 'FUSION_MANUELLE');
CREATE TYPE e_resultat_deploiement AS ENUM ('REUSSI', 'ECHOUE', 'ANNULE');
CREATE TYPE e_role AS ENUM ('APICULTEUR', 'COORDINATEUR', 'GESTIONNAIRE', 'ADMINISTRATEUR');
CREATE TYPE e_source_alerte AS ENUM ('MODELE_IA', 'SEUIL', 'SUPERVISION');
CREATE TYPE e_statut_equipement AS ENUM ('EN_SERVICE', 'EN_PANNE', 'RETIRE');
CREATE TYPE e_statut_ruche AS ENUM ('ACTIVE', 'INACTIVE', 'MORTE');
CREATE TYPE e_type_alerte AS ENUM ('ESSAIMAGE', 'AFFAIBLISSEMENT', 'STRESS_THERMIQUE', 'COLONIE_MORTE', 'CHUTE_POIDS', 'DEPLACEMENT_NON_DECLARE', 'CAPTEUR_SILENCIEUX', 'CANICULE', 'INTEGRITE_DONNEES');
CREATE TYPE e_type_capteur AS ENUM ('POIDS', 'TEMPERATURE', 'HUMIDITE', 'ACOUSTIQUE', 'GPS');
CREATE TYPE e_type_environnement AS ENUM ('CENTRAL', 'SITE_EDGE', 'DEMO', 'LOCAL');
CREATE TYPE e_type_incident AS ENUM ('DEPLOIEMENT_ECHOUE', 'PASSERELLE_HORS_LIGNE', 'CAPTEUR_HORS_LIGNE', 'FILE_SATUREE', 'SYNCHRO_BLOQUEE', 'SERVICE_INDISPONIBLE', 'BROUILLAGE', 'AUTRE');
CREATE TYPE e_type_prediction AS ENUM ('RISQUE_ESSAIMAGE', 'SCORE_SANTE', 'RENDEMENT');
CREATE TYPE e_type_scenario AS ENUM ('ESSAIMAGE', 'MORTALITE', 'STRESS_THERMIQUE', 'PASSERELLE_HORS_LIGNE', 'BROUILLAGE', 'REJEU', 'VOL');
CREATE TYPE e_type_service AS ENUM ('API', 'SYNCHRONISATION', 'SIMULATEUR', 'CACHE_EDGE', 'MONITORING');

-- ---------------------------------------------------------------------
-- 1.3 Tables (les clés étrangères sont ajoutées en 1.5)
-- ---------------------------------------------------------------------
CREATE TABLE pays (
  id_pays uuid NOT NULL DEFAULT gen_random_uuid(),
  code_iso char(2) NOT NULL,
  nom_pays varchar(100) NOT NULL,
  fuseau_horaire varchar(64) NOT NULL,
  CONSTRAINT pk_pays PRIMARY KEY (id_pays),
  CONSTRAINT uq_pays_code_iso UNIQUE (code_iso)
);
CREATE TABLE site (
  id_site uuid NOT NULL DEFAULT gen_random_uuid(),
  code_site varchar(20) NOT NULL,
  nom_site varchar(120) NOT NULL,
  region text,
  localisation_site geo_point NOT NULL,
  altitude_m integer,
  profil_climatique e_profil_climatique NOT NULL,
  actif_site boolean NOT NULL DEFAULT true,
  id_pays uuid NOT NULL,
  CONSTRAINT pk_site PRIMARY KEY (id_site),
  CONSTRAINT uq_site_code UNIQUE (code_site),
  CONSTRAINT ck_site_altitude CHECK (altitude_m BETWEEN -500 AND 6000)
);
CREATE TABLE cooperative (
  id_cooperative uuid NOT NULL DEFAULT gen_random_uuid(),
  nom_cooperative varchar(150) NOT NULL,
  localite varchar(120),
  telephone_cooperative varchar(30),
  email_cooperative varchar(254),
  date_adhesion date NOT NULL,
  actif_cooperative boolean NOT NULL DEFAULT true,
  CONSTRAINT pk_cooperative PRIMARY KEY (id_cooperative)
);
CREATE TABLE passerelle (
  id_passerelle uuid NOT NULL DEFAULT gen_random_uuid(),
  gateway_eui varchar(16) NOT NULL,
  nom_passerelle varchar(60) NOT NULL,
  statut_passerelle e_statut_equipement NOT NULL DEFAULT 'EN_SERVICE',
  dernier_heartbeat timestamptz,
  id_site uuid NOT NULL,
  CONSTRAINT pk_passerelle PRIMARY KEY (id_passerelle),
  CONSTRAINT uq_passerelle_eui UNIQUE (gateway_eui)
);
CREATE TABLE type_ruche (
  id_type_ruche uuid NOT NULL DEFAULT gen_random_uuid(),
  libelle_type_ruche varchar(60) NOT NULL,
  CONSTRAINT pk_type_ruche PRIMARY KEY (id_type_ruche),
  CONSTRAINT uq_type_ruche_libelle UNIQUE (libelle_type_ruche)
);
CREATE TABLE parametre (
  id_parametre uuid NOT NULL DEFAULT gen_random_uuid(),
  code_parametre varchar(40) NOT NULL,
  libelle_parametre varchar(120) NOT NULL,
  unite varchar(10) NOT NULL,
  valeur_defaut numeric(10,3),
  CONSTRAINT pk_parametre PRIMARY KEY (id_parametre),
  CONSTRAINT uq_parametre_code UNIQUE (code_parametre),
  CONSTRAINT ck_parametre_code CHECK (code_parametre = upper(code_parametre))
);
CREATE TABLE seuil_alerte (
  id_seuil uuid NOT NULL DEFAULT gen_random_uuid(),
  valeur_seuil numeric(10,3) NOT NULL,
  actif_seuil boolean NOT NULL DEFAULT true,
  id_type_ruche uuid NOT NULL,
  id_site uuid NOT NULL,
  id_parametre uuid NOT NULL,
  CONSTRAINT pk_seuil_alerte PRIMARY KEY (id_seuil),
  CONSTRAINT uq_seuil_type_site_parametre UNIQUE (id_type_ruche, id_site, id_parametre)
);
CREATE TABLE ruche (
  id_ruche uuid NOT NULL DEFAULT gen_random_uuid(),
  code_ruche varchar(30) NOT NULL,
  position_reference geo_point NOT NULL,
  rayon_tolerance integer NOT NULL DEFAULT 50,
  statut_ruche e_statut_ruche NOT NULL DEFAULT 'ACTIVE',
  date_installation_ruche date,
  id_site uuid NOT NULL,
  id_type_ruche uuid NOT NULL,
  id_apiculteur uuid NOT NULL,
  CONSTRAINT pk_ruche PRIMARY KEY (id_ruche),
  CONSTRAINT uq_ruche_code UNIQUE (code_ruche),
  CONSTRAINT ck_ruche_rayon CHECK (rayon_tolerance > 0)
);
CREATE TABLE capteur (
  id_capteur uuid NOT NULL DEFAULT gen_random_uuid(),
  dev_eui varchar(16) NOT NULL,
  type_capteur e_type_capteur NOT NULL,
  statut_capteur e_statut_equipement NOT NULL DEFAULT 'EN_SERVICE',
  date_installation_capteur date,
  id_ruche uuid NOT NULL,
  CONSTRAINT pk_capteur PRIMARY KEY (id_capteur),
  CONSTRAINT uq_capteur_eui UNIQUE (dev_eui)
);
CREATE TABLE mesure (
  id_mesure bigint GENERATED BY DEFAULT AS IDENTITY,
  horodatage_mesure timestamptz NOT NULL,
  compteur_trame integer NOT NULL,
  position_mesure geo_point,
  poids_kg numeric(6,2),
  temp_interne_c numeric(5,2),
  temp_externe_c numeric(5,2),
  humidite_pct numeric(5,2),
  score_acoustique numeric(4,3),
  batterie_pct integer,
  id_ruche uuid NOT NULL,
  CONSTRAINT pk_mesure PRIMARY KEY (id_mesure),
  CONSTRAINT uq_mesure_trame UNIQUE (id_ruche, horodatage_mesure, compteur_trame),
  CONSTRAINT ck_mesure_poids CHECK (poids_kg >= 0),
  CONSTRAINT ck_mesure_humidite CHECK (humidite_pct BETWEEN 0 AND 100),
  CONSTRAINT ck_mesure_acoustique CHECK (score_acoustique BETWEEN 0 AND 1),
  CONSTRAINT ck_mesure_batterie CHECK (batterie_pct BETWEEN 0 AND 100),
  CONSTRAINT ck_mesure_compteur CHECK (compteur_trame >= 0)
);
CREATE TABLE prediction (
  id_prediction bigint GENERATED BY DEFAULT AS IDENTITY,
  type_prediction e_type_prediction NOT NULL,
  valeur_prediction numeric(12,4) NOT NULL,
  confiance numeric(4,3) NOT NULL,
  version_modele text NOT NULL,
  calculee_le timestamptz NOT NULL DEFAULT now(),
  id_ruche uuid NOT NULL,
  CONSTRAINT pk_prediction PRIMARY KEY (id_prediction),
  CONSTRAINT ck_prediction_confiance CHECK (confiance BETWEEN 0 AND 1)
);
CREATE TABLE visite (
  id_visite uuid NOT NULL DEFAULT gen_random_uuid(),
  origine_visite e_origine_visite NOT NULL,
  date_prevue date,
  priorite_visite e_priorite NOT NULL DEFAULT 'NORMALE',
  motif_visite text,
  date_realisation timestamptz,
  etat_general e_etat_colonie,
  reine_presente e_presence_reine,
  comportement e_comportement,
  reserves_miel e_niveau_reserve,
  observations text,
  anomalie_signalee boolean NOT NULL DEFAULT false,
  visite_annulee_le timestamptz,
  version_visite integer NOT NULL DEFAULT 1,
  id_ruche uuid NOT NULL,
  CONSTRAINT pk_visite PRIMARY KEY (id_visite),
  CONSTRAINT ck_visite_spontanee CHECK (origine_visite <> 'SPONTANEE' OR date_realisation IS NOT NULL),
  CONSTRAINT ck_visite_planifiee CHECK (origine_visite NOT IN ('PLANIFICATION', 'SUITE_ALERTE') OR date_prevue IS NOT NULL),
  CONSTRAINT ck_visite_compte_rendu CHECK (date_realisation IS NULL OR (etat_general IS NOT NULL AND reine_presente IS NOT NULL AND comportement IS NOT NULL AND reserves_miel IS NOT NULL)),
  CONSTRAINT ck_visite_annulation CHECK (date_realisation IS NULL OR visite_annulee_le IS NULL)
);
CREATE TABLE photo_visite (
  id_photo uuid NOT NULL DEFAULT gen_random_uuid(),
  cle_stockage text NOT NULL,
  taille_octets integer NOT NULL,
  prise_le timestamptz,
  televersee_le timestamptz,
  id_visite uuid NOT NULL,
  CONSTRAINT pk_photo_visite PRIMARY KEY (id_photo),
  CONSTRAINT ck_photo_taille CHECK (taille_octets > 0)
);
CREATE TABLE recolte (
  id_recolte uuid NOT NULL DEFAULT gen_random_uuid(),
  date_recolte date NOT NULL,
  quantite_kg numeric(7,2) NOT NULL,
  decision_recolte e_decision_recolte,
  date_decision timestamptz,
  commentaire_decision text,
  version_recolte integer NOT NULL DEFAULT 1,
  id_ruche uuid NOT NULL,
  CONSTRAINT pk_recolte PRIMARY KEY (id_recolte),
  CONSTRAINT ck_recolte_quantite CHECK (quantite_kg >= 0),
  CONSTRAINT ck_recolte_decision CHECK ((decision_recolte IS NULL) = (date_decision IS NULL))
);
CREATE TABLE deplacement (
  id_deplacement uuid NOT NULL DEFAULT gen_random_uuid(),
  date_debut_deplacement timestamptz NOT NULL,
  date_fin_deplacement timestamptz,
  position_destination geo_point NOT NULL,
  deplacement_annule_le timestamptz,
  version_deplacement integer NOT NULL DEFAULT 1,
  id_ruche uuid NOT NULL,
  CONSTRAINT pk_deplacement PRIMARY KEY (id_deplacement),
  CONSTRAINT ck_deplacement_dates CHECK (date_fin_deplacement IS NULL OR date_fin_deplacement >= date_debut_deplacement)
);
CREATE TABLE alerte (
  id_alerte uuid NOT NULL DEFAULT gen_random_uuid(),
  type_alerte e_type_alerte NOT NULL,
  source_alerte e_source_alerte NOT NULL,
  gravite_alerte e_gravite NOT NULL,
  niveau_confiance numeric(4,3),
  message_alerte text NOT NULL,
  recommandation text,
  declenchee_le timestamptz NOT NULL DEFAULT now(),
  prise_en_charge_le timestamptz,
  cloturee_le timestamptz,
  issue_alerte e_issue_alerte,
  commentaire_cloture text,
  id_ruche uuid NOT NULL,
  id_pris_en_charge_par uuid,
  CONSTRAINT pk_alerte PRIMARY KEY (id_alerte),
  CONSTRAINT ck_alerte_confiance CHECK (niveau_confiance BETWEEN 0 AND 1),
  CONSTRAINT ck_alerte_modele CHECK (source_alerte <> 'MODELE_IA' OR niveau_confiance IS NOT NULL),
  CONSTRAINT ck_alerte_prise_en_charge CHECK ((id_pris_en_charge_par IS NULL) = (prise_en_charge_le IS NULL)),
  CONSTRAINT ck_alerte_cloture CHECK ((issue_alerte IS NULL) = (cloturee_le IS NULL)),
  CONSTRAINT ck_alerte_dates CHECK (cloturee_le IS NULL OR cloturee_le >= declenchee_le)
);
CREATE TABLE notification (
  id_notification uuid NOT NULL DEFAULT gen_random_uuid(),
  canal e_canal NOT NULL DEFAULT 'PUSH',
  titre_notification varchar(150) NOT NULL,
  message_notification text NOT NULL,
  lien_profond text,
  emise_le timestamptz NOT NULL DEFAULT now(),
  envoyee_le timestamptz,
  erreur_envoi text,
  lue_le timestamptz,
  id_alerte uuid,
  id_destinataire uuid NOT NULL,
  CONSTRAINT pk_notification PRIMARY KEY (id_notification),
  CONSTRAINT ck_notification_envoi CHECK (envoyee_le IS NULL OR erreur_envoi IS NULL),
  CONSTRAINT ck_notification_lecture CHECK (lue_le IS NULL OR envoyee_le IS NOT NULL)
);
CREATE TABLE utilisateur (
  id_utilisateur uuid NOT NULL DEFAULT gen_random_uuid(),
  email varchar(254) NOT NULL,
  telephone varchar(30),
  mot_de_passe_hash text NOT NULL,
  nom varchar(100) NOT NULL,
  prenom varchar(100) NOT NULL,
  langue varchar(5) NOT NULL DEFAULT 'fr',
  mfa_secret_chiffre text,
  mfa_activee_le timestamptz,
  tentatives_echouees integer NOT NULL DEFAULT 0,
  bloque_jusqu_a timestamptz,
  consentement_le timestamptz,
  compte_cree_le timestamptz NOT NULL DEFAULT now(),
  desactive_le timestamptz,
  role e_role NOT NULL,
  CONSTRAINT pk_utilisateur PRIMARY KEY (id_utilisateur),
  CONSTRAINT uq_utilisateur_email UNIQUE (email),
  CONSTRAINT uq_utilisateur_role UNIQUE (id_utilisateur, role),
  CONSTRAINT ck_utilisateur_tentatives CHECK (tentatives_echouees >= 0),
  CONSTRAINT ck_utilisateur_email CHECK (email = lower(email) AND position('@' in email) > 1),
  CONSTRAINT ck_utilisateur_mfa CHECK (mfa_activee_le IS NULL OR mfa_secret_chiffre IS NOT NULL)
);
CREATE TABLE apiculteur (
  id_utilisateur uuid NOT NULL,
  role e_role NOT NULL DEFAULT 'APICULTEUR' CONSTRAINT ck_apiculteur_role CHECK (role = 'APICULTEUR'),
  genre e_genre,
  date_entree_cooperative date NOT NULL DEFAULT current_date,
  id_cooperative uuid NOT NULL,
  CONSTRAINT pk_apiculteur PRIMARY KEY (id_utilisateur)
);
CREATE TABLE coordinateur (
  id_utilisateur uuid NOT NULL,
  role e_role NOT NULL DEFAULT 'COORDINATEUR' CONSTRAINT ck_coordinateur_role CHECK (role = 'COORDINATEUR'),
  id_site uuid NOT NULL,
  CONSTRAINT pk_coordinateur PRIMARY KEY (id_utilisateur),
  CONSTRAINT uq_coordinateur_id_site UNIQUE (id_site)
);
CREATE TABLE appareil (
  id_appareil uuid NOT NULL DEFAULT gen_random_uuid(),
  plateforme e_plateforme NOT NULL,
  version_app varchar(20),
  jeton_push text,
  enregistre_le timestamptz NOT NULL DEFAULT now(),
  refresh_token_hash text,
  session_ouverte_le timestamptz,
  session_expire_le timestamptz,
  session_revoquee_le timestamptz,
  id_utilisateur uuid NOT NULL,
  CONSTRAINT pk_appareil PRIMARY KEY (id_appareil),
  CONSTRAINT ck_appareil_session CHECK ((refresh_token_hash IS NULL) = (session_ouverte_le IS NULL)),
  CONSTRAINT ck_appareil_expiration CHECK (session_expire_le IS NULL OR session_expire_le > session_ouverte_le)
);
CREATE TABLE synchronisation (
  id_synchronisation uuid NOT NULL DEFAULT gen_random_uuid(),
  debut_synchro timestamptz NOT NULL DEFAULT now(),
  fin_synchro timestamptz,
  nb_recus integer NOT NULL DEFAULT 0,
  nb_rejetes integer NOT NULL DEFAULT 0,
  erreur_synchro text,
  id_appareil uuid,
  id_environnement uuid,
  CONSTRAINT pk_synchronisation PRIMARY KEY (id_synchronisation),
  CONSTRAINT ck_synchro_origine_unique CHECK (num_nonnulls(id_appareil, id_environnement) = 1),
  CONSTRAINT ck_synchro_dates CHECK (fin_synchro IS NULL OR fin_synchro >= debut_synchro),
  CONSTRAINT ck_synchro_compteurs CHECK (nb_recus >= 0 AND nb_rejetes >= 0 AND nb_rejetes <= nb_recus)
);
CREATE TABLE conflit_sync (
  id_conflit uuid NOT NULL DEFAULT gen_random_uuid(),
  type_objet_conflit varchar(30) NOT NULL,
  id_objet_conflit uuid NOT NULL,
  version_client integer NOT NULL,
  version_serveur integer NOT NULL,
  detecte_le timestamptz NOT NULL DEFAULT now(),
  resolution e_resolution,
  resolu_le timestamptz,
  id_synchronisation uuid NOT NULL,
  CONSTRAINT pk_conflit_sync PRIMARY KEY (id_conflit),
  CONSTRAINT ck_conflit_objet CHECK (type_objet_conflit IN ('VISITE', 'RECOLTE', 'DEPLACEMENT')),
  CONSTRAINT ck_conflit_resolution CHECK ((resolution IS NULL) = (resolu_le IS NULL)),
  CONSTRAINT ck_conflit_dates CHECK (resolu_le IS NULL OR resolu_le >= detecte_le)
);
CREATE TABLE journal_audit (
  id_journal bigint GENERATED BY DEFAULT AS IDENTITY,
  action varchar(60) NOT NULL,
  type_objet_audit varchar(60),
  id_objet_audit varchar(64),
  details_audit jsonb,
  adresse_ip inet,
  horodatage_audit timestamptz NOT NULL DEFAULT now(),
  id_utilisateur uuid,
  CONSTRAINT pk_journal_audit PRIMARY KEY (id_journal)
);
CREATE TABLE environnement (
  id_environnement uuid NOT NULL DEFAULT gen_random_uuid(),
  nom_environnement varchar(60) NOT NULL,
  type_environnement e_type_environnement NOT NULL,
  url_supervision text,
  id_site uuid,
  CONSTRAINT pk_environnement PRIMARY KEY (id_environnement),
  CONSTRAINT uq_environnement_nom UNIQUE (nom_environnement),
  CONSTRAINT uq_environnement_id_site UNIQUE (id_site)
);
CREATE TABLE service (
  id_service uuid NOT NULL DEFAULT gen_random_uuid(),
  nom_service varchar(60) NOT NULL,
  type_service e_type_service NOT NULL,
  depot_git text,
  CONSTRAINT pk_service PRIMARY KEY (id_service),
  CONSTRAINT uq_service_nom UNIQUE (nom_service)
);
CREATE TABLE version_image (
  id_version uuid NOT NULL DEFAULT gen_random_uuid(),
  tag_image varchar(128) NOT NULL,
  digest_image varchar(71) NOT NULL,
  commit_sha varchar(40) NOT NULL,
  url_execution_ci text,
  construite_le timestamptz NOT NULL DEFAULT now(),
  id_service uuid NOT NULL,
  CONSTRAINT pk_version_image PRIMARY KEY (id_version),
  CONSTRAINT uq_version_digest UNIQUE (digest_image),
  CONSTRAINT uq_version_tag UNIQUE (id_service, tag_image)
);
CREATE TABLE deploiement (
  id_deploiement uuid NOT NULL DEFAULT gen_random_uuid(),
  declencheur_deploiement e_declencheur NOT NULL DEFAULT 'AUTOMATIQUE',
  debut_deploiement timestamptz NOT NULL DEFAULT now(),
  fin_deploiement timestamptz,
  resultat_deploiement e_resultat_deploiement,
  motif_echec text,
  id_version uuid NOT NULL,
  id_environnement uuid NOT NULL,
  CONSTRAINT pk_deploiement PRIMARY KEY (id_deploiement),
  CONSTRAINT ck_deploiement_fin CHECK ((resultat_deploiement IS NULL) = (fin_deploiement IS NULL)),
  CONSTRAINT ck_deploiement_dates CHECK (fin_deploiement IS NULL OR fin_deploiement >= debut_deploiement),
  CONSTRAINT ck_deploiement_echec CHECK (resultat_deploiement IS DISTINCT FROM 'ECHOUE' OR motif_echec IS NOT NULL)
);
CREATE TABLE incident (
  id_incident uuid NOT NULL DEFAULT gen_random_uuid(),
  type_incident e_type_incident NOT NULL,
  gravite_incident e_gravite NOT NULL,
  composant_concerne varchar(120),
  description_incident text NOT NULL,
  ouvert_le timestamptz NOT NULL DEFAULT now(),
  cloture_le timestamptz,
  action_corrective text,
  id_environnement uuid NOT NULL,
  id_traite_par uuid,
  CONSTRAINT pk_incident PRIMARY KEY (id_incident),
  CONSTRAINT ck_incident_dates CHECK (cloture_le IS NULL OR cloture_le >= ouvert_le)
);
CREATE TABLE scenario (
  id_scenario uuid NOT NULL DEFAULT gen_random_uuid(),
  nom_scenario varchar(100) NOT NULL,
  type_scenario e_type_scenario NOT NULL,
  code_cible varchar(30) NOT NULL,
  fichier_definition text NOT NULL,
  CONSTRAINT pk_scenario PRIMARY KEY (id_scenario),
  CONSTRAINT uq_scenario_nom UNIQUE (nom_scenario)
);
CREATE TABLE execution_scenario (
  id_execution_scenario uuid NOT NULL DEFAULT gen_random_uuid(),
  debut_exec_scenario timestamptz NOT NULL DEFAULT now(),
  fin_exec_scenario timestamptz,
  facteur_acceleration integer NOT NULL DEFAULT 1,
  mode_execution e_mode_simulation NOT NULL,
  interrompue boolean NOT NULL DEFAULT false,
  id_scenario uuid NOT NULL,
  id_environnement uuid NOT NULL,
  CONSTRAINT pk_execution_scenario PRIMARY KEY (id_execution_scenario),
  CONSTRAINT ck_exec_scenario_facteur CHECK (facteur_acceleration >= 1),
  CONSTRAINT ck_exec_scenario_fin CHECK (fin_exec_scenario IS NULL OR fin_exec_scenario >= debut_exec_scenario),
  CONSTRAINT ck_exec_scenario_interruption CHECK (NOT interrompue OR fin_exec_scenario IS NOT NULL)
);
CREATE TABLE evenement_injecte (
  id_evenement uuid NOT NULL DEFAULT gen_random_uuid(),
  type_evenement varchar(60) NOT NULL,
  instant_simule timestamptz,
  instant_reel timestamptz NOT NULL DEFAULT now(),
  valeur_injectee numeric(10,3),
  id_execution_scenario uuid NOT NULL,
  CONSTRAINT pk_evenement_injecte PRIMARY KEY (id_evenement)
);

-- ---------------------------------------------------------------------
-- 1.5 Clés étrangères
-- ---------------------------------------------------------------------
ALTER TABLE apiculteur ADD CONSTRAINT fk_apiculteur_utilisateur FOREIGN KEY (id_utilisateur, role)
  REFERENCES utilisateur (id_utilisateur, role) ON DELETE CASCADE;
ALTER TABLE coordinateur ADD CONSTRAINT fk_coordinateur_utilisateur FOREIGN KEY (id_utilisateur, role)
  REFERENCES utilisateur (id_utilisateur, role) ON DELETE CASCADE;
ALTER TABLE site ADD CONSTRAINT fk_site_id_pays FOREIGN KEY (id_pays) REFERENCES pays (id_pays);
ALTER TABLE passerelle ADD CONSTRAINT fk_passerelle_id_site FOREIGN KEY (id_site) REFERENCES site (id_site);
ALTER TABLE ruche ADD CONSTRAINT fk_ruche_id_site FOREIGN KEY (id_site) REFERENCES site (id_site);
ALTER TABLE ruche ADD CONSTRAINT fk_ruche_id_type_ruche FOREIGN KEY (id_type_ruche) REFERENCES type_ruche (id_type_ruche);
ALTER TABLE ruche ADD CONSTRAINT fk_ruche_id_apiculteur FOREIGN KEY (id_apiculteur) REFERENCES apiculteur (id_utilisateur);
ALTER TABLE apiculteur ADD CONSTRAINT fk_apiculteur_id_cooperative FOREIGN KEY (id_cooperative) REFERENCES cooperative (id_cooperative);
ALTER TABLE capteur ADD CONSTRAINT fk_capteur_id_ruche FOREIGN KEY (id_ruche) REFERENCES ruche (id_ruche);
ALTER TABLE mesure ADD CONSTRAINT fk_mesure_id_ruche FOREIGN KEY (id_ruche) REFERENCES ruche (id_ruche) ON DELETE CASCADE;
ALTER TABLE prediction ADD CONSTRAINT fk_prediction_id_ruche FOREIGN KEY (id_ruche) REFERENCES ruche (id_ruche);
ALTER TABLE seuil_alerte ADD CONSTRAINT fk_seuil_alerte_id_type_ruche FOREIGN KEY (id_type_ruche) REFERENCES type_ruche (id_type_ruche);
ALTER TABLE seuil_alerte ADD CONSTRAINT fk_seuil_alerte_id_site FOREIGN KEY (id_site) REFERENCES site (id_site);
ALTER TABLE seuil_alerte ADD CONSTRAINT fk_seuil_alerte_id_parametre FOREIGN KEY (id_parametre) REFERENCES parametre (id_parametre);
ALTER TABLE visite ADD CONSTRAINT fk_visite_id_ruche FOREIGN KEY (id_ruche) REFERENCES ruche (id_ruche);
ALTER TABLE photo_visite ADD CONSTRAINT fk_photo_visite_id_visite FOREIGN KEY (id_visite) REFERENCES visite (id_visite) ON DELETE CASCADE;
ALTER TABLE recolte ADD CONSTRAINT fk_recolte_id_ruche FOREIGN KEY (id_ruche) REFERENCES ruche (id_ruche);
ALTER TABLE deplacement ADD CONSTRAINT fk_deplacement_id_ruche FOREIGN KEY (id_ruche) REFERENCES ruche (id_ruche);
ALTER TABLE alerte ADD CONSTRAINT fk_alerte_id_ruche FOREIGN KEY (id_ruche) REFERENCES ruche (id_ruche);
ALTER TABLE alerte ADD CONSTRAINT fk_alerte_id_pris_en_charge_par FOREIGN KEY (id_pris_en_charge_par) REFERENCES utilisateur (id_utilisateur);
ALTER TABLE notification ADD CONSTRAINT fk_notification_id_alerte FOREIGN KEY (id_alerte) REFERENCES alerte (id_alerte);
ALTER TABLE notification ADD CONSTRAINT fk_notification_id_destinataire FOREIGN KEY (id_destinataire) REFERENCES utilisateur (id_utilisateur);
ALTER TABLE coordinateur ADD CONSTRAINT fk_coordinateur_id_site FOREIGN KEY (id_site) REFERENCES site (id_site);
ALTER TABLE appareil ADD CONSTRAINT fk_appareil_id_utilisateur FOREIGN KEY (id_utilisateur) REFERENCES utilisateur (id_utilisateur) ON DELETE CASCADE;
ALTER TABLE synchronisation ADD CONSTRAINT fk_synchronisation_id_appareil FOREIGN KEY (id_appareil) REFERENCES appareil (id_appareil);
ALTER TABLE synchronisation ADD CONSTRAINT fk_synchronisation_id_environnement FOREIGN KEY (id_environnement) REFERENCES environnement (id_environnement);
ALTER TABLE conflit_sync ADD CONSTRAINT fk_conflit_sync_id_synchronisation FOREIGN KEY (id_synchronisation) REFERENCES synchronisation (id_synchronisation) ON DELETE CASCADE;
ALTER TABLE journal_audit ADD CONSTRAINT fk_journal_audit_id_utilisateur FOREIGN KEY (id_utilisateur) REFERENCES utilisateur (id_utilisateur) ON DELETE SET NULL;
ALTER TABLE environnement ADD CONSTRAINT fk_environnement_id_site FOREIGN KEY (id_site) REFERENCES site (id_site);
ALTER TABLE version_image ADD CONSTRAINT fk_version_image_id_service FOREIGN KEY (id_service) REFERENCES service (id_service);
ALTER TABLE deploiement ADD CONSTRAINT fk_deploiement_id_version FOREIGN KEY (id_version) REFERENCES version_image (id_version);
ALTER TABLE deploiement ADD CONSTRAINT fk_deploiement_id_environnement FOREIGN KEY (id_environnement) REFERENCES environnement (id_environnement);
ALTER TABLE incident ADD CONSTRAINT fk_incident_id_environnement FOREIGN KEY (id_environnement) REFERENCES environnement (id_environnement);
ALTER TABLE incident ADD CONSTRAINT fk_incident_id_traite_par FOREIGN KEY (id_traite_par) REFERENCES utilisateur (id_utilisateur);
ALTER TABLE execution_scenario ADD CONSTRAINT fk_execution_scenario_id_scenario FOREIGN KEY (id_scenario) REFERENCES scenario (id_scenario);
ALTER TABLE execution_scenario ADD CONSTRAINT fk_execution_scenario_id_environnement FOREIGN KEY (id_environnement) REFERENCES environnement (id_environnement);
ALTER TABLE evenement_injecte ADD CONSTRAINT fk_evenement_injecte_id_execution_scenario FOREIGN KEY (id_execution_scenario) REFERENCES execution_scenario (id_execution_scenario) ON DELETE CASCADE;

-- ---------------------------------------------------------------------
-- 1.6 Index (PostgreSQL n'indexe pas les clés étrangères automatiquement)
-- ---------------------------------------------------------------------
CREATE INDEX ix_site_id_pays ON site (id_pays);
CREATE INDEX ix_passerelle_id_site ON passerelle (id_site);
CREATE INDEX ix_ruche_id_site ON ruche (id_site);
CREATE INDEX ix_ruche_id_type_ruche ON ruche (id_type_ruche);
CREATE INDEX ix_ruche_id_apiculteur ON ruche (id_apiculteur);
CREATE INDEX ix_apiculteur_id_cooperative ON apiculteur (id_cooperative);
CREATE INDEX ix_capteur_id_ruche ON capteur (id_ruche);
CREATE INDEX ix_prediction_id_ruche ON prediction (id_ruche);
CREATE INDEX ix_seuil_alerte_id_site ON seuil_alerte (id_site);
CREATE INDEX ix_seuil_alerte_id_parametre ON seuil_alerte (id_parametre);
CREATE INDEX ix_visite_id_ruche ON visite (id_ruche);
CREATE INDEX ix_photo_visite_id_visite ON photo_visite (id_visite);
CREATE INDEX ix_recolte_id_ruche ON recolte (id_ruche);
CREATE INDEX ix_deplacement_id_ruche ON deplacement (id_ruche);
CREATE INDEX ix_alerte_id_ruche ON alerte (id_ruche);
CREATE INDEX ix_alerte_id_pris_en_charge_par ON alerte (id_pris_en_charge_par);
CREATE INDEX ix_notification_id_alerte ON notification (id_alerte);
CREATE INDEX ix_notification_id_destinataire ON notification (id_destinataire);
CREATE INDEX ix_appareil_id_utilisateur ON appareil (id_utilisateur);
CREATE INDEX ix_synchronisation_id_appareil ON synchronisation (id_appareil);
CREATE INDEX ix_synchronisation_id_environnement ON synchronisation (id_environnement);
CREATE INDEX ix_conflit_sync_id_synchronisation ON conflit_sync (id_synchronisation);
CREATE INDEX ix_journal_audit_id_utilisateur ON journal_audit (id_utilisateur);
CREATE INDEX ix_deploiement_id_version ON deploiement (id_version);
CREATE INDEX ix_deploiement_id_environnement ON deploiement (id_environnement);
CREATE INDEX ix_incident_id_environnement ON incident (id_environnement);
CREATE INDEX ix_incident_id_traite_par ON incident (id_traite_par);
CREATE INDEX ix_execution_scenario_id_scenario ON execution_scenario (id_scenario);
CREATE INDEX ix_execution_scenario_id_environnement ON execution_scenario (id_environnement);
CREATE INDEX ix_evenement_injecte_id_execution_scenario ON evenement_injecte (id_execution_scenario);
CREATE INDEX ix_site_localisation ON site USING gist (localisation_site);
CREATE INDEX ix_ruche_position ON ruche USING gist (position_reference);
CREATE INDEX ix_mesure_horodatage ON mesure (horodatage_mesure);
CREATE INDEX ix_alerte_ouvertes ON alerte (declenchee_le DESC) WHERE cloturee_le IS NULL;
CREATE INDEX ix_notification_non_lues ON notification (id_destinataire) WHERE lue_le IS NULL;
CREATE INDEX ix_visite_a_faire ON visite (date_prevue) WHERE date_realisation IS NULL AND visite_annulee_le IS NULL;

-- ---------------------------------------------------------------------
-- 1.7 Triggers : règles qu'une contrainte de table ne peut pas exprimer
-- ---------------------------------------------------------------------
-- Héritage XT (totalité) : un apiculteur ou un coordinateur a sa ligne dans la table de son rôle.
-- L'exclusion est assurée par la clé (id_utilisateur, role). Vérifié à la fin de la transaction.
CREATE FUNCTION f_utilisateur_sous_type() RETURNS trigger LANGUAGE plpgsql AS $$
DECLARE ok boolean;
BEGIN
  IF NOT EXISTS (SELECT 1 FROM utilisateur WHERE id_utilisateur = NEW.id_utilisateur) THEN
    RETURN NULL;
  END IF;
  ok := CASE NEW.role
          WHEN 'APICULTEUR'   THEN EXISTS (SELECT 1 FROM apiculteur   WHERE id_utilisateur = NEW.id_utilisateur)
          WHEN 'COORDINATEUR' THEN EXISTS (SELECT 1 FROM coordinateur WHERE id_utilisateur = NEW.id_utilisateur)
          ELSE true
        END;
  IF NOT ok THEN
    RAISE EXCEPTION 'L''utilisateur % (rôle %) n''a pas de ligne dans la table de son rôle', NEW.email, NEW.role
      USING ERRCODE = 'check_violation';
  END IF;
  RETURN NULL;
END $$;
CREATE CONSTRAINT TRIGGER tg_utilisateur_sous_type
  AFTER INSERT OR UPDATE OF role ON utilisateur
  DEFERRABLE INITIALLY DEFERRED
  FOR EACH ROW EXECUTE FUNCTION f_utilisateur_sous_type();

-- Rôles absorbés : une clé qui désigne un gestionnaire ou un administrateur doit pointer vers ce rôle
CREATE FUNCTION f_verifier_role() RETURNS trigger LANGUAGE plpgsql AS $$
DECLARE v uuid;
BEGIN
  v := (to_jsonb(NEW) ->> TG_ARGV[0])::uuid;
  IF v IS NOT NULL AND NOT EXISTS (
       SELECT 1 FROM utilisateur WHERE id_utilisateur = v AND role = TG_ARGV[1]::e_role) THEN
    RAISE EXCEPTION '% doit désigner un utilisateur de rôle %', TG_ARGV[0], TG_ARGV[1]
      USING ERRCODE = 'check_violation';
  END IF;
  RETURN NEW;
END $$;
CREATE TRIGGER tg_alerte_role_gestionnaire BEFORE INSERT OR UPDATE OF id_pris_en_charge_par ON alerte
  FOR EACH ROW EXECUTE FUNCTION f_verifier_role('id_pris_en_charge_par', 'GESTIONNAIRE');
CREATE TRIGGER tg_incident_role_administrateur BEFORE INSERT OR UPDATE OF id_traite_par ON incident
  FOR EACH ROW EXECUTE FUNCTION f_verifier_role('id_traite_par', 'ADMINISTRATEUR');

-- Ouverture de session : compte actif, et MFA obligatoire pour les rôles à privilèges
CREATE FUNCTION f_session_autorisee() RETURNS trigger LANGUAGE plpgsql AS $$
DECLARE u utilisateur;
BEGIN
  IF NEW.session_ouverte_le IS NULL THEN RETURN NEW; END IF;
  SELECT * INTO u FROM utilisateur WHERE id_utilisateur = NEW.id_utilisateur;
  IF u.desactive_le IS NOT NULL THEN
    RAISE EXCEPTION 'Compte désactivé : session refusée' USING ERRCODE = 'check_violation';
  END IF;
  IF u.role <> 'APICULTEUR' AND u.mfa_activee_le IS NULL THEN
    RAISE EXCEPTION 'MFA obligatoire pour le rôle %', u.role USING ERRCODE = 'check_violation';
  END IF;
  RETURN NEW;
END $$;
CREATE TRIGGER tg_appareil_session BEFORE INSERT OR UPDATE OF session_ouverte_le ON appareil
  FOR EACH ROW EXECUTE FUNCTION f_session_autorisee();

-- Version incrémentée à chaque modification (détection des conflits de synchronisation)
CREATE FUNCTION f_incrementer_version() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
  NEW := jsonb_populate_record(NEW, jsonb_build_object(TG_ARGV[0], coalesce((to_jsonb(OLD) ->> TG_ARGV[0])::int, 0) + 1));
  RETURN NEW;
END $$;
CREATE TRIGGER tg_visite_version      BEFORE UPDATE ON visite      FOR EACH ROW EXECUTE FUNCTION f_incrementer_version('version_visite');
CREATE TRIGGER tg_recolte_version     BEFORE UPDATE ON recolte     FOR EACH ROW EXECUTE FUNCTION f_incrementer_version('version_recolte');
CREATE TRIGGER tg_deplacement_version BEFORE UPDATE ON deplacement FOR EACH ROW EXECUTE FUNCTION f_incrementer_version('version_deplacement');

-- ---------------------------------------------------------------------
-- 1.8 Vues : les informations déduites (statuts, liens indirects, calculs)
-- ---------------------------------------------------------------------
-- Ruche : coopérative (via son apiculteur), coordinateur (via son site), transhumance en cours
CREATE VIEW v_ruche AS
SELECT r.id_ruche, r.code_ruche, r.statut_ruche, s.code_site, t.libelle_type_ruche,
       ua.prenom || ' ' || ua.nom AS apiculteur_responsable,
       c.nom_cooperative,
       uc.prenom || ' ' || uc.nom AS coordinateur_site,
       EXISTS (SELECT 1 FROM deplacement d
               WHERE d.id_ruche = r.id_ruche AND d.deplacement_annule_le IS NULL
                 AND d.date_debut_deplacement <= now()
                 AND (d.date_fin_deplacement IS NULL OR d.date_fin_deplacement > now())) AS en_transhumance
FROM ruche r
JOIN site s         ON s.id_site = r.id_site
JOIN type_ruche t   ON t.id_type_ruche = r.id_type_ruche
JOIN apiculteur a   ON a.id_utilisateur = r.id_apiculteur
JOIN utilisateur ua ON ua.id_utilisateur = a.id_utilisateur
JOIN cooperative c  ON c.id_cooperative = a.id_cooperative
LEFT JOIN coordinateur co ON co.id_site = s.id_site
LEFT JOIN utilisateur uc  ON uc.id_utilisateur = co.id_utilisateur;

-- Dernière mesure de chaque ruche
CREATE VIEW v_derniere_mesure AS
SELECT DISTINCT ON (m.id_ruche)
       m.id_ruche, r.code_ruche, m.horodatage_mesure, m.poids_kg, m.temp_interne_c,
       m.humidite_pct, m.score_acoustique, m.batterie_pct
FROM mesure m
JOIN ruche r ON r.id_ruche = m.id_ruche
ORDER BY m.id_ruche, m.horodatage_mesure DESC;

-- Ruches classées par risque pour prioriser les visites (UC-C01)
CREATE VIEW v_ruche_risque AS
SELECT r.id_ruche, r.code_ruche, s.code_site,
       sante.valeur_prediction  AS score_sante,
       risque.valeur_prediction AS risque_essaimage,
       (SELECT count(*) FROM alerte a WHERE a.id_ruche = r.id_ruche AND a.cloturee_le IS NULL) AS alertes_ouvertes
FROM ruche r
JOIN site s ON s.id_site = r.id_site
LEFT JOIN LATERAL (SELECT p.valeur_prediction FROM prediction p
                   WHERE p.id_ruche = r.id_ruche AND p.type_prediction = 'SCORE_SANTE'
                   ORDER BY p.calculee_le DESC LIMIT 1) sante ON true
LEFT JOIN LATERAL (SELECT p.valeur_prediction FROM prediction p
                   WHERE p.id_ruche = r.id_ruche AND p.type_prediction = 'RISQUE_ESSAIMAGE'
                   ORDER BY p.calculee_le DESC LIMIT 1) risque ON true
WHERE r.statut_ruche = 'ACTIVE'
ORDER BY risque.valeur_prediction DESC NULLS LAST, sante.valeur_prediction ASC NULLS LAST;

-- Visite : statut calculé
CREATE VIEW v_visite AS
SELECT v.*, r.code_ruche,
       CASE WHEN v.visite_annulee_le IS NOT NULL THEN 'ANNULEE'
            WHEN v.date_realisation IS NOT NULL THEN 'REALISEE'
            WHEN v.date_prevue IS NOT NULL THEN 'PLANIFIEE'
            ELSE 'DEMANDEE' END AS statut_visite
FROM visite v
JOIN ruche r ON r.id_ruche = v.id_ruche;

-- Récolte : statut et écart à la dernière prédiction de rendement connue à la date de récolte
CREATE VIEW v_recolte AS
SELECT rc.*, r.code_ruche,
       coalesce(rc.decision_recolte::text, 'DECLAREE') AS statut_recolte,
       p.valeur_prediction AS prediction_kg,
       round((rc.quantite_kg - p.valeur_prediction) / nullif(p.valeur_prediction, 0) * 100, 1) AS ecart_pct
FROM recolte rc
JOIN ruche r ON r.id_ruche = rc.id_ruche
LEFT JOIN LATERAL (SELECT pr.valeur_prediction FROM prediction pr
                   WHERE pr.id_ruche = rc.id_ruche AND pr.type_prediction = 'RENDEMENT'
                     AND pr.calculee_le::date <= rc.date_recolte
                   ORDER BY pr.calculee_le DESC LIMIT 1) p ON true;

-- Transhumance : statut calculé
CREATE VIEW v_deplacement AS
SELECT d.*, r.code_ruche,
       CASE WHEN d.deplacement_annule_le IS NOT NULL THEN 'ANNULE'
            WHEN d.date_debut_deplacement > now() THEN 'A_VENIR'
            WHEN d.date_fin_deplacement IS NULL OR d.date_fin_deplacement > now() THEN 'EN_COURS'
            ELSE 'TERMINE' END AS statut_deplacement
FROM deplacement d
JOIN ruche r ON r.id_ruche = d.id_ruche;

-- Alerte : statut calculé
CREATE VIEW v_alerte AS
SELECT a.*, r.code_ruche,
       CASE WHEN a.issue_alerte IS NOT NULL THEN a.issue_alerte::text
            WHEN a.id_pris_en_charge_par IS NOT NULL THEN 'PRISE_EN_CHARGE'
            ELSE 'NOUVELLE' END AS statut_alerte
FROM alerte a
JOIN ruche r ON r.id_ruche = a.id_ruche;

-- Seuil applicable à chaque ruche : seuil du type de ruche sur son site, sinon valeur par défaut
CREATE VIEW v_seuil_applicable AS
SELECT r.id_ruche, r.code_ruche, p.code_parametre, p.unite,
       coalesce(s.valeur_seuil, p.valeur_defaut) AS valeur_seuil,
       (s.id_seuil IS NOT NULL) AS seuil_specifique
FROM ruche r
CROSS JOIN parametre p
LEFT JOIN seuil_alerte s ON s.id_type_ruche = r.id_type_ruche AND s.id_site = r.id_site
                        AND s.id_parametre = p.id_parametre AND s.actif_seuil
WHERE s.id_seuil IS NOT NULL OR p.valeur_defaut IS NOT NULL;

-- Utilisateur : statut du compte, MFA, dernière connexion (déduite des sessions)
CREATE VIEW v_utilisateur AS
SELECT u.id_utilisateur, u.email, u.nom, u.prenom, u.role,
       CASE WHEN u.desactive_le IS NOT NULL THEN 'DESACTIVE'
            WHEN u.bloque_jusqu_a > now() THEN 'BLOQUE'
            ELSE 'ACTIF' END AS statut_compte,
       (u.mfa_activee_le IS NOT NULL) AS mfa_active,
       (SELECT max(a.session_ouverte_le) FROM appareil a WHERE a.id_utilisateur = u.id_utilisateur) AS derniere_connexion
FROM utilisateur u;

-- Passerelle : en ligne si un heartbeat a été reçu depuis moins de 15 minutes (UC-CY01)
CREATE VIEW v_passerelle AS
SELECT p.*, s.code_site,
       (p.statut_passerelle = 'EN_SERVICE' AND p.dernier_heartbeat > now() - interval '15 minutes') AS en_ligne
FROM passerelle p
JOIN site s ON s.id_site = p.id_site;

-- Synchronisation : statut calculé
CREATE VIEW v_synchronisation AS
SELECT y.*,
       CASE WHEN y.erreur_synchro IS NOT NULL THEN 'ECHOUEE'
            WHEN y.fin_synchro IS NULL THEN 'EN_COURS'
            WHEN y.nb_rejetes > 0 THEN 'PARTIELLE'
            ELSE 'REUSSIE' END AS statut_synchro
FROM synchronisation y;

-- Déploiement : statut calculé, et taux de réussite par environnement (objectif > 95 %)
CREATE VIEW v_deploiement AS
SELECT d.*, e.nom_environnement, s.nom_service, v.tag_image,
       coalesce(d.resultat_deploiement::text, 'EN_COURS') AS statut_deploiement
FROM deploiement d
JOIN environnement e ON e.id_environnement = d.id_environnement
JOIN version_image v ON v.id_version = d.id_version
JOIN service s       ON s.id_service = v.id_service;

-- ---------------------------------------------------------------------
-- 1.8 bis Triggers métier : génération automatique des alertes (seuils & GPS)
-- À placer juste après la création des vues (fin de section 1.8)
-- ---------------------------------------------------------------------

-- A. Détection sur les mesures (canicule, chute de poids rapide, déplacement non déclaré)
CREATE OR REPLACE FUNCTION f_verifier_mesure_alerte() RETURNS trigger LANGUAGE plpgsql AS $$
DECLARE
  v_seuil numeric;
  v_poids_prec numeric;
  v_pos_ref geo_point;
  v_rayon integer;
  v_distance float8;
  v_en_transhumance boolean;
BEGIN
  -- 1. Canicule / Température externe maximale (TEMP_EXTERNE_MAX)
  IF NEW.temp_externe_c IS NOT NULL THEN
    SELECT valeur_seuil INTO v_seuil
    FROM v_seuil_applicable
    WHERE id_ruche = NEW.id_ruche AND code_parametre = 'TEMP_EXTERNE_MAX';

    IF v_seuil IS NOT NULL AND NEW.temp_externe_c > v_seuil THEN
      INSERT INTO alerte (type_alerte, source_alerte, gravite_alerte, message_alerte, recommandation, id_ruche)
      SELECT 'CANICULE', 'SEUIL', 'ELEVEE',
             format('Température externe élevée (%s °C > seuil %s °C)', NEW.temp_externe_c, v_seuil),
             'Vérifier l''ombrage et l''abreuvement du rucher',
             NEW.id_ruche
      WHERE NOT EXISTS (
        SELECT 1 FROM alerte
        WHERE id_ruche = NEW.id_ruche AND type_alerte = 'CANICULE' AND cloturee_le IS NULL
      );
    END IF;
  END IF;

  -- 2. Chute de poids brutale en moins de 2 heures (CHUTE_POIDS_2H -> essaimage ou pillage)
  IF NEW.poids_kg IS NOT NULL THEN
    SELECT valeur_seuil INTO v_seuil
    FROM v_seuil_applicable
    WHERE id_ruche = NEW.id_ruche AND code_parametre = 'CHUTE_POIDS_2H';

    SELECT m.poids_kg INTO v_poids_prec
    FROM mesure m
    WHERE m.id_ruche = NEW.id_ruche
      AND m.poids_kg IS NOT NULL
      AND m.horodatage_mesure >= NEW.horodatage_mesure - interval '2 hours'
      AND m.horodatage_mesure < NEW.horodatage_mesure
    ORDER BY m.horodatage_mesure ASC
    LIMIT 1;

    IF v_seuil IS NOT NULL AND v_poids_prec IS NOT NULL AND (v_poids_prec - NEW.poids_kg) >= v_seuil THEN
      INSERT INTO alerte (type_alerte, source_alerte, gravite_alerte, message_alerte, recommandation, id_ruche)
      SELECT 'CHUTE_POIDS', 'SEUIL', 'CRITIQUE',
             format('Chute de poids brutale de %s kg en moins de 2 h (seuil %s kg)', round(v_poids_prec - NEW.poids_kg, 2), v_seuil),
             'Inspecter immédiatement la ruche (suspicion d''essaimage ou de vol)',
             NEW.id_ruche
      WHERE NOT EXISTS (
        SELECT 1 FROM alerte
        WHERE id_ruche = NEW.id_ruche AND type_alerte = 'CHUTE_POIDS' AND cloturee_le IS NULL
      );
    END IF;
  END IF;

  -- 3. Déplacement non déclaré (GPS hors rayon_tolerance sans transhumance active)
  IF NEW.position_mesure IS NOT NULL THEN
    SELECT position_reference, rayon_tolerance INTO v_pos_ref, v_rayon
    FROM ruche WHERE id_ruche = NEW.id_ruche;

    SELECT EXISTS (
      SELECT 1 FROM deplacement d
      WHERE d.id_ruche = NEW.id_ruche
        AND d.deplacement_annule_le IS NULL
        AND d.date_debut_deplacement <= NEW.horodatage_mesure
        AND (d.date_fin_deplacement IS NULL OR d.date_fin_deplacement >= NEW.horodatage_mesure)
    ) INTO v_en_transhumance;

    IF NOT v_en_transhumance AND v_pos_ref IS NOT NULL THEN
      -- Calcul de distance compatible PostGIS (geography) ou type point natif (degrés -> ~111320 m/deg)
      BEGIN
        EXECUTE 'SELECT public.ST_Distance($1::public.geography, $2::public.geography)'
          INTO v_distance USING NEW.position_mesure, v_pos_ref;
      EXCEPTION WHEN OTHERS THEN
        v_distance := (NEW.position_mesure::point <-> v_pos_ref::point) * 111320.0;
      END;

      IF v_distance > v_rayon THEN
        INSERT INTO alerte (type_alerte, source_alerte, gravite_alerte, message_alerte, recommandation, id_ruche)
        SELECT 'DEPLACEMENT_NON_DECLARE', 'SEUIL', 'CRITIQUE',
               format('Ruche déplacée de %s m hors de sa zone de tolérance (%s m) sans transhumance déclarée', round(v_distance::numeric, 0), v_rayon),
               'Vérifier la présence physique de la ruche sur site (risque de vol)',
               NEW.id_ruche
        WHERE NOT EXISTS (
          SELECT 1 FROM alerte
          WHERE id_ruche = NEW.id_ruche AND type_alerte = 'DEPLACEMENT_NON_DECLARE' AND cloturee_le IS NULL
        );
      END IF;
    END IF;
  END IF;

  RETURN NEW;
END $$;

CREATE TRIGGER tg_mesure_detection_alerte
  AFTER INSERT ON mesure
  FOR EACH ROW EXECUTE FUNCTION f_verifier_mesure_alerte();

-- B. Changement de statut critique de la ruche (ex. passage manuel à MORTE)
CREATE OR REPLACE FUNCTION f_verifier_statut_ruche_alerte() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
  IF NEW.statut_ruche = 'MORTE' AND OLD.statut_ruche IS DISTINCT FROM 'MORTE' THEN
    INSERT INTO alerte (type_alerte, source_alerte, gravite_alerte, message_alerte, recommandation, id_ruche)
    SELECT 'COLONIE_MORTE', 'SUPERVISION', 'CRITIQUE',
           format('La ruche %s a été déclarée MORTE', NEW.code_ruche),
           'Planifier la désinfection et la récupération du matériel',
           NEW.id_ruche
    WHERE NOT EXISTS (
      SELECT 1 FROM alerte
      WHERE id_ruche = NEW.id_ruche AND type_alerte = 'COLONIE_MORTE' AND cloturee_le IS NULL
    );
  END IF;
  RETURN NEW;
END $$;

CREATE TRIGGER tg_ruche_statut_alerte
  AFTER UPDATE OF statut_ruche ON ruche
  FOR EACH ROW EXECUTE FUNCTION f_verifier_statut_ruche_alerte();

-- ---------------------------------------------------------------------
-- 1.9 Commentaires : le dictionnaire de données consultable dans la base
-- ---------------------------------------------------------------------
COMMENT ON TABLE pays IS 'Entité PAYS — Référentiel et IoT';
COMMENT ON COLUMN pays.id_pays IS 'Identifiant du pays';
COMMENT ON COLUMN pays.code_iso IS 'Code ISO 3166 (SN, CI, CM)';
COMMENT ON COLUMN pays.nom_pays IS 'Nom du pays';
COMMENT ON COLUMN pays.fuseau_horaire IS 'Fuseau horaire IANA';
COMMENT ON TABLE site IS 'Entité SITE — Référentiel et IoT';
COMMENT ON COLUMN site.id_site IS 'Identifiant du site rucher';
COMMENT ON COLUMN site.code_site IS 'Code métier du site (ex. SN-CASA)';
COMMENT ON COLUMN site.nom_site IS 'Nom du site';
COMMENT ON COLUMN site.region IS 'Région administrative';
COMMENT ON COLUMN site.localisation_site IS 'Coordonnées GPS du site (PostGIS)';
COMMENT ON COLUMN site.altitude_m IS 'Altitude en mètres';
COMMENT ON COLUMN site.profil_climatique IS 'Profil climatique (utilisé par le simulateur)';
COMMENT ON COLUMN site.actif_site IS 'Site en service';
COMMENT ON TABLE cooperative IS 'Entité COOPERATIVE — Référentiel et IoT';
COMMENT ON COLUMN cooperative.id_cooperative IS 'Identifiant de la coopérative';
COMMENT ON COLUMN cooperative.nom_cooperative IS 'Nom de la coopérative';
COMMENT ON COLUMN cooperative.localite IS 'Ville ou village du siège';
COMMENT ON COLUMN cooperative.telephone_cooperative IS 'Téléphone de contact';
COMMENT ON COLUMN cooperative.email_cooperative IS 'E-mail de contact';
COMMENT ON COLUMN cooperative.date_adhesion IS 'Date d''adhésion au programme BeeAfrica';
COMMENT ON COLUMN cooperative.actif_cooperative IS 'Coopérative active';
COMMENT ON TABLE passerelle IS 'Entité PASSERELLE — Référentiel et IoT';
COMMENT ON COLUMN passerelle.id_passerelle IS 'Identifiant de la passerelle';
COMMENT ON COLUMN passerelle.gateway_eui IS 'Identifiant LoRaWAN de la passerelle';
COMMENT ON COLUMN passerelle.nom_passerelle IS 'Nom de la passerelle';
COMMENT ON COLUMN passerelle.statut_passerelle IS 'En service, en panne, retirée (l''état en ligne se déduit du heartbeat)';
COMMENT ON COLUMN passerelle.dernier_heartbeat IS 'Dernier battement de cœur reçu';
COMMENT ON TABLE type_ruche IS 'Entité TYPE_RUCHE — Référentiel et IoT';
COMMENT ON COLUMN type_ruche.id_type_ruche IS 'Identifiant du type de ruche';
COMMENT ON COLUMN type_ruche.libelle_type_ruche IS 'Kényane, Langstroth, Dadant, traditionnelle…';
COMMENT ON TABLE parametre IS 'Entité PARAMETRE — Référentiel et IoT';
COMMENT ON COLUMN parametre.id_parametre IS 'Identifiant de la grandeur surveillée';
COMMENT ON COLUMN parametre.code_parametre IS 'Code (ex. CHUTE_POIDS_2H)';
COMMENT ON COLUMN parametre.libelle_parametre IS 'Libellé affiché';
COMMENT ON COLUMN parametre.unite IS 'Unité (kg, %, °C, h)';
COMMENT ON COLUMN parametre.valeur_defaut IS 'Seuil par défaut si aucun seuil n''est fixé';
COMMENT ON TABLE seuil_alerte IS 'Entité SEUIL_ALERTE — Référentiel et IoT';
COMMENT ON COLUMN seuil_alerte.id_seuil IS 'Identifiant du seuil';
COMMENT ON COLUMN seuil_alerte.valeur_seuil IS 'Valeur de déclenchement pour ce type de ruche sur ce site';
COMMENT ON COLUMN seuil_alerte.actif_seuil IS 'Seuil appliqué';
COMMENT ON TABLE ruche IS 'Entité RUCHE — Référentiel et IoT';
COMMENT ON COLUMN ruche.id_ruche IS 'Identifiant technique de la ruche';
COMMENT ON COLUMN ruche.code_ruche IS 'Identifiant métier, aussi encodé dans le QR code (hive_id)';
COMMENT ON COLUMN ruche.position_reference IS 'Position GPS de référence';
COMMENT ON COLUMN ruche.rayon_tolerance IS 'Rayon toléré avant alerte de déplacement (m)';
COMMENT ON COLUMN ruche.statut_ruche IS 'Active, inactive, morte';
COMMENT ON COLUMN ruche.date_installation_ruche IS 'Date d''installation';
COMMENT ON TABLE capteur IS 'Entité CAPTEUR — Référentiel et IoT';
COMMENT ON COLUMN capteur.id_capteur IS 'Identifiant du capteur';
COMMENT ON COLUMN capteur.dev_eui IS 'Identifiant LoRaWAN du capteur';
COMMENT ON COLUMN capteur.type_capteur IS 'Poids, température, humidité, acoustique, GPS';
COMMENT ON COLUMN capteur.statut_capteur IS 'En service, en panne, retiré';
COMMENT ON COLUMN capteur.date_installation_capteur IS 'Date de pose sur la ruche';
COMMENT ON TABLE mesure IS 'Entité MESURE — Référentiel et IoT';
COMMENT ON COLUMN mesure.id_mesure IS 'Identifiant de la trame';
COMMENT ON COLUMN mesure.horodatage_mesure IS 'Horodatage de la trame';
COMMENT ON COLUMN mesure.compteur_trame IS 'Compteur de trame (détection de rejeu)';
COMMENT ON COLUMN mesure.position_mesure IS 'Position GPS transmise';
COMMENT ON COLUMN mesure.poids_kg IS 'Poids de la ruche (kg)';
COMMENT ON COLUMN mesure.temp_interne_c IS 'Température interne (°C)';
COMMENT ON COLUMN mesure.temp_externe_c IS 'Température externe (°C)';
COMMENT ON COLUMN mesure.humidite_pct IS 'Humidité relative (%)';
COMMENT ON COLUMN mesure.score_acoustique IS 'Score d''activité acoustique (0-1)';
COMMENT ON COLUMN mesure.batterie_pct IS 'Niveau de batterie du boîtier (%)';
COMMENT ON TABLE prediction IS 'Entité PREDICTION — Référentiel et IoT';
COMMENT ON COLUMN prediction.id_prediction IS 'Identifiant de la prédiction';
COMMENT ON COLUMN prediction.type_prediction IS 'Risque d''essaimage, score de santé, rendement';
COMMENT ON COLUMN prediction.valeur_prediction IS 'Valeur prédite';
COMMENT ON COLUMN prediction.confiance IS 'Niveau de confiance (0-1)';
COMMENT ON COLUMN prediction.version_modele IS 'Version du modèle ML';
COMMENT ON COLUMN prediction.calculee_le IS 'Date du calcul';
COMMENT ON TABLE visite IS 'Entité VISITE — Activité terrain (synchronisée hors ligne)';
COMMENT ON COLUMN visite.id_visite IS 'Identifiant (généré sur le mobile si spontanée)';
COMMENT ON COLUMN visite.origine_visite IS 'Spontanée, demandée par l''apiculteur, planifiée, suite à une alerte';
COMMENT ON COLUMN visite.date_prevue IS 'Date prévue (vide pour une visite spontanée)';
COMMENT ON COLUMN visite.priorite_visite IS 'Basse, normale, haute, urgente';
COMMENT ON COLUMN visite.motif_visite IS 'Motif de la visite';
COMMENT ON COLUMN visite.date_realisation IS 'Date et heure de l''inspection réalisée';
COMMENT ON COLUMN visite.etat_general IS 'État visuel de la colonie';
COMMENT ON COLUMN visite.reine_presente IS 'Oui, non, incertain';
COMMENT ON COLUMN visite.comportement IS 'Calme, nerveux, agressif, apathique';
COMMENT ON COLUMN visite.reserves_miel IS 'Niveau des réserves';
COMMENT ON COLUMN visite.observations IS 'Observations libres';
COMMENT ON COLUMN visite.anomalie_signalee IS 'Anomalie à remonter au coordinateur';
COMMENT ON COLUMN visite.visite_annulee_le IS 'Date d''annulation';
COMMENT ON COLUMN visite.version_visite IS 'Version pour la détection de conflit';
COMMENT ON TABLE photo_visite IS 'Entité PHOTO_VISITE — Activité terrain (synchronisée hors ligne)';
COMMENT ON COLUMN photo_visite.id_photo IS 'Identifiant de la photo';
COMMENT ON COLUMN photo_visite.cle_stockage IS 'Clé de l''objet dans le stockage';
COMMENT ON COLUMN photo_visite.taille_octets IS 'Taille du fichier';
COMMENT ON COLUMN photo_visite.prise_le IS 'Date de prise de vue';
COMMENT ON COLUMN photo_visite.televersee_le IS 'Date de réception par le serveur (vide = en attente)';
COMMENT ON TABLE recolte IS 'Entité RECOLTE — Activité terrain (synchronisée hors ligne)';
COMMENT ON COLUMN recolte.id_recolte IS 'Identifiant (généré sur le mobile)';
COMMENT ON COLUMN recolte.date_recolte IS 'Date de récolte';
COMMENT ON COLUMN recolte.quantite_kg IS 'Quantité de miel déclarée (kg)';
COMMENT ON COLUMN recolte.decision_recolte IS 'Validée, écart à investiguer, rejetée (vide = en attente)';
COMMENT ON COLUMN recolte.date_decision IS 'Date de la décision du coordinateur';
COMMENT ON COLUMN recolte.commentaire_decision IS 'Commentaire du coordinateur';
COMMENT ON COLUMN recolte.version_recolte IS 'Version pour la détection de conflit';
COMMENT ON TABLE deplacement IS 'Entité DEPLACEMENT — Activité terrain (synchronisée hors ligne)';
COMMENT ON COLUMN deplacement.id_deplacement IS 'Identifiant de la transhumance';
COMMENT ON COLUMN deplacement.date_debut_deplacement IS 'Début du déplacement';
COMMENT ON COLUMN deplacement.date_fin_deplacement IS 'Retour prévu ou effectif';
COMMENT ON COLUMN deplacement.position_destination IS 'Position de destination';
COMMENT ON COLUMN deplacement.deplacement_annule_le IS 'Date d''annulation';
COMMENT ON COLUMN deplacement.version_deplacement IS 'Version pour la détection de conflit';
COMMENT ON TABLE alerte IS 'Entité ALERTE — Alertes et notifications';
COMMENT ON COLUMN alerte.id_alerte IS 'Identifiant de l''alerte';
COMMENT ON COLUMN alerte.type_alerte IS 'Essaimage, affaiblissement, vol, capteur silencieux…';
COMMENT ON COLUMN alerte.source_alerte IS 'Modèle IA, dépassement de seuil, supervision';
COMMENT ON COLUMN alerte.gravite_alerte IS 'Info, moyenne, élevée, critique';
COMMENT ON COLUMN alerte.niveau_confiance IS 'Confiance de la détection (0-1)';
COMMENT ON COLUMN alerte.message_alerte IS 'Message affiché';
COMMENT ON COLUMN alerte.recommandation IS 'Action recommandée';
COMMENT ON COLUMN alerte.declenchee_le IS 'Date de déclenchement';
COMMENT ON COLUMN alerte.prise_en_charge_le IS 'Date de prise en charge';
COMMENT ON COLUMN alerte.cloturee_le IS 'Date de clôture';
COMMENT ON COLUMN alerte.issue_alerte IS 'Traitée ou ignorée (vide = ouverte)';
COMMENT ON COLUMN alerte.commentaire_cloture IS 'Ce qui a été fait';
COMMENT ON TABLE notification IS 'Entité NOTIFICATION — Alertes et notifications';
COMMENT ON COLUMN notification.id_notification IS 'Identifiant';
COMMENT ON COLUMN notification.canal IS 'Push, e-mail, in-app';
COMMENT ON COLUMN notification.titre_notification IS 'Titre (tel qu''envoyé)';
COMMENT ON COLUMN notification.message_notification IS 'Corps du message (tel qu''envoyé)';
COMMENT ON COLUMN notification.lien_profond IS 'Écran de l''app à ouvrir (deep link)';
COMMENT ON COLUMN notification.emise_le IS 'Date de création';
COMMENT ON COLUMN notification.envoyee_le IS 'Date d''envoi';
COMMENT ON COLUMN notification.erreur_envoi IS 'Erreur d''envoi éventuelle';
COMMENT ON COLUMN notification.lue_le IS 'Date de lecture';
COMMENT ON TABLE utilisateur IS 'Entité UTILISATEUR — Utilisateurs, appareils et synchronisation';
COMMENT ON COLUMN utilisateur.id_utilisateur IS 'Identifiant';
COMMENT ON COLUMN utilisateur.email IS 'Identifiant de connexion';
COMMENT ON COLUMN utilisateur.telephone IS 'Téléphone';
COMMENT ON COLUMN utilisateur.mot_de_passe_hash IS 'Empreinte du mot de passe (Argon2)';
COMMENT ON COLUMN utilisateur.nom IS 'Nom';
COMMENT ON COLUMN utilisateur.prenom IS 'Prénom';
COMMENT ON COLUMN utilisateur.langue IS 'Langue de l''interface';
COMMENT ON COLUMN utilisateur.mfa_secret_chiffre IS 'Secret TOTP chiffré';
COMMENT ON COLUMN utilisateur.mfa_activee_le IS 'Activation du MFA (vide = non activé)';
COMMENT ON COLUMN utilisateur.tentatives_echouees IS 'Échecs de connexion consécutifs';
COMMENT ON COLUMN utilisateur.bloque_jusqu_a IS 'Fin du blocage après 5 échecs';
COMMENT ON COLUMN utilisateur.consentement_le IS 'Date du consentement RGPD';
COMMENT ON COLUMN utilisateur.compte_cree_le IS 'Création du compte';
COMMENT ON COLUMN utilisateur.desactive_le IS 'Désactivation du compte (vide = actif)';
COMMENT ON TABLE apiculteur IS 'Sous-type de UTILISATEUR (rôle APICULTEUR)';
COMMENT ON COLUMN apiculteur.genre IS 'Femme, homme, non précisé (indicateur d''impact)';
COMMENT ON COLUMN apiculteur.date_entree_cooperative IS 'Date d''entrée dans sa coopérative';
COMMENT ON TABLE coordinateur IS 'Sous-type de UTILISATEUR (rôle COORDINATEUR)';
COMMENT ON TABLE appareil IS 'Entité APPAREIL — Utilisateurs, appareils et synchronisation';
COMMENT ON COLUMN appareil.id_appareil IS 'Identifiant du téléphone ou du navigateur';
COMMENT ON COLUMN appareil.plateforme IS 'Android, iOS, web';
COMMENT ON COLUMN appareil.version_app IS 'Version de l''application installée';
COMMENT ON COLUMN appareil.jeton_push IS 'Jeton Firebase Cloud Messaging';
COMMENT ON COLUMN appareil.enregistre_le IS 'Première connexion depuis cet appareil';
COMMENT ON COLUMN appareil.refresh_token_hash IS 'Empreinte du jeton de session en cours';
COMMENT ON COLUMN appareil.session_ouverte_le IS 'Ouverture de la session en cours';
COMMENT ON COLUMN appareil.session_expire_le IS 'Expiration (longue pour le hors-ligne)';
COMMENT ON COLUMN appareil.session_revoquee_le IS 'Révocation de la session';
COMMENT ON TABLE synchronisation IS 'Entité SYNCHRONISATION — Utilisateurs, appareils et synchronisation';
COMMENT ON COLUMN synchronisation.id_synchronisation IS 'Identifiant du lot synchronisé';
COMMENT ON COLUMN synchronisation.debut_synchro IS 'Début de la synchronisation';
COMMENT ON COLUMN synchronisation.fin_synchro IS 'Fin (vide = en cours)';
COMMENT ON COLUMN synchronisation.nb_recus IS 'Éléments reçus';
COMMENT ON COLUMN synchronisation.nb_rejetes IS 'Éléments rejetés';
COMMENT ON COLUMN synchronisation.erreur_synchro IS 'Erreur bloquante éventuelle';
COMMENT ON TABLE conflit_sync IS 'Entité CONFLIT_SYNC — Utilisateurs, appareils et synchronisation';
COMMENT ON COLUMN conflit_sync.id_conflit IS 'Identifiant';
COMMENT ON COLUMN conflit_sync.type_objet_conflit IS 'Type d''objet en conflit (VISITE, RECOLTE, DEPLACEMENT)';
COMMENT ON COLUMN conflit_sync.id_objet_conflit IS 'Identifiant de l''objet en conflit';
COMMENT ON COLUMN conflit_sync.version_client IS 'Version envoyée par le mobile';
COMMENT ON COLUMN conflit_sync.version_serveur IS 'Version présente sur le serveur';
COMMENT ON COLUMN conflit_sync.detecte_le IS 'Détection';
COMMENT ON COLUMN conflit_sync.resolution IS 'Client gagne, serveur gagne, fusion manuelle';
COMMENT ON COLUMN conflit_sync.resolu_le IS 'Résolution';
COMMENT ON TABLE journal_audit IS 'Entité JOURNAL_AUDIT — Utilisateurs, appareils et synchronisation';
COMMENT ON COLUMN journal_audit.id_journal IS 'Identifiant';
COMMENT ON COLUMN journal_audit.action IS 'Action réalisée (création, validation, planification…)';
COMMENT ON COLUMN journal_audit.type_objet_audit IS 'Type d''objet concerné';
COMMENT ON COLUMN journal_audit.id_objet_audit IS 'Identifiant de l''objet concerné';
COMMENT ON COLUMN journal_audit.details_audit IS 'Valeurs avant / après';
COMMENT ON COLUMN journal_audit.adresse_ip IS 'Adresse IP de l''appel';
COMMENT ON COLUMN journal_audit.horodatage_audit IS 'Horodatage';
COMMENT ON TABLE environnement IS 'Entité ENVIRONNEMENT — Exploitation DevOps';
COMMENT ON COLUMN environnement.id_environnement IS 'Identifiant';
COMMENT ON COLUMN environnement.nom_environnement IS 'Nom (central, site-sn-casa…)';
COMMENT ON COLUMN environnement.type_environnement IS 'Central, site edge, démo, local';
COMMENT ON COLUMN environnement.url_supervision IS 'Tableau Grafana de l''environnement';
COMMENT ON TABLE service IS 'Entité SERVICE — Exploitation DevOps';
COMMENT ON COLUMN service.id_service IS 'Identifiant';
COMMENT ON COLUMN service.nom_service IS 'api, sync-worker, simulateur…';
COMMENT ON COLUMN service.type_service IS 'API, synchronisation, simulateur, cache edge';
COMMENT ON COLUMN service.depot_git IS 'Dépôt de code source';
COMMENT ON TABLE version_image IS 'Entité VERSION_IMAGE — Exploitation DevOps';
COMMENT ON COLUMN version_image.id_version IS 'Identifiant';
COMMENT ON COLUMN version_image.tag_image IS 'Tag de l''image Docker (semver)';
COMMENT ON COLUMN version_image.digest_image IS 'Empreinte sha256 dans le registre';
COMMENT ON COLUMN version_image.commit_sha IS 'Commit construit';
COMMENT ON COLUMN version_image.url_execution_ci IS 'Lien vers le run CI/CD (tests et scan Snyk)';
COMMENT ON COLUMN version_image.construite_le IS 'Date de construction';
COMMENT ON TABLE deploiement IS 'Entité DEPLOIEMENT — Exploitation DevOps';
COMMENT ON COLUMN deploiement.id_deploiement IS 'Identifiant';
COMMENT ON COLUMN deploiement.declencheur_deploiement IS 'Automatique (pipeline) ou manuel';
COMMENT ON COLUMN deploiement.debut_deploiement IS 'Début';
COMMENT ON COLUMN deploiement.fin_deploiement IS 'Fin (vide = en cours)';
COMMENT ON COLUMN deploiement.resultat_deploiement IS 'Réussi, échoué, annulé';
COMMENT ON COLUMN deploiement.motif_echec IS 'Cause en cas d''échec';
COMMENT ON TABLE incident IS 'Entité INCIDENT — Exploitation DevOps';
COMMENT ON COLUMN incident.id_incident IS 'Identifiant';
COMMENT ON COLUMN incident.type_incident IS 'Déploiement échoué, passerelle hors ligne, file saturée…';
COMMENT ON COLUMN incident.gravite_incident IS 'Info, moyenne, élevée, critique';
COMMENT ON COLUMN incident.composant_concerne IS 'Composant touché (api, passerelle GW-…, VPN, file MQTT)';
COMMENT ON COLUMN incident.description_incident IS 'Description';
COMMENT ON COLUMN incident.ouvert_le IS 'Ouverture';
COMMENT ON COLUMN incident.cloture_le IS 'Clôture (vide = ouvert)';
COMMENT ON COLUMN incident.action_corrective IS 'Correction appliquée';
COMMENT ON TABLE scenario IS 'Entité SCENARIO — Exploitation DevOps';
COMMENT ON COLUMN scenario.id_scenario IS 'Identifiant';
COMMENT ON COLUMN scenario.nom_scenario IS 'Nom (ex. essaimage_ruche_014)';
COMMENT ON COLUMN scenario.type_scenario IS 'Essaimage, mortalité, vol, brouillage…';
COMMENT ON COLUMN scenario.code_cible IS 'Code de la ruche ou de la passerelle visée (pas de lien vers la production)';
COMMENT ON COLUMN scenario.fichier_definition IS 'Fichier YAML de la timeline dans Git';
COMMENT ON TABLE execution_scenario IS 'Entité EXECUTION_SCENARIO — Exploitation DevOps';
COMMENT ON COLUMN execution_scenario.id_execution_scenario IS 'Identifiant';
COMMENT ON COLUMN execution_scenario.debut_exec_scenario IS 'Début réel';
COMMENT ON COLUMN execution_scenario.fin_exec_scenario IS 'Fin (vide = en cours)';
COMMENT ON COLUMN execution_scenario.facteur_acceleration IS 'Ex. 60 : 1 min réelle = 1 h simulée';
COMMENT ON COLUMN execution_scenario.mode_execution IS 'Local (Docker) ou central (Proxmox)';
COMMENT ON COLUMN execution_scenario.interrompue IS 'Arrêtée avant la fin';
COMMENT ON TABLE evenement_injecte IS 'Entité EVENEMENT_INJECTE — Exploitation DevOps';
COMMENT ON COLUMN evenement_injecte.id_evenement IS 'Identifiant';
COMMENT ON COLUMN evenement_injecte.type_evenement IS 'Chute de poids, coupure passerelle…';
COMMENT ON COLUMN evenement_injecte.instant_simule IS 'Instant dans le temps simulé (vérité terrain)';
COMMENT ON COLUMN evenement_injecte.instant_reel IS 'Instant réel d''injection';
COMMENT ON COLUMN evenement_injecte.valeur_injectee IS 'Amplitude injectée';
COMMENT ON COLUMN utilisateur.role IS 'Rôle RBAC : discriminant de l''héritage XT (gestionnaires et administrateurs n''ont pas de table propre)';
COMMENT ON COLUMN site.id_pays IS 'Clé étrangère vers PAYS (association Appartenir)';
COMMENT ON COLUMN passerelle.id_site IS 'Clé étrangère vers SITE (association Couvrir)';
COMMENT ON COLUMN ruche.id_site IS 'Clé étrangère vers SITE (association Implanter)';
COMMENT ON COLUMN ruche.id_type_ruche IS 'Clé étrangère vers TYPE_RUCHE (association Typer)';
COMMENT ON COLUMN ruche.id_apiculteur IS 'Clé étrangère vers APICULTEUR (association Gérer)';
COMMENT ON COLUMN apiculteur.id_cooperative IS 'Clé étrangère vers COOPERATIVE (association Adhérer)';
COMMENT ON COLUMN capteur.id_ruche IS 'Clé étrangère vers RUCHE (association Équiper)';
COMMENT ON COLUMN mesure.id_ruche IS 'Clé étrangère vers RUCHE (association Produire)';
COMMENT ON COLUMN prediction.id_ruche IS 'Clé étrangère vers RUCHE (association Prédire)';
COMMENT ON COLUMN seuil_alerte.id_type_ruche IS 'Clé étrangère vers TYPE_RUCHE (association Régler)';
COMMENT ON COLUMN seuil_alerte.id_site IS 'Clé étrangère vers SITE (association Adapter)';
COMMENT ON COLUMN seuil_alerte.id_parametre IS 'Clé étrangère vers PARAMETRE (association Mesurer)';
COMMENT ON COLUMN visite.id_ruche IS 'Clé étrangère vers RUCHE (association Cibler)';
COMMENT ON COLUMN photo_visite.id_visite IS 'Clé étrangère vers VISITE (association Illustrer)';
COMMENT ON COLUMN recolte.id_ruche IS 'Clé étrangère vers RUCHE (association Récolter)';
COMMENT ON COLUMN deplacement.id_ruche IS 'Clé étrangère vers RUCHE (association Déplacer)';
COMMENT ON COLUMN alerte.id_ruche IS 'Clé étrangère vers RUCHE (association Concerner)';
COMMENT ON COLUMN alerte.id_pris_en_charge_par IS 'Clé étrangère vers GESTIONNAIRE (association Prendre en charge)';
COMMENT ON COLUMN notification.id_alerte IS 'Clé étrangère vers ALERTE (association Générer)';
COMMENT ON COLUMN notification.id_destinataire IS 'Clé étrangère vers UTILISATEUR (association Recevoir)';
COMMENT ON COLUMN coordinateur.id_site IS 'Clé étrangère vers SITE (association Coordonner)';
COMMENT ON COLUMN appareil.id_utilisateur IS 'Clé étrangère vers UTILISATEUR (association Utiliser)';
COMMENT ON COLUMN synchronisation.id_appareil IS 'Clé étrangère vers APPAREIL (association Envoyer)';
COMMENT ON COLUMN synchronisation.id_environnement IS 'Clé étrangère vers ENVIRONNEMENT (association Remonter)';
COMMENT ON COLUMN conflit_sync.id_synchronisation IS 'Clé étrangère vers SYNCHRONISATION (association Détecter)';
COMMENT ON COLUMN journal_audit.id_utilisateur IS 'Clé étrangère vers UTILISATEUR (association Tracer)';
COMMENT ON COLUMN environnement.id_site IS 'Clé étrangère vers SITE (association Correspondre)';
COMMENT ON COLUMN version_image.id_service IS 'Clé étrangère vers SERVICE (association Publier)';
COMMENT ON COLUMN deploiement.id_version IS 'Clé étrangère vers VERSION_IMAGE (association Déployer)';
COMMENT ON COLUMN deploiement.id_environnement IS 'Clé étrangère vers ENVIRONNEMENT (association Accueillir)';
COMMENT ON COLUMN incident.id_environnement IS 'Clé étrangère vers ENVIRONNEMENT (association Survenir)';
COMMENT ON COLUMN incident.id_traite_par IS 'Clé étrangère vers ADMINISTRATEUR (association Traiter)';
COMMENT ON COLUMN execution_scenario.id_scenario IS 'Clé étrangère vers SCENARIO (association Instancier)';
COMMENT ON COLUMN execution_scenario.id_environnement IS 'Clé étrangère vers ENVIRONNEMENT (association Jouer)';
COMMENT ON COLUMN evenement_injecte.id_execution_scenario IS 'Clé étrangère vers EXECUTION_SCENARIO (association Injecter)';

