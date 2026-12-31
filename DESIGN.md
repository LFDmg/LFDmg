# LFDmg 0.1 • 2026-12-31
기준은 26.3 클라이언트와 독립적인 SkyBlock Live 0.28 공지다. Alpha는 포함하지 않았다. 12월 15일 수정 공지도 조사했으나 연말 서버와의 일치는 보증할 수 없다.
[위키 종료](https://hypixel.net/threads/6112020/) 이후 [공식 패치](https://hypixel.net/forums/skyblock-patch-notes.158/)를 우선한다. Fandom은 접근할 수 없었다. [NEU](https://github.com/NotEnoughUpdates/NotEnoughUpdates-REPO/tree/ac01500ee3e51691b5de136768edfd2aa11437b4)는 후보 설명이며 구 Enrichment 등 폐기된 자료도 남아 있다. SkyHanni MaxwellApi의 튜닝 항목도 대조했다. 실험 결과는 아직 없다.

## 계층
- data/coverage.csv는 조사 단위와 해시를 보존한다. 상태 8종은 tools/review.py 참조. 조사 대기는 미판정이고 DPS 무관으로 취급할 수 없다. data/neu.json의 아이템 설명, 충돌군, 펫, 리포지, 샤드는 검색용이며 현행 공식 입력으로 자동 변환하지 않는다. data/knowledge.json은 검토한 항목, ?는 미확인, pending.txt는 실험 대기열이다.
- resources/rules.json은 실행용 상수다. core는 수동으로 확인한 완성 스탯과 분배 전후의 차이를 받아 고정 조건에서의 물리 피해를 비교한다. 클라이언트는 표시용 이름, API는 프로필 식별만 사용한다. 수동 총계 > 화면 정보 > API 순서이며 서로 더하지 않는다.
- profile은 문서 기반 파서, client26은 Fabric 전용 경계다. [정책](https://developer.hypixel.net/policies)상 AI에 실제 API 결과나 키 제공 금지. [문서](https://api.hypixel.net/)와 가상 응답으로 개발한다. 등록된 개발자 소유 키는 배포 모드에 넣거나 사용자에게 요구할 수 없다.
- [허용 모드](https://support.hypixel.net/hc/en-us/articles/6472550754962-Hypixel-Allowed-Modifications), [SkyBlock 규칙](https://support.hypixel.net/hc/en-us/articles/4508088842898-Hypixel-SkyBlock-Rules)에 따라 사용자 요청에만 로컬 계산. 숨겨진 정보, 자동 조작, 패킷 변경, 추적 없음. 개별 모드 승인 근거는 없으며 명시된 허용 범위 밖은 금지로 간주한다. 서버 사용 전 확인 필요.

## 개인 DPS 조사 · SkyHanni

2026-12-31에 공개 beta 소스 스냅샷을 검토했다. SH는 SkyHanni로 해석했다. 아래 동작은 해당 커밋의 Damage Indicator 경로에 한정한다.

- 추적 대상 UUID별로 직전 HP와 현재 HP를 비교한다. 더미를 제외하고 감소분을 피해로 누적하고 증가분은 일부 자동 회복 예외를 두고 따로 센다. 파티원 공격과 같은 갱신 사이의 회복이 섞일 수 있다. [갱신](https://github.com/hannibal002/SkyHanni/blob/a765b8da49dbcdcf1d4f8976b81588fd03a71c86/src/main/java/at/hannibal2/skyhanni/features/combat/damageindicator/DamageIndicatorManager.kt#L464-L471) · [차분](https://github.com/hannibal002/SkyHanni/blob/a765b8da49dbcdcf1d4f8976b81588fd03a71c86/src/main/java/at/hannibal2/skyhanni/features/combat/damageindicator/DamageIndicatorManager.kt#L956-L970)
- 이름이 있고 살아 있는 300틱 이하 Armor Stand의 정리된 이름에서 쉼표를 지우고 숫자와 특정 장식 기호 패턴을 검사한다. 렌더 검사에서 거리 4.5블록 미만인 첫 추적 대상이 DUMMY일 때 표시 UUID 중복을 제거한 뒤 숫자를 합산한다. 표시 UUID는 타격한 플레이어를 식별하지 않는다. [패턴](https://github.com/hannibal002/SkyHanni/blob/a765b8da49dbcdcf1d4f8976b81588fd03a71c86/src/main/java/at/hannibal2/skyhanni/features/combat/damageindicator/DamageIndicatorManager.kt#L92-L99) · [필터](https://github.com/hannibal002/SkyHanni/blob/a765b8da49dbcdcf1d4f8976b81588fd03a71c86/src/main/java/at/hannibal2/skyhanni/features/combat/damageindicator/DamageIndicatorManager.kt#L121-L128) · [더미 처리](https://github.com/hannibal002/SkyHanni/blob/a765b8da49dbcdcf1d4f8976b81588fd03a71c86/src/main/java/at/hannibal2/skyhanni/features/combat/damageindicator/DamageIndicatorManager.kt#L1009-L1037)
- 첫 누적 이후 1초가 지나면 구간을 닫고 과거 구간을 5초간 보관한다. 이 방식은 구간 경계에서 최근 1초 합과 달라질 수 있다. [구간 처리](https://github.com/hannibal002/SkyHanni/blob/a765b8da49dbcdcf1d4f8976b81588fd03a71c86/src/main/java/at/hannibal2/skyhanni/features/combat/damageindicator/DamageIndicatorManager.kt#L365-L382)
- 이 집계 경로에서 공격자 확인 근거를 찾지 못했다. 26.3 Live에서 피해 표시가 누구에게 보이는지와 전송 형식은 실측 대기다. 대상 HP 변화, 공격 시각, 거리, 예상 피해만으로 개인 귀속을 확정하지 않는다.
