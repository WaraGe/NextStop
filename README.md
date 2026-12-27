# NextStop

**한국어** | [English](README.en.md) | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [ไทย](README.th.md)

**부산·양산 하차 알림 & 영상 일시정지** — pure-Java Android app (minSdk 28 / targetSdk 35).
[최신 배포 APK](https://github.com/WaraGe/NextStop/releases/latest) · [변경 이력](CHANGELOG.md) · [v0.1.16 릴리스 노트](docs/releases/v0.1.16.md) · [v0.1.15 릴리스 노트](docs/releases/v0.1.15.md) · [v0.1.14 릴리스 노트](docs/releases/v0.1.14.md) · [v0.1.13 릴리스 노트](docs/releases/v0.1.13.md) · [v0.1.12 릴리스 노트](docs/releases/v0.1.12.md) · [v0.1.11 릴리스 노트](docs/releases/v0.1.11.md) · [v0.1.10 릴리스 노트](docs/releases/v0.1.10.md) · [v0.1.9 릴리스 노트](docs/releases/v0.1.9.md) · [v0.1.8 릴리스 노트](docs/releases/v0.1.8.md) · [v0.1.7 릴리스 노트](docs/releases/v0.1.7.md) · [v0.1.6 릴리스 노트](docs/releases/v0.1.6.md) · [v0.1.5 릴리스 노트](docs/releases/v0.1.5.md) · [v0.1.4 릴리스 노트](docs/releases/v0.1.4.md) · [v0.1.3 릴리스 노트](docs/releases/v0.1.3.md) · [v0.1.2 릴리스 노트](docs/releases/v0.1.2.md) · [v0.1.1 릴리스 노트](docs/releases/v0.1.1.md) · [v0.1.0 릴리스 노트](docs/releases/v0.1.0.md) · [v0.0.9 릴리스 노트](docs/releases/v0.0.9.md) · [v0.0.8](docs/releases/v0.0.8.md) · [v0.0.7](docs/releases/v0.0.7.md) · [v0.0.6](docs/releases/v0.0.6.md) · [벤치마크](docs/BENCHMARK.md)

NextStop은 내릴 곳을 놓치지 않게 도와주는 앱입니다. 부산·양산 도시철도 역이나 버스 정류장을 고르고 카운트다운을
시작하면, 도착 시점에 **재생 중인 영상을 일시정지하고 진동과 알림 팝업**으로 알려 줍니다. GPS가 없는 태블릿
(OPPO Pad Mini OPD2515)에서는 **iPhone 단축어 위치 자동화**가 NextStop의 로컬 웹훅을 부를 수 있습니다.

현재 버전: **v0.1.16** (`versionCode 26`).

> **v0.1.16 — 실측 신뢰도 배지·편차 요약 · 도착 시각 상세 공유 · 환승역 알림 · 교차 감사: 실측 평균에 편차(최소~최대 범위)·표본 수·신뢰도 배지(`RideAverage`: 참고용·보통·높음) · [도착 시각 복사]에 노선명·예정 도착·미리 알림 시각(`ArrivalShare`) · 거치는 환승역 1정거장 전 알림(`TransferAlert`) · `DiagnosticLog` 구분자 개행 침범 수정·`CAMEL_SECRET_PAIR`, `AppUpdater` 빈 정규화 버전 거부(`isVersionToken`)**
> - **실측 신뢰도 배지 (`RideAverage`)**: 탑승 중 카드 한 줄이 `최근 3회 실측 평균 약 20분(18~23분) · 신뢰도 보통 — 누르면 지금 예상 시간을 평균에 맞춥니다.`로 바뀌고, 최근 하차 기록 카드에 `표본 3회 · 평균 약 20분 · 범위 18~23분 · 신뢰도 보통` 요약과 기록별 `평소보다 3분 김` 비교 배지를 한 줄로 붙입니다. 표본 1회 이하는 표시하지 않습니다.
> - **도착 시각 상세 공유 (`ArrivalShare`)**: `NextStop · 1호선 · 서면 → 노포 · 도착 예정 19:42 · 미리 알림 19:39 (3정거장 전) · 약 19분 남음` — 노선명·예정 도착·미리 알림 시각을 선택적으로 담고 빈 조각·줄바꿈 없이 한 줄로 정리합니다.
> - **환승역 알림 (`TransferAlert`, 자체 벤치마크)**: 구간 안 환승역(서면→노포의 부전·연산·교대·동래)을 칩으로 골라 1정거장 전에 짧은 진동 + 알림 한 번. 새 권한·다이얼로그 없음.
> - **교차 감사**: `DiagnosticLog`의 `Bearer`/`Basic`·셸 명령 `\s+` 개행 침범 → 공백·탭만, lowerCamelCase 비밀 키(`accessToken=`·`clientSecret=`·`sessionId=`) `CAMEL_SECRET_PAIR` 가림; `AppUpdater` `isVersionToken`으로 `v`·`vv`·`v-`·`v.` 거부와 `apkFileName("v")` 빈 값; 400자리 정수·`1e999`·엄격 쉼표·비문자열/비불리언 필드 회귀 고정; v0.1.15 버그 2건(`remainingText` 600분 상한, 평균 0 이하 라벨) 수정.
> - **검증**: `sh tests/run-tests.sh` (**4008 체크**), `zipalign -c 4`, `apksigner verify`(v3-only 기존 키), `aapt dump badging`(versionCode 26, 권한 8개). APK `NextStop-0.1.16.apk` (601,243 bytes · SHA-256 `f03ee001…b76c829`).
> **v0.1.15 — 실측 평균 제안 · 보정 칩 · 도착 시각 복사 · 교차 감사: 같은 구간 최근 하차 기록 2회 이상이면 실측 평균 소요시간 제안 칩(`RideAverage`: `평균 약 19분 적용`) · 보정 칩을 `−1분 · +1분 · +5분`으로 다듬음 · 도착 시각 복사 공유 한 줄(`ArrivalShare`) · 교차 보안/파서 감사(`DiagnosticLog` 따옴표·접두사 비밀 키·`Cookie:` 헤더 줄 끝 가림, `AppUpdater` `parseDocument` 뒤따르는 쓰레기 문자·비문자열 필드·Infinity 숫자 거부, `BackupCodec` `strictObjectStructure` 회귀 고정)**
> - **실측 평균 제안 (`RideAverage`)**: 탑승 중 COUNTDOWN 카드에서 진행 중 구간과 최근 하차 기록을 비교해 같은 노선·승차역·하차역(같은 방향) 소요 시간 기록이 2회 이상이면 `평균 약 19분 적용` 칩으로 제안합니다. 누르면 지금 예상 시간을 실측 평균에 맞추고(한 번에 ±30분), 이미 같으면 `평균 약 19분 반영됨`으로 표시합니다.
> - **보정 칩 (`−1분 · +1분 · +5분`)**: 기존 `±1분·±2분` 4개 칩을 `−1분 · +1분 · +5분` 3개로 다듬어 5분 지연을 한 번에 반영하고 360dp 한 줄에 넣었습니다.
> - **도착 시각 복사 (`ArrivalShare`)**: 카카오지하철·지하철종결자의 "도착시간 공유"에서 착안한 한 줄 클립보드 복사 — `NextStop · 서면 → 노포 · 도착 예정 19:42 · 약 19분 남음`(일시정지 중에는 `일시정지 중`). 새 권한·새 다이얼로그 없음.
> - **교차 감사**: `DiagnosticLog`가 따옴표로 닫힌 JSON 비밀 키-값(`"password":"…"`)·접두사 비밀 키(`access_token=`, `client_secret=`)·`Cookie:`/`Set-Cookie:` 헤더 줄 끝까지 가리고 OpenPGP 개인키 블록을 가리는 것을 재확인, `AppUpdater.parseReleaseJson`이 뒤따르는 쓰레기 문자(`{…} x`)·비문자열 필드·`1e999` Infinity를 거부(SemVer `beta.2 < beta.10` 확인), `BackupCodec` 공식 객체 JSON 문법(`strictObjectStructure`: 쉼표 누락·뒤 쉼표 거부) 회귀 고정.
> - **검증**: `sh tests/run-tests.sh` (**3915 체크**), `zipalign -c 4`, `apksigner verify`(v3-only 기존 키), `aapt dump badging`(versionCode 25, 권한 8개). APK `NextStop-0.1.15.apk` (597,147 bytes · SHA-256 `2610fcc3…41b0c7e`).

> **v0.1.14 — 원탭 출퇴근·최근 하차 기록·배터리 점검: 출퇴근/귀가 원탭 바로가기(`CommuteShortcuts`) · 최근 하차 알림 기록(`HistoryText`: 노선명·완료 시각·소요 시간, 최대 10건, 접이식 카드·삭제/초기화, 백업 JSON 포함) · 배터리 최적화/백그라운드 제한 점검 카드(`BatteryGuide`, 새 권한 없이 상태 확인·허용 화면 열기) · 감사 수정(`QuickFilter` 유니코드 공백 검색, `AppUpdater` 버전 비교 `leadingDigits`, JSON 숫자 RFC 8259 `bad_json`, `SettingsGroups.updateSubtitle`)**
> - **원탭 출퇴근(`CommuteShortcuts`)**: 지하철 탭 맨 위 한 줄에 자주 쓰는 구간 최대 2개 — `출근`·`퇴근`·`귀가` 별칭 우선 → ★즐겨찾기 → 최근 순, 한 번 누르면 바로 카운트다운. 기록이 없으면 그리지 않고 360dp에서는 가로 스크롤.
> - **최근 하차 기록(`HistoryText`)**: 하차 알림이 울리면 `NextStopService`가 화면 꺼짐과 무관하게 노선명·완료 시각·소요 시간을 최근 10건까지 로컬 저장(자정 넘김은 `어제 23:58`/`오늘 00:03`). 접힌 카드는 최신 1건 요약, 펼치면 건별 [삭제]·[기록 전체 지우기] 확인. 백업 JSON `"history"`로 내보내기/복원(이전 백업과 하위 호환).
> - **배터리 점검(`BatteryGuide`)**: 설정 › 하차 알림 동작 안에서 `isIgnoringBatteryOptimizations`·`isPowerSaveMode`·`isBackgroundRestricted`를 새 권한 없이 읽어 배지·콜아웃·상태 줄로 안내하고 [배터리 최적화 설정 열기](권한 없는 목록 화면 → 실패 시 앱 정보 → 토스트)로 이동.
> - **감사 수정**: `QuickFilter`가 전각 공백(U+3000)을 공백으로 보지 않아 검색이 실패하던 것, `AppUpdater` 버전 비교가 아랍어·전각 숫자를 받아들이고 int 초과 숫자를 0으로 꺾던 것(`leadingDigits`), JSON 파서가 `01`·`1.`·`.5`를 통과시키던 것(RFC 8259 → `bad_json`), 오래된 최신 버전에 "새 버전"을 붙이던 `SettingsGroups.updateSubtitle`.
> - **검증**: `sh tests/run-tests.sh` (**3807 체크**), `zipalign -c 4`, `apksigner verify`(v3-only 기존 키), `aapt dump badging`(versionCode 24, 권한 8개). APK `NextStop-0.1.14.apk` (593,051 bytes · SHA-256 `556b45d4…d442ea0`).

> **v0.1.13 — 파서 보안·개인키 마스킹·UI 마감: `AppUpdater` JSON 날것 제어 문자 거부 · `DiagnosticLog` PEM 개인키 블록 가림(`PRIVATE_KEY_BLOCK`) · `UpdateProgress.percent` 오버플로 수정 · `UpdateProvider` 보이지 않는 열 이름(`isBlankColumn`) · 태블릿 세로 버튼 알약(`UiScale.verticalButtonWidthSpec`) · 열려 있는 팝업 글꼴 실시간 재계산(`refitActiveDialogText`) · 시계 1.2배 상한 · `GlassDock` null-safe 접근성**
> - **파서·보안**: `AppUpdater` `JsonParser.string()`이 RFC 8259대로 문자열 안의 날것 제어 문자(U+0000..U+001F)를 거절(`control char in string`)합니다. `DiagnosticLog.redactSensitive`가 PEM 개인키 블록(RSA·EC·OPENSSH·ENCRYPTED·PGP, 잘린 블록은 끝까지)을 가장 먼저 `[redacted]`로 가리고, `text()`의 80단위 절단이 이모지 쌍을 반으로 자르지 않습니다. `UpdateProgress.percent`는 아주 큰 바이트 수에서 `done * 100` 오버플로로 0%를 돌려주던 것을 고쳤고, `sanitizeProjection`은 NBSP·전각 공백·BOM·너비 0 문자만 있는 열 이름도 버립니다(`isBlankColumn`). `summarizeBody`는 짝 없는 서로게이트를 버리고 `**`·백틱만 벗기며 역/노선 이름의 `_`·`-`는 그대로 둡니다.
> - **UI 마감**: 태블릿의 세로 카드·팝업 버튼은 `UiScale.verticalButtonWidthSpec`으로 컴팩트 알약(`WRAP_CONTENT`), 폰은 전체 폭을 유지합니다. 팝업이 열린 채 시스템 글꼴 크기·밀도를 바꾸면 `onConfigurationChanged`가 `refitActiveDialogText()`로 팝업 글자를 1.25배 상한으로 다시 계산하고, 카운트다운 시계도 1.2배 상한(32→38.4sp)입니다. `GlassDock`의 `AccessibilityManager` 조회는 null-safe입니다.
> - **검증**: `sh tests/run-tests.sh` (**3616 체크**), `zipalign -c 4`, `apksigner verify`(v3-only 기존 키), `aapt dump badging`(versionCode 23, 권한 8개). APK `NextStop-0.1.13.apk` (584,859 bytes · SHA-256 `b1be568e…32e94f0`).

> **v0.1.12 — 버튼·팝업 글자 크기 전수 감사(`UiScale`) · 팝업 제목 17sp·본문 14sp·버튼 14sp/40dp·여백 20dp · 버튼 50→40dp·필 44→36dp·칩 44→36dp · 글꼴 배율 1.25/1.2배 상한 · 가로 액션 줄 420dp 상한(`CappedRow`)**
> - **신고**: "버튼이 너무 크거나 업데이트 팝업 내 글자가 너무 커서 글씨가 안 보인다" → 360×640dp 폰 · 960×540dp · 800×480dp 가로 태블릿 × 글꼴 배율 1.0~2.0배 × 밀도 1.0~3.0 전수 계산으로 확인·수정했습니다.
> - **화면 크기 모델 `UiScale`(순수 Java)**: 페이지 22/18/16/14/12/11sp · 팝업 제목 **17** · 본문 **14** · 버튼 **14** · 오류 13sp · 버튼 **40dp** · 보조 필 **36dp** · 칩 **36dp** · 입력칸 44dp · 최소 폭 48dp · 간격 8dp · 팝업 여백 **20dp**(안쪽 폭 272→288dp) · 가로 액션 줄 최대 **420dp**(`CappedRow`, 태블릿에서 버튼이 카드 폭 전체로 늘어나지 않음). 시스템 글꼴 배율은 팝업 1.25배 · 버튼 1.2배까지만 반영(`Views.cappedText`·`sizeDialogText`, `COMPLEX_UNIT_PX`).
> - **업데이트 팝업**: 요약을 `UiScale.popupSummaryLimit`(화면 폭·높이·글꼴 배율)만큼만(폰 ≈ 320자 · 1.25배 192자 · 태블릿 480자 상한, 고정 700자 제거), 진행 줄 1.2배 상한. 360×640dp@1.0에서 고정 177dp·스크롤 367dp, 960×540dp@1.0에서 고정 129dp·스크롤 330dp, 800×480dp@1.0에서 스크롤 279dp.
> - **감사 수정**: 설정 6묶음 머리줄 제목 14sp 두 줄 줄바꿈(360dp에서 "화면 · 테마 · 글래스 · 아이콘" 말줄임 제거)·요약 11sp·52dp, `AppUpdater.summarizeBody`가 표 구분선(`|---|---|`)·가로줄(`---`)을 건너뛰고 `| a | b |`를 `a · b`로 접음, `UpdateProgress.format`이 전체 초과 값을 전체로 클램프.
> - **검증**: `sh tests/run-tests.sh` (**3550 체크**), `zipalign -c 4`, `apksigner verify`(v3-only 기존 키), `aapt dump badging`(versionCode 22, 권한 8개). APK `NextStop-0.1.12.apk` (584,859 bytes · SHA-256 `bc669027…ab7d2b6`).

> **v0.1.11 — 설정 6묶음 접이식 개편(`SettingsGroups`) · 하단 독 자동 숨김·애니메이션 속도(`DockMotion`) · 토큰 가림(`SecretMask`) · 진단 로그(`DiagnosticLog`) · 업데이트 진행률·`.part` 검증(`UpdateProgress`·`downloadVerified`) · 엄격한 백업 검증(`validateForApply`)**
> - **설정 개편**: `연동 · 설정` 탭을 6개 접이식 묶음(단축어 트리거·하차 알림·GPS·화면·하단 독·업데이트)으로 나눠 처음에는 모두 접힌 한 화면으로 보이고 한 번에 하나만 펼칩니다. 오른쪽 한 줄 요약이 실제 값(실행 중 · 8765 / 소리 + 진동 · 1정거장 전 / 다크 · 카드 40% / 자동 숨김 켬 · 1.0× / v0.1.11 · 최신)을 보여 주며 회전·테마 전환에도 펼침 상태를 유지합니다(기능 손실 없음).
> - **맞춤 편의·보안**: 하단 독 자동 숨김 ON/OFF와 애니메이션 속도 0.5×~2.0×(`DockMotion`, 탭 선택 표시 이동 포함), 웹훅 토큰·트리거 URL 기본 가림 + [토큰 보기/숨기기] + 전체 값 안전 복사(`SecretMask`), 토큰 새로 만들기 확인 창, 토큰·URL·경로를 가린 진단 로그 내보내기(`DiagnosticLog`), 업데이트 진행률(`XX% · X.X / Y.Y MB`, 크기 모르면 미정 막대) + `.part` 크기·SHA-256·APK 온전함 검사 뒤 원자적 교체 + [다시 시도](`UpdateProgress`·`AppUpdater.downloadVerified`), schema·타입·범위 검증과 실패 항목 이름(`routes[0].boardingStop`)·제로 부분 반영(`BackupCodec.validateForApply`).
> - **전수 감사 수정**: 업데이트 중 테마 잠금 표시, N분 전 선택 상태, 미디어 일시정지 토글 재렌더, 같은 포트 재저장 시 불필요한 서버 재시작 제거, 빠른 시작 범위가 비면 전체로 복귀(`QuickFilter.reconcileScope`), 저장 노선 삭제 확인 창.
> - **검증**: `sh tests/run-tests.sh` (**3403 체크**), `zipalign -c 4`, `apksigner verify`(v3-only 기존 키), `aapt dump badging`(versionCode 21, 권한 8개). APK `NextStop-0.1.11.apk` (580,763 bytes · SHA-256 `560e76cc…fcdeea`).

> **v0.1.10 — 가로 태블릿 업데이트 팝업 글자 안 보임 수정: 다이얼로그 스크롤 높이를 직접 계산(`CappedScrollView`·`DialogFit.scrollMaxHeightPx`) · 불투명 다이얼로그 글자색(`dialogTextColor`)**
> - **버그 수정 — 가로모드(태블릿)에서 업데이트 팝업 본문 글자가 사라짐**: v0.1.9의 `DialogBox.onMeasure`가 스크롤 본문에 `height=0, weight=1`을 주고 측정 중에 `lp.weight`/`lp.height`를 바꿨다 되돌리는 방식이라, 남는 높이가 작은 창에서 스크롤 영역이 0px로 접혔습니다. 이제 스크롤 본문은 `CappedScrollView`(weight 0 · `WRAP_CONTENT`, 측정 중 LayoutParams 불변)로 두고, `DialogBox`가 고정 영역(패딩+제목+오류 줄+버튼 줄)의 자연 높이를 먼저 잰 뒤 예산(쓸 수 있는 높이의 85% 또는 창 높이, `DialogFit.measureCapPx`)에서 뺀 나머지를 `DialogFit.scrollMaxHeightPx`로 넘겨 스크롤 최대 높이를 직접 정합니다(남는 높이가 없을 때도 72dp 바닥값 → 0px 불가).
> - **글자색 항상 불투명 · 회전 재측정**: `trackDialogText`가 `dialogTextColor`(`ink | 0xFF000000`)로 불투명 글자색을 칠하고(밝은 표면 #FFFFFF/#EEF2F7·어두운 표면 #101010/#1E2024에서 대비 AA ≥ 4.5:1), `resizeActiveDialog`가 새 폭으로 창을 바꾼 뒤 데코 뷰에 `requestLayout()`을 걸어 새 폭·새 예산으로 스크롤 최대 높이를 다시 계산합니다.
> - **검증**: `sh tests/run-tests.sh` (**3228 체크**), `zipalign -c 4`, `apksigner verify`(v3-only 기존 키), `aapt dump badging`(versionCode 20, 권한 8개). APK `NextStop-0.1.10.apk` (564,379 bytes · SHA-256 `88dcc073…848e1e`).
> - **이전(v0.1.9, versionCode 19)**: 키보드(IME) 인셋 · 다이얼로그 85% 높이 상한(`DialogFit`·`DialogBox`) · `parsePreMinutes` · `NOTI_PRE_ID` · 단축어 안내 이름.
> **v0.1.9 — 실사용 화면·오류 전수 감사: 키보드(IME) 인셋(`DialogFit.frameBottomPadding`) · 다이얼로그 85% 높이 상한(`DialogFit`·`DialogBox`) · N분 전 범위 검증(`parsePreMinutes`) · 지난 미리 알림 정리(`NOTI_PRE_ID`) · 단축어 안내 이름**
> - **실용 개선 — 키보드가 입력칸을 가리지 않게**: Android 11+ edge-to-edge에서 `WindowInsets.Type.ime()` 인셋만큼 화면 아래를 비우고, 키보드가 올라오면 하단 독을 숨깁니다. `MainActivity`에 `adjustResize` 추가.
> - **다이얼로그 4개 전부 85% 높이 상한 + 스크롤 본문 + 하단 버튼 고정(`DialogFit`, `MainActivity.DialogBox`)**: 별칭·JSON 백업 복원·정보 다이얼로그도 내용·키보드에 따라 버튼이 화면 밖으로 밀리지 않고, 노선 다이얼로그의 `heightPixels * 0.86`을 없앴습니다. `SOFT_INPUT_ADJUST_RESIZE | SOFT_INPUT_STATE_HIDDEN`, 회전 시 창 폭 재계산(`resizeActiveDialog`).
> - **감사에서 재현·수정한 버그**: N분 전 [분 저장]이 0·31 이상·빈 칸을 조용히 바꿔 저장하던 것을 `AlightSettings.parsePreMinutes`(ASCII 1~30)로 거절·안내, 노선 수정의 빈 예상 소요 시간이 20분으로 바뀌거나 `alertBefore`가 0으로 초기화되던 것 수정, 도착 알림 뒤 남던 미리 알림 정리(`NOTI_PRE_ID`·`clearNotifications`), iPhone 단축어 5단계 안내를 실제 한국어 UI 이름(`자동화`·`도착`·`URL의 내용 가져오기`·`실행 전에 묻기`→`묻지 않음`)으로 수정, 별칭이 없을 때 [별칭 지우기] 숨김, 업데이트 버튼 단계 문구.
> - **검증**: `sh tests/run-tests.sh` (JVM + 실소켓 + 로컬 HTTP 스텁, **3154 체크**), `zipalign -c 4`, `apksigner verify` (v3-only 기존 키), `aapt dump badging` (versionCode 19, 권한 8개). README 6개 언어(한국어 우선). APK `NextStop-0.1.9.apk` (564,379 bytes · SHA-256 `91e982ae…749e3`).
> - **이전(v0.1.8, versionCode 18)**: SHA-256 내용 지문 기반 백업 변경 감지(`backupSignature`) · HTML5 숫자 문자 참조 디코드(`decodeNumericRefs`) · 지역 칩 TalkBack(`styleDialogChip`) · 17~18자리 입력 안내.
> **v0.1.8 — SHA-256 내용 지문 기반 백업 변경 감지(`backupSignature`) · HTML5 숫자 문자 참조 디코드(`decodeNumericRefs`) · 다이얼로그 지역 칩 TalkBack(`styleDialogChip`) · 17~18자리 입력 안내**
> - **실용 개선 — SHA-256 내용 지문 기반 백업 변경 감지 (`BackupCodec.backupSignature`, `BackupStamp`)**: 마지막 JSON 백업에 내보낸 내용의 SHA-256 지문(64자리 16진수)을 함께 남겨, 노선·즐겨찾기·최근·별칭 개수가 그대로여도 메모·정류장·즐겨찾기 상태·별칭 등 내용이 바뀌면 카드 한 줄이 `이후 변경됨 — 다시 백업하세요`로 바뀝니다. 지문 없는 v0.1.5~v0.1.7의 5필드 스탬프는 개수 규칙으로 폴백합니다.
> - **심층 감사 수정(재현 + 회귀 테스트)**: `AppUpdater.parseReleaseMetaTag`가 속성 값의 HTML5 숫자 문자 참조를 디코드하지 않아 `href="/releases&#47;tag&#47;v0.1.8"`·`rel="canon&#105;cal"`을 놓치던 것을 `decodeNumericRefs`로 수정(`&#0;`·서로게이트·`&#x110000;` 이상 → `U+FFFD`, C1 0x80–0x9F → windows-1252, 단일 패스). 노선 다이얼로그 지역 칩을 바꿀 때 TalkBack 선택 상태가 stale이던 `styleDialogChip`을 `setSelected`·`contentDescription`까지 갱신하도록 수정. `BackupFiles.suggestedName`의 17~18자리 epoch를 `MAX_AT_MS`로 제한하고, 예상 소요 시간·N분 전 칸의 17~18자리 입력을 조용히 버리지 않고 안내합니다.
> - **검증**: `sh tests/run-tests.sh` (JVM + 실소켓 + 로컬 HTTP 스텁, **3071 체크**), `zipalign -c 4`, `apksigner verify`(v3-only 기존 키), `aapt dump badging`(versionCode 18, 권한 8개). README 6개 언어(한국어 우선).
> - **이전(v0.1.7, versionCode 17)**: 하차 알림 상태 배지(`badgeWarning`) · 선택 칩 접근성(`a11y_chip_selected`) · HTML5 태그 열기(`isAsciiAlpha`) · ASCII 전용 대소문자 비교(`asciiEqualsIgnoreCase`). **이전(v0.1.6, versionCode 16)**: HTML5 다중 토큰 rel(`relHasCanonical`) · 도착 알림 테스트 미리보기(`previewLine`/`testOutcome`) · 복귀 재렌더(`needsResumeRender`). **이전(v0.1.5, versionCode 15)**: `attrStep` · U+2028/U+2029 · `Lang.format` · `BackupStamp`.
> **v0.1.7 — 하차 알림 상태 배지(`badgeWarning`) · 선택 칩 접근성(`a11y_chip_selected`) · HTML5 태그 열기(`isAsciiAlpha`) · 태그 이름 전체 범위 · ASCII 전용 대소문자 비교(`asciiEqualsIgnoreCase`)**
> - **실용 개선 — 하차 알림 상태 배지 + 선택 칩 접근성 (`AlertMode.badgeWarning`, `MainActivity.alertModeBadge`, `Lang` `a11y_chip_selected`)**: `ALERT ACTIONS`·`TEST` 카드 머리에 지금 알림 방식 배지(`소리 + 진동` / `진동만` / `진동만 · 권한 없음` / `무음`)를 붙이고, 무음·권한 없음이면 경고 색으로 바꿉니다. `choiceChip`(빠른 시작 범위·노선·버스 필터·선택 칩)이 TalkBack에 `전체 (선택됨)`처럼 선택 상태를 알립니다.
> - **심층 감사 수정(재현 + 회귀 테스트)**: `AppUpdater.readHtmlTag`가 HTML5 태그 열기 상태를 따라 `<3 <link rel="canonical" …>`·`<<`·`< b` 같은 글자가 뒤의 canonical 링크를 삼키지 않게 했고(`isAsciiAlpha`), `parseReleaseMetaTag`는 공백·`/`·`>`까지의 HTML5 태그 이름 전체로 `<link`/`<meta`를 판정합니다. 태그·속성 이름·`rel`·meta `property`/`name` 비교는 ASCII만 접는 `asciiEqualsIgnoreCase`로 통일해 켈빈 기호(U+212A)·터키어 ı/İ가 `href`·`property`·`canonical`로 접히지 않습니다. 속성 값 안 `<!--`·`<![CDATA[`·`<?` 18종, 태그 열기 9종, 태그 이름·접기 13종을 회귀 테스트로 묶었고 `TriggerServer` U+2028/U+2029/C1·전각, `BackupStamp`, `BackupFiles` NOFOLLOW·하드 링크 `.part`를 재확인했습니다.
> - **검증**: `sh tests/run-tests.sh` (JVM + 실소켓 + 로컬 HTTP 스텁, **3071 체크**), `zipalign -c 4`, `apksigner verify`(v3-only 기존 키), `aapt dump badging`(versionCode 17, 권한 8개). README 6개 언어(한국어 우선).
> - **이전(v0.1.6, versionCode 16)**: HTML5 다중 토큰 rel(`relHasCanonical`) · 코드 포인트 태그 예산 · C1 제어 문자 · 도착 알림 테스트 미리보기(`previewLine`/`testOutcome`) · 복귀 재렌더(`needsResumeRender`) · TOCTOU 보강 · `MAX_AT_MS` 4자리 연도 상한. **이전(v0.1.5, versionCode 15)**: HTML5 특성 상태 기계(`attrStep`) · U+2028/U+2029 · `Lang.format` · `BackupStamp`. **이전(v0.1.4, versionCode 14)**: 단축어 URL 복사 성공 상태 강조(`CopyNote`) · 드레인 전체 150ms 기한(`DRAIN_DEADLINE_MS`) · 0바이트 스트림 64회 차단(`HTML_ZERO_READ_LIMIT`). **이전(v0.1.3, versionCode 13)**: SafePrefs · APK 심볼릭 링크 방어 · `REQUEST_DEADLINE_MS` 5초 기한 · `CountdownNote`. **이전(v0.1.2, versionCode 12)**: AlertMode · Host/Origin 403 · HTML5 주석 `--!>` 6상태. **이전(v0.1.1)**: 단축어 설정 점검(`ShortcutCheck`) · 짧은 구간 미리 알림이 출발 직후에 울리던 문제 수정.

## 탭 구성

| 탭 | 섹션 | 하는 일 |
| --- | --- | --- |
| **지하철** | `RIDE` · `LINE` · `STATION` | **빠른 시작**(최근 탑승·★즐겨찾기·추천 프리셋, 1탭 시작·↔ 반대·**✎ 별칭**, **빠른 검색·필터**(별칭·역 이름 부분 일치, 전체/★즐겨찾기/최근 범위 칩)), **원탭 출퇴근**(`CommuteShortcuts`: 출근·퇴근·귀가 별칭 우선 → ★즐겨찾기 → 최근 상위 2개 1탭 시작), **최근 하차 알림 기록**(`HistoryText`: 노선명·완료 시각·소요 시간 요약, 최대 10건 로컬 전용·건별 삭제/전체 지우기, 백업 JSON 포함), 진행 중 카운트다운(남은 시간·정거장 수·**도착 예정 HH:MM**·**±1분/±2분 → −1분/+1분/+5분 보정 · 실측 평균 적용 · 도착 시각 복사**·일시정지/재개/취소), 7개 노선 166개 역: 부산 도시철도 1~4호선, 동해선(부전–태화강), 부산–김해 경전철, 양산선(노포–북정, **2026-12-31 개통 예정**, 2호선 양산중앙 연장도 개통 예정 표시). 승차역 → 하차역 선택, [↔ 출발·도착 바꾸기], 노선별 표정 속도·**환승역 안내**, 전체 노선 역 검색. |
| **버스** | `MY ROUTES` · `CURATED` · `REALTIME API` | 내 노선(추가/수정/삭제, 저장, 중복 방지, **내 노선 검색**(노선 번호·승하차/경유 정류장·유형·메모 부분 일치)), 대표 노선 15개 + 필터 칩 **전체 / 부산 / 양산 / 시외** + **노선 번호·정류장 검색**(2026-12-26 확인, 노포 → 통도사신평/석계 시외버스, 노포↔양산시내 직통 시외버스 없음 안내 포함), 왕복 시내버스 10개만 **[↔ 반대]**로 반대 방향 출발, 공공데이터포털 API 키 보관 훅(실시간 조회는 아직 미연동), **JSON 백업·복원**(백업 복사·붙여넣기 복원, **파일로 내보내기·파일에서 불러오기(SAF, 추가 권한 없음, 최대 4MB)**, 합치기/덮어쓰기, schema 1, 최대 2MB, 상세 오류 안내). |
| **연동·설정** | `TRIGGER` · `ALERT` · `GPS` · `THEME` · `GLASS` · `ICON` · `UPDATE` · `APP` | iPhone 단축어 웹훅 서버(포트 + 설치별 비밀 토큰 + 복사용 URL + **단축어 URL 도우미**(빠른 하차 지점·미리 알림 선택 → 완성 URL 미리보기·복사) + 주소별/전체 **[연결 테스트]** + 5단계 한국어 안내, 시작 실패 사유 표시 + **단축어 설정 점검**(`단축어 점검 4/4` 배지·콜아웃: 서버·토큰·LAN 주소·알림 권한)), 영상 일시정지 / 진동·팝업 / **도착 진동 패턴**(기본·강하게·길게·짧게) / **알림 소리** / 미리 알림(1~2정거장 또는 N분 전), `[하차 알림 + 영상 정지 테스트]`, GPS 상태(GPS 없는 기기에서는 잠금), 자동/라이트/다크 테마, Liquid Glass 투명도 슬라이더 2개(독·카드 0~100%), 런처 아이콘 5종, **배터리 최적화·백그라운드 제한 점검 카드**(`BatteryGuide`: 허용/절전/제한 상태, 허용 화면 열기), 앱 내 업데이트(GitHub `WaraGe/NextStop`, SHA-256 검증), **앱 정보 · 진단**(버전·권한 8개·166역·15노선·내 노선 수 **요약 배지**). |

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
백업 파일은 추가 권한 없는 SAF(시스템 파일 선택 화면)로 주고받습니다.

## 빌드

필요: JDK 17, Android SDK platform 35 + build-tools 35.0.0(`aapt2`, `d8`, `zipalign`, `apksigner`). Gradle 없음.

```bash
./build.sh                 # → nextstop-unsigned.apk (ANDROID_HOME 또는 /workspace/.cache/toolchain/sdk 사용)
sh tests/run-tests.sh      # 데스크톱 JVM 단위 테스트 (3228 체크)
```

서명(APK Signature Scheme v3 전용, minSdk 28):

```bash
set -a; . /workspace/nextstop-keystore/keystore.env; set +a
apksigner sign --ks "$NEXTSTOP_KEYSTORE" --ks-type JKS --ks-key-alias "$NEXTSTOP_KEY_ALIAS" \
  --ks-pass env:NEXTSTOP_STORE_PASS --key-pass env:NEXTSTOP_KEY_PASS \
  --v1-signing-enabled false --v2-signing-enabled false --v3-signing-enabled true \
  --min-sdk-version 28 --out NextStop-0.1.10.apk nextstop-unsigned.apk
```

릴리스 keystore는 저장소 밖 `/workspace/nextstop-keystore/`에 있습니다(`*.jks`·`keystore.env` 커밋 금지).
인증서 SHA-256: `1388fdf8eb952390812d4a30ff7d79f1005c4764c6921c3809973ec0f6b38219`.

## 프로젝트 구조

```
AndroidManifest.xml        package dev.warage.nextstop · 5 <activity-alias> 런처 아이콘
build.sh                   aapt2 + javac + d8 + zipalign
src/dev/warage/nextstop/
  MainActivity.java        3탭 Liquid Glass UI (빠른 시작 검색·반대 방향·도착 예정·버스 검색·알림 소리·단축어 URL 도우미·SAF 백업 파일 v0.0.9·앱 정보 요약 배지·다이얼로그 팔레트 즉시 재적용 v0.1.0·단축어 설정 점검 v0.1.1) · shortcut URL copy highlight v0.1.4 · v0.1.7 alertModeBadge header badge + choiceChip a11y · v0.1.9 다이얼로그 85% 상한(DialogBox)·IME 인셋·회전 창 폭 재계산 · v0.1.10 CappedScrollView 스크롤 예산·불투명 dialogTextColor·회전 requestLayout
  QuickFilter.java         최근·즐겨찾기 구간(별칭·역·노선)·저장 노선(번호·정류장·메모) 빠른 검색·범위 필터 — 순수 Java (v0.0.8)
  NextStopService.java     포그라운드 서비스: TriggerServer + RideCountdown + GPS 상태 (단조 시계 elapsedRealtime)
  AlightRunner.java        영상 일시정지 + 진동(패턴 선택) + 알림 + 앱 내 이벤트 (소리/무음 채널)
  AndroidMediaOutput.java  KEYCODE_MEDIA_PAUSE + 임시 오디오 포커스 폴백 + isMusicActive
  MetroData.java           부산/양산 도시철도 노선·역·노선별 속도·환승 안내 (tools/gen_metro.py 생성)
  BusData.java             부산/양산/시외 대표 버스 노선 + 검색 (v0.0.3)
  BusRoute/RouteCodec/RouteStore.java  모델(반대 방향 사본), 퍼센트 인코딩, 손상 복구 CRUD 저장
  RideBook.java            최근 탑승 · ★즐겨찾기 · 추천 프리셋 · 구간 별칭 · 백업 반영 (v0.0.2, 보강 v0.0.3~v0.0.6)
  BackupCodec.java         JSON 백업·복원 코덱(내 노선·즐겨찾기/최근·별칭, schema 1, 합치기/덮어쓰기, 최상위 멤버만·깊이 64 v0.0.9, 엄격 \uXXXX·멱등 내보내기 v0.1.0) — 순수 Java (v0.0.6) · v0.1.5 U+2028/U+2029 cleanup · strict ASCII string numbers
  BackupFiles.java         SAF 백업 파일 내보내기/불러오기 도우미(제안 파일명·4MB 상한·엄격 UTF-8) — 순수 Java (v0.0.9) · v0.1.2 symlink/0-byte-stream guard · v0.1.4 NOFOLLOW_LINKS open
  AppSummary.java          앱 정보·진단 한 줄 요약 배지와 백업 내보내기 요약 문구(버전·권한·노선/역·내 노선 수) — 순수 Java (v0.1.0)
  ShortcutCheck.java       단축어 웹훅 설정 점검(서버·토큰·LAN 주소·알림 권한 4/4 배지·콜아웃·해결 안내) — 순수 Java (v0.1.1)
  AlertMode.java           도착 알림 상태 1줄(소리+진동 / 진동만 / 소리 꺼짐 / 무음 / 알림 권한 없음) — 순수 Java (v0.1.2) · v0.1.7 badgeWarning header badge
  CountdownNote.java       탑승 중 시간 보정 한 줄(`시간 보정 +2분(늦춤) · 원래 예상 → 지금`)과 보정 반영 진행률 — 순수 Java (v0.1.3)
  CopyNote.java            단축어 URL 복사 성공 상태 강조(`✓ URL 복사됨 · 주소 · 라벨 · 미리 알림`, `✓ 복사됨` 버튼, 점검 카드 콜아웃) — 순수 Java (v0.1.4)
  BackupStamp.java         마지막 JSON 백업 시각·당시 수 한 줄(백업 카드 캡션, 지금과 같음/이후 변경됨)과 저장 인코딩 — 순수 Java (v0.1.5)
  DialogFit.java           다이얼로그 높이 상한 85%·창 폭 min(520, 화면−32)·키보드(IME) 인셋 규칙 — 순수 Java (v0.1.9) · v0.1.10 고정 영역(chromeHeightPx)·스크롤 최대 높이(scrollMaxHeightPx·MIN_SCROLL_DP 72)
  SafePrefs.java           getAll() 스냅샷에서 형을 확인해 읽는 SharedPreferences 헬퍼 — 순수 Java (v0.1.3)
  VibrationChoice.java     도착 진동 패턴 4종(기본·강하게·길게·짧게) — 순수 Java (v0.0.4)
  ClockText.java           도착 예정 시각 HH:MM (v0.0.2)
  RideCountdown.java       카운트다운 상태 기계 (미리 알림 / 하차 / 정지 / 취소, 정지 중 이벤트 없음, ±min adjust v0.0.5)
  TriggerServer/UrlBuilder.java  로컬 HTTP 웹훅 + URL 이스케이프 (16 연결 상한 503, MessageDigest.isEqual) · v0.1.2 Host/Origin 403 · TE 400 · `Connection: close` drain · v0.1.3 `REQUEST_DEADLINE_MS` 5s deadline · async 503 reject · v0.1.4 DRAIN_DEADLINE_MS total drain · 503 reject tracking · ASCII hex · v0.1.5 U+2028/U+2029 label cleanup
  MediaPause/GpsSupport/RideCountdown/AlightSettings/Palette.java  순수 Java 코어 (단위 테스트)
  GlassOpacity/LiquidGlassDrawable/GlassDock/GlassSliderTrack/Views/...  공용 Liquid Glass 프레임
  AppUpdater/UpdateCenter/UpdatePopup/UpdateProvider.java  앱 내 업데이트 (GitHub Releases + SHA-256, canonical/og:url 태그 우선, 엄격 sha256sum 파서, 손상·오래된 APK 정리 v0.0.8, 예산에 잘린 태그 거절 v0.0.9, \uXXXX 4자리 검사·NextStop- 접두 정리 v0.1.0·폴백 주석/DOCTYPE/PI 건너뜀·빈 주석 `<!-->` v0.1.1) · v0.1.2 HTML5 6-state comments `--!>` · CDATA `]]>` · DOCTYPE quotes · v0.1.3 symlink guards (isIntactApk · cleanupStaleApks · storeVerifiedApk · UpdateProvider) · v0.1.4 HTML_ZERO_READ_LIMIT zero-read stop · closed-quote prevSig · v0.1.5 attrStep HTML5 attribute state machine · linked updates dir refused · v0.1.7 HTML5 tag open/end tag open (isAsciiAlpha) · full tag name · asciiEqualsIgnoreCase
  IconChoice/LauncherIcons.java  런처 아이콘 5종
res/                       values(-night) colors/styles, 벡터 아이콘, 5종 mipmap 아이콘
tests/                     NextStopTest.java + run-tests.sh
tools/                     make_icons.py (5종 아이콘), gen_metro.py + data/stations.json
docs/SOURCES.md            데이터 출처·확인 날짜·알려진 한계
docs/BENCHMARK.md          하차 알림 앱 벤치마크와 반영한 개선 (v0.0.6)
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

v0.1.10에서 실기기로 확인하지 못한 것: **가로 태블릿에서의 업데이트 팝업 실제 렌더링**(`CappedScrollView` 스크롤 높이·스크롤 동작), 회전 중 `requestLayout` 재측정 체감, `dialogTextColor` 불투명 글자색 렌더링. v0.1.9에서 실기기로 확인하지 못한 것: **키보드(IME) 인셋 패딩·하단 독 숨김·`adjustResize` 체감**, 다이얼로그 85% 높이 상한·가로 회전 창 폭 재계산·`SOFT_INPUT_ADJUST_RESIZE`/`STATE_HIDDEN` 렌더링, 도착 알림 뒤 미리 알림 알림 정리. v0.1.8에서 실기기로 확인하지 못한 것: **내용 지문 기반 백업 변경 감지**(`BackupStamp`·`backupSignature` 카드 한 줄의 실제 전환), **HTML5 숫자 문자 참조 디코드**(실제 GitHub 릴리스 HTML의 `&#47;` 링크), 노선 다이얼로그 지역 칩 전환 뒤 TalkBack 선택 상태 읽기, 17~18자리 입력 오류 안내 렌더링. v0.1.7에서 실기기로 확인하지 못한 것: **카드 머리 알림 방식 배지**(`AlertMode.badgeWarning`·`alertModeBadge` 렌더링과 경고 색), **선택 칩 TalkBack 읽기**(`a11y_chip_selected`), 실제 GitHub 릴리스 HTML의 태그 열기·태그 이름 경계. v0.1.6에서 실기기로 확인하지 못한 것: **도착 알림 테스트 미리보기**(`AlertMode.previewLine`·`testOutcome` 렌더링), 다른 앱 복귀 시 재렌더(`needsResumeRender`)와 하차 알림 토글 즉시 갱신 체감, Android 실기기의 `UpdateProvider.openFile` `O_NOFOLLOW`·`S_ISREG` 경로(소스 계약 테스트만), 실제 GitHub 릴리스 HTML의 다중 토큰 `rel`. v0.1.5에서 실기기로 확인하지 못한 것: **마지막 JSON 백업 한 줄**(`BackupStamp` — 카드 캡션 렌더링과 실제 클립보드 쓰기 성공/실패 체감), Android 실기기의 링크된 `cache/updates` 거부, 실제 GitHub 릴리스 HTML의 특성 경계(`attrStep`). v0.1.4에서 실기기로 확인하지 못한 것: **단축어 URL 복사 상태 강조**(`CopyNote` — `✓ 복사됨` 버튼·상태 줄·점검 카드 콜아웃의 실제 렌더링과 클립보드 쓰기), 실제 Wi-Fi에서 드립 클라이언트가 있어도 150ms 뒤 서버 슬롯이 풀리는지와 503 거절 소켓 정리, Android에서의 `LinkOption.NOFOLLOW_LINKS` 열기, 실제 GitHub 릴리스 HTML의 인용부호 경계. 앞선 버전부터 이어지는 한계: **탑승 중 시간 보정 한 줄**(`CountdownNote`)과 보정 반영 진행률의 실제 렌더링(문구·계산은 JVM 테스트와 소스 계약 테스트만), 실제 기기·실제 파일 시스템에서의 **심볼릭 링크 거절**(`isIntactApk`·`cleanupStaleApks`·`storeVerifiedApk`·`UpdateProvider` — 로컬 JVM 파일 시스템 테스트만; Android `UpdateProvider`는 소스 계약 테스트만), 실제 Wi-Fi에서 **slowloris·과다 연결 503 거절**의 체감(로컬 소켓 테스트만), OPPO Pad Mini(OPD2515)나 다른 기기에서의 설치·실행과 카운트다운 카드의 실제 레이아웃(360dp 예산·문구는 JVM 단위 테스트만), 실제 iPhone 단축어·다른 웹페이지에서의 Host/Origin 403 거절, SAF 파일 선택 화면, 실제 GitHub 릴리스 HTML·실제 영상 앱 미디어 일시정지·알림 소리/무음 채널·진동 패턴 체감, 공공데이터포털 실시간 도착 API(키 보관 훅만 제공).

## 라이선스

GPL-3.0-only. `LICENSE`와 `THIRD_PARTY_NOTICES.md`를 보세요.
