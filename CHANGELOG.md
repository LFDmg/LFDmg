# 변경 이력

## 2026-12-31 18:56 UTC · GitHub 첫 공개 준비

- Codex(GPT-6.2 Sol). LFDmg/LFDmg를 origin으로 연결하고 영문 README.md, CONTRIBUTING.md, .github/workflows/ci.yml을 준비했다. .gitignore에 로컬 빌드·편집기·OS 규칙을 보완했다.
- 로컬 빌드, Java 회귀, Mock API, Fabric 로더와 공개 후보 보안 검사를 수행했다. 상세 범위와 관리자 확인 항목은 SECURITY.md에 기록했다. GitHub CI 첫 실행과 Push는 승인 대기 중이다.
- 기존 로컬 이력을 보존하고 이메일 메타데이터가 연결되지 않는 단일 루트 커밋을 공개 후보로 준비했다.


## 2026-12-31 18:33 UTC · 공개 전 보안 점검

- Codex가 Gitleaks 8.30.0과 보조 로컬 검사로 작업 폴더, Git 기록, JAR·ZIP, 로그와 테스트 데이터를 확인했다. .gitignore를 보완하고 빈 키 슬롯의 .env.example을 추가했다.
- SECURITY.md, README.md, TODO.md, HANDOFF.md에 결과를 반영했다. 빌드, Java 857개 검사, Mock 검사와 Git 제외 규칙 확인을 통과했다.
- 기존 이메일 메타데이터는 보존했다. GitHub 공개 범위와 업로드는 승인 대기 중이다.

## 2026-12-31 18:22 UTC · Hypixel 정책에 맞춘 프로필 조회

- Codex(GPT-6.2 Sol). tools/developer_profile.py에서 클라이언트 설정 폴더로 데이터를 쓰던 조회 경로를 제거했다. backend/에 명시적 요청과 인증된 UUID, 4시간 캐시, 키 경계, 오류·요청 제한 처리를 추가했다.
- .gitignore, build.py와 tests/를 갱신했다. 공식 문서와 가상 응답으로 동시 요청, 캐시 재사용, 공개 무인증 요청, 오류와 대기 동작을 검증했다. Java 합성 검사 857개 및 클라이언트 JAR 내용 검사도 통과했다.
- AGENTS.md, README.md, ARCHITECTURE.md, DECISIONS.md, TODO.md, HANDOFF.md를 갱신했다. 인증 미들웨어 및 사람의 조회 UI를 붙이는 배포 작업은 남아 있다. 실제 Hypixel 요청과 키 사용은 검증 범위에서 제외했다.

## 2026-12-31 18:14 UTC · Alpha 4 선택 표시와 화면 복원

- Codex(GPT-6.2 Sol). src/lfdmg/client26/Dashboard.java, InventoryView.java와 LFDmg.java에서 슬롯 아이콘 확대, 연두색 테두리, 반투명 초록색과 하단 체크를 적용했다. 캐시 프로필 카드, 메인 선택 요약과 하단 안내를 제거했다. 헤더에 스킨 얼굴·닉네임을 넣고 UI 문구를 영어로 변경했다.
- 동일한 로컬 플레이어 객체에서 마지막 화면과 선택을 재사용한다. 선택 아이템이 변경되면 복원 시 해제한다. 후속 추천은 아이템별로 구성한다. README.md, ARCHITECTURE.md, HANDOFF.md, TODO.md, DECISIONS.md를 갱신했다.
- resources/fabric.mod.json, build.py, tools/smoke.py에 Alpha 4를 적용했다. dependencies.json에 Minecraft의 JOML을 빌드 의존성으로 고정하고 tests/Regression.java에서 확대 크기를 검사했다. 합성 검사 857개, 오프라인 검사 및 Fabric 26.3 버튼 콜백 통과. 실제 게임 렌더링과 재진입은 미검증이다.

## 2026-12-31 17:58 UTC · Alpha 3 화면 이동과 선택

- Codex(GPT-6.3 Astra). 사용자 제보에 따라 src/lfdmg/client26/의 Dashboard.java, InventoryView.java와 새 MenuState.java에서 슬롯·X 입력을 위젯으로 전환하고 메인, 화살표와 다중 선택을 구현했다. 스탯 표는 제거했다.
- resources/fabric.mod.json, build.py, tools/smoke.py의 버전과 tests/Regression.java, tests/FabricSmoke.java를 갱신했다. README.md, ARCHITECTURE.md, DECISIONS.md, HANDOFF.md, TODO.md에 동작과 검증 범위를 기록했다.
- 작은 화면의 슬롯 폭을 수정한 뒤 합성 검사 846개와 오프라인 검사, Fabric 26.3 초기화 및 Control 경계·onClick 콜백 검사를 통과했다. 실제 게임의 전체 입력 경로는 후속 확인 대상이다.


## 2026-12-31 17:36 UTC · 0.1.0-alpha.2

- Codex(GPT-6.3 Astra). 사용자 요청으로 src/lfdmg/client26/의 Dashboard.java와 LFDmg.java를 변경하고 InventoryView.java를 추가했다. 계산·기록 UI를 보류하고 인벤토리 선택, 표시 스탯, 전체 툴팁과 캐시 펫 카드를 구현했다.
- resources/fabric.mod.json과 resources/assets/lfdmg/icon.png에 공통 아이콘을 적용했다. build.py, tools/smoke.py, tests/Regression.java 및 README.md, ARCHITECTURE.md, TODO.md, HANDOFF.md, DECISIONS.md를 갱신했다.
- Java 합성 검사 463개, 오프라인 검사, 26.3 Fabric 초기화 통과. 실게임 화면과 라이브 데이터 확인은 후속 과제다. 아이콘은 첨부 이미지 기반 재생성본이다.

## 2026-12-31 13:45 UTC · 개인 DPS 사전 조사

- Codex(GPT-6.3 Astra)가 던전 개인 피해 판별 가능성을 평가했다. DESIGN.md에 SkyHanni 소스 분석, TODO.md에 검증 순서, HANDOFF.md에 보류 상태를 기록했다.
- 공개 소스의 HP 차분, 더미 숫자 집계, 시간 처리와 문서 링크를 확인했다. 조사 범위로 구현과 게임 실행은 보류했다. 개인 귀속은 두 플레이어 대조 실험이 필요하다.

## 2026-12-31 12:38 UTC · 모드 표시 이름 수정

- Codex(GPT-6.2 Sol). 사용자 요청에 따라 resources/fabric.mod.json의 표시 이름을 LFDmg로 복원하고 HANDOFF.md를 갱신했다. 파일명과 버전에 첫 알파 표기를 둔다.
- 빌드와 Java 검사 86개, 오프라인 검사, JAR 메타데이터 확인을 통과했다. 게임 화면 검증은 TODO.md에 남아 있다.

## 2026-12-31 12:37 UTC · 첫 알파 빌드 표기

- Codex(GPT-6.2 Sol). 첫 빌드라는 점을 표시하기 위해 resources/fabric.mod.json의 이름을 LFDmg Alpha 1로, 버전을 0.1.0-alpha.1로 설정했다. build.py와 tools/smoke.py의 산출물 이름 및 README.md, HANDOFF.md를 갱신했다.
- Java 검사 86개, 오프라인 검사, Fabric 26.3 초기화가 통과했다. 실제 게임 화면 검증은 TODO.md에 남아 있다. 이전 JAR과 새 JAR은 같은 모드 ID를 사용하므로 교체 설치한다.

## 2026-12-31 12:06 UTC · RAT 및 백도어 금지 명시

- 작업자 Codex, 사용 AI GPT-6.2 Sol. 사용자 요구를 AGENTS.md에 반영하고 HANDOFF.md와 CHANGELOG.md를 갱신했다.
- 기능 변경 없이 문서만 수정했다. src/와 resources/에서 네트워크, 외부 프로세스 실행 및 동적 로딩 관련 대표 호출을 검색했다. 이 검사는 소스 범위이며 의존성 감사와 런타임 검사는 수행하지 않았다.
- 후속 변경에도 AGENTS.md의 금지를 적용한다. 기존 미완료 작업은 TODO.md에서 관리한다.

## 2026-12-31 11:31 UTC · 바이브 코딩 협업 명시

- 작업자 Codex, 사용 AI GPT-6.2 Sol. 사용자가 지정한 자연어 기반 협업을 AGENTS.md에 기록하고 HANDOFF.md와 이력을 갱신했다.
- 문서만 수정했으며 기능 추가·삭제나 오류 수정은 없다. UTF-8과 Claude 참조 및 Git 차이를 확인했다. 런타임 검사는 문서 변경 범위에 해당하지 않는다.
- 다음 구현부터 공통 지침에 따라 가정, 검증 결과와 미해결 항목을 기록한다. 기존 기술 과제의 우선순위는 TODO.md를 따른다.

## 2026-12-31 11:23 UTC · 공동 개발 문서 도입

- 작업자는 Codex이며 사용 AI는 GPT-6이다. 공동 개발자가 대화 없이 재개할 수 있도록 기존 세 문서와 코드, Git 상태를 대조했다.
- AGENTS.md, CLAUDE.md, ARCHITECTURE.md, CHANGELOG.md, TODO.md, HANDOFF.md, DECISIONS.md를 추가하고 README.md에 탐색 링크를 추가했다. 실행 기능 추가·수정·삭제와 오류 수정은 없다.
- python3 tests/check.py의 오프라인 캐시·요청 제한·매트릭스·버전 검사 및 문서 UTF-8, 내부 링크, Claude 참조 검사를 통과했다. 문서 전용 변경으로 Java 빌드와 게임 실행은 반복하지 않았다.
- [남은 문제와 후속 검증](HANDOFF.md)을 확인한다. 기존 로더 검사로 실제 GUI 동작을 판단할 수 없다.

## 2026-12-31 10:24 UTC · 0.1.0 초기 구현

기존 커밋 75ba7e4와 [단계별 기록](PROGRESS.md)에서 복원했다. 당시 작업자와 AI의 독립적인 확인 자료는 없다. 조건부 물리 공격 비교를 위해 src/, resources/, data/, tools/, tests/, build.py, dependencies.json, .gitignore, README.md, DESIGN.md, PROGRESS.md를 추가했다. 초기 빌드와 합성 검사 결과, 미구현 영역은 단계별 기록을 참고한다.
