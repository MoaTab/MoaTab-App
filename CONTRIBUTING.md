# Git 규칙

## 브랜치

Git Flow를 간단하게 씁니다.

| 브랜치 | 용도 | 어디서 만들고 어디로 합치나 |
|---|---|---|
| `main` | 배포(스토어 출시) 버전 | `develop`·`hotfix/*` 에서만 머지 |
| `develop` | 다음 출시를 위한 개발 통합 | 기본 작업 대상 |
| `feat/*` | 새 기능 | `develop` → `develop` |
| `fix/*` | 버그 수정 | `develop` → `develop` |
| `refactor/*`, `chore/*`, `docs/*`, `test/*` | 동작 변화 없는 작업 | `develop` → `develop` |
| `release/x.y.z` | 출시 준비(버전, 마지막 수정) | `develop` → `main` + `develop` |
| `hotfix/*` | 배포 버전 긴급 수정 | `main` → `main` + `develop` |

- 이름: `타입/이슈번호-짧은-설명` (영어 소문자, 하이픈). 예: `feat/12-overlay-permission`, `fix/30-webview-crash`
- 이슈가 없으면 번호 생략: `chore/git-conventions`
- `main`, `develop` 에 직접 push 하지 않고 PR로만 합칩니다.

## 커밋 메시지

[Conventional Commits](https://www.conventionalcommits.org/ko/v1.0.0/) 형식, 설명은 한국어로 씁니다.

```
<타입>(<범위>): <요약>

<본문: 무엇을, 왜>

Closes #이슈번호
```

| 타입 | 뜻 |
|---|---|
| `feat` | 새 기능 |
| `fix` | 버그 수정 |
| `refactor` | 동작 변화 없는 코드 개선 |
| `design` | UI·스타일만 변경 |
| `docs` | 문서 |
| `test` | 테스트 |
| `chore` | 빌드, 의존성, 설정 |
| `ci` | CI 워크플로 |

- 범위(선택): `home`, `overlay`, `task`, `webview`, `settings`, `theme`, `data`, `build` 등
- 요약은 50자 이내, 마침표 없이, "~한다/~추가" 처럼 짧게
- 예: `feat(overlay): 퀵 작업 바 오버레이 창 추가`, `fix(webview): 화면 회전 시 위치 비율 유지`

## PR

- 대상 브랜치는 `develop` (출시·핫픽스만 `main`)
- 제목은 커밋 메시지 요약과 같은 형식
- 템플릿을 채우고, CI(빌드·테스트)가 통과해야 머지
- 머지는 **Squash and merge** (PR 하나 = `develop` 커밋 하나). `release/*`, `hotfix/*` → `main` 은 **Merge commit**
- 머지 후 브랜치 삭제

## 이슈

- 기능은 "기능 요청", 버그는 "버그 제보" 템플릿 사용
- 라벨: `feat`, `fix`, `design`, `docs`, `chore` + 영역(`overlay`, `webview` …)

## 버전과 태그

- `versionName` 은 `MAJOR.MINOR.PATCH`, `versionCode` 는 출시마다 1씩 증가
- `main` 에 머지된 출시 커밋에 `v0.1.0` 형식 태그

## 브랜치 보호 규칙

`main`, `develop` 에 적용하는 GitHub 규칙입니다. 설정 파일은 `.github/rulesets/` 에 있습니다.

| 규칙 | main | develop | 이유 |
|---|---|---|---|
| 브랜치 삭제 금지 | ✓ | ✓ | 실수로 지우는 것 방지 |
| 강제 push 금지 | ✓ | ✓ | 히스토리 덮어쓰기 방지 |
| PR로만 머지 | ✓ | ✓ | 직접 push 금지, 모든 변경이 PR 기록으로 남음 |
| 승인 리뷰 수 | 0 | 0 | 개인 프로젝트라 본인 PR을 승인할 사람이 없음 |
| CI(`build`) 통과 필수 | ✓ | ✓ | 빌드·테스트가 깨진 코드는 머지 불가 |
| 허용 머지 방식 | Merge commit | Squash | 위 PR 규칙과 같음 |

적용 방법: 저장소 **Settings → Rules → Rulesets → New ruleset → Import a ruleset** 에서 `main.json`, `develop.json` 을 각각 가져옵니다.
