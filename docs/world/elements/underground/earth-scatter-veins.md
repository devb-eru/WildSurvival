# 배포본의 청크 산개 광맥

![배포본의 청크 산개 광맥 콘셉트](../../../../assets/world/season1/elements/earth-scatter-veins.webp)

대표 광산과 별개인 배포 청크의 준무작위 광체. 특정 고정 좌표를 부여하지 않음.

## 시공

배포 지형 16×16 청크의 자연석·심층석 안 아래쪽 한 줄까지 따라가는 산개 층이다. 광체 시작 Y는 석탄 −4~136, 기본 철·구리 −4~77, 금 −24~28, 심층군 −52~−5 이내에서 지표 조건에 맞춰 좁혀진다. 도면에는 고정 월드 포인트를 찍지 않고 16×16 단면 표본으로 보여준다.

기존 바닐라 자연석·심층석, 얇은 석탄·구리·철·금·심층 레드스톤·청금석·다이아몬드의 작은 원광이 바탕과 같은 결에 배치된다.

## 접근과 사용

먼저 기존 배포 광체의 실수령을 확인한 뒤 쓴다. 지역 광산 1,280개, 만개 군집 104개 및 초기 500블록의 고정 수량을 산개층으로 보정하지 않는다.

## 시공 검수

- [ ] 표본 청크 중심의 암종과 광체 시작 Y를 대조한다.
- [ ] 고정 지역 수량과 배포 산개층을 원장에서 나눈다.
- [ ] 같은 광석이 자동으로 다시 채워지지 않는지 확인한다.

## 기존 기준

기존 청크의 돌/심층석 좌표에 겹으로 배치되는 소규모 광체 형식을 유지. 석탄/구리/철 기본 대역과 금/심층 광종 별도; 대표 광산의 1,280개·만개 군집 104개나 고정 초기 공급에는 합산하지 않는다.

[제작 체크리스트](../README.md) · 근거 plugins/wsplugin/tools/fantasy-world/src/main/java/com/lsc/corp/wsplugin/tools/fantasyworld/FantasyFeatures.java oreVeins; docs/world/season1-fantasy-world-geology.md 지역별 매장량

<details>
<summary>ImageGen 프롬프트</summary>

```text
Use case: stylized-concept. Asset type: one original production concept for the custom block-built WildSurvival S1 world.
Subject: 배포본의 청크 산개 광맥. 오버월드 16×16 블록 청크 암석 단면에 각각 다른 높이의 몇 개 작은 산개 광석, 통로와 무관한 자연층 Use one close exposed cross section of the natural rock, one mineral system as the subject. Focus on the ore distribution and layer thickness rather than architecture; no huge room or complex structures.
Scene and material direction drawn from supplied reference 7: cold pine wood, green spruce silhouettes, pale exposed granite, clean blue water and dappled gray-brown stone. Borrow compatible material and lighting cues; keep the unique subject in the preceding sentence rather than recreating a reference scene.
Framing: One detailed Minecraft geology cutaway when underground, with visible walk line, rock layers, ore pockets and a readable full section; if an exterior entrance show the entry at ground level. Use stepped cubical vanilla Minecraft-scale construction, consistent voxel textures and clearly readable paths and proportions.
Output one scene and one concept, no panel grid, captions, writing, coordinates, UI, title, visible watermark, or repeated variants. Simple framing, readable at thumbnail size.
```

</details>
