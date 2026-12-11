# 실행 ID와 공용 설계

같은 월드 요소를 쓰는 활동은 아래 파일을 따른다. UI·개체 외형·기록 같은 전용 월드 설치가 없는 항목도 확인해 두었다.

## 여러 활동에서 사용하는 요소

| 실행 ID | 설계 파일 |
| --- | --- |
| `ACT-D1-WORKTRACE` | [버려진 작업 흔적](field/field-evt-e02.md) |
| `ACT-D10-CRYSTAL` | [불안정 자수정 군락](nodes/node-node-d10-amethyst.md) |
| `ACT-D10-SAFETY` | [첫 보스 안전 조사 표식](field/field-early-safety-survey.md) |
| `ACT-D10-SIGNAL` | [고대 신호 파편](field/field-evt-e10.md) |
| `ACT-D2-HERD` | [이동 짐승 흔적](nodes/node-node-d10-herd.md) |
| `ACT-D2-ORE` | [철 공명맥](nodes/node-node-d10-iron.md) |
| `ACT-D3-HERD` | [이동 짐승 흔적](nodes/node-node-d10-herd.md) |
| `ACT-D3-ORE` | [철 공명맥](nodes/node-node-d10-iron.md) |
| `ACT-D4-BLOOM` | [오염 식생 개화](nodes/node-node-d10-bloom.md) |
| `ACT-D4-CRYSTAL` | [불안정 자수정 군락](nodes/node-node-d10-amethyst.md) |
| `ACT-D5-BLOOM` | [오염 식생 개화](nodes/node-node-d10-bloom.md) |
| `ACT-D5-RIFT` | [작은 오염 균열](field/field-evt-c01.md) |
| `ACT-D5-SIGNAL` | [고대 신호 파편](field/field-evt-e10.md) |
| `ACT-D6-CRYSTAL` | [불안정 자수정 군락](nodes/node-node-d10-amethyst.md) |
| `ACT-D6-RATION` | [식량 오염](field/field-evt-s06.md) |
| `ACT-D6-RIFT` | [작은 오염 균열](field/field-evt-c01.md) |
| `ACT-D6-WRECK` | [수몰 회수용 임시 표식](field/field-submerged-salvage.md) |
| `ACT-D7-ORE` | [철 공명맥](nodes/node-node-d10-iron.md) |
| `ACT-D7-RIFT` | [작은 오염 균열](field/field-evt-c01.md) |
| `ACT-D7-SIGNAL` | [고대 신호 파편](field/field-evt-e10.md) |
| `ACT-D8-ELITE_TRACE` | [초반 정예 흔적 조사 표식](field/field-early-elite-survey.md) |
| `ACT-D8-RESONANCE` | [전도성 구리맥](nodes/node-node-d10-copper.md) |
| `ACT-D9-ELITE_TRACE` | [초반 정예 흔적 조사 표식](field/field-early-elite-survey.md) |
| `ACT-D9-RIFT` | [작은 오염 균열](field/field-evt-c01.md) |
| `ACT-D9-SIGNAL` | [고대 신호 파편](field/field-evt-e10.md) |
| `DISC-C06` | [고대 신호 파편](field/field-evt-e10.md) |
| `DISC-C07` | [첫 보스 안전 조사 표식](field/field-early-safety-survey.md) |
| `DISC-C10` | [모의 구조 결박대와 도착점](field/field-mock-rescue.md) |
| `DISC-C15` | [정화 샘의 반응점](nodes/node-node-d50-purify-spring.md) |
| `DISC-C17` | [정화장 연결과 경계 표식](field/field-purify-network-boundary.md) |
| `DISC-C19` | [이동 균열 삼각 탐침](field/field-ev50-d27-rift-stability.md) |
| `DISC-C27` | [네 공명선 조사대](field/field-ev50-d41-four-parts.md) |
| `DISC-C29` | [교정 말뚝](facilities/facility-fac-r05.md), [재건 방향·출력·정화 삼축 검사장](field/field-ev50-d49-three-calibrations.md) |
| `DISC-C30` | [첫 재건 송신탑 빛 표식](field/field-story-first-transmission.md) |
| `DISC-O07` | [자연 이동 앵커의 진입 표식](field/field-natural-anchor.md), [이동 앵커](facilities/facility-fac-s18.md) |
| `ENT-F50-SYNAPSE-CORE` | [Final 연결 핵과 접근 표식](arenas/arena-f50-synapse-core.md) |
| `ENT-F50-THREE-CORE` | [Final 세 핵 해제 표식](arenas/arena-f50-three-cores.md) |
| `EVT-C05` | [변이 쌍 비교 표식](field/field-ev50-d22-mutation-mirror.md) |
| `EVT-D04` | [철 공명맥](nodes/node-node-d10-iron.md), [전도성 구리맥](nodes/node-node-d10-copper.md) |
| `EVT-D06` | [정화 역류](field/field-evt-c03.md) |
| `EVT-E01` | [철 공명맥](nodes/node-node-d10-iron.md), [전도성 구리맥](nodes/node-node-d10-copper.md), [울리는 암반층](nodes/node-node-d10-stone.md) |
| `EVT-E03` | [불안정 자수정 군락](nodes/node-node-d10-amethyst.md) |
| `EVT-E04` | [이동 짐승 흔적](nodes/node-node-d10-herd.md) |
| `EVT-E05` | [오염 식생 개화](nodes/node-node-d10-bloom.md) |
| `EVT-E06` | [수몰 회수용 임시 표식](field/field-submerged-salvage.md) |
| `EVT-N05` | [공성 방어 두 목표](field/field-ev50-d33-siege-bore.md) |
| `EVT-N06` | [정화 출력 흡수선](field/field-ev50-d23-purifier-parasite.md) |
| `EVT-N08` | [삼점 이동 중계 장치](field/field-ev50-d47-relay-line.md) |
| `EVT-R01` | [철 공명맥](nodes/node-node-d10-iron.md) |
| `EVT-R06` | [첫 생체 공명 전장](arenas/arena-boss-d10.md), [변형 생체 전장](arenas/arena-boss-d20.md), [오염 핵 전장](arenas/arena-boss-d30.md), [파괴자 전장](arenas/arena-boss-d40.md) |
| `EVT-S02` | [모의 구조 결박대와 도착점](field/field-mock-rescue.md) |
| `F50-COLLAPSE_CUT` | [원형 붕괴의 지면 둘레](arenas/arena-arena-01.md), [Final 사분면 위험 경계](arenas/arena-f50-status-quadrant.md) |
| `F50-ECHO_SUMMON` | [신경 접합편의 발현 지점](arenas/arena-ent-b20-graft-spawn.md) |
| `F50-FACILITY_JAM` | [Final 방해 연결 차단점](arenas/arena-ent-f50-jammer-link.md) |
| `F50-FINAL_COLLAPSE` | [원형 붕괴의 지면 둘레](arenas/arena-arena-01.md), [Final 안전 링](arenas/arena-f50-locked-ring.md) |
| `F50-FRACTURE_CHANNEL` | [Final 교정 말뚝과 잠김 표시](arenas/arena-f50-stake.md), [Final 정화 출력부 표시](arenas/arena-fac-r06-output.md) |
| `F50-PURIFY_BACKFLOW` | [Final 정화 출력의 안전 고리](arenas/arena-ent-f50-output-ring.md), [Final 정화 출력부 표시](arenas/arena-fac-r06-output.md) |
| `F50-TRACK_LINE` | [삼각 포위](field/field-evt-n10.md), [삼중 신호 상호작용 표식](arenas/arena-arena-02.md) |
| `PRES-DEATH-TRACE` | [유품 회수 지상 표지](field/field-death-trace.md) |
| `PRES-ST2-D11` | [겹쳐진 구조 신호의 장면 장치](field/field-story-overlap-signal.md) |
| `PRES-ST2-D12` | [독·열 원점의 장면 덮개](field/field-story-dual-origin-skin.md) |
| `PRES-ST2-D14` | [구조 결박 대상의 장면 거치대](field/field-story-rescue-silhouette.md) |
| `PRES-ST2-D16` | [호흡 안개 포자막 표시](field/field-story-spore-curtain.md) |
| `ST5-FINAL-COMPLETE` | [첫 재건 송신탑 빛 표식](field/field-story-first-transmission.md) |
| `ST5-FINAL-STAGE1-COMPLETE` | [재건 정전 경계와 잠긴 교정선](field/field-story-blackout-circle.md) |
| `ST5-FINAL-STAGE1-START` | [재건 정전 경계와 잠긴 교정선](field/field-story-blackout-circle.md) |

## 별도 월드 설치가 없는 항목

| 실행 ID | 적용 방식 |
| --- | --- |
| `EV20-15-LOCKED-TIER` | 전용 월드 설치 없음. 기존 전장·시설·대상에 얹는 전투, UI, 해금 조건을 재사용. |
| `EV20-17-SILENT-HANDS` | 전용 월드 설치 없음. 기존 전장·시설·대상에 얹는 전투, UI, 해금 조건을 재사용. |
| `EV20-18-STITCHED-ELITE` | 전용 월드 설치 없음. 기존 전장·시설·대상에 얹는 전투, UI, 해금 조건을 재사용. |
| `EV50-D34-METHOD-DECAY` | 전용 월드 설치 없음. 기존 전장·시설·대상에 얹는 전투, UI, 해금 조건을 재사용. |
| `EV50-D38-PHASE-ELITE` | 전용 월드 설치 없음. 기존 전장·시설·대상에 얹는 전투, UI, 해금 조건을 재사용. |
| `EV50-D43-CONTRADICTION` | 전용 월드 설치 없음. 기존 전장·시설·대상에 얹는 전투, UI, 해금 조건을 재사용. |
| `EV50-D45-BUILD-SUMMARY` | 전용 월드 설치 없음. 기존 전장·시설·대상에 얹는 전투, UI, 해금 조건을 재사용. |
| `EV50-D46-BOSS-ECHO` | 전용 월드 설치 없음. 기존 전장·시설·대상에 얹는 전투, UI, 해금 조건을 재사용. |
| `EV50-D50-READINESS` | 전용 월드 설치 없음. 기존 전장·시설·대상에 얹는 전투, UI, 해금 조건을 재사용. |
| `EVT-D03` | 전용 실물 설치 없음. 파티·적 추적 규칙, 일시적 상태, 기존 패턴/기록/휴대 UI 사용. |
| `EVT-D05` | 전용 실물 설치 없음. 파티·적 추적 규칙, 일시적 상태, 기존 패턴/기록/휴대 UI 사용. |
| `EVT-D07` | 전용 실물 설치 없음. 파티·적 추적 규칙, 일시적 상태, 기존 패턴/기록/휴대 UI 사용. |
| `EVT-N01` | 전용 실물 설치 없음. 파티·적 추적 규칙, 일시적 상태, 기존 패턴/기록/휴대 UI 사용. |
| `EVT-N03` | 전용 실물 설치 없음. 파티·적 추적 규칙, 일시적 상태, 기존 패턴/기록/휴대 UI 사용. |
| `EVT-N04` | 전용 실물 설치 없음. 파티·적 추적 규칙, 일시적 상태, 기존 패턴/기록/휴대 UI 사용. |
| `EVT-N07` | 전용 실물 설치 없음. 파티·적 추적 규칙, 일시적 상태, 기존 패턴/기록/휴대 UI 사용. |
| `EVT-R04` | 전용 실물 설치 없음. 파티·적 추적 규칙, 일시적 상태, 기존 패턴/기록/휴대 UI 사용. |
| `EVT-R05` | 전용 실물 설치 없음. 파티·적 추적 규칙, 일시적 상태, 기존 패턴/기록/휴대 UI 사용. |
| `FAC-P01` | 휴대 전용 아이템. 월드에 세우는 구조 신호와 작업 공간은 별도 항목. |
| `FAC-P02` | 휴대 전용 아이템. 월드에 세우는 구조 신호와 작업 공간은 별도 항목. |
| `FAC-P03` | 휴대 전용 아이템. 월드에 세우는 구조 신호와 작업 공간은 별도 항목. |
| `FAC-P04` | 휴대 전용 아이템. 월드에 세우는 구조 신호와 작업 공간은 별도 항목. |
| `FAC-P07` | 휴대 전용 아이템. 월드에 세우는 구조 신호와 작업 공간은 별도 항목. |
| `FAC-P08` | 휴대 전용 아이템. 월드에 세우는 구조 신호와 작업 공간은 별도 항목. |
