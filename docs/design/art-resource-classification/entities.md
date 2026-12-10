# 적·보스·엔티티

현행 적 53종, 보스 4종, 보조·표현 엔티티 34종과 오염 변이 36종을 다룬다.
파일이 확인된 에셋은 **기존**으로 표기한다. 표의 **후보**는 전용 리소스를 채택할 때의 제안이다.
모델의 몸체·부착물 UV 텍스처는 Blockbench 모델에 포함한다. 별도 글리프나 아이콘처럼 독립된 2D 리소스가 함께 필요하면 **둘 다**로 적는다.
등록형 표현, 코드에서 확인한 표현과 기획의 별도 표현은 각 행에 적었다. [엔티티 아트 목록][art-entities] · [엔티티 원장][ENTITY-LIST-001]

## 일반·정예·보스 소환·Final 적

코드는 r2.1의 Bukkit 타입으로 적을 생성한다. 이름표·역할·변이 표시는 공용이다. 표의 부착물, 자세, 전조는 행동 기획에서 확인한 표현을 포함한다. [CombatService] · [액션 데이터]

### Day 1–10 · 12종

| ID | 항목 | 현재 표현 | 분류 | 필요한 리소스 | 근거 |
| --- | --- | --- | --- | --- | --- |
| `EN-D1-01` | 굶주린 배회자 | 좀비 (`ZOMBIE`) · 할퀴기 부채꼴 | 해당 없음 | 재사용 · 바닐라 몹과 공용 전투 전조. | [ENEMY-001], [적 Day 1–10] · `ACT-EN-D1-01` |
| `EN-D1-02` | 측면 거미 | 거미 (`SPIDER`) · 측면 도약과 착지 범위 | 해당 없음 | 재사용 · 바닐라 몹과 공용 전투 전조. | [ENEMY-001], [적 Day 1–10] · `ACT-EN-D1-02` |
| `EN-D2-01` | 뼈 사수 | 스켈레톤 (`SKELETON`) · 화살 궤적 | 해당 없음 | 재사용 · 바닐라 몹과 공용 전투 전조. | [ENEMY-001], [적 Day 1–10] · `ACT-EN-D2-01` |
| `EN-D4-01` | 부패한 강타자 | 허스크 (`HUSK`) · 지면 강타 부채꼴 | 해당 없음 | 재사용 · 바닐라 몹과 공용 전투 전조. | [ENEMY-001], [적 Day 1–10] · `ACT-EN-D4-01` |
| `EN-D4-02` | 불안정 폭발체 | 크리퍼 (`CREEPER`) · 공명 폭발 원형 범위 | 해당 없음 | 재사용 · 바닐라 몹과 공용 전투 전조. | [ENEMY-001], [적 Day 1–10] · `ACT-EN-D4-02` |
| `EN-D5-01` | 오염 송곳니 | 동굴 거미 (`CAVE_SPIDER`) · 독성 물기와 독 표시 | 해당 없음 | 재사용 · 바닐라 몹과 공용 전투 전조. | [ENEMY-001], [적 Day 1–10] · `ACT-EN-D5-01` |
| `EN-D6-01` | 침수 견인자 | 드라운드 (`DROWNED`) · 삼지창 선과 견인 방향 | 해당 없음 | 재사용 · 바닐라 몹과 공용 전투 전조. | [ENEMY-001], [적 Day 1–10] · `ACT-EN-D6-01` |
| `EN-D6-02` | 공중 포착자 | 팬텀 (`PHANTOM`) · 급강하 경로와 착지 범위 | 해당 없음 | 재사용 · 바닐라 몹과 공용 전투 전조. | [ENEMY-001], [적 Day 1–10] · `ACT-EN-D6-02` |
| `EN-D7-01` | 철편 방어자 | 빈디케이터 (`VINDICATOR`) · 정면 방패와 측면 대응 방향 | 해당 없음 | 재사용 · 바닐라 몹과 공용 전투 전조. | [ENEMY-001], [적 Day 1–10] · `ACT-EN-D7-01` |
| `EN-D7-02` | 포자 조율자 | 마녀 (`WITCH`) · 약화 구체 궤적과 적중 | 해당 없음 | 재사용 · 바닐라 몹과 공용 전투 전조. | [ENEMY-001], [적 Day 1–10] · `ACT-EN-D7-02` |
| `EN-D8-E01` | 공명 추적 정예 | 엔더맨 (`ENDERMAN`) · 연격, 추적 돌진선, 공명 표식 | 해당 없음 | 재사용 · 바닐라 몹과 공용 전투 전조. | [ENEMY-001], [적 Day 1–10] · `ACT-EN-D8-E01` |
| `EN-D9-E01` | 균열 호위 정예 | 스트레이 (`STRAY`) · 냉각 사격, 세 줄 포화, 지원병 생성점 | 해당 없음 | 재사용 · 바닐라 몹과 공용 전투 전조. | [ENEMY-001], [적 Day 1–10] · `ACT-EN-D9-E01` |

### Day 11–20 · 21종

| ID | 항목 | 현재 표현 | 분류 | 필요한 리소스 | 근거 |
| --- | --- | --- | --- | --- | --- |
| `EN-D11-01` | 쇠약 배회자 | 좀비 (`ZOMBIE`) · 쇠약 할퀴기와 약화 표시 | 해당 없음 | 재사용 · 바닐라 몹과 공용 전투 전조. | [ENEMY-DATA-D20-001], [적 Day 11–20] · `ACT-EN-D11-01` |
| `EN-D11-02` | 독침 사수 | 보그드 (`BOGGED`) · 독침 궤적과 독 표시 | 해당 없음 | 재사용 · 바닐라 몹과 공용 전투 전조. | [ENEMY-DATA-D20-001], [적 Day 11–20] · `ACT-EN-D11-02` |
| `EN-D12-01` | 잔불 포자체 | 블레이즈 (`BLAZE`) · 열핵 낙하점과 지면 화염 범위 | 해당 없음 | 재사용 · 바닐라 몹과 공용 전투 전조. | [ENEMY-DATA-D20-001], [적 Day 11–20] · `ACT-EN-D12-01` |
| `EN-D12-02` | 충격 갑피병 | 허스크 (`HUSK`) · 정면 갑피와 후면 약점 | Blockbench 모델 | ☑ 기존 · [Blockbench 모델](../../../assets/entities/season1/models/enemies/shared-impact-shell.bbmodel) · 애니메이션 3개. 정면 갑피와 후면 균열 부착물. 가까운 거리에서도 공격할 방향을 읽을 수 있게 한다. `MUT_BREAK_SHELL`과 공유. | [ENEMY-DATA-D20-001], [적 Day 11–20] · `ACT-EN-D12-02` |
| `EN-D13-01` | 혈흔 추적자 | 동굴 거미 (`CAVE_SPIDER`) · 도약 착지와 열상 표시 | 해당 없음 | 재사용 · 바닐라 몹과 공용 전투 전조. | [ENEMY-DATA-D20-001], [적 Day 11–20] · `ACT-EN-D13-01` |
| `EN-D13-02` | 반응 조율자 | 마녀 (`WITCH`) · 분류 구체와 증폭되는 약화 상태 | 해당 없음 | 재사용 · 바닐라 몹과 공용 전투 전조. | [ENEMY-DATA-D20-001], [적 Day 11–20] · `ACT-EN-D13-02` |
| `EN-D14-01` | 붉은 처형자 | 빈디케이터 (`VINDICATOR`) · 구조자를 노리는 강타 전조 | 해당 없음 | 재사용 · 바닐라 몹과 공용 전투 전조. | [ENEMY-DATA-D20-001], [적 Day 11–20] · `ACT-EN-D14-01` |
| `EN-D14-02` | 구조 결박자 | 스트레이 (`STRAY`) · 결박 직선과 속박 표시 | 해당 없음 | 재사용 · 바닐라 몹과 공용 전투 전조. | [ENEMY-DATA-D20-001], [적 Day 11–20] · `ACT-EN-D14-02` |
| `EN-D15-01` | 공명 방벽체 | 피글린 브루트 (`PIGLIN_BRUTE`) · 방벽 전개와 물리·상태 방어 전환 | 2D 아틀라스 | ☑ 기존 · [물리 방어·상태 방어 글리프][entity-glyphs] · [ID 매핑][entity-glyph-map]. 방어 전환을 모양으로 구별한다. | [ENEMY-DATA-D20-001], [적 Day 11–20] · `ACT-EN-D15-01` |
| `EN-D15-02` | 과부하 전령 | 기획 필리저 / 현재 `ZOMBIE` · 공명탄과 아군 증강 신호 | 해당 없음 | 재사용 · 바닐라 몹과 공용 전투 전조. | [ENEMY-DATA-D20-001], [적 Day 11–20] · `ACT-EN-D15-02` |
| `EN-D16-01` | 잠복 안개체 | 스니퍼 (`SNIFFER`) · 잠복 이동 경로, 출현점, 상태 구름 | 해당 없음 | 재사용 · 바닐라 몹과 공용 전투 전조. | [ENEMY-DATA-D20-001], [적 Day 11–20] · `ACT-EN-D16-01` |
| `EN-D16-02` | 열성 운반체 | 마그마 큐브 (`MAGMA_CUBE`) · 세 갈래 열성 지면선 | 해당 없음 | 재사용 · 바닐라 몹과 공용 전투 전조. | [ENEMY-DATA-D20-001], [적 Day 11–20] · `ACT-EN-D16-02` |
| `EN-D17-01` | 침묵 울음체 | 레비저 (`RAVAGER`), 크기·장비·입자 · 넓은 음파선과 침묵 표시 | Blockbench 모델 | 기존 · [Blockbench 원본][howler-bb]과 [Animated Java 블루프린트][howler-aj]. 두 파일에 128×128 몸체 텍스처가 있고 블루프린트에 애니메이션 15개가 있다. 26.2 개발 서버에서 전용 모델과 텍스처 표시를 확인했다. | [ENEMY-DATA-D20-001], [적 Day 11–20] · `ACT-EN-D17-01` · [CombatService] |
| `EN-D17-02` | 무장 절단자 | 위더 스켈레톤 (`WITHER_SKELETON`) · 봉쇄 절단 전조와 무장 해제 표시 | 해당 없음 | 재사용 · 바닐라 몹과 공용 전투 전조. | [ENEMY-DATA-D20-001], [적 Day 11–20] · `ACT-EN-D17-02` |
| `EN-D18-E01` | 상태 봉합 정예 | 엔더맨 (`ENDERMAN`) · 플레이어 연결선, 복제 상태, 포자 이동 궤적 | Blockbench 모델 | ☑ 기존 · [벽·천장 자세](../../../assets/entities/season1/models/poses/en-d18-e01-stitch-clinger.bbmodel). 벽에 붙기, 천장 매달리기, 이탈 동작을 포함한다. Test Lab에서 벽 매달리기 자세를 확인했다. | [ENEMY-DATA-D20-001], [적 Day 11–20] · `ACT-EN-D18-E01` |
| `EN-D18-E02` | 침묵 군락 정예 | 에보커 (`EVOKER`) · 합창 원형 범위, 추종체 생성점, 군락 파열 | 해당 없음 | 재사용 · 바닐라 몹과 공용 전투 전조. | [ENEMY-DATA-D20-001], [적 Day 11–20] · `ACT-EN-D18-E02` |
| `EN-D19-E01` | 신경 호위 정예 | 레비저 (`RAVAGER`) · 호위 연결선, 정면 갑피, 구조자 돌진선 | Blockbench 모델 | ☑ 기존 · [Blockbench 모델](../../../assets/entities/season1/models/enemies/en-d19-e01-neural-escort-barding.bbmodel) · 애니메이션 2개. 정면 갑피 부착물. 같은 레비저 기반의 침묵 울음체와 호위 정예를 구별하고 돌진 방향을 읽기 쉽게 한다. | [ENEMY-DATA-D20-001], [적 Day 11–20] · `ACT-EN-D19-E01` |
| `EN-D20-A01` | 독성 접합편 | 슬라임 (`SLIME`) · 원형 독 분사 | 해당 없음 | 재사용 · 바닐라 몹과 공용 전투 전조. | [ENEMY-DATA-D20-001], [적 Day 11–20] · `ACT-EN-D20-A01` |
| `EN-D20-A02` | 열성 접합편 | 마그마 큐브 (`MAGMA_CUBE`) · 직선 화염파 | 해당 없음 | 재사용 · 바닐라 몹과 공용 전투 전조. | [ENEMY-DATA-D20-001], [적 Day 11–20] · `ACT-EN-D20-A02` |
| `EN-D20-A03` | 신경 접합편 | 엔더마이트 (`ENDERMITE`) · 직선 차단과 침묵 표시 | 해당 없음 | 재사용 · 바닐라 몹과 공용 전투 전조. | [ENEMY-DATA-D20-001], [적 Day 11–20] · `ACT-EN-D20-A03` |
| `EN-D20-A04` | 혈성 접합편 | 동굴 거미 (`CAVE_SPIDER`) · 도약 착지와 열상 표시 | 해당 없음 | 재사용 · 바닐라 몹과 공용 전투 전조. | [ENEMY-DATA-D20-001], [적 Day 11–20] · `ACT-EN-D20-A04` |

### Day 21–50 · 20종

| ID | 항목 | 현재 표현 | 분류 | 필요한 리소스 | 근거 |
| --- | --- | --- | --- | --- | --- |
| `EN-D21-01` | 오염 운반자 | 허스크 (`HUSK`) · 오염 이동 경로와 체력 임계 폭발 | 해당 없음 | 재사용 · 바닐라 몹과 공용 전투 전조. | [ENEMY-DATA-D50-001], [적 Day 21–50] · `ACT-EN-D21-01` |
| `EN-D22-01` | 변이 모사체 | 엔더맨 (`ENDERMAN`) · 모사 변이 표시와 후퇴 베기 | 해당 없음 | 재사용 · 바닐라 몹과 공용 전투 전조. | [ENEMY-DATA-D50-001], [적 Day 21–50] · `ACT-EN-D22-01` |
| `EN-D23-01` | 정화 기생체 | 동굴 거미+Display (`CAVE_SPIDER`) · 정화기 연결, 흡수 채널, 기생 도약 | Blockbench 모델 | ☑ 기존 · [Blockbench 모델](../../../assets/entities/season1/models/enemies/en-d23-01-purifier-parasite-clamp.bbmodel) · 애니메이션 4개. 기생체 연결부 Display. 정화기에 붙은 상태와 분리된 상태의 윤곽을 구별한다. | [ENEMY-DATA-D50-001], [적 Day 21–50] · `ACT-EN-D23-01` |
| `EN-D24-01` | 저장고 추적자 | 레비저 축소 (`RAVAGER`) · 운반자 표식과 공성 돌진 방향 | 해당 없음 | 재사용 · 바닐라 몹과 공용 전투 전조. | [ENEMY-DATA-D50-001], [적 Day 21–50] · `ACT-EN-D24-01` |
| `EN-D27-01` | 정화 방해자 | 에보커 (`EVOKER`) · 시설을 향하는 정화 방해 채널 | 2D 아틀라스 | ☑ 기존 · [정화 방해 채널 글리프][entity-glyphs] · [ID 매핑][entity-glyph-map]. `MUT_PURIFIER_JAMMER`와 공유한다. | [ENEMY-DATA-D50-001], [적 Day 21–50] · `ACT-EN-D27-01` |
| `EN-D28-E01` | 변이 지도 정예 | 피글린 브루트+Display (`PIGLIN_BRUTE`) · 서로 다른 두 변이 축 표시 | 2D 아틀라스 | ☑ 기존 · [상태·오염·브레이크의 공용 변이 축 글리프][entity-glyphs] · [ID 매핑][entity-glyph-map]. `EN-D49-E01`과 공유한다. | [ENEMY-DATA-D50-001], [적 Day 21–50] · `ACT-EN-D28-E01` |
| `EN-D31-01` | 중장 채널러 | 아이언 골렘 축소 (`IRON_GOLEM`) · 중장 예고와 후면 약점 | Blockbench 모델 | ☑ 기존 · [Blockbench 모델](../../../assets/entities/season1/models/enemies/shared-impact-shell.bbmodel) · 애니메이션 3개. `MUT_BREAK_SHELL` 갑피와 후면 균열을 공유해 중장 채널러의 후면 약점을 같은 외형으로 알린다. | [ENEMY-DATA-D50-001], [적 Day 21–50] · `ACT-EN-D31-01` |
| `EN-D33-01` | 시설 천공자 | 레비저+철퇴 Display (`RAVAGER`) · 바닐라 철퇴 표시물과 시설 천공 채널 | 해당 없음 | 재사용 · 바닐라 몹과 공용 전투 전조. | [ENEMY-DATA-D50-001], [적 Day 21–50] · `ACT-EN-D33-01` |
| `EN-D34-01` | 패링 학습체 | 빈디케이터 (`VINDICATOR`) · 패링 반복에 따른 적응 표시 | 해당 없음 | 재사용 · 바닐라 몹과 공용 전투 전조. | [ENEMY-DATA-D50-001], [적 Day 21–50] · `ACT-EN-D34-01` |
| `EN-D37-01` | 브레이크 봉합자 | 마녀+공진 Display (`WITCH`) · 브레이크 봉합 대상과 연결 채널 | Blockbench 모델 | ☑ 기존 · [Blockbench 모델](../../../assets/entities/season1/models/enemies/en-d37-01-break-suture-spool.bbmodel) · 애니메이션 3개. 공진 Display 외피. 다른 연결선 사이에서 봉합 주체를 찾기 쉽게 한다. | [ENEMY-DATA-D50-001], [적 Day 21–50] · `ACT-EN-D37-01` |
| `EN-D38-E01` | 위상 장갑 정예 | 셜커+이동 코어 (`SHULKER`) · 페이즈 전환과 전·후면 위상 장갑 | Blockbench 모델 | ☑ 기존 · [Blockbench 모델](../../../assets/entities/season1/models/enemies/en-d38-e01-phase-armor.bbmodel) · 애니메이션 3개. 전·후면 위상 장갑과 개폐 자세. 페이즈 전환 때 공격 방향을 읽기 쉽게 한다. | [ENEMY-DATA-D50-001], [적 Day 21–50] · `ACT-EN-D38-E01` |
| `EN-D41-01` | 복합 전령 | 에보커 (`EVOKER`) · 대상 아군과 공개 증강 ID | 해당 없음 | 재사용 · 바닐라 몹과 공용 전투 전조. | [ENEMY-DATA-D50-001], [적 Day 21–50] · `ACT-EN-D41-01` |
| `EN-D44-01` | 분할 침입체 | 호글린 (`HOGLIN`) · 시설·플레이어 대상 전환 표시 | 해당 없음 | 재사용 · 바닐라 몹과 공용 전투 전조. | [ENEMY-DATA-D50-001], [적 Day 21–50] · `ACT-EN-D44-01` |
| `EN-D46-E01` | 잔향 추적 정예 | 레비저+다중 Display (`RAVAGER`) · 지난 보스 패턴의 축약 전조 | Blockbench 모델 | ☑ 기존 · [Blockbench 모델](../../../assets/entities/season1/models/support/echo-fork-shard.bbmodel) · 애니메이션 2개. 잔향 Display 외피. 지난 보스의 축약 패턴을 같은 형상으로 알아보게 한다. `EN-F50-A03`과 공유. | [ENEMY-DATA-D50-001], [적 Day 21–50] · `ACT-EN-D46-E01` |
| `EN-D47-01` | 이동 방해자 | 스트레이 (`STRAY`) · 중계선과 정지 대상 표시 | 해당 없음 | 재사용 · 바닐라 몹과 공용 전투 전조. | [ENEMY-DATA-D50-001], [적 Day 21–50] · `ACT-EN-D47-01` |
| `EN-D49-E01` | 붕괴 문지기 | 아이언 골렘 (`IRON_GOLEM`) + Display · 상태·오염·브레이크 중 공개된 두 축 | 2D 아틀라스 | ☑ 기존 · [상태·오염·브레이크의 공용 변이 축 글리프][entity-glyphs] · [ID 매핑][entity-glyph-map]. `EN-D28-E01`과 공유한다. | [ENEMY-DATA-D50-001], [적 Day 21–50] · `ACT-EN-D49-E01` |
| `EN-F50-A01` | 교정 침입체 | 실버피시+Display (`SILVERFISH`) · 보정 말뚝 채널과 중단 대상 | Blockbench 모델 | ☑ 기존 · [Blockbench 모델](../../../assets/entities/season1/models/enemies/en-f50-a01-calibration-intruder-probe.bbmodel) · 애니메이션 2개. 교정 침입체의 부착 Display. 보정 말뚝을 방해하는 개체를 다른 소형 적과 구별한다. | [ENEMY-DATA-D50-001], [적 Day 21–50] · `ACT-EN-F50-A01` |
| `EN-F50-A02` | 출력 방해자 | 마녀 (`WITCH`) · 시설 출력 저해 대상 | 해당 없음 | 재사용 · 바닐라 몹과 공용 전투 전조. | [ENEMY-DATA-D50-001], [적 Day 21–50] · `ACT-EN-F50-A02` |
| `EN-F50-A03` | 잔향 파편 | 알레이 (`ALLAY`) + Display · 공개 패턴을 줄인 잔향 투사체 | Blockbench 모델 | ☑ 기존 · [Blockbench 모델](../../../assets/entities/season1/models/support/echo-fork-shard.bbmodel) · 애니메이션 2개. 잔향 파편 Display. `EN-D46-E01`의 외피 형상을 공유해 같은 계열임을 표시한다. | [ENEMY-DATA-D50-001], [적 Day 21–50] · `ACT-EN-F50-A03` |
| `EN-F50-A04` | 공성 결절 | 마그마 큐브 (`MAGMA_CUBE`) · 임시 정지 시설 표식 | 해당 없음 | 재사용 · 바닐라 몹과 공용 전투 전조. | [ENEMY-DATA-D50-001], [적 Day 21–50] · `ACT-EN-F50-A04` |

## 보스

Day 10은 개별 패턴 분기를 사용하고 Day 20·30·40은 공통 범위 경로를 사용한다. 상세 외피와 전조는 보스 기획에서 확인한다. [PrototypeBossService]

| ID | 항목 | 현재 표현 | 분류 | 필요한 리소스 | 근거 |
| --- | --- | --- | --- | --- | --- |
| `BOSS-D10` | 공명 추적체 | 레비저 이름표·보스바와 입자 패턴. 과부하 핵은 작은 슬라임, 잔향 소환체는 좀비. 기획은 레비저와 Display. 적응 외형 파편, 계열 아이콘과 HUD, 돌진선·붕괴 고리·안전 사분면 | 둘 다 | ☑ 기존 · [Blockbench 모델](../../../assets/entities/season1/models/bosses/shared-adaptive-carapace.bbmodel) · 애니메이션 5개. 계열별 외형 파편 모델. ☑ 기존 · [HUD 적응 계열 글리프][entity-glyphs] · [ID 매핑][entity-glyph-map]. 근접·투사체·마법·지속 피해를 표시한다. | [BOSS-D10], [Day 10 보스 데이터], [PrototypeBossService] |
| `BOSS-D20` | 신경 접합체 | r2.1과 등록 원장은 아이언 골렘과 Display를 적는다. 코드는 이름표와 보스바를 붙인 아이언 골렘을 생성하고 공용 범위 경로로 패턴을 표시한다. 페이즈 기획은 레비저와 Item/Block Display 접합 외피를 제시한다. 독·열·혈성·신경 전조, 가시 자세, 접합핵 노출과 네 사분면 | Blockbench 모델 | ☑ 기존 · [Blockbench 모델](../../../assets/entities/season1/models/bosses/boss-d20-neural-graft-shell.bbmodel) · 애니메이션 4개. 신경 접합 외피, 가시 전개와 봉합 자세. 접합핵 소유 ID는 보조 엔티티 목록 참조. 접근성 표시는 [Story 원문][STORY-001] 참조. | [BOSS-D20], [Day 20 보스 데이터], [PrototypeBossService] |
| `BOSS-D30` | 오염 섭식핵 | r2.1은 마그마 큐브와 Display를 적는다. 코드는 이름표와 보스바를 붙인 마그마 큐브를 생성한다. 공용 범위 경로로 패턴을 표시한다. 기획은 레비저 이동 코어에 비충돌 슬라임과 Display 외피. 발동 변이 축·정화 취약·분리핵·균열·안전 구역 표시 | Blockbench 모델 | ☑ 기존 · [Blockbench 모델](../../../assets/entities/season1/models/bosses/boss-d30-corruption-feeding-shell.bbmodel) · 애니메이션 4개. 섭식 외피와 변이 전환 자세. 정화 취약 상태가 확장·수축한 윤곽에서 읽히도록 한다. | [BOSS-D30], [BOSS-DATA-001], [Day 30 보스 데이터], [PrototypeBossService] |
| `BOSS-D40` | 공진 파괴자 | r2.1은 레비저와 Display를 적는다. 코드는 이름표와 보스바를 붙인 레비저를 생성하고 패턴에 공용 범위 경로를 쓴다. 기획은 아이언 골렘 이동 코어와 레비저 충돌 외곽, Display 장갑. 보호핵 연결과 감옥, 장갑·물리·상태 축, 교대로 바뀌는 안전선 | Blockbench 모델 | ☑ 기존 · [Blockbench 모델](../../../assets/entities/season1/models/bosses/boss-d40-resonance-breaker-armor.bbmodel) · 애니메이션 3개. 장갑과 균열 표시물 및 장갑 전환 자세. 공격을 막는 부위와 노출 부위를 구별한다. | [BOSS-D40], [BOSS-DATA-001], [Day 40 보스 데이터], [PrototypeBossService] |

## 보조·표현 엔티티

등록된 앵커와 플레이어에게 보이는 표현을 함께 적는다. 블록·아이템 Display와 Interaction은 원장에 명시된 구성도 포함한다. [ENTITY-LIST-001] · [보조 엔티티 데이터]

| ID | 항목 | 현재 표현 | 분류 | 필요한 리소스 | 근거 |
| --- | --- | --- | --- | --- | --- |
| `ENT-PROJ-PLAYER-BOW` | 활 화살 | 화살 모델과 비행 궤적 · `ARROW` | 해당 없음 | 재사용 · 바닐라 투사체와 비행·착탄 표현. | [ENTITY-LIST-001] |
| `ENT-PROJ-PLAYER-CROSSBOW` | 석궁 화살 | 화살 모델과 비행 궤적 · `ARROW` | 해당 없음 | 재사용 · 바닐라 투사체와 비행·착탄 표현. | [ENTITY-LIST-001] |
| `ENT-PROJ-PLAYER-STAFF` | 지팡이 투사체 | 눈덩이와 Display 투사체 · `SNOWBALL` | Blockbench 모델 | ☑ 기존 · [Blockbench 모델](../../../assets/entities/season1/models/support/staff-conductor-bolt.bbmodel) · 애니메이션 1개. 눈덩이와 윤곽이 다른 전용 투사체 모델. 일반 투척과 지팡이 공격을 가르는 단서다. | [ENTITY-LIST-001] |
| `ENT-PROJ-PLAYER-RESCUE-FLARE` | 구조 신호탄 | 폭죽 비행과 착탄 · `FIREWORK_ROCKET` | 해당 없음 | 재사용 · 바닐라 투사체와 비행·착탄 표현. | [ENTITY-LIST-001] |
| `ENT-DEPLOY-EMERGENCY-COVER` | 비상 엄폐물 | Block Display와 파괴/소멸 · `BLOCK_DISPLAY` | Blockbench 모델 | ☑ 기존 · [Blockbench 모델](../../../assets/entities/season1/models/support/emergency-folding-cover.bbmodel) · 애니메이션 2개. 일반 벽과 구별되는 외피로 순간 설치하는 임시 엄폐물을 표시한다. | [ENTITY-LIST-001] |
| `ENT-UI-DAMAGE-NUMBER` | 피해 숫자 | Text Display 기본 글꼴, 기획상 피해·보호막·치명타·브레이크 구분. 현재는 합산 일반 피해를 붉은 숫자와 타수로 표시해 위로 이동 후 제거 · `TEXT_DISPLAY` | 해당 없음 | 재사용 · 기본 글꼴과 Text Display. 피해 유형을 추가해도 공용 숫자 리소스를 공유. | [ENTITY-LIST-001] §7, [DamageNumberService] |
| `ENT-D18-SILENT-FOLLOWER` | 침묵 추종체 | 실버피시처럼 보이는 Display. r2.1 앵커는 `INTERACTION`, 합창 시각화의 비충돌 개체 · `INTERACTION` | Blockbench 모델 | ☑ 기존 · [Blockbench 모델](../../../assets/entities/season1/models/support/silent-follower.bbmodel) · 애니메이션 2개. 침묵 추종체 전용 모델. 전용 윤곽으로 생성점의 실버피시형 추종체와 일반 적을 구별한다. | [ENTITY-LIST-001] §4·9, [ENEMY-ACTION-LIST-001] `ED20-SILENT-FOLLOWER` |
| `ENT-NODE-BASIC` | 기본 자원 노드 | Interaction + Block Display · `BLOCK_DISPLAY` | 해당 없음 | 재사용 · 바닐라 블록·아이템. 채집·상태별 외형은 [세계·시설·연출 원문][art-world]의 노드 항목을 참조. | [ENTITY-LIST-001] §4·8 |
| `ENT-NODE-INDUSTRIAL` | 산업 자원 노드 | Interaction + Block Display · `BLOCK_DISPLAY` | 해당 없음 | 재사용 · 바닐라 블록·아이템. 채집·상태별 외형은 [세계·시설·연출 원문][art-world]의 노드 항목을 참조. | [ENTITY-LIST-001] §4·8 |
| `ENT-NODE-MEDICAL` | 의료 자원 노드 | Interaction + Item Display · `INTERACTION` | 해당 없음 | 재사용 · 바닐라 블록·아이템. 채집·상태별 외형은 [세계·시설·연출 원문][art-world]의 노드 항목을 참조. | [ENTITY-LIST-001] §4·8 |
| `ENT-NODE-CORRUPTED` | 오염 자원 노드 | Interaction + Block Display, 정화 전후 표식 · `BLOCK_DISPLAY` | 해당 없음 | 재사용 · 바닐라 블록·아이템. 채집·상태별 외형은 [세계·시설·연출 원문][art-world]의 노드 항목을 참조. | [ENTITY-LIST-001] §4·8 |
| `ENT-NODE-RIFT` | 균열 자원 노드 | Interaction + Block Display, 안정화 지점 · `BLOCK_DISPLAY` | 해당 없음 | 재사용 · 바닐라 블록·아이템. 채집·상태별 외형은 [세계·시설·연출 원문][art-world]의 노드 항목을 참조. | [ENTITY-LIST-001] §4·8 |
| `ENT-NODE-RECONSTRUCTION` | 재건 자원 노드 | Interaction + Item Display · `INTERACTION` | 해당 없음 | 재사용 · 바닐라 블록·아이템. 채집·상태별 외형은 [세계·시설·연출 원문][art-world]의 노드 항목을 참조. | [ENTITY-LIST-001] §4·8 |
| `ENT-B10-ECHO` | 공명 잔향 | 좀비/스켈레톤 + Display. 현재 소환 코드는 좀비와 이름표 · `ZOMBIE` | Blockbench 모델 | ☑ 기존 · [Blockbench 모델](../../../assets/entities/season1/models/support/resonant-echo-shell.bbmodel) · 애니메이션 2개. 공명 잔향 외피. 현재 같은 좀비 외형을 쓰는 일반 적과 보스 소환체를 구별한다. | [ENTITY-LIST-001], [BOSS-D10], [PrototypeBossService] |
| `ENT-B10-CORE` | 과부하 공명핵 | Interaction + Block Display. 현재 코드는 작은 슬라임, 이름표, `END_ROD` 입자 · `BLOCK_DISPLAY` | Blockbench 모델 | ☑ 기존 · [Blockbench 모델](../../../assets/entities/season1/models/cores/ent-b10-core-overload.bbmodel) · 애니메이션 2개. 과부하 공명핵 모델. 보스 핵 계열의 공용 바탕을 쓰고 과부하 대상을 별도 형상으로 구별한다. | [ENTITY-LIST-001], [BOSS-D10] `B10-CORE_OVERLOAD`, [PrototypeBossService] |
| `ENT-B10-SHARD` | 공명 파편 | 눈덩이 + Display와 파편 사선 · `SNOWBALL` | Blockbench 모델 | ☑ 기존 · [Blockbench 모델](../../../assets/entities/season1/models/support/day10-resonance-shard.bbmodel) · 애니메이션 2개. 공명 파편 모델. 기존 눈덩이보다 전투에서 피해야 할 파편의 진행 방향이 잘 보이게 한다. | [ENTITY-LIST-001], [BOSS-D10] `B10-SHARD_VOLLEY` |
| `ENT-B10-SIPHON-LINK` | 흡수 연결 전조 | Text Display와 입자 연결선 · `TEXT_DISPLAY` | 해당 없음 | 재사용 · 기존 블록·아이템, Display 또는 입자. | [ENTITY-LIST-001], [BOSS-D10] `B10-ANCHOR_SIPHON` |
| `ENT-B20-LINK-CORE` | 신경 연결핵 | Interaction + Block Display, 연결 대상·단절 표시 · `BLOCK_DISPLAY` | Blockbench 모델 | ☑ 기존 · [Blockbench 모델](../../../assets/entities/season1/models/cores/ent-b20-link-core.bbmodel) · 애니메이션 2개. 공용 보스 핵 바탕과 연결 상태 부착물. 단절할 핵을 연결선 원점에서 식별하게 한다. | [ENTITY-LIST-001], [BOSS-D20] |
| `ENT-B20-UNSPLICE-CORE` | 접합 해제 핵 | Interaction + Block Display, 노출된 접합핵 세 개 · `BLOCK_DISPLAY` | Blockbench 모델 | ☑ 기존 · [Blockbench 모델](../../../assets/entities/season1/models/cores/ent-b20-unsplice-core.bbmodel) · 애니메이션 2개. 보스 핵 공용 바탕에 열린 접합면을 추가해 노출된 해제 핵을 구별한다. | [ENTITY-LIST-001], [BOSS-D20] `B20-CORE_UNSPLICE` |
| `ENT-B20-GRAFT-SPAWN` | 접합편 생성 전조 | Interaction + 입자 생성점 · `INTERACTION` | 해당 없음 | 재사용 · 기존 블록·아이템, Display 또는 입자. | [ENTITY-LIST-001], [BOSS-D20] `B20-GRAFT_CULTURE` |
| `ENT-B20-STATUS-AREA` | 신경 상태 지대 | Area Effect Cloud + Display · `AREA_EFFECT_CLOUD` | 해당 없음 | 재사용 · 기존 블록·아이템, Display 또는 입자. | [ENTITY-LIST-001], [BOSS-D20] |
| `ENT-B30-RIFT-SPORE` | 균열 포자체 | 슬라임 + Display, 포자 생성점과 처치 대상 · `SLIME` | Blockbench 모델 | ☑ 기존 · [Blockbench 모델](../../../assets/entities/season1/models/support/rift-cap-spore.bbmodel) · 애니메이션 2개. 균열 포자 외피. 처치해야 하는 개체를 지면 오염 웅덩이와 구별한다. | [ENTITY-LIST-001], [BOSS-DATA-001] `B30-RIFT_SPORE` |
| `ENT-B30-CORRUPTION-POOL` | 오염 웅덩이 | Area Effect Cloud + Display, 오염 범위 · `AREA_EFFECT_CLOUD` | 해당 없음 | 재사용 · 기존 블록·아이템, Display 또는 입자. | [ENTITY-LIST-001], [BOSS-D30] |
| `ENT-B30-SEPARATION-CORE` | 분리 핵 | Interaction + Block Display, 노출된 분리핵 세 개 · `BLOCK_DISPLAY` | Blockbench 모델 | ☑ 기존 · [Blockbench 모델](../../../assets/entities/season1/models/cores/ent-b30-separation-core.bbmodel) · 애니메이션 2개. 공용 보스 핵 바탕과 분리 조각. 노출된 3개 목표를 배경 균열과 구별한다. | [ENTITY-LIST-001], [BOSS-DATA-001] `B30-CORE_SEPARATION` |
| `ENT-B30-RIFT-NODE` | 전투 균열 노드 | Interaction + Block Display, 안정화 표식 · `BLOCK_DISPLAY` | 해당 없음 | 재사용 · 기존 블록 Display와 안정화 표시. 월드의 균열 자원 노드와 등록 ID를 구분. | [ENTITY-LIST-001], [BOSS-DATA-001] `B30-TRIPLE_RIFT` |
| `ENT-B40-GUARD-CORE` | 공진 보호핵 | Interaction + Block Display, 보호핵과 연결선 · `BLOCK_DISPLAY` | Blockbench 모델 | ☑ 기존 · [Blockbench 모델](../../../assets/entities/season1/models/cores/ent-b40-guard-core.bbmodel) · 애니메이션 3개. 공용 보스 핵 바탕에 보호 장갑을 추가해 감옥 해제 핵과 구별한다. | [ENTITY-LIST-001], [BOSS-D40] `B40-GUARD_CORE` |
| `ENT-B40-PRISON-CORE` | 공진 감옥핵 | Interaction + Block Display, 감옥 해제 대상 · `BLOCK_DISPLAY` | Blockbench 모델 | ☑ 기존 · [Blockbench 모델](../../../assets/entities/season1/models/cores/ent-b40-prison-core.bbmodel) · 애니메이션 3개. 공용 보스 핵 바탕에 감옥 잠금 장치를 추가해 보호핵과 구별한다. | [ENTITY-LIST-001], [BOSS-D40] `B40-RESONANCE_PRISON` |
| `ENT-B40-RESONANCE-SHARD` | 공진 파편 | 셜커 탄을 대체할 Display, 파편 사선 · `SHULKER_BULLET` | Blockbench 모델 | ☑ 기존 · [Blockbench 모델](../../../assets/entities/season1/models/support/day40-resonance-shard.bbmodel) · 애니메이션 2개. 공명 파편 바탕을 써서 진행 방향을 표시하고 `ENT-B10-SHARD`와 계열을 맞춘다. | [ENTITY-LIST-001], [BOSS-D40] `B40-SHARD_FIRE` |
| `ENT-B40-FRACTURE-FIELD` | 균열 지대 | Area Effect Cloud + Block Display · `BLOCK_DISPLAY` | 해당 없음 | 재사용 · 기존 블록·아이템, Display 또는 입자. | [ENTITY-LIST-001], [BOSS-DATA-001] |
| `ENT-F50-COLLAPSE-CORE` | 세계 붕괴 핵 | 등록 원장과 r2.1 보조 데이터는 아이언 골렘과 Display를 명시한다. Final 기획은 레비저 이동 코어에 다중 Display 외피를 입힌다. 현재 생성 코드는 레비저·이름표·보스바·입자 · `IRON_GOLEM` | Blockbench 모델 | ☑ 기존 · [Blockbench 모델](../../../assets/entities/season1/models/bosses/ent-f50-world-collapse-shell.bbmodel) · 애니메이션 3개. 다중 Display 외피와 페이즈 전환 형상. `FINAL-BOSS-WORLD-COLLAPSE-CORE`와 같은 장면이므로 외피를 공유한다. | [ENTITY-LIST-001], [FINAL-DATA-001] `FINAL-BOSS-WORLD-COLLAPSE-CORE`, [FinalService] |
| `ENT-F50-SYNAPSE-CORE` | 시냅스 핵 | Interaction + Block Display. 현재 코드의 해당 패턴은 `EN-F50-A03` 소환으로 축약 · `BLOCK_DISPLAY` | Blockbench 모델 | ☑ 기존 · [Blockbench 모델](../../../assets/entities/season1/models/cores/ent-f50-synapse-core.bbmodel) · 애니메이션 3개. 보스 핵 공용 바탕과 신경 연결부. 현재 축약판의 소환체와 기획의 차단 목표가 구별되도록 한다. | [ENTITY-LIST-001], [FINAL-DATA-001] `F50-SYNAPSE_CORE`, [FinalService] |
| `ENT-F50-THREE-CORE` | 붕괴 3핵 | Interaction + Block Display. 현재 코드의 해당 패턴은 `EN-F50-A03` 세 체 소환으로 축약 · `BLOCK_DISPLAY` | Blockbench 모델 | ☑ 기존 · [막대 표식](../../../assets/entities/season1/models/cores/ent-f50-three-core-bar.bbmodel) · [십자 표식](../../../assets/entities/season1/models/cores/ent-f50-three-core-cross.bbmodel) · [빗살 표식](../../../assets/entities/season1/models/cores/ent-f50-three-core-comb.bbmodel) · 애니메이션 6개. 같은 보스 핵 모델에 세 가지 구별 표식을 적용. 핵마다 새로운 기본 형상을 만들 필요는 없다. | [ENTITY-LIST-001], [FINAL-DATA-001] `F50-THREE_CORES`, [FinalService] |
| `ENT-F50-JAMMER-LINK` | Final 방해 연결 | Interaction + Text Display, 연결 차단 대상 · `TEXT_DISPLAY` | 해당 없음 | 재사용 · 기존 블록·아이템, Display 또는 입자. | [ENTITY-LIST-001], [FINAL-DATA-001] `F50-FACILITY_JAM` |
| `ENT-F50-OUTPUT-RING` | Final 출력 고리 | Block Display + 입자, 고리 경계 및 안전 위치 · `BLOCK_DISPLAY` | 해당 없음 | 재사용 · 기존 블록·아이템, Display 또는 입자. | [ENTITY-LIST-001], [FINAL-DATA-001] |

## 오염 변이

Day 8·9의 `MUT_CARAPACE`는 이름표와 `ASH` 입자, `MUT_SKITTER`는 이름표와 옆 이동·`CLOUD` 입자를 사용한다. 나머지 행의 판독 단서는 변이 기획을 기준으로 적었다. [CombatService] · [EnemyVariantPolicy]

| ID | 항목 | 현재 표현 | 분류 | 필요한 리소스 | 근거 |
| --- | --- | --- | --- | --- | --- |
| `MUT_CARAPACE` | 적응 갑피 | 코드는 `ASH` 입자와 변이 ID를 표시. Day 8 기획 · 회색 파편이 해당 계열 색으로 변함 | Blockbench 모델 | ☑ 기존 · [Blockbench 모델](../../../assets/entities/season1/models/bosses/shared-adaptive-carapace.bbmodel) · 애니메이션 5개. 적응 갑피와 계열별 파편 부착물. 입자가 옅어져도 현재 적용된 갑피를 읽게 한다. | [CORR-LIST-001] |
| `MUT_SKITTER` | 측면 질주 | 코드는 옆 이동과 `CLOUD` 입자, 변이 ID를 표시. Day 8 기획 · 발밑 흰 화살표 | 해당 없음 | 재사용 · 기존 입자·이름표·HUD와 공용 시각 단서. | [CORR-LIST-001] |
| `MUT_BURROW` | 잠복 | Day 16 기획 · 흙 파티클 경로와 굴착음 | 해당 없음 | 재사용 · 기존 입자·이름표·HUD와 공용 시각 단서. | [CORR-LIST-001] |
| `MUT_PHASE_STEP` | 균열 걸음 | Day 22 기획 · 보라 잔상과 도착 지점 링 | 해당 없음 | 재사용 · 기존 입자·이름표·HUD와 공용 시각 단서. | [CORR-LIST-001] |
| `MUT_CLING` | 벽붙이 | Day 18 기획 · 이동 경로에 포자 입자 | 해당 없음 | 재사용 · 기존 입자·이름표·HUD와 공용 시각 단서. | [CORR-LIST-001] |
| `MUT_SPLIT_BODY` | 분열체 | Day 25 기획 · 갈라지는 소리와 균열 | Blockbench 모델 | ☑ 기존 · [분열 외피](../../../assets/entities/season1/models/enemies/mut-split-body-shell.bbmodel) · [분열체](../../../assets/entities/season1/models/enemies/mut-split-offspring.bbmodel) · 애니메이션 3개. 축소된 분열체 외형과 분열 자세. 원래 몸체와 분열체의 생성 타이밍을 구별한다. | [CORR-LIST-001] |
| `MUT_TOXIC_SAC` | 독성 주머니 | Day 11 기획 · 초록 방울과 숨소리 | 해당 없음 | 재사용 · 기존 입자·이름표·HUD와 공용 시각 단서. | [CORR-LIST-001] |
| `MUT_EMBER_GLAND` | 열핵 | Day 12 기획 · 몸체의 불꽃 맥동 횟수 | 해당 없음 | 재사용 · 기존 입자·이름표·HUD와 공용 시각 단서. | [CORR-LIST-001] |
| `MUT_HEMORRHAGE_CLAW` | 열상 발톱 | Day 14 기획 · 붉은 손 궤적 | 해당 없음 | 재사용 · 기존 입자·이름표·HUD와 공용 시각 단서. | [CORR-LIST-001] |
| `MUT_SILENCE_CRY` | 침묵 포효 | Day 18 기획 · 입 주변 보라 고리와 상승음 | 해당 없음 | 재사용 · 기존 입자·이름표·HUD와 공용 시각 단서. | [CORR-LIST-001] |
| `MUT_EXHAUST_MAW` | 탈진 흡수 | Day 23 기획 · 청록 원뿔과 흡입음 | 해당 없음 | 재사용 · 기존 입자·이름표·HUD와 공용 시각 단서. | [CORR-LIST-001] |
| `MUT_CORRUPT_MARK` | 오염 표식 | Day 27 기획 · 머리 위 균열 아이콘과 개인 경고음 | 2D 아틀라스 | ☑ 기존 · [머리 위 균열 글리프][entity-glyphs] · [ID 매핑][entity-glyph-map]. 오염 축과 다른 윤곽을 쓴다. | [CORR-LIST-001] |
| `MUT_DISARM_TENDRIL` | 무장 봉쇄 촉수 | Day 32 기획 · 손 높이의 검은 선 전조 | 해당 없음 | 재사용 · 기존 입자·이름표·HUD와 공용 시각 단서. | [CORR-LIST-001] |
| `MUT_BREAK_SHELL` | 충격 외피 | Day 12 기획 · 앞쪽 껍질과 뒤쪽 균열 | Blockbench 모델 | ☑ 기존 · [Blockbench 모델](../../../assets/entities/season1/models/enemies/shared-impact-shell.bbmodel) · 애니메이션 3개. 정면 외피와 후면 균열 부착물. `EN-D12-02`, `EN-D31-01`에서 같은 약점 표현을 공유한다. | [CORR-LIST-001] |
| `MUT_PARRY_SPINE` | 반격 가시 | Day 20 기획 · 가시 전개와 금속음 | Blockbench 모델 | ☑ 기존 · [Blockbench 모델](../../../assets/entities/season1/models/enemies/mut-parry-spine-harness.bbmodel) · 애니메이션 1개. 반격 가시 부착물과 전개 자세. 짧은 방어 구간을 소리 외에 자세로도 읽을 수 있게 한다. | [CORR-LIST-001] |
| `MUT_REACTIVE_HIDE` | 반응성 표피 | Day 28 기획 · 피부 경화 후 파열 | Blockbench 모델 | ☑ 기존 · [Blockbench 모델](../../../assets/entities/season1/models/enemies/mut-reactive-hide-plastron.bbmodel) · 애니메이션 3개. 경화·파열의 두 표피 상태. 파열 후 공격할 수 있는 시점을 외형으로 알린다. | [CORR-LIST-001] |
| `MUT_BREAK_REVERSAL` | 붕괴 역류 | Day 33 기획 · 보라 게이지 번쩍임과 지면 링 | 해당 없음 | 재사용 · 기존 입자·이름표·HUD와 공용 시각 단서. | [CORR-LIST-001] |
| `MUT_SHIELD_NODE` | 공생 보호핵 | Day 37 기획 · 연결선과 보호막 아이콘 | 둘 다 | ☑ 기존 · [Blockbench 모델](../../../assets/entities/season1/models/cores/mut-shield-node-symbiotic.bbmodel) · 애니메이션 4개. 보호핵 모델. ☑ 기존 · [공생 보호막 글리프][entity-glyphs] · [ID 매핑][entity-glyph-map]. 본체에 걸린 보호 효과를 나타낸다. | [CORR-LIST-001] |
| `MUT_UNSTABLE_GROGGY` | 불안정 그로기 | Day 40 기획 · 그로기 중 바깥으로 퍼지는 링 | 해당 없음 | 재사용 · 기존 입자·이름표·HUD와 공용 시각 단서. | [CORR-LIST-001] |
| `MUT_MENDING_FOG` | 재생 안개 | Day 21 기획 · 흰 안개 연결 | 해당 없음 | 재사용 · 기존 입자·이름표·HUD와 공용 시각 단서. | [CORR-LIST-001] |
| `MUT_HEAL_BLIGHT` | 회복 침식 | Day 24 기획 · 검은 십자가와 낮은 맥박음 | 해당 없음 | 재사용 · 기존 입자·이름표·HUD와 공용 시각 단서. | [CORR-LIST-001] |
| `MUT_AP_STATIC` | 활동 정전기 | Day 29 기획 · 청록 번개와 AP 경고 | 해당 없음 | 재사용 · 기존 입자·이름표·HUD와 공용 시각 단서. | [CORR-LIST-001] |
| `MUT_MIST` | 시야 균사 | Day 26 기획 · 회색 포자 | 해당 없음 | 재사용 · 기존 입자·이름표·HUD와 공용 시각 단서. | [CORR-LIST-001] |
| `MUT_PACK_LINK` | 군체 연결 | Day 31 기획 · 개체 사이 붉은 선 | 해당 없음 | 재사용 · 기존 입자·이름표·HUD와 공용 시각 단서. | [CORR-LIST-001] |
| `MUT_RESCUE_HUNTER` | 구조 사냥꾼 | Day 38 기획 · 빈사자와 적 사이 표식선 | 해당 없음 | 재사용 · 기존 입자·이름표·HUD와 공용 시각 단서. | [CORR-LIST-001] |
| `MUT_VOLATILE_CORPSE` | 불안정 사체 | Day 15 기획 · 팽창과 빠른 경고음 | 해당 없음 | 재사용 · 기존 입자·이름표·HUD와 공용 시각 단서. | [CORR-LIST-001] |
| `MUT_RESIDUE_FIELD` | 잔류 포자 | Day 19 기획 · 녹색 원형 입자 | 해당 없음 | 재사용 · 기존 입자·이름표·HUD와 공용 시각 단서. | [CORR-LIST-001] |
| `MUT_LARVAL_RELEASE` | 유충 방출 | Day 26 기획 · 몸체 내부 움직임 | Blockbench 모델 | ☑ 기존 · [방출 주머니](../../../assets/entities/season1/models/enemies/mut-larval-release-pouch.bbmodel) · [유충](../../../assets/entities/season1/models/enemies/mut-release-larva.bbmodel) · 애니메이션 4개. 유충 모델과 방출 자세. 사망 뒤 생성된 유충을 주변 적과 구별한다. | [CORR-LIST-001] |
| `MUT_DEATH_SIGNAL` | 죽음 신호 | Day 34 기획 · 붉은 음파 | 해당 없음 | 재사용 · 기존 입자·이름표·HUD와 공용 시각 단서. | [CORR-LIST-001] |
| `MUT_PURIFY_BURST` | 정화 반응 | Day 36 기획 · 백색 균열과 발사선 | 해당 없음 | 재사용 · 기존 입자·이름표·HUD와 공용 시각 단서. | [CORR-LIST-001] |
| `MUT_RIFT_BOUND` | 균열 결속 | Day 22 기획 · 적과 균열 연결선 | 해당 없음 | 재사용 · 기존 입자·이름표·HUD와 공용 시각 단서. | [CORR-LIST-001] |
| `MUT_PURIFIER_JAMMER` | 정화 방해파 | Day 27 기획 · 시설로 향하는 검은 선 | 2D 아틀라스 | ☑ 기존 · [정화 방해 채널 글리프][entity-glyphs] · [ID 매핑][entity-glyph-map]. `EN-D27-01`과 공유한다. | [CORR-LIST-001] |
| `MUT_FACILITY_CORRODER` | 시설 부식자 | Day 30 기획 · 시설 위 경고 아이콘과 굴착음 | 2D 아틀라스 | ☑ 기존 · [시설 부식 경고 글리프][entity-glyphs] · [ID 매핑][entity-glyph-map]. | [CORR-LIST-001] |
| `MUT_RESOURCE_LEECH` | 자원 흡착체 | Day 35 기획 · 노드와 연결되는 보라 선 | 해당 없음 | 재사용 · 기존 입자·이름표·HUD와 공용 시각 단서. | [CORR-LIST-001] |
| `MUT_SIGNAL_SCRAMBLER` | 신호 교란자 | Day 43 기획 · 전파 파티클과 HUD 잡음 | 해당 없음 | 재사용 · 기존 입자·이름표·HUD와 공용 시각 단서. | [CORR-LIST-001] |
| `MUT_COLLAPSE_ANCHOR` | 붕괴 닻 | Day 46 기획 · 하늘로 솟는 굵은 입자 기둥 | 해당 없음 | 재사용 · 기존 입자·이름표·HUD와 공용 시각 단서. | [CORR-LIST-001] |

## ID가 없는 캐릭터 동작·시각 상태

| 항목 | 현재·기획 표현 | 분류 | 필요한 리소스 | 근거 |
| --- | --- | --- | --- | --- |
| 일반 플레이어·적 이동과 기본 공격 | 플레이어·몹 스킨과 이동·공격 자세, 무기·방어구 렌더링 | 해당 없음 | 재사용 · 바닐라 모델과 동작. 전용 장착 외형은 [아이템·장비 분류][item-assets] 참조. | [CORE-001] · [ENEMY-001] |
| 피격·가드·패링·브레이크 | 바닐라 피격 자세와 적색 효과, 상태별 입자·문자·게이지 | 해당 없음 | 재사용 · 공용 입자와 게이지. 개별 VFX는 [전투·상태 효과 원문][art-vfx] 참조. | [CORE-001] · [ENTITY-LIST-001] · [DamageNumberService] |
| 빈사 전환·이동·도움 요청 | 기존 스킨, 느려진 이동, 머리 위 표식, 구조 방위와 빈사 체력·부상 표시 | Blockbench 모델 | ☑ 기존 · [빈사·기어가기 동작 원본](../../../assets/entities/season1/models/poses/player-downed-pose-study.bbmodel) · [구조 표식](../../../assets/entities/season1/models/poses/player-downed-rescue-beacon.bbmodel). 빈사 전환과 기어가기를 검수했다. 게임에서는 플레이어의 기존 스킨을 사용한다. | [DEATH-001] · [CombatService] |
| 구조 진행·복귀 | 구조 대상과 구조자, 진행도, 남은 시간과 복귀 메시지 | 해당 없음 | 재사용 · 공용 구조 HUD와 진행 문자. | [DEATH-001] · [CombatService] |
| 완전 사망·유품·관전 | 관전 모드, 소지품 외형의 유품함, 꺼진 신호와 손상 장비 | 해당 없음 | 재사용 · 관전 모드와 기존 아이템 외형. | [DEATH-001] · [STORY-001] |
| Story의 접합·재구성·사망 흔적·보스 손상 | FULL은 붉은 가죽·레드스톤·스컬크·뿌리·Display·입자, REDUCED는 균열·회로와 손상 장비 | Blockbench 모델 | ☑ 기존 · [신경 접합 FULL](../../../assets/entities/season1/models/story/story-neural-junction-full.bbmodel) · [신경 접합 REDUCED](../../../assets/entities/season1/models/story/story-neural-junction-reduced.bbmodel) · [오염 재구성 FULL](../../../assets/entities/season1/models/story/story-corruption-rebuild-full.bbmodel) · [오염 재구성 REDUCED](../../../assets/entities/season1/models/story/story-corruption-rebuild-reduced.bbmodel) · [사망 흔적 FULL](../../../assets/entities/season1/models/story/story-death-trace-full.bbmodel) · [사망 흔적 REDUCED](../../../assets/entities/season1/models/story/story-death-trace-reduced.bbmodel) · [보스 손상 FULL](../../../assets/entities/season1/models/story/story-boss-damage-full.bbmodel) · [보스 손상 REDUCED](../../../assets/entities/season1/models/story/story-boss-damage-reduced.bbmodel). FULL과 REDUCED의 약점과 전조 위치를 맞췄다. | [STORY-001] · [BOSS-D20] |
| Story 기록 인물 | 텍스트, 장비 거치대와 Display 실루엣 | 해당 없음 | 재사용 · 바닐라 거치대와 공용 인물 실루엣. | [STORY-001] |
| 훈련과 솔로 테스트 표적 | 기존 등록 적 재사용. 가상 파티원은 이름표를 단 Armor Stand이며 빈사 상태를 발광으로 표시 | 해당 없음 | 재사용 · 적 외형, Armor Stand와 기본 발광. | [TEST-LAB-001] · [CombatService] · [VirtualPartyService] |

[art-entities]: <../../../기획/09 데이터와 밸런스/ART-ENTITIES 적·보스·엔티티.md>
[art-world]: <../../../기획/09 데이터와 밸런스/ART-WORLD 세계·시설·연출.md>
[art-vfx]: <../../../기획/09 데이터와 밸런스/ART-VFX 전투·상태 효과.md>
[howler-bb]: <../../../assets/entities/en-d17-01/en-d17-01-silence-howler.bbmodel>
[howler-aj]: <../../../assets/entities/en-d17-01/en-d17-01-silence-howler.ajblueprint>
[entity-glyphs]: <../../../assets/entities/season1/entity-glyphs.png>
[entity-glyph-map]: <../../../assets/entities/season1/entity-glyphs.json>
[item-assets]: <../../../assets/items/season1/classification.md>
[ENTITY-LIST-001]: <../../../기획/06 사건과 적/ENTITY-LIST Season 1 엔티티 목록 기획서.md>
[ENEMY-001]: <../../../기획/06 사건과 적/ENEMY 적 역할 및 템플릿 기획서.md>
[ENEMY-DATA-D20-001]: <../../../기획/06 사건과 적/ENEMY-DATA Day 11-20 적 목록 기획서.md>
[ENEMY-DATA-D50-001]: <../../../기획/06 사건과 적/ENEMY-DATA Day 21-50 적 실행 데이터 기획서.md>
[ENEMY-ACTION-LIST-001]: <../../../기획/06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>
[BOSS-D10]: <../../../기획/07 보스/BOSS Day 10 공명 추적체 기획서.md>
[BOSS-D20]: <../../../기획/07 보스/BOSS Day 20 신경 접합체 기획서.md>
[BOSS-D30]: <../../../기획/07 보스/BOSS Day 30 오염 섭식핵 기획서.md>
[BOSS-D40]: <../../../기획/07 보스/BOSS Day 40 공진 파괴자 기획서.md>
[BOSS-DATA-001]: <../../../기획/07 보스/BOSS-DATA Day 30·40 보스 실행 데이터 기획서.md>
[FINAL-DATA-001]: <../../../기획/01 회차와 진행/FINAL-DATA Day 50+ 최종 목표 실행 데이터 기획서.md>
[STORY-001]: <../../../기획/08 스토리/STORY 실제 콘텐츠 기획서.md>
[DEATH-001]: <../../../기획/02 플레이어 성장/DEATH 사망 시스템 상세 기획서.md>
[CORE-001]: <../../../기획/03 전투/CORE 독자 전투 시스템 상세 기획서.md>
[CORR-LIST-001]: <../../../기획/05 세계와 생존/CORR-LIST 오염 변이 목록 기획서.md>
[TEST-LAB-001]: <../../../기획/10 기술과 운영/TEST-LAB 솔로 테스트·튜닝 시스템 상세 기획서.md>
[적 Day 1–10]: <../../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/enemies/day01-10.json>
[적 Day 11–20]: <../../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/enemies/day11-20.json>
[적 Day 21–50]: <../../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/enemies/day21-50.json>
[보조 엔티티 데이터]: <../../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/entities/support-entities.json>
[액션 데이터]: <../../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/skills/entity-actions.json>
[Day 10 보스 데이터]: <../../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/bosses/day10.json>
[Day 20 보스 데이터]: <../../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/bosses/day20.json>
[Day 30 보스 데이터]: <../../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/bosses/day30.json>
[Day 40 보스 데이터]: <../../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/bosses/day40.json>
[CombatService]: <../../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/combat/CombatService.java>
[DamageNumberService]: <../../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/combat/DamageNumberService.java>
[PrototypeBossService]: <../../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/boss/PrototypeBossService.java>
[FinalService]: <../../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/finale/FinalService.java>
[VirtualPartyService]: <../../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/testlab/VirtualPartyService.java>
[EnemyVariantPolicy]: <../../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/combat/EnemyVariantPolicy.java>
