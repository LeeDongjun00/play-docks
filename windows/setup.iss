#ifndef Work
#error Run windows/build.ps1 to prepare the installer payload
#endif
#define Retro Work + "\ra\RetroArch-Win64"
[Setup]
AppId=play-dock.windows
AppName=play-dock
AppVersion=0.6.0
DefaultDirName={localappdata}\Programs\play-dock
DisableDirPage=yes
DisableProgramGroupPage=yes
PrivilegesRequired=lowest
ArchitecturesAllowed=x64compatible
ArchitecturesInstallIn64BitMode=x64compatible
MinVersion=10.0.17763
OutputDir=..\dist
OutputBaseFilename=play-dock-windows-x64-setup
Compression=lzma2/fast
SolidCompression=yes
WizardStyle=modern
UninstallDisplayIcon={app}\play-dock.exe
CloseApplications=yes
RestartApplications=no
AppMutex=Local\PlayDock.Windows

[Languages]
Name: "korean"; MessagesFile: "compiler:Languages\Korean.isl"
Name: "english"; MessagesFile: "compiler:Default.isl"

[Tasks]
Name: "desktopicon"; Description: "{cm:CreateDesktopIcon}"

[Dirs]
Name: "{app}\eden\user"; Flags: uninsneveruninstall

[Files]
Source: "{#Work}\play-dock.exe"; DestDir: "{app}"; Flags: ignoreversion
Source: "{#Retro}\retroarch.exe"; DestDir: "{app}\retroarch"; Flags: ignoreversion
Source: "{#Retro}\*.dll"; DestDir: "{app}\retroarch"; Flags: ignoreversion
Source: "{#Retro}\assets\ozone\*"; DestDir: "{app}\retroarch\assets\ozone"; Flags: ignoreversion recursesubdirs
Source: "{#Retro}\assets\xmb\monochrome\*"; DestDir: "{app}\retroarch\assets\xmb\monochrome"; Flags: ignoreversion recursesubdirs
Source: "{#Retro}\assets\COPYING"; DestDir: "{app}\retroarch\assets"; Flags: ignoreversion
Source: "{#Retro}\autoconfig\*"; DestDir: "{app}\retroarch\autoconfig"; Flags: ignoreversion recursesubdirs
Source: "{#Work}\cores\mgba_libretro.dll"; DestDir: "{app}\retroarch\cores"; Flags: ignoreversion
Source: "{#Work}\cores\melondsds_libretro.dll"; DestDir: "{app}\retroarch\cores"; Flags: ignoreversion
Source: "{#Work}\cores\ppsspp_libretro.dll"; DestDir: "{app}\retroarch\cores"; Flags: ignoreversion
Source: "{#Retro}\info\mgba_libretro.info"; DestDir: "{app}\retroarch\info"; Flags: ignoreversion
Source: "{#Retro}\info\melondsds_libretro.info"; DestDir: "{app}\retroarch\info"; Flags: ignoreversion
Source: "{#Retro}\info\ppsspp_libretro.info"; DestDir: "{app}\retroarch\info"; Flags: ignoreversion
Source: "{#Work}\system\PPSSPP\*"; DestDir: "{app}\retroarch\system\PPSSPP"; Flags: ignoreversion recursesubdirs
Source: "{#Work}\eden\eden.exe"; DestDir: "{app}\eden"; Flags: ignoreversion
Source: "{#Work}\eden\LICENSE.txt"; DestDir: "{app}\eden"; Flags: ignoreversion
Source: "{#Work}\eden\LICENSES\*"; DestDir: "{app}\eden\LICENSES"; Flags: ignoreversion recursesubdirs
Source: "..\android\app\src\main\assets\playdock\licenses\*.txt"; DestDir: "{app}\licenses"; Flags: ignoreversion
Source: "Components.txt"; DestDir: "{app}\licenses"; Flags: ignoreversion

[Icons]
Name: "{autoprograms}\play-dock"; Filename: "{app}\play-dock.exe"
Name: "{autodesktop}\play-dock"; Filename: "{app}\play-dock.exe"; Tasks: desktopicon

[Run]
Filename: "{app}\play-dock.exe"; Description: "{cm:LaunchProgram,play-dock}"; Flags: nowait postinstall skipifsilent
