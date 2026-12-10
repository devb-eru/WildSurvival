# WildSurvival Season 1 도구·방어구 목록 기획서

## 문서 정보

| 항목 | 내용 |
|---|---|
| 문서 ID | `TOOL-LIST-001` |
| 상태 | `DATA_LOCKED` |
| 적용 범위 | 채집 도구, 전투 무기, 방어구, 보조무기, 장신구, 부적의 생산 ID와 도감 위치 |
| 상위 기준 | `EQUIP-001`, `EQUIP-LIST-001`, `EQUIP-DATA-D20-001`, `EQUIP-DATA-D50-001`, `WEAPON-002` |
| 데이터 리비전 | `tool-equipment-s1-r2` |
| 최종 수정일 | 2026-08-23 |

## 1. 권위와 분류

- 이 문서는 장비·도구의 영구 ID, 인벤토리 템플릿 여부, 슬롯, 대표 Material, codexIndex를 소유한다.
- 기존 장비 문서는 수치·효과 설명의 상위 원장이다. 서로 충돌하면 본 문서의 ID·슬롯·Material과 각 원장에 적힌 효과 수치를 함께 적용하고 충돌을 검증 실패로 처리한다.
- `EQL-W10`은 권투 가상 프로필이며 아이템·도감 칸을 만들지 않는다.
- `EQD20-AUG-R01/R02`는 기존 장비에 붙는 개조 규칙이며 아이템이 아니다.
- 세트 정의 `EQD20-SET-*`, `EQD50-SET-*`는 효과 묶음이고 실제 아이템은 아래 4부위 ID다.
- `현재 주무기군`으로 적힌 D10·D20·D30·D40 보상은 저장 시 무기군이 빠지지 않도록 6개 실제 ID로 전개한다.
- 등록 장비는 커스텀 장비 GUI에서만 장착한다. 주무기는 slot 0, 보조무기는 slot -106에 미러링한다.
- 유틸리티 도구는 장비 GUI 주무기에 넣을 수 없으며 slot 1~8에서 바닐라 채집 행동만 수행한다.

필수 필드는 `id`, `textKey`, `codexIndex`, `inventoryTemplate`, `equipmentSlot`, `weaponClass/toolTier`, `displayMaterial`, `rarity`, `itemLevel`, `durability`, `stats/effects`, `source/recipe`, `enabled`다.

### 1.1 장비 시너지 태그 허용 목록

`tags`는 장비 효과표의 마지막 열을 임의로 정제하지 않고 아래 값만 허용한다. 희귀도·아이템 레벨·AP 비용·해금 표기와 같은 값은 별도 필드이며 태그가 아니다.

```text
SWORD, AXE, BOW, CROSSBOW, DAGGER, STAFF, UNARMED,
COMBO, GUARD, HEAVY, EXECUTE, RANGED, AIM, MAGAZINE, BREACH, AGILE, BLEED,
IMPACT, BREAK, MAGIC, AREA, PENETRATE, THROW, REACTION, CONTROL,
COOLING, SUPPRESS, STATUS_EXTEND, COUNTER, MUTATION, STATUS, INTERRUPT,
BACKSTAB, CORRUPTION, NO_RETRIGGER
```

- 주무기 장비 6개 군의 장비에는 해당 무기군 태그를 정확히 하나 포함한다.
- `RARE`, `AP5`, `AB41`, `LG25`, `SPD3`, `UNBREAKABLE6`처럼 다른 열의 값을 합친 문자열은 거부한다.
- 새 태그는 이 목록과 증강 태그 권위를 함께 개정한 뒤에만 생산 데이터에 들어갈 수 있다.

### 1.2 템플릿 스탯 계승

업그레이드·특화 템플릿은 기반 장비의 정적 스탯을 잃지 않도록 아래 두 필드를 가진다.

| 필드 | 값 | 의미 |
|---|---|---|
| `baseTemplateId` | 빈 값 또는 등록 장비 ID | 정적 스탯을 상속할 바로 이전 템플릿 |
| `statInheritancePolicy` | `NONE` / `INHERIT_ADD` | 부모 없음 / 부모의 최종 정적 스탯에 현재 `stats`를 더함 |

```text
resolvedTemplateStats(template)
= resolvedTemplateStats(baseTemplateId)  // INHERIT_ADD일 때
+ template.stats

instanceBaseStats
= resolvedTemplateStats(templateId)
× enhancementMultiplier(enhancementLevel)
```

- 루트 섀시, 개척자 기본 방어구, 기본 방패·장신구·부적·권투 보조, 16개 유틸리티 도구는 `NONE`이다.
- 특화·보스·후반 템플릿은 제작에 사용한 바로 이전 계열을 `baseTemplateId`로 가진다. 신규 보상으로 직접 생성돼도 같은 계승 그래프를 사용한다.
- `INHERIT_ADD`는 `stats`만 계승한다. 부모의 고유 효과·희귀도·태그·세트·수율·대가를 중첩 계승하지 않으며 현재 템플릿 효과로 교체한다.
- 강화 배율은 부모마다 반복 적용하지 않고 합산된 `resolvedTemplateStats`에 인스턴스당 한 번 적용한다. 재련 옵션은 그 뒤 별도 합산한다.
- 자기 참조, 순환, 미등록 부모, 슬롯 또는 무기군이 다른 부모를 거부한다. `UNARMED_SUPPORT`는 `ACCESSORY` 슬롯 계열 안에서만 계승한다.

## 2. 전투·채집 입력 경계

```text
slot 0 + 전투 장비
  공격 가능한 대상 있음 → 커스텀 기본 공격
  블록 입력 → 블록 손상 취소

slot 1~8 + 바닐라/WS 유틸리티 도구
  → 바닐라 채굴·벌목·경작·상호작용
  → WS 자원 지급 여부만 도구 등급과 노드 규칙으로 후처리
```

- 유틸리티 도구의 좌클릭은 스킬로 변환하지 않는다. 전투 장비로 등록되지 않았기 때문이다.
- slot 0의 검·도끼·활·석궁·단검·지팡이는 블록 파괴를 허용하지 않는다.
- 권투는 slot 0과 MAIN_WEAPON이 모두 비었을 때 자동 활성화하며 별도 아이템이 없다.

## 3. 상위 채집 도구 16종

| 도구 등급 | 최초 Day | 제작 시설 | 허용 자원 Tier | 기본 내구 | 비고 |
|---|---:|---|---:|---:|---|
| REINFORCED_IRON | 11 | FAC-C01/FAC-S01 | T3 | 720 | 철 도구 기반, 상태 표본·생체 채집 |
| RESONANT | 21 | FAC-S01 | T4 | 1100 | 다이아몬드 기반, 변이·정화 자원 |
| HARDENED | 31 | FAC-S01/S02 | T5 | 1550 | 네더라이트 기반, 중장·공진 자원 |
| RECONSTRUCTION | 41 | FAC-S01/S02 | T6 | 2100 | 네더라이트+CMD, 재건 하위 계통 |

각 등급은 곡괭이·도끼·삽·괭이 4종이다. 가위·솔·낚싯대는 바닐라 도구를 사용하고 특수 표본은 FAC-P03 채취기가 권위를 가진다. 상위 도구 제작식은 `WSRCP-UT-<tier>-<tool>`이다.

16종의 실행 필드는 `UTILITY-TOOL-LIST-001`이 소유한다. 공통 opcode는 `VANILLA_HARVEST_WITH_WS_TIER_GATE`, WS 노드 수율 배율은 `1.00`, 성공당 서버 내구 소모는 `1`이며 도구별 채집 프로필과 허용 노드 범주는 해당 별도 목록을 따른다.

## 4. 생산 장비·도구 레지스트리

아래 순서와 codexIndex는 고정이다. 폐기한 장비의 도감 번호는 새 항목에 재사용하지 않는다. 표시명·스탯·효과는 정의 원장을 따르며, 리소스 팩이 없으면 대표 Material+이름+로어+PDC로 구분한다.

| codex | ID | 무기군·종류 | 슬롯 | 대표 Material | 정의 |
|---:|---|---|---|---|---|
| 1000 | `EQL-UT-RI-PICKAXE` | UTILITY | INVENTORY | IRON_PICKAXE | 본 문서 §3 |
| 1001 | `EQL-UT-RI-AXE` | UTILITY | INVENTORY | IRON_AXE | 본 문서 §3 |
| 1002 | `EQL-UT-RI-SHOVEL` | UTILITY | INVENTORY | IRON_SHOVEL | 본 문서 §3 |
| 1003 | `EQL-UT-RI-HOE` | UTILITY | INVENTORY | IRON_HOE | 본 문서 §3 |
| 1004 | `EQL-UT-RS-PICKAXE` | UTILITY | INVENTORY | DIAMOND_PICKAXE | 본 문서 §3 |
| 1005 | `EQL-UT-RS-AXE` | UTILITY | INVENTORY | DIAMOND_AXE | 본 문서 §3 |
| 1006 | `EQL-UT-RS-SHOVEL` | UTILITY | INVENTORY | DIAMOND_SHOVEL | 본 문서 §3 |
| 1007 | `EQL-UT-RS-HOE` | UTILITY | INVENTORY | DIAMOND_HOE | 본 문서 §3 |
| 1008 | `EQL-UT-HD-PICKAXE` | UTILITY | INVENTORY | NETHERITE_PICKAXE | 본 문서 §3 |
| 1009 | `EQL-UT-HD-AXE` | UTILITY | INVENTORY | NETHERITE_AXE | 본 문서 §3 |
| 1010 | `EQL-UT-HD-SHOVEL` | UTILITY | INVENTORY | NETHERITE_SHOVEL | 본 문서 §3 |
| 1011 | `EQL-UT-HD-HOE` | UTILITY | INVENTORY | NETHERITE_HOE | 본 문서 §3 |
| 1012 | `EQL-UT-RC-PICKAXE` | UTILITY | INVENTORY | NETHERITE_PICKAXE | 본 문서 §3 |
| 1013 | `EQL-UT-RC-AXE` | UTILITY | INVENTORY | NETHERITE_AXE | 본 문서 §3 |
| 1014 | `EQL-UT-RC-SHOVEL` | UTILITY | INVENTORY | NETHERITE_SHOVEL | 본 문서 §3 |
| 1015 | `EQL-UT-RC-HOE` | UTILITY | INVENTORY | NETHERITE_HOE | 본 문서 §3 |
| 1016 | `EQL-AC-C01` | ACCESSORY | ACCESSORY/CHARM | RECOVERY_COMPASS | EQUIP-LIST-001 |
| 1017 | `EQL-AC-R01` | ACCESSORY | ACCESSORY/CHARM | RECOVERY_COMPASS | EQUIP-LIST-001 |
| 1018 | `EQL-AC-R02` | ACCESSORY | ACCESSORY/CHARM | RECOVERY_COMPASS | EQUIP-LIST-001 |
| 1019 | `EQL-AC-U01` | ACCESSORY | ACCESSORY/CHARM | RECOVERY_COMPASS | EQUIP-LIST-001 |
| 1020 | `EQL-AC-U02` | ACCESSORY | ACCESSORY/CHARM | RECOVERY_COMPASS | EQUIP-LIST-001 |
| 1021 | `EQL-AR-C01` | ARMOR | ARMOR_HEAD | IRON_ARMOR | EQUIP-LIST-001 |
| 1022 | `EQL-AR-C02` | ARMOR | ARMOR_CHEST | IRON_ARMOR | EQUIP-LIST-001 |
| 1023 | `EQL-AR-C03` | ARMOR | ARMOR_LEGS | IRON_ARMOR | EQUIP-LIST-001 |
| 1024 | `EQL-AR-C04` | ARMOR | ARMOR_FEET | IRON_ARMOR | EQUIP-LIST-001 |
| 1025 | `EQL-AX-R01` | AX | MAIN_WEAPON | IRON_AXE | EQUIP-LIST-001 |
| 1026 | `EQL-AX-U01` | AX | MAIN_WEAPON | IRON_AXE | EQUIP-LIST-001 |
| 1029 | `EQL-BO-R01` | BO | MAIN_WEAPON | BOW | EQUIP-LIST-001 |
| 1030 | `EQL-BO-U01` | BO | MAIN_WEAPON | BOW | EQUIP-LIST-001 |
| 1031 | `EQL-CB-R01` | CB | MAIN_WEAPON | CROSSBOW | EQUIP-LIST-001 |
| 1032 | `EQL-CB-U01` | CB | MAIN_WEAPON | CROSSBOW | EQUIP-LIST-001 |
| 1033 | `EQL-CH-C01` | CHARM | ACCESSORY/CHARM | AMETHYST_SHARD | EQUIP-LIST-001 |
| 1034 | `EQL-CH-R01` | CHARM | ACCESSORY/CHARM | AMETHYST_SHARD | EQUIP-LIST-001 |
| 1035 | `EQL-CH-U01` | CHARM | ACCESSORY/CHARM | AMETHYST_SHARD | EQUIP-LIST-001 |
| 1036 | `EQL-CH-U02` | CHARM | ACCESSORY/CHARM | AMETHYST_SHARD | EQUIP-LIST-001 |
| 1037 | `EQL-D10-AC` | ACCESSORY | ACCESSORY/CHARM | RECOVERY_COMPASS | EQUIP-LIST-001 |
| 1038 | `EQL-D10-AR` | ARMOR | ARMOR_CHEST | IRON_ARMOR | EQUIP-LIST-001 |
| 1039 | `EQL-D10-CH` | CHARM | ACCESSORY/CHARM | AMETHYST_SHARD | EQUIP-LIST-001 |
| 1040 | `EQL-D10-OH` | OFF | OFF_WEAPON | SHIELD | EQUIP-LIST-001 |
| 1041 | `EQL-D10-UA` | UNARMED_SUPPORT | ACCESSORY/CHARM | TRIPWIRE_HOOK | EQUIP-LIST-001 |
| 1042 | `EQL-DG-R01` | DG | MAIN_WEAPON | IRON_SWORD | EQUIP-LIST-001 |
| 1043 | `EQL-DG-U01` | DG | MAIN_WEAPON | IRON_SWORD | EQUIP-LIST-001 |
| 1044 | `EQL-OH-C01` | OFF | OFF_WEAPON | SHIELD | EQUIP-LIST-001 |
| 1045 | `EQL-OH-R01` | OFF | OFF_WEAPON | SHIELD | EQUIP-LIST-001 |
| 1046 | `EQL-OH-U01` | OFF | OFF_WEAPON | SHIELD | EQUIP-LIST-001 |
| 1049 | `EQL-ST-R01` | ST | MAIN_WEAPON | BLAZE_ROD | EQUIP-LIST-001 |
| 1050 | `EQL-ST-U01` | ST | MAIN_WEAPON | BLAZE_ROD | EQUIP-LIST-001 |
| 1051 | `EQL-SW-R01` | SW | MAIN_WEAPON | IRON_SWORD | EQUIP-LIST-001 |
| 1052 | `EQL-SW-U01` | SW | MAIN_WEAPON | IRON_SWORD | EQUIP-LIST-001 |
| 1055 | `EQL-UA-R01` | UNARMED_SUPPORT | ACCESSORY/CHARM | TRIPWIRE_HOOK | EQUIP-LIST-001 |
| 1056 | `EQL-UA-U01` | UNARMED_SUPPORT | ACCESSORY/CHARM | TRIPWIRE_HOOK | EQUIP-LIST-001 |
| 1057 | `EQL-W01` | SW | MAIN_WEAPON | IRON_SWORD | EQUIP-LIST-001 |
| 1058 | `EQL-W02` | AX | MAIN_WEAPON | IRON_AXE | EQUIP-LIST-001 |
| 1059 | `EQL-W03` | BO | MAIN_WEAPON | BOW | EQUIP-LIST-001 |
| 1060 | `EQL-W04` | CB | MAIN_WEAPON | CROSSBOW | EQUIP-LIST-001 |
| 1061 | `EQL-W05` | DG | MAIN_WEAPON | IRON_SWORD | EQUIP-LIST-001 |
| 1063 | `EQL-W07` | ST | MAIN_WEAPON | BLAZE_ROD | EQUIP-LIST-001 |
| 1066 | `EQL-AR-U-SCOUT-HEAD` | ARMOR | ARMOR_HEAD | IRON_ARMOR | EQUIP-LIST-001 |
| 1067 | `EQL-AR-U-SCOUT-CHEST` | ARMOR | ACCESSORY/CHARM | IRON_ARMOR | EQUIP-LIST-001 |
| 1068 | `EQL-AR-U-SCOUT-LEGS` | ARMOR | ARMOR_LEGS | IRON_ARMOR | EQUIP-LIST-001 |
| 1069 | `EQL-AR-U-SCOUT-FEET` | ARMOR | ARMOR_FEET | IRON_ARMOR | EQUIP-LIST-001 |
| 1070 | `EQL-AR-U-VANGUARD-HEAD` | ARMOR | ARMOR_HEAD | IRON_ARMOR | EQUIP-LIST-001 |
| 1071 | `EQL-AR-U-VANGUARD-CHEST` | ARMOR | ACCESSORY/CHARM | IRON_ARMOR | EQUIP-LIST-001 |
| 1072 | `EQL-AR-U-VANGUARD-LEGS` | ARMOR | ARMOR_LEGS | IRON_ARMOR | EQUIP-LIST-001 |
| 1073 | `EQL-AR-U-VANGUARD-FEET` | ARMOR | ARMOR_FEET | IRON_ARMOR | EQUIP-LIST-001 |
| 1074 | `EQL-AR-R-OBSERVER-HEAD` | ARMOR | ARMOR_HEAD | IRON_ARMOR | EQUIP-LIST-001 |
| 1075 | `EQL-AR-R-OBSERVER-CHEST` | ARMOR | ACCESSORY/CHARM | IRON_ARMOR | EQUIP-LIST-001 |
| 1076 | `EQL-AR-R-OBSERVER-LEGS` | ARMOR | ARMOR_LEGS | IRON_ARMOR | EQUIP-LIST-001 |
| 1077 | `EQL-AR-R-OBSERVER-FEET` | ARMOR | ARMOR_FEET | IRON_ARMOR | EQUIP-LIST-001 |
| 1078 | `EQL-D10-W-SW` | SW | MAIN_WEAPON | IRON_SWORD | EQUIP-LIST-001 |
| 1079 | `EQL-D10-W-AX` | AX | MAIN_WEAPON | IRON_AXE | EQUIP-LIST-001 |
| 1080 | `EQL-D10-W-BO` | BO | MAIN_WEAPON | BOW | EQUIP-LIST-001 |
| 1081 | `EQL-D10-W-CB` | CB | MAIN_WEAPON | CROSSBOW | EQUIP-LIST-001 |
| 1082 | `EQL-D10-W-DG` | DG | MAIN_WEAPON | IRON_SWORD | EQUIP-LIST-001 |
| 1084 | `EQL-D10-W-ST` | ST | MAIN_WEAPON | BLAZE_ROD | EQUIP-LIST-001 |
| 1087 | `EQD20-AC-R01` | ACCESSORY | ACCESSORY/CHARM | RECOVERY_COMPASS | EQUIP-DATA-D20-001 |
| 1088 | `EQD20-AC-R02` | ACCESSORY | ACCESSORY/CHARM | RECOVERY_COMPASS | EQUIP-DATA-D20-001 |
| 1089 | `EQD20-AX-R01` | AX | MAIN_WEAPON | IRON_AXE | EQUIP-DATA-D20-001 |
| 1091 | `EQD20-BO-R01` | BO | MAIN_WEAPON | BOW | EQUIP-DATA-D20-001 |
| 1092 | `EQD20-CB-R01` | CB | MAIN_WEAPON | CROSSBOW | EQUIP-DATA-D20-001 |
| 1093 | `EQD20-CH-R01` | CHARM | ACCESSORY/CHARM | AMETHYST_SHARD | EQUIP-DATA-D20-001 |
| 1094 | `EQD20-CH-R02` | CHARM | ACCESSORY/CHARM | AMETHYST_SHARD | EQUIP-DATA-D20-001 |
| 1095 | `EQD20-DG-R01` | DG | MAIN_WEAPON | IRON_SWORD | EQUIP-DATA-D20-001 |
| 1096 | `EQD20-EP-AC01` | ACCESSORY | ACCESSORY/CHARM | RECOVERY_COMPASS | EQUIP-DATA-D20-001 |
| 1097 | `EQD20-EP-AR01` | ARMOR | ARMOR_CHEST | IRON_ARMOR | EQUIP-DATA-D20-001 |
| 1098 | `EQD20-EP-CH01` | CHARM | ACCESSORY/CHARM | AMETHYST_SHARD | EQUIP-DATA-D20-001 |
| 1099 | `EQD20-EP-OH01` | OFF | OFF_WEAPON | SHIELD | EQUIP-DATA-D20-001 |
| 1100 | `EQD20-EP-UA01` | UNARMED_SUPPORT | ACCESSORY/CHARM | TRIPWIRE_HOOK | EQUIP-DATA-D20-001 |
| 1101 | `EQD20-LG-AC01` | ACCESSORY | ACCESSORY/CHARM | RECOVERY_COMPASS | EQUIP-DATA-D20-001 |
| 1102 | `EQD20-LG-AR01` | ARMOR | ARMOR_CHEST | IRON_ARMOR | EQUIP-DATA-D20-001 |
| 1103 | `EQD20-LG-CH01` | CHARM | ACCESSORY/CHARM | AMETHYST_SHARD | EQUIP-DATA-D20-001 |
| 1104 | `EQD20-LG-OH01` | OFF | OFF_WEAPON | SHIELD | EQUIP-DATA-D20-001 |
| 1105 | `EQD20-LG-UA01` | UNARMED_SUPPORT | ACCESSORY/CHARM | TRIPWIRE_HOOK | EQUIP-DATA-D20-001 |
| 1106 | `EQD20-OH-R01` | OFF | OFF_WEAPON | SHIELD | EQUIP-DATA-D20-001 |
| 1108 | `EQD20-ST-R01` | ST | MAIN_WEAPON | BLAZE_ROD | EQUIP-DATA-D20-001 |
| 1109 | `EQD20-SW-R01` | SW | MAIN_WEAPON | IRON_SWORD | EQUIP-DATA-D20-001 |
| 1111 | `EQD20-UA-R01` | UNARMED_SUPPORT | ACCESSORY/CHARM | TRIPWIRE_HOOK | EQUIP-DATA-D20-001 |
| 1112 | `EQD20-EP-W01-SW` | SW | MAIN_WEAPON | IRON_SWORD | EQUIP-DATA-D20-001 |
| 1113 | `EQD20-EP-W01-AX` | AX | MAIN_WEAPON | IRON_AXE | EQUIP-DATA-D20-001 |
| 1114 | `EQD20-EP-W01-BO` | BO | MAIN_WEAPON | BOW | EQUIP-DATA-D20-001 |
| 1115 | `EQD20-EP-W01-CB` | CB | MAIN_WEAPON | CROSSBOW | EQUIP-DATA-D20-001 |
| 1116 | `EQD20-EP-W01-DG` | DG | MAIN_WEAPON | IRON_SWORD | EQUIP-DATA-D20-001 |
| 1118 | `EQD20-EP-W01-ST` | ST | MAIN_WEAPON | BLAZE_ROD | EQUIP-DATA-D20-001 |
| 1121 | `EQD20-LG-W01-SW` | SW | MAIN_WEAPON | IRON_SWORD | EQUIP-DATA-D20-001 |
| 1122 | `EQD20-LG-W01-AX` | AX | MAIN_WEAPON | IRON_AXE | EQUIP-DATA-D20-001 |
| 1123 | `EQD20-LG-W01-BO` | BO | MAIN_WEAPON | BOW | EQUIP-DATA-D20-001 |
| 1124 | `EQD20-LG-W01-CB` | CB | MAIN_WEAPON | CROSSBOW | EQUIP-DATA-D20-001 |
| 1125 | `EQD20-LG-W01-DG` | DG | MAIN_WEAPON | IRON_SWORD | EQUIP-DATA-D20-001 |
| 1127 | `EQD20-LG-W01-ST` | ST | MAIN_WEAPON | BLAZE_ROD | EQUIP-DATA-D20-001 |
| 1130 | `EQD20-AR-MED-HEAD` | ARMOR | ARMOR_HEAD | IRON_ARMOR | EQUIP-DATA-D20-001 |
| 1131 | `EQD20-AR-MED-CHEST` | ARMOR | ACCESSORY/CHARM | IRON_ARMOR | EQUIP-DATA-D20-001 |
| 1132 | `EQD20-AR-MED-LEGS` | ARMOR | ARMOR_LEGS | IRON_ARMOR | EQUIP-DATA-D20-001 |
| 1133 | `EQD20-AR-MED-FEET` | ARMOR | ARMOR_FEET | IRON_ARMOR | EQUIP-DATA-D20-001 |
| 1134 | `EQD20-AR-CTRL-HEAD` | ARMOR | ARMOR_HEAD | IRON_ARMOR | EQUIP-DATA-D20-001 |
| 1135 | `EQD20-AR-CTRL-CHEST` | ARMOR | ACCESSORY/CHARM | IRON_ARMOR | EQUIP-DATA-D20-001 |
| 1136 | `EQD20-AR-CTRL-LEGS` | ARMOR | ARMOR_LEGS | IRON_ARMOR | EQUIP-DATA-D20-001 |
| 1137 | `EQD20-AR-CTRL-FEET` | ARMOR | ARMOR_FEET | IRON_ARMOR | EQUIP-DATA-D20-001 |
| 1138 | `EQD20-AR-GUARD-HEAD` | ARMOR | ARMOR_HEAD | IRON_ARMOR | EQUIP-DATA-D20-001 |
| 1139 | `EQD20-AR-GUARD-CHEST` | ARMOR | ACCESSORY/CHARM | IRON_ARMOR | EQUIP-DATA-D20-001 |
| 1140 | `EQD20-AR-GUARD-LEGS` | ARMOR | ARMOR_LEGS | IRON_ARMOR | EQUIP-DATA-D20-001 |
| 1141 | `EQD20-AR-GUARD-FEET` | ARMOR | ARMOR_FEET | IRON_ARMOR | EQUIP-DATA-D20-001 |
| 1142 | `EQD50-AC-CALIBRATE` | ACCESSORY | ACCESSORY/CHARM | RECOVERY_COMPASS | EQUIP-DATA-D50-001 |
| 1143 | `EQD50-AX-A41` | AX | MAIN_WEAPON | IRON_AXE | EQUIP-DATA-D50-001 |
| 1144 | `EQD50-AX-E21` | AX | MAIN_WEAPON | IRON_AXE | EQUIP-DATA-D50-001 |
| 1145 | `EQD50-AX-L31` | AX | MAIN_WEAPON | IRON_AXE | EQUIP-DATA-D50-001 |
| 1146 | `EQD50-B30-AC01` | ACCESSORY | ACCESSORY/CHARM | RECOVERY_COMPASS | EQUIP-DATA-D50-001 |
| 1147 | `EQD50-B30-AR01` | ARMOR | ARMOR_CHEST | IRON_ARMOR | EQUIP-DATA-D50-001 |
| 1148 | `EQD50-B30-OH01` | OFF | OFF_WEAPON | SHIELD | EQUIP-DATA-D50-001 |
| 1149 | `EQD50-B30-UA01` | UNARMED_SUPPORT | ACCESSORY/CHARM | TRIPWIRE_HOOK | EQUIP-DATA-D50-001 |
| 1150 | `EQD50-B40-AC01` | ACCESSORY | ACCESSORY/CHARM | RECOVERY_COMPASS | EQUIP-DATA-D50-001 |
| 1151 | `EQD50-B40-AR01` | ARMOR | ARMOR_CHEST | IRON_ARMOR | EQUIP-DATA-D50-001 |
| 1152 | `EQD50-B40-OH01` | OFF | OFF_WEAPON | SHIELD | EQUIP-DATA-D50-001 |
| 1153 | `EQD50-B40-UA01` | UNARMED_SUPPORT | ACCESSORY/CHARM | TRIPWIRE_HOOK | EQUIP-DATA-D50-001 |
| 1157 | `EQD50-BO-A41` | BO | MAIN_WEAPON | BOW | EQUIP-DATA-D50-001 |
| 1158 | `EQD50-BO-E21` | BO | MAIN_WEAPON | BOW | EQUIP-DATA-D50-001 |
| 1159 | `EQD50-BO-L31` | BO | MAIN_WEAPON | BOW | EQUIP-DATA-D50-001 |
| 1160 | `EQD50-CB-A41` | CB | MAIN_WEAPON | CROSSBOW | EQUIP-DATA-D50-001 |
| 1161 | `EQD50-CB-E21` | CB | MAIN_WEAPON | CROSSBOW | EQUIP-DATA-D50-001 |
| 1162 | `EQD50-CB-L31` | CB | MAIN_WEAPON | CROSSBOW | EQUIP-DATA-D50-001 |
| 1163 | `EQD50-CH-RELAY` | CHARM | ACCESSORY/CHARM | AMETHYST_SHARD | EQUIP-DATA-D50-001 |
| 1164 | `EQD50-DG-A41` | DG | MAIN_WEAPON | IRON_SWORD | EQUIP-DATA-D50-001 |
| 1165 | `EQD50-DG-E21` | DG | MAIN_WEAPON | IRON_SWORD | EQUIP-DATA-D50-001 |
| 1166 | `EQD50-DG-L31` | DG | MAIN_WEAPON | IRON_SWORD | EQUIP-DATA-D50-001 |
| 1167 | `EQD50-OH-INTERRUPT` | OFF | OFF_WEAPON | SHIELD | EQUIP-DATA-D50-001 |
| 1168 | `EQD50-OH-PURIFY` | OFF | OFF_WEAPON | SHIELD | EQUIP-DATA-D50-001 |
| 1172 | `EQD50-ST-A41` | ST | MAIN_WEAPON | BLAZE_ROD | EQUIP-DATA-D50-001 |
| 1173 | `EQD50-ST-E21` | ST | MAIN_WEAPON | BLAZE_ROD | EQUIP-DATA-D50-001 |
| 1174 | `EQD50-ST-L31` | ST | MAIN_WEAPON | BLAZE_ROD | EQUIP-DATA-D50-001 |
| 1175 | `EQD50-SW-A41` | SW | MAIN_WEAPON | IRON_SWORD | EQUIP-DATA-D50-001 |
| 1176 | `EQD50-SW-E21` | SW | MAIN_WEAPON | IRON_SWORD | EQUIP-DATA-D50-001 |
| 1177 | `EQD50-SW-L31` | SW | MAIN_WEAPON | IRON_SWORD | EQUIP-DATA-D50-001 |
| 1181 | `EQD50-UA-A41` | UNARMED_SUPPORT | ACCESSORY/CHARM | TRIPWIRE_HOOK | EQUIP-DATA-D50-001 |
| 1182 | `EQD50-UA-E21` | UNARMED_SUPPORT | ACCESSORY/CHARM | TRIPWIRE_HOOK | EQUIP-DATA-D50-001 |
| 1183 | `EQD50-UA-L31` | UNARMED_SUPPORT | ACCESSORY/CHARM | TRIPWIRE_HOOK | EQUIP-DATA-D50-001 |
| 1184 | `EQD50-B30-W01-SW` | SW | MAIN_WEAPON | IRON_SWORD | EQUIP-DATA-D50-001 |
| 1185 | `EQD50-B30-W01-AX` | AX | MAIN_WEAPON | IRON_AXE | EQUIP-DATA-D50-001 |
| 1186 | `EQD50-B30-W01-BO` | BO | MAIN_WEAPON | BOW | EQUIP-DATA-D50-001 |
| 1187 | `EQD50-B30-W01-CB` | CB | MAIN_WEAPON | CROSSBOW | EQUIP-DATA-D50-001 |
| 1188 | `EQD50-B30-W01-DG` | DG | MAIN_WEAPON | IRON_SWORD | EQUIP-DATA-D50-001 |
| 1190 | `EQD50-B30-W01-ST` | ST | MAIN_WEAPON | BLAZE_ROD | EQUIP-DATA-D50-001 |
| 1193 | `EQD50-B40-W01-SW` | SW | MAIN_WEAPON | IRON_SWORD | EQUIP-DATA-D50-001 |
| 1194 | `EQD50-B40-W01-AX` | AX | MAIN_WEAPON | IRON_AXE | EQUIP-DATA-D50-001 |
| 1195 | `EQD50-B40-W01-BO` | BO | MAIN_WEAPON | BOW | EQUIP-DATA-D50-001 |
| 1196 | `EQD50-B40-W01-CB` | CB | MAIN_WEAPON | CROSSBOW | EQUIP-DATA-D50-001 |
| 1197 | `EQD50-B40-W01-DG` | DG | MAIN_WEAPON | IRON_SWORD | EQUIP-DATA-D50-001 |
| 1199 | `EQD50-B40-W01-ST` | ST | MAIN_WEAPON | BLAZE_ROD | EQUIP-DATA-D50-001 |
| 1202 | `EQD50-AR-PURIFIER-HEAD` | ARMOR | ARMOR_HEAD | IRON_ARMOR | EQUIP-DATA-D50-001 |
| 1203 | `EQD50-AR-PURIFIER-CHEST` | ARMOR | ACCESSORY/CHARM | IRON_ARMOR | EQUIP-DATA-D50-001 |
| 1204 | `EQD50-AR-PURIFIER-LEGS` | ARMOR | ARMOR_LEGS | IRON_ARMOR | EQUIP-DATA-D50-001 |
| 1205 | `EQD50-AR-PURIFIER-FEET` | ARMOR | ARMOR_FEET | IRON_ARMOR | EQUIP-DATA-D50-001 |
| 1206 | `EQD50-AR-INTERRUPT-HEAD` | ARMOR | ARMOR_HEAD | IRON_ARMOR | EQUIP-DATA-D50-001 |
| 1207 | `EQD50-AR-INTERRUPT-CHEST` | ARMOR | ACCESSORY/CHARM | IRON_ARMOR | EQUIP-DATA-D50-001 |
| 1208 | `EQD50-AR-INTERRUPT-LEGS` | ARMOR | ARMOR_LEGS | IRON_ARMOR | EQUIP-DATA-D50-001 |
| 1209 | `EQD50-AR-INTERRUPT-FEET` | ARMOR | ARMOR_FEET | IRON_ARMOR | EQUIP-DATA-D50-001 |
| 1210 | `EQD50-AR-REBUILD-HEAD` | ARMOR | ARMOR_HEAD | IRON_ARMOR | EQUIP-DATA-D50-001 |
| 1211 | `EQD50-AR-REBUILD-CHEST` | ARMOR | ACCESSORY/CHARM | IRON_ARMOR | EQUIP-DATA-D50-001 |
| 1212 | `EQD50-AR-REBUILD-LEGS` | ARMOR | ARMOR_LEGS | IRON_ARMOR | EQUIP-DATA-D50-001 |
| 1213 | `EQD50-AR-REBUILD-FEET` | ARMOR | ARMOR_FEET | IRON_ARMOR | EQUIP-DATA-D50-001 |

## 5. 전개된 세트 부위

- `SCOUT`: HEAD/CHEST/LEGS/FEET 모두 수색자 세트. 기본 방어 수치는 같은 부위 `EQL-AR-C01~04`를 계승한다.
- `VANGUARD`: HEAD/CHEST/LEGS/FEET 모두 선봉대 세트. 부위별 DEF 보정은 4/8/6/4다.
- `OBSERVER`: HEAD/CHEST/LEGS/FEET 모두 오염 관측자 세트. 부위별 RES 보정은 4/8/6/4다.
- `EQD20-AR-MED/CTRL/GUARD-*`: 각 D20 세트 정의의 1부위 효과와 제작 재료를 부위 계수 `0.7/1.4/1.1/0.6`으로 적용해 올림한다.
- `EQD50-AR-PURIFIER/INTERRUPT/REBUILD-*`: 각 D50 세트 정의를 실제 4부위에 연결하며 세트 페널티도 장착 부위 수 조건에서만 발동한다.
- 세트 효과 계산은 템플릿 접두 추론이 아니라 각 아이템의 명시적 `setId`를 사용한다.

## 6. 무기군 전개와 표시 Material

| 코드 | 무기군 | Material | 기본 공격 | 채집 폴백 |
|---|---|---|---|---|
| SW | SWORD | IRON_SWORD | custom | 없음 |
| AX | AXE | IRON_AXE | custom | 없음 |
| BO | BOW | BOW | custom projectile | 없음 |
| CB | CROSSBOW | CROSSBOW | custom magazine/projectile | 없음 |
| DG | DAGGER | IRON_SWORD | custom | 없음 |
| ST | STAFF | BLAZE_ROD | custom projectile/area | 없음 |
| UA | UNARMED | item 없음 | custom | 빈손 허용 블록 |

D10·D20 EP/LG·D30·D40의 `W01-<class>`는 이 표의 Material과 무기군을 사용한다. 권투 후보는 별도 `UA01` 액세서리이며 주무기를 생성하지 않는다.

## 7. 서버 권위 내구도와 BROKEN

| 희귀도/등급 | 무기 기본 최대 내구 | 방어구 계수 | 유틸리티 |
|---|---:|---:|---:|
| COMMON | 320 | ×1.25 | 바닐라 T0~T2 |
| UNCOMMON | 450 | ×1.25 | 해당 없음 |
| RARE | 600 | ×1.25 | REINFORCED_IRON 720 |
| EPIC | 800 | ×1.25 | RESONANT 1100 |
| LEGENDARY | 1100 | ×1.25 | HARDENED 1550 |
| ABYSSAL | 1500 | ×1.25 | RECONSTRUCTION 2100 |

- `currentDurability/maxDurability`는 서버 원장이 권위다. 실제 ItemStack은 `Unbreakable=false`로 두어 채굴 손상 이벤트를 받을 수 있게 한다.
- `PlayerItemDamageEvent`는 관찰 가능하게 두되 적용 damage를 0으로 중화한 뒤 서버 원장을 정확히 한 번 차감하고, 바닐라 damage 표시는 원장 비율로 직접 갱신한다.
- 표시 damage는 항상 `maxVanillaDamage-1` 이하로 제한한다. 바닐라 삭제를 발생시키지 않고 0에 도달하면 `BROKEN`으로 전환한다.
- 커스텀 기본 공격은 성공한 실행당 1, 일반 액티브는 1, 강공·영역 핵심기는 실행 데이터의 2~3을 차감한다. 빗나감 비용은 각 스킬 데이터가 명시한다.
- 방어구는 최종 피해가 1 이상인 피격에서 1을 차감하되 초당 부위별 1회 상한을 둔다. 방패는 가드 피해 흡수·패링 시 실행 데이터 비용을 쓴다.
- `BROKEN`은 아이템 인스턴스를 보존하고 장비 스탯·공격·세트 효과를 비활성화한다. 장착 미러 클릭 시 수리 GUI로 이동한다.
- `ACTIVE → BROKEN` 전이마다 권위 `EquipmentBrokenEvent`, 감사 `EQUIPMENT_BROKEN`, Bukkit 호환용 합성 `PlayerItemBreakEvent`를 각각 한 번 발행한다. 합성 이벤트는 전이 직전 ItemStack 복사본을 전달하며 실제 삭제 권위가 아니다.
- slot 0 파손은 `MAIN_HAND` 슬롯 정보와 `equipment-broken:{instanceUuid}:{breakOrdinal}` 멱등 키를 사용한다. 차수는 인스턴스별 파손 성공 횟수+1이며, 복사본 생성 실패 시 파손 전이를 중단하고 성공 시 차수를 증가시킨 뒤 주손 파손 효과·사운드와 다음 틱 권위 미러 복원을 수행한다.
- 이미 `BROKEN`인 인스턴스에는 파손 이벤트를 재발행하지 않고, slot 1~8 바닐라 도구에는 합성 이벤트를 발행하지 않는다.
- 수리·강화·재련·분해는 `instanceUuid` 잠금을 공유하여 동시 실행과 복제를 막는다.

## 8. 이전 ID와 마이그레이션

| 이전 ID·패턴 | 처리 |
|---|---|
| `EQL-W10` | `UNARMED_COMBAT` 가상 프로필로 변환, 아이템 생성 금지 |
| `EQL-AR-U-SCOUT-*` 등 3개 | 부위 Material을 읽어 명시적 HEAD/CHEST/LEGS/FEET ID로 1회 변환 |
| `EQL-D10-W-{class}` | 저장된 weaponClass에 해당하는 현행 6개 ID 중 하나 선택 |
| `EQD20-EP-W01`, `EQD20-LG-W01` | 현행 instance weaponClass를 접미사 ID로 이동 |
| `EQD50-B30-W01`, `EQD50-B40-W01` | 현행 instance weaponClass를 접미사 ID로 이동 |
| `EQD20-AUG-R01/R02` | 장비 ID가 아니라 reforge modifier로 이동 |
| `EQD20/50-SET-*` | set definition으로만 보존, ItemStack 생성 금지 |

현재 템플릿에 대응하지 않는 과거 인스턴스는 관리자 복구함에 격리한다.

## 9. 합계와 검증

| 범주 | 수량 |
|---|---:|
| 상위 유틸리티 도구 | 16 |
| EQL 실제 장비(초반 세트·D10 전개 포함) | 59 |
| EQD20 실제 장비(무기·세트 전개 포함) | 46 |
| EQD50 실제 장비(무기·세트 전개 포함) | 57 |
| 생산 인벤토리 템플릿 합계 | 178 |
| 비아이템 가상/개조/세트 정의 | 10 |

필수 검증:

- 생산 레지스트리 178개와 등록 codexIndex가 1:1이며 이전 번호의 재사용은 0건
- 와일드카드·`현재 주무기군` 저장 ID·세트 정의 ItemStack 생성 0
- slot 0 전투 장비와 slot 1~8 유틸리티 도구의 입력 충돌 0
- 채집 슬롯 곡괭이의 허용 블록 채굴, 한 번의 채굴당 자원 원장 커밋 1회
- `PlayerItemDamageEvent` 1회당 원장 차감 1회, 바닐라 영구 삭제 0
- slot 0 파손 전이당 `EquipmentBrokenEvent`·호환 `PlayerItemBreakEvent` 각 1회, 재발행 0
- BROKEN 장비 효과·공격 0, 수리 뒤 동일 instanceUuid 복구
- 단검은 IRON_SWORD를 사용하고 PDC 무기군 값으로 검과 구분
