# 본토 해안선과 낮은 구릉 연결

![본토 해안선과 낮은 구릉 연결 콘셉트](../../../../assets/world/season1/elements/surface-mainland-coastline.webp)

원장 `coastline[0]`의 53점 다각형; 월드 X·Z -5000~4999

## 시공

좌표 원장 coastline[0]의 53점을 폐합하고 X·Z -5000~4999 안에서 윤곽을 그대로 사용한다. 해수면 Y63을 기준으로 낮은 해변과 내륙 둔치 사이를 완만한 단으로 섞는다. 항구 및 강어귀가 들어선 기존 지형의 기단 높이는 각 현장의 셋아웃을 우선한다.

자갈과 모래의 하부, 흙과 노출 암반의 둔치, 내륙은 지역별 흙색을 맞춘다. 해변 자갈과 땅에서 보이는 암반을 한 겹으로 이어 검은 외곽처럼 둘러싸는 법을 피한다.

## 접근과 사용

동쪽에서는 채운항 부두와 하구 수로가 해안선을 가로지른다. 북서와 남서 내륙의 경계는 도보가 끊어지지 않도록 낮은 구릉에 붙인다. 섬 항로는 G와 선택 분기를 허용하며 본토 필수 동선과 분리한다.

## 시공 검수

- [ ] 상공에서 점열을 대조해 해안 경계가 새로 잘리거나 길게 밀리지 않았는지 확인한다.
- [ ] 세물평야·채운항·잿금 외부에서 낮은 둔치가 갑자기 막히지 않는지 각각 걷는다.
- [ ] 하구 수로와 동쪽 부두 입구가 Y63 외해에 열리는지 확인한다.

## 기존 기준

본토 윤곽에 해수면 Y63과 물가 경사를 맞춘다. 지역 사이 낮은 구릉·둔치를 유지하며 동쪽 항구·하구와 외해가 통하도록 한다.

[제작 체크리스트](../README.md) · 근거 docs/world/season1-fantasy-world.md § 월드 배치; assets/world/season1/references/fantasy-world-layout.json coastline[0]; plugins/wsplugin/tools/fantasy-world/src/main/java/com/lsc/corp/wsplugin/tools/fantasyworld/FantasyTerrain.java § ungraded

<details>
<summary>ImageGen 프롬프트</summary>

```text
Use case: stylized-concept. Asset type: one original production concept for the custom block-built WildSurvival S1 world.
Subject: 본토 해안선과 낮은 구릉 연결. Elevated aerial miniature of a single irregular mainland edge, continuous pale gravel beach bands and low green transitions, one eastern harbor and river mouth clearly connected to open sea.
Scene and material direction drawn from supplied reference 3: a white limestone ocean fortress, carved masonry terraces, amber light and clear blue deep-water accents. Borrow compatible material and lighting cues; keep the unique subject in the preceding sentence rather than recreating a reference scene.
Framing: One three-quarter landscape view that explains terrain, level changes and approach. Use stepped cubical vanilla Minecraft-scale construction, consistent voxel textures and clearly readable paths and proportions.
Output one scene and one concept, no panel grid, captions, writing, coordinates, UI, title, visible watermark, or repeated variants. Simple framing, readable at thumbnail size.
```

</details>
