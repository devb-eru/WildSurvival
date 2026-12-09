# 시즌 1 전투 HUD

검을 든 플레이어의 체력은 **16/20**, 시즌 레벨은 **12**다. 집결 돌진은 3초 뒤에 다시 쓸 수 있다. 두 시안은 이 순간을 같은 16:9 장면(1664×936)에 담았다. 첫 시안에서는 익숙한 핫바 주변에서 상태를 읽는다. 둘째 시안에서는 화면 양쪽 위에서 체력과 스킬을 따로 확인한다. 프로젝트 소스와 플러그인 문서를 토대로 그린 디자인 시안이며 실제 서버에서 캡처한 화면은 아니다. [디자인 브리프](../../intent/combat-hud-design.md) · [이미지 생성 프롬프트](prompts.md)

## 1안 · 핫바 위의 픽셀 HUD

![핫바 위 한 줄에 무기와 공용 스킬을 배치한 픽셀 HUD](01-resource-pack.png)

핫바 위에 무기 3칸과 공용 4칸을 한 줄로 놓는다. W3와 C1 사이에 간격을 두어 눈으로 두 그룹을 구분할 수 있다. 체력과 레벨은 행 바로 위에 붙인다. 바닐라 하트, 허기, 경험치 바와 9칸 핫바는 그대로 쓴다. 중앙 조준점과 화면 위쪽은 전투를 보는 데 남겨 둔다.

**구현.** 기존 `wsplugin`이 아이콘과 숫자를 한 액션바 메시지에 담는다. 리소스팩의 전용 폰트에 슬롯 프레임·스킬 그림·숫자를 비트맵 글리프로 등록한다. 아이콘을 그린 뒤 폭을 되감는 `space` 글리프로 숫자를 같은 자리에 겹친다. 글리프마다 `ascent`를 달리 주어 체력 행과 슬롯 행을 나눈다. 한 자리·두 자리 숫자의 총폭을 같게 맞춰 카운트가 바뀌어도 행이 흔들리지 않게 한다. [Minecraft 폰트 규격](https://minecraft.wiki/w/Font)

지금은 피격·스킬 실패 같은 알림이 액션바를 차지하는 동안 기존 HUD 갱신이 멈춘다. 새 행을 계속 보이려면 `ActionBarService`가 알림의 우선순위·종료 시각과 본문을 보관하고 고정 폭 HUD와 유효한 알림을 한 번에 보내야 한다. 평소에는 기존 AP·상태 정보를, 빈사 때는 빈사 체력과 구조 진행률을 알림 행에 담는다. 긴 문구와 두 줄 이상으로 늘어난 바닐라 하트는 GUI 배율별로 간격을 확인한다. [ActionBarService](../../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/ui/ActionBarService.java) · [현재 전투 HUD](../../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/combat/CombatService.java)

## 2안 · 두 영역으로 나눈 BetterHud

![왼쪽 위에 체력과 레벨, 오른쪽 위에 두 줄의 스킬을 배치한 RPG형 HUD](02-betterhud.png)

왼쪽 위 게이지는 현재 체력을 비율과 숫자로 함께 보여 준다. 바로 아래에 시즌 레벨을 둔다. 오른쪽 위에는 무기 스킬 3칸을 윗줄에, 공용 스킬 4칸을 아랫줄에 놓는다. 남은 초는 어두운 아이콘 오른쪽 아래에 밝게 쓰고 슬롯 표시는 아이콘 아래에 남는다. 바닐라 핫바를 쓰면서도 스킬을 보려고 하단으로 시선을 내릴 필요가 없다.

**구현.** BetterHud의 `huds`에서 체력은 좌상단 (0, 0), 스킬은 우상단 (100, 0)을 기준으로 삼는다. `layouts`에서 각 모서리 안쪽으로 픽셀 여백을 준다. 슬롯마다 장착한 스킬 ID와 일치하는 이미지를 켜고 그 위에 어두운 대기 상태 이미지, 오른쪽 아래에 들어갈 남은 초, 슬롯 이름 순으로 레이어를 쌓는다. 쿨타임이 끝나면 대기 이미지와 숫자를 함께 숨긴다. 체력 게이지의 채움 비율은 현재 체력을 최대 체력으로 나눈 값이다. [HUD 기준점](https://github.com/toxicity188/BetterHud/wiki/huds) · [레이어와 좌표](https://github.com/toxicity188/BetterHud/wiki/layouts) · [표시 조건](https://github.com/toxicity188/BetterHud/wiki/conditions)

`wsplugin`에서 BetterHud의 `PlaceholderManager`에 읽기 전용 값을 등록한다. 숫자에는 체력·레벨·남은 초, 문자열에는 슬롯별 스킬 ID를 담는다. BetterHud가 값을 읽을 때는 서버 스레드에서 미리 모아 둔 플레이어별 값을 돌려준다. 짧은 알림은 기존 액션바에서 보여 준다. 상단 가운데는 보스·브레이크 바에 남겨 둔다. 우상단은 바닐라 상태 효과나 발전 과제 알림이 나타나는 자리를 비워 두고 그 아래에 두 줄을 배치한다. GUI 배율에 따라 겹치면 스킬 영역 전체를 아래로 옮긴다. [PlaceholderManager 2.0.0](https://github.com/toxicity188/BetterHud/blob/2.0.0/api/src/main/java/kr/toxicity/hud/api/manager/PlaceholderManager.java)

이 프로젝트의 빌드 대상은 Paper 26.1.2와 Java 25다. BetterHud 2.0.0 릴리스는 Java 25를 사용하고 Minecraft 26.1.x를 지원한다. 이 버전에서는 `BetterHud/shaders` 교체를 안내한다. 서버 배포 때는 해당 버전용 셰이더로 팩을 다시 만들고 기존 서버 팩과 합쳐 배포한 뒤 GUI 배율을 바꿔 보스 바·상태 효과와의 겹침을 확인한다. [프로젝트 빌드 설정](../../../plugins/wsplugin/build.gradle.kts) · [BetterHud 2.0.0 릴리스](https://github.com/toxicity188/BetterHud/releases/tag/2.0.0)

## 두 시안에 사용한 장착 상태

| 슬롯 | 스킬 | 아이콘에 겹칠 숫자 |
| --- | --- | --- |
| W1 | 받아치기 베기 | 없음 |
| W2 | 집결 돌진 | 3 |
| W3 | 선회 방벽 | 없음 |
| C1 | 전투 붕대 | 7 |
| C2 | 신속 정화 | 없음 |
| C3 | 행동 자극 | 18 |
| C4 | 위협 지목 | 없음 |

숫자의 단위는 초다. 숫자가 사라지면 해당 스킬의 쿨타임이 끝났다는 뜻이다. AP·소모품이 부족하거나 대상 조건을 충족하지 못한 경우에는 기존 실패 안내를 쓴다. 슬롯 이름은 입력 키가 아니다. 첫 번째 핫바 칸을 선택한 전투 자세에서 W1은 우클릭, W2는 웅크리고 좌클릭, W3는 웅크리고 우클릭으로 사용한다. C1~C4는 웅크리고 숫자 2~5를 눌러 사용한다. 슬롯이 비었을 때도 이웃 아이콘은 제자리를 지킨다. [시즌 스킬 카탈로그](../../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/skills/player-skills.json) · [전투 입력 정책](../../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/combat/CombatInputPolicy.java)

두 안 모두 같은 서버 값을 읽는다.

- **장착 상태.** 현재 무기군의 `weaponSkillLoadouts`와 `commonSkillLoadout`에서 슬롯별 ID를 읽는다. 무기를 바꾸거나 스킬을 다시 장착하면 화면도 갱신한다. 기존 `resolve` 계열 메서드는 기본 슬롯을 정리하면서 저장 상태를 바꿀 수 있으므로 매번 그릴 때는 읽기 전용 사본을 쓴다. [로드아웃 서비스](../../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/player/SkillLoadoutService.java)
- **남은 초.** `CombatService`가 스킬을 쓰는 순간 기록한 `skillReadyAtNanos`에서 같은 시계의 현재 시각을 뺀다. 남은 시간이 양수면 초 단위로 올림하고 0 이하면 숫자를 숨긴다. 테스트 모드의 쿨타임 배율은 만료 시각에 이미 반영돼 있다. 표시는 기존 HUD의 10틱 주기에 맞춰 갱신한다. [전투 서비스](../../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/combat/CombatService.java)
- **체력과 레벨.** 생존 상태에서는 `Player.getHealth()`와 장비·투자 능력치를 반영한 `Attribute.MAX_HEALTH`를 읽는다. 빈사·구조 중에는 `downedHp/downedMaxHp`를 읽는다. 레벨은 회차에 저장한 `PlayerState.level`을 쓴다. [능력치 적용](../../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/player/PlayerStatService.java) · [회차 데이터](../../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/run/RunSnapshot.java)

핫바를 보면서 아이템과 다음 스킬을 한 번에 고르는 플레이에는 **1안**이 어울린다. 보스전에서 체력이 얼마나 남았는지 자주 보고 무기 스킬과 공용 스킬을 줄 단위로 구분하고 싶다면 **2안**이 어울린다. 실제 적용 전에는 두 안 모두 같은 장면에서 쿨타임 종료, 스킬 교체, 빈사 진입, 리소스팩 미적용 시의 문자 안내를 확인한다.

<!-- HUMANIZE-SUMMARY -->
<!-- light · 등급 B · 자체검증 6/6. 연결어미 뒤 쉼표를 덜고 쿨타임 배율 계산과 표시 갱신을 두 문장으로 나눴다. -->
