using System;
using System.Collections.Generic;
using System.Linq;
using System.Windows.Input;

namespace PlayDock
{
    internal sealed class ControlBinding
    {
        public readonly string Id;
        public readonly string Title;
        public readonly Key DefaultKey;

        public ControlBinding(string id, string title, Key key)
        {
            Id = id;
            Title = title;
            DefaultKey = key;
        }
    }

    internal sealed class ConsoleSpec
    {
        public static readonly ConsoleSpec[] All = {
            new ConsoleSpec("GB", "Game Boy", "mgba", ".gb"),
            new ConsoleSpec("GBC", "Game Boy Color", "mgba", ".gbc"),
            new ConsoleSpec("GBA", "Game Boy Advance", "mgba", ".gba"),
            new ConsoleSpec("DS", "Nintendo DS", "melondsds", ".nds .dsi .ids"),
            new ConsoleSpec("PSP", "PSP", "ppsspp", ".iso .cso .chd .pbp"),
            new ConsoleSpec("Switch", "Nintendo Switch", "eden", ".xci .nsp .nro")
        };

        public readonly string Id;
        public readonly string Name;
        public readonly string Core;
        public readonly string[] Extensions;
        public readonly List<ControlBinding> Controls = new List<ControlBinding>();

        ConsoleSpec(string id, string name, string core, string extensions)
        {
            Id = id;
            Name = name;
            Core = core;
            Extensions = extensions.Split(' ');
            bool psp = id == "PSP";
            bool hybrid = id == "Switch";
            Add("up", "방향키 ↑", Key.Up);
            Add("down", "방향키 ↓", Key.Down);
            Add("left", "방향키 ←", Key.Left);
            Add("right", "방향키 →", Key.Right);
            Add("a", psp ? "○ 동그라미" : "A", Key.X);
            Add("b", psp ? "× 엑스" : "B", Key.Z);
            if (id == "DS" || psp || hybrid)
            {
                Add("x", psp ? "△ 세모" : "X", Key.S);
                Add("y", psp ? "□ 네모" : "Y", Key.A);
            }
            if (id != "GB" && id != "GBC")
            {
                Add("l", "L", Key.Q);
                Add("r", "R", Key.W);
            }
            Add("start", hybrid ? "＋" : "START", Key.Return);
            Add("select", hybrid ? "－" : "SELECT", Key.Back);
            if (psp || hybrid)
            {
                AddStick("l", hybrid ? "왼쪽 스틱" : "아날로그", Key.I, Key.K, Key.J, Key.L);
            }
            if (hybrid)
            {
                Add("zl", "ZL", Key.E);
                Add("zr", "ZR", Key.R);
                Add("lstick", "왼쪽 스틱 누르기", Key.C);
                Add("rstick", "오른쪽 스틱 누르기", Key.V);
                AddStick("r", "오른쪽 스틱", Key.T, Key.G, Key.F, Key.H);
            }
        }

        void Add(string id, string label, Key key)
        {
            Controls.Add(new ControlBinding(id, label, key));
        }

        void AddStick(string side, string title, Key up, Key down, Key left, Key right)
        {
            Add(side + "_y_minus", title + " ↑", up);
            Add(side + "_y_plus", title + " ↓", down);
            Add(side + "_x_minus", title + " ←", left);
            Add(side + "_x_plus", title + " →", right);
        }

        public Dictionary<string, Key> Defaults()
        {
            return Controls.ToDictionary(c => c.Id, c => c.DefaultKey);
        }

        public static ConsoleSpec Identify(string file)
        {
            string extension = System.IO.Path.GetExtension(file);
            return All.FirstOrDefault(c => c.Extensions.Contains(extension, StringComparer.OrdinalIgnoreCase));
        }
    }

    internal static class KeyNames
    {
        public static string Display(Key key)
        {
            switch (key)
            {
                case Key.Return: return "Enter";
                case Key.Back: return "Backspace";
                case Key.Left: return "←";
                case Key.Right: return "→";
                case Key.Up: return "↑";
                case Key.Down: return "↓";
                case Key.None: return "미지정";
            }
            if (key >= Key.D0 && key <= Key.D9) return (key - Key.D0).ToString();
            return key.ToString();
        }

        public static string Retro(Key key)
        {
            if (key >= Key.A && key <= Key.Z) return key.ToString().ToLowerInvariant();
            if (key >= Key.D0 && key <= Key.D9) return "num" + (key - Key.D0);
            switch (key)
            {
                case Key.Return: return "enter";
                case Key.Back: return "backspace";
                case Key.Space: return "space";
                case Key.Up: case Key.Down: case Key.Left: case Key.Right:
                    return key.ToString().ToLowerInvariant();
                case Key.None: return "nul";
                default: return null;
            }
        }

        public static int Qt(Key key)
        {
            switch (key)
            {
                case Key.Left: return 0x1000012;
                case Key.Up: return 0x1000013;
                case Key.Right: return 0x1000014;
                case Key.Down: return 0x1000015;
                case Key.Return: return 0x1000004;
                case Key.Back: return 0x1000003;
                default: return KeyInterop.VirtualKeyFromKey(key);
            }
        }
    }
}
