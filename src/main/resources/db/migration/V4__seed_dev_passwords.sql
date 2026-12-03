SET search_path TO queenbee, public;

-- Remplacement des empreintes factices Argon2id du jeu d'essai par un hash BCrypt (coût 12) pour le mot de passe dev QueenBee2026!
UPDATE queenbee.utilisateur
SET mot_de_passe_hash = '$2a$12$3WnOqmVRSiaYIsVrakRVc.efNx17J/kcAGrDEaGPpv7tFD7fBl.ai'
WHERE mot_de_passe_hash LIKE '$argon2id$%exemple%';
