# MoaTab 디자인 원본 (캔버스에서 내보냄, 2026-12-18)

앱 화면을 디자인과 맞출 때 기준으로 쓰는 파일이에요. 화면 크기는 390x844(dp) 기준이에요.

- `png/` 화면별 미리보기(라이트). 먼저 이걸 보고 앱 화면과 나란히 비교하세요.
- `screens/` 같은 화면의 HTML 원본. 글자 크기, 간격, 색, 반경이 style 속성에 그대로 들어 있어요(px = dp, font-size px = sp).
- `tokens.json` 디자인 시스템 토큰(색, 글자, 간격).
- `canvas.json` 캔버스 배치와 화면 이름.

## 화면 이름
온보딩 `Onb1~3`(소개), `Onb4A`(권한), `Onb4B`(권한 완료), `Onb5`(안내) / 홈 `HomeLight`, `HomeScrolled` /
작업 목록 `TaskList` / 작업 만들기 `Step1*`, `Step2A*`(앱), `Step2B*`(웹뷰), `Step3*`, `Step4*` / 설정 `Settings` /
오버레이 `Rail`, `RailCollapsed`, `BottomSheet`, `SheetMenu`, `DrawerOpen`, `DrawerClosed`, `Floating`.

## 규칙
- 한국어 문구는 디자인 그대로.
- 임의로 단순화하지 말고 수치를 그대로 옮긴 뒤, 기기 화면과 `png/`를 비교해 확인.
- 다크 테마는 같은 구조에 토큰 색만 바뀜(`tokens.json`).
