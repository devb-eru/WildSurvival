# WildSurvival S1 전투·상태 효과 아트 리소스

플레이어 기술, 적과 보스의 전조, 공통 판정 피드백은 바닐라 입자·디스플레이·문자를 조합한다. 아래 기술별 입자는 VFX 기획 사양이다. 현재 코드에서 확인한 표시는 해당 행에 연결한 구현 파일에서 확인할 수 있다. 별도 입자 텍스처, 메시, 스프라이트 시트나 애니메이션 파일은 이 사양에 지정돼 있지 않다. [목록으로](<ART-INDEX Season 1 아트 리소스 목록.md>) · [VFX-001 §2][vfx] · [VFX-DATA-001][vfx_data] · [CombatService][combat]

## 공통 전투·생명 상태

| 콘텐츠·신호 | 바닐라 파티클·표시 | 신규 제작 | 근거 |
| --- | --- | --- | --- |
| `HIT_NORMAL` 일반 적중 | `DAMAGE_INDICATOR`와 장비 소재 파편. 런타임 피해량은 대상 근처 TextDisplay | 없음 | [VFX-DATA §6.1][vfx_data] · [DamageNumberService][damage] |
| `HIT_CRIT` 치명타 | `FLASH`와 `CRIT` | 없음 | [VFX-DATA §6.1][vfx_data] |
| `HIT_GLANCE` 약타 | 회색 `DUST` | 없음 | [VFX-DATA §6.1][vfx_data] |
| `GUARD_BLOCK` 가드 | `ENCHANTED_HIT`와 방패 파편. 정면 방어 호 | 없음 | [VFX-DATA §6.1][vfx_data] · [UX §10][ux] |
| `DODGE_BASIC` 일반 회피 | 이동 방향의 `DUST_PLUME`과 `CLOUD` | 없음 | [VFX-DATA §6.1][vfx_data] |
| `DODGE_PERFECT` 정확 회피 | `ENCHANTED_HIT` 잔상, 축소형 `SWEEP_ATTACK`, AP 회복을 나타내는 황금 `DUST` | 없음 | [VFX-DATA §6.1][vfx_data] |
| `PARRY_PERFECT` 완벽 패링 | `FLASH`, `ELECTRIC_SPARK`, 철 검 파편, 적 경직과 먼지 | 없음 | [VFX-DATA §6.1][vfx_data] · [VFX §14.2][vfx] |
| `DURABILITY_WARN` 내구도 경고 | `SMOKE`와 `ELECTRIC_SPARK` | 없음 | [VFX-DATA §6.1][vfx_data] |
| `DURABILITY_BROKEN` 파손 | 해당 무기 소재 파편이 손에서 비산 | 없음 | [VFX-DATA §6.1][vfx_data] |
| 브레이크 0~79%·80~99% | 돌 파편, 임박 시 외곽 전기 불꽃과 `CRIT` | 없음 | [VFX §10][vfx] |
| 브레이크 성공·그로기·회복 예고 | 백색 섬광과 모루·심층암 파편, 머리 위 노란 `END_ROD`/먼지 공전. 회복 직전 가속·붉은 링 | 없음 | [VFX §10][vfx] |
| `STATE_DOWNED` 빈사·구조 | 붉은 먼지 충격파와 수직 신호, 연기 펄스, 구조 표시와 남은 시간. 기본 자세는 이동·행동 제한 | 별도 빈사 자세 연출 후보 | [VFX-DATA §6.2][vfx_data] · [사망 §빈사][death] |
| `STATE_TOMBSTONE` 완전 사망·안치 | 돌 벽돌 파편과 영혼 불꽃, 묘비·소유자 표시 | 없음 | [VFX-DATA §6.2][vfx_data] · [GraveService][grave] |
| `STATE_REVIVE` 부활 | `END_ROD` 기둥, 바닐라 행복 입자, 황금 보호막 | 없음 | [VFX-DATA §6.2][vfx_data] · [RevivalRitualService][revive] |
| 플레이어·적 기본 동작 | 바닐라 엔티티의 이동·피격·손 장비 동작과 표식. 기술별 돌진·도약·투사체·채널 연출은 위치 변화와 입자 | 개별 애니메이션 파일 지정 없음 | [엔티티 기획][entities] · [VFX §3–6][vfx] |

## 공통 전조와 변형

| 콘텐츠 | 바닐라 표현 | 신규 제작 | 근거 |
| --- | --- | --- | --- |
| 피아·위험·안전 구역 | 적과 아군의 선·호·부채꼴·원·고리·직선·격자·채널 연결선, 대응 문자와 남은 시간 | 없음 | [VFX §9][vfx] · [UX §10][ux] |
| 보스 Day 10 | 청록 음파 링과 `SONIC_BOOM`, 대상 원과 `FLASH` | 없음 | [VFX §16.1][vfx] |
| 보스 Day 20 | 보라 전격망과 촉수 기둥의 연결선, `WITCH`·`ENTITY_EFFECT` 독무 | 없음 | [VFX §16.2][vfx] |
| 보스 Day 30 | 먹물 흡입 나선, 용암·연기로 표시하는 오염 장판 | 없음 | [VFX §16.3][vfx] |
| 보스 Day 40 | 흑요석·심층암 파편으로 표현하는 단층선, 황금 입자 돔 | 없음 | [VFX §16.4][vfx] |
| Final 코어·정화·완료 | 전투 패턴 경계, 축 교대와 말뚝 연결 표시, 정화·단계 HUD, 신호 빔. 패턴·장치별 상세는 세계 목록 | 전조·파티클 신규 없음 | [FINAL-DATA][final_data] · [세계·시설·연출](<ART-WORLD 세계·시설·연출.md>) |
| 청정·잠식 전조·변이 침식·침식 임계 | 청정은 기본, 이후 보라 먼지, 먹물 발자국과 마녀 입자, 스컬크 영혼과 짙은 먼지 | 없음 | [VFX §17][vfx] |
| 증강의 화염·전격·독/부식·흡혈/처형 변형 | 판정 형태 유지. 작은 불꽃과 주황 먼지, 전기 불꽃, 녹색 입자와 잔상, 적중·처치 시 붉은 흡수선 | 없음 | [VFX §12][vfx] · [UI의 증강 아이콘](<ART-UI UI·HUD.md#증강-아이콘>) |
| 입자량·색각·섬광·고어 설정 | 낮은 입자량에서도 경계 블록·문자·보스바를 유지. 고대비 팔레트와 형상, 섬광 축소, 붉은 파편과 잔해 밀도 조정 | 없음 | [VFX §13][vfx] · [UX §12][ux] |

## 플레이어 스킬 64개

전조부터 실행·적중 순서로 기획의 바닐라 입자를 적었다. 입자 이름과 조합식은 VFX 기획서 표기다. 스킬 ID와 이름은 r2.1 번들의 64개 레코드와 일치한다. [스킬 데이터][skills]

### 기본 공격 10개

| 스킬 ID | 스킬 | 형태 | 바닐라 파티클·표식 | 신규 제작 | 근거 |
| --- | --- | --- | --- | --- | --- |
| `ws.basic.sword.v1` | SWORD 기본 공격 | `ARC r=3.2 a=90` | `SWEEP_ATTACK 1; sub=CRIT 6` → `DAMAGE_INDICATOR 1; sub=ITEM_CRACK[IRON_SWORD] 3; finisher=FLASH 1+CRIT 12` · MARK[SOUL_FIRE_FLAME 4 t=80] | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.basic.axe.v1` | AXE 기본 공격 | `ARC r=3.5 a=60` | `DUST[#B71C1C, s=0.8] 8 t=6` → `SWEEP_ATTACK 1; sub=CRIT 14` → `BLOCK_CRACK[COBBLESTONE] 18; sub=DUST_PLUME 10` | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.basic.bow.v1` | BOW 기본 공격 | `RAY r=28 step=0.5` | `CLOUD 3+END_ROD 1 charge=7..20; pulse=FLASH 1` → `CRIT 1/tick; sub=SWEEP_ATTACK[mini] every 4m` → `ITEM_CRACK[FEATHER] 4` | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.basic.crossbow.v1` | CROSSBOW 기본 공격 | `RAY r=32 step=0.3` | `DUST[#FF6D00, s=0.6] 24; sub=SMOKE 6+SONIC_BOOM[mini] 1` → `ELECTRIC_SPARK 12; sub=ITEM_CRACK[IRON_INGOT] 5` | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.basic.dagger.v1` | DAGGER 기본 공격 | `ARC r=2.5 a=60` | `DUST[#B0BEC5, s=0.5] 5; sub=SWEEP_ATTACK[mini] 1` → `ENCHANTED_HIT 4; finisher=DAMAGE_INDICATOR 2+DUST[#8B0000] 6` | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.basic.blunt.v1` | MACE 기본 공격 | `ARC r=3.2 a=80` | `DUST[#37474F, s=1.0] 8 t=6` → `DUST_PLUME 6` → `DUST_PLUME 10[ring r=1.5]; sub=BLOCK_CRACK[POLISHED_ANDESITE] 16` | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.basic.staff.v1` | STAFF 기본 공격 | `RAY r=24 step=0.4` | `DUST[#AB47BC, s=0.8] 8+END_ROD 1 t=4` → `GLOW 2; sub=DUST[#8E24AA, s=0.6] 6[spiral r=0.3]` → `DUST_TRANSITION[#AB47BC->#E1BEE7] 14; sub=WITCH 8` | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.basic.pickaxe.v1` | PICKAXE 기본 공격 | `ARC r=3.0 a=45` | `CRIT 8` → `ELECTRIC_SPARK 10; sub=ITEM_CRACK[IRON_PICKAXE] 4; mineFallback=BLOCK_CRACK[TARGET]` | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.basic.trident.v1` | TRIDENT 기본 공격 | `THRUST r=3.6 w=0.6` | `DUST[#00ACC1, s=0.8] 10; sub=BUBBLE_POP 6` → `DUST_TRANSITION[#00E5FF->#1A237E] 12; sub=SPLASH 8` | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.basic.unarmed.v1` | UNARMED 기본 공격 | `ARC r=1.8 a=60` | `CLOUD 2; sub=CRIT 4` → `DAMAGE_INDICATOR 1; finisher=DUST[#FFB300] 8+DUST_PLUME 8` | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |

### 무기 액티브 40개

| 스킬 ID | 스킬 | 형태 | 바닐라 파티클·표식 | 신규 제작 | 근거 |
| --- | --- | --- | --- | --- | --- |
| `ws.sword.guard_cut.v1` | 받아치기 베기 | `ARC r=3.5 a=80` | `DUST[#80DEEA] 12 t=4` → `SWEEP_ATTACK 1; sub=CRIT 14` → `ELECTRIC_SPARK 16; parrySuccess=FLASH 1` | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.sword.rally_lunge.v1` | 집결 돌진 | `PATH r=5.0 w=1.0` | `DUST[#FFD700] 10+CLOUD 6 t=3` → `SWEEP_ATTACK 3; sub=CRIT 20[trail]` → `DUST_PLUME 12[ring r=2.0]` · MARK[DUST[#FF9100] 8 t=100] | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.sword.turning_guard.v1` | 선회 방벽 | `RING r=3.0` | `SWEEP_ATTACK 4[cross]; sub=DUST_TRANSITION[#00E5FF->#0077C2] 28` → `ENCHANTED_HIT 16[orbit r=1.0 t=20]` | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.sword.focused_duel.v1` | 결투 표식 | `RAY r=12 max=1` | `DUST[#D50000, s=0.6] 18[tether]` · DUEL_RING[DUST[#D50000] 16 t=160] | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.axe.cleaving_charge.v1` | 쪼개는 축력 | `ARC r=3.8 a=85` | `DUST[#C62828] 14+LAVA 1 t=8` → `SWEEP_ATTACK 1; sub=DUST_PLUME 12` → `BLOCK_CRACK[IRON_BLOCK] 10` · DEF_DOWN[DUST[#D50000] 8 t=120] | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.axe.execution_arc.v1` | 처형 호 | `ARC r=4.0 a=110` | `DUST[#4A148C] 16 t=6` → `DUST_TRANSITION[#880E4F->#B71C1C] 32+SWEEP 3` → `execute=FLASH 1+BLOCK_CRACK[NETHER_WART_BLOCK] 30` | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.axe.hook_sweep.v1` | 갈고리 휩쓸기 | `CONE r=4 a=120` | `DUST[#616161] 24[spiral-in]; sub=SWEEP 1` → `pull=DUST_PLUME 8[per target]` | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.axe.resolute_hew.v1` | 버티는 참격 | `ARC r=3.8 a=80` | `BLOCK_CRACK[ANVIL] 12+ENCHANTED_HIT 20 t=6` → `CRIT 18` → `BLOCK_CRACK[COBBLESTONE] 16[line r=4]` | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.bow.pin_shot.v1` | 고정 사격 | `RAY r=32` | `BLOCK_CRACK[OAK_SAPLING] 8+CRIT 8[spiral]` → `BLOCK_CRACK[MANGROVE_ROOTS] 14` · ROOT[t=24] | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.bow.barbed_rain.v1` | 가시비 | `CYLINDER r=4` | `CLOUD 8[vertical h=10] t=6` → `DUST[#880E4F] 25[5-arrows rain]` → `BLOCK_CRACK[REDSTONE_BLOCK] 12` · BLEED | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.bow.piercing_lane.v1` | 관통선 | `LINE r=28 w=0.8` | `END_ROD 12+DUST[#00E5FF] 36[beam]` → `FLASH 1+SONIC_BOOM[mini] 1[per target]` | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.bow.rescue_flare.v1` | 구조 신호 화살 | `DOME r=4` | `DUST[#76FF03] 16[parabola]` → `DUST[#00E676] 24[ring]+COMPOSTER 6[rise t=120]` | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.crossbow.breach_bolt.v1` | 파쇄 볼트 | `RAY r=32` | `DUST[#FF3D00] 20+ELECTRIC_SPARK 10` → `BLOCK_CRACK[NETHERITE_BLOCK] 16+CRIT 15` | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.crossbow.magazine_volley.v1` | 탄창 일제사 | `RAY r=30` | `CRIT 10+SMALL_FLAME 3[3-bursts interval=3]` → `SNOWFLAKE 14` · SLOW[t=60] | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.crossbow.suppressive_bolt.v1` | 제압 볼트 | `CYLINDER r=3` | `DUST[#455A64] 12[trail]` → `CAMPFIRE_COSY_SMOKE 18+DUST[#7B1FA2] 20[t=100]` | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.crossbow.snap_reload.v1` | 순간 장전 | `SELF` | `DUST[#FFA000] 10+ELECTRIC_SPARK 6` | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.dagger.shadowstep.v1` | 그림자 걸음 베기 | `PATH r=3 then ARC` | `SQUID_INK 8+DUST[#212121] 10` → `SWEEP_ATTACK 1; sub=CRIT 14` → `DAMAGE_INDICATOR 1` | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.dagger.venom_flurry.v1` | 맹독 난무 | `ARC r=2.8 a=65` | `DUST[#00E676] 30+SWEEP 5[fast interval=2]` → `ENTITY_EFFECT[green] 16` · POISON[t=100] | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.dagger.hemorrhage_cut.v1` | 개방 상처 | `ARC r=2.9 a=70` | `DUST[#B71C1C] 14` → `BLOCK_CRACK[REDSTONE_BLOCK] 6..30[bleed-scale]` | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.dagger.fading_feint.v1` | 이탈 기만 | `PATH r=4.0 back` | `CLOUD 12+DUST[#E0E0E0] 10[decoy]` → `ENCHANTED_HIT 8[buff t=40]` | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.blunt.quake_break.v1` | 지진 파쇄 | `CONE r=3.0 a=120` | `DUST[#795548] 12 t=6` → `BLOCK_CRACK[DEEPSLATE] 32+DUST_PLUME 24[ring]` · AIRBORNE[SWEEP_VERT 1 t=16] | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.blunt.shattering_guard.v1` | 분쇄 강타 | `ARC r=3.6 a=75` | `DUST[#263238] 18 t=8` → `CRIT 20+SONIC_BOOM[mini] 1` → `DUST[#AA00FF] 16[shatter]` · VULN[t=120] | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.blunt.bulwark_strike.v1` | 버팀 타격 | `ARC r=3.4 a=80` | `DUST[#CFD8DC] 12` → `BLOCK_CRACK[GRANITE] 14[shield-plane]` | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.blunt.resonance_bell.v1` | 공명 종타 | `RING r=5.0` | `DUST[#FFD54F] 40+SONIC_BOOM[mini] 2[ring]` → `highBreak=FLASH 1` | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.staff.ember_orb.v1` | 잔불 구체 | `RAY r=24 to DOME` | `FLAME 12[spiral] t=6` → `LAVA 1+FLAME 6+SMOKE 4` → `FLAME 24+EXPLOSION 1+SMALL_FLAME 6[t=60]` · BURN | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.staff.purifying_field.v1` | 정화장 | `DOME r=4.0` | `DUST[#00E676] 32[ring]+COMPOSTER 8+END_ROD 8[t=100]` | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.staff.frost_ring.v1` | 냉각 고리 | `RING r=4.0` | `SNOWFLAKE 36+DUST[#80D8FF] 28; center=ICE 16` · SLOW[t=80]+ROOT[center t=16] | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.staff.chain_spark.v1` | 연쇄 전류 | `CHAIN r=24 jump=6` | `ELECTRIC_SPARK 16+DUST[#00B0FF] 12` → `ELECTRIC_SPARK 12[between 4 targets]` | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.pickaxe.armor_drill.v1` | 장갑 천공 | `THRUST r=3.2` | `ELECTRIC_SPARK 14[spiral]` → `CRIT 8 then BLOCK_CRACK[IRON_BLOCK] 12` | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.pickaxe.fault_line.v1` | 단층선 | `LINE r=8.0 w=1.0` | `BLOCK_CRACK[DEEPSLATE] 48+DUST_PLUME 16[line]` → `CRIT 12[per target]` | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.pickaxe.expose_seam.v1` | 약층 노출 | `THRUST r=3.0` | `DUST[#FFD600] 10` → `DUST_TRANSITION[#FFD600->#FF6D00] 14` · MARK[t=120] | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.pickaxe.anchor_breaker.v1` | 고정점 파쇄 | `ARC r=3.2 a=60` | `DUST[#3E2723] 16 t=6` → `CRIT 16` → `FLASH 1+BLOCK_CRACK[OBSIDIAN] 20` | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.trident.cast_recall.v1` | 공명 투창/회수 전류 | `RAY then LINE` | `DUST[#00E5FF] 18+BUBBLE 10; recall=ELECTRIC 24` → `ELECTRIC_SPARK 12[ground]` | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.trident.anchor_thrust.v1` | 정박 찌르기 | `THRUST r=3.8` | `DUST[#1A237E] 16` → `DUST_PLUME 10; markHit=BUBBLE_COLUMN_UP 12` | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.trident.returning_crescent.v1` | 회귀 초승달 | `ARC_PATH r=12` | `DUST[#80DEEA] 20+WATER_WAKE 12[boomerang]` → `SPLASH 8[2-hits per target]` | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.trident.current_cage.v1` | 전류 우리 | `DOME r=4.0` | `ELECTRIC_SPARK 32[ring]+DUST[#00B0FF] 24[t=80]` | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.unarmed.slip_counter.v1` | 흘리기 반격 | `THRUST r=2.0` | `CLOUD 4` → `SWEEP_ATTACK[mini] 1+CRIT 16` → `DUST[#FFD700] 8[absorb]` | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.unarmed.breaker_rush.v1` | 파쇄 연타 | `ARC r=2.2 a=60` | `DUST[#FFA000] 24+DUST_PLUME 4[4-bursts]` → `BLOCK_CRACK[CRACKED_STONE_BRICKS] 14` | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.unarmed.guard_intercept.v1` | 가로막기 | `LINE r=3.0` | `DUST[#FFC107] 14[tether]` → `ENCHANTED_HIT 12[barrier t=40]` | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.unarmed.centered_stance.v1` | 중심 자세 | `RING r=1.5` | `DUST[#ECEFF1] 16[converge]` → `DUST[#CFD8DC] 20[circle t=100]` | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |

### 공용 액티브 10개

| 스킬 ID | 스킬 | 형태 | 바닐라 파티클·표식 | 신규 제작 | 근거 |
| --- | --- | --- | --- | --- | --- |
| `ws.common.field_bandage.v1` | 전투 붕대 | `SELF` | `DUST[#FAFAFA] 12[spiral channel=25]` → `COMPOSTER 10+BLOCK_CRACK[NETHERRACK] 4` | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.common.quick_purify.v1` | 신속 정화 | `SELF` | `DUST[#80D8FF] 10[channel=20]` → `WITCH 16[dispel outwards]` | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.common.ap_stim.v1` | 행동 자극 | `SELF` | `ELECTRIC_SPARK 8[instant]` → `SMALL_FLAME 2[feet per step t=100]` | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.common.threat_ping.v1` | 위협 지목 | `RAY r=24` | `DUST[#FF1744] 24[beam]` → `DUST[#D50000] 16[reverse-triangle t=120]` | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.common.guard_step.v1` | 방어 보법 | `PATH r=1.5` | `DUST_PLUME 8[feet slide]` → `DUST[#9E9E9E] 10[torso t=16]` | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.common.break_call.v1` | 파쇄 지시 | `CONE r=12` | `DUST[#FFD700] 16[horn-wave]` → `BLOCK_CRACK[CRACKED_STONE_BRICKS] 12[t=80]` | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.common.rescue_line.v1` | 구조 견인선 | `LINE r=8` | `ITEM_CRACK[CHAIN] 16+DUST[#E0E0E0] 16` → `CLOUD 6[destination landing]` | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.common.emergency_cover.v1` | 임시 엄폐 | `WALL w=3 h=1.8` | `BLOCK_CRACK[IRON_BARS] 20+DUST_PLUME 8` → `DUST[#78909C] 24[plane t=240]` | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.common.shared_breath.v1` | 함께 숨쉬기 | `RING r=5` | `DUST_TRANSITION[#80CBC4->#E0F2F1] 30` → `END_ROD 4[per party member]` | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.common.control_break.v1` | 억제 해제 | `SELF` | `BLOCK_CRACK[IRON_CHAIN] 20[burst]` → `FLASH 1+CRIT 14` | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |

### 상황형 공용 4개

| 스킬 ID | 스킬 | 형태 | 바닐라 파티클·표식 | 신규 제작 | 근거 |
| --- | --- | --- | --- | --- | --- |
| `ws.context.rescue.v1` | 빈사 구조 | `LINE r=2.0` | `DUST[#FFD54F] 8[tether]+COMPOSTER 12[circle fill]` → `END_ROD 16[pillar]+VILLAGER_HAPPY 12` | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.context.field_repair.v1` | 야전 수리 | `SELF` | `ELECTRIC_SPARK 6+DUST[#FFB300] 8[t=40]` → `ENCHANTED_HIT 10` | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.context.sample.v1` | 표본 채취 | `RAY r=2.5` | `DUST_TRANSITION[#7B1FA2->#00E5FF] 14[spiral-in]` → `GLOW 6` | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |
| `ws.context.ammo_share.v1` | 탄약 전달 | `LINE r=3.0` | `DUST[#FFE082] 10[tether]` | 없음 | [VFX-DATA](<../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>) |

## 적 행동과 보스 패턴

행동별 범위와 방향은 바닐라 입자·블록 디스플레이로 표시하고 대응 문자와 시간을 액션바에 함께 띄운다. 일반 적의 표식 형태는 행동 데이터와 공통 전조 규칙을 대조해 적었다. [UX](<../10 기술과 운영/UX 통합 GUI·HUD·접근성 기획서.md>) · [행동 데이터](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/skills/entity-actions.json>)

### 적 행동 69개

| 콘텐츠 ID | 행동·패턴 ID | 바닐라 표식에 담을 정보 | 대응 태그 | 보조 엔티티 | 신규 제작 | 근거 |
| --- | --- | --- | --- | --- | --- | --- |
| `EN-D1-01` | `ED10-HUNGRY-CLAW` | 전방 호 | `DODGE, GUARD, PARRY, DISTANCE` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D1-02` | `ED10-FLANK-LEAP` | 도약 방향과 착지 원 | `SIDE_MOVE, DODGE, PARRY` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D11-01` | `ED20-WEAKEN-CLAW` | 전방 타격 경계와 상태 문자 | `DODGE, GUARD, PARRY, DISTANCE` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D11-02` | `ED20-TOXIN-DART` | 투사체 방향과 상태 문자 | `COVER, DODGE, GUARD, PROJECTILE_CLEAR` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D12-01` | `ED20-THERMAL-CORE` | 낙하 지점 원 | `LEAVE_AREA, INTERRUPT, COOLING` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D12-02` | `ED20-REVERSE-CARAPACE` | 방향·약점 표시 | `FLANK, BAIT, STATUS, HOLD_ATTACK` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D13-01` | `ED20-HEMATIC-LEAP` | 도약·착지점과 상태 문자 | `DODGE, PARRY, MOBILITY, CLEANSE` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D13-02` | `ED20-STATUS-AMPLIFY` | 약화 지속 상태 문자 | `INTERRUPT, BREAK, COVER, CLEANSE` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D14-01` | `ED20-EXECUTION-SLAM` | 구조 대상 주변 위험 경계 | `DODGE, PARRY, TAUNT, INTERRUPT` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D14-02` | `ED20-BIND-LINE` | 직선 경계와 상태 문자 | `SIDE_MOVE, COVER, PARRY, ALLY_INTERRUPT` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D15-01` | `ED20-ALTERNATING-BARRIER` | 공격 축 교대 문자 | `SWAP_AXIS, FLANK, BREAK, TARGET_SWAP` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D15-02` | `ED20-AUGMENT-SIGNAL` | 연결된 아군 적과 효과 문자 | `FOCUS_OWNER, SEPARATE, INTERRUPT, COVER` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D16-01` | `ED20-BURROW-BURST` | 땅속 이동 방향과 출현점 | `LEAVE_PATH, ATTACK_EXIT, EARLY_BREAK` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D16-02` | `ED20-THERMAL-SHARD` | 지면 3갈래 직선 | `SAFE_GAP, GUARD, RANGED, COOLING` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D17-01` | `ED20-SILENCE-WAVE` | 넓은 직선 경계와 상태 문자 | `LEAVE_LINE, COVER, INTERRUPT, NON_SKILL` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D17-02` | `ED20-DISARM-CUT` | 전방 타격 경계와 상태 문자 | `DODGE, PARRY, GUARD, UNARMED_OFFHAND` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D18-E01` | `ED20-SUTURE-LINK` | 대상 플레이어 연결선 | `MAINTAIN_DISTANCE, COVER, INTERRUPT` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D18-E01` | `ED20-STATUS-TRANSFER` | 복제한 상태 문자와 다음 공격 방향 | `READ_ICON, PLAYER_SWAP, CLEANSE` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D18-E01` | `ED20-CLING-TRAIL` | 이동 궤적과 지면 경계 | `SEPARATE_PATH, RANGED, SHORT_ENTRY` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D18-E02` | `ED20-BLOCKING-CHORUS` | 원형 경계와 상태 문자 | `LEAVE_AREA, COVER, INTERRUPT` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D18-E02` | `ED20-SILENT-FOLLOWER` | 소환 위치 표식 | `KILL_CHILD, FOCUS_OWNER, BAIT_OUT` | `ENT-D18-SILENT-FOLLOWER` | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D18-E02` | `ED20-HIVE-RUPTURE` | 브레이크 임계 경고와 파동 경계 | `RANGED_BREAK, DODGE, FAST_GROGGY` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D19-E01` | `ED20-ESCORT-LINK` | 적 간 연결선 | `KILL_LINKED, SEPARATE, BREAK_OWNER` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D19-E01` | `ED20-FRONT-CARAPACE` | 방향별 브레이크 표시 | `FLANK, BAIT, RANGED_ANGLE` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D19-E01` | `ED20-RESCUER-CHARGE` | 돌진 직선 | `ROLE_SWAP, PARRY, SIDE_DODGE, INTERRUPT` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D2-01` | `ED10-BONE-ARROW` | 투사체 직선 | `COVER, DODGE, GUARD, PROJECTILE_CLEAR` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D20-A01` | `ED20-SUMMON-TOXIN-SPRAY` | 방사형 투사체 경계 | `LEAVE_AREA, CLEANSE, KILL_CHILD` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D20-A02` | `ED20-SUMMON-THERMAL-WAVE` | 직선 파동 | `SIDE_DODGE, COOLING, KILL_CHILD` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D20-A03` | `ED20-SUMMON-NEURAL-BLOCK` | 직선 경계와 상태 문자 | `COVER, INTERRUPT, KILL_CHILD` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D20-A04` | `ED20-SUMMON-HEMATIC-LEAP` | 도약·착지점과 상태 문자 | `DODGE, PARRY, KILL_CHILD` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D21-01` | `ED50-CORRUPTION-TRAIL` | 이동 궤적과 지면 경계 | `BAIT_EDGE, RANGED, INTERRUPT` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D21-01` | `ED50-CARRIER-BURST` | 체력 임계 경고와 폭발 범위 | `DISTANCE, GUARD, PURIFY_BEFORE_KILL` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D22-01` | `ED50-MIMIC-MUTATION` | 사건 변이 문자 | `SWAP_AXIS, POSITION, BREAK` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D22-01` | `ED50-BACKSTEP-CUT` | 돌진 경로와 베기 방향 | `FACE_TARGET, DODGE, AREA` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D23-01` | `ED50-PURIFY-DRAIN` | 시설 연결선과 채널 시간 | `LINE_BREAK, INTERRUPT, SEPARATE` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D23-01` | `ED50-PARASITE-LEAP` | 도약·착지점과 상태 문자 | `DODGE, GUARD, KNOCKBACK` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D24-01` | `ED50-LEDGER-MARK` | 대상 추적 표시 | `ROLE_SWAP, BAIT, BREAK` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D24-01` | `ED50-SIEGE-RAM` | 시설을 향한 공성 경로 | `SIDE_DODGE, PARRY, TAUNT_BEACON` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D27-01` | `ED50-PURIFY-JAM` | 시설 연결선과 채널 시간 | `DAMAGE, INTERRUPT, REPOSITION` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D28-E01` | `ED50-MUTATION-ATLAS` | 서로 다른 두 변이 문자 | `READ_AXES, FOCUS_BREAK, SWAP_AXIS` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D31-01` | `ED50-HEAVY-CHANNEL` | 중단 채널과 실패 위험 경계 | `BREAK, REAR_WEAKNESS, SIGNAL_STAKE` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D31-01` | `ED50-REAR-VENT` | 방향별 브레이크 표시 | `POSITION_SWAP, RANGED, TAUNT` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D33-01` | `ED50-FACILITY-BORE` | 시설에 닿는 공성 경계 | `TAUNT, INTERRUPT, KILL_SOURCE` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D34-01` | `ED50-PARRY-ADAPT` | 반복 반격 내성 표시 | `METHOD_SWAP, DODGE_ATTACK, STATUS_CONVERT` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D37-01` | `ED50-SUTURE-BREAK` | 브레이크 회복 채널 | `FOCUS_OWNER, INTERRUPT, SEPARATE` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D38-E01` | `ED50-PHASE-RESET` | 페이즈 전환과 브레이크 상태 | `PREPHASE_BURST, POSTPHASE_METHOD_SWAP` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D38-E01` | `ED50-PHASE-SHELL` | 전후 약점 교대 문자 | `POSITION, PENETRATION, BREAK` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D4-01` | `ED10-GROUND-SMASH` | 지면 부채꼴 경계 | `DODGE, GUARD_AP, PARRY, INTERRUPT` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D4-02` | `ED10-RESONANCE-BLAST` | 폭발 위치 경계 | `LEAVE_AREA, COVER, KILL_SOURCE` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D41-01` | `ED50-AUGMENT-HERALD` | 임시 적 증강 문자 | `COUNTER_AXIS, INTERRUPT, FOCUS_OWNER` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D44-01` | `ED50-SPLIT-TARGET` | 대상과 교체 위치 표식 | `BAIT_TARGET, BLOCK, BREAK` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D46-E01` | `ED50-BOSS-ECHO` | 복제 보스 패턴의 방향·경계 | `LEARNED_RESPONSE, BREAK, COVER` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D47-01` | `ED50-RELAY-SEVER` | 중계 장치 연결선과 채널 | `INTERRUPT, BYPASS_LINE, PORTABLE_RELAY` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D49-E01` | `ED50-COLLAPSE-GATE` | 두 축의 대응 문자 | `PREP_PUBLISHED_AXES, FOCUS_THIRD, SEPARATE` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D5-01` | `ED10-TOXIC-BITE` | 전방 타격 경계와 상태 문자 | `DODGE, GUARD, PURIFY, RESIST` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D6-01` | `ED10-PULL-LINE` | 끌어오는 직선 | `SIDE_DODGE, PARRY, COVER` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D6-02` | `ED10-DIVE` | 급강하 방향과 착지 원 | `DODGE, RANGED_BURST, BAIT` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D7-01` | `ED10-FRONT-GUARD` | 정면 방어 호 | `FLANK, STATUS, BREAK, RANGED_ANGLE` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D7-02` | `ED10-WEAKEN-ORB` | 투사체 방향과 상태 문자 | `DODGE, PROJECTILE_CLEAR, INTERRUPT` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D8-E01` | `ED10-ECHO-COMBO` | 연속 근접 타격 경계 | `DODGE_THEN_EXIT, GUARD, INTERRUPT` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D8-E01` | `ED10-TRACK-CHARGE` | 추적 돌진 방향 | `PARRY, SIDE_DODGE, COVER` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D8-E01` | `ED10-RESONANCE-MARK` | 해제 대상 표식 | `ALLY_HIT, SPACING` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D9-E01` | `ED10-CHILL-SHOT` | 투사체 방향과 상태 문자 | `COVER, DODGE, GUARD, PURIFY` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D9-E01` | `ED10-LINE-BARRAGE` | 3갈래 탄막 경계 | `SAFE_LANE, INTERRUPT` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-D9-E01` | `ED10-ESCORT-SIGNAL` | 소환 예정 위치 표식 | `PREOCCUPY_SPAWN, AREA_DAMAGE, FOCUS_OWNER` | `EN-D1-01`, `EN-D2-01` | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-F50-A01` | `ED50-CALIBRATION-INTRUDE` | 말뚝 연결선과 채널 | `INTERRUPT, KILL_CHILD, REPOSITION` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-F50-A02` | `ED50-OUTPUT-SABOTAGE` | 출력 방해 대상 표식 | `KILL_CHILD, INTERRUPT, OUTPUT_GUARD` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-F50-A03` | `ED50-ECHO-PROJECTILE` | 복제 투사체 방향 | `DODGE, COVER, PROJECTILE_CLEAR` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |
| `EN-F50-A04` | `ED50-SIEGE-NODE` | 정지 시설 표식 | `KILL_CHILD, TAUNT, BREAK` | — | 없음 | [행동 원장](<../06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>) |

### 보스 패턴 48개

| 콘텐츠 ID | 행동·패턴 ID | 바닐라 표식에 담을 정보 | 대응 태그 | 보조 엔티티 | 신규 제작 | 근거 |
| --- | --- | --- | --- | --- | --- | --- |
| `BOSS-D10` | `B10-SWIPE` | 0.65초, 전방 130도 5블록 | `PATTERN_RESPONSE, POSITION` | — | 없음 | [BOSS D10](<../07 보스/BOSS Day 10 공명 추적체 기획서.md>) |
| `BOSS-D10` | `B10-CHARGE` | 1.00초 직선 18블록 | `PATTERN_RESPONSE, POSITION` | — | 없음 | [BOSS D10](<../07 보스/BOSS Day 10 공명 추적체 기획서.md>) |
| `BOSS-D10` | `B10-PULSE_MARK` | 대상 링 1.10초 후 폭발 | `PATTERN_RESPONSE, POSITION` | — | 없음 | [BOSS D10](<../07 보스/BOSS Day 10 공명 추적체 기획서.md>) |
| `BOSS-D10` | `B10-SHARD_VOLLEY` | 0.85초, 파편 5개 | `PATTERN_RESPONSE, POSITION` | — | 없음 | [BOSS D10](<../07 보스/BOSS Day 10 공명 추적체 기획서.md>) |
| `BOSS-D10` | `B10-ANCHOR_SIPHON` | 말뚝 1개 선택, 6초 채널 | `PATTERN_RESPONSE, POSITION` | — | 없음 | [BOSS D10](<../07 보스/BOSS Day 10 공명 추적체 기획서.md>) |
| `BOSS-D10` | `B10-SPLIT_LANCE` | 1.00초 뒤 직선 2~3개 | `PATTERN_RESPONSE, POSITION` | — | 없음 | [BOSS D10](<../07 보스/BOSS Day 10 공명 추적체 기획서.md>) |
| `BOSS-D10` | `B10-ECHO_CALL` | 지점 2개 1.20초 전조 | `PATTERN_RESPONSE, POSITION` | — | 없음 | [BOSS D10](<../07 보스/BOSS Day 10 공명 추적체 기획서.md>) |
| `BOSS-D10` | `B10-ADAPTIVE_CRASH` | 갑피 계열 표시 후 0.90초 부채꼴 | `PATTERN_RESPONSE, POSITION` | — | 없음 | [BOSS D10](<../07 보스/BOSS Day 10 공명 추적체 기획서.md>) |
| `BOSS-D10` | `B10-TRIPLE_PURSUIT` | 0.65초 직선 돌진 3회, 회당 방향 재선정 | `PATTERN_RESPONSE, POSITION` | — | 없음 | [BOSS D10](<../07 보스/BOSS Day 10 공명 추적체 기획서.md>) |
| `BOSS-D10` | `B10-COLLAPSE_RING` | 안·밖 안전 영역 1.20초, 2회 교대 | `PATTERN_RESPONSE, POSITION` | — | 없음 | [BOSS D10](<../07 보스/BOSS Day 10 공명 추적체 기획서.md>) |
| `BOSS-D10` | `B10-CORE_OVERLOAD` | 5초 채널, 핵 3개 노출 | `PATTERN_RESPONSE, POSITION` | — | 없음 | [BOSS D10](<../07 보스/BOSS Day 10 공명 추적체 기획서.md>) |
| `BOSS-D10` | `B10-FINAL_PULSE` | HP 10% 최초 1회, 전장 4분할 | `PATTERN_RESPONSE, POSITION` | — | 없음 | [BOSS D10](<../07 보스/BOSS Day 10 공명 추적체 기획서.md>) |
| `BOSS-D20` | `B20-TOXIC_INCISE` | 0.80초 녹색 좌우 절개선 | `PATTERN_RESPONSE, POSITION` | — | 없음 | [BOSS D20](<../07 보스/BOSS Day 20 신경 접합체 기획서.md>) |
| `BOSS-D20` | `B20-THERMAL_GRID` | 1.20초 바닥 격자, 2회 교대 | `PATTERN_RESPONSE, POSITION` | — | 없음 | [BOSS D20](<../07 보스/BOSS Day 20 신경 접합체 기획서.md>) |
| `BOSS-D20` | `B20-HEMATIC_LASH` | 0.75초 대상-보스 직선 | `PATTERN_RESPONSE, POSITION` | — | 없음 | [BOSS D20](<../07 보스/BOSS Day 20 신경 접합체 기획서.md>) |
| `BOSS-D20` | `B20-TISSUE_SWEEP` | 0.70초 전방 150도 6블록 | `PATTERN_RESPONSE, POSITION` | — | 없음 | [BOSS D20](<../07 보스/BOSS Day 20 신경 접합체 기획서.md>) |
| `BOSS-D20` | `B20-SILENCE_CHORUS` | 1.35초 120도 음파 부채꼴 | `PATTERN_RESPONSE, POSITION` | — | 없음 | [BOSS D20](<../07 보스/BOSS Day 20 신경 접합체 기획서.md>) |
| `BOSS-D20` | `B20-GRAFT_CULTURE` | 생성점 2개 1.20초 표시 | `PATTERN_RESPONSE, POSITION` | — | 없음 | [BOSS D20](<../07 보스/BOSS Day 20 신경 접합체 기획서.md>) |
| `BOSS-D20` | `B20-RESCUE_TRACE` | 구조자에게 1.10초 추적선 | `PATTERN_RESPONSE, POSITION` | — | 없음 | [BOSS D20](<../07 보스/BOSS Day 20 신경 접합체 기획서.md>) |
| `BOSS-D20` | `B20-NEURAL_FAN` | 0.95초 3갈래 선 | `PATTERN_RESPONSE, POSITION` | — | 없음 | [BOSS D20](<../07 보스/BOSS Day 20 신경 접합체 기획서.md>) |
| `BOSS-D20` | `B20-MULTI_REACTION` | 1.50초 후 독·열·혈 3영역 중 2개 활성 | `PATTERN_RESPONSE, POSITION` | — | 없음 | [BOSS D20](<../07 보스/BOSS Day 20 신경 접합체 기획서.md>) |
| `BOSS-D20` | `B20-BIO_RING` | 안·밖·안 3회, 각 1.05초 | `PATTERN_RESPONSE, POSITION` | — | 없음 | [BOSS D20](<../07 보스/BOSS Day 20 신경 접합체 기획서.md>) |
| `BOSS-D20` | `B20-CORE_UNSPLICE` | 6초 채널, 접합핵 3개 노출 | `PATTERN_RESPONSE, POSITION` | — | 없음 | [BOSS D20](<../07 보스/BOSS Day 20 신경 접합체 기획서.md>) |
| `BOSS-D20` | `B20-FINAL_SUTURE` | HP 12% 최초 1회, 4분할 안전 구역 | `PATTERN_RESPONSE, POSITION` | — | 없음 | [BOSS D20](<../07 보스/BOSS Day 20 신경 접합체 기획서.md>) |
| `BOSS-D30` | `B30-CORRUPT_CUT` | 0.85초 부채꼴 | `PATTERN_RESPONSE, POSITION` | — | 없음 | [BOSS D30](<../07 보스/BOSS Day 30 오염 섭식핵 기획서.md>) |
| `BOSS-D30` | `B30-FEED_LINE` | 1.20초 보스-웅덩이 선 | `PATTERN_RESPONSE, POSITION` | — | 없음 | [BOSS D30](<../07 보스/BOSS Day 30 오염 섭식핵 기획서.md>) |
| `BOSS-D30` | `B30-RIFT_SPORE` | 1.10초 지점 2개 | `PATTERN_RESPONSE, POSITION` | — | 없음 | [BOSS D30](<../07 보스/BOSS Day 30 오염 섭식핵 기획서.md>) |
| `BOSS-D30` | `B30-HIDE_SWEEP` | 0.75초 160도 | `PATTERN_RESPONSE, POSITION` | — | 없음 | [BOSS D30](<../07 보스/BOSS Day 30 오염 섭식핵 기획서.md>) |
| `BOSS-D30` | `B30-MUTATION_SHIFT` | 1.4초 변이 아이콘 2개 | `PATTERN_RESPONSE, POSITION` | — | 없음 | [BOSS D30](<../07 보스/BOSS Day 30 오염 섭식핵 기획서.md>) |
| `BOSS-D30` | `B30-SPLIT_VOLLEY` | 1.0초 4갈래 | `PATTERN_RESPONSE, POSITION` | — | 없음 | [BOSS D30](<../07 보스/BOSS Day 30 오염 섭식핵 기획서.md>) |
| `BOSS-D30` | `B30-PURIFY_JAM` | 1.5초 출력원 연결 | `PATTERN_RESPONSE, POSITION` | — | 없음 | [BOSS D30](<../07 보스/BOSS Day 30 오염 섭식핵 기획서.md>) |
| `BOSS-D30` | `B30-CLING_CHASE` | 1.1초 대상 경로 | `PATTERN_RESPONSE, POSITION` | — | 없음 | [BOSS D30](<../07 보스/BOSS Day 30 오염 섭식핵 기획서.md>) |
| `BOSS-D30` | `B30-PURIFY_BACKFLOW` | 1.5초 정화 출력 역링 | `PATTERN_RESPONSE, POSITION` | — | 없음 | [BOSS D30](<../07 보스/BOSS Day 30 오염 섭식핵 기획서.md>) |
| `BOSS-D30` | `B30-TRIPLE_RIFT` | 1.2초 균열 3개 | `PATTERN_RESPONSE, POSITION` | — | 없음 | [BOSS D30](<../07 보스/BOSS Day 30 오염 섭식핵 기획서.md>) |
| `BOSS-D30` | `B30-CORE_SEPARATION` | 7초 채널, 핵 3개 | `PATTERN_RESPONSE, POSITION` | — | 없음 | [BOSS D30](<../07 보스/BOSS Day 30 오염 섭식핵 기획서.md>) |
| `BOSS-D30` | `B30-FINAL_FEED` | HP 10% 최초 1회, 4구역 | `PATTERN_RESPONSE, POSITION` | — | 없음 | [BOSS D30](<../07 보스/BOSS Day 30 오염 섭식핵 기획서.md>) |
| `BOSS-D40` | `B40-FRACTURE_SLAM` | 1.15초 십자 | `PATTERN_RESPONSE, POSITION` | — | 없음 | [BOSS D40](<../07 보스/BOSS Day 40 공진 파괴자 기획서.md>) |
| `BOSS-D40` | `B40-RESONANCE_CHANNEL` | 6초 채널 | `PATTERN_RESPONSE, POSITION` | — | 없음 | [BOSS D40](<../07 보스/BOSS Day 40 공진 파괴자 기획서.md>) |
| `BOSS-D40` | `B40-LOCK_RING` | 1.30초 안/밖 | `PATTERN_RESPONSE, POSITION` | — | 없음 | [BOSS D40](<../07 보스/BOSS Day 40 공진 파괴자 기획서.md>) |
| `BOSS-D40` | `B40-SHARD_FIRE` | 1.0초 직선 5개 | `PATTERN_RESPONSE, POSITION` | — | 없음 | [BOSS D40](<../07 보스/BOSS Day 40 공진 파괴자 기획서.md>) |
| `BOSS-D40` | `B40-PARRY_LEARN` | 0.85초 돌진 | `PATTERN_RESPONSE, POSITION` | — | 없음 | [BOSS D40](<../07 보스/BOSS Day 40 공진 파괴자 기획서.md>) |
| `BOSS-D40` | `B40-HALF_COLLAPSE` | 5초 채널 | `PATTERN_RESPONSE, POSITION` | — | 없음 | [BOSS D40](<../07 보스/BOSS Day 40 공진 파괴자 기획서.md>) |
| `BOSS-D40` | `B40-GUARD_CORE` | 핵 2~3개 연결 | `PATTERN_RESPONSE, POSITION` | — | 없음 | [BOSS D40](<../07 보스/BOSS Day 40 공진 파괴자 기획서.md>) |
| `BOSS-D40` | `B40-ALTERNATE_CHANNEL` | 물리/상태 아이콘 5초 | `PATTERN_RESPONSE, POSITION` | — | 없음 | [BOSS D40](<../07 보스/BOSS Day 40 공진 파괴자 기획서.md>) |
| `BOSS-D40` | `B40-TRIPLE_DEMOLISH` | 3단 0.9초 | `PATTERN_RESPONSE, POSITION` | — | 없음 | [BOSS D40](<../07 보스/BOSS Day 40 공진 파괴자 기획서.md>) |
| `BOSS-D40` | `B40-RESONANCE_PRISON` | 대상 주변 핵 3개 1.4초 | `PATTERN_RESPONSE, POSITION` | — | 없음 | [BOSS D40](<../07 보스/BOSS Day 40 공진 파괴자 기획서.md>) |
| `BOSS-D40` | `B40-CORE_OVERDRIVE` | 7초 채널 | `PATTERN_RESPONSE, POSITION` | — | 없음 | [BOSS D40](<../07 보스/BOSS Day 40 공진 파괴자 기획서.md>) |
| `BOSS-D40` | `B40-FINAL_BREAK` | HP 10%, 4선 교대 | `PATTERN_RESPONSE, POSITION` | — | 없음 | [BOSS D40](<../07 보스/BOSS Day 40 공진 파괴자 기획서.md>) |

## 상태이상 21종

전용 입자가 정해진 상태도 바닐라 HUD에 상태 이름·중첩·남은 시간을 표시한다. `TENACITY` 황금 육각 펄스는 상태이상 원장 밖의 제어 저항 연출이다. [상태 데이터](<../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/statuses/season1-statuses.json>)

| 상태 ID | 상태 | 기획 상태 | 바닐라 표시 | 신규 제작 | 근거 |
| --- | --- | --- | --- | --- | --- |
| `STUN` | 기절 | `BASELINE_LOCKED` | `END_ROD + DUST` · 머리 위 기절 별 | 없음 | [STATUS](<../03 전투/STATUS 상태이상 시스템 상세 기획서.md>) · [VFX](<../03 전투/VFX-001 스킬 이펙트 및 시각 효과 상세 기획서.md>) |
| `ROOT` | 속박 | `BASELINE_LOCKED` | `BLOCK_CRACK[MANGROVE_ROOTS] + DUST` · 발목 뿌리 | 없음 | [STATUS](<../03 전투/STATUS 상태이상 시스템 상세 기획서.md>) · [VFX](<../03 전투/VFX-001 스킬 이펙트 및 시각 효과 상세 기획서.md>) |
| `SILENCE` | 침묵 | `BASELINE_LOCKED` | `DUST + ENCHANTED_HIT` · 입가 인장 | 없음 | [STATUS](<../03 전투/STATUS 상태이상 시스템 상세 기획서.md>) · [VFX](<../03 전투/VFX-001 스킬 이펙트 및 시각 효과 상세 기획서.md>) |
| `DISARM` | 무장 해제 | `BASELINE_LOCKED` | `ELECTRIC_SPARK + ITEM_CRACK[IRON_SWORD]` · 손·무기 파편 | 없음 | [STATUS](<../03 전투/STATUS 상태이상 시스템 상세 기획서.md>) · [VFX](<../03 전투/VFX-001 스킬 이펙트 및 시각 효과 상세 기획서.md>) |
| `AIRBORNE` | 공중 띄움 | `BASELINE_LOCKED` | `CLOUD + SWEEP_ATTACK` · 수직 상승 | 없음 | [STATUS](<../03 전투/STATUS 상태이상 시스템 상세 기획서.md>) · [VFX](<../03 전투/VFX-001 스킬 이펙트 및 시각 효과 상세 기획서.md>) |
| `SLEEP` | 수면 | `BASELINE_LOCKED` | 상태 이름·아이콘 또는 대괄호 문자 | 없음 | [STATUS](<../03 전투/STATUS 상태이상 시스템 상세 기획서.md>) |
| `FEAR` | 공포 | `BASELINE_LOCKED` | 상태 이름·아이콘 또는 대괄호 문자 | 없음 | [STATUS](<../03 전투/STATUS 상태이상 시스템 상세 기획서.md>) |
| `TAUNT` | 도발 | `BASELINE_LOCKED` | 상태 이름·아이콘 또는 대괄호 문자 | 없음 | [STATUS](<../03 전투/STATUS 상태이상 시스템 상세 기획서.md>) |
| `SLOW` | 둔화 | `BASELINE_LOCKED` | `SNOWFLAKE + DUST` · 발밑 서리 | 없음 | [STATUS](<../03 전투/STATUS 상태이상 시스템 상세 기획서.md>) · [VFX](<../03 전투/VFX-001 스킬 이펙트 및 시각 효과 상세 기획서.md>) |
| `WEAKNESS` | 약화 | `BASELINE_LOCKED` | 상태 이름·아이콘 또는 대괄호 문자 | 없음 | [STATUS](<../03 전투/STATUS 상태이상 시스템 상세 기획서.md>) |
| `VULNERABLE` | 취약 | `BASELINE_LOCKED` | `DUST_COLOR_TRANSITION` · 몸 둘레 균열 | 없음 | [STATUS](<../03 전투/STATUS 상태이상 시스템 상세 기획서.md>) · [VFX](<../03 전투/VFX-001 스킬 이펙트 및 시각 효과 상세 기획서.md>) |
| `ARMOR_BREAK` | 방어력 감소 | `BASELINE_LOCKED` | `DUST` · 하향 화살표 · VFX 별칭 DEF_DOWN | 없음 | [STATUS](<../03 전투/STATUS 상태이상 시스템 상세 기획서.md>) · [VFX](<../03 전투/VFX-001 스킬 이펙트 및 시각 효과 상세 기획서.md>) |
| `HEAL_REDUCTION` | 받는 회복 감소 | `BASELINE_LOCKED` | 상태 이름·아이콘 또는 대괄호 문자 | 없음 | [STATUS](<../03 전투/STATUS 상태이상 시스템 상세 기획서.md>) |
| `BURN` | 화상 | `BASELINE_LOCKED` | `FLAME + SMALL_FLAME + CAMPFIRE_COSY_SMOKE` · 불과 연기 | 없음 | [STATUS](<../03 전투/STATUS 상태이상 시스템 상세 기획서.md>) · [VFX](<../03 전투/VFX-001 스킬 이펙트 및 시각 효과 상세 기획서.md>) |
| `POISON` | 독 | `BASELINE_LOCKED` | `ENTITY_EFFECT + DUST` · 독 거품 | 없음 | [STATUS](<../03 전투/STATUS 상태이상 시스템 상세 기획서.md>) · [VFX](<../03 전투/VFX-001 스킬 이펙트 및 시각 효과 상세 기획서.md>) |
| `BLEED` | 출혈 | `BASELINE_LOCKED` | `BLOCK_CRACK[REDSTONE_BLOCK] + DUST` · 낙하 파편 | 없음 | [STATUS](<../03 전투/STATUS 상태이상 시스템 상세 기획서.md>) · [VFX](<../03 전투/VFX-001 스킬 이펙트 및 시각 효과 상세 기획서.md>) |
| `FREEZE` | 빙결 | `TEMPLATE_LOCKED` | 상태 이름·아이콘 또는 대괄호 문자 | 없음 | [STATUS](<../03 전투/STATUS 상태이상 시스템 상세 기획서.md>) |
| `BLIND` | 실명 | `TEMPLATE_LOCKED` | 상태 이름·아이콘 또는 대괄호 문자 | 없음 | [STATUS](<../03 전투/STATUS 상태이상 시스템 상세 기획서.md>) |
| `EXHAUSTION` | 탈진 | `TEMPLATE_LOCKED` | 상태 이름·아이콘 또는 대괄호 문자 | 없음 | [STATUS](<../03 전투/STATUS 상태이상 시스템 상세 기획서.md>) |
| `MARK` | 표식 | `BASELINE_LOCKED` | 머리 위 대상 표식과 남은 시간 | 없음 | [STATUS](<../03 전투/STATUS 상태이상 시스템 상세 기획서.md>) |
| `CORRUPTION` | 오염 | `SCRIPTED` | 지면 오염 경계·입자와 오염 문자 | 없음 | [STATUS](<../03 전투/STATUS 상태이상 시스템 상세 기획서.md>) · [VFX](<../03 전투/VFX-001 스킬 이펙트 및 시각 효과 상세 기획서.md>) |

[vfx]: <../03 전투/VFX-001 스킬 이펙트 및 시각 효과 상세 기획서.md>
[vfx_data]: <../03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>
[ux]: <../10 기술과 운영/UX 통합 GUI·HUD·접근성 기획서.md>
[death]: <../02 플레이어 성장/DEATH 사망 시스템 상세 기획서.md>
[entities]: <../06 사건과 적/ENTITY-LIST Season 1 엔티티 목록 기획서.md>
[final_data]: <../01 회차와 진행/FINAL-DATA Day 50+ 최종 목표 실행 데이터 기획서.md>
[combat]: <../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/combat/CombatService.java>
[damage]: <../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/combat/DamageNumberService.java>
[grave]: <../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/death/GraveService.java>
[revive]: <../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/death/RevivalRitualService.java>
[skills]: <../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/skills/player-skills.json>
