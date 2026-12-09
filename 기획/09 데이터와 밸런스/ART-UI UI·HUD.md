# WildSurvival S1 UI·HUD 아트 리소스

화면 이름과 아이콘 소재를 기획서와 플러그인에서 대조했다. 기획에만 나온 표시는 해당 문서를 근거로 삼았다. 화면마다 새 배경이나 폰트가 필요하다는 사양은 없다. `신규 · 선택 팩`은 팩 계약에 용도가 정해진 아이콘 범위다. [목록으로](<ART-INDEX Season 1 아트 리소스 목록.md>) · [UX-001][ux] · [리소스 팩 계약 §10][pack]

## 화면

| 화면·콘텐츠 | 바닐라 아이콘·기본 표시 | 신규 제작 | 근거 |
| --- | --- | --- | --- |
| `UI-RUN-CREATE` 회차 생성·로비 | 책, 플레이어 머리, 라임/회색 염료, 화살, 제작대, 방벽. 참가자와 시작 조건은 이름·로어 | 없음 | [UX §2][ux] · [PlayerMenuService][menu] |
| 난이도·STANDARD/CHAOS 동의·고정 멤버 | 인벤토리 상태 타일과 이름·로어. 인원, 동의, 공개/비공개 예산 상태 | 없음 | [UX §2][ux] · [진행][game] |
| `UI-CHARACTER` 플레이어 메뉴 | 플레이어 머리, 제작대, 지식의 책, 네더의 별, 철 흉갑, 블레이즈 가루, 자수정 조각, 통, 비교기, 책, 망원경, 글이 쓰인 책, 신호기, 독서대 | 없음 | [PlayerMenuService][menu] |
| 스탯 투자·확정 | 네더의 별, 빨강·하늘색 염료, 철 검, 방패, 발광 화살, 깃털, 설탕, 경험치 병, 라임 염료 | 없음 | [PlayerStatService][stats] |
| `UI-EQUIPMENT` 장착·세트·비교 | 장비 소재 아이콘, 빈 슬롯의 방패·철 방어구·자수정 조각, 권투와 W/C/Q 바인딩은 문자와 로어 | 보조무기·장신구 GUI 아이콘 `신규 · 선택 팩` `21100~21199` | [UX §6][ux] · [EquipmentService][equip] · [아이템·장비](<ART-ITEMS 아이템·장비.md>) |
| W1~W3·C1~C4 스킬 로드아웃 | 철 검, 네더의 별, 블레이즈 가루, 책, 빈 슬롯 방벽. 기본 공격은 슬롯 0 고정 안내 | 없음 | [UX §2.1][ux] · [SkillLoadoutService][skills] |
| Q1~Q4 소모품 바인딩 | 해당 아이템 아이콘·수량·부족/취소 로어. 실제 핫바와 오프핸드는 바닐라 아이템 표시 | 해당 소모품 외형을 공유 | [UX §2.1·§16][ux] · [EquipmentService][equip] · [아이템·장비](<ART-ITEMS 아이템·장비.md>) |
| `UI-AUGMENT-PERSONAL` 개인 증강 | 등급별 철 조각·금괴·자수정 조각과 이름·로어. 후보 3칸, 보유·잠금·충돌·교체 표시 | 없음 | [UX §2·§7][ux] · [GrowthService][growth] |
| `UI-AUGMENT-PARTY` 파티 증강·투표·보유 | 자수정 조각, 미보유 방벽, 투표·유예·기여·보스 마일스톤 글자 | 없음 | [UX §2·§7][ux] · [GrowthService][growth] · [파티 증강][party] |
| Craft 해금·3×3 제작·조합법 상세 | 제작대, 원목, 재료·출력의 소재 아이콘, 회색 유리 테두리. 잠금, 결과, 해금 비용, 작업대, 수량은 로어 | 재료·출력 외형을 공유 | [UX §6.3][ux] · [EconomyService][econ] |
| 원자재 등록·개인 원장 팔레트 | 실제 바닐라 소재 견본, 버튼 수량과 원장 잔량. 고정 버튼 소재는 아이템 목록 | 없음 | [EconomyService][econ] · [아이템·장비](<ART-ITEMS 아이템·장비.md>) |
| 아이템 도감 | 알려진 항목은 소재·이름·출처·조합법·사용처, 미발견은 검은색 염료와 `???` | 아이템 아이콘을 공유 | [UX §6.3][ux] · [ItemCodexService][codex] |
| `UI-DISCOVERY` 발견 기록 | 바닐라 소재와 이름·등급·상태·단서. 상태 관측은 별도 인벤토리 | 없음 | [UX §2][ux] · [DiscoveryService][discovery] · [StatusDiscoveryService][observation] |
| `UI-RESEARCH` 연구·도감·관측 기록 | 종이, 책과 깃펜, 시계, 레드스톤 횃불, 라임 염료. 잠금·입력·가설·실행·완료 상태를 이름과 로어로 표시 | 연구 GUI 아이콘 `신규 · 선택 팩` `21200~21299` | [UX §2][ux] · [ResearchService][research] · [팩 계약 §10][pack] |
| 변이 표본 분석·휴대 분석 도구 | 인벤토리에 표본·분석 대상·관측 문구. 상태 관측 화면과 현장 단서 연결 | 연구 GUI 아이콘 범위 공유 | [EarlyPurificationTrials][purify] · [FacilityService][facility] |
| `UI-FACILITY` 설비 상태·입력·작업·출력·개조 | 시설 소재, 시계, 레드스톤 횃불, 입출력 아이템. 전력·연료·오염·손상·연결 상태는 이름·로어 | 시설 GUI 아이콘 `신규 · 선택 팩` `21200~21299` | [UX §2][ux] · [FacilityService][facility] · [팩 계약 §10][pack] |
| 공용 자원 원장·임시 보관함·공용 물류 | 통 타일, 품목 아이콘, 등록 수량, 잠금·입출고 로어 | 없음 | [UX §6.3][ux] · [PlayerMenuService][menu] · [FacilityService][facility] |
| `UI-DAY-VOTE` Day·스킵·중단 투표 | 남은 시간·현재 압박·예산과 접근 상태 타일, 클릭 가능한 채팅, 투표·계속 조건 글자 | 없음 | [UX §2·§9][ux] · [Day 진행][day] |
| `UI-REWARD` 보상·고유 보상·정산 | 상자·금괴, 개별 아이템·선택 조건·수령 상태. 출력 공간 부족·대기 로어 | 보상 아이템 외형을 공유 | [UX §2·§3][ux] · [LootService][loot] |
| 묘비·유품·재생 신호 의식 | 묘비 소유자/회수 조건 이름표, 유품 슬롯, 의식 상태와 진행 시간 | 없음 | [GraveService][grave] · [RevivalRitualService][revive] · [전투 VFX](<ART-VFX 전투·상태 효과.md>) |
| `UI-STORY-LOG` 기록·다시 보기 | 글이 쓰인 책, 지도, 화살. 장면·자막·선택 기록·엔딩 책, 미해제·열람 이력 | 기록 아이콘 `신규 · 선택 팩` `21300~21399` | [UX §13][ux] · [StoryService][story] · [팩 계약 §10][pack] |
| `UI-REBUILD` 재건과 관측·시험 | 바닐라 아이콘과 선행 요건·계통 상태·남은 시험·시설 연결 로어 | 시설·연구 아이콘 범위 공유 | [UX §2.1][ux] · [ReconstructionTrials][trials] |
| `UI-FINAL` 시작·진행·복구·완료 | 신호기, 자석석, 리스폰 정박기, 철사 덫 갈고리, 라임/회색 염료, 빨간 양털, 참나무 문. 활성 조건과 단계 | Final GUI 아이콘 `신규 · 선택 팩` `21200~21299` | [UX §2·§13][ux] · [FinalService][final] · [팩 계약 §10][pack] |
| `UI-SETTINGS` 접근성 | 갑옷 거치대, 책과 깃펜, 참나무 문. 기획의 팔레트·입자량·전조·고어·Story 속도는 바닐라 메뉴 값과 문자 | 없음 | [UX §12][ux] · [PlayerMenuService][menu] |
| 솔로 테스트·튜닝 패널 | 바닐라 인벤토리와 대상·단계·조작 아이템, 기획의 결과·튜닝 피드백 | 없음 | [TestLabGui][lab] · [테스트랩 기획][lab_plan] |

공통 타일은 라임 염료/콘텐츠 소재(선택 가능), 에메랄드와 글린트(선택됨), 회색 염료/철창(잠김), 빨강 염료/화약(주의), 시계(대기), 레드스톤 횃불(정지), 상자/금괴(수령), 검은 유리(비공개), 방벽(오류)이다. 이동·닫기는 화살이나 문, 그 외 도움말·필터·확정·새로고침은 공통 슬롯과 로어를 사용한다. 새 파일 제작 없이 기본 상태를 구분한다. [UX §3–5][ux]

## HUD·알림

| 콘텐츠·표시 시점 | 바닐라 표현 | 신규 제작 | 근거 |
| --- | --- | --- | --- |
| `UI-RUN-HUD` 접속·Day 준비·진행 | 시작 지점 안내 보스바, Day 타이틀, 회차/현재 압박 표기, 클릭 채팅 | 없음 | [UX §2·§9][ux] · [StartSiteService][start] |
| 전투 자세와 AP·회피·입력 결과 | 핫바 0과 오프핸드 아이템, W/C/Q 문자, 액션바 AP·쿨다운·실패 사유 | AP HUD 오버레이 후보 · 선택 방식이며 전용 파일 미지정 | [UX §2.1·§9][ux] · [전투 §AP][combat] · [ActionBarService][actionbar] |
| 공세·시설 경고·오염 | 방향 화살, 공세 보스바/액션바, 오염 문자·타이틀, 채팅 기록 | 없음 | [UX §9·§10][ux] · [PrototypeLoopService][loop] |
| 보스·브레이크·중단·Final | 상단 보스바의 HP·단계·브레이크 창, 보조 액션바·타이틀, 위험 경계·시간·안전 방향 | 없음 | [UX §9·§10][ux] · [PrototypeBossService][boss] · [FinalService][final] |
| 피해량·피격 결과 | 피해 대상 근처 바닐라 TextDisplay, 숫자·색, 상세 표시 개인 토글 | 없음 | [DamageNumberService][damage] · [UX §6.3][ux] |
| 빈사·완전 사망·구조·부활 | 구조 시간·대상 이름표·액션바, 위험 우선 알림, 월드 신호 | 없음 | [UX §9·§10][ux] · [GraveService][grave] · [전투 VFX](<ART-VFX 전투·상태 효과.md>) |
| 응답 표시 | `◇ 회피`, `▣ 방어`, `✦ 패링`, `! 중단`, `× 버티기`, `CC`, `☣ 오염`, `+ 구조`. 문자 폭·폰트가 맞지 않으면 대괄호 텍스트 | 없음 | [UX §10·§12][ux] |
| 퀘스트·시설·성장·발견·정산 알림 | 바닐라 진행과제 토스트, 보스바·액션바·타이틀·로그·채팅 버튼 | 없음 | [UX §8·§9][ux] · [TutorialService][tutorial] |
| Story 전환·Final 완료 | 전투 중 한 줄 타이틀과 채팅, 자막, 완료 제목과 엔딩 책 | 기록 아이콘 범위 공유 | [UX §13][ux] · [StoryService][story] |
| 오류와 화면 복귀 | 방벽, 시계, 짧은 오류 코드, 클릭 채팅과 기존 로어. 전투 잠금·대상 소멸·공간 부족·데이터 오류 | 없음 | [UX §8·§11][ux] |
| 접근성 출력 변형 | 색각 팔레트, 텍스트 전용 전조, 저입자 시 블록 디스플레이·문자·보스바, 고어 감축 시 바닐라 형태·판정 유지 | 없음 | [UX §10·§12][ux] · [전투 VFX](<ART-VFX 전투·상태 효과.md>) |

## 초반 생존 길잡이

각 진행과제는 바닐라 아이템 아이콘을 사용한다. 신규 제작은 없다. [TutorialService][tutorial]

| 진행과제 ID | 표시명 | 바닐라 아이콘 |
| --- | --- | --- |
| `root` | WildSurvival 생존 기록 | `COMPASS` |
| `gather_wood` | 첫 번째 원목 | `OAK_LOG` |
| `unlock_craft` | 제작 지식 복구 | `CRAFTING_TABLE` |
| `crude_pickaxe` | 손보다 나은 도구 | `WOODEN_PICKAXE` |
| `gather_stone` | 석재 확보 | `COBBLESTONE` |
| `stone_pickaxe` | 광맥을 향해 | `STONE_PICKAXE` |
| `gather_iron` | 철기 시대 | `RAW_IRON` |
| `craft_weapon` | 첫 전투 장비 | `IRON_SWORD` |
| `equip_weapon` | 전투 자세 | `IRON_CHESTPLATE` |
| `configure_skill` | 나만의 기술 구성 | `ENCHANTED_BOOK` |
| `use_skill` | AP를 힘으로 | `BLAZE_POWDER` |
| `build_depot` | 함께 쓰는 보급 | `BARREL` |
| `level_three` | 첫 성장 분기 | `EXPERIENCE_BOTTLE` |
| `first_augment` | 실버 증강 | `IRON_NUGGET` |
| `day_three` | Day 3 원거리 압박 | `BOW` |
| `day_six` | Day 6 오염 파열 | `MACE` |
| `day_ten` | Day 10 최종 준비 | `RECOVERY_COMPASS` |
| `boss` | 첫 단추 | `NETHER_STAR` |

## 증강 아이콘

후보·보유 화면은 등급별 바닐라 아이템, 이름과 로어를 공유한다. 1인 전용 4종은 기획의 파티 목록에 있고 번들에는 없다. 전용 그림은 지정돼 있지 않다. [GrowthService](<../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/growth/GrowthService.java>)

### 개인 증강 50개

| 증강 ID | 증강 | 등급 | 바닐라 아이콘 | 신규 제작 | 근거 |
| --- | --- | --- | --- | --- | --- |
| `AUG-S-001` | 가벼운 발걸음 | SILVER | `IRON_NUGGET` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PERSONAL-LIST Season 1 개인 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/personal-augments.json>) |
| `AUG-S-002` | 숨 고르기 | SILVER | `IRON_NUGGET` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PERSONAL-LIST Season 1 개인 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/personal-augments.json>) |
| `AUG-S-003` | 응급 지혈 | SILVER | `IRON_NUGGET` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PERSONAL-LIST Season 1 개인 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/personal-augments.json>) |
| `AUG-S-004` | 정화 호흡 | SILVER | `IRON_NUGGET` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PERSONAL-LIST Season 1 개인 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/personal-augments.json>) |
| `AUG-S-005` | 견고한 중심 | SILVER | `IRON_NUGGET` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PERSONAL-LIST Season 1 개인 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/personal-augments.json>) |
| `AUG-S-006` | 약점 기록 | SILVER | `IRON_NUGGET` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PERSONAL-LIST Season 1 개인 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/personal-augments.json>) |
| `AUG-S-007` | 정밀 반복 | SILVER | `IRON_NUGGET` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PERSONAL-LIST Season 1 개인 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/personal-augments.json>) |
| `AUG-S-008` | 예비 탄약 | SILVER | `IRON_NUGGET` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PERSONAL-LIST Season 1 개인 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/personal-augments.json>) |
| `AUG-S-009` | 빠른 손질 | SILVER | `IRON_NUGGET` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PERSONAL-LIST Season 1 개인 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/personal-augments.json>) |
| `AUG-S-010` | 잔류 마력 | SILVER | `IRON_NUGGET` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PERSONAL-LIST Season 1 개인 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/personal-augments.json>) |
| `AUG-S-011` | 충격 흡수 | SILVER | `IRON_NUGGET` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PERSONAL-LIST Season 1 개인 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/personal-augments.json>) |
| `AUG-S-012` | 짧은 반격 | SILVER | `IRON_NUGGET` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PERSONAL-LIST Season 1 개인 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/personal-augments.json>) |
| `AUG-S-013` | 상처 관찰 | SILVER | `IRON_NUGGET` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PERSONAL-LIST Season 1 개인 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/personal-augments.json>) |
| `AUG-S-014` | 구조 본능 | SILVER | `IRON_NUGGET` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PERSONAL-LIST Season 1 개인 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/personal-augments.json>) |
| `AUG-S-015` | 현장 수리 | SILVER | `IRON_NUGGET` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PERSONAL-LIST Season 1 개인 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/personal-augments.json>) |
| `AUG-S-016` | 전투 관측 | SILVER | `IRON_NUGGET` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PERSONAL-LIST Season 1 개인 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/personal-augments.json>) |
| `AUG-S-017` | 낮은 자세 | SILVER | `IRON_NUGGET` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PERSONAL-LIST Season 1 개인 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/personal-augments.json>) |
| `AUG-S-018` | 절약 가공 | SILVER | `IRON_NUGGET` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PERSONAL-LIST Season 1 개인 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/personal-augments.json>) |
| `AUG-G-001` | 완벽한 간격 | GOLD | `GOLD_INGOT` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PERSONAL-LIST Season 1 개인 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/personal-augments.json>) |
| `AUG-G-002` | 연속 기동 | GOLD | `GOLD_INGOT` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PERSONAL-LIST Season 1 개인 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/personal-augments.json>) |
| `AUG-G-003` | 방패 너머 | GOLD | `GOLD_INGOT` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PERSONAL-LIST Season 1 개인 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/personal-augments.json>) |
| `AUG-G-004` | 파열 계산 | GOLD | `GOLD_INGOT` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PERSONAL-LIST Season 1 개인 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/personal-augments.json>) |
| `AUG-G-005` | 상태 촉매 | GOLD | `GOLD_INGOT` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PERSONAL-LIST Season 1 개인 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/personal-augments.json>) |
| `AUG-G-006` | 잔혹한 누적 | GOLD | `GOLD_INGOT` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PERSONAL-LIST Season 1 개인 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/personal-augments.json>) |
| `AUG-G-007` | 독성 순환 | GOLD | `GOLD_INGOT` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PERSONAL-LIST Season 1 개인 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/personal-augments.json>) |
| `AUG-G-008` | 연소 확산 | GOLD | `GOLD_INGOT` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PERSONAL-LIST Season 1 개인 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/personal-augments.json>) |
| `AUG-G-009` | 탄약 조율 | GOLD | `GOLD_INGOT` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PERSONAL-LIST Season 1 개인 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/personal-augments.json>) |
| `AUG-G-010` | 관통 궤도 | GOLD | `GOLD_INGOT` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PERSONAL-LIST Season 1 개인 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/personal-augments.json>) |
| `AUG-G-011` | 마력 환류 | GOLD | `GOLD_INGOT` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PERSONAL-LIST Season 1 개인 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/personal-augments.json>) |
| `AUG-G-012` | 충격 연쇄 | GOLD | `GOLD_INGOT` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PERSONAL-LIST Season 1 개인 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/personal-augments.json>) |
| `AUG-G-013` | 응급 보호막 | GOLD | `GOLD_INGOT` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PERSONAL-LIST Season 1 개인 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/personal-augments.json>) |
| `AUG-G-014` | 정화 전환 | GOLD | `GOLD_INGOT` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PERSONAL-LIST Season 1 개인 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/personal-augments.json>) |
| `AUG-G-015` | 구조 파동 | GOLD | `GOLD_INGOT` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PERSONAL-LIST Season 1 개인 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/personal-augments.json>) |
| `AUG-G-016` | 장비 적응 | GOLD | `GOLD_INGOT` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PERSONAL-LIST Season 1 개인 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/personal-augments.json>) |
| `AUG-G-017` | 예측 관측 | GOLD | `GOLD_INGOT` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PERSONAL-LIST Season 1 개인 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/personal-augments.json>) |
| `AUG-G-018` | 불굴의 흐름 | GOLD | `GOLD_INGOT` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PERSONAL-LIST Season 1 개인 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/personal-augments.json>) |
| `AUG-P-001` | 한계 돌파 | PRISM | `AMETHYST_SHARD` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PERSONAL-LIST Season 1 개인 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/personal-augments.json>) |
| `AUG-P-002` | 불가침 궤도 | PRISM | `AMETHYST_SHARD` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PERSONAL-LIST Season 1 개인 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/personal-augments.json>) |
| `AUG-P-003` | 영점 반격 | PRISM | `AMETHYST_SHARD` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PERSONAL-LIST Season 1 개인 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/personal-augments.json>) |
| `AUG-P-004` | 붕괴 설계 | PRISM | `AMETHYST_SHARD` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PERSONAL-LIST Season 1 개인 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/personal-augments.json>) |
| `AUG-P-005` | 만성 독성체 | PRISM | `AMETHYST_SHARD` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PERSONAL-LIST Season 1 개인 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/personal-augments.json>) |
| `AUG-P-006` | 피의 박동 | PRISM | `AMETHYST_SHARD` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PERSONAL-LIST Season 1 개인 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/personal-augments.json>) |
| `AUG-P-007` | 원소 융합 | PRISM | `AMETHYST_SHARD` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PERSONAL-LIST Season 1 개인 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/personal-augments.json>) |
| `AUG-P-008` | 무한 탄창의 역설 | PRISM | `AMETHYST_SHARD` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PERSONAL-LIST Season 1 개인 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/personal-augments.json>) |
| `AUG-P-009` | 회귀하는 창 | PRISM | `AMETHYST_SHARD` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PERSONAL-LIST Season 1 개인 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/personal-augments.json>) |
| `AUG-P-010` | 맨손의 증명 | PRISM | `AMETHYST_SHARD` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PERSONAL-LIST Season 1 개인 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/personal-augments.json>) |
| `AUG-P-011` | 이동하는 요새 | PRISM | `AMETHYST_SHARD` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PERSONAL-LIST Season 1 개인 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/personal-augments.json>) |
| `AUG-P-012` | 오염 공생 | PRISM | `AMETHYST_SHARD` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PERSONAL-LIST Season 1 개인 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/personal-augments.json>) |
| `AUG-P-013` | 시간 압축 | PRISM | `AMETHYST_SHARD` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PERSONAL-LIST Season 1 개인 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/personal-augments.json>) |
| `AUG-P-014` | 마지막 구조선 | PRISM | `AMETHYST_SHARD` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PERSONAL-LIST Season 1 개인 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/personal-augments.json>) |

### 파티 증강 20개

| 증강 ID | 증강 | 등급 | 바닐라 아이콘 | 신규 제작 | 근거 |
| --- | --- | --- | --- | --- | --- |
| `PAUG-001` | 함께 걷는 자 | PARTY | `AMETHYST_SHARD` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PARTY-LIST Season 1 파티 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/party-augments.json>) |
| `PAUG-002` | 교대 방어 | PARTY | `AMETHYST_SHARD` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PARTY-LIST Season 1 파티 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/party-augments.json>) |
| `PAUG-003` | 공동 약점 분석 | PARTY | `AMETHYST_SHARD` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PARTY-LIST Season 1 파티 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/party-augments.json>) |
| `PAUG-004` | 구조 연쇄 | PARTY | `AMETHYST_SHARD` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PARTY-LIST Season 1 파티 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/party-augments.json>) |
| `PAUG-005` | 분산 보급 | PARTY | `AMETHYST_SHARD` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PARTY-LIST Season 1 파티 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/party-augments.json>) |
| `PAUG-006` | 상태 공유 연구 | PARTY | `AMETHYST_SHARD` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PARTY-LIST Season 1 파티 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/party-augments.json>) |
| `PAUG-007` | 방어선 없는 방어 | PARTY | `AMETHYST_SHARD` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PARTY-LIST Season 1 파티 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/party-augments.json>) |
| `PAUG-008` | 정화 순환망 | PARTY | `AMETHYST_SHARD` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PARTY-LIST Season 1 파티 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/party-augments.json>) |
| `PAUG-009` | 탄약 공방 | PARTY | `AMETHYST_SHARD` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PARTY-LIST Season 1 파티 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/party-augments.json>) |
| `PAUG-010` | 전술 예비력 | PARTY | `AMETHYST_SHARD` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PARTY-LIST Season 1 파티 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/party-augments.json>) |
| `PAUG-011` | 패턴 인계 | PARTY | `AMETHYST_SHARD` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PARTY-LIST Season 1 파티 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/party-augments.json>) |
| `PAUG-012` | 잔존 압박 해체 | PARTY | `AMETHYST_SHARD` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PARTY-LIST Season 1 파티 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/party-augments.json>) |
| `PAUG-013` | 고유 장비 공방 | PARTY | `AMETHYST_SHARD` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PARTY-LIST Season 1 파티 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/party-augments.json>) |
| `PAUG-014` | 재건의 합의 | PARTY | `AMETHYST_SHARD` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PARTY-LIST Season 1 파티 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/party-augments.json>) |
| `PAUG-015` | 마지막 대형 | PARTY | `AMETHYST_SHARD` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PARTY-LIST Season 1 파티 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/party-augments.json>) |
| `PAUG-016` | 다중 전선 | PARTY | `AMETHYST_SHARD` | 없음 | [기획](<../02 플레이어 성장/AUGMENT-PARTY-LIST Season 1 파티 증강 목록 기획서.md>) · [번들](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/party-augments.json>) |
| `PAUG-017` | 돌파 뒤 호흡 | SOLO · 기획 확정 | `AMETHYST_SHARD` 공용 표시 기준 | 없음 | [1인 증강 기획](<../02 플레이어 성장/AUGMENT-PARTY-LIST Season 1 파티 증강 목록 기획서.md>) |
| `PAUG-018` | 중단 회복 | SOLO · 기획 확정 | `AMETHYST_SHARD` 공용 표시 기준 | 없음 | [1인 증강 기획](<../02 플레이어 성장/AUGMENT-PARTY-LIST Season 1 파티 증강 목록 기획서.md>) |
| `PAUG-019` | 야전 정비 | SOLO · 기획 확정 | `AMETHYST_SHARD` 공용 표시 기준 | 없음 | [1인 증강 기획](<../02 플레이어 성장/AUGMENT-PARTY-LIST Season 1 파티 증강 목록 기획서.md>) |
| `PAUG-020` | 회피 반격 | SOLO · 기획 확정 | `AMETHYST_SHARD` 공용 표시 기준 | 없음 | [1인 증강 기획](<../02 플레이어 성장/AUGMENT-PARTY-LIST Season 1 파티 증강 목록 기획서.md>) |

[ux]: <../10 기술과 운영/UX 통합 GUI·HUD·접근성 기획서.md>
[pack]: <../10 기술과 운영/DATA-REVISION-002 Season 1 전체 콘텐츠 번들 계약.md#10-리소스-팩-계약>
[game]: <../01 회차와 진행/GAME 진행 시스템 상세 기획서.md>
[day]: <../01 회차와 진행/DAY Day 진행 및 스킵 시스템 상세 기획서.md>
[combat]: <../03 전투/COMBAT 전투 시스템 상세 기획서.md>
[party]: <../02 플레이어 성장/AUGMENT-PARTY-LIST Season 1 파티 증강 목록 기획서.md>
[lab_plan]: <../10 기술과 운영/TEST-LAB 솔로 테스트·튜닝 시스템 상세 기획서.md>
[menu]: <../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/ui/PlayerMenuService.java>
[stats]: <../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/player/PlayerStatService.java>
[equip]: <../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/player/EquipmentService.java>
[skills]: <../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/player/SkillLoadoutService.java>
[growth]: <../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/growth/GrowthService.java>
[econ]: <../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/economy/EconomyService.java>
[codex]: <../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/economy/ItemCodexService.java>
[discovery]: <../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/world/DiscoveryService.java>
[observation]: <../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/world/StatusDiscoveryService.java>
[research]: <../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/research/ResearchService.java>
[purify]: <../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/world/EarlyPurificationTrials.java>
[facility]: <../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/facility/FacilityService.java>
[loot]: <../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/economy/LootService.java>
[grave]: <../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/death/GraveService.java>
[revive]: <../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/death/RevivalRitualService.java>
[story]: <../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/story/StoryService.java>
[trials]: <../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/facility/ReconstructionTrials.java>
[final]: <../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/finale/FinalService.java>
[lab]: <../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/testlab/TestLabGui.java>
[start]: <../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/world/StartSiteService.java>
[actionbar]: <../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/ui/ActionBarService.java>
[loop]: <../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/world/PrototypeLoopService.java>
[boss]: <../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/boss/PrototypeBossService.java>
[damage]: <../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/combat/DamageNumberService.java>
[tutorial]: <../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/tutorial/TutorialService.java>
