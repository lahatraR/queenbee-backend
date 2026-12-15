SET search_path TO queenbee, public;

-- Une alerte peut être prise en charge par un coordinateur (sur son site, contrôlé
-- par l'API), un gestionnaire ou un administrateur (CDC 3.2, UC-CY04).
-- V1 n'autorisait que le gestionnaire.

-- Variante de f_verifier_role acceptant plusieurs rôles :
-- TG_ARGV[0] = colonne, TG_ARGV[1..n] = rôles autorisés.
CREATE FUNCTION f_verifier_roles() RETURNS trigger LANGUAGE plpgsql AS $$
DECLARE
  v uuid;
  roles_autorises e_role[];
BEGIN
  v := (to_jsonb(NEW) ->> TG_ARGV[0])::uuid;
  IF v IS NULL THEN
    RETURN NEW;
  END IF;
  roles_autorises := TG_ARGV[1:TG_NARGS - 1]::e_role[];
  IF NOT EXISTS (
       SELECT 1 FROM utilisateur WHERE id_utilisateur = v AND role = ANY (roles_autorises)) THEN
    RAISE EXCEPTION '% doit désigner un utilisateur de rôle %', TG_ARGV[0], array_to_string(roles_autorises, ', ')
      USING ERRCODE = 'check_violation';
  END IF;
  RETURN NEW;
END $$;

DROP TRIGGER tg_alerte_role_gestionnaire ON alerte;

CREATE TRIGGER tg_alerte_role_responsable BEFORE INSERT OR UPDATE OF id_pris_en_charge_par ON alerte
  FOR EACH ROW EXECUTE FUNCTION f_verifier_roles('id_pris_en_charge_par', 'COORDINATEUR', 'GESTIONNAIRE', 'ADMINISTRATEUR');
