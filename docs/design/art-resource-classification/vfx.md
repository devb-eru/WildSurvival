# 전투·상태 효과

현행 플레이어 스킬 49개, 적 행동 69개와 보스 패턴 48개, 상태이상 21종을 다룬다. 같은 텍스처나 연출을 여러 ID에서 쓰면 해당 리소스의 위치를 연결한다. HUD 아이콘은 [UI·HUD](ui.md)에서 확인한다. [아트 목록][art-vfx]

분류는 독립적으로 필요한 2D 아틀라스와 Blockbench 모델을 가리킨다. Blender 장면, Java 아이템 모델의 UV 텍스처와 Paper 파티클은 리소스 칸에 적었다. **후보**는 새 제작 제안이다. 게임에서 읽기 어려운 범위나 방향을 먼저 검증할 수 있다.

## 플레이어 스킬

플레이어 스킬의 기획 사양을 기준으로 입자와 기하 정보를 정리했다. Paper의 공용 코드는 스킬에 맞춘 호·원·직선·연결선과 입자·소리를 제공한다. Blender 원본 파일과 장면 이름, 받아치기 베기의 전용 리소스팩과 재생 코드를 확인했다. [스킬 데이터][skills] · [공용 구현][skill-vfx] · [전용 연출][guard-runtime]

### 기본 공격

| ID · 이름 | 현재·기획 표현 | 분류 | 필요한 리소스 | 근거 |
| --- | --- | --- | --- | --- |
| `ws.basic.sword.v1` SWORD 기본 공격 | 부채꼴 베기, 적중 파편, 마무리 섬광과 표식 | 해당 없음 | 바닐라 입자·공용 VFX | [실행 데이터][vfx-data] |
| `ws.basic.axe.v1` AXE 기본 공격 | 붉은 준비 입자, 도끼날 궤적과 지면 파편 | 해당 없음 | 바닐라 입자·공용 VFX | [실행 데이터][vfx-data] |
| `ws.basic.bow.v1` BOW 기본 공격 | 시위를 당길 때 섬광, 화살 궤적과 착탄 깃털 | 해당 없음 | 바닐라 입자·공용 VFX | [실행 데이터][vfx-data] |
| `ws.basic.crossbow.v1` CROSSBOW 기본 공격 | 주황색 발사 먼지·연기, 착탄 불꽃과 철 파편 | 해당 없음 | 기존 [Blender 장면][crossbow-vfx] 재사용 검토 | [실행 데이터][vfx-data] |
| `ws.basic.dagger.v1` DAGGER 기본 공격 | 짧은 전방 궤적, 마무리 타격에 붉은 먼지 | 해당 없음 | 기존 [Blender 장면][dagger-vfx] 재사용 검토 | [실행 데이터][vfx-data] |
| `ws.basic.staff.v1` STAFF 기본 공격 | 보라색 직선 궤적과 나선, 착탄 마녀 입자 | 해당 없음 | 기존 [Blender 장면][staff-vfx] 재사용 검토 | [실행 데이터][vfx-data] |
| `ws.basic.unarmed.v1` UNARMED 기본 공격 | 짧은 전방 타격, 마무리 황금 먼지 | 해당 없음 | 기존 [Blender 장면][boxing-vfx] 재사용 검토 | [실행 데이터][vfx-data] |

### 무기 액티브

| ID · 이름 | 현재·기획 표현 | 분류 | 필요한 리소스 | 근거 |
| --- | --- | --- | --- | --- |
| `ws.sword.guard_cut.v1` 받아치기 베기 | 게임용 8프레임 검격 모델·적중 입자 | 해당 없음 | 기존 Java 아이템 모델 8개와 공용 UV PNG 1장. [검 원본][sword-vfx]·[게임 타이밍 원본][guard-cut] | [전용 연출][guard-runtime] · [팩 파일][guard-pack] · [1프레임 모델][guard-model] |
| `ws.sword.rally_lunge.v1` 집결 돌진 | 황금 먼지, 돌진 경로의 베기와 도착점 먼지 링·표식 | 해당 없음 | 기존 [Blender 장면][sword-vfx] 재사용 검토 | [실행 데이터][vfx-data] |
| `ws.sword.turning_guard.v1` 선회 방벽 | 교차 베기와 청색 원형 궤적, 계속 도는 방어 입자 | 해당 없음 | 기존 [Blender 장면][sword-vfx] 재사용 검토 | [실행 데이터][vfx-data] |
| `ws.sword.focused_duel.v1` 결투 표식 | 시전자와 결투 대상의 붉은 연결선, 대상 발밑 원 | 해당 없음 | 기존 [Blender 장면][sword-vfx] 재사용 검토 | [실행 데이터][vfx-data] |
| `ws.axe.cleaving_charge.v1` 쪼개는 축력 | 붉은 준비 먼지와 내리치기, 적중 철 파편과 방어력 감소 표식 | 해당 없음 | 기존 [Blender 장면][axe-vfx] 재사용 검토 | [실행 데이터][vfx-data] |
| `ws.axe.execution_arc.v1` 처형 호 | 보라에서 붉은색으로 옮겨 가는 넓은 베기. 처형 시 섬광·파편 | 해당 없음 | 기존 [Blender 장면][axe-vfx] 재사용 검토 | [실행 데이터][vfx-data] |
| `ws.axe.hook_sweep.v1` 갈고리 휩쓸기 | 전방 부채꼴 안쪽으로 모이는 나선과 끌려오는 대상의 먼지 | 해당 없음 | 기존 [Blender 장면][axe-vfx] 재사용 검토 | [실행 데이터][vfx-data] |
| `ws.axe.resolute_hew.v1` 버티는 참격 | 준비 중 모루 파편, 참격 시 전방 지면 파편 | 해당 없음 | 기존 [Blender 장면][axe-vfx] 재사용 검토 | [실행 데이터][vfx-data] |
| `ws.bow.pin_shot.v1` 고정 사격 | 직선 화살과 뿌리 파편, 대상 속박 | 해당 없음 | 기존 [Blender 장면][bow-vfx] 재사용 검토 | [실행 데이터][vfx-data] |
| `ws.bow.barbed_rain.v1` 가시비 | 수직 전조, 낙하 화살 다섯 발과 착탄 출혈 파편 | 해당 없음 | 기존 [Blender 장면][bow-vfx] 재사용 검토 | [실행 데이터][vfx-data] |
| `ws.bow.piercing_lane.v1` 관통선 | 밝은 직선 궤적과 관통 대상별 섬광 | 해당 없음 | 기존 [Blender 장면][bow-vfx] 재사용 검토 | [실행 데이터][vfx-data] |
| `ws.bow.rescue_flare.v1` 구조 신호 화살 | 녹색 포물선 궤적, 착탄 후 아군용 원형 범위와 상승 입자 | 해당 없음 | 기존 [Blender 장면][bow-vfx] 재사용 검토 · [투사체 표현](entities.md)은 `ENT-PROJ-PLAYER-RESCUE-FLARE` 참조 | [실행 데이터][vfx-data] |
| `ws.crossbow.breach_bolt.v1` 파쇄 볼트 | 붉은 볼트 궤적, 착탄 불꽃과 네더라이트 파편 | 해당 없음 | 기존 [Blender 장면][crossbow-vfx] 재사용 검토 | [실행 데이터][vfx-data] |
| `ws.crossbow.magazine_volley.v1` 탄창 일제사 | 세 번의 발사 불꽃, 착탄 뒤 둔화 눈송이 | 해당 없음 | 기존 [Blender 장면][crossbow-vfx] 재사용 검토 | [실행 데이터][vfx-data] |
| `ws.crossbow.suppressive_bolt.v1` 제압 볼트 | 볼트 궤적과 착탄 지점에 남는 보라색 장판·연기 | 해당 없음 | 기존 [Blender 장면][crossbow-vfx] 재사용 검토 | [실행 데이터][vfx-data] |
| `ws.crossbow.snap_reload.v1` 순간 장전 | 시전자 주변 황색 먼지와 장전 불꽃 | 해당 없음 | 기존 [Blender 장면][crossbow-vfx] 재사용 검토 | [실행 데이터][vfx-data] |
| `ws.dagger.shadowstep.v1` 그림자 걸음 베기 | 먹물 이동 잔상, 이동 직후 베기와 적중 입자 | 해당 없음 | 기존 [Blender 장면][dagger-vfx] 재사용 검토 | [실행 데이터][vfx-data] |
| `ws.dagger.venom_flurry.v1` 맹독 난무 | 빠른 다섯 번의 베기, 녹색 독 입자 | 해당 없음 | 기존 [Blender 장면][dagger-vfx] 재사용 검토 | [실행 데이터][vfx-data] |
| `ws.dagger.hemorrhage_cut.v1` 개방 상처 | 붉은 베기, 출혈에 맞춰 늘어나는 적중 파편 | 해당 없음 | 기존 [Blender 장면][dagger-vfx] 재사용 검토 | [실행 데이터][vfx-data] |
| `ws.dagger.fading_feint.v1` 이탈 기만 | 후퇴 경로의 연기와 잔상, 강화 상태 입자 | 해당 없음 | 기존 [Blender 장면][dagger-vfx] 재사용 검토 | [실행 데이터][vfx-data] |
| `ws.staff.ember_orb.v1` 잔불 구체 | 불꽃 구체, 착탄 폭발과 남는 불씨 | 해당 없음 | 기존 [Blender 장면][staff-vfx] 재사용 검토 | [실행 데이터][vfx-data] |
| `ws.staff.purifying_field.v1` 정화장 | 녹색 원형 경계와 유지되는 정화 입자 | 해당 없음 | 기존 [Blender 장면][staff-vfx] 재사용 검토 | [실행 데이터][vfx-data] |
| `ws.staff.frost_ring.v1` 수정 고리 | 눈송이와 서리 고리, 중심의 얼음 파편과 속박 | 해당 없음 | 기존 [Blender 장면][staff-vfx] 재사용 검토 | [실행 데이터][vfx-data] |
| `ws.staff.chain_spark.v1` 연쇄 전류 | 전류가 진행하는 궤적과 네 대상 사이 불꽃 | 해당 없음 | 기존 [Blender 장면][staff-vfx] 재사용 검토 | [실행 데이터][vfx-data] |
| `ws.unarmed.slip_counter.v1` 흘리기 반격 | 회피 뒤 짧은 반격 궤적과 환급을 알리는 황금 입자 | 해당 없음 | 기존 [Blender 장면][boxing-vfx] 재사용 검토 | [실행 데이터][vfx-data] |
| `ws.unarmed.breaker_rush.v1` 파쇄 연타 | 네 번의 타격 먼지와 마무리 돌 파편 | 해당 없음 | 기존 [Blender 장면][boxing-vfx] 재사용 검토 | [실행 데이터][vfx-data] |
| `ws.unarmed.guard_intercept.v1` 가로막기 | 아군 앞 방어막과 시전자 쪽으로 난 연결선 | 해당 없음 | 기존 [Blender 장면][boxing-vfx] 재사용 검토 | [실행 데이터][vfx-data] |
| `ws.unarmed.centered_stance.v1` 중심 자세 | 시전자 주변에 모이는 흰 먼지와 지속 원형 표식 | 해당 없음 | 기존 [Blender 장면][boxing-vfx] 재사용 검토 | [실행 데이터][vfx-data] |

### 공용 액티브

| ID · 이름 | 현재·기획 표현 | 분류 | 필요한 리소스 | 근거 |
| --- | --- | --- | --- | --- |
| `ws.common.field_bandage.v1` 전투 붕대 | 시전자 주위를 도는 흰 나선과 치료 완료 입자 | 해당 없음 | 바닐라 입자·공용 VFX | [실행 데이터][vfx-data] |
| `ws.common.quick_purify.v1` 신속 정화 | 옅은 청색 준비 먼지와 밖으로 퍼지는 정화 입자 | 해당 없음 | 바닐라 입자·공용 VFX | [실행 데이터][vfx-data] |
| `ws.common.ap_stim.v1` 행동 자극 | 짧은 전기 불꽃, 이동할 때 발밑에 남는 불씨 | 해당 없음 | 바닐라 입자·공용 VFX | [실행 데이터][vfx-data] |
| `ws.common.threat_ping.v1` 위협 지목 | 조준 직선과 대상 머리 위 역삼각형 | 해당 없음 | 바닐라 입자·공용 VFX | [실행 데이터][vfx-data] |
| `ws.common.guard_step.v1` 방어 보법 | 발밑 이동 먼지와 상체 보호 입자 | 해당 없음 | 바닐라 입자·공용 VFX | [실행 데이터][vfx-data] |
| `ws.common.break_call.v1` 파쇄 지시 | 전방 부채꼴 경적 파동, 파쇄 대상의 돌 파편 | 해당 없음 | 바닐라 입자·공용 VFX | [실행 데이터][vfx-data] |
| `ws.common.rescue_line.v1` 구조 견인선 | 시전자와 구조 대상을 잇는 쇠사슬·먼지, 도착점 연기 | 해당 없음 | 바닐라 입자·공용 VFX | [실행 데이터][vfx-data] |
| `ws.common.emergency_cover.v1` 임시 엄폐 | 철창·먼지 파편과 설치 뒤 유지되는 평면 경계 | 해당 없음 | 바닐라 입자·공용 VFX · [엄폐물 표현](entities.md)은 `ENT-DEPLOY-EMERGENCY-COVER` 참조 | [실행 데이터][vfx-data] |
| `ws.common.shared_breath.v1` 함께 숨쉬기 | 시전자 중심 고리, 파티원 둘레에 나타나는 빛 입자 | 해당 없음 | 바닐라 입자·공용 VFX | [실행 데이터][vfx-data] |
| `ws.common.control_break.v1` 억제 해제 | 사슬 조각과 제어 해제 섬광 | 해당 없음 | 바닐라 입자·공용 VFX | [실행 데이터][vfx-data] |

### 상황형 공용

| ID · 이름 | 현재·기획 표현 | 분류 | 필요한 리소스 | 근거 |
| --- | --- | --- | --- | --- |
| `ws.context.rescue.v1` 빈사 구조 | 구조자와 대상 연결선, 완료 시 빛기둥 | 해당 없음 | 바닐라 입자·공용 VFX | [실행 데이터][vfx-data] |
| `ws.context.field_repair.v1` 야전 수리 | 수리 중 전기 불꽃, 완료 시 반짝이는 입자 | 해당 없음 | 바닐라 입자·공용 VFX | [실행 데이터][vfx-data] |
| `ws.context.sample.v1` 표본 채취 | 채취 대상으로 모이는 색 전환 나선과 채취광 | 해당 없음 | 바닐라 입자·공용 VFX | [실행 데이터][vfx-data] |
| `ws.context.ammo_share.v1` 탄약 전달 | 시전자와 전달 대상의 밝은 노란 연결선 | 해당 없음 | 바닐라 입자·공용 VFX | [실행 데이터][vfx-data] |

## 적 행동과 보스 패턴

경계와 시간은 행동별 기획 사양에서 가져왔다. 코드에서는 일반 적의 눈과 대상 발밑에 전조 입자를 내고 액션바에 패턴을 알린다. 보스는 공용 전조를 사용한다. Day 10의 일부 패턴에서는 선·영역·협동 오브젝트를 별도로 그린다. [행동 데이터][actions] · [적 전조 코드][combat] · [보스 패턴 코드][boss-code]

### 적 행동

| 행동·패턴 ID | 대상 ID | 기획 전조 | 분류 | 필요한 리소스 | 근거 |
| --- | --- | --- | --- | --- | --- |
| `ED10-HUNGRY-CLAW` | `EN-D1-01` | 전방 호 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED10-FLANK-LEAP` | `EN-D1-02` | 도약 방향과 착지 원 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED20-WEAKEN-CLAW` | `EN-D11-01` | 전방 타격 경계와 상태 문자 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED20-TOXIN-DART` | `EN-D11-02` | 투사체 방향과 상태 문자 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED20-THERMAL-CORE` | `EN-D12-01` | 낙하 지점 원 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED20-REVERSE-CARAPACE` | `EN-D12-02` | 방향·약점 표시 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED20-HEMATIC-LEAP` | `EN-D13-01` | 도약·착지점과 상태 문자 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED20-STATUS-AMPLIFY` | `EN-D13-02` | 약화 지속을 알리는 상태 문자 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED20-EXECUTION-SLAM` | `EN-D14-01` | 구조 대상 주변 위험 경계 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED20-BIND-LINE` | `EN-D14-02` | 직선 경계와 상태 문자 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED20-ALTERNATING-BARRIER` | `EN-D15-01` | 공격 축 교대 문자 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED20-AUGMENT-SIGNAL` | `EN-D15-02` | 연결된 아군 적과 효과 문자 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED20-BURROW-BURST` | `EN-D16-01` | 땅속 이동 방향과 출현점 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED20-THERMAL-SHARD` | `EN-D16-02` | 지면 3갈래 직선 | 2D 아틀라스 | 공용 입자·대응 문자 · ☑ [공용 경계 아틀라스][telegraph-atlas] · 공용 경계 무늬로 세 갈래 위험선 사이의 통로 식별 | [적 행동 원장][enemy-actions] |
| `ED20-SILENCE-WAVE` | `EN-D17-01` | 넓은 직선 경계와 상태 문자 | 해당 없음 | 공용 입자·대응 문자 · [본체 모델 소유처](entities.md) `EN-D17-01` | [적 행동 원장][enemy-actions] |
| `ED20-DISARM-CUT` | `EN-D17-02` | 전방 타격 경계와 상태 문자 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED20-SUTURE-LINK` | `EN-D18-E01` | 대상 플레이어 연결선 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED20-STATUS-TRANSFER` | `EN-D18-E01` | 복제한 상태 문자와 다음 공격 방향 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED20-CLING-TRAIL` | `EN-D18-E01` | 이동 궤적과 지면 경계 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED20-BLOCKING-CHORUS` | `EN-D18-E02` | 원형 경계와 상태 문자 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED20-SILENT-FOLLOWER` | `EN-D18-E02` | 소환 위치 표식 | 해당 없음 | 공용 입자·대응 문자 · [엔티티 목록](entities.md) `ENT-D18-SILENT-FOLLOWER` | [적 행동 원장][enemy-actions] |
| `ED20-HIVE-RUPTURE` | `EN-D18-E02` | 브레이크 임계 경고와 파동 경계 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED20-ESCORT-LINK` | `EN-D19-E01` | 적 간 연결선 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED20-FRONT-CARAPACE` | `EN-D19-E01` | 방향별 브레이크 표시 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED20-RESCUER-CHARGE` | `EN-D19-E01` | 돌진 직선 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED10-BONE-ARROW` | `EN-D2-01` | 투사체 직선 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED20-SUMMON-TOXIN-SPRAY` | `EN-D20-A01` | 방사형 투사체 경계 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED20-SUMMON-THERMAL-WAVE` | `EN-D20-A02` | 직선 파동 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED20-SUMMON-NEURAL-BLOCK` | `EN-D20-A03` | 직선 경계와 상태 문자 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED20-SUMMON-HEMATIC-LEAP` | `EN-D20-A04` | 도약·착지점과 상태 문자 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED50-CORRUPTION-TRAIL` | `EN-D21-01` | 이동 궤적과 지면 경계 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED50-CARRIER-BURST` | `EN-D21-01` | 체력 임계 경고와 폭발 범위 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED50-MIMIC-MUTATION` | `EN-D22-01` | 사건 변이 문자 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED50-BACKSTEP-CUT` | `EN-D22-01` | 돌진 경로와 베기 방향 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED50-PURIFY-DRAIN` | `EN-D23-01` | 시설 연결선과 채널 시간 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED50-PARASITE-LEAP` | `EN-D23-01` | 도약·착지점과 상태 문자 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED50-LEDGER-MARK` | `EN-D24-01` | 대상 추적 표시 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED50-SIEGE-RAM` | `EN-D24-01` | 시설을 향한 공성 경로 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED50-PURIFY-JAM` | `EN-D27-01` | 시설 연결선과 채널 시간 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED50-MUTATION-ATLAS` | `EN-D28-E01` | 서로 다른 두 변이 문자 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED50-HEAVY-CHANNEL` | `EN-D31-01` | 중단 채널과 실패 위험 경계 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED50-REAR-VENT` | `EN-D31-01` | 방향별 브레이크 표시 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED50-FACILITY-BORE` | `EN-D33-01` | 시설에 닿는 공성 경계 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED50-PARRY-ADAPT` | `EN-D34-01` | 반복 반격 내성 표시 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED50-SUTURE-BREAK` | `EN-D37-01` | 브레이크 회복 채널 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED50-PHASE-RESET` | `EN-D38-E01` | 페이즈 전환과 브레이크 상태 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED50-PHASE-SHELL` | `EN-D38-E01` | 전후 약점 교대 문자 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED10-GROUND-SMASH` | `EN-D4-01` | 지면 부채꼴 경계 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED10-RESONANCE-BLAST` | `EN-D4-02` | 폭발 위치 경계 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED50-AUGMENT-HERALD` | `EN-D41-01` | 임시 적 증강 문자 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED50-SPLIT-TARGET` | `EN-D44-01` | 대상과 교체 위치 표식 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED50-BOSS-ECHO` | `EN-D46-E01` | 복제 보스 패턴의 방향·경계 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED50-RELAY-SEVER` | `EN-D47-01` | 중계 장치 연결선과 채널 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED50-COLLAPSE-GATE` | `EN-D49-E01` | 두 축의 대응 문자 | 2D 아틀라스 | 공용 입자·대응 문자 · ☑ [공용 경계 아틀라스][telegraph-atlas] · 공용 경계 무늬로 대응해야 할 두 축 식별 | [적 행동 원장][enemy-actions] |
| `ED10-TOXIC-BITE` | `EN-D5-01` | 전방 타격 경계와 상태 문자 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED10-PULL-LINE` | `EN-D6-01` | 끌어오는 직선 | 해당 없음 | 공용 입자·대응 문자 · [침수 견인자 외형](entities.md) `EN-D6-01` | [적 행동 원장][enemy-actions] |
| `ED10-DIVE` | `EN-D6-02` | 급강하 방향과 착지 원 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED10-FRONT-GUARD` | `EN-D7-01` | 정면 방어 호 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED10-WEAKEN-ORB` | `EN-D7-02` | 투사체 방향과 상태 문자 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED10-ECHO-COMBO` | `EN-D8-E01` | 연속 근접 타격 경계 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED10-TRACK-CHARGE` | `EN-D8-E01` | 추적 돌진 방향 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED10-RESONANCE-MARK` | `EN-D8-E01` | 해제 대상 표식 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED10-CHILL-SHOT` | `EN-D9-E01` | 투사체 방향과 상태 문자 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED10-LINE-BARRAGE` | `EN-D9-E01` | 3갈래 탄막 경계 | 2D 아틀라스 | 공용 입자·대응 문자 · ☑ [공용 경계 아틀라스][telegraph-atlas] · 공용 경계 무늬로 탄막 위험선과 통로 구분 | [적 행동 원장][enemy-actions] |
| `ED10-ESCORT-SIGNAL` | `EN-D9-E01` | 소환 예정 위치 표식 | 해당 없음 | 공용 입자·대응 문자 · [엔티티 목록](entities.md) `EN-D1-01`, `EN-D2-01` | [적 행동 원장][enemy-actions] |
| `ED50-CALIBRATION-INTRUDE` | `EN-F50-A01` | 말뚝 연결선과 채널 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED50-OUTPUT-SABOTAGE` | `EN-F50-A02` | 출력 방해 대상 표식 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED50-ECHO-PROJECTILE` | `EN-F50-A03` | 복제 투사체 방향 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |
| `ED50-SIEGE-NODE` | `EN-F50-A04` | 정지 시설 표식 | 해당 없음 | 공용 입자·대응 문자 | [적 행동 원장][enemy-actions] |

### 보스 패턴

| 행동·패턴 ID | 대상 ID | 기획 전조 | 분류 | 필요한 리소스 | 근거 |
| --- | --- | --- | --- | --- | --- |
| `B10-SWIPE` | `BOSS-D10` | 0.65초, 전방 130도 5블록 | 해당 없음 | 공용 입자·대응 문자 | [Day 10 보스 기획][boss-d10] |
| `B10-CHARGE` | `BOSS-D10` | 1.00초 직선 18블록 | 해당 없음 | 공용 입자·대응 문자 | [Day 10 보스 기획][boss-d10] |
| `B10-PULSE_MARK` | `BOSS-D10` | 대상 링 1.10초 후 폭발 | 해당 없음 | 공용 입자·대응 문자 | [Day 10 보스 기획][boss-d10] |
| `B10-SHARD_VOLLEY` | `BOSS-D10` | 0.85초, 파편 5개 | 해당 없음 | 공용 입자·대응 문자 | [Day 10 보스 기획][boss-d10] |
| `B10-ANCHOR_SIPHON` | `BOSS-D10` | 말뚝 1개 선택, 6초 채널 | 해당 없음 | 공용 입자·대응 문자 | [Day 10 보스 기획][boss-d10] |
| `B10-SPLIT_LANCE` | `BOSS-D10` | 1.00초 뒤 직선 2~3개 | 해당 없음 | 공용 입자·대응 문자 | [Day 10 보스 기획][boss-d10] |
| `B10-ECHO_CALL` | `BOSS-D10` | 지점 2개 1.20초 전조 | 해당 없음 | 공용 입자·대응 문자 | [Day 10 보스 기획][boss-d10] |
| `B10-ADAPTIVE_CRASH` | `BOSS-D10` | 갑피 계열 표시 후 0.90초 부채꼴 | 해당 없음 | 공용 입자·대응 문자 | [Day 10 보스 기획][boss-d10] |
| `B10-TRIPLE_PURSUIT` | `BOSS-D10` | 0.65초 직선 돌진 3회, 회당 방향 재선정 | 해당 없음 | 공용 입자·대응 문자 | [Day 10 보스 기획][boss-d10] |
| `B10-COLLAPSE_RING` | `BOSS-D10` | 안·밖 안전 영역 1.20초, 2회 교대 | 2D 아틀라스 | 공용 입자·대응 문자 · ☑ [공용 경계 아틀라스][telegraph-atlas] · 안·밖으로 교대하는 안전 구역을 공용 경계 무늬로 식별 | [Day 10 보스 기획][boss-d10] |
| `B10-CORE_OVERLOAD` | `BOSS-D10` | 5초 채널, 핵 3개 노출 | 해당 없음 | 공용 입자·대응 문자 | [Day 10 보스 기획][boss-d10] |
| `B10-FINAL_PULSE` | `BOSS-D10` | HP 10% 최초 1회, 전장 4분할 | 해당 없음 | 공용 입자·대응 문자 | [Day 10 보스 기획][boss-d10] |
| `B20-TOXIC_INCISE` | `BOSS-D20` | 0.80초 녹색 좌우 절개선 | 해당 없음 | 공용 입자·대응 문자 | [Day 20 보스 기획][boss-d20] |
| `B20-THERMAL_GRID` | `BOSS-D20` | 1.20초 바닥 격자, 2회 교대 | 2D 아틀라스 | 공용 입자·대응 문자 · ☑ [공용 경계 아틀라스][telegraph-atlas] · 격자가 교대할 때 공용 경계 무늬로 위험 칸과 안전 칸을 구분 | [Day 20 보스 기획][boss-d20] |
| `B20-HEMATIC_LASH` | `BOSS-D20` | 0.75초 대상-보스 직선 | 해당 없음 | 공용 입자·대응 문자 | [Day 20 보스 기획][boss-d20] |
| `B20-TISSUE_SWEEP` | `BOSS-D20` | 0.70초 전방 150도 6블록 | 해당 없음 | 공용 입자·대응 문자 | [Day 20 보스 기획][boss-d20] |
| `B20-SILENCE_CHORUS` | `BOSS-D20` | 1.35초 120도 음파 부채꼴 | 해당 없음 | 공용 입자·대응 문자 | [Day 20 보스 기획][boss-d20] |
| `B20-GRAFT_CULTURE` | `BOSS-D20` | 생성점 2개 1.20초 표시 | 해당 없음 | 공용 입자·대응 문자 | [Day 20 보스 기획][boss-d20] |
| `B20-RESCUE_TRACE` | `BOSS-D20` | 구조자에게 1.10초 추적선 | 해당 없음 | 공용 입자·대응 문자 | [Day 20 보스 기획][boss-d20] |
| `B20-NEURAL_FAN` | `BOSS-D20` | 0.95초 3갈래 선 | 해당 없음 | 공용 입자·대응 문자 | [Day 20 보스 기획][boss-d20] |
| `B20-MULTI_REACTION` | `BOSS-D20` | 1.50초 후 독·열·혈 3영역 중 2개 활성 | 2D 아틀라스 | 공용 입자·대응 문자 · ☑ [공용 경계 아틀라스][telegraph-atlas] · 공용 경계 무늬로 세 영역 중 활성화할 두 구역 구분 | [Day 20 보스 기획][boss-d20] |
| `B20-BIO_RING` | `BOSS-D20` | 안·밖·안 3회, 각 1.05초 | 2D 아틀라스 | 공용 입자·대응 문자 · ☑ [공용 경계 아틀라스][telegraph-atlas] · 안·밖·안 순서로 교대할 때 공용 경계 무늬로 안전 방향을 확인 | [Day 20 보스 기획][boss-d20] |
| `B20-CORE_UNSPLICE` | `BOSS-D20` | 6초 채널, 접합핵 3개 노출 | 해당 없음 | 공용 입자·대응 문자 | [Day 20 보스 기획][boss-d20] |
| `B20-FINAL_SUTURE` | `BOSS-D20` | HP 12% 최초 1회, 4분할 안전 구역 | 2D 아틀라스 | 공용 입자·대응 문자 · ☑ [공용 경계 아틀라스][telegraph-atlas] · 공용 경계 무늬로 4분할 전장의 안전 구역 식별 | [Day 20 보스 기획][boss-d20] |
| `B30-CORRUPT_CUT` | `BOSS-D30` | 0.85초 부채꼴 | 해당 없음 | 공용 입자·대응 문자 | [Day 30 보스 기획][boss-d30] |
| `B30-FEED_LINE` | `BOSS-D30` | 1.20초 보스-웅덩이 선 | 해당 없음 | 공용 입자·대응 문자 | [Day 30 보스 기획][boss-d30] |
| `B30-RIFT_SPORE` | `BOSS-D30` | 1.10초 지점 2개 | 해당 없음 | 공용 입자·대응 문자 | [Day 30 보스 기획][boss-d30] |
| `B30-HIDE_SWEEP` | `BOSS-D30` | 0.75초 160도 | 해당 없음 | 공용 입자·대응 문자 | [Day 30 보스 기획][boss-d30] |
| `B30-MUTATION_SHIFT` | `BOSS-D30` | 1.4초 변이 아이콘 2개 | 해당 없음 | 공용 입자·대응 문자 | [Day 30 보스 기획][boss-d30] |
| `B30-SPLIT_VOLLEY` | `BOSS-D30` | 1.0초 4갈래 | 해당 없음 | 공용 입자·대응 문자 | [Day 30 보스 기획][boss-d30] |
| `B30-PURIFY_JAM` | `BOSS-D30` | 1.5초 출력원 연결 | 해당 없음 | 공용 입자·대응 문자 | [Day 30 보스 기획][boss-d30] |
| `B30-CLING_CHASE` | `BOSS-D30` | 1.1초 대상 경로 | 해당 없음 | 공용 입자·대응 문자 | [Day 30 보스 기획][boss-d30] |
| `B30-PURIFY_BACKFLOW` | `BOSS-D30` | 1.5초 정화 출력 역링 | 해당 없음 | 공용 입자·대응 문자 | [Day 30 보스 기획][boss-d30] |
| `B30-TRIPLE_RIFT` | `BOSS-D30` | 1.2초 균열 3개 | 해당 없음 | 공용 입자·대응 문자 | [Day 30 보스 기획][boss-d30] |
| `B30-CORE_SEPARATION` | `BOSS-D30` | 7초 채널, 핵 3개 | 해당 없음 | 공용 입자·대응 문자 | [Day 30 보스 기획][boss-d30] |
| `B30-FINAL_FEED` | `BOSS-D30` | HP 10% 최초 1회, 4구역 | 2D 아틀라스 | 공용 입자·대응 문자 · ☑ [공용 경계 아틀라스][telegraph-atlas] · 공용 경계 무늬로 네 구역의 경계와 오염 장판 입자 구분 | [Day 30 보스 기획][boss-d30] |
| `B40-FRACTURE_SLAM` | `BOSS-D40` | 1.15초 십자 | 해당 없음 | 공용 입자·대응 문자 | [Day 40 보스 기획][boss-d40] |
| `B40-RESONANCE_CHANNEL` | `BOSS-D40` | 6초 채널 | 해당 없음 | 공용 입자·대응 문자 | [Day 40 보스 기획][boss-d40] |
| `B40-LOCK_RING` | `BOSS-D40` | 1.30초 안/밖 | 2D 아틀라스 | 공용 입자·대응 문자 · ☑ [공용 경계 아틀라스][telegraph-atlas] · 안·밖 경계가 겹칠 때 공용 경계 무늬로 안전 방향을 식별 | [Day 40 보스 기획][boss-d40] |
| `B40-SHARD_FIRE` | `BOSS-D40` | 1.0초 직선 5개 | 해당 없음 | 공용 입자·대응 문자 | [Day 40 보스 기획][boss-d40] |
| `B40-PARRY_LEARN` | `BOSS-D40` | 0.85초 돌진 | 해당 없음 | 공용 입자·대응 문자 | [Day 40 보스 기획][boss-d40] |
| `B40-HALF_COLLAPSE` | `BOSS-D40` | 5초 채널 | 해당 없음 | 공용 입자·대응 문자 | [Day 40 보스 기획][boss-d40] |
| `B40-GUARD_CORE` | `BOSS-D40` | 핵 2~3개 연결 | 해당 없음 | 공용 입자·대응 문자 | [Day 40 보스 기획][boss-d40] |
| `B40-ALTERNATE_CHANNEL` | `BOSS-D40` | 물리/상태 아이콘 5초 | 해당 없음 | 공용 입자·대응 문자 | [Day 40 보스 기획][boss-d40] |
| `B40-TRIPLE_DEMOLISH` | `BOSS-D40` | 3단 0.9초 | 해당 없음 | 공용 입자·대응 문자 | [Day 40 보스 기획][boss-d40] |
| `B40-RESONANCE_PRISON` | `BOSS-D40` | 대상 주변 핵 3개 1.4초 | 해당 없음 | 공용 입자·대응 문자 | [Day 40 보스 기획][boss-d40] |
| `B40-CORE_OVERDRIVE` | `BOSS-D40` | 7초 채널 | 해당 없음 | 공용 입자·대응 문자 | [Day 40 보스 기획][boss-d40] |
| `B40-FINAL_BREAK` | `BOSS-D40` | HP 10%, 4선 교대 | 2D 아틀라스 | 공용 입자·대응 문자 · ☑ [공용 경계 아틀라스][telegraph-atlas] · 공용 경계 무늬로 네 방향에서 교대하는 경계를 구분 | [Day 40 보스 기획][boss-d40] |

## 상태이상

문자와 입자로 이름·중첩·남은 시간을 읽을 수 있도록 상태 표시 기준을 정했다. `TENACITY`는 아래 공통 표현에 포함한다. [상태 원장][status-list] · [상태 데이터][statuses]

| ID · 이름 | 현재·기획 표현 | 분류 | 필요한 리소스 | 근거 |
| --- | --- | --- | --- | --- |
| `STUN` 기절 | `BASELINE_LOCKED` · `END_ROD + DUST` · 머리 위 기절 별 | 해당 없음 | HUD 이름·중첩·시간과 바닐라 입자 | [상태 원장][status-list] · [전투 VFX][vfx-plan] |
| `ROOT` 속박 | `BASELINE_LOCKED` · `BLOCK_CRACK[MANGROVE_ROOTS] + DUST` · 발목 뿌리 | 해당 없음 | HUD 이름·중첩·시간과 바닐라 입자 | [상태 원장][status-list] · [전투 VFX][vfx-plan] |
| `SILENCE` 침묵 | `BASELINE_LOCKED` · `DUST + ENCHANTED_HIT` · 입가 인장 | 해당 없음 | HUD 이름·중첩·시간과 바닐라 입자 | [상태 원장][status-list] · [전투 VFX][vfx-plan] |
| `DISARM` 무장 해제 | `BASELINE_LOCKED` · `ELECTRIC_SPARK + ITEM_CRACK[IRON_SWORD]` · 손·무기 파편 | 해당 없음 | HUD 이름·중첩·시간과 바닐라 입자 | [상태 원장][status-list] · [전투 VFX][vfx-plan] |
| `AIRBORNE` 공중 띄움 | `BASELINE_LOCKED` · `CLOUD + SWEEP_ATTACK` · 수직 상승 | 해당 없음 | HUD 이름·중첩·시간과 바닐라 입자 | [상태 원장][status-list] · [전투 VFX][vfx-plan] |
| `SLEEP` 수면 | `BASELINE_LOCKED` · 상태 이름·아이콘 또는 대괄호 문자 | 해당 없음 | HUD 문자·아이콘 또는 바닐라 표식 | [상태 원장][status-list] |
| `FEAR` 공포 | `BASELINE_LOCKED` · 상태 이름·아이콘 또는 대괄호 문자 | 해당 없음 | HUD 문자·아이콘 또는 바닐라 표식 | [상태 원장][status-list] |
| `TAUNT` 도발 | `BASELINE_LOCKED` · 상태 이름·아이콘 또는 대괄호 문자 | 해당 없음 | HUD 문자·아이콘 또는 바닐라 표식 | [상태 원장][status-list] |
| `SLOW` 둔화 | `BASELINE_LOCKED` · `SNOWFLAKE + DUST` · 발밑 서리 | 해당 없음 | HUD 이름·중첩·시간과 바닐라 입자 | [상태 원장][status-list] · [전투 VFX][vfx-plan] |
| `WEAKNESS` 약화 | `BASELINE_LOCKED` · 상태 이름·아이콘 또는 대괄호 문자 | 해당 없음 | HUD 문자·아이콘 또는 바닐라 표식 · 데이터의 정규화 키는 `WEAKEN` | [상태 원장][status-list] |
| `VULNERABLE` 취약 | `BASELINE_LOCKED` · `DUST_COLOR_TRANSITION` · 몸 둘레 균열 | 해당 없음 | HUD 이름·중첩·시간과 바닐라 입자 | [상태 원장][status-list] · [전투 VFX][vfx-plan] |
| `ARMOR_BREAK` 방어력 감소 | `BASELINE_LOCKED` · `DUST` · 하향 화살표 · VFX 별칭 `DEF_DOWN` | 해당 없음 | HUD 이름·중첩·시간과 바닐라 입자 | [상태 원장][status-list] · [전투 VFX][vfx-plan] |
| `HEAL_REDUCTION` 받는 회복 감소 | `BASELINE_LOCKED` · 상태 이름·아이콘 또는 대괄호 문자 | 해당 없음 | HUD 문자·아이콘 또는 바닐라 표식 | [상태 원장][status-list] |
| `BURN` 화상 | `BASELINE_LOCKED` · `FLAME + SMALL_FLAME + CAMPFIRE_COSY_SMOKE` · 불과 연기 | 해당 없음 | HUD 이름·중첩·시간과 바닐라 입자 | [상태 원장][status-list] · [전투 VFX][vfx-plan] |
| `POISON` 독 | `BASELINE_LOCKED` · `ENTITY_EFFECT + DUST` · 독 거품 | 해당 없음 | HUD 이름·중첩·시간과 바닐라 입자 | [상태 원장][status-list] · [전투 VFX][vfx-plan] |
| `BLEED` 출혈 | `BASELINE_LOCKED` · `BLOCK_CRACK[REDSTONE_BLOCK] + DUST` · 낙하 파편 | 해당 없음 | HUD 이름·중첩·시간과 바닐라 입자 | [상태 원장][status-list] · [전투 VFX][vfx-plan] |
| `FREEZE` 빙결 | `TEMPLATE_LOCKED` · 상태 이름·아이콘 또는 대괄호 문자 | 해당 없음 | HUD 문자·아이콘 또는 바닐라 표식 | [상태 원장][status-list] |
| `BLIND` 실명 | `TEMPLATE_LOCKED` · 상태 이름·아이콘 또는 대괄호 문자 | 해당 없음 | HUD 문자·아이콘 또는 바닐라 표식 | [상태 원장][status-list] |
| `EXHAUSTION` 탈진 | `TEMPLATE_LOCKED` · 상태 이름·아이콘 또는 대괄호 문자 | 해당 없음 | HUD 문자·아이콘 또는 바닐라 표식 | [상태 원장][status-list] |
| `MARK` 표식 | `BASELINE_LOCKED` · 머리 위 대상 표식과 남은 시간 | 해당 없음 | HUD 문자·아이콘 또는 바닐라 표식 | [상태 원장][status-list] |
| `CORRUPTION` 오염 | `SCRIPTED` · 지면 오염 경계·입자와 오염 문자 | 해당 없음 | HUD 문자·아이콘 또는 바닐라 표식 · [월드 오염 경계](world.md) 공용 | [상태 원장][status-list] · [전투 VFX][vfx-plan] |

## 공통 표현

### 공통 신호 ID

| ID · 이름 | 현재·기획 표현 | 분류 | 필요한 리소스 | 근거 |
| --- | --- | --- | --- | --- |
| `HIT_NORMAL` 일반 적중 | `DAMAGE_INDICATOR`와 장비 소재 파편. 런타임 피해량은 대상 근처 TextDisplay | 해당 없음 | 바닐라 입자와 피해량 TextDisplay | [실행 데이터][vfx-data] · [피해량 표시 코드][damage] |
| `HIT_CRIT` 치명타 | `FLASH`와 `CRIT` | 해당 없음 | 바닐라 입자·공용 표시 | [실행 데이터][vfx-data] |
| `HIT_GLANCE` 약타 | 회색 `DUST` | 해당 없음 | 바닐라 입자·공용 표시 | [실행 데이터][vfx-data] |
| `GUARD_BLOCK` 가드 | `ENCHANTED_HIT`와 방패 파편. 정면 방어 호 | 해당 없음 | 바닐라 입자·공용 표시 | [실행 데이터][vfx-data] · [UX][ux] |
| `DODGE_BASIC` 일반 회피 | 이동 방향의 `DUST_PLUME`과 `CLOUD` | 해당 없음 | 바닐라 입자·공용 표시 | [실행 데이터][vfx-data] |
| `DODGE_PERFECT` 정확 회피 | `ENCHANTED_HIT` 잔상, 축소형 `SWEEP_ATTACK`, AP 회복을 나타내는 황금 `DUST` | 해당 없음 | 바닐라 입자·공용 표시 | [실행 데이터][vfx-data] |
| `PARRY_PERFECT` 완벽 패링 | `FLASH`, `ELECTRIC_SPARK`, 철 검 파편, 적 경직과 먼지 | 해당 없음 | 바닐라 입자·공용 표시 | [실행 데이터][vfx-data] · [전투 VFX][vfx-plan] |
| `DURABILITY_WARN` 내구도 경고 | `SMOKE`와 `ELECTRIC_SPARK` | 해당 없음 | 바닐라 입자·공용 표시 | [실행 데이터][vfx-data] |
| `DURABILITY_BROKEN` 파손 | 해당 무기 소재 파편이 손에서 비산 | 해당 없음 | 바닐라 입자·공용 표시 | [실행 데이터][vfx-data] |
| `STATE_DOWNED` 빈사·구조 | 붉은 먼지 충격파와 수직 신호, 연기 펄스, 구조 표시와 남은 시간. 기본 자세는 이동·행동 제한 | 해당 없음 | 기존 구조 신호 · ☑ [Blender 빈사·구조 VFX](../skill-vfx/state-downed.blend) · 빈사 전환·기어가기, 도움 요청·구조, 완전 사망 비교 | [실행 데이터][vfx-data] · [사망 기획][life] |
| `STATE_TOMBSTONE` 완전 사망·안치 | 돌 벽돌 파편과 영혼 불꽃, 묘비·소유자 표시 | 해당 없음 | 바닐라 입자·공용 표시 | [실행 데이터][vfx-data] · [묘비 코드][grave] |
| `STATE_REVIVE` 부활 | `END_ROD` 기둥, 바닐라 행복 입자, 황금 보호막 | 해당 없음 | 바닐라 입자·공용 표시 | [실행 데이터][vfx-data] · [부활 코드][revive] |
| `TENACITY` 제어 저항 | 황금 육각 펄스 · `ENCHANTED_HIT`와 `DUST` | 해당 없음 | 바닐라 입자 · 상태이상 원장 밖 제어 저항 연출 | [전투 VFX][vfx-plan] |

### ID 없이 정한 표현

| 이름 | 현재·기획 표현 | 분류 | 필요한 리소스 | 근거 |
| --- | --- | --- | --- | --- |
| 브레이크 0~79%·80~99% | 돌 파편, 임박 시 외곽 전기 불꽃과 `CRIT` | 해당 없음 | 바닐라 입자·공용 표시 | [전투 VFX][vfx-plan] |
| 브레이크 성공·그로기·회복 예고 | 백색 섬광과 모루·심층암 파편, 머리 위 노란 `END_ROD`/먼지 공전. 회복 직전 가속·붉은 링 | 해당 없음 | 바닐라 입자·공용 표시 | [전투 VFX][vfx-plan] |
| 플레이어·적 기본 동작 | 바닐라 엔티티의 이동·피격·손 장비 동작과 표식. 기술별 돌진·도약·투사체·채널 연출은 위치 변화와 입자 | 해당 없음 | 바닐라 입자·공용 표시 | [엔티티 목록](entities.md) · [전투 VFX][vfx-plan] |
| 피아·위험·안전 구역 | 적과 아군의 선·호·부채꼴·원·고리·직선·격자·채널 연결선, 대응 문자와 남은 시간 | 2D 아틀라스 | ☑ [공용 경계 무늬 아틀라스][telegraph-atlas] · [셀·패턴 대응표][telegraph-cells]. 직선·격자·안/밖 링과 두 축을 무늬로도 구분한다. 위의 11개 후보 행동에서 공유 | [전투 VFX][vfx-plan] · [UX][ux] |
| 보스 Day 10 | 청록 음파 링과 `SONIC_BOOM`, 대상 원과 `FLASH` | 해당 없음 | 바닐라 입자·공용 표시 | [전투 VFX][vfx-plan] |
| 보스 Day 20 | 보라 전격망과 촉수 기둥의 연결선, `WITCH`·`ENTITY_EFFECT` 독무 | 해당 없음 | 바닐라 입자·공용 표시 | [전투 VFX][vfx-plan] |
| 보스 Day 30 | 먹물 흡입 나선, 용암·연기로 표시하는 오염 장판 | 해당 없음 | 바닐라 입자·공용 표시 | [전투 VFX][vfx-plan] |
| 보스 Day 40 | 흑요석·심층암 파편으로 표현하는 단층선, 황금 입자 돔 | 해당 없음 | 바닐라 입자·공용 표시 | [전투 VFX][vfx-plan] |
| Final 코어·정화·완료 | 전투 패턴 경계, 축 교대와 말뚝 연결 표시, 정화·단계 HUD, 신호 빔. 패턴·장치별 상세는 세계 목록 | 해당 없음 | [세계·시설](world.md)과 [UI·HUD](ui.md)의 표시 리소스 재사용 | [Final 데이터][final] · [세계·시설 목록](world.md) |
| 청정·잠식 전조·변이 침식·침식 임계 | 청정은 기본, 이후 보라 먼지, 먹물 발자국과 마녀 입자, 스컬크 영혼과 짙은 먼지 | 해당 없음 | 바닐라 입자·공용 표시 | [전투 VFX][vfx-plan] |
| 증강의 화염·전격·독/부식·흡혈/처형 변형 | 판정 형태 유지. 작은 불꽃과 주황 먼지, 전기 불꽃, 녹색 입자와 잔상, 적중·처치 시 붉은 흡수선 | 해당 없음 | 바닐라 입자·공용 표시 | [전투 VFX][vfx-plan] · [UI·HUD](ui.md) |
| 입자량·색각·섬광·고어 설정 | 낮은 입자량에서도 경계 블록·문자·보스바를 유지. 고대비 팔레트와 형상, 섬광 축소, 붉은 파편과 잔해 밀도 조정 | 해당 없음 | 바닐라 입자·공용 표시 | [전투 VFX][vfx-plan] · [UX][ux] |

[art-vfx]: <../../../기획/09 데이터와 밸런스/ART-VFX 전투·상태 효과.md>
[vfx-plan]: <../../../기획/03 전투/VFX-001 스킬 이펙트 및 시각 효과 상세 기획서.md>
[vfx-data]: <../../../기획/03 전투/VFX-DATA-001 시각 효과 실행 데이터 기획서.md>
[status-list]: <../../../기획/03 전투/STATUS 상태이상 시스템 상세 기획서.md>
[ux]: <../../../기획/10 기술과 운영/UX 통합 GUI·HUD·접근성 기획서.md>
[life]: <../../../기획/02 플레이어 성장/DEATH 사망 시스템 상세 기획서.md>
[final]: <../../../기획/01 회차와 진행/FINAL-DATA Day 50+ 최종 목표 실행 데이터 기획서.md>
[enemy-actions]: <../../../기획/06 사건과 적/ENEMY-ACTION-LIST Season 1 적 행동 목록 기획서.md>
[boss-d10]: <../../../기획/07 보스/BOSS Day 10 공명 추적체 기획서.md>
[boss-d20]: <../../../기획/07 보스/BOSS Day 20 신경 접합체 기획서.md>
[boss-d30]: <../../../기획/07 보스/BOSS Day 30 오염 섭식핵 기획서.md>
[boss-d40]: <../../../기획/07 보스/BOSS Day 40 공진 파괴자 기획서.md>
[skills]: <../../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/skills/player-skills.json>
[actions]: <../../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/skills/entity-actions.json>
[statuses]: <../../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/statuses/season1-statuses.json>
[skill-vfx]: <../../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/combat/SkillVfx.java>
[combat]: <../../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/combat/CombatService.java>
[boss-code]: <../../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/boss/PrototypeBossService.java>
[damage]: <../../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/combat/DamageNumberService.java>
[grave]: <../../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/death/GraveService.java>
[revive]: <../../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/death/RevivalRitualService.java>
[guard-runtime]: <../skill-vfx.md#받아치기-베기-틱-단위-연출>
[guard-pack]: <../../../plugins/wsplugin/resourcepacks/skill-vfx/assets/wildsurvival/textures/item/vfx/guard_cut.png>
[guard-model]: <../../../plugins/wsplugin/resourcepacks/skill-vfx/assets/wildsurvival/models/item/vfx/guard_cut_01.json>
[guard-cut]: <../skill-vfx/guard-cut.blend>
[sword-vfx]: <../skill-vfx/sword-vfx.blend>
[axe-vfx]: <../skill-vfx/axe-vfx.blend>
[bow-vfx]: <../skill-vfx/bow-vfx.blend>
[crossbow-vfx]: <../skill-vfx/crossbow-vfx.blend>
[dagger-vfx]: <../skill-vfx/dagger-vfx.blend>
[staff-vfx]: <../skill-vfx/staff-vfx.blend>
[boxing-vfx]: <../skill-vfx/boxing-vfx.blend>

[telegraph-atlas]: ../../../assets/vfx/season1/telegraph-atlas.png
[telegraph-cells]: ../../../assets/vfx/season1/vfx-atlas.json
