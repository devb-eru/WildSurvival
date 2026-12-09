# S1 적·보스·엔티티 아트 리소스

S1 등록 엔티티는 총 92종이다. 적 53종, 보스 4종, 보조·표현 엔티티 35종이 [ENTITY-LIST-001]과 현재 로드하는 `ws-content-r2.1`에 모두 있다. Final 세계 붕괴 핵은 보조·표현 엔티티에 포함한다. `enabled: true`는 데이터 등록 상태를 뜻한다. [ContentBundleService]

**신규 · 선택 팩**은 기획에 명시된 선택형 에셋 제작이다. **후보**는 전용 모델·텍스처·동작을 채택할 때 생기는 작업이다. **없음**은 바닐라 외형, 기존 블록·아이템을 쓰는 Display, 입자와 문자로 표현할 수 있는 항목이다. 기본 외형에서는 이름표·보스바·입자 전조와 대응 정보를 유지한다. [ENTITY-LIST-001] §1·9, [DATA-REVISION-002] §10

리소스팩 모델 제작이 명시된 개별 적은 **침묵 울음체** `EN-D17-01` 1종이다. 스토리 조직·상처 외형은 여러 장면에서 함께 쓰는 선택형 작업이다. 보스 외피, 핵 오브젝트, 페이즈 동작의 기본 구성은 기존 몹과 Display를 사용한다. 전용 모델, 텍스처 해상도, 리깅과 애니메이션 파일은 후보로 적었다. [ENEMY-DATA-D20-001] §4, [STORY-001] §2·15

## 일반·정예·보스 소환·Final 적 53종

외형 열은 정의 원장과 r2.1의 Bukkit 타입을 함께 적었다. 이름표·역할·변이 ID 표시는 공통이다. `CombatService.spawnProductionEnemy`는 데이터의 `bukkitType`으로 개체를 생성한다. 크기 조절과 부착 Display는 해당 행의 설계 표현으로 읽는다. 전조 열은 해당 행동의 외형과 판독 단서를 적었다. [CombatService], [ENEMY-ACTION-LIST-001], [액션 데이터]

### Day 1–10 · 12종

| 콘텐츠 | 기본 외형 | 전조·표식 | 신규 제작 | 근거 |
| --- | --- | --- | --- | --- |
| `EN-D1-01` 굶주린 배회자 | 좀비 (`ZOMBIE`) | 할퀴기 부채꼴 | 없음 | [ENEMY-001], [적 Day 1–10] · `ACT-EN-D1-01` |
| `EN-D1-02` 측면 거미 | 거미 (`SPIDER`) | 측면 도약과 착지 범위 | 없음 | [ENEMY-001], [적 Day 1–10] · `ACT-EN-D1-02` |
| `EN-D2-01` 뼈 사수 | 스켈레톤 (`SKELETON`) | 화살 궤적 | 없음 | [ENEMY-001], [적 Day 1–10] · `ACT-EN-D2-01` |
| `EN-D4-01` 부패한 강타자 | 허스크 (`HUSK`) | 지면 강타 부채꼴 | 없음 | [ENEMY-001], [적 Day 1–10] · `ACT-EN-D4-01` |
| `EN-D4-02` 불안정 폭발체 | 크리퍼 (`CREEPER`) | 공명 폭발 원형 범위 | 없음 | [ENEMY-001], [적 Day 1–10] · `ACT-EN-D4-02` |
| `EN-D5-01` 오염 송곳니 | 동굴 거미 (`CAVE_SPIDER`) | 독성 물기와 독 표시 | 없음 | [ENEMY-001], [적 Day 1–10] · `ACT-EN-D5-01` |
| `EN-D6-01` 침수 견인자 | 드라운드 (`DROWNED`) | 삼지창 선과 견인 방향 | 없음 | [ENEMY-001], [적 Day 1–10] · `ACT-EN-D6-01` |
| `EN-D6-02` 공중 포착자 | 팬텀 (`PHANTOM`) | 급강하 경로와 착지 범위 | 없음 | [ENEMY-001], [적 Day 1–10] · `ACT-EN-D6-02` |
| `EN-D7-01` 철편 방어자 | 빈디케이터 (`VINDICATOR`) | 정면 방패와 측면 대응 방향 | 없음 | [ENEMY-001], [적 Day 1–10] · `ACT-EN-D7-01` |
| `EN-D7-02` 포자 조율자 | 마녀 (`WITCH`) | 약화 구체 궤적과 적중 | 없음 | [ENEMY-001], [적 Day 1–10] · `ACT-EN-D7-02` |
| `EN-D8-E01` 공명 추적 정예 | 엔더맨 (`ENDERMAN`) | 연격, 추적 돌진선, 공명 표식 | 없음 | [ENEMY-001], [적 Day 1–10] · `ACT-EN-D8-E01` |
| `EN-D9-E01` 균열 호위 정예 | 스트레이 (`STRAY`) | 냉각 사격, 세 줄 포화, 지원병 생성점 | 없음 | [ENEMY-001], [적 Day 1–10] · `ACT-EN-D9-E01` |

### Day 11–20 · 21종

| 콘텐츠 | 기본 외형 | 전조·표식 | 신규 제작 | 근거 |
| --- | --- | --- | --- | --- |
| `EN-D11-01` 쇠약 배회자 | 좀비 (`ZOMBIE`) | 쇠약 할퀴기와 약화 표시 | 없음 | [ENEMY-DATA-D20-001], [적 Day 11–20] · `ACT-EN-D11-01` |
| `EN-D11-02` 독침 사수 | 보그드 (`BOGGED`) | 독침 궤적과 독 표시 | 없음 | [ENEMY-DATA-D20-001], [적 Day 11–20] · `ACT-EN-D11-02` |
| `EN-D12-01` 잔불 포자체 | 블레이즈 (`BLAZE`) | 열핵 낙하점과 지면 화염 범위 | 없음 | [ENEMY-DATA-D20-001], [적 Day 11–20] · `ACT-EN-D12-01` |
| `EN-D12-02` 충격 갑피병 | 허스크 (`HUSK`) | 정면 갑피와 후면 약점 | **후보** · 정면 갑피·후면 균열 표시물을 전용 모델/텍스처로 쓸 경우 | [ENEMY-DATA-D20-001], [적 Day 11–20] · `ACT-EN-D12-02` |
| `EN-D13-01` 혈흔 추적자 | 동굴 거미 (`CAVE_SPIDER`) | 도약 착지와 열상 표시 | 없음 | [ENEMY-DATA-D20-001], [적 Day 11–20] · `ACT-EN-D13-01` |
| `EN-D13-02` 반응 조율자 | 마녀 (`WITCH`) | 분류 구체와 증폭되는 약화 상태 | 없음 | [ENEMY-DATA-D20-001], [적 Day 11–20] · `ACT-EN-D13-02` |
| `EN-D14-01` 붉은 처형자 | 빈디케이터 (`VINDICATOR`) | 구조자를 노리는 강타 전조 | 없음 | [ENEMY-DATA-D20-001], [적 Day 11–20] · `ACT-EN-D14-01` |
| `EN-D14-02` 구조 결박자 | 스트레이 (`STRAY`) | 결박 직선과 속박 표시 | 없음 | [ENEMY-DATA-D20-001], [적 Day 11–20] · `ACT-EN-D14-02` |
| `EN-D15-01` 공명 방벽체 | 피글린 브루트 (`PIGLIN_BRUTE`) | 방벽 전개와 물리·상태 방어 전환 | 없음 | [ENEMY-DATA-D20-001], [적 Day 11–20] · `ACT-EN-D15-01` |
| `EN-D15-02` 과부하 전령 | 기획 필리저 / 현재 `ZOMBIE` | 공명탄과 아군 증강 신호 | 없음 | [ENEMY-DATA-D20-001], [적 Day 11–20] · `ACT-EN-D15-02` |
| `EN-D16-01` 잠복 안개체 | 스니퍼 (`SNIFFER`) | 잠복 이동 경로, 출현점, 상태 구름 | 없음 | [ENEMY-DATA-D20-001], [적 Day 11–20] · `ACT-EN-D16-01` |
| `EN-D16-02` 열성 운반체 | 마그마 큐브 (`MAGMA_CUBE`) | 세 갈래 열성 지면선 | 없음 | [ENEMY-DATA-D20-001], [적 Day 11–20] · `ACT-EN-D16-02` |
| `EN-D17-01` 침묵 울음체 | 레비저 (`RAVAGER`), 크기·장비·입자 | 넓은 음파선과 침묵 표시 | **신규 · 선택 팩** · 레비저 기반 침묵 울음체 전용 모델. 텍스처 규격 미지정 | [ENEMY-DATA-D20-001], [적 Day 11–20] · `ACT-EN-D17-01` |
| `EN-D17-02` 무장 절단자 | 위더 스켈레톤 (`WITHER_SKELETON`) | 봉쇄 절단 전조와 무장 해제 표시 | 없음 | [ENEMY-DATA-D20-001], [적 Day 11–20] · `ACT-EN-D17-02` |
| `EN-D18-E01` 상태 봉합 정예 | 엔더맨 (`ENDERMAN`) | 플레이어 연결선, 복제 상태, 포자 이동 궤적 | **후보** · 벽·천장 이동에 별도 자세가 필요할 경우 Display 동작 | [ENEMY-DATA-D20-001], [적 Day 11–20] · `ACT-EN-D18-E01` |
| `EN-D18-E02` 침묵 군락 정예 | 에보커 (`EVOKER`) | 합창 원형 범위, 추종체 생성점, 군락 파열 | 없음 | [ENEMY-DATA-D20-001], [적 Day 11–20] · `ACT-EN-D18-E02` |
| `EN-D19-E01` 신경 호위 정예 | 레비저 (`RAVAGER`) | 호위 연결선, 정면 갑피, 구조자 돌진선 | **후보** · 갑피를 전용 부착물/텍스처로 쓸 경우 | [ENEMY-DATA-D20-001], [적 Day 11–20] · `ACT-EN-D19-E01` |
| `EN-D20-A01` 독성 접합편 | 슬라임 (`SLIME`) | 원형 독 분사 | 없음 | [ENEMY-DATA-D20-001], [적 Day 11–20] · `ACT-EN-D20-A01` |
| `EN-D20-A02` 열성 접합편 | 마그마 큐브 (`MAGMA_CUBE`) | 직선 화염파 | 없음 | [ENEMY-DATA-D20-001], [적 Day 11–20] · `ACT-EN-D20-A02` |
| `EN-D20-A03` 신경 접합편 | 엔더마이트 (`ENDERMITE`) | 직선 차단과 침묵 표시 | 없음 | [ENEMY-DATA-D20-001], [적 Day 11–20] · `ACT-EN-D20-A03` |
| `EN-D20-A04` 혈성 접합편 | 동굴 거미 (`CAVE_SPIDER`) | 도약 착지와 열상 표시 | 없음 | [ENEMY-DATA-D20-001], [적 Day 11–20] · `ACT-EN-D20-A04` |

### Day 21–50 · 20종

| 콘텐츠 | 기본 외형 | 전조·표식 | 신규 제작 | 근거 |
| --- | --- | --- | --- | --- |
| `EN-D21-01` 오염 운반자 | 허스크 (`HUSK`) | 오염 이동 경로와 체력 임계 폭발 | 없음 | [ENEMY-DATA-D50-001], [적 Day 21–50] · `ACT-EN-D21-01` |
| `EN-D22-01` 변이 모사체 | 엔더맨 (`ENDERMAN`) | 모사 변이 표시와 후퇴 베기 | 없음 | [ENEMY-DATA-D50-001], [적 Day 21–50] · `ACT-EN-D22-01` |
| `EN-D23-01` 정화 기생체 | 동굴 거미+Display (`CAVE_SPIDER`) | 정화기 연결, 흡수 채널, 기생 도약 | **후보** · 부착 표현에 쓸 Display 모델·텍스처 | [ENEMY-DATA-D50-001], [적 Day 21–50] · `ACT-EN-D23-01` |
| `EN-D24-01` 저장고 추적자 | 레비저 축소 (`RAVAGER`) | 운반자 표식과 공성 돌진 방향 | 없음 | [ENEMY-DATA-D50-001], [적 Day 21–50] · `ACT-EN-D24-01` |
| `EN-D27-01` 정화 방해자 | 에보커 (`EVOKER`) | 시설을 향하는 정화 방해 채널 | 없음 | [ENEMY-DATA-D50-001], [적 Day 21–50] · `ACT-EN-D27-01` |
| `EN-D28-E01` 변이 지도 정예 | 피글린 브루트+Display (`PIGLIN_BRUTE`) | 서로 다른 두 변이 축 표시 | **후보** · 변이 축 Display 모델·텍스처 또는 아이콘 | [ENEMY-DATA-D50-001], [적 Day 21–50] · `ACT-EN-D28-E01` |
| `EN-D31-01` 중장 채널러 | 아이언 골렘 축소 (`IRON_GOLEM`) | 중장 예고와 후면 약점 | 없음 | [ENEMY-DATA-D50-001], [적 Day 21–50] · `ACT-EN-D31-01` |
| `EN-D33-01` 시설 천공자 | 레비저+철퇴 Display (`RAVAGER`) | 바닐라 철퇴 표시물과 시설 천공 채널 | 없음 | [ENEMY-DATA-D50-001], [적 Day 21–50] · `ACT-EN-D33-01` |
| `EN-D34-01` 패링 학습체 | 빈디케이터 (`VINDICATOR`) | 패링 반복에 따른 적응 표시 | 없음 | [ENEMY-DATA-D50-001], [적 Day 21–50] · `ACT-EN-D34-01` |
| `EN-D37-01` 브레이크 봉합자 | 마녀+공진 Display (`WITCH`) | 브레이크 봉합 대상과 연결 채널 | **후보** · 공진 Display 모델·텍스처 | [ENEMY-DATA-D50-001], [적 Day 21–50] · `ACT-EN-D37-01` |
| `EN-D38-E01` 위상 장갑 정예 | 셜커+이동 코어 (`SHULKER`) | 페이즈 전환과 전·후면 위상 장갑 | **후보** · 위상 장갑 모델·개폐 표현 | [ENEMY-DATA-D50-001], [적 Day 21–50] · `ACT-EN-D38-E01` |
| `EN-D41-01` 복합 전령 | 에보커 (`EVOKER`) | 대상 아군과 공개 증강 ID | 없음 | [ENEMY-DATA-D50-001], [적 Day 21–50] · `ACT-EN-D41-01` |
| `EN-D44-01` 분할 침입체 | 호글린 (`HOGLIN`) | 시설·플레이어 대상 전환 표시 | 없음 | [ENEMY-DATA-D50-001], [적 Day 21–50] · `ACT-EN-D44-01` |
| `EN-D46-E01` 잔향 추적 정예 | 레비저+다중 Display (`RAVAGER`) | 지난 보스 패턴의 축약 전조 | **후보** · 복수 잔향 Display 모델·텍스처 | [ENEMY-DATA-D50-001], [적 Day 21–50] · `ACT-EN-D46-E01` |
| `EN-D47-01` 이동 방해자 | 스트레이 (`STRAY`) | 중계선과 정지 대상 표시 | 없음 | [ENEMY-DATA-D50-001], [적 Day 21–50] · `ACT-EN-D47-01` |
| `EN-D49-E01` 붕괴 문지기 | 아이언 골렘 (`IRON_GOLEM`) + Display | 상태·오염·브레이크 중 공개된 두 축 | **후보** · 문지기 Display 모델·텍스처 | [ENEMY-DATA-D50-001], [적 Day 21–50] · `ACT-EN-D49-E01` |
| `EN-F50-A01` 교정 침입체 | 실버피시+Display (`SILVERFISH`) | 보정 말뚝 채널과 중단 대상 | **후보** · 교정 침입체 Display 모델·텍스처 | [ENEMY-DATA-D50-001], [적 Day 21–50] · `ACT-EN-F50-A01` |
| `EN-F50-A02` 출력 방해자 | 마녀 (`WITCH`) | 시설 출력 저해 대상 | 없음 | [ENEMY-DATA-D50-001], [적 Day 21–50] · `ACT-EN-F50-A02` |
| `EN-F50-A03` 잔향 파편 | 알레이 (`ALLAY`) + Display | 공개 패턴을 줄인 잔향 투사체 | **후보** · 잔향 파편 Display 모델·텍스처 | [ENEMY-DATA-D50-001], [적 Day 21–50] · `ACT-EN-F50-A03` |
| `EN-F50-A04` 공성 결절 | 마그마 큐브 (`MAGMA_CUBE`) | 임시 정지 시설 표식 | 없음 | [ENEMY-DATA-D50-001], [적 Day 21–50] · `ACT-EN-F50-A04` |

## 보스 4종

기획의 이동 코어와 충돌·표현용 외곽은 서로 다른 엔티티일 수 있다. 현재 코드는 [PrototypeBossService]에서 r2.1 기본 타입으로 보스를 생성한다. Day 10에는 개별 패턴 분기가 있다. Day 20·30·40은 공통 범위 경로를 사용하므로 상세 전조·전용 오브젝트·외피는 아래 기획 근거로 확인한다.

| 콘텐츠 | 기획 표현 | r2.1 데이터·현재 코드 | 신규 제작 | 근거 |
| --- | --- | --- | --- | --- |
| `BOSS-D10` 공명 추적체 | 레비저와 Display. 적응 외형 파편, 계열 아이콘과 HUD, 돌진선·붕괴 고리·안전 사분면 | 레비저 이름표·보스바와 입자 패턴. 과부하 핵은 작은 슬라임, 잔향 소환체는 좀비 | **후보** · 계열별 외형 파편 모델·텍스처와 아이콘. 기존 블록 및 문자로 구성 가능 | [BOSS-D10], [Day 10 보스 데이터], [PrototypeBossService] |
| `BOSS-D20` 신경 접합체 | 페이즈 상세는 레비저와 Item/Block Display 접합 외피. 독·열·혈성·신경 전조, 가시 자세, 접합핵 노출과 네 사분면 | r2.1과 등록 원장은 아이언 골렘과 Display를 적는다. 생성 코드는 아이언 골렘과 이름표·보스바, 패턴은 공통 범위 경로 | **후보** · 신경·접합 외피 모델/텍스처와 가시 전개·봉합 동작. FULL/REDUCED는 공통 Story 행 참조 | [BOSS-D20], [Day 20 보스 데이터], [PrototypeBossService] |
| `BOSS-D30` 오염 섭식핵 | 레비저 이동 코어에 비충돌 슬라임과 Display 외피. 발동 변이 축·정화 취약·분리핵·균열·안전 구역 표시 | r2.1은 마그마 큐브와 Display를 적는다. 생성 코드는 마그마 큐브와 이름표·보스바, 패턴은 공통 범위 경로 | **후보** · 섭식 외피·균열 외관 모델/텍스처와 변이 상태 전환. 기존 블록/입자로 구성 가능 | [BOSS-D30], [BOSS-DATA-001], [Day 30 보스 데이터], [PrototypeBossService] |
| `BOSS-D40` 공진 파괴자 | 아이언 골렘 이동 코어와 레비저 충돌 외곽, Display 장갑. 보호핵 연결·감옥·장갑/물리·상태 축·교대 안전선 | r2.1은 레비저와 Display를 적는다. 생성 코드는 레비저와 이름표·보스바, 패턴은 공통 범위 경로 | **후보** · 장갑·균열 표시물 모델/텍스처와 장갑 전환. 기존 블록/입자로 구성 가능 | [BOSS-D40], [BOSS-DATA-001], [Day 40 보스 데이터], [PrototypeBossService] |

## 보조·표현 엔티티 35종

`Interaction`은 상호작용 판정에 쓰인다. 플레이어에게 보이는 부분은 Item/Block/Text Display, 모체 몹 또는 파티클이다. 아래 기본 표현은 현재 소재를 코드에서 확인한 행과 기획에서 지정한 행을 함께 담는다. 템플릿 등록과 개별 표현의 구현 여부는 각 행의 근거에서 확인한다. 노드의 바닐라 블록·아이템과 채집 장면은 세계·시설 목록에 있다. [ENTITY-LIST-001] §4·8, [보조 엔티티 데이터]

| 콘텐츠 | 바닐라 표현 · r2.1 앵커 | 신규 제작 | 근거 |
| --- | --- | --- | --- |
| `ENT-PROJ-PLAYER-BOW` 활 화살 | 화살 모델과 비행 궤적 · `ARROW` | 없음 | [ENTITY-LIST-001] |
| `ENT-PROJ-PLAYER-CROSSBOW` 석궁 화살 | 화살 모델과 비행 궤적 · `ARROW` | 없음 | [ENTITY-LIST-001] |
| `ENT-PROJ-PLAYER-STAFF` 지팡이 투사체 | 눈덩이와 Display 투사체 · `SNOWBALL` | **후보** · 별도 탄체 모델을 채택할 경우 | [ENTITY-LIST-001] |
| `ENT-PROJ-PLAYER-TRIDENT` 삼지창 투사체 | 삼지창 Display와 회수 표현 · `TRIDENT` | 없음 | [ENTITY-LIST-001], [CombatService] |
| `ENT-PROJ-PLAYER-RESCUE-FLARE` 구조 신호탄 | 폭죽 비행과 착탄 · `FIREWORK_ROCKET` | 없음 | [ENTITY-LIST-001] |
| `ENT-DEPLOY-EMERGENCY-COVER` 비상 엄폐물 | Block Display와 파괴/소멸 · `BLOCK_DISPLAY` | **후보** · 엄폐물 전용 외관을 채택할 경우 모델·텍스처 | [ENTITY-LIST-001] |
| `ENT-UI-DAMAGE-NUMBER` 피해 숫자 | Text Display 기본 글꼴, 기획상 피해·보호막·치명타·브레이크 구분. 현재는 합산 일반 피해를 붉은 숫자와 타수로 표시해 위로 이동 후 제거 · `TEXT_DISPLAY` | 없음 | [ENTITY-LIST-001] §7, [DamageNumberService] |
| `ENT-D18-SILENT-FOLLOWER` 침묵 추종체 | 실버피시처럼 보이는 Display. r2.1 앵커는 `INTERACTION`, 합창 시각화의 비충돌 개체 · `INTERACTION` | **후보** · 실버피시를 대체하는 전용 실루엣을 채택할 경우 | [ENTITY-LIST-001] §4·9, [ENEMY-ACTION-LIST-001] `ED20-SILENT-FOLLOWER` |
| `ENT-NODE-BASIC` 기본 자원 노드 | Interaction + Block Display · `BLOCK_DISPLAY` | 없음 | [ENTITY-LIST-001] §4·8 |
| `ENT-NODE-INDUSTRIAL` 산업 자원 노드 | Interaction + Block Display · `BLOCK_DISPLAY` | 없음 | [ENTITY-LIST-001] §4·8 |
| `ENT-NODE-MEDICAL` 의료 자원 노드 | Interaction + Item Display · `INTERACTION` | 없음 | [ENTITY-LIST-001] §4·8 |
| `ENT-NODE-CORRUPTED` 오염 자원 노드 | Interaction + Block Display, 정화 전후 표식 · `BLOCK_DISPLAY` | 없음 | [ENTITY-LIST-001] §4·8 |
| `ENT-NODE-RIFT` 균열 자원 노드 | Interaction + Block Display, 안정화 지점 · `BLOCK_DISPLAY` | 없음 | [ENTITY-LIST-001] §4·8 |
| `ENT-NODE-RECONSTRUCTION` 재건 자원 노드 | Interaction + Item Display · `INTERACTION` | 없음 | [ENTITY-LIST-001] §4·8 |
| `ENT-B10-ECHO` 공명 잔향 | 좀비/스켈레톤 + Display. 현재 소환 코드는 좀비와 이름표 · `ZOMBIE` | **후보** · 잔향 외피를 추가하는 경우 | [ENTITY-LIST-001], [BOSS-D10], [PrototypeBossService] |
| `ENT-B10-CORE` 과부하 공명핵 | Interaction + Block Display. 현재 코드는 작은 슬라임, 이름표, `END_ROD` 입자 · `BLOCK_DISPLAY` | **후보** · 보스 핵 전용 모델·텍스처를 채택할 경우 | [ENTITY-LIST-001], [BOSS-D10] `B10-CORE_OVERLOAD`, [PrototypeBossService] |
| `ENT-B10-SHARD` 공명 파편 | 눈덩이 + Display와 파편 사선 · `SNOWBALL` | **후보** · 전용 파편 모델을 채택할 경우 | [ENTITY-LIST-001], [BOSS-D10] `B10-SHARD_VOLLEY` |
| `ENT-B10-SIPHON-LINK` 흡수 연결 전조 | Text Display와 입자 연결선 · `TEXT_DISPLAY` | 없음 | [ENTITY-LIST-001], [BOSS-D10] `B10-ANCHOR_SIPHON` |
| `ENT-B20-LINK-CORE` 신경 연결핵 | Interaction + Block Display, 연결 대상·단절 표시 · `BLOCK_DISPLAY` | **후보** · 보스 핵 전용 모델·텍스처를 채택할 경우 | [ENTITY-LIST-001], [BOSS-D20] |
| `ENT-B20-UNSPLICE-CORE` 접합 해제 핵 | Interaction + Block Display, 노출된 접합핵 세 개 · `BLOCK_DISPLAY` | **후보** · 접합핵 전용 모델·텍스처를 채택할 경우 | [ENTITY-LIST-001], [BOSS-D20] `B20-CORE_UNSPLICE` |
| `ENT-B20-GRAFT-SPAWN` 접합편 생성 전조 | Interaction + 입자 생성점 · `INTERACTION` | 없음 | [ENTITY-LIST-001], [BOSS-D20] `B20-GRAFT_CULTURE` |
| `ENT-B20-STATUS-AREA` 신경 상태 지대 | Area Effect Cloud + Display · `AREA_EFFECT_CLOUD` | 없음 | [ENTITY-LIST-001], [BOSS-D20] |
| `ENT-B30-RIFT-SPORE` 균열 포자체 | 슬라임 + Display, 포자 생성점과 처치 대상 · `SLIME` | **후보** · 포자 외피를 추가하는 경우 | [ENTITY-LIST-001], [BOSS-DATA-001] `B30-RIFT_SPORE` |
| `ENT-B30-CORRUPTION-POOL` 오염 웅덩이 | Area Effect Cloud + Display, 오염 범위 · `AREA_EFFECT_CLOUD` | 없음 | [ENTITY-LIST-001], [BOSS-D30] |
| `ENT-B30-SEPARATION-CORE` 분리 핵 | Interaction + Block Display, 노출된 분리핵 세 개 · `BLOCK_DISPLAY` | **후보** · 분리핵 전용 모델·텍스처를 채택할 경우 | [ENTITY-LIST-001], [BOSS-DATA-001] `B30-CORE_SEPARATION` |
| `ENT-B30-RIFT-NODE` 전투 균열 노드 | Interaction + Block Display, 안정화 표식 · `BLOCK_DISPLAY` | 없음 | [ENTITY-LIST-001], [BOSS-DATA-001] `B30-TRIPLE_RIFT` |
| `ENT-B40-GUARD-CORE` 공진 보호핵 | Interaction + Block Display, 보호핵과 연결선 · `BLOCK_DISPLAY` | **후보** · 보호핵 전용 모델·텍스처를 채택할 경우 | [ENTITY-LIST-001], [BOSS-D40] `B40-GUARD_CORE` |
| `ENT-B40-PRISON-CORE` 공진 감옥핵 | Interaction + Block Display, 감옥 해제 대상 · `BLOCK_DISPLAY` | **후보** · 감옥핵 전용 모델·텍스처를 채택할 경우 | [ENTITY-LIST-001], [BOSS-D40] `B40-RESONANCE_PRISON` |
| `ENT-B40-RESONANCE-SHARD` 공진 파편 | 셜커 탄을 대체할 Display, 파편 사선 · `SHULKER_BULLET` | **후보** · 전용 파편 모델을 채택할 경우 | [ENTITY-LIST-001], [BOSS-D40] `B40-SHARD_FIRE` |
| `ENT-B40-FRACTURE-FIELD` 균열 지대 | Area Effect Cloud + Block Display · `BLOCK_DISPLAY` | 없음 | [ENTITY-LIST-001], [BOSS-DATA-001] |
| `ENT-F50-COLLAPSE-CORE` 세계 붕괴 핵 | 등록 원장과 r2.1 보조 데이터는 아이언 골렘 + Display. Final 상세는 레비저 이동 코어 + 다중 Display 외피. 현재 생성 코드는 레비저·이름표·보스바·입자 · `IRON_GOLEM` | **후보** · 다중 외피 모델/텍스처와 페이즈 전환 동작. 기존 블록/입자로도 표현 가능 | [ENTITY-LIST-001], [FINAL-DATA-001] `FINAL-BOSS-WORLD-COLLAPSE-CORE`, [FinalService] |
| `ENT-F50-SYNAPSE-CORE` 시냅스 핵 | Interaction + Block Display. 현재 코드의 해당 패턴은 `EN-F50-A03` 소환으로 축약 · `BLOCK_DISPLAY` | **후보** · 시냅스 핵 전용 모델·텍스처를 채택할 경우 | [ENTITY-LIST-001], [FINAL-DATA-001] `F50-SYNAPSE_CORE`, [FinalService] |
| `ENT-F50-THREE-CORE` 붕괴 3핵 | Interaction + Block Display. 현재 코드의 해당 패턴은 `EN-F50-A03` 세 체 소환으로 축약 · `BLOCK_DISPLAY` | **후보** · 3핵 전용 모델·텍스처를 채택할 경우 | [ENTITY-LIST-001], [FINAL-DATA-001] `F50-THREE_CORES`, [FinalService] |
| `ENT-F50-JAMMER-LINK` Final 방해 연결 | Interaction + Text Display, 연결 차단 대상 · `TEXT_DISPLAY` | 없음 | [ENTITY-LIST-001], [FINAL-DATA-001] `F50-FACILITY_JAM` |
| `ENT-F50-OUTPUT-RING` Final 출력 고리 | Block Display + 입자, 고리 경계 및 안전 위치 · `BLOCK_DISPLAY` | 없음 | [ENTITY-LIST-001], [FINAL-DATA-001] |

## 오염 변이 36종

변이는 적의 외형과 전조에 겹쳐 쓰는 시각 상태다. 표의 변이 ID는 [CORR-LIST-001] §§4–10을 따른다. 장비·블록, 입자, 이름표·HUD 중 둘 이상의 판독 채널을 사용한다. 현재 코드는 Day 8·9의 적응 갑피와 측면 질주를 고르고 이름표에 변이 ID를 표시한다. 적응 갑피는 `ASH` 입자, 측면 질주는 옆 이동과 `CLOUD` 입자를 사용한다. [CombatService], [EnemyVariantPolicy]

| 변이 | 해금 | 기획의 시각 단서 | 신규 제작 | 근거 |
| --- | --- | --- | --- | --- |
| `MUT_CARAPACE` 적응 갑피 | Day 8 | 회색 파편이 해당 계열 색으로 변함 | **후보** · 적응 갑피와 계열별 파편 부착물 | [CORR-LIST-001] |
| `MUT_SKITTER` 측면 질주 | Day 8 | 발밑 흰 화살표 | 없음 | [CORR-LIST-001] |
| `MUT_BURROW` 잠복 | Day 16 | 흙 파티클 경로와 굴착음 | 없음 | [CORR-LIST-001] |
| `MUT_PHASE_STEP` 균열 걸음 | Day 22 | 보라 잔상과 도착 지점 링 | 없음 | [CORR-LIST-001] |
| `MUT_CLING` 벽붙이 | Day 18 | 이동 경로에 포자 입자 | 없음 | [CORR-LIST-001] |
| `MUT_SPLIT_BODY` 분열체 | Day 25 | 갈라지는 소리와 균열 | **후보** · 작은 분열체의 별도 모델과 분열 보간 | [CORR-LIST-001] |
| `MUT_TOXIC_SAC` 독성 주머니 | Day 11 | 초록 방울과 숨소리 | 없음 | [CORR-LIST-001] |
| `MUT_EMBER_GLAND` 열핵 | Day 12 | 몸체의 불꽃 맥동 횟수 | 없음 | [CORR-LIST-001] |
| `MUT_HEMORRHAGE_CLAW` 열상 발톱 | Day 14 | 붉은 손 궤적 | 없음 | [CORR-LIST-001] |
| `MUT_SILENCE_CRY` 침묵 포효 | Day 18 | 입 주변 보라 고리와 상승음 | 없음 | [CORR-LIST-001] |
| `MUT_EXHAUST_MAW` 탈진 흡수 | Day 23 | 청록 원뿔과 흡입음 | 없음 | [CORR-LIST-001] |
| `MUT_CORRUPT_MARK` 오염 표식 | Day 27 | 머리 위 균열 아이콘과 개인 경고음 | **후보** · 균열 모양 글리프 또는 머리 위 Display | [CORR-LIST-001] |
| `MUT_DISARM_TENDRIL` 무장 봉쇄 촉수 | Day 32 | 손 높이의 검은 선 전조 | 없음 | [CORR-LIST-001] |
| `MUT_BREAK_SHELL` 충격 외피 | Day 12 | 앞쪽 껍질과 뒤쪽 균열 | **후보** · 정면 껍질과 후면 균열 부착물 | [CORR-LIST-001] |
| `MUT_PARRY_SPINE` 반격 가시 | Day 20 | 가시 전개와 금속음 | **후보** · 가시 부착물과 전개 동작 | [CORR-LIST-001] |
| `MUT_REACTIVE_HIDE` 반응성 표피 | Day 28 | 피부 경화 후 파열 | **후보** · 경화·파열 상태 표피 모델/텍스처 | [CORR-LIST-001] |
| `MUT_BREAK_REVERSAL` 붕괴 역류 | Day 33 | 보라 게이지 번쩍임과 지면 링 | 없음 | [CORR-LIST-001] |
| `MUT_SHIELD_NODE` 공생 보호핵 | Day 37 | 연결선과 보호막 아이콘 | **후보** · 보호핵·보호막 글리프 | [CORR-LIST-001] |
| `MUT_UNSTABLE_GROGGY` 불안정 그로기 | Day 40 | 그로기 중 바깥으로 퍼지는 링 | 없음 | [CORR-LIST-001] |
| `MUT_MENDING_FOG` 재생 안개 | Day 21 | 흰 안개 연결 | 없음 | [CORR-LIST-001] |
| `MUT_HEAL_BLIGHT` 회복 침식 | Day 24 | 검은 십자가와 낮은 맥박음 | 없음 | [CORR-LIST-001] |
| `MUT_AP_STATIC` 활동 정전기 | Day 29 | 청록 번개와 AP 경고 | 없음 | [CORR-LIST-001] |
| `MUT_MIST` 시야 균사 | Day 26 | 회색 포자 | 없음 | [CORR-LIST-001] |
| `MUT_PACK_LINK` 군체 연결 | Day 31 | 개체 사이 붉은 선 | 없음 | [CORR-LIST-001] |
| `MUT_RESCUE_HUNTER` 구조 사냥꾼 | Day 38 | 빈사자와 적 사이 표식선 | 없음 | [CORR-LIST-001] |
| `MUT_VOLATILE_CORPSE` 불안정 사체 | Day 15 | 팽창과 빠른 경고음 | 없음 | [CORR-LIST-001] |
| `MUT_RESIDUE_FIELD` 잔류 포자 | Day 19 | 녹색 원형 입자 | 없음 | [CORR-LIST-001] |
| `MUT_LARVAL_RELEASE` 유충 방출 | Day 26 | 몸체 내부 움직임 | **후보** · 전용 유충 모델·텍스처와 방출 동작 | [CORR-LIST-001] |
| `MUT_DEATH_SIGNAL` 죽음 신호 | Day 34 | 붉은 음파 | 없음 | [CORR-LIST-001] |
| `MUT_PURIFY_BURST` 정화 반응 | Day 36 | 백색 균열과 발사선 | 없음 | [CORR-LIST-001] |
| `MUT_RIFT_BOUND` 균열 결속 | Day 22 | 적과 균열 연결선 | 없음 | [CORR-LIST-001] |
| `MUT_PURIFIER_JAMMER` 정화 방해파 | Day 27 | 시설로 향하는 검은 선 | 없음 | [CORR-LIST-001] |
| `MUT_FACILITY_CORRODER` 시설 부식자 | Day 30 | 시설 위 경고 아이콘과 굴착음 | 없음 | [CORR-LIST-001] |
| `MUT_RESOURCE_LEECH` 자원 흡착체 | Day 35 | 노드와 연결되는 보라 선 | 없음 | [CORR-LIST-001] |
| `MUT_SIGNAL_SCRAMBLER` 신호 교란자 | Day 43 | 전파 파티클과 HUD 잡음 | 없음 | [CORR-LIST-001] |
| `MUT_COLLAPSE_ANCHOR` 붕괴 닻 | Day 46 | 하늘로 솟는 굵은 입자 기둥 | 없음 | [CORR-LIST-001] |

## 캐릭터 동작·시각 상태

| 사용처 | 바닐라 표현 | 신규 제작 | 근거 |
| --- | --- | --- | --- |
| 일반 플레이어·적 이동과 기본 공격 | 기존 플레이어/몹 모델과 스킨의 이동·공격 자세, 무기·방어구 렌더링 | 없음. 커스텀 무기 모델은 아이템·장비 목록 참조 | [CORE-001], [ENEMY-001] |
| 피격·가드·패링·브레이크 | 바닐라 피격 애니메이션, 적색 효과와 입자, 색·문자·게이지로 전투 상태 표시 | 없음 | [CORE-001], [ENTITY-LIST-001] §7, [DamageNumberService] |
| 빈사 전환·이동·도움 요청 | 기존 플레이어 스킨, 이동속도 감소, 머리 위 표식과 구조 방향, 빈사 체력·부상 스택 표시 | **후보** · 선택형 기어가기/빈사 전환용 Display 자세와 보간 또는 팩 표현 | [DEATH-001] 빈사 이동·UI, [CombatService] |
| 구조 진행·복귀 | 구조 대상/구조자 표시, 진행도와 남은 시간, 복귀 상태 메시지 | 없음 | [DEATH-001] 구조 진행과 UI, [CombatService] |
| 완전 사망·유품·관전 | 바닐라 관전 모드, 소지품 외형을 쓰는 유품 보관함, 꺼진 신호와 손상 장비 | 없음. 사망 흔적의 선택형 정밀 표현은 아래 Story 행에 포함 | [DEATH-001] 완전 사망·관전·유품, [STORY-001] §2 |
| Story의 접합·재구성·사망 흔적·보스 손상 | `FULL`은 붉은 가죽 장비·레드스톤·스컬크·늘어진 뿌리·Display·입자 조합. `REDUCED`는 균열/회로, 비인간 실루엣과 손상 장비로 표시 | **신규 · 선택 팩** · 조직·상처의 정밀 외형. 접합 외피·오염 조직·짧은 사망 흔적·보스 파열을 위한 텍스처/Display 외피 후보. 개별 파일과 크기는 미지정 | [STORY-001] §2·15, [BOSS-D20] |
| Story 기록 인물 | 텍스트, 장비 거치대, Display 실루엣으로 인물 식별 | 없음 | [STORY-001] §15 |
| 훈련과 솔로 테스트 표적 | 중단 훈련 표적은 등록 적을 재사용. 가상 파티원은 Armor Stand에 이름표를 붙이고 빈사 상태에서 발광 | 없음 | [TEST-LAB-001], [CombatService], [VirtualPartyService] |

## 대조 결과

| 대조 대상 | 기획 ID | r2.1 데이터 ID | 이 문서의 행 |
| --- | ---: | ---: | ---: |
| 적 | 53 | 53 | 53 |
| 보스 | 4 | 4 | 4 |
| 보조·표현 엔티티 | 35 | 35 | 35 |
| 합계 | 92 | 92 | 92 |

등록 엔티티 ID의 누락과 중복은 0건이다. 옛 r2 감사의 보조 엔티티 34개에 더해 `ENT-D18-SILENT-FOLLOWER`가 r2.1에 들어 있다. `ENT-F50-COLLAPSE-CORE`는 보조 35행에 한 번 집계하며, `FINAL-BOSS-WORLD-COLLAPSE-CORE`는 같은 장면의 Final 실행 레코드다. 적·보스 액션 데이터는 57개 묶음 117개 행동을 확인했다. 오염 변이 상태 36행과 캐릭터 동작 표는 엔티티 합계와 별도로 적었다. [ENTITY-LIST-001], [보조 엔티티 데이터], [액션 데이터], [Final 데이터]

[ENTITY-LIST-001]: <../06 사건과 적/ENTITY-LIST Season 1 엔티티 목록 기획서.md>
[ENEMY-001]: <../06 사건과 적/ENEMY 적 역할 및 템플릿 기획서.md>
[ENEMY-DATA-D20-001]: <../06 사건과 적/ENEMY-DATA Day 11-20 적 목록 기획서.md>
[ENEMY-DATA-D50-001]: <../06 사건과 적/ENEMY-DATA Day 21-50 적 실행 데이터 기획서.md>
[ENEMY-ACTION-LIST-001]: <../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>
[BOSS-D10]: <../07 보스/BOSS Day 10 공명 추적체 기획서.md>
[BOSS-D20]: <../07 보스/BOSS Day 20 신경 접합체 기획서.md>
[BOSS-D30]: <../07 보스/BOSS Day 30 오염 섭식핵 기획서.md>
[BOSS-D40]: <../07 보스/BOSS Day 40 공진 파괴자 기획서.md>
[BOSS-DATA-001]: <../07 보스/BOSS-DATA Day 30·40 보스 실행 데이터 기획서.md>
[FINAL-DATA-001]: <../01 회차와 진행/FINAL-DATA Day 50+ 최종 목표 실행 데이터 기획서.md>
[STORY-001]: <../08 스토리/STORY 실제 콘텐츠 기획서.md>
[DEATH-001]: <../02 플레이어 성장/DEATH 사망 시스템 상세 기획서.md>
[CORE-001]: <../03 전투/CORE 독자 전투 시스템 상세 기획서.md>
[CORR-LIST-001]: <../05 세계와 생존/CORR-LIST 오염 변이 목록 기획서.md>
[TEST-LAB-001]: <../10 기술과 운영/TEST-LAB 솔로 테스트·튜닝 시스템 상세 기획서.md>
[DATA-REVISION-002]: <../10 기술과 운영/DATA-REVISION-002 Season 1 전체 콘텐츠 번들 계약.md>
[적 Day 1–10]: <../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/enemies/day01-10.json>
[적 Day 11–20]: <../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/enemies/day11-20.json>
[적 Day 21–50]: <../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/enemies/day21-50.json>
[보조 엔티티 데이터]: <../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/entities/support-entities.json>
[액션 데이터]: <../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/skills/entity-actions.json>
[Final 데이터]: <../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/final/day50-reconstruction-signal.json>
[Day 10 보스 데이터]: <../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/bosses/day10.json>
[Day 20 보스 데이터]: <../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/bosses/day20.json>
[Day 30 보스 데이터]: <../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/bosses/day30.json>
[Day 40 보스 데이터]: <../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/bosses/day40.json>
[CombatService]: <../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/combat/CombatService.java>
[DamageNumberService]: <../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/combat/DamageNumberService.java>
[PrototypeBossService]: <../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/boss/PrototypeBossService.java>
[FinalService]: <../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/finale/FinalService.java>
[VirtualPartyService]: <../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/testlab/VirtualPartyService.java>
[ContentBundleService]: <../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/content/ContentBundleService.java>
[EnemyVariantPolicy]: <../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/combat/EnemyVariantPolicy.java>
