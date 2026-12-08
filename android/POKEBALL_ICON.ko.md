# 몬스터볼 버튼 배경 제거

KO14 ICON, 버전 코드55. KO13의 포켓몬 전체 치트 목록과 성능 정보 컴포넌트를 유지합니다.

몬스터볼 원형 로고 바깥의 흰색·회색 사각 배경을 투명하게 변경합니다. 내부 흰색 영역은 유지합니다. 편집 화면, 게임 컴포넌트, 치트 메뉴가 같은 이미지 리소스를 사용하므로 함께 적용됩니다. 기존 레이아웃의 버튼 위치·크기·투명도는 그대로 사용합니다.

- 원본: `artwork/cheats/pokeball-original.png`
- 배경 제거 이미지: `artwork/cheats/pokeball-transparent.png`
- 앱 이미지: `app/src/main/res/drawable-nodpi/button_cheat_pokeball.png`
- 이미지 편집: 이미지 생성 도구의 배경 제거 기능 사용.
- 패키징: `python tools/package_pokemon_build.py --transparent-icon`
