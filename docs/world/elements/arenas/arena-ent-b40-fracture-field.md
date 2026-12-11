# 파괴자 균열 지대 경계

![파괴자 균열 지대 경계 콘셉트](../../../../assets/world/season1/elements/arena-ent-b40-fracture-field.webp)

Day 40 전장 스크립트가 고른 발판·공기 슬롯. 소유권이 같은 전장 안에 배치하고 회수한다.

## 시공

균열 지대 지면 띠는 중단 지점 사이의 통과 지형과 옆쪽 우회 표시를 남기고 펼친다. 높이 변화에서 선이 공중에 떠 보이지 않게 맞춘다.

확정된 균열 경계에 폭 1블록의 바닥 표시를 시공 목표로 잡는다. 중단 지점마다 3×2블록의 건조 작업면과 옆 우회 폭 3블록을 비우고 원래의 단차는 표시 높이에 반영한다.

보라 파열 띠와 어두운 회색 중심, 안전한 편은 끊긴 흰 돌 마크.

## 접근과 사용

전투 후 돌이 깨진 것처럼 보이는 표시만 걷는다. 중단 말뚝까지 남은 보행 거리를 다시 확인한다.

## 시공 검수

- [ ] 설치할 지면·머리 공간·원래 블록과 우회 동선을 현장에서 대조한다.
- [ ] 위치별 접근에서 검은 전장에 난 긴 보라 균열 표시와 양옆의 분명한 마른 우회의 작업 면이 가려지지 않는지 본다.

## 기존 기준

기존 지형에 임시 균열 띠, 위험 범위와 양옆 우회 방향. 중단점으로 가는 경로를 구분한다.

[제작 체크리스트](../README.md) · 근거 docs/design/art-resource-classification/entities.md#ENT-B40-FRACTURE-FIELD; plugins/wsplugin/src/main/resources/content/ws-content-r2.1/entities/support-entities.json#ENT-B40-FRACTURE-FIELD

<details>
<summary>ImageGen 프롬프트</summary>

```text
Use case: stylized-concept. Asset type: one original production concept for the custom block-built WildSurvival S1 world.
Subject: 파괴자 전장 지면 균열 경계. One thin painted-looking luminous violet fracture-warning strip, flat on solid black deepslate ground. No fissure in the actual stone, no excavation or cavity. Keep broad unchanged drab matte walkable surface on BOTH sides, small dark copper interruption stake on the edge. Draw a quiet temporary dangerous line not a deep chasm or explosions. No castle or surrounding tall stage.
Scene and material direction drawn from supplied reference 5: a black pointed karst landscape, deep layered charcoal stone, rippled water and saturated warm-green grass. Borrow compatible material and lighting cues; keep the unique subject in the preceding sentence rather than recreating a reference scene.
Framing: One high three-quarter view of the environment footprint and open paths when a fight layout is requested; for a single installed component, isolate the component at game scale. Use stepped cubical vanilla Minecraft-scale construction, consistent voxel textures and clearly readable paths and proportions.
Output one scene and one concept, no panel grid, captions, writing, coordinates, UI, title, visible watermark, or repeated variants. Simple framing, readable at thumbnail size.
```

</details>
