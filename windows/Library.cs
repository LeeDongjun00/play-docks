using System;
using System.Collections.Generic;
using System.IO;
using System.Linq;
using System.Text;
using System.Windows.Input;
using System.Xml.Linq;

namespace PlayDock
{
    internal static class Storage
    {
        public static readonly string Root = Path.Combine(
            Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData), "play-dock");
        public static readonly string Base = AppDomain.CurrentDomain.BaseDirectory;

        public static void Write(string file, string content)
        {
            Directory.CreateDirectory(Path.GetDirectoryName(file));
            string pending = file + ".tmp";
            File.WriteAllText(pending, content, new UTF8Encoding(false));
            if (File.Exists(file)) File.Replace(pending, file, null);
            else File.Move(pending, file);
        }
    }

    internal sealed class Library
    {
        readonly string file = Path.Combine(Storage.Root, "library.xml");
        public readonly HashSet<string> Sources = new HashSet<string>(StringComparer.OrdinalIgnoreCase);
        public readonly Dictionary<string, Dictionary<string, Key>> Maps =
            ConsoleSpec.All.ToDictionary(s => s.Id, s => s.Defaults());

        public Library()
        {
            if (!File.Exists(file)) return;
            XElement root = XElement.Load(file);
            foreach (XElement source in root.Elements("source")) Sources.Add(source.Value);
            foreach (XElement map in root.Elements("map"))
            {
                Dictionary<string, Key> keys;
                if (!Maps.TryGetValue((string)map.Attribute("console") ?? "", out keys)) continue;
                foreach (XElement binding in map.Elements("key"))
                {
                    string id = (string)binding.Attribute("id") ?? "";
                    Key key;
                    if (keys.ContainsKey(id) && Enum.TryParse(binding.Value, out key) && KeyNames.Retro(key) != null)
                        keys[id] = key;
                }
            }
        }

        public void Save()
        {
            var root = new XElement("library",
                Sources.Select(path => new XElement("source", path)),
                Maps.Select(map => new XElement("map", new XAttribute("console", map.Key),
                    map.Value.Select(pair => new XElement("key", new XAttribute("id", pair.Key), pair.Value)))));
            Storage.Write(file, root.ToString());
        }

        public sealed class ScanResult
        {
            public readonly HashSet<string> Games = new HashSet<string>(StringComparer.OrdinalIgnoreCase);
            public int Unavailable;
        }

        public static ScanResult Scan(string[] sources)
        {
            var result = new ScanResult();
            var pending = new Stack<string>(sources);
            var visited = new HashSet<string>(StringComparer.OrdinalIgnoreCase);
            while (pending.Count > 0)
            {
                string path = pending.Pop();
                if (!visited.Add(path)) continue;
                try
                {
                    if (File.Exists(path))
                    {
                        if (ConsoleSpec.Identify(path) != null) result.Games.Add(path);
                        continue;
                    }
                    foreach (string folder in Directory.EnumerateDirectories(path))
                    {
                        if ((File.GetAttributes(folder) & FileAttributes.ReparsePoint) == 0)
                            pending.Push(folder);
                    }
                    foreach (string game in Directory.EnumerateFiles(path))
                        if (ConsoleSpec.Identify(game) != null) result.Games.Add(game);
                }
                catch (IOException) { result.Unavailable++; }
                catch (UnauthorizedAccessException) { result.Unavailable++; }
            }
            return result;
        }
    }
}
