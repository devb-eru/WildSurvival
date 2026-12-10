# WildSurvival S1 스킬 VFX 제작과 테스트

## 게임에서 재생되는 방식

S1의 기존 플레이어 스킬 64개에 Paper 파티클과 사운드를 연결했다. 부채꼴, 원, 직선, 연결선, 시전자 주변 효과를 스킬의 범위·대상·속성에 맞게 쓴다. 투사체는 발사할 때와 충돌할 때 각각 연출을 재생한다. 근접 공격은 실제 판정 결과에 맞춰 적중 효과를 낸다. 기본 공격 10개, 무기 액티브 40개, 공용 액티브 10개, 상황형 스킬 4개가 대상이다.

전용 리소스팩 샘플은 기존 검 스킬 **받아치기 베기**(`ws.sword.guard_cut.v1`)다. 밝은 금빛 날과 붉은 몸통을 붙여 검격의 진행 방향이 멀리서도 보이게 했다. 서버 리소스팩은 접속할 때 필수로 적용한다. 검격 모델을 재생하는 동안 시전음이 나고 적중한 대상 위치에는 타격 효과가 표시된다.

## Blender에서 먼저 작업하기

1. 새 VFX를 만들거나 기존 VFX를 수정할 때는 Blender에서 형태, 텍스처, 애니메이션을 작업한다. 편집할 수 있는 `.blend` 파일을 저장한다.
2. 시전자와 관전자의 각도에서 검토한다. 사거리, 진행 방향, 타격 순간, 잔상이 사라지는 시점이 실제 스킬 동작과 맞는지 틱 단위로 확인한다.
3. 검토한 형태와 타이밍을 Minecraft Java 아이템 모델과 PNG 텍스처, Paper의 틱별 재생 코드에 반영한다. 리소스팩으로 묶은 뒤 모드 없는 클라이언트에서 다시 확인한다.

[받아치기 베기 Blender 파일](skill-vfx/guard-cut.blend)은 기존 게임 연출을 옮긴 샘플이다. 프레임 7에서 열리며 전체 검격이 보인다. 스페이스바로 재생하거나 타임라인에서 표식이 놓인 프레임으로 이동해 확인한다. Blender 프레임 하나가 서버 1틱이며 프레임 1이 시전, 프레임 10이 제거 시점이다.

- `COL_Guard Cut`에서 검격 모델 8개의 메시와 UV, 프레임별 표시 키를 편집할 수 있다. 텍스처는 `.blend`에 포함돼 있다. `CAM Review`는 사선, `CAM Top`은 위에서 보는 카메라다.
- 기존 Minecraft 모델을 다시 가져와야 할 때는 저장소 루트에서 `blender --background --factory-startup --python plugins/wsplugin/tools/build_guard_cut_blender.py`를 실행한다. 이 명령은 Git에 커밋된 JSON과 PNG로 샘플 파일을 다시 만든다. Blender에서 편집한 파일을 보존하려면 먼저 다른 이름으로 저장한다.

## 리소스 제작

| 도구 | 하는 일 |
| --- | --- |
| ImageGen | 투명 배경의 검격 텍스처 원본을 만든다. |
| Blockbench의 Java Block/Item 모드 | 게임 모델에서 텍스처 방향과 면을 확인하거나 모델을 수동으로 수정할 때 쓴다. 이 샘플의 모델은 아래 프레임 생성 스크립트가 만든다. |
| 프레임 생성 스크립트와 Gradle | 같은 텍스처를 읽는 모델 8개와 아이템 모델 정의를 만들고 리소스팩 ZIP을 묶는다. |
| Paper 26.2와 바닐라 Java Edition 26.2 | 실제 스킬 입력과 서버 판정, 팩 적용 여부에 따른 렌더링을 확인한다. |

ImageGen 기본 도구로 2172×724 RGBA 원본을 만들었다. 원본에서 띠 부분을 잘라 512×64 RGBA 텍스처로 저장했다. 텍스처 한 장을 70도 부채꼴의 얇은 구간 12개에 나눠 입힌다. 모델 원점은 `[8,8,8]`, 절단 방향의 중심은 로컬 +Z다. 서버가 시전 순간의 조준 방향과 받아치기 베기의 실제 사거리(4블록)에 맞춰 모델을 돌리고 키운다. 밝은 테두리는 텍스처에 그렸으며 디스플레이 밝기를 최대로 설정했다.

| 파일 | 쓰임 |
| --- | --- |
| `assets/wildsurvival/textures/item/vfx/guard_cut.png` | 공용 RGBA 검격 띠 |
| `assets/wildsurvival/models/item/vfx/guard_cut_01.json` ~ `guard_cut_08.json` | 구간이 차례로 늘고 꼬리가 걷히는 여덟 프레임 |
| `assets/wildsurvival/items/vfx/guard_cut_01.json` ~ `guard_cut_08.json` | Paper가 아이템 모델 키로 선택하는 정의 |
| `pack.mcmeta` | Java Edition 26.2 리소스팩 버전 88.0 |

모델을 바꿨다면 저장소 루트에서 프레임을 다시 생성한다. 플러그인과 ZIP을 빌드하려면 `plugins/wsplugin`에서 Gradle 작업을 실행한다.

```powershell
python plugins/wsplugin/tools/build_guard_cut_frames.py
Set-Location plugins/wsplugin
.\gradlew.bat check shadowJar skillVfxPack
Get-FileHash -Algorithm SHA1 .\build\distributions\ws-skill-vfx-26.2.zip
```

## 받아치기 베기 틱 단위 연출

| 시전 후 | 디스플레이 | 화면에서 보이는 동작 |
| --- | --- | --- |
| 0~1틱 | 01 | 첫 두 구간이 한쪽 끝에서 나타난다. 피해 판정이 적중이면 0틱에 대상 위치에 타격 효과를 추가한다. |
| 2~5틱 | 02~05 | 매 틱 다음 두 구간이 드러난다. |
| 6틱 | 06 | 12개 구간이 모두 나타나 검격이 끝까지 그어진다. |
| 7~8틱 | 07~08 | 처음 그어진 쪽부터 잔상을 걷고 폭을 줄인다. |
| 9틱 | 제거 | 시전에 사용한 디스플레이를 정리한다. |

틱은 서버 기준이다. 20 TPS에서 9틱은 약 0.45초다. 이 스킬의 실제 피해 판정은 0틱에 끝나고, 화면에서 검격이 그어지는 동작은 이어진다. 빗나가면 궤적은 끝까지 그어지고 대상 섬광은 생략된다. 다시 시전하면 같은 순서를 01부터 재생한다.

## 인게임 테스트

1. Paper 26.2 개발 서버에 새 플러그인 JAR을 설치한다. 배포용 리소스팩은 [`ws-entity-art-26.2.zip`](../../plugins/wsplugin/resourcepacks/releases/ws-entity-art-26.2.zip)이다.
2. 서버의 `server.properties`에 아래 값을 넣고 재시작한다. ZIP을 새로 배포하면 고정 다운로드 주소와 SHA-1을 함께 갱신한다.

   ```properties
   resource-pack=https://raw.githubusercontent.com/devb-eru/WildSurvival/052e4b694ed3f2e4610406619c65cea4ce2c3265/plugins/wsplugin/resourcepacks/releases/ws-entity-art-26.2.zip
   resource-pack-sha1=51f6643eca5cea0c7a2e29a3b92457c4a44cc15c
   resource-pack-id=d6b84e5f-2a97-4bc8-833a-4f5810861cee
   require-resource-pack=true
   ```

3. 단독 시전 검증에는 개발 서버의 `plugins/wsplugin/config.yml`에서 `test-lab.enabled`를 켜고 `/ws test enter`로 입장한다. `/ws test item equipment equip SWORD`로 검을 장비한다. `/ws skills`에서 받아치기 베기를 W1에 넣고 첫 핫바 슬롯의 검을 든 채 우클릭한다. 다른 슬롯에 넣었다면 W2는 Shift+좌클릭, W3는 Shift+우클릭으로 발동한다.
4. 허공을 한 번 베고 `/ws test mob spawn EN-D4-01 1`로 시험 대상을 생성해 가까운 전방에서 다시 벤다. 같은 스킬은 5초 쿨타임 뒤 반복할 수 있다. 영상으로 시전 순간부터 잔상이 사라질 때까지 확인한다. `/ws test exit VFX_COMPLETE --confirm`으로 시험 회차를 종료한다.
5. 서버 팩을 수락한 클라이언트에서 정상 접속을 확인한다. 서버 팩 설정을 묻기로 바꾸고 다시 접속했을 때 다운로드를 거절하면 접속이 차단돼야 한다. 일반 파티 회차에서는 팩을 적용한 두 플레이어를 같은 장소에 두고 시전자와 관전자 양쪽에서 검격을 확인한다.
6. 스킬 종류마다 정상 조작으로 한 번 이상 확인한다. 특히 상황형 스킬은 구조 성공, 현장 수리 성공, 표본 추출 완료, 파티 탄약 전달 성공에서 효과를 확인한다. 실패하거나 취소했을 때 성공 연출이 나오는지도 함께 점검한다.

   - **표본 채취** · 표본 채취기로 채취 가능한 광물, 적 또는 오염 지점을 가까이에서 우클릭한다. 제자리에 있으면 진행 표시가 완료되고 표본이 회차에 기록된다. 채취 도중 이동하거나 피해를 받으면 채취가 끊긴다. 이미 기록한 대상을 다시 채취하면 중복 등록을 거절한다.
   - **탄약 공유** · 일반 파티 회차에서 탄약 묶음을 자유 슬롯에 두고 우클릭해 탄약 원장에 넣는다. `/ws menu`의 파티 메뉴에서 받을 플레이어, 탄약, 수량을 고르고 전달한다. 두 플레이어의 합계가 같은지 확인한 뒤 전투에 들어가 다시 전달하면 거절되는지 확인한다.

## ImageGen 프롬프트

```text
Use case: stylized-concept.
Asset type: single production RGBA texture for the animated sword-trail ribbon in a WildSurvival S1 Minecraft Java resource pack.
Generate a new original texture on a fully transparent square canvas. Orthographic unlit flat texture, like an unwrapped UV strip, horizontal from far left to far right. Its purpose is wrapping sections of a 3D slash ribbon, so the long axis is completely straight with no curved crest, perspective or twist. The bright cutting edge runs continuously across the middle-top of the ribbon; below it layered deep burgundy, scarlet and hot orange energy with a few pale gold highlights, subtle elongated directional stripes and angular pixel clusters. Strong silhouette and crisp pixel-art edges, not smooth bloom. The band occupies about 50% of canvas height, centered vertically, nearly the full width from x=2% to x=98%; keep the width very similar along the first and middle sections and taper to a sharp hot point only at the rightmost 14%. A subtly tapered left end and long continuous core should survive read at small size. Always maintain a continuous area of saturated red under the bright edge with clear value contrast. Transparent untouched background above and below and a few pixels of gutter around every edge. No unrelated sparks, detached elements, frames, text, watermark, characters, weapons, environment, shadows or checkerboard. Make the underlying alpha genuine. The reference is the red/orange cutting edge of a sweeping fantasy slash, interpreted as a straight game texture, not a screenshot or imitation of any asset.
```

[Paper 디스플레이 문서](https://docs.papermc.io/paper/dev/display-entities/) · [Paper 리소스팩 문서](https://docs.papermc.io/adventure/resource-pack/) · [Minecraft Java Edition 26.2](https://www.minecraft.net/en-us/article/minecraft-java-edition-26-2)

<!-- HUMANIZE-SUMMARY -->
<!-- light · 최종 국소 보정 1건 · 등급 B · 자체검증 6/6. 원문 5193자, 최종 5200자. A-18·E-1 두 곳을 다듬었고 팩별 표시 조건 문장은 원문으로 복원했다. 공식 변경률은 공통 게이트 결과를 따른다. -->
