# NextStop

**한국어** | [English](README.en.md) | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [ไทย](README.th.md)

**부산·양산 하차 알림 & 영상 일시정지** — pure-Java Android app (minSdk 28 / targetSdk 35).
[최신 배포 APK](https://github.com/WaraGe/NextStop/releases/latest) · [변경 이력](CHANGELOG.md) · [v0.0.5 릴리스 노트](docs/releases/v0.0.5.md) · [벤치마크](docs/BENCHMARK.md)

NextStop은 내릴 곳을 놓치지 않게 도와주는 앱입니다. 부산·양산 도시철도 역이나 버스 정류장을 고르고 카운트다운을
시작하면, 도착 시점에 **재생 중인 영상을 일시정지하고 진동과 알림 팝업**으로 알려 줍니다. GPS가 없는 태블릿
(OPPO Pad Mini OPD2515)에서는 **iPhone 단축어 위치 자동화**가 NextStop의 로컬 웹훅을 부를 수 있습니다.

현재 버전: **v0.0.5** (`versionCode 5`).

> **v0.0.5 — 카운트다운 ±1분/±2분 미세 조정 · 웹훅 연결 테스트 강화 · 심층 감사 수정**
> - **카운트다운 미세 조정**: 진행 중 **하차 카운트다운** 카드에 **[−2분] [−1분] [+1분] [+2분]** 버튼 — 출발이 지연되면 연장, 일찍 오면 단축합니다. 남은 시간·도착 예정 시각(HH:MM)·남은 정거장 수·진행 막대가 바로 바뀌고 일시정지 중에도 조정할 수 있습니다(누적 ±60분, 서비스 호출당 ±30분, 남은 시간은 0 아래로 가지 않음).
> - **웹훅 연결 테스트**: 연동·설정 → TRIGGER의 주소 행마다 **[테스트]** 버튼, 안내 카드의 **[모든 주소 연결 테스트]** — 각 주소:포트로 `/ping`을 실제로 보내 `200 OK`를 확인하고 성공한 주소를 알려 줍니다. 버튼 핸들러(메인 스레드)에서 소켓을 열어 Android `NetworkOnMainThreadException`이 -1로 삼켜져 **실기기에서 항상 "응답 없음"으로 보이던 결함**도 작업 스레드 확인으로 고쳤습니다.
> - **심층 감사 수정(재현 + 회귀 테스트)**: `NextStopService` 도착 직후 `stopSelf()`가 새 출발까지 끄지 않도록 `stopSelf(lastStartId)`; `TriggerServer` 손상 `Content-Length` 400 · 잘린 본문 400 · 느린 헤더 408 · 재시작 뒤 옛 accept 스레드 잔존 제거 · 토큰 헤더 대소문자/탭 · 이모지 라벨 60코드 포인트 안전 자르기; `UrlBuilder` IPv6 대괄호/영역 ID; `AlightSettings.parsePort` ASCII 숫자만; `RideBook` 별칭 앞 공백·짝 없는 서로게이트 정리, 손상 별칭 백업(`rides_v1_alias_backup`), 수정한 별칭 최신 순 갱신; `RouteStore` 최대 100개; `AppUpdater` 초안(draft) 릴리스 거부 · `Cache-Control: no-cache` · 이모지 경계 요약.
> - **README 6개 언어**(한국어 우선 · English · 简体中文 · 繁體中文 · 日本語 · ไทย). 서명키·권한은 v0.0.1과 동일(8개).

## 탭 구성

| 탭 | 섹션 | 하는 일 |
| --- | --- | --- |
| **지하철** | `RIDE` · `LINE` · `STATION` | **빠른 시작**(최근 탑승·★즐겨찾기·추천 프리셋, 1탭 시작·↔ 반대·**✎ 별칭**), 진행 중 카운트다운(남은 시간·정거장 수·**도착 예정 HH:MM**·**±1분/±2분 미세 조정**·일시정지/재개/취소), 7개 노선 166개 역: 부산 도시철도 1~4호선, 동해선(부전–태화강), 부산–김해 경전철, 양산선(노포–북정, **2026-12-31 개통 예정**, 2호선 양산중앙 연장도 개통 예정 표시). 승차역 → 하차역 선택, [↔ 출발·도착 바꾸기], 노선별 표정 속도·**환승역 안내**, 전체 노선 역 검색. |
| **버스** | `MY ROUTES` · `CURATED` · `REALTIME API` | 내 노선(추가/수정/삭제, 저장, 중복 방지), 대표 노선 15개 + 필터 칩 **전체 / 부산 / 양산 / 시외** + **노선 번호·정류장 검색**(2026-12-26 확인, 노포 → 통도사신평/석계 시외버스, 노포↔양산시내 직통 시외버스 없음 안내 포함), 왕복 시내버스 10개만 **[↔ 반대]**로 반대 방향 출발, 공공데이터포털 API 키 보관 훅(실시간 조회는 아직 미연동). |
| **연동·설정** | `TRIGGER` · `ALERT` · `GPS` · `THEME` · `GLASS` · `ICON` · `UPDATE` | iPhone 단축어 웹훅 서버(포트 + 설치별 비밀 토큰 + 복사용 URL + 주소별/전체 **[연결 테스트]** + 5단계 한국어 안내, 시작 실패 사유 표시), 영상 일시정지 / 진동·팝업 / **도착 진동 패턴**(기본·강하게·길게·짧게) / **알림 소리** / 미리 알림(1~2정거장 또는 N분 전), `[하차 알림 + 영상 정지 테스트]`, GPS 상태(GPS 없는 기기에서는 잠금), 자동/라이트/다크 테마, Liquid Glass 투명도 슬라이더 2개(독·카드 0~100%), 런처 아이콘 5종, 앱 내 업데이트(GitHub `WaraGe/NextStop`, SHA-256 검증). |

## 디자인 규칙

- **순수 무채색 단색 배경만**: 라이트 `#F5F6F8`, 다크 `#0E1014`. 그라데이션·앰비언트 오브·색조 배경 없음.
- **Liquid Glass 프레임**: PadFont/PadCTS와 같은 플로팅 하단 독, `dock_glass_pct`·`card_glass_pct` 슬라이더(0% 불투명 → 100% 맑은 유리), 그림자는 유리 바깥에만.
- **다이얼로그는 항상 불투명**(`GlassOpacity.DIALOG_PERCENT = 0`) — 두 슬라이더와 무관.
- 슬라이더는 플랫폼 `SeekBar`(스크롤 컨테이너 안에서 세로 스와이프를 양보하고 터치 슬롭 뒤에만 드래그) + 8 dp 얇은 트랙(`GlassSliderTrack`).
- 명확한 섹션 머리글, 카드당 하나의 책임, 터치 대상 44~48 dp 이상, 좁은 창에서 버튼 세로 배치, 아이콘 선택 타일은 같은 크기 그리드 + 체크 배지, 라이트/다크 텍스트 대비 WCAG AA(4.5:1) 이상.

## 권한 (최소)

`INTERNET`, `ACCESS_NETWORK_STATE`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`,
`POST_NOTIFICATIONS`, `VIBRATE`, 선택 `ACCESS_FINE_LOCATION`(GPS를 켤 때만 요청),
`REQUEST_INSTALL_PACKAGES`(앱 내 업데이트의 시스템 설치 화면용).

`ACCESS_BACKGROUND_LOCATION`·`SYSTEM_ALERT_WINDOW`·저장소 권한 없음. 루트·Xposed·Zygisk 없음.

## 빌드

필요: JDK 17, Android SDK platform 35 + build-tools 35.0.0(`aapt2`, `d8`, `zipalign`, `apksigner`). Gradle 없음.

```bash
./build.sh                 # → nextstop-unsigned.apk (ANDROID_HOME 또는 /workspace/.cache/toolchain/sdk 사용)
sh tests/run-tests.sh      # 데스크톱 JVM 단위 테스트 (1155 체크)
```

서명(APK Signature Scheme v3 전용, minSdk 28):

```bash
set -a; . /workspace/nextstop-keystore/keystore.env; set +a
apksigner sign --ks "$NEXTSTOP_KEYSTORE" --ks-type JKS --ks-key-alias "$NEXTSTOP_KEY_ALIAS" \
  --ks-pass env:NEXTSTOP_STORE_PASS --key-pass env:NEXTSTOP_KEY_PASS \
  --v1-signing-enabled false --v2-signing-enabled false --v3-signing-enabled true \
  --min-sdk-version 28 --out NextStop-0.0.5.apk nextstop-unsigned.apk
```

릴리스 keystore는 저장소 밖 `/workspace/nextstop-keystore/`에 있습니다(`*.jks`·`keystore.env` 커밋 금지).
인증서 SHA-256: `1388fdf8eb952390812d4a30ff7d79f1005c4764c6921c3809973ec0f6b38219`.

## 프로젝트 구조

```
AndroidManifest.xml        package dev.warage.nextstop · 5 <activity-alias> 런처 아이콘
build.sh                   aapt2 + javac + d8 + zipalign
src/dev/warage/nextstop/
  MainActivity.java        3탭 Liquid Glass UI (빠른 시작 · 반대 방향 · 도착 예정 · 버스 검색 · 알림 소리)
  NextStopService.java     포그라운드 서비스: TriggerServer + RideCountdown + GPS 상태 (단조 시계 elapsedRealtime)
  AlightRunner.java        영상 일시정지 + 진동(패턴 선택) + 알림 + 앱 내 이벤트 (소리/무음 채널)
  AndroidMediaOutput.java  KEYCODE_MEDIA_PAUSE + 임시 오디오 포커스 폴백 + isMusicActive
  MetroData.java           부산/양산 도시철도 노선·역·노선별 속도·환승 안내 (tools/gen_metro.py 생성)
  BusData.java             부산/양산/시외 대표 버스 노선 + 검색 (v0.0.3)
  BusRoute/RouteCodec/RouteStore.java  모델(반대 방향 사본), 퍼센트 인코딩, 손상 복구 CRUD 저장
  RideBook.java            최근 탑승 · ★즐겨찾기 · 추천 프리셋 · 구간 별칭 (v0.0.2, 보강 v0.0.3/v0.0.4/v0.0.5)
  VibrationChoice.java     도착 진동 패턴 4종(기본·강하게·길게·짧게) — 순수 Java (v0.0.4)
  ClockText.java           도착 예정 시각 HH:MM (v0.0.2)
  RideCountdown.java       카운트다운 상태 기계 (미리 알림 / 하차 / 정지 / 취소, 정지 중 이벤트 없음, ±min adjust v0.0.5)
  TriggerServer/UrlBuilder.java  로컬 HTTP 웹훅 + URL 이스케이프 (16 연결 상한 503, MessageDigest.isEqual)
  MediaPause/GpsSupport/RideCountdown/AlightSettings/Palette.java  순수 Java 코어 (단위 테스트)
  GlassOpacity/LiquidGlassDrawable/GlassDock/GlassSliderTrack/Views/...  공용 Liquid Glass 프레임
  AppUpdater/UpdateCenter/UpdatePopup/UpdateProvider.java  앱 내 업데이트 (GitHub Releases + SHA-256)
  IconChoice/LauncherIcons.java  런처 아이콘 5종
res/                       values(-night) colors/styles, 벡터 아이콘, 5종 mipmap 아이콘
tests/                     NextStopTest.java + run-tests.sh
tools/                     make_icons.py (5종 아이콘), gen_metro.py + data/stations.json
docs/SOURCES.md            데이터 출처·확인 날짜·알려진 한계
docs/BENCHMARK.md          하차 알림 앱 벤치마크와 반영한 개선 (v0.0.5)
docs/releases/             버전별 릴리스 노트
```

## 데이터와 정직함

지하철 역 목록은 각 노선의 한국어 위키백과 역 목록 표에서 가져왔고, 양산선·2호선 양산중앙 개통 상태
(2026-12-31)는 2026-12-11~24일 보도된 부산교통공사·부산시 발표를 따랐습니다. 노선별 예상 소요 시간은
공개된 전 구간 소요 시간을 노선 평균 속도로 환산한 근사치(1호선 0.52 · 2호선 0.51 · 3호선 0.50 · 4호선 0.52 ·
동해선 0.84 · 김해경전철 0.60 · 양산선 0.50 km/분)이며 환승·대기 시간은 포함하지 않습니다. 환승역 안내는
역 표의 접속 노선을 대칭 확인한 것이고, 양산선 노포·양산중앙의 개찰구 통과 없는 환승은 부산교통공사 보도
근거입니다. 버스·시외버스 예시는 2026-12-26 공개 자료로 확인했으며 출처는 [docs/SOURCES.md](docs/SOURCES.md)에
있습니다. 시간표와 요금은 바뀔 수 있으니 탑승 전 운영기관의 공식 안내를 확인하세요.

v0.0.5에서 실기기로 확인하지 못한 것: OPPO Pad Mini(OPD2515)나 다른 기기에서의 설치·실행, **±1분/±2분 버튼 탭 → 카운트다운·도착 예정 시각·진동·알림**, 실제 Android에서 **작업 스레드 `/ping` 연결 테스트가 200 OK를 받아 토스트를 띄우는지**(메인 스레드 네트워크 예외 수정 경로), 실제 iPhone 단축어 자동화가 서버를 호출하는지와 같은 Wi-Fi/핫스팟에서 LAN 주소별 [테스트]가 성공하는지, 360dp 좁은 화면·큰 글꼴·다크/라이트에서의 ± 버튼 가로 스크롤 행·별칭 다이얼로그·진동 패턴 선택 칸(정적 폭 계산·소스 계약 테스트만), 실제 영상 앱에서의 미디어 일시정지·알림 소리/무음 채널·진동 패턴 체감, 공공데이터포털 실시간 도착 API(키 보관 훅만 제공).

## 라이선스

GPL-3.0-only. `LICENSE`와 `THIRD_PARTY_NOTICES.md`를 보세요.
