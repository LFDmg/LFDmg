# 시스템 구조

Java 25와 Fabric 기반 클라이언트다. Python은 빌드와 오프라인 자료 관리에 사용한다. [설치 및 데이터 형식](README.md)과 [조사 출처](DESIGN.md)를 참고한다.

|경로|책임|
|---|---|
|resources/fabric.mod.json|버전 범위, 모드 ID와 클라이언트 진입점|
|src/lfdmg/client26/|LFDmg가 명령을 등록하고 다음 틱에 Dashboard를 연다. MenuState가 화면 이력과 선택 슬롯 순서를 보관한다. InventoryView가 두 그리드의 좌표를 계산하고 Dashboard가 Minecraft Button 위젯과 헤더를 구성한다.|
|src/lfdmg/core/Scenario.java|문자열 입력 검증, 동일 대상 후보 로딩, 제약 전달|
|src/lfdmg/core/Combat.java|기존 배분과 새 배분의 차이 적용, 타격 기대값 계산, 후보 필터와 정수 탐색|
|src/lfdmg/core/Timeline.java|시간순 수동 이벤트를 별도로 처리해 마나, 유효 피해와 최초 HP 소진 시각 계산|
|src/lfdmg/profile/Profiles.java|기존 프로필 형식의 가상 입력을 다루는 파서. 현재 화면과 백엔드에는 미연결|
|backend/|인증된 프로필 조회, 최소 요약 캐시, Hypixel 호출과 오류 처리|
|data/ 및 tools/|조사 자료, 목록 생성과 검토, 로더 검사|
|build.py 및 dependencies.json|의존성 무결성 확인, 컴파일, JAR 생성과 회귀 검사|
|tests/ 및 tools/smoke.py|합성 입력 검사와 별도 Fabric 초기화 검사|

## 데이터 경계

Alpha 4의 LFDmg는 동일한 로컬 플레이어와 인벤토리 객체를 사용하는 동안 Dashboard를 보관한다. Dashboard는 다시 열릴 때 선택 스냅샷을 확인하고 헤더에 클라이언트가 제공하는 스킨과 이름을 표시한다. 이전 계산 코드는 화면 연결을 보류했다. 모드 아이콘과 헤더는 resources/assets/lfdmg/icon.png를 함께 사용한다. Combat은 resources/rules.json의 상수를 사용한다. 조사 DB 변경은 실행 코드에 자동 반영되지 않는다. Timeline과 프로필 표시도 최적화 입력에 자동 합산되지 않는다. 버전 이전 시 client26과 빌드·로더 설정을 함께 검토한다.


## Hypixel 백엔드

- 브라우저에서 사용자가 프로필 조회 버튼을 누를 때만 같은 출처의 `POST /profile/lookup`에 `{"action":"lookup_profile"}`을 보낸다. 서버의 신뢰된 인증 미들웨어가 사용자의 검증된 Minecraft UUID를 WSGI `REMOTE_USER`에 주입해야 한다. HTTP 헤더나 요청 본문의 UUID를 신뢰하지 않는다. 브라우저의 등록된 HTTPS Origin과 JSON 요청을 확인한다.
- `backend.app:create_app()`은 WSGI 팩토리다. 인터넷에 직접 노출하지 않고 인증 미들웨어와 HTTPS 뒤에서 실행한다. Secret Manager 또는 서버 비밀 환경에서 `HYPIXEL_API_KEY`를 주입한다. `LFD_PROFILE_ORIGIN`은 사용자 UI의 정확한 HTTPS 출처이고 `LFD_PROFILE_DB`는 소스 트리 외부의 권한 0700 전용 디렉터리 안에 있는 SQLite 경로다. 키·원문·세션 정보를 로그와 추적 데이터에서 제외한다. 단일 배포의 워커는 동일 DB 파일을 사용한다. 여러 호스트에서 기존 구현을 그대로 복제하면 캐시와 제한 상태가 분리된다.
- 서버는 본인 프로필 이름과 선택 여부만 반환한다. 목록이 비어도 정상 응답이면 4시간 저장한다. 만료는 새 요청에서 판단하고 변경 이력은 보관하지 않는다. 동시 캐시 미스와 서버 공통 대기 시간을 SQLite 트랜잭션으로 직렬화한다. HTTP 응답은 `no-store`다.
- HTTPS로 api.hypixel.net에 연결하고 인증 헤더는 보호 경로에만 붙인다. 공개 허용 목록은 리소스 아이템과 Bazaar이며 무인증 전송을 테스트했다. 공개 프록시나 임의 URL을 제공하지 않는다. 429와 잔여 요청 0, Retry-After와 RateLimit-Reset을 반영한다. 장애·인증 오류·비정상 JSON은 일반화한 오류와 대기 시간으로 응답한다. 자동 재시도나 예약 작업은 없다.
- 인증 UI와 실제 배포는 별도 작업이다. 이 연결을 AI 도구·모델·MCP에서 호출하거나 요청, 결과, 캐시를 전달하지 않는다. `python3 tests/check.py`는 합성 응답만 사용한다. DPS와 세팅은 자체 Java 수식과 탐색으로 처리한다. [정책](https://developer.hypixel.net/policies) · [공식 API 문서](https://api.hypixel.net/)
