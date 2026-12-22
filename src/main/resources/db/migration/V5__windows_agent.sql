-- Détail technique remonté par l'agent Windows : une ligne par poste, remplacée à chaque rapport.
CREATE TABLE equipment_details (
    equipment_id BIGINT PRIMARY KEY REFERENCES equipment (id) ON DELETE CASCADE,
    details      JSONB NOT NULL
);

-- Une modification faite par l'agent n'a pas d'auteur humain.
ALTER TABLE equipment_history ALTER COLUMN actor_id DROP NOT NULL;
