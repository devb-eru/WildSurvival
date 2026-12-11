# S1 솔안 둔덕 초기 획득망 샛길

![S1 솔안 둔덕 초기 획득망 샛길 콘셉트](../../../../assets/world/season1/elements/spawn-s1-paths.webp)

착지 [-3110, 122, -1930] → 야영 [-3126, 123, -1918] · 숲밭 [-3050, 127, -1890] · 채석 [-3020, 129, -1810] · 회수 [-3220, 124, -1780] · 광산 [-3150, 129, -1870]; 활동터 [-3260, 127, -2020] · 전장 후보 [-3225, 125, -1905] 연결

## 시공

추가 시공은 착지부터 X축을 먼저 따라 각 목적지 X에서 Z축으로 꺾는다. 야영은 [-3126,123,-1918] 29, 숲밭 [-3050,127,-1890] 105, 채석 [-3020,129,-1810] 217, 회수 [-3220,124,-1780] 262, 갱구 [-3150,129,-1870] 107블록이다. 폭 3·유효 높이 3, 1블록 오르막 이하로 낸다. 회수 쪽 물바닥을 피해 늘어난 거리는 현장에서 다시 잰다.

밝은 회색 조약돌은 첫 번째 모퉁이, 짙은 가문비 말뚝은 B 복귀, 마른 흙과 자갈은 왕복 발판으로 쓴다. 흙 둔덕 바깥에 짧은 가문비 계단 마감을 잇는다.

## 접근과 사용

표면에서 길이 갈려도 굴 안쪽을 지나지 않고 B로 돌아온다. 표의 각 거리 뒤에 야영 8, 숲밭 20, 채석 12, 회수 24블록까지의 마지막 이동을 합산한다. 활동터 [-3260,127,-2020] 245와 전장 부지 [-3225,125,-1905] 143도 독립 접속한다.

## 시공 검수

- [ ] 위 X→Z 모퉁이를 모두 표시하고 각 발 위치까지 누적 높이 변동을 포함해 걷는다.
- [ ] 스폰에서 방 안의 채취면까지 주 435·우회 467블록 설계값과 시공값을 대조한다.
- [ ] 회수나 활동이 열려도 B 귀환 및 지상 획득로를 막지 않는지 확인한다.

## 기존 기준

호수 출수구 쪽 침엽수 둔치와 B. X 먼저, Z 다음으로 시공 후 실제 오르내림의 누적 높이와 평면 이동 합산. 폭 3, 개구 높이 3, 1블록 이하 상승, 단조 높이 가정이 깨지면 실측. 현장 최종 이동 8/20/12/24블록을 각각 더하고 기존 간선과 육상 연결. 나무 뿌리·돌더미를 피해 지상으로 복귀.

[제작 체크리스트](../README.md) · 근거 docs/world/season1-fantasy-world-detail.md 스폰에서 500블록 이내

<details>
<summary>ImageGen 프롬프트</summary>

```text
Use case: stylized-concept. Asset type: one original production concept for the custom block-built WildSurvival S1 world.
Subject: S1 솔안 둔덕 초기 획득망 샛길. A dry continuous forest hillside high above a lake. Show a walking-width straight X leg turning ninety degrees onto Z legs, branching toward an unobtrusive open forestry patch, a surface quarry and one simple dark mine entry. Fir markers and gray stepping stones, dry ground everywhere in frame, no bridges, no crossing or any water; fir trunks behind and gentle steps.
Scene and material direction drawn from supplied reference 7: cold pine wood, green spruce silhouettes, pale exposed granite, clean blue water and dappled gray-brown stone. Borrow compatible material and lighting cues; keep the unique subject in the preceding sentence rather than recreating a reference scene.
Framing: One living-scale three-quarter world-building view with the planned approach and nearby recognizable surface. When describing a mine use one cutaway showing approach. Use stepped cubical vanilla Minecraft-scale construction, consistent voxel textures and clearly readable paths and proportions.
Output one scene and one concept, no panel grid, captions, writing, coordinates, UI, title, visible watermark, or repeated variants. Simple framing, readable at thumbnail size.
```

</details>
