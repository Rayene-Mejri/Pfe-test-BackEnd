using System;
using System.Collections.Generic;
using System.Globalization;
using System.Linq;
using System.Management;
using System.Net.NetworkInformation;
using System.Net.Sockets;
using System.Reflection;
using Microsoft.Win32;

namespace HelpDesk.Agent
{
    /// <summary>
    /// Collecte l'inventaire du poste. Ne lit aucun document, mot de passe, historique de navigation ni clé de licence.
    /// Une rubrique illisible est signalée puis laissée vide : elle n'empêche pas l'envoi du reste.
    /// </summary>
    internal sealed class Collector
    {
        private const string CurrentVersion = @"SOFTWARE\Microsoft\Windows NT\CurrentVersion";
        private const string Uninstall = @"SOFTWARE\Microsoft\Windows\CurrentVersion\Uninstall";
        private const string Uninstall32 = @"SOFTWARE\WOW6432Node\Microsoft\Windows\CurrentVersion\Uninstall";

        private readonly Action<string> log;

        public Collector(Action<string> log)
        {
            this.log = log;
        }

        public Dictionary<string, object> Collect()
        {
            ManagementBaseObject computer = Wmi.First("SELECT * FROM Win32_ComputerSystem");
            ManagementBaseObject product = Wmi.First("SELECT * FROM Win32_ComputerSystemProduct");
            ManagementBaseObject board = Wmi.First("SELECT * FROM Win32_BaseBoard");
            ManagementBaseObject bios = Wmi.First("SELECT * FROM Win32_BIOS");
            ManagementBaseObject os = Wmi.First("SELECT * FROM Win32_OperatingSystem");

            string machineId = MachineId(product);
            var adapters = Section("network", NetworkAdapters);

            var details = new Dictionary<string, object>
            {
                { "agentVersion", Assembly.GetExecutingAssembly().GetName().Version.ToString(3) },
                { "lastUser", Wmi.Text(computer, "UserName") },
                { "domain", Wmi.Text(computer, "Domain") },
                { "osVersion", OsVersion(os) },
                { "architecture", Wmi.Text(os, "OSArchitecture") },
                { "osInstalledAt", Wmi.Date(os, "InstallDate") },
                { "lastBootAt", Wmi.Date(os, "LastBootUpTime") },
                { "biosVersion", Wmi.Text(bios, "SMBIOSBIOSVersion") },
                { "motherboard", Join(Wmi.Text(board, "Manufacturer"), Wmi.Text(board, "Product")) },
                { "memoryBytes", Wmi.Number(computer, "TotalPhysicalMemory") },
                { "processors", Section("processors", Processors) },
                { "memoryModules", Section("memory", MemoryModules) },
                { "graphics", Section("graphics", () => Names("Win32_VideoController")) },
                { "monitors", Section("monitors", Monitors) },
                { "disks", Section("disks", Disks) },
                { "volumes", Section("volumes", Volumes) },
                { "networkAdapters", adapters },
                { "printers", Section("printers", () => Names("Win32_Printer")) },
                { "antivirus", Section("antivirus", Antivirus) },
                { "software", Section("software", Software) },
                { "updates", Section("updates", Updates) }
            };

            // Un PC assemblé n'a souvent que sa carte mère pour l'identifier.
            return new Dictionary<string, object>
            {
                { "machineId", machineId },
                { "type", EquipmentType(computer, os) },
                { "brand", Limit(Wmi.Text(computer, "Manufacturer") ?? Wmi.Text(board, "Manufacturer") ?? "Unknown", 80) },
                { "model", Limit(Wmi.Text(computer, "Model") ?? Wmi.Text(board, "Product") ?? "Unknown", 120) },
                { "serialNumber", Limit(Wmi.Text(bios, "SerialNumber") ?? Wmi.Text(board, "SerialNumber") ?? "NOSERIAL-" + machineId, 100) },
                { "hostname", Environment.MachineName },
                { "ipAddress", MainAddress(adapters) },
                { "operatingSystem", Limit(Wmi.Text(os, "Caption"), 120) },
                { "details", details }
            };
        }

        /// <summary>UUID de la carte mère (il survit à une réinstallation), sinon identifiant de Windows.</summary>
        private static string MachineId(ManagementBaseObject product)
        {
            string uuid = Wmi.Text(product, "UUID");
            if (uuid != null)
            {
                string digits = uuid.Replace("-", "").ToUpperInvariant();
                // Valeurs recopiées par certains fabricants sur toutes leurs cartes.
                bool generic = digits.Distinct().Count() <= 2 || digits.StartsWith("0300020004000500");
                if (!generic) return "UUID-" + uuid.ToUpperInvariant();
            }
            string guid;
            using (RegistryKey key = LocalMachine().OpenSubKey(@"SOFTWARE\Microsoft\Cryptography"))
            {
                guid = key == null ? null : key.GetValue("MachineGuid") as string;
            }
            if (string.IsNullOrEmpty(guid)) throw new InvalidOperationException("This computer has no usable identifier.");
            return "WIN-" + guid.ToUpperInvariant();
        }

        private static string EquipmentType(ManagementBaseObject computer, ManagementBaseObject os)
        {
            if (Wmi.Number(os, "ProductType") > 1) return "SERVEUR";
            return Wmi.Number(computer, "PCSystemType") == 2 ? "ORDINATEUR_PORTABLE" : "ORDINATEUR_FIXE";
        }

        private static string OsVersion(ManagementBaseObject os)
        {
            using (RegistryKey key = LocalMachine().OpenSubKey(CurrentVersion))
            {
                object release = key == null ? null : key.GetValue("DisplayVersion") ?? key.GetValue("ReleaseId");
                object revision = key == null ? null : key.GetValue("UBR");
                string build = Wmi.Text(os, "Version") + (revision == null ? "" : "." + revision);
                return release == null ? build : release + " (" + build + ")";
            }
        }

        private static List<object> Processors()
        {
            return Wmi.Query("SELECT * FROM Win32_Processor").Select(p => (object)new Dictionary<string, object>
            {
                { "name", Wmi.Text(p, "Name") },
                { "cores", Wmi.Number(p, "NumberOfCores") },
                { "threads", Wmi.Number(p, "NumberOfLogicalProcessors") },
                { "maxMhz", Wmi.Number(p, "MaxClockSpeed") }
            }).ToList();
        }

        private static List<object> MemoryModules()
        {
            return Wmi.Query("SELECT * FROM Win32_PhysicalMemory").Select(m => (object)new Dictionary<string, object>
            {
                { "slot", Wmi.Text(m, "DeviceLocator") },
                { "manufacturer", Wmi.Text(m, "Manufacturer") },
                { "capacityBytes", Wmi.Number(m, "Capacity") },
                { "speedMhz", Wmi.Number(m, "Speed") }
            }).ToList();
        }

        private static List<object> Disks()
        {
            return Wmi.Query("SELECT * FROM MSFT_PhysicalDisk", @"root\Microsoft\Windows\Storage").Select(d =>
            {
                long? media = Wmi.Number(d, "MediaType");
                string type = Wmi.Number(d, "BusType") == 17 ? "NVMe SSD" : media == 4 ? "SSD" : media == 3 ? "HDD" : null;
                return (object)new Dictionary<string, object>
                {
                    { "model", Wmi.Text(d, "FriendlyName") },
                    { "type", type },
                    { "serialNumber", Wmi.Text(d, "SerialNumber") },
                    { "sizeBytes", Wmi.Number(d, "Size") }
                };
            }).ToList();
        }

        private static List<object> Volumes()
        {
            // DriveType 3 : disques locaux, sans lecteur réseau ni clé USB.
            return Wmi.Query("SELECT * FROM Win32_LogicalDisk WHERE DriveType = 3").Select(v => (object)new Dictionary<string, object>
            {
                { "name", Wmi.Text(v, "DeviceID") },
                { "label", Wmi.Text(v, "VolumeName") },
                { "fileSystem", Wmi.Text(v, "FileSystem") },
                { "sizeBytes", Wmi.Number(v, "Size") },
                { "freeBytes", Wmi.Number(v, "FreeSpace") }
            }).ToList();
        }

        private static List<object> Monitors()
        {
            return Wmi.Query("SELECT * FROM WmiMonitorID WHERE Active = TRUE", @"root\wmi")
                .Select(m => Join(Decode(m["ManufacturerName"]), Decode(m["UserFriendlyName"])))
                .Where(name => name != null).Cast<object>().ToList();
        }

        private static string Decode(object characters)
        {
            var codes = characters as ushort[];
            return codes == null ? null : Wmi.Clean(new string(codes.Select(c => (char)c).ToArray()));
        }

        private static List<object> NetworkAdapters()
        {
            return NetworkInterface.GetAllNetworkInterfaces()
                .Where(n => n.OperationalStatus == OperationalStatus.Up
                    && n.NetworkInterfaceType != NetworkInterfaceType.Loopback
                    && n.NetworkInterfaceType != NetworkInterfaceType.Tunnel)
                .Select(n =>
                {
                    IPInterfaceProperties ip = n.GetIPProperties();
                    return new
                    {
                        Card = n,
                        Addresses = ip.UnicastAddresses.Select(a => Address(a.Address)).ToList(),
                        Gateways = ip.GatewayAddresses.Select(g => Address(g.Address)).Where(g => g != "0.0.0.0").ToList(),
                        Dns = ip.DnsAddresses.Select(Address).ToList()
                    };
                })
                // La carte reliée au réseau d'abord, avant les cartes virtuelles.
                .OrderByDescending(n => n.Gateways.Count > 0)
                .Select(n => (object)new Dictionary<string, object>
                {
                    { "name", Wmi.Clean(n.Card.Name) },
                    { "description", Wmi.Clean(n.Card.Description) },
                    { "macAddress", string.Join(":", n.Card.GetPhysicalAddress().GetAddressBytes().Select(b => b.ToString("X2"))) },
                    { "ipAddresses", n.Addresses },
                    { "gateways", n.Gateways },
                    { "dnsServers", n.Dns }
                }).ToList();
        }

        /// <summary>Adresse sans le suffixe d'interface ("fe80::1%12"), propre à ce poste.</summary>
        private static string Address(System.Net.IPAddress address)
        {
            return address.ToString().Split('%')[0];
        }

        private static string MainAddress(List<object> adapters)
        {
            var addresses = adapters.Cast<Dictionary<string, object>>().SelectMany(a => (List<string>)a["ipAddresses"]).ToList();
            return addresses.FirstOrDefault(a => System.Net.IPAddress.Parse(a).AddressFamily == AddressFamily.InterNetwork)
                ?? addresses.FirstOrDefault();
        }

        private static List<object> Antivirus()
        {
            // Espace absent des éditions Windows Server : la rubrique y reste vide.
            return Wmi.Query("SELECT displayName FROM AntiVirusProduct", @"root\SecurityCenter2")
                .Select(a => Wmi.Text(a, "displayName")).Where(n => n != null).Distinct().Cast<object>().ToList();
        }

        private static List<object> Updates()
        {
            return Wmi.Query("SELECT HotFixID FROM Win32_QuickFixEngineering")
                .Select(u => Wmi.Text(u, "HotFixID")).Where(n => n != null).Distinct().OrderBy(n => n).Cast<object>().ToList();
        }

        private static List<object> Names(string wmiClass)
        {
            return Wmi.Query("SELECT Name FROM " + wmiClass)
                .Select(o => Wmi.Text(o, "Name")).Where(n => n != null).OrderBy(n => n).Cast<object>().ToList();
        }

        /// <summary>Lu dans le registre : Win32_Product déclencherait une réparation de chaque logiciel MSI.</summary>
        private List<object> Software()
        {
            var found = new SortedDictionary<string, object>(StringComparer.OrdinalIgnoreCase);
            using (RegistryKey machine = LocalMachine())
            {
                ReadSoftware(machine, Uninstall, found);
                ReadSoftware(machine, Uninstall32, found);
            }
            // Logiciels installés pour un seul utilisateur (sessions ouvertes).
            using (RegistryKey users = RegistryKey.OpenBaseKey(RegistryHive.Users, View()))
            {
                foreach (string sid in users.GetSubKeyNames().Where(s => s.StartsWith("S-1-5-21-") && !s.EndsWith("_Classes")))
                {
                    ReadSoftware(users, sid + @"\" + Uninstall, found);
                }
            }
            return found.Values.ToList();
        }

        private void ReadSoftware(RegistryKey root, string path, IDictionary<string, object> found)
        {
            RegistryKey list;
            try
            {
                list = root.OpenSubKey(path);
            }
            catch (System.Security.SecurityException)
            {
                log("Skipped another user's software: administrator rights are needed to read it.");
                return;
            }
            if (list == null) return;
            using (list)
            {
                foreach (string id in list.GetSubKeyNames())
                {
                    using (RegistryKey key = list.OpenSubKey(id))
                    {
                        if (key == null) continue;
                        string name = Wmi.Clean(key.GetValue("DisplayName"));
                        // Composants internes et mises à jour : masqués aussi par Windows dans « Applications installées ».
                        if (name == null || "1".Equals(Convert.ToString(key.GetValue("SystemComponent"))) || key.GetValue("ParentKeyName") != null) continue;
                        string version = Wmi.Clean(key.GetValue("DisplayVersion"));
                        found[name + "|" + version] = new Dictionary<string, object>
                        {
                            { "name", name },
                            { "version", version },
                            { "publisher", Wmi.Clean(key.GetValue("Publisher")) },
                            { "installedOn", InstallDate(key.GetValue("InstallDate")) }
                        };
                    }
                }
            }
        }

        private static string InstallDate(object value)
        {
            DateTime date;
            return DateTime.TryParseExact(Convert.ToString(value), "yyyyMMdd", CultureInfo.InvariantCulture, DateTimeStyles.None, out date)
                ? date.ToString("yyyy-MM-dd", CultureInfo.InvariantCulture) : null;
        }

        private List<object> Section(string name, Func<List<object>> read)
        {
            try
            {
                return read();
            }
            catch (Exception e)
            {
                log("Could not read " + name + ": " + e.Message.Trim());
                return new List<object>();
            }
        }

        private static RegistryView View()
        {
            return Environment.Is64BitOperatingSystem ? RegistryView.Registry64 : RegistryView.Registry32;
        }

        private static RegistryKey LocalMachine()
        {
            return RegistryKey.OpenBaseKey(RegistryHive.LocalMachine, View());
        }

        private static string Join(string first, string second)
        {
            string text = string.Join(" ", new[] { first, second }.Where(s => s != null));
            return text.Length == 0 ? null : text;
        }

        private static string Limit(string text, int length)
        {
            return text == null || text.Length <= length ? text : text.Substring(0, length);
        }
    }
}
