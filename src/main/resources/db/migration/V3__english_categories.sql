-- Catégories initiales en anglais. Celles qu'un administrateur a déjà renommées ne sont pas touchées.
UPDATE categories c SET name = t.new_name, description = t.new_description
FROM (VALUES
    ('Matériel',         'Hardware',            'Workstation, monitor, peripheral'),
    ('Logiciel',         'Software',            'Installation, licence, application fault'),
    ('Réseau',           'Network',             'Connection, Wi-Fi, VPN'),
    ('Accès et comptes', 'Access and accounts', 'Password, permissions, account creation'),
    ('Messagerie',       'Email',               'Mailbox, calendar, distribution lists'),
    ('Impression',       'Printing',            'Printers and scanners'),
    ('Autre',            'Other',               'Request outside the other categories')
) AS t (old_name, new_name, new_description)
WHERE c.name = t.old_name
  AND NOT EXISTS (SELECT 1 FROM categories e WHERE LOWER(e.name) = LOWER(t.new_name));
