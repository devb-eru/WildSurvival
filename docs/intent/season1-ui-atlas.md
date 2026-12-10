# 시즌 1 UI 2D 아틀라스 제작 의도

## 목표

플레이어가 장비·연구·시설 화면에서 항목과 상태를 아이콘으로 구별할 수 있게 한다. 새 아이콘은 [초기 야전 장비함 시안](../design/player-gui/README.md)의 짙은 목재, 낡은 종이, 무광 금속, 호박색 포인트를 따른다.

## 대상

[UI·HUD 분류표](../design/art-resource-classification/ui.md)에서 미체크된 2D 아틀라스 17행을 모두 다룬다. 선택 팩 지정, 공유, 후보를 포함한다.

- 화면 7행 · UI-EQUIPMENT, UI-DISCOVERY, UI-RESEARCH, UI-FACILITY, UI-STORY-LOG, UI-REBUILD, UI-FINAL
- 공통 표시 2행 · 변이 표본 분석·휴대 분석 도구, Story 전환·Final 완료
- 개인 증강 5행 · AUG-S-003, AUG-S-014, AUG-G-013, AUG-G-015, AUG-P-014
- 파티 증강 3행 · PAUG-004, PAUG-008, PAUG-014

## 완료 기준

내장 ImageGen으로 원본을 만들고 투명 PNG 아틀라스와 항목별 셀 좌표를 저장한다. 화면이 달라도 뜻이 같은 표식은 한 셀을 참조한다. 인벤토리 슬롯 크기에서 아이콘이 구별되는지 확인하고 파일과 좌표를 대조한 뒤 분류표 17행에 체크와 링크를 남긴다.

## 범위

이번 작업은 미제작 2D 리소스 납품까지다. 3D 모델과 모델 텍스처, 리소스 팩 등록, 서버·클라이언트 적용은 후속 단계다.

<!-- HUMANIZE-SUMMARY -->
<!-- light · 등급 B · 자체검증 6/6. 원문을 유지했다. -->
