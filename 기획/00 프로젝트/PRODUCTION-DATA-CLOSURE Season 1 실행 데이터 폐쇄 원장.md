# WildSurvival Season 1 실행 데이터 폐쇄 원장

## 문서 정보

| 항목 | 내용 |
|---|---|
| 문서 ID | `PRODUCTION-DATA-CLOSURE-001` |
| 상태 | `ACTIVE_CONTROL` |
| 역할 | 고정 콘텐츠 목록의 자유 서술을 기계 실행 수치·증거·비용 계약으로 닫고, 사용자 결정이 필요한 항목을 분리하는 통제 원장 |
| 상위 기준 | `VISION-001`, `DOC-AUTHORITY-001`, `PRODUCTION-DESIGN-GATE-001`, `CONTENT-CATALOG-INDEX-001` |
| 실행 기준 이력 | 기획 입력 `s1-plan-20260824-r1` → `ws-content-r2.1`, `S1_dev` |
| 최종 수정일 | 2026-08-24 |

## 1. 판정 원칙

이 문서는 기존 고정 ID를 새로 세지 않는다. 각 목록의 ID·도감 위치·표시명 소유권은 원 소유 문서에 남기고, 그 문서에 실행 수치가 없는 필드만 보충한다.

- `DATA_LOCKED`: 구현자가 추가 게임 디자인 판단 없이 데이터·런타임·테스트를 작성할 수 있다.
- `AUTHOR_DECISION_REQUIRED`: 하드코어 정체성이나 최종 서사처럼 코드 담당자가 임의로 결정할 수 없다.
- `CLIENT_E2E_REQUIRED`: 설계나 자동 테스트 문제가 아니라 실제 바닐라 클라이언트 입력·표현 증명이 필요하다.
- 생성기는 이 문서의 표를 자연어로 재해석하지 않는다. 다음 r2 스키마 리비전에서 각 값을 명시 필드로 옮긴 뒤에만 런타임이 사용한다.
- Story 한국어 대사·로그 원문은 이 문서가 창작하지 않는다. ID·트리거·폴백만 기존 `STORY-DATA-001` 권위를 따른다.

## 2. 카테고리별 고정 목록과 완료 단위

| 범주 | 소유 문서 | 현행 기획 수 | 개별 완료 단위 | 기존 r2 판정 |
|---|---|---:|---|---|
| 재료·진행 증명 | `MATERIAL-LIST-001`; T3~T6 투영 `HIGH-TIER-MATERIAL-LIST-001` | 60 | 전체60·상위23의 획득·개인/공용 귀속·소비·복구 | `PARTIAL_RUNTIME` |
| 비장비 아이템 | `ITEM-LIST-001` | 62 | 보유·사용·거부·환불·도감 | `PLANNED_62/RUNTIME_61` |
| 장비·상위 도구 | `TOOL-LIST-001`; 분리 투영 `WEAPON/ARMOR/UTILITY-*-LIST-001` | 178 | 주/보조83·방어구/장신구79·유틸리티16의 제작·인스턴스·장착·고유 효과·파손·수리 | `PARTIAL_RUNTIME` |
| 레시피 | `RECIPE-LIST-001` | 282 | 3×3 일치·수량·태그·증명·원자 출력 | `PLANNED_316/RUNTIME_315` |
| 플레이어 스킬 | `SKILL-LIST-001` | 49 | 입력·비용·쿨다운·표적·효과·복구 | `PARTIAL_RUNTIME` |
| 개인 증강 | `AUG-LIST-001` | 49 | 드로우·선택·효과·상충·저장 | `PARTIAL_RUNTIME` |
| 파티 증강 | `AUG-LIST-002` | 20 | Day 드로우·투표·파티 효과·인원 보정 | `PARTIAL_RUNTIME` |
| 적·보스·지원 개체 | `ENTITY-LIST-001` | 91 | 생성·행동·수명·보상 권위·cleanup | `PLANNED_92/RUNTIME_91` |
| 시설 | `FACILITY-LIST-001` | 46 | 설치·작업 opcode·비용·파괴·복구 | `PARTIAL_RUNTIME` |
| 획득·드롭 | `LOOT-LIST-001` | 62 | 유효 참여·개인/파티 수령·중복 방지 | `PARTIAL_RUNTIME` |

고정 수 일치는 목록 완성 판정이고 실제 플레이 완성 판정이 아니다. 위 각 ID의 정상·거부·재접속·재시작 경로가 닫힐 때까지 카테고리를 `VERIFIED`로 올리지 않는다.

## 3. 소모품·개인 오염 실행 잠금

### 3.1 개인 오염

| 필드 | 고정값 |
|---|---|
| 저장 범위 | 플레이어별 `0.00~100.00`, 소수 둘째 자리까지 저장 |
| 갱신 주기 | `CORR-001`에 따라 5초, 효과 단계 판정은 값이 실제 임계선을 넘은 경우만 발행 |
| 사망·재접속 | 완전 사망에도 보존, 다른 회차 반입 금지, 재접속·재시작 복원 |
| 하한·상한 | 모든 증감 뒤 `clamp(0,100)` |
| 정화 앰풀 | `WSI-CONS-PURIFY_AMPOULE` 1개당 개인 오염 `-15.00`, 전투당 2회 |
| 상태 관계 | 정화 앰풀은 STATUS 중첩을 제거하지 않는다. 독·출혈·화상·CC는 전용 소모품만 처리 |

### 3.2 미확정이었던 소모품

| ID | 실행값 | 소비 시점 | 중첩·거부 |
|---|---|---|---|
| `WSI-CONS-AP_STIM` | 현재 AP 즉시 `+10`, 이후 5초간 매초 `+3`(총 +25), 최대 AP 초과분 소멸 | 검증 성공 뒤 즉시 소비·첫 회복, 이후 20틱 간격 5회 | 전투당 1회, 지속 중 재사용·갱신·중첩 거부, `EXHAUSTED`·탈진을 제거하지 않음 |
| `WSI-CONS-RESCUE_BRACE` | 다음 구조의 피격 중단 피해 임계 `+10%` | 첫 유효 구조 진행 틱 | 강화형과 합산하지 않고 높은 값 하나만 예약 |
| `WSI-CONS-REINFORCED_RESCUE_BRACE` | 다음 구조의 피격 중단 피해 임계 `+25%` | 첫 유효 구조 진행 틱 | 기본형 예약이 있으면 강화형으로 교체하고 기본형 예약은 유지 수량으로 반환 |

구조 대상·거리·AP 검사가 실패하거나 첫 유효 진행 틱 전에 구조를 취소하면 고정대를 소비하지 않는다. 소비 후 같은 구조가 중단되면 효과와 수량은 반환하지 않는다.

AP 자극제의 남은 펄스 수와 다음 펄스까지 남은 서버 틱은 플레이어 회차 상태에 저장한다. 재접속·청크 언로드와 무관하게 실행 중 회차의 서버 틱마다 감소하고 최대 AP 상한을 넘기지 않는다. 서버가 중단되어 틱이 발생하지 않은 시간은 5초에 산입하지 않으며, 재시작 뒤 저장된 남은 틱부터 계속한다.

## 4. 탄약 선택·효과 잠금

### 4.1 입력과 원장

- 탄약 아이템 1개는 원장 1발이다. 제작 출력 수를 다시 묶음 배율로 곱하지 않는다.
- slot 1~8에서 탄약 아이템 우클릭은 해당 스택 전량을 개인 탄약 원장에 입금한다.
- 활·석궁을 slot 0에 장착한 전투 자세에서 `Q`를 누르면 호환 탄약을 순방향 순환한다. slot 1~8의 `Q`는 바닐라 드롭이며 WS가 가로채지 않는다.
- 장비 GUI에서도 활·석궁별 선택 탄약을 직접 지정할 수 있다. `Q` 순환과 GUI는 같은 `selectedAmmoByWeaponClass`를 변경한다.
- 선택 탄약이 0발이면 일반 화살로 한 번 폴백하고 액션바로 알린다. 일반 화살도 없으면 공격을 거부하며 AP·쿨다운·장전 상태를 소비하지 않는다.
- 발사 요청은 `validate→reserve ammo/AP→spawn/resolve→commit` 순서다. 서버가 발사체 생성 전 실패하면 전량 롤백한다.

### 4.2 탄약 5종

| ID | 호환 | 정확한 특수 효과 | 실패·중복 방지 |
|---|---|---|---|
| `WSI-AMMO-ARROW_BUNDLE` | 활·석궁 | 일반 공격 실행 데이터만 적용 | 발사 1회당 1발 |
| `WSI-AMMO-PIERCING_BOLT_BUNDLE` | 석궁 | 첫 유효 적중 1체의 피해 계산에 `PEN +12`; 일반 PEN 상한 유지 | 관통 후속 대상에 보너스 없음, 벽 충돌도 1발 소비 |
| `WSI-AMMO-PURIFY_ARROW_BUNDLE` | 활·석궁 | `CORRUPTED` 또는 `PURIFY_VULNERABLE` 대상에 `PURIFY_EXPOSED` 6초. 다음 파티 `PURIFY/CLEANSE` 효과가 오염 압력 1단을 낮추고 표식을 소비 | 일반 피해는 유지, WSR·표본·드롭 생성 0, 같은 sourceChain 재발동 0 |
| `WSI-AMMO-RESONANCE_BOLT_BUNDLE` | 석궁 | 적중 순간 패턴이 `INTERRUPTIBLE`이면 해당 발사의 최종 브레이크 `×1.50` | 그 밖에는 일반 볼트와 동일, 패턴 종료 뒤 지연 적중은 보너스 없음 |
| `WSI-AMMO-STABILIZER_DART_BUNDLE` | 석궁 | 32m 시야선의 아군 또는 아군 시설에 피해 없이 약한 개인/시설 오염 압력 1단 완화 | 대상별 20초, 적·빈 공간이면 발사 전 거부하고 탄약·AP·쿨다운 미소비 |

## 5. 시설 작업 비용·상태 잠금

### 5.1 명시 비용

| 시설·opcode | 입력 ID | 수량·단위 | 실행 계약 |
|---|---|---|---|
| `FAC-S03 / REFORGE` | `WSR-REDSTONE` | 재련 확정 1회당 1 | 후보 미리보기·취소는 무료, 새 옵션 커밋과 같은 TX에서 소비 |
| `FAC-S11 / MEDICAL` | `WSR-RATION` | 환자 1명의 부상 1단계 회복당 1 | 보스·잔존 공세 중 거부, 해독·구조 정보 열람은 무료 |
| `FAC-S12 / GRAVE_RECOVERY` | `WSR-REDSTONE` | 유품 이전 요청당 2 | 원본 유품 `remainsId` 잠금 뒤 소비, 이전 실패 시 전량 반환 |
| `FAC-D04 / TAUNT_BEACON` | `WSR-REDSTONE` | 활성화당 2 | 반경 32m 적 목표 우선 20초, 시설별 60초 재사용, 보스 강제 도발 금지 |
| `FAC-S17 / POWER_DISTRIBUTE` | `WSR-COAL` | 입금 1개당 원시 전력 10 | 배치 TX 뒤 연결 시설 전력 원장으로 분배 |

### 5.2 동력 분배

| 시설 레벨 | 손실률 | `WSR-COAL×5`의 전달 전력 |
|---:|---:|---:|
| 1 | 10% | 45 |
| 2 | 8% | 46 |
| 3 | 6% | 47 |
| 4 | 4% | 48 |
| 5 | 2% | 49 |

동력 입금은 5개 단위만 허용한다. `delivered=floor(coalCount×10×(1-lossRate))`이며 플레이어가 GUI에서 대상 시설과 수량을 확인한 뒤 커밋한다. 시설망이 끊기거나 대상 용량이 부족하면 소비하지 않는다. 자동으로 개인 자원을 가져오지 않으며 `FAC-S16` 전에는 요청자의 개인 원장만, 이후에는 GUI에서 명시 선택한 개인 또는 공용 원장만 사용한다.

## 6. 재건 시설 시험 증거 잠금

### 6.1 공통

- 시험은 자연 날씨·특정 생물군계·고정 좌표를 기다리지 않는다. 시설 GUI가 결정론적 시험 펄스를 제공한다.
- 각 성공 증거는 `proof:{facilityInstanceId}:{testId}:{revision}`으로 한 번만 커밋한다.
- 청크 언로드·서버 중단은 진행 시간을 정지한다. 실패는 투입 고유 부품을 소각하지 않는다.
- C28-A~D는 각각 해당 재건 시설이 조립 후 시험을 통과해 `READY`를 확정할 때 완료한다. 시험 성공 증거는 조립한 시설의 시험 커밋에서만 발행한다.
- 네 하위 노드와 `RS-D47-SYNTHESIS`가 모두 확정되면 C28을 완료한다. 결합 연구와 시설 시험은 어느 쪽부터 완료해도 된다.

| 시설 | 시작 조건 | 성공 증거 | 실패 조건·재시도 |
|---|---|---|---|
| `FAC-R01` | `ASSEMBLED` | 구조 결합 120초와 GUI 시험 펄스의 손상·수리 사이클 1회를 마친 뒤 `R01-STRUCTURAL-CYCLE`을 커밋해 `READY` | 시험 펄스는 GUI의 시험용 체력에 적용한다. 실패한 사이클은 같은 시설에서 다시 시험한다. |
| `FAC-R02` | `ASSEMBLED` | 실제 시설의 유효 출력을 과부하 없이 연속 60초 유지하면 `R02-POWER-OUTPUT`을 커밋해 `READY` | 시험 중 출력이 끊기거나 과부하가 발생하면 60초를 다시 센다. |
| `FAC-R03` | `ASSEMBLED`, R02 READY, 동일 96블록 네트워크 | §6.2의 세 방향 배치 계획과 방향별 보정값을 잠근다. GUI 세 행의 방향과 수치가 모두 맞고 최신 배치 계획이 유효하면 `R03-DIRECTION-MATCH:{direction}` 3개를 커밋해 `READY` | 15초마다 다음 입력 행 하나를 평가한다. 선택되지 않은 방향은 `NEGATIVE:DIRECTION`, 유효 방향은 `SIGNED_RESIDUAL=target-input`을 제공한다. 계획이 달라지면 영향받은 행만 다시 검증하며 자원과 유효 증거는 보존 |
| `FAC-R04` | `ASSEMBLED`, R02 READY | §6.3에 따라 실제 방문 환경 둘 또는 실제 방문 환경 하나와 승인된 모의 반응 하나를 선택한다. 두 시험을 각각 10초 완료하면 서로 다른 `R04-ENV-REACTION` 증거를 커밋해 `READY` | 중복·미방문 실제 환경·승인 조건을 잃은 모의 반응은 거부한다. 동력·네트워크 단절 시 진행을 정지하고 먼저 확정한 증거를 보존 |
| `FAC-R05` | C29 시험 진입, R03 READY, 비용을 지불한 말뚝 3기 `PLACED` | 잠긴 세 방향에 말뚝을 하나씩 설치하거나 §6.2의 임시 관측점에 연결한다. 해당 방향·해답 수치를 입력해 각각 5초 교정하고 세 `R05-STAKE-CALIBRATED:{direction}`을 커밋해 `CALIBRATED` | 물리 배치 조건 위반·중복 연결은 거부한다. 변경된 결합만 재검사하며 기존 말뚝과 유효 증거는 보존 |

### 6.2 R03 방향 계획과 R05 배치

R05 실물은 R03과 같은 월드·96블록 네트워크에서 수평거리 `16~48m`, 절대 방위 중심선 `±22.5°`, 높이 차 `≤12m`, 다른 실물 말뚝과 거리 `≥16m`를 만족해야 한다. `BASE-001` §3과 `RULES-001` §7에 따라 현재 보더 안의 충돌 없는 지면과 허용된 접근 경로를 확인한다. 보호 구역, 포탈, 활성 보스 전장 및 설치를 금지한 위치는 거부한다. 미확인 지형은 검증을 마칠 때까지 유효 후보나 후보 부재의 근거로 세지 않는다.

R03이 방향 집합을 처음 잠그거나 교정을 확정하기 전에 서로 다른 세 방향에 실물 위치를 하나씩 배정할 수 있는지 확인한다. 각 후보가 개별 조건과 상호 이격을 모두 만족해야 한다. GUI에는 방향마다 가까운 유효 후보를 최대 5개 보여 주고, 조합 판정에는 해당 구간의 유효 후보 전체를 사용한다. 최초 방향 조합에서 세 위치를 얻지 못하면 남은 방향 조합을 비용 없이 검토한다.

재계산은 새로 뽑지 않고 기존 `runId+facilityInstanceId+contentRevision` 시드의 방향 순서를 쓴다. 여전히 유효한 방향·정수 보정값·결합은 고정하고 남은 방향에서 실물 위치 수가 가장 많은 조합을 택한다. 동률이면 시드 방향 순서, R03까지의 거리, 좌표 순으로 정한다. 보정값은 기존 시드로 각 방향마다 정수 `-20~+20`에서 독립적으로 정한다. GUI는 1단위 증감을 사용하며 방향 중복을 거부한다. 잠근 방향·값과 배치 계획, 현재 입력·평가 순서·마지막 단서 틱을 회차에 저장한다. 제출 시 `revision`과 지형·권한을 다시 확인하고 불일치하면 영향받은 축만 재계산·재교정한다. 기존의 유효 증거와 말뚝 원장은 보존한다.

유효한 기존 결합을 유지한 채 조합을 바꿔도 실물 위치가 셋 미만임을 확인한 경우에만 R03 계획에 빈 방향을 기록한다. C29 진입 후 그 방향에 이미 비용을 낸 실제 R05 인스턴스 하나를 R03 GUI의 임시 관측점에 연결해 `PLACED`로 기록한다. 방향별로 서로 다른 말뚝 인스턴스를 요구하고 배치 또는 연결 시점과 교정 확정 시 계획과 인스턴스가 유효한지 확인한다. 방향·보정값 제출과 5초 교정 및 증거 커밋은 실물 배치와 같다. 관측점은 논리 연결이며 실물 배치는 계속 기존 승인 조건을 검사한다. 시험 중 계획 변경과 재연결에는 기존 말뚝을 재사용하며 제작·환급·재료 지급은 발생하지 않는다.

Final에는 준비 기록의 말뚝 인스턴스와 교정 증거만 넘긴다. 전투용 말뚝 세 개는 `FINAL-001` §5의 전장 배치 조건을 충족해야 하며 임시 관측점은 전장 Manifest, 전투 판정과 출력에 포함하지 않는다.

### 6.3 R04 실제 환경과 모의 반응

실제 환경 ID는 Bukkit 레지스트리의 `dimensionKey|biomeKey`다. 등록 플레이어가 실제로 진입한 첫 틱에만 `visitedEnvironment(environmentId, playerUuid, firstVisitedTick)`을 회차 원장에 추가한다. 서로 다른 실제 방문 환경 두 곳을 시험할 수 있다면 이 경로를 쓴다. 환경의 위험도·온도·오염 단계는 실제 방문 기록의 자격을 바꾸지 않는다.

실제 방문 환경이 한 종류이고 현재 회차의 허용 월드·보더와 개방된 합법 이동 경로를 기준으로 접근 가능한 두 번째 유효 환경이 없음을 서버가 확인한 경우, R04 GUI에서 기존 물·광물·생체 중 승인된 범주의 모의 반응 한 건을 고를 수 있다. 이 판정은 회차의 월드 접근 규칙과 검증한 환경 목록을 기준으로 한다. 단순 미방문, 미탐색·미확인 구간 또는 탐색 실패만으로는 열리지 않는다. 시험 시작과 커밋 때 자격을 검사한다. 시험 중 두 번째 실제 환경에 접근할 수 있게 되면 미확정 모의 시험을 닫고 확정된 실제 반응을 보존한다.

실제 환경과 모의 반응은 각각 10초를 시험한다. 실제 증거 `R04-ENV-REACTION:{environmentId}`의 문맥과 모의 증거 `R04-ENV-REACTION:SIMULATED:{category}`의 문맥은 구분하고, 모의 반응은 방문 원장에 쓰지 않는다. 모의 증거는 최대 하나만 인정하며 같은 범주를 반복 시험해도 추가 문맥으로 세지 않는다. 완료된 증거는 유효한 자격으로 확정된 시험 결과로 보존한다.

## 7. 연구 25노드 기계 판독 계약

### 7.1 비용 동가치

| 연구 비용 | 자원 태그 | 허용 ID·가치 |
|---|---|---|
| `general` | `CONSTRUCTION` | `WSR-WOOD:1`, `WSR-STONE:1`, `WSR-HARD_AGGREGATE:4`, `WSR-STABILIZED_FRAME:8` |
| `metal` | `METAL` | `WSR-IRON:1`, `WSR-METAL_PLATE:1`, `WSR-REFINED_ALLOY:2`, `WSR-REINFORCED_ALLOY:3`, `WSR-HIGH_DENSITY_ALLOY:6` |
| `signal` | `SIGNAL` | `WSR-REDSTONE:1`, `WSR-COPPER_COIL:2`, `WSR-NEURAL_CIRCUIT:4`, `WSR-RESONANCE_COIL:6` |
| `specialist` | `SPECIAL` | `WSR-MAGIC_CRYSTAL:1`, `WSR-PURIFY_CATALYST:3`, `WSR-PATTERN_RESIDUE:5`, `WSR-INTERRUPT_CORE:8` |

위 표는 연구 결제에 적용한다. 마력 결정 1개의 연구 `SPECIAL` 가치는 1이다. 시설 키트 비용의 가치는 [RECIPE-LIST-001 §6](<../04 장비와 경제/RECIPE-LIST Season 1 조합법 목록 기획서.md>)을 따른다. 인원 배율은 1/2/3/4인에서 `0.70/0.85/1.00/1.15`이며 0이 아닌 각 축에서 기본값에 배율을 곱한 뒤 소수점을 올린다(`ceil(base×multiplier)`). 서버는 승인된 재료에서 각 축의 목표 가치와 정확히 일치하는 조합 중 아이템 수가 가장 적은 것을 선택하고, 동률이면 위 표의 오른쪽 고가 ID부터 선택한다. 같은 ID의 재료를 여러 명이 승인했다면 요청자, 기여 승인 순서에 따라 배정한다.

- 개인 결제는 요청자 개인 원장·인벤토리와 해당 요청의 `CONTRIBUTE`에서 각 팀원이 승인한 자기 재료를 사용한다. `FAC-S16` 설치 전후에 같은 방식을 쓸 수 있다. 승인은 작업·비용 축·재료 ID·최대 수량별로 받으며 실제 값과 소유자별 차감 수량을 `QUEUED` 예약 전에 표시한다.
- 공용 결제는 `FAC-S16 ACTIVE` 이후 권한 있는 요청자가 GUI에서 선택한 지급 원장의 공용 물류고 잔액 한 곳에서만 처리한다. 개인 결제와 공용 결제는 따로 처리한다. 개인 보상은 수령이 확정된 뒤 소유자의 승인으로 쓸 수 있고, 공용 재료는 승인된 입금이 확정된 뒤 공용 결제에 쓸 수 있다. [REWARD-001 §4](<../04 장비와 경제/REWARD 통합 보상 시스템 상세 기획서.md>)
- 정확한 합을 만들 수 없으면 예약하지 않는다. GUI에 비용 축의 목표 가치, 현재 승인 조합으로 낼 수 있는 목표 이하 최대 가치, 추가로 필요한 재료 ID·수량의 후보를 표시한다. 예를 들어 `SPECIAL` 10에 중단 코어(8)와 안정 정화 촉매(3)만 있다면 마력 결정(각 1)을 두 개 더 확보해 8+1+1로 낼 수 있다. 패턴 잔재(각 5) 두 개가 가용하면 5+5도 가능하다. 마력 결정은 Day 6+에 C05의 `WSRCP-P08`로 휴대 분석기에서 가공하거나 엘리트 보상으로 얻는 등록 실물 `WSR-MAGIC_CRYSTAL`이다. [CRAFT-001 §3](<../04 장비와 경제/CRAFT 제작·가공 레시피 매트릭스 기획서.md>), [MATERIAL-LIST-001](<../04 장비와 경제/MATERIAL-LIST Season 1 재료 목록 기획서.md>)
- 예약·소비 확정·해제·환불은 `analysisJobId`와 소유 원장별로 기록한다. 처리 전 승인 철회와 취소는 원래 원장에 예약을 풀고, 처리에 들어가면 [RESEARCH-001 §7](<../05 세계와 생존/RESEARCH 연구·분석·대응책 시스템 상세 기획서.md>)의 취소와 환불을 적용한다.

### 7.2 증거 원자

- 표본 원자는 `SAMPLE(type,tags,sourceId,sourceInstance,context,quality)`이며 제출 시 `consumedByJob`으로 예약한다.
- 관측 원자는 `OBS(code,subjectId,contextId,result,sourceChainId)`이며 동일 `sourceChainId+code+result`는 한 번만 센다. `BREAK_DAMAGE_COMMITTED`에서 대응 수단을 비교할 때는 브레이크 피해가 양수로 확정된 실행에 기록된 `actionTag` 하나를 사용한다.
- 진행 증명은 `PROOF(id)`이며 존재만 검사하고 연구에 소각하지 않는다.
- `DISTINCT_SOURCE n`, `DISTINCT_ROLE n`, `DISTINCT_CONTEXT n`, `DISTINCT_ACTION_TAG n`, `BEFORE_AFTER n`, `SUCCESS_FAILURE n`은 `RESEARCH-001` 비교 규칙을 그대로 기계 연산한다.

### 7.3 노드별 술어

| 연구 ID | 정확한 입력 술어 |
|---|---|
| `RS-D01-SAMPLE` | `SAMPLE type ENVIRONMENT 1 + MINERAL 1`, 서로 다른 sourceId |
| `RS-D03-SEPARATION` | `BEFORE_AFTER(CORRUPTION_PURIFY) 1 + SAMPLE type MINERAL 1` |
| `RS-D05-DOCTRINE-I` | `OBS ENEMY_ROLE_SEEN DISTINCT_ROLE 2 + OBS PATTERN_RESOLVED DISTINCT_SOURCE 2` |
| `RS-D07-FIELD-REPAIR` | `SUCCESS_FAILURE(EQUIPMENT_REPAIR) 1`, 같은 장비 등급 축 |
| `RS-D09-RESONANCE` | 최소 Day 9, 선행 `DISC-C06`, `SAMPLE tag RESONANCE DISTINCT_SOURCE 2` |
| `RS-D11-NEURAL` | `SAMPLE type BIOLOGICAL DISTINCT_ROLE 2 + OBS STATUS_APPLIED:SILENCE 1` |
| `RS-D13-TOXIN` | `BEFORE_AFTER(POISON_CLEANSE) 1 + BEFORE_AFTER(BLEED_CLEANSE) 1` |
| `RS-D15-DOCTRINE-II` | `OBS STRATEGY_SEEN DISTINCT_SOURCE 4 + OBS ELITE_DEFEATED 1` |
| `RS-D18-JAMMING` | `OBS REVIVE_INTERRUPTED_OR_RESISTED 1 + SAMPLE tag RESONANCE 1` |
| `RS-D20-AMALGAM` | `SAMPLE source BOSS-D20 1 + SUCCESS_FAILURE(STRUCTURE_BREAK) 1` |
| `RS-D21-MOBILE-PURIFY` | `BEFORE_AFTER(CORRUPTION_PURIFY) 2`의 context가 서로 다름 + `SAMPLE type ENVIRONMENT DISTINCT_CONTEXT 2` |
| `RS-D23-MUTATION-MAP` | `SAMPLE tag MUTATION DISTINCT_CONTEXT 3`, 전체 sourceId 최소 2 |
| `RS-D25-AUGMENT-RESONANCE` | `OBS PERSONAL_AUGMENT_TRIGGER DISTINCT_CONTEXT 3`, augment tag 서로 다름 |
| `RS-D27-RIFT-STABILITY` | `OBS RIFT_STABILIZED DISTINCT_CONTEXT 2 + BEFORE_AFTER(RIFT_PURIFY) 1` |
| `RS-D29-CORE-SIGNAL` | `OBS RESONANCE_BEARING DISTINCT_CONTEXT 3 + SAMPLE tag MUTATION 1` |
| `RS-D31-BREAK-TELEMETRY` | `OBS BREAK_DAMAGE_COMMITTED DISTINCT_ACTION_TAG 3`. 승인 태그 `PARRY`, `COUNTER`, `STATUS_CONVERT` 각각 1개. 무기군 구분 없이 `EV50-D31-BREAK-TELEMETRY`와 같은 관측을 사용 |
| `RS-D33-INTERRUPT` | `SUCCESS_FAILURE(PATTERN_INTERRUPT) 1 + OBS INTERRUPTIBLE_CHANNEL_SEEN DISTINCT_SOURCE 2` |
| `RS-D36-PHASE-ARMOR` | `BEFORE_AFTER(PHASE_ARMOR) 1 + OBS STATUS_TRANSFORMED DISTINCT_SOURCE 2` |
| `RS-D39-RESONANT-BREAKER` | `OBS BOSS_PATTERN_SEEN DISTINCT_SOURCE 4 + SAMPLE tag RESONANCE DISTINCT_SOURCE 3` |
| `RS-D41-REBUILD-A` | `PROOF WSP-REBUILD-PART-A + OBS STRUCTURAL_TEST DISTINCT_SOURCE 3` |
| `RS-D42-REBUILD-B` | `PROOF WSP-REBUILD-PART-B + OBS POWER_OUTPUT_TEST DISTINCT_SOURCE 3` |
| `RS-D43-REBUILD-C` | `PROOF WSP-REBUILD-PART-C + OBS RESONANCE_BEARING DISTINCT_CONTEXT 5` |
| `RS-D44-REBUILD-D` | `PROOF WSP-REBUILD-PART-D + OBS PURIFY_REACTION DISTINCT_CONTEXT 3` |
| `RS-D47-SYNTHESIS` | 앞선 A~D 연구 `UNLOCKED` + `OBS PORTABLE_FALLBACK_SUCCESS 1` |
| `RS-D49-CALIBRATION` | `OBS R03_DIRECTION_MATCH DISTINCT_CONTEXT 3 + OBS R04_ENV_REACTION DISTINCT_CONTEXT 2 + OBS R05_STAKE_CALIBRATED DISTINCT_CONTEXT 3`. R04는 §6.3에서 확정한 실제 두 문맥 또는 실제와 승인된 모의 문맥 각 하나를 인정한다. |

선행 발견·연구는 문자열에서 추론하지 않고 다음 데이터 리비전의 `prerequisiteDiscoveryIds[]`, `prerequisiteResearchIds[]`, `minimumDay` 필드로 분리한다. 위 술어는 `evidenceExpression` 구조체로 이동하며 `comparisonInput`은 표시 전용으로 남긴다.

### 7.4 C28 사전 관측의 출처

`RS-D41-REBUILD-A`부터 `RS-D44-REBUILD-D`까지의 선행 발견은 C27이다. 각 연구의 Day 하한, 비용과 증거 개수는 §7.1 및 `RESEARCH-001` §8을 따른다. 다음 관측은 해당 재건 시설이 없을 때도 받을 수 있다.

| 코드 | 유효 출처와 중복 판정 |
|---|---|
| `STRUCTURAL_TEST` | 앞선 시설의 손상·수리 시험이나 C27 현장 분석 배열의 구조 시편 시험을 기록한다. C27 현장 분석에는 1인이 순차로 시험할 수 있는 독립 시편 3개를 제공한다. 같은 시설 또는 시편의 재시도는 출처 1개로 센다. |
| `POWER_OUTPUT_TEST` | 균열 에너지를 포집한 세 지점 또는 Day 42 임시 시험 프레임의 세 측정 지점을 기록한다. 시험 프레임은 60초 중 유효 출력 45초 조건을 쓴다. 같은 지점을 다시 시험해도 한 출처로 센다. |
| `RESONANCE_BEARING` | 관측 배열 또는 휴대 분석기로 판독한 공명 신호를 기록한다. 이전의 유효 관측을 소급 인정한다. 부족하면 C27 분석에서 네 부품의 공명과 현장 신호를 독립 문맥으로 하나씩 순차 측정한다. 방향만 바꿔 같은 신호를 반복 측정해도 문맥 하나로 센다. |
| `PURIFY_REACTION` | 정착 정화기 또는 휴대 정화기로 물·광물·생체 표본의 반응을 기록한다. 동일 범주의 반응을 반복해도 문맥 하나로 센다. |

`PORTABLE_FALLBACK_SUCCESS`는 Day 47 이동 중계 사건 또는 그 대체 후보의 휴대 분기를 완료할 때 발행한다. `RS-D47-SYNTHESIS`는 A~D 연구의 `UNLOCKED`와 이 관측 한 건을 확인해 시작한다. 시설 조립 전에도 착수할 수 있다. C28을 완료할 때는 §6의 시설 시험 증거도 함께 확인한다.

## 8. 사용자·서사 결정 게이트

### 8.1 완전 사망 뒤 희귀 부활

2026-08-24 사용자 권위로 `REVIVAL_ITEM`을 선택하고 `WSI-CONS-REVIVAL_CORE`, `WSRCP-D31-S01`, codex 0118을 ITEM/RECIPE/DEATH 권위에 반영했다. 당시 기획 고정 수는 아이템 62·레시피 316·도감 335이며 당시 r2 61·315·334와의 차이는 P0.5 투영 게이트가 소유한다.

| 선택 | 결과 | 영향 |
|---|---|---|
| `REVIVAL-ITEM` 권장 | Day 31+ 희귀 파티 귀속 부활 코어 1종, 플레이어당 회차 1회, 안전 시설 10초 채널 | 아이템 +1, 레시피 +1, 도감 +1; 전멸은 복구 불가 |
| `NO-REVIVAL` | 완전 사망은 해당 회차에서 영구 관전 | 목록 수 불변, 하드코어 강도 최고 |
| `FACILITY-ONLY` | Day 41+ 재건 시설의 고비용 부활 작업 | 목록 수 불변, 시설/자원 계약 추가 |

런타임 반영 전에는 기존 `DEAD`·유품·관전만 유지하며 가짜 부활 버튼이나 관리자 명령을 정상 플레이 경로로 노출하지 않는다.

### 8.2 Story 원문

`STORY-DATA-001`의 장면 73개·선택 기록 9개 ID/트리거는 유지한다. 작성 방식은 `CHAPTER_REVIEW`로 사용자 잠금됐지만, 한국어 대사·로그 본문·화자 말투·선택지 최종 문구 작성은 전체 플레이 가능 판정 뒤 최종 단계까지 연기한다. 그전에는 ID와 요약 키만 표시하는 개발 폴백을 허용하되 출시 완료로 인정하지 않는다.

## 9. 실제 플레이 전환 순서

| 순서 | 작업 묶음 | 진입 조건 | 종료 증거 |
|---:|---|---|---|
| 1 | r2.1 스키마·생성기 데이터 폐쇄 | `s1-plan-20260824-r1` 승인 | 자연어 추론 0, L0 참조·수량·경계 전수 통과 |
| 2 | 개인/공용 자원·제작·도감·메뉴 | 1 | FAC-S16 전후 원장, 282 제작식, 300 고정 도감, Shift+F 실클라 E2E |
| 3 | 아이템·탄약·장비·도구 | 2 | 62+178 ID의 사용/장착/파손/복구 상태 원장 전부 `VERIFIED` |
| 4 | 스킬·개인/파티 증강·상태 | 3 | 49+69+21 ID의 효과·상충·저장·인원 행렬 통과 |
| 5 | 적·지원 개체·드롭·Day 사건 | 4 | 91 엔티티·69 적 행동·62 loot·Day1~50 생성/cleanup/보상 통과 |
| 6 | 시설·연구 | 2~5의 의존 기능 | 46 opcode와 연구25 노드 정상/거부/중단/재시작 통과 |
| 7 | 보스·Final 기계 완성 | 4~6, `REVIVAL_ITEM` 데이터 | Day10/20/30/40, Day50 TX, 개발 폴백으로 전체 완주 |
| 8 | Story 최종 작성 | 전체 플레이 가능 판정 | `CHAPTER_REVIEW`, 원문 표현 E2E |
| 8 | 멀티플레이·성능·장애 복구 | 모든 기능 카테고리 `VERIFIED` | 1~4인, p95 tick≤50ms, 강제 종료·재시작·중복/유실 0 |

실제 바닐라 클라이언트가 필요한 slot 0 입력, Shift 숫자, Shift+F, 3×3 GUI 중복 클릭, 블록 설치·채굴, 시설 표시, 피해 숫자는 콘솔·`/setblock`·MockBukkit으로 대체 통과시키지 않는다.

## 10. 즉시 후속 작업

1. `research.schema.json`에 자원 가치표 참조, 선행 ID 배열, `evidenceExpression`을 추가한다.
2. `item.schema.json`에 `compatibleWeaponClasses`, `selectionOrder`, `effectOpcode`, 명시 수치 필드를 추가한다.
3. `facility.schema.json`에 `operationCost`, `cooldownSeconds`, `durationSeconds`, `evidenceContract`를 추가한다.
4. 생성기가 이 문서의 잠금값을 출력하도록 원 소유 목록 표에도 같은 필드를 반영한다.
5. L0 validator가 자유 서술만 있고 명시 실행 필드가 없는 레코드를 거부하게 한다.
6. 데이터 폐쇄 커밋 뒤에만 연구·특수 탄약·차단 시설 opcode 구현을 시작한다.
