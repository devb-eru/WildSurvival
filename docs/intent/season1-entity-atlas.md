# 시즌 1 엔티티 2D 아틀라스 제작 의도

## 목표

플레이어가 전투 중 방벽의 방어 종류, 공개된 변이 축, 보스의 적응 계열과 시설 위험을 아이콘으로 구별할 수 있게 한다.

## 대상과 완료 기준

[엔티티 분류표](../design/art-resource-classification/entities.md)의 미제작 2D 항목 9개를 다룬다. 적 4종은 `EN-D15-01`, `EN-D27-01`, `EN-D28-E01`, `EN-D49-E01`이다. 보스 `BOSS-D10`과 변이 `MUT_CORRUPT_MARK`, `MUT_SHIELD_NODE`, `MUT_PURIFIER_JAMMER`, `MUT_FACILITY_CORRODER`도 포함한다.

내장 ImageGen으로 표식을 만들고 투명 PNG 아틀라스와 엔티티 ID별 매핑을 저장한다. 공용 표식은 하나의 셀을 함께 쓴다. 아틀라스의 알파 채널과 매핑 좌표를 확인한다. 실루엣은 작은 크기로 표시해 살핀다.

## 제외 범위

Minecraft 리소스 팩과 BetterHud 등록, 서버 코드 변경, 게임 내 적용 검수, 3D 모델과 UV 텍스처 제작.

<!-- HUMANIZE-SUMMARY -->
<!-- light · 등급 B · 자체검증 6/6. 겹조사를 걷고 검수 항목을 두 문장으로 나눴다. -->
