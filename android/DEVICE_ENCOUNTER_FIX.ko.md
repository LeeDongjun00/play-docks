# 실기기에서 확인한 소울실버 포인터 수정

KO18 DEVICE FIX, 버전 코드59. 즐겨찾기·기존 전체 치트·투명 몬스터볼·성능 정보·배속 최적화를 유지합니다.

## 확인된 원인

사용자가 USB 디버깅을 허용한 Y700(TB323FU)의 실행 중인 NintendoDs 프로세스에서 에뮬레이터 메인 RAM을 읽었습니다.

- 기존 탐색 시작점 `0x0211226C`의 값은 `0x0226FC14`였고, 내용은 세 개의 코드 콜백과 오버레이 ID 등 **OverlayManager** 구조였습니다. SaveData 참조는 이 객체를 가리키지 않습니다.
- 실제 **SaveData 포인터는 `0x02112280`**에 있었고 값은 `0x0227CBF4`였습니다. 첫 세 BOOL 필드와 실제 FieldSystem의 SaveData 참조가 일치했습니다.
- 동일 RAM에서 기존 탐색은 실패했지만 올바른 포인터로 탐색하자 활성 FieldSystem `0x022A0C20`과 실제 출현표 `0x022A268C`가 유일하게 확인됐습니다. 이 힙 주소 자체를 코드에 고정한 것은 아닙니다.

KO17의 원인은 필드 구조가 없어서가 아니라, **잘못된 객체를 SaveData라고 가정하여 올바른 필드를 전부 제외한 것**이었습니다. SaveData의 전역 포인터를 수정하고, 오버레이의 함수 주소를 SaveData 헤더로 받아들이지 않도록 세 개 BOOL 필드도 검사합니다.

## 검증

- JVM 테스트69개, C++ 탐색기·실제 AR 해석기 검증41개.
- 기존 모의 RAM 테스트에도 OverlayManager와 SaveData를 서로 다른 객체로 배치하여 잘못된 가정을 다시 통과시키지 않도록 수정했습니다.
- 실기기에서 읽은 RAM 복사본에서도 검색 성공을 확인했습니다. Kotlin 생성 코드와 변경하지 않은 melonDS AR 실행기로 종족·레벨 기록을 재현하고, 출현표의 지정 필드 외 RAM 바이트가 변하지 않았음을 비교했습니다.
- 원본 RAM 덤프·앱 설정 백업·사용자 세이브는 `build-tools/device-diagnostics`에 보관하며 소스·치트 배포 ZIP에 포함하지 않습니다.
- 실기기 설치·화면·조우 확인은 별도 기기 검증 결과에 기록합니다. 메모리 복사본의 검증과 실제 게임에서의 조우 확인은 구분합니다.

패키징: `python tools/package_pokemon_build.py --device-encounter`.
RAM 재현 검증: `node tools/test_soulsilver_resolver.cjs --device-ram <captured-mainram.bin>`.
