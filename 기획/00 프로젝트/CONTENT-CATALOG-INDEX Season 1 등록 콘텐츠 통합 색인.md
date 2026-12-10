# WildSurvival Season 1 등록 콘텐츠 통합 색인

## 문서 정보

| 항목 | 내용 |
|---|---|
| 문서 ID | `CONTENT-CATALOG-INDEX-001` |
| 상태 | `DATA_LOCKED` |
| 역할 | 모든 생산 콘텐츠 ID의 합계, 소유 문서, 구현 파일과 참조 완결성을 관리하는 단일 색인 |
| 상위 기준 | `PRODUCTION-DESIGN-GATE-001`, `DOC-AUTHORITY-001`, `DATA-REVISION-002` |
| 목표 리비전 | `ws-content-r2` |
| 최종 수정일 | 2026-09-15 |

## 1. ID 소유권

| 접두·형식 | 도메인 | 단일 소유 목록 | 다른 문서의 허용 참조 |
|---|---|---|---|
| `WSR-*` | 원장 자원 | `MATERIAL-LIST-001` | recipe, loot, facility, final |
| `WSI-*` | 비장비 아이템 | `ITEM-LIST-001` | recipe, loot, codex, skill |
| `EQL-*`, `EQD20-*`, `EQD50-*` | 장비 템플릿 | `TOOL-LIST-001` | recipe, loot, skill, augment |
| `WSRCP-*` | 제작·가공 | `RECIPE-LIST-001` | facility, codex, research |
| `WSN-RAW-*` | Craft GUI 원자재 등록 버튼·거래 | `RAW-NORMALIZATION-001` | material, craft, codex, facility |
| `ws.*.v1` | 플레이어 스킬 | `SKILL-LIST-001` | equipment, augment, input |
| `AUG-S/G/P-*` | 개인 증강 | `AUG-LIST-001` | draw, equipment tags |
| `PAUG-*` | 파티 증강 | `AUG-LIST-002` | party draw, facility, final |
| `EN-*` | 적·정예·Final 적 | `ENTITY-LIST-001` | event, loot, boss |
| `BOSS-D*` | 보스 | `ENTITY-LIST-001`과 BOSS DATA | day, loot, story |
| `ENT-*` | 소환체·전투/표시/노드 개체 | `ENTITY-LIST-001` | skill, event, facility |
| `FAC-*` | 시설 정의 | `FACILITY-LIST-001` | recipe, event, final |
| `LOOT-*` | 획득 테이블 | `LOOT-LIST-001` | resource, enemy, event, boss |

ID를 문서 제목, 표시명 또는 와일드카드로 대신하지 않는다. 저장 데이터에 사용된 ID는 발행 리비전에서 보존한다. 폐기한 ID는 현행 기획의 활성 목록에서 제거하고 새 콘텐츠에 재사용하지 않는다.

`WSN-RAW-*`는 등록 아이템이나 `WSRCP-*` 3×3 제작 레시피가 아니라, 보유 중인 바닐라 원자재를 개인 `WSR-*`로 바꾸는 Craft 하위 GUI 조작 ID다. 따라서 도감이나 레시피 합계에 더하지 않는다. Day 1~10 고정 버튼 11개와 Day 11+ 특수 노드/사건 획득 범위는 `RAW-NORMALIZATION-001`을 따른다.

## 2. 등록 콘텐츠 합계

| 목록 | 기획 ID | 권위 |
|---|---:|---|
| 재료·진행 증명 | 60 | `MATERIAL-LIST-001`. 기억의 결정 1종 포함 |
| 비장비 아이템 | 62 | `ITEM-LIST-001` |
| 장비·상위 도구 | 178 | `TOOL-LIST-001` |
| 레시피 | 282 | `RECIPE-LIST-001`. Day 8 치료소·Day 21 코어 대체 식 포함 |
| 개인·파티 증강 | 49 / 20 | 개인·파티 증강 목록. 파티 20개에는 1인 전용 4개 포함 |

기획 도감 합계는 재료·진행 증명, 비장비 아이템과 장비·상위 도구를 합친 300개다. Day 8·21 식은 등록된 시설 키트와 코어를 출력한다.

### 2026-08-24 생산 잠금·실행 이력

| 목록 | 고유 ID | 설계 상태 | r2 의미 실행 상태 |
|---|---:|---|---|
| 재료·진행 증명 | 59 | `DATA_LOCKED` | `PARTIAL_RUNTIME`; 원재료36+가공15+보스3+증명5 |
| 비장비 아이템 | 62 | `DATA_LOCKED` | `PLANNED_62/RUNTIME_61`; 소모품·탄약·부활19+휴대7+시설32+호출4 |
| 레시피 | 316 | `DATA_LOCKED` | `PLANNED_316/RUNTIME_315`; CRAFT22+PROCESS30+장비198+시설39+도구16+호출4+가상7 |
| 장비·상위 도구 | 214 | `DATA_LOCKED` | `PARTIAL_RUNTIME`; 주/보조119+방어구/장신구79+유틸리티16 |
| 플레이어 스킬 | 64 | `DATA_LOCKED` | `PARTIAL_RUNTIME`; 기본 공격10+액티브·상황54 |
| 개인 증강 | 50 | `DATA_LOCKED` | `PARTIAL_RUNTIME`; Silver18+Gold18+Prism14 |
| 파티 증강 | 16 | `DATA_LOCKED` | `PARTIAL_RUNTIME`; Day10/20/30/40 총4회 |
| 상태이상 | 21 | `DATA_LOCKED` | `RUNTIME_REVIEW`; 실행 기준선17+템플릿3+scripted 오염1 |
| 일반·정예·Final 적 | 53 | `DATA_LOCKED` | `STRUCTURED_ONLY`; action bundle당 주 행동 1개 |
| 보스 | 4 | `DATA_LOCKED` | `PARTIAL_RUNTIME`; Day10 축약형 외 전체 상태기계 필요 |
| 보조 엔티티 | 35 | `DATA_LOCKED` | `STRUCTURED_ONLY`; 생성·복구·cleanup 필요, r2 런타임은 34 |
| 시설 | 46 | `DATA_LOCKED` | `PARTIAL_RUNTIME`; 시설별 작업 opcode 필요 |
| loot table | 62 | `DATA_LOCKED` | `PARTIAL_RUNTIME`; 일반 적 개인 보상함 외 실행 필요 |

당시 기획 도감 레코드는 335개로 codexIndex 중복이 없었다. 당시 r2의 334개와의 차이는 `WSI-CONS-REVIVAL_CORE` 한 건이었다. 레시피 output 고아, 시설 recipe 누락, 장비·비장비 recipe 누락도 0이며 P0.5 투영 뒤 같은 수치로 재검증한다. 증거는 `CONTENT-GRAPH-AUDIT-001`이다.

## 3. 장비 ID 전개 결정

다음 패턴은 생산 데이터에 허용하지 않는다.

| 기존 패턴 | 생산 전개 |
|---|---|
| `EQL-AR-U-SCOUT-*` | `HEAD`, `CHEST`, `LEGS`, `FEET` 4개 |
| `EQL-AR-U-VANGUARD-*` | `HEAD`, `CHEST`, `LEGS`, `FEET` 4개 |
| `EQL-AR-R-OBSERVER-*` | `HEAD`, `CHEST`, `LEGS`, `FEET` 4개 |
| `EQL-D10-W-{class}` | 아이템을 장착하는 6개 무기군별 템플릿 |
| D20 세트 3종 | 세트 정의와 별도로 12개 부위 템플릿 |
| D50 세트 3종 | 세트 정의와 별도로 12개 부위 템플릿 |

기존 `169개` 잠정치는 다음 이유로 폐기한다.

- `EQL-W10` 권투 가상 프로필과 `EQD20-AUG-R01/R02` 개조 규칙은 ItemStack이 아니다.
- D20 EP/LG, D30, D40의 `현재 주무기군` 4개를 아이템 주무기 6개 무기군별 ID로 전개한다.
- T3~T6 실제 채집을 위한 상위 유틸리티 도구 16개가 필요하다.

최종 생산 인벤토리 템플릿은 장비 162개와 상위 도구 16개, 합계 `178개`다.

### 3.1 장비·재료 분리 투영

| 투영 목록 | 필터 | 수량 | ID 소유권 |
|---|---|---:|---|
| `WEAPON-EQUIPMENT-LIST-001` | `MAIN_WEAPON`, `OFF_WEAPON` | 72+11=`83` | `TOOL-LIST-001` 유지 |
| `ARMOR-ACCESSORY-LIST-001` | 방어구 4슬롯, `ACCESSORY`, `CHARM` | 45+24+10=`79` | `TOOL-LIST-001` 유지 |
| `UTILITY-TOOL-LIST-001` | `equipmentType=UTILITY`, `INVENTORY` | `16` | `TOOL-LIST-001` 유지 |
| `HIGH-TIER-MATERIAL-LIST-001` | material tier T3~T6 | `23` | `MATERIAL-LIST-001` 유지 |

장비 세 투영은 서로 교집합이 없고 `83+79+16=178`다. 투영 문서는 사용자가 범주별로 검토하기 위한 고정 목록이며 새 ID를 소유하거나 원 소유 문서의 필드를 덮어쓰지 않는다.

## 4. 플레이어 스킬 기준선

| 범주 | 수량 | ID 범위 |
|---|---:|---|
| 7개 무기군 선택 액티브 | 28 | 무기군별 4개 |
| 공용 액티브 | 10 | `ws.common.*.v1` |
| 상황 스킬 | 4 | `ws.context.*.v1` |
| 기본 공격 | 7 | `ws.basic.<weapon>.v1`, 권투 가상 프로필 포함 |
| 합계 목표 | 49 | 플레이어 실행 목록 |

적·보스·시설 스킬은 플레이어 목록과 다른 `ws.entity.*.v1`, `ws.facility.*.v1` 이름공간을 사용한다.

## 5. 참조 완결성 규칙

| 생산 레코드 | 반드시 참조할 대상 |
|---|---|
| item | Material, textKey, codexIndex, stackPolicy, source 또는 recipe |
| material | item 표현, tier, firstDay, sources, sinks, fallback |
| equipment | item 표현, slot, rarity, iLv, durability, stats/effects, source/recipe |
| recipe | input item/resource ID, output ID, grid/process, unlock, facility, ownership |
| skill | input, weapon/context, AP, cooldown, timing, target, effects, durability/ammo, fallback |
| augment | tier, triggers, effects, caps, conflicts, eligibility, fallback |
| entity | Bukkit type, display/model, stats, skills, spawn, cleanup, reward owner |
| facility | placement form, item/virtual build, costs, states, queue, network, damage/repair |
| loot | source, entries, weight/guarantee, ownership, pity, idempotency key |

## 6. 정적 검증 항목

- 전역 ID 중복 0, 와일드카드 0, 표시명 참조 0
- recipe input/output 고아 0
- item source 없는 non-admin item 0
- craftable item의 recipe 0개 또는 복수 권위 충돌 0
- equipment slot·Material·weapon class 미해석 0
- skill effect·status·break·projectile 참조 미해석 0
- augment trigger·tag·cap·conflict 참조 미해석 0
- entity skill·loot·summon·cleanup 참조 미해석 0
- facility kit·recipe·network·repair 참조 미해석 0
- codexIndex 중복·가변 배치 0
- Day 50 이전 Final 활성 경로 0

## 7. 상태 승격

별도 목록과 기계 추출 합계가 일치해 본 문서는 `DATA_LOCKED`다. 이 상태는 설계 ID 잠금이며 실제 플레이 완료가 아니다. 목록의 자유 서술을 보충하는 실행 수치·비용·연구 증거는 `PRODUCTION-DATA-CLOSURE-001`, 모든 레코드의 데이터·런타임·거부·저장·복구·테스트 판정은 `PRODUCTION-COMPLETION-PLAN-001`의 개별 상태 행렬을 따른다.
