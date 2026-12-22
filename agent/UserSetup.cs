using System;
using System.IO;
using System.Text.RegularExpressions;
using Microsoft.Win32;

namespace HelpDesk.Agent
{
    /// <summary>
    /// Installation pour un seul utilisateur, sans droits d'administrateur : le bouton « Scan my computer » du site
    /// ouvre ensuite l'agent par un lien helpdesk-agent://scan/CODE.
    /// </summary>
    internal static class UserSetup
    {
        private const string Scheme = "helpdesk-agent";
        // Le lien ne contient qu'un code : l'adresse du serveur vient toujours de la configuration, jamais d'une page web.
        private static readonly Regex Link = new Regex("^" + Scheme + "://scan/([A-Za-z0-9_-]{20,64})/?$", RegexOptions.IgnoreCase);

        public static bool IsLink(string argument)
        {
            return argument.StartsWith(Scheme + ":", StringComparison.OrdinalIgnoreCase);
        }

        public static string ReadCode(string link)
        {
            Match match = Link.Match(link);
            if (!match.Success) throw new ArgumentException("This link is not valid. Start the scan again from the website.");
            return match.Groups[1].Value;
        }

        public static void Install()
        {
            string source = AppDomain.CurrentDomain.BaseDirectory;
            string folder = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData), "HelpDeskAgent");
            Directory.CreateDirectory(folder);
            foreach (string name in new[] { "HelpDeskAgent.exe", "HelpDeskAgent.exe.config" })
            {
                string from = Path.Combine(source, name);
                string to = Path.Combine(folder, name);
                if (!string.Equals(Path.GetFullPath(from), Path.GetFullPath(to), StringComparison.OrdinalIgnoreCase)) File.Copy(from, to, true);
            }
            using (RegistryKey key = Registry.CurrentUser.CreateSubKey(@"Software\Classes\" + Scheme))
            {
                key.SetValue("", "URL:Help Desk IT agent");
                key.SetValue("URL Protocol", "");
                using (RegistryKey command = key.CreateSubKey(@"shell\open\command"))
                {
                    command.SetValue("", "\"" + Path.Combine(folder, "HelpDeskAgent.exe") + "\" \"%1\"");
                }
            }
        }
    }
}
