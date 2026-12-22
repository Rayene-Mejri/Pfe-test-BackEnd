package com.helpdesk.dto.agent;

import java.time.Instant;
import java.util.List;

/** Détail technique d'un poste. Enregistré tel quel en JSON : ajouter un champ ne demande pas de migration. */
public record AgentDetails(String agentVersion, String lastUser, String domain, String osVersion, String architecture,
                           Instant osInstalledAt, Instant lastBootAt, String biosVersion, String motherboard,
                           Long memoryBytes, List<Processor> processors, List<MemoryModule> memoryModules,
                           List<String> graphics, List<String> monitors, List<Disk> disks, List<Volume> volumes,
                           List<NetworkAdapter> networkAdapters, List<String> printers, List<String> antivirus,
                           List<Software> software, List<String> updates) {

    public AgentDetails {
        processors = orEmpty(processors);
        memoryModules = orEmpty(memoryModules);
        graphics = orEmpty(graphics);
        monitors = orEmpty(monitors);
        disks = orEmpty(disks);
        volumes = orEmpty(volumes);
        networkAdapters = orEmpty(networkAdapters);
        printers = orEmpty(printers);
        antivirus = orEmpty(antivirus);
        software = orEmpty(software);
        updates = orEmpty(updates);
    }

    public record Processor(String name, Integer cores, Integer threads, Integer maxMhz) {
    }

    public record MemoryModule(String slot, String manufacturer, Long capacityBytes, Integer speedMhz) {
    }

    public record Disk(String model, String type, String serialNumber, Long sizeBytes) {
    }

    public record Volume(String name, String label, String fileSystem, Long sizeBytes, Long freeBytes) {
    }

    public record NetworkAdapter(String name, String description, String macAddress, List<String> ipAddresses,
                                 List<String> gateways, List<String> dnsServers) {

        public NetworkAdapter {
            ipAddresses = orEmpty(ipAddresses);
            gateways = orEmpty(gateways);
            dnsServers = orEmpty(dnsServers);
        }
    }

    public record Software(String name, String version, String publisher, String installedOn) {
    }

    private static <T> List<T> orEmpty(List<T> list) {
        return list == null ? List.of() : list;
    }
}
