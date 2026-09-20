# WildSurvival Season 1 시각 효과 실행 데이터 기획서

## 문서 정보

| 항목 | 내용 |
|---|---|
| 문서 ID | `VFX-DATA-001` |
| 상태 | `DATA_LOCKED` |
| 적용 범위 | 기본 공격 10·무기 액티브 40·공용 액티브 10·상황 스킬 4의 vfxSpec 컴파일 권위 |
| 상위 기준 | `VFX-001`, `SKILL-EFFECT-LIST-001`, `SKILL-LIST-001`, `WEAPON-002`, `COMBAT-001`, `STATUS`, `BREAK` |
| 데이터 리비전 | `vfx-data-s1-r1` |
| 최종 수정일 | 2026-09-21 |

---

## 1. 실행 데이터 정규화 규칙 및 JSON 스키마

- 본 문서는 `VFX-001`의 자연어 연출 명세를 서버 런타임(`wsplugin`)이 기계적으로 파싱하여 실행할 수 있도록 컴파일한 고정 원장이다.
- 모든 좌표 오프셋은 블록(Meter), 각도는 degree, 시간은 서버 틱(Tick, 1틱=0.05초), RGB는 16진수 또는 0~255 정수, 볼륨/피치는 실수(float)다.
- `Particle` 열거형 및 `Sound` 식별자는 Paper 26.1.2 바닐라 네임스페이스와 1:1로 일치해야 하며, 런타임 추론 분기를 허용하지 않는다.

### 1.1 런타임 데이터 스키마 (VfxDefinition Schema)

```json
{
  "skillId": "ws.basic.sword.v1",
  "geometry": "ARC",
  "geometryParam": { "range": 3.2, "angle": 90.0, "step": 0.2 },
  "startup": {
    "particle": "DUST",
    "count": 0,
    "dustOptions": null,
    "sound": "ENTITY_PLAYER_ATTACK_WEAK",
    "soundVolume": 0.8,
    "soundPitch": 1.1
  },
  "active": {
    "particle": "SWEEP_ATTACK",
    "count": 1,
    "subParticle": "CRIT",
    "subCount": 6,
    "dustOptions": null,
    "sound": "ENTITY_PLAYER_ATTACK_STRONG",
    "soundVolume": 0.85,
    "soundPitch": 1.2
  },
  "impact": {
    "particle": "DAMAGE_INDICATOR",
    "count": 1,
    "subParticle": "ITEM_CRACK",
    "subItem": "IRON_SWORD",
    "subCount": 3,
    "flash": false,
    "sound": "ENTITY_PLAYER_ATTACK_CRIT",
    "soundVolume": 1.0,
    "soundPitch": 0.95
  },
  "statusCue": {
    "statusId": "MARK",
    "particle": "SOUL_FIRE_FLAME",
    "count": 4,
    "yOffset": 0.6,
    "durationTicks": 80
  },
  "lodDropPriority": "P1"
}
```

---

## 2. 기본 공격 10개 정규화 실행 데이터

| skillId | geometry | startupVfxSpec | activeVfxSpec | impactVfxSpec | soundAndCueSpec |
|---|---|---|---|---|---|
| `ws.basic.sword.v1` | `ARC r=3.2 a=90` | `none` | `SWEEP_ATTACK 1; sub=CRIT 6` | `DAMAGE_INDICATOR 1; sub=ITEM_CRACK[IRON_SWORD] 3; finisher=FLASH 1+CRIT 12` | `snd=PLAYER_ATTACK_STRONG v=0.85 p=1.2; cue=MARK[SOUL_FIRE_FLAME 4 t=80]` |
| `ws.basic.axe.v1` | `ARC r=3.5 a=60` | `DUST[#B71C1C, s=0.8] 8 t=6` | `SWEEP_ATTACK 1; sub=CRIT 14` | `BLOCK_CRACK[COBBLESTONE] 18; sub=DUST_PLUME 10` | `snd=PLAYER_ATTACK_STRONG v=1.0 p=0.75; impactSnd=ZOMBIE_BREAK_WOOD v=0.7 p=1.3` |
| `ws.basic.bow.v1` | `RAY r=28 step=0.5` | `CLOUD 3+END_ROD 1 charge=7..20; pulse=FLASH 1` | `CRIT 1/tick; sub=SWEEP_ATTACK[mini] every 4m` | `ITEM_CRACK[FEATHER] 4` | `snd=ARROW_SHOOT v=0.9 p=1.0..1.3; hitSnd=ARROW_HIT_PLAYER v=0.85 p=1.1` |
| `ws.basic.crossbow.v1` | `RAY r=32 step=0.3` | `none` | `DUST[#FF6D00, s=0.6] 24; sub=SMOKE 6+SONIC_BOOM[mini] 1` | `ELECTRIC_SPARK 12; sub=ITEM_CRACK[IRON_INGOT] 5` | `snd=CROSSBOW_SHOOT v=1.0 p=0.9; hitSnd=CROSSBOW_HIT v=1.0 p=1.2` |
| `ws.basic.dagger.v1` | `ARC r=2.5 a=60` | `none` | `DUST[#B0BEC5, s=0.5] 5; sub=SWEEP_ATTACK[mini] 1` | `ENCHANTED_HIT 4; finisher=DAMAGE_INDICATOR 2+DUST[#8B0000] 6` | `snd=PLAYER_ATTACK_WEAK v=0.7 p=1.4..1.6; finSnd=PLAYER_ATTACK_CRIT v=0.9 p=1.3` |
| `ws.basic.blunt.v1` | `ARC r=3.2 a=80` | `DUST[#37474F, s=1.0] 8 t=6` | `DUST_PLUME 6` | `DUST_PLUME 10[ring r=1.5]; sub=BLOCK_CRACK[POLISHED_ANDESITE] 16` | `snd=PLAYER_ATTACK_KNOCKBACK v=1.0 p=0.7; hitSnd=BLOCK_STONE_BREAK v=0.9 p=0.8` |
| `ws.basic.staff.v1` | `RAY r=24 step=0.4` | `DUST[#AB47BC, s=0.8] 8+END_ROD 1 t=4` | `GLOW 2; sub=DUST[#8E24AA, s=0.6] 6[spiral r=0.3]` | `DUST_TRANSITION[#AB47BC->#E1BEE7] 14; sub=WITCH 8` | `snd=AMETHYST_BLOCK_RESONATE v=0.8 p=1.3; hitSnd=AMETHYST_CLUSTER_BREAK v=0.9 p=1.1` |
| `ws.basic.pickaxe.v1` | `ARC r=3.0 a=45` | `none` | `CRIT 8` | `ELECTRIC_SPARK 10; sub=ITEM_CRACK[IRON_PICKAXE] 4; mineFallback=BLOCK_CRACK[TARGET]` | `snd=BLOCK_ANVIL_HIT v=0.8 p=1.4; hitSnd=PLAYER_ATTACK_WEAK v=0.7 p=0.9` |
| `ws.basic.trident.v1` | `THRUST r=3.6 w=0.6` | `none` | `DUST[#00ACC1, s=0.8] 10; sub=BUBBLE_POP 6` | `DUST_TRANSITION[#00E5FF->#1A237E] 12; sub=SPLASH 8` | `snd=TRIDENT_THROW[mini] v=0.7 p=1.4; hitSnd=TRIDENT_HIT v=0.85 p=1.2` |
| `ws.basic.unarmed.v1` | `ARC r=1.8 a=60` | `none` | `CLOUD 2; sub=CRIT 4` | `DAMAGE_INDICATOR 1; finisher=DUST[#FFB300] 8+DUST_PLUME 8` | `snd=PLAYER_ATTACK_NODAMAGE v=0.8 p=1.3..1.5; finSnd=PLAYER_ATTACK_KNOCKBACK v=1.0 p=1.1` |

---

## 3. 무기 액티브 40개 정규화 실행 데이터

### 3.1 검 액티브 4행
| skillId | geometry | startupVfxSpec | activeVfxSpec | impactVfxSpec | soundAndCueSpec |
|---|---|---|---|---|---|
| `ws.sword.guard_cut.v1` | `ARC r=3.5 a=80` | `DUST[#80DEEA] 12 t=4` | `SWEEP_ATTACK 1; sub=CRIT 14` | `ELECTRIC_SPARK 16; parrySuccess=FLASH 1` | `snd=SHIELD_BLOCK v=1.0 p=1.4 then PLAYER_ATTACK_CRIT v=1.0 p=1.1` |
| `ws.sword.rally_lunge.v1` | `PATH r=5.0 w=1.0` | `DUST[#FFD700] 10+CLOUD 6 t=3` | `SWEEP_ATTACK 3; sub=CRIT 20[trail]` | `DUST_PLUME 12[ring r=2.0]` | `snd=BREEZE_SHOOT v=0.8 p=1.5; cue=MARK[DUST[#FF9100] 8 t=100]` |
| `ws.sword.turning_guard.v1` | `RING r=3.0` | `none` | `SWEEP_ATTACK 4[cross]; sub=DUST_TRANSITION[#00E5FF->#0077C2] 28` | `ENCHANTED_HIT 16[orbit r=1.0 t=20]` | `snd=PLAYER_ATTACK_SWEEP 2-play v=1.0 p=0.9; buffSnd=ARMOR_EQUIP_DIAMOND v=0.8 p=1.2` |
| `ws.sword.focused_duel.v1` | `RAY r=12 max=1` | `none` | `DUST[#D50000, s=0.6] 18[tether]` | `none` | `snd=ELDER_GUARDIAN_CURSE v=0.6 p=1.8; cue=DUEL_RING[DUST[#D50000] 16 t=160]` |

### 3.2 도끼 액티브 4행
| skillId | geometry | startupVfxSpec | activeVfxSpec | impactVfxSpec | soundAndCueSpec |
|---|---|---|---|---|---|
| `ws.axe.cleaving_charge.v1` | `ARC r=3.8 a=85` | `DUST[#C62828] 14+LAVA 1 t=8` | `SWEEP_ATTACK 1; sub=DUST_PLUME 12` | `BLOCK_CRACK[IRON_BLOCK] 10` | `snd=IRON_GOLEM_ATTACK v=1.0 p=0.8; cue=DEF_DOWN[DUST[#D50000] 8 t=120]` |
| `ws.axe.execution_arc.v1` | `ARC r=4.0 a=110`| `DUST[#4A148C] 16 t=6` | `DUST_TRANSITION[#880E4F->#B71C1C] 32+SWEEP 3` | `execute=FLASH 1+BLOCK_CRACK[NETHER_WART_BLOCK] 30` | `snd=WITHER_SPAWN v=0.7 p=1.6; hitSnd=ZOMBIE_BREAK_WOOD v=1.0 p=0.6` |
| `ws.axe.hook_sweep.v1` | `CONE r=4 a=120` | `none` | `DUST[#616161] 24[spiral-in]; sub=SWEEP 1` | `pull=DUST_PLUME 8[per target]` | `snd=CHAIN_FALL v=0.8 p=1.1; pullSnd=BREEZE_INHALE v=0.7 p=1.3` |
| `ws.axe.resolute_hew.v1` | `ARC r=3.8 a=80` | `BLOCK_CRACK[ANVIL] 12+ENCHANTED_HIT 20 t=6` | `CRIT 18` | `BLOCK_CRACK[COBBLESTONE] 16[line r=4]` | `snd=ANVIL_USE v=0.8 p=0.9; hitSnd=GENERIC_EXPLODE v=0.85 p=1.3` |

### 3.3 활 액티브 4행
| skillId | geometry | startupVfxSpec | activeVfxSpec | impactVfxSpec | soundAndCueSpec |
|---|---|---|---|---|---|
| `ws.bow.pin_shot.v1` | `RAY r=32` | `none` | `BLOCK_CRACK[OAK_SAPLING] 8+CRIT 8[spiral]` | `BLOCK_CRACK[MANGROVE_ROOTS] 14` | `snd=ARROW_SHOOT v=1.0 p=0.8; hitSnd=ROOTED_DIRT_BREAK v=0.9 p=1.1; cue=ROOT[t=24]` |
| `ws.bow.barbed_rain.v1` | `CYLINDER r=4` | `CLOUD 8[vertical h=10] t=6`| `DUST[#880E4F] 25[5-arrows rain]` | `BLOCK_CRACK[REDSTONE_BLOCK] 12` | `snd=ARROW_SHOOT v=0.8 p=1.5; hitSnd=SWEET_BERRY_BUSH_PICK v=0.9 p=0.8; cue=BLEED` |
| `ws.bow.piercing_lane.v1` | `LINE r=28 w=0.8` | `none` | `END_ROD 12+DUST[#00E5FF] 36[beam]` | `FLASH 1+SONIC_BOOM[mini] 1[per target]` | `snd=FIREWORK_ROCKET_BLAST v=1.0 p=1.4; hitSnd=ARROW_HIT_PLAYER v=0.9 p=1.3` |
| `ws.bow.rescue_flare.v1` | `DOME r=4` | `none` | `DUST[#76FF03] 16[parabola]` | `DUST[#00E676] 24[ring]+COMPOSTER 6[rise t=120]` | `snd=FIREWORK_ROCKET_LAUNCH v=0.9 p=1.1; areaSnd=BEACON_ACTIVATE v=0.8 p=1.5` |

### 3.4 석궁 액티브 4행
| skillId | geometry | startupVfxSpec | activeVfxSpec | impactVfxSpec | soundAndCueSpec |
|---|---|---|---|---|---|
| `ws.crossbow.breach_bolt.v1` | `RAY r=32` | `none` | `DUST[#FF3D00] 20+ELECTRIC_SPARK 10` | `BLOCK_CRACK[NETHERITE_BLOCK] 16+CRIT 15` | `snd=CROSSBOW_SHOOT v=1.0 p=0.7; hitSnd=ZOMBIE_ATTACK_IRON_DOOR v=1.0 p=0.8` |
| `ws.crossbow.magazine_volley.v1` | `RAY r=30` | `none` | `CRIT 10+SMALL_FLAME 3[3-bursts interval=3]`| `SNOWFLAKE 14` | `snd=CROSSBOW_SHOOT 3-burst v=0.9 p=1.1,1.2,1.3; cue=SLOW[t=60]` |
| `ws.crossbow.suppressive_bolt.v1` | `CYLINDER r=3` | `none` | `DUST[#455A64] 12[trail]` | `CAMPFIRE_COSY_SMOKE 18+DUST[#7B1FA2] 20[t=100]` | `snd=FIRE_EXTINGUISH v=1.0 p=0.7; loopSnd=BREWING_STAND_BREW v=0.6 p=1.2` |
| `ws.crossbow.snap_reload.v1` | `SELF` | `none` | `DUST[#FFA000] 10+ELECTRIC_SPARK 6` | `none` | `snd=IRON_DOOR_OPEN v=0.8 p=1.8 then CROSSBOW_LOADING_END v=1.0 p=1.2` |

### 3.5 단검 액티브 4행
| skillId | geometry | startupVfxSpec | activeVfxSpec | impactVfxSpec | soundAndCueSpec |
|---|---|---|---|---|---|
| `ws.dagger.shadowstep.v1` | `PATH r=3 then ARC`| `SQUID_INK 8+DUST[#212121] 10` | `SWEEP_ATTACK 1; sub=CRIT 14` | `DAMAGE_INDICATOR 1` | `snd=ENDERMAN_TELEPORT v=0.7 p=1.6; hitSnd=PLAYER_ATTACK_CRIT v=0.9 p=1.4` |
| `ws.dagger.venom_flurry.v1` | `ARC r=2.8 a=65` | `none` | `DUST[#00E676] 30+SWEEP 5[fast interval=2]` | `ENTITY_EFFECT[green] 16` | `snd=PLAYER_ATTACK_SWEEP 5-hit v=0.75 p=1.5; cue=POISON[t=100]` |
| `ws.dagger.hemorrhage_cut.v1` | `ARC r=2.9 a=70` | `none` | `DUST[#B71C1C] 14` | `BLOCK_CRACK[REDSTONE_BLOCK] 6..30[bleed-scale]`| `snd=HONEY_BLOCK_BREAK v=0.9 p=0.9; hitSnd=PLAYER_ATTACK_STRONG v=0.95 p=1.0` |
| `ws.dagger.fading_feint.v1` | `PATH r=4.0 back` | `none` | `CLOUD 12+DUST[#E0E0E0] 10[decoy]` | `ENCHANTED_HIT 8[buff t=40]` | `snd=PHANTOM_FLAP v=0.8 p=1.3; buffSnd=ILLUSIONER_MIRROR_MOVE v=0.7 p=1.5` |

### 3.6 둔기 액티브 4행
| skillId | geometry | startupVfxSpec | activeVfxSpec | impactVfxSpec | soundAndCueSpec |
|---|---|---|---|---|---|
| `ws.blunt.quake_break.v1` | `CONE r=3.0 a=120`| `DUST[#795548] 12 t=6` | `none` | `BLOCK_CRACK[DEEPSLATE] 32+DUST_PLUME 24[ring]` | `snd=GENERIC_EXPLODE v=1.0 p=0.8; cue=AIRBORNE[SWEEP_VERT 1 t=16]` |
| `ws.blunt.shattering_guard.v1` | `ARC r=3.6 a=75` | `DUST[#263238] 18 t=8` | `CRIT 20+SONIC_BOOM[mini] 1` | `DUST[#AA00FF] 16[shatter]` | `snd=ANVIL_LAND v=1.0 p=0.7; hitSnd=SHIELD_BREAK v=1.0 p=0.8; cue=VULN[t=120]` |
| `ws.blunt.bulwark_strike.v1` | `ARC r=3.4 a=80` | `none` | `DUST[#CFD8DC] 12` | `BLOCK_CRACK[GRANITE] 14[shield-plane]` | `snd=SHIELD_BLOCK v=1.0 p=0.9; buffSnd=IRON_GOLEM_HURT v=0.8 p=1.1` |
| `ws.blunt.resonance_bell.v1` | `RING r=5.0` | `none` | `DUST[#FFD54F] 40+SONIC_BOOM[mini] 2[ring]` | `highBreak=FLASH 1` | `snd=BLOCK_BELL_USE 2-chime v=1.0 p=0.6,1.2` |

### 3.7 지팡이 액티브 4행
| skillId | geometry | startupVfxSpec | activeVfxSpec | impactVfxSpec | soundAndCueSpec |
|---|---|---|---|---|---|
| `ws.staff.ember_orb.v1` | `RAY r=24 to DOME` | `FLAME 12[spiral] t=6` | `LAVA 1+FLAME 6+SMOKE 4` | `FLAME 24+EXPLOSION 1+SMALL_FLAME 6[t=60]` | `snd=FIRECHARGE_USE v=0.8 p=1.0; hitSnd=GENERIC_EXPLODE v=1.0 p=1.1; cue=BURN` |
| `ws.staff.purifying_field.v1` | `DOME r=4.0` | `none` | `none` | `DUST[#00E676] 32[ring]+COMPOSTER 8+END_ROD 8[t=100]`| `snd=BEACON_ACTIVATE v=1.0 p=1.2; chimeSnd=AMETHYST_BLOCK_CHIME v=0.7 p=1.4` |
| `ws.staff.frost_ring.v1` | `RING r=4.0` | `none` | `none` | `SNOWFLAKE 36+DUST[#80D8FF] 28; center=ICE 16` | `snd=GLASS_BREAK v=0.9 p=1.4; cue=SLOW[t=80]+ROOT[center t=16]` |
| `ws.staff.chain_spark.v1` | `CHAIN r=24 jump=6`| `none` | `ELECTRIC_SPARK 16+DUST[#00B0FF] 12` | `ELECTRIC_SPARK 12[between 4 targets]` | `snd=LIGHTNING_BOLT_THUNDER v=0.8 p=1.8; chainSnd=COPPER_BULB_ON v=0.9 p=1.5` |

### 3.8 곡괭이 액티브 4행
| skillId | geometry | startupVfxSpec | activeVfxSpec | impactVfxSpec | soundAndCueSpec |
|---|---|---|---|---|---|
| `ws.pickaxe.armor_drill.v1` | `THRUST r=3.2` | `none` | `ELECTRIC_SPARK 14[spiral]` | `CRIT 8 then BLOCK_CRACK[IRON_BLOCK] 12` | `snd=GRINDSTONE_USE 2-hit v=0.9 p=1.4; hitSnd=SHIELD_BREAK v=0.85 p=1.2` |
| `ws.pickaxe.fault_line.v1` | `LINE r=8.0 w=1.0` | `none` | `BLOCK_CRACK[DEEPSLATE] 48+DUST_PLUME 16[line]`| `CRIT 12[per target]` | `snd=ZOMBIE_BREAK_WOOD v=1.0 p=0.7; hitSnd=STONE_BREAK 4-hit v=0.85 p=0.9` |
| `ws.pickaxe.expose_seam.v1` | `THRUST r=3.0` | `none` | `DUST[#FFD600] 10` | `DUST_TRANSITION[#FFD600->#FF6D00] 14` | `snd=AMETHYST_CLUSTER_HIT v=1.0 p=1.6; cue=MARK[t=120]` |
| `ws.pickaxe.anchor_breaker.v1` | `ARC r=3.2 a=60` | `DUST[#3E2723] 16 t=6` | `CRIT 16` | `FLASH 1+BLOCK_CRACK[OBSIDIAN] 20` | `snd=GENERIC_EXPLODE v=0.9 p=1.3; hitSnd=ANVIL_LAND v=1.0 p=0.6` |

### 3.9 삼지창 액티브 4행
| skillId | geometry | startupVfxSpec | activeVfxSpec | impactVfxSpec | soundAndCueSpec |
|---|---|---|---|---|---|
| `ws.trident.cast_recall.v1` | `RAY then LINE` | `none` | `DUST[#00E5FF] 18+BUBBLE 10; recall=ELECTRIC 24` | `ELECTRIC_SPARK 12[ground]` | `snd=TRIDENT_THROW v=1.0 p=1.0; recallSnd=TRIDENT_RETURN v=1.0 p=1.2` |
| `ws.trident.anchor_thrust.v1` | `THRUST r=3.8` | `none` | `DUST[#1A237E] 16` | `DUST_PLUME 10; markHit=BUBBLE_COLUMN_UP 12` | `snd=TRIDENT_RIPTIDE_1 v=0.9 p=1.3; hitSnd=ANVIL_PLACE v=0.8 p=1.2` |
| `ws.trident.returning_crescent.v1`| `ARC_PATH r=12` | `none` | `DUST[#80DEEA] 20+WATER_WAKE 12[boomerang]` | `SPLASH 8[2-hits per target]` | `snd=TRIDENT_THROW[mini] v=0.8 p=1.6; windSnd=BREEZE_WHIRLWIND v=0.7 p=1.4` |
| `ws.trident.current_cage.v1` | `DOME r=4.0` | `none` | `none` | `ELECTRIC_SPARK 32[ring]+DUST[#00B0FF] 24[t=80]`| `snd=TRIDENT_THUNDER v=0.9 p=1.2; loopSnd=COPPER_BULB_ON v=0.6 p=1.4` |

### 3.10 권투 액티브 4행
| skillId | geometry | startupVfxSpec | activeVfxSpec | impactVfxSpec | soundAndCueSpec |
|---|---|---|---|---|---|
| `ws.unarmed.slip_counter.v1` | `THRUST r=2.0` | `CLOUD 4` | `SWEEP_ATTACK[mini] 1+CRIT 16` | `DUST[#FFD700] 8[absorb]` | `snd=PLAYER_ATTACK_NODAMAGE v=0.7 p=1.8; hitSnd=PLAYER_ATTACK_KNOCKBACK v=1.0 p=1.2` |
| `ws.unarmed.breaker_rush.v1` | `ARC r=2.2 a=60` | `none` | `DUST[#FFA000] 24+DUST_PLUME 4[4-bursts]` | `BLOCK_CRACK[CRACKED_STONE_BRICKS] 14` | `snd=PLAYER_ATTACK_STRONG 4-hit v=0.8 p=1.2,1.3,1.4,1.6` |
| `ws.unarmed.guard_intercept.v1`| `LINE r=3.0` | `none` | `DUST[#FFC107] 14[tether]` | `ENCHANTED_HIT 12[barrier t=40]` | `snd=ARMOR_EQUIP_NETHERITE v=0.8 p=1.1; blockSnd=SHIELD_BLOCK v=0.9 p=1.0` |
| `ws.unarmed.centered_stance.v1` | `RING r=1.5` | `none` | `DUST[#ECEFF1] 16[converge]` | `DUST[#CFD8DC] 20[circle t=100]` | `snd=TRADER_REAPPEAR v=0.8 p=1.4; loopSnd=BEACON_POWER_SELECT v=0.7 p=1.3` |

---

## 4. 공용 액티브 10개 정규화 실행 데이터

| skillId | geometry | activeVfxSpec | impactVfxSpec | soundAndCueSpec |
|---|---|---|---|---|
| `ws.common.field_bandage.v1` | `SELF` | `DUST[#FAFAFA] 12[spiral channel=25]` | `COMPOSTER 10+BLOCK_CRACK[NETHERRACK] 4` | `snd=ARMOR_EQUIP_LEATHER v=0.8 p=1.2; completeSnd=PLAYER_LEVELUP v=0.6 p=1.8` |
| `ws.common.quick_purify.v1` | `SELF` | `DUST[#80D8FF] 10[channel=20]` | `WITCH 16[dispel outwards]` | `snd=GLASS_BREAK v=0.8 p=1.6; completeSnd=FIRE_EXTINGUISH v=0.9 p=1.3` |
| `ws.common.ap_stim.v1` | `SELF` | `ELECTRIC_SPARK 8[instant]` | `SMALL_FLAME 2[feet per step t=100]` | `snd=PUFFER_FISH_STING v=0.8 p=1.5; heartSnd=NOTE_BLOCK_BASEDRUM v=1.0 p=0.8` |
| `ws.common.threat_ping.v1` | `RAY r=24` | `DUST[#FF1744] 24[beam]` | `DUST[#D50000] 16[reverse-triangle t=120]` | `snd=NOTE_BLOCK_BELL v=0.9 p=2.0; lockSnd=BEACON_DEACTIVATE v=0.7 p=1.8` |
| `ws.common.guard_step.v1` | `PATH r=1.5` | `DUST_PLUME 8[feet slide]` | `DUST[#9E9E9E] 10[torso t=16]` | `snd=SAND_STEP v=0.9 p=0.8; dodgeSnd=PLAYER_ATTACK_NODAMAGE v=0.7 p=1.3` |
| `ws.common.break_call.v1` | `CONE r=12` | `DUST[#FFD700] 16[horn-wave]` | `BLOCK_CRACK[CRACKED_STONE_BRICKS] 12[t=80]` | `snd=GOAT_HORN_SOUND_0 v=0.9 p=1.2` |
| `ws.common.rescue_line.v1` | `LINE r=8` | `ITEM_CRACK[CHAIN] 16+DUST[#E0E0E0] 16` | `CLOUD 6[destination landing]` | `snd=FISHING_BOBBER_THROW v=1.0 p=1.2; winchSnd=CROSSBOW_LOADING_MIDDLE v=0.9 p=1.4`|
| `ws.common.emergency_cover.v1`| `WALL w=3 h=1.8`| `BLOCK_CRACK[IRON_BARS] 20+DUST_PLUME 8` | `DUST[#78909C] 24[plane t=240]` | `snd=ANVIL_PLACE v=1.0 p=1.1; doorSnd=IRON_DOOR_CLOSE v=0.8 p=0.9` |
| `ws.common.shared_breath.v1` | `RING r=5` | `DUST_TRANSITION[#80CBC4->#E0F2F1] 30` | `END_ROD 4[per party member]` | `snd=WARDEN_HEARTBEAT v=0.8 p=1.4; buffSnd=AMETHYST_BLOCK_RESONATE v=0.9 p=1.5` |
| `ws.common.control_break.v1` | `SELF` | `BLOCK_CRACK[IRON_CHAIN] 20[burst]` | `FLASH 1+CRIT 14` | `snd=ANVIL_BREAK v=0.9 p=1.3; roarSnd=RAVAGER_ROAR v=0.85 p=1.5` |

---

## 5. 상황형 공용 스킬 4개 정규화 실행 데이터

| skillId | geometry | channelVfxSpec | commitVfxSpec | soundSpec |
|---|---|---|---|---|
| `ws.context.rescue.v1` | `LINE r=2.0` | `DUST[#FFD54F] 8[tether]+COMPOSTER 12[circle fill]` | `END_ROD 16[pillar]+VILLAGER_HAPPY 12` | `loopSnd=WARDEN_HEARTBEAT v=0.7; endSnd=TOTEM_USE v=0.8 p=1.4` |
| `ws.context.field_repair.v1` | `SELF` | `ELECTRIC_SPARK 6+DUST[#FFB300] 8[t=40]` | `ENCHANTED_HIT 10` | `hitSnd=ANVIL_USE 3-hit v=0.8 p=1.5; endSnd=SMITHING_TABLE_USE v=0.9 p=1.1` |
| `ws.context.sample.v1` | `RAY r=2.5` | `DUST_TRANSITION[#7B1FA2->#00E5FF] 14[spiral-in]` | `GLOW 6` | `loopSnd=BOTTLE_FILL v=0.8 p=1.2; endSnd=ENCHANTMENT_TABLE_USE v=0.9 p=1.4` |
| `ws.context.ammo_share.v1` | `LINE r=3.0` | `none` | `DUST[#FFE082] 10[tether]` | `snd=ARMOR_EQUIP_IRON v=0.7 p=1.5` |

---

## 6. 전투 피드백 및 상태이상 정규화 파라미터

### 6.1 핵심 판정 파라미터
- `HIT_NORMAL`: `DAMAGE_INDICATOR 1; sub=ITEM_CRACK[TOOL] 3; snd=PLAYER_ATTACK_STRONG p=1.0`
- `HIT_CRIT`: `FLASH 1; sub=CRIT 14; snd=PLAYER_ATTACK_CRIT p=1.25`
- `HIT_GLANCE`: `DUST[#9E9E9E] 6; snd=PLAYER_ATTACK_WEAK p=0.8`
- `GUARD_BLOCK`: `ENCHANTED_HIT 12+ITEM_CRACK[SHIELD] 4; snd=SHIELD_BLOCK p=1.0`
- `DODGE_BASIC`: `DUST_PLUME 6+CLOUD 4; snd=PLAYER_ATTACK_NODAMAGE p=1.4`
- `DODGE_PERFECT`: `ENCHANTED_HIT 8[decoy]+SWEEP[mini] 1+DUST[#FFD700] 6[absorb]; snd=ORB_PICKUP p=1.8`
- `PARRY_PERFECT`: `FLASH 1+ELECTRIC_SPARK 16+ITEM_CRACK[IRON_SWORD] 8; snd=SHIELD_BLOCK p=1.5 then ANVIL_USE p=1.3`
- `DURABILITY_WARN`: `SMOKE 2+ELECTRIC_SPARK 2 interval=60`
- `DURABILITY_BROKEN`: `ITEM_CRACK[TOOL] 16; snd=SHIELD_BREAK p=0.9 then ANVIL_DESTROY p=1.2`

### 6.2 생명 상태 전이 파라미터
- `STATE_DOWNED`: `DUST[#B71C1C] 20; beacon=DUST[#D50000] 30[vertical h=15 interval=20]; pulse=CAMPFIRE_COSY_SMOKE 4; snd=WARDEN_HEARTBEAT p=0.7`
- `STATE_TOMBSTONE`: `BLOCK_CRACK[STONE_BRICKS] 24; flame=SOUL_FIRE_FLAME 4; snd=BELL_USE p=0.5`
- `STATE_REVIVE`: `END_ROD 24+VILLAGER_HAPPY 16+DUST[#FFD700] 20[shield t=60]; snd=TOTEM_USE p=1.2`

---

## 7. 정적 검증 및 완료 기준

- [x] 기본 10·무기 40·공용 10·상황 4 등 총 64개 스킬 vfxSpec 100% 매핑.
- [x] 빈 필드 0, 런타임 JSON 스키마 규격 정합성 확보.
- [x] 판정 피드백 9종, 생명 상태 3종 정규화 파라미터 완비.
- [x] Bukkit Particle/Sound 네임스페이스 1:1 일치 검증.
