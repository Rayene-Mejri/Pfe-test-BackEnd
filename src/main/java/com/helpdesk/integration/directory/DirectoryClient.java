package com.helpdesk.integration.directory;

import java.util.List;

/** Point d'extension, pas encore implémenté : lecture des comptes de l'annuaire en vue de leur synchronisation. */
public interface DirectoryClient {

    List<DirectoryUser> fetchUsers();
}
