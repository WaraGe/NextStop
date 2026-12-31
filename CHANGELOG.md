# NextStop — Changelog

## v1.0.0 — 2026-12-31

`versionCode 54` · `versionName 1.0.0` · 같은 서명키(v3-only)와 같은 8개 권한(추가 0 · 새 리시버 0). README 6개 언어(한국어 우선). (54번째 릴리스 — **최종 안정화 정식 릴리스**: 새 기능 없이 전체 코드·UI·로직을 마지막으로 감사한 **v1.0.0 최종 감사 3건** — ① **저장 공간 정리 스캔의 512건 상한을 정직하게**(`UpdateStorage.ScanResult` · `scanResult` · `entryMtimeNoFollow` · `truncatedNote` · `withTruncatedNote` · 5인자 `spaceLine` · 3인자 `cleanButtonA11y` · `UpdateCenter.staleUpdateScan` — 후보만 세고 상한을 넘으면 **오래된 것 우선** 512건, 잘렸으면 `· 512건까지만 검사(오래된 것 우선)`) ② **진단 보고서에 대기 APK 설치 차단 사유 줄**(`InstallCheck.shortLabel` · `blockReportLine` · `DiagnosticLog.Report.pendingBlock` — `pending block: 설치 차단: 서명 불일치 — [파일 지우기]로 지우고 공식 릴리스를 다시 확인해 주세요.`, minSdk·같은 versionCode는 사전 안내 줄이 담당해 중복 없음) ③ **백업 상한 표기를 십진·글자 수로 정직하게**(`BackupFiles.limitLabel` → `4.19 MB` · `BackupCodec.limitLabel` → `2,097,152자`) + 문서 6개 언어·`docs/releases/v1.0.0.md` · 회귀 테스트 5970 체크 PASS)

### 최종 감사 1 — 저장 공간 정리 512건 상한 정직 표시·오래된 것 우선 정리 (`UpdateStorage` · `UpdateCenter` · `MainActivity` · `DiagnosticLog`)

1. **`UpdateStorage.ScanResult` · `scanResult(File, String, long)`** — 잔존 목록과 상한 잘림(`truncated`)을 함께 돌려줍니다. `scan()`은 `scanResult().leftovers`로 위임하고, `clean()`도 `scanResult()`가 찾은 것만 지웁니다.
2. **후보만 세는 상한 · 오래된 것 우선** — 예전 `scan()`은 `listFiles()` 순서 그대로 모든 디렉터리 항목을 세다 `++seen > MAX_SCAN_FILES`에서 멈춰, 무관한 파일이 많으면 잔존을 놓치고 512건을 넘으면 임의의 일부만 세었습니다. 이제 `NextStop-*.apk.idsig|.part` 이름만 먼저 모으고(파일시스템 조회 없음), 후보가 512를 넘으면 NOFOLLOW 수정 시각(`entryMtimeNoFollow`, 읽지 못하면 `Long.MAX_VALUE`로 맨 뒤)이 오래된 순으로 512건만 검사합니다.
3. **정직한 안내** — `truncatedNote()` = `512건까지만 검사(오래된 것 우선)` · `withTruncatedNote(line)` · 5인자 `spaceLine(..., boolean truncated)` · 3인자 `cleanButtonA11y(..., boolean truncated)`. 기존 4인자 `spaceLine`·2인자 `cleanButtonA11y`는 `truncated=false`로 위임합니다.
4. **배선** — `UpdateCenter.staleUpdateScan(Context, String)`(잔존 스캔 결과), `staleUpdateLeftovers`는 그 목록으로 위임. `MainActivity` 카드의 `저장 공간 정리` 한 줄·`[오래된 파일 정리]` TalkBack·진단 보고서 `update storage:` 줄이 모두 `truncated`를 반영합니다.

### 최종 감사 2 — 진단 보고서에 대기 APK 설치 차단 사유 한 줄 (`InstallCheck` · `DiagnosticLog` · `MainActivity`)

1. **`InstallCheck.shortLabel(String)`** — `서명 불일치` · `다운그레이드` · `패키지 불일치` · `minSdk 초과` · `같은 versionCode`, 차단이 아니거나 모르는 값은 `""`.
2. **`InstallCheck.blockReportLine(String)`** — `설치 차단: 서명 불일치 — [파일 지우기]로 지우고 공식 릴리스를 다시 확인해 주세요.`(다운그레이드·패키지 불일치도 같은 형식). minSdk 초과·같은 versionCode는 v0.1.43의 사전 안내 줄(`pendingCompatNotice`)이 이미 이름을 대므로 빈 문자열(한 원인에 두 줄을 쓰지 않음). OK·빈 값·모르는 값도 `""`.
3. **`DiagnosticLog.Report.pendingBlock`** — `pending block:` 줄로 `update storage:` 뒤에 들어가고, `text()`로 한 줄 접기·민감 정보 가림·80자 상한을 거칩니다. 빈 값이면 줄을 넣지 않습니다.
4. **`MainActivity.buildDiagnosticLog`** — 대기 APK가 있을 때 `pendingInstallBlockState`의 결과를 `blockReportLine`으로 넘겨 `r.pendingBlock`을 채웁니다. `[진단 복사]`·`[진단 로그 내보내기]`·`[진단 공유]` 어디서나 같은 줄이 남습니다.

### 최종 감사 3 — 백업 상한 표기 정직화 (`BackupFiles` · `BackupCodec`)

1. **`BackupFiles.limitLabel()`** — `AppUpdater.formatBytes(MAX_FILE_BYTES)` → `4.19 MB`. 예전에는 4,194,304 B를 `4MB`로 적어 실제 한도와 앱의 십진 표기가 어긋났습니다. 파일 불러오기 `too_large` 안내도 같은 값을 씁니다.
2. **`BackupCodec.limitLabel()`** — `2,097,152자`. 글자 수 상한을 바이트 크기처럼 `2MB`로 적지 않고, `too_large` 안내(`현재 …자 · 최대 2,097,152자`)와 같은 표기를 씁니다.

### 버전·문서

- `AndroidManifest.xml` `versionCode 54` · `versionName 1.0.0`, `AppUpdater.VERSION = "1.0.0"` · `USER_AGENT = "NextStop/1.0.0"` · `/ping` 응답.
- `docs/releases/v1.0.0.md` 신규 · README 6개 언어(`한국어 | English | 简体中文 | 繁體中文 | 日本語 | ไทย`) 헤더·최종 안정화 단락·추가 링크에 v1.0.0 · `docs/SOURCES.md` §59 · `docs/BENCHMARK.md` §55.

### 검증

- `sh tests/run-tests.sh`: **5970 체크** 통과 (v0.1.43 5894 + v1.0.0 76체크: `v100Features` · `v100Audit` · `v100Release`).
- `zipalign -c 4` 통과, `apksigner verify --verbose --print-certs`: v3-only · 기존 서명키 `1388fdf8…b38219`.
- `aapt dump badging`: `versionCode 54` · `versionName 1.0.0` · 권한 8개(추가 없음) · 리시버 0개.
- APK `NextStop-1.0.0.apk`: 바이트·SHA-256은 `docs/releases/v1.0.0.md`에 기록 · `/workspace/downloads/NextStop-1.0.0.apk`·`.apk.sha256` 복사 · `sha256sum -c` OK.
- 라이브 실측(2026-12-31): 상세는 `docs/releases/v1.0.0.md`.

### v1.0.x 이후 후보

1. **실시간 열차 도착 · 환승 경로 안내**: 공공데이터포털 인증키가 입력된 경우에만 열차 도착 API로 남은 정거장을 실제 위치 기준으로 보여 주고, 환승 노선의 다음 열차를 한 줄로 덧붙입니다(키 없으면 현 시간 비례 추정 유지).
2. **실기기 검증 1차(OPD2515 · iPhone · 360dp 폰)**: 512건 상한 안내, 진단 `pending block:` 줄, 백업 상한 표기, 0.1.43 → 1.0.0 덮어쓰기 설치를 실기기에서 확인합니다.
3. **업데이트 확인 기록 내보내기(.txt/JSON)**: 확인·받기 기록을 한 파일로 보관해 지원 문의에 함께 보내게 합니다(새 권한 0개 · 저장 위치는 앱 캐시/공유 시트).

## v0.1.43 — 2026-12-30

`versionCode 53` · `versionName 0.1.43` · 같은 서명키(v3-only)와 같은 8개 권한(추가 0 · 새 리시버 0). README 6개 언어(한국어 우선). (53번째 릴리스: **차단된 대기 APK 카드·업데이트 팝업 `[설치할 수 없어요]` 비활성 + `[파일 지우기]` 바로가기**(`InstallCheck.pendingBlock` · `MIN_SDK` · `SAME_VERSION` · `BLOCKED_CTA` · `DELETE_HINT`) + **설치 상태 캐시 수명주기**(`InstallCheck.installedStamp` · `installedStateStale` · `UpdateCenter.noteInstalledState`/`refreshInstalledState` · `onResume`) + **[되돌리기] 스태시 홀더 `UndoStash`**(1회 소비 · 새 기록 차단 단위 테스트) + **분류 칩·바로가기 포커스 복귀·TalkBack 보강**(`focusChipView` · `pendingChipFocusTag` · `a11y_filter_shortcut` · `extraDescs`) + **진단 보고서 대기 APK·설치 전 안내·저장 공간 정리 한 줄**(`DiagnosticLog.pendingApkInfo`/`pendingCompat`/`updateStorage` · `pendingMetaInfoLine`) + 교차 패치(SmoothOS v0.6.5 · PadCTS v1.3.26 · PadFont v1.3.23 · PadGuard v0.3.15 · PadRemote v0.1.41) + 심층 감사(빈 액션 행 · 검사한 파일 기준 안내 · 중복 콜아웃 · 옛 스태시 · 서명 안내 버튼) · 회귀 테스트 5894 체크 PASS · 문서 6개 언어 갱신)

### 필수 구현 1 — 차단된 대기 APK 카드·업데이트 팝업 `[설치할 수 없어요]` 비활성 + `[파일 지우기]` 바로가기 (`InstallCheck` · `MainActivity` · `DownloadHistory`) — SmoothOS v0.6.5 패리티

1. **`InstallCheck.pendingBlock(blockReason, minSdk, archiveVersionCode, deviceSdk, installedVersionCode)` · `isBlocked`** — 대기 APK를 설치할 수 없는 이유를 하나로 판정합니다. 설치 호환성 차단(`SIGNER_MISMATCH` · `DOWNGRADE` · `PACKAGE_MISMATCH`)이 먼저, 그다음 `minSdk`가 이 기기 API보다 높으면 `MIN_SDK`, 마지막으로 `versionCode`가 설치된 앱과 같으면 `SAME_VERSION`. 모르는 값(0)은 막지 않고 minSdk를 같은 versionCode보다 먼저 봅니다.
2. **`InstallCheck.blockedCta()` · `BLOCKED_CTA` = `설치할 수 없어요` · `DELETE_HINT`** — 차단된 대기 APK의 기본 버튼 라벨과 `[파일 지우기]로 지우고 공식 릴리스를 다시 확인해 주세요.` 안내 줄.
3. **`blockedBody(block, compatNotice)` · `blockedCalloutBody`** — `MIN_SDK`/`SAME_VERSION`은 그 파일의 사전 안내(`pendingCompatNotice`) 문장을, 서명·다운그레이드·패키지 차단은 `messageText`를 쓰고, 콜아웃 본문에는 `[파일 지우기]` 안내를 덧붙입니다(차단이 아니면 빈 문자열).
4. **업데이트 카드** — 차단이면 사유와 `[파일 지우기]` 안내 콜아웃(`업데이트를 설치할 수 없어요`), 비활성 `[설치할 수 없어요]`(흐림 0.45)와 확인 창으로 이어지는 `[파일 지우기]` 바로가기를 그리고, 위쪽 대기 파일 지우기 행은 통째로 숨깁니다. 서명 키가 다를 때만 `[앱 정보 열기]`/`[그래도 설치 시도]`를 덧붙입니다.
5. **업데이트 팝업** — 대기 APK가 그 릴리스와 같은 버전이고 차단이면 본문에 사유·삭제 안내를 넣고, 주요 버튼을 비활성 `[설치할 수 없어요]`, 중립 `[파일 지우기]`(카드와 같은 확인 창)를 둡니다.
6. **`showGlassDialogFull`** — 공용 다이얼로그에 `extraDescs`(버튼별 TalkBack 문구)와 `primaryDisabled`(주요 버튼 비활성)를 더하고 9인자 `showGlassDialogExtras`는 여기에 위임합니다.

### 필수 구현 2 — 설치 상태 캐시 수명주기 (`lastUpdateTime` 기반 무효화) + `[되돌리기]` 스태시 홀더 단위 테스트 (`InstallCheck` · `UpdateCenter` · `UndoStash` · `MainActivity`) — SmoothOS v0.6.5 패리티

1. **`InstallCheck.installedStamp(versionCode, lastUpdateTime)` · `installedStateStale(cached, current)`** — 설치 패키지 스탬프 `versionCode|lastUpdateTime`을 만들고, 두 스탬프가 모두 알려져 있고 다를 때만 참을 돌려줍니다(첫 읽기·읽기 실패는 아무것도 버리지 않음).
2. **`UpdateCenter.noteInstalledState` · `refreshInstalledState` · `installedStateStamp`** — 스탬프가 바뀌면 설치 서명 지문·versionCode·설치 지문 캐시와 대기 APK SHA·서명·메타·설치 필드 캐시를 한 번에 비웁니다. `MainActivity.onResume`이 한 번 읽어 설치 화면에서 돌아온 뒤에도 옛 값을 붙잡지 않고, 초당 카드 갱신은 여전히 PackageManager를 부르지 않습니다.
3. **`UndoStash`**(순수 Java) — v0.1.40~v0.1.42의 정적 volatile 넷과 그 분기를 `stashCheck`/`stashDownload` · `undoableCheckCount`/`undoableDownloadCount` · `takeCheck`/`takeDownload` · `clearedCheckCount`/`clearedDownloadCount` 홀더로 옮겼습니다. 빈 원문·0건·손상 값은 보관하지 않고, 1회 소비는 성공·실패와 무관하게 비웁니다.
4. **`UpdateCenter` 정적 `undoStash`** — 기록 잠금(`CHECK_HISTORY_LOCK` · `DOWNLOAD_HISTORY_LOCK`) 안에서 스태시를 채우고 소비하며, `undoableCheckCount`/`undoableDownloadCount`가 홀더에 그대로 위임합니다.
5. **단위 테스트** — 차가운 스태시 · 1회 소비 · 새 기록 차단 · 손상 값 · 빈 재비우기 · 다운로드 스태시 · 무작위 5,000 시퀀스 불변식.

### 필수 구현 3 — 분류 칩·바로가기 포커스 복귀 및 TalkBack `contentDescription` 보강 (`MainActivity` · `Lang`) — SmoothOS · PadCTS · PadRemote 패리티

1. **필터 칩 태그** — 다시 그린 카드에서도 칩을 찾을 수 있게 확인 칩은 `check:<필터>`, 받기 칩은 `dl:<필터>` 태그를 답니다.
2. **`render()` 포커스 복귀** — 직전 렌더와 적용 필터가 달라졌으면(칩 탭·`[기록 요약]` 바로가기·비우기) `pendingChipFocusTag`를 세우고, 페이지 조립 뒤 `findViewWithTag`로 찾은 칩에 `focusChipView`(포커스 + `requestRectangleOnScreen`)를 적용합니다.
3. **[기록 요약] 바로가기 TalkBack** — `a11y_filter_shortcut`(`필터 적용: %s`) 문구를 버튼별 `contentDescription`으로 넘겨 무엇을 하는 버튼인지 이름과 건수 배지까지 읽어 줍니다.
4. 기존 UI 규칙 유지: 아코디언 헤더 전체 48dp 터치(`?` 토글 없음), 순수 `#FFFFFF`/`#000000` 단색(그라데이션 0%), 날짜·시간·숫자 직접 편집·범위 밖 차단, 십진 `KB`/`MB`만 사용, 새 다이얼로그 0개(계약 4/4/4/1/4/4 유지).

### 필수 구현 4 — 진단 보고서에 대기 APK 정보·호환성 안내·저장 공간 정리 한 줄 (`DiagnosticLog` · `MainActivity`)

1. **`DiagnosticLog.Report.pendingApkInfo` · `pendingCompat` · `updateStorage`** — `update:` 줄 뒤에 `pending apk:`(`대기 APK 정보 · versionCode 53 · minSdk 28`), `pending notice:`(minSdk 초과·같은 versionCode 사전 안내), `update storage:`(`저장 공간 정리 · 받아 둔 업데이트 파일 … · 오래된 .idsig/.part N건 …`)를 넣습니다. 빈 값은 줄 자체를 넣지 않습니다.
2. **`MainActivity.buildDiagnosticLog`** — 실제 대기 파일의 메타(`pendingMeta`)·크기·잔존 목록(`staleUpdateLeftovers`)에서 값을 만들어 [진단 복사]/[진단 로그 내보내기]/[진단 공유] 어디서나 같은 사실을 남깁니다.
3. **위생** — 세 값 모두 `DiagnosticLog.text()`로 한 줄 접기·민감 정보 가림·80자 상한을 거쳐 줄 위조나 토큰 누출이 없습니다(줄바꿈으로 끼워 넣은 `token=…`은 `[redacted]`).

### 교차 패치 (`SmoothOS v0.6.5` · `PadCTS v1.3.26` · `PadFont v1.3.23` · `PadGuard v0.3.15` · `PadRemote v0.1.41`)

- 차단된 대기 APK 카드·업데이트 팝업 `[설치할 수 없어요]` 비활성 + `[파일 지우기]` 바로가기(`pendingBlock` · `blockedCalloutBody`), 설치 상태 캐시 수명주기(`installedStamp` · `installedStateStale` · `refreshInstalledState`), `[되돌리기]` 스태시 홀더(`UndoStash`), 분류 칩·바로가기 포커스 복귀와 TalkBack 문구(`focusChipView` · `a11y_filter_shortcut`), 진단 보고서 대기 APK·호환성·저장 공간 줄(`pendingMetaInfoLine` · `spaceLine`).

### 심층 감사에서 재현 · 수정한 결함

1. **minSdk 초과·같은 versionCode인 대기 APK가 설치 화면을 열던 문제** (`MainActivity.launchPendingInstall` · `installCompatibility`): v0.1.42는 카드에 사전 안내만 띄우고 설치 직전 검사는 `InstallCheck.check`(서명·다운그레이드·패키지)만 봤기 때문에, 이 기기에 설치할 수 없거나 설치해도 버전이 바뀌지 않는 APK도 시스템 설치 화면이 열렸습니다 → `InstallCheck.pendingBlock` 한 결정으로 막고 같은 사유를 카드·팝업·안내 창에 씁니다. 테스트: `v0143Features` feature 1 · `v0143Audit` 1.
2. **차단된 카드에 빈 액션 행이 남던 문제** (`MainActivity.buildUpdateCard`): 위쪽 지우기 버튼만 `GONE`으로 숨기면 그 행(위 여백 8dp)이 카드에 남아 빈 줄처럼 보였습니다 → 행 자체를 숨깁니다. 테스트: `v0143Audit` 2.
3. **차단 안내가 검사한 파일이 아니라 그때의 대기 기록으로 만들어지던 문제** (`MainActivity.showInstallBlockedDialog`): 설치 검사와 팝업 사이에 대기 기록이 정리되면(META를 다시 읽을 수 없음) 사유가 일반 제목으로 떨어졌습니다 → 검사에 쓴 `fileName`을 넘겨 그 파일의 메타로 안내를 만듭니다(PadCTS v1.3.26 감사 패리티). 테스트: `v0143Audit` 3.
4. **차단된 대기 APK에서 같은 사전 안내가 두 번 보이던 문제** (`MainActivity.buildUpdateCard` · `showUpdateDialog`): 차단 콜아웃이 이미 사유를 말하는데 위쪽 `설치 전 안내` 콜아웃이 같은 문장을 또 띄웠습니다 → 차단이면 위 콜아웃을 생략하고, 팝업도 사유 문장과 같으면 `[파일 지우기]` 안내만 덧붙입니다. 테스트: `v0143Audit` 4.
5. **비우기 읽기·파싱이 실패하면 옛 스태시가 남아 새 비우기 뒤에 되살아나던 문제** (`UpdateCenter.clearCheckHistory` · `clearDownloadHistory`): 보관분을 읽기 뒤에 덮어써서, 손상 prefs에서 읽기가 던지면 이전 비우기의 보관분이 그대로 남아 다음 [되돌리기]가 옛 기록을 복원했습니다 → 스태시를 먼저 비우고 이번 비우기가 지운 기록만 보관합니다. 테스트: `v0143Audit` 5/5b.
6. **`[앱 정보 열기]`/`[그래도 설치 시도]`가 서명 캐시만 보고 붙던 문제** (`MainActivity.buildUpdateCard`): 패키지 불일치로 차단된 경우에도 서명 상태가 불일치면 서명 안내 버튼이 함께 붙었습니다 → 차단 사유가 `SIGNER_MISMATCH`일 때만 보여 줍니다. 테스트: `v0143Audit` 6.
7. **차단 판정의 아카이브 재읽기** (`MainActivity.buildUpdateCard`): `pendingSignerInfo`·`pendingMeta`가 채운 캐시를 그대로 쓰도록 순서를 고정해 정상 렌더에서 아카이브를 다시 읽지 않습니다. 테스트: `v0143Audit` 7.
8. **무작위 대조** (`v0143Features` · `v0143Audit` 8): 차단 사유와 사전 안내가 어긋나지 않는지 20,000 조합, 스태시/소비/새 기록 5,000 시퀀스로 1회 소비·차단 불변식을 확인했습니다.

### 검증

- `sh tests/run-tests.sh`: **5894 체크** 통과 (v0.1.42 5839 + v0.1.43 55체크: `v0143Features` · `v0143Audit` · `v0143Release`).
- `zipalign -c 4` 통과, `apksigner verify --verbose --print-certs`: v3-only · 기존 서명키 `1388fdf8…b38219`.
- `aapt dump badging`: `versionCode 53` · `versionName 0.1.43` · 권한 8개(추가 없음) · 리시버 0개.
- APK `NextStop-0.1.43.apk`: **703,643 바이트**(`703.64 KB` · `0.70 MB`) · SHA-256 `8b6a5796c1d7e48e77ff674457f2c38f3bd5c6a83d77fac17c48f1ede79d5144` · `/workspace/downloads/NextStop-0.1.43.apk`·`.apk.sha256` 복사 · `sha256sum -c` OK.
- 라이브 실측(2026-12-30): 공개 `releases/latest` = `v0.1.43`(release id `503738601`) · 실제 GitHub 302 `Location` 949자(서명 쿼리 824자) · `fetchLatest` ok(v0.1.43 · 615 ms) · 자산 703,643 B · API digest = `.sha256` = 파일 SHA-256 · `downloadVerified` 703,643 B · 439 ms · 재시도 0회 · 진행 이벤트 44회 → 낭독 키 12구간 · `.part` 미잔존. 상세는 `docs/releases/v0.1.43.md`.

### v0.1.44 후보 (다음 버전)
1. **실시간 열차 도착 · 환승 경로 안내**: 공공데이터포털 인증키가 입력된 경우에만 열차 도착 API로 남은 정거장을 실제 위치 기준으로 보여 주고, 환승 노선의 다음 열차를 한 줄로 덧붙입니다(키 없으면 현 시간 비례 추정 유지).
2. **실기기 검증 1차(OPD2515 · iPhone · 360dp 폰)**: 차단된 대기 APK 카드·팝업, 칩 포커스 복귀, 진단 보고서 새 줄, 저장 공간 정리 줄을 실기기에서 확인합니다.
3. **업데이트 확인 기록 내보내기(.txt/JSON)**: 확인·받기 기록을 한 파일로 보관해 지원 문의에 함께 보내게 합니다(새 권한 0개 · 저장 위치는 앱 캐시/공유 시트).


## v0.1.42 — 2026-12-30

`versionCode 52` · `versionName 0.1.42` · 같은 서명키(v3-only)와 같은 8개 권한(추가 0 · 새 리시버 0). README 6개 언어(한국어 우선). (52번째 릴리스: **저장 공간 정리 안내** — 받아 둔 업데이트 파일과 오래된 `.idsig`/`.part` 잔존 용량을 십진 `KB`·`MB`로 보여 주고 원탭 정리(`UpdateStorage` · NOFOLLOW·디렉터리 안전) + **TLS 전용 분류 칩·건수 분리**(`FILTER_TLS` — 확인 8키·다운로드 10키, `ACTION_TLS`) + **분류 칩 다시 탭 시 `전체` 해제**(`toggleClassFilter` · `isCategoryFilter` · `isClassFilter`) + **[기록 요약] 바로가기 최근 실패 우선·교대 배분**(`SummaryShortcut` · `summaryFilterShortcuts`) + **대기 APK `minSdk`/동일 `versionCode` 사전 안내 + 성공 상세 메타 줄**(`pendingMetaLine` · `pendingMetaInfoLine` · `pendingCompatNotice` · 9인자 `detailMessage`) + 교차 패치(PayCal v0.6.9 · SmoothOS v0.6.4 · PadRemote v0.1.41 · PadFont v1.3.22 · PadGuard v0.3.15) + 심층 감사(400자 상세 기준 `nextAction(String)` · `categoryNextAction` 분류 필터 다음 행동 우선 · `installedVersionCodeCache` · 무작위 3,000건×2 대조) · 회귀 테스트 5839 체크 PASS · 문서 6개 언어 갱신)

### 필수 구현 1 — 저장 공간 정리 안내 (`UpdateStorage` · `UpdateCenter` · `MainActivity`)

1. **`UpdateStorage`**(순수 Java, Android 의존 없음) — `cache/updates`의 **오래된 `.idsig`·`.part` 잔존**을 찾아 용량을 십진 `KB`·`MB`로 알려 주고 원탭으로 정리합니다. `scan(File, pendingFileName, nowMs)` · `totalBytes` · `clean` · `spaceLine` · `cleanButtonA11y` · `cleanToast` · `Leftover` · `CleanResult` · `MAX_SCAN_FILES = 512`.
2. **잔존 판정 규칙** — 대상은 `NextStop-*.apk.idsig`와 `NextStop-*.apk.part`뿐입니다. 지금 대기 중인 APK의 동반 파일(`<pending>.idsig` · `<pending>.part`)과 최근(6시간 미만, `AppUpdater.STALE_PART_AGE_MS`) `.part`는 진행 중인 저장과 경합하지 않도록 건드리지 않습니다(`AppUpdater.cleanupStaleApks`와 같은 규칙). 대기 이름이 안전한 APK 이름이 아니면 아무것도 보호하지 않습니다.
3. **NOFOLLOW · 디렉터리 안전** — 디렉터리 자체가 심볼릭 링크이거나 디렉터리가 아니면 스캔·정리 모두 아무것도 하지 않습니다. 심볼릭 링크는 대상을 따라가지 않고 링크 자체만 세고(0바이트) 링크만 지웁니다. 실제 디렉터리·특수 파일은 세지도 지우지도 않으며, 스캔 뒤 디렉터리로 바뀐 항목은 실패로 셉니다.
4. **카드 표시** — `저장 공간 정리 · 받아 둔 업데이트 파일 692.05 KB · 오래된 .idsig/.part 3건 1.50 KB` 한 줄(받아 둔 파일도 잔존도 없으면 숨김, 잔존이 없으면 `오래된 .idsig/.part 없음`)과 잔존이 있을 때만 `[오래된 파일 정리]` 버튼(48dp · TalkBack `오래된 .idsig·.part 파일 N건 (SIZE) 정리`, 내려받기·확인 중 비활성). 원탭 정리 뒤 `정리했습니다` / `정리할 오래된 파일이 없어요.` / `지우지 못했습니다` 토스트.
5. **`UpdateCenter.staleUpdateLeftovers` · `cleanStaleUpdateFiles`** — 정리는 `DL_LOCK` 안에서 `DOWNLOAD.isBusy()`를 확인해 내려받기 중이면 null(거부)을 돌려줍니다. `MainActivity.cleanStaleUpdateFiles`가 결과를 토스트로 알리고 다시 그립니다.

### 필수 구현 2 — TLS 전용 분류 칩·건수 분리 (`UpdateHistory` · `DownloadHistory`) — PayCal·PadFont·PadGuard 패리티

1. **`FILTER_TLS = "tls"`** — 확인 기록 필터 키가 8개(`all · success · http403 · http5xx · timeout · offline · tls · other`), 다운로드 기록 필터 키가 10개(`all · success · http403 · http5xx · timeout · checksum · shaasset · space · tls · other`)가 됩니다. 칩 이름은 `TLS`.
2. **분류** — `failureClassOf`가 `보안 연결 실패`(SSL·handshake·certificate·trust anchor)를 `그 밖의 실패`에서 분리해 `tls`로 보냅니다. HTTP 상태·시간 초과·오프라인·저장 공간·체크섬은 지금처럼 먼저 판정하고, 400자 상세(`detail`) 우선 분류도 그대로 적용됩니다.
3. **다음 행동** — 확인 기록에 `ACTION_TLS`(기기의 날짜·시간과 Wi-Fi·모바일 네트워크 확인 뒤 다시 확인)를 더해 `nextAction`이 TLS 실패에 전용 안내를 돌려줍니다. 다운로드의 `ACTION_TLS`는 그대로입니다.
4. **건수·요약·라벨** — `chipLabel` · `visibleCategoryFilters` · `visibleFilters` · `categoryCountsLine` · `summaryCategoryLine` · `filterStateLine` · `filteredTitle` · `filterShortcutLabel` · `countsLine`(보안 연결 실패 ×1) · `failureLabelWithClass`(TLS · 보안 연결 실패) · `detailTitle`(받기 실패 상세 · 보안 연결 실패)이 모두 TLS를 별도로 셉니다.

### 필수 구현 3 — 분류 칩 다시 탭 시 `전체` 해제 (`UpdateHistory` · `DownloadHistory` · `MainActivity`) — SmoothOS·PadRemote·PadFont·PadGuard 패리티

1. **`UpdateHistory.isCategoryFilter` · `toggleClassFilter(current, tapped)`** — 이미 선택된 실패 분류 칩을 다시 탭하면 `전체`로 해제하고, 다른 칩은 그 칩을 고릅니다. `전체`·`성공` 기본 칩은 해제되지 않습니다.
2. **`DownloadHistory.isClassFilter` · `toggleClassFilter`** — 받기 이력의 모든 분류 칩(전체·성공 제외)에 같은 규칙을 적용합니다.
3. **`MainActivity` 칩 탭** — 두 이력 모두 `toggleClassFilter`를 거쳐 `nextFilter`가 실제 적용 필터와 같을 때만 무시하고, 다르면 필터를 저장하고 다시 그립니다.

### 필수 구현 4 — [기록 요약] 바로가기 최근 실패 우선·교대 배분 + `summaryCategoryLine` 0건 숨김 (`UpdateHistory` · `MainActivity`) — PadGuard v0.3.15 패리티

1. **`UpdateHistory.SummaryShortcut` · `summaryFilterShortcuts(checks, downloads, checkFilter, downloadFilter, max)`** — 최근 10건 창에서 1건 이상 있는 분류만 칩 순서로 제안합니다. 남은 자리가 1개이고 양쪽 모두 실패 분류가 있으면 가장 최근 실패가 더 새로운 쪽이 먼저 나오고(같은 시각이면 확인 우선), 자리가 2개 이상이면 확인 → 다운로드 → 확인 … 교대 배분해 다운로드 바로가기가 굶지 않습니다.
2. **`MainActivity.showUpdateSummaryDialog`** — 바로가기 버튼을 `summaryFilterShortcuts` 결과(최대 2개, 전체 6버튼 이하)로 만들고, 확인 바로가기는 `historyFilter`, 다운로드 바로가기는 `downloadFilter`를 저장하고 기록 영역(`open.update_records`)을 펼칩니다.
3. **`summaryCategoryLine` 0건 숨김** — 확인·다운로드 요약 분류 줄이 1건 이상인 분류만 적고 0건 분류를 적지 않는 것을 회귀 테스트(무작위 3,000건 대조 포함)로 고정했습니다.

### 필수 구현 5 — 대기 APK `minSdk`/동일 `versionCode` 사전 안내 + 성공 상세 메타 줄 (`DownloadHistory` · `MainActivity`) — PadRemote v0.1.41·PadGuard v0.3.15 파리티

1. **`DownloadHistory.pendingMetaLine(versionCode, minSdk)` · `pendingMetaInfoLine`** — `versionCode 52 · minSdk 28` / `대기 APK 정보 · versionCode 52 · minSdk 28`. 모르는 값(0)은 빼고 둘 다 0이면 빈 문자열, 거대한 값은 10자리·999로 다듬습니다.
2. **`DownloadHistory.pendingCompatNotice(minSdk, versionCode, deviceSdk, installedVersionCode)`** — APK의 `minSdk`가 이 기기 API보다 높으면 `이 APK는 Android API N 이상이 필요해 이 기기(API M)에는 설치할 수 없어요.`, `versionCode`가 설치된 앱과 같으면 `이미 설치된 버전과 versionCode가 같아요(N). 설치해도 버전이 바뀌지 않아요.`(둘 다면 minSdk 우선, 모르는 값은 알리지 않음).
3. **표시 위치** — 업데이트 카드 대기 APK 메타 줄 아래 `설치 전 안내` 콜아웃 · 성공/실패 다운로드 상세와 롱프레스 복사의 **9인자 `DownloadHistory.detailMessage`**(대기 파일 요약 → 서명 키 → `대기 APK 정보` → 사전 안내 순, 빈 값은 7인자와 같음) · 업데이트 팝업(`showUpdateDialog`, 대기 APK가 그 릴리스와 같은 버전일 때만).

### 교차 패치 (`PayCal v0.6.9` · `SmoothOS v0.6.4` · `PadRemote v0.1.41` · `PadFont v1.3.22` · `PadGuard v0.3.15`)

- 저장 공간 정리 안내(`UpdateStorage` — 십진 KB·MB · 원탭 정리 · NOFOLLOW·디렉터리 안전) · TLS 전용 분류 칩·건수(`FILTER_TLS` · `ACTION_TLS`) · 분류 칩 다시 탭 해제(`toggleClassFilter`) · [기록 요약] 바로가기 최근 실패 우선·교대 배분(`SummaryShortcut` · `summaryFilterShortcuts`) · 대기 APK 메타 사전 안내·성공 상세 메타 줄(`pendingMetaLine` · `pendingMetaInfoLine` · `pendingCompatNotice` · 9인자 `detailMessage`).
- 기존 UI 규칙 유지: 아코디언 헤더 전체 48dp 터치(원래 `?` 토글 없음), 순수 `#FFFFFF`/`#000000` 단색(그라데이션 0%), 날짜·시간·숫자 직접 편집·범위 밖 차단, 십진 `KB`/`MB`만 사용, 실제 GitHub 302 `Location` 통과 라이브 검증 유지, 새 다이얼로그 0개(계약 4/4/4/1/4/4 유지).

### 심층 감사에서 재현 · 수정한 결함

1. **TLS 실패가 `그 밖의 실패` 칩·건수에 섞이고 확인 다음 행동을 받지 못하던 문제** (`UpdateHistory.failureClassOf` · `DownloadHistory.failureClassOf` · `UpdateHistory.nextActionFor`): v0.1.41까지 TLS는 클래스도 다음 행동도 없어 `그 밖의 실패`로 세어지고 [다음 행동] 안내가 비었습니다 → `FILTER_TLS` 전용 분류와 `ACTION_TLS`를 더해 HTTP·시간 초과·오프라인 다음 순서로 분류합니다. 테스트: `v0142Features` feature 2.
2. **선택된 분류 칩을 다시 눌러도 아무 일도 없던 문제** (`MainActivity` 확인·받기 칩 탭의 조기 반환 · `UpdateHistory`/`DownloadHistory` `toggleClassFilter`): 같은 칩을 다시 누르면 `render()` 없이 돌아가 고장처럼 느껴졌습니다 → `toggleClassFilter`로 `전체` 해제. 테스트: `v0142Features` feature 3.
3. **확인·다운로드 기록이 둘 다 있으면 남는 자리 1개에서 다운로드 분류 바로가기가 나오지 않던 문제** (`MainActivity.showUpdateSummaryDialog` · `summaryFilterShortcuts`): v0.1.41은 확인 → 다운로드 고정 순회라 버튼 5개(남는 자리 1개)일 때 확인 분류만 채웠습니다 → 최근 실패 우선(1칸)·교대 배분(2칸 이상). 테스트: `v0142Features` feature 4 · `v0142Audit` 무작위 대조.
4. **대기 APK가 이 기기에 설치할 수 없거나 버전이 바뀌지 않는 경우를 설치 전에 알 수 없던 문제** (`pendingCompatNotice` · `pendingMetaInfoLine` · 9인자 `detailMessage` · `MainActivity`): `minSdk`가 기기 API보다 높거나 `versionCode`가 설치본과 같아도 카드·상세·팝업에 경고가 없었습니다 → 사전 안내 콜아웃·대기 APK 정보 줄·사전 안내를 카드·상세·팝업에 배치. 테스트: `v0142Features` feature 5.
5. **`UpdateHistory.nextAction(String)`이 120자 카드 클립만 보던 문제** (`UpdateHistory.nextAction`): 같은 실패도 `nextAction(Record)`는 400자 상세로 분류하는데 String 오버로드는 120자 클립이라, 카드 압축 경로·fallback(`nextAction(err)`)에서 긴 오류 뒤의 `HTTP 503`·`SSL handshake failed`·`timed out`이 다음 행동을 잃었습니다 → `failureReasonDetail`·`httpStatusDetail`로 통일. 테스트: `v0142Audit` 1.
6. **실패 분류 필터를 고른 상태에서 [다음 행동]이 걸러진 실패와 다른 안내를 보여 주던 문제** (`UpdateHistory.categoryNextAction` · `MainActivity.buildUpdateCard`): 가장 최근 확인이 성공이거나 다른 분류면 필터 결과로 보이는 실패의 다음 행동이 사라지거나 어긋났습니다 → 분류 필터가 있으면 `categoryNextAction(currentFilter)`를 먼저 씁니다. 테스트: `v0142Audit` 2/2b.
7. **설치된 `versionCode`를 렌더마다 PackageManager에 묻던 문제** (`UpdateCenter.installedVersionCode`): 사전 안내가 카드 렌더마다 쓰이므로 한 번 읽은 양수 값을 `installedVersionCodeCache`에 프로세스 수명 동안 기억하고(재설치하면 프로세스가 새로 뜸), 읽기 실패(0)는 캐시하지 않습니다. 테스트: `v0142Audit` 3.
8. **저장 공간 정리의 NOFOLLOW·디렉터리 안전 점검** (`UpdateStorage.scan` · `clean`): 임시 디렉터리 실동작 테스트로 심볼릭 링크(0바이트로 세고 링크만 unlink, 대상 보존) · 디렉터리 이름의 `.idsig`(건너뜀) · `cache/updates` 자체가 링크(아무것도 안 함) · 안전하지 않은 대기 이름(아무것도 보호하지 않음)을 고정했습니다. 테스트: `v0142Features` feature 1.
9. **무작위 대조** (`v0142Audit` 7): 3,000건씩 두 번 — 분류 합계 = `failureCount`, `summaryCategoryLine` 0건 분류 없음, `toggleClassFilter` 왕복, 바로가기 예산·중복·1건 이상·양쪽 교대 불변식을 확인했습니다.

### 검증

- `sh tests/run-tests.sh`: **5839 체크** 통과 (v0.1.41 5757 + v0.1.42 82체크: `v0142Features` · `v0142Audit` · `v0142Release`).
- `zipalign -c 4` 통과, `apksigner verify --verbose --print-certs`: v3-only · 기존 서명키 `1388fdf8…b38219`.
- `aapt dump badging`: `versionCode 52` · `versionName 0.1.42` · 권한 8개(추가 없음) · 리시버 0개.
- APK `NextStop-0.1.42.apk`: **699,547 바이트**(`699.55 KB` · `0.70 MB`) · SHA-256 `26804b95941992f43631d10a271dfeae305fe17ddd2b2610c4eaaad1af894bad` · `/workspace/downloads/NextStop-0.1.42.apk`·`.apk.sha256` 복사 · `sha256sum -c` OK. 라이브 실측(2026-12-30): 실제 GitHub 302 `Location` 949자(서명 쿼리 824자) · `fetchLatest` ok(v0.1.42 · 589 ms) · 자산 699,547 B · digest 일치 · `.sha256` 86 B 일치 · `downloadVerified` 699,547 B · 338 ms · 재시도 0회 · 진행 이벤트 44회 → 낭독 키 12구간 · `.part` 미잔존 · sha 일치. 상세는 `docs/releases/v0.1.42.md`.

### v0.1.43 후보 (다음 버전)
1. **실시간 열차 도착 · 환승 경로 안내**: 공공데이터포털 인증키가 입력된 경우에만 열차 도착 API로 남은 정거장을 실제 위치 기준으로 보여 주고, 환승 노선의 다음 열차를 한 줄로 덧붙입니다(키 없으면 현 시간 비례 추정 유지).
2. **실기기 검증 1차(OPD2515 · iPhone · 360dp 폰)**: 저장 공간 정리 줄·원탭 정리 · TLS 칩 · 분류 칩 다시 탭 해제 · [기록 요약] 바로가기 · 대기 APK 사전 안내를 실기기에서 확인합니다.
3. **진단 보고서에 대기 APK 정보·호환성 안내 한 줄 추가**: PadGuard v0.3.15처럼 진단 보고서에도 `대기 APK 정보 · versionCode … · minSdk …`와 사전 안내를 남겨 지원 문의에 함께 쓰게 합니다.

## v0.1.41 — 2026-12-30

`versionCode 51` · `versionName 0.1.41` · 같은 서명키(v3-only)와 같은 8개 권한(추가 0 · 새 리시버 0). README 6개 언어(한국어 우선). (51번째 릴리스: **확인·다운로드 기록 필터를 ui prefs에 기억**하고 시작 시 1회 정리·이전(`update_history_filter` · `download_history_filter` · `migrateStoredFilter` · `cleanUpdateFilterPrefs` — 옛 update prefs `download_filter`도 이전) + **확인 기록 10건 카드 6건 이상 기본 5건 접힘 + [자세히 보기]**(`COLLAPSED_VISIBLE_RECORDS` · `MIN_COLLAPSE_RECORDS` · `visibleRecords` · `toggleA11y`) + **[기록 요약] 필터 상태 줄(`필터 선택: …`)과 분류 바로가기 버튼(최대 2개, 전체 ≤6버튼)**(`filterStateLine` · `DownloadHistory.filterStateLine` · `visibleCategoryFilters` · `filterShortcutLabel` · 4인자 `summaryDialogBody` · `SUMMARY_MAX_FILTER_SHORTCUTS`) + **[진단 공유] 머리말 effectiveFilter 정합** + **[되돌리기] 확인 창 재생성 유지**(`undoDialogKind` · `dialogDismissHook` · `canUndo` · `UpdateCenter.undoableCheckCount`/`undoableDownloadCount` · `restoreUndoDialogAfterRecreate`) + 교차 패치(PayCal v0.6.8 · PadGuard v0.3.14 · PadRemote v0.1.40 · PadFont v1.3.21) + 심층 감사(재생성 뒤 되돌리기 창 소실 · 사라진 분류 필터의 유령 0 상태 줄 · 옛 필터 이전 우선순위 · 0건 분류 바로가기 버튼 · 무작위 2,000건×2 대조) · 회귀 테스트 5757 체크 PASS · 문서 6개 언어 갱신)

### 필수 구현 1 — 확인·다운로드 기록 필터 prefs 기억 + 시작 시 1회 정리·이전 (`UpdateHistory` · `DownloadHistory` · `UpdateCenter` · `MainActivity`)

1. **`UpdateHistory.PREF_FILTER = "update_history_filter"` · `DownloadHistory.PREF_FILTER = "download_history_filter"` · `MAX_FILTER_CHARS = 16`** — 선택한 필터를 공유 "ui" 저장소에 기억해 앱을 다시 열어도 고른 칩이 유지됩니다. v0.1.40까지 update prefs의 `download_filter`에 있던 받기 이력 필터는 시작 시 한 번만 ui prefs로 옮기고 옛 키를 지웁니다.
2. **`isValidFilter(String)` · `sanitizeStoredFilter(String)` · `migrateStoredFilter(Object)` (확인 7키 · 다운로드 9키)** — 정확한 유효 키만 통과시키고, 앞뒤 공백이 붙은 유효 키(`" http5xx "`)는 정확한 키로 한 번만 이전하며, 문자열이 아니거나 모르는 값(옛 `failure` 포함)·길이 초과는 빈 문자열을 돌려줘 지웁니다. `normalizeFilter`도 빈 값·16자 초과를 전체로 봅니다.
3. **`MainActivity.cleanUpdateFilterPrefs()` · `saveHistoryFilter(prefKey, filter)`** — `onCreate`에서 `cleanOrphanAccordionPrefs()` 뒤에 두 필터 pref를 1회 정리·이전하고, 첫 생성(state 없음)이면 저장된 확인 필터를 되살립니다. 칩 선택·`effectiveFilter` 복귀·[기록 비우기]·[받기 이력 비우기] 때 저장하고, 비우기는 `전체`로 되돌리며 접힘 pref도 함께 지웁니다.
4. **`UpdateCenter.downloadFilter` · `setDownloadFilter`** — 받기 이력 필터의 저장 위치를 ui prefs(`download_history_filter`)로 옮기고 `SafePrefs`로 타입 안전하게 읽습니다. 옛 `KEY_DOWNLOAD_FILTER("download_filter")`는 이전·정리용으로만 남깁니다.

### 필수 구현 2 — 확인 기록 10건 카드 6건 이상 기본 5건 접힘 + [자세히 보기] (`UpdateHistory` · `MainActivity`)

1. **`UpdateHistory.COLLAPSED_VISIBLE_RECORDS = 5` · `MIN_COLLAPSE_RECORDS = 6` · `collapsible` · `visibleRecords` · `toggleLabel` · `toggleA11y`** — 필터 결과가 6건 이상이면 접힌 상태로 최신 5건만 그리고 `[자세히 보기]`/`[접기]` 토글(48dp)로 최대 10건을 펼칩니다. 5건 이하는 그대로 전부 보입니다(v0.1.32의 3건 이상·최신 1건 접힘에서 변경).
2. **`MainActivity` 렌더** — `historyCollapsible`을 필터 결과(`shownHistory`)로 판단해 접을 수 없게 되면 `open.update_history` pref를 지우고, `visibleRecords(shownHistory, !historyCollapsible || histOpen)`로 그리고 `toggleA11y`를 TalkBack 설명으로 씁니다.

### 필수 구현 3 — [기록 요약] 필터 상태 줄 · 분류 바로가기(최대 2개, 전체 ≤6버튼) · [진단 공유] effectiveFilter 정합 (`UpdateHistory` · `DownloadHistory` · `MainActivity`)

1. **`UpdateHistory.filterStateLine` · `DownloadHistory.filterStateLine(filter, records)`** — `필터 선택: 전체 4` · `필터 선택: HTTP 5xx 1` 상태 줄을 **실제 적용 필터(`effectiveFilter`) 위에서** 만듭니다. 기록이 없으면 빈 문자열입니다.
2. **4인자 `UpdateHistory.summaryDialogBody(checks, downloads, checkFilter, downloadFilter)`** — 확인 블록과 다운로드 블록의 성공률 추세 줄 아래·`최신 … 실패` 줄 위에 각각 `필터 선택: …` 상태 줄을 넣습니다(필터 인자가 null이면 기존 2인자 본문과 같음).
3. **`visibleCategoryFilters(records)` · `filterShortcutLabel(filter, records)`** — 최근 10건 창에서 1건 이상 있는 실패 분류만 칩 순서대로 돌려주고, `확인 · HTTP 5xx 1` · `다운로드 · 체크섬 파일 손상 1` 바로가기 이름을 만듭니다(0건 분류는 빈 문자열).
4. **`MainActivity.showUpdateSummaryDialog` · `SUMMARY_MAX_FILTER_SHORTCUTS = 2`** — `effectiveFilter`로 상태 줄을 만들고, 1건 이상인 실패 분류(확인 → 다운로드 순)의 바로가기 버튼을 최대 2개, 버튼 합계 6개(복사·지우기·바로가기·공유·확인) 이하로 제한해 넣습니다. 누르면 그 필터를 켜고 저장하며 기록 영역(`open.update_records`)을 펼쳐 카드에서 걸러진 기록을 보여 줍니다. `[공유]`는 음성 버튼으로 옮겼습니다.
5. **[진단 공유] 머리말** — `diagShareBody`가 `filterStateLine(effectiveFilter(filter, records), records)`를 쓰고, 비어 있지 않은 기록 판정도 최신 10건 창(`validCount`) 기준으로 맞춰 사라진 분류의 유령 선택이 머리말에 남지 않습니다.

### 필수 구현 4 — [되돌리기] 확인 창 재생성 유지 (`MainActivity` · `UpdateCenter` · `UpdateHistory` · `DownloadHistory`)

1. **`undoDialogKind` ("check" · "download" · "") · `dialogDismissHook`** — `onSaveInstanceState`에 떠 있는 [되돌리기] 확인 창 종류를 저장하고, `presentDialog`가 다이얼로그가 어떤 이유로든(버튼·뒤로·바깥 탭·교체) 닫힐 때 한 번 실행할 훅을 기억해 `undoDialogKind`를 비웁니다.
2. **`restoreUndoDialogAfterRecreate()`** — `onCreate(state != null)`에서 `render()` 뒤에 실행해, 저장된 종류의 1회용 보관분이 아직 쓸 수 있을 때만 `showUndoClearCheckDialog`/`showUndoClearDownloadDialog`를 다시 띄웁니다. 테마·언어 전환의 `recreate()`나 시스템 재생성 뒤에도 되돌리기를 이어 갈 수 있습니다.
3. **`UpdateHistory.canUndo(stashRaw, count, storedRaw)` · `DownloadHistory.canUndo` · `UpdateCenter.undoableCheckCount` · `undoableDownloadCount`** — 보관분이 남아 있고(count > 0) 그사이 새 기록이 저장되지 않았을 때만 참(undoClear*의 가드와 같은 조건). 잠금 안에서 보관분과 저장 이력을 같은 순간에 봅니다.

### 교차 패치 (`PayCal v0.6.8` · `PadGuard v0.3.14` · `PadRemote v0.1.40` · `PadFont v1.3.21`)

- 확인·다운로드 기록 필터 prefs 기억·시작 시 1회 정리·이전(`update_history_filter` · `download_history_filter` · `migrateStoredFilter` · `cleanUpdateFilterPrefs`) · 확인 기록 6건 이상 기본 5건 접힘(`COLLAPSED_VISIBLE_RECORDS`) · [기록 요약] 필터 상태 줄·분류 바로가기(`filterStateLine` · `visibleCategoryFilters` · `filterShortcutLabel` · 전체 ≤6버튼) · [진단 공유] effectiveFilter 정합 · [되돌리기] 확인 창 재생성 유지(`undoDialogKind` · `canUndo`).
- 기존 UI 규칙 유지: 아코디언 헤더 전체 48dp 터치(원래 `?` 토글 없음), 순수 `#FFFFFF`/`#000000` 단색(그라데이션 0%), 날짜·시간·숫자 직접 편집·범위 밖 차단, 십진 `KB`/`MB`만 사용, 실제 GitHub 302 `Location` 통과 라이브 검증 유지, 새 다이얼로그 0개(계약 4/4/4/1/4/4 유지).

### 심층 감사에서 재현 · 수정한 결함

1. **화면 재생성 뒤 [되돌리기] 확인 창 소실** (`MainActivity.showUndoClearCheckDialog` · `showUndoClearDownloadDialog` · `restoreUndoDialogAfterRecreate` · `UpdateCenter.undoableCheckCount`/`undoableDownloadCount`): 1회용 보관분은 정적 volatile이라 살아남았지만 테마·언어 전환의 `recreate()`나 시스템 재생성 뒤에는 되돌리기 창이 다시 뜨지 않아 보관분이 쓰이지 못하고 사라졌습니다 → `undoDialogKind`를 인스턴스 상태에 저장하고 `dialogDismissHook`으로 닫힐 때 비우며, `canUndo`가 참일 때만 다시 띄웁니다. 테스트: `v0141Features` feature 4 · `v0141Audit` 2/2b/6.
2. **사라진 분류 필터의 유령 `0` 상태 줄** (`UpdateHistory.filterStateLine` · `DownloadHistory.filterStateLine` · `diagShareBody`): 상태 줄이 넘겨받은 필터 값을 그대로 써서, 최근 10건 창에서 분류가 밀려난 필터(예: `HTTP 5xx` 기록이 없음)로 요약·공유를 만들면 `필터 선택: HTTP 5xx 0`이 찍혔습니다 → 두 `filterStateLine`이 `effectiveFilter`를 적용하고, `diagShareBody`·4인자 `summaryDialogBody`가 같은 값을 씁니다. 테스트: `v0141Features` feature 3 · `v0141Audit` 1/1b.
3. **옛 `download_filter` 이전 우선순위** (`MainActivity.cleanUpdateFilterPrefs`): ui pref `download_history_filter`에 손상된 값이 있을 때 스냅샷에 키가 있다는 이유만으로 옛 update prefs의 멀쩡한 `download_filter`를 이전하지 않고 옛 키만 지워 선택이 전체로 떨어졌습니다 → `uiDownload`(migrate 결과)가 빈 경우에만 옛 값을 이전합니다. 테스트: `v0141Audit` 3.
4. **0건 분류 바로가기 버튼** (`UpdateHistory.filterShortcutLabel` · `DownloadHistory.filterShortcutLabel`): 분류 건수가 0인 필터로도 `확인 · HTTP 5xx 0` 버튼 이름이 만들어졌습니다 → 0건이면 빈 문자열을 돌려줘 바로가기 버튼이 생기지 않습니다. 테스트: `v0141Features` feature 3 · `v0141Audit` 4.
5. **요약·공유 상태 줄의 10건 창 정합** (`UpdateHistory.diagShareBody`): non-null 기록 존재를 따로 세던 루프를 `validCount`(최신 10건 창) 기준으로 맞춰, 창 밖 기록 때문에 빈 머리말 조각이 붙지 않게 했습니다. 테스트: `v0141Audit` 1b.
6. **무작위 대조** (`v0141Audit` 5/5b): 2,000건씩 두 번 — `visibleCategoryFilters` 합계 = `failureCount`, 바로가기·상태 줄 = `chipLabel(effectiveFilter)`, 확인 기록 접힘 5/10행, 유효 키·공백 이전 왕복을 확인했습니다.

### 검증

- `sh tests/run-tests.sh`: **5757 체크** 통과 (v0.1.40 5697 + v0.1.41 60체크: `v0141Features` · `v0141Audit` · `v0141Release`).
- `zipalign -c 4` 통과, `apksigner verify --verbose --print-certs`: v3-only · 기존 서명키 `1388fdf8…b38219`.
- `aapt dump badging`: `versionCode 51` · `versionName 0.1.41` · 권한 8개(추가 없음) · 리시버 0개.
- APK `NextStop-0.1.41.apk` 바이트 · SHA-256 · 라이브 `AppUpdater` 실측은 `docs/releases/v0.1.41.md` 검증 절에 기록.

### v0.1.42 후보 (다음 버전)
1. **실시간 열차 도착 · 환승 경로 안내**: 공공데이터포털 인증키가 입력된 경우에만 열차 도착 API로 남은 정거장을 실제 위치 기준으로 보여 주고, 환승 노선의 다음 열차를 한 줄로 덧붙입니다(키 없으면 현 시간 비례 추정 유지).
2. **실기기 검증 1차(OPD2515 · iPhone · 360dp 폰)**: 필터 prefs 기억·이전 · 확인 기록 5건 접힘 · [기록 요약] 필터 상태 줄과 바로가기 버튼 · [되돌리기] 창 재생성 유지를 실기기에서 확인합니다.
3. **저장 공간 정리 안내**: 받아 둔 업데이트 파일과 오래된 `.idsig`/`.part` 잔존 용량을 십진 KB·MB로 보여 주고 원탭 정리를 돕습니다.

## v0.1.40 — 2026-12-30

`versionCode 50` · `versionName 0.1.40` · 같은 서명키(v3-only)와 같은 8개 권한(추가 0 · 새 리시버 0). README 6개 언어(한국어 우선). (50번째 릴리스: 지운 기록 **1회 [되돌리기]**([기록 비우기]·[받기 이력 비우기] 직후 `[되돌리기]`/`[닫기]` 확인 창 · `CHECK_HISTORY_LOCK` · 정적 volatile 보관 · `undoClearCheckHistory` · `undoClearDownloadHistory` · `clearUndoTitle`·`clearUndoBody`·`undoDoneToast`) + **[기록 요약] 확인·다운로드 실패 분류 줄**(`summaryCategoryLine` · `failureCount` · `categoryCountsLine` — 1건 이상 분류만 축약해 360dp 예산) + **HTTP 5xx · 4xx · 차단 전용 다음 행동 + 분류 이름 라벨 통일**(`ACTION_HTTP_5XX` · `ACTION_HTTP_4XX` · `ACTION_BLOCKED` · `failureLabelWithClass` · `detailTitle`·`detailMessage` 분류 이름) + **설치 직전 호환성 검사**(`InstallCheck` · `installCompatibility` · `AppUpdater.InstallArchive`·`InstallArchiveCache` · `UpdateCenter.pendingInstallArchive`·`installedSignerFingerprints`·`installedVersionCode` — `PendingMetaCache`·`SignerCache`와 아카이브 1회 읽기 공유) + **다운로드 10건 카드 5건 기본 접힘 + [자세히 보기]**(`COLLAPSED_VISIBLE_RECORDS` · `MIN_COLLAPSE_RECORDS` · `collapsible` · `visibleRecords` · `toggleLabel` · `toggleA11y` · `update_dl_history_open`) + 교차 패치(PayCal v0.6.7 · PadGuard v0.3.13 · PadCTS v1.3.22 · PadRemote v0.1.39) + 심층 감사(400자 상세 기준 분류 · 잠금 직렬화 · NOFOLLOW 캐시 · 창 정합 · 무작위 대조 2,000회) · 회귀 테스트 5697 체크 PASS · 문서 6개 언어 갱신)

### 필수 구현 1 — 지운 기록 1회 [되돌리기] + [기록 요약] 실패 분류 줄 (`UpdateCenter` · `MainActivity` · `UpdateHistory` · `DownloadHistory`)

1. **`clearCheckHistory` · `clearDownloadHistory` 1회용 보관** — 각 잠금(`CHECK_HISTORY_LOCK` · `DOWNLOAD_HISTORY_LOCK`) 안에서 지우기 직전 저장 원문과 건수를 정적 `volatile`(`clearedCheckSnapshot`/`clearedCheckCount` · `clearedDownloadSnapshot`/`clearedDownloadCount`)에 보관합니다(액티비티 필드가 아닌 정적 보관이라 회전·재생성 뒤에도 1회 복원 가능, prefs에는 쓰지 않음).
2. **`undoClearCheckHistory` · `undoClearDownloadHistory`** — 보관분을 첫 호출에서 비우며, 그사이 새 기록이 들어왔으면 덮어쓰지 않고 0을 돌려줍니다. 두 함수와 작업 스레드의 확인 기록 append 3곳(`UpdateHistory.append(historyRaw(app), …)`)은 모두 `CHECK_HISTORY_LOCK`으로 직렬화해 [기록 비우기] 직후 끝난 확인이 지운 기록을 되살리거나 되돌리기와 섞이지 않습니다.
3. **`[되돌리기]`/`[닫기]` 확인 창 — `showUndoClearCheckDialog` · `showUndoClearDownloadDialog`** — `[기록 비우기]`·`[받기 이력 비우기]` 직후 `확인 기록을 지웠습니다` / `다운로드 기록을 지웠습니다`(`clearUndoTitle`) + `… 기록 N건을 지웠어요. 지금 [되돌리기]를 누르면 지운 기록이 그대로 돌아옵니다(한 번만 되돌릴 수 있어요).`(`clearUndoBody`) 확인 창을 띄웁니다. 되돌리면 `N건을 되돌렸습니다`(`undoDoneToast`), 복원할 것이 없으면 `되돌릴 기록이 없어요.`(`undoNoneToast`) 토스트를 보여 줍니다.
4. **[기록 요약] 실패 분류 줄 — `UpdateHistory.summaryCategoryLine` · `DownloadHistory.summaryCategoryLine` · `failureCount`** — 요약 본문의 `최신 확인 실패`·`최신 다운로드 실패` 줄 아래에 `확인 실패 분류 · HTTP 5xx 1 · 시간 초과 1` / `다운로드 실패 분류 · HTTP 5xx 1 · 체크섬 파일 손상 1`처럼 **1건 이상인 분류만** 칩 순서대로 축약해 붙입니다(실패가 없으면 생략, 360dp·1.15×에서 확인 줄 2줄·다운로드 줄 4줄 안). 0건까지 적는 `categoryCountsLine`는 진단 공유용으로 남깁니다.

### 필수 구현 2 — HTTP 5xx·4xx·차단 전용 다음 행동 + 분류 이름 라벨 통일 (`UpdateHistory` · `DownloadHistory`)

1. **`ACTION_HTTP_5XX` · `ACTION_HTTP_4XX` · `ACTION_BLOCKED`** — 다운로드 실패의 다음 행동을 `서버가 잠시 응답하지 않았어요(HTTP 5xx). 잠시 뒤 [다시 받기]를 눌러 주세요.`(500~599) · `요청한 파일을 찾을 수 없거나 요청이 거부됐어요(HTTP 4xx). 릴리스 페이지에서 다시 받아 주세요.`(403 아닌 4xx) · `안전하지 않은 주소로 판단해 멈췄어요. 릴리스 페이지에서 직접 받아 주세요.`(리다이렉트 차단·허용되지 않은 받기 주소)로 나눴습니다. `ACTION_HTTP_RETRY`·`ACTION_HTTP_REFUSED`는 없앴습니다.
2. **`UpdateHistory.ACTION_HTTP_5XX`** — 확인 실패가 HTTP 500~599이면 `서버가 잠시 응답하지 않았어요(HTTP 5xx). 잠시 뒤 [업데이트 확인]을 눌러 주세요.` 안내를 붙입니다.
3. **분류 이름 라벨 통일 — `DownloadHistory.detailTitle` · `detailMessage` · `failureLabelWithClass`** — HTTP 5xx 실패 제목은 상태 코드 하나 대신 `받기 실패 상세 · HTTP 5xx`로, 상세 결과 줄은 `결과 · 실패 · HTTP 5xx` · `결과 · 실패 · 저장 공간 부족` · `결과 · 실패 · 그 밖의 실패`처럼 분류 이름을 병기하며, 최신 실패 라벨은 `HTTP 5xx · HTTP 503` · `그 밖의 실패 · HTTP 404`처럼 분류 이름을 앞에 붙입니다(이미 분류 이름으로 시작하면 `HTTP 403` · `저장 공간 부족` · `시간 초과 (16초 예산)` 중복 없음).
4. **400자 상세 기준 분류 감사** — 확인 기록 `failureClassOf` · `nextAction` · `detailTitle` · `detailA11y` · `line` · `checkFailureSummary`와 다운로드 `failureClassOf` · `nextAction` · `reason` · `countReasonLabel`이 120자 카드 오류가 아니라 최대 400자 상세(`detail`)를 먼저 분류합니다(`failureReasonDetail` · `httpStatusDetail`). 130자 접두 뒤의 `HTTP 503`·시간 초과·오프라인도 올바른 칩·다음 행동을 받습니다.

### 필수 구현 3 — 설치 직전 호환성 검사 + 아카이브 1회 읽기 공유 (`InstallCheck` · `AppUpdater` · `UpdateCenter` · `MainActivity`)

1. **`InstallCheck`**(순수 Java) — `normalizeFingerprints` · `sameSigners` · `signersCoverInstalled`(v3 키 회전 계보 허용) · `isDowngrade` · `check`(패키지 불일치 · 서명 불일치 · 다운그레이드 · 알 수 없는 값은 막지 않음) · `titleText` · `messageText` · `statusText`.
2. **`AppUpdater.InstallArchive` · `InstallArchiveCache`** — 대기 APK 아카이브의 패키지명(255자 상한)·정규형 서명 이력 지문·버전 코드를 `SignerCache.cacheKey`(경로·NOFOLLOW 크기·수정 시각)로 기억합니다(`matches`/`value`/`store`/`clear`, `hits`/`misses`). 심볼릭 링크·디렉터리·0바이트·null은 거부하고 기억한 값을 지웁니다.
3. **`UpdateCenter.readPendingArchive` · `PendingArchive.install` · `pendingInstallArchive` · `installedSignerFingerprints` · `installedVersionCode`** — 한 번의 `getPackageArchiveInfo(GET_SIGNING_CERTIFICATES)` 결과로 서명 캐시·메타 캐시·설치 캐시를 함께 채우고, `pendingInstallArchive`는 캐시 적중이면 아카이브를 다시 읽지 않습니다. 세 캐시는 `PENDING_CLEAR`·SHA 불일치 삭제·`[파일 지우기]`·다운로드 성공·링크 거부에서 함께 비웁니다.
4. **`MainActivity.installCompatibility` · `showInstallBlockedDialog`** — `launchPendingInstall`이 서명 불일치 확인 뒤 `installCompatibility(pending)`가 `OK`가 아니면 카드 상태 줄(`InstallCheck.statusText`)과 `업데이트를 설치할 수 없어요` 다이얼로그로 이유를 설명하고 설치 화면을 열지 않습니다. `[그래도 설치 시도]` 강제 경로는 그대로입니다.

### 필수 구현 4 — 다운로드 10건 카드 5건 기본 접힘 + `[자세히 보기]` (`DownloadHistory` · `MainActivity`)

1. **`DownloadHistory.COLLAPSED_VISIBLE_RECORDS = 5` · `MIN_COLLAPSE_RECORDS = 6` · `collapsible` · `visibleRecords` · `toggleLabel` · `toggleA11y`** — 필터 결과가 6건 이상이면 접힌 상태로 최신 5건만 그리고 `[자세히 보기]`/`[접기]` 토글(48dp)로 최대 10건을 펼칩니다. 5건 이하는 그대로 전부 보입니다.
2. **`MainActivity.KEY_DOWNLOAD_HISTORY_OPEN = "update_dl_history_open"`** — 펼침 상태는 ui prefs 일반 키(`open.` 접두 아님 — 아코디언 고아 정리 대상 아님)에 기억하고, 접을 수 없게 되거나 `[받기 이력 비우기]` 때 지웁니다.

### 교차 패치 (`PayCal v0.6.7` · `PadGuard v0.3.13` · `PadCTS v1.3.22` · `PadRemote v0.1.39`)

- 지운 기록 1회 `[되돌리기]` 확인 창(`undoClearCheckHistory` · `undoClearDownloadHistory` · `clearUndoTitle` · `clearUndoBody` · `CHECK_HISTORY_LOCK`) · `[기록 요약]` 실패 분류 줄(`summaryCategoryLine`) · HTTP 5xx·4xx·차단 전용 다음 행동(`ACTION_HTTP_5XX` · `ACTION_HTTP_4XX` · `ACTION_BLOCKED` · `failureLabelWithClass`) · 설치 직전 호환성 검사(`InstallCheck` · `InstallArchiveCache` · `installCompatibility`) · 다운로드 기록 5건 기본 접힘(`COLLAPSED_VISIBLE_RECORDS`).
- 기존 UI 규칙 유지: 아코디언 헤더 전체 48dp 터치(원래 `?` 토글 없음), 순수 `#FFFFFF`/`#000000` 단색(그라데이션 0%), 날짜·시간·숫자 직접 편집·범위 밖 차단, 십진 `KB`/`MB`만 사용, 새 다이얼로그 0개(계약 4/4/4/1/4/4 유지).

### 심층 감사에서 재현 · 수정한 결함

1. **400자 상세 분류 누락** (`UpdateHistory.failureClassOf` · `nextAction` · `detailTitle` · `detailA11y` · `line` · `checkFailureSummary`, `DownloadHistory.failureClassOf` · `nextAction` · `reason` · `countReasonLabel`): 120자 카드 오류(`sanitizeError`)에서만 분류해 130자 접두 뒤의 `HTTP 503`·시간 초과·오프라인이 `그 밖의 실패`·빈 다음 행동·`알 수 없는 오류`로 떨어졌습니다 → `failureReasonDetail`·`httpStatusDetail`(400자 상세)로 분류합니다. 테스트: `v0140Audit` 130자 접두 + `HTTP 503` → `http5xx`·`ACTION_HTTP_5XX`·`HTTP 5xx · HTTP 503`.
2. **확인 기록 append와 [기록 비우기]/[되돌리기] 경합** (`UpdateCenter.startCheck` 3곳 · `clearCheckHistory` · `undoClearCheckHistory`): 잠금 없이 읽기-수정-쓰기가 겹쳐 지운 직후 끝난 확인이 지운 기록을 되살리거나 되돌리기 목록과 섞일 수 있었습니다 → `CHECK_HISTORY_LOCK`으로 직렬화했습니다. 테스트: `v0140Audit` 동기화 5곳·append 3곳 계약.
3. **되돌리기 보관분이 회전에 사라지는 것** (`clearedCheckSnapshot` 등): 액티비티 인스턴스 필드면 회전·재생성으로 1회 되돌리기가 불가능해집니다 → 정적 `volatile` 보관으로 바꿔 잠금 안에서 읽고 씁니다(첫 호출에서 소비). 테스트: `v0140Audit` 소스 계약.
4. **지우기 직전 화면 사본 대신 저장 원문에서 스냅샷** (`clearCheckHistory` · `clearDownloadHistory`): 워커가 방금 넣은 기록이 화면 사본에 아직 없을 수 있어, 잠금 안에서 prefs 원문을 읽어 보관합니다(지운 것과 복원하는 것이 정확히 같습니다). 테스트: `v0140Features` `clearedCheckSnapshot = list.isEmpty() ? "" : raw;`.
5. **설치 호환성 검사가 아카이브를 다시 읽을 뻔한 것** (`UpdateCenter.pendingInstallArchive` · `pendingSignerInfo` · `pendingMeta`): 카드의 단일 아카이브 읽기(`readPendingArchive`) 결과에서 `InstallArchive`를 함께 뽑아 `pendingInstallCache`로 공유하고, 캐시 미스일 때만 한 번 읽습니다. 새 다운로드 성공·PENDING_CLEAR·[파일 지우기]·SHA 불일치 삭제에서 세 캐시를 함께 비웁니다. 테스트: `v0140Features` 소스 계약·캐시 fs 테스트.
6. **다운로드 접힘 상태 키가 아코디언 정리에 지워질 뻔한 것** (`MainActivity.KEY_DOWNLOAD_HISTORY_OPEN`): `open.`/`help.` 접두를 쓰면 `AccordionPrefs.staleKeys`가 모르는 키로 삭제합니다 → 접두 없는 일반 키 `update_dl_history_open`으로 두고 [받기 이력 비우기] 때 직접 지웁니다. 테스트: `v0140Audit` 소스 계약.
7. **차단된 설치까지 설치 화면을 열 수 있던 것** (`MainActivity.launchPendingInstall`): 서명 불일치만 막고 패키지 불일치·다운그레이드는 시스템 설치기에 맡겨 조용히 실패했습니다 → `installCompatibility(pending)`가 `OK`가 아니면 설치 화면을 열지 않고 `업데이트를 설치할 수 없어요` 다이얼로그로 설명합니다(`[그래도 설치 시도]`는 유지). 테스트: `v0140Audit` 순서·`return;` 계약.
8. **요약 분류 합계와 실패 수 불일치 여지** (`UpdateHistory.failureCount` · `DownloadHistory.failureCount` · `summaryCategoryLine`): 무작위 2,000건씩 대조해 분류 합계 = 실패 수, 성공+실패 = 전체, 요약 줄에 0건 분류 없음, 접힘/펼침 행 수 `min(5,n)`/`min(10,n)`을 확인했습니다. 테스트: `v0140Audit`.

### 검증

- `sh tests/run-tests.sh`: **5697 체크** 통과 (v0.1.39 5618 + v0.1.40 79체크: `v0140Features` · `v0140Audit` · `v0140Release`).
- `zipalign -c 4` 통과, `apksigner verify --verbose --print-certs`: v3-only · 기존 서명키 `1388fdf8…b38219`.
- `aapt dump badging`: `versionCode 50` · `versionName 0.1.40` · 권한 8개(추가 없음) · 리시버 0개.
- APK `NextStop-0.1.40.apk` 바이트 · SHA-256 · 라이브 `AppUpdater` 실측은 `docs/releases/v0.1.40.md` 검증 절에 기록.

### v0.1.41 후보 (다음 버전)
1. **실시간 열차 도착 · 환승 경로 안내**: 공공데이터포털 인증키가 입력된 경우에만 열차 도착 API로 남은 정거장을 실제 위치 기준으로 보여 주고, 환승 노선의 다음 열차를 한 줄로 덧붙입니다(키 없으면 현 시간 비례 추정 유지).
2. **실기기 검증 1차(OPD2515 · iPhone · 360dp 폰)**: 지운 기록 1회 [되돌리기] 확인 창 · [기록 요약] 실패 분류 줄 · HTTP 5xx/4xx/차단 다음 행동 · 설치 직전 호환성 검사 · 다운로드 5건 접힘을 실기기에서 확인합니다.
3. **확인 기록 필터 상태 줄과 분류 바로가기**: [기록 요약] 본문에 `필터 선택: HTTP 5xx 1` 상태 줄과 분류 건수에서 카드 필터로 바로 넘어가는 바로가기 버튼(최대 2개)을 더합니다(PayCal v0.6.7 패리티).

## v0.1.39 — 2026-12-30

`versionCode 49` · `versionName 0.1.39` · 같은 서명키(v3-only)와 같은 8개 권한(추가 0 · 새 리시버 0). README 6개 언어(한국어 우선). (49번째 릴리스: **확인 기록 최근 10건** 보관(`UpdateHistory.MAX_RECORDS = 10` · `MAX_RAW_CHARS = 16384` · drop-oldest 가드 `toJson` · 기존 5건 데이터 호환) + **확인 기록 실패 분류 필터 칩**(`HTTP 403` · `HTTP 5xx` · `시간 초과` · `오프라인` · `그 밖의 실패`, `FILTER_HTTP_403` · `FILTER_HTTP_5XX` · `FILTER_TIMEOUT` · `FILTER_OFFLINE` · `FILTER_OTHER` · `failureClassOf` · `filterCount` · `filterKeyAt` · `isValidFilterKey` · `visibleFilters` · `effectiveFilter` · `filteredTitle` · `emptyFilterText`, 옛 `failure` 필터는 전체로) + **[진단 공유] 머리말 둘째 줄**(`DownloadHistory.categoryCountsLine` · `UpdateHistory.diagShareDownloadLine` — 다운로드 실패 분류별 건수 · 성공률 추세) + 동료 앱 패리티(**대기 APK 메타 캐시** `AppUpdater.PendingMeta` · `PendingMetaCache` · `UpdateCenter.readPendingArchive`/`PendingArchive`로 서명 캐시와 아카이브 1회 읽기 공유 · **요약 다이얼로그 스크롤 상한** `DialogFit.boxCapPx`로 버튼 5개 세로 열에서도 버튼을 밀어내지 않음 · **빈 기록 고아 칩 방지** `visibleFilters` 정합) + 교차 패치(PadCTS v1.3.21 · PayCal v0.6.6 · PadFont v1.3.18 · PadGuard v0.3.12) + 심층 감사(공유 머리말의 사라진 분류 필터 · 10건 창 밖을 세던 `count`/`toggleA11y`/`filterStateLine` · 빈 기록 고아 칩 · 일시적인 아카이브 읽기 실패 메타 캐시 · 5버튼 요약 다이얼로그 하단 버튼 잘림 · `MAX_RAW_CHARS` 초과 시 이력 전체 폐기 · 잘못된 결과만 있는 목록의 분류 건수) · 회귀 테스트 5618 체크 PASS · 문서 6개 언어 갱신)

### 필수 구현 1 — 확인 기록 10건 보관 + 실패 분류 필터 칩 (`UpdateHistory` · `MainActivity`)

1. **`UpdateHistory.MAX_RECORDS = 10` · `MAX_RAW_CHARS = 16384` · `toJson` drop-oldest 가드** — 최근 5건만 남기던 확인 기록을 최근 10건으로 늘렸습니다(기존 5건 이하 저장 JSON은 그대로 읽힘). 직렬화를 `toJson(List<Record>)` 한 곳으로 모으고, 정제 덕분에 10건 최악치가 상한 안에 넉넉히 들어가지만 예외적으로 넘치면 `while (json.length() > MAX_RAW_CHARS && all.size() > 1)`로 오래된 기록부터 하나씩 떨어뜨려 `parse`가 이력 전체를 버리던 문제를 막습니다.
2. **`failureClassOf(Record)` · `FILTER_HTTP_403`("http403") · `FILTER_HTTP_5XX`("http5xx") · `FILTER_TIMEOUT`("timeout") · `FILTER_OFFLINE`("offline") · `FILTER_OTHER`("other")** — 확인 기록 필터 칩을 `전체 · 성공 · HTTP 403 · HTTP 5xx · 시간 초과 · 오프라인 · 그 밖의 실패` 7키로 넓혔습니다(`filterCount` · `filterKeyAt` · `isValidFilterKey` · `normalizeFilter` · `filterLabel` · `filter` · `count` · `countFilter` · `chipLabel` · `validCount`). 이름 붙은 분류 밖의 모든 실패(보안 연결 실패 · 응답 형식 오류 · 리다이렉트 차단 · 403 아닌 4xx · 알 수 없는 오류)는 `그 밖의 실패`로 보내 실패가 어느 칩에도 속하지 않는 일을 막고, 옛 3번째 칩 값 `failure`는 알 수 없는 값과 같이 `전체`로 봅니다. 모든 집계는 최신 `MAX_RECORDS`(10)건 창만 봅니다.
3. **`visibleFilters(records, selected)` · `effectiveFilter(saved, records)` · `filteredTitle(filter, records)` · `emptyFilterText`** — 카드에는 `전체 · 성공`과 1건 이상 있는 실패 분류(그리고 기록이 1건 이상일 때 선택된 칩)만 그리고, 저장된 분류 필터의 기록이 최근 10건 창에서 사라지면 `전체`로 돌아가 새 기록을 숨기지 않습니다. 빈 기록에서는 복원된 분류 필터가 있어도 분류 칩을 넣지 않아 고아 칩이 보이지 않습니다. 제목은 전체면 `확인 기록 (최근 N건)`, 분류 필터면 `확인 기록 · HTTP 403 1건 / 전체 10건`입니다.
4. **[진단 공유] 머리말 둘째 줄 — `DownloadHistory.categoryCountsLine(records)` · `UpdateHistory.diagShareDownloadLine(downloads)`** — `다운로드 실패 분류: HTTP 403 1 · HTTP 5xx 1 · 시간 초과 0 · 체크섬 불일치 0 · 체크섬 파일 손상 0 · 저장 공간 부족 0 · 그 밖의 실패 1 · 성공률 추세 · 이전 4건 0% → 최신 1건 100% (상승)` 줄을 첫 머리말 아래에 붙입니다(다운로드 기록이 없으면 생략 · 실패가 없으면 `실패 없음` · 추세는 2건 미만이면 생략). 빈 목록·잘못된 결과만 있는 목록은 빈 문자열입니다.

### 필수 구현 2 — 동료 앱 패리티 (`AppUpdater` · `UpdateCenter` · `DialogFit` · `MainActivity`)

1. **`AppUpdater.PendingMeta` · `PendingMetaCache`** — 대기 APK의 매니페스트 메타(버전 이름·버전 코드·minSdk·바이트 크기)를 경로 · NOFOLLOW 크기 · 수정 시각 키로 기억합니다(`matches` · `meta` · `store` · `clear`, `hits`/`misses`). 링크·디렉터리·특수 파일·0바이트와 파싱된 값이 없는 메타(일시적 읽기 실패)는 캐시하지 않고 기억한 값을 지웁니다.
2. **`UpdateCenter.readPendingArchive` · `PendingArchive`** — `PackageManager.getPackageArchiveInfo(..., GET_SIGNING_CERTIFICATES)` **한 번**으로 서명 지문 · 서명 일치 상태 · 매니페스트 메타를 함께 읽어 `pendingSignerCache`와 `pendingMetaCache`가 나눠 씁니다. 카드 한 번 그리기에 아카이브를 두 번 읽던 경로가 **렌더 첫 회 1회, 이후 재그리기 0회**로 줄었고, `PENDING_CLEAR` · SHA 불일치 삭제 · `[파일 지우기]` · 다운로드 성공에서 두 캐시를 함께 비웁니다.
3. **`DialogFit.boxCapPx(measureCapPx, chromePx, scrollMaxPx)` · `DialogBox.onMeasure`** — 상자 높이 상한을 예산(85%)과 (고정 영역 + 스크롤 최대 높이) 중 큰 쪽으로 잡습니다. 버튼이 5개 이상 세로로 쌓이는 `[기록 요약]` 다이얼로그처럼 고정 영역 + 최소 스크롤(72dp 바닥)이 85% 예산을 넘으면 예산에서 상자를 자르면 하단 버튼이 밀리므로, 그때만 고정 영역 + 최소 스크롤까지 늘려 버튼을 지키고 본문만 스크롤합니다. 스크롤 영역 자신의 위아래 여백도 고정 높이에 포함합니다.
4. **기존 UI 규칙 유지** — 아코디언 헤더 전체 48dp 터치(원래 `?` 토글 없음), 순수 `#FFFFFF`/`#000000` 단색(그라데이션 0%), 날짜·시간·숫자 직접 편집·범위 밖 차단, 십진 `KB`/`MB`만 사용, 새 다이얼로그 0개(계약 4/4/4/1/4/4 유지).

### 교차 패치 (`PadCTS v1.3.21` · `PayCal v0.6.6` · `PadFont v1.3.18` · `PadGuard v0.3.12`)

- 확인 기록 실패 분류 필터 칩(HTTP 403 · HTTP 5xx · 시간 초과 · 오프라인 · 그 밖의 실패 · `failureClassOf` · `visibleFilters` · `effectiveFilter`) · 확인 기록 10건(`MAX_RECORDS` · `MAX_RAW_CHARS` · drop-oldest) · `[진단 공유]` 머리말 다운로드 실패 분류별 건수 · 성공률 추세(`categoryCountsLine` · `diagShareDownloadLine`) · 대기 APK 메타 캐시(`PendingMetaCache` · `readPendingArchive` 공유) · 요약 다이얼로그 스크롤 상한(`boxCapPx`) · 빈 기록 고아 칩 방지(`visibleFilters` 정합).

### 심층 감사에서 재현 · 수정한 결함

1. **공유 머리말이 사라진 분류 필터를 그대로 적던 것** (`MainActivity.shareDiagnosticLog`): 카드는 `effectiveFilter`로 전체로 돌아갔는데 `[진단 공유]`는 저장된 `historyFilter`를 정규화만 해 넘겨 `필터 선택: HTTP 403 0`이 적혔습니다 → `effectiveFilter(historyFilter, shareHist)`를 넘깁니다. 테스트: 사라진 분류 → 전체 2.
2. **10건 창 밖을 세던 확인 기록 집계** (`UpdateHistory.count` · `countFilter` · `toggleA11y` · `filterStateLine`): `filter`는 새 창에서 세는데 나머지 집계는 12건 목록의 창 밖 기록까지 세 칩 건수·접기 안내·필터 선택 줄이 어긋났습니다 → 모두 최신 `MAX_RECORDS`(10)건만 봅니다. 테스트: 12건 목록에서 전체 10 · HTTP 5xx 0 · 토글 10건 · `필터 선택: 전체 10`.
3. **빈 기록에서 복원된 분류 필터의 고아 칩** (`DownloadHistory.visibleFilters` · `UpdateHistory.visibleFilters`): 기록이 비었거나 잘못된 결과만 있을 때 선택된 분류 칩이 `HTTP 403 0`으로 남았습니다 → 유효 기록이 1건 이상일 때만 선택 칩을 넣습니다(기록이 있으면 유지). 테스트: 빈 목록·잘못된 결과만 있는 목록 → `[all, success]`.
4. **일시적인 아카이브 읽기 실패 메타가 캐시에 굳을 수 있던 것** (`AppUpdater.PendingMetaCache.store` · `PendingMeta.parsed`): 아카이브를 잠깐 읽지 못한 결과(0 / "")가 기억되면 다음 렌더에서도 버전·minSdk가 `?`로 남았습니다 → 파싱된 값이 하나도 없는 메타는 캐시하지 않습니다. 테스트: 미파싱 메타 `misses=0` · `meta()` null.
5. **5버튼 요약 다이얼로그 하단 버튼이 85% 예산에서 잘리던 것** (`DialogBox.onMeasure`): 고정 영역(5버튼 세로 열) + 최소 스크롤 높이가 85% 예산을 넘으면 상자를 예산에서 잘라 마지막 버튼이 화면 밖으로 밀렸습니다 → `DialogFit.boxCapPx`로 그때만 고정 영역 + 최소 스크롤까지 늘립니다. 또 스크롤 영역의 위아래 여백을 고정 높이에 넣었습니다. 테스트: `boxCapPx(252, 304, 72)=376` · 360dp 세로 화면에서 5버튼 크롬 > 예산.
6. **`MAX_RAW_CHARS`를 넘는 이력이 통째로 버려지던 것** (`UpdateHistory.append`): 10건 저장 문자열이 상한을 넘으면 다음 `parse`가 손상으로 보고 이력 전체를 버렸습니다 → `toJson` + drop-oldest 가드로 오래된 기록부터 떨어뜨립니다. 테스트: 10건 최악치(따옴표·역슬래시 300회 원문) 왕복 · 길이 ≤ 16,384.
7. **잘못된 결과만 있는 목록을 `실패 없음`으로 보내던 것** (`DownloadHistory.categoryCountsLine`): 결과 코드가 알 수 없는 항목만 있는 목록이 `실패 없음`으로 보였습니다 → 유효한 기록이 없으면 빈 문자열입니다. 테스트: `bogus` 1건 → `""` · 창 밖 시간 초과 0.
8. **대기 APK 카드 한 번 그리기에 아카이브 두 번 읽기** (`UpdateCenter.pendingSignerInfo` · `pendingMeta`): 서명 지문·일치 상태용과 메타용으로 `getPackageArchiveInfo`를 각각 불렀습니다 → `readPendingArchive` 한 번 + `PendingMetaCache`. 테스트: 소스 계약(각 함수에 `getPackageArchiveInfo`·`archiveSignerInfo` 0회 · `readPendingArchive` 1회 호출).

### 검증

- `sh tests/run-tests.sh`: **5618 체크** 통과 (v0.1.38 5539 + v0.1.39 79체크: `v0139Features` · `v0139Audit` · `v0139Release`).
- `zipalign -c 4` 통과, `apksigner verify --verbose --print-certs`: v3-only · 기존 서명키 `1388fdf8…b38219`.
- `aapt dump badging`: `versionCode 49` · `versionName 0.1.39` · 권한 8개(추가 없음) · 리시버 0개.
- APK `NextStop-0.1.39.apk` 바이트 · SHA-256 · 라이브 `AppUpdater` 실측은 `docs/releases/v0.1.39.md` 검증 절에 기록.

### v0.1.40 후보 (다음 버전)
1. **실시간 열차 도착 · 환승 경로 안내**: 공공데이터포털 인증키가 입력된 경우에만 열차 도착 API로 남은 정거장을 실제 위치 기준으로 보여 주고, 환승 노선의 다음 열차를 한 줄로 덧붙입니다.
2. **실기기 검증 1차(OPD2515 · iPhone · 360dp 폰)**: 확인 기록 실패 분류 필터 칩 · 10건 기록 카드 · `[진단 공유]` 둘째 줄 · `[기록 요약]` 스크롤 상한 · 대기 APK 메타 캐시를 실기기에서 확인합니다.
3. **확인·다운로드 기록 되돌리기와 요약 확장**: `[기록 비우기]` 직후 한 번만 되돌리기(`[되돌리기]`/`[닫기]`)와 `[기록 요약]` 본문에 확인·다운로드 실패 분류별 건수 줄을 더합니다.

## v0.1.38 — 2026-12-30

`versionCode 48` · `versionName 0.1.38` · 같은 서명키(v3-only)와 같은 8개 권한(추가 0 · 새 리시버 0). README 6개 언어(한국어 우선). (48번째 릴리스: 다운로드 기록 **최근 10건** 보관(`DownloadHistory.MAX_RECORDS = 10` · `MAX_RAW_CHARS = 16384`, 기존 3건 데이터 호환) + **실패 분류별 필터 칩** 확장(`HTTP 403` · `HTTP 5xx` · `시간 초과` · `체크섬 불일치` · `체크섬 파일 손상` · `저장 공간 부족` · `그 밖의 실패`, `FILTER_HTTP_5XX` · `failureClassOf` · `visibleFilters` · `effectiveFilter` · `filteredTitle`, 최근 실패만 `[다시 받기]` · `newestFailure` · `isNewestFailure`) + **최근 4초 구간 남은 시간**(`UpdateProgress.EtaWindow` · `ETA_WINDOW_MS` · `nowElapsedMs`로 멈춤 반영 · `progressBody`) + **대기 APK 서명 키 캐시**(`AppUpdater.SignerCache` · `isShortFingerprint` · `UpdateCenter.pendingSignerInfo` · 빈 지문 미캐시 · NOFOLLOW) + **[기록 요약] 지우기 바로가기·성공률 추세**(`showGlassDialogExtras` · `[복사]`·`[확인 기록 지우기]`·`[다운로드 기록 지우기]`·`[공유]`·`[확인]` · `DownloadHistory.trendLine` · `UpdateHistory.checkTrendLine` · `summaryDialogBody`) + 교차 패치(PadCTS v1.3.20 · PayCal v0.6.4 · PadGuard v0.3.11 · PadFont v1.3.17) + 심층 감사(사라진 분류 필터가 새 기록을 숨기던 것 · 옛 `failure` 필터 pref · 최신 실패가 아닌 줄의 `[다시 받기]` · 같은 ms 체크섬 실패의 SHA 미비교 · 빈 서명 지문 캐시 · 렌더마다 아카이브 두 번 조회 · `validCount` 일관성) · 회귀 테스트 5539 체크 PASS · 문서 6개 언어 갱신)

### 필수 구현 1 — 다운로드 기록 10건 보관 + 실패 분류별 필터 칩 (`DownloadHistory` · `MainActivity` · `UpdateCenter`)

1. **`DownloadHistory.MAX_RECORDS = 10` · `MAX_RAW_CHARS = 16384`** — 최근 3건만 남기던 받기 이력을 최근 10건으로 늘렸습니다(기존 3건 JSON은 그대로 읽힘). 10건이 최악의 크기(따옴표 80/200자 · 시도 · ms · SHA 앞부분)여도 왕복하도록 저장 문자열 상한을 16,384자로 올렸습니다.
2. **`failureClassOf(Record)` · `FILTER_HTTP_403` · `FILTER_HTTP_5XX` · `FILTER_TIMEOUT` · `FILTER_CHECKSUM` · `FILTER_SHA_ASSET` · `FILTER_SPACE` · `FILTER_OTHER`** — 받기 이력 필터 칩을 `전체 · 성공 · HTTP 403 · HTTP 5xx · 시간 초과 · 체크섬 불일치 · 체크섬 파일 손상 · 저장 공간 부족 · 그 밖의 실패` 9키로 넓혔습니다(`filterCount` · `filterKeyAt` · `isValidFilterKey` · `normalizeFilter` · `filterLabel` · `filter` · `countFilter` · `chipLabel`). 이름 붙은 분류 밖의 모든 실패(오프라인 · TLS · 403 아닌 4xx · 리다이렉트 차단 · 알 수 없는 오류)는 `그 밖의 실패`로 보내 실패가 어느 칩에도 속하지 않는 일을 막고, 취소는 전체에만 듭니다. 옛 3번째 칩 값 `failure`는 알 수 없는 값과 같이 `전체`로 봅니다.
3. **`visibleFilters(records, selected)` · `effectiveFilter(saved, records)` · `filteredTitle(filter, records)`** — 카드에는 `전체 · 성공`과 1건 이상 있는 실패 분류(그리고 선택된 칩)만 그리고, 저장된 실패 분류 필터의 기록이 최근 10건 창에서 사라지면 `전체`로 돌아 새 기록을 숨기지 않습니다. 성공 칩은 0건이어도 선택을 유지하고 빈 기록에서는 복원된 필터를 그대로 둡니다. 제목은 전체면 `받기 이력 (최근 N건)`, 분류 필터면 `받기 이력 · HTTP 403 1건 / 전체 10건`입니다.
4. **최근 실패만 `[다시 받기]` — `newestFailure(records)` · `isNewestFailure(rec, records)`** — 가장 최근 실패 기록에만 `[다시 받기]`를 붙이고 지난 실패는 `[복사]`·`[닫기]`만 둡니다. 결과 · 시각 · 소요 ms · 파일 · 사유 · `shaExpected`/`shaActual`까지 모두 같아야 같은 기록으로 봅니다.

### 필수 구현 2 — 동료 앱 패리티 (`UpdateProgress` · `UpdateCenter` · `AppUpdater` · `UpdateHistory` · `MainActivity`)

1. **최근 4초 구간 남은 시간 — `UpdateProgress.EtaWindow` · `ETA_WINDOW_MS = 4,000` · `ETA_WINDOW_MAX_SAMPLES = 32` · `progressBody`** — 평균 속도 대신 최근 4초 구간의 (단조 경과 ms, 받은 바이트) 표본으로 남은 시간을 계산합니다(구간은 최소 1초 보장 · 거꾸로 가는 표본 무시 · 최대 32개). `nowElapsedMs`를 넘기면 새 표본 없이 흐른 멈춤 시간까지 속도에 들어가 추정이 마지막 표본 값에 얼지 않고 늘어납니다(1시간을 넘으면 생략). `UpdateCenter`는 `DL_LOCK` 안에서 `dlEtaWindow`에 표본을 더하고(전송 시작 · 워커 시작 · 재시도 · 종료 때 `reset`), `downloadProgressSnapshot()`이 같은 잠금 안에서 `etaText`를 계산해 `DownloadProgress` 불변 스냅샷에 담고 진행 줄은 `p.etaText`를 씁니다.
2. **대기 APK 서명 키 캐시 — `AppUpdater.SignerCache` · `isShortFingerprint` · `UpdateCenter.pendingSignerInfo`** — 경로 · NOFOLLOW 크기 · 수정 시각 키로 짧은 서명 키 지문과 일치 상태(`Entry`)를 기억해 카드 재그리기 · 권한 설정 복귀 · 성공 상세에서 아카이브를 다시 읽지 않습니다(`hits`/`misses`). 캐시 미스에서는 `archiveSignerInfo`를 한 번만 읽어 지문과 일치 상태를 함께 계산하고, 심볼릭 링크 · 특수 파일 · 0바이트 · 빈 지문(읽지 못한 값)은 캐시하지 않습니다(NOFOLLOW). `signerState` · `pendingSignerFingerprint`는 `pendingSignerInfo`로 위임하고, 새 다운로드 성공 · `PENDING_CLEAR` · SHA 불일치 삭제 · `[파일 지우기]`에서 `pendingSignerCache.clear()` 합니다.
3. **`[기록 요약]` 지우기 바로가기·성공률 추세 — `showGlassDialogExtras` · `DownloadHistory.trendLine` · `UpdateHistory.checkTrendLine` · `summaryDialogBody`** — 공용 다이얼로그에 중립 버튼 배열을 두는 `showGlassDialogExtras`를 더해 `[복사]` · `[확인 기록 지우기]` · `[다운로드 기록 지우기]`(기록이 있는 쪽만 · 기존 건수 확인 창) · `[공유]` · `[확인]`을 세로 버튼 열에 둡니다. 요약 본문은 통계 줄 바로 아래에 `성공률 추세 · 이전 N건 P% → 최신 1건 Q% (상승/하락/유지)`(확인은 `확인 성공률 추세 · …`)를 붙이며 기록이 2건 미만이면 생략합니다.
4. **기존 UI 규칙 유지** — 아코디언 헤더 전체 48dp 터치(원래 `?` 토글 없음), 순수 `#FFFFFF`/`#000000` 단색(그라데이션 0%), 날짜·시간·숫자 직접 편집·범위 밖 차단, 십진 `KB`/`MB`만 사용, 새 다이얼로그 0개(계약 4/4/4/1/4/4 유지).

### 교차 패치 (`PadCTS v1.3.20` · `PayCal v0.6.4` · `PadGuard v0.3.11` · `PadFont v1.3.17`)

- 실패 분류별 필터 칩(HTTP 403 · HTTP 5xx · 시간 초과 · 체크섬 불일치 · 체크섬 파일 손상 · 저장 공간 부족 · 그 밖의 실패 · `visibleFilters` · `effectiveFilter`) · 최근 실패만 `[다시 받기]` · 최근 4초 구간 남은 시간(`EtaWindow` · `nowElapsedMs`) · 대기 APK 서명 키 캐시(`SignerCache` · 빈 지문 미캐시 · NOFOLLOW) · `[기록 요약]` 지우기 바로가기·성공률 추세.

### 심층 감사에서 재현 · 수정한 결함

1. **사라진 분류 필터가 새 기록을 숨기던 것** (`MainActivity.buildUpdateCard`): 저장된 실패 분류 필터의 기록이 최근 창에서 밀려나면 목록이 비어 새로 받은 기록이 보이지 않았습니다 → `effectiveFilter`로 사라진 분류만 `전체`로 되돌립니다(성공 칩 · 빈 기록은 유지). 테스트: `effectiveFilter` 성공 0건 유지 · 빈 기록 유지 · 사라진 분류 `전체` · `validCount` 0.
2. **옛 `failure` 필터 pref가 남던 것** (`UpdateCenter.downloadFilter`): v0.1.37까지 저장된 `failure` 값이 정규화만 되고 pref에는 남았습니다 → `isValidFilterKey`로 검사해 옛 값 · 손상 값이면 `전체`로 다시 씁니다. 테스트: `isValidFilterKey` · 소스 계약 · `setDownloadFilter` 호출 1회 유지.
3. **지난 실패에도 `[다시 받기]`가 붙던 것** (`MainActivity.showDownloadHistoryDetail`): 모든 재시도 가능 실패에 바로가기가 붙어 어느 것이 최신 실패인지 알 수 없었습니다 → `isNewestFailure`로 가장 최근 실패에만 붙이고, 비교에 `shaExpected`/`shaActual`을 넣어 같은 ms의 다른 체크섬 실패를 구분합니다. 테스트: 최신/지난 실패 · 같은 ms 다른 SHA.
4. **멈춘 다운로드에서 남은 시간이 얼던 것** (`UpdateProgress.EtaWindow` · `UpdateCenter.downloadProgressSnapshot`): 새 표본이 없을 때 마지막 표본 시각으로만 계산해 추정이 고정됐습니다 → `nowElapsedMs`로 현재 경과 시간을 넘겨 멈춤 시간을 속도에 넣습니다(1시간 초과 시 생략). 테스트: 2초 → 8초 · 32초 · 1시간 초과 생략 · 이른 now 무시.
5. **빈 서명 지문이 캐시에 굳을 수 있던 것** (`AppUpdater.SignerCache.put` · `UpdateCenter.pendingSignerInfo`): 아카이브를 일시적으로 읽지 못한 결과가 캐시되면 다음 렌더에서도 `서명 확인 불가`가 남습니다 → 빈 지문 · 모양이 틀린 지문은 캐시하지 않고(빈 파일 · 링크 · 특수 파일도 거부), 캐시 미스에서는 아카이브를 한 번만 읽습니다. 테스트: 빈/잘못된 지문 미캐시 · 0바이트 · 심볼릭 링크 · 상태 범위 정리 · 다른 경로.
6. **카드 · 상세가 대기 APK 아카이브를 두 번 읽던 것** (`MainActivity`): `pendingSignerFingerprint`와 `signerState`가 각각 PackageManager 아카이브를 조회했습니다 → `pendingSignerInfo` 한 번의 조회(캐시 미스 시 `archiveSignerInfo` 1회)로 지문과 일치 상태를 함께 얻습니다. 테스트: 카드 · 상세 각 1회 호출 · `pendingSignerInfo` 안에 `getPackageArchiveInfo` 없음.
7. **`validCount`가 알 수 없는 결과를 세던 것** (`DownloadHistory.validCount`): `filter` · `countsLine`은 건너뛰는데 `validCount`는 세어 압축 판단이 어긋났습니다 → 같은 기준(유효 결과 코드만)으로 셉니다. 테스트: 알 수 없는 결과 섞인 목록 2건 · 10건 상한.
8. **10건 보관과 저장 문자열 상한 불일치** (`DownloadHistory.MAX_RAW_CHARS`): `MAX_RECORDS`만 10건으로 늘리면 최악의 크기 10건이 6,144자를 넘어 `parse`가 이력 전체를 버리게 됩니다 → 16,384자로 올렸습니다. 테스트: 따옴표 80/200자 10건 왕복 · 12번 `append` 뒤 10건 유지.

### 검증

- `sh tests/run-tests.sh`: **5539 체크** 통과 (v0.1.37 5444 + v0.1.38 95체크: `v0138Features` · `v0138Audit` · `v0138Release`).
- `zipalign -c 4` 통과, `apksigner verify --verbose --print-certs`: v3-only · 기존 서명키 `1388fdf8…b38219`.
- `aapt dump badging`: `versionCode 48` · `versionName 0.1.38` · 권한 8개(추가 없음) · 리시버 0개.
- APK `NextStop-0.1.38.apk` **687,259 bytes** = **687.26 KB** = 0.69 MB · SHA-256 `df082bf756da2a9025a5cf837f6b0247b22e7889e849a44867b3f14937de9811` (측정 — GitHub 자산 digest · `.sha256` 자산 · 라이브 실측은 `docs/releases/v0.1.38.md` 검증 절에 기록).

### v0.1.39 후보 (다음 버전)
1. **실시간 열차 도착 · 환승 경로 안내**: 공공데이터포털 인증키가 입력된 경우에만 열차 도착 API로 남은 정거장을 실제 위치 기준으로 보여 주고, 환승 노선의 다음 열차를 한 줄로 덧붙입니다.
2. **실기기 검증 1차(OPD2515 · iPhone · 360dp 폰)**: 실패 분류별 필터 칩 · 최근 4초 ETA · `[기록 요약]` 지우기 · 성공률 추세 · `[다시 받기]` 최신 실패 제한을 실기기에서 확인합니다.
3. **받기 이력 필터 · 요약 확장**: 확인 기록도 실패 분류(오프라인 · HTTP 403 · 시간 초과 · 응답 형식 오류)별 필터 칩을 두고, `[진단 공유]` 머리말에 다운로드 실패 분류별 건수 · 성공률 추세를 덧붙입니다.

## v0.1.37 — 2026-12-30

`versionCode 47` · `versionName 0.1.37` · 같은 서명키(v3-only)와 같은 8개 권한(추가 0 · 새 리시버 0). README 6개 언어(한국어 우선). (47번째 릴리스: 평균 속도 기반 남은 시간(`UpdateProgress.etaSeconds`/`etaText` · `UpdateCenter.downloadProgressText` — `내려받는 중 44% · 621.00 KB / 1.41 MB · 남은 시간 약 3초`, 1초 미만·완료·chunked·1시간 초과·재시도 생략 · `dlStartedNanos`) + `[파일 지우기]` 확인 창(`DownloadHistory.deleteConfirmBody` · `DELETE_CONFIRM_TITLE`) + 성공 상세 서명 키 줄(`DownloadHistory.signerLine` · `AppUpdater.signerSummaryText` · 7인자 `detailMessage`) + 대기 APK SHA-256 캐시·재검증(`AppUpdater.ShaMatchCache` · `fileMatchesSha256` · `UpdateCenter.pendingShaCache` · NOFOLLOW) + 받기 결과별 건수 줄(`DownloadHistory.countsLine` · `newestFailureLabel` · `DiagnosticLog.Report.downloadCounts`) + 기록 3건 이상 압축(`UpdateHistory.recordsCompressible`/`recordsSummary`/`recordsToggleLabel`/`recordsToggleA11y` · `open.update_records`) + 통합 `[기록 요약]` 다이얼로그(`UpdateHistory.summaryDialogBody` · `[복사]`·`[공유]`·`[확인]`) + 진단 공유 확장(5인자 `diagShareBody` 다운로드 통계 머리말) + 교차 패치(PadCTS v1.3.18 · PayCal v0.6.3 · PadFont v1.3.16 · SmoothOS v0.5.8) + 심층 감사(대기 APK SHA-256 미대조 · routes/rides prefs 무가드 · NextStopService/ThemePreference/setBoolSetting edit() 무가드 · 렌더마다 PackageManager 두 번 조회) · 회귀 테스트 5444 체크 PASS · 문서 6개 언어 갱신)

### 필수 구현 1 — 평균 속도 기반 남은 시간 (`UpdateProgress` · `UpdateCenter`)

1. **`UpdateProgress.etaSeconds(done, total, elapsedMs)` · `etaText`** — 받은 양·전체 크기·단조 시계 경과 ms로 평균 속도를 내 남은 초를 올림 계산합니다. 전체 크기를 모르거나(chunked) · 받은 양이 0 · 이미 완료 · 경과 1초 미만(`ETA_MIN_ELAPSED_MS = 1000`) · 남은 시간 1시간 초과(`ETA_MAX_SECONDS = 3600`)면 -1(생략)이며 NaN·무한대·오버플로를 거부합니다. `etaText`는 `남은 시간 약 N초` 또는 빈 문자열입니다.
2. **`UpdateCenter.downloadProgressText`** — 크기를 아는 내려받기는 `내려받는 중 44% · 621.00 KB / 1.41 MB · 남은 시간 약 3초`처럼 남은 시간을 붙이고, 재시도 중(`retry > 0`)에는 생략합니다. `DownloadProgress.elapsedMs`는 스냅샷이 `DL_LOCK` 안에서 단조 시계(`dlStartedNanos`)로 계산하며, 전송 시작과 모든 재시도(`onRetry`)마다 기준 시각을 다시 잡습니다.

### 필수 구현 2 — `[파일 지우기]` 확인 창 · 성공 상세 서명 키 줄 · 대기 APK SHA-256 캐시 (`DownloadHistory` · `AppUpdater` · `UpdateCenter` · `MainActivity`)

1. **`DownloadHistory.deleteConfirmBody(name, sizeBytes, sha256)` · `DELETE_CONFIRM_TITLE`(`대기 파일 지우기`)** — 파일명 · 십진 크기 · SHA-256 앞 12자와 `지우면 [업데이트 설치]가 사라지고 다시 내려받아야 합니다.` 경고를 보여 주고 `[지우기]`/`[취소]`로 한 번 더 묻습니다. 카드와 상세의 `[파일 지우기]`가 같은 `confirmDeletePendingApk`를 쓰며 다운로드 중에는 거부합니다.
2. **`DownloadHistory.signerLine(fingerprint, signerState)` · `AppUpdater.signerSummaryText`** — `대기 APK 서명 키 · 1388fdf8…b38219 · 서명 일치`(8…6 hex 모양만 허용 · 불일치 · 확인 불가). 7인자 `detailMessage`가 대기 파일 요약 뒤에 이 줄을 붙이며 성공 상세 · 실패 상세 · 롱프레스 복사가 같은 본문을 씁니다.
3. **`AppUpdater.ShaMatchCache` · `fileMatchesSha256(File, String)` · `UpdateCenter.pendingShaCache`** — 받아 둔 APK를 `pending_sha`와 다시 대조해 다르거나 기록이 64-hex가 아니면 지우도록(NOFOLLOW `deletePendingFile`) 하고, 같은 파일(경로·크기·수정 시각·기대 해시)은 다시 해시하지 않습니다(`hits`/`misses`). 다운로드 성공 · `PENDING_CLEAR` · `[파일 지우기]` · 불일치 때 캐시를 비우고, 카드 · 상세는 대기 APK 서명 지문·일치 상태를 렌더마다 한 번만 읽습니다.

### 필수 구현 3 — 받기 건수 줄 · 필터 칩 · 기록 3건 이상 압축 · 통합 `[기록 요약]` · 진단 확장 (`DownloadHistory` · `UpdateHistory` · `DiagnosticLog` · `MainActivity` · `AccordionPrefs`)

1. **`DownloadHistory.countsLine(List<Record>)`** — `성공 1 · 취소 1 · 실패 1 · 체크섬 파일 손상 ×1`처럼 결과별 건수와 실패 사유별 횟수(첫 등장 순서 · `countReasonLabel` · HTTP 403 괄호 설명 제거)를 한 줄로 보여 주고, 카드의 받기 이력에 붙입니다. `newestFailureLabel`은 최신 실패·취소의 짧은 분류 이름을 돌려줍니다. 받기 이력 필터 칩(`전체 N · 성공 N · 실패 N`)은 그대로 유지합니다.
2. **`UpdateHistory.recordsCompressible(checks, downloads)` · `recordsSummary` · `recordsToggleLabel` · `recordsToggleA11y`** — 확인 기록과 다운로드 기록이 둘 다 3건 이상이면 `확인 5건(성공률 60%) · 다운로드 3건(성공률 33%)` 한 줄과 `[기록 펼치기]`/`[기록 접기]`(`ui` prefs `open.update_records` — `AccordionPrefs` 허용 목록)로 기록 영역을 접습니다. `[기록 비우기]` · `[진단 복사]` · `[진단 공유]` · `[기록 요약]`은 압축 밖에 두고, 압축 중에도 마지막 확인 실패의 다음 행동 안내는 보여 줍니다.
3. **`UpdateHistory.summaryDialogBody(checks, downloads)` · `SUMMARY_DIALOG_TITLE` · `SUMMARY_SHARE_SUBJECT`** — 확인 기록 · 최신 확인 실패 · 다운로드 기록(성공률·평균 ms) · 최신 다운로드 실패를 한 화면에 모아 기존 공용 다이얼로그로 `[복사]` · `[공유]` · `[확인]`을 제공합니다(새 다이얼로그 0개 · 공유 실패 시 클립보드 폴백 · `shareSummaryText`).
4. **진단 확장(v0.1.37 후보 3)** — `DiagnosticLog.Report.downloadCounts`가 `download counts:` 줄을 남기고, 5인자 `UpdateHistory.diagShareBody` 머리말에 다운로드 최근 성공률·평균 ms(`다운로드 최근 3건 중 성공 1건 (33%) · 평균 399 ms`)를 덧붙입니다.

### 교차 패치 (`PadCTS v1.3.18` · `PayCal v0.6.3` · `PadFont v1.3.16` · `SmoothOS v0.5.8`)

- 평균 속도 남은 시간 · `[파일 지우기]` 확인 창 · 성공 상세 서명 키 줄 · 대기 APK SHA-256 캐시 · 건수 줄 · 기록 3건 이상 압축 · 통합 `[기록 요약]` 다이얼로그 · 진단 `download counts:` 줄.
- 기존 UI 규칙 유지: 아코디언 헤더 전체 48dp 터치(원래 `?` 토글 없음), 순수 `#FFFFFF`/`#000000` 단색(그라데이션 0%), 날짜·시간·숫자 직접 편집·범위 밖 차단, 십진 `KB`/`MB`만 사용, 실제 GitHub 302 `Location`(~949자) 통과 라이브 검증 유지.

### 심층 감사에서 재현 · 수정한 결함

1. **받아 둔 APK의 SHA-256을 다시 대조하지 않던 것** (`UpdateCenter.pendingApk`): 검증 뒤 캐시 파일이 바뀌거나 손상돼도 그대로 설치 안내에 쓰였습니다 → `pending_sha`와 `ShaMatchCache`로 대조하고 다르면 NOFOLLOW로 지우고 prefs를 정리합니다. 테스트: 실제 파일로 일치·불일치·변경·심볼릭 링크 거부.
2. **routes/rides prefs의 `getAll()`·`edit()` 무가드** (`MainActivity.routeStore()` · `rideBook()`): 손상된 prefs 파일이 `getAll()`에서 던지면 화면 렌더가 죽었습니다 → try/catch로 읽기 null · 쓰기 무시.
3. **NextStopService의 `edit()` 무가드** (`regenerateToken` · `startServer` · `restartServer` · `stopServer` · `rideBookForHistory().put`): 손상된 prefs에서 edit()가 던지면 토큰 재생성·서버 시작/중지가 실패했습니다 → try/catch.
4. **설정·테마·독 쓰기 무가드** (`ThemePreference.setMode` · `MainActivity.setBoolSetting` · `saveDockAutoHide` · `saveDockSpeed`): 손상된 prefs의 edit() 예외로 토글 탭이 죽지 않게 감쌌습니다.
5. **카드 렌더마다 대기 APK 서명 상태·지문을 두 번 조회하던 것** (`MainActivity.buildUpdateCard`): `pendingSignerFingerprint` · `signerState` 아카이브 PackageManager 조회를 렌더당 한 번으로 줄였습니다.
6. **삭제·불일치 뒤 SHA 캐시가 남던 것** (`UpdateCenter`): `PENDING_CLEAR` · 불일치 삭제 · `[파일 지우기]` · 새 다운로드 성공 때 `pendingShaCache.clear()`.

### 검증

- `sh tests/run-tests.sh`: **5444 체크** 통과 (v0.1.36 5373 + v0.1.37 71체크: `v0137Features` · `v0137Audit` · `v0137Release`).
- `zipalign -c 4` 통과, `apksigner verify --verbose --print-certs`: v3-only · 기존 서명키 `1388fdf8…b38219`.
- `aapt dump badging`: `versionCode 47` · `versionName 0.1.37` · 권한 8개(추가 없음) · 리시버 0개.
- APK `NextStop-0.1.37.apk` 바이트 · SHA-256 · 라이브 `AppUpdater` 실측은 `docs/releases/v0.1.37.md` 검증 절에 기록.

### v0.1.38 후보 (다음 버전)
1. **실시간 열차 도착 · 환승 경로 안내**: 공공데이터포털 인증키가 입력된 경우에만 열차 도착 API로 남은 정거장을 실제 위치 기준으로 보여 주고, 환승 노선의 다음 열차를 한 줄로 덧붙입니다.
2. **실기기 검증 1차(OPD2515 · iPhone · 360dp 폰)**: 남은 시간 표시 · `[파일 지우기]` 확인 창 · 성공 상세 서명 키 줄 · 기록 3건 압축(`[기록 펼치기]`/`[기록 접기]`) · `[기록 요약]` 다이얼로그를 실기기에서 확인합니다.
3. **다운로드 기록 3건 초과 보관 · 실패 분류 필터 칩 확장**: 최근 3건 제한을 최근 5건으로 늘리고, 받기 이력 필터 칩을 실패 분류별(체크섬 · HTTP 403 · 시간 초과 · 저장 공간 부족)로 나눕니다.

## v0.1.36 — 2026-12-30

`versionCode 46` · `versionName 0.1.36` · 같은 서명키(v3-only)와 같은 8개 권한(추가 0 · 새 리시버 0). README 6개 언어(한국어 우선). (46번째 릴리스: 체크섬 실패 라벨 세분화 — `parseSha256Asset` 원인 `len65`/`name`/`two`/`empty`/`format` · `digest-disagree` → `update_digest_failed`/`API 다이제스트 불일치` · `sha-asset:<원인>` → `체크섬 파일 손상` · `SHA-256 mismatch` → `체크섬 불일치` · `shaApiSummaryLine`/`shaAssetSummaryLine` + chunked 십진 수신 크기(`0 B 수신 · 전체 크기 확인 중` · 크기 알면 `내려받는 중 N% · X KB / Y MB`) + 대기 APK 요약 `DownloadHistory.pendingSummary`와 `[파일 지우기]`(성공 기록 상세 `다운로드 성공 상세` · `UpdateCenter.deletePendingApk` 다운로드 중 거부 · NOFOLLOW 심볼릭 링크 안전 · `pendingSizeBytes` · `AppUpdater.deletePendingFile`/`regularFileSizeNoFollow`) + `DownloadHistory.wholeElapsed` 정수 리터럴 검증(`1e3`/`1.9` 거부) · 빈 시각 줄 차단 + 교차 패치(PayCal v0.6.2 · PadCTS v1.3.17 · PadFont v1.3.15 · SmoothOS v0.5.7) + 5종 심층 감사(대기 APK NOFOLLOW 읽기 · `[파일 지우기]`와 `DOWNLOAD.begin` DL_LOCK 경합 · TriggerServer HEAD 기한 초과 408 본문 제거 `isPartialHeadLine` · 핸들러 스레드 시작 실패 슬롯 롤백 · NextStopService `safeAll` pref getAll 가드 · 확인 소요 ms `UpdateProgress.elapsedMs` 통일) · 회귀 테스트 5373체크 PASS · 문서 6개 언어 갱신)

### 필수 구현 1 — 체크섬 실패 라벨 세분화 (`AppUpdater` · `DownloadHistory` · `UpdateCenter` · `MainActivity`)

1. **`AppUpdater.parseSha256Asset(content)` · `ShaAsset`** — 엄격한 `.sha256` 줄 파서가 거절 원인을 돌려줍니다: `len65`(65자 이상 hex) · `name`(파일명·다른 위치의 해시) · `two`(서로 다른 해시 2개) · `empty`(빈 파일) · `format`(그 밖의 형식 오류). 기존 `parseSha256File`은 digest 또는 null 그대로입니다.
2. **`UpdateCenter` 워커** — API `digest`는 `parseDigestSha256`, `.sha256` 자산은 `parseSha256Asset`으로 읽어 두 공개 값이 다르면 `update_digest_failed`/`digest-disagree`, 자산 자체가 손상이면 `update_sha_failed`/`sha-asset:<원인>`, 받은 파일 해시가 다르면 `SHA-256 mismatch`로 나눕니다.
3. **`DownloadHistory`** — `reason`: `API 다이제스트 불일치` · `체크섬 불일치` · `체크섬 파일 손상` · `SHA-256 검증 실패`(옛 기록). `isDigestDisagree` · `isShaAssetDamaged` · `isChecksumMismatch` · `shaAssetCause` · `shaAssetSummaryLine`(`체크섬 파일 손상 · 원인: 65자 해시`) · `shaApiSummaryLine`(`API 다이제스트 01234567… · 체크섬 fedcba98…`). `detailTitle` · `detailMessage` · `nextAction`(`ACTION_DIGEST` · `ACTION_SHA_ASSET`) · `retryable` · `resultFor`(모두 결과 코드 `sha`).
4. **`MainActivity.handleUpdateDownloadResult`** — `API 다이제스트 불일치 — 설치하지 않았습니다` · `체크섬 파일이 손상됐습니다 — 설치하지 않았습니다` · `체크섬 불일치 — 설치하지 않았습니다` 안내 분리.

### 필수 구현 2 — chunked 십진 수신 크기 · 크기 알면 `N% · X KB / Y MB` (`UpdateProgress` · `UpdateCenter`)

1. **`UpdateCenter.downloadProgressText`** — 크기를 모르는(chunked) 응답도 첫 청크 전부터 `내려받는 중 0 B 수신 · 전체 크기 확인 중`처럼 십진 수신 크기를 보여 줍니다(`UpdateProgress.unknown`). `내려받는 중…` 빈 분기를 없앴습니다.
2. **크기를 아는 응답** — `내려받는 중 44% · 621.00 KB / 1.41 MB`처럼 퍼센트와 십진 수신/전체 크기를 함께 표시합니다(`UpdateProgress.format`, KB/MB/GB/TB만).
3. **TalkBack** — polite live region과 10% / 1 MB 낭독 구간(`announceBucket` · `announceKey`) 유지.

### 필수 구현 3 — 대기 APK 요약 · `[파일 지우기]` · `wholeElapsed` · 빈 시각 줄 (`DownloadHistory` · `UpdateCenter` · `MainActivity`)

1. **`DownloadHistory.pendingSummary(name, sizeBytes, sha256)`** — `받아 둔 업데이트 파일 · NextStop-0.1.36.apk · 674.97 KB · SHA-256 6b9dcba340e3…`(십진 크기 · hex 앞 12자, 모르면 생략).
2. **`detailOpenable` · `rowA11y` · 5인자 `detailMessage`** — 실패 기록은 언제나, 성공 기록은 대기 APK가 남아 있는 동안 `다운로드 성공 상세`(시각 · 소요 ms · 결과 · 파일 · `SHA-256 검증까지 끝난 업데이트 파일이에요.`)와 대기 파일 요약을 엽니다. 실패 상세에도 대기 요약을 덧붙이고, TalkBack `rowA11y`가 성공 줄에 탭·롱프레스 안내를 붙입니다.
3. **`MainActivity` 대기 카드 · 성공 상세** — 대기 요약과 `[파일 지우기]`(TalkBack `받아 둔 업데이트 파일 지우기`, 다운로드 중 비활성), 성공 상세는 `[복사]` · `[닫기]` · `[파일 지우기]` 세로 버튼 줄(공용 9인자 `showGlassDialog`, 새 다이얼로그 0개).
4. **`UpdateCenter.deletePendingApk` · `pendingSizeBytes` · `AppUpdater.deletePendingFile` · `regularFileSizeNoFollow`** — `DL_LOCK` 안에서 `DOWNLOAD.isBusy()` 확인 · 삭제 · 정리(`DELETE_BUSY`/`DELETE_OK`/`DELETE_FAILED`). 심볼릭 링크는 링크만 지우고 대상은 따라가지 않으며(NOFOLLOW), 실제 디렉터리·특수 파일은 보존합니다. 지운 뒤 오래된 `NextStop-*.apk` 정리와 `pending_apk` · `pending_sha` · `update_sha_open` · `update_sha_apk` 제거.
5. **`DownloadHistory.wholeElapsed(Object)`** — JSON 정수 리터럴(`Long`/`Integer`/`Short`/`Byte`)만 소요 ms로 읽고 `1e3` · `1.9` · 문자열 · 불리언은 0으로 거부합니다. `at`도 정수 리터럴만 인정합니다.
6. **빈 시각 줄 차단** — `DownloadHistory.line`은 빈/공백 시각이면 빈 문자열이며 `detailA11y` · `detailRowA11y` · `rowA11y`도 빈 문자열입니다. 카드·진단 보고서는 빈 줄을 건너뜁니다.

### 교차 패치 (`PayCal v0.6.2` · `PadCTS v1.3.17` · `PadFont v1.3.15` · `SmoothOS v0.5.7`)

- API 다이제스트/체크섬/`.sha256` 자산 손상 라벨 분리 · chunked 십진 수신 크기 · 대기 APK 요약·`[파일 지우기]`·성공 상세 · `wholeElapsed`·빈 시각 줄·NOFOLLOW.
- 기존 UI 규칙 유지: 아코디언 헤더 전체 48dp 터치(원래 `?` 토글 없음), 순수 `#FFFFFF`/`#000000` 단색(그라데이션 0%), 날짜·시간·숫자 직접 편집·범위 밖 차단, 십진 `KB`/`MB`만 사용, 실제 GitHub 302 `Location`(~947자) 통과 라이브 검증 유지.

### 심층 감사에서 재현 · 수정한 결함

1. **대기 APK 읽기가 심볼릭 링크를 따라가던 것** (`UpdateCenter.pendingApk`·`pendingMeta`·`pendingSignerFingerprint`·`signerState`·`launchInstall`): `isRegularNoFollow` · `isSymlink(dir)` NOFOLLOW 검사로 일반 파일만 읽습니다. 테스트: 실제 심볼릭 링크에서 크기 0 · 링크만 삭제·대상 보존.
2. **내려받기 시작과 `[파일 지우기]` 경합** (`UpdateCenter`): `DOWNLOAD.begin`과 `deletePendingApk`를 같은 `DL_LOCK` 안에서 직렬화.
3. **요청 줄에서 기한이 지난 HEAD 요청에 408 JSON 본문이 붙던 것** (`TriggerServer.handleConnection`·`readLine`): 부분 요청 줄을 `readLine(..., seen)`에 기록하고 `isPartialHeadLine`으로 판단해 408도 헤더만 보냅니다. 테스트: 실제 소켓 부분 HEAD → 408 헤더만(본문 0바이트), 부분 GET → 408 JSON 본문.
4. **핸들러 스레드 시작 실패 시 연결 슬롯 누수** (`TriggerServer.acceptLoop`): `handler.start()` 실패를 잡아 슬롯·연결을 되돌리고 소켓을 닫습니다.
5. **NextStopService의 손상 prefs `getAll()` 무가드** (`NextStopService`): `safeAll(Context)`로 모든 스냅샷을 감싸고 `ensureToken` 쓰기·rides 읽기도 가드합니다.
6. **확인 소요 ms가 1 ms 미만을 0으로 버리던 것** (`UpdateCenter.startCheck`): `UpdateProgress.elapsedMs`로 통일.
7. **해시 라벨 정보 노출·주입 경계**: hex 16자 저장·8자(대기 파일 12자) 표시만 하며 전체 해시·비hex·조작된 원인 문자열은 들어가지 않습니다.

### 검증

- `sh tests/run-tests.sh`: **5373 체크** 통과 (v0.1.35 5291 + v0.1.36 82체크: `v0136Features` · `v0136Audit` · `v0136Release`).
- `zipalign -c 4` 통과, `apksigner verify --verbose --print-certs`: v3-only · 기존 서명키 `1388fdf8…38219`.
- `aapt dump badging`: `versionCode 46` · `versionName 0.1.36` · 권한 8개(추가 없음) · 리시버 0개.
- APK `NextStop-0.1.36.apk` 바이트 · SHA-256 · 라이브 `AppUpdater` 실측은 `docs/releases/v0.1.36.md` 검증 절에 기록.

### v0.1.37 후보 (다음 버전)
1. **실시간 열차 도착 · 환승 경로 안내**: 공공데이터포털 인증키가 입력된 경우에만 열차 도착 API로 남은 정거장을 실제 위치 기준으로 보여 주고, 환승 노선의 다음 열차를 한 줄로 덧붙입니다.
2. **실기기 검증 1차(OPD2515 · iPhone · 360dp 폰)**: 체크섬 라벨 세분화 · 대기 파일 요약과 `[파일 지우기]` · 성공 상세 3버튼 · chunked `0 B` 표시를 실기기에서 확인합니다.
3. **받기 통계 상세 · 진단 공유 확장**: 실패 유형별 건수와 최근 성공률·평균 소요 ms를 진단 공유 본문(`diagShareBody`)에도 포함하고, 받기 이력 통계를 별도 카드로 펼쳐 봅니다.

## v0.1.35 — 2026-12-29

`versionCode 45` · `versionName 0.1.35` · 같은 서명키(v3-only)와 같은 8개 권한(추가 0 · 새 리시버 0). README 6개 언어(한국어 우선). (45번째 릴리스: 받기 실패 줄 롱프레스 복사 + 상세 `[복사]`(신규 `Views.tapCaption` 롱프레스 오버로드 · `DownloadHistory.detailRowA11y` · `MainActivity.copyDownloadDetail` 정직한 빈값/성공/실패 토스트 · `showGlassDialog` 9인자 중립 `[복사]` — 다시 받을 수 있는 실패도 `[복사]`·`[닫기]`·`[다시 받기]` 세로 버튼 줄) + 받기 통계 한 줄 `DownloadHistory.statsLine`(성공률 · 평균 소요 ms) · `DiagnosticLog.Report.downloadStats` `download stats:` 블록 + 체크섬·무결성 실패 SHA 앞부분 요약(`cleanSha` 16자 hex · `shaPrefix` 8자+… · `shaSummaryLine` `SHA 기대 … · 실제 …` · `Record.shaExpected`/`shaActual` · `append`/`parse` `shaWant`/`shaGot` · `AppUpdater` `shaOut` 배선 · `UpdateCenter` 다이제스트 불일치·무결성 실패 → `update_sha_failed`) + 교차 패치(PadCTS v1.3.16 · SmoothOS v0.5.5 · PadRemote v0.1.33: `statsLine`, `[복사]`·롱프레스, SHA 요약, `TriggerServer` `LISTEN_BACKLOG = 128` · `Views.disclosure`·`settingsGroupRow` 헤더 전체 탭 유지) + 5종 심층 감사(거절 HEAD 503 본문 결함 → `rejectIsHead` 로 헤더만 · listen backlog 8→128 28 동시 클라이언트 타임아웃 플레이크 · 무결성 실패 분류 · SHA 정보 노출/주입 경계 · 손상 ms 통계 제외) · 회귀 테스트 5291체크 PASS · 문서 6개 언어 갱신)

### 필수 구현 1 — 받기 실패 줄 롱프레스 복사 + 상세 `[복사]` (`Views` · `DownloadHistory` · `MainActivity`)

1. **`Views.tapCaption(parent, value, description, onClick, onLongClick)`** — 48dp 탭 가능한 받기 이력 줄에 선택적 롱프레스 동작을 붙이는 오버로드(`setLongClickable(true)` · `setOnLongClickListener`, 동작 뒤 `true` 반환). 기존 4인자 호출은 null 롱프레스로 위임합니다.
2. **`DownloadHistory.detailRowA11y(rec, timeText)`** — 실패한 받기 줄 TalkBack 설명에 `. 길게 눌러 상세를 복사합니다`를 덧붙입니다(성공·취소 줄은 줄 그대로).
3. **`MainActivity.copyDownloadDetail(text)`** — 빈 값·null은 `복사할 내용이 없어요.`, 클립보드 거절은 `받기 실패 상세를 복사하지 못했습니다`, 성공은 `받기 실패 상세를 복사했습니다` 토스트. 실패 줄 롱프레스와 상세 창의 `[복사]`가 같은 도우미를 씁니다.
4. **`MainActivity.showGlassDialog` 9인자** — 선택적 중립 동작(`extraLabel`/`onExtra`) 하나를 더해 다시 받을 수 있는 실패 상세에도 `[복사]`를 둡니다(중립 `[복사]` · `[닫기]` · 주요 `[다시 받기]` 세로 버튼 줄, 360dp·1.15×에서 줄바꿈 없음). `extraLabel`이 null이면 기존 2버튼 다이얼로그는 그대로이며 새 다이얼로그 0개(다이얼로그 계약 4/4/4/1/4/4)입니다.

### 필수 구현 2 — 받기 통계 한 줄 `statsLine` + 진단 블록 (`DownloadHistory` · `DiagnosticLog` · `MainActivity`)

1. **`DownloadHistory.statsLine(List<Record>)`** — 최근 3건의 성공률과 평균 소요 ms 한 줄(`최근 3건 중 성공 1건 (33%) · 평균 965 ms`). 소요 ms가 있는 기록만 평균에 넣고, 하나도 없으면 성공률 문장만(`최근 2건 중 성공 1건 (50%)`), 기록이 없으면 빈 문자열. 큰 평균은 천 단위 쉼표(`평균 550,000 ms`).
2. **`MainActivity` 카드** — 받기 이력 제목 아래에 `statsLine`을 보여 줍니다.
3. **`DiagnosticLog.Report.downloadStats`** — `download stats: 최근 3건 중 성공 1건 (33%) · 평균 447 ms` 한 줄을 `download history: N entries` 앞에 넣습니다. 빈 값은 생략하고 줄바꿈·토큰은 `text()`가 접고 가립니다.

### 필수 구현 3 — 체크섬·무결성 실패 SHA 앞부분 요약 (`DownloadHistory` · `AppUpdater` · `UpdateCenter`)

1. **`DownloadHistory`** — `MAX_SHA_STORE_CHARS = 16` · `SHA_PREFIX_CHARS = 8` · `cleanSha(raw)`(hex 소문자만 16자) · `shaPrefix(raw)`(앞 8자 + `…`) · `shaSummaryLine(expected, actual)`(`SHA 기대 01234567… · 실제 fedcba98…`, 한쪽이 비면 빈 문자열) · `Record.shaExpected`/`shaActual`(실패 기록만 보관, 8인자 생성자, 기존 6인자 위임) · `append`/`parse` `shaWant`/`shaGot`(옛 기록 허용, 비hex·과대·잘못된 타입 정리/거부) · `detailMessage`는 오류 사유 아래·다음 행동 위에 SHA 줄을 넣습니다(값이 없는 기록의 본문은 그대로).
2. **`AppUpdater`** — `downloadVerified`/`downloadWithRetries`/`downloadAttempt`가 2칸 `String[] shaOut`을 받아 체크섬 불일치(`SHA-256 mismatch`)와 다이제스트가 맞은 뒤의 무결성 실패(`APK integrity check failed`)에서 기대값·실제 계산값을 돌려줍니다. 시도마다 지우고 기존 시그니처는 `null`로 위임합니다.
3. **`UpdateCenter`** — 워커가 `shaOut`을 받아 실패 시 `shaWant`/`shaGot`을 기록하고, API `digest`와 `.sha256` 자산이 다를 때(`reconcileSha` null)도 두 값을 남깁니다. 무결성 실패는 `contains("SHA-256") || contains("integrity")`로 `update_sha_failed`(결과 코드 `sha`)로 분류합니다.

### 교차 패치 (`PadCTS v1.3.16` · `SmoothOS v0.5.5` · `PadRemote v0.1.33`)

1. **`statsLine` · 진단 `download stats` 블록** — PadCTS v1.3.16 패리티.
2. **실패 상세 `[복사]` · 실패 줄 롱프레스 복사** — PadCTS v1.3.16 · SmoothOS v0.5.4/0.5.5 패리티.
3. **SHA 앞부분 요약** — SmoothOS v0.5.5 · PadRemote v0.1.33 패리티(16자 hex 저장 · `shaWant`/`shaGot` · 무결성 실패 `sha` 분류).
4. **`TriggerServer` `LISTEN_BACKLOG = 128`** — listen backlog 8이 28 동시 연결 버스트에서 SYN을 버려 클라이언트 `connect()`가 2000ms 타임아웃으로 실패하던 플레이크의 원인을 고쳤습니다.
5. **`Views.disclosure` · `settingsGroupRow` 헤더 전체 48/56dp 터치 + TalkBack 단일 낭독 유지**, **실제 GitHub 302 `Location`(~951자 서명 쿼리) 통과 라이브 검증** 유지.

### 5종 심층 감사 (`reference-skills/README.md`)에서 재현 · 수정한 결함

1. **거절된 HEAD 응답이 본문을 담던 것** (`TriggerServer.rejectBusy`): 16슬롯이 차서 503으로 거절되는 연결은 메서드를 보지 않고 JSON 본문을 함께 보냈습니다(RFC 9110 위반). 첫 요청 줄을 최대 `REJECT_LINE_WAIT_MS`(500ms) 기다려 `HEAD `이면 본문 없이 헤더만(`Content-Length`는 본문 길이 그대로) 보내도록 고쳤습니다. 테스트: 초과 HEAD `/ping` → `503` 헤더만(본문 0바이트) · 초과 GET → 503 JSON 본문.
2. **28 동시 클라이언트 타임아웃 플레이크** (`TriggerServer.start`): listen backlog 8에서 28개(재현 56개) 동시 `connect()`가 SYN 드롭으로 타임아웃해 v0.1.34 실행 로그에 `every /alight answered 200 or 503 — expected 16 got 15` · `HEAD responses carry no body` 실패로 나타났습니다 → `LISTEN_BACKLOG = 128`. 테스트: 28클라이언트 혼합 웨이브(16 /alight + 8 /ping + 4 HEAD) 모두 200/503 · HEAD 본문 없음 · 콜백 일치.
3. **무결성 실패가 일반 실패로 분류되던 것** (`UpdateCenter` catch): `APK integrity check failed`가 `update_download_failed`로 기록되던 것을 `update_sha_failed`(결과 코드 `sha`)로 고쳤습니다.
4. **SHA 요약의 정보 노출·주입 경계** (`DownloadHistory`): 전체 해시는 저장·표시하지 않고 hex 16자 저장·8자 표시, 조작된 비hex·과대·잘못된 타입은 잘라내거나 버리며, 상세 본문의 SHA 줄은 토큰 마스킹·200자 사유 상한을 우회하지 않습니다.
5. **손상된 경과 ms가 통계에 섞이던 것** (`DownloadHistory.statsLine`): 범위 밖 `ms`는 평균에서 빠지고 소요 ms 기록이 없으면 성공률 문장만 남습니다.

### 검증

- `sh tests/run-tests.sh`: **5291 체크** 통과 (v0.1.34 5224 + v0.1.35 67체크: `v0135Features` · `v0135Audit` · `v0135Release`).
- `zipalign -c 4` 통과, `apksigner verify --verbose --print-certs`: v3-only · 기존 서명키 `1388fdf8…38219`.
- `aapt dump badging`: `versionCode 45` · `versionName 0.1.35` · 권한 8개(추가 없음) · 리시버 0개.
- APK `NextStop-0.1.35.apk` 바이트 · SHA-256 · 라이브 `AppUpdater` 실측은 `docs/releases/v0.1.35.md` 검증 절에 기록.

### v0.1.36 후보 (다음 버전)
1. **실시간 열차 도착 · 환승 경로 안내**: 공공데이터포털 인증키가 입력된 경우에만 열차 도착 API로 남은 정거장을 실제 위치 기준으로 보여 주고, 환승 노선의 다음 열차를 한 줄로 덧붙입니다.
2. **실기기 검증 1차(OPD2515 · iPhone · 360dp 폰)**: 실패 줄 롱프레스 복사 · 3버튼 상세(`[복사]`·`[닫기]`·`[다시 받기]`) · SHA 요약 줄 · `statsLine` · 거절 HEAD 응답을 실기기에서 확인합니다.
3. **받기 통계 상세 · 진단 공유 확장**: 실패 유형별 건수와 최근 성공률·평균 소요 ms를 진단 공유 본문(`diagShareBody`)에도 포함하고, 받기 이력 통계를 별도 카드로 펼쳐 봅니다.

## v0.1.34 — 2026-12-29

`versionCode 44` · `versionName 0.1.34` · 같은 서명키(v3-only)와 같은 8개 권한(추가 0 · 새 리시버 0). README 6개 언어(한국어 우선). (44번째 릴리스: 받기 이력 실패 상세 다이얼로그 + `[다시 받기]`(신규 `DownloadHistory.isFailure` · `detailTitle` · `detailMessage` · `detailA11y` · `nextAction` · `retryable` — 실패한 받기 줄을 48dp `Views.tapCaption` · TalkBack으로 탭하면 토큰을 가린 전체 사유(최대 200자) · 시각 · 소요 ms · 분류 · 다음 행동을 기존 공용 다이얼로그로 보여 주고, 다시 받을 수 있는 실패에 새 버전이 남아 있으면 `[다시 받기]`/`[닫기]` 세로 버튼 줄로 같은 릴리스를 다시 확인 · 내려받기(`startRedownload` → `checkThenDownload`, `[업데이트 설치]`와 공유)) + 진행 줄 TalkBack polite live region(`UpdateProgress.announceBucket` 10% / 1 MB · `announceKey` · `UpdateCenter.downloadAnnounceKey` · `updateAnnounceKey` — contentDescription을 낭독 구간과 단계가 바뀔 때만 고쳐 64 KB 단계마다 읽지 않음 · 결과 콜아웃도 live region) + 교차 패치(PadCTS v1.3.15 · SmoothOS v0.5.4 · PadGuard v0.3.7: 단조 시계 경과 ms `UpdateProgress.elapsedMs` · 늦은 취소 판정 · 워커 정리 · `DOWNLOAD.complete()`를 `DL_LOCK` 한 곳에서 · `cancelDownload` 잠금 · `downloadWorker == Thread.currentThread()`일 때만 정리 · `DOWNLOAD_HISTORY_LOCK` read-modify-write · 단일 `endedAt` · `Views.disclosure` · `settingsGroupRow` 헤더 전체 탭 유지) + 5종 심층 감사(늦은 취소 창 경합 · 벽시계 경과 ms · 다운로드 이력 비우기와 append 경합 · 분류 없는 200자 사유가 제목을 여러 줄로 늘리던 것 · 200ms 틱의 같은 문구 · 설명 재낭독 · `[다시 받기]` 연타와 빈 다이얼로그 가드) · 회귀 테스트 5224체크 PASS · 문서 6개 언어 갱신)

### 필수 구현 1 — 받기 이력 실패 상세 다이얼로그 + `[다시 받기]` (`DownloadHistory` · `MainActivity`)

1. **`DownloadHistory` 순수 Java 추가** — `isFailure(rec)`(결과 코드 `space` · `sha` · `failed`만 실패 — `ok` · `canceled` · null은 아니다), `detailTitle(rec)`(분류된 사유만 붙인 `받기 실패 상세 · HTTP 503` · `… · 저장 공간 부족` · `… · SHA-256 검증 실패`, 분류가 없으면 `받기 실패 상세`), `nextAction(rec)`(저장 공간 부족 `ACTION_SPACE` · SHA `ACTION_SHA` · 오프라인 `ACTION_OFFLINE` · HTTP 403 `ACTION_FORBIDDEN` · HTTP 5xx/408/429 `ACTION_HTTP_RETRY` · 그 밖의 4xx `ACTION_HTTP_REFUSED` · 시간 초과 `ACTION_TIMEOUT` · 보안 연결 `ACTION_TLS` · 리다이렉트 차단/응답 형식 오류 `ACTION_BAD_RESPONSE` · 기타 `ACTION_GENERIC`), `detailMessage(rec, timeText)`(`시각 · 12-29 22:40 · 2,400 ms` / `결과 · 실패 — HTTP 503` / `오류 사유` + 기록의 토큰 가린 전체 사유(최대 200자, 없으면 `기록된 사유가 없습니다`) / `다음 행동` + 다음 행동, 성공 · 취소 · null 기록은 빈 문자열), `detailA11y(rec, timeText)`(실패 줄 + `. 탭하여 받기 실패 사유와 다음 행동을 자세히 봅니다`), `retryable(rec)`(SHA 실패 · 오프라인 · 시간 초과 · HTTP 5xx/408/429 · 기타 실패는 참, 저장 공간 부족 · HTTP 403 · 그 밖의 4xx · 리다이렉트 차단 · 응답 형식 오류 · 성공 · 취소는 거짓).
2. **`MainActivity` 카드** — 실패한 받기 이력 줄은 `Views.tapCaption`(48dp 최소 터치 · 리플 · 포커스 · TalkBack `detailA11y`)으로 탭하고, 성공 · 취소 줄은 기존 `Views.caption` 그대로입니다. `showDownloadHistoryDetail`이 기존 공용 `showGlassDialog`로 상세를 보여 주며, `retryable(rec) && UpdateCenter.available(this) && !updateBusy && !updateChecking`이면 `[다시 받기]`/`[닫기]`(세로 버튼 줄 `alwaysColumn=true` — 360dp·1.15×에서 라벨이 줄바꿈되지 않음), 아니면 확인 기록 상세와 같은 `[복사]`/`[닫기]`를 둡니다(새 다이얼로그 0개, 다이얼로그 계약 4/4/4/1/4/4).
3. **`[다시 받기]`** — `startRedownload()`가 `lastUpdateAction = "install"` 뒤 `checkThenDownload()`로 최신 릴리스를 다시 확인해 새 버전이면 내려받습니다. `onUpdateInstallClick()`도 같은 `checkThenDownload()`를 쓰도록 분리했으며, `[업데이트 설치]`의 대기 APK 바로가기는 그대로입니다(다시 받기는 그 바로가기를 건너뛰어 실패한 시도를 실제로 다시 받음).

### 필수 구현 2 — 진행 줄 TalkBack polite live region · `announceBucket` 스로틀 (`UpdateProgress` · `UpdateCenter` · `MainActivity`)

1. **`UpdateProgress.announceBucket(done, total)`** — 전체 크기를 알면 10%마다 새 구간(0..10, 100% = 10), 모르면 십진 1 MB마다(0..64, APK 64 MB 상한), 음수는 0. `announceKey(canceling, verifying, retry, done, total)`은 `cancel` · `verify` · `r<재시도> b<구간>`을 합친 키로, 재시도 시작 · 취소 · 검증 전환은 언제나 새 키가 되고 평소에는 구간이 바뀔 때만 새 키가 됩니다.
2. **`UpdateCenter.downloadAnnounceKey(DownloadProgress)`** — 스냅샷에서 바로 `announceKey`를 만듭니다.
3. **`MainActivity`** — 진행 줄(`updateBusyView`)에 `setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE)`을 붙이고, 200ms 틱은 `updateAnnounceKey`가 바뀔 때만 `contentDescription`을 고칩니다(같은 글자는 다시 `setText`하지 않음). 첫 렌더의 설명은 이미 진행 문구를 담으므로 첫 낭독은 다음 구간부터이고, 받기 결과 콜아웃 본문(`Views.calloutBody`)도 polite live region이어서 진행 줄이 사라질 때 결과를 한 번 읽습니다.

### 교차 패치 (`PadCTS v1.3.15` · `SmoothOS v0.5.4` · `PadGuard v0.3.7`)

1. **단조 시계 경과 ms** — `UpdateProgress.elapsedMs(startNanos, endNanos)`(0 이하 → 0, 1 ms 미만 올림 → 1, `DownloadHistory.MAX_ELAPSED_MS` 600,000 ms 상한, `nanoTime` 래프어라운드 안전). `UpdateCenter`의 워커는 `System.currentTimeMillis()` 뺄셈(`endedAt - startedAt`) 대신 `startNanos` → `System.nanoTime()`으로 소요 ms를 재고, 시각(`atMs`)과 기록은 한 번의 `endedAt`을 씁니다.
2. **늦은 취소 경합 · 워커 정리 · `DOWNLOAD_HISTORY_LOCK`** — `cancelDownload()`의 검사와 플래그 쓰기, `deliver()`의 `cancelTooLate` 판정 · 워커 정리(`downloadWorker == Thread.currentThread()`일 때만) · `DOWNLOAD.complete()`를 모두 같은 `DL_LOCK` 안에서 합니다. 워커 등록과 시작 시 플래그 초기화도 `DL_LOCK` 안입니다. 받기 이력의 read-modify-write(`appendDownloadRecord`)와 `clearDownloadHistory`는 `DOWNLOAD_HISTORY_LOCK`으로 묶었습니다.
3. **`Views.disclosure` · `settingsGroupRow` 헤더 전체 48/56dp 터치 + TalkBack 단일 낭독 유지**, 실제 GitHub 302 `Location`(~951자 서명 쿼리) 통과 라이브 검증 유지.

### 5종 심층 감사 (`reference-skills/README.md`)에서 재현 · 수정한 결함

1. **늦은 취소가 묵히는 창** (`UpdateCenter.cancelDownload` · `deliver`): 워커가 결과 전 `downloadCancelRequested`를 한 번 보고 지운 뒤 `DOWNLOAD.complete()`를 세우기 전까지의 틈에 `[다운로드 취소]`가 들어오면 `cancelDownload()`는 `true`를 돌려주고(안내 없음) 결과는 성공이라 설치 화면이 열렸습니다 → 판정 · 정리 · `complete()`를 `DL_LOCK` 한 곳에서 하고 `cancelDownload()`도 같은 잠금으로 검사 · 기록. 테스트: 소스 계약 + `shouldOpenInstallAfterResult` 진리표.
2. **벽시계 경과 ms** (`UpdateCenter` 워커): `endedAt - startedAt`은 기기 시각이 뒤로 가면 음수(→ 0 ms로 사라짐), 앞으로 가면 600,000 ms 초과로 기록에서 버려졌습니다 → 단조 `UpdateProgress.elapsedMs`. 테스트: 0/음수/1 ms 미만/상한/래프어라운드.
3. **다운로드 이력 비우기와 append 경합** (`UpdateCenter`): `[받기 이력 비우기]`가 지운 직후 작업 스레드의 옛 읽기가 옛 기록을 되살릴 수 있었습니다 → `DOWNLOAD_HISTORY_LOCK`.
4. **분류 없는 200자 사유가 다이얼로그 제목을 여러 줄로 늘리던 것** (`DownloadHistory.detailTitle`): `reason(rec)`의 원문 폴백을 쓰면 제목이 200자가 됩니다 → 제목은 분류된 라벨만(`UpdateHistory.failureReason` · 공간 부족 · SHA), 아니면 기본 제목.
5. **같은 진행 문구를 200ms마다 다시 쓰던 것** (`MainActivity` 틱): polite live region에서 같은 글자 · 같은 설명을 반복해 낭독이 중복될 수 있었습니다 → 같은 글자는 `setText` 생략, `contentDescription`은 낭독 키가 바뀔 때만.
6. **`[다시 받기]` 가드 · 빈 다이얼로그** (`MainActivity.startRedownload` · `showDownloadHistoryDetail`): 확인 · 받기 진행 중이면 무시, null · 성공 · 취소 기록과 빈 본문은 다이얼로그를 열지 않습니다.
7. **공간 부족 다음 행동 문구** (`DownloadHistory.ACTION_SPACE`): 공간 부족은 `[다시 받기]` 버튼이 없는데 문구가 그 버튼을 가리키던 것을 `[업데이트 설치]`로 고쳤습니다.

### 검증

- `sh tests/run-tests.sh`: **5224 체크** 통과 (v0.1.33 5141 + v0.1.34 83체크: `v0134Features` · `v0134Audit` · `v0134Release`).
- `zipalign -c 4` 통과, `apksigner verify --verbose --print-certs`: v3-only · 기존 서명키 `1388fdf8…38219`.
- `aapt dump badging`: `versionCode 44` · `versionName 0.1.34` · 권한 8개(추가 없음) · 리시버 0개.
- APK `NextStop-0.1.34.apk` 바이트 · SHA-256 · 라이브 `AppUpdater` 실측은 `docs/releases/v0.1.34.md` 검증 절에 기록.

### v0.1.35 후보 (다음 버전)
1. **실시간 열차 도착 · 환승 경로 안내**: 공공데이터포털 인증키가 입력된 경우에만 열차 도착 API로 남은 정거장을 실제 위치 기준으로 보여 주고, 환승 노선의 다음 열차를 한 줄로 덧붙입니다.
2. **실기기 검증 1차(OPD2515 · iPhone · 360dp 폰)**: 받기 실패 상세 다이얼로그 · `[다시 받기]` · 진행 줄 TalkBack 낭독 구간(10% · 1 MB) · 결과 콜아웃 live region을 실기기에서 확인합니다.
3. **받기 상세 실패 줄 롱프레스 복사 + 다운로드 소요 시간 강조**: 실패 줄을 길게 누르면 상세와 같은 가린 본문을 복사하고(SmoothOS v0.5.4 파리티), 받기 이력 요약에 성공 · 실패 평균 소요 ms를 한 줄로 붙입니다.

## v0.1.33 — 2026-12-29

`versionCode 43` · `versionName 0.1.33` · 같은 서명키(v3-only)와 같은 8개 권한(추가 0 · 새 리시버 0). README 6개 언어(한국어 우선). (43번째 릴리스: 받기 이력(신규 `DownloadHistory` — 최근 3건 구조화 기록: 성공·취소·실패·저장 공간 부족·SHA · 시도 횟수 `attempts` · 경과 ms · 실패 분류 · 전체/성공/실패 필터 칩 `전체 3`/`성공 1`/`실패 2` · 요약 `최근 3건 중 성공 1건 (33%)` · `[받기 이력 비우기]` 확인 창 · `download_filter` prefs(빈 기록 렌더에서 덮어쓰지 않음) · `DiagnosticLog` `download history` 블록) + 가로 진행 막대(`UpdateProgress.barState` — 단색 `Views.SliderTrack`, 0% 그라데이션 · `BAR_HIDDEN`/`BAR_INDETERMINATE` · TalkBack 제외) + 십진 KB/MB 진행률(`UpdateProgress.size`/`format`, `1024²` MB 제거) + 불변 `DownloadProgress` 스냅샷(`DL_LOCK`) + 교차 패치(PadCTS v1.3.14 · PadFont v1.3.11 · PayCal v0.5.8 · SmoothOS v0.5.3: `maskTokens` `Authorization: Bearer ghp_…` 이중 마스킹 `Bearer ******` → `Bearer ***` 정규화·멱등 · `AUTH_HEADER` 1글자 헤더 값 가림 · 쿼리 규칙이 인증 헤더 이름 제외(`authorization=token xyz` → `authorization=token ***`) · 빈 기록 렌더 필터 보존) + 사용자 UI 지시(헤더 행 전체 탭 — `Views.disclosure`·`settingsGroupRow` 셰브런 `clickable=false`·`focusable=false`·`IMPORTANT_FOR_ACCESSIBILITY_NO`·`MATCH_PARENT` 로 행 전체(48/56dp) 토글, 자식 글자 TalkBack 제외; NextStop에 `?` 도움말 토글 없음 → 교체 대상 없음 근거 기록) + 5종 심층 감사(`startUpdateDownload` 다운로드 시작 전 `render()` 순서 → 취소 버튼·막대 첫 렌더 누락 · `cancelDownload` `isDelivering()` 거부 + `downloadCancelTooLate`/`shouldOpenInstallAfterResult` 늦은 취소 · 진행 스냅샷 찢김 · 십진 위반 · `maskTokens` 이중 마스킹/짧은 값 누수 · 설정 묶음 제목·요약 TalkBack 중복) · 회귀 테스트 5141체크 PASS·문서 6개 언어 갱신)

### 필수 구현 1 — 받기 이력 (`DownloadHistory` 신규 순수 Java · `UpdateCenter` · `DiagnosticLog` · `MainActivity`)
1. **`DownloadHistory`**: `MAX_RECORDS = 3` · `MAX_RAW_CHARS = 6144` · `MAX_FILE_CHARS = 80` · `MAX_DETAIL_CHARS = 200` · `MAX_ATTEMPTS = 10` · `MAX_ELAPSED_MS = 600000L`, 결과 코드 `ok`/`canceled`/`space`/`sha`/`failed`, `resultFor(ok, reasonKey, detail)` · `resultLabel` · `reason`(HTTP 503 · 오프라인 · 시간 초과 · 저장 공간 부족 · SHA-256 검증 실패) · `cleanFile`/`cleanDetail`(ANSI/제어 제거 · 토큰 마스킹 · 서로게이트 안전 상한) · `cleanAttempts`/`cleanElapsed`/`elapsedText` · `line(rec, timeText)`(`성공 · 12-29 22:40 · 시도 1회 · 376 ms · NextStop-0.1.33.apk` / `취소 · … · 시도 1회 · 120 ms` / `실패 · … · 시도 3회 · 2,400 ms — HTTP 503`).
2. **필터·요약·저장**: `FILTER_ALL`/`FILTER_SUCCESS`/`FILTER_FAILURE` · `normalizeFilter` · `filterLabel` · `filter` · `count` · `chipLabel`(`전체 3` · `성공 1` · `실패 2`) · `summaryLine` · `emptyFilterText` · `append`(최신 우선 3건 compact JSON, 잘못된 코드/시각 무시) · `parse`(비배열·상한 초과·타입 불일치·소수/음수 attempts·ms 거부, 옛 기록 허용, 최악 3건 왕복).
3. **`UpdateCenter`**: `KEY_DOWNLOAD_HISTORY = "download_history"` · `KEY_DOWNLOAD_FILTER = "download_filter"` · `downloadHistory` · `clearDownloadHistory`(기록+필터) · `downloadFilter`/`setDownloadFilter`(SafePrefs·가드) · `appendDownloadRecord`(워커 정상·`Throwable`·거절 경로 모두, `deliver` 전에 기록, 시도 횟수는 `onRetry`의 `retryNumber + 1`).
4. **`DiagnosticLog`·`MainActivity`**: `Report.downloadHistory` · `downloadHistoryLines`(최대 3줄 · `text()` 접기·마스킹·80자) → `download history: N entries` 블록. 카드 `받기 이력 (최근 N건)` · 요약 · 전체/성공/실패 칩 · `• …` 줄 · `[받기 이력 비우기]`(공용 `showGlassDialog` 확인 창 `받기 이력을 비울까요?`) · `downloadFilter` 인스턴스 상태+prefs 저장(빈 기록 렌더에서 `전체`로 덮어쓰지 않음).

### 필수 구현 2 — 진행 막대 `barState` · 십진 KB/MB · 불변 스냅샷 · 늦은 취소 (`UpdateProgress` · `UpdateCenter` · `MainActivity`)
1. **`UpdateProgress.barState(active, canceling, done, total)`** — 활성·총량 있음 → `percent()`(0..100), 총량 미정 → `BAR_INDETERMINATE = -1`, 비활성·취소 중 → `BAR_HIDDEN = -2`. `MainActivity.applyUpdateProgressBar`가 `GONE`/미정/결정적으로 적용하고 결정적 막대는 기존 `Views.SliderTrack`(단색 트랙·채움, 0% 그라데이션), 막대는 `IMPORTANT_FOR_ACCESSIBILITY_NO`.
2. **십진 표기** — `UpdateProgress.size(bytes)`(`999 B` · `662.68 KB` · `1.40 MB` · `1.00 GB`), `format(done, total)` = `47% · 662.68 KB / 1.40 MB`, `unknown(done)` = `662.68 KB 수신 · 전체 크기 확인 중`; 이전 `1024 × 1024` 기반 `megabytes()` 삭제.
3. **불변 스냅샷** — `UpdateCenter.DownloadProgress`(`active`·`canceling`·`verifying`·`done`·`total`·`retry`·`retryMax`·`attempts`, 모두 `final`, `barState()`) · `downloadProgressSnapshot()`(`DL_LOCK` 동기화) · 워커 진행/검증/재시도 기록도 같은 잠금 안 · `downloadProgressText(snapshot)`(취소 중이면 `다운로드를 취소하는 중…`).
4. **늦은 취소·첫 렌더** — `cancelDownload()`가 `DOWNLOAD.isDelivering()`이면 `false`, `downloadCancelTooLate`·`consumeCancelTooLate()`·`UpdateProgress.shouldOpenInstallAfterResult(ok, cancelTooLate)`로 화면은 자동 설치를 멈추고 `다운로드가 이미 끝나 취소하지 못했습니다 — 받아 둔 업데이트는 [업데이트 설치]에서 설치할 수 있습니다` 안내; `startUpdateDownload`는 `downloadAndVerify`를 `render()`보다 먼저 호출; `handleUpdateDownloadResult`는 200ms 틱 중지.

### 필수 구현 3 — 사용자 UI 지시: 헤더 행 전체 탭 · `?` 도움말 토글 없음 근거
1. **헤더 행 전체 탭**: `Views.disclosure`·`settingsGroupRow` 헤더 행 `clickable`·`focusable`(48/56dp) 단일 `OnClickListener`; 셰브런 `op_ic_expand_more` `setClickable(false)`·`setFocusable(false)`·`IMPORTANT_FOR_ACCESSIBILITY_NO`·`MATCH_PARENT` 로 행 높이 전체를 채워 화살표·아래 여백·제목·빈 공간 어디를 눌러도 토글; 제목·요약 자식 글자는 TalkBack 제외.
2. **`?` 도움말 토글 없음**: `MainActivity`·`Views`에 `setText("?")`·`op_ic_help.xml` 없음(v0.1.21 CHANGELOG에도 해당 없음 확인) → 맨 글자 `?` 교체 대상 없음, 정보 표시는 기존 선형 원형 `op_ic_info` 유지.

### 교차 패치 (`PadCTS v1.3.14` · `PadFont v1.3.11` · `PayCal v0.5.8` · `SmoothOS v0.5.3`)
1. **`UpdateHistory.maskTokens`**: `AUTH_HEADER`가 마스킹 꼬리(`ghp_***`)·별표 뭉치(`******`)를 한 값으로 소비 → `Authorization: Bearer ghp_…` = **`Authorization: Bearer ***`**(이전 `Bearer ******`, 멱등), 값 최소 1자 → `X-Api-Key: ab` = `X-Api-Key: ***`, `BEARER`도 `Bearer ghp_***`·`Bearer ******` 정규화, `isAuthHeaderName`으로 쿼리 규칙 중복 가림 방지(`authorization=token xyz` → `authorization=token ***`).
2. **빈 기록 렌더 필터 보존**: 받기 이력 필터를 prefs에서 읽고, 기록이 0건인 렌더는 저장된 필터를 덮어쓰지 않음(비우기만 초기화).

### 5종 심층 감사 (`reference-skills/README.md`)에서 재현·수정한 결함
1. **다운로드 시작 직후 취소 버튼·막대 누락** (`startUpdateDownload` `render()` 순서) → `downloadAndVerify` 뒤 `render()`.
2. **검증 뒤 취소가 설치 화면을 열음** (`cancelDownload`/`isDelivering`/`downloadCancelTooLate`/`shouldOpenInstallAfterResult`) → 자동 설치 중단·안내.
3. **진행 스냅샷 찢김** → `DL_LOCK` + 불변 `DownloadProgress`.
4. **십진 규칙 위반 진행률** (`1024²` MB) → 십진 `size`/`format`.
5. **`maskTokens` 이중 마스킹·짧은 헤더 값 누수** → 정규화·1자·쿼리 제외.
6. **TalkBack 중복 낭독**(설정 묶음 제목·요약·셰브런) → 자식 접근성 제외.

### 검증
- `sh tests/run-tests.sh`: **5141 체크** 통과 (v0.1.32 5046 + v0.1.33 95체크: `v0133Features` · `v0133Audit` · `v0133Release`).
- `zipalign -c 4` 통과, `apksigner verify --verbose --print-certs`: v3-only · 기존 서명키 `1388fdf8…38219`.
- `aapt dump badging`: `versionCode 43` · `versionName 0.1.33` · 권한 8개(추가 없음) · 리시버 0개.
- APK `NextStop-0.1.33.apk` 670,875 bytes (670.88 KB · 0.67 MB) · SHA-256 `d64f20b044763d25dd518864a3e4af3db4bb1aa045878a31a3eed1f5840ecdad`.
- 라이브 `AppUpdater.fetchLatest()`·실제 302 `Location` 통과·`downloadVerified` 실다운로드 결과는 `docs/releases/v0.1.33.md` 검증 절에 기록.

### v0.1.34 후보 (다음 버전)
1. **실시간 열차 도착·환승 경로 안내**: 공공데이터포털 인증키가 입력된 경우에만 열차 도착 API로 남은 정거장을 실제 위치 기준으로 보여 주고, 환승 노선의 다음 열차를 한 줄로 덧붙입니다.
2. **실기기 검증 1차(OPD2515·iPhone·360dp 폰)**: 받기 이력 칩·`[받기 이력 비우기]`·진행 막대·설정 아코디언 헤더 전체 탭을 실기기에서 확인합니다.
3. **받기 이력 상세 보기 + 다음 행동**: 실패 줄을 누르면 토큰 가린 전체 사유와 경과 시간을 다이얼로그로 보여 주고 `[다시 받기]`를 붙입니다.

## v0.1.32 — 2026-12-29

`versionCode 42` · `versionName 0.1.32` · 같은 서명키(v3-only)와 같은 8개 권한(추가 0 · 새 리시버 0). README 6개 언어(한국어 우선). (42번째 릴리스: 확인 기록 접기/펼치기(`MIN_COLLAPSE_RECORDS = 3` · `collapsible` · `visibleRecords` · `toggleLabel` `자세히 보기`/`접기` · `toggleA11y`, 접힘 = 최신 1건) + 실패 줄 탭 상세 다이얼로그(`Record.detail` 최대 `MAX_DETAIL_CHARS = 400` · `sanitizeDetail` · `detailTitle` · `detailMessage` · `detailA11y` · 기존 `showGlassDialog` + `[복사]`) + `AccordionPrefs`(ui prefs `open.update_history` 허용 목록 · `staleKeys` · `bool`, `onCreate` 고아 정리, 3건 미만·기록 비우기 시 삭제) + 교차 패치(PadCTS v1.3.12 · PayCal v0.5.7 · SmoothOS v0.5.2: `[진단 공유]` `EXTRA_SUBJECT` `NextStop v0.1.32 진단` · `diagShareBody` 머리말 `필터 선택: … · 요약: …` · `filterStateLine` · `shareFallbackMessage` `공유 앱이 없어 복사했습니다` · `storeVerifiedApk`/`.part` 캐시 디렉터리 심링크 거부 · 일반 파일만 `deletePart` · `cleanupAfterVerified` 공유로 무관한 `*.part` 보존 · `Error` 시에도 `.part` 미잔존 · 검증된 다운로드 뒤 pending prefs 쓰기 `try/catch (RuntimeException)` 분리) + 5종 심층 감사(손상 prefs `getAll()` 무가드 6곳 · `isSymlink` fail-open · pending prefs 예외로 성공 다운로드가 실패로 뒤집힘 · `storeVerifiedApk` 맨 `tmp.delete()`와 중복 정리 루프 · 지역 변수 `historyExpanded` 필드 가림) · 회귀 테스트 5046체크 PASS·문서 6개 언어 갱신)

### 필수 구현 1 — 확인 기록 접기/펼치기 + 실패 상세 다이얼로그 (`UpdateHistory` · `AccordionPrefs` · `Views` · `MainActivity`)
1. **접이식 기록**: `UpdateHistory.MIN_COLLAPSE_RECORDS = 3` · `collapsible(List)` · `visibleRecords(List, boolean)`(접힘 = 최신 1건, 펼침 = 최대 5건) · `toggleLabel(expanded)`(`자세히 보기`/`접기`) · `toggleA11y(List, boolean)`(`확인 기록 5건 자세히 보기`). 필터로 표시 행이 2건 이하이면 토글 없이 전체를 그립니다.
2. **실패 상세**: `UpdateHistory.MAX_DETAIL_CHARS = 400` · `Record.detail`(JSON `detail`, 카드 120자 상한을 넘을 때만 저장, 옛 기록·잘못된 타입은 `error`로 대체) · `sanitizeDetail(raw)`(정리 → `maskTokens` → 400자, 서로게이트 안전) · `detailTitle`(`확인 실패 상세 · HTTP 403 (한도 초과·접근 거부)` 등) · `detailMessage`(시각 · 소요 ms / 결과 / 오류 사유 / 다음 행동) · `detailA11y`. `MainActivity.showHistoryDetail`이 기존 공용 `showGlassDialog`로 보여 주고 `[복사]`·`[닫기]` 버튼을 둡니다(`copyToClipboard(message)`).
3. **저장·재시작 보존**: 신규 `AccordionPrefs`(순수 Java) — `KEYS = {trip_details, trip_estimate, update_history}`, `openPref`, `isKnownPref`, `staleKeys`, `bool`. `ui` prefs `open.update_history`에 펼침 상태를 저장하고 `cleanOrphanAccordionPrefs()`가 `onCreate`에서 고아·손상 키만 지웁니다. 기록이 3건 미만이거나 `[기록 비우기]` 뒤에는 키를 지웁니다. 실패 줄은 신규 `Views.tapCaption`(48dp 최소 터치 · 리플 · 포커스 · TalkBack 설명)으로 탭합니다.

### 필수 구현 2 — 교차 패치: `[진단 공유]` 템플릿 · `storeVerifiedApk`/`.part` 정리 · pending prefs 가드 (`UpdateHistory` · `MainActivity` · `AppUpdater` · `UpdateCenter`)
1. **진단 공유 템플릿**: `diagShareSubject(version)` = `NextStop v0.1.32 진단`(`EXTRA_SUBJECT`) · `filterStateLine(filter, records)` = `필터 선택: 전체 5` · `diagShareBody(version, report, filter, records)` 머리말 `NextStop v0.1.32 업데이트 진단 · 필터 선택: 전체 5 · 최근 5건 중 성공 3건 (60%)` · `shareFallbackMessage(copied)` = `공유 앱이 없어 복사했습니다` / `공유 앱이 없고 진단 정보도 복사하지 못했습니다`. 보고서가 비면 빈 공유를 열지 않고, 버전은 24자 상한·줄바꿈 접기.
2. **`storeVerifiedApk`/`.part`**: 캐시 디렉터리 심링크를 `mkdirs` 전에 거부, `deletePart(tmp)`(일반 파일·비링크만)로 네 오류 경로 정리, `cleanupAfterVerified`를 `downloadVerified`와 공유해 `NextStop-*.apk`/`.apk.part`/`.apk.idsig`만 지우고 무관한 `*.part`는 보존. `Error`·`IOException` 뒤 `.part` 미잔존.
3. **pending prefs 가드**: `UpdateCenter.downloadAndVerify`가 `downloadVerified` 성공 뒤 `pending_apk`·`pending_sha` 쓰기를 자체 `try/catch (RuntimeException)`로 감싸 검증된 다운로드를 실패로 보고하지 않습니다.
4. **실제 GitHub 302 `Location`(서명 쿼리 ~949자) 통과 라이브 검증** 유지.

### 5종 심층 감사 (`reference-skills/README.md`)에서 재현·수정한 결함
1. **손상 prefs `getAll()` 무가드** (`MainActivity.intSetting`·`stringSetting`, `AlightRunner.prefText`, `Views.disclosure` 읽기/쓰기, `LiquidGlassDrawable.uiPrefs`, `GlassDock.DockScroll`) → `try/catch (RuntimeException)` 기본값 흡수(v0.1.28 `boolSetting`과 같은 기준).
2. **`AppUpdater.isSymlink` fail-open** → 검사 예외 시 `true`(fail-closed).
3. **검증된 다운로드가 pending prefs 예외로 실패로 뒤집힘** → 자체 `try/catch (RuntimeException)`.
4. **`storeVerifiedApk` 맨 `tmp.delete()`·중복 정리 루프** → `deletePart` + `cleanupAfterVerified` 하나로.
5. **지역 변수 `historyExpanded`가 최근 하차 기록 아코디언 필드 가림** → `histOpen`으로 이름 변경.

### v0.1.33 후보 (다음 버전)
1. **실시간 열차 도착·환승 경로 안내**: 공공데이터포털 인증키가 입력된 경우에만 열차 도착 API로 남은 정거장을 실제 위치 기준으로 보여 주고, 환승 노선의 다음 열차를 한 줄로 덧붙입니다.
2. **실기기 검증 1차(OPD2515·iPhone·360dp 폰)**: `[자세히 보기]` 토글·실패 상세 다이얼로그·`[복사]`·`[진단 공유]` 제목/머리말을 실기기에서 확인합니다.
3. **받기 이력 필터·`[받기 이력 비우기]`**(SmoothOS v0.5.2 교차 패치): 최근 다운로드 결과(시도 횟수·경과 ms·실패 분류)를 성공/실패 칩으로 보고 비우는 확인 창을 둡니다.

### 검증
- `sh tests/run-tests.sh`: **5046 체크** 통과 (v0.1.31 4962 + v0.1.32 84체크: `v0132Features` · `v0132Audit` · `v0132Release`).
- `zipalign -c 4` 통과, `apksigner verify --verbose --print-certs`: v3-only · 기존 서명키 `1388fdf8…38219`.
- `aapt dump badging`: `versionCode 42` · `versionName 0.1.32` · 권한 8개(추가 없음) · 리시버 0개.
- 라이브 `AppUpdater.fetchLatest()`·실제 302 `Location` 통과·`downloadVerified` 실다운로드 결과는 `docs/releases/v0.1.32.md` 검증 절에 기록.

## v0.1.31 — 2026-12-29

`versionCode 41` · `versionName 0.1.31` · 같은 서명키(v3-only)와 같은 8개 권한(추가 0 · 새 리시버 0). README 6개 언어(한국어 우선). (41번째 릴리스: 업데이트 다운로드 재시도 진행 안내(`다시 시도 1/2` — `ProgressListener.onRetry` · `UpdateProgress.retryLabel`/`withRetry` · `dlRetry`/`dlRetryMax`) + 사용자 취소(`[다운로드 취소]` → `UpdateCenter.cancelDownload` 작업 스레드 인터럽트 · `downloadCancelRequested` 선취소 기억 · `interrupted` 재시도 없음 · `.part` 정리 · 대기 APK 보존) + 교차 패치(PadCTS v1.3.11 · PayCal v0.5.6 · SmoothOS v0.5.0: 확인 기록 5건 `MAX_RECORDS = 5` · `MAX_RAW_CHARS = 8192` · 토큰 마스킹 `maskTokens` 멱등 · `시간 초과 (16초 예산)` 라벨 · 다운로드 전체 3분 예산 `DOWNLOAD_TOTAL_MS = 180000` · `downloadDeadline` · 나노초 정확 `UpdateCheck.expired` · `hopTimeout` 읽기/연결 축소 · `startCheck` 조용한 자동 확인 보호 · `execute()`/`MAIN.post` 거절 시 `CHECK`/`DOWNLOAD` `SingleFlight` 리셋) + 5종 심층 감사(취소한 워커의 인터럽트 플래그가 단일 스레드 `NET` 실행기를 오염 · 워커 시작 전 취소 유실 · 실패 직후 취소가 네트워크 오류로 덮임 · 리스너 `onRetry` 예외 · `sanitizeError` 마스킹 순서) · 회귀 테스트 4962체크 PASS·문서 6개 언어 갱신)

### 필수 구현 1 — 재시도 진행 안내(`다시 시도 1/2`) + 사용자 취소 (`AppUpdater` · `UpdateProgress` · `UpdateCenter` · `MainActivity`)
1. **재시도 알림**: `AppUpdater.ProgressListener.onRetry(retryNumber, maxRetries)`(기본 메서드, 첫 재시도 `(1, 2)`), `notifyRetry`가 리스너 예외를 삼킴. `downloadWithRetries`가 재시도 시도 직전(`attempt > 1`) `notifyRetry(listener, attempt - 1, tries - 1)` 후 `notifyProgress(listener, 0, -1)`로 진행률을 초기화합니다.
2. **진행 문구**: `UpdateProgress.retryLabel(1, 2) = "다시 시도 1/2"` · `withRetry(retry, max, text)` → `"다시 시도 1/2 · 내려받는 중 42% · 0.9 / 2.1 MB"`(재시도 중에만). `UpdateCenter`가 `dlRetryMax`→`dlRetry` 순으로 기록하고 `downloadProgressText()`가 `withRetry(...)`로 감쌉니다(`downloadRetry()`·`downloadRetryMax()` 노출).
3. **취소 경계**: `UpdateCenter.cancelDownload()` — `DOWNLOAD.isBusy()`일 때 `downloadCancelRequested = true`, `downloadWorker.interrupt()`. 워커는 시작 시 `downloadCancelRequested`면 자기 인터럽트. `AppUpdater.downloadWithRetries`는 시도 전·시도 사이·`Sleeper.sleep` 중·실패 직후 어디서든 인터럽트면 `"interrupted"`(`DownloadResult.isCancelled()`, `isRetryableDownloadError("interrupted") = false` — 재시도 없음), 스트림 루프는 매 청크마다 인터럽트를 확인해 `IOException("interrupted")`, `finally`가 `.part`만 지우고 기존 대기 APK는 보존합니다. 워커 종료 시 `Thread.interrupted()`로 플래그를 지워 `NET` 풀 스레드를 오염시키지 않습니다.
4. **UI**: 내려받는 동안 기존 `Views.button` 한 줄에 **[다운로드 취소]**(TalkBack `업데이트 다운로드 취소`), `handleUpdateDownloadResult`는 `"interrupted"`이면 중립 안내 `다운로드를 취소했습니다 — 받아 둔 업데이트는 그대로입니다`(실패 경고·[다시 시도] 없음).

### 필수 구현 2 — 교차 패치: 확인 기록 5건 · 토큰 마스킹 · 16초 예산 라벨 · 3분 예산 · `startCheck` 보호 (`UpdateHistory` · `UpdateCheck` · `AppUpdater` · `UpdateCenter`)
1. **확인 기록 5건**: `UpdateHistory.MAX_RECORDS = 5`, `MAX_RAW_CHARS = 8192`(최악 5건 왕복). 카드 `확인 기록 (최근 N건)`·칩 `전체 5`·`summaryLine` `최근 5건 중 성공 3건 (60%)`·`DiagnosticLog` 기록 줄 모두 5건 상한.
2. **토큰 마스킹**: `UpdateHistory.maskTokens(String)` — GitHub 토큰(`ghp_` 등 → `ghp_***`), `Authorization`/`Proxy-Authorization`/`X-Api-Key`/`X-Auth-Token` 헤더 값, 단독 `Bearer` 토큰, URL `user:pass@`, 비밀스러운 쿼리·폼 파라미터(`token`·`sig`·`signature`·`X-Amz-*`·`key`·`api_key`·`password`·`secret`·`auth`·`_key`·`_sig`·`pwd`·`sas`·`sid` → `name=***`, `sp`/`sv`/`se`/`sr` 유지). 멱등·null 안전. `sanitizeError`가 정제 → 마스킹 → 120자 자르기 순으로 적용.
3. **`(16초 예산)` 타임아웃 라벨**: `timeoutBudgetLabel()` = `시간 초과 (16초 예산)`(`UpdateCheck.TOTAL_MS / 1000`). `failureReason`의 시간 초과 분류가 이 라벨을 쓰고 `nextAction`은 `startsWith("시간 초과")`.
4. **3분 다운로드 예산**: `AppUpdater.DOWNLOAD_TOTAL_MS = 180_000`, `downloadDeadline(startNanos)`(넘침 클램프). `UpdateCheck.expired(deadline, now)` 나노초 정확(1 ns 전은 예산 안, 마감 순간 만료, `deadline > now` 넘침은 예산 남음, `NO_DEADLINE`은 만료 없음). `downloadWithRetries(..., deadlineNanos)`와 읽기 루프가 `expired`를 확인하고, `openFollowingRedirects(url, deadlineNanos)`가 홉마다 `hopTimeout(DOWNLOAD_TIMEOUT_MS, deadlineNanos, now)`로 connect/read 타임아웃을 남은 예산으로 줄입니다. `remainingMs`·`hopTimeout`의 뺄셈 넘침 가드를 `deadline > now`로 단순화.
5. **`startCheck` 보호**: 수동 확인이 도는 중 조용한 자동 확인(`adoptable=false`)은 `CHECK.adopt` 없이 건너뜁니다(수동 콜백 가로채기·중복 다이얼로그 방지). 조용한 확인이 도는 중일 때 다른 조용한 호출자만 `UpdateCheck.enqueue`(상한 4). `CHECK_NET.execute` 거절 → `CHECK.reset()`·`checkAdoptable=false`·`checkQueue=null` + `cb.onChecked(false, null, false, err)`, `MAIN.post` 거절 → `CHECK.reset()`. 다운로드의 `NET.execute`·`deliver`의 `MAIN.post` 거절도 `DOWNLOAD.reset()` 후 실패 전달.

### 5종 심층 감사 (`reference-skills/README.md`)에서 재현·수정한 결함
1. **취소한 워커의 인터럽트 플래그가 단일 스레드 `NET` 실행기를 오염**: 플래그가 남으면 같은 풀 스레드의 다음 다운로드가 첫 시도도 못 하고 `interrupted`로 실패 → `downloadWorker = null`·`downloadCancelRequested = false`·`Thread.interrupted()` 뒤 `deliver()`.
2. **워커 시작 전 취소 유실**: `downloadWorker`가 채워지기 전 `[다운로드 취소]`가 눌리면 무시됨 → `downloadCancelRequested`를 기억하고 워커 시작 시 자기 인터럽트.
3. **실패한 시도 직후 취소가 네트워크 오류로 덮임**: catch 직후 `isInterrupted()`면 `interrupted`로 끝내 사용자 의도 우선.
4. **리스너 `onRetry` 예외**: `notifyRetry`가 `RuntimeException`을 삼켜 재시도가 중단되지 않음(테스트: 던지는 리스너로도 시도 2회 성공).
5. **`maskTokens` 순서**: 정제 → 마스킹 → 자르기(끝에 걸친 토큰이 잘린 채 남지 않음).

### v0.1.32 후보 (다음 버전)
1. **실시간 열차 도착·환승 경로 안내**: 공공데이터포털 인증키가 입력된 경우에만 열차 도착 API로 남은 정거장을 실제 위치 기준으로 보여 주고 환승 노선의 다음 열차를 한 줄로 덧붙입니다.
2. **실기기 검증 1차(OPD2515·iPhone·360dp 폰)**: `다시 시도 1/2` 진행 줄·`[다운로드 취소]`·`시간 초과 (16초 예산)` 기록 줄·5건 기록·가린 실패 사유를 실기기에서 확인합니다.
3. **확인 기록 실패 상세 보기 + 접기**: 5건 기록을 최신 1건만 남기고 접기 + 토큰을 가린 원문 사유(최대 400자, 기존 공용 다이얼로그) 보기.

### 검증
- `sh tests/run-tests.sh`: **4962 체크** 통과 (v0.1.30 4911 + v0.1.31 51체크: `v0131Features` · `v0131Audit` · `v0131Release`).
- `zipalign -c 4` 통과, `apksigner verify --verbose --print-certs`: v3-only · 기존 서명키 `1388fdf8…38219`.
- `aapt dump badging`: `versionCode 41` · `versionName 0.1.31` · 권한 8개(추가 없음) · 리시버 0개.
- 라이브 `AppUpdater.fetchLatest()`: `ok=true`, `v0.1.31`, 확인 616 ms · 실제 302 `Location` 949자 통과 · `downloadVerified` 실제 302 경유 658,587 bytes(277 ms · `.part` 미잔존) · `NextStop-0.1.31.apk` 658,587 bytes · SHA-256 `b23e5911c19cafaba276bbb96d51f00a07152400fd6a56c8805e468e5448787d`.

## v0.1.30 — 2026-12-29

`versionCode 40` · `versionName 0.1.30` · 같은 서명키(v3-only)와 같은 8개 권한(추가 0 · 새 리시버 0). README 6개 언어(한국어 우선). (40번째 릴리스: 업데이트 다운로드 재시도(`downloadWithRetries` — 최대 3회 `DOWNLOAD_MAX_TRIES` · 800/1,600 ms `DOWNLOAD_RETRY_BASE_MS` · `.part` 안전 정리 · 선언 `Content-Length` 64 MB 사전 거부 · `short read` 재시도 · ENOSPC `isSpaceFailure` 즉시 중단) + 교차 패치(확인 소요 시간 `elapsedMs` 저장·표시 — PadCTS v1.3.10 패리티 · 엄격 `.sha256` 줄 파서 `parseSha256File` · `reconcileSha` 불일치 거부) + 5종 심층 감사(`UpdateCheck` 시계 뺄셈 오버플로 · `openFollowingRedirects` 소켓 누수 · `Error` 뒤 `.part` 잔존 · 16슬롯 503 테스트 경합) · 회귀 테스트 4911체크 PASS·문서 6개 언어 갱신)

### 필수 구현 1 — 다운로드 재시도(최대 3회, 800/1,600 ms) + `.part` 정리 (`AppUpdater` · `UpdateCenter` · `MainActivity`)
1. **재시도 코어**: `AppUpdater.downloadWithRetries(...)` — 최대 `DOWNLOAD_MAX_TRIES`(3)회, 실패 뒤 `downloadRetryPauseMs`(1회 실패 → 800 ms, 2회 실패 → 1,600 ms, 60초 상한), 시도마다 새 `.part`, 재시도 때 진행률 `(0, -1)` 초기화. `downloadVerified(...)` 공개 API는 그대로 이 코어를 호출합니다.
2. **즉시 중단/재시도 분류**: `isSpaceFailure`(ENOSPC)는 첫 실패에서 즉시 중단. `isRetryableDownloadError`는 5xx·408·429·네트워크 오류·`short read`·`download stalled`만 재시도하고 4xx·정책 거부·64 MB 초과·`SHA-256 mismatch`·`APK size mismatch`·`integrity`·`rename failed`는 최종 실패로 봅니다.
3. **선언 길이 사전 거부 · short read**: `MAX_APK_BYTES`(64 MB)를 넘는 선언 `Content-Length`는 읽기 전에 거부하고, 본문이 선언 길이보다 짧으면 `short read N/M`으로 실패합니다. 실패한 `.part`는 `finally`에서 지우고, 성공 후 `.part`는 남지 않습니다. ENOSPC는 카드에서 `저장 공간이 부족해 내려받지 못했습니다 — 불필요한 파일을 정리한 뒤 다시 시도하세요`로 안내합니다.

### 필수 구현 2 — 교차 패치 (PadCTS v1.3.10 · PadFont v1.3.8 · SmoothOS v0.4.5)
1. **확인 소요 시간(ms)**: `UpdateHistory.Record.elapsedMs` · `MAX_ELAPSED_MS = 60000L` · `cleanElapsed` · `elapsedText`(`1,200 ms`) · `append(raw, ok, at, error, elapsedMs)`(1..60,000 ms만 JSON `"ms"` 저장) · `parse`는 손상된 `"ms"`를 0으로. `UpdateCenter.startCheck`가 `System.nanoTime()`로 재어 성공·실패·`Throwable` 경로 모두 기록하고, 카드 줄(`성공 · 12-29 17:40 · 1,200 ms`)과 진단 보고서 상태 줄·기록 줄에 표시합니다.
2. **엄격 `.sha256` 줄 파서**: `parseSha256File`이 각 비어 있지 않은 줄이 64-hex로 시작하고 끝·공백·탭·`*`이 뒤따르는 형식만 받습니다. 다른 해시 2개·파일명에 박힌 해시·65-hex·`sha256:` 접두 줄은 파일 전체 거부(null).
3. **`reconcileSha` 불일치 거부** · **실제 GitHub 302 `Location`(약 947자) 통과 라이브 검증** 유지.

### 5종 심층 감사 (`reference-skills/README.md`)에서 재현·수정한 결함
1. **`UpdateCheck.remainingMs`/`hopTimeout` 시계 뺄셈 오버플로**: 마감이 `Long.MAX_VALUE` 근처이고 `nowNanos`가 음수이면 뺄셈이 넘쳐 만료로 잘못 처리 → 넘침이면 예산 충분으로 처리.
2. **`openFollowingRedirects` 소켓 누수**: 상태·헤더 읽기 예외 때 `disconnect()` 없이 빠져나감 → `finally { if (!handedOff) conn.disconnect(); }`.
3. **`Error` 뒤 `.part` 잔존**: `Error`가 나면 `.part`가 남음 → `stored` 플래그 + `finally { if (!stored) deletePart(part); }`.
4. **16슬롯 503 테스트 경합**: 고정 250 ms 뒤 17번째 연결을 보내 타이밍에 따라 2체크가 실패 → 503이 관찰될 때까지 프로브하는 결정적 루프.

### v0.1.31 후보 (다음 버전)
1. **실시간 열차 도착·환승 경로 안내**: 공공데이터포털 인증키가 입력된 경우에만 열차 도착 API로 남은 정거장을 실제 위치 기준으로 보여 주고 환승 노선의 다음 열차를 한 줄로 덧붙입니다.
2. **실기기 검증 1차(OPD2515·iPhone·360dp 폰)**: 다운로드 재시도 진행률·ENOSPC 안내·확인 기록 소요 ms·엄격 `.sha256` 자산 업데이트를 확인합니다.
3. **다운로드 재시도 진행 안내 + 취소**: `다시 시도 1/2` 표시와 취소로 작업 끊기.

### 검증
- `sh tests/run-tests.sh`: **4911 체크** 통과 (v0.1.29 4855 + v0.1.30 56체크: `v0130Features` · `v0130Audit` · `v0130Release`).
- `zipalign -c 4` 통과, `apksigner verify --verbose --print-certs`: v3-only · 기존 서명키 `1388fdf8…38219`.
- `aapt dump badging`: `versionCode 40` · `versionName 0.1.30` · 권한 8개(추가 없음) · 리시버 0개.
- 라이브 `AppUpdater.fetchLatest()`: `ok=true`, `v0.1.30`, 실제 302 `Location` 통과 · `NextStop-0.1.30.apk` 658,587 bytes · SHA-256 `3c69110969799da5e3566b57485c2e706350e4ada3750180556cff6a5d2e2d12`.

## v0.1.29 — 2026-12-29

`versionCode 39` · `versionName 0.1.29` · 같은 서명키(v3-only)와 같은 8개 권한(추가 0 · 새 리시버 0). README 6개 언어(한국어 우선). (39번째 릴리스: 확인 기록 필터 칩 건수 배지(`UpdateHistory.count`·`chipLabel` — 전체 3 · 성공 2 · 실패 1) · 최근 성공률 한 줄(`summaryLine` — 최근 3건 중 성공 2건 (67%)) + 업데이트 확인 총 시간 예산 16초(`UpdateCheck.TOTAL_MS = 16000`·홉별 남은 예산 축소·버튼 연타 가드·콜백 큐 상한 4 `MAX_QUEUED_CALLBACKS`) + 교차 패치(`httpStatus` 단어 경계·HTTP 우선 분류·`isHostOnlyOffline`·API digest/.sha256 불일치 거부 확인) + 5종 심층 감사(손상 prefs 쓰기 가드·묵은 기록 뒤 `[다음 행동]` 누락·`hopTimeout` 올림 오버플로) · 회귀 테스트 4855체크 PASS·문서 6개 언어 갱신)

### 필수 구현 1 — 칩 건수 배지 + 최근 성공률 한 줄 (`UpdateHistory` · `MainActivity`)
1. **필터 칩 건수 배지**: `UpdateHistory.count(List, filter)`(전체/성공/실패별 건수, null 안전, 알 수 없는 필터는 전체)와 `chipLabel(filter, history)`가 `choiceChip` 글자에 건수를 붙입니다 — `전체 3` · `성공 2` · `실패 1`. 선택된 칩 TalkBack 설명(`a11y_chip_selected`)도 건수를 함께 읽습니다. 기록이 0건이면 v0.1.28대로 칩 자체를 그리지 않습니다.
2. **최근 3건 성공률 한 줄**: `UpdateHistory.summaryLine(history)`가 `최근 3건 중 성공 2건 (67%)`을 반환하고, 카드의 `확인 기록 (최근 N건)` 아래 `Views.caption` 한 줄로 표시합니다(최신 순 최대 `MAX_RECORDS`=3건, null 건너뜀, 반올림 정수 33%/50%/67%/100%, 기록 없으면 빈 문자열).

### 필수 구현 2 — UpdateCheck 16초 총 예산 · 홉별 남은 예산 · 연타 가드 · 콜백 큐 상한 4 (`UpdateCheck` · `AppUpdater` · `UpdateCenter` · `MainActivity`)
1. **`UpdateCheck`(순수 Java, SmoothOS v0.4.8 방식)**: `FIRST_WAIT_MS = 5000` · `RETRY_PAUSE_MS = 1000` · `RETRY_WAIT_MS = 10000` · `TOTAL_MS = 16000` · `MAX_QUEUED_CALLBACKS = 4` · `NO_DEADLINE` · `deadline` · `remainingMs` · `canRetry` · `hopTimeout` · `enqueue`(오래된 것부터 버림) · `runAll`(반복문 + 콜백별 try/catch).
2. **`AppUpdater` 홉별 남은 예산 축소**: `fetchLatestFromUrls(api, web, UpdateCheck.deadline(System.nanoTime()))` 아래에서 API 5홉 리다이렉트와 `readText(in, deadline)`, 웹 폴백 `fetchLatestTag(web, RETRY_WAIT_MS, deadline)`와 `readHtmlTag(in, max, deadline)`이 홉마다 `UpdateCheck.hopTimeout`만큼만 기다립니다. `canRetry`가 거짓이면 새 연결을 열지 않고 timeout으로 끝납니다(예산 소진 시 최대 16초).
3. **버튼 연타 가드**: `onUpdateCheckClick` · `onUpdateInstallClick`이 렌더보다 먼저 busy 플래그를 세우고 `if (updateBusy || updateChecking) return;`로 두 번째 탭을 무시합니다. `UpdateCenter.startCheck`는 수동/화면 호출을 기존 adopt 규칙으로 교체만 하고 두 번째 가져오기를 시작하지 않습니다.
4. **콜백 큐 상한 4**: 확인 중 도착한 비-adoptable 호출자를 `UpdateCheck.enqueue`로 최대 4개까지 쌓고(가득 차면 오래된 것부터 버림), 결과 전달은 `UpdateCheck.runAll(primary, queued)`로 기본 콜백과 큐를 격리 실행합니다.

### 필수 구현 3 — 교차 패치 (PadRemote v0.1.26 · PadFont v1.3.7 · SmoothOS v0.4.8)
1. **`httpStatus` 단어 경계**: `UpdateHistory.httpStatus(rawError)`은 단어 시작의 `HTTP 400~599` 세 자리만 읽습니다 — `myhttp 500`·`xhttp 403`·`http_403`·`HTTPS 403`·`HTTP 4030`은 0, `redirect HTTP 404`·`fetch http 403`은 코드를 반환.
2. **HTTP 우선 분류**: `failureReason`이 HTTP를 오프라인·시간 초과보다 먼저 봐서 `HTTP 403 / timed out`을 HTTP 403으로 분류하고 `nextAction`도 15분 뒤 재시도 안내를 돌려줍니다.
3. **`isHostOnlyOffline`**: GitHub 호스트 이름만 남은 오류(`api.github.com`)만 오프라인으로 보고, ` / `·`,,,` 같은 구분자만 있는 문자열이나 `notgithub.com`은 오프라인이 아닙니다.
4. **API digest/.sha256 불일치 거부 확인**: `reconcileSha`가 두 출처가 모두 있고 다르면 null, `UpdateCenter.downloadAndVerify`는 `update_sha_failed`로 설치하지 않습니다.
5. **실제 GitHub 302 `Location`(약 953자) 통과 라이브 검증** 유지.

### 5종 심층 감사 (`reference-skills/README.md`)
- **ponytail**: 건수·성공률 규칙을 `UpdateHistory` 순수 Java에 모으고 기존 `choiceChip`·`Views.caption`만 재사용(새 다이얼로그 0개, 다이얼로그 계약 4/4/4/1/4/4 유지). 시간 예산·큐 규칙을 `UpdateCheck` 한 파일로 공유.
- **security-audit-skill**: 같은 뿌리(v0.1.28 startCheck prefs 가드)의 다른 진입점 `available()`·`pendingApk()`·토글/스누즈/펼침 setter 쓰기를 모두 가드. `httpStatus` 단어 경계·HTTP 우선 분류·호스트-only 오프라인으로 실패 분류 오류를 막음.
- **impeccable · taste-skill**: 새 색·그라데이션·장식 타일 없이 칩 글자에 숫자만 더하고, 성공률은 기록 바로 아래 캡션 한 줄. 360dp·1.15×·600dp 폭 예산 통과.
- **ECC**: `v0129Features` · `v0129Audit` · `v0129Release` 회귀 테스트 · `docs/releases/v0.1.29.md` · `docs/SOURCES.md §44` · `docs/BENCHMARK.md §40` · README 6개 언어 갱신.

### 감사에서 재현·수정한 결함
1. **손상 prefs에서 `available()`·`pendingApk()` 쓰기가 렌더를 죽임** (`UpdateCenter`): `available()`(매 카드 렌더)·`pendingApk()`의 PENDING_CLEAR 삭제 쓰기와 `setWaitingInstallPermission`·`snoozeVersion`·`setPopupEnabled`·`setNotesOpen`·`setShaOpen`이 무가드 `edit()…apply()`라 `RuntimeException`을 던졌습니다 → try/catch로 흡수.
2. **마지막 확인 실패인데 기록 쓰기가 실패하면 `[다음 행동]` 누락** (`MainActivity.buildUpdateCard`): `history.get(0)`이 옛 성공 기록이면 `nextAction`이 비었습니다 → `historyAction`이 비었고 `!lastCheckOk`이면 `lastError`로 한 번 더 계산.
3. **`hopTimeout` 올림 나눗셈 오버플로** (`UpdateCheck.hopTimeout`): `leftNanos + 999_999L`이 `Long.MAX_VALUE` 근처에서 음수로 넘쳐 타임아웃이 1ms로 축소됐습니다 → 몫+나머지 올림으로 수정.
4. **교차 패치 오분류** (`UpdateHistory`): `myhttp 500`을 HTTP 500으로, `HTTP 403 / timed out`을 시간 초과로 읽던 문제 → `httpStatus` 단어 경계 + HTTP 우선 분류.

### v0.1.30 후보 (다음 버전)
1. **실시간 열차 도착·환승 경로 안내**: 공공데이터포털 인증키가 입력된 경우에만 열차 도착 API로 남은 정거장을 실제 위치 기준으로 보여 주고, 환승 노선의 다음 열차를 한 줄로 덧붙입니다. 키가 없으면 지금의 시간 비례 추정을 유지합니다.
2. **실기기 검증 1차(OPD2515·iPhone·360dp 폰)**: 건수 배지 칩·성공률 한 줄·16초 예산 타임아웃·자산 바인딩 인앱 업데이트 다운로드를 실기기에서 확인합니다.
3. **업데이트 다운로드 재시도(최대 3회, 800/1600 ms) + `.part` 정리**: 한 번 실패하면 다시 눌러야 하는 다운로드에 재시도 경계를 더하고 로컬 가짜 서버 테스트로 검증합니다.

### 검증
- `sh tests/run-tests.sh`: **4855 체크** 통과 (v0.1.28 4797 + v0.1.29 58체크: `v0129Features` · `v0129Audit` · `v0129Release`).
- `zipalign -c 4` 통과, `apksigner verify --verbose --print-certs`: v3-only · 기존 서명키 `1388fdf8…38219`.
- `aapt dump badging`: `versionCode 39` · `versionName 0.1.29` · 권한 8개(추가 없음).
- 라이브 `AppUpdater.fetchLatest()`: `ok=true`, `v0.1.29`, 실제 302 `Location` 통과 · `NextStop-0.1.29.apk` 654,491 bytes · SHA-256 `448c6845ae5318dcc5d5e33e6edbcc6c9a7d2e26834c84987dddc6e06150119c`.

## v0.1.28 — 2026-12-29

`versionCode 38` · `versionName 0.1.28` · 같은 서명키(v3-only)와 같은 8개 권한(추가 0 · 새 리시버 0). README 6개 언어(한국어 우선). (38번째 릴리스: 확인 기록 전체/성공/실패 필터 칩(`UpdateHistory.FILTER_ALL`·`FILTER_SUCCESS`·`FILTER_FAILURE`) · 진단 로그 `[진단 공유]`(`shareDiagnosticLog` — `ACTION_SEND` text/plain, 새 권한 0개, 실패 시 클립보드 폴백) + 교차 패치(`parseDigestSha256` digest 알고리즘 엄격 검증 · `MAX_DEPTH = 64` JSON 중첩 깊이 상한 · `startCheck` prefs 쓰기 `RuntimeException` 가드) + 5종 심층 감사(`startCheck` 실패 경로 오류 덮어쓰기 방지 · 손상 prefs의 `getAll()` 예외 가드) · 회귀 테스트 4797체크 PASS·문서 6개 언어 갱신)

### 필수 구현 1 — 확인 기록 필터 칩 + 진단 로그 [진단 공유] (`UpdateHistory` · `MainActivity`)
1. **확인 기록 필터 칩(전체/성공/실패)**: `UpdateHistory.FILTER_ALL`("all") · `FILTER_SUCCESS`("success") · `FILTER_FAILURE`("failure") 와 `normalizeFilter` · `filterLabel`("전체" · "성공" · "실패") · `filter(List, String)`(원래 순서 유지, 읽기 전용 목록, null 기록 건너뜀) · `emptyFilterText`("성공 기록이 없습니다." · "실패 기록이 없습니다." · 전체는 빈 문자열). UPDATE 카드의 `확인 기록 (최근 N건)` 아래에 `choiceChip`으로 `[전체][성공][실패]` 칩을 그리며, 칩과 기록 줄 전체가 `if (!history.isEmpty())` 블록 안에 있어 **기록이 0건이면 칩이 보이지 않습니다**. 선택한 필터는 `historyFilter`로 `onSaveInstanceState`에 저장·복원되고 **`[기록 비우기]` 확인 뒤 전체로 초기화**합니다. `[다음 행동]` 콜아웃은 필터와 무관하게 최신 기록(`history.get(0)`) 기준을 유지합니다.
2. **`[진단 공유]` 버튼**: `[기록 비우기]`·`[진단 복사]` 옆에 `[진단 공유]`(TalkBack `최근 확인 기록이 담긴 진단 로그 공유`)를 더하고, `shareDiagnosticLog()`가 `buildDiagnosticLog()`의 가린 보고서를 `Intent.ACTION_SEND` `text/plain`(`EXTRA_TEXT`)으로 공유합니다. **새 권한 0개**(URI 권한·`FileProvider`·`EXTRA_STREAM` 없음), 공유 창을 열지 못하면(`RuntimeException`) 같은 보고서를 `copyWithToast`로 클립보드에 복사하며 성공/실패 토스트를 구분합니다(`공유 창을 열지 못해 진단 로그를 복사했습니다` / `진단 로그를 공유하지도 복사하지도 못했습니다`).

### 필수 구현 2 — 교차 패치 (SmoothOS v0.4.7 · PadFont v1.3.6 · PadCTS v1.3.8)
1. **`digest` 알고리즘 엄격 검증 `parseDigestSha256(digest)`**: `sha256:<64 hex>` 또는 64-hex 값만 소문자로 돌려주고, `sha512:`·`md5:` 등 다른 알고리즘이나 63/65-hex·공백·비hex·빈 값은 null로 거부합니다. `parseReleaseJson`은 자산의 `digest`를 이 함수로 검증해 SHA-256이 아니면 빈 문자열로 두고, `expectedSha`도 실수로 `startsWith("sha256:")` 부분 문자열을 읽지 않고 같은 함수를 씁니다(`sha512:` digest는 `.sha256` 파일로 폴백).
2. **JSON 파서 중첩 깊이 상한 `MAX_DEPTH = 64`**: `AppUpdater.JsonParser`의 object/array 깊이 제한을 유지하고(63개 중첩 배열은 허용, 64개는 거부) `parseReleaseJson`·`parseJsonValue`·`UpdateHistory.parse`가 5000중첩 입력에서 `StackOverflowError` 없이 null/빈 목록을 돌려줌을 회귀 테스트로 고정합니다.
3. **`startCheck` prefs 쓰기 `RuntimeException` 가드**: `UpdateCenter.startCheck`의 실패 응답 경로(`!r.ok`)와 성공 경로 prefs 쓰기를 각각 `try/catch(RuntimeException)`로 감싸, 쓰기가 던져도 `CHECK.complete()`를 건너뛰어 확인 슬롯이 잠기지 않고 실제 오류 문구·성공 결과가 prefs 예외 문구로 덮이지 않게 합니다(예외 경로의 기존 가드와 같은 기준).
4. **실제 GitHub 302 `Location` 통과 라이브 검증** 유지.

### 5종 심층 감사 (`reference-skills/README.md`)
- **ponytail**: 필터 규칙을 순수 Java `UpdateHistory`에 모으고 `choiceChip`·`scrollRow`·`Views.button`·`copyWithToast`만 재사용(새 다이얼로그 0개, 다이얼로그 계약 4/4/4/1/4/4 유지). 공유는 기존 `shareReleasePage`와 같은 try/catch+클립보드 폴백 패턴.
- **security-audit-skill**: `digest` 알고리즘을 파싱 시점에 화이트리스트(`sha256`만)로 검증하고, 공유는 가린 진단 보고서 `text/plain`만(URI 권한·`FileProvider`·`EXTRA_STREAM` 없음, 새 권한 0개). 손상 prefs에서 진단 보고서·불리언 설정 읽기를 가드.
- **impeccable · taste-skill**: 새 색·그라데이션·장식 타일 없이 기존 칩·캡션·버튼만 사용, 필터 칩은 기록 바로 위에, 결과 없음 안내는 목록 자리에. 360dp·1.15×·600dp 폭 예산 통과.
- **ECC**: `v0128Features` · `v0128Audit` · `v0128Release` 회귀 테스트 · `docs/releases/v0.1.28.md` · `docs/SOURCES.md §43` · `docs/BENCHMARK.md §39` · README 6개 언어 갱신.

### 감사에서 재현·수정한 결함
1. **`startCheck` 실패 경로 prefs 쓰기 예외가 실제 오류·성공 결과를 덮음** (`UpdateCenter.startCheck`): `!r.ok` 분기의 prefs 쓰기가 `RuntimeException`을 던지면 바깥 `catch (Throwable)`가 그 예외 문구를 `error`로 덮어 오프라인·HTTP 403 대신 prefs 오류가 기록·표시됐고, 성공 분기에서는 쓰기 예외가 성공 확인을 `확인 실패`로 뒤집었습니다 → 분기별 prefs 쓰기를 각각 `try/catch`로 가드해 실제 오류·성공 결과를 보존하고 `CHECK.complete()`까지 반드시 도달합니다.
2. **손상된 설정 prefs에서 `getAll()` 예외가 화면 렌더·진단 보고서를 죽임** (`MainActivity.boolSetting` · `buildDiagnosticLog`): v0.1.27에서 `UpdateCenter.safe()`만 guarded `getAll()`을 적용해, `boolSetting`(알림 배지 등 매 렌더)과 진단 보고서의 `settings().getAll()`은 손상 prefs에서 `RuntimeException`을 그대로 던졌습니다 → 같은 기준의 `try/catch`(기본값·false)로 흡수합니다.
3. **교차 패치 — `parseReleaseJson`이 SHA-256이 아닌 `digest` 문자열을 그대로 보관** (`AppUpdater.parseReleaseJson` · `expectedSha`): `sha512:<128 hex>`·`md5:<32 hex>`도 자산 `digest`에 남았고 `expectedSha`는 접두사만 보고 부분 문자열을 읽었습니다 → `parseDigestSha256`으로 파싱 시점·검증 시점 모두 `sha256:` 또는 64-hex만 인정합니다.

### v0.1.29 후보 (다음 버전)
1. **실시간 열차 도착·환승 경로 안내**: 공공데이터포털 인증키가 입력된 경우에만 열차 도착 API로 남은 정거장을 실제 위치 기준으로 보여 주고, 환승 노선의 다음 열차를 한 줄로 덧붙입니다. 키가 없으면 지금의 시간 비례 추정을 유지합니다.
2. **실기기 검증 1차(OPD2515·iPhone·360dp 폰)**: 필터 칩·`[진단 공유]`·`[다음 행동]`·`[진단 복사]`·`[기록 비우기]`·자산 바인딩 인앱 업데이트 다운로드를 실기기에서 확인합니다.
3. **필터 칩 건수 표시 + 최근 3건 성공률 한 줄**: `전체 3 · 성공 2 · 실패 1` 건수 배지와 `최근 3건 중 성공 2건(67%)` 요약을 카드 캡션에 더합니다.

### 검증
- `sh tests/run-tests.sh`: **4797 체크** 통과 (v0.1.27 4746 + v0.1.28 51체크: `v0128Features` · `v0128Audit` · `v0128Release`).
- `zipalign -c 4` 통과, `apksigner verify --verbose --print-certs`: v3-only · 기존 서명키 `1388fdf8…38219`.
- `aapt dump badging`: `versionCode 38` · `versionName 0.1.28` · 권한 8개(추가 없음).
- 라이브 `AppUpdater.fetchLatest()`: `ok=true`, `v0.1.28`, 실제 302 `Location` 통과 · `NextStop-0.1.28.apk` 650,395 bytes · SHA-256 `db4d29f0e39fcace2adee5713459341aeabbcfbd3c6726659ea5cb4a394bc33a`.

## v0.1.27 — 2026-12-29

`versionCode 37` · `versionName 0.1.27` · 같은 서명키(v3-only)와 같은 8개 권한(추가 0 · 새 리시버 0). README 6개 언어(한국어 우선). (37번째 릴리스: 확인 기록 3건 진단 로그 연동(`DiagnosticLog.updateHistory`) · 실패별 다음 행동 안내(`UpdateHistory.nextAction`) · `[진단 복사]` 버튼 + 교차 패치(`api.github.com` 다운로드 `releases` 한정 `isAllowedReleasesApiPath` · 자기 버전 자산만 바인딩 `pickApkAsset`/`pickShaAsset` · `SafePrefs`·guarded `getAll()` 타입 안전 pref) + 5종 심층 감사(정제 안 한 오류 문구 `cleanUpdateError` · 실패 뒤 묵은 "최신 버전입니다" · `fallbackRelease` 다운로드 규칙 불일치) · 회귀 테스트 4746체크 PASS·문서 6개 언어 갱신)

### 필수 구현 1 — 확인 기록 진단 연동 + 실패별 다음 행동 안내 (`UpdateHistory` · `DiagnosticLog` · `MainActivity`)
1. **진단 로그에 확인 기록 3건**: `DiagnosticLog.Report.updateHistory` 필드를 추가하고 `build()`가 `update history: N entries` 아래 최대 `UpdateHistory.MAX_RECORDS`(3)줄을 적습니다. 각 줄은 `clean()`으로 ANSI/제어·FORMAT 문자를 걷어 내고 `text()`로 한 줄·민감 정보 마스킹·80자 상한을 거칩니다(`DiagnosticLog.updateHistoryLines`). 빈 줄·빈 값은 건너뛰고 기록이 없으면 줄 자체를 넣지 않습니다. `MainActivity.buildDiagnosticLog()`가 `UpdateCenter.checkHistory(this)`의 최신 3건을 `UpdateHistory.line(rec, formatHistoryTime(rec.atMs))`로 이어 넣습니다 — `[진단 로그 내보내기]`와 `[진단 복사]` 모두 같은 보고서를 씁니다.
2. **실패별 한 줄 다음 행동 `UpdateHistory.nextAction`**: `ACTION_OFFLINE`("인터넷 연결을 확인한 뒤 [업데이트 확인]을 다시 누르세요.") · `ACTION_FORBIDDEN`("GitHub 요청 한도일 수 있습니다. 15분 뒤 다시 확인하거나 [릴리스 페이지 열기]를 누르세요.") · `ACTION_TIMEOUT`("네트워크가 느립니다. 연결을 확인한 뒤 [업데이트 확인]을 다시 누르세요."). `failureReason` 분류 결과로 오프라인·HTTP 403·시간 초과만 안내하고 나머지는 빈 문자열입니다. `nextAction(Record)`는 그 기록이 실패일 때만 안내합니다.
3. **UPDATE 카드**: 마지막 확인 기록(`history.get(0)`)이 실패면 `[다음 행동]` 경고 콜아웃(기존 `Views.callout` · 새 다이얼로그 0개)으로 그 한 줄을 제안하고, 기록이 비어 있으면 `last_ok=false`와 마지막 오류로 같은 안내를 계산합니다.
4. **[진단 복사]**: 기록 줄 아래 `[기록 비우기]` 옆에 `[진단 복사]` 버튼(TalkBack `최근 확인 기록이 담긴 진단 로그 복사`)을 더하고 `copyDiagnosticLog()`가 `copyWithToast(buildDiagnosticLog(), 성공/실패 토스트)`로 복사합니다(빈 글자는 `copyToClipboard`가 먼저 거절).

### 필수 구현 2 — 교차 패치 (SmoothOS v0.4.6 · PadGuard v0.3.0 · PayCal v0.5.1)
1. **`api.github.com` 다운로드 `releases` 한정**: `AppUpdater.isAllowedReleasesApiPath(path)` — `/repos/WaraGe/NextStop/releases` 와 그 하위(`releases/latest` · `releases/tags/<tag>` · `releases/assets/<id>`)만 다운로드 URL로 허용합니다. 예전에는 `/repos/WaraGe/NextStop/…` 아래 issues·pulls·contents·저장소 루트까지 다운로드 대상이었습니다. `isAllowedCheckUrl`(메타·리다이렉트 확인)의 저장소 경로 규칙은 그대로입니다.
2. **자기 버전 자산만 바인딩(형제 앱 `parseLatestRelease` 자산 바인딩에 해당)**: `pickApkAsset(release, version)`은 요청 버전(정규화)이 릴리스 버전과 같고 이름이 정확히 `NextStop-<ver>.apk`인 URL 있는 자산만 고릅니다(`NextStop-v0.1.27.apk` 같은 대체 이름 폴백 제거). `pickShaAsset`은 정확히 `<apk>.sha256`만 — `NextStop-<ver>.sha256` 대체 이름을 뺐습니다.
3. **타입 안전 pref 읽기**: `SafePrefs`의 `getAll()` 스냅샷 + `instanceof` 검사 문자열·정수·불리언·롱 읽기를 유지하고, `UpdateCenter.safe(c)`·`popupEnabled(c)`의 `getAll()` 자체가 손상 prefs로 예외를 던져도 빈 스냅샷(기본값)으로 흡수하도록 `try/catch`를 더했습니다.
4. **실제 GitHub 302 `Location`(서명 쿼리 ~949자) 통과 라이브 검증** 유지.

### 5종 심층 감사 (`reference-skills/README.md`)
- **ponytail**: 다음 행동·진단 줄 규칙을 순수 Java `UpdateHistory.nextAction`·`DiagnosticLog.updateHistoryLines`에 모으고 기존 `Views.callout`·`Views.button`·`copyWithToast`만 재사용했습니다(새 다이얼로그 0개). `pickApkAsset`의 대체 자산 폴백·`pickShaAsset`의 대체 이름을 삭제했습니다.
- **security-audit-skill**: 다운로드 허용 경로를 `api.github.com` releases 하위로 좁히고, 자산 선택을 릴리스 버전·정확한 이름에 묶었으며, 화면·토스트에 나가는 원격/예외 오류 문구를 `UpdateHistory.sanitizeError`로 정제합니다. 진단 기록 줄도 `clean` + `text` 마스킹을 거칩니다.
- **impeccable · taste-skill**: 새 색·그라데이션·장식 타일 없이 기존 경고 콜아웃·캡션·버튼만 썼고, `[다음 행동]` 문구는 결과(실패 기록) 바로 아래에, `[진단 복사]`는 기록 옆에 두었습니다. 360dp·1.15× 폭 예산 안.
- **ECC**: `v0127Features` · `v0127Audit` · `v0127Release` 회귀 테스트 · `docs/releases/v0.1.27.md` · `docs/SOURCES.md §42` · `docs/BENCHMARK.md §38` · README 6개 언어 갱신.

### 감사에서 재현·수정한 결함
1. **화면·토스트에 정제하지 않은 원격·예외 오류 문구** (`MainActivity` `buildUpdateCard`·`onUpdateCheckClick`·`onUpdateInstallClick`·`handleAdoptedCheckResult`·`handleUpdateDownloadResult`): `UpdateCenter.lastError`의 예외 메시지가 ANSI/제어·양방향 문자·줄바꿈을 그대로 담고 카드 본문·`업데이트 확인 실패…`·`다운로드 실패…` 문구로 나갔습니다 → `cleanUpdateError` (`UpdateHistory.sanitizeError`, 빈 값은 `알 수 없는 오류`)로 120자 상한·정제 후 표시합니다.
2. **마지막 확인이 실패해도 예전에 성공해 둔 latest가 남아 있으면 "최신 버전입니다"** (`MainActivity.buildUpdateCard`): 확인은 실패했는데 이전 성공의 `latest`로 "최신 버전입니다 (v…)"를 표시해 사실과 달랐습니다 → `lastCheckOk`가 false면 `확인 실패: …`를 먼저 표시합니다(`hasNewer`면 새 버전 안내 유지).
3. **`fallbackRelease`가 다운로드 허용 규칙과 다른 모양의 자산 URL을 만듦** (`AppUpdater.fallbackRelease`): 대문자 `V`·프리릴리스 꼬리·5마디 태그는 릴리스를 만들 수는 있지만 `/releases/download/<tag>/NextStop-<ver>.apk`가 `releaseDownloadPath`(`v<2~4마디 숫자>`)에서 거부되어 폴백 확인은 성공하고 다운로드만 `disallowed download url`로 실패했습니다 → `version.equals(releaseTagVersion(t))`가 아니면 폴백 릴리스를 만들지 않습니다.

### v0.1.28 후보 (다음 버전)
1. **실시간 열차 도착·환승 경로 안내**: 공공데이터포털 인증키가 입력된 경우에만 열차 도착 API로 남은 정거장을 실제 위치 기준으로 보여 주고, 환승 노선의 다음 열차를 한 줄로 덧붙입니다. 키가 없으면 지금의 시간 비례 추정을 유지합니다.
2. **실기기 검증 1차(OPD2515·iPhone·360dp 폰)**: 확인 기록 3줄·`[다음 행동]` 콜아웃·`[진단 복사]`·`[기록 비우기]` 확인 창·자산 바인딩된 인앱 업데이트 다운로드·환승 대기 복원 뒤 알림 재개를 실기기에서 확인합니다.
3. **확인 기록 실패만 보기 필터 + 진단 로그 [공유]**: 최근 3건 중 실패만 골라 보는 필터와 `ACTION_SEND` 공유(가린 보고서 그대로)를 더합니다.

### 검증
- `sh tests/run-tests.sh`: **4746 체크** 통과 (v0.1.26 4707 + v0.1.27 39체크: `v0127Features` · `v0127Audit` · `v0127Release`).
- `zipalign -c 4` 통과, `apksigner verify --verbose --print-certs`: v3-only · 기존 서명키 `1388fdf8…38219`.
- `aapt dump badging`: `versionCode 37` · `versionName 0.1.27` · 권한 8개(추가 없음).
- 라이브 `AppUpdater.fetchLatest()`: `ok=true`, `v0.1.27`, 실제 302 `Location`(약 949자) 통과 · `NextStop-0.1.27.apk` 650,395 bytes · SHA-256 `5f841c69195be83c975c316d290d2dd29b6bb1a504f8c550b3ebca377ef56be1`.

## v0.1.26 — 2026-12-29

`versionCode 36` · `versionName 0.1.26` · 같은 서명키(v3-only)와 같은 8개 권한(추가 0 · 새 리시버 0). README 6개 언어(한국어 우선). (36번째 릴리스: 업데이트 확인 기록 3줄 `UpdateHistory` · 실패 사유 분류(오프라인·HTTP 403 등) · `[기록 비우기]` 확인 창 + 교차 패치(릴리스 경로 자산 바인딩 `<tag>/<asset>` · `update_notes_open`/`update_sha_open` 위생 · 빈 클립보드 거부 · 재시도 성공 뒤 잔존 오류 문구 정리 · 확인 예외 `last_ok=false` 기록) + 5종 심층 감사)

### 필수 구현 1 — 업데이트 확인 기록 3줄 + 진단 (`UpdateHistory` · `UpdateCenter` · `MainActivity`)
1. **`UpdateHistory.java` 신설(순수 Java)**: `append(raw, ok, atMs, error)`가 최신 결과를 맨 앞에 넣어 최신 `MAX_RECORDS = 3`건의 JSON 배열로 직렬화합니다. 시각이 0 이하이거나 `BackupStamp.MAX_AT_MS` 밖인 새 기록은 버리고, `parse(raw)`는 비배열·4,096자 초과·형식 불일치·정수가 아닌 `at`·범위 밖 시각을 조용히 버립니다. `sanitizeError`는 `DiagnosticLog.clean`으로 ANSI/제어/FORMAT 문자를 걷어 내고 공백을 접으며 `MAX_ERROR_CHARS = 120`자(서로게이트 안전, `…`)로 자릅니다.
2. **실패 사유 분류 `failureReason(error)` · `line(record, timeText)`**: `오프라인` · `시간 초과` · `HTTP 403 (한도 초과·접근 거부)` · `HTTP <코드>` · `보안 연결 실패` · `응답 형식 오류` · `리다이렉트 차단`으로 나눕니다. 분류할 수 없으면 정제한 원문을 보여 줍니다. 카드 한 줄은 `성공 · 12-29 17:40` 또는 `실패 · 12-29 17:40 — 오프라인`입니다.
3. **UPDATE 카드**: `확인 기록 (최근 N건)` 아래 최대 3줄(`• …`, 시각은 `MM-dd HH:mm`)과 `[기록 비우기]` 버튼(TalkBack `업데이트 확인 기록 N건 비우기`)을 둡니다. `[기록 비우기]`는 기존 공용 `showGlassDialog` 확인 창(`확인 기록을 비울까요?` · `비우기`/`취소`)을 거쳐 기록만 지웁니다(새 다이얼로그 0개).
4. **`UpdateCenter`**: `KEY_CHECK_HISTORY = "check_history"` · `checkHistory` · `clearCheckHistory`. `startCheck`의 실패 응답·성공·`catch (Throwable)` 세 경로 모두 같은 시각(`now`/`failedAt`)으로 이력을 남기고, 예외 경로는 `ok=false`·`release=null`·`newer=false`·`last_ok=false`·실패 시각·사유를 기록하며 prefs 쓰기를 `try/catch`로 감쌉니다.

### 필수 구현 2 — 교차 패치 (SmoothOS v0.4.5 · PayCal v0.5.0 · PadGuard v0.2.10)
1. **릴리스 경로 자산 바인딩**: `AppUpdater.releaseDownloadPath(path)`가 `github.com/WaraGe/NextStop/releases/download/` 뒤를 정확히 `<tag>/<asset>` 두 칸으로 좁혀 `v<ver>/NextStop-<ver>.apk` · `NextStop-<ver>.apk.sha256`(태그와 자산 버전 일치, 버전 2~4마디 × 1~4자리)만 허용합니다. `releaseTagVersion`이 태그를 검증하고, 다른 태그·파일명·버전 불일치·대문자 `V`·추가 경로 칸·점 세그먼트·`?query`/`#fragment`·`%`는 거부합니다. 리다이렉트 호스트(`objects.githubusercontent.com`·`release-assets.githubusercontent.com`)와 `api.github.com` 규칙은 유지합니다.
2. **펼침 상태 위생**: `AppUpdater.toggleHygiene`(순수 Java) · `UpdateCenter.hygieneUpdatePrefs` · `KEY_NOTES_VERSION = "update_notes_version"` · `KEY_SHA_APK = "update_sha_apk"` — 새 버전이 없거나 바뀌면 `update_notes_open`을, 대기 APK/SHA가 없거나 바뀌면 `update_sha_open`을 지우고 표식을 맞춥니다. UPDATE 카드를 그릴 때마다 호출합니다.
3. **빈 클립보드 선거부**: `copyToClipboard`가 `text == null || text.isEmpty()`를 즉시 false로 돌려주고, 호출부는 모두 성공/실패 토스트를 구분합니다(`copyWithToast` · 도착 공유 · 토큰 · 진단 로그 · 단축어 URL).
4. **재시도 성공 뒤 잔존 오류 문구 정리**: 조용한 자동 확인 성공 · 재실행으로 넘겨받은 확인(`handleAdoptedCheckResult`) · 확인/설치 클릭 시작에서 `updateNotice`·`updateNoticeError`를 초기화해 이전 실패 문구가 남지 않습니다.
5. **확인 런타임 예외 `last_ok=false` 기록**: `catch (Throwable)` 경로가 이력 3줄에도 같은 실패를 남깁니다.

### 5종 심층 감사 (`reference-skills/README.md`)
- **ponytail**: 기록·분류·자산 바인딩·위생 판정을 순수 Java(`UpdateHistory`, `AppUpdater.releaseDownloadPath`/`toggleHygiene`, `TransferLink.indexOfFirst`/`moveFirst`/`dropThirdFirst`/`normalizeWaitStart`/`boardDescription`)에 모으고 기존 컴포넌트(`Views.caption`·`Views.button`·`showGlassDialog`)만 재사용했습니다(새 다이얼로그 0개).
- **security-audit-skill**: 릴리스 다운로드 경로를 `<tag>/<asset>` 자산 이름까지 묶고 `?query`/`#fragment`까지 거부, 기록 JSON은 엄격 파서(`AppUpdater.parseJsonValue`)와 4KB·시각 상한·사유 120자 정제로 읽습니다.
- **impeccable · taste-skill**: 확인 기록은 기존 캡션 문법만 쓰고 새 색·그라데이션·장식 타일 없음, `[기록 비우기]`·확인 창은 360dp·1.15× 폭 예산 안.
- **ECC**: `v0126Features`·`v0126Audit`·`v0126Release` 회귀 테스트 · `docs/releases/v0.1.26.md` · `docs/SOURCES.md §41` · `docs/BENCHMARK.md §37` · README 6개 언어 갱신.

### 감사에서 재현·수정한 결함
1. **그려 둔 자리 번호로 다른 연결을 편집할 수 있음** (`MainActivity.buildTransferLinksCard`): `[위]/[아래]`·`[3구간 빼기]`가 카드에 담아 둔 인덱스를 현재 목록에 그대로 써, 목록이 바뀌면 다른 연결을 옮기거나 다른 연결의 세 번째 구간을 뺄 수 있었습니다 → 첫 구간 키로 찾는 `TransferLink.moveFirst`/`dropThirdFirst`로 바꿨습니다.
2. **미래 시각으로 저장된 환승 대기가 끝없이 "방금 시작"** (`NextStopService.restoreTransferWait`): `waitExpired`가 걸리지 않아 6시간 만료가 동작하지 않았습니다 → `TransferLink.normalizeWaitStart`로 복원 시 지금으로 당겨 다시 저장합니다.
3. **서비스가 살아 있으면 6시간 넘은 대기에 탑승 가능** (`NextStopService.boardTransferInternal` · `MainActivity`): 재시작 복원 경로와 동작이 달랐습니다 → 서비스와 카드 모두에서 만료를 검사합니다.
4. **Activity만 복원한 대기에 서비스·상시 알림이 끊김** (`NextStopService.resumeTransferWait`): `MainActivity.onCreate` 복원 직후 서비스가 없으면 깨워 알림·30초 경과 갱신을 이어 갑니다.
5. **3구간 마지막 대기 문구가 "두 번째 타이머"** (`TransferLink.waitingNote(order)` · `boardDescription`): 순번에 맞게 `세 번째 타이머`로 읽습니다.
6. **TalkBack 설명이 동적 글자를 덮어씀** (`MainActivity` 경과 시간·업데이트 진행 줄): 설명에 실제 글자까지 담고 갱신 때 함께 바꿉니다.
7. **이미 끝난 대기 취소에 성공 토스트** (`MainActivity`): 대기 여부를 먼저 읽어 `이미 끝난 환승 대기입니다`로 알립니다.

### v0.1.27 후보 (다음 버전)
1. **실시간 열차 도착·환승 경로 안내**: 공공데이터포털 인증키가 입력된 경우에만 열차 도착 API로 남은 정거장을 실제 위치 기준으로 보여 주고, 환승 노선의 다음 열차를 한 줄로 덧붙입니다. 키가 없으면 지금의 시간 비례 추정을 유지합니다.
2. **실기기 검증 1차(OPD2515·iPhone·360dp 폰)**: 확인 기록 3줄·`[기록 비우기]` 확인 창·자산 바인딩된 인앱 업데이트 다운로드·환승 대기 복원 뒤 알림 재개·3구간 환승 대기 TalkBack을 실기기에서 확인합니다.
3. **확인 기록 진단 연동 + 실패별 다음 행동 안내**: 최근 확인 3건을 진단 로그에 담고, 오프라인·HTTP 403·시간 초과에 맞는 한 줄 조치를 카드에 제안합니다.

### 검증
- `sh tests/run-tests.sh`: **4707 체크** 통과 (v0.1.25 4651 + v0.1.26 56체크: `v0126Features` · `v0126Audit` · `v0126Release`).
- `zipalign -c 4` 통과, `apksigner verify --verbose --print-certs`: v3-only · 기존 서명키 `1388fdf8…38219`.
- `aapt dump badging`: `versionCode 36` · `versionName 0.1.26` · 권한 8개(추가 없음).
- 라이브 `AppUpdater.fetchLatest()`: `ok=true`, `v0.1.26`, 실제 302 `Location`(약 955자) 통과 · `NextStop-0.1.26.apk` 650,395 bytes · SHA-256 `1511278f5078c4899803fde852c25e7cfe574fc7b356e6516aade0502d6b54f8`.

## v0.1.25 — 2026-12-29

`versionCode 35` · `versionName 0.1.25` · 같은 서명키(v3-only)와 같은 8개 권한(추가 0 · 새 리시버 0). README 6개 언어(한국어 우선). (35번째 릴리스: 환승 연결 편집 UX — 순서 바꾸기 `[위]/[아래]` · 이름(별칭) · 3구간에서 세 번째 구간 빼기 + 업데이트 카드 `[릴리스 페이지 열기]`/`[주소 복사]`/`[공유]` 2줄 · 대기 APK SHA-256 접이식 + 교차 패치(자산 `size` 상한 · `summarizeBody` 선형 스캔 · 경계 햅틱 시계 역행 오버플로 · 설치 서명 지문 프로세스 캐시 · 대기 SHA-256 64-hex 검증 · 클립보드 null/예외 안전) + 5종 심층 감사)

### 필수 구현 1 — 환승 연결 편집 UX (`TransferLink` · `MainActivity`)
1. **순서 바꾸기 `[위]/[아래]`**: `TransferLink.move(raw, index, delta)`가 연결 목록에서 index번째 연결을 delta(-1 위, +1 아래)만큼 맞바꾼 새 저장값을 돌려줍니다. 범위 밖 index·경계·delta 0·빈/null 입력은 정리된 목록을 그대로 돌려주고, `decodeList`/`encodeList` 검증(깨진 항목·중복 첫 구간 제거, `MAX_LINKS = 8`)을 그대로 거칩니다. 연결 목록 카드(`buildTransferLinksCard`)의 각 연결에 `[위]`(첫 항목 제외)·`[아래]`(마지막 항목 제외) 버튼이 붙고 `moveTransferLink`가 저장·토스트·다시 그리기를 합니다.
2. **이름(별칭) 붙이기**: 연결 이름은 첫 구간의 `RideBook` 별칭을 재사용합니다(`RideBook.alias/setAlias`, `sanitizeAlias` 최대 16자). 기존 별칭 다이얼로그 하나를 제목만 바꿔 공유하며(`showLinkAliasDialog` → `showAliasDialog(line, ride, heading, hint)`), 새 다이얼로그는 0개입니다. 별칭이 있으면 연결 목록 제목이 별칭이 되고 전체 설명은 caption으로 내려가며, 빠른 시작·즐겨찾기 카드에도 같은 이름이 보입니다. `[✎ 이름]`/`[✎ 이름 편집]` 버튼과 TalkBack 설명을 붙였습니다.
3. **3구간에서 세 번째 구간 빼기**: `TransferLink.withoutThird(link)`가 세 번째 구간만 뺀 2구간 연결을 `Link.valid()`로 다시 검증해 돌려주고, `TransferLink.dropThird(raw, index)`가 `put(raw, two)`(같은 첫 구간 교체 + 저장 왕복 확인)로 목록에 저장합니다. 3구간 연결에만 `[3구간 빼기]` 버튼이 보이고 2구간 연결·범위 밖 index·빈 값은 null(저장하지 않음)입니다.

### 필수 구현 2 — 교차 패치 (SmoothOS v0.4.4 · PadCTS v1.3.4 · PayCal v0.4.8)
1. **업데이트 카드 2줄 버튼**: `AppUpdater.isAllowedReleasePageUrl`(이 저장소 `https://github.com/WaraGe/NextStop/releases/…`만, `hasUrlSafeChars`·`hasSafePath`·`DOWNLOAD_URL_MAX`·`isAllowedCheckUrl` 재검증)과 `releasePageUrl`(검증된 `html_url` 또는 고정 `RELEASES_LATEST`)을 추가했습니다. 카드에서 `[릴리스 페이지 열기]`는 **단독 줄**, `[주소 복사]`·`[공유]`는 **둘째 줄**로 나눠 600dp 태블릿·360dp 폰·1.15× 글꼴에서도 잘리지 않습니다. `openReleasePage`·`shareReleasePage`(ACTION_SEND 선택 창)는 누를 때마다 URL을 다시 검증하고 실패 시 클립보드로 떨어지며, `릴리스 페이지: <주소>` caption과 TalkBack 설명을 붙였습니다.
2. **클립보드 null/예외 안전**: `copyToClipboard`가 null 텍스트·서비스 부재·null `ClipData`·`RuntimeException`을 모두 false로 돌려주고, `copyWithToast(text, ok, fail)`로 성공/실패 토스트를 구분합니다.
3. **대기 APK SHA-256 접이식 토글**: `AppUpdater.shortSha`(앞 12 hex + `…`)를 추가하고 기본은 짧은 형식, `[SHA-256 전문 보기]`/`[SHA-256 접기]`로 64자 전문을 펼칩니다. 펼침 상태는 `UpdateCenter.shaOpen`/`setShaOpen`(`KEY_SHA_OPEN = "update_sha_open"`, update prefs)에 유지하고 `AppUpdater.isSha256Hex`·`pendingSha` 64-hex 소문자 검증을 거칩니다.
4. **자산 `size` 상한 검증**: `AppUpdater.isAllowedAssetSize`(0·음수·`MAX_APK_BYTES` 20MB 초과 거부)를 추가해 `parseReleaseJson`이 숫자·ASCII 정수 문자열 크기가 범위를 벗어난 자산을 버리고, `apkAssetSize`·`pendingMetaLine`·`UpdateCenter.latestApkSize`가 범위 밖 크기를 0/`?`로 다룹니다.
5. **`summarizeBody` 선형화**: `#` 제거를 `stripLeadingMarker(line, '#')` 한 번의 인덱스 스캔으로 바꿔 수십만 `#` 적대 릴리스 노트에서 O(n²)로 UI 스레드를 붙잡던 것을 O(n)으로 줄였습니다(혼합 마커 결과 동일).
6. **`boundaryHapticDue` 시계 역행 오버플로**: 빼기 전에 `nowMs < lastTickMs`를 검사해 `Long.MIN_VALUE` 같은 역행 시각에서 `now - last`가 양수로 넘쳐 경계 햅틱이 울리던 경로를 막았습니다.
7. **`installedSignerFingerprint` 프로세스 캐시**: 성공한 비어 있지 않은 지문만 `private static volatile String installedFingerprintCache`에 남겨(재설치 시 프로세스가 끝나므로 무효화 불필요) 다시 그릴 때마다 `PackageManager`를 다시 묻지 않습니다. 실패·빈 값은 캐시하지 않습니다.

### 5종 심층 감사 (`reference-skills/README.md`)
- **ponytail**: 편집 규칙을 순수 Java `TransferLink.move/withoutThird/dropThird`에 모으고 기존 `put`/`encodeList`/`Link.valid` 검증을 재사용, 기존 컴포넌트(`smallButton`·`scrollRow`·`Views.actions`·`caption`)만 사용, 새 다이얼로그 0개.
- **security-audit-skill**: `isAllowedReleasePageUrl`로 릴리스 페이지 열기·주소 복사·공유를 모두 같은 규칙으로 재검증(다른 저장소·API 호스트·`http`·`..`·userinfo·`javascript:`·공백 거부), 자산 `size`·저장된 최신 크기·대기 APK 크기 상한 일관 적용.
- **impeccable · taste-skill**: 새 버튼도 기존 무채색 토큰·순수 `#FFFFFF`/`#000000` 배경 유지, `[릴리스 페이지 열기]` 단독 줄 + `[주소 복사]`·`[공유]` 두 줄로 600dp/360dp 잘림 방지, 카드 안 카드·그라데이션 없음.
- **ECC**: `v0125Features`·`v0125Audit`·`v0125Release` 회귀 테스트 · `docs/releases/v0.1.25.md` · `docs/SOURCES.md §40` · `docs/BENCHMARK.md §36` · README 6개 언어 갱신.

### 감사에서 재현·수정한 결함
1. **`UpdateCenter.pendingSha`가 64-hex가 아닌 저장 값도 "SHA-256 검증 통과"로 보여 줄 수 있음** → `AppUpdater.isSha256Hex` 검증·소문자 정규화, `MainActivity`도 `isSha256Hex` 확인 뒤 표시.
2. **`UpdateCenter.latestApkSize`가 프리퍼런스에 남은 거대·음수 크기를 그대로 표시할 수 있음** → `AppUpdater.isAllowedAssetSize`로 0~20MB 밖은 0.
3. **`pendingMetaLine`이 범위 밖 파일 크기를 그대로 적을 수 있음** → 같은 상한 밖이면 `?`.
4. **`copyToClipboard(null)`·`ClipData` null 경로** → null·예외 안전 처리.
5. **`summarizeBody` `#` 제거 O(n²)** → 선형 스캔.
6. **`boundaryHapticDue` 시계 역행 오버플로** → 빼기 전 비교.
7. **업데이트 카드 3버튼 한 줄 잘림 위험** → 2줄 분리.
8. **`installedSignerFingerprint` 매 렌더 `PackageManager` 재조회** → 프로세스 캐시.

### v0.1.26 후보 (다음 버전)
1. **실시간 열차 도착·환승 경로 안내**: 공공데이터포털 인증키가 입력된 경우에만 열차 도착 API로 남은 정거장을 실제 위치 기준으로 보여 주고, 환승 노선의 다음 열차를 한 줄로 덧붙입니다. 키가 없으면 지금의 시간 비례 추정을 유지합니다.
2. **실기기 검증 1차(OPD2515·iPhone·360dp 폰)**: 환승 연결 편집(`[위]/[아래]`·이름·`[3구간 빼기]`)·업데이트 카드 2줄 버튼·SHA-256 접이식·인앱 업데이트 302 리다이렉트를 실기기에서 확인합니다.
3. **업데이트 확인 기록·진단**: 최근 확인 성공/실패 3건과 실패 사유를 업데이트 카드에 남겨 오프라인·403을 구분합니다.

### 검증
- `sh tests/run-tests.sh`: **4651 체크** 통과 (v0.1.24 4596 + v0.1.25 55체크: `v0125Features` 23 · `v0125Audit` 11 · `v0125Release` 21).
- `zipalign -c 4` 통과, `apksigner verify --verbose --print-certs`: v3-only · 기존 서명키 `1388fdf8…38219`.
- `aapt dump badging`: `versionCode 35` · `versionName 0.1.25` · 권한 8개(추가 없음).
- 라이브 `AppUpdater.fetchLatest()`: `ok=true`, `v0.1.25`, 실제 302 `Location`(약 955자) 통과.

## v0.1.24 — 2026-12-29

`versionCode 34` · `versionName 0.1.24` · 같은 서명키(v3-only)와 같은 8개 권한(추가 0 · 새 리시버 0). README 6개 언어(한국어 우선). (34번째 릴리스: 환승 연결 확장 — 3구간(환승 2회) 사슬 · 연결 목록(최대 8개) · 대기 알림 경과 시간 · 다운로드 자산 호스트 정확 일치 · 업데이트 카드 지문·노트 접기 · 심층 감사)

### 필수 구현 1 — 환승 연결 확장 (`TransferLink` · `NextStopService` · `MainActivity` · `AlightRunner`)
1. **3구간(환승 2회) 사슬**: `TransferLink.Link`가 세 번째 구간(`third`)을 가질 수 있고 `MAX_SEGMENTS = 3`. 저장 형식은 2구간 6필드 그대로, 3구간은 9필드 `line1|from1|to1|line2|from2|to2|line3|from3|to3`(퍼센트 인코딩 · 줄바꿈·`MAX_ENCODED` 초과 거절). 각 구간은 앞 구간의 하차역에서 출발해야 하고 같은 구간을 되풀이할 수 없습니다(`Link.valid`). `of(first, second, third)` · `withThird` · `thirdCandidates` · `waitingAfterLine`.
2. **연결 목록(여러 쌍 · 최대 8개)**: 설정 키 `transfer_link` 하나에 연결들을 `;`로 이어 저장합니다(`encodeList` · `decodeList` · `put` · `remove` · `forFirst` · `MAX_LINKS = 8`). 예전 6필드 한 쌍 저장값은 그대로 2구간 연결 하나로 읽히고, 같은 첫 구간을 다시 연결하면 교체됩니다. 새 `[환승 연결 목록]` 카드(`buildTransferLinksCard`)에서 저장된 연결을 한눈에 보고 `[시작]`(첫 구간부터 이어 타기) · `[연결 해제]`(그 연결만) · 즐겨찾기 구간의 `[↪ 환승 연결]` → `[＋ 3구간: …]`으로 세 번째 구간을 이어 붙입니다.
3. **환승 대기 알림에도 경과 시간**: `waitingElapsedShort` · `waitingFgText(Segment, startedAt, now)`가 상시 알림 문구에 `· 4분째`를 붙이고, 대기 중에는 서비스 `waitTicker`가 30초(`WAIT_NOTIFY_TICK_MS = 30000`)마다 알림을 다시 그립니다. 하차 알림 본문에도 `withTransferWait`로 대기 안내를 덧붙입니다.
4. **3구간 대기 상태**: `encodeWait`/`decodeWait`가 8필드(대기 구간 + 시작 시각 + 순번 + 이어질 세 번째 구간)와 5필드(순번 3)를 추가로 읽고, `NextStopService`가 `transferAfter`·`pendingAfter`·`transferOrder`를 저장·복원합니다. `[탑승 확인]` 토스트는 `환승 2구간`/`환승 3구간`을 밝힙니다(`boardToast(s, order)`).

### 필수 구현 2 — 교차 패치 (PadCTS v1.3.3 · PadRemote v0.1.21 · PadFont v1.3.1)
1. **다운로드 자산 호스트 정확 일치 · `DOWNLOAD_URL_MAX = 2048`**: `AppUpdater.isAllowedDownloadUrl`에서 와일드카드 `*.githubusercontent.com`을 빼고 `objects.githubusercontent.com` · `release-assets.githubusercontent.com` 정확 일치만 허용합니다. 모든 URL 검사가 `DOWNLOAD_URL_MAX` 상수를 쓰고, `github.com`은 `/WaraGe/NextStop/releases/download/…`, `api.github.com`은 `/repos/WaraGe/NextStop/…` 경로만 `hasSafePath`로 통과시킵니다. 실제 GitHub 302 `Location`(서명 쿼리 포함 947자)이 정책을 통과하는지 라이브로 검증했습니다.
2. **`UpdateCenter.startCheck` 실패 기록 유지**: 런타임 예외(`catch (Throwable)`)에서도 실패 시각 · `last_ok=false` · 사유를 기록해 15분/24시간 재시도 규칙을 보호합니다(교차 감사로 재확인·회귀 테스트 추가).
3. **서명 지문 요약 · 긴 릴리스 노트 접기**: `AppUpdater.shortFingerprint`(첫 8…끝 6 hex)로 설치된 앱과 받아 둔 APK의 서명 키 지문을 업데이트 카드에 보여 주고, `notesCollapsible`/`notesFull`/`NOTES_SUMMARY_CHARS = 220`/`NOTES_FULL_MAX_CHARS = 4000`으로 긴 릴리스 노트를 `[더 보기]`/`[접기]`로 펼치며 펼침 상태는 `UpdateCenter.notesOpen`(`update_notes_open`)에 저장해 다시 그리기·재시작에도 유지합니다.
4. **포맷 함수 단일 패스 · 단위 승격**: `Lang.format`은 v0.1.5부터 단일 패스 치환이며(재치환 없음) 이번 버전에서도 확인만 했습니다. `formatBytes`는 반올림해 1000.00이 되는 값(999,999 B → `1.00 MB`)을 다음 단위로 승격합니다.

### 5종 심층 감사 (`reference-skills/README.md`)
- **ponytail**: 연결 목록·사슬 규칙을 순수 Java `TransferLink`에 모으고 기존 컴포넌트(`Views.cardHeaderBadge` · `Views.caption` · `smallButton` · `Views.actions` · `Views.button`)만 재사용, 새 다이얼로그 0개.
- **security-audit-skill**: 다운로드 호스트·경로·길이 경계를 정확 일치·저장소 경로·`DOWNLOAD_URL_MAX`로 좁히고 실 302 Location·로컬 스텁으로 독립 재검증.
- **impeccable · taste-skill**: 연결 목록 카드도 기존 무채색 토큰·히어로 문법과 순수 `#FFFFFF`/`#000000` 배경 유지, 그라데이션·장식 타일 없음.
- **ECC**: `v0124Features` · `v0124Audit` · `v0124Release` 회귀 테스트 · `docs/releases/v0.1.24.md` · `docs/SOURCES.md §39` · `docs/BENCHMARK.md §35` · README 6개 언어 갱신.

### 감사에서 재현·수정한 결함
1. **이미 탑승 중인데 저장된 환승 대기가 되살아날 수 있음** → `restoreTransferWait`가 `trip != null`이면 복원하지 않습니다.
2. **외부 Intent의 다음 구간이 지금 구간과 같으면 같은 구간을 한 번 더 이어 탈 수 있음** → `nextIsCurrent` 비교로 버립니다.
3. **`decodeWait`/`decodeList` 변조 값** → 순번 2/3 외 거절, 이어지지 않는 세 번째 구간은 버리고 대기는 유지, 줄바꿈·상한 초과 목록 거절, 같은 첫 구간 중복은 먼저 것만.
4. **`put` 저장 확인 누락** → 저장값을 다시 읽어 연결이 들어갔는지 확인한 뒤에만 돌려주고, 목록이 가득 차면 null.
5. **3구간 사슬의 같은 구간 반복·역 불일치** → `Link.valid`가 세 번째 구간의 연결·중복을 검사.
6. **`formatBytes(999999)`가 `1000.00 KB`** → 반올림 승격으로 `1.00 MB`.
7. **업데이트 카드 릴리스 노트가 200자에서 잘림** → 220자 요약 + `[더 보기]` 전체 보기(4,000자 상한, 접힘 상태 저장).
8. **대기 취소·새 탑승·취소·파괴 때 세 번째 구간 잔존** → `transferAfter`/`pendingAfter`/`transferOrder`를 모든 정리 경로에서 초기화.

### v0.1.25 후보 (다음 버전)
1. **실시간 열차 도착·환승 경로 안내**: 공공데이터포털 인증키가 입력된 경우에만 열차 도착 API로 남은 정거장을 실제 위치 기준으로 보여 주고, 환승 노선의 다음 열차를 한 줄로 덧붙입니다. 키가 없으면 지금의 시간 비례 추정을 유지합니다.
2. **실기기 검증 1차(OPD2515·iPhone·360dp 폰)**: 환승 연결 목록 카드·3구간 연결·대기 알림 경과 시간·업데이트 카드 지문/노트 접기·인앱 업데이트 302 리다이렉트를 실기기에서 확인합니다.
3. **환승 연결 편집 UX**: 연결 목록에서 순서 바꾸기·이름 붙이기·세 번째 구간 빼기.

### 검증
- `sh tests/run-tests.sh`: **4596 체크** 통과 (v0.1.23 4533 + v0.1.24 63체크).
- `zipalign -c 4` 통과, `apksigner verify --verbose --print-certs`: v3-only · 기존 서명키 `1388fdf8…38219`.
- `aapt dump badging`: `versionCode 34` · `versionName 0.1.24` · 권한 8개(추가 없음).
- 라이브 `AppUpdater.fetchLatest()`: `ok=true`, `v0.1.24`, 실제 302 `Location`(947자) 통과.

## v0.1.23 — 2026-12-29

`versionCode 33` · `versionName 0.1.23` · 같은 서명키(v3-only)와 같은 8개 권한(추가 0 · 새 리시버 0). README 6개 언어(한국어 우선). (33번째 릴리스: 환승 대기 경과 시간 `환승 대기 N분째`·다음 구간 요약·두 번 누르기 [환승 취소 확인]·재시작 뒤 상태 복원(`transfer_wait`) · `RideRestart` Plan 검증 · 교차 패치(PadGuard v0.2.7 · PadFont v1.3.0 · SmoothOS v0.4.1 · PayCal v0.4.6: `crossedBoundary` 45ms 경계 햅틱·`wasDragging`·`isTapWithin`·`scaleRectInside`·NaN 방어 · `AppUpdater` 저장소 경로 한정 `isAllowedCheckUrl`·`isAllowedTagLocation`·`isAllowedDownloadUrl` 5홉 · `NumericInput.draftText` trim 후 상한·`Views.NumberBox` 복원 콜백 억제) · 5종 감사)

### 필수 구현 1 — 환승 대기 UX 다듬기 (`TransferLink` · `NextStopService` · `MainActivity`)
1. **경과 시간**: 대기 시작 시각을 저장해 `TransferLink.waitingElapsedText`가 `환승 대기 3분째` · `환승 대기 1시간 5분째` · `환승 대기 1분 미만`을 보여 주고 카드가 화면에 붙어 있는 동안 30초마다 갱신합니다. 대기 시간은 실측 평균에 들지 않습니다.
2. **다음 구간 요약**: `TransferLink.waitingNextSummary`가 별칭·노선·방향·정거장 수·예상 분·지금 설정의 미리 알림 계획을 한 줄로 보여 줍니다.
3. **취소 확인**: `[환승 취소]` 첫 탭에서 `[환승 취소 확인]`으로 바뀌고 토스트·TalkBack 설명으로 안내하며, `TransferLink.cancelConfirmDue`가 4초 안의 두 번째 탭만 허용합니다(새 다이얼로그 없음).
4. **재시작 복원**: `TransferLink.encodeWait`/`decodeWait`(4필드 `line|from|to|startedAt`)로 `transfer_wait`에 저장하고 `NextStopService.restoreTransferWait`가 `onCreate`와 `MainActivity.onCreate`에서 되살립니다. 6시간이 지나거나 깨진 값은 버리고(`waitExpired`), 시작 시각만 깨졌으면 구간만 살립니다. `[탑승 확인]`·`[환승 취소]`·새 탑승·취소·`onDestroy`가 저장값을 지웁니다.

### 필수 구현 2 — `RideRestart` 안정화
- `RideRestart.fromHistory`가 별칭을 `RideBook.sanitizeAlias`로 정제하고, `RideRestart.Plan.valid()`가 노선·역·분 1~600·정거장 0~600·미리 알림 범위를 검증합니다. `MainActivity.restartFromHistory`가 계획을 한 번 더 검증한 뒤에만 시작합니다.

### 필수 구현 3 — 교차 패치 (PadGuard v0.2.7 · PadFont v1.3.0 · SmoothOS v0.4.1 · PayCal v0.4.6)
1. **하단 유리 탭바**: `LiquidGlassTabBarModel.crossedBoundary`(같은 칸 드래그 오인 수정) · `boundaryHapticDue` 45ms 스로틀 · `wasDragging` 드래그 시작 이중 햅틱 방지 · `isTapWithin` 바 밖 떼기 취소 · `ACTION_POINTER_UP` 다중 손가락 취소 · `indexAtX`/`dragPosition`/`exceedsSlop`/`emphasisScale` NaN/∞ 방어 · `scaleRectInside`로 1.07× 알약을 캡슐 안에 유지.
2. **AppUpdater**: `isAllowedCheckUrl`을 이 저장소 경로(`/repos/WaraGe/NextStop…` · `/WaraGe/NextStop…`)로 한정하고 `hasUrlSafeChars`/`hasSafePath` 추가 · `isAllowedTagLocation`이 protocol-relative `//evil`·다른 저장소·`..` 순회·빈 태그를 거절 · `MAX_REDIRECT_HOPS = 5`와 원문 Location 사전 검사 · `isAllowedDownloadUrl`로 `downloadVerified`·`downloadBytes`의 모든 홉 검증 · 릴리스 노트 정제/요약·십진 `formatBytes`·대기 APK 메타(`PendingMeta`) 유지.
3. **숫자 입력·초안**: `NumericInput`이 `-0`/`-000`/`+0`을 `NOT_NUMBER`로 거절하고, `draftText`가 공백 trim 후 18자 상한을 적용합니다. `Views.NumberBox.applyDraft`는 `restoring` 플래그로 복원 중 `onDraftChanged`를 부르지 않습니다. `NumericInput.Draft` 보존은 그대로입니다.

### 5종 심층 감사 (`reference-skills/README.md`)
1. **ponytail**: 환승 대기 규칙을 순수 Java `TransferLink`에 모으고 기존 컴포넌트(`Views.caption` · `Views.dangerButton` · `Views.primaryButton` · `scheduleWaitElapsedTick`)만 재사용했습니다(새 다이얼로그 0).
2. **security-audit-skill**: AppUpdater 리다이렉트·태그·다운로드 홉 3곳의 경계를 모두 저장소·GitHub 호스트로 한정하고 로컬 HTTP 스텁으로 재현·검증했습니다.
3. **impeccable · taste-skill**: 환승 대기 카드는 기존 히어로 문법 그대로, 경과 시간·요약을 caption으로만 더했고 그라데이션·장식 타일 없음.
4. **ECC**: `v0123Features`·`v0123Audit`·`v0123Release` 회귀 테스트 · `docs/releases/v0.1.23.md` · `docs/SOURCES.md §38` · `docs/BENCHMARK.md §34` · README 6개 언어 갱신.

### 감사에서 재현·수정한 결함
1. **`isAllowedTagLocation` protocol-relative `//evil`·다른 저장소·`..` 통과** → 이 저장소 접두사 · `hasSafePath` · `tagFromReleaseLocation != null` 검사.
2. **`isAllowedCheckUrl`이 GitHub 두 호스트의 모든 경로 허용** → 저장소 경로 한정 · 2048자 상한 · 안전 문자 검사.
3. **다운로드 리다이렉트가 임의 호스트로 이동 가능** → `isAllowedDownloadUrl`로 첫 URL·모든 홉 검증.
4. **API 리다이렉트 원문 Location 사전 검사 누락** → `hasUrlSafeChars(rawLoc)` 선검사.
5. **탭바 같은 칸 드래그 오인·다중 손가락·바 밖 떼기** → `crossedBoundary` · `wasDragging` · `isTapWithin` · `ACTION_POINTER_UP` 취소.
6. **NaN 좌표가 0번 탭 선택·아이콘 scale NaN** → NaN/∞ 방어 + `scaleRectInside`.
7. **`NumericInput.draftText` 앞 공백이 18자 예산 소모** → trim 후 상한.
8. **`Views.NumberBox.applyDraft` 복원 중 콜백 호출** → `restoring` 플래그.
9. **`RideRestart.fromHistory` 별칭 무정제·`restartFromHistory` 계획 미검증** → `sanitizeAlias` · `Plan.valid()`.
10. **환승 대기 상태가 재시작에 사라지고 경과 시간·취소 확인 없음** → `transfer_wait` 저장·복원(6시간 만료) · 30초 경과 갱신 · 두 번 누르기 취소 확인.

### 검증
- `sh tests/run-tests.sh`: **4533 체크** 통과 (v0.1.22 4469 + v0.1.23 `v0123Features`·`v0123Audit`·`v0123Release` 64체크).
- `zipalign -c 4` · `apksigner verify`(v3-only, 기존 키 `1388fdf8…38219`) · `aapt dump badging`(versionCode 33, versionName 0.1.23, 권한 8개).
- APK `NextStop-0.1.23.apk` (638,107 bytes = 0.64 MB · SHA-256 `b839c6ec50def97f91a24d5c58ad10ed572e1e2247b4c6fabb01a75533ab9a12`).
- 실기기(OPD2515·iPhone·360dp 폰) 미검증: 환승 대기 경과 시간·다음 구간 요약·취소 확인·재시작 복원, 탭 바 경계 햅틱·다중 손가락·1.07× 알약, 인앱 업데이트 리다이렉트·설치.
- v0.1.24 후보는 [docs/releases/v0.1.23.md](docs/releases/v0.1.23.md) 참고(실시간 열차 도착 API · 실기기 검증 · 환승 연결 3구간·여러 쌍).

## v0.1.22 — 2026-12-29

`versionCode 32` · `versionName 0.1.22` · 같은 서명키(v3-only)와 같은 8개 권한(추가 0 · 새 리시버 0). README 6개 언어(한국어 우선). (32번째 릴리스: [다시 타기] 지연 보정 프리셋 + 최근 하차 기록에서 [다시 타기] · 환승 두 구간 이어 타기('환승 대기' + [탑승 확인], 대기 시간은 실측 평균에 미포함) · 교차 패치(PadCTS v1.3.0 · PayCal v0.4.5: `NumericInput.Draft` 입력 초안 보존 · 업데이트 카드의 릴리스 노트 요약·APK 크기(MB)·대기 APK 메타) · 5종 감사)

### 필수 구현 1 — [다시 타기] 지연 보정 프리셋 + 최근 하차 기록에서 다시 타기 (`RideRestart` · `NextStopService` · `MainActivity`)
1. **지난 탑승의 ±분 보정값을 이어 시작**: 탑승을 시작할 때마다 마지막 탑승의 구간(`last_trip_line_id`·`last_trip_from`·`last_trip_to`)과 보정값(`last_trip_adjust_min`)을 저장하고, 탑승 중 보정(`±분` 칩 · 알림 `[+5분 연장]`)이 적용될 때마다 `updateLastTripAdjust()`가 누적 보정을 갱신합니다. 하차 알림 `[다시 타기]`는 저장된 보정값을 프리셋으로 적용해 시작합니다(`RideRestart.normalizeAdjust` ±60 · `adjustMinutesFromMs` · `clampPresetForTrip` — 음수 프리셋은 남는 시간이 최소 1분 이상).
2. **최근 하차 기록 카드의 `[다시 타기]`**: 지하철 구간 기록(`RideRestart.restarteable`)마다 `[다시 타기]` 버튼을 두고, `RideRestart.fromHistory`가 같은 구간·지금 미리 알림 설정으로 시작 계획을 만듭니다. 보정 프리셋은 **저장된 마지막 탑승과 같은 구간일 때만** 이어 쓰고, 다른 구간이면 보정 없이 시작합니다(`RideRestart.presetFor` · `sameSegment`). 시작 토스트는 `다시 타기 — 지난 보정 +5분을 이어서 시작` / `다시 타기 — 보정 없이 시작`입니다.

### 필수 구현 2 — 환승 두 구간 이어 타기 (`TransferLink`, 이슈 #1 2차 검수)
1. **즐겨찾기 두 구간 연결**: ★즐겨찾기 행에 `↪ 환승 연결`을 두고(새 다이얼로그 없이 인라인 후보), 첫 구간의 하차역에서 출발하는 다른 ★즐겨찾기 구간을 고르면 `transfer_link`에 6필드(`line1|from1|to1|line2|from2|to2` 퍼센트 인코딩)로 저장합니다(`TransferLink.encode`·`decode`·`of`·`secondCandidates`·`forFirst`). 두 번째 구간의 승차역은 첫 구간의 하차역과 같아야 하며, 깨진 값·줄바꿈·512자 초과·없는 역은 거절합니다.
2. **'환승 대기' 상태와 `[탑승 확인]`**: 첫 구간이 끝나면(`ALIGHT` 또는 `[도착 완료]`) 서비스는 두 번째 타이머를 시작하지 않고 `transferWait`에 다음 구간을 담아 둡니다. 화면 히어로 카드가 다음 **노선 · 방향(종착역 방면) · 목적지**를 40sp로 크게 보여 주고(`TransferLink.waitingOverline`·`waitingHero`·`waitingDetail`·`directionText`), `[탑승 확인]`을 누를 때에만 `boardTransferInternal()`이 두 번째 타이머를 시작합니다. 상시 알림과 하차 알림에도 `[탑승 확인]`(`ACTION_TRANSFER_BOARD`, requestCode 67) · `[환승 취소]`(`ACTION_TRANSFER_CANCEL`, 68) 액션을 불변 PendingIntent로 붙입니다.
3. **대기 시간은 실측 평균에 미포함**: 두 번째 탑승의 `beginRide` 시작 시각은 `[탑승 확인]`을 누른 순간(`startedAt = System.currentTimeMillis()`)이라, 첫 구간 이후 기다린 시간은 두 번째 구간의 소요 시간·실측 평균에 들어가지 않습니다. 환승역 알림(1정거장 전)만 울린 시점에는 두 번째 타이머가 시작되지 않고, 첫 구간의 알림도 재발하지 않습니다.

### 필수 구현 3 — 교차 패치 (PadCTS v1.3.0 · PayCal v0.4.5)
1. **`NumericInput.Draft` 입력 초안 보존**: 숫자 칸에 입력 중인 글자(빈 칸·범위 밖 값 포함)와 인라인 오류를 초안으로 보관해 `onPause` · 다시 그리기(`render`) · 재생성(`recreate`, 테마 전환) · `onSaveInstanceState`/`onCreate` 뒤에도 그대로 복원합니다(`NumericInput.Draft.of`·`dirty`·`canonical`·`draftText` · `Views.NumberBox` 초안 생성자·`setOnDraftChanged`·`draft()`·`applyDraft`). `MainActivity`의 숫자 입력 4곳(미리 알림 정거장 수 · N분 전 · 정거장 수 미상 노선의 미리 알림 분 · 서버 포트)이 초안을 보관하고, 유효한 값으로 저장하면 지웁니다.
2. **업데이트 카드 — 릴리스 노트 요약 · APK 크기(MB) · 대기 APK 메타**: `AppUpdater.summarizeLine`(정제한 줄을 ` · `로 합친 200자 요약) · `AppUpdater.formatBytes`(십진 `1,000 B = 1 KB`, `1,000,000 B = 1 MB`, KB/MB/GB/TB만) · `AppUpdater.apkAssetSize` · `AppUpdater.pendingMetaLine`을 추가하고, 확인 성공 시 `latest_apk_size`를 저장해 `릴리스 노트 요약: …` · `APK 크기: 634.01 KB`를 표시합니다. 받아 둔 APK는 `getPackageArchiveInfo`로 읽은 `대기 APK: v0.1.22 · 버전 코드 32 · minSdk 28 · 0.63 MB` 형식으로 보여 줍니다(못 읽은 값은 `?`).

### 5종 심층 감사 (`reference-skills/README.md`)
1. **ponytail**: 공유 규칙을 순수 Java `RideRestart` · `TransferLink` · `NumericInput.Draft`에 모으고 기존 컴포넌트(`Views.heroNumber`·`primaryButton`·`dangerButton`·`NumberBox`·`showGlassDialog`)만 재사용했습니다(새 다이얼로그 0).
2. **security-audit-skill**: 새 리시버·권한 0, 알림 액션은 모두 명시적 앱 전용 서비스 Intent + `FLAG_IMMUTABLE`(requestCode 67·68), 오래된 알림의 늦은 탭은 `trip != null`·`transferWait == null`로 무시. `TransferLink.decode`가 줄바꿈을 자르기 전에 거부하고 512자 상한을 둡니다.
3. **impeccable · taste-skill**: 환승 대기는 기존 히어로 카드 문법(오버라인 → 40sp 제목 → 구분선 → 핵심 버튼 하나 + 취소) 그대로, 그라데이션·장식 타일 없음.
4. **ECC**: `v0122Features`·`v0122Audit`·`v0122Release` 회귀 테스트 · `docs/SOURCES.md §37` · `docs/BENCHMARK.md §33` · README 6개 언어 갱신.

### 감사에서 재현·수정한 결함
1. **음수 보정 프리셋이 새 탑승을 즉시 도착으로 만들 수 있음** — `startTripInternal`이 프리셋을 그대로 적용하면 짧은 구간에서 남는 시간이 0이 되어 첫 틱에 `ALIGHT`가 났습니다 → `RideRestart.clampPresetForTrip`(남는 시간 ≥ 1분) 적용.
2. **정거장 수 상한 누락** — `startTrip`의 `Math.max(0, stops)`는 상한이 없고 `startTripInternal`도 Intent 값을 그대로 받았으며 `restartLastTripInternal`은 저장값(최대 2,147,483,647)을 그대로 썼습니다 → `startTrip`·`startTripInternal` 0~600, 재시작도 0~600으로 제한.
3. **저장된 마지막 탑승 라벨 무정제** — `restartLastTripInternal`이 `settings`의 문자열을 그대로 탑승 제목·알림에 썼습니다 → `RideBook.sanitizeHistoryText(rawLabel, 60)`.
4. **`TransferLink.decode`의 앞뒤 줄바꿈 허용** — `trim()`이 끝 줄바꿈을 지워 한 줄 규칙을 우회할 수 있었습니다 → 자르기 전에 `\n`/`\r` 거부 + 512자 상한.
5. **입력 초안 원문 무정제** — 제어 문자·과도한 길이가 그대로 EditText에 들어갈 수 있었습니다 → `NumericInput.draftText`(제어 문자 제거 · 18자 상한).
6. **환승 대기 중 서비스 종료** — `shouldStay()`에 `transferWait != null`이 빠지면 대기 중 서비스가 내려가 상태가 사라집니다 → 포함. 대기 중 새 탑승·취소·`onDestroy`마다 `transferWait`·`pendingNext`를 비웁니다.

### 검증
- `sh tests/run-tests.sh`: **4469 체크** 통과 (v0.1.21 4404 + v0.1.22 `v0122Features`·`v0122Audit`·`v0122Release`).
- `zipalign -c 4` · `apksigner verify`(v3-only, 기존 키 `1388fdf8…38219`) · `aapt dump badging`(versionCode 32, versionName 0.1.22, 권한 8개).
- APK `NextStop-0.1.22.apk` (634,011 bytes = 0.63 MB · SHA-256 `1ce640c91cc25fdf6540e1e4ded88f0c3822428e59b293d1d2c99da61d8c9bf7`).
- 실기기(OPD2515·iPhone·360dp 폰) 미검증: 환승 대기 카드·알림 `[탑승 확인]` 탭 전달, [다시 타기] 프리셋 재시작, 입력 초안 복원, 업데이트 카드 표시, 대기 APK 메타 읽기, 인앱 업데이트 설치.
- v0.1.23 후보는 [docs/releases/v0.1.22.md](docs/releases/v0.1.22.md) 참고(실시간 열차 도착 API · 실기기 검증 · 환승 연결 여러 쌍·3구간·대기 시간 표시).

## v0.1.21 — 2026-12-29

`versionCode 31` · `versionName 0.1.21` · 같은 서명키(v3-only)와 같은 8개 권한(추가 0 · 새 리시버 0). README 6개 언어(한국어 우선). (31번째 릴리스: 알림 종류별 액션 확장([+5분 연장]·[도착 완료]·[일시정지/재개], 하차 알림 [확인]·[다시 타기]) · 미확인 시 한 번 더 진동(기본 꺼짐·10/20/30초·1회) · 음성 안내 세부(속도 0.8×/1.0×/1.3×·짧게 읽기·알림 종류별 토글) · 모든 숫자 입력칸 통일(`Views.numberBox`: −/+ 1단위 스텝 · 숫자 직접 입력 · 휠 피커 · "잘못된 값입니다 (허용 범위: …)" 즉시 오류, 조용한 클램프 없음) · 교차 감사(AppUpdater 리다이렉트·html_url 검증·릴리스 본문 정제 · 크리스탈 유리 alpha 배율 · 가로모드 상단 바 정렬 · 큰 글꼴 줄바꿈))

### 필수 구현 1 — 알림 종류별 액션 확장 · [다시 타기] · [확인] (`NextStopService` · `AlightRunner`, 새 권한 0)
1. **미리 알림·환승역 알림에도 탑승 액션 3개**: 상시 알림에만 있던 `[+5분 연장]`·`[도착 완료]`·`[일시정지/재개]`를 미리 알림(`NOTI_PRE_ID`)·환승역 알림(`NOTI_TRANSFER_ID`)에도 붙였습니다. 같은 `NextStopService.tripActionFor`(명시적 앱 전용 서비스 Intent + `PendingIntent.getForegroundService` + `FLAG_UPDATE_CURRENT | FLAG_IMMUTABLE`, requestCode 61~64 공유)를 쓰고, 진행 중인 탑승이 없으면(`tripActive()` false) 붙이지 않습니다.
2. **하차 알림 [확인] · [다시 타기]**: 하차 알림에 `[확인]`(requestCode 65 → 새 `ACTION_ALERT_ACK`, 한 번 더 진동 예약을 폐기하고 알림창을 비움)과, 마지막 탑승이 저장돼 있을 때 `[다시 타기]`(requestCode 66 → 새 `ACTION_TRIP_AGAIN`)를 붙입니다. 탑승을 시작할 때마다 `last_trip_label`·`last_trip_minutes`·`last_trip_stops`·`last_trip_pre_mode`·`last_trip_pre_value`를 저장하고, `[다시 타기]`는 진행 중인 다른 탑승이 있으면 덮어쓰지 않으며 저장된 값이 1~600분 밖이면 무시합니다.

### 필수 구현 2 — 미확인 시 한 번 더 진동 (`AlertFollowUp`, 이슈 #1 3차 검수 제안)
1. **선택형 1회 재진동**: 하차 알림을 확인하지 않으면 지정한 시간(10 · 20 · 30초, 기본 20초) 뒤 **진동만 한 번 더** 울립니다(`KEY_FOLLOW_UP` 기본 꺼짐 · `KEY_FOLLOW_UP_DELAY`). 영상 정지·소리·음성은 반복하지 않습니다(`MediaPause`·`VoiceAnnouncer` 미호출).
2. **폐기 경로**: `[확인]` · 앱 열기(`MainActivity.onResume`) · 탑승 취소 · 새 출발 · 도착 완료 때 `cancelFollowUp()`이 예약을 지웁니다. `AlertFollowUp`은 `shouldSchedule`(설정 ∧ 진동 + 알림 팝업)·`stillPending`(예약 번호)·`delayMs`(5~60초 클램프)·`statusLine`(꺼짐 / 진동 꺼짐 / 알림 권한 없음 — 진동만 / 정상)을 순수 Java로 담습니다.

### 필수 구현 3 — 음성 안내 세부 선택 (`VoiceGuide` · `VoiceAnnouncer`)
1. **속도 0.8× · 1.0× · 1.3×**(`KEY_VOICE_SPEED`, 기본 1.0): `VoiceGuide.normalizeSpeed`·`speechRate`·`speedLabel`, `VoiceAnnouncer.utter`가 발화 직전 `setSpeechRate`로 적용하고 [미리 듣기]에도 같은 속도를 씁니다.
2. **짧게 읽기**(`KEY_VOICE_BRIEF`, 기본 꺼짐): 구간 이름을 빼고 목적지 역과 시점만 읽습니다 — `곧 하차합니다. 노포. 시간 기준 약 1정거장 전.` / `하차할 역입니다. 노포.` / `환승역입니다. 연산.`(전체 문장은 그대로 유지).
3. **알림 종류별 토글**(`KEY_VOICE_PRE` · `KEY_VOICE_TRANSFER` · `KEY_VOICE_ALIGHT`, 기본 모두 켜짐): `VoiceGuide.allows(kind, …)`로 각 알림에서만 읽습니다. 문구를 만드는 곳도 `AlightRunner.briefVoice(ctx)`·`VoiceGuide.preText/alightText/transferText(…, brief)`로 통일했습니다.

### 필수 구현 4 — 모든 숫자 입력칸 통일 (`NumericInput` · `Views.numberBox`)
1. **대상**: 미리 알림 정거장 수(1~2정거장 전) · 미리 알림 N분 전(1~30분) · 정거장 수 미상 노선의 미리 알림 분(1~30분) · 버스 노선 예상 소요 시간(1~600분) · 트리거 서버 포트(1024~65535) — 5곳 모두 `Views.numberBox`로 통일했습니다(날짜·시간 입력칸은 NextStop에 없습니다).
2. **세 가지 입력 방식**: ① `[선택]`을 누르면 `NumberPicker` 휠 피커 패널이 열려 스크롤로 고르고 [적용], ② `[−]`/`[+]`가 1단위 스텝(범위 끝에서 멈춤), ③ 숫자 칸을 탭하면 숫자 키패드(`TYPE_CLASS_NUMBER`)로 직접 편집(편집을 막는 `FOCUS_BLOCK_DESCENDANTS` 없음 — Android NumberPicker의 내부 EditText만 조용한 클램프를 막기 위해 포커스 차단).
3. **범위 밖 직접 입력은 명시적 오류**: `NumericInput.validate`가 ASCII 0~9만 허용하고 빈 칸·비숫자·범위 밖(0 · 31+ · 99999999999999999 · 13월 · 32일 · 24시 · 60분 같은 값)을 **조용히 클램프하지 않고** `잘못된 값입니다 (허용 범위: 1~30분)` 형식으로 거절합니다. 입력하는 즉시 인라인 오류(접근성 라이브 리전 assertive)를 띄우고, [정거장 저장]·[분 저장]·[저장]·[포트 저장]은 `validate()`가 실패하면 토스트와 함께 적용을 거절합니다.

### 5종 심층 감사 (`reference-skills/README.md`) · 교차 패치 (PadCTS v1.2.8 · SmoothOS v0.3.8)
1. **AppUpdater**: `isAllowedCheckUrl`(https `api.github.com` / `github.com`만 · user-info · 443 외 포트 · 백슬래시 · 공백/제어/FORMAT 문자 거부), API 리다이렉트를 수동 5홉으로 따라가며 호스트 밖 홉을 `blocked redirect`로 차단, `fetchLatestTag`의 `Location`을 `isAllowedTagLocation`으로 검증, `parseReleaseJson`의 `html_url` 검증(다른 호스트·user-info·보이지 않는 문자 → 빈 값), `UpdateCenter.latestUrl` 재검증, `summarizeBody`가 각 줄을 `DiagnosticLog.clean`으로 정제(ANSI/VT 이스케이프 고정점 제거 · C0/C1 · FORMAT · 짝 없는 서로게이트 제거 · 공백 접기)하고 서로게이트 안전 절단 유지.
2. **크리스탈 유리 alpha**: `LiquidGlassDrawable.setAlpha`가 이미 `scaled()`로 알파를 배율 적용하고 있었음을 확인하고 계산을 `UiSpec.scaleAlpha`(반올림 0~255)로 단일화했습니다 — 보기 alpha가 반투명 fill·rim·lens·pill 알파를 덮어쓰지 않고 `setAlpha(255)`가 원래 값을 복원합니다. 탭바는 `setAlpha`를 호출하지 않습니다.
3. **DiagnosticLog.clean**: `isUnsafe`(C0/C1 · Character.FORMAT)와 ESC CSI/OSC/두 글자 이스케이프 제거를 추가해 화면·릴리스 노트에 제어 문자가 남지 않게 했습니다. `Diagnostics.tail`에 해당하는 메서드는 NextStop에 없으며(`BackupCodec.cap`은 max ≤ 0에서 빈 문자열, `RideBook.sanitizeHistoryText`의 1자 바닥, `summarizeBody(body, 0)` 무제한을 경계 테스트로 고정).
4. **가로모드·큰 글꼴·접근성**: `NarrowLayout.READABLE_WIDTH_DP = 960`·`contentLeftDp`를 추가하고 `MainActivity.topBar()`를 `Views.clamped(this)` 960dp 상한 컨테이너로 감싸 가운데 정렬 페이지와 왼쪽 시작선을 맞췄습니다. 큰 글꼴(1.3×~2.0×)에서 체크 행·언어/선택 셀·아이콘 셀·접이식 제목이 3줄까지, 상단 부제가 2줄까지 줄바꿈합니다. `?` 도움말 UI는 NextStop에 없어 해당 없음으로 확인했습니다.

### 검증
- `sh tests/run-tests.sh`: **4404 체크** 통과 (v0.1.20 4340 + v0.1.21 `v0121Features`·`v0121Audit`·`v0121Release`).
- `zipalign -c 4` · `apksigner verify`(v3-only, 기존 키 `1388fdf8…38219`) · `aapt dump badging`(versionCode 31, versionName 0.1.21, 권한 8개).
- APK `NextStop-0.1.21.apk` (621,723 bytes · SHA-256 `477b1cb69e63adc42a7cbc54a1e81790360c89dc6a65551803fd68dfc8b45b4e`).
- 실기기(OPD2515·iPhone·360dp 폰) 미검증: 미리/환승/하차 알림 액션 버튼 표시·탭 전달, [다시 타기] 재시작, 미확인 재진동 타이밍, 음성 속도·짧게 읽기·종류별 토글, 휠 피커·스텝·직접 입력과 오류 표시, 인앱 업데이트 설치.
- v0.1.22 후보는 [docs/releases/v0.1.21.md](docs/releases/v0.1.21.md) 참고(실시간 열차 도착·환승 안내 · 환승 두 구간 이어 타기 · 알림 [다시 타기]에 지연 보정 프리셋).

## v0.1.20 — 2026-12-29

`versionCode 30` · `versionName 0.1.20` · 같은 서명키(v3-only)와 같은 8개 권한(추가 0 · 새 리시버 0). README 6개 언어(한국어 우선). (30번째 릴리스: 탑승 중 알림 액션 버튼([+5분 연장]·[도착 완료]·[일시정지/재개]) · 음성 안내 [미리 듣기]와 이어폰·블루투스 연결 시에만 말하기 · `reference-skills/README.md` 5종 감사 수정 · v0.1.19 크리스탈 유리 UI 유지)

### 필수 구현 1 — 알림 액션 버튼 (`NextStopService`, 새 권한 0)
1. **`[+5분 연장]` · `[도착 완료]` · `[일시정지/재개]`**: 탑승 중 상시 알림(포그라운드 서비스 알림)에 앱을 열지 않고 누르는 액션 3개를 붙였습니다. `[+5분 연장]`은 기존 `ACTION_TRIP_ADJUST`(±30분 1회·누적 ±60분 상한)를 재사용하고 `NOTIFY_EXTEND_MINUTES = 5`, 알림 버튼 800ms 중복 탭은 한 번만 반영(`NOTIFY_ADJUST_DEBOUNCE_MS`·`EXTRA_FROM_NOTIFICATION`). `[도착 완료]`는 새 `ACTION_TRIP_COMPLETE`로 하차 알림을 다시 울리지 않고 `RideBook.completeRide(…, "도착 완료")` 기록만 남긴 뒤 알림을 정리(`completeTripInternal`, `trip == null`이면 무시). 일시정지 중에는 세 번째 버튼이 `재개`로 바뀝니다.
2. **안전한 PendingIntent**: 버튼마다 앱 전용 서비스로 가는 명시적 Intent + `PendingIntent.getForegroundService` + `FLAG_UPDATE_CURRENT | FLAG_IMMUTABLE`, 고유 requestCode 61/62/63/64. 새 리시버·권한 없음, 서비스 `exported="false"` 유지, 알림은 `VISIBILITY_PUBLIC`.

### 필수 구현 2 — 음성 안내 미리 듣기 · 이어폰 전용 모드 (`VoiceRoute`·`VoiceAnnouncer`·`AndroidMediaOutput`)
1. **`[미리 듣기]`**: 설정 › 하차 알림 동작 › 음성 안내 아래 48dp 버튼(TalkBack 설명 포함)과 읽을 문구 `미리 듣기 문구: 곧 하차합니다. 1호선, 서면에서 노포. 시간 기준 약 1정거장 전.`(`VoiceGuide.previewText()`). `VoiceAnnouncer.preview()`는 음성 안내 토글·이어폰 전용 설정과 무관하게 항상 읽고, 토스트는 "음성 엔진이 없으면 들리지 않습니다"까지 정직하게 적습니다.
2. **`이어폰·블루투스 연결 시에만 말하기`**(`KEY_VOICE_EARPHONE_ONLY`, 기본 꺼짐): 순수 Java `VoiceRoute`가 유선 헤드셋·헤드폰·블루투스 A2DP/BLUETOOTH·BLE 헤드셋/스피커·USB 헤드셋·보청기를 개인용으로 판정(내장 스피커·HDMI·USB 일반·라인·BLE 브로드캐스트 제외). `AndroidMediaOutput.personalAudioConnected()`는 API 33+에서 `getAudioDevicesForAttributes(USAGE_MEDIA, CONTENT_TYPE_SPEECH)`(별도 `Api33` 홀더)로 실제 라우팅을, 그 이하에서 `getDevices(GET_DEVICES_OUTPUTS)`로 연결 장치를 봅니다. 조회 실패는 `false`(말하지 않음). 새 권한 없음. 설정에는 지금 오디오 출력 한 줄을 보여 주고, 접힌 `하차 알림 동작` 묶음 요약은 음성 안내가 켜지면 `… · 음성 안내`로 바뀝니다(`SettingsGroups.alertSubtitle`).

### 5종 심층 감사 (`reference-skills/README.md` — ponytail · security-audit-skill · impeccable · taste-skill · ECC)
1. **ponytail**: `UiSpec.pillFillAlpha()`가 선택 알약의 실제 반투명 알파가 아니라 255(불투명)를 돌려주던 모순 → `pillFillAlpha(boolean dark)`로 라이트 0x20(32)·다크 0x3A(58); `LiquidGlassTabBarModel.indexAtX()`가 셀 폭 0(여백보다 좁은 막대)에서 0번 탭으로 오인하던 것 → `-1`; `TriggerServer.respond()`의 같은 가지 삼항·미사용 변수 제거(동작 동일, POST 폼·GET 본문 회귀 유지); 새 알림 버튼은 기존 서비스 액션 경로 재사용.
2. **security-audit-skill**: 알림 PendingIntent 전부 명시적·불변·고유 requestCode 재확인(`FLAG_MUTABLE` 0), 새 리시버 0·권한 8개 유지, 종료 상태(`trip == null`)·중복 탭 방어, 이어폰 판정 실패 시 닫힘, 미리 듣기만 명시적 앱 내 탭으로 설정 우회.
3. **impeccable · taste-skill**: 그라데이션·장식 타일·카드 중첩 0, 기존 컴포넌트만 재사용, 미리 듣기 문구를 버튼 바로 위에, 지금 오디오 출력 상태와 묶음 요약에 음성 안내 표시, 일시정지 시 라벨 `재개`·`+5분 연장` 라벨과 값 일치.
4. **ECC**: `v0120Features`·`v0120Audit`·`v0120Release` 회귀 테스트, `docs/SOURCES.md §35`·`docs/BENCHMARK.md §31`·README 6개 언어 기록.

### UI 유지
- v0.1.19의 `40sp` 히어로 숫자 + 4dp 진행선 + `자세히 보기` 아코디언 + 전체 반투명 크리스탈 유리 탭 바(서리 블러 0% · 불투명 반전 알약 0% · 1.25/1.5dp 스펙큘러 림 · 렌즈 하이라이트 · `1.07×` 확대 · 스프링 스냅 · 햅틱)와 순수 `#FFFFFF`/`#000000` 배경을 변경 없이 유지했습니다.

### 검증
- `sh tests/run-tests.sh`: **4340 체크** 통과 (v0.1.19 4289 + v0.1.20 `v0120Features`·`v0120Audit`·`v0120Release`).
- `zipalign -c 4` · `apksigner verify`(v3-only, 기존 키 `1388fdf8…38219`) · `aapt dump badging`(versionCode 30, versionName 0.1.20, 권한 8개).
- APK `NextStop-0.1.20.apk` (613,531 bytes · SHA-256 `a4ce1873f2864785857df1494951ae177f84013e857d5690a762be0a7887a837`).
- 실기기(OPD2515·iPhone·360dp 폰) 미검증: 알림 액션 버튼 표시·잠금 화면 탭 전달·중복 탭, 이어폰·블루투스 감지(API 33+/이하), 미리 듣기 TTS 소리, 인앱 업데이트 설치.
- v0.1.21 후보는 [docs/releases/v0.1.20.md](docs/releases/v0.1.20.md) 참고(실시간 도착·환승 안내 · 알림 종류별 액션 확장 · 음성 속도/문구 선택).

## v0.1.19 — 2026-12-28

`versionCode 29` · `versionName 0.1.19` · 같은 서명키(v3-only)와 같은 8개 권한. README 6개 언어(한국어 우선). (29번째 릴리스: 크리스탈 유리 반투명 하단 탭 바 · `@leem0gi` 릴스 1·2탄 9대 UI/UX 공식(`UiSpec`) · 히어로 숫자 중심 전면 리디자인 · v0.1.18 코드(`StopEstimate`·`DelayNotice`·`VoiceGuide`/`VoiceAnnouncer`·`DiagnosticLog`·`AppUpdater`) 심층 감사 수정)

### 필수 구현 1 — 리퀴드 글래스 하단바 + 릴스 9대 공식 (순수 Android Java, 외부 라이브러리 0)
1. **디자인 토큰 `UiSpec`**: 여백은 **8 · 16 · 24dp만**(`GROUP_GAP=8`·`SECTION_GAP=24`·페이지 좌우 16/24dp·`PAGE_BOTTOM_PADDING=120`), **동심원 모서리 `안쪽 = 바깥 − 패딩`**(카드·다이얼로그 `24−16=8`, 캡슐 `28−4=24`, 버튼 `12−4=8`), **그림자 1~2단계**(카드 0dp + 1dp 헤어라인, 플로팅 4dp), **터치 최소 48×48dp**·인접 버튼 8dp, 히어로 타이포 40sp(36~44 범위)·−0.02em·`tnum`, 유리 등급 3단계(소프트웨어 불투명 폴백 / 하드웨어 크리스탈 / 100% 맑은 유리 — 블러 등급 없음).
2. **하단 플로팅 캡슐 탭 바 (`LiquidGlassTabBar` · `LiquidGlassTabBarModel`)**: `Kashifstar151/rn-liquid-glass-bottom-tabs` 원리만 순수 Android Java로 구현. 드래그로 알약이 손가락을 따라오고(탭 아이콘 6% 이내 탄성 반응), 놓으면 **스프링 스냅**(강성 220·감쇠 16·질량 0.8, 2ms 반구간 오일러), **잡기 1.07× 확대**(1.06~1.08 범위) + `CLOCK_TICK`/`CONFIRM` 햅틱, 설정의 애니메이션 속도(50~200%)가 스프링·확대 시간에 적용. 좌우 16dp 여백·최대 440dp·높이 64dp.
3. **크리스탈 유리 = 서리 블러 0% · 불투명 반전 알약 0%** (실기기 피드백 반영): `GlassDock`의 `RenderEffect` 12dp 서리 블러·스냅샷 백드롭 제거. `LiquidGlassDrawable` 전면 재작성(그라데이션 셰이더 0개) — 바깥 캡슐은 낮은 알파의 반투명 크리스탈 유리 + **1.25~1.5dp 스펙큘러 림 하이라이트(상단 46%) + 작은 렌즈 반사**(탭 바 유리 조각에만), **선택 알약도 한 단계 또렷한 반투명 유리**(라이트 `0x20000000` · 다크 `0x3AFFFFFF` + 흰빛 림 + 상단 렌즈). 선택 탭 구분은 알약 농도 차이 + **선택 아이콘·텍스트 선명한 단색**(라이트 `#111111`, 다크 `#FFFFFF`, 비선택 55% 알파).
4. **배경·팔레트**: 순수 `#FFFFFF` / `#000000` 단색 배경 유지(그라데이션·오브 0%). 표면 단차 `#F5F6F8` / `#141414`, 헤어라인 `#E8EAED` / `#262626`. **무채색 반전 잉크 강조**(`op_primary` `#111418` / `#F5F6F8`) — 강조는 카드·구역마다 핵심 CTA 한 곳만, 선택 칩·선택 타일은 테두리 강조(`selectedButton`).
5. **히어로 우선 전면 리디자인 (기능 100% 보존)**: 탑승 중에는 **남은 정거장 히어로 숫자 40sp**(`3정거장` / 정거장 수 미상이면 `12분` / 도착 `곧 도착`) + 도착 예정 시각·`약 6분 남음` + 4dp 진행선 + 핵심 버튼([일시정지]/[재개])·[알림 취소]; 탑승 전에는 고른 구간(`서면 → 노포`)을 히어로 자리에 크게 + 핵심 [출발] 버튼 하나. 남은 시간 시계·정체/지연 콜아웃·실측 평균 칩·환승역 칩·±1/+5분 보정 칩·일시정지 안내·미리 알림/알림 방식/보정 줄·도착 시각 복사·GPS 줄은 모두 **접이식 "자세히 보기" 아코디언**, 구간 선택 카드의 긴 예상 시간 설명은 "예상 시간 안내" 아코디언으로 접었습니다. 장황한 섹션 설명문 축소(양산선 개통일 안내만 유지). `Views.heroNumber`·`selectedButton`·`roundedStroke` 추가.

### 필수 구현 2 — 버그·보안 감사 수정
1. **`DiagnosticLog` FORMAT 문자 마스킹 우회 차단** — `isBreakOrControl`이 `Character.FORMAT`(U+200E/U+200F 양방향 표시·U+202A–202E 제어·U+2066–2069 격리·U+00AD 소프트 하이픈·U+061C·U+034F)을 접고 `BLANKS`에도 같은 범위를 넣어 `token\u200E=abc`·`token\u00AD=abc`·`token\u2066=abc`·`Bearer\u200Eabcdef`가 가려집니다(평범한 단어 보존).
2. **`VoiceGuide`** — 화살표·가운데점 공백 비대칭(`서면→ 노포`·`서면 →노포`·`1호선 · 서면`) 정리, 완성 문구 전체를 80 코드 포인트로 자르는 `capSpeech` 추가(끝의 쉼표·가운데점·공백 정리), `clean`이 FORMAT 문자를 접음.
3. **`VoiceAnnouncer`** — 생성자 안에서 `onInit(ERROR)`가 동기로 오는 경우(`earlyDone`)를 기억해 생성 직후 같은 초기화 처리; 초기화 중 새 문구가 오면 8초 유휴 타이머를 `removeCallbacks` + `postDelayed`로 다시 잡음.
4. **600→660분 경계 일원화** — `RideAverage.ADJUSTED_MAX_MINUTES = 600 + 60 = 660`, `currentMinutes`가 600분 초과 보정을 유지; `ArrivalShare.MAX_REMAINING_MINUTES` 600→660 (`DelayNotice`·`StopEstimate`와 동일한 상한).
5. **`AppUpdater`** — `pickShaAsset`이 URL이 빈 `.sha256` 자산을 건너뜀; 네 스트림 루프(`sha256Hex`·`downloadVerified`·`downloadBytes`·`readText`)에 `ZERO_READ_LIMIT = 64` 연속 0회 읽기 상한; `.part`를 `CREATE_NEW` 배타 생성(경합·심볼릭 링크 차단) + `force(true)`; `isBlankColumn`이 FORMAT 문자만 있는 열 이름을 빈 값으로.
6. **새 기능 아님 — 히어로 문구 헬퍼** `StopEstimate.heroHeadline`/`heroSubline`(순수 Java).

### 검증
- `sh tests/run-tests.sh`: **4289 체크** 통과 (v0.1.18 4192 + v0.1.19 `v0119Ui`·`v0119Audit`·`v0119Release`).
- `zipalign -c 4` · `apksigner verify`(v3-only, 기존 키 `1388fdf8…38219`) · `aapt dump badging`(versionCode 29, 권한 8개).
- APK `NextStop-0.1.19.apk` (613,531 bytes · SHA-256 `a69617e6a32ceb74b12f82bb01673762616779766d9063f7c1ebe7ea42c65738`).
- 실기기(OPD2515·iPhone·360dp 폰) 미검증: 크리스탈 유리 탭 바 실제 렌더링·드래그/스프링/햅틱 체감, 히어로 숫자 줄바꿈, "자세히 보기" 접힘, 새 팔레트 대비, 인앱 업데이트 설치.
- v0.1.20 후보는 [docs/releases/v0.1.19.md](docs/releases/v0.1.19.md) 참고(알림 액션 버튼 · 음성 미리 듣기 · 실시간 도착 정보).

## v0.1.18 — 2026-12-28

`versionCode 28` · `versionName 0.1.18` · 같은 서명키(v3-only)와 같은 8개 권한. README 6개 언어(한국어 우선). (28번째 릴리스: 하차 알림 음성 안내(카카오지하철 이어폰 음성 안내 벤치마크) · v0.1.17 추정정거장·지연보정 집중 심층 감사 · `DiagnosticLog` 개행/유니코드 공백/대소문자·숫자 접미 마스킹 우회 차단 · 660분 경계·넘침 포화 · 환승역 상태 오표기 · `AppUpdater` 엄격 자산 파서)

### 새 기능 (자체 벤치마크 발굴 — `VoiceGuide` · `VoiceAnnouncer`)
1. **하차 알림 음성 안내**: 카카오지하철은 "이어폰으로 음악을 들으며 잠들어도 목적지를 놓치지 않도록" 하차 알림을 제공하며 "이어폰 착용 시에는 음성으로 안내됩니다"라고 안내한다(공개 소개 글, 2026-05-17). 설정 › 하차 알림 동작에 **"음성 안내 (이어폰·헤드폰 권장)"** 토글(기본 꺼짐)을 추가해, 켜면 미리 알림·환승역·하차 알림을 기기의 TTS(TextToSpeech)로 짧게 읽는다 — `곧 하차합니다. 1호선, 서면에서 노포. 시간 기준 약 1정거장 전.` / `곧 환승역입니다. 연산.` / `하차할 역입니다. 1호선, 서면에서 노포.` **새 권한 없음**(Android 11+ 패키지 가시성용 `<queries>`의 `android.intent.action.TTS_SERVICE`만 선언). 엔진/한국어 음성이 없으면 조용히 생략하고, 마지막 발화 8초 뒤 엔진을 정리한다. "→"·"·"는 "에서"·", "로 바꿔 읽기 자연스럽게 다듬고 80 코드 포인트 상한.

### 감사 수정
1. **`DiagnosticLog` 마스킹 우회 차단(교차 적용 — PadGuard v0.2.2에서 확인된 실제 결함)** — `text()`가 이제 **먼저 한 줄로 접고 그다음 가린다**(`token\n=abc`·`token\u3000=abc`·`token\u00A0=abc`·`token\u200B=abc`가 `token =abc`로 접히며 마스크를 빠져나가던 것). `isBreakOrControl`이 모든 유니코드 공백(`Character.isSpaceChar`)·FEFF·180E·200B–200D·2060을 접는다. `BLANKS`(ASCII 공백/탭 + 유니코드 공백, 줄바꿈 제외)를 `AUTH_VALUE`·`SHELL_CMD`·`PIPE_SU`·`SECRET_PAIR`·`CAMEL_SECRET_PAIR`에 적용하고, 구분자 없는 합성 키(`accesstoken`·`ACCESSTOKEN`·`authtoken`·`refreshtoken`·`clientsecret`·`userpassword`·`sessiontoken`·`idtoken`), 숫자 접미(`token2`·`password1`·`access_token2`·`apiKey2`·`myAccessToken2`), `_`/`-` 꼬리(`access_token_v2`·`client_secret_key`·`my_password_2`·`x-api-key-v2`), 배열 키(`token[]=`), PascalCase 접두(`AccessToken`·`ClientSecret`·`NewPassword`·`MySessionId`·`XApiKey`), 유니코드 공백 구분자(`clientSecret\u00A0=`)를 가린다. 평범한 단어(`mytoken=5`·`MYTOKEN=5`·`tokenize`·`Secretary`·`PasswordManager`·`SessionIdle`·`monkey=1`)는 보존.
2. **600 ↔ 660분 경계** — `StopEstimate.MAX_REMAINING_MINUTES`·`DelayNotice.MAX_DISPLAY_MINUTES`를 600 + 보정 60 = **660분**으로 맞춰, 600분 구간 +5분 보정 시 정체 콜아웃 ETA(`도착 예정 600 → 605`)가 카드 도착 예정 시각과 어긋나던 것 수정.
3. **넘침 포화(`ClockText.addClamped`/`subClamped`)** — `DelayNotice`(nowMs+rem·nowEta−adj), `RideAverage.currentMinutes`(`Long.MAX_VALUE + 보정`이 0분으로 감싸던 것), `CountdownNote.adjustLine`·`progressPermille`, `RideCountdown.remainingMs`·`adjustedTotalMs`, `ArrivalShare.preAlertText`.
4. **환승역 상태 오표기** — `TransferAlert.status(station, stopsLeft, remainingStops, fired, stopsBefore)` 오버로드: 바로 다음 역이 환승역(`stopsBefore == 1`)일 때 울림 기준이 '그 역 도착 시점'으로 낮춰진 만큼 상태 줄도 실제 `1정거장 남음`으로 적는다(기존에는 `2정거장 남음`). 토스트도 `setToast(station, stopsBefore)`로 "다음 역에 닿을 때 알려 드립니다".
5. **`AppUpdater` 엄격 자산 파서** — `pickApkAsset`이 URL이 빈 자산을 고르지 않는다(URL 누락 자산을 골라 `no url`로 실패하던 것). `digest` 비문자열·`size` 불리언/배열/객체/음수/long 초과(1e308) 자산은 버린다. `SAFE_APK_NAME`·`UpdateProvider.SAFE_APK`가 SemVer 빌드 메타데이터 `+`를 허용해 `apkFileName("1.0.0+build.7")`과 일치.
6. **경계 회귀 고정** — 일시정지/재개 + 보정 3,000스텝 상태 기계 퍼징(미리 알림 ≤1회·하차 1회·정지 중 이벤트 0회), ±60분 보정 상한(60분에서 +1분 무시·−60분 복원), 총 정거장 0 ↔ 양수 전환(`preAlertPlan` 0/1→분·2+→정거장, 라벨·공유 미리 알림 시각), `Long.MAX_VALUE` 남은 시간·보정에서의 `DelayNotice`.

### 검증
- `sh tests/run-tests.sh`: **4192 체크** 통과 (v0.1.17 4124 + v0.1.18 `v0118Features`·`v0118Audit`·`v0118Release`).
- `zipalign -c 4` · `apksigner verify`(v3-only, 기존 키 `1388fdf8…38219`) · `aapt dump badging`(versionCode 28, 권한 8개) · `aapt2 dump xmltree`(`TTS_SERVICE` query).
- APK `NextStop-0.1.18.apk` (605,339 bytes · SHA-256 `d9c82dc13d68e505c1b91499c5ca69f7ba68891ac192d91d427a619df34cc0dd`).
- 실기기(OPD2515·iPhone·360dp 폰) 미검증: 기기 TTS 엔진의 한국어 음성·이어폰 재생 체감, 음성 안내 토글 렌더링, 660분 콜아웃 ETA·바로 다음 역 환승 상태 줄, 인앱 업데이트 설치.

## v0.1.17 — 2026-12-28

`versionCode 27` · `versionName 0.1.17` · 같은 서명키(v3-only)와 같은 8개 권한. README 6개 언어(한국어 우선). (27번째 릴리스: 이슈 #1 — 시간 기준 약 N정거장 정직 표시 · 총 정거장 미상 시 분 단위 안내·수정 · 정체 시 도착 예정 시각 변경 우선 표시)

### 새 기능 (이슈 #1 「남은 정거장 추정치와 실제 위치 구분 및 지연 보정」)
1. **시간 비례 추정 정거장 정직 표기 (`StopEstimate`)**: `RideCountdown.remainingStops`는 실시간 위치가 아니라 남은 시간 비율 × 전체 정거장 수(올림)다. 탑승 중 COUNTDOWN 카드 오른쪽 줄이 `남은 5정거장` → **`시간 기준 약 5정거장`**(도착 시 `곧 도착`)으로 바뀌고, 미리 알림 카드 줄(`미리 알림: 시간 기준 약 1정거장 전 · 정거장 10개 구간`)·미리 알림 알림 본문·토스트(`곧 하차합니다 · 시간 기준 약 1정거장 전`)·도착 시각 공유 미리 알림(`미리 알림 19:39 (시간 기준 약 3정거장 전)`)·환승역 알림 상태(`환승역 알림: 연산 · 시간 기준 약 3정거장 남음`)·환승역 토스트·설정 안내·미리 알림 미리보기가 같은 규칙을 쓴다. 예: 총 10정거장 20분 중 10분 경과 → `시간 기준 약 5정거장`(실제 지나온 역 수와 무관한 시간 비례 추정임을 드러낸다), 정체로 +5분 보정한 뒤에는 `시간 기준 약 8정거장`.
2. **총 정거장 미상(0) — 시작 전 분 단위 안내·수정**: 경유 정류장이 없어 정거장 수를 모르는 버스 노선(내 노선 등) 카드에 [출발] 전에 콜아웃 `정거장 수 미상 — 미리 알림은 분 단위`로 지금 적용될 분(`2분 전`)과 바뀜을 안내하고, 바로 아래 분 입력칸(1~30) + [분 저장]으로 시작 전에 바꿀 수 있다. 시작 후에는 카드가 `미리 알림: 2분 전 · 정거장 수 미상(분 단위)`로 적고, 남은 정거장 대신 `남은 12분`을 보여 준다.
3. **정체·지연 시 예상 도착 시각 변경 우선 표시 (`DelayNotice`)**: 탑승 카드 맨 위(시계 줄보다 먼저)에 정체·지연이 있을 때만 콜아웃 `도착 예정 시각 변경`을 붙인다 — `정체 · 도착 예정 17:20 → 17:25 (+5분)` / 실측 평균이 있으면 `(+5분, 실측 평균 20분보다 5분 늦음)` / `조기 도착 · 도착 예정 17:20 → 17:18 (−2분)` / 보정 없이 실측 평균보다 지금 예상이 길면 `지연 예상 · 도착 예정 17:20 (실측 평균 15분 기준, 지금 20분)`. 바뀐 것이 없으면 아무것도 붙이지 않고, 일시정지 중에는 기존 일시정지 안내와 겹치지 않게 붙이지 않는다(중복 추가 금지).

### 감사 수정
1. **`CountdownNote.duration(Long.MIN_VALUE)`** — `Math.abs(long)` 넘침으로 음수 크기(`−1537…분`)가 나오던 것 → double 크기로 먼저 변환.
2. **남은 분 int 캐스팅 넘침** — `remainLine()`이 아주 큰 남은 시간에서 `(int) Math.ceil(...)` 넘침·상한 없음이던 것 → `StopEstimate`가 1~600분으로 클램프(기존 상한 규칙과 동일).
3. **서비스 `ACTION_TRIP_START`의 `pre_value` 해석** — `stops<=0`으로 분 모드로 바꿀 때 정거장 모드(1~2) 클램프를 먼저 거쳐 외부 Intent의 `pre_value=7`(분)이 2분으로 꺾이던 것 → 분 모드(0~30)로 다시 정규화.
4. **`RideCountdown.remainingStopsFor` 공개** — 같은 비율 식이 `RideCountdown`과 `StopEstimate`에 중복되지 않게 한 곳으로 모음. `StopEstimate`·`DelayNotice`는 `Long.MAX_VALUE`/`Long.MIN_VALUE` 보정·남은 시간에서도 넘침 없이 클램프.

### 검증
- `sh tests/run-tests.sh`: **4124 체크** 통과 (v0.1.16 4008 + v0.1.17 `v0117Features`·`v0117Audit`·`v0117Release`).
- `zipalign -c 4` · `apksigner verify`(v3-only, 기존 키 `1388fdf8…38219`) · `aapt dump badging`(versionCode 27, 권한 8개).
- APK `NextStop-0.1.17.apk` (605,339 bytes · SHA-256 `6b5bd4a1cd4b6f00aa830703e9337a0a65ad56009e1e1b94a88c088aac9f9bb9`).
- 실기기(OPD2515·iPhone·360dp 폰) 미검증: `시간 기준 약` 줄 줄바꿈, 정체 콜아웃 렌더링, 정거장 수 미상 노선의 분 입력·저장, 인앱 업데이트 설치.

## v0.1.16 — 2026-12-27

`versionCode 26` · `versionName 0.1.16` · 같은 서명키(v3-only)와 같은 8개 권한. README 6개 언어(한국어 우선). (26번째 릴리스: 실측 신뢰도 배지·편차 요약 · 도착 시각 상세 공유 한 줄 · 환승역 알림 · 교차 보안/파서 감사)

### 새 기능
1. **실측 신뢰도 배지·편차 요약 (`RideAverage`)**: 탑승 중 COUNTDOWN 카드의 평균 제안 설명이 `최근 3회 실측 평균 약 20분(18~23분) · 신뢰도 보통 — 누르면 지금 예상 시간을 평균에 맞춥니다.`로 바뀌어 표본 수·평균·최소~최대 범위·신뢰도 배지(`참고용` 2회 · `보통` 3~4회 · `높음` 5회 이상)를 함께 보여 줍니다. 최근 하차 알림 기록 카드도 접힌 상태에서 최신 구간 요약 `표본 3회 · 평균 약 20분 · 범위 18~23분 · 신뢰도 보통`을, 펼치면 기록마다 `평소보다 3분 김 · 표본 3회 · …` 비교 배지를 한 줄로 붙입니다. **표본 1회 이하는 평균·범위·신뢰도 표시 없음**(과한 표시 금지), 같은 노선·승차역·하차역(같은 방향)의 소요 시간 있는 지하철 기록만 셉니다.
2. **도착 예정 시각 상세 공유 한 줄 (`ArrivalShare`)**: [도착 시각 복사]가 노선명·예상 도착·미리 알림 시각을 선택적으로 담아 `NextStop · 1호선 · 서면 → 노포 · 도착 예정 19:42 · 미리 알림 19:39 (3정거장 전) · 약 19분 남음`을 복사합니다(일시정지 중에는 `… · 일시정지 중 · 미리 알림 3정거장 전`). 미리 알림 시각은 `RideCountdown`과 같은 식(분 모드 `남은 시간 − N분`, 정거장 모드 `남은 시간 − 전체 예상 × N ÷ 전체 정거장`)으로 계산하고, 이미 울렸으면 `미리 알림 보냄`, 이미 그 구간이면 `미리 알림 곧`, 미리 알림이 꺼져 있으면 그 조각을 뺍니다. 모든 조각을 한 줄로 접고 빈 조각·중복 노선명을 건너뛰어 앞뒤·연달은 ` · ` 구분자가 없습니다.
3. **환승역 알림 (`TransferAlert`, 자체 벤치마크 발굴)**: 지하철종결자의 "하차알람으로 환승역과 도착역을 놓치지 않아요"에서 착안해, 승차역과 하차역 사이에 끼어 있는 환승역(1호선 서면→노포의 부전·연산·교대·동래)을 탑승 중 카드의 칩으로 골라 그 환승역 **1정거장 전**에 짧은 진동 + 알림(`환승역 알림 · 연산` / `곧 환승역 도착 — 연산 · 내릴 준비를 하세요`)으로 한 번 알려 줍니다. 기존 알림 채널·진동 설정을 쓰고 알림 ID `4304`만 따로 두어 도착·취소·새 출발 때 함께 지웁니다. 새 권한·새 다이얼로그·새 채널 없음.

### 감사 수정 (교차 보안·파서 정밀 감사)
1. **`DiagnosticLog` 구분자 개행 침범**: `AUTH_VALUE`(`Bearer`/`Basic`)·`SHELL_CMD`(`adb shell`·`su -c`·`sh -c`·`sudo -S`)의 `\s+`가 줄바꿈을 넘어 다음 줄 첫 단어까지 가리던 것(`bearer\nnextline12345` → `bearer [redacted]`)을 `[ \t]+`로 수정.
2. **`DiagnosticLog` camelCase 비밀 키 보강**: `access_token=`·`refresh_token=`·`client_secret=`·`id_token=`·`my_password=`·`x-api-key`·`x-session-id` 가림을 재확인하고, `accessToken=`·`refreshToken=`·`clientSecret=`·`idToken=`·`myPassword=`·`sessionId=`·`xApiKey=`·`privateKey=` 같은 lowerCamelCase 키를 대소문자 구분 규칙 `CAMEL_SECRET_PAIR`로 먼저 가림(`mytoken=5`·`privacy key note`·`tokenize this input`은 보존).
3. **`AppUpdater` 빈 정규화 버전 거부 (`isVersionToken`)**: `v`·`vv`→`v`·`v-`·`v.`·`v+`처럼 숫자 없는 태그가 버전으로 통과하고 `apkFileName("v")`가 `NextStop-.apk`를 만들던 것 → 비지 않음·64자 이하·릴리스 태그 문자만·ASCII 숫자 1개 이상. `parseReleaseJson`·`fallbackRelease`·`apkFileName`·`pickApkAsset`에 적용.
4. **숫자·타입·문법 회귀 고정**: 400자리 정수(Overflow → null/`bad_json`), `1e999`/`-1e999`(Infinity 거절, `1e308` 유지), `BackupCodec` 엄격 쉼표 문법(쉼표 누락·뒤 쉼표·`{,}` → `bad_json`), `AppUpdater` 비문자열/비불리언 필드, `BackupCodec` 비문자열 텍스트 필드·비숫자 숫자 필드(`bad_type`)를 회귀 테스트로 고정.
5. **v0.1.15 새 코드 버그 2건**: `ArrivalShare.remainingText` 상한 없음(`Long.MAX_VALUE` → "약 153722867280912930분 남음") → 1~600분 제한. `RideAverage.chipLabel`·`appliedLabel`·`note`·`appliedToast`가 평균 0 이하에서 "평균 약 1분"을 지어내던 것 → 빈 문자열.

### 검증
- `sh tests/run-tests.sh`: **4008 체크** 통과 · `zipalign -c 4` · `apksigner verify`(v3-only, 기존 키 `1388fdf8…38219`) · `aapt dump badging`(versionCode 26, 권한 8개).
- APK `NextStop-0.1.16.apk` (601,243 bytes · SHA-256 `f03ee001ff241617d3a8c44d56696dd072be729d9d06e5c5c50c09ddab76c829`).
- 실기기(OPD2515·iPhone·360dp 폰) 미검증: 신뢰도 배지·기록별 비교 배지 렌더링, 환승역 칩·환승역 알림 진동/알림 체감, 상세 공유 한 줄 복사, 인앱 업데이트 설치.

## v0.1.15 — 2026-12-27

`versionCode 25` · `versionName 0.1.15` · 같은 서명키(v3-only)와 같은 8개 권한. README 6개 언어(한국어 우선). (25번째 릴리스: 탑승 중 실측 평균 소요시간 제안 · −1분/+1분/+5분 보정 칩 · 도착 시각 복사 공유 · 교차 보안/파서 감사)

### 새 기능
1. **실측 평균 소요시간 제안 칩 (`RideAverage`)**: 탑승 중 COUNTDOWN 카드에서 진행 중인 탑승의 구간(`RideBook.pendingRide()`)과 최근 하차 기록(`RideBook.HistoryEntry`)을 비교해, 같은 노선·승차역·하차역(같은 방향)의 소요 시간 기록이 2회 이상이면 실측 평균을 계산해 `평균 약 19분 적용` 칩으로 제안합니다(아래 `최근 3회 실측 평균 약 19분 — 누르면 지금 예상 시간을 평균에 맞춥니다.`). 누르면 지금 예상 시간(원래 예상 + 보정)을 평균에 맞추는 만큼 `NextStopService.adjustTrip`으로 보정하고(한 번에 ±30분, 차이가 더 크면 다시 계산된 칩을 한 번 더), 이미 같으면 `평균 약 19분 반영됨` + "이미 실측 평균과 같습니다" 토스트. 반대 방향·다른 노선·노선 없는 단축어 기록·0분 기록은 제외, 분 단위 반올림(1~600분 상한), 360dp 가로 스크롤(`scrollRow`), TalkBack 설명 포함.
2. **보정 칩 다듬기**: 탑승 중 시간 보정 칩을 `−2분 · −1분 · +1분 · +2분` 4개에서 `−1분 · +1분 · +5분` 3개로 바꿔 5분 지연을 한 번에 반영하고 360dp 한 줄에 들어가게 했습니다(기존 토스트·`CountdownNote.adjustLine` 피드백 유지).
3. **도착 시각 복사 — 메신저 공유 한 줄 (`ArrivalShare`) — 자체 벤치마크 발굴**: 카카오지하철·지하철종결자의 "도착시간 공유"에서 착안(공개 자료 1회 조사, `docs/BENCHMARK.md §26`)해 앱 SDK 없이 클립보드 복사만으로 `NextStop · 서면 → 노포 · 도착 예정 19:42 · 약 19분 남음`(일시정지 중에는 `… · 일시정지 중`) 한 줄을 복사하는 [도착 시각 복사] 버튼을 COUNTDOWN 카드에 추가했습니다. 구간 이름은 하차 기록과 같은 한 줄·60 코드 포인트 상한.

### 감사 수정 (교차 보안·파서 정밀 감사)
1. **`DiagnosticLog` 비밀 가림**: 따옴표로 닫힌 JSON 비밀 키-값(`{"password":"…"}`, `"token"`, `"cookie"`, `"session_id"`)과 접두사가 붙은 비밀 키(`access_token=`, `refresh_token=`, `client_secret=`, `id_token=`, `my_password=`, `x-api-key`, `x-session-id`)가 가려지지 않던 것을 `SECRET_PAIR` 개선(식별자 접두사 허용·키 전체 이름 보존·따옴표 값 안쪽 가림)으로 수정. `Cookie:` / `Set-Cookie:` 헤더는 `COOKIE_HEADER`로 줄 끝까지 `Cookie: [redacted]` 처리. OpenPGP 개인키 블록(CRLF·소문자·잘린 블록·여러 블록) 가림은 회귀 테스트로 재확인.
2. **`BackupCodec` 공식 객체 JSON 문법 (`strictObjectStructure`)**: 재귀 하강 `JsonReader`가 이미 멤버 쉼표 누락·뒤 쉼표(`{"a":1,}`)·`{,}`·이중 쉼표·닫힌 객체 뒤 쓰레기 문자를 `bad_json`으로 거부하는 것을 `strictObjectStructure` 테스트로 명시적으로 고정(중복 키 마지막 값 우선은 기존 규칙 유지).
3. **`AppUpdater.parseReleaseJson` 뒤따르는 쓰레기 문자 거부**: `JsonParser.parseDocument()`를 추가해 `{…} x`·`{…}{}`·`{…}[]`를 거절(뒤 공백은 허용). 추가로 잡은 결함: ① 문자열이 아닌 `tag_name`(배열·숫자·불리언·객체)과 공백만 있는 `tag_name`/`v`가 버전으로 통과하던 것 → 비지 않은 문자열만 허용, 자산 `name`·`browser_download_url`도 문자열만(아니면 건너뜀), `name`·`body`·`html_url`·`digest`의 비문자열은 빈 값으로; ② `1e999` 같은 유한하지 않은 double(Infinity)이 `Long.MAX_VALUE` 크기로 통과하던 것 → NaN/Infinity 거절(`1e308`은 유지); ③ `prerelease:"true"`·`draft:1` 같은 비불리언을 참으로 읽던 것 → JSON 불리언만 참.
4. **SemVer 프리릴리스 숫자 식별자 비교 확인**: `0.1.15-beta.2 < 0.1.15-beta.10`, `1.0.0-rc.2 < 1.0.0-rc.10`(숫자 < 영숫자, 짧은 쪽 낮음, 프리릴리스 < 정식, 빌드 메타데이터 무시)이 `compareNumeric` 기반으로 동작하는 것을 회귀 테스트로 고정.

### 검증
- `sh tests/run-tests.sh`: **3915 체크** 통과 · `zipalign -c 4` · `apksigner verify`(v3-only, 기존 키 `1388fdf8…38219`) · `aapt dump badging`(versionCode 25, 권한 8개).
- APK `NextStop-0.1.15.apk` (597,147 bytes · SHA-256 `2610fcc3d4d9e1f759af0e113326faa438bac4f9ddb7191c31da469a541b0c7e`).
- 실기기(OPD2515·iPhone·360dp 폰) 미검증: 평균 제안 칩·3개 보정 칩·도착 시각 복사 버튼 렌더링/복사 체감, 인앱 업데이트 설치.

## v0.1.14 — 2026-12-27

`versionCode 24` · `versionName 0.1.14` · 같은 서명키(v3-only)와 같은 8개 권한. README 6개 언어(한국어 우선). (24번째 릴리스: 출퇴근/귀가 원탭 바로가기 · 최근 하차 알림 기록 · 배터리 최적화/백그라운드 제한 점검 카드 · 잔여 버그 감사)

### 새 기능
1. **출퇴근/귀가 원탭 바로가기 (`CommuteShortcuts`)**: 지하철 탭 RIDE 맨 위 한 줄 컴팩트 영역(`원탭 출퇴근`)에 자주 쓰는 구간 최대 2개를 버튼으로 두고 한 번 누르면 바로 카운트다운을 시작합니다. 우선순위는 ① `출근`·`퇴근`·`귀가`·`등교`·`하교`·`복귀`를 담은 별칭 → ② ★ 즐겨찾기(최신 순) → ③ 최근 탑승(최신 순). 기록이 없으면 영역을 그리지 않고, 360dp에서는 가로 스크롤(`scrollRow`) 안에 둡니다.
2. **최근 하차 알림 기록 (`RideBook.HistoryEntry` · `HistoryText`)**: 하차 알림이 울린 탑승을 노선명·완료 시각·소요 시간 요약으로 최근 10건까지 로컬 전용으로 저장합니다(접힌 카드에 최신 1건 요약, 펼치면 건별 [삭제]·[기록 전체 지우기] 확인 창). 기록은 `NextStopService`가 알림 순간에 남겨 화면이 꺼져 있어도 빠지지 않습니다(카운트다운 하차는 시작 시각으로 소요 시간 계산, 단축어 웹훅 알림은 노선 없는 일반 기록, 버스 탑승도 기록). 12시간 넘긴 시작 정보·시계 역행은 일반 기록으로 대체/폐기하고, 알림 취소 시 시작 정보를 지웁니다. 자정·월말·연말 경계는 `HistoryText.when`이 날짜 기준으로 `오늘`/`어제`/`M월 D일`/`yyyy년 M월 D일`로 표기합니다. 백업 JSON에 선택 `"history"` 배열로 통합해 `exportJson`·`parse`·`apply`·`validateForApply`·`backupSignature`가 함께 다루며, v0.1.13 이전 백업은 빈 기록으로 하위 호환됩니다.
3. **배터리 최적화·백그라운드 제한 점검 카드 (`BatteryGuide`)**: 설정 › 하차 알림 동작 묶음 안에 새 권한 없이 `PowerManager.isIgnoringBatteryOptimizations`·`isPowerSaveMode`·`ActivityManager.isBackgroundRestricted`만 읽어 배지·콜아웃·세 상태 줄로 안내합니다. [배터리 최적화 설정 열기]는 권한이 필요 없는 목록 화면(`ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS`)만 열고, 실패하면 앱 정보 화면(`ACTION_APPLICATION_DETAILS_SETTINGS`)으로 대체한 뒤 그래도 실패하면 경로를 토스트로 안내합니다.

### 감사 수정
1. `QuickFilter`가 전각 공백(U+3000)·U+2028·em space를 공백으로 보지 않아 `서면　노포` 검색이 실패하던 것 → `isQuerySpace`/`stripQuerySpace`로 모든 유니코드 공백 처리(NBSP만 보던 불일치 해소).
2. `AppUpdater` 버전 비교 `leadingInt`가 아랍어·전각 숫자를 숫자로 받아들이고 int 초과 숫자 부분을 0으로 꺾던 것 → ASCII 0~9만 `leadingDigits`로 읽고 `compareNumeric`으로 자릿수 제한 없이 비교.
3. `BackupCodec.JsonReader.number()`·`AppUpdater.JsonParser.number()`가 `01`·`-01`·`1.`·`.5`·`1e`·`--1` 같은 잘못된 JSON 숫자를 통과시키던 것 → RFC 8259 §6 숫자 문법만 허용, 위 입력은 `bad_json`으로 거절.
4. `SettingsGroups.updateSubtitle`이 현재보다 오래된 저장 최신 버전에도 "새 버전 v0.1.10"처럼 거꾸로 안내하던 것 → `AppUpdater.isNewer`일 때만 "새 버전".

### 재확인·회귀
- v0.1.13 수정분(RFC 8259 제어 문자 거절 · `isBlankColumn` · PEM 개인키 가림 · 서로게이트 안전 절단 · `UpdateProgress` 100% 콜백/클램프) 누락 없음.
- `TriggerServer` HTTP 엣지(소문자 메서드 · HEAD · Host/Origin/Sec-Fetch-Site 403 · POST 폼 토큰)와 짧은 지하철 구간(서면→부전 1정거장·2분: 1분 전 미리 알림·`약 2분` 기록) 회귀 고정.

### 검증
- `sh tests/run-tests.sh`: **3807 체크** 통과 · `zipalign -c 4` · `apksigner verify`(v3-only, 기존 키 `1388fdf8…38219`) · `aapt dump badging`(versionCode 24, 권한 8개).
- APK `NextStop-0.1.14.apk` (593,051 bytes · SHA-256 `556b45d4ef41325962a7ce2000659bc43a7580f84a01f1596d757b34ed442ea0`).
- 실기기(OPD2515·iPhone·360dp 폰) 미검증: 새 카드 렌더링, ColorOS 배터리 설정 화면 이동·상태 반환값, 화면 꺼진 상태의 서비스 기록.

## v0.1.13 — 2026-12-27

`versionCode 23` · `versionName 0.1.13` · 같은 서명키(v3-only)와 같은 8개 권한. README 6개 언어(한국어 우선). (23번째 릴리스: 파서 보안·개인키 마스킹·UI 마감 — `AppUpdater` JSON 날것 제어 문자 거부, `DiagnosticLog` PEM 개인키 블록 가림(`PRIVATE_KEY_BLOCK`)·서로게이트 안전 절단, `UpdateProgress.percent` 오버플로 수정, `UpdateProvider` 보이지 않는 열 이름(`isBlankColumn`), `summarizeBody` 짝 없는 서로게이트 제거, 태블릿 세로 버튼 알약(`UiScale.verticalButtonWidthSpec`), 열려 있는 팝업 글꼴 배율 실시간 재계산(`refitActiveDialogText`), 카운트다운 시계 1.2배 상한, `GlassDock` null-safe 접근성)

### 계기
- PadGuard v0.1.12 · PayCal v0.2.8 감사에서 나온 실제 catch(JSON 파서 제어 문자 · PEM 개인키 · 태블릿에서 늘어나는 버튼 · null-safe 접근성)를 NextStop에 같은 기준으로 교차 적용하고, TriggerServer · BackupCodec · BackupFiles · UpdateProvider 경계를 다시 확인했습니다.

### 이번 버전에서 고친 결함
1. `AppUpdater` `JsonParser.string()`: 문자열 안의 escapes 없는 제어 문자(U+0000..U+001F)를 그대로 받아들이던 것 → `c < 0x20`이면 `IllegalArgumentException("control char in string")`으로 거절(RFC 8259 §7, `BackupCodec.JsonReader`와 같은 규칙). `\uXXXX` 4자리 ASCII 16진수·정상 escapes·DEL(U+007F) 허용은 회귀 확인.
2. `DiagnosticLog.redactSensitive`: PEM 개인키 블록을 가리지 않던 것 → `PRIVATE_KEY_BLOCK`(RSA·EC·OPENSSH·ENCRYPTED·PGP PRIVATE KEY BLOCK·소문자, 잘린 블록은 문자열 끝까지)을 가장 먼저 적용해 `[redacted]`. 같은 함수에서 짝 없는 서로게이트를 먼저 버리고 `text()`의 80단위 절단이 이모지 쌍 한가운데면 쌍 전체를 버림(이전에는 40개 이모지 초과 값에서 짝 없는 높은 서로게이트가 남았음).
3. `UpdateProgress.percent`: `done > Long.MAX_VALUE / 100`일 때 `done * 100`이 넘쳐 0%를 돌려주던 오버플로 → 실수 비율로 계산(0..99)하고 `done >= total`은 100. `percent(Long.MAX_VALUE - 1, Long.MAX_VALUE) == 99`.
4. `AppUpdater.sanitizeProjection`: NBSP·전각 공백·BOM·너비 0 문자만으로 된 열 이름이 `trim()`을 통과하던 것 → `isBlankColumn`으로 버림(전부 비면 `[_display_name, _size]` 기본값).
5. `AppUpdater.summarizeBody`: 짝 없는 서로게이트를 먼저 제거. 인라인 `**`·백틱은 벗기되 역/노선 이름의 `_`·`-`는 보존하는 것을 테스트로 고정.
6. `Views.styledButton`: 태블릿 세로 카드·팝업 버튼이 카드 폭 전체(MATCH_PARENT)로 늘던 것 → `UiScale.verticalButtonWidthSpec(wide)`로 넓은 화면(≥600dp)은 `WRAP_CONTENT` 알약, 폰은 전체 폭 유지. 가로 줄의 `weight 1` 분배는 그대로.
7. 팝업이 열린 채 시스템 글꼴 크기·밀도를 바꾸면 팝업 글자(px)만 옛 크기로 남던 것 → `lastFontScale`·`lastDensity`·`dialogTextSizes`와 `refitActiveDialogText()`로 열려 있는 다이얼로그 글자를 1.25배 상한으로 다시 계산하고 창을 다시 잼(`configChanges=fontScale|density`라 재생성 없음). `attachBaseContext` 전역 클램프는 override가 초기 fontScale을 고정해 살아 있는 변경을 막으므로 의도적으로 넣지 않음.
8. 카운트다운 시계 32sp가 시스템 글꼴 2.0배에서 64sp가 되던 것 → `Views.cappedText(…, CLOCK_SP, BUTTON_MAX_FONT_SCALE)`로 1.2배(38.4sp) 상한.
9. `GlassDock.onScrollChange`: `getSystemService(AccessibilityManager.class)` 반환값 확인 없이 호출하던 것 → `touchExplorationEnabled(Context)`로 null-safe(예외도 false).

### 다시 확인한 경계 (결함 없음 — 새 테스트)
- `BackupCodec`: 비배열 `routes`/`rides`/`aliases` → `bad_section` · 같은 노선 id 두 개는 OVERWRITE에서 새 id 부여 · `exportedAt` 1e308 → `Long.MAX_VALUE` · `"-5"` → -5 · 잘린 이모지 이스케이프 정리.
- `BackupFiles`: BOM+NUL/공백만 → `empty`, BOM+내용 보존 · CESU-8 서로게이트 바이트 → `bad_encoding`.
- `TriggerServer`: 61개 이모지 라벨 → 60 코드 포인트 절단(쌍 유지).

### 테스트
- `sh tests/run-tests.sh`: **3616 체크** 통과 (v0.1.12 3550 + v0.1.13 `v0113Security`·`v0113Ui`·`v0113Release`: 제어 문자 6종·summarizeBody 4종·PEM 마스킹 8종·서로게이트 절단·percent 오버플로·projection 4종·BackupCodec/BackupFiles 8종·GlassDock/TriggerServer 소스 계약·verticalButtonWidthSpec·refitActiveDialogText·시계 상한·릴리스 위생·6개 언어 README 계약).
- 빌드 검증: `zipalign -c 4`, `apksigner verify`(v3-only 기존 키, `1388fdf8…38219`), `aapt dump badging`(versionCode 23, versionName 0.1.13, 권한 8개).
- APK: `NextStop-0.1.13.apk` (584,859 bytes) · SHA-256 `b1be568e259817e55228ba0fb1781370c7b08be379b57d7640422c12532e94f0`.

### 문서
- `README.md` + 5개 언어 README(`README.en.md` · `README.zh-CN.md` · `README.zh-TW.md` · `README.ja.md` · `README.th.md`), `docs/releases/v0.1.13.md`, `docs/SOURCES.md` §28, `docs/BENCHMARK.md` §24.

## v0.1.12 — 2026-12-27

`versionCode 22` · `versionName 0.1.12` · 같은 서명키(v3-only)와 같은 8개 권한. README 6개 언어(한국어 우선). (22번째 릴리스: 버튼·팝업 글자 크기 전수 감사(`UiScale`) — 팝업 제목 17sp·본문 14sp·버튼 14sp/40dp·여백 20dp, 버튼 50→40dp·필 44→36dp·칩 44→36dp, 시스템 글꼴 배율 1.25/1.2배 상한, 가로 액션 줄 420dp 상한(`CappedRow`), 업데이트 팝업 요약 화면별 한도(`popupSummaryLimit`), 접이식 머리줄 두 줄 줄바꿈, `summarizeBody` 표·구분선 정리, `UpdateProgress.format` 전체 초과 클램프)

### 신고와 원인
- 요청: "2시까지 계속 버그수정이랑 보안할점 찾아. **버튼이 너무 크거나 업데이트 팝업 내 글자가 너무커서 글씨기 안보인다**거나 등등".
- v0.1.11의 화면 크기를 360×640dp 폰 · 960×540dp · 800×480dp 가로 태블릿 × 글꼴 배율 1.0~2.0배 × 밀도 1.0~3.0으로 전수 계산한 결과: 팝업 제목 20sp · 본문 15sp · 버튼 15sp/50dp · 패딩 28dp(안쪽 폭 272dp)에 시스템 글꼴 배율을 그대로 곱해(2.0배 → 제목 40sp) 제목·버튼이 고정 영역을 먹고 본문이 몇 줄로 줄거나 잘렸습니다. 페이지 버튼 50dp · 필 버튼 44dp · 칩 44dp도 과대했고, 태블릿의 가로 액션 줄은 버튼 두 개가 카드 폭 전체(800dp+)로 늘어났습니다. 설정 접이식 머리줄은 360dp에서 긴 제목("화면 · 테마 · 글래스 · 아이콘")이 말줄임됐습니다(계산 297dp > 288dp).

### 화면 크기 모델 — `UiScale` (새 순수 Java 클래스)
- 타입 스케일: 페이지 제목 22 · 카드 제목 18 · 섹션 16 · 본문 14 · 캡션 12 · 라벨 11sp, 팝업 제목 **17** · 본문 **14** · 버튼 **14** · 오류 13 · 캡션 12sp, 버튼 14 · 보조 필 13 · 칩 13 · 배지 11sp, 시계 38 → **32sp**, 입력 15 → 14sp, 접이식 제목 15 → 14sp · 요약 12 → 11sp.
- 높이·간격: 버튼 **40dp**(50) · 보조 필 **36dp**(44) · 팝업 버튼 40dp · 칩 최소 **36dp**(44) · 입력칸 **44dp**(48) · 최소 폭 48dp · 간격 8dp · 좌우 패딩 16dp(필 12dp) · 팝업 여백 **20dp**(28/24) · 가로 액션 줄 최대 **420dp** · 접이식 머리줄 52dp.
- 순수 함수: `cappedScale` · `cappedPx` · `lineHeightDp` · `textWidthDp` · `buttonHeightDp` · `buttonRowDp` · `dialogChromeDp` · `dialogInnerWidthDp` · `scrollAreaDp` · `popupSummaryLimit` · `accordionTitleSlotDp` · `accordionTitleLines`.
- 글꼴 배율 상한: 팝업 글자 `DIALOG_MAX_FONT_SCALE = 1.25`, 버튼·칩·입력칸 `BUTTON_MAX_FONT_SCALE = 1.2`. `Views.cappedText`가 `COMPLEX_UNIT_PX`로 px를 직접 계산하고, `MainActivity.sizeDialogText`가 팝업 4개의 제목·본문·오류·캡션·버튼에 적용합니다.
- 실측: 360×640dp@1.0 → 고정 177dp · 예산 544dp · 스크롤 **367dp** · 요약 **320자** / 960×540dp@1.0 → 고정 129dp · 예산 459dp · 스크롤 **330dp** · 요약 480자 상한 / 800×480dp@1.0 → 스크롤 **279dp** · 요약 **408자** / 360×640dp@2.0배 글꼴 → 1.25배 상한 · 스크롤 **361dp** · 요약 **192자**.

### 버튼·팝업 전수 감사에서 고친 것
1. 팝업 제목 20 → 17sp, 본문 15 → 14sp, 버튼 15sp/50dp → 14sp/40dp, 캡션 12sp, 오류 13sp, 여백 28/24 → 20dp(360dp 안쪽 폭 272 → **288dp**). `NarrowLayout.dialogInnerWidthDp`·`dialogButtonTextBudgetDp`도 20dp/16dp 기준으로 갱신.
2. `Views.styledButton` 50 → 40dp · 14sp(1.2배 상한) · 좌우 16dp · 모서리 12dp(`applyButtonPalette`도 12dp) · 최소 폭 48dp · 세로 간격 8dp. `smallButton` 44 → 36dp · 패딩 12/6 · 최소 폭 48 · 모서리 12. `choiceChip` 14sp/44dp → 13sp/36dp · 패딩 14/8. `field` 15sp/48dp → 14sp/44dp · 패딩 12/10.
3. `Views.actions`가 넓은 화면(≥600dp)에서 `CappedRow`로 최대 420dp · 오른쪽 정렬 — 태블릿에서 늘어나던 버튼을 각 210dp 이하로 제한. 폰에서는 전체 폭 세로 쌓기 유지.
4. `Views.calloutAction` 40 → 36dp · `toggleRow` 52 → 48dp · `statusRow` 40 → 36dp · `checkRow` 46 → 44dp · `langChoiceCell` 46 → 40dp · `iconChoiceCell` 88 → 84dp · 섹션 오버라인 12 → 11sp.
5. 업데이트 팝업 요약: 고정 700자 → `UiScale.popupSummaryLimit(screenWidthDp, screenHeightDp, fontScale)`만큼만(폰 320자 · 1.25배 192자 · 태블릿 480자 상한). 진행 줄은 1.2배 상한(긴 미정 문구는 `singleLine` 없이 두 줄 줄바꿈).
6. 설정 6묶음 머리줄: 제목 14sp 두 줄 줄바꿈(`setSingleLine(false)` + `setMaxLines(2)`) · 요약 11sp · 최소 높이 52dp · 셰브론 20dp — 360dp에서 "화면 · 테마 · 글래스 · 아이콘"이 "…아…"로 잘리지 않고 두 줄로 보입니다. 960dp 태블릿에서는 6개 모두 한 줄.
7. 다이얼로그 제목 13종 · 버튼 14종 · 진행 줄 2종이 360dp(288dp)·태블릿 반폭(204dp) 예산 안에 들어가는지 테스트로 고정.

### 로직·보안 감사에서 고친 것
1. `AppUpdater.summarizeBody`: 마크다운 표 구분선(`|---|---|`)·가로줄(`---`, `***`)이 업데이트 팝업 본문에 그대로 보이던 것을 건너뛰고(`isMarkdownRule`), 표 한 줄 `| a | b |`을 `a · b`로 접습니다(`tableRow`).
2. `UpdateProgress.format`: 받은 양이 전체를 넘으면 `100% · 2.2 / 2.1 MB`처럼 전체보다 큰 값을 보이던 것을 전체로 잘라 표시합니다.
3. 재확인(결함 없음): `TriggerServer`(Host/Origin 403 · 요청 밀수 400 · 16 슬롯 503 · 5초 전체 기한 · 150ms/64KB 드레인 · 상수 시간 토큰 비교 · 라벨 C0/C1/U+2028 제거), `AppUpdater`(`.part` 크기·SHA-256·`isIntactApk` 뒤 원자적 rename · 302 추적 · `NOFOLLOW_LINKS` · JSON 깊이 64), `UpdateProvider`(`O_NOFOLLOW`+`S_ISREG` · `exported=false`), `BackupCodec.validateForApply`(제로 부분 반영), `BackupFiles`(4MB · 엄격 UTF-8 · 0바이트 64회 차단), `DiagnosticLog.redactSensitive`(URL · Bearer · 32-hex · 경로 · 셸 가림), `SecretMask`(토큰 앞뒤 4자 · `token=` 값 가림), `DockMotion` · `SettingsGroups` · `QuickFilter` · `SafePrefs` · `SingleFlight` · `UpdatePopup`.

### 테스트
- `sh tests/run-tests.sh`: **3550 체크** 통과 (v0.1.11 3403 + v0.1.12 `v0112Ui`·`v0112Audit`: `UiScale` 상수·글꼴 배율 상한·px 변환·줄 높이·글자 폭·버튼/행 높이·다이얼로그 고정 영역·안쪽 폭·스크롤 영역, 6화면 × 4글꼴배율 × 4밀도 매트릭스, 요약 한도 단조성·상한·하한, 다이얼로그 제목 13종·버튼 14종·진행 줄 2종 폭 예산, 접이식 6묶음 줄 수, `Views`/`MainActivity` 소스 계약, `summarizeBody` 표·구분선, `UpdateProgress.format` 클램프, 6개 언어 README·CHANGELOG·릴리스 노트 계약).
- 빌드 검증: `zipalign -c 4`, `apksigner verify`(v3-only 기존 키, `1388fdf8…38219`), `aapt dump badging`(versionCode 22, versionName 0.1.12, 권한 8개).
- APK: `NextStop-0.1.12.apk` (584,859 bytes) · SHA-256 `bc66902702cf16eb059d2a70e7217c72a325407276297d2a525dcbb59ab7d2b6`.

### 문서
- `README.md` + 5개 언어 README(`README.en.md` · `README.zh-CN.md` · `README.zh-TW.md` · `README.ja.md` · `README.th.md`), `docs/releases/v0.1.12.md`, `docs/SOURCES.md` §27, `docs/BENCHMARK.md` §23.

## v0.1.11 — 2026-12-27

`versionCode 21` · `versionName 0.1.11` · 같은 서명키(v3-only)와 같은 8개 권한. README 6개 언어(한국어 우선). (21번째 릴리스: 설정 6묶음 접이식 개편(`SettingsGroups`) · 하단 독 자동 숨김·애니메이션 속도(`DockMotion`) · 토큰 가림(`SecretMask`) · 진단 로그(`DiagnosticLog`) · 업데이트 진행률·`.part` 검증(`UpdateProgress`·`downloadVerified`) · 엄격한 백업 검증(`validateForApply`) · 전수 감사)

### 설정 개편 — 세로로 길던 '연동 · 설정' 탭을 6개 접이식 묶음으로
- 요청: "설정 너무 밑으로 내려서 확인해야 하는데 좀 보기 편하게 전부 다 개편할 수 있나 모든 어플 다 설정이 너무 세로로 길어" · "다른 어플들도 제발 부탁이야 버그 같은 거나 추가할 점 있으면 꼼꼼하게 분석해서 알려줘".
- `SettingsGroups`(순수 Java): `단축어 트리거 · 주소/토큰` · `하차 알림 동작` · `GPS 직접 감지` · `화면 · 테마 · 글래스 · 아이콘` · `하단 독 표시 · 애니메이션` · `업데이트 · 앱 정보 · 진단` 6개 묶음. 처음엔 모두 접힘(`""`), 한 번에 하나만 펼침(`toggle`), 회전·재생성·테마 전환에도 `expandedSettingsGroup`을 Bundle로 보존.
- 묶음 머리줄(56dp): 왼쪽 제목 15sp, 오른쪽 실제 값 한 줄 요약(예: `실행 중 · 8765`, `소리 + 진동 · 1정거장 전`, `다크 · 카드 40%`, `자동 숨김 켬 · 1.0×`, `v0.1.11 · 최신`), 펼침 시 180° 회전 셰브론, TalkBack `a11y_expanded`/`a11y_collapsed` 설명. 배경은 기존 순수 단색(라이트 #F5F6F8 / 다크 #0E1014) 그대로, 그라데이션·오브 없음.
- 펼친 묶음의 내용은 기존 `buildServerCard`·`buildAddressCard`·`buildShortcutGuideCard`·`buildAlertCard`·`buildTestCard`·`buildGpsCard`·`buildThemeCard`·`buildGlassCard`·`buildIconCard`·`buildUpdateCard`·`buildAppInfoCard`를 그대로 불러 **기능 손실 0**.

### 맞춤 편의·보안
- **하단 독 자동 숨김 ON/OFF + 애니메이션 속도 (`DockMotion`)**: NextStop의 플로팅 하단 독(GlassDock)에 그동안 없던 설정. 공유 `ui` 저장소(`dock_autohide`·`dock_speed`), 자동 숨김 기본 ON, 속도 0.5×~2.0×(10% 단계 슬라이더). 기준 170/215/200ms를 속도에 맞춰 늘이거나 줄이고(`hideDurationMs`·`showDurationMs`·`indicatorDurationMs`), 숨김 판정을 순수 함수 `shouldHide`로 옮겨 자동 숨김 OFF·TalkBack 터치 탐색 ON·페이지 상단·바닥 경계를 단위 테스트로 고정. 탭 선택 표시 이동(`LiquidGlassDrawable.setIndicator` 4-인자 오버로드)도 같은 속도를 따른다.
- **토큰/비밀 가림 (`SecretMask`)**: 단축어 웹훅 토큰(32자리)은 화면에 앞뒤 4자만 남기고 가운데를 ●로 채워 기본 표시하고, `[토큰 보기]`/`[토큰 숨기기]`로만 펼칩니다(펼침 상태는 Bundle 보존, 새 실행 시 다시 가림). 트리거 URL 목록도 `token=` 값만 가운데를 가리며(`maskUrl`) `label`·`pre`·호스트는 그대로 보여 어느 주소인지 알아볼 수 있습니다. `[토큰 복사]`·`[URL 복사]`는 가려져 있어도 전체 값을 클립보드에 넣습니다(안전 복사). 공공데이터포털 API 키는 이미 `AlightSettings.maskKey`(끝 4자리)와 비밀번호 입력으로 가려 두었습니다.
- **진단 로그 내보내기 (`DiagnosticLog`)**: 앱 정보 카드의 `[진단 로그 내보내기]` — 앱 버전·versionCode·Android SDK·기기 모델·테마·선언/허용 권한 수·노선/즐겨찾기/최근/별칭 수·백업 여부·트리거 서버 상태와 포트·토큰 형식·알림 방식·미리 알림·마지막 하차 상태·탑승 상태·하단 독 설정·업데이트 상태를 한 장으로 보여 주고 `[복사]`로 클립보드에 넣습니다. `redactSensitive`가 모든 URL, URL user-info, Bearer/Basic 값, 흔한 API 토큰 접두어, 32자리 16진 웹훅 토큰, `token=…`·`X-NextStop-Token: …`·`Authorization: …` 같은 비밀 키=값, 셸 명령(`adb shell`·`su -c`·`| su`), 사용자 홈·앱 데이터 경로(`/data`·`/storage`·`~/`·Windows `Users` 경로)를 가립니다. 값은 한 줄로 접고(제어 문자·U+0085/2028/2029 → 공백) 80자로 자릅니다.
- **업데이트 진행률 + 안전한 `.part` 검증 + `다시 시도` (`UpdateProgress`, `AppUpdater.downloadVerified`)**: 그동안 APK를 메모리로 통째로 받아 검증 뒤 `.part`에 썼는데, 이제 HTTP 스트림을 곧바로 `<name>.apk.part`에 받으며 `내려받는 중 42% · 0.9 / 2.1 MB`를 200ms마다 표시합니다. Content-Length가 없고 릴리스 자산 크기도 모르면 퍼센트를 지어내지 않고 미정(흐르는) 막대와 `0.9 MB 수신 · 전체 크기 확인 중`을 보여 줍니다. `.part`에서 Content-Length·자산 크기 일치 → SHA-256 일치 → `isIntactApk`(ZIP + AndroidManifest.xml + classes.dex) 세 검사를 **모두** 통과한 뒤에만 한 번의 rename으로 기존 APK를 바꾸며, 실패하면 `.part`만 지우고 기존 대기 APK는 그대로 둡니다. 실패 안내 아래 `[다시 시도]` 버튼이 마지막 동작(확인/설치·내려받기)을 다시 실행합니다. 302 리다이렉트·심볼릭 링크 디렉터리·안전하지 않은 파일명·잘린 응답도 거절합니다.
- **엄격한 백업 검증 (`BackupCodec`)**: `Result.field`에 실패한 정확한 항목 경로(`app`, `schema`, `routes`, `exportedAt`, `routes[2].estMinutes`, `rides[1].lineId`, `aliases[0].alias` …)를 남기고 거절 메시지에 함께 적습니다. 명시적 타입 검사(`bad_type`) — 텍스트 항목은 문자열만, 숫자 항목은 숫자/숫자 문자열만, `keyStops`는 배열과 문자열 원소만, `pinned`는 true/false 문자열·숫자·불리언만 — 을 추가하되 기존의 관대한 규칙(숫자 문자열·전각/Arabic 숫자 문자열 폴백·`estMinutes` 600 클램프·`alertBefore` 9 클램프·잘못된 항목 건너뜀)은 호환을 위해 유지합니다. `validateForApply(Parsed)`가 `apply()`가 저장소를 건드리기 전에 노선(빈/같은 정류장·1~600분·0~9·문자열 상한) · 구간(`Ride.valid`) · 별칭을 다시 검증해 하나라도 어긋나면 첫 실패 항목과 사유를 돌려주고 **아무것도 반영하지 않습니다**(제로 부분 반영). `BackupFiles`의 4MB/엄격 UTF-8/NOFOLLOW 규칙은 그대로입니다.

### 전수 감사(버튼·토글·설정 truth-table)에서 고친 것 — 전부 회귀 테스트
1. **업데이트 중 테마 버튼이 아무 표시 없이 무시되던 것** — `onThemeModeChoice`·상단 막대 가드는 그대로 두되, 테마 카드에 "업데이트 진행 중 · 업데이트 확인·내려받기가 끝난 뒤 테마를 바꿀 수 있습니다" 경고 콜아웃을 띄우고 상단 막대 해/달 버튼을 흐리게(alpha 0.45) 표시합니다.
2. **토큰 새로 만들기가 한 번 누르면 바로 토큰을 바꿔 모든 iPhone 단축어 URL을 401로 만들던 것** — 확인 창(`토큰을 새로 만들까요?`)을 거칩니다.
3. **N분 전 선택 칸이 저장된 원시 값을 정규화 값(1~30)과 비교해, 저장값이 범위 밖이면 마커가 안 켜지던 것** — 모드가 분이면 항상 선택으로 칠합니다.
4. **영상·미디어 일시정지 토글만 `render()`를 부르지 않아 묶음 요약·카드가 갱신되지 않던 것** — 다른 토글과 같게 `render()` 호출.
5. **서버가 켜진 채 같은 포트를 다시 저장하면 괜히 서버를 재시작하던 것** — 같은 포트면 "이미 포트 N로 실행 중입니다"만 안내하고 재시작하지 않습니다.
6. **빠른 시작 범위(★ 즐겨찾기/최근)에 구간이 없어지면(마지막 고정 해제·최근 지우기) 범위 칩이 숨은 채 빈 목록만 남던 것** — `QuickFilter.reconcileScope`가 전체로 되돌립니다.
7. **내 노선 [삭제]가 확인 없이 한 번에 지워지던 것** — "노선을 삭제할까요?" 확인 창을 거칩니다.
8. (이전 유지 확인) 다이얼로그 4개·`presentDialog`·`dialog.show()`·`recreate()` 2곳·권한 8개·`restartServer` 2곳·`styleGlassSlider` 1곳 등 v0.1.x 계약이 그대로인지 테스트로 고정.

### 예정/아이디어 (다음 버전 후보)
- 실제 OPD2515·iPhone 실기기에서 접이식 설정 렌더링, 토큰 가림/보기, 하단 독 자동 숨김·속도 체감 검증.
- 공공데이터포털 실시간 버스 도착 조회(키 보관 훅만 있는 상태), GPS 목적지 좌표 기반 자동 하차 알림, 진단 로그 파일(SAF) 내보내기.

### 테스트
- `sh tests/run-tests.sh`: **3403 체크** 통과 (v0.1.10 3228 + v0.1.11 175: SettingsGroups 6묶음·토글·요약, DockMotion 파싱/클램프/지속시간/shouldHide, SecretMask 토큰·URL, UpdateProgress, DiagnosticLog 적색 처리·한 줄 접기·80자 상한, BackupCodec bad_type/field/validateForApply 제로 부분 반영, AppUpdater `downloadVerified` 로컬 HTTP 스텁(정상·chunked·자산 크기 폴백·SHA 불일치·크기 불일치·비APK·잘림·302·안전장치), MainActivity 소스 계약, 6개 언어 README·CHANGELOG·릴리스 노트 계약).
- 빌드 검증: `zipalign -c 4`, `apksigner verify`(v3-only 기존 키, `1388fdf8…38219`), `aapt dump badging`(versionCode 21, versionName 0.1.11, 권한 8개).
- APK: `NextStop-0.1.11.apk` (580,763 bytes) · SHA-256 `560e76cc164c1723db139f1f12fff8f94644b196366ffcd83c3e37e81bfcdeea`.

### 문서
- `README.md` + 5개 언어 README(`README.en.md` · `README.zh-CN.md` · `README.zh-TW.md` · `README.ja.md` · `README.th.md`), `docs/releases/v0.1.11.md`, `docs/SOURCES.md` §26, `docs/BENCHMARK.md` §22.

## v0.1.10 — 2026-12-27

`versionCode 20` · `versionName 0.1.10` · 같은 서명키(v3-only)와 같은 8개 권한. README 6개 언어(한국어 우선). (20번째 릴리스: 가로 태블릿 업데이트 팝업 글자 안 보임 수정 — 다이얼로그 스크롤 높이 직접 계산(`CappedScrollView`·`DialogFit.scrollMaxHeightPx`) · 불투명 다이얼로그 글자색(`dialogTextColor`) · 회전 재측정)

### 버그 수정 — 가로모드(태블릿)에서 업데이트 팝업 본문 글자가 사라지던 문제
- 신고: "업데이트하려고 팝업띄웠는데 팝업에 글자가 안보이네..? 한번 확인해볼래 테블릿 가로모드에서 안나왔어 글자가".
- **원인**: v0.1.9의 `MainActivity.DialogBox.onMeasure`가 스크롤 본문에 `LinearLayout.LayoutParams(-1, 0, 1f)`(height 0 · weight 1)을 주고, 측정 중에 `lp.weight = 0f; lp.height = WRAP_CONTENT` → `lp.height = 0; lp.weight = 1f`로 LayoutParams를 바꿨다 되돌렸습니다. 이 변형은 `LinearLayout.measureVertical`의 weight 분배와 겹쳐 남는 높이가 작은 창(가로 태블릿)에서 스크롤 본문을 0px로 접어, 제목·버튼만 남고 릴리스 노트 본문 글자가 통째로 사라질 수 있었습니다.
- **수정**:
  - `MainActivity.CappedScrollView`(새 `ScrollView` 하위 클래스) — `LayoutParams(MATCH_PARENT, WRAP_CONTENT)`, **weight 0** 고정, 측정 중 LayoutParams 불변. `setMaxHeight(px)`를 받아 `onMeasure`에서 `AT_MOST(min(부모 높이, maxHeightPx))`로 잽니다.
  - `DialogBox.onMeasure`는 (1) 고정 영역(패딩 + 제목 + 오류 줄 + 버튼 줄, 마진 포함)을 높이 `UNSPECIFIED`로 **자연 높이**만큼 먼저 재고 (2) `budget = DialogFit.measureCapPx(dialogAvailableHeightPx(), windowSize)` (3) `scrollMaxHeight = DialogFit.scrollMaxHeightPx(budget, chromeHeight, dp(DialogFit.MIN_SCROLL_DP))` — 예산 − 고정 영역, 남는 높이가 0 이하이면 72dp 바닥값(0px 불가) (4) `scroll.setMaxHeight(scrollMaxHeight)` (5) `super.onMeasure(widthMeasureSpec, AT_MOST(budget))` **한 번**.
  - `dialogScrollBody`는 `CappedScrollView`를 weight 0 · `WRAP_CONTENT`로 붙이고 `box.setScrollBody(sv)`로 등록합니다(v0.1.9의 `height=0, weight=1` 제거).
  - `DialogFit` 순수 Java 규칙 추가: `MIN_SCROLL_DP = 72`, `chromeHeightPx(paddingTopBottomPx, fixedChildrenPx)`, `scrollMaxHeightPx(budgetPx, chromeHeightPx, minScrollPx)`.
- **글자색 항상 불투명**: `trackDialogText`가 `dialogTextColor(colorRes) = ink(colorRes) | 0xFF000000`으로 칠합니다. 다이얼로그 표면(`GlassOpacity.DIALOG_PERCENT = 0`, `fillAlpha(STYLE_DIALOG) = 255`)은 불투명 단색이고, 밝은 표면(`#FFFFFF`/`#EEF2F7`)·어두운 표면(`#101010`/`#1E2024`)에서 `op_text`·`op_text_secondary`·`op_text_muted`·`op_danger` 모두 WCAG AA ≥ 4.5:1(최소 5.19 / 5.10).
- **회전 재측정**: `resizeActiveDialog`가 새 `screenWidthDp` 기준 폭으로 `setLayout(width, WRAP_CONTENT)`한 뒤 데코 뷰에 `requestLayout()`을 걸어 `DialogBox.onMeasure`가 새 폭·새 예산으로 스크롤 최대 높이를 다시 계산합니다.
- **버전 인식**: `AppUpdater.VERSION = "0.1.10"`, `isNewer("0.1.9", "0.1.10") = true`, `compareVersions("0.1.10", "0.1.9") > 0`, 로컬 HTTP 스텁 `fetchLatestFromUrls`가 0.1.10 릴리스(자산 `NextStop-0.1.10.apk` · `NextStop-0.1.10.apk.sha256`)를 최신으로 판단.

### 테스트
- `sh tests/run-tests.sh`: **3228 체크** 통과 (v0.1.9 3154 + v0.1.10 74: `DialogFit` 고정 영역/예산/스크롤 최대 높이 경계, 가로 화면 매트릭스 7종(1280×800 @2.0/@1.5/@1.0 · 600dp · 480dp · 360dp @2.0/@1.0), `MainActivity` 소스 계약(단일 패스·LayoutParams 변형 없음·`CappedScrollView`·4개 다이얼로그·`resizeActiveDialog`), 대비·불투명 글자색, `AppUpdater` 0.1.10 인식).
- 빌드 검증: `zipalign -c 4`, `apksigner verify`(v3-only 기존 키, `1388fdf8…38219`), `aapt dump badging`(versionCode 20, versionName 0.1.10, 권한 8개). `classes.dex`에 `CappedScrollView`·`scrollMaxHeightPx`·`dialogTextColor`·`NextStop/0.1.10` 포함 확인.
- APK: `NextStop-0.1.10.apk` (564,379 bytes) · SHA-256 `88dcc073db9eac9ff8cd4a261be08942785a21a2aa4ca8e0a12b3512fc848e1e`.

### 문서
- `README.md` + 5개 언어 README(`README.en.md` · `README.zh-CN.md` · `README.zh-TW.md` · `README.ja.md` · `README.th.md`), `docs/releases/v0.1.10.md`, `docs/SOURCES.md` §25, `docs/BENCHMARK.md` §21.

## v0.1.9 — 2026-12-26

`versionCode 19` · `versionName 0.1.9` · 같은 서명키(v3-only)와 같은 8개 권한. README 6개 언어(한국어 우선). (19번째 릴리스: 실사용 화면·오류 전수 감사 — edge-to-edge IME 인셋(`DialogFit.frameBottomPadding`) · 다이얼로그 85% 높이 상한(`DialogFit`·`DialogBox`) · N분 전 범위 검증(`parsePreMinutes`) · 지난 미리 알림 정리(`NOTI_PRE_ID`) · 단축어 안내 문구)

### 실사용 화면 감사에서 재현·수정한 버그 (전부 회귀 테스트)
1. **edge-to-edge에서 키보드(IME) 인셋을 무시해 검색·입력칸이 키보드에 가리던 것** — Android 11+에서 `setDecorFitsSystemWindows(false)`로 그리는데 인셋 리스너가 시스템 바·컷아웃만 받고 `WindowInsets.Type.ime()`를 무시했습니다. 이제 `DialogFit.frameBottomPadding(내비바, IME)`만큼 프레임 아래를 비우고, `DialogFit.imeVisible`이면 화면 맨 아래의 하단 독을 숨깁니다. `MainActivity`에 `android:windowSoftInputMode="adjustResize"` 추가(API 28~29 포함).
2. **다이얼로그 4개 중 3개(별칭·백업 복원·정보)가 높이 상한·스크롤 없이 `WRAP_CONTENT` 상자라 버튼이 화면 밖으로 밀릴 수 있던 것, 노선 다이얼로그는 전체 화면의 86%(시스템 바 미고려) 높이를 쓰던 것** — `DialogFit`(순수 Java: 85% 상한 `maxBoxHeightPx`·창 높이와의 최소 `measureCapPx`·창 폭 `windowWidthDp = min(520, 화면−32)`)와 `MainActivity.DialogBox`(AT_MOST 상한 측정, 내용이 짧으면 자연 높이로 재측정)로 통일. 모든 다이얼로그는 제목 + 스크롤 본문(weight 1) + 하단 고정 버튼 구조가 되고, 창에 `SOFT_INPUT_ADJUST_RESIZE | SOFT_INPUT_STATE_HIDDEN`을 설정합니다.
3. **회전·멀티윈도우 크기 변경 뒤 열려 있던 다이얼로그가 예전 화면 폭 그대로 남던 것** — `onConfigurationChanged`에서 `resizeActiveDialog()`로 새 `screenWidthDp` 기준 창 폭을 다시 계산합니다(가로 520dp 창이 세로 360dp에서 화면 밖으로 나가던 것).
4. **N분 전 [분 저장]이 0→1분, 31+→30분으로 조용히 바꾸고 빈 칸은 이전 값을 다시 저장하면서 성공 토스트를 띄우던 것** — `AlightSettings.parsePreMinutes`(ASCII 1~30만, 그 외 null)로 바꿔 0·31 이상·빈 칸·음수·소수·전각/아랍어 숫자·17~18자리 모두 `미리 알림은 1~30분 사이의 숫자로 입력하세요`로 거절하고 저장하지 않습니다.
5. **노선 수정에서 예상 소요 시간을 비우면 20분으로 바뀌던 것** — `int m = existing == null ? 20 : existing.estMinutes;`로 수정은 저장된 예상 시간을 유지합니다.
6. **노선 수정이 대표 노선의 `alertBefore`(정류장 전 미리 알림)를 0으로 초기화하던 것** — `existing == null ? 0 : existing.alertBefore`로 유지합니다.
7. **도착 알림 뒤에도 "미리 알림 · 곧 하차합니다" 알림이 알림창에 남던 것** — 도착 알림 게시 전 `nm.cancel(NOTI_PRE_ID)`(4303 상수화). [알림 취소]·새 출발 때도 `AlightRunner.clearNotifications`로 미리 알림·하차 알림을 함께 지웁니다.
8. **iPhone 단축어 5단계 안내가 실제 한국어 UI 이름과 달랐던 것** — 탭 `자동화`(예전 `오토메이션`), `도착` 트리거(예전 `특정 장소 → 도착 시`), `URL의 내용 가져오기`, `실행 전에 묻기` → `묻지 않음` → 완료. `CopyNote.guideSummary` 문구도 함께 맞춤.
9. **구간 별칭 다이얼로그의 [별칭 지우기]가 별칭이 없을 때도 보이던 것** — 별칭이 있을 때만 표시. **업데이트 카드 버튼**은 내려받는 중에도 `확인 중…`으로 바뀌던 것을 지금 단계 문구로 표시.

### 함께 점검해 결함 없음
- 출발→카운트다운→미리 알림→도착(진동/무음 채널/미디어 일시정지) 흐름(`RideCountdown`·`NextStopService`·`AlightRunner`), ETA·±1/±2분 보정, `AppUpdater`/`UpdateCenter` 확인·다운로드·설치·콜백 인계, `BackupFiles`/`BackupCodec` SAF 경로, 다크/라이트 대비. Windows CMD/PowerShell curl 안내는 앱·문서에 없음(해당 없음).

### 테스트
- `sh tests/run-tests.sh`: **3154 체크** 통과 (v0.1.8 3071 + v0.1.9 감사·개선).
- 빌드 검증: `zipalign -c 4`, `apksigner verify`(v3-only 기존 키, `1388fdf8…38219`), `aapt dump badging`(versionCode 19, versionName 0.1.9, 권한 8개).
- APK: `NextStop-0.1.9.apk` (564,379 bytes) · SHA-256 `91e982ae7a79eb59e7851845bbfffc285eb09932e5d3de673fff0749e1d749e3`.

### 문서
- `README.md` + 5개 언어 README(`README.en.md` · `README.zh-CN.md` · `README.zh-TW.md` · `README.ja.md` · `README.th.md`), `docs/releases/v0.1.9.md`, `docs/SOURCES.md` §24, `docs/BENCHMARK.md` §20.

## v0.1.8 — 2026-12-26

`versionCode 18` · `versionName 0.1.8` · 같은 서명키(v3-only)와 같은 8개 권한. README 6개 언어(한국어 우선). (18번째 릴리스: SHA-256 내용 지문 기반 백업 변경 감지(`backupSignature`) · HTML5 숫자 문자 참조 디코드(`decodeNumericRefs`) · 다이얼로그 지역 칩 TalkBack(`styleDialogChip`) · 17~18자리 입력 안내)

### 새 기능 — SHA-256 내용 지문 기반 백업 변경 감지 (`BackupCodec.backupSignature`, `BackupStamp` 지문 필드)
- `BackupCodec.backupSignature(routes, rides, aliases)` · `backupSignature(routeStore(), rideBook())`: 내보낸 백업 내용의 SHA-256 지문(64자리 소문자 16진수). 정규 형식은 `SIGNATURE_DOMAIN`(`nextstop.backup.v1\n`) + `exportJson(..., exportedAt=0)`이라 언제 백업해도 같은 내용이면 같은 지문이고, 노선의 메모·요금·경유지·번호, 즐겨찾기 고정 상태·마지막 탑승 시각, 별칭 글자 중 하나라도 바뀌면 지문이 달라집니다.
- `BackupStamp` 저장 형식이 6필드 `at|routes|pinned|recent|aliases|signature`로 확장됩니다. 카드 한 줄은 이제 **개수가 같아도 내용이 바뀌면** ` · 이후 변경됨 — 다시 백업하세요`로 바뀝니다(예: 노선 3개·즐겨찾기 1개 그대로인데 노선 메모만 수정 → 예전엔 `지금과 같음`, 이제 `이후 변경됨`).
- 지문이 없는 v0.1.5~v0.1.7의 5필드 스탬프는 예전처럼 개수 규칙으로 비교합니다(그때 백업 내용은 기록되지 않았으므로 바뀌었다고 단정하지 않음). 손상된 지문(길이·16진수 아님, 전각·C1 등)이 든 6필드 값은 깨진 스탬프로 보고 `마지막 JSON 백업: 아직 없음`을 보여 줍니다. `BackupStamp.normalizeSignature`/`isWellFormedSignature`/`Stamp.hasSignature()` 공개.
- 내보내기 → 붙여넣기/파일 → 덮어쓰기 복원 왕복이 같은 지문을 유지합니다(내보낸 JSON과 같은 항목·순서를 해시).

### 감사에서 재현·수정한 버그 (전부 회귀 테스트)
1. **`AppUpdater.parseReleaseMetaTag` — HTML5 숫자 문자 참조 미디코드 (`decodeNumericRefs`)** — 속성 값을 원문 그대로 읽어 `href="/releases&#47;tag&#47;v0.1.8"`·`rel="canon&#105;cal"`·`property="og:u&#114;l"` 같은 HTML5-유효 링크를 canonical/og:url로 보지 못했습니다(앞의 `<a>` 링크 v9.9.9 반환). 이제 HTML5처럼 숫자 문자 참조(10진수 `&#47;`·16진수 `&#x2F;`, 끝 `;` 선택·속성 값에서 `;` 없이 뒤에 `=`/영숫자면 리터럴)를 디코드합니다. `&#0;`·서로게이트(`&#xD800;`)·`&#x110000;` 이상은 `U+FFFD`, C1 `0x80–0x9F`는 windows-1252 표(`&#128;`→€, `&#x99;`→™, 표에 없는 0x81·0x8D·0x8F·0x90·0x9D는 그대로). 이름 있는 참조(`&amp;` 등)는 디코드하지 않으며 단일 패스(`&#38;#47;` → `&#47;`, 다시 치환 없음), 숫자 열은 `0x110000`에서 포화.
2. **`MainActivity.styleDialogChip` — 노선 다이얼로그 지역 칩의 TalkBack 선택 상태 stale** — 지역 칩을 눌러 선택을 바꾸면 `styleDialogChip`이 색만 다시 칠하고 `setSelected`·`contentDescription`을 갱신하지 않아 TalkBack이 처음 선택한 지역을 계속 `(선택됨)`으로 읽었습니다 → 이제 선택 상태와 `a11y_chip_selected` 설명도 함께 갱신.
3. **`BackupFiles.suggestedName` — 17~18자리 비정상 epoch** — `MAX_AT_MS` 상한이 없어 `99999999999999999` 같은 epoch에서 8자리 연도 파일명이 나왔습니다 → `BackupStamp.MAX_AT_MS`(UTC+14에서도 9999-12-31 23:59)로 제한해 파일명이 항상 `YYYYMMDD-HHmm`(길이 34)입니다.
4. **`MainActivity` 예상 소요 시간·N분 전 입력칸 — 비정상 숫자를 조용히 버리던 것** — 17~18자리·범위 밖(600 초과 등) 입력이 `parseAsciiInt` null→기본 20분으로 조용히 저장되거나 이전 값이 그대로 남았습니다 → 예상 소요 시간은 `예상 소요 시간은 1~600 사이의 숫자로 입력하세요.`, N분 전은 `미리 알림은 1~30분 사이의 숫자로 입력하세요`로 안내하고 저장하지 않습니다(빈 칸은 기존처럼 기본·이전 값 유지).

### 함께 확인한 경계 (회귀 테스트 추가)
- `backupSignature`: 64자리 소문자 16진수, `exportedAt` 무관, 빈/null 목록 동일 지문, 같은 개수의 메모·노선 교체·즐겨찾기 스왑·`lastAt`·별칭 변경 시 지문 달라짐, 내보내기→파싱→덮어쓰기 복원 왕복 후 같은 지문, 저장소 오버로드/목록 오버로드 일치.
- `BackupStamp`: 6필드 인코드/디코드 왕복, 대문자 지문 소문자 정규화, 잘못된 지문 6종 거부, 17~18자리 atMs·건수 오버플로·전각·C1·필드 수 거부 유지, 지문 있음·개수 같음·내용 다름 → `이후 변경됨`, 지문 없는 5필드 스탬프 → 개수 규칙 폴백, 현재 지문 누락 시 changed, `Stamp` 생성자 정규화, 360dp 줄바꿈 폭 예산, `MainActivity` 기록·비교 호출(두 성공 경로 모두 `recordBackupStamp(now);`).
- `decodeNumericRefs` 단위 31종(10진·16진·미종료·`=`/영숫자 리터럴 규칙·`&#0;`·서로게이트·`0x110000` 초과·200자리 포화·`0x10FFFF` 최댓값·C1 windows-1252 6종·미매핑 C1·숫자 없음·전각·단일 패스·이름 참조·경로 내 참조·null/빈 값), HTML 14종 × 청크 1·2·3·7·4096.
- 재확인: `isAsciiAlpha`·`asciiEqualsIgnoreCase`·`relHasCanonical`·`attrStep`·`UpdateProvider` `O_NOFOLLOW`·`BackupFiles` `NOFOLLOW_LINKS`, `TriggerServer` 17~18자리 `pre`/`preMin`·17~18자리 `Content-Length` → 413·16 슬롯 포화 17번째 연결 503 `too_many_connections`·슬롯 해제 후 `/ping` 200·드레인 150ms/64KB·요청 기한 5초, `RideCountdown` 17자리 `totalMs`(양수 유지·`remainingMinutesCeil` 포화·도착)·`preValue` `Integer.MAX_VALUE` 오버플로 없음, `AlertMode` 배지·한 줄·미리보기 8조합 360dp 폭 예산(헤더 줄 `ALERT ACTIONS`+`진동만 · 권한 없음` ≤ 288dp), `choiceChip` TalkBack·`a11y_chip_selected`·`badgeWarning`.
- 상태: 순수 단색 배경·불투명 다이얼로그·5종 아이콘·권한 8개 변경 없음.

### 테스트
- `sh tests/run-tests.sh`: **3071 체크** 통과 (v0.1.7 2986 + v0.1.8 감사·개선 85).
- 빌드 검증: `zipalign -c 4`, `apksigner verify`(v3-only 기존 키, `1388fdf8…38219`), `aapt dump badging`(versionCode 18, versionName 0.1.8, 권한 8개).
- APK: `NextStop-0.1.8.apk` (564,379 bytes) · SHA-256 `46afc6d0df823c43a4e1e262b2f5d33debdedcd6da0e42ee669b3d4f657ea106`.

### 문서
- `README.md` + 5개 언어 README(`README.en.md` · `README.zh-CN.md` · `README.zh-TW.md` · `README.ja.md` · `README.th.md`), `docs/releases/v0.1.8.md`, `docs/SOURCES.md` §23, `docs/BENCHMARK.md` §19.

## v0.1.7 — 2026-12-26

`versionCode 17` · `versionName 0.1.7` · 같은 서명키(v3-only)와 같은 8개 권한. README 6개 언어(한국어 우선). (17번째 릴리스: 하차 알림 상태 배지 + 선택 칩 접근성 · HTML5 태그 열기(`isAsciiAlpha`) · HTML5 태그 이름 전체 범위 · ASCII 전용 대소문자 비교(`asciiEqualsIgnoreCase`))

### 새 기능 — 하차 알림 상태 배지 + 선택 칩 접근성 (`AlertMode.badgeWarning`, `MainActivity.alertModeBadge`, `Lang` `a11y_chip_selected`)
- `ALERT ACTIONS · 하차 알림 동작` 카드와 `TEST · 하차 알림 테스트` 카드 머리에 지금 알림 방식 배지를 붙입니다 — `소리 + 진동` / `진동만` / `진동만 · 권한 없음` / `무음`.
- 무음(진동 + 알림 팝업 꺼짐)이거나 알림 권한이 없으면 배지가 경고 색(`op_warning`)으로 바뀝니다(`AlertMode.badgeWarning`). 소리만 꺼진 `진동만`은 진동·상단 알림이 그대로 울리므로 기본 색을 유지합니다.
- 토글 콜백의 `render()`(v0.1.6)로 카드 머리 배지·`AlertMode.line` 한 줄·테스트 미리보기가 함께 바로 바뀝니다.
- 선택 칩(`choiceChip` — 빠른 시작 범위 칩, 노선 칩, 버스 필터 칩, 하차 지점 선택 칩, 미리 알림 선택 칩)이 `setSelected(selected)` + contentDescription `전체 (선택됨)`(`Lang` `a11y_chip_selected`)으로 TalkBack에 선택 상태를 알립니다.

### 감사에서 재현·수정한 버그 (전부 회귀 테스트)
1. **`AppUpdater.readHtmlTag` HTML5 태그 열기(tag open) · 종료 태그 열기(end tag open)** — 데이터 상태의 `'<'` 뒤에 ASCII 영문자(`!`·`?`·`/` 제외)가 아니면 HTML5처럼 `'<'`는 그냥 글자이고 다음 글자를 데이터 상태에서 다시 봅니다. 예전에는 `<3 <link rel="canonical" …>`를 한 태그로 삼켜 뒤의 canonical 링크를 놓쳤습니다(앞의 링크 v9.9.9 반환 → 이제 v0.1.7). `</` 다음이 ASCII 영문자가 아니면 bogus comment로 첫 `>`까지 건너뜁니다(`</>`는 그 자리에서 끝).
2. **`AppUpdater.parseReleaseMetaTag` HTML5 태그 이름 전체 범위** — 예전에는 태그 이름의 앞 ASCII 영문자만 읽고 멈춰 `<link<link rel="canonical" …>`·`<link.x …>`를 `<link>` 요소로 받아들였습니다(HTML5 태그 이름은 `link<link`·`link.x`). 이제 공백·`/`·`>`까지가 태그 이름이고 정확히 `link`/`meta`일 때만 후보입니다(`<link/rel="canonical" …>`는 HTML5처럼 link).
3. **`AppUpdater` ASCII 전용 대소문자 비교(`asciiEqualsIgnoreCase`)** — 태그 이름·속성 이름·`rel` 토큰·meta `property`/`name` 비교를 `toLowerCase(Locale.ROOT)`·유니코드 접기 대신 ASCII(A–Z)만 접는 헬퍼로 바꿨습니다. 재현: 켈빈 기호(U+212A)가 든 `<link rel="canonical" hrKf="…/releases/tag/v9.9.9">`·`<meta propertK="og:url" …>`가 `href`·`property`로 접혀 가짜 v9.9.9를 받아들였습니다 → 이제 거부. 터키어 점 없는 ı(U+0131)·점 있는 İ(U+0130)·켈빈 기호가 `canonical`·`twitter:url`로 접히지 않습니다.

### 함께 확인한 경계 (회귀 테스트 추가)
- 속성 값 안의 `<!--`·`<![CDATA[`·`<?`는 `attrStep` 상태 기계가 인용부호 안 글자로 처리해 주석/CDATA/선언으로 오인하지 않음(18종 × 청크 1·2·3·7·4096).
- 태그 열기 9종, 태그 이름·ASCII 접기 13종 × 청크 5종, `asciiEqualsIgnoreCase` 단위 11종, `relHasCanonical`의 `canonıcal`·`canonİcal`·`canonKical` 거부.
- 재확인: `TriggerServer` U+2028/U+2029/줄바꿈 → 공백·C1 제거·응답 JSON 무 C1·전각 `pre`/`preMin` 거부·Host/Origin 403(같은 출처 200·교차 출처 403·전각 포트 Host 403), `BackupStamp.decode` U+2028/U+2029·전각 거부, `BackupFiles.readFile` `NOFOLLOW_LINKS`·심볼릭 링크 `not_regular`, `RouteStore` U+2028/U+2029/BOM-only 저장값 빈 값 처리, 하드 링크 `.part` 대상 보존, `UpdateProvider.openFile` `O_NOFOLLOW`.
- 상태: `CopyNote`·`CountdownNote`·`BackupStamp` 한 줄의 360dp 토막 폭 예산, 회전·재생성 시 상태 키 13종 저장·복원, `onResume` 복귀 렌더 뒤 틱 재예약, 알림 토글 즉시 재렌더.

### 테스트
- `sh tests/run-tests.sh`: **2986 체크** 통과 (v0.1.6 2949 + v0.1.7 감사·개선 37).
- 빌드 검증: `zipalign -c 4`, `apksigner verify`(v3-only 기존 키, `1388fdf8…38219`), `aapt dump badging`(versionCode 17, versionName 0.1.7, 권한 8개).
- APK: `NextStop-0.1.7.apk` (560,283 bytes) · SHA-256 `831694ffffda8187517944a16c677f35f4345cc0f21fd1d6c91e247a0629f0fd`.

### 문서
- `README.md` + 5개 언어 README(`README.en.md` · `README.zh-CN.md` · `README.zh-TW.md` · `README.ja.md` · `README.th.md`), `docs/releases/v0.1.7.md`, `docs/SOURCES.md` §22, `docs/BENCHMARK.md` §18.

## v0.1.6 — 2026-12-26

`versionCode 16` · `versionName 0.1.6` · 같은 서명키(v3-only)와 같은 8개 권한. README 6개 언어(한국어 우선). (16번째 릴리스: HTML5 다중 토큰 `rel`(`relHasCanonical`) · 태그 길이 예산을 글자(코드 포인트)로 · C1 제어 문자 정리 · 도착 알림 테스트 미리보기(`previewLine`/`testOutcome`) · 복귀 시 상태 재동기화(`needsResumeRender`) · TOCTOU 방어 보강)

### 새 기능 — 도착 알림 테스트 미리보기 안내 (`AlertMode.previewLine` · `testOutcome`, `MainActivity`)
- 연동·설정의 **하차 알림 테스트** 카드가 테스트 버튼 위에 지금 설정에서 실제로 무엇이 울리는지 한 줄로 미리 알려 줍니다:
  - `테스트 미리보기: 소리 + 진동 + 상단 알림`
  - `테스트 미리보기: 진동 + 상단 알림 (소리 꺼짐)`
  - `테스트 미리보기: 진동만 — 알림 권한이 없어 상단 알림·소리가 안 울립니다`
  - `테스트 미리보기: 앱 안내만 표시 (진동 + 알림 팝업 꺼짐)`
- 테스트 결과 팝업이 설정과 상관없이 항상 "진동·알림이 함께 동작했습니다."라고 적던 것을 실제 동작(소리 + 진동 + 상단 알림 / 소리 꺼짐 / 알림 권한 없음 → 진동만 / 진동 + 알림 팝업 꺼짐 → 앱 안내만)에 맞게 `AlertMode.testOutcome(...)`으로 바꿨습니다.

### 감사에서 재현·수정한 버그 (전부 회귀 테스트)
1. **`AppUpdater` HTML5 다중 토큰 `rel` (`relHasCanonical`)** — `rel`을 Java 정규식 `\s+`로 나눠 수직 탭(U+000B)을 구분자로 보고 앞뒤 `trim()`이 U+0000–U+0020을 잘라 HTML5와 달랐습니다. 이제 HTML5의 ASCII 공백(탭·LF·FF·CR·스페이스)만으로 나눕니다 — `rel="canonical alternate"`·`rel="alternate canonical"`·대소문자·탭/줄바꿈 구분은 canonical로 인정하고, `canonical\u000balternate`·`canonical\u00a0alternate`·`canonical\u2028alternate`·`canonical\u3000alternate`는 한 토큰으로 봅니다.
2. **`AppUpdater.readHtmlTag` 비ASCII 바이트와 태그 길이 예산** — 스캐너는 바이트를 Latin-1 글자로 받아 HTML5의 U+FFFD 치환과 같은 토큰 판정을 하지만(비ASCII·잘못된 UTF-8 바이트는 ASCII 구분자·키워드와 겹치지 않는 글자), 태그 길이 예산만 바이트로 세어 한글 제목 1400자(4200바이트)가 든 `<link … rel="canonical" …>` 태그가 4096바이트에서 넘쳐 canonical 링크를 놓쳤습니다(재현: 앞의 `<a>` 링크 v9.9.9 반환 → 수정 후 v0.1.6). 이제 UTF-8 연속 바이트(10xxxxxx)는 앞 글자의 일부로 보고 글자(코드 포인트)만 셉니다. 4096글자를 넘는 태그는 예전처럼 버립니다.
3. **`BackupStamp` 시각 경계(16~18자리 atMs)** — `decode`가 16~18자리 시각을 그대로 받아들여 카드에 `318857-05-21 02:46`·`31690708-07-05 10:46` 같은 다섯~여덟 자리 연도가 나왔고, KST에서는 10000년(`10000-01-01 08:59`)도 나왔습니다. 이제 `MAX_AT_MS`(UTC+14에서도 9999-12-31 23:59)를 상한으로 정해 `Stamp`·`stampText`·`encode`는 보정하고 `decode`는 이보다 큰 시각을 깨진 값으로 거부합니다(기록 없음 안내). 건수 `Integer.MAX_VALUE` 초과·전각 숫자·필드 수·C1 등 깨진 값 거부는 그대로 확인했습니다.
4. **C1 제어 문자(U+0080–U+009F)** — `TriggerServer.sanitizeLabel`이 0x7F까지만 걸러 U+0085(NEL)·U+009B(CSI)이 하차 지점 이름·알림 제목·응답 JSON에 그대로 들어갔습니다 → `Character.isISOControl`으로 제거, `jsonEscape`도 C0·DEL·C1을 이스케이프. `CopyNote.copiedLine`/`oneLine`이 C1을 공백으로 바꾸지 않아 복사 상태 줄에 제어 글자가 남았습니다 → 제어 글자로 공백 처리. `BackupCodec.quote`가 0x20 미만만 이스케이프해 저장돼 있던 C1이 내보내기 JSON에 원문으로 나왔습니다 → C0·DEL·C1을 `\uXXXX`로 이스케이프(불러오기 `stripHiddenControls`는 예전처럼 C1 삭제).
5. **메인 화면 상태 동기화 (`MainActivity`)** — **다른 앱·시스템 화면에서 돌아왔을 때(onPause → onResume) 다시 그리지 않던 것**: 앱을 떠나 있는 동안 도착 알림이 울려 탑승이 끝났거나 알림 권한·서버 상태가 바뀌어도, 돌아오면 세워 둔 "진행 중" 카운트다운과 `AlertMode` 한 줄이 그대로 남았습니다(탑승이 끝났으면 틱도 멈춰 영원히 stale). 이제 `onPause`가 `needsResumeRender`를 세우고 `onResume`은 첫 실행이 아닌 복귀일 때만 `render()`해 `AlertMode`·`CountdownNote`·`CopyNote`·`BackupStamp`를 지금 상태로 다시 계산합니다. **하차 알림 동작 토글("진동 + 알림 팝업" · "알림 소리")이 바로 아래 `AlertMode` 한 줄을 갱신하지 않던 것**: 토글 콜백이 저장만 하고 다시 그리지 않아 요약 한 줄과 테스트 미리보기가 다음 렌더까지 옛 설정을 보여 줬습니다 → 저장 뒤 `render()`.
6. **TOCTOU 방어 재확인·보강 (`AppUpdater.isIntactApk` · `storeVerifiedApk` · `UpdateProvider.openFile`)** — `isIntactApk`는 `isRegularNoFollow` 확인 뒤 `FileInputStream`·`ZipFile`이 경로를 각각 다시 열어 링크를 따라갈 수 있었습니다 → `NOFOLLOW_LINKS` 스트림 하나로 열어(ZIP도 같은 스트림의 `ZipInputStream`) 확인. `storeVerifiedApk`는 남아 있던 일반 `.part`를 그 자리에서 `O_TRUNC`로 열어 다른 파일과 하드 링크돼 있으면 그 파일까지 잘랐습니다 → 남은 `.part`(링크·일반 파일)를 먼저 지우고 새 파일로 만들며, 연 직후에도 링크·비일반 파일이면 쓰지 않고 거절. `UpdateProvider.openFile`은 `resolveApk`의 NOFOLLOW 확인 뒤 `ParcelFileDescriptor.open(f, …)`로 경로를 다시 열어 링크를 따라갈 수 있었습니다 → `Os.open(… O_RDONLY | O_NOFOLLOW | O_CLOEXEC)`으로 한 번에 열고 `fstat`의 `S_ISREG` 확인 뒤 `dup`으로 넘김. `cleanupStaleApks`의 링크된 `updates` 디렉터리 거부·6시간 고아 `.part`·링크 항목은 링크만 삭제 등 기존 계약은 기존 테스트로 재확인(새 결함 없음).

### 함께 확인한 경계 (회귀 테스트 추가)
- `relHasCanonical`: `canonical`·`CANONICAL`·`canonical alternate`·`alternate canonical`·앞뒤 공백·FF 구분, 수직 탭·NBSP(U+00A0)·U+2028·U+3000은 비구분, 접두/접미(`xcanonical`·`canonical/`)·빈 값·null·NUL.
- `readHtmlTag` 청크 1·2·3·7·4096: 다중 토큰 `rel` 5종, 수직 탭·NBSP·U+2028 한 토큰, 중복 `rel`은 첫 값, 한글 제목 1400자(4200바이트, 1400코드 포인트) 안쪽 → canonical, 4200자(4096 코드 포인트 초과) → 처음 링크 폴백, 리터럴 U+FFFD·NUL이 든 속성, 잘못된 UTF-8 바이트(0xC3 0x28 0xFF 0x80) 뒤의 canonical.
- `BackupStamp`: `MAX_AT_MS` = 253402250399999, 16~18자리·`253402300799999`·`253402300800000` 거부, `MAX_AT_MS` 왕복, UTC·KST(UTC+9 18:59)·UTC+14(23:59)·UTC−12·뉴욕에서 16자 `yyyy-MM-dd HH:mm`, `stampText`/`encode` 보정, 16자리 저장값 → 기록 없음 한 줄, 건수 오버플로·전각·`-1`·C1·필드 수 거부.
- C1: `TriggerServer.respond` `/alight` 라벨(줄바꿈 → 공백, C1/DEL/VT 제거, 응답 JSON 무 C1, C1만 있는 라벨 → `하차 지점`), `CopyNote.copiedLine`/`oneLine`, `BackupCodec` 내보내기 `\u0085`/`\u009b`·다시 파싱 시 삭제, `stripHiddenControls`·`RideBook.sanitizeAlias` C1 삭제.
- 상태 동기화: `AlertMode.previewLine`·`testOutcome` 4조합, `MainActivity` 토글 `render()`, 테스트 카드 미리보기·결과 문구, `onPause` → `needsResumeRender` → `onResume` `if (returning) render();`(등록 순서 포함), `AlertMode`/`BackupStamp`/`CopyNote` 계산식 유지.
- 파일: `isIntactApk` 정상·항목 누락·빈 dex·잘린 ZIP·비ZIP·없는 파일, 하드 링크 `.part` 대상 보존, 심볼릭 링크 `.part` 거부, `UpdateProvider.openFile` 소스 계약(`O_NOFOLLOW`·`S_ISREG`·`dup`).

### 테스트
- `sh tests/run-tests.sh`: **2949 체크** 통과 (v0.1.5 2897 + v0.1.6 감사·개선 52).
- 빌드 검증: `zipalign -c 4`, `apksigner verify`(v3-only 기존 키, `1388fdf8…38219`), `aapt dump badging`(versionCode 16, versionName 0.1.6, 권한 8개).
- APK: `NextStop-0.1.6.apk` (560,283 bytes) · SHA-256 `f1a2ee8ac19e8cd29719660a09f06052bc39cc28141b7c15bf88ff9f20cd9ab9`.

### 문서
- `README.md` + 5개 언어 README(`README.en.md` · `README.zh-CN.md` · `README.zh-TW.md` · `README.ja.md` · `README.th.md`), `docs/releases/v0.1.6.md`, `docs/SOURCES.md` §21, `docs/BENCHMARK.md` §17.

## v0.1.5 — 2026-12-26

`versionCode 15` · `versionName 0.1.5` · 같은 서명키(v3-only)와 같은 8개 권한. README 6개 언어(한국어 우선). (15번째 릴리스: HTML5 특성 상태 기계 `attrStep` · U+2028/U+2029 줄 구분자 정리 · `Lang.format` 단일 패스 치환 · 마지막 JSON 백업 한 줄 `BackupStamp`)

### 새 기능 — 마지막 JSON 백업 한 줄 (`BackupStamp`, `MainActivity`)
- 내 노선의 **백업 · 복원 (JSON)** 카드 머리 아래에 마지막 JSON 백업 시각과 그때 내보낸 수를 한 줄로 보여 줍니다:
  - 기록 없음: `마지막 JSON 백업: 아직 없음 — [백업 복사] 또는 [파일로 내보내기]로 저장하세요.`
  - 기록 있음: `마지막 JSON 백업: 2026-12-26 15:30 · 노선 3개 · ★ 즐겨찾기 1개 · 최근 2개 · 별칭 1개 · 지금과 같음`
  - 그 뒤 노선·즐겨찾기·최근·별칭이 바뀌면 끝이 ` · 이후 변경됨 — 다시 백업하세요`로 바뀝니다.
- [백업 복사]가 **성공한** 경우와 SAF [파일로 내보내기]가 성공한 경우에만 기록합니다(클립보드 쓰기 실패·파일 저장 실패는 기록하지 않음). 기록은 `SharedPreferences("settings")`의 `backup_stamp_v1` = `at|routes|pinned|recent|aliases` 문자열이고 `getAll()`로 형 안전하게 읽습니다. 화면 재생성·회전에도 유지됩니다.
- `Lang.format(template, args…)` — `{0}`·`{1}` 자리표시자를 **단일 패스**로 한 번만 치환하는 템플릿 헬퍼(값 안의 `{2}`가 다시 치환되지 않음). `BackupStamp` 한 줄이 이 헬퍼로 만들어집니다.

### 감사에서 재현·수정한 버그 (전부 회귀 테스트)
1. **`AppUpdater.readHtmlTag` HTML5 특성 상태 기계 (`attrStep`)** — 태그 안 인용부호·경계 판정을 v0.1.4의 `prevSig` 어림 대신 HTML5 토크나이저의 단계(태그 이름 · 특성 이름 앞/안/뒤 · 값 앞 · 큰/작은따옴표 값 · 따옴표 없는 값 · 닫힌 값 뒤 · 자기 닫힘)로 바꿨습니다. `=` 뒤에서만(공백 허용) 인용부호 값이 열리고, 따옴표 없는 값 안의 인용부호·`=`는 글자이며, 닫힌 값 뒤 바로 붙은 특성(`rel="canonical"href=…`)도 읽습니다. 특히 태그 안의 `<`를 새 태그 시작으로 보던 것을 HTML5처럼 특성 글자로 처리해, 깨진 태그 하나가 뒤의 canonical 링크를 가르지 않습니다(재현: `<a href="/releases/tag/v9.9.9">x</a><link rel="canonical" href="/releases/tag/v0.1.5" <meta property="og:url" content="/releases/tag/v0.9.9">` → 예전 `og:url` v0.9.9, 이제 canonical v0.1.5).
2. **`AppUpdater.cleanupStaleApks` 링크된 `updates` 디렉터리** — `cache/updates` 자체가 심볼릭 링크면 그 대상 디렉터리의 `NextStop-*.apk`를 정리하던 것을 거절(`isSymlink(dir)`).
3. **`BackupCodec` U+2028/U+2029 줄 구분자** — JSON 공백으로 인정(붙여넣은 백업의 토큰 사이·앞뒤 U+2028/U+2029), 문자열 값은 `stripHiddenControls`가 `\n`으로 정리, 내보내기는 `\u2028`/`\u2029`로 이스케이프, `BackupFiles.isBlankIgnoringBom`도 공백으로 봅니다. 별칭(`RideBook.sanitizeAlias`)과 `TriggerServer.sanitizeLabel`은 공백으로 바꿔 한 줄 라벨을 지키고, `CopyNote.copiedLine`도 한 줄로 다듬습니다.
4. **전각·아랍어 숫자 거부** — `BackupCodec.longValue`(문자열 숫자), `AppUpdater.num`, `GlassOpacity.parse`가 `Long/Integer.parseInt`의 전각(`２０`·`７`)·아랍어(`٣٤`)·앞의 `+`를 받아들이던 것을 0~9 ASCII 숫자만으로 제한. `MainActivity`의 예상 소요 시간·N분 전 입력칸도 `RouteCodec.parseAsciiInt`를 씁니다(`Integer.parseInt` 직접 호출 0).
5. **`copyToClipboard` 성공/실패 상태 일관성** — [백업 복사]와 [토큰 복사]가 반환값을 무시하고 실패해도 성공 안내·토스트를 띄우던 것 → 실패하면 실패 안내. [URL 복사]가 실패하면 클립보드는 바뀌지 않으므로 앞서 성공한 복사 상태(`✓ 복사됨`·상태 줄)를 지우지 않습니다.

### 함께 확인한 경계 (회귀 테스트 추가)
- `attrStep` 전이 24종(태그 이름·공백·자기 닫힘·`=` 앞뒤·따옴표 열기/닫기·따옴표 없는 값의 인용부호/`=`·닫힌 값 뒤 즉시 특성·자기 닫힘 뒤 특성)과 `attrInQuotedValue`.
- `readHtmlTag` 청크 1·2·3·7·4096: 공백 없는 `rel="canonical"href=…`, `rel = 'canonical'`(작은따옴표), 작은따옴표 값 안 `>`, 태그 안 `<`, 따옴표 없는 값의 인용부호, 닫힌 값 뒤 길 잃은 인용부호, 닫힌 값 뒤 `=`, `href=…/ >`, rel 앞 `>`가 든 인용 값, 줄바꿈이 든 태그, canonical 없는 링크의 이전 링크 폴백.
- `cleanupStaleApks`: 링크된 `updates` 디렉터리(빈 결과·대상 보존), 같은 디렉터리 일반 경로는 정리.
- `Lang.format`: 값 안 `{1}`/`{2}` 재치환 없음, null 값·null 템플릿·인자 없음·범위 밖 인덱스·숫자 아닌 표시·닫히지 않은 중괄호.
- `BackupCodec`: U+2028/U+2029 공백 파싱, U+2028/U+2029만 있는 문서의 `empty`, 메모·정류장 `\n` 정리, 별칭 공백, 내보내기 이스케이프·다시 파싱 후 `\n` 멱등, 문자열 숫자 전각/아랍어/`+` 거부·ASCII 허용.
- `BackupStamp`: `stampText`(KST·UTC·null·음수), `encode`/`decode` 왕복·잘못된 형식 7종·음수 보정, 같은 수 `지금과 같음`·바뀐 수 `다시 백업하세요`, 360dp 줄바꿈 폭 예산.
- 회전·재생성 상태: `copiedShortcutUrl`·`copiedShortcutLine`·`backupNotice`·`shortcutPreOption` 저장, 백업 기록은 prefs에서 `getAll()`로 읽음, 탑승 중 카드의 `AlertMode`·`CountdownNote` 한 줄 재확인.
- `GlassOpacity.parse`·`AppUpdater` 자산 크기·`CopyNote.oneLine`.

### 테스트
- `sh tests/run-tests.sh`: **2897 체크** 통과 (v0.1.4 2804 + v0.1.5 감사·개선 93).
- 빌드 검증: `zipalign -c 4`, `apksigner verify`(v3-only 기존 키, `1388fdf8…38219`), `aapt dump badging`(versionCode 15, versionName 0.1.5, 권한 8개).
- APK: `NextStop-0.1.5.apk` (560,283 bytes) · SHA-256 `f1f1850b4e517faad7a84b8c739360cec7d2b9c0f31bdf47fbb5eda4c0967280`.

### 문서
- `README.md` + 5개 언어 README(`README.en.md` · `README.zh-CN.md` · `README.zh-TW.md` · `README.ja.md` · `README.th.md`), `docs/releases/v0.1.5.md`, `docs/SOURCES.md` §20, `docs/BENCHMARK.md` §16.

## v0.1.4 — 2026-12-26

`versionCode 14` · `versionName 0.1.4` · 같은 서명키(v3-only)와 같은 8개 권한. README 6개 언어(한국어 우선). (14번째 릴리스: 단축어 URL 복사 상태 강조 · 드레인 전체 150ms 기한 · 0바이트 스트림 64회 차단 · 인용부호 prevSig · NOFOLLOW 열기 · BOM 전용 저장값 · ASCII 16진수)

### 새 기능 — 단축어 URL 복사 성공 상태 강조 (`CopyNote`, `MainActivity`)
- iPhone 단축어 URL을 **[URL 복사]**로 복사하면 그 결과가 카드에 남습니다:
  - 주소 줄의 버튼이 `URL 복사` → `✓ 복사됨`으로 바뀝니다.
  - 주소 목록 아래 상태 줄: `✓ URL 복사됨 · 192.168.0.5:8765 · 라벨 '노포역' · 미리 알림 1정거장 전` (성공 색으로 강조).
  - **단축어 점검 카드**(`단축어 점검 4/4`)의 콜아웃 본문 아래에 같은 복사 상태 한 줄과 `3단계의 'URL 내용 가져오기'에 붙여넣으세요` 안내를 덧붙입니다.
- 라벨·미리 알림·토큰·포트가 바뀌어 복사해 둔 URL이 지금 주소와 달라지면 상태 줄이 `복사한 URL과 지금 설정(라벨·미리 알림·토큰)이 다릅니다 — [URL 복사]를 다시 눌러 주세요.`로 바뀌고, 점검 카드의 복사 상태 줄은 지워집니다(전체 다시 그리기 없이 `Views.calloutBody`로 그 자리만 갱신).
- `copyToClipboard`가 성공 여부를 `boolean`으로 돌려줍니다 — 클립보드에 넣지 못하면 토스트와 상태가 실패를 알리고 `✓ 복사됨`을 남기지 않습니다. 복사 상태는 화면 재생성(`onSaveInstanceState`)에서도 유지됩니다.

### 감사에서 재현·수정한 버그 (전부 회귀 테스트)
- **`TriggerServer` 드레인 전체 기한 (`DRAIN_DEADLINE_MS` = 150ms) — 408·413·403·503 뒤 1바이트씩 계속 보내는 드립 클라이언트** — v0.1.2의 `finishConnection`은 read 한 번에만 `soTimeout(150ms)`을 걸어서, 응답 뒤에도 40~100ms 간격으로 1바이트씩 보내는 클라이언트가 16슬롯(핸들러·503 거절 워커)을 64KB×40ms ≈ 43분~1.8시간 붙잡을 수 있었습니다(재현: 16연결이 413 응답 뒤 1바이트/40ms 드립 → 500ms 뒤 `/ping`이 503, 슬롯 고갈). 이제 드레인은 **전체 150ms 기한**을 매 읽기 전에 남은 시간으로 다시 걸고, 기한이 지나면 곧바로 닫습니다(같은 조건 500ms 뒤 `/ping` 200). `DRAIN_MAX_BYTES = 64KB`·`DRAIN_DEADLINE_MS = 150` 공개 상수.
- **`TriggerServer` 503 거절 중인 연결이 `stopAsync()`의 추적 밖** — 거절 대기 중인 소켓은 `connections`에 없어 서버 중지·재시작(`stopAsync`)이 닫지 못했습니다. 이제 accept 잠금 안에서 거절 소켓도 `connections`에 넣어(`activeConnections` 슬롯에는 세지 않음) `stopAsync`가 곧바로 닫고, 작업 상한 초과·스레드 시작 실패·작업 종료의 모든 출구에서 `connections.remove`로 정리합니다.
- **`AppUpdater.readHtmlTag` 0바이트 스트림 무한 루프** — `int n = in.read(buf); if (n < 0) break;`만 있어 `read(byte[])`가 데이터 없이 0을 계속 돌려주는 깨진 스트림에서 무한히 맴돌았습니다. 이제 **64회 연속 0까지 허용하고 65번째 연속 0에서 멈춥니다**(`HTML_ZERO_READ_LIMIT = 64`). 이 중단은 EOF가 아니므로 구분자 없이 끝난 태그 조각(`tagBuf`)은 후보로 받지 않고, 이미 구분자로 끝난 후보(canonical·og:url·twitter:url·종료된 폴백 링크)는 그대로 돌려줍니다.
- **`AppUpdater.readHtmlTag` 닫힌 인용부호 뒤 `prevSig` 흔적** — 인용부호 안에서 `prevSig`를 갱신하지 않아 값을 닫은 직후에도 `prevSig`가 `=`인 채로 남았고, 길 잃은 인용부호(`<a x="1" ">`)를 새 값의 시작으로 오인해 다음 태그의 `>`까지 쓸어 담았습니다(재현: `<a x="1" "><link rel="canonical" href="/releases/tag/v0.1.0"><meta property="og:url" content="/releases/tag/v0.0.9">` → canonical을 놓치고 옛 `og:url` v0.0.9를 반환). 이제 닫는 인용부호를 `prevSig`로 남겨 canonical v0.1.0을 반환합니다(청크 1·2·3·7·4096).
- **`BackupFiles.readFile` 확인과 열기 사이 심볼릭 링크 TOCTOU** — `isSymbolicLink`/`NOFOLLOW` 확인 뒤 `Files.newInputStream(path)`가 기본(링크 추적)으로 열어, 그 사이 링크로 바뀌면 링크 대상을 읽을 수 있었습니다. 이제 `Files.newInputStream(path, LinkOption.NOFOLLOW_LINKS)`로 열고, 열기 실패 순간 링크면 같은 `not_regular` 안내를 돌려줍니다.
- **`RouteStore`·`RideBook` BOM만 있는 저장값을 손상 백업으로 보관** — `raw.trim().isEmpty()`는 U+FEFF를 공백으로 치지 않아 BOM만 있는 저장값이 `routes_v1_backup`·`rides_v1_backup`·`rides_v1_alias_backup`에 복사됐습니다. 이제 `BackupFiles.isBlankIgnoringBom`(공개)으로 BOM·공백만 남으면 빈 값으로 보고 보관하지 않으며, 진짜 깨진 원문은 그대로 보관됩니다.
- **`RouteCodec.dec`·`UrlBuilder.decodeQueryValue`가 전각·아랍어 숫자를 16진수로 디코딩** — `Character.digit(…, 16)`이 전각 숫자(`%１２`)·아랍어 숫자(`%٣٤`)까지 받아들여 엉뚱한 제어 문자(0x12·0x34 등)로 풀었습니다. 이제 `%` 뒤 두 자리는 0~9 A~F ASCII 16진수만 인정하고, 아니면 글자 그대로 둡니다(`RouteCodec.asciiHexDigit` 공유).

### 함께 확인한 경계 (회귀 테스트 추가)
- 짧은 구간(`preAlertPlan` 0/1분) + 보정(±1/±2분) 조합: 1분 구간(계획 `없음`)을 +2분 늘려도 미리 알림 없이 3분에 도착, −1분은 0으로 잘려 다음 틱에 바로 도착, 2분 `1분 전`을 +2분 하면 남은 1분(3.5분 경과)에서 미리 알림·4분 도착, −1분 하면 반으로 줄어 1분 계획이 되어 다음 틱 미리 알림·1분 도착, 2정거장/1분 `1정거장 전`은 30초에 미리 알림·60초 도착(+1분 시 90초·120초), 6분×7정거장×모드×값×±1/±2 보정 시뮬레이션에서 미리 알림 1회·도착 1회·순서 역전 0.
- `TriggerServer`: 16 연결 413 뒤 1바이트/40ms 드립 → 드레인 150ms 뒤 슬롯 해방(probe 200), 거절 소켓 추적(`connections.add(conn)`/`rejecting`/`connections.remove(conn)`), `DRAIN_DEADLINE_MS`·`DRAIN_MAX_BYTES` 상수.
- `readHtmlTag`: 0만 돌려주는 스트림(65회 호출 후 `null`, ≤2초), 64회 0 뒤 정상 페이지(canonical 발견), 잘린 태그+0 스트림(`null`), 종료된 태그+0 스트림(반환), 닫힌 인용부호 뒤 길 잃은 인용부호(청크 5종), 일반 인용 속성, `<!--!>`(닫히지 않음)·`<!----!>`(닫힘)·`<!-- --!- -->`(주석 유지).
- `BackupFiles`/`RouteStore`/`RideBook`/`RouteCodec`/`UrlBuilder`: NOFOLLOW 열기 소스 계약, BOM-only 라우트·구간·별칭(보관 안 함)과 실제 깨진 원문(보관), 전각·아랍어 `%` 이스케이프는 글자 그대로·ASCII `%41`/`%ea%b0%80`/`%EA%B0%80`는 디코드, enc/dec 왕복 유지.
- `stopSelf`·`onDestroy` 동시성 재확인: `lastStartId` 기반 `stopSelf(lastStartId)`, `destroyed` 플래그(인스턴스당 1회, `stopServerInternal`보다 먼저), 서버 콜백의 `destroyed || handler == null || server != self[0]` 가드, `handler` 정리 — 기존 계약 유지 확인(새 결함 없음).
- `CopyNote`: `copiedLine` 3종(기본·빈 값 대체·트림), 버튼 이름 2종, `isCurrent` 4종, `listStatus` 4종(빈 값·현재·변경 안내), `guideSummary` 3종, `MainActivity` 소스 계약(불리언 `copyToClipboard`, `onCopyShortcutUrl`, 상태 재생성 저장).

### 테스트
- `sh tests/run-tests.sh`: **2804 체크** 통과 (v0.1.3 2722 + v0.1.4 감사·개선 82).
- 빌드 검증: `zipalign -c 4`, `apksigner verify`(v3-only 기존 키, `1388fdf8…38219`), `aapt dump badging`(versionCode 14, versionName 0.1.4, 권한 8개).
- APK: `NextStop-0.1.4.apk` (556,187 bytes) · SHA-256 `35a832f492614aa03cd54a68157c8e71e0483bb4e49a2b9467910a3d60b0a362`.

### 문서
- `README.md` + 5개 언어 README(`README.en.md` · `README.zh-CN.md` · `README.zh-TW.md` · `README.ja.md` · `README.th.md`), `docs/releases/v0.1.4.md`,
  `docs/SOURCES.md` §19, `docs/BENCHMARK.md` §15.

## v0.1.3 — 2026-12-26

`versionCode 13` · `versionName 0.1.3` · 같은 서명키(v3-only)와 같은 8개 권한. README 6개 언어(한국어 우선). (13번째 릴리스: SafePrefs 형 안전 저장값 · APK 심볼릭 링크 방어 · 로컬 서버 5초 요청 기한 · 탑승 중 시간 보정 한 줄)

### 새 기능 — 탑승 중 시간 보정 한 줄 표시 (`CountdownNote`, `MainActivity`)
- 탑승 중 **하차 카운트다운 카드**에 ±1분 · ±2분 미세 조정의 결과가 한 줄로 남습니다:
  `시간 보정 없음 · 예상 12분` / `시간 보정 +2분(늦춤) · 원래 예상 12분 → 지금 14분` / `시간 보정 −1분(앞당김) · 원래 예상 12분 → 지금 11분`.
- 진행 막대도 보정을 반영한 전체 시간을 기준으로 다시 계산합니다(`CountdownNote.progressPermille`) — 예전에는 원래 예상 시간만 기준이라
  시간을 연장하면 진행 막대가 0%로 되돌아갔습니다. `RideCountdown.adjustMs()` · `adjustedTotalMs()` · `NextStopService.tripAdjustMs()`로
  현재 보정을 읽습니다.

### 감사에서 재현·수정한 버그 (전부 회귀 테스트)
- **`SafePrefs` 형 안전 저장값 (신규, 순수 Java)** — `SharedPreferences.getInt/getString/getLong/getBoolean`은 저장된 값이 다른 형이면
  `ClassCastException`을 던집니다. `UpdateCenter`의 업데이트 상태·스누즈·대기 APK, `ThemePreference`, `LauncherIcons`, `Views.disclosure`가
  typed getter를 쓰고 있었습니다. 이제 모두 `getAll()` 스냅샷 위의 `SafePrefs`가 형을 확인해 읽고 어긋나면 기본값으로 넘어갑니다.
  `src/`에서 `SafePrefs.java` 밖의 직접 `getString/getInt/getLong/getBoolean` 호출은 0입니다(소스 계약 테스트).
- **`AppUpdater.isIntactApk`가 심볼릭 링크를 따라가던 문제** — 링크 너머의 다른 APK를 "온전한 대기 APK"로 받아들였습니다. 이제
  `isSymlink`/`isRegularNoFollow`(NOFOLLOW_LINKS)로 링크·디렉터리·특수 파일을 거절합니다.
- **`AppUpdater.cleanupStaleApks` 심볼릭 링크·디렉터리·고아 `.part`** — 링크를 파일로 취급해 링크된 APK를 대기 APK로 남기거나,
  쓰다 중단된 `NextStop-*.apk.part`가 영원히 남았습니다. 이제 링크는 링크만 삭제(대상 무변경), 디렉터리·다른 앱 파일은 보존,
  6시간(`STALE_PART_AGE_MS`)을 넘은 고아 `NextStop-*.apk.part`만 정리하며(최근 `.part`·남겨 둘 대기 APK의 `.part`·다른 앱 `.part` 보존)
  정리 대상은 여전히 `NextStop-` 접두로 한정합니다.
- **`AppUpdater.storeVerifiedApk` 링크 통한 쓰기·링크된 `updates` 디렉터리** — 미리 만들어 둔 심볼릭 링크 `.part`를 따라 그 대상 파일에
  APK 바이트를 쓰거나, `cache/updates` 자체가 링크면 다른 곳에 쓸 수 있었습니다. 이제 링크·비일반 `.part`는 링크만 지우고 거절,
  링크된 `updates` 디렉터리는 `IOException("cache dir")`, rename 결과가 링크·비일반 파일이면 실패로 처리, 정리 루프도 디렉터리를 건드리지 않습니다.
- **`UpdateProvider.resolveApk` 심볼릭 링크 거부** — 정규 경로가 같은 디렉터리 안이어도 링크는 서빙하지 않습니다(요청 항목·`updates` 디렉터리 링크 모두 거절,
  링크를 따라가지 않은 일반 파일만 서빙). 정규 부모 경로 검사는 유지합니다.
- **`TriggerServer` slowloris 전체 기한** — `soTimeout(3초)`은 `read()` 한 번에만 적용되어 1바이트를 2.9초 간격으로 보내면 16슬롯을
  몇 시간이고 붙잡을 수 있었습니다. 이제 연결 시작부터 요청 전체(요청 줄·헤더·본문)를 읽는 기한 `REQUEST_DEADLINE_MS = 5000`을
  매 read 전에 `armDeadline`으로 다시 걸고, 넘으면 408 `timeout`으로 끝냅니다.
- **`TriggerServer` 503 과다 연결 거절이 accept 스레드를 막던 문제** — 슬롯이 찬 동안 새 연결마다 accept 스레드가 503 쓰기·드레인(최대 ~650ms)을
  하느라 새 연결이 그동안 못 들어왔습니다. 이제 상한 있는 작업 스레드(`MAX_REJECT_WORKERS = 16`, 이름 `NextStopTriggerReject`)에서 보내고,
  상한을 넘으면 곧바로 닫습니다.
- **도착·미리 알림 실행 중 예외로 카운트다운이 `00:00`에 멈추던 문제 (`NextStopService` 티커)** — `AlightRunner.fire`/`preAlert`가 예외를 내면
  `trip = null`·`maybeStopSelf()`·다음 틱 예약이 건너뛰어졌습니다. 이제 티커와 서버 콜백이 알림 실행을 `try/catch (RuntimeException)`으로 감싸고
  `AlightRunner.ensureChannels`도 ROM 채널 예외를 삼킵니다. 도착 직후 재시작(`RideCountdown.start`)이 보정·도착 플래그를 모두 초기화하는 것 확인.
- **`BackupFiles` BOM만 있는 파일** — 맨 앞 BOM 하나만 떼고 `trim` 해서 BOM 두 개·BOM+공백 파일이 "비어 있음"이 아니라 JSON 구문 오류로 보였습니다.
  `isBlankIgnoringBom`으로 모든 U+FEFF를 빼고 공백만 남으면 `empty`입니다.
- **`BackupCodec` 문서 중간 BOM·숨은 제어 문자** — 문서 중간 BOM(U+FEFF)은 공백처럼 건너뛰되 문자열 값 안의 BOM과 NUL 같은 숨은 제어 문자
  (`\u0000` 등, 줄바꿈·탭·캐리지리턴은 보존)는 가져올 때 지웁니다. 숫자 사이 BOM(`1\uFEFF2`)은 `bad_json`입니다.
- **`BackupCodec` 경로형 노선 id** — `.` · `..` · `.hidden` · `a..b` · 끝이 `.` 인 id와 영문·숫자가 없는 id(`-_-`, `--`)를 폐기합니다(새 id 부여).
- **`RouteCodec` / `RideBook` 저장 줄 숫자** — `Integer.parseInt`/`Long.parseLong`이 받아 주던 `+3`·전각 숫자(`１２`)를 거절하고
  분·경보·`lastAt`은 0~9 ASCII 숫자만 읽습니다(숫자가 아니면 깨진 줄로 건너뜀).

### 함께 확인한 경계 (회귀 테스트 추가)
- `SafePrefs`: 저장 형이 다른 8조합·누락·null 스냅샷·`contains`, 소스 계약(직접 typed getter 0).
- 심볼릭 링크: `isIntactApk`/`cleanupStaleApks`/`storeVerifiedApk`/`UpdateProvider`(소스 계약) — 링크된 대기 APK·`.idsig`/`.part` 링크·외부 링크·디렉터리,
  고아 `.part` 6시간 경계(최근·남겨 둘 대기 APK·다른 앱 보존), 링크된 `.part`로 쓰기 거부·링크된 목적지 교체·링크된 `updates` 거부.
- `TriggerServer`: 요청 줄 1바이트씩 700ms 간격 → 408(≈5초), 400자 label 긴 URL 200·60코드포인트 절단, 16KB 초과 431, 질의 1500쌍 200,
  잘못된 UTF-8 바이트(요청 줄·헤더) 200, 16 슬롯 포화 중 10개 과다 연결 전부 503 JSON·슬롯 해제 직후 1.5초 안에 200.
- `RideCountdown`/`MediaPause`/`CountdownNote`: `adjustedTotalMs`·`adjustMs`·±60분 상한·±2분 0 절단·도착 후 재시작 초기화, 포커스 요청 예외 뒤 재확인,
  1분·90초·30초 표기, 보정 없음/+2/−1/−5분 문구, 진행률 0·500·429·600·1000 경계.
- `BackupFiles`/`BackupCodec`/`RouteCodec`: BOM 1·2개·공백 섞임·0바이트·0반환 후 EOF, 중간 BOM(토큰 사이·숫자 사이·값 안·앱 이름), NUL/BEL 정리와
  줄바꿈·탭 보존, 경로형 id 12종 폐기·정상 id 5종 보존, `+3`·전각·`+1` 줄 건너뜀·공백 숫자·범위 밖 10분·`parseAsciiLong` 5종.

### 테스트
- `sh tests/run-tests.sh`: **2722 체크** 통과 (v0.1.2 2583 + v0.1.3 감사·개선 139).
- 빌드 검증: `zipalign -c 4`, `apksigner verify`(v3-only 기존 키, `1388fdf8…38219`), `aapt dump badging`(versionCode 13, versionName 0.1.3, 권한 8개).

### 문서
- `README.md` + 5개 언어 README(`README.en.md` · `README.zh-CN.md` · `README.zh-TW.md` · `README.ja.md` · `README.th.md`), `docs/releases/v0.1.3.md`,
  `docs/SOURCES.md` §18, `docs/BENCHMARK.md` §14.

## v0.1.2 — 2026-12-26

`versionCode 12` · `versionName 0.1.2` · 같은 서명키(v3-only)와 같은 8개 권한. README 6개 언어(한국어 우선). (12번째 릴리스: HTML5 주석 6상태·CDATA/DOCTYPE 경계·요청 밀수 방어·Host/Origin 403 + 도착 알림 상태 1줄)

### 새 기능 — 도착 알림 상태 1줄 표시 (`AlertMode`, `MainActivity`)
- 탑승 중 카운트다운 카드와 연동·설정의 `ALERT ACTIONS · 하차 알림 동작` 카드에, 지금 도착 알림이 실제로 어떻게 울리는지 한 줄로 보여 줍니다:
  `도착 알림: 소리 + 진동 + 상단 알림` / `도착 알림: 진동 + 상단 알림 (소리 꺼짐)` /
  `도착 알림: 진동만 — 알림 권한이 없어 상단 알림·소리가 안 울립니다` /
  `도착 알림: 무음 · 무진동 — 앱 안내만 표시 (진동 + 알림 팝업 꺼짐)`.
- 순수 Java `AlertMode`가 `AlightRunner.fire`의 실제 동작(진동 + 알림 팝업을 끄면 상단 알림·소리도 함께 꺼지고 앱 안내만 남음, Android 13+ 알림 권한이 없으면 진동만)을 그대로 따라 문구를 만들고, 짧은 배지(`소리 + 진동` · `진동만` · `진동만 · 권한 없음` · `무음`)도 제공합니다.

### 감사에서 재현·수정한 버그 (전부 회귀 테스트)
- **`AppUpdater.readHtmlTag` HTML5 주석 6상태 기계** — comment start · comment start dash · comment · comment end dash · comment end · comment end bang 상태로 다시 썼습니다.
  - `<!-- x --!>`가 주석을 닫지 않아 뒤의 canonical 링크를 놓치던 문제(재현: `null` 반환)를 고쳤습니다. 반면 `--!->`의 `>`는 스펙대로 닫지 않습니다(comment end dash → comment 상태).
  - `<!>` · `<!->` bogus comment가 바로 그 `>`에서 닫히지 않아 다음 canonical을 삼키던 문제를 고쳤습니다(HTML5는 `<!` 뒤가 주석·DOCTYPE·CDATA가 아니면 그 자리에서 bogus comment, 첫 `>`에서 닫힘).
  - `<!DOCTYPE …>`의 PUBLIC/SYSTEM 인용 문자열 안 `>`와 `<![CDATA[ … ]]>` 내용 안 `>`에서 구역이 일찍 끝나 가짜 canonical/링크를 집던 문제를 고쳤습니다(DOCTYPE는 인용 밖 `>`까지, CDATA는 `]]>`까지 건너뜀). `<?…?>`는 bogus comment로서 첫 `>`까지입니다.
  - 모두 바이트 단위 상태 기계라 1·2·3·7·4096바이트 청크에서 결과가 같고 선형 시간입니다.
- **`TriggerServer` 요청 밀수·연결 마무리** — 요청 본문을 다 읽지 않고 응답하는 413(본문 과대) · 431(헤더 과대) · 400 · 403 · 408 뒤에는 항상 `Connection: close` 응답을 보내고 반쪽 닫기(`shutdownOutput`) 뒤 남은 본문 바이트를 상한(64KB · 150ms)까지만 흘려 버리고 닫습니다. 남은 바이트를 그대로 둔 채 닫아 TCP RST가 응답을 묻거나 남은 바이트가 다음 요청처럼 섞이는 일을 막습니다(흘려 버린 바이트는 다시 해석하지 않음). `503` 과다 연결 거절도 같은 방식으로 닫습니다.
- **`TriggerServer` Transfer-Encoding 밀수 차단** — `Transfer-Encoding`과 `Content-Length`를 함께 보내면 400 `bad_request`, 지원하지 않는 `Transfer-Encoding`(chunked 등)만 보내면 400 `unsupported_transfer_encoding`으로 본문을 읽지 않고 거절합니다. 서로 다른 값의 중복 `Host` 헤더도 400입니다.
- **`TriggerServer` Host/Origin 경계** — 로컬 서버는 IP 리터럴(IPv4 · `[IPv6]` · `%25zone`) · `localhost` · 점 없는 이름 · `.local`/`.localhost`/`.lan`/`.home.arpa` Host만 응답하고, 점이 있는 도메인 Host(DNS 리바인딩)는 403 `forbidden_host`, 같은 출처가 아닌 `Origin`(https · null · 다른 host/port)과 `Sec-Fetch-Site: cross-site`는 403 `forbidden_origin`으로 거절합니다. iPhone 단축어(Origin 없음, IP Host)와 앱의 [테스트](`probe`)는 그대로 동작하고, 단축어 안내 카드에 이 경계를 한 줄로 적습니다(`ShortcutCheck.boundaryNote`).
- **1분짜리 짧은 구간의 미리 알림** — `preAlertPlan`이 예상 1분 구간에서 0(미리 알림 없음)을 돌려주도록 했습니다. v0.1.1의 `예상 분 - 1`(최소 1분)은 1분 구간에서 "1분 전"이 되어 출발 0.5초 첫 틱에 그대로 울렸습니다. `preLabel(_, 0)`은 `없음`, 서비스 입구(`normalizePlanValue`)는 0을 1로 되돌리지 않습니다(사용자 설정값 정규화 `normalizePreValue`는 1~30/1~2 그대로).
- **`BackupFiles` 심볼릭 링크·특수 파일·0바이트 스트림 가드** — 경로로 백업을 읽는 `readFile(File, int)`은 심볼릭 링크와 디렉터리·특수 파일을 `not_regular`로 거절합니다. `read`는 0바이트를 계속 돌려주는 깨진 스트림에서 무한히 맴돌지 않고 65번째 0바이트에서 `io` 오류로 끝납니다.

### 함께 확인한 경계 (회귀 테스트 추가)
- `readHtmlTag` v0.1.2 경계: `--!>` · `--!->` · `--!-->` · `--!-` EOF · `<!>` · `<!->` · `<!x>` · `<!!>` · `<?>` · `<!DOCTYPE html>` · 인용 문자열 안 `>` · 소문자 `<!doctype>` · `<!DOCTYPEx>` · `<![CDATA[ a > … ]]>` · 중첩 `]` · 빈 CDATA · `<![cdata[`(대소문자 구분) · `<![CDATAX>` · `<!---><!-->` · `--->`, 모두 청크 1·2·3·7·4096.
- `TriggerServer` v0.1.2 경계: `isAllowedHost` 15종(공인/사설 IPv4 · IPv6 · zone ID · localhost · 단일 라벨 · `.local` · 도메인 거절 · 잘못된 포트/공백/경로/범위 밖 IPv4), `originSameAsHost` 8종(같은 출처 · 기본 포트 80 · https · null · 다른 host/port · Host 없음), 실소켓 403/400/413 + `Connection: close` + 413 본문 안에 심은 두 번째 `/alight` 요청이 트리거되지 않음 + 이후 `/ping`·`probe` 정상.
- `BackupFiles`/`BackupCodec`: 일반 파일 읽기·왕복, 심볼릭 링크/디렉터리/없는 파일/null 거절, 0바이트 스트림 상한, 7글자 간격 잘린 백업 전부 `bad_json` 거절(수락 0), 제어문자·비UTF-8 오류 문구, 경로처럼 생긴 노선 id(`../../etc`) 폐기, `apply(null)`이 기존 데이터를 건드리지 않음.
- `AlertMode` 4상태 문구·배지 4종, 1분 버스 구간 계획·상태 기계(첫 틱/중간 미리 알림 없음, 1분 도착), 2분 구간은 그대로 "1분 전".

### 테스트
- `sh tests/run-tests.sh`: **2583 체크** 통과 (v0.1.1 2486 + v0.1.2 감사·개선 97).
- 빌드 검증: `zipalign -c 4`, `apksigner verify`(v3-only 기존 키, `1388fdf8…38219`), `aapt dump badging`(versionCode 12, versionName 0.1.2, 권한 8개).

### 문서
- `README.md` + 5개 언어 README(`README.en.md` · `README.zh-CN.md` · `README.zh-TW.md` · `README.ja.md` · `README.th.md`), `docs/releases/v0.1.2.md`, `docs/SOURCES.md` §17, `docs/BENCHMARK.md` §13.

## v0.1.1 — 2026-12-26

`versionCode 11` · `versionName 0.1.1` · 같은 서명키(v3-only)와 같은 8개 권한. README 6개 언어(한국어 우선). (11번째 릴리스: v0.1.0 심층 QA·회귀 감사 + 실용 개선)

### 새 기능 — 단축어 웹훅 설정 점검 요약 (`ShortcutCheck`, `MainActivity`)
- 연동·설정 탭 `SHORTCUTS GUIDE`(iPhone 단축어 설정 5단계) 카드 맨 위에 **`단축어 점검 4/4`** 배지와 콜아웃을 추가했습니다.
  **서버 실행(꺼짐·시작 중·시작 실패 구분) · 토큰 형식(32자리 16진) · iPhone 접속 LAN 주소(Wi-Fi/핫스팟) · 알림 권한** 4가지를
  `서버 실행 중 · 토큰 정상 · LAN 주소 1개 · 알림 권한 허용`처럼 한 줄로 요약하고, 실패한 항목마다 해결 안내(서버 켜기, 포트 바꾸기,
  토큰 새로 만들기, Wi-Fi/핫스팟 연결, 알림 허용)를 붙입니다. 값은 그릴 때마다 실제 서비스·토큰·네트워크 주소·권한에서 읽습니다.
- 순수 Java `ShortcutCheck`가 배지·제목·요약·해결 안내와 배지 폭 추정(`badgeWidthDp`)을 담당해 JVM 테스트가 모든 조합과 360dp 폭(≈98.5dp ≤ 288dp)을 검증합니다.

### 감사에서 재현·수정한 버그 (전부 회귀 테스트)
- **`AppUpdater.readHtmlTag` 폴백 스캔이 주석·선언·처리 명령어 안 링크를 집어감**: canonical/og:url 태그 스캐너는 주석·`<!DOCTYPE>`·`<?…?>`를 건너뛰었지만, 첫 `/releases/tag/` 링크를 찾는 폴백 KMP는 문서 전체 바이트를 그대로 훑어 `<!-- /releases/tag/v9.9.9 -->`·`<!DOCTYPE …>`·`<?…?>`·`<![CDATA[…]]>` 안의 링크를 버전으로 받아들였습니다. 이제 폴백도 같은 규칙으로 건너뛰고, 건너뛰는 구역이 부분 일치를 끊도록 진행 중이던 마커·태그 후보를 버립니다. 닫히지 않은 주석·PI는 문서 끝까지 건너뜁니다.
- **HTML5 빈 주석 `<!-->` · `<!--->`**: 여는 즉시 닫히는 빈 주석을 문서 끝까지 삼켜 뒤의 canonical 링크를 놓치던 문제를 고쳤습니다(보통 주석 `<!---->`·`<!-- x -->`는 그대로 건너뜀).
- **짧은 구간에서 미리 알림이 출발 직후 바로 울리던 문제 (`AlightSettings.preAlertPlan`, `MainActivity`)**: 지하철 탭이 버스와 달리 `preAlertPlan`을 거치지 않아 1정거장 구간(1호선 서면→부전, 2분)의 기본 "1정거장 전"이 출발 0.5초 뒤 첫 틱에 바로 울렸고, 2정거장 구간의 "2정거장 전"도 마찬가지였습니다. 지하철도 `preAlertPlan(정거장 수, 예상 분, 모드, 값)`을 거치게 하고, 정거장 모드는 값 ≥ 정거장 수일 때 `정거장 수 - 1`로, 분 모드는 값 ≥ 예상 분일 때 `예상 분 - 1`(최소 1분)로 낮춥니다. 선택 카드의 미리 알림 문구는 실제 적용될 계획을 보여 주고, 자동 조정이면 `(짧은 구간이라 자동 조정)`을 붙입니다.
- **설정 저장값 타입 불일치 `ClassCastException` (`AlightSettings.intPref`, `MainActivity`)**: `pre_mode`·`pre_value`(getInt), 진동 패턴·API 키(getString)를 `getAll()`+`intPref`/`stringSetting`으로 읽어, 타입이 어긋난 저장값에도 죽지 않게 했습니다. `intPref`는 앞뒤 공백만 허용하고 `+3`·전각 숫자·소수·불리언·10자리 이상은 기본값으로 처리합니다. 하차 알림(`AlightRunner`)·서비스(`NextStopService`)의 불리언 설정·패턴·토큰 읽기도 `getAll()` + `AlightSettings.prefText`로 타입 안전하게 바꿨습니다.

### 함께 확인한 경계 (회귀 테스트 추가)
- **`readHtmlTag` 선형 시간**: 1.4MB 주석 안 마커 10만 개, 1.5MB 단일 태그(넘침), 3만 개 `<meta>` 태그, 40k 태그 페이지가 수십 ms에 끝남. 청크 1·2·3·7·4096에서 같은 결과. 인용 속성 안 `>`(`title="a>b"`, `content="/releases/tag/v0.1.0?x=>"`)와 인용 속성 안의 `<!--` 경계.
- **고정 시드 퍼지 1,500회**: 무작위 문자열을 `readHtmlTag`·`parseReleaseJson`·`BackupCodec.parse`·`RouteCodec.decode/dec`·`UrlBuilder.parseQuery`·`TriggerServer.respond`·`MetroData.search`·`AppUpdater.summarizeBody/tagFromReleaseLocation`·`BackupFiles.decode`에 넣어 예외 0건, `RouteStore`/`RideBook` 손상 저장값에도 예외 0건.
- **`preAlertPlan` 경계**: 2·3정거장 × 값 1·2, 1정거장 2분/14분, 4분·20분·1분 × "10분 전", 길이 미상(0분).
- **`ShortcutCheck`**: 4항목 통과/서버 꺼짐·시작 중·시작 실패/토큰 이상/LAN 0·3개/알림 권한 없음, 해결 안내, 수정 불가 목록, 360dp 배지 폭.
- 감사용 스트레스 프로브(별도): `TriggerServer` 16 슬롯 포화 503 · 200 동시 요청 전부 200/503 · 같은 포트 즉시 재시작 20/20 · 같은 포트 두 번째 서버 거부 · 20KB 요청 줄 431 · 종료 후 서버 스레드 0.

### 테스트
- `sh tests/run-tests.sh`: **2486 체크** 통과 (v0.1.0 2398 + v0.1.1 감사·개선 88).
- 빌드 검증: `zipalign -c 4`, `apksigner verify`(v3-only 기존 키, `1388fdf8…38219`), `aapt dump badging`(versionCode 11, versionName 0.1.1, 권한 8개).

### 문서
- `README.md` + 5개 언어 README(`README.en.md` · `README.zh-CN.md` · `README.zh-TW.md` · `README.ja.md` · `README.th.md`), `docs/releases/v0.1.1.md`.

## v0.1.0 — 2026-12-26

`versionCode 10` · `versionName 0.1.0` · 같은 서명키(v3-only)와 같은 8개 권한. README 6개 언어(한국어 우선). (10번째 릴리스: 0.0.9 → 0.1.0 마이너 도약)

### 새 기능 — 앱 정보·진단 요약 배지 (`AppSummary`, `MainActivity`)
- 연동·설정 탭 마지막에 **`APP · 앱 정보 · 진단`** 카드를 추가했습니다. 맨 위에 한 줄 요약 배지 `v0.1.0 · 권한 8개 · 166역 · 15노선 · 내 노선 N개`를 보여 주고, 버전(`v0.1.0 · 10`), 선언 권한 수(8개 · 저장소 권한 없음), 내 노선 수, 내장 데이터(지하철 7개 노선 · 166개 역 · 대표 버스 15개 노선), 내 저장(★ 즐겨찾기 · 최근 · 별칭)을 함께 표시합니다. 숫자는 하드코딩하지 않고 설치된 패키지 정보(`versionName`·`versionCode`)·매니페스트 `requestedPermissions`·`MetroData.totalStationCount()`·`BusData.curated().size()`·`RouteStore.size()`에서 매번 계산합니다. [앱 정보 열기] 버튼도 둡니다.
- 순수 Java `AppSummary`가 배지·데이터·저장·백업 요약 문구와 11sp 배지 폭 추정(`badgeWidthDp`)을 담당해 JVM 테스트가 문구와 360dp 폭 예산(내 노선 100개 최대 279.2dp ≤ 카드 안쪽 288dp)을 검증합니다.

### 개선 — SAF 백업 내보내기 성공 안내에 노선·즐겨찾기 수 표시
- 파일로 내보내기·백업 복사 성공 안내가 실제로 내보낸 수를 나눠 보여 줍니다: `… · 노선 N개 · ★ 즐겨찾기 N개 · 최근 N개 · 별칭 N개 (N자)` (`AppSummary.backupSummary`).

### 개선 — 야간/주간 전환 때 열린 다이얼로그 팔레트 즉시 재적용 (`MainActivity`, `Views.applyButtonPalette`)
- `onConfigurationChanged`에서 시스템 `uiMode`가 바뀌면 열려 있던 다이얼로그를 닫지 않고, 페이지를 다시 그린 뒤 `restyleActiveDialog()`로 배경·제목/본문/캡션/오류 글자·입력칸(글자·힌트·배경)·버튼 3종·지역 선택 칩 색을 새 테마로 즉시 다시 칠합니다. 회전만 바뀔 때는 다시 칠하지 않습니다.
- 다이얼로그 4개 모두 만들 때 `resetDialogPaletteHooks()`로 훅을 비우고 `trackDialogBackground/Text/Field/Button`으로 등록합니다. `presentDialog`는 새 다이얼로그를 열 때 이전 참조를 먼저 비운 뒤 dismiss해 이전 dismiss 리스너가 새 팔레트 훅을 지우지 않습니다. dismiss 리스너·`dismissActiveDialog`·`onDestroy`는 훅을 함께 비웁니다.

### 심층 회귀 감사에서 재현·수정한 버그 (전부 회귀 테스트)
- **JSON `\uXXXX` 이스케이프가 부호·전각 숫자를 받아들임**: `AppUpdater.parseReleaseJson`·`BackupCodec.parse`가 `Integer.parseInt(..., 16)`으로 `\u+123`(→ U+0123)·`\u-123`·전각 숫자(`\u００４１`)까지 통과시키던 것을 4자리 ASCII 16진수(`0-9a-fA-F`) 직접 검사로 고쳤습니다(위반은 `null` / `bad_json`). 두 파서의 JSON 숫자 앞 `+`도 거절합니다.
- **`BackupCodec` 내보내기의 짝 없는 서로게이트 잔존**: `quote()`가 짝 없는 높은/낮은 서로게이트를 `\ud800` 이스케이프로 남겨 `내보내기→파싱→다시 내보내기`가 첫 회차에 바이트 동일하지 않던 것을, 내보내기에서도 버려 항상 멱등이고 엄격 UTF-8로 변환되도록 고쳤습니다(BOM 왕복 포함).
- **업데이트 정리 범위의 `NextStop-` 접두 보호**: `storeVerifiedApk`가 `*.part`를 접두와 무관하게 지워 다른 앱의 `.part`를 지울 수 있던 것을 `NextStop-*.apk.part`만 지우도록 고치고, `cleanupStaleApks`가 지난 `NextStop-*.apk.idsig` 동반 파일도 지우되 다른 앱의 `.apk`·`.idsig`·`.part`·무관한 파일·하위 디렉터리·소문자 이름·진행 중 `NextStop-*.apk.part`는 보존하며 대기 APK와 그 `idsig`는 유지하도록 했습니다.

### 함께 확인한 경계 (회귀 테스트 추가)
- `AppSummary`: 배지/데이터/저장/백업 요약 문구, `v` 접두·빈·null 버전, 음수 클램프, 실제 166역·7호선·15노선, 360dp 폭.
- `BackupCodec`/`BackupFiles`: `\u` 이스케이프 7종, 숫자 앞 `+`, 첫 회차 멱등 export, BOM 왕복, 혼합 깊이 64/65, 정확히 2MB/+1, 중첩 meta 무시, `suggestedName` 윤년·LA·KST 연말·자정, 4MB 정확히/+1, CESU-8·과장·U+10FFFF 초과 거절·4바이트 이모지.
- `AppUpdater`: `\u` 4자리 검사·정상/서로게이트 쌍, 혼합 깊이 64/65, `readHtmlTag` 우선순위·예산 중단·주석·null/0 예산, `parseSha256File` 경계, `expectedSha`/`reconcileSha`, `cleanupStaleApks`·`storeVerifiedApk` 접두 보호.
- `TriggerServer`: HEAD 200/405/404, Bearer 탭, 헤더/쿼리 토큰, pre/preMin 우선·결합·거절, 제어문자·이모지 60 코드 포인트·JSON 이스케이프, 반복 label, 실소켓 HEAD 431/413 본문 없음, UTF-8 경계.
- `RideCountdown`: Long.MAX/MIN 조정 클램프, 누적 ±60분, 최소 1000ms, 시계 되돌림, 이중 pause/resume, `preValue=0`, 정거장 0개 대체, `remainingMinutesCeil` 경계, start 뒤 취소 초기화.
- `MainActivity`/`NextStopService`: 팔레트 훅 11종·4개 다이얼로그 적용·presentDialog 분리-후-dismiss·정리, SAF 가드·요청 코드·try-with-resources, 앱 정보 카드 소스 계약, 서비스 늦은 콜백·±30분·`self[0]` 조기 지정.
- WCAG: 다이얼로그/배지 텍스트 12쌍 4.5:1, 비텍스트 4쌍 3:1(라이트/다크), 무채색 배경·불투명 다이얼로그·8dp 트랙 유지, 360dp 배지 예산.
- 6개 언어 README 구조(H2 7개)·전환 링크·v0.1.0/v0.0.9/v0.0.8 링크·각 언어 앱 정보·요약 배지 문구.

### 테스트
- `sh tests/run-tests.sh`: **2398 체크** (v0.0.9 2153 + v0.1.0 245).

### 문서
- `README.md` + 5개 언어 README, `docs/releases/v0.1.0.md`, `docs/BENCHMARK.md`, `docs/SOURCES.md` 갱신.

## v0.0.9 — 2026-12-26

`versionCode 9` · `versionName 0.0.9` · 같은 서명키(v3-only)와 같은 8개 권한. README 6개 언어(한국어 우선).

### 새 기능 — SAF 파일로 백업 내보내기 / 파일에서 불러오기 (`BackupFiles`, `MainActivity`)
- 버스 탭 `백업 · 복원 (JSON)` 카드에 **[파일로 내보내기]** 와 **[파일에서 불러오기]** 를 추가했습니다. 기존 클립보드 **[백업 복사] · [붙여넣기 복원]** 은 그대로 유지합니다.
- 내보내기는 시스템 저장 화면(`ACTION_CREATE_DOCUMENT`)만 빌려 현재 백업 JSON을 UTF-8 파일로 쓰며 **추가 권한 0개**, 제안 파일명은 `NextStop-backup-YYYYMMDD-HHmm.json`(기기 시간대 기준)입니다. 불러오기는 시스템 문서 선택 화면(`ACTION_OPEN_DOCUMENT`)으로 고른 파일을 **최대 4MB**(`BackupFiles.MAX_FILE_BYTES`)까지 읽어 엄격한 UTF-8로 풀고, 상한을 넘으면 나머지를 읽지 않고 거절하며, UTF-8이 아닌 파일·빈 파일은 각각의 이유를 카드에 표시합니다. 읽은 JSON은 미리 검증한 뒤 기존 복원 다이얼로그(합치기/덮어쓰기)에 미리 채워 열어 흐름이 클립보드와 같습니다.
- 파일 선택 결과는 요청 코드(`REQ_SAF_EXPORT 5203` / `REQ_SAF_IMPORT 5204`)로 구분해 회전·재생성 뒤에도 이어지고, `onActivityResult`는 `alive()`·`RESULT_OK`·null URI를 확인한 뒤에만 동작하며 스트림은 try-with-resources로 닫습니다. 다이얼로그 4개·`recreate()` 2곳은 그대로입니다.
- 순수 Java `BackupFiles`: `suggestedName` · `limitLabel()`("4MB") · 상한 초과 시 조기 중단 `read(InputStream, maxBytes)` · 엄격 UTF-8 `decode`. 최악 크기 자기 백업(UTF-8 약 1.7MB)도 4MB 안에서 파일 왕복이 됩니다.
- 단축어 설정 가이드에 실제 URL 예시(`…/alight?token=<토큰>&label=%EB%85%B8%ED%8F%AC%EC%97%AD&pre=1`, `&pre=1(또는 &preMin=3)`)를 추가했습니다.

### 심층 회귀 감사에서 재현·수정한 버그 (전부 회귀 테스트)
- **`AppUpdater.readHtmlTag` 예산에 잘린 태그 반환**: 2MB 스캔 예산이 링크 태그 중간에서 끝나면 모은 조각(`v`, `v0.0`)을 태그로 돌려주던 결함을 고쳤습니다. 이제 태그를 끝내는 구분 글자(인용부호·공백·문서 끝)까지 실제로 읽었을 때만 인정합니다. 선형 시간(O(n)) 스캔도 함께 고정했습니다.
- **`BackupCodec` 깊이 상한 64 정렬**: 32였던 중첩 깊이 상한을 `AppUpdater`와 같은 `BackupCodec.MAX_DEPTH`(64)로 맞췄습니다. 깊이 64는 허용하고 65 이상(객체·배열·미완성 배열 포함)은 `bad_json`으로 거절합니다.
- **`BackupCodec` 최상위 멤버 전용 확인**: `app`·`schema`·`routes`·`rides`·`aliases`·`exportedAt`은 최상위 객체의 멤버만 읽습니다. 중첩된 `{"meta":{"app":"OtherApp","routes":[…]}}` 는 `wrong_app`으로 거절되고, 중첩된 `app:NextStop`·`routes`는 백업으로 읽히지 않습니다. 객체/배열 `app`, 객체 `routes`, 중복 키(마지막 값 우선)도 회귀 테스트로 고정했습니다.
- **`BackupCodec` 짝 없는 서로게이트 UTF-8**: 이스케이프(`\uD83D`/`\uDE00`)든 원문이든 짝 없는 서로게이트가 모든 노선 필드·별칭에서 제거되고, 올바른 서로게이트 쌍(이모지)은 유지됩니다. 적용·재열기·재내보내기 텍스트가 UTF-16 정상 형식이며 짝 없는 서로게이트 이스케이프가 남지 않습니다.

### 함께 확인한 경계 (회귀 테스트 추가)
- `BackupFiles`: 제안 파일명(UTC·Asia/Seoul 날짜 넘김·null 시간대·음수 시각·형식·길이 34), 4MB 상한(정확히 허용·+1 거절·청크 경계·상한 뒤 미읽음), 빈 파일·공백만·BOM만 → `empty`, 잘못된/잘린 UTF-8 → `bad_encoding`, null/IOException → `io`, BOM 유지·`BackupCodec.parse` 연계, 파일 왕복 바이트 동일, 최악 크기 자기 백업 < 4MB.
- `AppUpdater`: `parseReleaseJson` 깊이 64 경계·최상위 `tag_name`/`prerelease`/`draft`만 읽음·prerelease/draft 응답이 웹 폴백 없이도 `ok=false`(사유에 각각 `prerelease release`/`draft release`), `parseSha256File` 추가 경계, `pendingState`(validName=false·null 버전)·`isSafeApkName`·`cleanupStaleApks` 경로 형태 대기 이름(디렉터리 밖 불변)·유지/삭제 목록·소문자 접두 무시.
- `TriggerServer`: 헤더 바이트 정확히 `MAX_HEADER_BYTES` 200 / +1 431(본문), Content-Length 4096 200 / 4097 413 / 앞자리 0 42개 200, 유휴·본문 도중 멈춤 → 408, 폼 POST 8 + 헤더 토큰 GET 8 동시(200 또는 503·콜백=200 수·라벨 보존), HEAD `/ping` 200 본문 없음·콜백 없음, `respond` 경계(소문자 메서드·HEAD `/alight` 405·`/alight/` 404·PUT 405·공백 라벨·60 코드 포인트 절단·줄바꿈 치환·`pre`/`preMin` 범위), `utf8Line`(한국어·이모지+U+FFFD·CESU-8·과장 인코딩·잘린 3바이트·빈 문자열·null).
- `RideCountdown`: ±60분 호출/누적 상한·남은 시간보다 큰 단축은 남은 시간만큼(0 클램프)·0에서 +조정·일시정지 중 조정·0에서 재개 → ALIGHT·취소/도착 뒤 조정 0·도착 우선·정거장/분 계산 연계.
- `MainActivity`/`NextStopService` 소스 계약: SAF 버튼·캡션·요청 코드·`onActivityResult` 가드·try-with-resources·임시 필드 없음, 다이얼로그 4개/`dialog.show()` 1곳/`presentDialog` 4곳/`recreate()` 2곳 유지, 야간/주간 전환·`onDestroy` 정리·`backupNotice` 상태 저장, 매니페스트 권한 정확히 8개·저장소/문서 권한 없음, 서비스 `destroyed`/`handler`/현재 서버 가드·`onDestroy` 1회 설정·티커 재예약 조건.
- WCAG/360dp: 텍스트 18쌍 4.5:1 이상·비텍스트 7쌍 3:1 이상(라이트/다크), 무채색 배경·불투명 다이얼로그·8dp 트랙 유지, SAF 라벨 8·9자가 360dp 버튼 예산 248dp 안에 들어감.
- 6개 언어 README: H2 7개, 정확한 6개 언어 전환 링크(현재 언어 굵게), v0.0.9/v0.0.8/v0.0.7 링크·로컬 링크 해석, 각 언어 SAF 문구와 이전 기능 문구 유지.

### 테스트
- `sh tests/run-tests.sh`: **2153 체크** (v0.0.8 1861 + v0.0.9 292).

### 문서
- `README.md` + 5개 언어 README, `docs/releases/v0.0.9.md`, `docs/BENCHMARK.md`, `docs/SOURCES.md` 갱신.

## v0.0.8 — 2026-12-26

`versionCode 8` · `versionName 0.0.8` · 같은 서명키(v3-only)와 같은 8개 권한. README 6개 언어(한국어 우선).

### 새 기능 — 최근·즐겨찾기 구간 · 내 노선 빠른 검색/필터 (`QuickFilter`, `MainActivity`)
- 지하철 탭 **빠른 시작** 카드(최근 탑승·★즐겨찾기가 있을 때)에 **빠른 시작 검색** 입력칸과 범위 칩 **전체 · ★ 즐겨찾기 · 최근**을 추가했습니다. 검색어를 공백으로 나눈 모든 토큰이 **별칭 · 출발역 · 도착역 · 노선 이름** 중 어디에든 부분 일치하면 남습니다(예: `출근`, `노포`, `1호선 노포`, `2호선 주말`). 입력 중에는 목록만 다시 그려 키보드 포커스를 유지하고, 결과가 없으면 이유와 **[검색·필터 지우기]** 버튼을 보여 줍니다.
- 버스 탭 **내 노선** 카드에 **내 노선 검색** 입력칸을 추가했습니다 — **노선 번호 · 승차/하차/경유 정류장 · 유형 · 지역 · 요금 · 메모** 부분 일치(예: `1003`, `17`, `노포`, `수영`, `양산 17`). 검색 결과 수(`검색 결과 N개 · 전체 M개`)를 표시하고, 결과가 없으면 **[검색 지우기]** 버튼을 보여 줍니다.
- 두 검색어와 범위 칩 선택은 화면 재생성·회전·야간/주간 전환 뒤에도 유지됩니다(`onSaveInstanceState` → `onCreate`). 순수 Java `QuickFilter`가 NFC 정규화·대소문자 무시·토큰 AND 일치·범위 필터를 담당해 JVM 테스트로 고정했습니다.

### 심층 회귀 감사에서 재현·수정한 버그 (전부 회귀 테스트)
- **`AppUpdater.readHtmlTag` canonical 우선**: 릴리스 HTML 폴백이 문서에서 첫 `/releases/tag/…` 링크를 그대로 쓰던 것을 `<link rel="canonical" href=…>` → `<meta property="og:url" content=…>` → `<meta name="twitter:url" content=…>` → (없을 때만) 첫 링크 폴백 순으로 고쳤습니다. 태그·속성 이름 대소문자, 속성 순서, `"…"`/`'…'`/따옴표 없는 속성, 여러 rel 토큰, `>`가 든 인용 값, HTML 주석·DOCTYPE·`<?…?>` 건너뛰기를 처리하는 바이트 증분 스캐너(1~N바이트 청크 경계 안전, 4KB 초과 태그 건너뜀, 페이지 전체 미버퍼링, canonical을 찾는 즉시 중단).
- **`AppUpdater.parseSha256File` 엄격 sha256sum 형식**: 정규식으로 문서 어디든 64자리 16진수 조각을 잡던 것을 **첫 줄의 첫 토큰만** 인정하도록 바꿨습니다(둘째 줄·빈 첫 줄·파일 이름 안의 16진수·토큰 뒤 잔여 문자 거절, `sha256:` 접두·대문자·BOM·CRLF·앞 공백·공백/탭 구분 허용). `expectedSha`·`reconcileSha`가 이 파서를 씁니다.
- **`AppUpdater` 오래된·손상 APK 정리**: `pendingState`에 `intact` 검사(5인자)를 추가하고 `isIntactApk(File)`(22바이트 미만·ZIP 헤더 아님·`AndroidManifest.xml`/`classes.dex` 누락·0바이트 항목·잘린 ZIP 거절)과 `cleanupStaleApks(dir, pendingName, currentVersion)`를 넣었습니다. `UpdateCenter.pendingApk`는 손상된 기록 파일·이미 설치된 버전·지난 APK를 지우고, 쓸 수 있는 대기 APK만 남기며 나머지 `NextStop-*.apk` 찌꺼기를 정리합니다(`.part`는 진행 중 저장과 경합하므로 건드리지 않음).
- **`BackupCodec` / `BusRoute` / `RouteCodec` 짝 없는 서로게이트**: 백업 JSON의 `\uD800` 같은 짝 없는 서로게이트가 저장(`RouteCodec.enc`)에서 `?`로 바뀌어 왕복이 깨지던 것을 복원 파싱·노선 생성·퍼센트 인코딩에서 짝 없는 서로게이트를 버려 고쳤습니다(올바른 서로게이트 쌍·이모지는 유지).
- **`MainActivity` 야간/주간 전환 시 다이얼로그 팔레트**: `uiMode` 변경은 `onConfigurationChanged`에서 다시 그리는데, 열려 있던 다이얼로그는 옛 팔레트로 그려져 있던 것을 팔레트가 바뀔 때만 닫도록 고쳤습니다(`lastDark`). 회전만으로는 다이얼로그·입력을 유지하고 재생성·`recreate()`는 하지 않습니다.

### 함께 확인한 경계 (회귀 테스트 추가)
- `QuickFilter`: 별칭·역·노선·다중 토큰·NFD 한글·범위 3종·잘못된 범위·null 안전; 저장 노선 번호·정류장·경유지·유형·요금·메모·지역 부분 일치.
- `AppUpdater.readHtmlTag`: 우선순위 4단계, 속성 순서·인용 3종·대소문자·여러 rel·주석/DOCTYPE·4KB 초과 태그, 모든 바이트 경계 분할, `maxBytes` 예산, `fetchLatestTag` HTTP 스텁. `parseSha256File` 24개 경계.
- `isIntactApk` 9종(정상·dex/매니페스트 누락·0바이트 dex·비ZIP·0바이트·잘림·null/없음/디렉터리), `pendingState(intact)`, `cleanupStaleApks`(유지/삭제 목록·멱등·손상 대기·설치된 버전·없는 디렉터리).
- `BackupCodec`/`RideBook`/`RouteStore`: 100노선+50중복 덮어쓰기(100 추가·50 건너뜀)·재열기 100·가득 찬 저장소 합치기(150 건너뜀)·300개 파싱 상한(10 건너뜀+10초과분 200 건너뜀)·깊이 32/33/20만 중첩 JSON(빠른 거절)·짝 없는 서로게이트 제거 후 저장/재열기/내보내기 바이트 동일·고정/최근/별칭 상한과 오래된 항목 거절.
- `TriggerServer`: 16 `/alight` + 8 `/ping` + 4 `HEAD /ping` 동시 혼합(전부 200 또는 503, HEAD 본문 없음, 콜백=200 수), `HEAD /alight` 405·`HEAD` 404/413 본문 없음·`HEAD /ping` Content-Length, 8스레드 동시 `start()`(같은 포트·accept 스레드 1개), 트래픽 중 `stopAsync()`→같은 포트 `start()` 5회, `utf8Line` 이모지·잘못된 바이트·null.
- `MainActivity` 소스 계약: 검색 UI·빈 상태, 상태 23키 저장/복원, `configChanges`의 `uiMode|orientation|screenSize`, `onConfigurationChanged` 재생성 없음·팔레트 변경 시 다이얼로그 닫기, 재생성 뒤 업데이트 진행 상태 인계, 다이얼로그 4개·`dialog.show()` 1곳·`onDestroy` 정리 유지, `recreate()` 2곳.
- WCAG 대비: 텍스트 9쌍(선택 칸·배경·카드 표면·경고 컨테이너) 4.5:1, 비텍스트 7쌍(선택 칩 테두리·주요 버튼·슬라이더 트랙) 3:1 — 라이트/다크 모두.
- 6개 언어 README: H2 7개 구조, v0.0.8/v0.0.7/v0.0.6 릴리스 노트 링크(구 v0.0.5 링크 없음), 로컬 링크 해석, 각 언어 검색 기능 문구.

### 테스트
- `sh tests/run-tests.sh`: **1861 체크** (v0.0.7 1571 + v0.0.8 290).

### 문서
- `README.md` + 5개 언어 README, `docs/releases/v0.0.8.md`, `docs/BENCHMARK.md`, `docs/SOURCES.md` 갱신.

## v0.0.7 — 2026-12-26

`versionCode 7` · `versionName 0.0.7` · 같은 서명키(v3-only)와 같은 8개 권한. README 6개 언어(한국어 우선).

### 새 기능 — iPhone 단축어 자동화 URL 도우미 (`UrlBuilder`, `MainActivity`)
- 연동·설정의 `ADDRESS · TOKEN` 카드에 **단축어 URL 도우미** 추가: 최근·즐겨찾기 구간 또는 저장한 버스 노선의 **하차 지점 빠른 선택** 칩(최대 8개)과 **미리 알림 선택지**(`없음 · 1정거장 전 · 2정거장 전 · 3정거장 전 · 3분 전 · 5분 전 · 10분 전`)를 고르면, 주소별 URL 행이 `&pre=` / `&preMin=`까지 포함한 **완성된 웹훅 URL**을 미리 보여 주고 [URL 복사]로 같은 URL을 복사한다. 라벨·미리 알림 선택은 화면 재생성 뒤에도 유지되고, 요약 캡션(`라벨: … · 미리 알림: …`)이 입력·선택을 따라간다.
- 순수 Java `UrlBuilder.PRE_OPTION_STOPS/MINUTES` · `preOptionLabel(int)` · `triggerUrlForOption(host, port, token, label, option)`로 선택지·URL 규칙을 단위 테스트한다(범위 밖 선택지는 "없음"과 같음, IPv6 대괄호·한글/`&` 라벨은 기존 인코더 그대로).

### 심층 감사에서 재현·수정한 버그 (전부 회귀 테스트)
- **`MainActivity` 다이얼로그 누수·겹침**: 다이얼로그 4개가 각자 `dialog.show()`로 열려 이전 다이얼로그를 닫지 않고 `onDestroy`에서도 정리하지 않았다 → `presentDialog(Dialog)` 하나로 모아 새 다이얼로그를 열 때 이전 것을 닫고(`activeDialog`), dismiss 리스너로 참조를 지우며, `onDestroy`의 `dismissActiveDialog()`로 창 누수(WindowLeaked)를 막았다. 버튼 콜백은 `alive()` 가드 뒤에만 실행한다.
- **`MainActivity` 지연 렌더 콜백 누수**: 10곳의 `main.postDelayed(this::render, …)`가 `onDestroy`에서 제거되지 않아 파괴된 Activity를 붙잡았다 → `alive()` 가드가 있는 `postRender(long)`로 통일하고 `onDestroy`에서 `main.removeCallbacksAndMessages(null)`로 전부 제거. 연결 테스트 작업 스레드 결과도 `runOnUiThread` 대신 `main.post` + `alive()` 가드로 올린다.
- **`NextStopService` 늦은 서버 콜백**: 서버 연결 스레드가 `stopAsync`/재시작/`onDestroy` 뒤에 콜백을 부르면 파괴된 서비스에서 알림이 울릴 수 있었다 → `destroyed` 플래그와 `server != self[0]` 검사, `handler` null 검사로 가드하고 `server` 필드를 `start()` 전에 지정해 시작 직후 콜백 경합도 닫았다.
- **`AppUpdater` HTML 태그 청크 경계**: 200 HTML 릴리스 페이지를 `readText`로 통째로 읽고 `indexOf`하던 경로를 **바이트 증분 스캐너 `readHtmlTag(InputStream, maxBytes)`**로 교체했다. 1바이트부터 N바이트까지 임의 청크에서 마커(`/releases/tag/`)와 태그가 잘리지 않으며(페이지의 모든 바이트 경계 분할 전수 테스트), 빈 태그·64자 초과 태그는 건너뛰고 겹치는 `/releases/releases/tag/…` 접두도 KMP 실패 함수로 놓치지 않는다. 페이지 전체를 메모리에 올리지 않고 태그를 찾는 즉시 멈춘다. `parseReleaseJson`의 JSON 파서에는 중첩 깊이 64 제한을 추가해 깊은 `[[[…` 응답이 `StackOverflowError`를 내지 않게 했다.
- **`BackupCodec` 자기 백업이 자기 상한에 막힘**: 앱 상한을 꽉 채운 합법적인 내보내기(노선 100개 × 경유지 60개 × 80자 + 메모 500자 = 약 567,349자)가 256KB 상한 때문에 자기 export인데도 `too_large`로 거절됐다 → `MAX_CHARS`를 **2MB**로 올리고 `limitLabel()`("2MB")을 화면 문구에 사용했다. 최대 크기 export → parse → 덮어쓰기 → 재내보내기가 **바이트 단위로 동일**함을 회귀 테스트로 고정했다.
- **백업 안 중복·상한 초과 보고**: `BackupCodec.apply`가 같은 구간·별칭 항목을 중복으로 세어 반영 개수를 부풀리고, 덮어쓰기에서 건너뛴 항목을 안내하지 않았다 → 적용한 고유 구간·별칭 키만 세고, 덮어쓰기·합치기 메시지에 건너뜀(중복·한도 초과) 개수를 표시한다.
- **`RideBook.importRide` 상한 밖으로 밀려 사라진 구간을 반영으로 셈**: 최근 4개가 가득 찬 상태에서 더 오래된 구간을 가져오면 `trim()`이 바로 지우는데도 `true`를 돌려줬다 → trim 뒤 실제로 남아 있는지 확인해 반환한다. `importAlias`도 저장된 값이 일치할 때만 `true`.
- **`TriggerServer` 긴 요청 줄 431 응답 본문 누락**: 요청 줄이 16KB를 넘을 때 `writeResponse(..., false)`로 GET 응답에서도 본문을 빼 `Content-Length`와 본문이 어긋났다 → 요청 줄이 `HEAD `인지 먼저 보고 HEAD만 본문을 생략한다(GET은 `header_too_large` JSON 본문 포함).
- **`TriggerServer` 잘못된 포트 소켓 누수**: `new TriggerServer(70000 또는 -1, …).start()`가 `InetSocketAddress` 생성 중 `IllegalArgumentException`으로 빠져나가며 `ServerSocket`을 닫지 않았다 → `start()` 첫머리에서 `IOException("invalid port …")`로 거절.
- **`TriggerServer.utf8Line` U+FFFD 오판**: 디코딩 결과에 `\uFFFD`가 있으면 원문 바이트로 되돌리던 코드 때문에, **정상 UTF-8이 실제 U+FFFD를 담은** 요청 줄·헤더가 깨진 글자로 남았다 → 엄격한 `CharsetDecoder`(REPORT)로 바꿔 유효한 UTF-8은 그대로, 잘못된 바이트만 원문 유지.
- **노선 입력이 백업 필드 상한과 불일치**: 내 노선 폼은 메모·경유지 길이 제한이 없어 저장하면 자기 백업 복원의 상한(메모 500·경유 60×80·요금 120·노선번호 40·유형 30)과 어긋났다 → 폼 저장 시 같은 상한으로 검증하고 사유를 보여 준다.

### 함께 확인한 경계 (회귀 테스트 추가)
- `TriggerServer`: 14개 동시 `/alight` 전부 200 + 콜백 14개(라벨 전부 보존), 동시 요청 뒤 `/ping` 정상; 요청 줄 초과 GET/HEAD·헤더 초과 GET/HEAD의 431 본문 유무; 포트 70000/-1/65536 거절; 정상 UTF-8 U+FFFD 디코딩.
- `AppUpdater`: 청크 크기 1·2·3·4·5·7·11·13·64·1024와 **모든 바이트 경계 분할**, 상대 href·`/` 구분자·빈 태그·80자 초과 태그·겹치는 접두·maxBytes 초과·빈 입력, 청크 전송 200 HTML에서 `fetchLatestTag` 태그 추출, 깊이 500/100 중첩 JSON 거절.
- `BackupCodec`/`RideBook`: 최대 크기(100노선×60경유지×80자+메모 500) 왕복 바이트 동일, 이모지 경유지 UTF-16 정상, 덮어쓰기 중복 노선 건너뜀 보고, 상한 밖 구간 `importRide` 거절·합치기 메시지, 중복 구간/별칭 1개로 집계·고정 OR·최대 시각·마지막 별칭, 별칭 16개 상한 유지.
- `MainActivity`·`NextStopService` 소스 계약: 다이얼로그 4곳 모두 `presentDialog`, `dialog.show()` 1곳(헬퍼 내부), `activeDialog` dismiss 리스너, `onDestroy` 정리, `postRender` alive 가드, 서버 콜백 `destroyed`/현재 서버 검사, `server = s`가 `start()`보다 먼저.
- 360dp: 미리 알림 칩 7개는 가로 스크롤 행이라 폭 예산을 넘지 않고 기존 `choiceChip` 색 대비를 그대로 쓴다. 6개 언어 README 구조(H2 7개)·로컬 링크·v0.0.7/v0.0.6 링크·2MB·도우미 문구 일치.

### 테스트
- `sh tests/run-tests.sh`: **1571 체크** (v0.0.6 1429 + v0.0.7 142).

### 문서
- `README.md` + 5개 언어 README, `docs/releases/v0.0.7.md`, `docs/BENCHMARK.md`, `docs/SOURCES.md` 갱신.

## v0.0.6 — 2026-12-26

`versionCode 6` · `versionName 0.0.6` · 같은 서명키(v3-only)와 같은 8개 권한. README 6개 언어(한국어 우선).

### 새 기능 — 내 노선 · 즐겨찾기 · 별칭 JSON 백업 / 붙여넣기 복원 (`BackupCodec`, `RideBook`, `MainActivity`)
- 버스 탭 `MY ROUTES` 섹션의 **백업 · 복원 (JSON)** 카드: **[백업 복사]**로 내 노선·최근 탑승/즐겨찾기 구간·구간 별칭을 하나의 JSON(`schema 1`, `app: NextStop`, `exportedAt`)으로 클립보드에 복사, **[붙여넣기 복원]**으로 붙여넣은 JSON을 **합치기**(중복 노선 건너뜀, 구간은 고정 OR·최근 시각 최댓값, 별칭 갱신) 또는 **덮어쓰기**(확인 다이얼로그 뒤 전체 교체)로 복원.
- 상세 오류 안내: 빈 입력, 256KB 초과(현재 자릿수·상한), JSON 구문 오류 위치, 최상위 객체 아님, 다른 앱(`app` 불일치·누락), `schema` 없음·비숫자·범위 밖, **더 새 schema는 업데이트 안내**, 섹션이 배열이 아님, 항목별 건너뜀 개수와 예시 이유.
- 방어: UTF-8 BOM·앞뒤 공백 무시, 길이 상한 256KB, JSON 중첩 32 제한, 잘못된 항목(승차/하차 누락·동일 정류장·없는 노선/역·빈 별칭) 건너뜀, 안전하지 않은 노선 id는 새 id, 긴 문자열은 코드 포인트 경계로 자름(메모 500·정류장 60×80·요금 120), `estMinutes` 1~600·`alertBefore` 0~9, 가져온 노선은 `curated=false`.
- `RideBook`: `aliases()`(내보내기용 목록)·`aliasCount()`·`clearAll()`·`importRide()`(고정 OR·최근 시각 최댓값)·`importAlias()`. `RouteStore` 상한(100)·`RideBook` 상한(최근 4·즐겨찾기 4·별칭 16) 그대로 적용.
- 다이얼로그는 기존처럼 불투명 Liquid Glass이며 복원 결과(반영·건너뜀 수)를 카드에 표시하고 화면 재생성 뒤에도 남긴다.

### 심층 감사에서 재현·수정한 버그 (전부 회귀 테스트)
- **TriggerServer 31자리 이상 `Content-Length`**: 숫자 길이 상한 30 때문에 400으로 처리되던 것을 본문 상한 초과 **413 `body_too_large`**로 통일(21자리와 같은 규칙).
- **TriggerServer 인코딩 없는 한글 `label` 깨짐**: 요청 줄을 바이트 1:1로 읽어, 퍼센트 인코딩 없이 보낸 UTF-8 `?label=서면역`이 `ì„œë©´ì—­`처럼 깨지던 것을 `utf8Line()`(유효 UTF-8만 재해석, 아니면 원문 유지)으로 고쳤다. 요청 줄·헤더 모두 적용.
- **TriggerServer `HEAD` 응답 본문**: `HEAD /ping`·오류 응답에 본문까지 보내던 것을 `Content-Length`만 남기고 본문 없이 응답하도록 수정.
- **RideBook 별칭 로드 상한 누락**: 손상·복제된 `rides_v1_alias`에 16개를 넘는 별칭이 있으면 모두 읽히던 것을 최신 16개만 유지(오래된 것부터 버림).
- **NextStopService `TRIP_START` 분 상한**: 서비스 진입부(`startTripInternal`)에 1~600분 상한 적용(정적 `startTrip()`과 동일).
- **UpdateCenter 예기치 못한 확인 실패 미기록**: 바깥 `catch (Throwable)` 경로가 `last_check_ms`·`last_ok`·`last_error`를 기록하지 않아 매 실행마다 자동 확인이 다시 돌던 것을 실패 기록으로 수정.
- **AppUpdater 사전 릴리스 응답**: `/releases/latest`가 `prerelease: true`를 돌려주면 받아들이지 않고 웹 태그 폴백으로 넘기도록 수정(`draft`와 같은 규칙).

### 함께 확인한 경계 (회귀 테스트 추가)
- `RideCountdown`: 미리 알림 임계 ±1ms, 정확히 0ms 도착, 일시정지/재개 2회 연속, 이중 일시정지, 취소 뒤 틱·재개 무시와 재시작, 도착 뒤 정지/재개/조정 무시, 남은 시간 0에서의 ±조정, 누적 ±60분 상한 뒤집기(+60→−60→+60), 일시정지 중 남은 시간보다 큰 음수 조정의 0 고정.
- 채널: `ensureChannels`가 `onCreate`·`onStartCommand`·`fire`·`preAlert`에서 불리고 무음 채널은 소리 없음, 채널 ID 상수 일치.
- `TriggerServer`: 40자리·31자리 `Content-Length` 413, 원문 UTF-8 label 왕복, 16KB 초과 UTF-8 헤더 431, `pre`/`preMin` 범위(1~9 / 1~60)와 개행 주입 거부, 쿼리 우선.
- `AppUpdater`: 63·65자리·비hex `.sha256` 거절, 대문자·`sha256:` 접두 허용, API 다이제스트 불량 시 `.sha256` 폴백, **512KB 초과 200 HTML 릴리스 페이지** 태그 폴백, `pendingState` 7분기.
- 데이터: 7개 노선 표정 속도·전 구간 추정, **모든 환승 표시의 대칭·역 존재 전수 검사**, 양산선·2호선 양산중앙 **2026-12-31** 일관성, 노포→양산시내 직통 시외버스 없음 안내 카드 유일성과 문구.
- 대비(WCAG) 10쌍(4.5:1) + 비텍스트 3쌍(3:1) 추가 검사, 360dp 백업 카드·복원 다이얼로그 폭 예산.

### 테스트
- `sh tests/run-tests.sh`: **1429 체크**. v0.0.5 1155 + v0.0.6 추가.

### 문서
- `README.md` + 5개 언어 README, `docs/releases/v0.0.6.md`, `docs/BENCHMARK.md`, `docs/SOURCES.md` 갱신.

## v0.0.5 — 2026-12-26

`versionCode 5` · `versionName 0.0.5` · 같은 서명키(v3-only)와 같은 8개 권한. README 6개 언어(한국어 우선).

### 새 기능 1 — 카운트다운 ±1분/±2분 실시간 미세 조정 (`RideCountdown.adjust`, `NextStopService`, `MainActivity`)
- 진행 중 **하차 카운트다운** 카드에 **[−2분] [−1분] [+1분] [+2분]** 버튼(가로 스크롤 행 — 360dp에서도 잘리지 않음). 출발이 지연되면 연장, 조기 도착하면 단축한다.
- 남은 시간·도착 예정 HH:MM·남은 정거장 수·진행률이 곧바로 보정된다. 일시정지 중에도 조정할 수 있고 재개하면 보정된 남은 시간부터 이어서 센다.
- 순수 Java 상태 기계 `RideCountdown.adjust(now, deltaMs)`: 원래 구간 예상 `totalMs()`는 유지하고 남은 시간에만 누적 보정(±60분 상한, 서비스 호출당 ±30분, 남은 시간은 0 아래로 가지 않음). 0이 되면 다음 틱에서 도착 판정 — 취소·도착 뒤에는 무시.
- 서비스 `ACTION_TRIP_ADJUST` · `adjustTrip(Context, int)`는 진행 중 카운트다운이 없으면 서비스를 깨우지 않는다(정적 `trip == null` 가드, v0.0.4 규칙 유지).

### 새 기능 2 — 웹훅 연결 테스트 강화 (주소별 `[테스트]` · 모든 주소 테스트, 백그라운드 스레드)
- 연동·설정 → `ADDRESS · TOKEN`의 **주소 행마다 [테스트] 버튼**을 추가해 그 주소:포트로 `/ping`을 실제로 보내 `200 OK`를 확인한다. `SHORTCUTS GUIDE` 버튼은 **[모든 주소 연결 테스트]**(LAN + 127.0.0.1)로 바꿔 성공한 주소를 나열한다.
- **실기기 결함 수정**: 이전에는 버튼 클릭 핸들러(메인 스레드)에서 `TriggerServer.probe()`를 바로 호출했다. Android(targetSdk 11+)는 메인 스레드 소켓 연결을 `NetworkOnMainThreadException`으로 막고 `probe()`가 그 `RuntimeException`을 -1로 바꾸므로 **실기기에서 연결 테스트가 항상 “응답 없음”으로 나오던** 문제를 작업 스레드(`probeHostsAsync`)에서 확인하고 결과만 UI 스레드로 알리도록 고쳤다.

### 심층 감사에서 고친 버그 (재현 + 회귀 테스트)
- **NextStopService 도착 직후 연속 재시작 경합**: 도착(ALIGHT) 틱이 부른 `stopSelf()`가 곧바로 들어온 새 `TRIP_START`까지 꺼 버려 `onDestroy()`가 새 카운트다운을 지울 수 있던 경합 → `lastStartId`를 기록해 `stopSelf(lastStartId)`로만 정지한다. 같은 틱·`onStartCommand`는 매번 마지막 startId를 갱신한다.
- **TriggerServer 옛 accept 스레드 잔존**: `stopAsync()` 뒤 `start()`로 재시작하면 예전 accept 스레드가 필드의 새 `ServerSocket`을 다시 읽어 새 소켓에서 함께 `accept()`하던 경합 → accept 스레드가 자신의 `ServerSocket` 인스턴스에 묶이고 `serverSocket == ss`일 때만 돈다.
- **TriggerServer 중지·수락 등록 경합**: `accept()` 뒤 `connections` 등록과 `stopAsync()`가 다른 잠금으로 움직여 중지 직후 연결이 남을 수 있던 것을 같은 잠금(`synchronized(this)`)으로 막았다.
- **TriggerServer 손상 `Content-Length`**: `abc`·`-5`·30자리 넘침이 조용히 0으로 처리되던 것을 ASCII 숫자만 허용(아니면 400 `bad_request`), 본문 상한 초과·자릿수 넘침은 413 `body_too_large`로 고쳤다. `Content-Length`보다 짧은 잘린 본문도 400이다.
- **TriggerServer 느린 헤더 타임아웃**: 소켓 타임아웃(3초) 시 말없이 끊던 것을 `408 Request Timeout` JSON 응답으로 바꿨다.
- **TriggerServer 토큰 헤더**: `respond()`에 직접 넘기는 헤더 맵도 이름 대소문자·앞뒤 공백을 무시하고, `Authorization`의 `Bearer` 뒤 공백·탭 여러 개를 허용한다(구분자 없는 `Bearer<토큰>`은 거절).
- **TriggerServer 라벨 정리**: 60글자 자르기가 이모지(서로게이트 쌍) 한가운데를 자를 수 있던 것을 코드 포인트 단위로 바꾸고, 줄바꿈 외 제어 문자(탭·NUL 등)를 제거한다.
- **UrlBuilder IPv6 주소**: `hostForUrl()`이 콜론 포함 IPv6 리터럴을 `[ ]`로 감싸고 링크 로컬 영역 ID의 `%`를 `%25`로 바꾼다. `triggerUrl`·`pingUrl`·`TriggerServer.probe`가 같이 쓴다. IPv4 URL은 그대로다.
- **AlightSettings.parsePort**: `Integer.parseInt`가 통과시키던 `+8765`·전각 숫자(`８７６５`)·아랍어 숫자까지 포트로 받던 것을 0~9 ASCII 숫자(최대 5자)만 허용으로 고쳤다.
- **RideBook 별칭 정리**: 앞뒤 공백을 먼저 자른 뒤 16코드 포인트를 채워 앞 공백이 글자 예산을 먹지 않고, 짝 없는 서로게이트를 버려 저장 UTF-8이 깨지지 않는다. `|`·줄바꿈 주입은 퍼센트 인코딩으로 4필드 한 줄 안에 머문다(테스트로 고정).
- **RideBook 별칭 손상 백업**: `rides_v1_alias`가 비어 있지 않은데 해석할 수 있는 별칭이 하나도 없으면 원문을 `rides_v1_alias_backup`에 보관한다(구간 기록의 `rides_v1_backup`과 같은 규칙, `aliasBackupRaw()`).
- **RideBook 별칭 상한 갱신**: 오래된 별칭을 수정해도 LinkedHashMap 순서가 그대로여서 상한(16개)을 넘을 때 먼저 지워지던 것을, 수정한 별칭을 끝으로 옮겨 “가장 최근에 손댄 별칭”으로 세게 했다.
- **RouteStore 최대 개수 경계**: 저장 노선을 100개(`MAX_ROUTES`)로 제한한다. 101번째 `add()`는 null, `isFull()` 제공, 100개가 넘는 저장소는 읽을 때 앞 100개만 유지한다. UI는 “이미 저장된 노선”과 “최대 100개”를 구분해 안내한다.
- **AppUpdater 이모지 경계 요약**: `summarizeBody()`가 잘라낼 경계가 서로게이트 쌍 한가운데면 쌍을 버리고 `…`를 붙인다.
- **AppUpdater 초안(draft) 릴리스 거부**: `/releases/latest` 응답에 `draft: true`가 오면 API 결과를 받아들이지 않고 웹 태그 폴백으로 넘어간다.
- **AppUpdater HTTP 캐시 방지**: 릴리스 확인·태그 폴백·APK 다운로드 요청에 `Cache-Control: no-cache`와 `setUseCaches(false)`를 넣어 중간 캐시가 옛 “최신” 응답을 돌려주지 않게 했다.

### 테스트
- `sh tests/run-tests.sh`: **1155 체크** (v0.0.4 1027 + v0.0.5 추가). `RideCountdown.adjust` 전 구간(연장·단축·일시정지·취소/도착 후 무시·상한·미리 알림 전환), 실소켓 Content-Length 400/413·잘린 본문 400·느린 헤더 408·24 동시 `/ping`·재시작 accept 스레드 1개, IPv6 URL·엄격 포트, 별칭 주입/백업/상한/이모지, RouteStore 100개 경계, AppUpdater 초안 거부·no-cache·이모지 요약, 6개 언어 README 구조·로컬 링크·v0.0.5 링크 포함.

### 문서
- `README.md` + 5개 언어 README, `docs/releases/v0.0.5.md`, `docs/BENCHMARK.md`, `docs/SOURCES.md` 갱신.

## v0.0.4 — 2026-12-26

`versionCode 4` · `versionName 0.0.4` · 같은 서명키(v3-only)와 같은 8개 권한. README 6개 언어(한국어 우선).

### 새 기능 1 — 도착 진동 패턴 선택 (`VibrationChoice`, `AlightRunner`, `AlightSettings`)
- 하차 시점 진동을 4가지 중 고른다: **기본**(`0,420,160,420` — v0.0.1부터의 진동 2번 그대로) · **강하게**(0.5초씩 3번) · **길게**(0.9초 1번) · **짧게**(0.2초 1번).
- 연동·설정 → `ALERT` 카드의 **"도착 진동 패턴"** 2×2 선택 칸(360dp에서도 선택 배지까지 들어감)에서 고르고 `settings`의 `vibrate_pattern`에 저장. 모르는 저장값은 기본.
- `AlightRunner.vibrate()`가 `VibrationEffect.createWaveform(pattern, -1)`로 선택한 파형을 울린다. 미리 알림 진동(짧게 260ms)은 그대로.
- 벤치마크: 하차벨의 커스텀 진동 패턴, 이어폰 위치 알림의 진동 세기(약하게·보통·강하게), 꼬끼오 알람의 단계적 알람 → 4개 선택지로 간단히 반영.

### 새 기능 2 — 구간 별칭 (`RideBook`, `MainActivity`)
- **빠른 시작**의 최근·★즐겨찾기·추천 프리셋 행에 **[✎ 별칭]** 버튼. 별칭(예: `출근길`)이 제목이 되고 메타 줄에 원래 구간이 남는다.
- 세 번째 불투명 Liquid Glass 다이얼로그(입력칸 + [별칭 지우기] [취소] [저장]).
- 전용 키 `rides_v1_alias`(줄당 `lineId|from|to|alias` 4필드, 퍼센트 인코딩). 기존 `rides_v1` 5필드 형식은 그대로라 v0.0.3 저장과 완전 호환.
- 최대 16글자(코드 포인트 — 이모지는 1글자), 최대 16개(넘으면 oldest 정리). 줄바꿈·탭→공백, 제어 문자 제거, 빈 값이면 삭제. 손상 별칭 줄은 무시.

### 감사에서 고친 버그 (재현 + 회귀 테스트)
- **RideCountdown 일시정지 중 이벤트**: 서비스 티커가 정지 중에도 `tick()`을 불러 미리 알림 구간·0초에서 멈춰 있으면 `PRE_ALERT`/`ALIGHT`가 울렸다 → `tick()`은 `running`일 때만 이벤트.
- **MediaPause 상태 잔존·포커스 누수**: `pause(false)` 후에도 `keyPaused`가 남아 `confirmPausedAfterKey`가 포커스를 잡았다 → `pause()` 시작 시 초기화·기존 포커스 반납. `AndroidMediaOutput.requestTransientFocus`도 기존 포커스를 먼저 반납.
- **TriggerServer 같은 포트 재시작 `BindException`(간헐)**: `stopAsync()`가 활성 연결 소켓을 남겨 느린 클라이언트가 포트를 잡고 있었다 → 활성 연결도 닫고 `start()`가 지정 포트일 때 최대 4회(40ms) 재시도. 느린 클라이언트를 붙인 채 재시작 5/5 성공.
- **TriggerServer 헤더 토큰**: `X-NextStop-Token` · `Authorization: Bearer`(대소문자·공백 허용) 지원. 쿼리 → 본문 → 헤더 순, 빈 토큰은 다음 출처로 폴백.
- **TriggerServer `pre`/`preMin` 주입**: 줄바꿈·임의 문자가 알림 문구에 들어가던 것을 1~9 / 1~60 ASCII 숫자만 허용으로 수정.
- **TriggerServer 중복 `Content-Length`**: 값이 다른 두 헤더는 400 `bad_request`(요청 밀수 차단), 같은 값은 무시. 헤더 바이트에 CRLF 2바이트 포함.
- **RouteStore id 충돌**: 쓰고 있는 id로 다른 노선을 add하면 재시작 때 하나가 사라지던 것 → 충돌 시 `newId()` 발급.
- **RouteCodec 필드 수**: 13필드 이상도 받던 것을 정확히 12필드만 허용.
- **AppUpdater 사전 릴리스 비교**: `beta.2` > `beta.10`으로 나오던 문자열 비교를 시맨틱 버전 숫자 비교로(`alpha < alpha.1`, `alpha.1 < alpha.beta`, `+build` 무시).
- **시외버스 출발 직후 미리 알림**: `stopsBetween()==1`인 노포→석계 · 양산→해운대 시외버스가 첫 틱에 PRE_ALERT → `AlightSettings.preAlertPlan`이 stops≤1이면 분 단위(최소 2분)로 대체. 나머지 12개 버스 노선은 그대로.
- **NextStopService 불필요한 포그라운드 시작**: 진행 중 카운트다운이 없을 때 `pauseTrip/resumeTrip/cancelTrip`이 서비스를 깨우지 않는다.
- **RideBook 시계 역행**: 같은 구간 재기록 시 `lastAt`이 뒤로 가지 않게 최댓값 유지.
- **비텍스트 대비 3:1 (WCAG 1.4.11)**: 다크 `op_choice_stroke` `#5A6A80 → #62748C`(2.90 → 3.35), 라이트 `op_slider_track` `#8C9DB1 → #788BA1`(2.77 → 3.50), 다크 `op_slider_track` `#55657A → #5F7087`(2.99 → 3.52).

### 테스트
- `sh tests/run-tests.sh`: **1027 체크** (v0.0.3 844 + v0.0.4 183). 6개 언어 README 구조/로컬 링크, 로컬 HTTP 서버 403→302 폴백 왕복, `storeVerifiedApk` 왕복·실패 시 이전 APK 보존, 실소켓 헤더 토큰·같은 포트 재시작 포함.

### 문서
- `README.md` + 5개 언어 README, `docs/releases/v0.0.4.md`, `docs/BENCHMARK.md`, `docs/SOURCES.md` 갱신.

## v0.0.3 — 2026-12-26

`versionCode 3` · `versionName 0.0.3` · 같은 서명키(v3-only)와 같은 8개 권한. README 6개 언어(한국어 우선).

### 노선별 표정 속도 보정 (`MetroData`)
- 모든 노선에 0.55 km/분을 똑같이 적용하던 것을 노선별 평균 표정 속도로 바꿨다.
  1호선 `0.52` · 2호선 `0.51` · 3호선 `0.50` · 4호선 `0.52` · 동해선 `0.84` · 김해경전철 `0.60` · 양산선 `0.50` km/분
  (기준: 1호선 다대포해수욕장→부산역 ≈38분, 동해선 부전→태화강 76분, 양산선 노포→북정 ≈25분, 김해경전철 표정속도 38 km/h 이상).
- 동해선 부전→태화강 116분 → **76분**, 양산선 노포→북정 **25분**, 노포→양산중앙 **19분**.
- 구간 선택 카드: "예상 시간은 ○호선 평균 X.XXkm/분 기준 근사치이며 환승·대기 시간은 포함하지 않습니다."

### 환승역 안내 (`MetroData.transferNote`)
- 노선을 갈아타는 구간은 한 노선 예상 시간으로 계산하지 않는다(같은 노선 구간만).
- 승차역·하차역이 환승역이면 구간 선택 카드에 안내를 붙인다 — 서면(1↔2), 덕천(2↔3), 미남(3↔4), 연산(1↔3),
  벡스코(2↔동해선), 사상(2↔김해경전철), 대저(3↔김해경전철), 부전·교대(1↔동해선), 거제(3↔동해선), 수영(2↔3),
  동래(1↔4), 노포(1↔양산선), 양산중앙(2↔양산선).
- 양산선 노포↔양산중앙: "노포(양산선 ↔ 1호선) · 양산중앙(양산선 ↔ 2호선) — 노포·양산중앙은 개찰구를 통과하지 않고 환승 (2026-12-31 개통 예정)".
- 빠른 시작 양산선 메타에 "노포(1호선)·양산중앙(2호선) 환승" 표시.

### 버스 대표 노선 검색 (`BusData.search`)
- 버스 탭 `CURATED`에 노선 번호·정류장 검색 입력칸 추가(예: 17, 노포, 통도사). 지역 칩과 함께 동작,
  노선 번호·유형·승차/하차/경유 정류장·요금·메모 부분 일치(대소문자 무시), 입력 중 목록만 갱신, `busQuery` 재생성 보존.

### 알림 소리 켜기/끄기 (`AlightSettings`, `AlightRunner`)
- 하차 알림 동작에 "알림 소리" 스위치(기본 켜짐) 추가. 끄면 무음 채널 `nextstop_alerts_quiet`
  (`setSound(null, null)`)로 게시해 소리 없이 진동·팝업만 사용한다. 기존 영상 정지·진동·팝업 스위치와 독립.

### 감사에서 고친 버그 (재현 + 회귀 테스트)
- **TriggerServer 16 연결 포화**: 17번째 연결을 그냥 끊던 것을 `503 Service Unavailable`
  `{"ok":false,"error":"too_many_connections"}` 응답 후 닫도록 고쳤다. 슬롯이 풀리면 `/ping` 200 복귀.
- **상수 시간 토큰 비교**: 자체 루프를 `MessageDigest.isEqual`로 교체(길이 차이 누수 제거).
- **요청 줄 길이 제한**: 요청 줄이 16KB를 넘어도 431을 돌려주도록 보강.
- **NextStopService 단조 시계**: 시작·일시정지·재개·틱·남은 시간·포그라운드 알림이 모두
  `SystemClock.elapsedRealtime()`을 쓰는 것을 계약 테스트로 고정(벽시계는 `gpsFixAt` 표시에만).
- **RideBook**: 저장 줄은 정확히 5필드만 허용, `%FF%FE`·잘린 UTF-8 등 손상 퍼센트 인코딩은 건너뛰고 전체 손상 시
  `rides_v1_backup`에 보관. ★ 고정 해제는 최근 탑승 맨 앞으로(최근 4개가 차 있어도 사라지지 않음).
  같은 구간 재기록은 고정 유지·시각 갱신. 추천 프리셋 3개는 빈 기록에서도 유효.
- **RouteCodec/UrlBuilder**: 이스케이프되지 않은 서로게이트 쌍(이모지)을 "??"로 깨뜨리던 디코딩을 코드 포인트 단위로 고쳤다.
- **BusRoute.reversed() 전수 감사**: 내장 15개 중 왕복 시내버스 10개(부산 6 + 양산 4)만 반대 방향 가능,
  시외 4개 + 안내 1개(총 5개)는 `canReverse() == false`. 두 번 뒤집으면 원래 순서로 복귀.
- **AppUpdater/UpdatePopup**: HTML 본문의 `/releases/tag/v0.0.3" class=...` 같은 따옴표·공백에서 태그 파싱이
  멈추도록 수정, `fallbackRelease`가 `../evil`·따옴표·공백 태그를 거부, `pickApkAsset`이 다른 버전의 APK를
  대신 고르지 않음, `UpdatePopup.enabled("no")` 꺼짐 처리·시계 역행 재확인 테스트.
- **대비·좁은 화면**: 라이트 `op_text_muted` `#667180 → #5B6675`(surface_high 4.30 → 5.06),
  `op_success` `#1D7A48 → #176B3E`(컨테이너 4.59 → 5.62). 빠른 시작의 세 버튼을 가로 스크롤 행으로 감싸
  360dp·큰 글꼴에서도 잘리지 않게 함.

### 테스트
- `sh tests/run-tests.sh`: **844 체크** (v0.0.2 633 + v0.0.3 211). 6개 언어 README 구조/로컬 링크,
  360dp `NarrowLayout`, Lang 플레이스홀더, 라이트/다크 WCAG 대비 34쌍 포함.

### 문서
- `README.md` + 5개 언어 README(`README.en.md` · `README.zh-CN.md` · `README.zh-TW.md` · `README.ja.md` · `README.th.md`).
- `docs/releases/v0.0.3.md`, `docs/BENCHMARK.md`, `docs/SOURCES.md` 갱신.

## v0.0.2 — 2026-12-26

`versionCode 2` · `versionName 0.0.2` · 같은 서명키(v3-only)와 같은 8개 권한. README 6개 언어(한국어 우선).

### 빠른 시작 — 최근 탑승 · ★ 즐겨찾기 · 추천 프리셋 (`RideBook`, 지하철 탭 `RIDE` 맨 위)
- 하차 알림을 시작할 때마다 그 구간을 **최근 탑승**에 자동 기록(최신 4개, 중복은 시각만 갱신).
- ★ 버튼으로 고정(즐겨찾기, 최신 4개). 고정한 항목은 최근 기록을 지워도 남는다.
- 기록이 없으면 추천 프리셋 **노포 → 양산중앙(양산선) · 서면 → 노포(1호선) · 서면 → 해운대(2호선)**를 보여 준다.
- 항목마다 [시작] 1탭으로 바로 카운트다운 시작, [↔ 반대로]로 반대 방향 시작.
- 저장은 `rides_v1`(lineId|from|to|pinned|lastAt, 퍼센트 인코딩). 깨진 줄은 건너뛰고, 해석할 수 없는 원문은
  덮어쓰기 전에 `rides_v1_backup`에 보관하며, 저장소 예외로 앱이 죽지 않는다.

### 1탭 반대 방향 (`출발 ↔ 도착 바꾸기`)
- 지하철: 빠른 시작의 [↔ 반대로], 구간 선택 카드의 [↔ 출발·도착 바꾸기]가 승차역과 하차역을 맞바꾼다.
- 버스: 내 노선·대표 노선 카드의 [↔ 반대]가 `BusRoute.reversed()`(승차/하차·경유 순서 반전)로 바로 출발한다.
  부산/양산 시내버스(왕복 운행 확인)만 표시하고, 방향별 시간표가 다른 시외버스와 안내 카드는 제외.

### 도착 예정 시각 `HH:MM` (`ClockText`)
- 진행 중 카드: 카운트다운 옆에 "도착 예정 HH:MM"(일시정지 중에는 "일시정지 중"), 0.5초마다 갱신.
- 구간 선택 카드: "정거장 N개 · X km · 예상 M분 · 도착 예정 HH:MM".

### 감사에서 고친 버그 (PadFont/PadCTS 교훈 반영)
- **서버 재시작 경합**: 포트 저장·토큰 재생성이 `stopServer` → 300ms 뒤 `startServer`를 호출해, 그 사이
  `stopSelf()`로 서비스가 내려가면 서버가 꺼진 채 남을 수 있던 경합을 없앴다. 이제 `restartServer()`가
  한 번의 `ACTION_SERVER_ON`으로 보내고 `startServerInternal()`이 같은 포트·토큰이면 재사용, 다르면 옛 서버를
  `stopAsync()`로 내리고 새로 바인딩한다.
- **메인 스레드 블로킹**: `stopServerInternal()`이 `TriggerServer.stop()`(accept 스레드를 최대 1.5초 join)을
  부르던 것을 리스닝 소켓만 닫는 `stopAsync()`로 바꿨다. `stop()`은 기존처럼 대기한다.
- **느린 연결 격리**: 요청을 accept 스레드에서 처리해 느린 클라이언트 하나가 최대 3초 동안 다른 `/ping`·`/alight`를
  막던 문제를 연결별 데몬 스레드(최대 16개)로 해결.
- **서버 시작 실패 표시**: 포트가 사용 중이면 UI가 "시작 중…"에 머물던 것을 `serverError()`와
  "서버를 시작하지 못했습니다" 안내로 표시.
- **영상 일시정지 사후 확인**: `dispatchMediaKeyEvent()`는 반환값이 없어 정지 키를 무시하는 앱에서도
  "성공"으로 끝나 오디오 포커스 폴백이 한 번도 실행되지 않았다. 정지 키를 보낸 450ms 뒤
  `AudioManager.isMusicActive()`로 아직 소리가 나면 `MediaPause.confirmPausedAfterKey()`가 임시 오디오 포커스를
  요청하고 2.5초 뒤 반납한다.
- **노선 저장소 복구**: 읽기 예외·유형 불일치(`getAll()` 사용)·비정상 숫자·중복 노선에 안전해지고, 해석할 수 없는
  원문은 `routes_v1_backup`에 백업한 뒤 빈 목록으로 시작한다.
- **화면 재생성**: 회전·테마 변경(`recreate()`) 때 역 검색어가 사라지던 것을 `onSaveInstanceState`로 보존.
  `onConfigurationChanged`는 `recreate()` 없이 다시 그리기만 하고, 테마 버튼은 업데이트 확인·다운로드 중
  재생성을 막으며, 진행 중 업데이트는 기존 `adoptDownload`/`adoptCheck`로 이어받는다.
- **교차 확인**: 슬라이더는 PadFont v1.2.3처럼 터치 슬롭을 직접 구현할 필요 없이 플랫폼 `SeekBar`(스크롤 컨테이너
  안에서 세로 스와이프를 양보)를 쓰고 있음을 계약 테스트로 고정. 트랙은 PadCTS v1.2.3 수정이 이미 들어간
  `GlassSliderTrack`(8 dp)이며, 모든 다이얼로그(2개)가 `LiquidGlassDrawable.dialog()`(DIALOG_PERCENT=0)와
  단색 무채색 배경만 쓰는지 테스트로 고정.

### 테스트
- `sh tests/run-tests.sh`: **633 체크** (v0.0.1 419 + v0.0.2 214). RideBook·ClockText·BusRoute 반대 방향·
  TriggerServer 재시작/느린 연결/사용 중 포트·RouteStore 복구·MediaPause 사후 확인·슬라이더/재생성/다이얼로그/
  배경 소스 계약·6개 언어 README 계약.

### 문서
- `README.md`(한국어 우선) + `README.en.md` · `README.zh-CN.md` · `README.zh-TW.md` · `README.ja.md` · `README.th.md`.
- `docs/BENCHMARK.md` — 카카오지하철·지하철종결자·카카오버스·Transit·Citymapper·지하섬·이번정거장 비교.
- `docs/releases/v0.0.2.md`.

## v0.0.1 — 2026-12-26

First release. Package `dev.warage.nextstop`, versionCode 1, minSdk 28 / targetSdk 35.

### 지하철
- Busan Metro Line 1 (40 stations), Line 2 (44 incl. 양산중앙), Line 3 (17), Line 4 (14),
  Donghae Line 부전–태화강 (23), Busan–Gimhae LRT (21) and **Yangsan Line 노포–북정 (7)** — 166 station entries.
- **Yangsan Line and Line 2 양산중앙 extension are marked "2026-12-31 개통 예정"** (opening ceremony 12/30,
  free ride 12/30 15:30–18:00; 노포–북정 ≈ 25 min; 219 trips/day; fare same as Busan Metro).
- Yangsan stations tagged (`양산`) on Line 2 (호포·증산·부산대양산캠퍼스·남양산·양산·양산중앙) and the Yangsan Line
  (사송·내송·양산시청·양산중앙·신기·북정).
- Tap boarding station → tap target station → `[하차 알림 시작]`. Directions are inferred automatically;
  estimated time uses 0.55 km/min over the official cumulative distances. Station search across all lines.

### 버스 (부산 / 양산 / 시외)
- Filter chips `전체 / 부산 / 양산 / 시외`.
- 15 curated, source-verified example routes (2026-12-26):
  - 부산: 1003 (기장교리↔부산대학병원), 1002 급행 (용당↔센텀, via 노포역), 148, 57, 88, 101
  - 양산: 17 (증산↔노포역, via 양산시외버스터미널·양산역·사송), 2100 직행좌석 (노포역↔울산, via 덕계),
    58, 60
  - 시외: 노포(부산종합버스터미널) → 석계(양산 하북, 14분·1,900원·24회), 노포 → 통도사신평(양산 하북,
    25분·3,000원·24회), 양산시외버스터미널 → 부산해운대(50분·3회), 양산 → 울산(60분·33회),
    plus an 안내 card: **no direct Nopo ↔ Yangsan-downtown intercity bus** (use Yangsan 17 or the 12/31 Yangsan Line).
- Saved routes: add / edit / delete, percent-encoded storage, duplicate guard, Busan/Yangsan/intercity tags.
- 공공데이터포털 API key hook: key stored locally (masked), honest "not wired yet" caption in v0.0.1.

### 연동 · 설정
- **iPhone Shortcuts webhook server** inside a specialUse foreground service: configurable port (default 8765),
  random 32-hex per-install token, LAN/loopback addresses, one-tap copyable
  `http://<ip>:<port>/alight?token=…&label=…` URLs, 5-step Korean Shortcuts guide, `127.0.0.1` connection test.
  `GET /ping` 200; `/alight` requires the token (401 otherwise), accepts GET or POST form, label up to 60 chars.
- **Alert actions**: media pause toggle (`KEYCODE_MEDIA_PAUSE`, transient `AUDIOFOCUS_GAIN_TRANSIENT` fallback
  released after 2.5 s), vibration + high-priority notification + in-app popup toggle, pre-alert
  (1정거장 전 / 2정거장 전 / N분 전 1–30), and `[하차 알림 + 영상 정지 테스트]`.
- **GPS (experimental)**: provider/hardware/permission/location-on status; on GPS-less devices such as OPD2515
  the toggle is locked with "이 기기엔 GPS가 없거나 꺼져 있음". v0.0.1 shows status/last fix only;
  coordinate-based auto-alight is planned for a later version.
- **Theme**: 자동(시스템) / 라이트 / 다크 — pure neutral solid background `#F5F6F8` / `#0E1014`.
- **Liquid Glass**: dock and card 0–100 % opacity sliders (`dock_glass_pct`, `card_glass_pct`), 100 % = clear
  glass, dialogs always opaque (`DIALOG_PERCENT = 0`).
- **5 selectable launcher icons** with `<activity-alias>` switching: 클래식 스탑, 모노 다크, 미니멀 화이트,
  지하철 라인, 버스 · 시외 — header logo switches together.
- **In-app updater** (`WaraGe/NextStop`): launch popup toggle (default ON), manual check, GitHub API with
  403→redirect fallback, SHA-256 verification (API digest + `.apk.sha256` reconciled), signer check, install
  via app-private ContentProvider.

### Testing
- 419 desktop JVM checks (`sh tests/run-tests.sh`): palette & resource colours, GlassOpacity dialog rules,
  ThemeMode, 166-station MetroData integrity & transfers, BusData/RouteCodec/RouteStore CRUD, RideCountdown
  state machine, UrlBuilder + live TriggerServer socket tests (401/404/405/400/200, Korean labels, clean stop),
  MediaPause fallback, GpsSupport absence handling, AlightSettings, IconChoice/manifest, GlassSliderTrack,
  AppUpdater SHA-256/JSON/fallback, UpdatePopup.

### Signed release
- `NextStop-0.0.1.apk` — APK Signature Scheme v3 only, RSA 2048, cert SHA-256
  `1388fdf8eb952390812d4a30ff7d79f1005c4764c6921c3809973ec0f6b38219`.
- Keystore kept outside the repository at `/workspace/nextstop-keystore/` (never committed).
