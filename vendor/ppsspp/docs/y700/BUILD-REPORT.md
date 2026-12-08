# Y700 프리뷰 빌드 기록

날짜: 2026-11-15 (한국 시간)

- 기반: 공식 PPSSPP v1.20.4, `fa50bb1976065c4f8b1b47af227d367fe9771555`
- 출력: `dist/PSP-Y700-preview1-arm64.apk`
- APK 크기: 약 25.9 MB
- 버전: `v1.20.4-y700-preview1` / `120040000`
- 패키지: `dev.psp.y700`
- SHA256: `04daf17de1ea15f5d6158b148eca75606b682cb2c8fe155a3a8c8acbdcdbff31`

## 완료한 검사

| 검사 | 결과 |
|---|---|
| Android ARM64 Release 네이티브 코드 / Optimized APK 빌드 | 성공 |
| Android Lint | 오류 0, 경고 8. 기존 baseline 경고 5개는 별도 필터링 |
| 초기 설정 C++ 회귀 테스트 | 새 설정, 기존 값 유지, 부분 설정, 반복 적용 통과 |
| PowerShell 스크립트 문법 | 통과 |
| APK 패키지·앱 이름·실행 Activity·ARM64 ABI 검사 | 통과 |
| 네이티브 라이브러리 6개 ELF 아키텍처·16KB LOAD 세그먼트 검사 | 통과 |
| `zipalign -c -P 16 -v 4` | 통과 |
| `apksigner verify --verbose` | v1/v2 서명 검증 통과 |
| 한국어 번역 자산 포함 | 확인 |
| 철권 6 게임 ID 7개 × 공식 호환성 보정 3종 | 21개 항목 포함 확인 |
| `git diff --check` | 통과 |

Lint 경고는 최신 target/compile SDK 및 의존성 버전 안내, 외부 앱 조회, 아이콘 자산 관련입니다. SDK와 라이브러리 버전은 기반 릴리스에 맞춰 유지했습니다. 시스템 뒤로가기에는 이미 `OnBackPressedCallback`이 등록되어 있습니다. 게임패드·마우스·구형 하드웨어용 `KEYCODE_BACK` 처리를 지적한 검사 세 곳에만 설명과 한정된 suppression을 추가했고 입력 동작은 바꾸지 않았습니다. 저장소 권한 관련 기존 baseline 경고는 이번 오류의 원인이 아니었습니다.

서명 검사에는 v1의 META-INF 일부 항목 관련 경고가 나오며, APK 전체를 검증하는 v2 서명 검사는 통과했습니다. 개발용 서명 프리뷰이며 정식 배포 서명은 아닙니다.

## 아직 검증하지 않은 항목

`adb devices -l` 결과 연결된 기기가 없었습니다. 철권 파일도 없으므로 APK 설치·기동, 실기기 16KB 페이지 부팅, Vulkan 드라이버 호환성, FPS·발열·입력 지연·게임 저장·대전·네트워크 기능은 실행 검사를 하지 못했습니다. ARM64 및 16KB 검사는 APK 구조 검사이며 기기 실행 성공을 뜻하지 않습니다.

실기기를 연결한 뒤 [검사 양식](DEVICE-TEST.md)에 따라 진행하면 됩니다. 원격 저장소 생성·업로드·GitHub Actions 실행은 하지 않았습니다.
