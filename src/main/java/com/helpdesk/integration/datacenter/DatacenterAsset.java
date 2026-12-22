package com.helpdesk.integration.datacenter;

/** Équipement rattaché à une baie. {@code rackUnit} : position la plus basse occupée, {@code heightUnits} : hauteur en U. */
public record DatacenterAsset(String externalId, String serialNumber, String hostname, String rackName,
                              int rackUnit, int heightUnits) {
}
