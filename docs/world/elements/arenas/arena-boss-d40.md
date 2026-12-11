# 파괴자 전장

![파괴자 전장 콘셉트](../../../../assets/world/season1/elements/arena-boss-d40.webp)

전투 44·복구 62. 최대 고저 차 14, 액체 25%·용암 5% 이하.

## 시공

전투 반경 44·복구 반경 62블록, 높이 차 최대 14블록으로 잡는다. 중단점은 중심에서 12~20블록이고 [-16,0], [16,0], [0,18]을 우선 검사한다. 순환로 두 개와 우회 접근을 구분한다.

검은 심층암과 탁한 구리. 중단 말뚝에 흰 석영 끝을 주고 퇴로는 밝은 암반으로 읽는다. 자연 엄폐가 부족하면 임시 차폐 두 개를 둔다.

## 접근과 사용

각 말뚝 2.5블록 이내에 걸어서 접근한다. 액체 25%, 용암 5%를 넘지 않도록 하고 한 중단점이 막혀도 겹치지 않는 길로 우회한다.

## 시공 검수

- [ ] 설치할 지면·머리 공간·원래 블록과 우회 동선을 현장에서 대조한다.
- [ ] 위치별 접근에서 검은 돌 전투 터의 세 흰 끝 말뚝과 두 빈 순환로의 작업 면이 가려지지 않는지 본다.

## 기존 기준

중심에서 12~20에 중단점 3곳. 중단 말뚝 2.5블록 안까지 접근 가능. 2순환과 임시 차폐 두 곳.

[제작 체크리스트](../README.md) · 근거 docs/world/season1-field-layout.md#동적-전장; plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/boss/ArenaFieldPlanner.java

<details>
<summary>ImageGen 프롬프트</summary>

```text
Use case: stylized-concept. Asset type: one original production concept for the custom block-built WildSurvival S1 world.
Subject: Day 40 파괴자 중단 전장. Open natural inland black karst gravel clearing, broad shallow undulation, no architecture. Exactly three low white-tipped interruption stakes spaced around center; two clearly walkable continuous tracks looping between sparse low rock shelter, with several exit directions. Black stone and muted shrubs. No pillars except stakes, arena walls, tiered stage, sea, pond or moat. One understated wide aerial concept.
Scene and material direction drawn from supplied reference 5: a black pointed karst landscape, deep layered charcoal stone, rippled water and saturated warm-green grass. Borrow compatible material and lighting cues; keep the unique subject in the preceding sentence rather than recreating a reference scene.
Framing: One high three-quarter view of the environment footprint and open paths when a fight layout is requested; for a single installed component, isolate the component at game scale. Use stepped cubical vanilla Minecraft-scale construction, consistent voxel textures and clearly readable paths and proportions.
Output one scene and one concept, no panel grid, captions, writing, coordinates, UI, title, visible watermark, or repeated variants. Simple framing, readable at thumbnail size.
```

</details>
