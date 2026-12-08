# play-dock

Lenovo Legion Y700 5세대를 대상으로 한 Android 통합 에뮬레이터입니다. 첫 화면 중앙에서 게임기를 선택하면 해당 기종의 게임 목록 화면이 열립니다. 같은 APK 안에서 코어를 실행합니다.

## 설치와 실행

1. [play-dock ARM64 APK](dist/play-dock-arm64.apk)를 태블릿에 설치합니다. ADB를 사용할 때는 기기를 지정해 `adb -s DEVICE install -r dist/play-dock-arm64.apk`를 실행합니다.
2. 첫 화면 오른쪽 위의 톱니바퀴를 눌러 메뉴 하단의 **폴더 추가** 또는 **파일 추가**를 선택합니다. 폴더·파일 접근이 취소되면 같은 메뉴의 **등록한 폴더 및 파일**에서 해당 항목을 제거하고 다시 등록합니다.
3. 게임기를 선택하고 게임 카드의 재생 아이콘을 누릅니다. Nintendo DS ROM과 PSP PBP 파일에 내장된 아이콘이 있으면 카드에 표시합니다. 화면 왼쪽 위 화살표나 Android 뒤로 가기로 게임기 선택 화면에 돌아옵니다. ISO·CHD의 기종이 모호할 때는 톱니바퀴 메뉴의 **기종 확인**에서 **PSP로 지정**할 수 있습니다.
4. DS의 BIOS·입력·레이아웃은 **설정 → DS 레이아웃·입력·BIOS 및 저장 설정**에서 관리합니다. Switch의 사용자 보유 키·펌웨어·드라이버는 **설정 → Switch 키·펌웨어·드라이버**에서 지정합니다.

게임 카드를 길게 눌러 다른 위치에 놓으면 기종별로 순서가 저장됩니다. 검색 결과와 **즐겨찾기**에서 순서를 바꾸면 화면에 표시된 카드들의 자리만 바뀝니다. **최근**은 실행 시간순으로 표시합니다.

| 기종 | 코어 | 통합된 실행 기능 |
| --- | --- | --- |
| GB·GBC·GBA | mGBA 0.10.5 | 영상·오디오, 터치와 게임패드, 일시정지, 배터리 저장, 저장 상태 슬롯 5개, ZIP 안의 ROM 등록 |
| Nintendo DS | melonDS Android Y700 | 기존 DS 두 화면·레이아웃, 마이크·터치·게임패드, 배속, 저장 상태, ROM 식별 기반 치트·진동 |
| PSP | PPSSPP 1.20.4 Y700 | 기존 PPSSPP 실행 화면, 게임별 설정과 Y700 초기 프로필, PPSSPP의 게임패드·터치·저장 관리 |
| Nintendo Switch 1 | Eden Y700 | Eden 실행 화면과 입력, 프로필·키·펌웨어·GPU 드라이버 관리. Android 13 이상, 4 KiB 페이지, Vulkan 1.1 이상 |
| PS3 | ARMSX3 검토 | [라이선스와 출처](docs/sources.md)에 별도 앱 연동 평가 기록 |

## 저장 데이터

- **GB·GBC·GBA 및 DS**는 게임 상세의 **게임 저장 가져오기**에서 기존 배터리 저장을 복사합니다. 대상에 저장이 있으면 가져오기를 중단합니다. mGBA 저장 경로는 ROM 내용의 SHA-256으로 구분합니다. 공통 라이브러리에서 실행한 DS 게임은 등록한 URI별 앱 내부 경로에 일반 저장과 저장 상태를 나눠 기록합니다. DS 전용 라이브러리는 melonDS 설정의 저장 경로를 사용합니다.
- **PSP**는 PPSSPP의 메모리스틱 설정으로 사용자가 복사해 둔 메모리스틱 폴더를 선택할 수 있습니다. 기존 앱의 메모리스틱에서 `PSP/SAVEDATA` 등을 먼저 내보냅니다.
- **Switch** 데이터는 새 패키지의 앱 전용 `eden` 디렉터리에 있습니다. Eden의 데이터 관리 및 펌웨어 설치 메뉴를 사용합니다. 저장 상태와 가져오기는 코어 버전에 따라 달라집니다.
- APK에는 상용 게임, BIOS, 사용자 콘솔 키, 펌웨어, 기존 앱의 사용자 데이터가 들어 있지 않습니다. mGBA와 melonDS의 배포 가능한 자체 코어 코드와 내장 부팅 구현은 소스에 포함됩니다.

## Windows 재빌드

JDK 21, Python 3.12, Android 플랫폼 37.0 및 Build Tools 37.0.0, CMake 3.22.1, NDK 28.0.13004108과 29.0.14206865가 필요합니다. Gradle 래퍼는 9.7.1이며 프로젝트의 Android Gradle Plugin 버전은 9.3.1입니다. PSP NDK가 다른 SDK에 있으면 `-PspSdk`로 지정합니다.

`pwsh -File scripts/build.ps1 -AndroidSdk C:\path\android-sdk -JavaHome C:\path\jdk-21`

스크립트는 mGBA·PPSSPP를 소스에서 빌드하고, 제공된 Eden 네이티브 바이너리의 SHA-256을 확인합니다. Android 프런트엔드와 melonDS를 빌드한 뒤 단위 테스트, 서명, ZIP 정렬 및 ELF 검사를 거쳐 `dist`에 APK와 SHA-256 파일을 기록합니다. `-Offline`은 이미 준비된 Gradle 캐시가 있을 때 사용합니다. `-Lint`는 전체 Lint를 추가합니다.

개발 서명 키는 빌드 시 `.build/android-user/debug.keystore`에 생성됩니다. 같은 설치를 업데이트하려면 해당 키를 유지해야 합니다. 대응 소스 ZIP에는 개발 키가 포함되지 않습니다.

[코어별 개발 가이드](docs/development.md)에서 NDS·Game Boy·PSP·Switch 전용 빌드, 수정 시작점과 부분 체크아웃 방법을 확인할 수 있습니다.

[코어 버전·출처·라이선스](docs/sources.md) · [검증 결과](docs/verification.md)
