# 공용 열람·방향 표식판

![공용 열람·방향 표식판 콘셉트](../../../../assets/world/season1/elements/arch-kit-guide-sign.webp)

방별 표지, 전층 안내, 관람 데크, 계단 분기, 부두 승하선, 원형장 구역 번호.

## 시공

2×1의 낮은 설명판 또는 1×1 방향판을 쓰고 읽는 높이를 발 위 1~2블록에 맞춘다. 정면 3×2를 비우고 좌우 귀환 화살표를 바로 옆 높이 같게 둔다.

가문비·짙은 참나무의 단순 목재판, 석영·섬록암 받침, 원거리에서 읽히는 높은 명도 대비. 콘셉트 이미지는 글자 없이 색 블록·기호만 보인다.

## 접근과 사용

옆으로 비켜서 안내를 보고 같은 길에 합류한다. 실제 상호작용, 시설 상태 및 보상은 각 장소의 기존 판정을 적용한다.

## 시공 검수

- [ ] 발 높이에서 판을 읽고 주변 움직임을 확인한다.
- [ ] 판 앞 3×2와 문 개구가 겹치는지 본다.

## 기존 기준

장소 파일에 좌표와 읽을 정보를 둔다. 열람 표시이며 보상, 시설 해금 또는 회차 판정을 직접 열지 않는다.

[제작 체크리스트](../README.md) · 근거 season1-fantasy-world-interiors.md#좌표와-실내-제작-기준, FantasyStructures.java#furnish

<details>
<summary>ImageGen 프롬프트</summary>

```text
Use case: stylized-concept. Asset type: one original production concept for the custom block-built WildSurvival S1 world.
Subject: 공용 열람·방향 표식판. One repeatable voxel wayfinding signboard, small dark wooden surface on pale stone foot, abstract arrow shapes only, at eye height next to a clear short path. The individual construction kit is the only subject. Show it on a tiny plain block base, no castle, landscape, building, diorama, or other surrounding furnishings.
Scene and material direction drawn from supplied reference 3: a white limestone ocean fortress, carved masonry terraces, amber light and clear blue deep-water accents. Borrow compatible material and lighting cues; keep the unique subject in the preceding sentence rather than recreating a reference scene.
Framing: One architectural three-quarter view, use a partial open wall only when an interior needs to be visible; retain the usable doorway and circulation. Use stepped cubical vanilla Minecraft-scale construction, consistent voxel textures and clearly readable paths and proportions.
Output one scene and one concept, no panel grid, captions, writing, coordinates, UI, title, visible watermark, or repeated variants. Simple framing, readable at thumbnail size.
```

</details>
