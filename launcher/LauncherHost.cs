using System;
using System.Collections;
using System.Collections.Generic;
using System.Diagnostics;
using System.IO;
using System.Net;
using System.Net.Sockets;
using System.Runtime.InteropServices;
using System.Text;
using System.Threading;
using System.Threading.Tasks;
using System.Web.Script.Serialization;

internal static class LauncherHost
{
    private static readonly ManualResetEvent StopRequested = new ManualResetEvent(false);
    private static readonly JavaScriptSerializer Json = new JavaScriptSerializer { MaxJsonLength = Int32.MaxValue };
    private static TcpListener server;
    private static int port;
    private static DateTime lastRequest = DateTime.UtcNow;

    private delegate bool EnumWindowsProc(IntPtr window, IntPtr parameter);

    [DllImport("user32.dll")]
    private static extern bool EnumWindows(EnumWindowsProc callback, IntPtr parameter);

    [DllImport("user32.dll")]
    private static extern uint GetWindowThreadProcessId(IntPtr window, out uint processId);

    [DllImport("user32.dll")]
    private static extern bool ShowWindowAsync(IntPtr window, int command);

    [STAThread]
    private static void Main()
    {
        try
        {
            CreateInstance("Lon Client", "lon-client");
            server = new TcpListener(IPAddress.Loopback, 0);
            server.Start();
            port = ((IPEndPoint)server.LocalEndpoint).Port;
            Task.Factory.StartNew(ServeRequests, TaskCreationOptions.LongRunning);

            string edge = FindEdge();
            if (edge == null)
            {
                MessageBox("Microsoft Edge is needed to show Lon Launcher.");
                StopRequested.Set();
            }
            else
            {
                string url = "http://127.0.0.1:" + port + "/";
                string profile = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData), "LonLauncher", "EdgeProfile");
                Directory.CreateDirectory(profile);
                Process.Start(new ProcessStartInfo
                {
                    FileName = edge,
                    Arguments = "--app=\"" + url + "\" --user-data-dir=\"" + profile + "\" --no-first-run",
                    UseShellExecute = false,
                    CreateNoWindow = true
                });
            }

            while (!StopRequested.WaitOne(1000))
            {
                if ((DateTime.UtcNow - lastRequest).TotalHours > 8.0)
                    StopRequested.Set();
            }
        }
        catch (Exception ex)
        {
            MessageBox("Lon Launcher could not start.\r\n\r\n" + ex.Message);
        }
        finally
        {
            try { if (server != null) server.Stop(); } catch { }
        }
    }

    private static void ServeRequests()
    {
        while (!StopRequested.WaitOne(0))
        {
            TcpClient client = null;
            try
            {
                client = server.AcceptTcpClient();
                client.ReceiveTimeout = 4000;
                client.SendTimeout = 4000;
                HandleClient(client);
                lastRequest = DateTime.UtcNow;
            }
            catch (SocketException)
            {
                if (StopRequested.WaitOne(0)) return;
            }
            catch { }
            finally
            {
                if (client != null) client.Close();
            }
        }
    }

    private static void HandleClient(TcpClient client)
    {
        NetworkStream stream = client.GetStream();
        StreamReader reader = new StreamReader(stream, Encoding.ASCII, false, 1024, true);
        string request = reader.ReadLine();
        if (String.IsNullOrEmpty(request)) return;
        string[] parts = request.Split(' ');
        if (parts.Length < 2) return;
        string method = parts[0];
        string path = parts[1].Split('?')[0];
        int contentLength = 0;
        string line;
        while (!String.IsNullOrEmpty(line = reader.ReadLine()))
        {
            if (line.StartsWith("Content-Length:", StringComparison.OrdinalIgnoreCase))
                Int32.TryParse(line.Substring("Content-Length:".Length).Trim(), out contentLength);
        }
        string body = ReadBody(reader, contentLength);

        if (path == "/instances" && method == "GET")
        {
            try { WriteJson(stream, 200, new Dictionary<string, object> { { "ok", true }, { "items", GetLonInstances() } }); }
            catch (Exception ex) { WriteJson(stream, 500, Error(ex.Message)); }
            return;
        }

        if (path == "/create-instance" && method == "POST")
        {
            try
            {
                string name = FormValue(body, "name");
                string id = CreateInstance(name, null);
                WriteJson(stream, 200, new Dictionary<string, object> { { "ok", true }, { "id", id }, { "name", name } });
            }
            catch (Exception ex) { WriteJson(stream, 400, Error(ex.Message)); }
            return;
        }

        if (path == "/launch" && method == "POST")
        {
            try
            {
                string id = FormValue(body, "id");
                if (!IsLonInstance(id)) throw new InvalidOperationException("Choose a Lon instance first.");
                LaunchGame(id);
                WriteJson(stream, 200, new Dictionary<string, object> { { "ok", true }, { "message", "Minecraft is starting." } });
            }
            catch (Exception ex) { WriteJson(stream, 500, Error(ex.Message)); }
            return;
        }

        if (path == "/close")
        {
            WriteResponse(stream, 200, "text/plain; charset=utf-8", "closed");
            StopRequested.Set();
            try { server.Stop(); } catch { }
            return;
        }

        string relative;
        switch (path)
        {
            case "/": relative = "index.html"; break;
            case "/styles.css": relative = "styles.css"; break;
            case "/app.js": relative = "app.js"; break;
            case "/manifest.json": relative = "manifest.json"; break;
            case "/assets/triple-t-icon.png": relative = Path.Combine("assets", "triple-t-icon.png"); break;
            default:
                WriteResponse(stream, 404, "text/plain; charset=utf-8", "Not found");
                return;
        }

        string file = Path.Combine(AppDomain.CurrentDomain.BaseDirectory, "www", relative);
        if (!File.Exists(file))
        {
            WriteResponse(stream, 404, "text/plain; charset=utf-8", "Launcher asset missing");
            return;
        }
        string contentType = relative.EndsWith(".html", StringComparison.OrdinalIgnoreCase) ? "text/html; charset=utf-8"
            : relative.EndsWith(".css", StringComparison.OrdinalIgnoreCase) ? "text/css; charset=utf-8"
            : relative.EndsWith(".js", StringComparison.OrdinalIgnoreCase) ? "text/javascript; charset=utf-8"
            : relative.EndsWith(".json", StringComparison.OrdinalIgnoreCase) ? "application/manifest+json; charset=utf-8"
            : "image/png";
        WriteResponse(stream, 200, contentType, File.ReadAllBytes(file));
    }

    private static string CreateInstance(string requestedName, string requestedId)
    {
        string name = CleanInstanceName(requestedName);
        string id = requestedId ?? MakeInstanceId(name);
        string dataRoot = DataRoot();
        string registryPath = Path.Combine(dataRoot, "instances.json");
        if (!File.Exists(registryPath)) throw new InvalidOperationException("The installed Minecraft library was not found.");

        Dictionary<string, object> registry = Json.Deserialize<Dictionary<string, object>>(File.ReadAllText(registryPath, Encoding.UTF8));
        IList records = registry["instances"] as IList;
        if (records == null) throw new InvalidOperationException("The Minecraft instance list could not be read.");
        IDictionary<string, object> template = null;
        IDictionary<string, object> existing = null;
        foreach (object item in records)
        {
            IDictionary<string, object> record = item as IDictionary<string, object>;
            if (record == null) continue;
            string recordId = GetString(record, "id");
            if (recordId == "remarkably-optimized") template = record;
            if (recordId == id) existing = record;
        }
        if (template == null) throw new InvalidOperationException("No ready 26.2 Fabric setup was found to create the Lon Client instance.");

        string versionId = GetString(template, "versionId");
        if (String.IsNullOrEmpty(versionId) || !Directory.Exists(Path.Combine(dataRoot, "versions", versionId)))
            throw new InvalidOperationException("The 26.2 Fabric game files are not installed yet.");

        string directory = existing == null ? Path.Combine(dataRoot, "instances", id) : GetString(existing, "directory");
        if (String.IsNullOrEmpty(directory)) directory = Path.Combine(dataRoot, "instances", id);
        Directory.CreateDirectory(directory);
        string modsDirectory = Path.Combine(directory, "mods");
        Directory.CreateDirectory(modsDirectory);

        string appMods = Path.Combine(AppDomain.CurrentDomain.BaseDirectory, "clientmods");
        if (!Directory.Exists(appMods)) throw new InvalidOperationException("Lon Client files are missing. Rebuild Lon Launcher and try again.");
        string[] clientJars = Directory.GetFiles(appMods, "triple_t_client-*.jar");
        if (clientJars.Length == 0) throw new InvalidOperationException("The Lon Client mod file was not found.");

        string templateDirectory = GetString(template, "directory");
        string fabricApi = Path.Combine(templateDirectory, "mods");
        string[] apiJars = Directory.Exists(fabricApi) ? Directory.GetFiles(fabricApi, "fabric-api-*.jar") : new string[0];
        if (apiJars.Length == 0) throw new InvalidOperationException("Fabric API was not found in the installed 26.2 setup.");

        foreach (string jar in clientJars)
        {
            string dest = Path.Combine(modsDirectory, Path.GetFileName(jar));
            if (!File.Exists(dest) || File.GetLastWriteTimeUtc(jar) > File.GetLastWriteTimeUtc(dest)) File.Copy(jar, dest, true);
        }
        foreach (string jar in apiJars)
        {
            string dest = Path.Combine(modsDirectory, Path.GetFileName(jar));
            if (!File.Exists(dest)) File.Copy(jar, dest, false);
        }

        if (existing == null)
        {
            Dictionary<string, object> record = new Dictionary<string, object>(StringComparer.OrdinalIgnoreCase);
            foreach (KeyValuePair<string, object> field in template) record[field.Key] = field.Value;
            record["id"] = id;
            record["name"] = name;
            record["directory"] = directory;
            record["createdAt"] = DateTime.Now;
            record["playTime"] = 0L;
            record["sessionCount"] = 0L;
            records.Add(record);
            SaveRegistry(registryPath, registry);
        }
        return id;
    }

    private static IList GetLonInstances()
    {
        string registryPath = Path.Combine(DataRoot(), "instances.json");
        Dictionary<string, object> registry = Json.Deserialize<Dictionary<string, object>>(File.ReadAllText(registryPath, Encoding.UTF8));
        IList records = registry["instances"] as IList;
        ArrayList output = new ArrayList();
        if (records == null) return output;
        foreach (object item in records)
        {
            IDictionary<string, object> record = item as IDictionary<string, object>;
            if (record == null) continue;
            string id = GetString(record, "id");
            if (!IsLonInstance(id)) continue;
            output.Add(new Dictionary<string, object>
            {
                { "id", id },
                { "name", GetString(record, "name") },
                { "minecraftVersion", GetString(record, "minecraftVersion") }
            });
        }
        return output;
    }

    private static bool IsLonInstance(string id)
    {
        if (String.IsNullOrEmpty(id) || !id.StartsWith("lon-", StringComparison.OrdinalIgnoreCase)) return false;
        string path = Path.Combine(DataRoot(), "instances.json");
        if (!File.Exists(path)) return false;
        Dictionary<string, object> registry = Json.Deserialize<Dictionary<string, object>>(File.ReadAllText(path, Encoding.UTF8));
        IList records = registry["instances"] as IList;
        if (records == null) return false;
        foreach (object item in records)
        {
            IDictionary<string, object> record = item as IDictionary<string, object>;
            if (record != null && GetString(record, "id") == id && GetString(record, "directory").StartsWith(Path.Combine(DataRoot(), "instances"), StringComparison.OrdinalIgnoreCase))
                return true;
        }
        return false;
    }

    private static void LaunchGame(string id)
    {
        string executable = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData), "Programs", "sklauncher", "sklauncher.exe");
        if (!File.Exists(executable)) throw new InvalidOperationException("The game launch service could not be found.");
        Process process = Process.Start(new ProcessStartInfo
        {
            FileName = executable,
            Arguments = "--launch-instance=" + id,
            WorkingDirectory = Path.GetDirectoryName(executable),
            UseShellExecute = false,
            CreateNoWindow = true,
            WindowStyle = ProcessWindowStyle.Hidden
        });
        if (process == null) throw new InvalidOperationException("Minecraft could not be started.");
        int processId = process.Id;
        Task.Factory.StartNew(delegate { HideLauncherWindows(processId); });
    }

    private static void HideLauncherWindows(int processId)
    {
        for (int attempt = 0; attempt < 160; attempt++)
        {
            EnumWindows(delegate(IntPtr window, IntPtr parameter)
            {
                uint owner;
                GetWindowThreadProcessId(window, out owner);
                if (owner == (uint)processId) ShowWindowAsync(window, 0);
                return true;
            }, IntPtr.Zero);
            try
            {
                Process process = Process.GetProcessById(processId);
                if (process.HasExited) return;
            }
            catch { return; }
            Thread.Sleep(100);
        }
    }

    private static void SaveRegistry(string path, Dictionary<string, object> registry)
    {
        string temporary = path + ".lon.tmp";
        string backup = path + ".lon-" + DateTime.Now.ToString("yyyyMMdd-HHmmss") + ".bak";
        File.WriteAllText(temporary, Json.Serialize(registry), new UTF8Encoding(false));
        File.Replace(temporary, path, backup, true);
    }

    private static string CleanInstanceName(string value)
    {
        if (String.IsNullOrWhiteSpace(value)) throw new InvalidOperationException("Enter a name for the instance.");
        string name = value.Trim();
        if (name.Length > 36) name = name.Substring(0, 36).Trim();
        foreach (char character in name)
            if (!(Char.IsLetterOrDigit(character) || character == ' ' || character == '-' || character == '_'))
                throw new InvalidOperationException("Use letters, numbers, spaces, dashes, or underscores in the instance name.");
        if (name.Length == 0) throw new InvalidOperationException("Enter a name for the instance.");
        return name;
    }

    private static string MakeInstanceId(string name)
    {
        StringBuilder slug = new StringBuilder("lon-");
        bool separator = false;
        foreach (char character in name.ToLowerInvariant())
        {
            if (Char.IsLetterOrDigit(character))
            {
                slug.Append(character);
                separator = false;
            }
            else if (!separator && slug.Length > 4)
            {
                slug.Append('-');
                separator = true;
            }
        }
        string result = slug.ToString().TrimEnd('-');
        if (result.Length <= 4) result = "lon-instance";
        return result;
    }

    private static string DataRoot()
    {
        return Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData), ".sklauncher");
    }

    private static string GetString(IDictionary<string, object> data, string key)
    {
        object value;
        return data != null && data.TryGetValue(key, out value) && value != null ? Convert.ToString(value) : "";
    }

    private static string FormValue(string body, string name)
    {
        string prefix = name + "=";
        foreach (string part in (body ?? "").Split('&'))
            if (part.StartsWith(prefix, StringComparison.Ordinal))
                return Uri.UnescapeDataString(part.Substring(prefix.Length).Replace('+', ' '));
        return "";
    }

    private static string ReadBody(StreamReader reader, int length)
    {
        if (length <= 0) return "";
        char[] body = new char[Math.Min(length, 4096)];
        int read = reader.ReadBlock(body, 0, body.Length);
        return new string(body, 0, read);
    }

    private static Dictionary<string, object> Error(string message)
    {
        return new Dictionary<string, object> { { "ok", false }, { "message", message } };
    }

    private static void WriteJson(NetworkStream stream, int status, object value)
    {
        WriteResponse(stream, status, "application/json; charset=utf-8", Json.Serialize(value));
    }

    private static string FindEdge()
    {
        string[] candidates = new string[]
        {
            Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ProgramFilesX86), "Microsoft", "Edge", "Application", "msedge.exe"),
            Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ProgramFiles), "Microsoft", "Edge", "Application", "msedge.exe")
        };
        foreach (string candidate in candidates)
            if (File.Exists(candidate)) return candidate;
        return null;
    }

    private static void WriteResponse(NetworkStream stream, int status, string contentType, string body)
    {
        WriteResponse(stream, status, contentType, Encoding.UTF8.GetBytes(body));
    }

    private static void WriteResponse(NetworkStream stream, int status, string contentType, byte[] body)
    {
        string reason = status == 200 ? "OK" : status == 404 ? "Not Found" : status == 400 ? "Bad Request" : "Internal Server Error";
        string header = "HTTP/1.1 " + status + " " + reason + "\r\n" +
            "Content-Type: " + contentType + "\r\n" +
            "Content-Length: " + body.Length + "\r\n" +
            "Cache-Control: no-store\r\n" +
            "X-Content-Type-Options: nosniff\r\n" +
            "Connection: close\r\n\r\n";
        byte[] headerBytes = Encoding.ASCII.GetBytes(header);
        stream.Write(headerBytes, 0, headerBytes.Length);
        stream.Write(body, 0, body.Length);
        stream.Flush();
    }

    private static void MessageBox(string message)
    {
        try { System.Windows.Forms.MessageBox.Show(message, "Lon Launcher", System.Windows.Forms.MessageBoxButtons.OK, System.Windows.Forms.MessageBoxIcon.Error); }
        catch { }
    }
}
