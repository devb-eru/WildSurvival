# 공진 감옥 해제 핵

![공진 감옥 해제 핵 콘셉트](../../../../assets/world/season1/elements/arena-ent-b40-prison-core.webp)

Day 40 전장 스크립트가 고른 발판·공기 슬롯. 소유권이 같은 전장 안에 배치하고 회수한다.

## 시공

감옥 바깥 가장자리의 한 면에서 핵을 조작하게 하고 옆 방향을 구난 접근으로 남긴다.

감옥 핵의 외관 받침은 1×1블록, 높이 2블록 이하를 시공 목표로 잡는다. 감옥 바깥 조작면 앞 3×2블록과 옆 구난 접근 폭 3블록을 비우되 감옥 범위나 해제 조건을 바꾸지 않는다.

기존 prison-core의 어두운 잠금 면과 눈에 띄는 구리 고정쇠, 낮은 석영 경계.

## 접근과 사용

감옥 안으로 들어가야만 누를 수 있는 조작면을 두지 않는다. 해제 뒤 벽과 표시를 함께 치운다.

## 시공 검수

- [ ] 설치할 지면·머리 공간·원래 블록과 우회 동선을 현장에서 대조한다.
- [ ] 위치별 접근에서 작은 공진 감옥핵의 작업 면이 가려지지 않는지 본다.

## 기존 기준

기존 ent-b40-prison-core. 해제면 접근 공간과 감옥 경계 표시를 함께 잡는다.

[제작 체크리스트](../README.md) · 근거 docs/design/art-resource-classification/entities.md#ENT-B40-PRISON-CORE; plugins/wsplugin/src/main/resources/content/ws-content-r2.1/entities/support-entities.json#ENT-B40-PRISON-CORE

<details>
<summary>ImageGen 프롬프트</summary>

```text
Use case: stylized-concept. Asset type: one original production concept for the custom block-built WildSurvival S1 world.
Subject: 공진 감옥 해제 핵. 작은 공진 감옥핵, 검은 잠금 장치와 밖을 향해 열린 구리 앞쪽, 낮은 감옥 경계. 실제 배치용 마인크래프트 콘셉트, 표기 문자 없이 한 장면.
Scene and material direction drawn from supplied reference 3: a white limestone ocean fortress, carved masonry terraces, amber light and clear blue deep-water accents. Borrow compatible material and lighting cues; keep the unique subject in the preceding sentence rather than recreating a reference scene.
Framing: One high three-quarter view of the environment footprint and open paths when a fight layout is requested; for a single installed component, isolate the component at game scale. Use stepped cubical vanilla Minecraft-scale construction, consistent voxel textures and clearly readable paths and proportions.
Output one scene and one concept, no panel grid, captions, writing, coordinates, UI, title, visible watermark, or repeated variants. Simple framing, readable at thumbnail size.
```

</details>
