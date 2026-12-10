# WildSurvival Season 1 실제 플레이 기획 완결 게이트

## 문서 정보

| 항목 | 내용 |
|---|---|
| 문서 ID | `PRODUCTION-DESIGN-GATE-001` |
| 상태 | `P0_PASSED_P0_5_READY` |
| 목표 | 프로토타입 전용 가정을 제거하고 Season 1 Day 1~50·Final을 실제 플레이 가능한 생산 범위로 잠금 |
| 구현 환경 | Minecraft Java Edition, 바닐라 + Paper 플러그인, 선택 리소스 팩, 모드 없음 |
| 상위 기준 | `VISION-001`, `RULES-001`, `DATA-REVISION-002`, `IMPLEMENTATION-HANDOFF-001` |
| 최종 수정일 | 2026-08-24 |
| P0 입력 잠금 | `s1-plan-20260824-r1` |
| P0.5 산출 대상 | `ws-content-r2.1`; 기존 `ws-content-r2` 회차 불변 |

## 1. 생산 범위

별도 축소 승인이 없는 한 실제 플레이 가능 범위는 다음 전체를 의미한다.

- 1인 단독·2~4인 협동의 정규 신규 회차 생성부터 Day 50 이후 Final 완료까지
- Day 51+ 반복 규칙, 정상 중단·재접속·서버 재시작·실패·롤백
- 등록 아이템, 재료, 소모품, 탄약, 도구, 무기, 방어구, 보조무기, 장신구, 부적
- 모든 제작·가공·강화·수리·재련·분해·시설·보스 호출·재건 조합법
- 7개 무기군 기본 공격, 무기 액티브, 공용 액티브, 상황 스킬
- 개인 증강 49종과 파티 증강 20종, 마일스톤·등급 최초 잠금·몬스터 연동
- 일반 적, 정예, 보스, 소환체, 전투 오브젝트, 자원 노드, 시설 표현 개체
- 46종 플레이어 시설과 연구·발견·오염·사건·보스·Story 연결
- FULL/REDUCED UI, 리소스 팩 수락/거부, 관리자 복구, 텔레메트리

Day 1~10만 동작하거나 관리자 명령으로만 진행 가능한 상태는 실제 플레이 가능으로 판정하지 않는다.

## 2. 코드 작성 금지 게이트

아래 표는 2026-08-24의 `s1-plan-20260824-r1` 검증 기록이다. 현행 기획은 `CONTENT-CATALOG-INDEX-001`의 ID 수량을 사용한다. 현행 검증에는 기본 공격 7개, 스킬 49개, 개인·파티 증강 69개와 C03·C21의 기존 수단을 적용한다.

생산 기능 코드는 아래 `PDG-0~5`가 모두 통과하기 전 시작하지 않는다. 단, 현재 회차 데이터 보존·빌드 장애·보안 문제의 긴급 수정은 별도 커밋으로 허용한다.

| 게이트 | 상태 | 완료 조건 | 증거 |
|---|---|---|---|
| `PDG-0 AUDIT` | PASS | 기존 문서·JSON·코드의 ID, 와일드카드, 텍스트 참조, 충돌을 전수 계수 | `CONTENT-CATALOG-INDEX-001` 감사표 |
| `PDG-1 ITEMS` | PASS | 아이템·재료·도구·방어구·조합법 목록이 모두 고정 ID와 획득·소비 경로를 가짐 | `ITEM/MATERIAL/TOOL/RECIPE-LIST` |
| `PDG-2 ACTIONS` | PASS | 64 스킬 operation 파라미터와 66 증강 opcode·trigger·stateScope·수치·ICD·상한이 명시 실행 행으로 완결 | `skill-effect-s1-r2`, `augment-effect-s1-r2`, ID 1:1·공백 0 |
| `PDG-3 WORLD` | PASS | 일반 적 행동 69개가 필수 실행 필드를 모두 가진 개별 행이며 `*-PRIMARY` 축약이 없음 | `enemy-action-s1-r2`, owner 53·child 고아 0·entity 목표 92 |
| `PDG-4 GRAPH` | PASS | 획득→도감→제작→장비→전투→Day→Final 참조 그래프에 고아·의도하지 않은 순환·75% 수급 소프트락 0 | `CONTENT-GRAPH-AUDIT-001` P0 재감사; 참조 고아 0·S1~S5 하한 양수 |
| `PDG-5 HANDOFF` | PASS | 번들·schema·생성기 입력 계약·IMP 티켓·테스트가 64/66/69 실행 원장을 직접 참조 | `DATA-REVISION-002`, `IMPLEMENTATION-HANDOFF-001`, `ws-content-r2.1-contract-r1` |
| `PDG-6 AUTHOR` | PASS_POLICY_LOCKED | `REVIVAL_ITEM`과 `CHAPTER_REVIEW`가 사용자 권위로 잠김; Story 본문은 플레이 가능 판정 뒤 최종 단계로 명시 연기 | `AUTHOR-DECISION-REGISTER-001` |

## 3. 현재 감사 기준선

2026-08-24 저장소의 권위 문서와 r2 번들을 대조한 수치다. `등록`과 `정형`은 각각 문서 ID와 schema 레코드가 존재한다는 뜻이며 실제 의미 런타임 완료를 뜻하지 않는다. 개별 구현 순서와 완료 판정은 `PRODUCTION-COMPLETION-PLAN-001`이 소유한다.

| 도메인 | 문서 등록 | 현재 r2 JSON | 남은 구현 경계 |
|---|---:|---:|---|
| 재료·증명 | 59 | 59 | 개인/공용 소유·획득·소비 E2E |
| 비장비 아이템 | 62 | 61 | 부활 코어 투영 뒤 전용 사용·실패·복구 전수 실행 |
| 레시피 | 316 | 315 | 부활 코어 1식 투영 뒤 ID별 정확 배치·시설·장애 트랜잭션 |
| 장비·상위 도구 | 214 | 214 | 고유 효과·내구·BROKEN·획득 전수 실행 |
| 플레이어 스킬 | 64 | 64 | 공통 opcode 축약 제거·ID별 효과 검증 |
| 개인 증강 | 50 | 50 | 전체 trigger·cap·배타·진화 실행 |
| 파티 증강 | 16 | 16 | 전체 시너지·1인·사망·시설 폴백 실행 |
| 일반·정예·Final 적 | 53 | 53 | action bundle이 현재 주 행동 1개로 축약됨 |
| 보스 | 4 | 4 | 전체 페이즈·패턴·보상 상태기계 필요 |
| 보조 엔티티 | 35 | 34 | 생성·부모 소유·복구·정리 필요; D18 전용 추종체 투영 대기 |
| 시설 | 46 | 46 | 시설별 작업 opcode 전수 실행 필요 |
| loot table | 62 | 62 | 보스·노드·사건·분해·복구 실행 필요 |
| 사건 | Day 1~50 | 구간별 실행 레코드 | Day별 고유 목표·실패·보상·환경 효과 E2E |
| 연구 | 25 | 25 | 비용 동가치·증거 술어는 `PRODUCTION-DATA-CLOSURE-001`로 잠김; 명시 스키마·실행기 전까지 안전 정지 |
| Final | 3단계·완료 TX 6단계 | 1개 실행 원장 | 패턴별 고유 공간 효과·실패·재접속 E2E |
| Story | 장면 73·선택 기록 9 | 장면·로그 레코드 | 사용자 지시에 따라 플레이 가능 판정 뒤 `CHAPTER_REVIEW`로 최종 작성; 그전에는 개발 폴백만 사용 |
| 상태 | 21 | 21 | 인스턴스·내성·강한 CC·정화·재접속 런타임 |
| 생산 번들 | 70파일 계약 | 70파일·L0 통과 | L1~L5 미통과, 일반 회차 승격 금지 |

## 4. slot 0 블록 파괴·내구도 확정 계약

slot 0의 블록 파괴 판정과 장비 파손 알림은 별도 계약이다. 전자는 무기 입력과 블록 손상의 중재이고, 후자는 서버 내구 원장이 `ACTIVE → BROKEN`으로 바뀌는 전이 알림이다.

### 4.1 좌클릭 판정

```text
slot != 0
→ 바닐라 블록 파괴·아이템 사용

slot == 0
→ 생명·제어·GUI 상태 검사
→ 공격 가능한 콘텐츠 대상 ray/hitbox 검사
→ 대상 있음: BASIC_ATTACK 실행, 같은 입력의 블록 손상 취소
→ 대상 없음 + 빈 주무기 + 웅크리기 + 허용 블록: 권투 미실행, 바닐라 손 파괴 허용
→ 그 외: BASIC_ATTACK 실행, 블록 손상 취소
```

- 곡괭이로 채굴할 때는 자유 슬롯의 블록 보호와 도구 등급을 검사한다. `전투 상태`만으로 채굴을 막지 않는다.
- 공격 후보가 블록 뒤, 사거리 밖, 아군, 관전자, 사망 개체면 `대상 없음`으로 처리한다.
- 블록이 보호·등급 부족·시설 소유 블록이면 채굴을 거부하되 허공 공격으로 자동 변환하지 않는다.
- 한 번의 스윙에서 `COMBAT_HIT`와 `BLOCK_BREAK`가 동시에 커밋되면 결함이다.

### 4.2 장비 내구와 파손

- WS 장비는 영구 삭제하지 않는다. 내구 `0`은 `BROKEN`이며 아이템 인스턴스는 보존한다.
- 서버 원장의 `currentDurability/maxDurability/durabilityPolicy`가 권위다. 바닐라 damage 값은 표시 미러다.
- 커스텀 기본 공격·스킬은 실행 데이터의 내구 비용을 서버가 직접 차감한다.
- 곡괭이의 허용 채굴은 `PlayerItemDamageEvent`를 입력으로 받아 정확히 한 번만 원장에 반영한다.
- 원장 내구가 0이 되는 타격은 바닐라 삭제를 차단하고 권위 이벤트 `EquipmentBrokenEvent`와 감사 이벤트 `EQUIPMENT_BROKEN`을 정확히 한 번 발행한다.
- 다른 Bukkit 플러그인의 slot 0 파손 관찰 호환을 위해 같은 전이에서 합성 `PlayerItemBreakEvent`를 한 번 추가 발행한다. 이 이벤트의 `brokenItem`은 전이 직전 ItemStack 복사본이며, 실제 장착 ItemStack 삭제·드롭·통계 증가의 권위로 사용하지 않는다.
- slot 0 인스턴스는 `MAIN_HAND`으로 명시 판정하고 `equipment-broken:{instanceId}:{breakOrdinal}` 멱등 키를 사용한다. `breakOrdinal`은 인스턴스별 파손 성공 횟수+1이므로 같은 전이 중복은 막고 수리 뒤 재파손은 허용한다. 파손 직전 복사본을 확보하지 못하면 `BROKEN` 전이를 커밋하지 않고 오류로 안전 정지한다.
- 두 이벤트 뒤 `BREAK_EQUIPMENT_MAIN_HAND`과 파손 사운드를 전송하고 다음 서버 틱에 slot 0 미러를 복원한다. 시각 효과는 이벤트 대체물이 아니며 이벤트와 같은 단일 전이에서만 발생한다.
- 합성 `PlayerItemBreakEvent`를 다시 WS 내구 차감 입력으로 해석하지 않는다. 외부 리스너가 장비 슬롯을 수정해도 다음 틱에 서버 원장의 `BROKEN` 미러로 복구한다.
- `BROKEN` 장비는 장착 미러는 유지하되 공격·옵션을 비활성화하고 수리 GUI로 안내한다.
- 바닐라 아이템은 기존 `PlayerItemDamageEvent/PlayerItemBreakEvent`를 그대로 사용한다.

### 4.3 파손 완료 판정

- slot 0 WS 장비 내구 `1`에서 커스텀 공격, 스킬, 허용 채굴을 각각 실행하면 원장 차감·두 파손 이벤트·미러 복구가 모두 1회다.
- 이미 `BROKEN`인 같은 인스턴스에서는 두 파손 이벤트가 다시 발생하지 않는다.
- slot 1~8의 바닐라 도구는 합성 이벤트 대상이 아니며 실제 바닐라 파괴 이벤트만 발생한다.
- 실제 클라이언트 검증 전 자동 테스트는 전이 정책과 이벤트 발행 명령의 단일성만 증명한다. 채굴 입력 자체는 `BLOCKED_E2E`를 유지한다.

## 5. 발견된 P0 설계 결함

| ID | 결함 | 보정 완료 조건 |
|---|---|---|
| `PDG-GAP-001` | `EQL-AR-*-*`, `EQL-D10-W-{class}` 와일드카드 | 모든 부위·무기군을 영구 ID로 전개 |
| `PDG-GAP-002` | D20/D50 세트 ID만 있고 실제 4부위 템플릿 없음 | 6세트×4부위 24개 등록 |
| `PDG-GAP-003` | 레시피 출력이 표시명뿐인 항목 다수 | 모든 입력·출력을 item ID로 교체 |
| `PDG-GAP-004` | 초반·후반 `경화 골재`, `정화 촉매`가 동명·다른 해금 | 표시명과 ID를 분리하고 변환식 정의 |
| `PDG-GAP-005` | 시설 46종 중 제작식·배치 아이템이 일부만 존재 | 각 시설의 kit/virtual/build 출력과 복구식 등록 |
| `PDG-GAP-006` | 적 패턴·소환체·장판·투사체가 텍스트 참조 | entity/skill/object 영구 ID 부여 |
| `PDG-GAP-007` | 실제 드롭·보상 후보를 결정할 loot 원장 없음 | 모든 획득 원천에 loot table·보장·멱등키 등록 |
| `PDG-GAP-008` | 전체 아이템 도감 위치·미해금 표현 누락 | 모든 아이템 고정 codex index와 발견 조건 등록 |
| `PDG-GAP-009` | r2에 item·skill·entity·loot schema/data 파일 없음 | 번들 구조·합계·manifest 계약 갱신 |
| `PDG-GAP-010` | RULES·SKILL·README의 C/Q 입력 설명 불일치 | slot 0 + Shift+2~9 계약으로 단일화 |
| `PDG-GAP-011` | 커스텀 내구 원장 필드만 있고 실행 규칙·이벤트 없음 | 비용·BROKEN·수리·재접속 fixture 확정 |
| `PDG-GAP-012` | 생산 준비 상태와 프로토타입 L0가 같은 것처럼 보임 | `PROTOTYPE_ONLY`와 생산 L0~L5 상태 분리 |

## 6. 별도 목록 산출물

| 문서 ID | 파일 | 포함 범위 |
|---|---|---|
| `CONTENT-CATALOG-INDEX-001` | Season 1 등록 콘텐츠 통합 색인 | 도메인 합계·ID 범위·교차 참조·게이트 |
| `ITEM-LIST-001` | Season 1 아이템 목록 | 인벤토리 표시 가능한 전체 아이템·도감 위치 |
| `MATERIAL-LIST-001` | Season 1 재료 목록 | 원재료·표본·가공품·상위·고유 재료 |
| `TOOL-LIST-001` | Season 1 도구·방어구 목록 | 채집 도구·무기·방어구·보조·장신구·부적 |
| `WEAPON-EQUIPMENT-LIST-001` | Season 1 무기·보조무기 목록 | 주무기72·보조무기11의 정확한 ID 투영 |
| `ARMOR-ACCESSORY-LIST-001` | Season 1 방어구·장신구 목록 | 방어구45·장신구24·부적10의 정확한 ID 투영 |
| `UTILITY-TOOL-LIST-001` | Season 1 상위 채집 도구 목록 | T3~T6 곡괭이·도끼·삽·괭이16 |
| `HIGH-TIER-MATERIAL-LIST-001` | Season 1 상위 재료 목록 | T3~T6 재료23의 정확한 ID 투영 |
| `RECIPE-LIST-001` | Season 1 조합법 목록 | 3×3·가공·장비·시설·호출·재건 전 레시피 |
| `SKILL-LIST-001` | 기존 문서 갱신 | 기본 공격 7종·액티브와 상황 스킬 42종·적/시설 실행 연결 |
| `SKILL-EFFECT-LIST-001` | Season 1 스킬 실행 효과 목록 | 스킬 49개 구조화 operation 배열 |
| `AUG-LIST-001~002` | 기존 문서 갱신 | 개인 49·파티 20과 실행 트리거·상한 |
| `AUGMENT-EFFECT-LIST-001` | Season 1 증강 실행 효과 목록 | 69개 고유 opcode·명시 trigger·상태 저장 범위 |
| `ENTITY-LIST-001` | Season 1 엔티티 목록 | 적·보스·소환체·투사체·장판·표시·노드 개체 |
| `ENEMY-ACTION-LIST-001` | Season 1 적 행동 목록 | 일반·정예·소환체 53종의 69행 action ID와 공통 실행 프로필 |
| `FACILITY-LIST-001` | 기존 문서 갱신 | 시설 46종과 kit·상태·네트워크·파괴·복구 |
| `LOOT-LIST-001` | Season 1 획득·드롭 목록 | 채집·적·사건·보스·분해·복구 획득 원장 |

### 6.1 설계 결함 처리 상태

| 범위 | 상태 | 증거 |
|---|---|---|
| GAP-001~008 | 설계 해결 | ITEM/MATERIAL/TOOL/RECIPE/ENTITY/FACILITY/LOOT 목록 |
| GAP-010 | 설계 해결 | RULES·SKILL·UX의 slot0+Shift 숫자 계약 |
| GAP-011 | 설계 해결 | TOOL-LIST 내구·BROKEN, GRAPH-AUDIT 입력 경계 |
| GAP-004 파생 도구 순환 | 설계 해결 | GRAPH-FIX-001~004 |
| GAP-009·012 | 설계 해결 | r2 66파일 번들 계약·생산 E2E와 프로토타입 상태 분리 |

## 7. 구현 착수 판정 재개방

2026-08-24 재감사에서 다시 연 `PDG-2~5`는 `s1-plan-20260824-r1`로 모두 닫혔다. 따라서 P0 기획 게이트는 종료됐고, 생산 기능 런타임보다 먼저 P0.5의 별도 `ws-content-r2.1` 생성기·schema·catalog·validator 투영만 시작할 수 있다. 기존 r1/r2 회차는 변경하지 않으며 Story 본문은 P8 전까지 작성하지 않는다.

1. 기본 별도 목록 10종과 장비·상위 재료 분리 투영 4종의 상태가 `DATA_LOCKED`다.
2. 와일드카드·표시명 참조·중복 ID·고아 ID가 0이다.
3. 모든 craftable item에 최소 하나의 recipe, 모든 non-craftable item에 최소 하나의 loot/reward source가 있다.
4. 모든 스킬·증강·장비 효과가 해석 가능한 trigger/effect/cap ID를 가진다.
5. 모든 엔티티가 spawn/despawn/reward owner와 리소스 팩 없는 폴백을 가진다.
6. 1·2·3·4인 신규 회차별로 Day 1 무보급 시작, 네 보스, Day 50 해금, Day 51+ 지연 복구와 Final 완료의 선행·재료·상태를 정적으로 검산한다. 실플레이 통과는 각 시작 인원의 `E2E-01`과 다인에서 혼자 남는 `E2E-04` 별도 증거로 확정한다.
7. slot 0의 전투·내구와 자유 슬롯의 채굴 E2E를 구현 인계 계약에서 검증한다.

재개 조건은 `NEXT-GOAL-S1-002`에서 `PDG-0~5`를 모두 `PASS`로 되돌리고 `PDG-6`의 정책 잠금을 보존한 채, 사용자 승인 기록과 동일 리비전의 구현 인계 계약을 남기는 것이다. Story payload 작성은 이 착수 조건의 예외로 `P8`까지 연기하되 출시 완료 조건에서는 제외하지 않는다. r2의 스텁·축약·생성기 추론은 기획 목록 누락으로 숨기지 않고 `PRODUCTION-COMPLETION-PLAN-001`의 `STUB/STRUCTURED_ONLY/PARTIAL_RUNTIME` 상태로 추적한다.
