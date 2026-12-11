# 첫 재건 신호 전장

![첫 재건 신호 전장 콘셉트](../../../../assets/world/season1/elements/arena-final-d50-first-reconstruction-signal.webp)

R06에서 18~36. 전투 50·복구 70. 중심에서 교정점 14~24, 점 사이 ≥18. 보스와 시설 12 이상.

## 시공

R06에서 18~36블록 떨어진 중심을 고른다. 전투 반경 50, 복구 반경 70이다. 교정점 세 곳은 중심에서 14~24블록이며 각각 18블록 이상 떨어진다. 예시 오프셋 [-18,0], [0,-20], [18,0]을 지형에 맞춰 검사한다. 보스 출현 위치는 시설과 12블록 이상 분리한다.

건조 응회암으로 열린 중심, 외곽 옅은 석영 띠, 낮은 구리 교정 말뚝을 쓴다. 임시 엄폐는 필요한 경우 최대 세 곳을 기존 공기 칸에 배치한다.

## 접근과 사용

순환로와 시설 접근을 각각 두 개 유지한다. 현 위치가 부적합하면 R06 반경 64블록의 다른 후보와 임시 중계선을 검사한다. 호출 실패는 핵심 자원 보존 규칙을 따른다.

## 시공 검수

- [ ] 설치할 지면·머리 공간·원래 블록과 우회 동선을 현장에서 대조한다.
- [ ] 위치별 접근에서 매우 넓고 자연스러운 건조 회색 전장의 작업 면이 가려지지 않는지 본다.

## 기존 기준

순환로 두 개와 시설 접근 두 개. 임시 엄폐 3개, 대체 전장 검색 64 안에 임시 중계선 연결.

[제작 체크리스트](../README.md) · 근거 docs/world/season1-field-layout.md#동적-전장; plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/boss/ArenaFieldPlanner.java

<details>
<summary>ImageGen 프롬프트</summary>

```text
Use case: stylized-concept. Asset type: one original production concept for the custom block-built WildSurvival S1 world.
Subject: Final 첫 재건 신호 전장. A wide low ash meadow on absolutely continuous flat inland ground, with a small freestanding reconstruction workbench in plain sight near the rim: dark plinth, open copper-steel frame, tiny cyan aperture. Three clearly spaced SMALL copper and white calibration stakes and two walkable dirt loops, a pair of dry paths reaching that reconstruction device, sparse low tuff cover. No castle, podium, arena wall, skyscraper, bright road, gigantic towers, suspended land or sea. Perspective from above to show the modest workbench and footprint.
Scene and material direction drawn from supplied reference 5: a black pointed karst landscape, deep layered charcoal stone, rippled water and saturated warm-green grass. Borrow compatible material and lighting cues; keep the unique subject in the preceding sentence rather than recreating a reference scene.
Framing: One high three-quarter view of the environment footprint and open paths when a fight layout is requested; for a single installed component, isolate the component at game scale. Use stepped cubical vanilla Minecraft-scale construction, consistent voxel textures and clearly readable paths and proportions.
Output one scene and one concept, no panel grid, captions, writing, coordinates, UI, title, visible watermark, or repeated variants. Simple framing, readable at thumbnail size.
```

</details>
