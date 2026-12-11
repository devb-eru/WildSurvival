# 시즌 1 World 후속 검증

## 검증용 파일

`plugins/wsplugin/build/distributions/world-production/`에 서버 JAR `wsplugin-0.0.1-ALPHA-world-production.jar`, 바이옴 데이터 팩 `ws-season-worldgen-26.2.zip`, 클라이언트 리소스 팩 `ws-season1-gui-26.2.zip`과 SHA-1 파일을 모았다. Paper 26.2와 바닐라 26.2 클라이언트를 사용한다. 이번 변경의 제작 상태는 [World 분류표](art-resource-classification/world.md#게임-연동)에 표시했다.

격리 서버의 `plugins/`에 JAR을 넣고 `server.properties`에서 `level-name`으로 지정한 폴더의 `datapacks/`에 바이옴 데이터 팩을 넣는다. 리소스 팩을 제공할 URL을 `resource-pack`에 설정한다. 동봉한 SHA-1을 `resource-pack-sha1`과 `plugins/wsplugin/config.yml`의 `gui-resource-pack.sha1`에 입력한다. `resource-pack-id`는 `d6b84e5f-2a97-4bc8-833a-4f5810861cee`를 쓴다.

참가자 2~4명을 준비하고 운영자 권한으로 `/ws season create <참가자>`, `/ws season start`, `/ws season inspect`를 차례로 실행한다. `world`와 `preparedSessions`를 기록한다. Day 11·21·31·41에는 같은 회차 월드에 다음 필드가 준비되는지 살핀다. 테스트랩을 켠 격리 서버에서는 `/ws test enter 42 1`과 `/ws test world day set <Day>`로 개별 Day를 열 수 있다. 회차 월드 생성과 실제 진행 관문은 일반 회차 명령으로 확인한다.

## 재현 항목

| Day | 조작 | 예상 결과 |
| --- | --- | --- |
| 2·8·14·15 | 침낭을 배치하고 재접속 조건을 충족한다. 부상과 식량이 있는 상태에서 치료소를 이용한다. Day 14에는 관측 배열을 펼친다. | 등록한 침낭이 안전 복귀 후보에 포함된다. 치료가 완료되면 부상과 식량 원장이 갱신된다. 관측 배열의 물리 코어가 피뢰침으로 설치된다. |
| 11~50 | 해당 Day의 채집 표식을 찾아 우클릭한다. 단계별로 범위 안에 머물고 전조에 대응한다. 조건에 맞는 지형을 찾기 어려운 회차에서도 반복한다. | 단계 진행과 취소가 동작한다. 필요하면 대체 표식이 생기며 보상은 개인 원장과 Day 채집 예산에 한 번 반영된다. |
| 11·12 | Day 11에는 표본 두 곳을 다녀와 8초 동안 생체 신호를 확인한다. Day 12에는 독·열 원점 두 곳에서 각각 6초 동안 관측한다. | Day 11에는 C08 단서가 쌓인다. Day 12에는 두 원점의 기록과 보상이 따로 들어온다. |
| 14·16·21 | Day 14에는 모의 구조 대상의 결박을 풀고 안전 지점까지 운반한다. Day 16에는 안개 바깥과 안쪽을 거쳐 돌아온다. Day 21에는 경계 세 곳과 안팎 표본 두 쌍을 기록한다. | 구조 기록이 C10과 고정대 지급에 연결된다. 안개와 경계는 순서를 따라 진행하며 경계 기록은 C14의 증거가 된다. |
| 24+ | C16 이후 C17을 연다. 가동 중인 정화기와 같은 망의 시설 가까이에서 측정한다. 휴대 경로는 서로 다른 세 지점의 출력을 각각 30초 유지한 뒤 관측 시설에서 기록한다. | 두 경로에서 각각 유효 측정 이력이 C17 증거에 들어온다. |
| 10·20·30·40 | 각 보스의 호출 조건을 충족한 뒤 신호 말뚝에서 호출한다. 보더·보호 시설과 겹치는 곳에서는 호출을 반복한다. 전투 도중 재시작하고 전투를 끝낸다. | 안전한 전장에 해당 보스 장치와 엄폐가 배치된다. 부적합한 자리에서는 배치가 거절된다. 재시작하면 남은 상태를 복구하고 종료하면 전장이 사용한 블록을 복원한다. |
| 41~50 | 재건 시설을 설치하고 조립·출력·방향 교정·환경 반응을 실행한다. 재건 채집 노드에서는 현재 단계 표식을 조작한다. Day 42 프레임과 Day 47 중계망에서도 시험을 시작한다. | 시설과 채집 노드의 외형이 시험 상태에 맞춰 바뀐다. 동력 프레임은 60초 중 유효 출력 45초를 기록한다. 중계망의 마지막 지점은 앞선 지점이 가동 중이고 연결로가 이어질 때 완료된다. |
| 50+ | 교정 말뚝 세 기와 R06, Final 신호 키를 준비한다. Final 메뉴에 표시되는 나머지 시작 조건을 충족한 뒤 투표한다. R06 인근 조건이 성립하는 지형과 대체 전장이 필요한 지형에서 각각 확인한다. 배치된 교정 말뚝을 사용한다. | 유효한 중심과 접근로를 고른 뒤 전장을 연다. 대체 위치를 쓰면 임시 중계선이 생긴다. 말뚝 채널링과 장치 상태에 맞춰 외형이 바뀐다. |
| Story | 팩을 불러온 뒤 `/ws storymode full`과 `/ws storymode reduced`에서 각각 같은 유형의 새 회차 장면을 연다. 모델은 운영자 도구의 `/ws test mob art FAC-R05 final_stake_channel_3s` 같은 명령으로 먼저 열 수 있다. | FULL에서는 전용 애니메이션을 실행한다. REDUCED에서는 기존 보스 표현이나 바닐라 표식으로 단서를 전달한다. |

Day 42 프레임과 Day 47 중계점은 ImageGen 기본 모드로 만든 배치 참고 이미지를 따랐다. [배치 이미지](../../assets/world/season1/references/reconstruction-field-layout.png) · [생성 프롬프트](../../assets/world/season1/references/reconstruction-field-layout.txt)

## 다시 빌드하기

저장소 루트에서 아래 명령을 실행하면 검증용 파일을 다시 만들 수 있다. GUI 팩을 다시 합칠 때는 Python과 Pillow가 필요하다.

```powershell
python plugins/wsplugin/tools/build_entity_pack.py --output-dir plugins/wsplugin/build/distributions/world-production
python plugins/wsplugin/tools/build_gui_pack.py --base-pack plugins/wsplugin/build/distributions/world-production/ws-entity-art-26.2.zip --output plugins/wsplugin/build/distributions/world-production/ws-season1-gui-26.2.zip
Copy-Item plugins/wsplugin/build/distributions/world-production/entity-rigs.json.gz plugins/wsplugin/src/main/resources/entity/entity-rigs.json.gz
Push-Location plugins/wsplugin
.\gradlew.bat shadowJar seasonWorldgenPack validateProductionContent validateCandidateContent -PwsArtifactClassifier=world-production -PrunServerPort=25579
Copy-Item build/libs/wsplugin-0.0.1-ALPHA-world-production.jar,build/distributions/ws-season-worldgen-26.2.zip build/distributions/world-production/
Pop-Location
```

리소스 팩의 모델 정의와 서버 JAR의 애니메이션 데이터는 함께 사용한다. 모델을 수정하고 팩을 다시 만들었다면 새 `entity-rigs.json.gz`를 `plugins/wsplugin/src/main/resources/entity/`에 반영한 뒤 JAR을 다시 빌드한다.

<!-- HUMANIZE-SUMMARY -->
<!-- light · 등급 B · 자체검증 6/6. 검증 명령을 실행하는 조건과 재현 조작의 문장 순서를 다듬었다. -->
