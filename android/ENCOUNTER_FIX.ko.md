# 소울실버 포켓몬·레벨 출현 수정

**KO18 실기기 수정으로 대체된 설명입니다.** KO17은 `0x0211226C`를 SaveData 포인터로 잘못 가정했습니다. 실제 Y700 RAM에서 이 값은 OverlayManager 포인터였고, SaveData 포인터는 `0x02112280`임을 확인했습니다. 최신 내용은 [DEVICE_ENCOUNTER_FIX.ko.md](DEVICE_ENCOUNTER_FIX.ko.md)를 보세요.

KO17 ENCOUNTER, 버전 코드58. KO16 즐겨찾기와 이전 전체 치트·레이아웃·배속 최적화를 함께 유지합니다.

## 확인한 문제

기존 간편 출현 코드는 SaveData 포인터 `0x0211226C`에서 고정 거리 `0x32A3C`·`0x32A48`로 접근했습니다. 원본 데이터베이스의 프로그램을 값 입력용으로 변환한 방식입니다. 하지만 이 위치가 현재 필드의 실제 출현표라는 보장이 없습니다.

HGSS 소스에서 SaveData는 세이브 구조이고, FieldSystem과 MapEvents는 별도 힙 할당입니다. 실제 조우 코드는 **FieldSystem → MapEvents → wildEncounters**에서 출현표를 읽습니다. 필드 힙 위치가 달라지면 저장 데이터에서 일정 거리만 더하는 코드는 다른 곳을 수정할 수 있습니다.

사용자가 KO15에서 받은 “현재 데이터에서 풀숲 출현표를 확인하지 못했습니다” 메시지는 버튼 호출·일시정지·메모리 읽기가 진행됐지만, 기존 고정 위치의 데이터가 유효한 출현표가 아니어서 적용 전에 차단됐다는 뜻입니다. 실제 사용 중 ROM의 RAM 덤프는 없어 정확한 현재 주소까지 직접 확인한 것은 아닙니다.

## 수정 방식

- 정확한 한글판 소울실버 `IPGK-9DF0F2A8`의 포켓몬·레벨 간편 선택과 연결된 원본 항목에만 적용합니다.
- 일시정지된 메인 RAM에서 해당 SaveData와 연결된 FieldSystem 후보를 찾습니다.
- 활성 필드 상태, 프로세스 관리자, 현재 위치의 SaveData 소속, MapEvents의 원본 이벤트 수·레코드 크기·파싱 포인터가 모두 일치하는지 확인합니다.
- 유일하게 연결된 실제 출현표를 찾은 경우에만 포켓몬·레벨 코드를 그 주소에 맞춰 생성합니다. 임의의 포켓몬 값처럼 보이는 메모리만 찾아 쓰지 않습니다.
- 탐색은 읽기 전용이고, 쓰기는 기존 melonDS Action Replay 실행기를 사용합니다. 쓰기 후 전체 종족40개·레벨12개와 동일 표 주소를 다시 확인합니다.
- 필드가 없거나, 후보가 여러 개거나, 일반 풀숲 데이터가 없는 경우는 각각 다른 메시지로 중단합니다.
- 원본 내장 치트 데이터는 변경하지 않습니다. 코드 보기의 출현 코드는 원본 템플릿임을 표시하고, 실행 시 현재 주소에 맞춘다는 설명을 덧붙입니다.

사용할 때에는 게임 내 가방·포켓몬 메뉴를 닫고 일반 풀숲이 있는 필드에서 몬스터볼 메뉴를 열어 **포켓몬·레벨 적용**을 누릅니다. “출현표 기록 확인” 후 같은 필드에서 새로 조우합니다. 맵을 옮기면 다시 적용합니다. 낚시·파도타기·전설 고정 이벤트·배틀 중 포켓몬을 바꾸는 기능은 아닙니다.

## 검증

- JVM 테스트69개.
- 실제 앱과 같은 C++ 필드 탐색기를 WASM으로 컴파일한 테스트36개. 서로 다른 힙 배치, DS·DSi RAM 크기, 미러 포인터, 가짜·깨진 구조, 앱 메뉴 상태, 복수 후보 차단을 검사합니다.
- 변경하지 않은 실제 melonDS `AREngine.cpp`를 메인 RAM 어댑터와 함께 실행하여 기존 고정 거리 코드가 옮겨진 출현표를 바꾸지 못하는 상황을 재현했습니다.
- Kotlin의 실제 코드 생성기가 출력한18개 프로그램을 위 실행기에 넣고 원하는 종족·레벨이 기록되는지 검사했습니다. 전체 RAM을 비교하여 의도한 출현표 필드 외의 바이트, 도구·세이브 메모리가 변경되지 않는지 확인했습니다.
- 이 검증은 모의 RAM에서의 회귀 검증이며, 실제 Y700·해당 ROM에서의 조우 결과를 직접 확인한 것은 아닙니다. 실기기에서 계속 실패하면 새 메시지로 탐색 실패·복수 후보·기록 실패를 구분할 수 있습니다.

## 근거 소스

- [FieldSystem](https://github.com/pret/pokeheartgold/blob/master/include/field_system.h): SaveData 참조와 MapEvents 참조, 활성 필드 상태.
- [MapEvents 구조](https://github.com/pret/pokeheartgold/blob/master/include/map_events_internal.h): 이벤트 파싱 포인터와 `wildEncounters`.
- [실제 출현표 접근](https://github.com/pret/pokeheartgold/blob/master/src/map_events.c): 별도 필드 이벤트 할당과 `MapEvents_GetLoadedEncTable`.
- [출현표 구조](https://github.com/pret/pokeheartgold/blob/master/include/wild_encounter.h): 레벨12개와 아침·낮·밤 종족36개, 지역 음악용4개.
- [필드 초기화](https://github.com/pret/pokeheartgold/blob/master/src/overlay_124.c): SaveData 연결 및 별도 필드 할당.

재검증: 앱 단위 테스트 후 `node tools/test_soulsilver_resolver.cjs`.
패키징: `python tools/package_pokemon_build.py --encounter-resolver`.
