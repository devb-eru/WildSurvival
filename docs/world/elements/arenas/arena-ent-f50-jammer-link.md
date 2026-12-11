# Final 방해 연결 차단점

![Final 방해 연결 차단점 콘셉트](../../../../assets/world/season1/elements/arena-ent-f50-jammer-link.webp)

Day 50 전장 스크립트가 고른 발판·공기 슬롯. 소유권이 같은 전장 안에 배치하고 회수한다.

## 시공

지상의 출력부에서 방해 연결 위치까지 직접 보이는 구간을 먼저 고른다. 차단 조작면은 젖은 바닥이나 장벽 뒤를 피한다.

출력부와 방해점은 기존 위치 그대로 두고 연결 표식은 지면 기준 높이 1블록 이내로 표시하는 안을 제안한다. 차단 조작면 앞에는 3×2블록을 비우고 R06 접근에 쓰는 폭 3블록과 겹치지 않게 둔다.

자주색 가는 방해선과 돌출된 구리 연결 끝. 활성과 단절은 선의 연속으로 읽는다.

## 접근과 사용

R06 접근 유지와 방해선 차단을 같은 칸에 몰지 않는다. 종료 시 연결 표시만 제거한다.

## 시공 검수

- [ ] 설치할 지면·머리 공간·원래 블록과 우회 동선을 현장에서 대조한다.
- [ ] 위치별 접근에서 하나의 R06 출구에서 이어진 낮은 자주색 방해선과 지상 구리 차단점의 작업 면이 가려지지 않는지 본다.

## 기존 기준

R06 출력부에서 방해 원점까지 연결. 차단 상호작용은 지면에서 접근하게 하고 교정 말뚝과 연결색을 달리한다.

[제작 체크리스트](../README.md) · 근거 docs/design/art-resource-classification/entities.md#ENT-F50-JAMMER-LINK; plugins/wsplugin/src/main/resources/content/ws-content-r2.1/entities/support-entities.json#ENT-F50-JAMMER-LINK

<details>
<summary>ImageGen 프롬프트</summary>

```text
Use case: stylized-concept. Asset type: one original production concept for the custom block-built WildSurvival S1 world.
Subject: Final 방해 연결 차단점. 하나의 R06 출구에서 이어진 낮은 자주색 방해선과 지상 구리 차단점. 실제 배치용 마인크래프트 콘셉트, 표기 문자 없이 한 장면.
Scene and material direction drawn from supplied reference 3: a white limestone ocean fortress, carved masonry terraces, amber light and clear blue deep-water accents. Borrow compatible material and lighting cues; keep the unique subject in the preceding sentence rather than recreating a reference scene.
Framing: One high three-quarter view of the environment footprint and open paths when a fight layout is requested; for a single installed component, isolate the component at game scale. Use stepped cubical vanilla Minecraft-scale construction, consistent voxel textures and clearly readable paths and proportions.
Output one scene and one concept, no panel grid, captions, writing, coordinates, UI, title, visible watermark, or repeated variants. Simple framing, readable at thumbnail size.
```

</details>
