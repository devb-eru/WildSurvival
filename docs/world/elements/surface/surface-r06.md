# R06 잿금 분지 지형·바이옴 배치

![R06 잿금 분지 지형·바이옴 배치 콘셉트](../../../../assets/world/season1/elements/surface-r06.webp)

중심 X/Z 650, 2310; X -1050~1640, Z 1420~3650

## 시공

중심 [650,2310], X -1050~1640, Z1420~3650의 오목한 분지에서 웅덩이 물 Y71과 바깥 남능선 Y114~131을 둔다. [500,76,2260]의 마른 안쪽 발판을 남겨 실제 오염 바이옴에 들어가 관측하게 한다.

안쪽에 검은 심층암과 응회암, 보라색 테라코타와 낮은 광물 장식을 둔다. 외곽은 이끼 낀 돌과 참나무 초지로 바꿔 얕은 회색 지반과 대비한다.

## 접근과 사용

동측 비탈과 남쪽 능선 중 어느 쪽으로도 웅덩이에 들어가지 않고 관측대에 닿는다. D는 정화샘 바깥쪽의 마른 통로를 유지한다. 사건용 출력원은 해당 판정 뒤 열리므로 지형으로 미리 강제하지 않는다.

## 시공 검수

- [ ] 중심 발판과 능선의 실제 바이옴이 다르게 읽히는지 확인한다.
- [ ] 동·남 양쪽에서 동일한 관측대로 한 번씩 걸어간다.
- [ ] D의 말단에서 물·위험 구역을 바로 건너지 않는지 확인한다.

## 기존 기준

오목한 `wildsurvival:rift_basin`의 응회암·심층암·보랏빛 지표를 풀과 이끼 바깥 능선으로 잇는다. 웅덩이 Y71에서 남쪽 능선 Y114~131까지 동·남 두 귀환축.

[제작 체크리스트](../README.md) · 근거 docs/world/season1-fantasy-world-landscape.md § R06 잿금 분지; assets/world/season1/references/fantasy-world-layout.json regions/R06; plugins/wsplugin/tools/fantasy-world/src/main/java/com/lsc/corp/wsplugin/tools/fantasyworld/FantasyTerrain.java § zone

<details>
<summary>ImageGen 프롬프트</summary>

```text
Use case: stylized-concept. Asset type: one original production concept for the custom block-built WildSurvival S1 world.
Subject: R06 잿금 분지 지형·바이옴 배치. Concave ash-tuff rift basin with very shallow violet mineral ponds, dry warning pad, mossy clean outer ridge and visibly distinct twin escape paths.
Scene and material direction drawn from supplied reference 5: a black pointed karst landscape, deep layered charcoal stone, rippled water and saturated warm-green grass. Borrow compatible material and lighting cues; keep the unique subject in the preceding sentence rather than recreating a reference scene.
Framing: One three-quarter landscape view that explains terrain, level changes and approach. Use stepped cubical vanilla Minecraft-scale construction, consistent voxel textures and clearly readable paths and proportions.
Output one scene and one concept, no panel grid, captions, writing, coordinates, UI, title, visible watermark, or repeated variants. Simple framing, readable at thumbnail size.
```

</details>
