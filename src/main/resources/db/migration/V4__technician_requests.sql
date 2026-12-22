-- Inscription libre : l'accès technicien demandé attend la validation d'un administrateur.
ALTER TABLE users ADD COLUMN technician_requested BOOLEAN NOT NULL DEFAULT FALSE;
