using System;
using System.Collections.Generic;
using System.Diagnostics;
using System.IO;
using System.Linq;
using System.Reflection;
using System.Threading;
using System.Threading.Tasks;
using System.Windows;
using System.Windows.Automation;
using System.Windows.Controls;
using System.Windows.Controls.Primitives;
using System.Windows.Input;
using System.Windows.Markup;
using System.Windows.Media;
using System.Windows.Media.Imaging;
using Microsoft.Win32;

namespace PlayDock
{
    internal static class Program
    {
        [STAThread]
        public static void Main()
        {
            bool first;
            using (var mutex = new Mutex(true, @"Local\PlayDock.Windows", out first))
            {
                if (!first)
                {
                    MessageBox.Show("play-dock이 이미 실행 중입니다.", "play-dock");
                    return;
                }
                try
                {
                    var app = new Application();
                    using (var theme = Assembly.GetExecutingAssembly().GetManifestResourceStream("Theme.xaml"))
                        app.Resources = (ResourceDictionary)XamlReader.Load(theme);
                    app.Run(new Launcher());
                }
                catch (Exception error) { MessageBox.Show(error.Message, "play-dock"); }
            }
        }
    }

    internal class DockWindow : Window
    {
        protected static readonly Brush Accent = ColorBrush("#79E5D7");
        protected static readonly Brush Muted = ColorBrush("#A8BBD1");
        protected static readonly Brush Ink = ColorBrush("#0B2030");

        protected DockWindow()
        {
            Background = (Brush)FindResource("Backdrop");
            Foreground = Brushes.White;
            FontFamily = new FontFamily("Segoe UI, Malgun Gothic");
            WindowStartupLocation = WindowStartupLocation.CenterScreen;
            UseLayoutRounding = true;
        }

        protected static Brush ColorBrush(string hex)
        {
            return (Brush)new BrushConverter().ConvertFromString(hex);
        }

        protected static TextBlock Label(string value, double size, Brush brush = null)
        {
            return new TextBlock { Text = value, Foreground = brush ?? Brushes.White,
                FontSize = size, VerticalAlignment = VerticalAlignment.Center,
                TextTrimming = TextTrimming.CharacterEllipsis };
        }

        protected static Button ActionButton(string title, Action action, bool primary = false)
        {
            var button = new Button { Content = title, HorizontalContentAlignment = HorizontalAlignment.Center };
            if (primary) { button.Background = Accent; button.Foreground = Ink; }
            button.Click += (sender, args) => action();
            return button;
        }

        protected static void Place(DockPanel parent, FrameworkElement child, Dock edge)
        {
            DockPanel.SetDock(child, edge);
            parent.Children.Add(child);
        }

        protected static ScrollViewer Scroll(UIElement content)
        {
            return new ScrollViewer { Content = content, VerticalScrollBarVisibility = ScrollBarVisibility.Auto,
                HorizontalScrollBarVisibility = ScrollBarVisibility.Disabled };
        }
    }

    internal sealed class Launcher : DockWindow
    {
        readonly Library library = new Library();
        readonly DockPanel root = new DockPanel { Margin = new Thickness(30, 22, 30, 22) };
        readonly TextBlock status = Label("", 13, Muted);
        readonly ContentControl page = new ContentControl { HorizontalContentAlignment = HorizontalAlignment.Stretch,
            VerticalContentAlignment = VerticalAlignment.Stretch };
        readonly BitmapImage artwork = new BitmapImage();
        readonly Button keyboard;
        readonly Button back;
        readonly TextBlock title = Label("", 25);
        readonly Dictionary<string, double> offsets = new Dictionary<string, double>();
        ConsoleSpec selected;
        ScrollViewer gamesScroll;
        string[] games = new string[0];
        string filter = "";
        int scanId;
        bool running;

        public Launcher()
        {
            Title = "play-dock";
            Width = Math.Min(1380, SystemParameters.WorkArea.Width * 0.93);
            Height = Math.Min(830, SystemParameters.WorkArea.Height * 0.9);
            MinWidth = 780;
            MinHeight = 510;
            Content = root;
            using (var stream = Assembly.GetExecutingAssembly().GetManifestResourceStream("consoles.png"))
            {
                artwork.BeginInit();
                artwork.StreamSource = stream;
                artwork.CacheOption = BitmapCacheOption.OnLoad;
                artwork.EndInit();
                artwork.Freeze();
            }
            var toolbar = new DockPanel { Margin = new Thickness(0, 0, 0, 22) };
            back = ActionButton("‹  게임기", Home);
            back.Margin = new Thickness(0, 0, 16, 0);
            Place(toolbar, back, Dock.Left);
            var menu = ActionButton("⚙", ShowMenu);
            menu.Background = Brushes.Transparent;
            menu.BorderThickness = new Thickness(0);
            menu.FontSize = 24;
            menu.Padding = new Thickness(10, 2, 0, 2);
            menu.ToolTip = "설정 및 게임 추가";
            AutomationProperties.SetName(menu, "설정 메뉴");
            Place(toolbar, menu, Dock.Right);
            keyboard = ActionButton("키보드 설정", EditKeys);
            Place(toolbar, keyboard, Dock.Right);
            title.FontWeight = FontWeights.Bold;
            toolbar.Children.Add(title);
            Place(root, toolbar, Dock.Top);
            status.Margin = new Thickness(0, 18, 0, 0);
            Place(root, status, Dock.Bottom);
            root.Children.Add(page);
            Loaded += (sender, args) => RefreshLibrary();
            Closing += (sender, args) => {
                if (!running) return;
                args.Cancel = true;
                MessageBox.Show(this, "게임을 먼저 종료하세요.", Title);
            };
            PreviewKeyDown += (sender, args) => {
                if (args.Key == Key.Escape && selected != null) { args.Handled = true; Home(); }
                if (args.Key == Key.F5) RefreshLibrary();
            };
            AllowDrop = true;
            Drop += (sender, args) => {
                if (args.Data.GetDataPresent(DataFormats.FileDrop))
                    AddSources((string[])args.Data.GetData(DataFormats.FileDrop));
            };
            Home();
        }

        void ShowMenu()
        {
            var menu = new ContextMenu { Placement = PlacementMode.MousePoint, FontSize = 15 };
            Action<string, Action> add = (name, action) => {
                var item = new MenuItem { Header = name, Padding = new Thickness(10, 7, 18, 7) };
                item.Click += (sender, args) => action();
                menu.Items.Add(item);
            };
            add("목록 새로고침     F5", RefreshLibrary);
            add("등록한 폴더 및 파일", ManageSources);
            add("저장 데이터 폴더", () => {
                Directory.CreateDirectory(Storage.Root);
                Process.Start("explorer.exe", "\"" + Storage.Root + "\"");
            });
            menu.Items.Add(new Separator());
            add("폴더 추가", PickFolder);
            add("파일 추가", PickFiles);
            menu.IsOpen = true;
        }

        void ManageSources()
        {
            var dialog = new Window { Owner = this, WindowStartupLocation = WindowStartupLocation.CenterOwner,
                Width = 630, Height = 380, Title = "등록한 폴더 및 파일", Background = Background };
            var panel = new DockPanel { Margin = new Thickness(18) };
            var list = new ListBox { Background = Ink, Foreground = Brushes.White, FontSize = 15,
                BorderThickness = new Thickness(0), Padding = new Thickness(8), ItemsSource = library.Sources.ToList() };
            var remove = ActionButton("목록에서 제거", () => {
                var path = list.SelectedItem as string;
                if (path == null) return;
                library.Sources.Remove(path);
                if (!Save()) library.Sources.Add(path);
                list.ItemsSource = library.Sources.ToList();
                RefreshLibrary();
            });
            remove.Margin = new Thickness(0, 12, 0, 0);
            Place(panel, remove, Dock.Bottom);
            panel.Children.Add(list);
            dialog.Content = panel;
            dialog.ShowDialog();
        }

        bool Save()
        {
            try { library.Save(); return true; }
            catch (Exception error) { MessageBox.Show(this, error.Message, "설정 저장 실패"); return false; }
        }

        void PickFolder()
        {
            using (var picker = new System.Windows.Forms.FolderBrowserDialog())
            {
                picker.Description = "게임 파일이 있는 폴더를 선택하세요.";
                picker.ShowNewFolderButton = false;
                if (picker.ShowDialog() == System.Windows.Forms.DialogResult.OK)
                    AddSources(new[] { picker.SelectedPath });
            }
        }

        void PickFiles()
        {
            string patterns = string.Join(";", ConsoleSpec.All.SelectMany(c => c.Extensions).Select(e => "*" + e));
            var picker = new OpenFileDialog { Multiselect = true, Filter = "게임 파일|" + patterns };
            if (picker.ShowDialog(this) == true) AddSources(picker.FileNames);
        }

        void AddSources(IEnumerable<string> paths)
        {
            var added = paths.Where(p => Directory.Exists(p) || ConsoleSpec.Identify(p) != null)
                .Where(library.Sources.Add).ToArray();
            if (added.Length == 0) { status.Text = "이미 등록했거나 지원하지 않는 파일입니다."; return; }
            if (!Save()) { library.Sources.ExceptWith(added); return; }
            RefreshLibrary();
        }

        async void RefreshLibrary()
        {
            int current = ++scanId;
            status.Text = "게임 파일 확인 중…";
            string[] sources = library.Sources.ToArray();
            var result = await Task.Run(() => Library.Scan(sources));
            if (current != scanId) return;
            games = result.Games.OrderBy(Path.GetFileName, StringComparer.CurrentCultureIgnoreCase).ToArray();
            if (selected == null) Home();
            else GameList(selected);
            if (result.Unavailable > 0) status.Text = "열 수 없는 등록 경로 " + result.Unavailable + "개 · 설정에서 확인하세요.";
        }

        void Home()
        {
            if (selected != null && gamesScroll != null) offsets[selected.Id] = gamesScroll.VerticalOffset;
            selected = null;
            filter = "";
            back.Visibility = Visibility.Collapsed;
            title.Text = "";
            status.Text = games.Length == 0 ? "게임 폴더나 파일을 이 창으로 끌어오세요." :
                "전체 게임 " + games.Length + "개    ·    F5  새로고침";
            var wrap = new StackPanel { VerticalAlignment = VerticalAlignment.Center };
            var heading = Label("게임기 선택", 24);
            heading.FontWeight = FontWeights.Bold;
            heading.Margin = new Thickness(6, 0, 0, 18);
            wrap.Children.Add(heading);
            var row = new UniformGrid { Rows = 1, Columns = 6 };
            int width = artwork.PixelWidth / 3;
            int height = artwork.PixelHeight / 2;
            foreach (var console in ConsoleSpec.All)
            {
                int index = Array.IndexOf(ConsoleSpec.All, console);
                int count = games.Count(path => ConsoleSpec.Identify(path) == console);
                var card = ActionButton(console.Name, () => GameList(console));
                card.Padding = new Thickness(8, 8, 8, 18);
                card.Margin = new Thickness(5);
                card.HorizontalContentAlignment = HorizontalAlignment.Stretch;
                AutomationProperties.SetName(card, console.Name);
                var column = new StackPanel();
                column.Children.Add(new Image {
                    Source = new CroppedBitmap(artwork, new Int32Rect(index % 3 * width, index / 3 * height, width, height)),
                    Stretch = Stretch.Uniform, MaxHeight = 180
                });
                var name = Label(console.Name, 16);
                name.FontWeight = FontWeights.SemiBold;
                column.Children.Add(new Viewbox { Child = name, StretchDirection = StretchDirection.DownOnly,
                    Height = 27, Margin = new Thickness(0, 12, 0, 4) });
                var summary = Label("게임 " + count + "개", 13, count > 0 ? Accent : Muted);
                summary.HorizontalAlignment = HorizontalAlignment.Center;
                column.Children.Add(summary);
                card.Content = column;
                row.Children.Add(card);
            }
            wrap.Children.Add(row);
            page.Content = wrap;
        }

        void GameList(ConsoleSpec system)
        {
            selected = system;
            back.Visibility = Visibility.Visible;
            title.Text = system.Name;
            status.Text = system.Id == "Switch" ? "Eden    ·    저장 및 실행 설정은 Eden에서 관리합니다." :
                "Esc  게임 종료      F1  메뉴      F2  상태 저장      F4  불러오기" +
                (system.Id == "DS" ? "      마우스  터치 화면" : "");
            var panel = new DockPanel();
            var searchRow = new DockPanel { Margin = new Thickness(0, 0, 0, 16) };
            Place(searchRow, ActionButton("＋ 파일 추가", PickFiles), Dock.Right);
            if (system.Id == "Switch")
            {
                var settings = ActionButton("Eden 설정", () => Play(system, null));
                settings.Margin = new Thickness(0, 0, 10, 0);
                Place(searchRow, settings, Dock.Right);
            }
            Place(searchRow, Label("검색    ", 14, Muted), Dock.Left);
            var search = new TextBox { Text = filter, Margin = new Thickness(0, 0, 16, 0) };
            AutomationProperties.SetName(search, "게임 파일 검색");
            searchRow.Children.Add(search);
            Place(panel, searchRow, Dock.Top);
            gamesScroll = Scroll(null);
            panel.Children.Add(gamesScroll);
            page.Content = panel;
            var paths = games.Where(path => ConsoleSpec.Identify(path) == system).ToArray();
            Action render = () => {
                var matches = paths.Where(path => Path.GetFileName(path).IndexOf(filter, StringComparison.OrdinalIgnoreCase) >= 0).ToList();
                title.Text = system.Name + "   ·   " + matches.Count;
                if (matches.Count == 0)
                {
                    var empty = new StackPanel { HorizontalAlignment = HorizontalAlignment.Center, Margin = new Thickness(0, 90, 0, 0) };
                    empty.Children.Add(Label(paths.Length == 0 ? "게임을 등록하세요" : "검색 결과가 없습니다.", 20));
                    if (paths.Length == 0)
                    {
                        var types = Label(string.Join("   ", system.Extensions), 14, Muted);
                        types.Margin = new Thickness(0, 10, 0, 18);
                        empty.Children.Add(types);
                        empty.Children.Add(ActionButton("폴더 추가", PickFolder, true));
                    }
                    gamesScroll.Content = empty;
                    return;
                }
                var grid = new UniformGrid { Columns = 3, VerticalAlignment = VerticalAlignment.Top };
                foreach (var path in matches)
                {
                    var card = ActionButton("", () => Play(system, path));
                    AutomationProperties.SetName(card, Path.GetFileName(path) + " 실행");
                    card.ToolTip = path;
                    card.Height = 88;
                    card.Margin = new Thickness(4, 5, 4, 5);
                    card.HorizontalContentAlignment = HorizontalAlignment.Stretch;
                    var content = new DockPanel();
                    Place(content, Label("   ▶", 18, Accent), Dock.Right);
                    var labels = new StackPanel();
                    labels.Children.Add(Label(Path.GetFileNameWithoutExtension(path), 16));
                    var folder = Label(Path.GetFileName(Path.GetDirectoryName(path)), 12, Muted);
                    folder.Margin = new Thickness(0, 6, 0, 0);
                    labels.Children.Add(folder);
                    content.Children.Add(labels);
                    card.Content = content;
                    grid.Children.Add(card);
                }
                gamesScroll.Content = grid;
            };
            search.TextChanged += (sender, args) => { filter = search.Text; render(); gamesScroll.ScrollToHome(); };
            render();
            if (offsets.ContainsKey(system.Id)) gamesScroll.ScrollToVerticalOffset(offsets[system.Id]);
        }

        void EditKeys()
        {
            var editor = new MappingWindow(library.Maps, selected ?? ConsoleSpec.All[3]) { Owner = this };
            if (editor.ShowDialog() != true) return;
            var old = library.Maps.ToArray();
            foreach (var pair in editor.Edited) library.Maps[pair.Key] = pair.Value;
            if (!Save()) foreach (var pair in old) library.Maps[pair.Key] = pair.Value;
        }

        async void Play(ConsoleSpec console, string path)
        {
            if (running) return;
            running = true;
            root.IsEnabled = false;
            WindowState previous = WindowState;
            try
            {
                using (Process process = Emulators.Start(console, library.Maps[console.Id], path))
                {
                    WindowState = WindowState.Minimized;
                    await Task.Run(() => process.WaitForExit());
                    WindowState = previous;
                    Activate();
                    string error = Emulators.Failure(console, process.ExitCode);
                    if (error != null) MessageBox.Show(this, error, console.Name);
                }
            }
            catch (Exception error) { MessageBox.Show(this, error.Message, "게임 실행 실패"); }
            finally { WindowState = previous; root.IsEnabled = true; running = false; }
        }
    }
}
