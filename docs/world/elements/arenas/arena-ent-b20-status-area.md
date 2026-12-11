# 신경 상태 지대 경계

![신경 상태 지대 경계 콘셉트](../../../../assets/world/season1/elements/arena-ent-b20-status-area.webp)

Day 20 전장 스크립트가 고른 발판·공기 슬롯. 소유권이 같은 전장 안에 배치하고 회수한다.

## 시공

바닥 경계 두 범주를 분산점에서 각각 바라볼 수 있게 표시한다. 넓은 중앙 통과선은 일부 일시 지점과만 중첩되게 한다.

두 상태 범위는 실제 패턴을 따르고 눈에 보이는 지면 둘레만 폭 1블록을 사용한다. 접점 바깥에는 돌아갈 폭 3블록의 마른 줄을 목표로 잡고 구름 표시는 통과 면 위에 장애물을 더하지 않는다.

서로 다른 모양의 가는 청록·황토 지대와 건조한 안산암 테두리. 실물 액체는 주변에 더하지 않는다.

## 접근과 사용

두 상태 범주의 경계를 알아보고 접점에 들어가지 않는 우회면을 남긴다. 종료 시 구름 신호를 걷는다.

## 시공 검수

- [ ] 설치할 지면·머리 공간·원래 블록과 우회 동선을 현장에서 대조한다.
- [ ] 위치별 접근에서 서로 겹치지 않는 두 상태 지대와 중앙 마른 통과선의 작업 면이 가려지지 않는지 본다.

## 기존 기준

Area Effect Cloud와 바닥 Display. 두 범주 반응을 전조 형태와 안전 발판으로 구분한다.

[제작 체크리스트](../README.md) · 근거 docs/design/art-resource-classification/entities.md#ENT-B20-STATUS-AREA; plugins/wsplugin/src/main/resources/content/ws-content-r2.1/entities/support-entities.json#ENT-B20-STATUS-AREA

<details>
<summary>ImageGen 프롬프트</summary>

```text
Use case: stylized-concept. Asset type: one original production concept for the custom block-built WildSurvival S1 world.
Subject: 두 상태 지대의 지상 경계. Two compact purely TEMPORARY status markings on an ordinary open dry gravel floor. Left trace teal broken pattern with very thin low translucent mist; right trace warm ochre dotted outline with equally low faint light. Dry passing lane in the middle, no crystals, pools, water, high platforms, cliffs, rooms, walls, islands, bridges or castle. Wide level-ground view.
Scene and material direction drawn from supplied reference 1: a stepped teal-water canyon, warm gray arched masonry, dark shrubs, a restrained turquoise accent and crisp voxel cliffs. Borrow compatible material and lighting cues; keep the unique subject in the preceding sentence rather than recreating a reference scene.
Framing: One high three-quarter view of the environment footprint and open paths when a fight layout is requested; for a single installed component, isolate the component at game scale. Use stepped cubical vanilla Minecraft-scale construction, consistent voxel textures and clearly readable paths and proportions.
Output one scene and one concept, no panel grid, captions, writing, coordinates, UI, title, visible watermark, or repeated variants. Simple framing, readable at thumbnail size.
```

</details>
