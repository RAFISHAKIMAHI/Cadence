#ifndef BundleDir
  #define BundleDir "..\..\build\windows\x64\runner\Release"
#endif
#ifndef OutputDir
  #define OutputDir "..\..\build\installer"
#endif
#ifndef OutputBaseName
  #define OutputBaseName "Cadence-6.8.1-Windows-x64-Beta-Setup"
#endif

#define AppName "Cadence"
#define AppVerDisplay "6.8.1 Beta"
#define AppExe "cadence.exe"
#define AppUserModelId "com.lostf1sh.cadence"
#define AppUrl "https://github.com/RAFISHAKIMAHI/Cadence"

[Setup]
AppId={{8E3C7D5A-94A2-4B73-9C2F-1F5D6E8A4C21}
AppName={#AppName}
AppVersion={#AppVerDisplay}
AppVerName={#AppName} {#AppVerDisplay}
AppPublisher=RAFISHAKIMAHI
AppPublisherURL={#AppUrl}
AppSupportURL={#AppUrl}/issues
AppUpdatesURL={#AppUrl}/releases
VersionInfoVersion=6.8.1.0
VersionInfoProductName={#AppName}
VersionInfoDescription={#AppName} {#AppVerDisplay} Setup
PrivilegesRequired=lowest
DefaultDirName={userpf}\{#AppName}
DisableDirPage=no
DisableProgramGroupPage=yes
ChangesAssociations=yes
DefaultGroupName={#AppName}
UsePreviousAppDir=yes
ArchitecturesAllowed=x64
ArchitecturesInstallIn64BitMode=x64
MinVersion=10.0.17763
CloseApplications=force
RestartApplications=no
SetupIconFile=..\runner\resources\app_icon.ico
UninstallDisplayIcon={app}\{#AppExe}
UninstallDisplayName={#AppName} {#AppVerDisplay}
WizardStyle=modern
Compression=lzma2/ultra64
LZMAUseSeparateProcess=yes
SolidCompression=yes
OutputDir={#OutputDir}
OutputBaseFilename={#OutputBaseName}

[Languages]
Name: "english"; MessagesFile: "compiler:Default.isl"

[Tasks]
Name: "desktopicon"; Description: "{cm:CreateDesktopIcon}"; GroupDescription: "{cm:AdditionalIcons}"; Flags: unchecked

[InstallDelete]
Type: filesandordirs; Name: "{app}\data"

[Files]
Source: "{#BundleDir}\*"; DestDir: "{app}"; Excludes: "*.pdb,*.lib,*.exp,*.ilk"; Flags: ignoreversion recursesubdirs createallsubdirs

[Icons]
Name: "{autoprograms}\{#AppName}"; Filename: "{app}\{#AppExe}"; AppUserModelID: "{#AppUserModelId}"
Name: "{autodesktop}\{#AppName}"; Filename: "{app}\{#AppExe}"; AppUserModelID: "{#AppUserModelId}"; Tasks: desktopicon

[Registry]
; Optional "Open with Cadence" registration — never overrides user defaults.
Root: HKCU; Subkey: "Software\Classes\Cadence.Audio"; ValueType: string; ValueName: ""; ValueData: "Cadence Audio"; Flags: uninsdeletekey
Root: HKCU; Subkey: "Software\Classes\Cadence.Audio\DefaultIcon"; ValueType: string; ValueName: ""; ValueData: """{app}\{#AppExe}"",0"
Root: HKCU; Subkey: "Software\Classes\Cadence.Audio\shell\open\command"; ValueType: string; ValueName: ""; ValueData: """{app}\{#AppExe}"" ""%1"""
Root: HKCU; Subkey: "Software\Classes\Applications\{#AppExe}"; ValueType: string; ValueName: "FriendlyAppName"; ValueData: "{#AppName}"; Flags: uninsdeletekey
Root: HKCU; Subkey: "Software\Classes\Applications\{#AppExe}\shell\open\command"; ValueType: string; ValueName: ""; ValueData: """{app}\{#AppExe}"" ""%1"""
Root: HKCU; Subkey: "Software\RegisteredApplications"; ValueType: string; ValueName: "Cadence"; ValueData: "Software\Cadence\Capabilities"; Flags: uninsdeletevalue
Root: HKCU; Subkey: "Software\Cadence\Capabilities"; ValueType: string; ValueName: "ApplicationName"; ValueData: "{#AppName}"; Flags: uninsdeletekey
Root: HKCU; Subkey: "Software\Cadence\Capabilities"; ValueType: string; ValueName: "ApplicationDescription"; ValueData: "Play audio files with Cadence"

Root: HKCU; Subkey: "Software\Classes\.mp3\OpenWithProgids"; ValueType: string; ValueName: "Cadence.Audio"; ValueData: ""; Flags: uninsdeletevalue
Root: HKCU; Subkey: "Software\Classes\Applications\{#AppExe}\SupportedTypes"; ValueType: string; ValueName: ".mp3"; ValueData: ""
Root: HKCU; Subkey: "Software\Cadence\Capabilities\FileAssociations"; ValueType: string; ValueName: ".mp3"; ValueData: "Cadence.Audio"

Root: HKCU; Subkey: "Software\Classes\.flac\OpenWithProgids"; ValueType: string; ValueName: "Cadence.Audio"; ValueData: ""; Flags: uninsdeletevalue
Root: HKCU; Subkey: "Software\Classes\Applications\{#AppExe}\SupportedTypes"; ValueType: string; ValueName: ".flac"; ValueData: ""
Root: HKCU; Subkey: "Software\Cadence\Capabilities\FileAssociations"; ValueType: string; ValueName: ".flac"; ValueData: "Cadence.Audio"

Root: HKCU; Subkey: "Software\Classes\.alac\OpenWithProgids"; ValueType: string; ValueName: "Cadence.Audio"; ValueData: ""; Flags: uninsdeletevalue
Root: HKCU; Subkey: "Software\Classes\Applications\{#AppExe}\SupportedTypes"; ValueType: string; ValueName: ".alac"; ValueData: ""
Root: HKCU; Subkey: "Software\Cadence\Capabilities\FileAssociations"; ValueType: string; ValueName: ".alac"; ValueData: "Cadence.Audio"

Root: HKCU; Subkey: "Software\Classes\.wav\OpenWithProgids"; ValueType: string; ValueName: "Cadence.Audio"; ValueData: ""; Flags: uninsdeletevalue
Root: HKCU; Subkey: "Software\Classes\Applications\{#AppExe}\SupportedTypes"; ValueType: string; ValueName: ".wav"; ValueData: ""
Root: HKCU; Subkey: "Software\Cadence\Capabilities\FileAssociations"; ValueType: string; ValueName: ".wav"; ValueData: "Cadence.Audio"

Root: HKCU; Subkey: "Software\Classes\.aiff\OpenWithProgids"; ValueType: string; ValueName: "Cadence.Audio"; ValueData: ""; Flags: uninsdeletevalue
Root: HKCU; Subkey: "Software\Classes\Applications\{#AppExe}\SupportedTypes"; ValueType: string; ValueName: ".aiff"; ValueData: ""
Root: HKCU; Subkey: "Software\Cadence\Capabilities\FileAssociations"; ValueType: string; ValueName: ".aiff"; ValueData: "Cadence.Audio"

Root: HKCU; Subkey: "Software\Classes\.aif\OpenWithProgids"; ValueType: string; ValueName: "Cadence.Audio"; ValueData: ""; Flags: uninsdeletevalue
Root: HKCU; Subkey: "Software\Classes\Applications\{#AppExe}\SupportedTypes"; ValueType: string; ValueName: ".aif"; ValueData: ""
Root: HKCU; Subkey: "Software\Cadence\Capabilities\FileAssociations"; ValueType: string; ValueName: ".aif"; ValueData: "Cadence.Audio"

Root: HKCU; Subkey: "Software\Classes\.opus\OpenWithProgids"; ValueType: string; ValueName: "Cadence.Audio"; ValueData: ""; Flags: uninsdeletevalue
Root: HKCU; Subkey: "Software\Classes\Applications\{#AppExe}\SupportedTypes"; ValueType: string; ValueName: ".opus"; ValueData: ""
Root: HKCU; Subkey: "Software\Cadence\Capabilities\FileAssociations"; ValueType: string; ValueName: ".opus"; ValueData: "Cadence.Audio"

Root: HKCU; Subkey: "Software\Classes\.ogg\OpenWithProgids"; ValueType: string; ValueName: "Cadence.Audio"; ValueData: ""; Flags: uninsdeletevalue
Root: HKCU; Subkey: "Software\Classes\Applications\{#AppExe}\SupportedTypes"; ValueType: string; ValueName: ".ogg"; ValueData: ""
Root: HKCU; Subkey: "Software\Cadence\Capabilities\FileAssociations"; ValueType: string; ValueName: ".ogg"; ValueData: "Cadence.Audio"

Root: HKCU; Subkey: "Software\Classes\.aac\OpenWithProgids"; ValueType: string; ValueName: "Cadence.Audio"; ValueData: ""; Flags: uninsdeletevalue
Root: HKCU; Subkey: "Software\Classes\Applications\{#AppExe}\SupportedTypes"; ValueType: string; ValueName: ".aac"; ValueData: ""
Root: HKCU; Subkey: "Software\Cadence\Capabilities\FileAssociations"; ValueType: string; ValueName: ".aac"; ValueData: "Cadence.Audio"

Root: HKCU; Subkey: "Software\Classes\.m4a\OpenWithProgids"; ValueType: string; ValueName: "Cadence.Audio"; ValueData: ""; Flags: uninsdeletevalue
Root: HKCU; Subkey: "Software\Classes\Applications\{#AppExe}\SupportedTypes"; ValueType: string; ValueName: ".m4a"; ValueData: ""
Root: HKCU; Subkey: "Software\Cadence\Capabilities\FileAssociations"; ValueType: string; ValueName: ".m4a"; ValueData: "Cadence.Audio"

Root: HKCU; Subkey: "Software\Classes\.wv\OpenWithProgids"; ValueType: string; ValueName: "Cadence.Audio"; ValueData: ""; Flags: uninsdeletevalue
Root: HKCU; Subkey: "Software\Classes\Applications\{#AppExe}\SupportedTypes"; ValueType: string; ValueName: ".wv"; ValueData: ""
Root: HKCU; Subkey: "Software\Cadence\Capabilities\FileAssociations"; ValueType: string; ValueName: ".wv"; ValueData: "Cadence.Audio"


[Run]
Filename: "{app}\{#AppExe}"; Description: "{cm:LaunchProgram,{#AppName} {#AppVerDisplay}}"; Flags: nowait postinstall skipifsilent
