# 치료소

![치료소 콘셉트](../../../../assets/world/season1/elements/facility-fac-s11.webp)

Day 11 이후 획득·설치, 가동 Day 11. 보호 구역·포탈·활성 전장과 충돌하지 않는 마른 지면.

## 시공

시공 여유 4×4블록, 보행 높이 2블록. 등록 코어인 붉은 침대 주변을 좌우로 1블록 이상 비우고 약제 선반은 머리맡 모서리에 둔다.

붉은 침대, 참나무 시술판, 유리병, 낮은 따뜻한 등불.

## 접근과 사용

눕거나 접근해 치료를 진행한다. 진입과 국소 회복 대기가 같은 출입구를 막지 않도록 옆으로 돌려 보낸다.

## 시공 검수

- [ ] 4×4블록 경계 안에서 코어 접근과 이탈을 한 번씩 걷는다.
- [ ] 붉은 침대 한 개의 위치와 조작면이 출입 방향에서 읽히는지 본다.

## 기존 기준

기존 코어 RED_BED. 기획 표현 양조기+침대. 용도 부상 회복, 해독, 구조 보조. 운용 환자 부상 1단당 `WSR-RATION×1`, 위협 10.

[제작 체크리스트](../README.md) · 근거 plugins/wsplugin/src/main/resources/content/ws-content-r2.1/facilities/season1-facilities.json#FAC-S11; docs/world/season1-field-layout.md#발견-거점과-재건-시설

<details>
<summary>ImageGen 프롬프트</summary>

```text
Use case: stylized-concept. Asset type: one original production concept for the custom block-built WildSurvival S1 world.
Subject: 치료소. 붉은 침대 한 개, 머리맡의 작은 병걸이와 석재 응급 선반, 열린 건조 바닥. 건조한 바닥에 배치되는 독립 시설 한 개를 가까운 사선에서 보여준다.
Scene and material direction drawn from supplied reference 1: a stepped teal-water canyon, warm gray arched masonry, dark shrubs, a restrained turquoise accent and crisp voxel cliffs. Borrow compatible material and lighting cues; keep the unique subject in the preceding sentence rather than recreating a reference scene.
Framing: One clear quarter-turn view of one small placed object, visible player interaction face and sufficient dry walk room. Use stepped cubical vanilla Minecraft-scale construction, consistent voxel textures and clearly readable paths and proportions.
Output one scene and one concept, no panel grid, captions, writing, coordinates, UI, title, visible watermark, or repeated variants. Simple framing, readable at thumbnail size.
```

</details>
