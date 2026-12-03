SET search_path TO queenbee, public;

CREATE TABLE IF NOT EXISTS rapport_impact (
    id_rapport       uuid         NOT NULL DEFAULT gen_random_uuid(),
    titre            varchar(200) NOT NULL,
    type_rapport     varchar(50)  NOT NULL DEFAULT 'IMPACTS_COOPERATIVE',
    periode_debut    date         NOT NULL,
    periode_fin      date         NOT NULL,
    donnees_resume   jsonb,
    cle_stockage     varchar(255),
    statut           varchar(30)  NOT NULL DEFAULT 'GENERE',
    genere_le        timestamptz  NOT NULL DEFAULT now(),
    envoye_le        timestamptz,
    id_site          uuid,
    id_cooperative   uuid,
    id_auteur        uuid         NOT NULL,
    CONSTRAINT pk_rapport_impact PRIMARY KEY (id_rapport),
    CONSTRAINT ck_rapport_periode CHECK (periode_fin >= periode_debut),
    CONSTRAINT fk_rapport_site FOREIGN KEY (id_site) REFERENCES site (id_site) ON DELETE SET NULL,
    CONSTRAINT fk_rapport_cooperative FOREIGN KEY (id_cooperative) REFERENCES cooperative (id_cooperative) ON DELETE SET NULL,
    CONSTRAINT fk_rapport_auteur FOREIGN KEY (id_auteur) REFERENCES utilisateur (id_utilisateur) ON DELETE RESTRICT
);

CREATE INDEX IF NOT EXISTS ix_rapport_impact_auteur ON rapport_impact (id_auteur, genere_le DESC);
CREATE INDEX IF NOT EXISTS ix_rapport_impact_site ON rapport_impact (id_site) WHERE id_site IS NOT NULL;
