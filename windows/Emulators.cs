using System;
using System.Collections.Generic;
using System.Diagnostics;
using System.IO;
using System.Linq;
using System.Text;
using System.Windows.Input;

namespace PlayDock
{
    internal static class Emulators
    {
        static string Quote(string value) { return "\"" + value + "\""; }

        public static Process Start(ConsoleSpec system, Dictionary<string, Key> keys, string game)
        {
            bool setup = system.Id == "Switch" && game == null;
            if (!setup && !File.Exists(game)) throw new FileNotFoundException("게임 파일을 찾을 수 없습니다. 목록을 새로고침하세요.");
            var launch = setup ? new ProcessStartInfo(Path.Combine(Storage.Base, "eden", "eden.exe")) :
                system.Id == "Switch" ? Eden.Configure(keys, game) : Retro(system, keys, game);
            launch.UseShellExecute = false;
            launch.WorkingDirectory = Path.GetDirectoryName(launch.FileName);
            return Process.Start(launch);
        }

        static ProcessStartInfo Retro(ConsoleSpec system, Dictionary<string, Key> keys, string game)
        {
            var config = new StringBuilder();
            Action<string, string> set = (name, value) => config.AppendLine(name + " = " + Quote(value));
            string runtime = Path.Combine(Storage.Base, "retroarch");
            string data = Path.Combine(Storage.Root, system.Id);
            string configFile = Path.Combine(data, "keyboard.cfg");
            string log = Path.Combine(data, "last.log");
            string saves = Path.Combine(data, "saves");
            string states = Path.Combine(data, "states");
            Directory.CreateDirectory(saves);
            Directory.CreateDirectory(states);
            set("savefile_directory", saves);
            set("savestate_directory", states);
            set("system_directory", Path.Combine(runtime, "system"));
            set("assets_directory", Path.Combine(runtime, "assets"));
            set("libretro_info_path", Path.Combine(runtime, "info"));
            set("core_options_path", Path.Combine(data, "core-options.cfg"));
            set("global_core_options", "true");
            set("config_save_on_exit", "false");
            set("menu_show_start_screen", "false");
            set("menu_driver", "ozone");
            set("video_driver", "d3d11");
            set("video_windowed_fullscreen", "true");
            set("video_window_auto_width_max", "1280");
            set("video_window_auto_height_max", "850");
            set("video_scale", system.Id == "PSP" ? "2" : "3");
            set("input_driver", "dinput");
            set("quit_press_twice", "false");
            set("input_exit_emulator", "escape");
            set("input_menu_toggle", "f1");
            set("input_save_state", "f2");
            set("input_load_state", "f4");
            set("savestate_auto_save", "false");
            set("savestate_auto_load", "false");
            set("autosave_interval", "10");
            foreach (var name in new[] { "toggle_fullscreen", "toggle_fast_forward", "hold_fast_forward",
                "shader_next", "shader_prev", "rewind", "movie_record_toggle", "pause_toggle", "frame_advance",
                "reset", "cheat_index_plus", "cheat_index_minus", "cheat_toggle", "slowmotion",
                "netplay_flip_players", "netplay_chat", "ai_service", "game_focus_toggle", "turbo" })
                set("input_" + name, "nul");
            foreach (var id in new[] { "up", "down", "left", "right", "a", "b", "x", "y", "select", "start",
                "l", "r", "l2", "r2", "l3", "r3", "l_x_plus", "l_x_minus", "l_y_plus", "l_y_minus" })
            {
                Key key;
                set("input_player1_" + id, keys.TryGetValue(id, out key) ? KeyNames.Retro(key) : "nul");
            }
            Storage.Write(configFile, config.ToString());
            string core = Path.Combine(runtime, "cores", system.Core + "_libretro.dll");
            if (!File.Exists(core)) throw new FileNotFoundException("실행 코어가 누락됐습니다. 설치 프로그램을 다시 실행하세요.");
            Storage.Write(log, "");
            return new ProcessStartInfo(Path.Combine(runtime, "retroarch.exe"),
                "--verbose --log-file " + Quote(log) +
                " -c " + Quote(configFile) + " -L " + Quote(core) + " " + Quote(game));
        }

        public static string Failure(ConsoleSpec system, int exitCode)
        {
            string message = "실행 중 오류가 발생했습니다. 게임 파일과 코어 설정을 확인하세요.\n종료 코드 " + exitCode;
            if (system.Id == "Switch") return exitCode == 0 ? null : message;
            string log = Path.Combine(Storage.Root, system.Id, "last.log");
            if (File.Exists(log))
            {
                foreach (string line in File.ReadLines(log).Take(100))
                    if (line.IndexOf("Application Control policy", StringComparison.OrdinalIgnoreCase) >= 0 ||
                        line.Contains("애플리케이션 제어 정책"))
                        return "Windows 앱 제어 정책이 " + system.Core + " 코어를 차단했습니다. 관리자에게 실행 승인을 요청하세요.\n" + log;
            }
            return exitCode == 0 ? null : message + "\n" + log;
        }
    }

    internal static class Eden
    {
        static string Keyboard(Key key)
        {
            return key == Key.None ? "[empty]" : "engine:keyboard,code:" + KeyNames.Qt(key) + ",toggle:0";
        }

        static string Stick(Dictionary<string, Key> keys, string side)
        {
            var parts = new List<string> { "engine:analog_from_button" };
            string[] directions = { "up", "down", "left", "right" };
            string[] axes = { "_y_minus", "_y_plus", "_x_minus", "_x_plus" };
            for (int i = 0; i < directions.Length; i++)
            {
                string nested = Keyboard(keys[side + axes[i]]).Replace(":", "$0").Replace(",", "$1");
                parts.Add(directions[i] + ":" + nested);
            }
            return string.Join(",", parts);
        }

        public static ProcessStartInfo Configure(Dictionary<string, Key> keys, string game)
        {
            string root = Path.Combine(Storage.Base, "eden");
            string path = Path.Combine(root, "user", "config", "qt-config.ini");
            var values = new Dictionary<string, string>();
            foreach (string button in new[] { "a", "b", "x", "y", "l", "r", "zl", "zr", "lstick", "rstick" })
                values["button_" + button] = Keyboard(keys[button]);
            foreach (string direction in new[] { "up", "down", "left", "right" })
                values["button_d" + direction] = Keyboard(keys[direction]);
            values["button_plus"] = Keyboard(keys["start"]);
            values["button_minus"] = Keyboard(keys["select"]);
            values["lstick"] = Stick(keys, "l");
            values["rstick"] = Stick(keys, "r");

            var lines = File.Exists(path) ? File.ReadAllLines(path).ToList() : new List<string>();
            int section = lines.FindIndex(s => s.Trim() == "[Controls]");
            if (section < 0)
            {
                section = lines.Count;
                lines.Add("[Controls]");
            }
            var bindings = new Dictionary<string, string>();
            foreach (var pair in values)
            {
                string key = "player_0_" + pair.Key;
                bindings[key + @"\default"] = "false";
                bindings[key] = "\"" + pair.Value + "\"";
            }
            int index = section + 1;
            while (index < lines.Count && !lines[index].TrimStart().StartsWith("["))
            {
                var name = lines[index].Split('=')[0].Trim();
                if (bindings.ContainsKey(name)) lines.RemoveAt(index);
                else index++;
            }
            lines.InsertRange(section + 1, bindings.Select(pair => pair.Key + "=" + pair.Value));
            Storage.Write(path, string.Join(Environment.NewLine, lines) + Environment.NewLine);
            return new ProcessStartInfo(Path.Combine(root, "eden.exe"), "-g \"" + game + "\"");
        }
    }
}
