# WildSurvival 프로토타입 플러그인

`DEV-ROADMAP-001`의 `ws-prototype-r1` 수직 구간을 구현한 Paper 플러그인이다. 바닐라 클라이언트만 사용하며 정식 `ws-content-r2` 회차와 저장을 공유하지 않는다.

## 요구 환경

- Java 25
- Paper 26.2
- 클라이언트 모드 없음
- 리소스 팩 선택 사항

## 빌드와 검증

Windows:

```powershell
.\gradlew.bat check
.\gradlew.bat build
```

`check`는 `ws-prototype-r1` lock·manifest·SHA-256, 최소 콘텐츠 불변식, 레벨 공식, 자원 원장과 재시작 스냅샷을 검사한다. 결과 JAR은 `build/libs/wsplugin-0.0.1-ALPHA.jar`다.

실행 중 개발 서버의 기본 JAR을 건드리지 않고 별도 후보를 만들 때는 다음처럼 분류명을 지정한다.

```powershell
.\gradlew.bat shadowJar -PwsArtifactClassifier=candidate -PrunServerPort=25566
```

이 경우 결과는 `build/libs/wsplugin-0.0.1-ALPHA-candidate.jar`이며, 별도 포트 스모크에만 사용한다. 운영 JAR 교체는 기존 서버를 `/stop`으로 정상 종료한 뒤 수행한다.

개발 서버는 다음 명령으로 실행한다.

```powershell
.\gradlew.bat runServer
```

첫 실행에서는 Mojang EULA를 운영자가 직접 검토하고 `run/eula.txt`에 동의해야 한다. 저장소는 EULA 동의를 자동 작성하지 않는다.

## 시즌 1 GUI 리소스팩

배포 ZIP에는 시즌 1 인벤토리 화면의 배경과 슬롯 텍스처, 공용 UI 아이콘, 기존 엔티티 외형과 스킬 VFX가 들어 있다. 저장소 루트에서 Python과 Pillow 12.1 이상을 사용해 ZIP을 다시 만들 수 있다.

```powershell
python plugins/wsplugin/tools/build_gui_pack.py --output plugins/wsplugin/resourcepacks/releases/ws-season1-gui-26.2.zip
```

배포 서버의 `server.properties`에서 `resource-pack`에 최종 ZIP의 다운로드 URL을 넣는다. `resource-pack-id`는 `d6b84e5f-2a97-4bc8-833a-4f5810861cee`다. ZIP의 SHA-1을 `resource-pack-sha1`과 `plugins/wsplugin/config.yml`의 `gui-resource-pack.sha1`에 같은 값으로 넣는다. 아래 BetterHud 단계를 생략하면 GUI ZIP과 함께 생성한 `.sha1` 파일의 값을 쓴다. 팩이 로드되기 전에는 기본 화면과 아이콘이 표시된다.

### BetterHud 전투 HUD

1. Paper 26.2를 지원하는 BetterHud JAR을 서버의 `plugins/`에 설치한다. 저장소의 `plugins/betterhud/BetterHud/`에 있는 설정과 에셋을 서버의 `plugins/BetterHud/` 아래 같은 경로에 복사한다. [Paper 26.2 지원 빌드](https://hangar.papermc.io/toxicity188/BetterHud/versions/2.2.0-SNAPSHOT-449) · [HUD 설정과 에셋](../betterhud/BetterHud)
2. `plugins/BetterHud/config.yml`에서 `pack-type: zip`과 `enable-self-host: false`를 설정한다. 서버에서 `wsplugin`이 활성화된 뒤 `/hud reload`를 실행해 `plugins/BetterHud/build.zip`을 생성한다. [BetterHud 설치 안내](https://github.com/toxicity188/BetterHud/wiki/How-to-install) · [BetterHud 명령](https://github.com/toxicity188/BetterHud/wiki/commands)
3. 저장소 루트에서 GUI 팩 생성기를 실행한다. `--betterhud-pack`에는 위에서 생성한 ZIP 경로를 지정한다.

   ```powershell
   python plugins/wsplugin/tools/build_gui_pack.py --betterhud-pack "<서버 경로>/plugins/BetterHud/build.zip" --output plugins/wsplugin/build/distributions/ws-season1-gui-26.2.zip
   ```

4. 생성된 ZIP 하나를 배포한다. 동봉한 `.sha1` 파일의 값으로 두 SHA-1 설정을 갱신한 뒤 서버를 재시작한다. 진행 중인 회차에서 GUI와 전투 HUD가 함께 표시되는지 확인한다.

<!-- HUMANIZE-SUMMARY -->
<!-- light · 등급 B · 자체검증 통과. 설치 경로와 SHA-1 설정을 명확히 쓰고 조사를 바로잡았다. -->

## 회차 시작

운영자 권한으로 다음 순서를 사용한다.

```text
/ws content validate
/ws prototype create [player1 player2 player3 player4]
/ws prototype start
```

플레이어 명단을 생략하면 온라인 플레이어 전체를 사용한다. 신규 회차는 2~4인만 허용하며 시작 후 멤버 추가는 지원하지 않는다.

개발 검증용 명령:

```text
/ws prototype inspect
/ws prototype advance
/ws prototype boss
/ws prototype stop TEST --dry-run
/ws prototype stop TEST --confirm
```

일반 플레이 명령:

```text
/ws menu
/ws guide
/ws equipment
/ws skills
/ws craft
/ws codex
/ws status
/ws augment
```

회차 시작 직후 L키의 `WildSurvival 생존 기록` 탭에서 Day 10까지의 선형 길잡이를 확인할 수 있다. 첫 습격은 기본 90초 뒤 시작하며, 시작 보급 없이 원목→Craft 해금→급조 곡괭이→석재 도구→첫 무기 순으로 진행한다.

## WildSurvival Test Lab

Test Lab은 한 명이 콘텐츠 시스템을 격리된 `runType: TEST` 회차에서 조절·반복 검증하는 개발 도구다. 일반 프로토타입 회차 및 저장과 동시에 실행되지 않으며 기본 설정은 비활성이다.

개발 서버의 `plugins/wsplugin/config.yml`에서 다음 값을 명시적으로 켠 뒤 재시작한다.

```yaml
test-lab:
  enabled: true
```

입장과 종료:

```text
/ws test enter [seed] [virtualPartySize]
/ws test gui
/ws test status
/ws test exit TEST_COMPLETE --confirm
```

입장 시 인벤토리·선택 핫바·위치·게임 모드·체력·허기·총 EXP·포션·무적·비행·핵심 속성을 백업한다. 정상 종료 시 입장 전 상태를 먼저 복원한 뒤 TEST 회차와 태그 개체를 폐기한다. 종료 도중 중단된 회차는 다음 기동에서 `restorePending` 복구 대상으로 유지된다.

주요 정밀 명령:

```text
/ws test player level set 10
/ws test player exp add 500
/ws test player stat set damage-reduction 0.75
/ws test player stat set damage-dealt 3
/ws test player effect clear
/ws test item resource fill 50
/ws test item equipment equip PICKAXE
/ws test augment personal give AUG-S-006
/ws test mob spawn EN-D4-01 1
/ws test mob set defence 100
/ws test mob status clear
/ws test world day set 10
/ws test world time freeze
/ws test party size 4
/ws test party boss-channel 2
/ws test scenario run BOSS-PHASE-2
/ws test snapshot MANUAL
/ws test undo
/ws test export
```

조준 몬스터 변경 명령은 64블록 안에서 바라보는 WildSurvival 태그 개체만 대상으로 한다. 전체 명령·범위·시나리오 계약은 `TEST-LAB-001`을 따른다.

## 입력

| 동작 | 입력 |
|---|---|
| 장착 무기 기본 공격 | `L` |
| 무기 스킬 W1 | `R` |
| 무기 스킬 W2 | `Shift+L` |
| 무기 스킬 W3 | `Shift+R` |
| 짧은 패링/단기 방어 | 보조 방패 장착 후 슬롯 `0`에서 일반 `F` 1회 |
| 공용 액티브 C1~C4 | 슬롯 `0` 전투 자세에서 `Shift+2~5` |
| 퀵 아이템 Q1~Q4 | 슬롯 `0` 전투 자세에서 `Shift+6~9` |
| 통합 플레이어 메뉴 | 어느 선택 슬롯에서든 `Shift+F` |
| 회피 보조 입력 | 빠른 `Shift` 두 번 |

무기 공격·W1~W3와 C1~C4·Q1~Q4는 현재 선택 슬롯이 `0`인 전투 자세에서만 해석하고 실행 뒤 `0`을 유지한다. `Shift+F` 플레이어 메뉴는 현재 슬롯과 무관하게 열 수 있으며 닫은 뒤 원래 선택 슬롯을 유지한다. 주무기는 실제 핫바 슬롯 `0`, 보조무기는 오프핸드 `-106`에 서버가 동기화한다. 슬롯 `1~8`은 채굴·설치·섭취를 포함한 바닐라 자유 슬롯이고, 일반 F도 슬롯 `1~8`에서는 바닐라 교환으로 남는다. 권투를 제외한 장착 무기는 바닐라 피해를 사용하지 않으며 두 장착 슬롯이 비면 권투 가상 프로필을 사용한다.

보조 방패를 장착한 상태의 슬롯 `0` 일반 `F`는 키 홀드·해제·토글 없이 `1틱 준비→4틱 패링→12틱 단기 방어→자동 종료`한다. 공격·스킬·회피·슬롯 이탈·방패 파손·강한 행동 불가는 현재 실행을 취소하며, Shift+F 메뉴와 슬롯 `1~8`의 바닐라 손 교환은 이 상태기계를 시작하지 않는다.

slot `0` 곡괭이로 허용 블록을 채굴하면 Bukkit `PlayerItemDamageEvent`는 취소하지 않는다. 플러그인은 적용 damage를 `0`으로 중화해 ItemStack 삭제를 막고 서버 내구 원장을 한 번 차감한다. 원장 내구가 `0`이면 장비를 `BROKEN`으로 보존하고 권위 `EquipmentBrokenEvent`와 Bukkit 호환 `PlayerItemBreakEvent`를 `instanceId+파손 차수` 멱등 키로 전이당 한 번씩 발행한다. slot `0`은 명시적으로 `MAIN_HAND`으로 판정하며 호환 이벤트용 파손 직전 ItemStack을 만들 수 없으면 전이를 커밋하지 않는다. 성공 시 주손 파손 효과·사운드를 보내고 다음 틱 서버 미러를 복원한다. 실제 장착 아이템은 삭제하지 않으며 바닐라 아이템은 기존 이벤트와 소멸 동작을 그대로 사용한다.

## 기본 플레이어 속성·빈사

- 기본 이동속도는 바닐라의 `110%`다. SPD 투자는 포인트당 바닐라 기준 `+0.5%p`를 추가한다.
- 블록 상호작용 거리는 `5.85블록`, 개체 상호작용 거리는 `3.9블록`으로 바닐라 대비 `+30%`다.
- 무기·스킬·구조처럼 자체 사거리가 있는 판정은 위 상호작용 거리로 늘어나지 않는다. 구조 거리는 `2.5블록`을 유지한다.
- 생존 플레이어의 치명 피해는 최종 피해 보정 뒤 가로채 HP `1`의 빈사 상태로 전환한다. 빈사 중 전투·아이템·블록·GUI·아이템 이동·질주·점프·다른 플레이어 구조는 차단한다.
- 프로토타입은 현재 빈사 후 `30초` 구조 제한시간을 사용한다. 정식 별도 빈사 체력·부상 스택·빈사 피해는 `DEATH-001~003` 후속 범위다.

## Day 1~10 제작 콘텐츠

- 자원 6종: 목재·석재·섬유·철·연료탄·오염 조직
- 채집 도구 3종: 급조·석재·철제 곡괭이
- 전투 장비 6종과 권투: 도끼·검·활·전투 곡괭이·둔기·삼지창·권투
- 퀵 아이템 3종: 응급 배급·압박 붕대·오염 중화제
- 시설·유틸리티: 야전 화살·수지 횃불·공용 보급 저장소·생존 시계
- 3×3 조합법 15종(고정 배치 11종·위치 무관 4종), 무기 스킬 13종, 공용 액티브 4종

등록 자원 블록은 바닐라 드롭과 WS 드롭을 동시에 주지 않으며, 등록 결과는 플레이어 인벤토리로 지급된다. 인벤토리가 가득 차면 월드 드롭 대신 회차 보관함에 대기했다가 공간이 생길 때 자동 지급한다. 미등록 아이템은 바닐라 드롭 규칙을 유지한다. 석재·연료탄은 급조 곡괭이 이상, 철은 석재 곡괭이 이상이 필요하다.

Craft 입력 3×3은 실제 빈 슬롯이고 비입력 영역만 회색 유리로 막는다. 위치 무관 조합도 필요한 수량만큼 서로 다른 칸을 점유해야 하므로, 한 칸에 재료 3개를 쌓아 붕대의 섬유 3칸 요구를 대신할 수 없다. 공용 보급 저장소는 제작 즉시 활성화되지 않고 실물 아이템으로 지급되며, 월드에 설치한 뒤에만 공용 자원 원장을 사용할 수 있다.

모든 제작 장비는 실물 인벤토리 아이템이다. 장비 GUI는 실제 인벤토리의 장착 가능 장비만 후보로 보여 주고 나머지 위치를 장벽으로 표시한다. 장착 중인 주·보조무기는 상단에 표시되며 클릭 해제와 후보 직접 교체를 지원한다. 스킬 GUI는 W 무기 스킬과 C 공용 액티브를 분리하고 장착된 항목에 광택을 표시한다. 증강 메뉴는 보유 개인·파티 증강을 표시하며 미선택 드로우가 있으면 선택 화면을 우선 연다. 설명 기본값은 간단 모드이고 설정에서 수치 상세 모드로 바꿀 수 있다.

회차 시작 시 지급되는 생존 시계를 우클릭하면 현재 Day·경과 시간·다음 체크포인트까지 남은 시간을 확인할 수 있다. 액션바는 빈사·구조·레벨 상승·EXP·자원 획득·전투 알림 순으로 보존되며 상시 HUD는 활성 알림이 끝난 뒤에만 다시 그려진다.

## 프로토타입 루프

```text
Day 1 잔해 수색
→ Day 3 원거리 압박·Lv3 SILVER
→ Day 6 장갑/오염 사건·Lv6 GOLD
→ Day 10 보스 준비·Lv10 PRISM
→ 공명 추적체 2페이즈·협동 중단
→ 파티 증강 3택 투표
→ 결과·텔레메트리
```

기본 시간은 첫 습격 90초, Day 3·6·10 체크포인트 10분·25분·45분이며 `config.yml`에서 조정할 수 있다. `/ws prototype advance`는 폐쇄 테스트 가속용이고 일반 권한에서는 사용할 수 없다.

## 런타임 저장

- 회차 원자 스냅샷: `plugins/wsplugin/runs/current.json`
- Test Lab 회차: `plugins/wsplugin/test-lab/runs/current.json`
- Test Lab 입장 백업·스냅샷·프리셋·내보내기: `plugins/wsplugin/test-lab/`
- Test Lab 감사 로그: `plugins/wsplugin/test-lab/audit.jsonl`
- 이벤트 로그: `plugins/wsplugin/telemetry/events.jsonl`
- 감사 로그: `plugins/wsplugin/telemetry/audit.jsonl`
- 세션 보고서: `plugins/wsplugin/telemetry/session-<runId>.json`

회차 저장은 `runType: PROTOTYPE`, `contentRevision: ws-prototype-r1`을 강제한다. 정식 또는 r1/r2 회차를 이 저장소로 읽으면 로드를 거부한다.

## 현재 승인 경계

- 자동 빌드·L0 콘텐츠 검증·순수 도메인 단위 테스트: 2026-08-24 통과
- Paper 26.1.2 격리 기동·플러그인 활성화·18단계 Advancement 등록·런타임 L0 검증·명령 등록·정상 종료: 2026-08-24 최신 보정 JAR 스모크 통과
- 프로덕션 카탈로그 70파일·334 도감·214 장비·315 조합법·64 스킬·66 증강·21 상태·46 시설·91 엔티티·62 전리품: 자동 검증 통과
- 정식 적 53종의 기본 전조 행동과 개인 전리품 보상함은 Test Lab에서 호출 가능한 준비 상태다. 일반 `PROTOTYPE` 회차의 Day 진행에는 연결하지 않았으며, 전체 보스 패턴·지원 개체·Day 사건 완료를 뜻하지 않는다.
- Test Lab 저장소 격리·수치 경계·전투 계산 자동 테스트와 `/ws test status`·도움말 노출·콘솔 진입 거부·정상 종료: 2026-08-22 통과
- Test Lab 실제 플레이어 입장→조절→시나리오→undo→종료 후 인벤토리·위치·속성 복원: 폐쇄 인게임 E2E 필요
- 2인·4인 `45~90분` 완주, 재접속·보스 장애·1,000회 곡괭이 입력·부하 측정: 폐쇄 플레이테스트 필요
- 블록 설치·slot0 곡괭이 채굴은 실제 클라이언트 입력이 필요한 `BLOCKED_E2E`다. `/setblock`은 이 통과 판정을 대신하지 않는다.
- `G-400` 승인 전 Day 11+와 정식 r2 확장 금지
