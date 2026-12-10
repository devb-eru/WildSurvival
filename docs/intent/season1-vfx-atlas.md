# 시즌 1 VFX 2D 아틀라스 제작 의도

## 목표

플레이어가 적과 보스의 공격 전조를 볼 때 색에만 의존하지 않고 위험 경계와 안전한 통로를 구분할 수 있게 한다. 직선, 격자, 안팎 고리, 교차축, 구역에 공용 경계 무늬를 쓴다.

## 대상

미제작 2D 아틀라스 후보에 오른 적 행동 3개와 보스 패턴 8개를 다룬다. [전투·상태 효과 분류표](../design/art-resource-classification/vfx.md)

- 적 행동 3개 · `ED20-THERMAL-SHARD`, `ED50-COLLAPSE-GATE`, `ED10-LINE-BARRAGE`
- 보스 패턴 8개 · `B10-COLLAPSE_RING`, `B20-THERMAL_GRID`, `B20-MULTI_REACTION`, `B20-BIO_RING`, `B20-FINAL_SUTURE`, `B30-FINAL_FEED`, `B40-LOCK_RING`, `B40-FINAL_BREAK`

## 완료 기준

내장 ImageGen으로 만든 무늬 원본을 투명 PNG 아틀라스 한 장에 담고 11개 패턴이 참조하는 셀과 좌표를 함께 저장한다. 여러 패턴에서 뜻이 같으면 같은 무늬를 공유한다. 회색조로 보아도 무늬의 방향과 위험 경계를 구분할 수 있는지 확인한다.

## 범위 밖

이번 작업은 2D 아틀라스와 셀 대응표 납품까지다. Blender·Blockbench 모델, 리소스팩 등록, Paper·클라이언트 적용과 플레이 테스트는 후속 단계다.

<!-- HUMANIZE-SUMMARY -->
<!-- light · 등급 B · 자체검증 6/6. 대상 설명과 출처를 분리하고 완료 기준의 문장 호흡을 정리했다. -->
