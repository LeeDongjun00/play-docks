<!-- s-mile:app-icon v1 -->
<img src="./smile-app-icon.png" alt="앱 아이콘" width="72" height="72" />

# play-dock

Lenovo Legion Y700 5세대용 Android 앱과 Windows x64용 게임 런처입니다. 첫 화면 중앙에서 게임기를 선택하면 해당 기종의 게임 목록이 열립니다.

## Windows 설치와 키보드 설정

1. [Windows x64 설치 프로그램](dist/play-dock-windows-x64-setup.exe)을 실행합니다. 현재 사용자 계정에 설치되며 시작 메뉴에 play-dock이 추가됩니다. Windows에서 앱 제어 정책으로 차단되면 관리자에게 설치 프로그램, 런처 및 코어의 실행 승인을 요청합니다.
2. PC에 있는 게임 파일이나 폴더를 창으로 끌어오거나 톱니바퀴에서 추가합니다. 압축을 푼 파일을 사용합니다. ISO·CHD는 PSP로 분류합니다. Android의 목록과 저장 데이터는 자동으로 동기화되지 않습니다.
3. **키보드 설정**에서 게임기를 선택하고 변경할 버튼을 클릭한 뒤 원하는 키를 누릅니다. 영문자, 숫자열, 방향키, Enter, Space, Backspace를 지원합니다. Delete로 할당을 지우거나 Esc로 입력을 취소합니다. 같은 기종 내 중복은 허용하지 않습니다. **이 기종 초기화**는 선택한 탭에만 적용됩니다. **저장**을 누르면 다음 게임 실행부터 반영됩니다.
4. 게임기를 선택하고 게임 카드를 클릭합니다. GB·GBC·GBA는 mGBA, DS는 melonDS DS, PSP는 PPSSPP를 RetroArch로 실행합니다. F1은 메뉴, F2는 상태 저장, F4는 불러오기, Esc는 종료입니다. Switch는 **Eden 설정**에서 초기 설정을 마친 후 실행합니다. 게임 시작 시 Eden의 1번 플레이어 키 배치에 play-dock 설정이 적용됩니다.

게임, BIOS, 키, 펌웨어는 포함하지 않습니다. 목록과 키 배치는 `%LOCALAPPDATA%\play-dock\library.xml`, RetroArch 저장 파일은 같은 폴더의 기종별 하위 폴더, Switch 데이터는 설치 폴더의 `eden\user`에 보관합니다.

PowerShell에서 `.\windows\build.ps1`을 실행하면 런처와 설치 프로그램을 빌드합니다. `-LauncherOnly`는 런처만 빌드하고 `-Offline`은 `.build\pc`에 보관한 패키지를 사용합니다. 매일 갱신되는 코어의 해시가 달라지면 빌드가 중단되므로 기존 캐시를 보관하세요. `-SigningThumbprint`에 승인된 코드 서명 인증서 지문을 지정하면 런처와 설치 프로그램을 서명합니다. 타사 실행 파일과 코어는 원본을 유지합니다.

## Android 설치와 실행

1. [play-dock ARM64 APK](dist/play-dock-arm64.apk)를 태블릿에 설치합니다. ADB를 사용할 때는 기기를 지정해 `adb -s DEVICE install -r dist/play-dock-arm64.apk`를 실행합니다.
2. 첫 화면 오른쪽 위의 톱니바퀴를 눌러 메뉴 하단의 **폴더 추가** 또는 **파일 추가**를 선택합니다. 폴더·파일 접근이 취소되면 같은 메뉴의 **등록한 폴더 및 파일**에서 해당 항목을 제거하고 다시 등록합니다.
3. 게임기를 선택하고 게임 카드의 재생 아이콘을 누릅니다. Nintendo DS ROM과 PSP PBP 파일에 내장된 아이콘이 있으면 카드에 표시합니다. 화면 왼쪽 위 화살표나 Android 뒤로 가기로 게임기 선택 화면에 돌아옵니다. ISO·CHD의 기종이 모호할 때는 톱니바퀴 메뉴의 **기종 확인**에서 **PSP로 지정**할 수 있습니다.
4. 톱니바퀴의 **게임 버튼·화면 배치**에서 기종을 선택합니다. DS는 melonDS의 기존 레이아웃 목록, PSP는 PPSSPP의 터치 배치, Switch는 Eden의 오버레이 편집기를 엽니다. GB·GBC·GBA는 구성 요소를 끌어 옮기고 크기를 조절한 뒤 **저장**합니다. 기종마다 배치를 따로 저장하며 L/R은 GBA에 표시합니다.
5. DS의 BIOS와 입력 매핑은 **DS 입력·BIOS 및 저장 설정**에서, Switch의 키·펌웨어·드라이버는 **Switch 키·펌웨어·드라이버**에서 지정합니다.

게임 카드를 길게 눌러 다른 위치에 놓으면 기종별로 순서가 저장됩니다. 검색 결과와 **즐겨찾기**에서 순서를 바꾸면 화면에 표시된 카드들의 자리만 바뀝니다. **최근**은 실행 시간순으로 표시합니다.

| 기종 | 코어 | 통합된 실행 기능 |
| --- | --- | --- |
| GB·GBC·GBA | mGBA 0.10.5 | 영상·오디오, 터치와 게임패드, 일시정지, 배터리 저장, 저장 상태 슬롯 5개, ZIP 안의 ROM 등록 |
| Nintendo DS | melonDS Android Y700 | 기존 DS 두 화면·레이아웃, 마이크·터치·게임패드, 배속, 저장 상태, ROM 식별 기반 치트·진동 |
| PSP | PPSSPP 1.20.4 Y700 | 기존 PPSSPP 실행 화면, 게임별 설정과 Y700 초기 프로필, PPSSPP의 게임패드·터치·저장 관리 |
| Nintendo Switch 1 | Eden Y700 | Eden 실행 화면과 입력, 프로필·키·펌웨어·GPU 드라이버 관리. Android 13 이상, 4 KiB 페이지, Vulkan 1.1 이상 |
| PS3 | ARMSX3 검토 | [라이선스와 출처](docs/sources.md)에 별도 앱 연동 평가 기록 |

## 저장 데이터

- **GB·GBC·GBA 및 DS**는 게임 상세의 **게임 저장 가져오기**에서 기존 배터리 저장을 복사합니다. 이미 내용이 있는 저장은 보존합니다. 공통 런처는 ROM 내용의 SHA-256으로 게임을 구분합니다. 동일한 DS ROM을 옮기거나 이름을 바꿔도 일반 저장, 상태 슬롯과 미리보기를 다시 사용합니다.
- **이전 버전의 DS 저장**이 있다면 ROM을 옮기기 전에 업데이트된 런처에서 원래 위치의 ROM을 한 번 실행하세요. 그때 기존 저장 폴더와 ROM 내용을 연결합니다. 이미 별개로 플레이한 복사본에 각각 저장이 있으면 각 원래 위치의 진행을 유지합니다. DS 전용 라이브러리 자체의 저장 경로 설정도 계속 사용할 수 있습니다.
- **PSP**는 최신 Android에서 처음 실행할 때 앱 전용 외부 저장소를 메모리스틱으로 사용합니다. 게임이 만든 저장은 그 안의 `PSP/SAVEDATA`에 있습니다. PPSSPP에서 이미 선택한 메모리스틱 폴더는 그대로 사용합니다. 다른 앱의 진행을 가져오려면 그 앱에서 내보낸 메모리스틱 폴더를 PPSSPP 설정에서 선택합니다.
- **Switch** 데이터는 새 패키지의 앱 전용 `eden` 디렉터리에 있습니다. Eden의 데이터 관리 및 펌웨어 설치 메뉴를 사용합니다. 저장 상태와 가져오기는 코어 버전에 따라 달라집니다.
- APK에는 상용 게임, BIOS, 사용자 콘솔 키, 펌웨어, 기존 앱의 사용자 데이터가 들어 있지 않습니다. mGBA와 melonDS의 배포 가능한 자체 코어 코드와 내장 부팅 구현은 소스에 포함됩니다.

## Windows 재빌드

JDK 21, Python 3.12, Android 플랫폼 37.0 및 Build Tools 37.0.0, CMake 3.22.1, NDK 28.0.13004108과 29.0.14206865가 필요합니다. Gradle 래퍼는 9.7.1이며 프로젝트의 Android Gradle Plugin 버전은 9.3.1입니다. PSP NDK가 다른 SDK에 있으면 `-PspSdk`로 지정합니다.

`pwsh -File scripts/build.ps1 -AndroidSdk C:\path\android-sdk -JavaHome C:\path\jdk-21`

스크립트는 mGBA·PPSSPP를 소스에서 빌드하고, 제공된 Eden 네이티브 바이너리의 SHA-256을 확인합니다. Android 프런트엔드와 melonDS를 빌드한 뒤 단위 테스트, 서명, ZIP 정렬 및 ELF 검사를 거쳐 `dist`에 APK와 SHA-256 파일을 기록합니다. `-Offline`은 이미 준비된 Gradle 캐시가 있을 때 사용합니다. `-Lint`는 전체 Lint를 추가합니다.

개발 서명 키는 빌드 시 `.build/android-user/debug.keystore`에 생성됩니다. 같은 설치를 업데이트하려면 해당 키를 유지해야 합니다. 대응 소스 ZIP에는 개발 키가 포함되지 않습니다.

[코어별 개발 가이드](docs/development.md)에서 NDS·Game Boy·PSP·Switch 전용 빌드, 수정 시작점과 부분 체크아웃 방법을 확인할 수 있습니다.

[코어 버전·출처·라이선스](docs/sources.md) · [검증 결과](docs/verification.md)
