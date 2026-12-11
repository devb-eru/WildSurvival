# 시즌 1 GUI 인게임 검토

Paper 26.2 테스트 서버에 Minecraft 26.2 클라이언트로 접속했다. 이 폴더의 PNG는 클라이언트에서 촬영한 원본이다. 메뉴와 설정은 실제 게임 입력으로 열었다. 보스, 빈사, 회차 완료처럼 조건이 필요한 화면은 테스트 회차에 해당 상태를 만든 뒤 서버의 화면을 띄워 촬영했다. [캡처 목록](captures.csv)

## 인벤토리

스탯의 확정 버튼은 호박색으로 강조했다. 장비 화면의 빈 후보 슬롯에는 테두리만 남겼다. 설정은 기존 3행 높이에 두 토글과 뒤로 가기 버튼을 배치했다. [스탯](inventory/stat_allocation.png) · [장비](inventory/equipment.png) · [설정](inventory/settings.png)

Shift+F로 메뉴를 열어 설정에 진입했다. 피해량 표시를 끄고 켠 뒤 뒤로 가기로 메뉴에 복귀했다. 리소스팩을 적용하지 않은 클라이언트에서도 스탯·장비·설정이 열리는 것을 확인했다. [조작과 기본 배경 확인](controls/)

## 시설과 Test Lab

공통 기능은 비슷한 위치에 두고 시설마다 추가로 열거나 실행할 수 있는 슬롯을 표시했다. 운영자용 Test Lab에도 같은 테두리를 적용했다. [재건 관측 시설](inventory/facility_rebuild_observation.png) · [Test Lab](inventory/test_lab.png)

## HUD와 알림

BetterHud가 표시될 때 위쪽 게이지에서 HP와 AP를 읽을 수 있다. 하단은 스킬과 재사용 대기시간, 액션바 알림에 쓴다. BetterHud를 끈 상태와 빈사·구조 중 상태도 확인했다. [전투 HUD](overlay/hud-betterhud-cooldown.png) · [구조 중](overlay/hud-fallback-reviving.png)

Day 1 진행 막대와 보스 단계 전환, Story, 발전 과제, 수신 헤더가 든 결과 책까지 실제 클라이언트에서 열었다. [Day 1 경고](overlay/bossbar-day1-locked-warning.png) · [결과 책](overlay/result-book-4.png)

<!-- HUMANIZE-SUMMARY -->
<!-- light · 등급 B · 자체검증 6/6. 원문을 유지했다. -->
