using System;
using System.Collections.Generic;
using System.Globalization;
using System.Linq;
using System.Management;
using System.Text.RegularExpressions;

namespace HelpDesk.Agent
{
    /// <summary>Lecture de WMI, avec nettoyage des valeurs laissées vides par les fabricants.</summary>
    internal static class Wmi
    {
        private static readonly Regex Placeholder = new Regex(
            @"^(to be filled.*|default( string)?|system (manufacturer|product name|version|serial number)|base board serial number" +
            @"|none|null|n/?a|not (specified|applicable|available)|o\.?e\.?m\.?|unknown|invalid|0+|f+|x+|0?123456789\d*|[.\-\s]+)$",
            RegexOptions.IgnoreCase);

        public static List<ManagementBaseObject> Query(string wql, string scope = @"root\cimv2")
        {
            var options = new EnumerationOptions { Timeout = TimeSpan.FromSeconds(30), ReturnImmediately = false };
            using (var searcher = new ManagementObjectSearcher(new ManagementScope(scope), new ObjectQuery(wql), options))
            {
                return searcher.Get().Cast<ManagementBaseObject>().ToList();
            }
        }

        public static ManagementBaseObject First(string wql)
        {
            return Query(wql).FirstOrDefault();
        }

        /// <summary>Texte nettoyé, ou null si la valeur est absente ou générique ("To be filled by O.E.M.").</summary>
        public static string Text(ManagementBaseObject source, string property)
        {
            return source == null ? null : Clean(source[property]);
        }

        public static string Clean(object value)
        {
            if (value == null) return null;
            // PostgreSQL refuse le caractère nul, fréquent en fin de chaîne dans le registre.
            string text = new string(value.ToString().Where(c => !char.IsControl(c)).ToArray()).Trim();
            return text.Length == 0 || Placeholder.IsMatch(text) ? null : text;
        }

        public static long? Number(ManagementBaseObject source, string property)
        {
            object value = source == null ? null : source[property];
            return value == null ? (long?)null : Convert.ToInt64(value, CultureInfo.InvariantCulture);
        }

        public static string Date(ManagementBaseObject source, string property)
        {
            string value = source == null ? null : source[property] as string;
            return value == null ? null : ManagementDateTimeConverter.ToDateTime(value).ToUniversalTime()
                .ToString("yyyy-MM-dd'T'HH:mm:ss'Z'", CultureInfo.InvariantCulture);
        }
    }
}
