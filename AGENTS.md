# play-dock 개발 경로

코어 하나에 관한 작업은 아래 표의 경로와 [개발 가이드](docs/development.md)에서 시작한다. 공통 런처의 변경은 앱 진입, 게임 등록, 목록 또는 공통 설정에 영향이 있을 때 검토한다.

| 작업 | 먼저 볼 경로 | 빌드 대상 |
| --- | --- | --- |
| NDS 게임 실행, 저장, 아이콘 연결 | `android/app/src/coreNds/` | `Nds` |
| NDS 화면·입력·치트 | `android/app/src/main/java/me/magnum/melonds/ui/emulator/` 및 `android/POKEMON_CHEATS.ko.md` | `Nds` |
| melonDS 네이티브 | `android/app/src/main/cpp/` 및 `android/melonDS-android-lib/` | `Nds` |
| GB·GBC·GBA | `android/app/src/coreGameBoy/` | `GameBoy` |
| PSP | `android/app/src/corePsp/`, 필요 시 `vendor/ppsspp/` | `Psp` |
| Switch | `android/app/src/coreSwitch/`, 필요 시 `android/eden/` | `Switch` |
| 공통 라이브러리 | `android/app/src/main/java/me/magnum/melonds/playdock/` | `All` |

코어별 개발 APK와 테스트는 `scripts/build.ps1 -Core <대상>`을 사용한다. `.build/`, Gradle 출력 디렉터리, 압축된 코어 소스는 해당 파일이 빌드나 진단에 필요한 경우에 읽는다.
