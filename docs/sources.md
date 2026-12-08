# 코어와 대응 소스

## 게임기 이미지

내장 ImageGen으로 만든 게임기 스프라이트 시트는 `android/app/src/main/assets/playdock/console-shelf.png`에 있습니다. 앱은 한 장을 여섯 구역으로 나누어 표시합니다.

생성 프롬프트

> Use case: product-mockup. Make one transparent PNG sprite sheet for a premium Android game-console library. Exactly six recognizable clean studio hardware illustrations in a perfectly aligned 3-column by 2-row contact sheet, equal cells, wide margins between all devices, fully visible and centered independently in each cell. Top row left to right: gray classic vertical original Game Boy with olive screen and dark magenta buttons, atomic purple vertical Game Boy Color handheld, glacier blue horizontal original Game Boy Advance. Bottom row left to right: white open Nintendo DS Lite with two visible black displays and hinge, black PlayStation Portable with one wide display and circular controls, original Nintendo Switch with cyan left and coral right Joy-Con and dark display. Consistent straight-on or subtle high three-quarter product shots, clean cool edge lighting, crisp contours, softly shaded plastic, subtle unlettered screen reflections. Dark glass display panels with no graphics. The six devices have the same small visual scale relative to their independent cells and generous empty area around them. Genuine transparent background across the entire canvas. No tables, no scenery, no graphic layout boxes, no text, no labels, no watermarks, no logos. All six distinct devices and their positions are essential.

| 구성요소 | 기준 | 라이선스·빌드 |
| --- | --- | --- |
| melonDS Android Y700 | `aaf263d233e65c348d5830db32c593f8b7a8e4c9` + 로컬 수정 180개 상태 항목 | GPL-3.0. 로컬 작업 트리, 리소스 및 서브모듈의 소스에서 재빌드했습니다. |
| melonDS 코어 | `431ab4bd0003c4356e25fce89640ae1004579b9b` + `src/AREngine.h` 작업 트리 수정 | GPL-3.0-or-later. 서브모듈 소스 및 라이선스는 `android/melonDS-android-lib`에 있습니다. |
| mGBA | 0.10.5, `26b7884bc25a5933960f3cdcd98bac1ae14d42e2` | MPL-2.0. `vendor/mgba-0.10.5.tar.gz`에서 libretro 변형을 빌드했습니다. |
| PPSSPP Y700 | 1.20.4, `fa50bb1976065c4f8b1b47af227d367fe9771555` + 로컬 수정 12개 상태 항목 | GPL-2.0-or-later, PSPSDK 등 별도 고지 포함. `vendor/ppsspp`에서 ARM64 JNI를 다시 빌드했습니다. 고정한 PPSSPP FFmpeg 포크 `1e3b4965632f60b1d85360261d1b9dd45444bc71`의 제공된 ARM64 정적 라이브러리를 사용하며 해당 소스와 빌드 스크립트가 포함됩니다. |
| Eden Y700 | `4a2c923419da30bc272df6dbeb2866dd1b59cade` + 로컬 수정 16개 상태 항목 | GPL-3.0-or-later. Android 프런트엔드는 빌드하고, 네이티브 코어 및 GPU 훅은 원본 `Eden-Y700-Release.apk`에서 검증해 가져왔습니다. |
| protobuf-javalite | 4.33.5 | BSD-3-Clause. PSP의 `tombstone.proto`에서 생성된 Java 소스와 함께 사용합니다. |

- mGBA는 직접 빌드할 수 있는 0.10.5의 libretro 인터페이스를 사용했습니다. 하나의 코어로 GB·GBC·GBA를 처리하며 별도 앱 종속성이 없습니다. [공식 릴리스](https://github.com/mgba-emu/mgba/releases/tag/0.10.5)
- Eden 원본 APK의 SHA-256은 `89DDFAF754F0A82CF25922123A3B7F744023ADC95342B4175DE96BA1A477B0C3`입니다. 각 라이브러리의 원본 해시는 `vendor/eden-arm64/sha256.json`에 있습니다. 네이티브 대응 소스 및 원래 Windows 빌드 스크립트는 `vendor/Eden-Y700-Source.zip`에 있습니다. 원본 ZIP에서 개발 서명 키를 제외했습니다. 이 ZIP으로 Eden 네이티브 전체를 다시 컴파일하는 작업은 이번 통합 검증에서 실행하지 않았습니다. [Eden 원본 저장소](https://git.eden-emu.dev/eden-emu/eden)
- FFmpeg의 컴파일 옵션과 원본 파일은 `vendor/ppsspp/ffmpeg`의 `android_arm64-v8a.sh`, `shared_options.sh`, `LICENSE.md`에 있습니다. [PPSSPP 원본 저장소](https://github.com/hrydgard/ppsspp)
- 원본 DS 치트의 ROM 코드·CRC 검증과 차단 조건을 유지했습니다. 출처·생성 도구·기존 검증 기록은 `android/POKEMON_CHEATS.ko.md`, `android/POKEMON_CATALOG_VERIFICATION.json`, `android/tools`에 있습니다. 외부 재배포 전에는 이 데이터와 작업 트리에 추가된 자산의 개별 배포 조건도 검토해야 합니다. [melonDS Android 원본 저장소](https://github.com/RafaelVasconcellos/melonDS-android)
- ARMSX3 1.7.6은 커밋 `a9a4d269157f0a56a11cfac33b4759d6e88b6b10`입니다. 원본 문서에 따르면 PS3 코어는 GPL-2.0-only이며 기존 APK는 공식 릴리스의 `libarmsx3-core.so`, `librashader.so`, `libc++_shared.so`를 재사용했습니다. PS3를 통합 APK에 넣지 않았습니다. 별도 설치된 앱으로 연결하는 방식은 별도 배포 단위에서 검토할 수 있습니다. PS3 코어의 대응 소스·빌드 일치와 클라이언트 연동은 추가 확인이 필요합니다. [ARMSX3 공식 릴리스](https://github.com/ARMSX2/ARMSX3/releases/tag/1.7.6)
- 코어를 함께 제공할 때 PPSSPP의 GPL-2.0-or-later 부분은 GPL-3.0으로 호환되는 조건을 적용할 수 있습니다. MPL-2.0의 해당 소스와 고지는 유지합니다. 프로세스 격리는 충돌과 메모리 상태를 분리하는 기술적 조치입니다. [GNU 라이선스 호환성 표](https://www.gnu.org/licenses/gpl-faq.html#AllCompatibility) · [Mozilla MPL 2.0](https://www.mozilla.org/MPL/2.0/)
