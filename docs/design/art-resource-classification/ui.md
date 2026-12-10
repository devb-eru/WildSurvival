# UI·HUD

[분류표 색인](README.md) · [UI·HUD 원본][ui] · [UX 기획][ux]

BetterHud의 PNG와 레이아웃은 저장소에서 확인했다. 확인 범위는 파일과 설정까지다.

## 화면·HUD ID

기본 표현은 아트 목록과 UX의 화면 키 목록을 따른다. [UI·HUD 원본][ui] · [화면 키 목록][ux]

| ID | 항목 | 현재 표현 | 분류 | 필요한 리소스 |
| --- | --- | --- | --- | --- |
| `UI-RUN-CREATE` | 회차 생성·로비 | 책, 플레이어 머리, 라임/회색 염료, 화살, 제작대, 방벽. 참가자와 시작 조건은 이름·로어 | 해당 없음 | 바닐라 표현 재사용 |
| `UI-CHARACTER` | 플레이어 메뉴 | 플레이어 머리, 제작대, 지식의 책, 네더의 별, 철 흉갑, 블레이즈 가루, 자수정 조각, 통, 비교기, 책, 망원경, 글이 쓰인 책, 신호기, 독서대 | 해당 없음 | 바닐라 표현 재사용 |
| `UI-EQUIPMENT` | 장착·세트·비교 | 장비 소재 아이콘, 빈 슬롯의 방패·철 방어구·자수정 조각, 권투와 W/C/Q 바인딩은 문자와 로어 | 2D 아틀라스 | ☑ 기존 · 장비·장신구 아이콘 재사용. ☑ 제작 · 보조무기·장신구·부적 슬롯, 장비 세트·비교·장착 불가 표식. [UI 아틀라스][ui-atlas] · [아이템 분류표](../../../assets/items/season1/classification.md) · [팩 계약][pack] (`21100~21199`) |
| `UI-AUGMENT-PERSONAL` | 개인 증강 | 등급별 철 조각·금괴·자수정 조각과 이름·로어. 후보 3칸, 보유·잠금·충돌·교체 표시 | 해당 없음 | 바닐라 표현 재사용 |
| `UI-AUGMENT-PARTY` | 파티 증강·투표·보유 | 자수정 조각, 미보유 방벽, 투표·유예·기여·보스 마일스톤 글자 | 해당 없음 | 바닐라 표현 재사용 |
| `UI-DISCOVERY` | 발견 기록 | 바닐라 소재와 이름·등급·상태·단서. 상태 관측은 별도 인벤토리 | 2D 아틀라스 | ☑ 제작 · 기록됨은 체크가 있는 기록지, 관측 필요는 망원경으로 표시. [UI 아틀라스][ui-atlas] |
| `UI-RESEARCH` | 연구·도감·관측 기록 | 종이, 책과 깃펜, 시계, 레드스톤 횃불, 라임 염료. 잠금·입력·가설·실행·완료 상태를 이름과 로어로 표시 | 2D 아틀라스 | ☑ 공유 · World 연구 분류와 잠금·입력·가설·실행·완료 표식. 휴대 분석기와 관측 표식은 UI 아틀라스를 참조한다. [UI 아틀라스][ui-atlas] · [World 아틀라스][world-atlas] · [팩 계약][pack] (`21200~21299`) |
| `UI-FACILITY` | 설비 상태·입력·작업·출력·개조 | 시설 소재, 시계, 레드스톤 횃불, 입출력 아이템. 전력·연료·오염·손상·연결 상태는 이름·로어 | 2D 아틀라스 | ☑ 제작 · 전력·연료·오염·손상·연결·연결 끊김·수리 표식. ☑ 공유 · World 작업대·입력·작업·출력·개조 표식. 개별 시설 그림은 ☑ 기존 키트 아이콘 재사용 검토. [UI 아틀라스][ui-atlas] · [World 아틀라스][world-atlas] · [아이템 분류표](../../../assets/items/season1/classification.md) · [팩 계약][pack] (`21200~21299`) |
| `UI-DAY-VOTE` | Day·스킵·중단 투표 | 남은 시간·현재 압박·예산 안내, 접근 상태 타일, 클릭 가능한 채팅, 투표·계속 조건 글자 | 해당 없음 | 바닐라 표현 재사용 |
| `UI-REWARD` | 보상·고유 보상·정산 | 상자·금괴, 개별 아이템·선택 조건·수령 상태. 출력 공간 부족·대기 로어 | 2D 아틀라스 | 기존 · 보상 아이템 외형 재사용. [아이템 분류표](../../../assets/items/season1/classification.md) |
| `UI-STORY-LOG` | 기록·다시 보기 | 글이 쓰인 책, 지도, 화살. 장면·자막·선택 기록·엔딩 책, 미해제·열람 이력 | 2D 아틀라스 | ☑ 공유 · World 기록·장면·엔딩·지도·다시 보기·미해제·열람 표식. 월드 신호 오브젝트는 [세계·시설·연출](world.md) 참조. [UI 아틀라스][ui-atlas] · [World 아틀라스][world-atlas] · [팩 계약][pack] (`21300~21399`) |
| `UI-REBUILD` | 재건과 관측·시험 | 바닐라 아이콘과 선행 요건·계통 상태·남은 시험·시설 연결 로어 | 2D 아틀라스 | ☑ 공유 · 연구·시설 아틀라스의 관측·시험·전력·연결 표식. [UI 아틀라스][ui-atlas] · [World 아틀라스][world-atlas] · [팩 계약][pack] |
| `UI-FINAL` | 시작·진행·복구·완료 | 신호기, 자석석, 리스폰 정박기, 철사 덫 갈고리, 라임/회색 염료, 빨간 양털, 참나무 문. 활성 조건과 단계 | 2D 아틀라스 | ☑ 공유 · World 시작·진행·복구·완료 표식. 진행은 시계, 복구는 되돌림 화살표, 완료는 체크로 구별한다. [UI 아틀라스][ui-atlas] · [World 아틀라스][world-atlas] · [팩 계약][pack] (`21200~21299`) |
| `UI-SETTINGS` | 접근성 | 갑옷 거치대, 책과 깃펜, 참나무 문. 기획의 팔레트·입자량·전조·고어·Story 속도는 바닐라 메뉴 값과 문자 | 해당 없음 | 바닐라 표현 재사용 |
| `UI-RUN-HUD` | 접속·Day 준비·진행 | 시작 지점 안내 보스바, Day 타이틀, 회차/현재 압박 표기, 클릭 채팅. BetterHud 구성은 활성 회차의 숫자·게이지·스킬을 연결 | 2D 아틀라스 | 기존 · HP·AP 게이지, 프레임, 무기·공용 스킬 PNG. [BetterHud 레이아웃][hud] · [서버 연동][bridge] |

## ID 없는 화면·공통 표시

아트 목록의 화면과 기능 이름을 따랐다. [UI·HUD 원본][ui]

| 화면·기능 | 현재 표현 | 분류 | 필요한 리소스 |
| --- | --- | --- | --- |
| 난이도·STANDARD/CHAOS 동의·고정 멤버 | 인벤토리 상태 타일과 이름·로어. 인원, 동의, 공개/비공개 예산 상태 | 해당 없음 | 바닐라 표현 재사용 |
| 스탯 투자·확정 | 네더의 별, 빨강·하늘색 염료, 철 검, 방패, 발광 화살, 깃털, 설탕, 경험치 병, 라임 염료 | 해당 없음 | 바닐라 표현 재사용 |
| W1~W3·C1~C4 스킬 로드아웃 | 철 검, 네더의 별, 블레이즈 가루, 책, 빈 슬롯 방벽. 기본 공격은 슬롯 0 고정 안내 | 2D 아틀라스 | 기존 · 전투 HUD에서 BetterHud 레일과 전용 스킬 PNG 재사용. [스킬 아이콘](#스킬-아이콘) 참조. |
| Q1~Q4 소모품 바인딩 | 해당 아이템 아이콘·수량·부족/취소 로어. 실제 핫바와 오프핸드는 바닐라 아이템 표시 | 2D 아틀라스 | 기존 · 장착 소모품 아이콘 재사용. [아이템 분류표](../../../assets/items/season1/classification.md) |
| Craft 해금·3×3 제작·조합법 상세 | 제작대, 원목, 재료·출력의 소재 아이콘, 회색 유리 테두리. 잠금, 결과, 해금 비용, 작업대, 수량은 로어 | 2D 아틀라스 | 기존 · 재료와 출력 아이콘 재사용. [아이템 분류표](../../../assets/items/season1/classification.md) |
| 원자재 등록·개인 원장 팔레트 | 실제 바닐라 소재 견본, 버튼 수량과 원장 잔량. 고정 버튼 소재는 아이템 목록 | 해당 없음 | 실제 바닐라 소재 견본과 버튼 수량 재사용. |
| 아이템 도감 | 알려진 항목은 소재·이름·출처·조합법·사용처, 미발견은 검은색 염료와 `???` | 2D 아틀라스 | 기존 · 발견한 아이템 아이콘 재사용. 미발견은 검은색 염료. [아이템 분류표](../../../assets/items/season1/classification.md) |
| 변이 표본 분석·휴대 분석 도구 | 인벤토리에 표본·분석 대상·관측 문구. 상태 관측 화면과 현장 단서 연결 | 2D 아틀라스 | ☑ 제작 · 휴대 분석기. ☑ 공유 · 연구 표본과 발견 관측 표식. [UI 아틀라스][ui-atlas] · [World 아틀라스][world-atlas] · [팩 계약][pack] |
| 공용 자원 원장·임시 보관함·공용 물류 | 통 타일, 품목 아이콘, 등록 수량. 잠금·입출고는 로어로 표시 | 해당 없음 | 바닐라 표현 재사용 |
| 묘비·유품·재생 신호 의식 | 묘비 소유자/회수 조건 이름표, 유품 슬롯, 의식 상태와 진행 시간 | 해당 없음 | 바닐라 표현 재사용 |
| 솔로 테스트·튜닝 패널 | 바닐라 인벤토리와 대상·단계·조작 아이템, 기획의 결과·튜닝 피드백 | 해당 없음 | 바닐라 표현 재사용 |
| 전투 자세와 AP·회피·입력 결과 | 핫바 0과 오프핸드 아이템, W/C/Q 문자, 액션바 AP·쿨다운·실패 사유 | 2D 아틀라스 | 기존 · HP·AP·슬롯 프레임과 쿨다운 음영 PNG. 액션바는 기본 표현으로 유지한다. [BetterHud 레이아웃][hud] · [서버 연동][bridge] |
| 공세·시설 경고·오염 | 방향 화살, 공세 보스바/액션바, 오염 문자·타이틀, 채팅 기록 | 해당 없음 | 바닐라 표현 재사용 |
| 보스·브레이크·중단·Final | 상단 보스바의 HP·단계·브레이크 창, 보조 액션바·타이틀, 위험 경계·시간·안전 방향 | 해당 없음 | 바닐라 보스바·액션바 재사용. 단계 전환과 전조는 [전투·상태 효과](vfx.md) 참조. |
| 피해량·피격 결과 | 피해 대상 근처 바닐라 TextDisplay, 숫자·색, 상세 표시 개인 토글 | 해당 없음 | 바닐라 표현 재사용 |
| 빈사·완전 사망·구조·부활 | 구조 시간·대상 이름표·액션바, 위험 우선 알림, 월드 신호 | 해당 없음 | 바닐라 표현 재사용 |
| 응답 표시 | `◇ 회피`, `▣ 방어`, `✦ 패링`, `! 중단`, `× 버티기`, `CC`, `☣ 오염`, `+ 구조`. 문자 폭·폰트가 맞지 않으면 대괄호 텍스트 | 해당 없음 | 바닐라 표현 재사용 |
| 퀘스트·시설·성장·발견·정산 알림 | 바닐라 진행과제 토스트, 보스바·액션바·타이틀·로그·채팅 버튼 | 해당 없음 | 바닐라 표현 재사용 |
| Story 전환·Final 완료 | 전투 중 한 줄 타이틀과 채팅, 자막, 완료 제목과 엔딩 책 | 2D 아틀라스 | ☑ 공유 · World 장면·기록·엔딩과 Final 완료 표식. ☑ 타이틀·자막·채팅 재사용. [UI 아틀라스][ui-atlas] · [World 아틀라스][world-atlas] |
| 오류와 화면 복귀 | 방벽, 시계, 짧은 오류 코드, 클릭 채팅과 기존 로어. 전투 잠금·대상 소멸·공간 부족·데이터 오류 | 해당 없음 | 바닐라 표현 재사용 |
| 접근성 출력 변형 | 색각 팔레트, 텍스트 전용 전조, 저입자 시 블록 디스플레이·문자·보스바, 고어 감축 시 바닐라 형태·판정 유지 | 해당 없음 | 텍스트·보스바·팔레트 전환 재사용. 전투 전조는 [전투·상태 효과](vfx.md) 참조. |
| 공통 상태 타일 | 염료·글린트·철창·시계·상자·방벽, 로어와 슬롯 | 해당 없음 | 공용 바닐라 타일 재사용. |

## 초반 생존 길잡이

등록 키와 아이콘은 [TutorialService][tutorial]에 있다.

| ID | 항목 | 현재 표현 | 분류 | 필요한 리소스 |
| --- | --- | --- | --- | --- |
| `wsplugin:tutorial/root` | WildSurvival 생존 기록 | `COMPASS` | 해당 없음 | 바닐라 진행과제 아이콘 재사용. |
| `wsplugin:tutorial/gather_wood` | 첫 번째 원목 | `OAK_LOG` | 해당 없음 | 바닐라 진행과제 아이콘 재사용. |
| `wsplugin:tutorial/unlock_craft` | 제작 지식 복구 | `CRAFTING_TABLE` | 해당 없음 | 바닐라 진행과제 아이콘 재사용. |
| `wsplugin:tutorial/crude_pickaxe` | 손보다 나은 도구 | `WOODEN_PICKAXE` | 해당 없음 | 바닐라 진행과제 아이콘 재사용. |
| `wsplugin:tutorial/gather_stone` | 석재 확보 | `COBBLESTONE` | 해당 없음 | 바닐라 진행과제 아이콘 재사용. |
| `wsplugin:tutorial/stone_pickaxe` | 광맥을 향해 | `STONE_PICKAXE` | 해당 없음 | 바닐라 진행과제 아이콘 재사용. |
| `wsplugin:tutorial/gather_iron` | 철기 시대 | `RAW_IRON` | 해당 없음 | 바닐라 진행과제 아이콘 재사용. |
| `wsplugin:tutorial/craft_weapon` | 첫 전투 장비 | `IRON_SWORD` | 해당 없음 | 바닐라 진행과제 아이콘 재사용. |
| `wsplugin:tutorial/equip_weapon` | 전투 자세 | `IRON_CHESTPLATE` | 해당 없음 | 바닐라 진행과제 아이콘 재사용. |
| `wsplugin:tutorial/configure_skill` | 나만의 기술 구성 | `ENCHANTED_BOOK` | 해당 없음 | 바닐라 진행과제 아이콘 재사용. |
| `wsplugin:tutorial/use_skill` | AP를 힘으로 | `BLAZE_POWDER` | 해당 없음 | 바닐라 진행과제 아이콘 재사용. |
| `wsplugin:tutorial/build_depot` | 함께 쓰는 보급 | `BARREL` | 해당 없음 | 바닐라 진행과제 아이콘 재사용. |
| `wsplugin:tutorial/level_three` | 첫 성장 분기 | `EXPERIENCE_BOTTLE` | 해당 없음 | 바닐라 진행과제 아이콘 재사용. |
| `wsplugin:tutorial/first_augment` | 실버 증강 | `IRON_NUGGET` | 해당 없음 | 바닐라 진행과제 아이콘 재사용. |
| `wsplugin:tutorial/day_three` | Day 3 원거리 압박 | `BOW` | 해당 없음 | 바닐라 진행과제 아이콘 재사용. |
| `wsplugin:tutorial/day_six` | Day 6 오염 파열 | `MACE` | 해당 없음 | 바닐라 진행과제 아이콘 재사용. |
| `wsplugin:tutorial/day_ten` | Day 10 최종 준비 | `RECOVERY_COMPASS` | 해당 없음 | 바닐라 진행과제 아이콘 재사용. |
| `wsplugin:tutorial/boss` | 첫 단추 | `NETHER_STAR` | 해당 없음 | 바닐라 진행과제 아이콘 재사용. |

## 개인 증강

개인·파티 증강은 각각 선택 화면과 정산 화면에서 후보 아이콘을 공유할 수 있다.

[개인 증강 기획][personal] · [r2.1 개인 증강][personal-data]

| ID | 항목 | 현재 표현 | 분류 | 필요한 리소스 |
| --- | --- | --- | --- | --- |
| `AUG-S-001` | 가벼운 발걸음 | `IRON_NUGGET` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `AUG-S-002` | 숨 고르기 | `IRON_NUGGET` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `AUG-S-003` | 응급 지혈 | `IRON_NUGGET` · 이름·로어 | 2D 아틀라스 | ☑ 제작 · 붉은 방울이 있는 붕대. [UI 아틀라스][ui-atlas] |
| `AUG-S-004` | 정화 호흡 | `IRON_NUGGET` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `AUG-S-005` | 견고한 중심 | `IRON_NUGGET` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `AUG-S-006` | 약점 기록 | `IRON_NUGGET` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `AUG-S-007` | 정밀 반복 | `IRON_NUGGET` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `AUG-S-008` | 예비 탄약 | `IRON_NUGGET` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `AUG-S-009` | 빠른 손질 | `IRON_NUGGET` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `AUG-S-010` | 잔류 마력 | `IRON_NUGGET` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `AUG-S-011` | 충격 흡수 | `IRON_NUGGET` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `AUG-S-012` | 짧은 반격 | `IRON_NUGGET` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `AUG-S-013` | 상처 관찰 | `IRON_NUGGET` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `AUG-S-014` | 구조 본능 | `IRON_NUGGET` · 이름·로어 | 2D 아틀라스 | ☑ 제작 · 한 사람을 일으켜 세우는 구조 표식. [UI 아틀라스][ui-atlas] |
| `AUG-S-015` | 현장 수리 | `IRON_NUGGET` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `AUG-S-016` | 전투 관측 | `IRON_NUGGET` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `AUG-S-017` | 낮은 자세 | `IRON_NUGGET` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `AUG-S-018` | 절약 가공 | `IRON_NUGGET` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `AUG-G-001` | 완벽한 간격 | `GOLD_INGOT` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `AUG-G-002` | 연속 기동 | `GOLD_INGOT` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `AUG-G-003` | 방패 너머 | `GOLD_INGOT` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `AUG-G-004` | 파열 계산 | `GOLD_INGOT` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `AUG-G-005` | 상태 촉매 | `GOLD_INGOT` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `AUG-G-006` | 잔혹한 누적 | `GOLD_INGOT` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `AUG-G-007` | 독성 순환 | `GOLD_INGOT` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `AUG-G-008` | 연소 확산 | `GOLD_INGOT` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `AUG-G-009` | 탄약 조율 | `GOLD_INGOT` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `AUG-G-010` | 관통 궤도 | `GOLD_INGOT` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `AUG-G-011` | 마력 환류 | `GOLD_INGOT` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `AUG-G-012` | 충격 연쇄 | `GOLD_INGOT` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `AUG-G-013` | 응급 보호막 | `GOLD_INGOT` · 이름·로어 | 2D 아틀라스 | ☑ 제작 · 방패 실루엣. [UI 아틀라스][ui-atlas] |
| `AUG-G-014` | 정화 전환 | `GOLD_INGOT` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `AUG-G-015` | 구조 파동 | `GOLD_INGOT` · 이름·로어 | 2D 아틀라스 | ☑ 제작 · 구조 십자와 동심원. [UI 아틀라스][ui-atlas] |
| `AUG-G-016` | 장비 적응 | `GOLD_INGOT` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `AUG-G-017` | 예측 관측 | `GOLD_INGOT` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `AUG-G-018` | 불굴의 흐름 | `GOLD_INGOT` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `AUG-P-001` | 한계 돌파 | `AMETHYST_SHARD` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `AUG-P-002` | 불가침 궤도 | `AMETHYST_SHARD` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `AUG-P-003` | 영점 반격 | `AMETHYST_SHARD` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `AUG-P-004` | 붕괴 설계 | `AMETHYST_SHARD` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `AUG-P-005` | 만성 독성체 | `AMETHYST_SHARD` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `AUG-P-006` | 피의 박동 | `AMETHYST_SHARD` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `AUG-P-007` | 원소 융합 | `AMETHYST_SHARD` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `AUG-P-008` | 무한 탄창의 역설 | `AMETHYST_SHARD` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `AUG-P-010` | 맨손의 증명 | `AMETHYST_SHARD` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `AUG-P-011` | 이동하는 요새 | `AMETHYST_SHARD` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `AUG-P-012` | 오염 공생 | `AMETHYST_SHARD` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `AUG-P-013` | 시간 압축 | `AMETHYST_SHARD` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `AUG-P-014` | 마지막 구조선 | `AMETHYST_SHARD` · 이름·로어 | 2D 아틀라스 | ☑ 제작 · 두 인물을 잇는 구조선. [UI 아틀라스][ui-atlas] |

## 파티 증강

[파티 증강 기획][party] · [r2.1 파티 증강][party-data]

| ID | 항목 | 현재 표현 | 분류 | 필요한 리소스 |
| --- | --- | --- | --- | --- |
| `PAUG-001` | 함께 걷는 자 | `AMETHYST_SHARD` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `PAUG-002` | 교대 방어 | `AMETHYST_SHARD` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `PAUG-003` | 공동 약점 분석 | `AMETHYST_SHARD` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `PAUG-004` | 구조 연쇄 | `AMETHYST_SHARD` · 이름·로어 | 2D 아틀라스 | ☑ 제작 · 세 인물에게 갈라지는 연결선. [UI 아틀라스][ui-atlas] |
| `PAUG-005` | 분산 보급 | `AMETHYST_SHARD` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `PAUG-006` | 상태 공유 연구 | `AMETHYST_SHARD` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `PAUG-007` | 방어선 없는 방어 | `AMETHYST_SHARD` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `PAUG-008` | 정화 순환망 | `AMETHYST_SHARD` · 이름·로어 | 2D 아틀라스 | ☑ 제작 · 방울을 둘러싼 정화 고리. [UI 아틀라스][ui-atlas] |
| `PAUG-009` | 탄약 공방 | `AMETHYST_SHARD` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `PAUG-010` | 전술 예비력 | `AMETHYST_SHARD` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `PAUG-011` | 패턴 인계 | `AMETHYST_SHARD` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `PAUG-012` | 잔존 압박 해체 | `AMETHYST_SHARD` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `PAUG-013` | 고유 장비 공방 | `AMETHYST_SHARD` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `PAUG-014` | 재건의 합의 | `AMETHYST_SHARD` · 이름·로어 | 2D 아틀라스 | ☑ 제작 · 돌을 향해 모이는 세 화살표. [UI 아틀라스][ui-atlas] |
| `PAUG-015` | 마지막 대형 | `AMETHYST_SHARD` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `PAUG-016` | 다중 전선 | `AMETHYST_SHARD` · 이름·로어 | 해당 없음 | 등급 공용 바닐라 아이콘 재사용. |
| `PAUG-017` | 돌파 뒤 호흡 | 기획 · `AMETHYST_SHARD` 공용 표시 기준 | 해당 없음 | 파티 목록의 공용 아이콘 재사용. |
| `PAUG-018` | 중단 회복 | 기획 · `AMETHYST_SHARD` 공용 표시 기준 | 해당 없음 | 파티 목록의 공용 아이콘 재사용. |
| `PAUG-019` | 야전 정비 | 기획 · `AMETHYST_SHARD` 공용 표시 기준 | 해당 없음 | 파티 목록의 공용 아이콘 재사용. |
| `PAUG-020` | 회피 반격 | 기획 · `AMETHYST_SHARD` 공용 표시 기준 | 해당 없음 | 파티 목록의 공용 아이콘 재사용. |

## 스킬 아이콘

[BetterHud 이미지 등록][hud-skills]을 현행 스킬과 대조했다. 스킬 ID의 연출은 [전투·상태 효과](vfx.md)에 있다.

| ID | 항목 | 현재 표현 | 분류 | 필요한 리소스 |
| --- | --- | --- | --- | --- |
| `ws.basic.sword.v1` | SWORD 기본 공격 | 기본 공격 고정 슬롯 안내 | 해당 없음 | 기존 문자·공용 표시 재사용. |
| `ws.basic.axe.v1` | AXE 기본 공격 | 기본 공격 고정 슬롯 안내 | 해당 없음 | 기존 문자·공용 표시 재사용. |
| `ws.basic.bow.v1` | BOW 기본 공격 | 기본 공격 고정 슬롯 안내 | 해당 없음 | 기존 문자·공용 표시 재사용. |
| `ws.basic.crossbow.v1` | CROSSBOW 기본 공격 | 기본 공격 고정 슬롯 안내 | 해당 없음 | 기존 문자·공용 표시 재사용. |
| `ws.basic.dagger.v1` | DAGGER 기본 공격 | 기본 공격 고정 슬롯 안내 | 해당 없음 | 기존 문자·공용 표시 재사용. |
| `ws.basic.staff.v1` | STAFF 기본 공격 | 기본 공격 고정 슬롯 안내 | 해당 없음 | 기존 문자·공용 표시 재사용. |
| `ws.basic.unarmed.v1` | UNARMED 기본 공격 | 기본 공격 고정 슬롯 안내 | 해당 없음 | 기존 문자·공용 표시 재사용. |
| `ws.sword.guard_cut.v1` | 받아치기 베기 | BetterHud 등록 PNG | 2D 아틀라스 | 기존 · [guard-cut.png](../../../plugins/betterhud/BetterHud/assets/wildsurvival/guard-cut.png) 재사용. |
| `ws.sword.rally_lunge.v1` | 집결 돌진 | BetterHud 등록 PNG | 2D 아틀라스 | 기존 · [rally-lunge.png](../../../plugins/betterhud/BetterHud/assets/wildsurvival/rally-lunge.png) 재사용. |
| `ws.sword.turning_guard.v1` | 선회 방벽 | BetterHud 등록 PNG | 2D 아틀라스 | 기존 · [turning-guard.png](../../../plugins/betterhud/BetterHud/assets/wildsurvival/turning-guard.png) 재사용. |
| `ws.sword.focused_duel.v1` | 결투 표식 | BetterHud 등록 PNG | 2D 아틀라스 | 기존 · [focused-duel.png](../../../plugins/betterhud/BetterHud/assets/wildsurvival/focused-duel.png) 재사용. |
| `ws.axe.cleaving_charge.v1` | 쪼개는 축력 | BetterHud 등록 PNG | 2D 아틀라스 | 기존 · [cleaving-charge.png](../../../plugins/betterhud/BetterHud/assets/wildsurvival/cleaving-charge.png) 재사용. |
| `ws.axe.execution_arc.v1` | 처형 호 | BetterHud 등록 PNG | 2D 아틀라스 | 기존 · [execution-arc.png](../../../plugins/betterhud/BetterHud/assets/wildsurvival/execution-arc.png) 재사용. |
| `ws.axe.hook_sweep.v1` | 갈고리 휩쓸기 | BetterHud 등록 PNG | 2D 아틀라스 | 기존 · [hook-sweep.png](../../../plugins/betterhud/BetterHud/assets/wildsurvival/hook-sweep.png) 재사용. |
| `ws.axe.resolute_hew.v1` | 버티는 참격 | BetterHud 등록 PNG | 2D 아틀라스 | 기존 · [resolute-hew.png](../../../plugins/betterhud/BetterHud/assets/wildsurvival/resolute-hew.png) 재사용. |
| `ws.bow.pin_shot.v1` | 고정 사격 | BetterHud 등록 PNG | 2D 아틀라스 | 기존 · [pin-shot.png](../../../plugins/betterhud/BetterHud/assets/wildsurvival/pin-shot.png) 재사용. |
| `ws.bow.barbed_rain.v1` | 가시비 | BetterHud 등록 PNG | 2D 아틀라스 | 기존 · [barbed-rain.png](../../../plugins/betterhud/BetterHud/assets/wildsurvival/barbed-rain.png) 재사용. |
| `ws.bow.piercing_lane.v1` | 관통선 | BetterHud 등록 PNG | 2D 아틀라스 | 기존 · [piercing-lane.png](../../../plugins/betterhud/BetterHud/assets/wildsurvival/piercing-lane.png) 재사용. |
| `ws.bow.rescue_flare.v1` | 구조 신호 화살 | BetterHud 등록 PNG | 2D 아틀라스 | 기존 · [rescue-flare.png](../../../plugins/betterhud/BetterHud/assets/wildsurvival/rescue-flare.png) 재사용. |
| `ws.crossbow.breach_bolt.v1` | 파쇄 볼트 | BetterHud 등록 PNG | 2D 아틀라스 | 기존 · [breach-bolt.png](../../../plugins/betterhud/BetterHud/assets/wildsurvival/breach-bolt.png) 재사용. |
| `ws.crossbow.magazine_volley.v1` | 탄창 일제사 | BetterHud 등록 PNG | 2D 아틀라스 | 기존 · [magazine-volley.png](../../../plugins/betterhud/BetterHud/assets/wildsurvival/magazine-volley.png) 재사용. |
| `ws.crossbow.suppressive_bolt.v1` | 제압 볼트 | BetterHud 등록 PNG | 2D 아틀라스 | 기존 · [suppressive-bolt.png](../../../plugins/betterhud/BetterHud/assets/wildsurvival/suppressive-bolt.png) 재사용. |
| `ws.crossbow.snap_reload.v1` | 순간 장전 | BetterHud 등록 PNG | 2D 아틀라스 | 기존 · [snap-reload.png](../../../plugins/betterhud/BetterHud/assets/wildsurvival/snap-reload.png) 재사용. |
| `ws.dagger.shadowstep.v1` | 그림자 걸음 베기 | BetterHud 등록 PNG | 2D 아틀라스 | 기존 · [shadowstep.png](../../../plugins/betterhud/BetterHud/assets/wildsurvival/shadowstep.png) 재사용. |
| `ws.dagger.venom_flurry.v1` | 맹독 난무 | BetterHud 등록 PNG | 2D 아틀라스 | 기존 · [venom-flurry.png](../../../plugins/betterhud/BetterHud/assets/wildsurvival/venom-flurry.png) 재사용. |
| `ws.dagger.hemorrhage_cut.v1` | 개방 상처 | BetterHud 등록 PNG | 2D 아틀라스 | 기존 · [hemorrhage-cut.png](../../../plugins/betterhud/BetterHud/assets/wildsurvival/hemorrhage-cut.png) 재사용. |
| `ws.dagger.fading_feint.v1` | 이탈 기만 | BetterHud 등록 PNG | 2D 아틀라스 | 기존 · [fading-feint.png](../../../plugins/betterhud/BetterHud/assets/wildsurvival/fading-feint.png) 재사용. |
| `ws.staff.ember_orb.v1` | 잔불 구체 | BetterHud 등록 PNG | 2D 아틀라스 | 기존 · [ember-orb.png](../../../plugins/betterhud/BetterHud/assets/wildsurvival/ember-orb.png) 재사용. |
| `ws.staff.purifying_field.v1` | 정화장 | BetterHud 등록 PNG | 2D 아틀라스 | 기존 · [purifying-field.png](../../../plugins/betterhud/BetterHud/assets/wildsurvival/purifying-field.png) 재사용. |
| `ws.staff.frost_ring.v1` | 수정 고리 | BetterHud 등록 PNG | 2D 아틀라스 | 기존 · [frost-ring.png](../../../plugins/betterhud/BetterHud/assets/wildsurvival/frost-ring.png) 재사용. |
| `ws.staff.chain_spark.v1` | 연쇄 전류 | BetterHud 등록 PNG | 2D 아틀라스 | 기존 · [chain-spark.png](../../../plugins/betterhud/BetterHud/assets/wildsurvival/chain-spark.png) 재사용. |
| `ws.unarmed.slip_counter.v1` | 흘리기 반격 | BetterHud 등록 PNG | 2D 아틀라스 | 기존 · [slip-counter.png](../../../plugins/betterhud/BetterHud/assets/wildsurvival/slip-counter.png) 재사용. |
| `ws.unarmed.breaker_rush.v1` | 파쇄 연타 | BetterHud 등록 PNG | 2D 아틀라스 | 기존 · [breaker-rush.png](../../../plugins/betterhud/BetterHud/assets/wildsurvival/breaker-rush.png) 재사용. |
| `ws.unarmed.guard_intercept.v1` | 가로막기 | BetterHud 등록 PNG | 2D 아틀라스 | 기존 · [guard-intercept.png](../../../plugins/betterhud/BetterHud/assets/wildsurvival/guard-intercept.png) 재사용. |
| `ws.unarmed.centered_stance.v1` | 중심 자세 | BetterHud 등록 PNG | 2D 아틀라스 | 기존 · [centered-stance.png](../../../plugins/betterhud/BetterHud/assets/wildsurvival/centered-stance.png) 재사용. |
| `ws.common.field_bandage.v1` | 전투 붕대 | BetterHud 등록 PNG | 2D 아틀라스 | 기존 · [field-bandage.png](../../../plugins/betterhud/BetterHud/assets/wildsurvival/field-bandage.png) 재사용. |
| `ws.common.quick_purify.v1` | 신속 정화 | BetterHud 등록 PNG | 2D 아틀라스 | 기존 · [quick-purify.png](../../../plugins/betterhud/BetterHud/assets/wildsurvival/quick-purify.png) 재사용. |
| `ws.common.ap_stim.v1` | 행동 자극 | BetterHud 등록 PNG | 2D 아틀라스 | 기존 · [ap-stim.png](../../../plugins/betterhud/BetterHud/assets/wildsurvival/ap-stim.png) 재사용. |
| `ws.common.threat_ping.v1` | 위협 지목 | BetterHud 등록 PNG | 2D 아틀라스 | 기존 · [threat-ping.png](../../../plugins/betterhud/BetterHud/assets/wildsurvival/threat-ping.png) 재사용. |
| `ws.common.guard_step.v1` | 방어 보법 | BetterHud 등록 PNG | 2D 아틀라스 | 기존 · [guard-step.png](../../../plugins/betterhud/BetterHud/assets/wildsurvival/guard-step.png) 재사용. |
| `ws.common.break_call.v1` | 파쇄 지시 | BetterHud 등록 PNG | 2D 아틀라스 | 기존 · [break-call.png](../../../plugins/betterhud/BetterHud/assets/wildsurvival/break-call.png) 재사용. |
| `ws.common.rescue_line.v1` | 구조 견인선 | BetterHud 등록 PNG | 2D 아틀라스 | 기존 · [rescue-line.png](../../../plugins/betterhud/BetterHud/assets/wildsurvival/rescue-line.png) 재사용. |
| `ws.common.emergency_cover.v1` | 임시 엄폐 | BetterHud 등록 PNG | 2D 아틀라스 | 기존 · [emergency-cover.png](../../../plugins/betterhud/BetterHud/assets/wildsurvival/emergency-cover.png) 재사용. |
| `ws.common.shared_breath.v1` | 함께 숨쉬기 | BetterHud 등록 PNG | 2D 아틀라스 | 기존 · [shared-breath.png](../../../plugins/betterhud/BetterHud/assets/wildsurvival/shared-breath.png) 재사용. |
| `ws.common.control_break.v1` | 억제 해제 | BetterHud 등록 PNG | 2D 아틀라스 | 기존 · [control-break.png](../../../plugins/betterhud/BetterHud/assets/wildsurvival/control-break.png) 재사용. |
| `ws.context.rescue.v1` | 빈사 구조 | 상황 입력. 전용 BetterHud 키 미지정 | 해당 없음 | 기존 문자·공용 표시 재사용. |
| `ws.context.field_repair.v1` | 야전 수리 | 상황 입력. 전용 BetterHud 키 미지정 | 해당 없음 | 기존 문자·공용 표시 재사용. |
| `ws.context.sample.v1` | 표본 채취 | 상황 입력. 전용 BetterHud 키 미지정 | 해당 없음 | 기존 문자·공용 표시 재사용. |
| `ws.context.ammo_share.v1` | 탄약 전달 | 상황 입력. 전용 BetterHud 키 미지정 | 해당 없음 | 기존 문자·공용 표시 재사용. |

[ui]: <../../../기획/09 데이터와 밸런스/ART-UI UI·HUD.md>
[ux]: <../../../기획/10 기술과 운영/UX 통합 GUI·HUD·접근성 기획서.md#2-화면-지도>
[pack]: <../../../기획/10 기술과 운영/DATA-REVISION-002 Season 1 전체 콘텐츠 번들 계약.md#10-리소스-팩-계약>
[hud]: ../../../plugins/betterhud/BetterHud/huds/wildsurvival.yml
[hud-skills]: ../../../plugins/betterhud/BetterHud/images/wildsurvival-skills.yml
[bridge]: ../../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/combat/BetterHudCombatBridge.java
[tutorial]: ../../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/tutorial/TutorialService.java
[personal]: <../../../기획/02 플레이어 성장/AUGMENT-PERSONAL-LIST Season 1 개인 증강 목록 기획서.md>
[party]: <../../../기획/02 플레이어 성장/AUGMENT-PARTY-LIST Season 1 파티 증강 목록 기획서.md>
[personal-data]: ../../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/personal-augments.json
[party-data]: ../../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/augments/party-augments.json
[ui-atlas]: ../../../assets/ui/season1/ui-atlas.json
[world-atlas]: ../../../assets/world/season1/world-atlas.json
