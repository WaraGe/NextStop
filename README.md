# NextStop

**한국어** | [English](README.en.md) | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [ไทย](README.th.md)

**부산·양산 하차 알림 & 영상 일시정지** — pure-Java Android app (minSdk 28 / targetSdk 35).
[최신 배포 APK](https://github.com/WaraGe/NextStop/releases/latest) · [변경 이력](CHANGELOG.md) · [v0.0.2 릴리스 노트](docs/releases/v0.0.2.md) · [벤치마크](docs/BENCHMARK.md)

NextStop은 내릴 곳을 놓치지 않게 도와주는 앱입니다. 부산·양산 도시철도 역이나 버스 정류장을 고르고 카운트다운을
시작하면, 도착 시점에 **재생 중인 영상을 일시정지하고 진동과 알림 팝업**으로 알려 줍니다. GPS가 없는 태블릿
(OPPO Pad Mini OPD2515)에서는 **iPhone 단축어 위치 자동화**가 NextStop의 로컬 웹훅을 부를 수 있습니다.

현재 버전: **v0.0.2** (`versionCode 2`).

> **v0.0.2 — 빠른 시작 · 1탭 반대 방향 · 도착 예정 시각**
> - 지하철 탭 `RIDE` 맨 위에 **빠른 시작** 카드: 최근 탑승 자동 기록(4개), ★ 고정(즐겨찾기, 4개), 기록이 없으면 추천 프리셋 **노포→양산중앙(양산선) · 서면→노포(1호선) · 서면→해운대(2호선)**. [시작] 한 번으로 바로 출발.
> - **1탭 반대 방향**: 지하철 빠른 시작의 [↔ 반대로]·구간 선택의 [↔ 출발·도착 바꾸기], 부산/양산 시내버스 카드의 [↔ 반대]. (시외버스는 방향별 운행이 달라 제외)
> - 카운트다운 옆에 **도착 예정 시각(HH:MM)**, 구간 선택 카드에도 "지금 출발하면 도착 예정 HH:MM".
> - 감사에서 고친 버그: 서버 포트/토큰 변경 시 중지→지연 시작 경합(한 번의 재시작으로 원자화), 메인 스레드를 막던 `TriggerServer.stop()`, 느린 연결 하나가 다른 요청을 막던 문제(연결별 스레드), 정지 키를 무시하는 앱에서 오디오 포커스 폴백이 안 되던 문제(사후 확인), 손상된 노선 저장소 복구·백업, 화면 재생성 시 역 검색어 유실.
> - **README 6개 언어**(한국어 우선 · English · 简体中文 · 繁體中文 · 日本語 · ไทย). 서명키·권한은 v0.0.1과 동일.

## 탭 구성

| 탭 | 섹션 | 하는 일 |
| --- | --- | --- |
| **지하철** | `RIDE` · `LINE` · `STATION` | **빠른 시작**(최근 탑승·★즐겨찾기·추천 프리셋, 1탭 시작·↔ 반대), 진행 중 카운트다운(남은 시간·정거장 수·**도착 예정 HH:MM**·일시정지/재개/취소), 7개 노선 166개 역: 부산 도시철도 1~4호선, 동해선(부전–태화강), 부산–김해 경전철, 양산선(노포–북정, **2026-12-31 개통 예정**, 2호선 양산중앙 연장도 개통 예정 표시). 승차역 → 하차역 선택, [↔ 출발·도착 바꾸기], 전체 노선 역 검색. |
| **버스** | `MY ROUTES` · `CURATED` · `REALTIME API` | 내 노선(추가/수정/삭제, 저장, 중복 방지), 대표 노선 15개 + 필터 칩 **전체 / 부산 / 양산 / 시외**(2026-12-26 확인, 노포 → 통도사신평/석계 시외버스, 노포↔양산시내 직통 시외버스 없음 안내 포함), 왕복 시내버스는 **[↔ 반대]**로 반대 방향 출발, 공공데이터포털 API 키 보관 훅(실시간 조회는 아직 미연동). |
| **연동·설정** | `TRIGGER` · `ALERT` · `GPS` · `THEME` · `GLASS` · `ICON` · `UPDATE` | iPhone 단축어 웹훅 서버(포트 + 설치별 비밀 토큰 + 복사용 URL + 5단계 한국어 안내, 시작 실패 사유 표시), 영상 일시정지 / 진동·팝업 / 미리 알림(1~2정거장 또는 N분 전), `[하차 알림 + 영상 정지 테스트]`, GPS 상태(GPS 없는 기기에서는 잠금), 자동/라이트/다크 테마, Liquid Glass 투명도 슬라이더 2개(독·카드 0~100%), 런처 아이콘 5종, 앱 내 업데이트(GitHub `WaraGe/NextStop`, SHA-256 검증). |

## 디자인 규칙

- **순수 무채색 단색 배경만**: 라이트 `#F5F6F8`, 다크 `#0E1014`. 그라데이션·앰비언트 오브·색조 배경 없음.
- **Liquid Glass 프레임**: PadFont/PadCTS와 같은 플로팅 하단 독, `dock_glass_pct`·`card_glass_pct` 슬라이더(0% 불투명 → 100% 맑은 유리), 그림자는 유리 바깥에만.
- **다이얼로그는 항상 불투명**(`GlassOpacity.DIALOG_PERCENT = 0`) — 두 슬라이더와 무관.
- 슬라이더는 플랫폼 `SeekBar`(스크롤 컨테이너 안에서 세로 스와이프를 양보하고 터치 슬롭 뒤에만 드래그) + 8 dp 얇은 트랙(`GlassSliderTrack`).
- 명확한 섹션 머리글, 카드당 하나의 책임, 터치 대상 44~48 dp 이상, 좁은 창에서 버튼 세로 배치, 아이콘 선택 타일은 같은 크기 그리드 + 체크 배지.

## 권한 (최소)

`INTERNET`, `ACCESS_NETWORK_STATE`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`,
`POST_NOTIFICATIONS`, `VIBRATE`, 선택 `ACCESS_FINE_LOCATION`(GPS를 켤 때만 요청),
`REQUEST_INSTALL_PACKAGES`(앱 내 업데이트의 시스템 설치 화면용).

`ACCESS_BACKGROUND_LOCATION`·`SYSTEM_ALERT_WINDOW`·저장소 권한 없음. 루트·Xposed·Zygisk 없음.

## 빌드

필요: JDK 17, Android SDK platform 35 + build-tools 35.0.0(`aapt2`, `d8`, `zipalign`, `apksigner`). Gradle 없음.

```bash
./build.sh                 # → nextstop-unsigned.apk (ANDROID_HOME 또는 /workspace/.cache/toolchain/sdk 사용)
sh tests/run-tests.sh      # 데스크톱 JVM 단위 테스트 (633 체크)
```

서명(APK Signature Scheme v3 전용, minSdk 28):

```bash
set -a; . /workspace/nextstop-keystore/keystore.env; set +a
apksigner sign --ks "$NEXTSTOP_KEYSTORE" --ks-type JKS --ks-key-alias "$NEXTSTOP_KEY_ALIAS" \
  --ks-pass env:NEXTSTOP_STORE_PASS --key-pass env:NEXTSTOP_KEY_PASS \
  --v1-signing-enabled false --v2-signing-enabled false --v3-signing-enabled true \
  --min-sdk-version 28 --out NextStop-0.0.2.apk nextstop-unsigned.apk
```

릴리스 keystore는 저장소 밖 `/workspace/nextstop-keystore/`에 있습니다(`*.jks`·`keystore.env` 커밋 금지).
인증서 SHA-256: `1388fdf8eb952390812d4a30ff7d79f1005c4764c6921c3809973ec0f6b38219`.

## 프로젝트 구조

```
AndroidManifest.xml        package dev.warage.nextstop · 5 <activity-alias> 런처 아이콘
build.sh                   aapt2 + javac + d8 + zipalign
src/dev/warage/nextstop/
  MainActivity.java        3탭 Liquid Glass UI (빠른 시작 · 반대 방향 · 도착 예정 시각)
  NextStopService.java     포그라운드 서비스: TriggerServer + RideCountdown + GPS 상태 (원자적 서버 재시작)
  AlightRunner.java        영상 일시정지 + 진동 + 알림 + 앱 내 이벤트 (정지 키 사후 확인)
  AndroidMediaOutput.java  KEYCODE_MEDIA_PAUSE + 임시 오디오 포커스 폴백 + isMusicActive
  MetroData.java           부산/양산 도시철도 노선·역 (tools/gen_metro.py 생성)
  BusData.java             부산/양산/시외 대표 버스 노선
  BusRoute/RouteCodec/RouteStore.java  모델(반대 방향 사본), 퍼센트 인코딩, 손상 복구 CRUD 저장
  RideBook.java            최근 탑승 · ★즐겨찾기 · 추천 프리셋 (v0.0.2)
  ClockText.java           도착 예정 시각 HH:MM (v0.0.2)
  RideCountdown.java       카운트다운 상태 기계 (미리 알림 / 하차 / 정지 / 취소)
  TriggerServer/UrlBuilder.java  로컬 HTTP 웹훅 + URL 이스케이프 (연결별 스레드, 비차단 stopAsync)
  MediaPause/GpsSupport/RideCountdown/AlightSettings/Palette.java  순수 Java 코어 (단위 테스트)
  GlassOpacity/LiquidGlassDrawable/GlassDock/GlassSliderTrack/Views/...  공용 Liquid Glass 프레임
  AppUpdater/UpdateCenter/UpdatePopup/UpdateProvider.java  앱 내 업데이트 (GitHub Releases + SHA-256)
  IconChoice/LauncherIcons.java  런처 아이콘 5종
res/                       values(-night) colors/styles, 벡터 아이콘, 5종 mipmap 아이콘
tests/                     NextStopTest.java + run-tests.sh
tools/                     make_icons.py (5종 아이콘), gen_metro.py + data/stations.json
docs/SOURCES.md            데이터 출처·확인 날짜·알려진 한계
docs/BENCHMARK.md          하차 알림 앱 벤치마크와 반영한 개선 (v0.0.2)
docs/releases/             버전별 릴리스 노트
```

## 데이터와 정직함

지하철 역 목록은 각 노선의 한국어 위키백과 역 목록 표에서 가져왔고, 양산선·2호선 양산중앙 개통 상태
(2026-12-31)는 2026-12-11~24일 보도된 부산교통공사·부산시 발표를 따랐습니다. 버스·시외버스 예시는
2026-12-26 공개 자료로 확인했으며 출처는 [docs/SOURCES.md](docs/SOURCES.md)에 있습니다. 시간표와 요금은
바뀔 수 있으니 탑승 전 운영기관의 공식 안내를 확인하세요.

v0.0.2에서 실기기로 확인하지 못한 것: OPPO Pad Mini(OPD2515) 또는 다른 기기에서의 설치·실행, 실제 iPhone
단축어 자동화가 서버를 호출하는지, 공공데이터포털 실시간 도착 API(키 보관 훅만 제공), 슬라이더 터치·반대 방향
버튼·도착 예정 시각의 실기기 화면 확인(정적·JVM 테스트만 수행), 정지 키를 무시하는 앱에서의 오디오 포커스
폴백(플랫폼 동작으로 설계·단위 테스트만 확인).

## 라이선스

GPL-3.0-only. `LICENSE`와 `THIRD_PARTY_NOTICES.md`를 보세요.
