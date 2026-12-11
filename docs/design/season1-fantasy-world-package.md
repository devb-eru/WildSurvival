# 물길과 뜬종의 땅 설치

`season-template/world`는 10,000×10,000블록의 Minecraft Java Edition 26.2 월드다. 싱글플레이에서는 `world` 폴더를 게임의 `saves`에 복사해 연다. 잿금 분지의 바이옴 팩은 월드의 `datapacks`에 이미 들어 있다. 처음 열면 세물 나루에서 시작한다.

## 격리 Paper 26.2

1. `wsplugin-0.0.1-ALPHA-fantasy-world.jar`를 격리 서버의 `plugins`에 둔다. `season-template` 폴더는 그대로 `plugins/wsplugin/season-template`에 복사한다.
2. 서버의 `level-name`으로 로비 월드를 확인한다. `ws-season-worldgen-26.2.zip`은 그 월드의 `datapacks`에 넣는다. S1 GUI와 연출을 확인할 때는 동봉한 `ws-season1-gui-26.2.zip`과 SHA-1을 기존 클라이언트 리소스 팩 설정에 사용한다.
3. `plugins/wsplugin/config.yml`의 `season` 아래에 `world-template: "season-template"`을 설정하고 서버를 시작한다.
4. 참가자와 접속해 `/ws season create <참가자>`, `/ws season start`, `/ws season inspect`를 차례로 실행한다. `templateSpawn`에 팀 시작 후보 ID와 좌표가 표시된다.

새 회차마다 독립 월드가 생긴다. 선택한 공용 스폰과 플레이 중 바꾼 블록은 같은 회차에서 이어진다. `fantasy-world-layout.json`의 `routes`에는 시가지, 전망대, 섬 성벽 주변의 좌표가 들어 있다. 좌표는 실제 통행로에 맞춰 다듬었다.

## 저장소에서 내보내기

`plugins/wsplugin`에서 다음을 실행한다. 내보낼 경로는 새 폴더로 지정한다.

```powershell
.\gradlew.bat exportFantasyWorld shadowJar seasonWorldgenPack '-PwsArtifactClassifier=fantasy-world' '-PfantasyWorldOutput=build/fantasy-world/season-template'
```

<!-- HUMANIZE-SUMMARY -->
<!--
경로 light · 장르 report · 강도 보수
본문 1130자 → 1143자 · 변경률 3.92% · 등급 B · 자동 검증 통과
A-18 로비 월드를 확인하는 방법과 팩을 넣을 경로를 두 문장으로 나눴다. 좌표 설명은 경로 데이터가 담긴 위치와 실제 통행로에 맞춘 부분을 풀어 썼다.
설치 순서, 경로 이름, 명령, 파일명, 수치, 버전, 제목을 확인했다.
자체검증 6/6 · 자가검증 미통과 항목 0건
-->
