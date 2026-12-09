# WildSurvival S1 아이템·장비 아트 목록

확정 기획의 도감 항목 336개(재료·증명 60개, 비장비 아이템 62개, 장비·도구 214개)를 모두 싣는다. 현재 플러그인이 읽는 r2.1 번들에는 335개가 있다. 기억의 결정은 도감 0060번으로 기획에서 확정됐다. [기획 통합 색인][content-index] · [r2.1 도감][codex-json] · [번들 로더][bundle-loader]

| 제작 표기 | 의미 |
| --- | --- |
| 없음 | 바닐라 텍스처·모델·동작이나 기존 UI 조합으로 표현한다. |
| **신규 · 선택 팩** | 기획에 전용 외형을 명시했다. 팩을 받지 않은 플레이어에게는 표의 바닐라 외형을 보여 준다. |
| 후보 | 선택 팩 범주, 모델 키 또는 설정 예시는 있다. 개별 외형이나 제작 수량은 정해지지 않았다. |

근거 열의 기획과 번들 링크에서 같은 ID를 찾을 수 있다. r2.1 링크는 번들의 콘텐츠 정의를 가리킨다. 실제 사용 효과와 클라이언트 검증 상태는 해당 구현 원장을 따른다.

## 선택 리소스 팩 제작 항목

| 범위 | 신규 제작 항목 | 범위와 개별 행의 차이 | 근거 |
| --- | --- | --- | --- |
| `21000~21099` | **신규 · 선택 팩** 단검 모델과 텍스처, 둔기 모델과 텍스처 | 각 12개 ID에 전용 외형 계획을 표시했다. 공용 모델과 색상·텍스처 변형의 배분과 숫자 ID는 미정이다. | [무기군 기획 §5][weapon-appearance] · [리소스 팩 계약 §10][model-contract] |
| `21000~21099` | **신규 · 선택 팩** 지팡이와 특수 무기 외형 | 범위에는 지팡이·특수 무기가 들어간다. 지팡이 12개 ID 중 개별 제작 대상과 공유 단위는 미정이다. 삼지창 `EQD20-TR-R01`의 `21091`은 설정 예시다. | [리소스 팩 계약 §10][model-contract] · [Day 11~20 장비 §10][trident-example] |
| `21100~21199` | **신규 · 선택 팩** 보조무기·장신구 GUI 아이콘 | 방패, 장신구, 부적, 장신구 슬롯의 권투 보조품별 적용 여부와 숫자 ID는 미정이다. 계약에는 UI 아이콘 범위가 있다. | [리소스 팩 계약 §10][model-contract] · [방어구·장신구 목록][armor-plan] |
| `21200~21299` | **신규 · 선택 팩** 시설·연구·Final GUI 아이콘 | 시설 키트·휴대 장치의 `customModelKey`는 아래 아이템 행에서 확인한다. 시설 UI 아이콘과 손에 든 키트 외형의 파일 공유 여부는 미정이다. | [리소스 팩 계약 §10][model-contract] · [기획][item-plan] |
| 번호 미지정 | **신규 · 선택 팩** 재건 채집 도구 외형 | 곡괭이·도끼·삽·괭이 4개 ID에 네더라이트 기반 CustomModelData 외형을 명시했다. | [도구 목록 기획 §3][equipment-plan] |

모델과 텍스처는 외형 제작 단위다. 한 모델에서 여러 콘텐츠가 텍스처를 공유하거나 같은 텍스처를 변형할 수 있으므로 표의 ID 수로 파일 수를 계산할 수 없다. 조사 시점의 Git 추적 파일에서 리소스 팩 모델·텍스처 파일을 찾지 못했다.

## 재료·진행 증명 60개

번들과 기획의 대표 Material이 다른 행은 두 값을 함께 적었다. `WSP-*` 5개는 진행 탭의 표시용 아이콘만 쓴다. 미발견 항목은 검은색 염료(`BLACK_DYE`)와 `???`를 공유한다. 생체 조직의 `SCUTE`는 기록된 값이다. 현재 의존성 Paper 26.1.2의 `Material.matchMaterial`에는 해당 상수가 없어 도감과 실물 생성 코드에서 `PAPER`로 대체한다. [도감과 실물 아이템 코드][codex-java] · [Paper 버전][paper-build]

| 도감 ID | 콘텐츠 | 리소스 팩 미적용 외형 | 근거 | 신규 제작 |
| --- | --- | --- | --- | --- |
| `WSR-WOOD` | 목재 | `OAK_LOG` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-STONE` | 석재 | `COBBLESTONE` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-FIBER` | 섬유 | `STRING` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-LEATHER` | 가죽 | `LEATHER` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-RATION` | 식량 배급 | `BREAD` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-COAL` | 연료 | `COAL` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-IRON` | 철 | `IRON_INGOT` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-COPPER` | 구리 | `COPPER_INGOT` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-GOLD` | 금 | `GOLD_INGOT` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-REDSTONE` | 회로 가루 | `REDSTONE` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-AMETHYST` | 자수정 | `AMETHYST_SHARD` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-MAGIC_CRYSTAL` | 마력 결정 | `AMETHYST_SHARD` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-TISSUE` | 오염 조직 | `ROTTEN_FLESH` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-MUTATION_SHARD` | 변이 파편 | `ECHO_SHARD` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-HERB` | 의약 재료 | `HONEY_BOTTLE` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-ELASTIC_FIBER` | 탄성 섬유 | `COBWEB` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-TOXIN_SAMPLE` | 독성 표본 | `LIME_DYE` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-THERMAL_SAMPLE` | 열성 표본 | `BLAZE_POWDER` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-HEMATIC_SAMPLE` | 혈성 표본 | `RED_DYE` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-NEURAL_SAMPLE` | 신경 표본 | `FERMENTED_SPIDER_EYE` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-VITAL_TISSUE` | 생체 조직 | r2.1 `PAPER` (번들 `SCUTE`) · 기획 `SCUTE` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-PURIFY_CATALYST` | 안정 정화 촉매 | r2.1 `AMETHYST_SHARD` · 기획 `GHAST_TEAR` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-RIFT_POWDER` | 균열 가루 | r2.1 `GUNPOWDER` · 기획 `GLOWSTONE_DUST` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-REFINED_MUTATION` | 정제 변이 파편 | r2.1 `PAPER` · 기획 `ECHO_SHARD` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-STABLE_CORE` | 안정화 코어 | `HEART_OF_THE_SEA` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-PURIFY_MEDIUM` | 정화 매질 | r2.1 `SLIME_BALL` · 기획 `PRISMARINE_CRYSTALS` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-HARD_AGGREGATE` | 고강도 구조 골재 | r2.1 `DEEPSLATE` · 기획 `TUFF` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-RESONANCE_COIL` | 공진 코일 | r2.1 `REDSTONE_TORCH` · 기획 `COPPER_BULB` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-PATTERN_RESIDUE` | 패턴 잔재 | r2.1 `GUNPOWDER` · 기획 `MUSIC_DISC_5` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-HIGH_DENSITY_ALLOY` | 고밀도 합금 | `NETHERITE_SCRAP` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-INTERRUPT_CORE` | 중단 코어 | r2.1 `HEART_OF_THE_SEA` · 기획 `RECOVERY_COMPASS` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-POWER_MATRIX` | 동력 행렬 | r2.1 `REDSTONE_TORCH` · 기획 `REDSTONE_BLOCK` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-CALIBRATED_LENS` | 교정 렌즈 | r2.1 `AMETHYST_SHARD` · 기획 `SPYGLASS` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-PURIFY_MATRIX` | 정화 행렬 | r2.1 `REDSTONE_TORCH` · 기획 `SEA_LANTERN` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-STABILIZED_FRAME` | 안정 프레임 | r2.1 `NETHERITE_SCRAP` · 기획 `HEAVY_CORE` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-FINAL_SIGNAL_KEY` | 최종 신호 키 | r2.1 `HEART_OF_THE_SEA` · 기획 `NETHER_STAR` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-HARDWOOD_PART` | 경목 부품 | r2.1 `PAPER` · 기획 `STICK` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-SINTERED_AGGREGATE` | 소결 골재 | r2.1 `DEEPSLATE` · 기획 `ANDESITE` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-METAL_PLATE` | 금속 판재 | r2.1 `NETHERITE_SCRAP` · 기획 `IRON_NUGGET` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-COPPER_COIL` | 구리 코일 | r2.1 `REDSTONE_TORCH` · 기획 `LIGHTNING_ROD` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-REFINED_ALLOY` | 정련 합금 | r2.1 `NETHERITE_SCRAP` · 기획 `IRON_INGOT` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-PRECISION_PART` | 정밀 부품 | r2.1 `PAPER` · 기획 `COMPARATOR` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-CRUDE_PURIFY_CATALYST` | 조잡한 정화 촉매 | r2.1 `AMETHYST_SHARD` · 기획 `GLOWSTONE_DUST` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-SIGNAL_LENS` | 신호 렌즈 | r2.1 `AMETHYST_SHARD` · 기획 `TINTED_GLASS` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-REINFORCED_CLOTH` | 보강 천 | r2.1 `PAPER` · 기획 `WHITE_CARPET` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-STERILE_GEL` | 멸균 젤 | `SLIME_BALL` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-ELASTIC_WEAVE` | 탄성 직조 | r2.1 `PAPER` · 기획 `STRING` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-REINFORCED_ALLOY` | 강화 합금 | r2.1 `NETHERITE_SCRAP` · 기획 `IRON_BLOCK` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-NEURAL_CIRCUIT` | 신경 회로 | r2.1 `REDSTONE_TORCH` · 기획 `REPEATER` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-BIO_MEDIUM` | 생체 매질 | r2.1 `SLIME_BALL` · 기획 `TURTLE_SCUTE` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-STATUS_PLATE` | 상태 분류판 | r2.1 `NETHERITE_SCRAP` · 기획 `MAP` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-RESONANT_RESIDUE` | 공명 잔류 패턴 | `PAPER` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-NEURAL_RESIDUE` | 신경 보스 잔류물 | `PAPER` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSP-BOSS-D10-CORE` | 공명 추적체 핵 증명 | `PAPER` 진행 탭 아이콘 | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSP-REBUILD-PART-A` | 재건 안정화 부품 A | `PAPER` 진행 탭 아이콘 | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSP-REBUILD-PART-B` | 재건 생체 부품 B | `PAPER` 진행 탭 아이콘 | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSP-REBUILD-PART-C` | 재건 정화 부품 C | `PAPER` 진행 탭 아이콘 | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSP-REBUILD-PART-D` | 재건 공명 부품 D | `PAPER` 진행 탭 아이콘 | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-BOSS_SIGNAL_CORE` | 보스 신호 코어 | `PAPER` | [기획][material-plan] · [r2.1][material-data] | 없음 |
| `WSR-MEMORY_CRYSTAL` | 기억의 결정 | 기획 `AMETHYST_SHARD`, 도감·스탯 GUI | [기획][material-plan] | 없음 |

## 비장비 아이템 62개

`customModelKey`는 선택 팩에서 교체할 수 있도록 예약한 경로다. 아래 후보 62개에는 개별 키가 있고 기본 표현은 바닐라 아이템 텍스처·모델을 쓴다. 휴대 장치·시설 키트의 키는 인벤토리 물품에 해당한다. 설치 후 월드에 보이는 블록·표시 엔티티는 시설 목록에서 확인한다. [기획][item-plan] · [도감과 실물 아이템 코드][codex-java]

일반 화살 잔량은 바닐라 화살 아이콘으로 표현하고 활·석궁의 기본 발사는 바닐라 화살 엔티티를 쓴다. 특수 탄약 4종의 휴대 아이템 외형은 아래에 있다. 발사체 전용 모델·텍스처는 기획에서 개별 지정하지 않았다. [전투 투사체 코드][combat-java] · [비소모 아이템 구현 원장][item-runtime] · [소모품 구현 원장][consumable-runtime]

### 소모품·탄약·부활 19개

| 도감 ID | 콘텐츠 | 리소스 팩 미적용 외형 | 근거 | 신규 제작 |
| --- | --- | --- | --- | --- |
| `WSI-CONS-RATION_PACK` | 야전 배급팩 | `BREAD` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_cons_ration_pack` |
| `WSI-CONS-BANDAGE` | 붕대 | `PAPER` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_cons_bandage` |
| `WSI-CONS-REPAIR_KIT` | 야전 수리 키트 | `ANVIL` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_cons_repair_kit` |
| `WSI-AMMO-ARROW_BUNDLE` | 일반 화살 묶음 | `ARROW` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_ammo_arrow_bundle` |
| `WSI-AMMO-PIERCING_BOLT_BUNDLE` | 관통 볼트 묶음 | `SPECTRAL_ARROW` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_ammo_piercing_bolt_bundle` |
| `WSI-CONS-PURIFY_AMPOULE` | 정화 앰풀 | `HONEY_BOTTLE` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_cons_purify_ampoule` |
| `WSI-CONS-AP_STIM` | 응급 AP 자극제 | `SUGAR` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_cons_ap_stim` |
| `WSI-CONS-RESCUE_BRACE` | 구조 고정대 | `TRIPWIRE_HOOK` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_cons_rescue_brace` |
| `WSI-CONS-PORTABLE_PURIFIER_CHARGE` | 휴대 정화기 충전 | `GLOWSTONE_DUST` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_cons_portable_purifier_charge` |
| `WSI-CONS-ANTIDOTE_INJECTION` | 해독 주사 | `POTION` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_cons_antidote_injection` |
| `WSI-CONS-COOLING_SALVE` | 냉각 연고 | `SNOWBALL` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_cons_cooling_salve` |
| `WSI-CONS-TOURNIQUET` | 지혈 압박대 | `RED_CARPET` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_cons_tourniquet` |
| `WSI-CONS-NEURAL_STABILIZER` | 신경 안정제 | `FERMENTED_SPIDER_EYE` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_cons_neural_stabilizer` |
| `WSI-CONS-REINFORCED_RESCUE_BRACE` | 강화 구조 고정대 | `CHAIN` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_cons_reinforced_rescue_brace` |
| `WSI-CONS-BIO_SHIELD_AMPOULE` | 생체 보호막 앰풀 | `TURTLE_SCUTE` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_cons_bio_shield_ampoule` |
| `WSI-AMMO-PURIFY_ARROW_BUNDLE` | 정화 화살 묶음 | `TIPPED_ARROW` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_ammo_purify_arrow_bundle` |
| `WSI-AMMO-RESONANCE_BOLT_BUNDLE` | 공진 볼트 묶음 | `FIREWORK_STAR` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_ammo_resonance_bolt_bundle` |
| `WSI-AMMO-STABILIZER_DART_BUNDLE` | 안정화 다트 묶음 | `WIND_CHARGE` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_ammo_stabilizer_dart_bundle` |
| `WSI-CONS-REVIVAL_CORE` | 재생 신호 코어 (`FAC-S11`) | `ECHO_SHARD` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_cons_revival_core` |

### 휴대 장치 7개

| 도감 ID | 콘텐츠 | 리소스 팩 미적용 외형 | 근거 | 신규 제작 |
| --- | --- | --- | --- | --- |
| `WSI-PORTABLE-CRAFT_KIT` | 휴대 제작 꾸러미 (`FAC-P01`) | `BUNDLE` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_portable_craft_kit` |
| `WSI-PORTABLE-SAMPLE_EXTRACTOR` | 표본 채취기 (`FAC-P03`) | `BRUSH` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_portable_sample_extractor` |
| `WSI-PORTABLE-ANALYZER` | 휴대 분석기 (`FAC-P04`) | `COMPASS` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_portable_analyzer` |
| `WSI-PORTABLE-PURIFIER` | 휴대 정화기 (`FAC-P05`) | `BREWING_STAND` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_portable_purifier` |
| `WSI-PORTABLE-SIGNAL_STAKE` | 신호 말뚝 (`FAC-P06`) | `LIGHTNING_ROD` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_portable_signal_stake` |
| `WSI-PORTABLE-RESCUE_BEACON` | 구조 신호기 (`FAC-P07`) | `BELL` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_portable_rescue_beacon` |
| `WSI-PORTABLE-LEDGER` | 휴대 보관 원장 (`FAC-P08`) | `WRITABLE_BOOK` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_portable_ledger` |

### 시설 키트 32개

| 도감 ID | 콘텐츠 | 리소스 팩 미적용 외형 | 근거 | 신규 제작 |
| --- | --- | --- | --- | --- |
| `WSI-FAC-C01-KIT` | 간이 작업대 키트 (`FAC-C01`) | `CRAFTING_TABLE` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_fac_c01_kit` |
| `WSI-FAC-C02-KIT` | 야전 화로 키트 (`FAC-C02`) | `FURNACE` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_fac_c02_kit` |
| `WSI-FAC-C03-KIT` | 임시 보관함 키트 (`FAC-C03`) | `BARREL` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_fac_c03_kit` |
| `WSI-FAC-C04-KIT` | 침낭 표식 키트 (`FAC-C04`) | `WHITE_CARPET` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_fac_c04_kit` |
| `WSI-FAC-C05-KIT` | 간이 경보종 키트 (`FAC-C05`) | `BELL` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_fac_c05_kit` |
| `WSI-FAC-C06-KIT` | 야전 약제대 키트 (`FAC-C06`) | `BREWING_STAND` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_fac_c06_kit` |
| `WSI-FAC-C07-KIT` | 소형 탄약대 키트 (`FAC-C07`) | `FLETCHING_TABLE` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_fac_c07_kit` |
| `WSI-FAC-C08-KIT` | 임시 바리케이드 키트 (`FAC-C08`) | `IRON_BARS` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_fac_c08_kit` |
| `WSI-FAC-S01-KIT` | 정밀 제작대 키트 (`FAC-S01`) | `SMITHING_TABLE` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_fac_s01_kit` |
| `WSI-FAC-S02-KIT` | 강화 단조대 키트 (`FAC-S02`) | `ANVIL` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_fac_s02_kit` |
| `WSI-FAC-S03-KIT` | 재련 조율기 키트 (`FAC-S03`) | `GRINDSTONE` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_fac_s03_kit` |
| `WSI-FAC-S04-KIT` | 분해·회수기 키트 (`FAC-S04`) | `STONECUTTER` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_fac_s04_kit` |
| `WSI-FAC-S05-KIT` | 탄약 압축기 키트 (`FAC-S05`) | `FLETCHING_TABLE` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_fac_s05_kit` |
| `WSI-FAC-S06-KIT` | 연구 단말 키트 (`FAC-S06`) | `LECTERN` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_fac_s06_kit` |
| `WSI-FAC-S07-KIT` | 관측 배열 키트 (`FAC-S07`) | `SPYGLASS` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_fac_s07_kit` |
| `WSI-FAC-S08-KIT` | 패턴 기록기 키트 (`FAC-S08`) | `JUKEBOX` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_fac_s08_kit` |
| `WSI-FAC-S09-KIT` | 증강 공명기 키트 (`FAC-S09`) | `ENCHANTING_TABLE` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_fac_s09_kit` |
| `WSI-FAC-S10-KIT` | 훈련 단말 키트 (`FAC-S10`) | `TARGET` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_fac_s10_kit` |
| `WSI-FAC-S11-KIT` | 치료소 키트 (`FAC-S11`) | `RED_BED` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_fac_s11_kit` |
| `WSI-FAC-S12-KIT` | 유품 회수대 키트 (`FAC-S12`) | `SOUL_CAMPFIRE` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_fac_s12_kit` |
| `WSI-FAC-S13-KIT` | 정화기 키트 (`FAC-S13`) | `BEACON` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_fac_s13_kit` |
| `WSI-FAC-S14-KIT` | 정화 중계기 키트 (`FAC-S14`) | `END_ROD` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_fac_s14_kit` |
| `WSI-FAC-S15-KIT` | 환경 차폐기 키트 (`FAC-S15`) | `COPPER_BLOCK` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_fac_s15_kit` |
| `WSI-FAC-S16-KIT` | 공용 물류고 키트 (`FAC-S16`) | `ENDER_CHEST` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_fac_s16_kit` |
| `WSI-FAC-S17-KIT` | 동력 분배기 키트 (`FAC-S17`) | `REDSTONE_BLOCK` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_fac_s17_kit` |
| `WSI-FAC-S18-KIT` | 이동 앵커 키트 (`FAC-S18`) | `LODESTONE` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_fac_s18_kit` |
| `WSI-FAC-S19-KIT` | 세션 중계기 키트 (`FAC-S19`) | `BELL` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_fac_s19_kit` |
| `WSI-FAC-S20-KIT` | 공세 관측기 키트 (`FAC-S20`) | `SCULK_SENSOR` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_fac_s20_kit` |
| `WSI-FAC-D01-KIT` | 보강벽 등록기 (`FAC-D01`) | `IRON_BARS` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_fac_d01_kit` |
| `WSI-FAC-D02-KIT` | 감속 함정 (`FAC-D02`) | `TRIPWIRE_HOOK` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_fac_d02_kit` |
| `WSI-FAC-D03-KIT` | 충격 함정 (`FAC-D03`) | `PISTON` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_fac_d03_kit` |
| `WSI-FAC-D04-KIT` | 유도 신호기 (`FAC-D04`) | `REDSTONE_TORCH` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_fac_d04_kit` |

### 보스 호출품 4개

| 도감 ID | 콘텐츠 | 리소스 팩 미적용 외형 | 근거 | 신규 제작 |
| --- | --- | --- | --- | --- |
| `WSI-CALL-D10` | 공명 추적체 호출 세트 | `RECOVERY_COMPASS` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_call_d10` |
| `WSI-CALL-D20` | 신경 접합체 호출 세트 | `SCULK_CATALYST` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_call_d20` |
| `WSI-CALL-D30` | 오염 섭식핵 호출 세트 | `HEART_OF_THE_SEA` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_call_d30` |
| `WSI-CALL-D40` | 공진 파괴자 호출 세트 | `HEAVY_CORE` | [기획][item-plan] · [r2.1][item-data] | 후보 · 아이템 모델·아이콘 `wildsurvival:item/wsi_call_d40` |

## 장비·도구 214개

방어구는 철 방어구 아이템과 장착 텍스처를 함께 사용한다. 기획의 `IRON_ARMOR`는 번들에서 부위별 Material로 해석한다. 활·석궁의 당기기·장전 화면, 방패의 방어 자세, 삼지창의 투척·회수 연출은 바닐라 표현을 기본으로 쓴다. 삼지창은 전투 코드가 엔티티로 생성한다. 무기별 이펙트는 전투 연출 목록에서 확인한다. [장비 표시 코드][gear-java] · [전투 투사체 코드][combat-java]

권투 기본 공격은 손만 쓰는 가상 프로필이다. 아래 권투 보조품은 장신구 칸에 들어간다. [무기군 기획 §5][weapon-appearance] · [방어구·장신구 슬롯 기획][armor-plan]

### 주무기·보조무기 119개

| 도감 ID | 콘텐츠 | 리소스 팩 미적용 외형 | 근거 | 신규 제작 |
| --- | --- | --- | --- | --- |
| `EQL-AX-R01` | 처형 표식 도끼 (도끼) | `IRON_AXE` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQL-AX-U01` | 벌목 전투도끼 (도끼) | `IRON_AXE` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQL-BL-R01` | 취약 유도 철퇴 (둔기) | `MACE` | [기획][equipment-plan] · [r2.1][gear-day01-10] · [외형][weapon-appearance] | **신규 · 선택 팩** · 전용 모델·텍스처 |
| `EQL-BL-U01` | 충격 둔기 (둔기) | `MACE` | [기획][equipment-plan] · [r2.1][gear-day01-10] · [외형][weapon-appearance] | **신규 · 선택 팩** · 전용 모델·텍스처 |
| `EQL-BO-R01` | 가시비 활 (활) | `BOW` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQL-BO-U01` | 장거리 활 (활) | `BOW` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQL-CB-R01` | 장갑 파쇄 석궁 (석궁) | `CROSSBOW` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQL-CB-U01` | 야전 탄창 석궁 (석궁) | `CROSSBOW` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQL-D10-OH` | 맥동 방패 (방패) | `SHIELD` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 후보 · GUI 아이콘 `21100~21199` |
| `EQL-DG-R01` | 독침 단검 (단검) | `IRON_SWORD` | [기획][equipment-plan] · [r2.1][gear-day01-10] · [외형][weapon-appearance] | **신규 · 선택 팩** · 전용 모델·텍스처 |
| `EQL-DG-U01` | 혈흔 단검 (단검) | `IRON_SWORD` | [기획][equipment-plan] · [r2.1][gear-day01-10] · [외형][weapon-appearance] | **신규 · 선택 팩** · 전용 모델·텍스처 |
| `EQL-OH-C01` | 야전 방패 (방패) | `SHIELD` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 후보 · GUI 아이콘 `21100~21199` |
| `EQL-OH-R01` | 구조 방패 (방패) | `SHIELD` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 후보 · GUI 아이콘 `21100~21199` |
| `EQL-OH-U01` | 반응 방패 (방패) | `SHIELD` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 후보 · GUI 아이콘 `21100~21199` |
| `EQL-PK-R01` | 단층 탐지 곡괭이 (전투 곡괭이) | `IRON_PICKAXE` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQL-PK-U01` | 장갑 굴착 곡괭이 (전투 곡괭이) | `IRON_PICKAXE` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQL-ST-R01` | 정화 파동 지팡이 (지팡이) | `BLAZE_ROD` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 후보 · 지팡이 외형 `21000~21099` |
| `EQL-ST-U01` | 잔불 지팡이 (지팡이) | `BLAZE_ROD` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 후보 · 지팡이 외형 `21000~21099` |
| `EQL-SW-R01` | 균열 추적 검 (검) | `IRON_SWORD` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQL-SW-U01` | 수비대 검 (검) | `IRON_SWORD` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQL-TR-R01` | 정박 삼지창 (삼지창) | `TRIDENT` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQL-TR-U01` | 회귀 삼지창 (삼지창) | `TRIDENT` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQL-W01` | 개척 검 (검) | `IRON_SWORD` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQL-W02` | 개척 도끼 (도끼) | `IRON_AXE` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQL-W03` | 개척 활 (활) | `BOW` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQL-W04` | 개척 석궁 (석궁) | `CROSSBOW` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQL-W05` | 개척 단검 (단검) | `IRON_SWORD` | [기획][equipment-plan] · [r2.1][gear-day01-10] · [외형][weapon-appearance] | **신규 · 선택 팩** · 전용 모델·텍스처 |
| `EQL-W06` | 개척 둔기 (둔기) | `MACE` | [기획][equipment-plan] · [r2.1][gear-day01-10] · [외형][weapon-appearance] | **신규 · 선택 팩** · 전용 모델·텍스처 |
| `EQL-W07` | 개척 지팡이 (지팡이) | `BLAZE_ROD` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 후보 · 지팡이 외형 `21000~21099` |
| `EQL-W08` | 개척 전투 곡괭이 (전투 곡괭이) | `IRON_PICKAXE` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQL-W09` | 개척 삼지창 (삼지창) | `TRIDENT` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQL-D10-W-SW` | 공명 추적 무기 (검) | `IRON_SWORD` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQL-D10-W-AX` | 공명 추적 무기 (도끼) | `IRON_AXE` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQL-D10-W-BO` | 공명 추적 무기 (활) | `BOW` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQL-D10-W-CB` | 공명 추적 무기 (석궁) | `CROSSBOW` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQL-D10-W-DG` | 공명 추적 무기 (단검) | `IRON_SWORD` | [기획][equipment-plan] · [r2.1][gear-day01-10] · [외형][weapon-appearance] | **신규 · 선택 팩** · 전용 모델·텍스처 |
| `EQL-D10-W-BL` | 공명 추적 무기 (둔기) | `MACE` | [기획][equipment-plan] · [r2.1][gear-day01-10] · [외형][weapon-appearance] | **신규 · 선택 팩** · 전용 모델·텍스처 |
| `EQL-D10-W-ST` | 공명 추적 무기 (지팡이) | `BLAZE_ROD` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 후보 · 지팡이 외형 `21000~21099` |
| `EQL-D10-W-PK` | 공명 추적 무기 (전투 곡괭이) | `IRON_PICKAXE` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQL-D10-W-TR` | 공명 추적 무기 (삼지창) | `TRIDENT` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQD20-AX-R01` | 절제 도끼 (도끼) | `IRON_AXE` | [기획][equipment-plan] · [r2.1][gear-day11-20] | 없음 |
| `EQD20-BL-R01` | 신경 차단 철퇴 (둔기) | `MACE` | [기획][equipment-plan] · [r2.1][gear-day11-20] · [외형][weapon-appearance] | **신규 · 선택 팩** · 전용 모델·텍스처 |
| `EQD20-BO-R01` | 냉각선 활 (활) | `BOW` | [기획][equipment-plan] · [r2.1][gear-day11-20] | 없음 |
| `EQD20-CB-R01` | 격리 볼트 석궁 (석궁) | `CROSSBOW` | [기획][equipment-plan] · [r2.1][gear-day11-20] | 없음 |
| `EQD20-DG-R01` | 봉합 단검 (단검) | `IRON_SWORD` | [기획][equipment-plan] · [r2.1][gear-day11-20] · [외형][weapon-appearance] | **신규 · 선택 팩** · 전용 모델·텍스처 |
| `EQD20-EP-OH01` | 구조 중계 방패 (방패) | `SHIELD` | [기획][equipment-plan] · [r2.1][gear-day11-20] | 후보 · GUI 아이콘 `21100~21199` |
| `EQD20-LG-OH01` | 접합 차단막 (방패) | `SHIELD` | [기획][equipment-plan] · [r2.1][gear-day11-20] | 후보 · GUI 아이콘 `21100~21199` |
| `EQD20-OH-R01` | 정화 투사 방패 (방패) | `SHIELD` | [기획][equipment-plan] · [r2.1][gear-day11-20] | 후보 · GUI 아이콘 `21100~21199` |
| `EQD20-PK-R01` | 조직 천공 곡괭이 (전투 곡괭이) | `IRON_PICKAXE` | [기획][equipment-plan] · [r2.1][gear-day11-20] | 없음 |
| `EQD20-ST-R01` | 분류 지팡이 (지팡이) | `BLAZE_ROD` | [기획][equipment-plan] · [r2.1][gear-day11-20] | 후보 · 지팡이 외형 `21000~21099` |
| `EQD20-SW-R01` | 중재자 검 (검) | `IRON_SWORD` | [기획][equipment-plan] · [r2.1][gear-day11-20] | 없음 |
| `EQD20-TR-R01` | 회수선 삼지창 (삼지창) | `TRIDENT` | [기획][equipment-plan] · [r2.1][gear-day11-20] · [예시][trident-example] | 후보 · 특수 무기 외형 `21091` 예시 |
| `EQD20-EP-W01-SW` | 상태 전환 코어 (검) (검) | `IRON_SWORD` | [기획][equipment-plan] · [r2.1][gear-day11-20] | 없음 |
| `EQD20-EP-W01-AX` | 상태 전환 코어 (도끼) (도끼) | `IRON_AXE` | [기획][equipment-plan] · [r2.1][gear-day11-20] | 없음 |
| `EQD20-EP-W01-BO` | 상태 전환 코어 (활) (활) | `BOW` | [기획][equipment-plan] · [r2.1][gear-day11-20] | 없음 |
| `EQD20-EP-W01-CB` | 상태 전환 코어 (석궁) (석궁) | `CROSSBOW` | [기획][equipment-plan] · [r2.1][gear-day11-20] | 없음 |
| `EQD20-EP-W01-DG` | 상태 전환 코어 (단검) (단검) | `IRON_SWORD` | [기획][equipment-plan] · [r2.1][gear-day11-20] · [외형][weapon-appearance] | **신규 · 선택 팩** · 전용 모델·텍스처 |
| `EQD20-EP-W01-BL` | 상태 전환 코어 (둔기) (둔기) | `MACE` | [기획][equipment-plan] · [r2.1][gear-day11-20] · [외형][weapon-appearance] | **신규 · 선택 팩** · 전용 모델·텍스처 |
| `EQD20-EP-W01-ST` | 상태 전환 코어 (지팡이) (지팡이) | `BLAZE_ROD` | [기획][equipment-plan] · [r2.1][gear-day11-20] | 후보 · 지팡이 외형 `21000~21099` |
| `EQD20-EP-W01-PK` | 상태 전환 코어 (곡괭이) (전투 곡괭이) | `IRON_PICKAXE` | [기획][equipment-plan] · [r2.1][gear-day11-20] | 없음 |
| `EQD20-EP-W01-TR` | 상태 전환 코어 (삼지창) (삼지창) | `TRIDENT` | [기획][equipment-plan] · [r2.1][gear-day11-20] | 없음 |
| `EQD20-LG-W01-SW` | 신경 절합 무기 (검) (검) | `IRON_SWORD` | [기획][equipment-plan] · [r2.1][gear-day11-20] | 없음 |
| `EQD20-LG-W01-AX` | 신경 절합 무기 (도끼) (도끼) | `IRON_AXE` | [기획][equipment-plan] · [r2.1][gear-day11-20] | 없음 |
| `EQD20-LG-W01-BO` | 신경 절합 무기 (활) (활) | `BOW` | [기획][equipment-plan] · [r2.1][gear-day11-20] | 없음 |
| `EQD20-LG-W01-CB` | 신경 절합 무기 (석궁) (석궁) | `CROSSBOW` | [기획][equipment-plan] · [r2.1][gear-day11-20] | 없음 |
| `EQD20-LG-W01-DG` | 신경 절합 무기 (단검) (단검) | `IRON_SWORD` | [기획][equipment-plan] · [r2.1][gear-day11-20] · [외형][weapon-appearance] | **신규 · 선택 팩** · 전용 모델·텍스처 |
| `EQD20-LG-W01-BL` | 신경 절합 무기 (둔기) (둔기) | `MACE` | [기획][equipment-plan] · [r2.1][gear-day11-20] · [외형][weapon-appearance] | **신규 · 선택 팩** · 전용 모델·텍스처 |
| `EQD20-LG-W01-ST` | 신경 절합 무기 (지팡이) (지팡이) | `BLAZE_ROD` | [기획][equipment-plan] · [r2.1][gear-day11-20] | 후보 · 지팡이 외형 `21000~21099` |
| `EQD20-LG-W01-PK` | 신경 절합 무기 (곡괭이) (전투 곡괭이) | `IRON_PICKAXE` | [기획][equipment-plan] · [r2.1][gear-day11-20] | 없음 |
| `EQD20-LG-W01-TR` | 신경 절합 무기 (삼지창) (삼지창) | `TRIDENT` | [기획][equipment-plan] · [r2.1][gear-day11-20] | 없음 |
| `EQD50-AX-A41` | 잔향 절단도끼 (도끼) | `IRON_AXE` | [기획][equipment-plan] · [r2.1][gear-day21-50] | 없음 |
| `EQD50-AX-E21` | 변이 절단도끼 (도끼) | `IRON_AXE` | [기획][equipment-plan] · [r2.1][gear-day21-50] | 없음 |
| `EQD50-AX-L31` | 중단 집행도끼 (도끼) | `IRON_AXE` | [기획][equipment-plan] · [r2.1][gear-day21-50] | 없음 |
| `EQD50-B30-OH01` | 변이 차단막 (방패) | `SHIELD` | [기획][equipment-plan] · [r2.1][gear-day21-50] | 후보 · GUI 아이콘 `21100~21199` |
| `EQD50-B40-OH01` | 잔류 차폐막 (방패) | `SHIELD` | [기획][equipment-plan] · [r2.1][gear-day21-50] | 후보 · GUI 아이콘 `21100~21199` |
| `EQD50-BL-A41` | 재건 파쇄철퇴 (둔기) | `MACE` | [기획][equipment-plan] · [r2.1][gear-day21-50] · [외형][weapon-appearance] | **신규 · 선택 팩** · 전용 모델·텍스처 |
| `EQD50-BL-E21` | 정화 파쇄철퇴 (둔기) | `MACE` | [기획][equipment-plan] · [r2.1][gear-day21-50] · [외형][weapon-appearance] | **신규 · 선택 팩** · 전용 모델·텍스처 |
| `EQD50-BL-L31` | 감쇠 지연철퇴 (둔기) | `MACE` | [기획][equipment-plan] · [r2.1][gear-day21-50] · [외형][weapon-appearance] | **신규 · 선택 팩** · 전용 모델·텍스처 |
| `EQD50-BO-A41` | 중계선 관측활 (활) | `BOW` | [기획][equipment-plan] · [r2.1][gear-day21-50] | 없음 |
| `EQD50-BO-E21` | 경계 관측활 (활) | `BOW` | [기획][equipment-plan] · [r2.1][gear-day21-50] | 없음 |
| `EQD50-BO-L31` | 채널 관통활 (활) | `BOW` | [기획][equipment-plan] · [r2.1][gear-day21-50] | 없음 |
| `EQD50-CB-A41` | 분할 교대석궁 (석궁) | `CROSSBOW` | [기획][equipment-plan] · [r2.1][gear-day21-50] | 없음 |
| `EQD50-CB-E21` | 방해 절단석궁 (석궁) | `CROSSBOW` | [기획][equipment-plan] · [r2.1][gear-day21-50] | 없음 |
| `EQD50-CB-L31` | 교대 탄창석궁 (석궁) | `CROSSBOW` | [기획][equipment-plan] · [r2.1][gear-day21-50] | 없음 |
| `EQD50-DG-A41` | 이동 반격단검 (단검) | `IRON_SWORD` | [기획][equipment-plan] · [r2.1][gear-day21-50] · [외형][weapon-appearance] | **신규 · 선택 팩** · 전용 모델·텍스처 |
| `EQD50-DG-E21` | 정제 흔적단검 (단검) | `IRON_SWORD` | [기획][equipment-plan] · [r2.1][gear-day21-50] · [외형][weapon-appearance] | **신규 · 선택 팩** · 전용 모델·텍스처 |
| `EQD50-DG-L31` | 틈새 반격단검 (단검) | `IRON_SWORD` | [기획][equipment-plan] · [r2.1][gear-day21-50] · [외형][weapon-appearance] | **신규 · 선택 팩** · 전용 모델·텍스처 |
| `EQD50-OH-INTERRUPT` | 공진 방패 (방패) | `SHIELD` | [기획][equipment-plan] · [r2.1][gear-day21-50] | 후보 · GUI 아이콘 `21100~21199` |
| `EQD50-OH-PURIFY` | 정화 차단막 (방패) | `SHIELD` | [기획][equipment-plan] · [r2.1][gear-day21-50] | 후보 · GUI 아이콘 `21100~21199` |
| `EQD50-PK-A41` | 시설 천공곡괭이 (전투 곡괭이) | `IRON_PICKAXE` | [기획][equipment-plan] · [r2.1][gear-day21-50] | 없음 |
| `EQD50-PK-E21` | 변이 천공곡괭이 (전투 곡괭이) | `IRON_PICKAXE` | [기획][equipment-plan] · [r2.1][gear-day21-50] | 없음 |
| `EQD50-PK-L31` | 중장 천공곡괭이 (전투 곡괭이) | `IRON_PICKAXE` | [기획][equipment-plan] · [r2.1][gear-day21-50] | 없음 |
| `EQD50-ST-A41` | 반응 유지지팡이 (지팡이) | `BLAZE_ROD` | [기획][equipment-plan] · [r2.1][gear-day21-50] | 후보 · 지팡이 외형 `21000~21099` |
| `EQD50-ST-E21` | 이동 정화지팡이 (지팡이) | `BLAZE_ROD` | [기획][equipment-plan] · [r2.1][gear-day21-50] | 후보 · 지팡이 외형 `21000~21099` |
| `EQD50-ST-L31` | 잔류 단절지팡이 (지팡이) | `BLAZE_ROD` | [기획][equipment-plan] · [r2.1][gear-day21-50] | 후보 · 지팡이 외형 `21000~21099` |
| `EQD50-SW-A41` | 귀환 중재검 (검) | `IRON_SWORD` | [기획][equipment-plan] · [r2.1][gear-day21-50] | 없음 |
| `EQD50-SW-E21` | 정화 중재검 (검) | `IRON_SWORD` | [기획][equipment-plan] · [r2.1][gear-day21-50] | 없음 |
| `EQD50-SW-L31` | 교대 패링검 (검) | `IRON_SWORD` | [기획][equipment-plan] · [r2.1][gear-day21-50] | 없음 |
| `EQD50-TR-A41` | 중계 회귀삼지창 (삼지창) | `TRIDENT` | [기획][equipment-plan] · [r2.1][gear-day21-50] | 없음 |
| `EQD50-TR-E21` | 정화 회수삼지창 (삼지창) | `TRIDENT` | [기획][equipment-plan] · [r2.1][gear-day21-50] | 없음 |
| `EQD50-TR-L31` | 왕복 파쇄삼지창 (삼지창) | `TRIDENT` | [기획][equipment-plan] · [r2.1][gear-day21-50] | 없음 |
| `EQD50-B30-W01-SW` | 섭식 역류 무기 (검) (검) | `IRON_SWORD` | [기획][equipment-plan] · [r2.1][gear-day21-50] | 없음 |
| `EQD50-B30-W01-AX` | 섭식 역류 무기 (도끼) (도끼) | `IRON_AXE` | [기획][equipment-plan] · [r2.1][gear-day21-50] | 없음 |
| `EQD50-B30-W01-BO` | 섭식 역류 무기 (활) (활) | `BOW` | [기획][equipment-plan] · [r2.1][gear-day21-50] | 없음 |
| `EQD50-B30-W01-CB` | 섭식 역류 무기 (석궁) (석궁) | `CROSSBOW` | [기획][equipment-plan] · [r2.1][gear-day21-50] | 없음 |
| `EQD50-B30-W01-DG` | 섭식 역류 무기 (단검) (단검) | `IRON_SWORD` | [기획][equipment-plan] · [r2.1][gear-day21-50] · [외형][weapon-appearance] | **신규 · 선택 팩** · 전용 모델·텍스처 |
| `EQD50-B30-W01-BL` | 섭식 역류 무기 (둔기) (둔기) | `MACE` | [기획][equipment-plan] · [r2.1][gear-day21-50] · [외형][weapon-appearance] | **신규 · 선택 팩** · 전용 모델·텍스처 |
| `EQD50-B30-W01-ST` | 섭식 역류 무기 (지팡이) (지팡이) | `BLAZE_ROD` | [기획][equipment-plan] · [r2.1][gear-day21-50] | 후보 · 지팡이 외형 `21000~21099` |
| `EQD50-B30-W01-PK` | 섭식 역류 무기 (곡괭이) (전투 곡괭이) | `IRON_PICKAXE` | [기획][equipment-plan] · [r2.1][gear-day21-50] | 없음 |
| `EQD50-B30-W01-TR` | 섭식 역류 무기 (삼지창) (삼지창) | `TRIDENT` | [기획][equipment-plan] · [r2.1][gear-day21-50] | 없음 |
| `EQD50-B40-W01-SW` | 공진 중단 무기 (검) (검) | `IRON_SWORD` | [기획][equipment-plan] · [r2.1][gear-day21-50] | 없음 |
| `EQD50-B40-W01-AX` | 공진 중단 무기 (도끼) (도끼) | `IRON_AXE` | [기획][equipment-plan] · [r2.1][gear-day21-50] | 없음 |
| `EQD50-B40-W01-BO` | 공진 중단 무기 (활) (활) | `BOW` | [기획][equipment-plan] · [r2.1][gear-day21-50] | 없음 |
| `EQD50-B40-W01-CB` | 공진 중단 무기 (석궁) (석궁) | `CROSSBOW` | [기획][equipment-plan] · [r2.1][gear-day21-50] | 없음 |
| `EQD50-B40-W01-DG` | 공진 중단 무기 (단검) (단검) | `IRON_SWORD` | [기획][equipment-plan] · [r2.1][gear-day21-50] · [외형][weapon-appearance] | **신규 · 선택 팩** · 전용 모델·텍스처 |
| `EQD50-B40-W01-BL` | 공진 중단 무기 (둔기) (둔기) | `MACE` | [기획][equipment-plan] · [r2.1][gear-day21-50] · [외형][weapon-appearance] | **신규 · 선택 팩** · 전용 모델·텍스처 |
| `EQD50-B40-W01-ST` | 공진 중단 무기 (지팡이) (지팡이) | `BLAZE_ROD` | [기획][equipment-plan] · [r2.1][gear-day21-50] | 후보 · 지팡이 외형 `21000~21099` |
| `EQD50-B40-W01-PK` | 공진 중단 무기 (곡괭이) (전투 곡괭이) | `IRON_PICKAXE` | [기획][equipment-plan] · [r2.1][gear-day21-50] | 없음 |
| `EQD50-B40-W01-TR` | 공진 중단 무기 (삼지창) (삼지창) | `TRIDENT` | [기획][equipment-plan] · [r2.1][gear-day21-50] | 없음 |

### 방어구 45개

| 도감 ID | 콘텐츠 | 리소스 팩 미적용 외형 | 근거 | 신규 제작 |
| --- | --- | --- | --- | --- |
| `EQL-AR-C01` | 개척자 투구 (머리) | `IRON_HELMET` 아이콘·착용 | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQL-AR-C02` | 개척자 흉갑 (몸통) | `IRON_CHESTPLATE` 아이콘·착용 | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQL-AR-C03` | 개척자 각반 (다리) | `IRON_LEGGINGS` 아이콘·착용 | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQL-AR-C04` | 개척자 장화 (발) | `IRON_BOOTS` 아이콘·착용 | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQL-D10-AR` | 신호직 가슴보호구 (몸통) | `IRON_CHESTPLATE` 아이콘·착용 | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQL-AR-U-SCOUT-HEAD` | 수색자 투구 (머리) | `IRON_HELMET` 아이콘·착용 | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQL-AR-U-SCOUT-CHEST` | 수색자 흉갑 (몸통) | `IRON_CHESTPLATE` 아이콘·착용 | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQL-AR-U-SCOUT-LEGS` | 수색자 각반 (다리) | `IRON_LEGGINGS` 아이콘·착용 | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQL-AR-U-SCOUT-FEET` | 수색자 장화 (발) | `IRON_BOOTS` 아이콘·착용 | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQL-AR-U-VANGUARD-HEAD` | 선봉대 투구 (머리) | `IRON_HELMET` 아이콘·착용 | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQL-AR-U-VANGUARD-CHEST` | 선봉대 흉갑 (몸통) | `IRON_CHESTPLATE` 아이콘·착용 | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQL-AR-U-VANGUARD-LEGS` | 선봉대 각반 (다리) | `IRON_LEGGINGS` 아이콘·착용 | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQL-AR-U-VANGUARD-FEET` | 선봉대 장화 (발) | `IRON_BOOTS` 아이콘·착용 | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQL-AR-R-OBSERVER-HEAD` | 오염 관측자 투구 (머리) | `IRON_HELMET` 아이콘·착용 | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQL-AR-R-OBSERVER-CHEST` | 오염 관측자 흉갑 (몸통) | `IRON_CHESTPLATE` 아이콘·착용 | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQL-AR-R-OBSERVER-LEGS` | 오염 관측자 각반 (다리) | `IRON_LEGGINGS` 아이콘·착용 | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQL-AR-R-OBSERVER-FEET` | 오염 관측자 장화 (발) | `IRON_BOOTS` 아이콘·착용 | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQD20-EP-AR01` | 격리 가슴보호구 (몸통) | `IRON_CHESTPLATE` 아이콘·착용 | [기획][equipment-plan] · [r2.1][gear-day11-20] | 없음 |
| `EQD20-LG-AR01` | 재건 생체 외피 (몸통) | `IRON_CHESTPLATE` 아이콘·착용 | [기획][equipment-plan] · [r2.1][gear-day11-20] | 없음 |
| `EQD20-AR-MED-HEAD` | 멸균 구조복 투구 (머리) | `IRON_HELMET` 아이콘·착용 | [기획][equipment-plan] · [r2.1][gear-day11-20] | 없음 |
| `EQD20-AR-MED-CHEST` | 멸균 구조복 흉갑 (몸통) | `IRON_CHESTPLATE` 아이콘·착용 | [기획][equipment-plan] · [r2.1][gear-day11-20] | 없음 |
| `EQD20-AR-MED-LEGS` | 멸균 구조복 각반 (다리) | `IRON_LEGGINGS` 아이콘·착용 | [기획][equipment-plan] · [r2.1][gear-day11-20] | 없음 |
| `EQD20-AR-MED-FEET` | 멸균 구조복 장화 (발) | `IRON_BOOTS` 아이콘·착용 | [기획][equipment-plan] · [r2.1][gear-day11-20] | 없음 |
| `EQD20-AR-CTRL-HEAD` | 신경 차폐복 투구 (머리) | `IRON_HELMET` 아이콘·착용 | [기획][equipment-plan] · [r2.1][gear-day11-20] | 없음 |
| `EQD20-AR-CTRL-CHEST` | 신경 차폐복 흉갑 (몸통) | `IRON_CHESTPLATE` 아이콘·착용 | [기획][equipment-plan] · [r2.1][gear-day11-20] | 없음 |
| `EQD20-AR-CTRL-LEGS` | 신경 차폐복 각반 (다리) | `IRON_LEGGINGS` 아이콘·착용 | [기획][equipment-plan] · [r2.1][gear-day11-20] | 없음 |
| `EQD20-AR-CTRL-FEET` | 신경 차폐복 장화 (발) | `IRON_BOOTS` 아이콘·착용 | [기획][equipment-plan] · [r2.1][gear-day11-20] | 없음 |
| `EQD20-AR-GUARD-HEAD` | 격리 방호복 투구 (머리) | `IRON_HELMET` 아이콘·착용 | [기획][equipment-plan] · [r2.1][gear-day11-20] | 없음 |
| `EQD20-AR-GUARD-CHEST` | 격리 방호복 흉갑 (몸통) | `IRON_CHESTPLATE` 아이콘·착용 | [기획][equipment-plan] · [r2.1][gear-day11-20] | 없음 |
| `EQD20-AR-GUARD-LEGS` | 격리 방호복 각반 (다리) | `IRON_LEGGINGS` 아이콘·착용 | [기획][equipment-plan] · [r2.1][gear-day11-20] | 없음 |
| `EQD20-AR-GUARD-FEET` | 격리 방호복 장화 (발) | `IRON_BOOTS` 아이콘·착용 | [기획][equipment-plan] · [r2.1][gear-day11-20] | 없음 |
| `EQD50-B30-AR01` | 오염 공존 외피 (몸통) | `IRON_CHESTPLATE` 아이콘·착용 | [기획][equipment-plan] · [r2.1][gear-day21-50] | 없음 |
| `EQD50-B40-AR01` | 위상 작업 외피 (몸통) | `IRON_CHESTPLATE` 아이콘·착용 | [기획][equipment-plan] · [r2.1][gear-day21-50] | 없음 |
| `EQD50-AR-PURIFIER-HEAD` | 경계 정화복 투구 (머리) | `IRON_HELMET` 아이콘·착용 | [기획][equipment-plan] · [r2.1][gear-day21-50] | 없음 |
| `EQD50-AR-PURIFIER-CHEST` | 경계 정화복 흉갑 (몸통) | `IRON_CHESTPLATE` 아이콘·착용 | [기획][equipment-plan] · [r2.1][gear-day21-50] | 없음 |
| `EQD50-AR-PURIFIER-LEGS` | 경계 정화복 각반 (다리) | `IRON_LEGGINGS` 아이콘·착용 | [기획][equipment-plan] · [r2.1][gear-day21-50] | 없음 |
| `EQD50-AR-PURIFIER-FEET` | 경계 정화복 장화 (발) | `IRON_BOOTS` 아이콘·착용 | [기획][equipment-plan] · [r2.1][gear-day21-50] | 없음 |
| `EQD50-AR-INTERRUPT-HEAD` | 중단 작업복 투구 (머리) | `IRON_HELMET` 아이콘·착용 | [기획][equipment-plan] · [r2.1][gear-day21-50] | 없음 |
| `EQD50-AR-INTERRUPT-CHEST` | 중단 작업복 흉갑 (몸통) | `IRON_CHESTPLATE` 아이콘·착용 | [기획][equipment-plan] · [r2.1][gear-day21-50] | 없음 |
| `EQD50-AR-INTERRUPT-LEGS` | 중단 작업복 각반 (다리) | `IRON_LEGGINGS` 아이콘·착용 | [기획][equipment-plan] · [r2.1][gear-day21-50] | 없음 |
| `EQD50-AR-INTERRUPT-FEET` | 중단 작업복 장화 (발) | `IRON_BOOTS` 아이콘·착용 | [기획][equipment-plan] · [r2.1][gear-day21-50] | 없음 |
| `EQD50-AR-REBUILD-HEAD` | 첫불씨 방호복 투구 (머리) | `IRON_HELMET` 아이콘·착용 | [기획][equipment-plan] · [r2.1][gear-day21-50] | 없음 |
| `EQD50-AR-REBUILD-CHEST` | 첫불씨 방호복 흉갑 (몸통) | `IRON_CHESTPLATE` 아이콘·착용 | [기획][equipment-plan] · [r2.1][gear-day21-50] | 없음 |
| `EQD50-AR-REBUILD-LEGS` | 첫불씨 방호복 각반 (다리) | `IRON_LEGGINGS` 아이콘·착용 | [기획][equipment-plan] · [r2.1][gear-day21-50] | 없음 |
| `EQD50-AR-REBUILD-FEET` | 첫불씨 방호복 장화 (발) | `IRON_BOOTS` 아이콘·착용 | [기획][equipment-plan] · [r2.1][gear-day21-50] | 없음 |

### 장신구·부적·권투 보조품 34개

| 도감 ID | 콘텐츠 | 리소스 팩 미적용 외형 | 근거 | 신규 제작 |
| --- | --- | --- | --- | --- |
| `EQL-AC-C01` | 표본 주머니 (장신구) | `RECOVERY_COMPASS` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 후보 · GUI 아이콘 `21100~21199` |
| `EQL-AC-R01` | 균열 측정환 (장신구) | `RECOVERY_COMPASS` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 후보 · GUI 아이콘 `21100~21199` |
| `EQL-AC-R02` | 탄약 분배대 (장신구) | `RECOVERY_COMPASS` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 후보 · GUI 아이콘 `21100~21199` |
| `EQL-AC-U01` | 공명 나침반 (장신구) | `RECOVERY_COMPASS` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 후보 · GUI 아이콘 `21100~21199` |
| `EQL-AC-U02` | 응급 버클 (장신구) | `RECOVERY_COMPASS` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 후보 · GUI 아이콘 `21100~21199` |
| `EQL-CH-C01` | 생존자의 매듭 (부적) | `AMETHYST_SHARD` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 후보 · GUI 아이콘 `21100~21199` |
| `EQL-CH-R01` | 정화 인장 (부적) | `AMETHYST_SHARD` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 후보 · GUI 아이콘 `21100~21199` |
| `EQL-CH-U01` | 짧은 호흡 부적 (부적) | `AMETHYST_SHARD` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 후보 · GUI 아이콘 `21100~21199` |
| `EQL-CH-U02` | 충격 추 (부적) | `AMETHYST_SHARD` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 후보 · GUI 아이콘 `21100~21199` |
| `EQL-D10-AC` | 동조 회로환 (장신구) | `RECOVERY_COMPASS` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 후보 · GUI 아이콘 `21100~21199` |
| `EQL-D10-CH` | 파쇄 감응핵 (부적) | `AMETHYST_SHARD` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 후보 · GUI 아이콘 `21100~21199` |
| `EQL-D10-UA` | 공명 격투 고리 (권투 보조품) | `TRIPWIRE_HOOK` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 후보 · GUI 아이콘 `21100~21199` |
| `EQL-UA-R01` | 역진동 손목끈 (권투 보조품) | `TRIPWIRE_HOOK` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 후보 · GUI 아이콘 `21100~21199` |
| `EQL-UA-U01` | 충격 완화 손목끈 (권투 보조품) | `TRIPWIRE_HOOK` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 후보 · GUI 아이콘 `21100~21199` |
| `EQD20-AC-R01` | 표본 분류낭 (장신구) | `RECOVERY_COMPASS` | [기획][equipment-plan] · [r2.1][gear-day11-20] | 후보 · GUI 아이콘 `21100~21199` |
| `EQD20-AC-R02` | 응급 중계기 (장신구) | `RECOVERY_COMPASS` | [기획][equipment-plan] · [r2.1][gear-day11-20] | 후보 · GUI 아이콘 `21100~21199` |
| `EQD20-CH-R01` | 안정화 매듭 (부적) | `AMETHYST_SHARD` | [기획][equipment-plan] · [r2.1][gear-day11-20] | 후보 · GUI 아이콘 `21100~21199` |
| `EQD20-CH-R02` | 경계 감응핵 (부적) | `AMETHYST_SHARD` | [기획][equipment-plan] · [r2.1][gear-day11-20] | 후보 · GUI 아이콘 `21100~21199` |
| `EQD20-EP-AC01` | 신경 분배환 (장신구) | `RECOVERY_COMPASS` | [기획][equipment-plan] · [r2.1][gear-day11-20] | 후보 · GUI 아이콘 `21100~21199` |
| `EQD20-EP-CH01` | 연쇄 억제핵 (부적) | `AMETHYST_SHARD` | [기획][equipment-plan] · [r2.1][gear-day11-20] | 후보 · GUI 아이콘 `21100~21199` |
| `EQD20-EP-UA01` | 구조 격투 고리 (권투 보조품) | `TRIPWIRE_HOOK` | [기획][equipment-plan] · [r2.1][gear-day11-20] | 후보 · GUI 아이콘 `21100~21199` |
| `EQD20-LG-AC01` | 다중 상태 해석환 (장신구) | `RECOVERY_COMPASS` | [기획][equipment-plan] · [r2.1][gear-day11-20] | 후보 · GUI 아이콘 `21100~21199` |
| `EQD20-LG-CH01` | 구조 공명핵 (부적) | `AMETHYST_SHARD` | [기획][equipment-plan] · [r2.1][gear-day11-20] | 후보 · GUI 아이콘 `21100~21199` |
| `EQD20-LG-UA01` | 무구의 생체 고리 (권투 보조품) | `TRIPWIRE_HOOK` | [기획][equipment-plan] · [r2.1][gear-day11-20] | 후보 · GUI 아이콘 `21100~21199` |
| `EQD20-UA-R01` | 반격 붕대 (권투 보조품) | `TRIPWIRE_HOOK` | [기획][equipment-plan] · [r2.1][gear-day11-20] | 후보 · GUI 아이콘 `21100~21199` |
| `EQD50-AC-CALIBRATE` | 교정환 (장신구) | `RECOVERY_COMPASS` | [기획][equipment-plan] · [r2.1][gear-day21-50] | 후보 · GUI 아이콘 `21100~21199` |
| `EQD50-B30-AC01` | 다축 변이환 (장신구) | `RECOVERY_COMPASS` | [기획][equipment-plan] · [r2.1][gear-day21-50] | 후보 · GUI 아이콘 `21100~21199` |
| `EQD50-B30-UA01` | 무구의 정화 고리 (권투 보조품) | `TRIPWIRE_HOOK` | [기획][equipment-plan] · [r2.1][gear-day21-50] | 후보 · GUI 아이콘 `21100~21199` |
| `EQD50-B40-AC01` | 수단 교대환 (장신구) | `RECOVERY_COMPASS` | [기획][equipment-plan] · [r2.1][gear-day21-50] | 후보 · GUI 아이콘 `21100~21199` |
| `EQD50-B40-UA01` | 네 번째 수단 고리 (권투 보조품) | `TRIPWIRE_HOOK` | [기획][equipment-plan] · [r2.1][gear-day21-50] | 후보 · GUI 아이콘 `21100~21199` |
| `EQD50-CH-RELAY` | 귀환 공명핵 (부적) | `AMETHYST_SHARD` | [기획][equipment-plan] · [r2.1][gear-day21-50] | 후보 · GUI 아이콘 `21100~21199` |
| `EQD50-UA-A41` | 빈손 구조띠 (권투 보조품) | `TRIPWIRE_HOOK` | [기획][equipment-plan] · [r2.1][gear-day21-50] | 후보 · GUI 아이콘 `21100~21199` |
| `EQD50-UA-E21` | 정화 반격고리 (권투 보조품) | `TRIPWIRE_HOOK` | [기획][equipment-plan] · [r2.1][gear-day21-50] | 후보 · GUI 아이콘 `21100~21199` |
| `EQD50-UA-L31` | 영점 반격띠 (권투 보조품) | `TRIPWIRE_HOOK` | [기획][equipment-plan] · [r2.1][gear-day21-50] | 후보 · GUI 아이콘 `21100~21199` |

### 상위 채집 도구 16개

도구별 바닐라 채집 동작과 대표 Material은 [상위 채집 도구 기획][utility-plan]에 있다.

| 도감 ID | 콘텐츠 | 리소스 팩 미적용 외형 | 근거 | 신규 제작 |
| --- | --- | --- | --- | --- |
| `EQL-UT-RI-PICKAXE` | 강화 철 곡괭이 (채집 도구) | `IRON_PICKAXE` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQL-UT-RI-AXE` | 강화 철 도끼 (채집 도구) | `IRON_AXE` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQL-UT-RI-SHOVEL` | 강화 철 삽 (채집 도구) | `IRON_SHOVEL` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQL-UT-RI-HOE` | 강화 철 괭이 (채집 도구) | `IRON_HOE` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQL-UT-RS-PICKAXE` | 공명 곡괭이 (채집 도구) | `DIAMOND_PICKAXE` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQL-UT-RS-AXE` | 공명 도끼 (채집 도구) | `DIAMOND_AXE` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQL-UT-RS-SHOVEL` | 공명 삽 (채집 도구) | `DIAMOND_SHOVEL` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQL-UT-RS-HOE` | 공명 괭이 (채집 도구) | `DIAMOND_HOE` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQL-UT-HD-PICKAXE` | 경화 곡괭이 (채집 도구) | `NETHERITE_PICKAXE` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQL-UT-HD-AXE` | 경화 도끼 (채집 도구) | `NETHERITE_AXE` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQL-UT-HD-SHOVEL` | 경화 삽 (채집 도구) | `NETHERITE_SHOVEL` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQL-UT-HD-HOE` | 경화 괭이 (채집 도구) | `NETHERITE_HOE` | [기획][equipment-plan] · [r2.1][gear-day01-10] | 없음 |
| `EQL-UT-RC-PICKAXE` | 재건 곡괭이 (채집 도구) | `NETHERITE_PICKAXE` | [기획][equipment-plan] · [r2.1][gear-day01-10] | **신규 · 선택 팩** · 재건 도구 외형(CMD) |
| `EQL-UT-RC-AXE` | 재건 도끼 (채집 도구) | `NETHERITE_AXE` | [기획][equipment-plan] · [r2.1][gear-day01-10] | **신규 · 선택 팩** · 재건 도구 외형(CMD) |
| `EQL-UT-RC-SHOVEL` | 재건 삽 (채집 도구) | `NETHERITE_SHOVEL` | [기획][equipment-plan] · [r2.1][gear-day01-10] | **신규 · 선택 팩** · 재건 도구 외형(CMD) |
| `EQL-UT-RC-HOE` | 재건 괭이 (채집 도구) | `NETHERITE_HOE` | [기획][equipment-plan] · [r2.1][gear-day01-10] | **신규 · 선택 팩** · 재건 도구 외형(CMD) |

## 바닐라 원자재 등록 11개

Craft 등록 탭에서 활성 버튼은 등록 결과의 Material을 아이콘으로 쓴다. 잠긴 버튼은 `GRAY_DYE`를 공용으로 사용한다. 입력은 원자재의 기존 텍스처와 아이템·블록 모델을 그대로 쓴다. [기획][raw-plan] · [Craft GUI 코드][economy-java]

| 버튼 ID | 바닐라 입력 | 활성 버튼 외형 | 근거 | 신규 제작 |
| --- | --- | --- | --- | --- |
| `WSN-RAW-WOOD` | Tag.LOGS 원목 ×4 | `OAK_LOG` (`WSR-WOOD`) | [기획][raw-plan] · [입력 정책][raw-java] | 없음 |
| `WSN-RAW-STONE` | COBBLESTONE, COBBLED_DEEPSLATE, STONE, DEEPSLATE 합계 ×8 | `COBBLESTONE` (`WSR-STONE`) | [기획][raw-plan] · [입력 정책][raw-java] | 없음 |
| `WSN-RAW-FIBER` | STRING, COBWEB, VINE 합계 ×4 | `STRING` (`WSR-FIBER`) | [기획][raw-plan] · [입력 정책][raw-java] | 없음 |
| `WSN-RAW-COAL` | COAL, CHARCOAL 합계 ×2 | `COAL` (`WSR-COAL`) | [기획][raw-plan] · [입력 정책][raw-java] | 없음 |
| `WSN-RAW-IRON` | IRON_INGOT ×1 | `IRON_INGOT` (`WSR-IRON`) | [기획][raw-plan] · [입력 정책][raw-java] | 없음 |
| `WSN-RAW-COPPER` | COPPER_INGOT ×1 | `COPPER_INGOT` (`WSR-COPPER`) | [기획][raw-plan] · [입력 정책][raw-java] | 없음 |
| `WSN-RAW-GOLD` | GOLD_INGOT ×1 | `GOLD_INGOT` (`WSR-GOLD`) | [기획][raw-plan] · [입력 정책][raw-java] | 없음 |
| `WSN-RAW-REDSTONE` | REDSTONE 가루 ×4 | `REDSTONE` (`WSR-REDSTONE`) | [기획][raw-plan] · [입력 정책][raw-java] | 없음 |
| `WSN-RAW-AMETHYST` | AMETHYST_SHARD ×4 | `AMETHYST_SHARD` (`WSR-AMETHYST`) | [기획][raw-plan] · [입력 정책][raw-java] | 없음 |
| `WSN-RAW-LEATHER` | LEATHER ×1 | `LEATHER` (`WSR-LEATHER`) | [기획][raw-plan] · [입력 정책][raw-java] | 없음 |
| `WSN-RAW-RATION` | `APPLE`, `BREAD`, `CARROT`, `POTATO`, `BAKED_POTATO`, `COOKED_BEEF`, `COOKED_PORKCHOP`, `COOKED_CHICKEN`, `COOKED_MUTTON`, `COOKED_RABBIT`, `COOKED_COD`, `COOKED_SALMON`, `SWEET_BERRIES`, `GLOW_BERRIES`, `MELON_SLICE`, `PUMPKIN_PIE`, `BEETROOT`, `COOKIE`, `DRIED_KELP` | `BREAD` (`WSR-RATION`) | [기획][raw-plan] · [입력 정책][raw-java] | 없음 |

## 현재 초반 회차에서 쓰는 r1.1 아이템·무기

플러그인 로더는 r2.1 생산 콘텐츠와 초반 회차용 r1.1 데이터를 함께 읽는다. 아래는 r1.1의 별도 표시·실물이다. 도감 336개 집계에서 별도 도감 항목으로 더하지 않는다. [번들 로더][bundle-loader] · [도감과 실물 아이템 코드][codex-java]

| ID | 콘텐츠 | 리소스 팩 미적용 외형 | 근거 | 신규 제작 |
| --- | --- | --- | --- | --- |
| `TOOL-CRUDE-PICKAXE` | 급조 곡괭이 | `WOODEN_PICKAXE` | [r1.1][prototype-bundle] | 없음 |
| `TOOL-STONE-PICKAXE` | 석재 채집 곡괭이 | `STONE_PICKAXE` | [r1.1][prototype-bundle] | 없음 |
| `TOOL-IRON-PICKAXE` | 철제 채집 곡괭이 | `IRON_PICKAXE` | [r1.1][prototype-bundle] | 없음 |
| `ARROW-BUNDLE` | 야전 화살 | `ARROW` | [r1.1][prototype-bundle] | 없음 |
| `TORCH-BUNDLE` | 수지 횃불 | `TORCH` | [r1.1][prototype-bundle] | 없음 |
| `RATION` | 응급 배급 | `COOKED_BEEF` | [r1.1][prototype-bundle] | 없음 |
| `BANDAGE` | 압박 붕대 | `PAPER` | [r1.1][prototype-bundle] | 없음 |
| `ANTIDOTE` | 오염 중화제 | `HONEY_BOTTLE` | [r1.1][prototype-bundle] | 없음 |
| `WSI-CONS-REPAIR_KIT` | 야전 수리 키트 | `ANVIL` | [r1.1][prototype-bundle] | 없음 |
| `COMMON_RESOURCE_DEPOT` | 공용 보급 저장소 | `BARREL` | [r1.1][prototype-bundle] | 없음 |
| `SURVIVAL-CLOCK` | 생존 시계 | `CLOCK` | [r1.1][prototype-bundle] | 없음 |
| `AXE` | 도끼 | `STONE_AXE` (돌날 전투 도끼) | [r1.1][prototype-bundle] | 없음 |
| `SWORD` | 검 | `IRON_SWORD` | [r1.1][prototype-bundle] | 없음 |
| `BOW` | 활 | `BOW` | [r1.1][prototype-bundle] | 없음 |
| `CROSSBOW` | 석궁 | `CROSSBOW` | [r1.1][prototype-bundle] | 없음 |
| `DAGGER` | 단검 | `IRON_SWORD` | [r1.1][prototype-bundle] · [외형][weapon-appearance] | 후보 · 생산 장비의 전용 외형 공유 |
| `STAFF` | 지팡이 | `BLAZE_ROD` | [r1.1][prototype-bundle] · [리소스 팩 계약 §10][model-contract] | 후보 · 생산 장비의 지팡이 외형 공유 |
| `PICKAXE` | 곡괭이 | `IRON_PICKAXE` | [r1.1][prototype-bundle] | 없음 |
| `MACE` | 둔기 | `MACE` | [r1.1][prototype-bundle] · [외형][weapon-appearance] | 후보 · 생산 장비의 전용 외형 공유 |
| `TRIDENT` | 삼지창 | `TRIDENT` | [r1.1][prototype-bundle] | 없음 |
| `UNARMED` | 권투 | 맨손 | [r1.1][prototype-bundle] | 없음 |

| 바닐라 전용 사례 | 외형·동작 | 신규 제작 | 근거 |
| --- | --- | --- | --- |
| 가위·솔·낚싯대 | `SHEARS`, `BRUSH`, `FISHING_ROD` 아이템과 기본 동작 | 없음 | [도구 목록 기획 §3][equipment-plan] |
| 야전 회수함 | 바닐라 통(`BARREL`)과 안에 든 원목·실·조약돌·빵 | 없음 | [기획][raw-plan] · [시작 지점 코드][start-site] |
| 공통 도감 미발견 표시 | `BLACK_DYE` 아이콘과 `???` | 없음 | [기획][item-plan] · [도감과 실물 아이템 코드][codex-java] |

[material-plan]: <../04 장비와 경제/MATERIAL-LIST Season 1 재료 목록 기획서.md>
[item-plan]: <../04 장비와 경제/ITEM-LIST Season 1 아이템 목록 기획서.md>
[equipment-plan]: <../04 장비와 경제/TOOL-LIST Season 1 도구·방어구 목록 기획서.md>
[raw-plan]: <../04 장비와 경제/RAW-NORMALIZATION Season 1 바닐라 원자재 등록 계약.md>
[material-data]: <../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/items/materials.json>
[item-data]: <../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/items/non-equipment-items.json>
[model-contract]: <../10 기술과 운영/DATA-REVISION-002 Season 1 전체 콘텐츠 번들 계약.md>
[weapon-appearance]: <../03 전투/WEAPON 10개 무기군 역할 비교 기획서.md>
[trident-example]: <../04 장비와 경제/EQUIP-DATA Day 11-20 장비 목록 기획서.md>
[codex-java]: <../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/economy/ItemCodexService.java>
[gear-java]: <../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/player/EquipmentService.java>
[raw-java]: <../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/economy/RawNormalizationPolicy.java>
[economy-java]: <../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/economy/EconomyService.java>
[prototype-bundle]: <../../plugins/wsplugin/src/main/resources/content/ws-prototype-r1.1/prototype/prototype-data.json>
[bundle-loader]: <../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/content/ContentBundleService.java>
[combat-java]: <../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/combat/CombatService.java>
[content-index]: <../00 프로젝트/CONTENT-CATALOG-INDEX Season 1 등록 콘텐츠 통합 색인.md>
[codex-json]: <../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/items/codex-index.json>
[armor-plan]: <../04 장비와 경제/ARMOR-ACCESSORY-LIST Season 1 방어구·장신구 목록 기획서.md>
[paper-build]: <../../plugins/wsplugin/build.gradle.kts>
[item-runtime]: <../04 장비와 경제/ITEM-RUNTIME-STATUS Season 1 비소모 아이템 구현 상태 원장.md>
[consumable-runtime]: <../04 장비와 경제/CONSUMABLE-RUNTIME-STATUS Season 1 소모품 구현 상태 원장.md>
[gear-day01-10]: <../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/equipment/day01-10.json>
[gear-day11-20]: <../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/equipment/day11-20.json>
[gear-day21-50]: <../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/equipment/day21-50.json>
[utility-plan]: <../04 장비와 경제/UTILITY-TOOL-LIST Season 1 상위 채집 도구 목록 기획서.md>
[start-site]: <../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/world/StartSiteService.java>
