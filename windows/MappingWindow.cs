using System;
using System.Collections.Generic;
using System.Linq;
using System.Windows;
using System.Windows.Automation;
using System.Windows.Controls;
using System.Windows.Controls.Primitives;
using System.Windows.Input;
using System.Windows.Media;

namespace PlayDock
{
    internal sealed class MappingWindow : DockWindow
    {
        public readonly Dictionary<string, Dictionary<string, Key>> Edited;
        readonly UniformGrid rows = new UniformGrid { Columns = 2, VerticalAlignment = VerticalAlignment.Top };
        readonly TextBlock hint = Label("", 14, Muted);
        readonly Dictionary<ConsoleSpec, Button> tabs = new Dictionary<ConsoleSpec, Button>();
        readonly ScrollViewer scroll;
        ConsoleSpec selected;
        ControlBinding listening;

        public MappingWindow(Dictionary<string, Dictionary<string, Key>> original, ConsoleSpec initial)
        {
            Title = "키보드 설정";
            Edited = original.ToDictionary(p => p.Key, p => new Dictionary<string, Key>(p.Value));
            WindowStartupLocation = WindowStartupLocation.CenterOwner;
            Width = Math.Min(910, SystemParameters.WorkArea.Width);
            Height = Math.Min(740, SystemParameters.WorkArea.Height * .94);
            MinWidth = 680;
            MinHeight = 460;
            var root = new DockPanel { Margin = new Thickness(24) };
            Content = root;
            var heading = Label("키보드 설정", 24);
            heading.FontWeight = FontWeights.Bold;
            Place(root, heading, Dock.Top);
            var nav = new UniformGrid { Columns = 6, Margin = new Thickness(0, 18, 0, 14) };
            foreach (var system in ConsoleSpec.All)
            {
                var tab = ActionButton(system.Id, () => Select(system));
                tab.Margin = new Thickness(3);
                tab.ToolTip = system.Name;
                nav.Children.Add(tab);
                tabs.Add(system, tab);
            }
            Place(root, nav, Dock.Top);
            hint.Margin = new Thickness(4, 0, 4, 14);
            Place(root, hint, Dock.Top);
            var footer = new DockPanel { Margin = new Thickness(3, 16, 3, 0), LastChildFill = false };
            Place(footer, ActionButton("이 기종 초기화", () => {
                Edited[selected.Id] = selected.Defaults();
                Select(selected);
            }), Dock.Left);
            Place(footer, ActionButton("저장", () => DialogResult = true, true), Dock.Right);
            var cancel = ActionButton("취소", () => DialogResult = false);
            cancel.Margin = new Thickness(0, 0, 10, 0);
            Place(footer, cancel, Dock.Right);
            Place(root, footer, Dock.Bottom);
            scroll = Scroll(rows);
            root.Children.Add(scroll);
            PreviewKeyDown += Capture;
            Select(initial);
        }

        void Select(ConsoleSpec system)
        {
            selected = system;
            listening = null;
            foreach (var tab in tabs)
            {
                tab.Value.Background = tab.Key == selected ? Accent : Ink;
                tab.Value.Foreground = tab.Key == selected ? Ink : Brushes.White;
            }
            scroll.ScrollToHome();
            Render();
        }

        void Render()
        {
            hint.Foreground = Muted;
            hint.Text = listening == null ? selected.Name + "   ·   변경할 버튼을 선택한 뒤 키를 누르세요." :
                listening.Title + "   ·   키 입력 대기 중      Delete  해제      Esc  취소";
            rows.Children.Clear();
            foreach (var binding in selected.Controls)
            {
                var button = ActionButton("", () => {
                    listening = binding;
                    Keyboard.Focus(tabs[selected]);
                    Render();
                });
                button.HorizontalContentAlignment = HorizontalAlignment.Stretch;
                button.Margin = new Thickness(4);
                button.Padding = new Thickness(16, 8, 9, 8);
                bool active = binding == listening;
                string keyName = active ? "입력 대기" : KeyNames.Display(Edited[selected.Id][binding.Id]);
                AutomationProperties.SetName(button, binding.Title + " · " + keyName);
                var content = new DockPanel();
                var keyText = Label(keyName, 15, active ? Ink : Accent);
                keyText.HorizontalAlignment = HorizontalAlignment.Center;
                var cap = new Border { Background = active ? Accent : Ink, MinWidth = 94,
                    CornerRadius = new CornerRadius(7), Padding = new Thickness(8, 6, 8, 6), Child = keyText };
                Place(content, cap, Dock.Right);
                content.Children.Add(Label(binding.Title, 15));
                button.Content = content;
                rows.Children.Add(button);
            }
        }

        void Capture(object sender, KeyEventArgs args)
        {
            Key key = args.Key == Key.ImeProcessed ? args.ImeProcessedKey : args.Key;
            if (key == Key.Escape)
            {
                args.Handled = true;
                if (listening == null) DialogResult = false;
                else { listening = null; Render(); }
                return;
            }
            if (listening == null || key == Key.System) return;
            args.Handled = true;
            if (args.IsRepeat) return;
            if (key == Key.Delete) key = Key.None;
            var keys = Edited[selected.Id];
            hint.Foreground = ColorBrush("#FFD09A");
            if (KeyNames.Retro(key) == null || Keyboard.Modifiers != ModifierKeys.None)
            {
                hint.Text = "영문, 숫자, 방향키, Enter, Space, Backspace 중 한 키를 누르세요.";
                return;
            }
            var used = selected.Controls.FirstOrDefault(b => b != listening && keys[b.Id] == key);
            if (key != Key.None && used != null)
            {
                hint.Text = KeyNames.Display(key) + " 키는 " + used.Title + "에 지정되어 있습니다. 다른 키를 누르세요.";
                return;
            }
            keys[listening.Id] = key;
            listening = null;
            Render();
        }
    }
}
