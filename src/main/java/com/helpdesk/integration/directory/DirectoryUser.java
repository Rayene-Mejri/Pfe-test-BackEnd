package com.helpdesk.integration.directory;

import java.util.List;

/** Compte lu dans Active Directory. {@code objectGuid} alimentera {@code users.external_id}. */
public record DirectoryUser(String objectGuid, String firstName, String lastName, String email,
                            String department, String phone, boolean enabled, List<String> groups) {
}
