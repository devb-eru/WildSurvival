# 첫 생체 공명 전장

![첫 생체 공명 전장 콘셉트](../../../../assets/world/season1/elements/arena-boss-d10.webp)

반경 32. 중심 6 안 발판 60% 이상, 액체 35%·용암 10% 이하. 20~42 이격인 말뚝 3기와 머리 공간 2블록.

## 시공

공명 중심을 기준으로 반경 32블록의 전장을 조사한다. 말뚝은 후보 중심의 [X,Z] 오프셋 [-14,-8], [14,-8], [0,16]에 놓는 평면을 우선한다. 세 변은 약 28블록이다. 중심 반경 6의 발판 60% 이상을 확보한다.

건조 석재·응회암을 기본으로 하고 각 말뚝에 저층 구리 띠를 둔다. 임시 엄폐는 공기 블록에만 둔다.

## 접근과 사용

전장 둘레의 두 군데에서 부드럽게 들어오고 말뚝에 2블록 머리 공간의 접근을 남긴다. 물·용암 합계 35%와 용암 10%를 넘기지 않으며 실패 시 말뚝과 호출품을 재검사한다.

## 시공 검수

- [ ] 설치할 지면·머리 공간·원래 블록과 우회 동선을 현장에서 대조한다.
- [ ] 위치별 접근에서 첫 보스 건조 분지 전장의 작업 면이 가려지지 않는지 본다.

## 기존 기준

중심과 8·16블록 오프셋 검사, 기존 방어물 우선, 필요한 경우 임시 엄폐. 각 스폰 예비 전장과 회수 동선에 맞춘다.

[제작 체크리스트](../README.md) · 근거 docs/world/season1-field-layout.md#동적-전장; plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/boss/ArenaFieldPlanner.java

<details>
<summary>ImageGen 프롬프트</summary>

```text
Use case: stylized-concept. Asset type: one original production concept for the custom block-built WildSurvival S1 world.
Subject: Day 10 첫 생체 공명 전장. Wide flat modest gravel clearing in a spruce forest on continuous dry land. Exactly three thin simple copper stakes quietly stand at the corners of a wide triangle across the dry open center. A couple of tiny stone cover chunks along one side and two natural paths exiting the clearing. No manmade arena, stadium, ruin, castle, water, lava, cliff, literal walls or terraces. Show space around the triangle from gentle aerial 3/4.
Scene and material direction drawn from supplied reference 7: cold pine wood, green spruce silhouettes, pale exposed granite, clean blue water and dappled gray-brown stone. Borrow compatible material and lighting cues; keep the unique subject in the preceding sentence rather than recreating a reference scene.
Framing: One high three-quarter view of the environment footprint and open paths when a fight layout is requested; for a single installed component, isolate the component at game scale. Use stepped cubical vanilla Minecraft-scale construction, consistent voxel textures and clearly readable paths and proportions.
Output one scene and one concept, no panel grid, captions, writing, coordinates, UI, title, visible watermark, or repeated variants. Simple framing, readable at thumbnail size.
```

</details>
