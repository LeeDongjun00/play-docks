# 코어별 개발

통합 APK는 `-Core All`로 빌드합니다. 특정 에뮬레이터를 수정할 때는 아래 프로필을 선택할 수 있습니다. PowerShell 스크립트는 선택한 코어의 네이티브 빌드나 스테이징만 실행하고, Gradle은 해당 코어의 연결 코드와 매니페스트를 포함합니다.

| 프로필 | 주 작업 경로 | 개발 APK | 기기 패키지 |
| --- | --- | --- | --- |
| `Nds` | `android/app/src/coreNds/`, `android/app/src/main/cpp/`, `android/melonDS-android-lib/` | `dist/play-dock-nds-arm64.apk` | `dev.playdock.nds` |
| `GameBoy` | `android/app/src/coreGameBoy/`, `scripts/cores/gameboy.ps1` | `dist/play-dock-gameboy-arm64.apk` | `dev.playdock.gameboy` |
| `Psp` | `android/app/src/corePsp/`, `vendor/ppsspp/`, `scripts/cores/psp.ps1` | `dist/play-dock-psp-arm64.apk` | `dev.playdock.psp` |
| `Switch` | `android/app/src/coreSwitch/`, `android/eden/`, `scripts/cores/switch.ps1` | `dist/play-dock-switch-arm64.apk` | `dev.playdock.switch` |
| `All` | 공통 런처와 전체 코어 | `dist/play-dock-arm64.apk` | `dev.playdock` |

개발 APK는 통합 앱과 나란히 설치됩니다. Android는 패키지별로 등록한 ROM 폴더 권한과 앱 내부 저장 데이터를 관리합니다. 테스트에 필요한 폴더는 개발 APK에서도 등록합니다. 프로필별 Android 빌드 결과는 `android/app/build/core-<프로필>/`에, 통합 결과는 기존 `android/app/build/`에 기록됩니다.

기존 통합 앱의 서명이 다르거나 저장을 분리해 실기기에서 전체 코어를 검증할 때는 `scripts/build.ps1 -Core All -SideBySide`를 사용합니다. 결과는 `dist/play-dock-preview-arm64.apk`, 패키지는 `dev.playdock.preview`입니다. 이 앱에서 테스트용 폴더를 등록하면 됩니다.

## NDS 작업 예시

라이브러리에서 DS 게임을 실행하고 저장 데이터를 가져오는 코드는 `android/app/src/coreNds/java/me/magnum/melonds/playdock/cores/nds/NdsCore.kt`에 있습니다. 에뮬레이터 화면·터치·레이아웃은 `android/app/src/main/java/me/magnum/melonds/ui/emulator/`, DS 치트 화면은 같은 소스 트리의 `ui/cheats/`에서 시작합니다. JNI 연결은 `android/app/src/main/cpp/MelonDSAndroidJNI.cpp`, 코어 엔진은 `android/melonDS-android-lib/src/`에 있습니다. [DS 치트 자료](../android/POKEMON_CHEATS.ko.md)와 [Y700 작업 기록](../android/Y700.ko.md)을 관련 기능의 참고 자료로 사용합니다.

프로젝트 루트에서 실행합니다.

```powershell
pwsh -File scripts/build.ps1 -Core Nds -AndroidSdk C:\path\android-sdk -JavaHome C:\path\jdk-21
pwsh -File scripts/build.ps1 -Core Nds -TestsOnly -AndroidSdk C:\path\android-sdk -JavaHome C:\path\jdk-21
```

`-TestsOnly`는 Gradle 단위 테스트를 실행합니다. Gradle을 직접 실행하거나 IDE에 속성을 전달할 때는 `-Pplaydock.core=nds`를 사용합니다. Game Boy·PSP·Switch 개발 APK의 첫 빌드에는 각 코어 파일을 준비하는 `scripts/build.ps1`을 사용합니다. 속성을 생략하면 통합 프로필을 사용합니다. 빌드 도구 버전은 [README](../README.md)에 있습니다. NDS와 Game Boy는 Android SDK의 NDK 28과 CMake 3.22.1을 사용합니다. PSP는 NDK 29와 PSP용 CMake를 사용하며 SDK가 다르면 `-PspSdk`를 전달합니다. Switch 프로필은 제공된 Eden 네이티브 라이브러리의 해시를 확인하고 Android 프런트엔드를 빌드합니다.

PSP 네이티브 디버깅에는 `.build/ppsspp-arm64/libppsspp_jni.so`의 심볼을 사용합니다. APK에는 PSP NDK로 심볼을 정리한 파일을 넣습니다.

## NDS만 받아서 작업하기

Git의 부분 클론과 sparse checkout을 함께 사용하면 NDS 작업에 필요한 경로를 먼저 받을 수 있습니다. 아래 명령은 이 프로필 구성이 포함된 브랜치에서 사용합니다.

```sh
git clone --filter=blob:none --sparse https://github.com/LeeDongjun00/play-docks.git
cd play-docks
git sparse-checkout set android/app android/buildSrc android/common android/gradle android/masterswitch android/melonDS-android-lib android/rcheevos-api scripts docs
```

## 공통 경계

- `EmulatorCore`와 `CoreRegistry`는 선택된 코어를 런처에 연결합니다. 각 코어는 자신의 `src/core…/`에서 게임 실행, 설정 화면, 아이콘 읽기 또는 저장 가져오기처럼 자신이 제공하는 동작을 등록합니다.
- 공통 라이브러리는 문서 접근, ROM 기종 확인, 카드 목록과 정렬을 관리합니다. DS 기반 Android 셸의 Kotlin·리소스는 현재 모든 프로필에서 공유합니다. 다른 코어의 개발 APK는 melonDS 네이티브 라이브러리와 DS 전용 화면 진입점을 제외합니다.
- `scripts/verify-apk.py`는 프로필의 ARM64 코어와 JNI 심볼, ELF 정렬 및 네이티브 의존성을 검사합니다. 다른 코어가 포함되거나 필요한 코어가 빠지면 빌드가 실패합니다.
- 홈의 **게임 버튼·화면 배치**는 선택한 기종을 해당 코어의 `layouts(context, system)`으로 전달합니다. GB 계열은 `coreGameBoy`의 배치와 터치 판정을 함께 사용합니다. DS·PSP·Switch 편집과 저장은 각각 melonDS·PPSSPP·Eden에서 관리합니다.
