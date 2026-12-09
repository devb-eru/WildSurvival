# 시즌 1 전투 HUD · v2

두 시안의 플레이어는 같은 검을 들고 있다. 체력은 **16/20**, 행동력(AP)은 **68/100**, 시즌 레벨은 **12**다. 집결 돌진은 3초 뒤에 다시 쓸 수 있다. 1안에서는 핫바 주변에서 이 수치를 읽는다. 2안에서는 왼쪽 위에서 체력과 행동력을 읽는다. 자주 쓰는 무기 스킬은 핫바 가까이에, 공용 스킬은 오른쪽에 둔다. 프로젝트 코드와 플러그인 문서를 바탕으로 그린 16:9 디자인 시안이다. 실제 서버 적용과 플레이 검증은 후속 작업이다. [디자인 브리프](../../intent/combat-hud-design.md) · [v2 이미지 생성 프롬프트](prompts-v2.md)

## 1안 · 핫바에 붙인 HP·AP 구슬

![중앙 핫바에 HP·AP 구슬과 일곱 스킬을 모은 리소스팩 HUD](01-resource-pack-v2.png)

바닐라 핫바에 맞춘 짧은 프레임에 HP와 AP 구슬을 붙인다. 두 구슬의 채움 높이로 잔량을 어림하고 숫자로 정확한 값을 읽는다. 장착한 무기 스킬 3칸과 공용 스킬 4칸은 중앙의 한 줄에 고정한다. 핫바에서 아이템을 바꾸더라도 아이콘 자리는 밀리지 않는다.

**구현.** 리소스팩의 전용 폰트에 구슬·프레임·스킬·숫자를 비트맵 글리프로 등록한다. HP와 AP 구슬은 몇 단계로 채운 그림을 각각 준비하고 현재값을 최댓값으로 나눈 비율에 맞춰 한 장씩 고른다. 숫자는 서버에서 읽은 현재값으로 따로 그린다. 기존 `wsplugin`이 액션바에 보낼 때 폭을 되감는 `space` 글리프로 프레임 안에 숫자를 겹치고 `ascent`로 각 요소의 높이를 맞춘다. 숫자의 자릿수가 바뀌어도 전체 폭은 고정한다. 이 방식은 핫바와 같은 하단 중앙을 기준으로 삼으므로 화면 폭에 따라 양쪽 구슬이 벌어지지 않는다. [Minecraft 폰트 규격](https://minecraft.wiki/w/Font)

현재는 스킬 실패 같은 알림이 액션바를 차지하면 HUD 갱신이 잠시 멈춘다. 구슬과 스킬을 계속 보이려면 `ActionBarService`에서 알림의 본문·종료 시각·우선순위를 보관하고 HUD와 유효한 알림을 한 메시지에 담아야 한다. 평소 상태 알림과 빈사 때의 구조 진행률은 별도 높이에 둔다. 하트가 두 줄로 늘어나는 장비, 허기·산소·경험치 바, 보조 손 슬롯이 프레임과 겹치는지는 실제 GUI 배율에서 확인한다. [ActionBarService](../../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/ui/ActionBarService.java) · [현재 전투 HUD](../../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/combat/CombatService.java)

## 2안 · 무기 스킬 세 칸과 공용 스킬 마름모

![왼쪽 위에 상태 게이지, 아래 중앙에 무기 스킬, 오른쪽 아래에 공용 스킬을 둔 BetterHud 시안](02-betterhud-v2.png)

왼쪽 위의 얇은 HP·AP 게이지에 현재값과 최댓값을 적고 시즌 레벨을 곁들인다. 핫바 위의 W1~W3는 검을 쓸 때 확인하는 세 칸이다. C1~C4는 오른쪽 아래에 마름모꼴로 배치해 전투 붕대 같은 공용 스킬을 무기 기술과 구분한다. 일곱 슬롯은 쿨타임이 끝나도 자리를 지킨다.

**구현.** BetterHud의 `huds`에서 게이지는 왼쪽 위 (0, 0), 무기 스킬은 아래 중앙 (50, 100), 공용 스킬은 오른쪽 아래 (100, 100)를 기준점으로 삼는다. `layouts`에서 각 영역을 화면 안쪽으로 옮긴다. HP·AP 게이지의 채움 비율은 각각 현재값을 최댓값으로 나눠 구한다. 슬롯마다 장착한 스킬 ID에 맞는 이미지를 켜고 그 위에 대기 상태의 음영과 남은 초를 겹친다. 쿨타임이 끝나면 음영과 숫자를 함께 숨긴다. 슬롯 이름은 계속 읽을 수 있게 둔다. [HUD 기준점](https://github.com/toxicity188/BetterHud/wiki/huds) · [레이어와 좌표](https://github.com/toxicity188/BetterHud/wiki/layouts) · [표시 조건](https://github.com/toxicity188/BetterHud/wiki/conditions)

`wsplugin`은 서버 스레드에서 플레이어별 값을 미리 읽어 BetterHud에 전달한다. `PlaceholderManager`에 숫자(체력·AP·레벨·남은 초)와 문자열(장착한 스킬 ID)을 등록하면 각 레이아웃이 같은 시점의 값을 읽을 수 있다. 짧은 알림은 기존 액션바를 쓴다. 보스·브레이크 바는 위쪽 가운데, 상태 효과와 발전 과제 알림은 오른쪽 위를 쓴다. GUI 배율을 바꿨을 때 아래 중앙 세 칸이 하트나 허기 바를 덮으면 행 전체를 올린다. 오른쪽 마름모는 들고 있는 무기와 바닐라 핫바를 가리지 않도록 안쪽 여백과 높이를 조정한다. [PlaceholderManager 2.0.0](https://github.com/toxicity188/BetterHud/blob/2.0.0/api/src/main/java/kr/toxicity/hud/api/manager/PlaceholderManager.java)

이 프로젝트는 Paper 26.1.2와 Java 25를 쓴다. BetterHud 2.0.0 릴리스는 Java 25를 사용하고 Minecraft 26.1.x를 지원한다. 이 버전에서는 `BetterHud/shaders` 교체를 안내한다. 배포 때는 해당 버전용 셰이더로 팩을 다시 만들고 기존 서버 팩과 합쳐 적용한다. [프로젝트 빌드 설정](../../../plugins/wsplugin/build.gradle.kts) · [BetterHud 2.0.0 릴리스](https://github.com/toxicity188/BetterHud/releases/tag/2.0.0)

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

숫자는 남은 초다. 쿨타임이 끝나도 AP나 소모품이 부족하거나 대상 조건을 충족하지 못하면 기존 실패 안내를 띄운다. 첫 번째 핫바 칸을 선택한 전투 자세에서 W1은 우클릭, W2는 웅크리고 좌클릭, W3는 웅크리고 우클릭으로 사용한다. C1~C4는 웅크리고 숫자 2~5를 눌러 사용한다. HUD 슬롯은 인벤토리 아이템을 차지하지 않는다. 두 안 모두 바닐라 9칸 핫바를 쓴다. [시즌 스킬 카탈로그](../../../plugins/wsplugin/src/main/resources/content/ws-content-r2.1/skills/player-skills.json) · [전투 입력 정책](../../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/combat/CombatInputPolicy.java)

- **장착 상태.** 현재 무기군의 `weaponSkillLoadouts`와 `commonSkillLoadout`에서 슬롯별 ID를 읽는다. 무기 교체나 스킬 장착 때 갱신하고 빈 슬롯의 자리도 보존한다. 기존 `resolve` 계열 메서드는 기본 슬롯을 정리하면서 저장 상태를 바꿀 수 있으므로 화면을 그릴 때는 읽기 전용 사본을 쓴다. [로드아웃 서비스](../../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/player/SkillLoadoutService.java)
- **남은 초.** `CombatService`가 스킬을 쓸 때 기록한 `skillReadyAtNanos`에서 같은 시계의 현재 시각을 뺀다. 남은 시간이 양수면 초 단위로 올림하고 0 이하면 숫자를 숨긴다. 테스트 모드의 쿨타임 배율은 만료 시각에 반영돼 있다. 표시는 기존 HUD의 10틱 주기로 갱신한다. [전투 서비스](../../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/combat/CombatService.java)
- **체력·AP·레벨.** 생존 상태에서는 `Player.getHealth()`와 장비·투자 능력치를 반영한 `Attribute.MAX_HEALTH`를 읽는다. 빈사·구조 중에는 `downedHp/downedMaxHp`를 읽는다. AP는 `PlayerState.ap/maxAp`, 시즌 레벨은 `PlayerState.level`을 쓴다. 68/100은 기본 최대 AP가 100인 캐릭터의 예시 값이다. [능력치 적용](../../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/player/PlayerStatService.java) · [회차 데이터](../../../plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/run/RunSnapshot.java)

HP·AP가 얼마나 남았는지 보면서 바로 다음 스킬을 고르려면 **1안**이 어울린다. 자주 쓰는 검 기술은 핫바 곁에 두고 지원·회복 기술은 위치로 기억하고 싶다면 **2안**이 어울린다. 실제 적용 전에는 같은 장면에서 쿨타임 종료, 무기 교체, 빈사 진입, 리소스팩 미적용 시의 문자 안내를 확인한다.

## 이전 시안

[핫바 위 픽셀 HUD](01-resource-pack.png) · [상단 분리형 BetterHud](02-betterhud.png) · [이전 프롬프트](prompts.md)

<!-- HUMANIZE-SUMMARY -->
<!-- light · 등급 B · 자체검증 6/6. 두 번째 시안의 배치 설명을 나누고 수치 표기를 다듬었다. -->
