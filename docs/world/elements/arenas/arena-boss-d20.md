# 변형 생체 전장

![변형 생체 전장 콘셉트](../../../../assets/world/season1/elements/arena-boss-d20.webp)

반경 36. 중심 8 안 발판 65% 이상, 액체 30%·용암 5% 이하. 말뚝 간 24~46.

## 시공

전투 반경 36블록. 중심 8 안의 발판 65% 이상을 남긴다. 분산점 네 곳은 중심 오프셋 [±11,±11] 우선, 10~18 거리 범위다. 말뚝 세 곳의 간격은 24~46블록이다.

돌의 밝은 선으로 안전한 분산점과 통과로를 구분한다. 차폐는 중심에서 멀리, 소환점은 출입 통로 밖에 두며 구리 방향 표지로 경계를 읽는다.

## 접근과 사용

두 방향에서 순환하고 한 분산점이 막혀도 옆 점으로 간다. 액체 합계 30%, 용암 5% 상한을 검사한다. 실패하면 비용 유지와 말뚝 1개 무료 이동을 기존 규칙으로 처리한다.

## 시공 검수

- [ ] 설치할 지면·머리 공간·원래 블록과 우회 동선을 현장에서 대조한다.
- [ ] 위치별 접근에서 중형 바위 원형 전장에 네 모서리 분산 발판의 작업 면이 가려지지 않는지 본다.

## 기존 기준

양방향 순환, 중심 10~18의 분산점 4곳, 소환 지점과 차폐물. 취소 시 유지·말뚝 무료 이동.

[제작 체크리스트](../README.md) · 근거 docs/world/season1-field-layout.md#동적-전장; plugins/wsplugin/src/main/java/com/lsc/corp/wsplugin/boss/ArenaFieldPlanner.java

<details>
<summary>ImageGen 프롬프트</summary>

```text
Use case: stylized-concept. Asset type: one original production concept for the custom block-built WildSurvival S1 world.
Subject: Day 20 변형 생체 분산 전장. Wide natural INLAND limestone heath clearing. Exactly four modest flat dispersal stepping pads arranged around the same open level center with gentle solid-ground paths looping past them in both directions. Three tiny low copper warning stakes spaced across the outside. Ground may have sparse grass. No elevated platform, stadium, fortress, towers, water, cliff, plaza or walls. Show the real walkable footprint from above.
Scene and material direction drawn from supplied reference 6: white calcite bluffs with flat green caps, trees on light rock and warm gold natural light. Borrow compatible material and lighting cues; keep the unique subject in the preceding sentence rather than recreating a reference scene.
Framing: One high three-quarter view of the environment footprint and open paths when a fight layout is requested; for a single installed component, isolate the component at game scale. Use stepped cubical vanilla Minecraft-scale construction, consistent voxel textures and clearly readable paths and proportions.
Output one scene and one concept, no panel grid, captions, writing, coordinates, UI, title, visible watermark, or repeated variants. Simple framing, readable at thumbnail size.
```

</details>
