# 외해와 연안 쇄설층 단면

![외해와 연안 쇄설층 단면 콘셉트](../../../../assets/world/season1/elements/surface-offshore-bathymetry.webp)

본토 1개와 섬 3개 다각형의 전체 바깥, 수면 Y63

## 시공

외해 상단은 Y63을 유지한다. 원장의 해안선 바깥에서 바닥 기본값 Y62를 쓰고 해안에서 멀어질수록 9.7블록 수평당 약 1블록 낮아지는 기존 기울기를 참고한다. 납작한 평균 단면보다 국부의 물과 길을 먼저 확인한다.

해안 가까이는 마른 자갈과 모래를 섞고 물이 깊어지면 자갈 하저와 석재를 노출한다. 수면 아래에 강한 인공색을 깔지 않고 항로를 알리는 표지는 지상이나 물 위로 배치한다.

## 접근과 사용

주요 접안지 사이 G의 폭 9 보트 구간을 낮은 턱 위에서 막지 않는다. 수영 가능한 해안은 낮은 사암·자갈 경사를 유지하고 높은 벼랑과 잔교 밑은 진입축으로 쓰지 않는다.

## 시공 검수

- [ ] 해안 가까이와 원해 두 지점에서 물 표면 Y63이 맞는지 확인한다.
- [ ] 해저 시점에서 경사가 얕은 해변과 석재 바닥으로 연속되는지 확인한다.
- [ ] G의 두 잔교 입구에서 낮은 돌이나 숨은 말뚝에 배가 걸리지 않는지 확인한다.

## 기존 기준

자갈·모래 해저와 석재, Y70 미만 자갈·모래 턱. 부두·도섭을 별도 경로에 남기고 G는 물가와 끊기지 않게 한다.

[제작 체크리스트](../README.md) · 근거 docs/world/season1-fantasy-world.md § 월드 배치; plugins/wsplugin/tools/fantasy-world/src/main/java/com/lsc/corp/wsplugin/tools/fantasyworld/FantasyTerrain.java § ungraded,zone; plugins/wsplugin/tools/fantasy-world/src/main/java/com/lsc/corp/wsplugin/tools/fantasyworld/FantasyFeatures.java § soils

<details>
<summary>ImageGen 프롬프트</summary>

```text
Use case: stylized-concept. Asset type: one original production concept for the custom block-built WildSurvival S1 world.
Subject: 외해와 연안 쇄설층 단면. A clear voxel ocean cutaway with visibly sloping gravel and sand near the shore into deeper exposed rock, plain water surface and unblocked boat channel.
Scene and material direction drawn from supplied reference 3: a white limestone ocean fortress, carved masonry terraces, amber light and clear blue deep-water accents. Borrow compatible material and lighting cues; keep the unique subject in the preceding sentence rather than recreating a reference scene.
Framing: One three-quarter landscape view that explains terrain, level changes and approach. Use stepped cubical vanilla Minecraft-scale construction, consistent voxel textures and clearly readable paths and proportions.
Output one scene and one concept, no panel grid, captions, writing, coordinates, UI, title, visible watermark, or repeated variants. Simple framing, readable at thumbnail size.
```

</details>
