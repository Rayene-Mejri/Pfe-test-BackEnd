using System;
using System.Collections.Generic;
using System.Configuration;
using System.IO;
using System.Net.Http;
using System.Text;
using System.Web.Script.Serialization;
using System.Windows.Forms;

namespace HelpDesk.Agent
{
    /// <summary>
    /// HelpDeskAgent.exe          avec une clé : collecte et envoie l'inventaire ; sans clé : installe l'agent de l'utilisateur.
    /// HelpDeskAgent.exe --print  affiche ce qui serait envoyé, sans rien envoyer.
    /// HelpDeskAgent.exe helpdesk-agent://scan/CODE  lancé par le bouton du site.
    /// </summary>
    internal static class Program
    {
        private const string Title = "Help Desk IT";
        private const long MaxLogBytes = 1024 * 1024;
        private static readonly string LogFile = Path.Combine(AppDomain.CurrentDomain.BaseDirectory, "agent.log");

        [STAThread]
        private static int Main(string[] args)
        {
            string argument = args.Length == 1 ? args[0] : null;
            if (args.Length > 1 || argument != null && argument != "--print" && !UserSetup.IsLink(argument))
            {
                Console.Error.WriteLine("Usage: HelpDeskAgent.exe [--print]");
                return 2;
            }
            // Sans clé partagée, l'agent est celui d'un utilisateur : double-clic pour installer, puis bouton du site.
            string key = ConfigurationManager.AppSettings["AgentKey"];
            bool interactive = argument != "--print" && (argument != null || string.IsNullOrWhiteSpace(key));
            try
            {
                if (argument == "--print")
                {
                    Console.OutputEncoding = new UTF8Encoding(false);
                    Console.WriteLine(Report());
                }
                else if (argument != null)
                {
                    string code = UserSetup.ReadCode(argument);
                    Log("Collecting this computer's details. This window closes by itself.");
                    Send("/api/agent/scans", "X-Scan-Code", code, "This scan has expired. Start it again from the website.");
                }
                else if (interactive)
                {
                    Server();
                    UserSetup.Install();
                    MessageBox.Show("The agent is ready. Go back to the website and click \"Scan my computer\".", Title,
                        MessageBoxButtons.OK, MessageBoxIcon.Information);
                }
                else
                {
                    Send("/api/agent/reports", "X-Agent-Key", key, "The server refused the agent key.");
                }
                return 0;
            }
            catch (Exception e)
            {
                string message = e.GetBaseException().Message;
                Log("FAILED: " + message);
                if (interactive) MessageBox.Show(message, Title, MessageBoxButtons.OK, MessageBoxIcon.Error);
                return 1;
            }
        }

        private static string Report()
        {
            return Json().Serialize(new Collector(Log).Collect());
        }

        private static JavaScriptSerializer Json()
        {
            return new JavaScriptSerializer { MaxJsonLength = int.MaxValue };
        }

        private static Uri Server()
        {
            Uri server;
            if (!Uri.TryCreate(ConfigurationManager.AppSettings["ServerUrl"], UriKind.Absolute, out server))
            {
                throw new ConfigurationErrorsException("The settings file is missing. Extract all the files from the ZIP, then open HelpDeskAgent.exe again.");
            }
            return server;
        }

        private static void Send(string path, string header, string secret, string refused)
        {
            Uri server = Server();
            if (server.Scheme != Uri.UriSchemeHttps && !server.IsLoopback)
            {
                Log("Warning: this report travels unencrypted. Use an https address.");
            }
            string report = Report();
            // Sans redirection : le secret n'est envoyé qu'au serveur configuré.
            using (var client = new HttpClient(new HttpClientHandler { AllowAutoRedirect = false }))
            {
                client.Timeout = TimeSpan.FromSeconds(60);
                client.DefaultRequestHeaders.Add(header, secret);
                var content = new StringContent(report, Encoding.UTF8, "application/json");
                using (HttpResponseMessage response = client.PostAsync(new Uri(server, path), content).GetAwaiter().GetResult())
                {
                    string body = response.Content.ReadAsStringAsync().GetAwaiter().GetResult();
                    if ((int)response.StatusCode == 401) throw new HttpRequestException(refused);
                    if (!response.IsSuccessStatusCode) throw new HttpRequestException(Detail(body) ?? "The server answered " + (int)response.StatusCode + ".");
                    Log("Inventory sent to " + server.GetLeftPart(UriPartial.Authority) + " " + body);
                }
            }
        }

        /// <summary>Message lisible d'une erreur problem+json, ou null.</summary>
        private static string Detail(string body)
        {
            try
            {
                object detail;
                var problem = Json().DeserializeObject(body) as Dictionary<string, object>;
                return problem != null && problem.TryGetValue("detail", out detail) ? detail as string : null;
            }
            catch (ArgumentException)
            {
                return null;
            }
        }

        private static void Log(string message)
        {
            string line = DateTime.Now.ToString("yyyy-MM-dd HH:mm:ss") + " " + message;
            // Sur la sortie d'erreur, pour que --print ne produise que du JSON.
            Console.Error.WriteLine(line);
            try
            {
                var file = new FileInfo(LogFile);
                if (file.Exists && file.Length > MaxLogBytes) file.Delete();
                File.AppendAllText(LogFile, line + Environment.NewLine);
            }
            catch (UnauthorizedAccessException)
            {
                // Lancé à la main depuis Program Files sans droits d'administrateur : la console suffit.
            }
        }
    }
}
