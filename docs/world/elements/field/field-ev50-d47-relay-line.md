# 삼점 이동 중계 장치

![삼점 이동 중계 장치 콘셉트](../../../../assets/world/season1/elements/field-ev50-d47-relay-line.webp)

Day 47, 경로 40~80m, 강제 고정 기지 없음.

## 시공

3개 실물 노드를 놓을 때 각 중앙·상부와 3×3 모서리를 검사한다. 예시 후보 [1460, 92, 2360], [1480, 92, 2312], [1526, 92, 2344] 사이의 직교 보행 구간은 68·78블록이다.

왁스 바른 구리 코어와 위쪽 엔드 막대, 대각 모서리의 풍화 구리와 램프. 항상 걸을 수 있는 쪽으로 낮은 구리 표시를 둔다.

## 접근과 사용

40~80블록 보행 구간과 순서대로 연결한 3점, 60초 유지를 검사한다. 기존 통행과 건축을 막는 모서리는 설치하지 않는다.

## 시공 검수

- [ ] 기획의 대상 수·반경과 실제 배치 후보가 맞는지 표식별로 확인한다.
- [ ] 첫 접근에서 작업 순서를 따라 걷고, 중간 설치 하나가 길을 막을 때 반대쪽 귀환이 가능한지 확인한다.

## 기존 기준

전조·공간 경로 40~80m, 강제 고정 기지 없음. 목표 이동 중계 3점 연결→60초 유지. 대체 휴대 중계기 3개 대체 실물 한 점은 3×3 범위. 왁스 바른 구리 중심, 엔드 막대, 모서리 레드스톤 램프와 풍화 구리. 길과 시설망 조건 검사.

[제작 체크리스트](../README.md) · 근거 plugins/wsplugin/src/main/resources/content/ws-content-r2.1/events/day21-50.json#EV50-D47-RELAY-LINE; docs/world/season1-field-layout.md#이상-현상과-공세; plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/world/ReconstructionFieldProps.java

<details>
<summary>ImageGen 프롬프트</summary>

```text
Use case: stylized-concept. Asset type: one original production concept for the custom block-built WildSurvival S1 world.
Subject: 같은 높이의 삼점 이동 중계 장치. Exactly three SMALL 3x3 temporary relay stations all on the same FLAT dry ground elevation. Each station is a single waxed copper Minecraft cube on the ground topped with an END ROD only, with a corner tiny redstone lamp and small weathered copper corner blocks. Far apart along one walkable flat inland path with a gentle turn, entirely SAME grade. Show all three actual stations, small waist-height white rods, slightly elevated aerial view. No stairs, raised columns, terrace, steep slopes, bridges, pits, temple or ruins.
Scene and material direction drawn from supplied reference 5: a black pointed karst landscape, deep layered charcoal stone, rippled water and saturated warm-green grass. Borrow compatible material and lighting cues; keep the unique subject in the preceding sentence rather than recreating a reference scene.
Framing: One three-quarter staged environmental view showing the relevant walkable paths, fixed props and event landmarks in the correct relation. Use stepped cubical vanilla Minecraft-scale construction, consistent voxel textures and clearly readable paths and proportions.
Output one scene and one concept, no panel grid, captions, writing, coordinates, UI, title, visible watermark, or repeated variants. Simple framing, readable at thumbnail size.
```

</details>
