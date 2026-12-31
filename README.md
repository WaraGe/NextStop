<div align="center">

# NextStop

**한국어** | [English](README.en.md) | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [ไทย](README.th.md)

부산·양산에서 지하철이나 버스를 탈 때 내릴 시간을 알려 주는 Android 앱입니다. 설정한 시간이 되면 재생 중인 영상을 일시정지하고 진동과 팝업으로 알려 줍니다.

[v1.0.0 릴리스 노트](docs/releases/v1.0.0.md) · [v0.1.43 릴리스 노트](docs/releases/v0.1.43.md) · [최신 배포 APK](https://github.com/WaraGe/NextStop/releases/latest) · [변경 이력](CHANGELOG.md) · [v0.1.42 릴리스 노트](docs/releases/v0.1.42.md) · [v0.1.41 릴리스 노트](docs/releases/v0.1.41.md) · [v0.1.40 릴리스 노트](docs/releases/v0.1.40.md) · [v0.1.39 릴리스 노트](docs/releases/v0.1.39.md) · [v0.1.38 릴리스 노트](docs/releases/v0.1.38.md) · [v0.1.37 릴리스 노트](docs/releases/v0.1.37.md) · [v0.1.36 릴리스 노트](docs/releases/v0.1.36.md) · [v0.1.35 릴리스 노트](docs/releases/v0.1.35.md) · [v0.1.34 릴리스 노트](docs/releases/v0.1.34.md) · [v0.1.33 릴리스 노트](docs/releases/v0.1.33.md) · [v0.1.32 릴리스 노트](docs/releases/v0.1.32.md) · [v0.1.31 릴리스 노트](docs/releases/v0.1.31.md) · [v0.1.30 릴리스 노트](docs/releases/v0.1.30.md) · [v0.1.29 릴리스 노트](docs/releases/v0.1.29.md) · [v0.1.28 릴리스 노트](docs/releases/v0.1.28.md) · [v0.1.27 릴리스 노트](docs/releases/v0.1.27.md) · [v0.1.26 릴리스 노트](docs/releases/v0.1.26.md) · [v0.1.25 릴리스 노트](docs/releases/v0.1.25.md) · [v0.1.24 릴리스 노트](docs/releases/v0.1.24.md) · [v0.1.23 릴리스 노트](docs/releases/v0.1.23.md) · [v0.1.22 릴리스 노트](docs/releases/v0.1.22.md) · [v0.1.21 릴리스 노트](docs/releases/v0.1.21.md)

**v1.0.0**은 **최종 안정화 정식 릴리스**입니다 — 새 기능 없이 전체 코드·UI·로직을 마지막으로 감사한 세 가지 수정: ① 저장 공간 정리 스캔이 512건에서 조용히 잘리던 문제를 고쳐 후보만 세고(`UpdateStorage.scanResult` · `ScanResult`), 512건을 넘으면 오래된 것 우선(`entryMtimeNoFollow`)으로 검사하며 잘렸으면 `· 512건까지만 검사(오래된 것 우선)`(`truncatedNote` · 5인자 `spaceLine`)를 카드·TalkBack·진단 보고서에 붙입니다. ② 진단 보고서에 대기 APK의 설치 차단 사유 줄을 더합니다(`InstallCheck.blockReportLine` · `shortLabel` · `DiagnosticLog.Report.pendingBlock` — `pending block: 설치 차단: 서명 불일치 — …`). ③ 백업 상한 표기를 십진·글자 수로 바로잡습니다(`BackupFiles.limitLabel` → `4.19 MB` · `BackupCodec.limitLabel` → `2,097,152자`). `versionName 1.0.0` · `versionCode 54` · 같은 8개 권한. 회귀 테스트 5970 체크 PASS.

**v0.1.43**은 **설치할 수 없는 대기 APK를 설치 전에 멈춥니다** — 서명 불일치·다운그레이드·패키지 불일치에 `minSdk`가 이 기기보다 높거나 `versionCode`가 설치본과 같은 경우까지 한 결정으로 묶어(`InstallCheck.pendingBlock`) 업데이트 카드와 업데이트 팝업의 `[업데이트 설치]`/`[업데이트]`를 비활성 `[설치할 수 없어요]`로 바꾸고, 확인 창으로 이어지는 `[파일 지우기]` 바로가기와 사유·`[파일 지우기]` 안내를 함께 보여 줍니다(예전에는 카드 경고만 있고 설치 화면이 열렸습니다). **설치 상태 캐시 수명주기**를 `versionCode|lastUpdateTime` 스탬프로 관리해(`InstallCheck.installedStamp` · `installedStateStale` · `UpdateCenter.noteInstalledState`/`refreshInstalledState`) 설치 화면에서 돌아온 뒤 패키지가 바뀌었을 때만 설치 서명·versionCode·대기 APK 캐시를 비우고, `[되돌리기]` 1회 보관분은 순수 Java **`UndoStash`** 홀더로 옮겨 1회 소비·새 기록 차단 규칙을 단위 테스트로 고정했습니다. 분류 칩과 `[기록 요약]` 바로가기 뒤에는 다시 그린 칩으로 TalkBack 포커스를 옮기고 화면 안으로 스크롤하며(`focusChipView` · `pendingChipFocusTag`), 바로가기 버튼은 `필터 적용: …`으로 읽어 줍니다(`a11y_filter_shortcut`). **진단 보고서**에는 `대기 APK 정보 · versionCode … · minSdk …`(`pendingMetaInfoLine`)와 설치 전 안내, 저장 공간 정리 한 줄을 더했습니다. 심층 감사로 차단된 카드의 빈 액션 행, 검사한 파일과 다른 파일 기준 안내, 사전 안내 중복 콜아웃, 비우기 실패 뒤 남는 옛 스태시를 고쳤습니다. 회귀 테스트 5894 체크 PASS.

**v0.1.42**는 **저장 공간 정리 안내**를 더합니다 — 받아 둔 업데이트 파일과 오래된 `.idsig`/`.part` 잔존 용량을 십진 `KB`·`MB`로 보여 주고 `[오래된 파일 정리]` 원탭 정리를 붙입니다(`UpdateStorage` · NOFOLLOW·디렉터리 안전). 받기 실패의 **TLS 전용 분류 칩·건수**를 `그 밖의 실패`에서 분리하고(`FILTER_TLS="tls"` · 확인 8키·다운로드 10키 · `ACTION_TLS`), **분류 칩을 다시 탭하면 `전체`로 해제**하며(`toggleClassFilter` · `isCategoryFilter` · `isClassFilter`), **[기록 요약] 바로가기**는 남는 자리가 1개면 더 최근 실패 쪽에 주고 2개 이상이면 확인·다운로드를 번갈아 배분합니다(`summaryFilterShortcuts` · `SummaryShortcut` · `summaryCategoryLine` 0건 숨김). **대기 APK의 `minSdk`가 기기보다 높거나 `versionCode`가 설치본과 같으면 설치 전에 사전 안내**하고(`pendingCompatNotice`) 성공 상세에는 `대기 APK 정보 · versionCode … · minSdk …` 줄을 붙입니다(`pendingMetaInfoLine` · 9인자 `detailMessage`). 심층 감사로 `nextAction(String)`을 400자 상세 기준으로 고치고, 분류 필터에 맞는 다음 행동을 먼저 보여 주며(`categoryNextAction`), 설치된 `versionCode` 조회를 캐시했습니다(`installedVersionCodeCache`).

**v0.1.41**은 확인·다운로드 기록 필터 선택을 앱을 다시 열어도 기억하고(`update_history_filter` · `download_history_filter` · `migrateStoredFilter` · `cleanUpdateFilterPrefs` — 시작 시 1회 정리·이전, 옛 `download_filter` 값도 ui prefs로 이전), 확인 기록 10건 카드가 6건 이상이면 최신 5건만 접힘 + `[자세히 보기]`(`COLLAPSED_VISIBLE_RECORDS` · `visibleRecords`), **[기록 요약]**에 선택한 필터 상태 줄(`필터 선택: …` · `filterStateLine`)과 1건 이상인 실패 분류로 카드 필터를 켜는 바로가기 버튼(최대 2개 · 전체 6버튼 이하 · `visibleCategoryFilters` · `filterShortcutLabel`, `[진단 공유]` 머리말도 실제 적용 필터 `effectiveFilter`로 정합)을 더하고, **[되돌리기] 확인 창이 테마·언어 전환 같은 화면 재생성 뒤에도 남아 있도록** `undoDialogKind` · `canUndo` · `restoreUndoDialogAfterRecreate`를 넣었습니다. 심층 감사로 화면 재생성 뒤 되돌리기 창이 사라지던 것 · 사라진 분류 필터의 유령 `0` 상태 줄 · 옛 필터 이전 우선순위 · 0건 분류 바로가기 버튼을 고쳤습니다.

**v0.1.40**은 **[기록 비우기] 직후 1회 [되돌리기] 확인 창**(`[되돌리기]`/`[닫기]` · 정적 volatile 보관 · `CHECK_HISTORY_LOCK` · `undoClearCheckHistory`/`undoClearDownloadHistory`), **[기록 요약] 실패 분류 줄**(`summaryCategoryLine` — 1건 이상 분류만 축약), **HTTP 5xx · 4xx · 차단 전용 다음 행동 + 분류 이름 라벨**(`ACTION_HTTP_5XX` · `ACTION_HTTP_4XX` · `ACTION_BLOCKED` · `failureLabelWithClass` · 400자 상세 기준 분류), **설치 직전 호환성 검사**(`InstallCheck` · `installCompatibility` · `InstallArchiveCache` · `pendingInstallArchive` — 아카이브 1회 읽기 공유), **다운로드 10건 카드 5건 기본 접힘 + [자세히 보기]**(`COLLAPSED_VISIBLE_RECORDS`)을 더하고, 심층 감사로 400자 상세 분류 누락 · 비우기/되돌리기 경합 · 회전 소실 · 재읽기 · 키 충돌 · 차단된 설치 열림을 고쳤습니다.

**v0.1.39**은 확인 기록을 **최근 10건**까지 보관하고(`MAX_RECORDS` 10 · `MAX_RAW_CHARS` 16,384 · drop-oldest), **확인 기록 실패 분류 필터 칩**을 더했습니다 — `전체 · 성공 · HTTP 403 · HTTP 5xx · 시간 초과 · 오프라인 · 그 밖의 실패`(`UpdateHistory.failureClassOf` · `visibleFilters` · `effectiveFilter` — 1건 이상인 분류와 선택된 칩만 그리고, 사라진 분류는 `전체`로 돌아가며, 빈 기록에서는 분류 칩이 보이지 않습니다). **[진단 공유]** 머리말에는 둘째 줄로 `다운로드 실패 분류: HTTP 403 1 · HTTP 5xx 1 · … · 성공률 추세 · 이전 4건 0% → 최신 1건 100% (상승)`(`categoryCountsLine` · `diagShareDownloadLine`)이 붙습니다. 대기 APK 메타는 경로·크기·수정 시각 키 **`PendingMetaCache`**로 기억하고 서명 캐시와 아카이브 1회 읽기(`readPendingArchive`)를 공유하며, **[기록 요약]** 다이얼로그는 버튼 5개 세로 열에서도 본문 최대 높이 제한 + 스크롤(`DialogFit.boxCapPx` — 요약 다이얼로그 스크롤 상한)로 버튼을 밀어내지 않습니다. 심층 감사로 공유 머리말의 사라진 분류 필터 · 10건 창 밖을 세던 집계 · 빈 기록 고아 칩 · 일시적 읽기 실패 메타 캐시 · 5버튼 다이얼로그 버튼 잘림 · `MAX_RAW_CHARS` 초과 시 이력 전체 폐기를 고쳤습니다.

**v0.1.38**은 받기 이력을 **최근 10건**까지 보관하고(기존 3건 데이터 호환 · `MAX_RAW_CHARS` 16,384), 받기 이력 필터 칩을 **실패 분류별 필터 칩**으로 넓혔습니다 — `전체 · 성공 · HTTP 403 · HTTP 5xx · 시간 초과 · 체크섬 불일치 · 체크섬 파일 손상 · 저장 공간 부족 · 그 밖의 실패`(`DownloadHistory.failureClassOf` · `visibleFilters` · `effectiveFilter` — 1건 이상인 분류와 선택된 칩만 그리고, 사라진 분류는 `전체`로 돌아가며, `[다시 받기]`는 가장 최근 실패에만 붙습니다). **[기록 요약]** 다이얼로그는 `[복사]` · `[확인 기록 지우기]` · `[다운로드 기록 지우기]`(건수 확인 창 · `showGlassDialogExtras`) · `[공유]` · `[확인]`을 제공하고 **성공률 추세**(`성공률 추세 · 이전 N건 P% → 최신 1건 Q% (상승/하락/유지)` · `checkTrendLine`)를 보여 줍니다. 남은 시간은 평균 속도 대신 **최근 4초** 구간 속도(`UpdateProgress.EtaWindow` · `ETA_WINDOW_MS = 4,000` · `nowElapsedMs`로 멈춘 시간 반영)로 계산하고, 대기 APK 서명 키 지문·일치 상태는 경로·크기·수정 시각 키 **`SignerCache`**(빈 지문 미캐시 · NOFOLLOW · `pendingSignerInfo`)로 기억합니다. 심층 감사로 사라진 분류 필터가 새 기록을 숨기던 문제 · 옛 `failure` 필터 pref · 최신 실패가 아닌 줄의 `[다시 받기]` · 같은 ms 체크섬 실패의 SHA 미비교 · 빈 서명 지문 캐시 · 렌더마다 아카이브 두 번 조회를 고쳤습니다.

**v0.1.37**은 내려받는 중 **평균 속도 기반 남은 시간**(`내려받는 중 44% · 621.00 KB / 1.41 MB · 남은 시간 약 3초` — 1초 미만·완료·chunked·1시간 초과·재시도 생략, `UpdateProgress.etaSeconds` · `etaText`)을 보여 주고, **[파일 지우기]**는 파일명·십진 크기·SHA-256 앞 12자를 확인 창(`DownloadHistory.deleteConfirmBody` · `대기 파일 지우기`)으로 한 번 더 묻습니다. 성공 상세에는 **대기 APK 서명 키 줄**(`signerLine` — `1388fdf8…b38219 · 서명 일치`)이 붙고, 받아 둔 APK는 `ShaMatchCache`로 SHA-256을 다시 대조해(NOFOLLOW) 다르면 지웁니다. 받기 이력에는 결과별 **건수 줄**(`성공 1 · 취소 1 · 실패 1 · 체크섬 파일 손상 ×1` · `countsLine`)이 붙고, 확인·다운로드 기록이 둘 다 3건 이상이면 `[기록 펼치기]`/`[기록 접기]`로 접으며(진단 버튼은 압축 밖), **[기록 요약]** 다이얼로그(`[복사]`·`[공유]`)가 성공률·평균 ms·최신 실패를 모읍니다. 진단 보고서에 `download counts:` 줄과 공유 머리말의 다운로드 통계가 더해졌고, 심층 감사로 대기 APK SHA-256 미대조 · routes/rides prefs 무가드 · NextStopService/ThemePreference `edit()` 무가드를 고쳤습니다.

**v0.1.36**은 체크섬 실패를 **API 다이제스트 불일치** · **체크섬 불일치** · **체크섬 파일 손상**으로 나누고(`parseSha256Asset` 원인 `len65`/`name`/`two`/`empty`/`format` · `shaApiSummaryLine` · `shaAssetSummaryLine`), 크기를 모르는 chunked 내려받기도 첫 청크 전부터 십진 수신 크기(`0 B 수신 · 전체 크기 확인 중`)를 보여 줍니다. 받아 둔 업데이트 카드에는 파일 요약(`DownloadHistory.pendingSummary`)과 **[파일 지우기]**(`UpdateCenter.deletePendingApk` — 다운로드 중 거부 · 심볼릭 링크 NOFOLLOW 안전)를 더하고, 대기 APK가 남아 있으면 성공 기록도 탭해 `[복사]` · `[닫기]` · `[파일 지우기]` 상세를 엽니다. `DownloadHistory.wholeElapsed`는 `1e3`·`1.9` 같은 지수·소수를 거부하고 빈 시각 줄을 막으며, 심층 감사로 심볼릭 링크를 따라가던 대기 APK 읽기 · `[파일 지우기]`와 다운로드 시작의 경합 · TriggerServer HEAD 기한 초과 408 본문 · 핸들러 스레드 시작 실패 슬롯 누수 · NextStopService pref `getAll()` 가드를 고쳤습니다.

**v0.1.35**는 받기 이력의 **실패 줄 롱프레스 복사**와 **상세 창 `[복사]`**를 더하고, **받기 통계 한 줄**(성공률 · 평균 소요 ms)과 **체크섬·무결성 실패의 SHA 앞부분 요약**(`SHA 기대 01234567… · 실제 fedcba98…`)을 추가했습니다 — 실패한 받기 줄을 길게 누르면 토큰을 가린 상세 본문을 복사하고(`Views.tapCaption` 롱프레스 · `detailRowA11y` · `copyDownloadDetail` 정직한 빈값/성공/실패 토스트), 다시 받을 수 있는 실패 상세에도 `[복사]`·`[닫기]`·`[다시 받기]` 세로 버튼 줄을 둡니다(`showGlassDialog` 9인자). 받기 이력 제목 아래 `DownloadHistory.statsLine`(`최근 3건 중 성공 1건 (33%) · 평균 965 ms`)이 붙고 진단 보고서에도 `download stats:` 블록이 들어가며, 체크섬·무결성 실패는 기대/실제 SHA 앞 8자만 보여 주고 16자 hex만 저장합니다(`cleanSha` · `shaPrefix` · `shaSummaryLine` · `AppUpdater` `shaOut` · `UpdateCenter`). 심층 감사로 `TriggerServer`의 거절 HEAD 응답이 본문을 담던 결함과 listen backlog 8→128의 28 동시 클라이언트 타임아웃 플레이크를 고쳤습니다.

**v0.1.34**는 받기 이력의 **실패한 줄을 탭하면 열리는 받기 실패 상세 다이얼로그와 `[다시 받기]`**를 더하고, 진행 줄을 **TalkBack polite live region**으로 바꿨습니다 — 실패한 받기 줄(48dp `Views.tapCaption`)을 누르면 토큰을 가린 전체 사유(최대 200자) · 시각 · 소요 ms · 분류 · 다음 행동을 보여 주고(`DownloadHistory.isFailure` · `detailTitle` · `detailMessage` · `detailA11y` · `nextAction`), 다시 받을 수 있는 실패에 새 버전이 남아 있으면 `[다시 받기]`/`[닫기]`로 같은 릴리스를 다시 확인 · 내려받습니다(`retryable` · `startRedownload` → `checkThenDownload`). 진행 줄은 `UpdateProgress.announceBucket`(전체 크기를 알면 10%마다, 모르면 1 MB마다)과 `announceKey`로 **낭독 구간**이 바뀔 때만 설명을 고쳐 TalkBack이 64 KB 단계마다 읽지 않습니다. 교차 패치로 다운로드 소요 ms를 단조 시계(`UpdateProgress.elapsedMs`)로 재고, 늦은 취소 판정 · 워커 정리 · `DOWNLOAD.complete()`를 `DL_LOCK` 한 곳에서 하며, 받기 이력 read-modify-write는 `DOWNLOAD_HISTORY_LOCK`으로 묶었습니다.

**v0.1.33**은 업데이트 카드에 **받기 이력(최근 3건)** 을 더하고 **헤더 행 전체를 눌러 펼치는** 아코디언과 **십진 KB/MB 진행 막대**를 넣었습니다 — `DownloadHistory`가 다운로드 결과(성공·취소·실패·저장 공간 부족·SHA)와 시도 횟수·경과 ms·실패 분류를 구조화해 보관하고, 전체/성공/실패 필터 칩(건수 배지 `전체 3`·`성공 1`), `[받기 이력 비우기]` 확인 창, 진단 보고서 `download history` 블록을 제공합니다(필터는 `download_filter`에 저장하되 빈 기록 렌더에서는 덮어쓰지 않음). `Views.disclosure`와 설정 묶음의 셰브런은 클릭·포커스를 갖지 않고 행 높이를 채워 화살표·아래 여백·제목 어디를 눌러도 토글되며(TalkBack 한 노드), `UpdateProgress.barState`와 단색 `Views.SliderTrack` 가로 막대, `UpdateProgress.size`·`format`의 십진 KB/MB, 불변 `DownloadProgress` 스냅샷을 씁니다. 교차 패치로 `maskTokens`의 `Authorization: Bearer ghp_…` 이중 마스킹(`Bearer ******` → `Bearer ***`)과 1글자 헤더 값 누수를 고쳤고, 다운로드 시작 직후 [다운로드 취소]가 안 보이던 순서·검증 뒤 취소(`isDelivering` → `shouldOpenInstallAfterResult`)를 바로잡았습니다. `?` 도움말 토글은 NextStop에 원래 없어 그대로 둡니다.

**v0.1.32**는 업데이트 카드의 확인 기록을 **접고 펼칠 수 있게** 하고 실패 줄을 누르면 **실패 상세**를 보여 줍니다 — 기록이 3건 이상이면 최신 1건만 남기고 `[자세히 보기]`로 펼치며(`UpdateHistory.collapsible`·`visibleRecords`·`toggleLabel`), 펼침 상태는 `AccordionPrefs` 허용 목록의 `ui` prefs **`open.update_history`**에 저장해 재시작에도 유지합니다. 실패 줄을 누르면 기존 공용 다이얼로그로 토큰을 가린 **원문 사유(최대 400자, `MAX_DETAIL_CHARS`·`Record.detail`·`sanitizeDetail`)**, 소요 시간, 분류, 다음 행동을 보여 주고 `[복사]` 버튼을 둡니다. `[진단 공유]`에는 제목 **`NextStop v0.1.32 진단`**(`EXTRA_SUBJECT`)과 머리말(`NextStop v0.1.32 업데이트 진단 · 필터 선택: … · 최근 성공률`, `diagShareBody`)이 붙고, 공유 앱이 없으면 클립보드로 복사한 뒤 `공유 앱이 없어 복사했습니다`를 알립니다. `AppUpdater.storeVerifiedApk`는 캐시 디렉터리 심링크를 `mkdirs` 전에 거부하고 `.part`를 일반 파일만(`deletePart`) 지우며 `cleanupAfterVerified` 하나로 무관한 `*.part`를 보존합니다. 심층 감사로 손상 prefs `getAll()` 무가드(`intSetting`·`stringSetting`·`AlightRunner.prefText`·`Views.disclosure`·`LiquidGlassDrawable`·`GlassDock`), `isSymlink` fail-open, pending prefs 예외로 성공 다운로드가 실패로 뒤집히던 문제를 고쳤습니다.

**v0.1.31**은 업데이트 다운로드에 **재시도 진행 안내와 취소**를 더했습니다 — 재시도가 시작되면 진행 줄이 `다시 시도 1/2`처럼 몇 번째 재시도인지 보여 주고(`UpdateProgress.retryLabel`), 내려받는 동안 카드에 **[다운로드 취소]** 버튼이 나타납니다(`UpdateCenter.cancelDownload` — 작업 스레드를 인터럽트해 재시도 대기 중이면 즉시, 본문 전송 중이면 다음 청크에서 멈추고 `.part`만 지우며 대기 APK는 그대로 보존). 확인 기록은 **최신 5건**(`MAX_RECORDS = 5`)으로 늘리고 실패 사유의 토큰·서명을 가리는 **`maskTokens`**(멱등 — GitHub 토큰·Authorization/X-Api-Key 헤더·Bearer 토큰·URL 자격 증명·비밀 쿼리 파라미터), 시간 초과 사유에 확인 예산을 붙인 **`시간 초과 (16초 예산)`** 라벨을 넣었으며, 다운로드 전체를 **3분 예산**(`DOWNLOAD_TOTAL_MS = 180000`)과 나노초 정확 `UpdateCheck.expired`로 묶었습니다. `startCheck`는 조용한 자동 확인이 수동 확인 콜백을 가로채지 못하게 막고 `execute()`/`MAIN.post`가 거절되면 `SingleFlight`를 되돌립니다.

**v0.1.30**은 업데이트에 **다운로드 재시도(최대 3회, 800/1,600 ms)** 와 `.part` 정리를 더했습니다 — `AppUpdater.downloadWithRetries`가 실패한 시도 뒤 800 ms → 1,600 ms 쉬며 새 `.part`로 다시 받고, 선언 `Content-Length` 64 MB 초과는 읽기 전에 거부하며, 짧게 끊긴 본문은 `short read`로 재시도합니다(저장공간 부족 ENOSPC는 즉시 중단·전용 안내). 확인 기록에는 **소요 시간(`elapsedMs`)** 이 저장되어 카드 줄(`성공 · 12-29 17:40 · 1,200 ms`)과 진단 보고서에 표시되고, `.sha256` 자산은 **엄격 줄 파서**(`parseSha256File` — 서로 다른 해시 2개·파일명 속 해시·65-hex 거부)로 읽으며 `reconcileSha` 불일치를 거부합니다. `UpdateCheck` 시계 뺄셈 오버플로·`openFollowingRedirects` 소켓 누수·`Error` 뒤 `.part` 잔존도 고쳤습니다.

**v0.1.29**는 확인 기록 필터 칩에 **건수 배지**를 달고 최근 성공률을 한 줄로 요약합니다 — 칩 글자가 `전체 3` · `성공 2` · `실패 1`처럼 건수를 보여 주고(`UpdateHistory.count`·`chipLabel`), 기록 아래 `최근 3건 중 성공 2건 (67%)` 한 줄(`summaryLine`)이 붙습니다. 업데이트 확인은 새 순수 Java `UpdateCheck`의 **16초 총 예산**(`TOTAL_MS = 16000` — 5초 첫 시도 + 1초 쉼 + 10초 폴백) 안에서 홉마다 남은 예산으로 타임아웃을 줄이고(`hopTimeout`), 버튼 연타를 막으며(`if (updateBusy || updateChecking) return;`), 확인 중 콜백은 **최대 4개**(`MAX_QUEUED_CALLBACKS`) 큐에 쌓습니다. 교차 패치로 `UpdateHistory.httpStatus`는 단어 경계의 HTTP 코드만 읽고(`myhttp 500` 거부), HTTP를 오프라인·시간 초과보다 먼저 분류하며, `isHostOnlyOffline`은 GitHub 호스트 이름만 남은 DNS 실패만 오프라인으로 봅니다. 손상 prefs 쓰기 가드(`available`·`pendingApk`), 묵은 기록 뒤 `[다음 행동]` 누락, `hopTimeout` 올림 오버플로도 고쳤습니다.

**v0.1.28**는 업데이트 카드의 확인 기록에 **전체/성공/실패 필터 칩**을 달고 진단 로그에 **`[진단 공유]`** 를 더했습니다 — 칩은 기록이 0건이면 숨고, 선택한 필터는 회전에도 유지되며 `[기록 비우기]` 때 전체로 돌아갑니다(`UpdateHistory.FILTER_ALL`·`FILTER_SUCCESS`·`FILTER_FAILURE`·`filterLabel`·`filter`·`emptyFilterText`). `[진단 공유]`는 가린 진단 보고서를 `ACTION_SEND` text/plain으로 보내고(새 권한 0개), 공유 창을 열지 못하면 클립보드에 복사합니다. `AppUpdater`는 `parseDigestSha256`으로 `sha256:` 또는 64-hex만 인정해 `sha512:`/`md5:`를 거부하고 JSON 중첩 깊이 `MAX_DEPTH = 64`를 유지하며, `UpdateCenter.startCheck`는 실패·성공 경로의 prefs 쓰기까지 `RuntimeException` 가드로 감쌉니다.

**v0.1.27**는 업데이트 카드의 확인 기록을 **진단 로그**와 잇고 **실패별 다음 행동**을 제안합니다 — 최근 확인 3건이 `DiagnosticLog` 보고서(`update history`)에 들어가고(`[진단 복사]` 버튼으로 바로 복사, 성공/실패 토스트 분리), 마지막 확인이 실패면 그 사유에 맞는 한 줄을 `[다음 행동]` 콜아웃으로 보여 줍니다(`UpdateHistory.nextAction` — 오프라인 → 인터넷 연결 확인 · HTTP 403 → 15분 뒤 재시도 또는 `[릴리스 페이지 열기]` · 시간 초과 → 연결 확인 후 재시도). `AppUpdater`는 `api.github.com` 다운로드 경로를 이 저장소 `releases` 하위로만 좁히고(`isAllowedReleasesApiPath`), 자산 선택을 릴리스 자기 버전의 정확한 `NextStop-<ver>.apk`·`.apk.sha256`에 묶었으며(`pickApkAsset`·`pickShaAsset`), 오류 문구 정제(`cleanUpdateError`)·실패 뒤 묵은 "최신 버전입니다" 제거·`fallbackRelease` 태그 규칙 일치를 고쳤습니다.

**v0.1.26**는 업데이트 카드에 **확인 기록 3줄**을 더했습니다 — 최근 확인 성공/실패 3건과 시각, 그리고 실패 사유를 **오프라인 · 시간 초과 · HTTP 403 · 응답 형식 오류** 등으로 분류해 보여 줍니다(`UpdateHistory`). 기록은 `[기록 비우기]`(확인 창)로 지우고, 새 버전·대기 APK가 바뀌면 지난 펼침 상태(`update_notes_open`·`update_sha_open`)를 정리합니다. `AppUpdater`는 GitHub 릴리스 다운로드 경로를 정확히 `<tag>/<asset>` 두 칸(`v<ver>/NextStop-<ver>.apk`·`.apk.sha256`)으로 묶는 **자산 경로 바인딩**(`releaseDownloadPath`)을 적용하고, 빈 클립보드 거부·재시도 성공 뒤 잔존 오류 문구 정리·확인 예외 `last_ok=false` 기록을 더했습니다. 심층 감사로 연결 목록 편집을 첫 구간 키로 하도록 고치고(`moveFirst`·`dropThirdFirst`), 미래 시각으로 복원된 환승 대기 보정·6시간 만료 대기 탑승 차단·복원 뒤 서비스 알림 재개(`resumeTransferWait`)·3구간 대기 TalkBack 문구를 바로잡았습니다.

**v0.1.25**는 **환승 연결 편집**을 더했습니다 — 연결마다 첫 구간 별칭으로 이름을 붙이고(`[✎ 이름]`), `[위]/[아래]`로 순서를 바꾸며, 3구간 연결은 `[3구간 빼기]`로 2구간으로 줄입니다(`TransferLink.move`·`withoutThird`·`dropThird`, 기존 `Link.valid`·`put` 검증 재사용). 업데이트 카드는 `[릴리스 페이지 열기]`를 단독 줄, `[주소 복사]`·`[공유]`를 둘째 줄로 나눠 600dp·360dp에서 잘리지 않게 하고, 대기 APK의 `SHA-256`은 짧은 형식 + `[SHA-256 전문 보기]` 접이식 토글로 보여 줍니다(`UpdateCenter.shaOpen`). `AppUpdater`는 릴리스 페이지 주소를 이 저장소 `https://github.com/WaraGe/NextStop/releases/…`만 허용하고(`isAllowedReleasePageUrl`), 자산 `size` 상한(0·음수·거대값 거부, `isAllowedAssetSize`), `summarizeBody` `#` 선형 스캔(`stripLeadingMarker`), 경계 햅틱 시계 역행 가드, 설치 서명 지문 프로세스 캐시를 적용했습니다.

**v0.1.24**는 환승 연결을 **환승 연결 목록**(최대 8개)으로 관리하고 연결마다 **3구간**(환승 2회)까지 이어 탑니다(`TransferLink`). 연결 목록 카드에서 `[시작]`·`[연결 해제]`를 누르고, 즐겨찾기 구간에서 `[↪ 환승 연결]` → `[＋ 3구간: …]`으로 세 번째 구간을 붙입니다. 환승 대기 알림에도 경과 시간(`· 4분째`, 30초마다 갱신)을 보여 주고, `AppUpdater`는 다운로드 자산 호스트를 `objects.githubusercontent.com` · `release-assets.githubusercontent.com` 정확 일치로 좁히고 `DOWNLOAD_URL_MAX = 2048`을 적용했으며, 업데이트 카드에는 서명 키 지문과 긴 릴리스 노트 `[더 보기]/[접기]`가 추가됐습니다.

**v0.1.23**는 '환승 대기' 화면을 다듬어 **환승 대기 경과** 시간(**환승 대기 N분째** · 30초마다 갱신)과 다음 구간 요약(별칭·방향·정거장·예상 분·미리 알림 계획)을 보여 주고, `[환승 취소]`는 첫 탭에 `[환승 취소 확인]`으로 바뀌어 4초 안에 한 번 더 눌러야 취소합니다(`TransferLink`). 대기 상태는 재시작 뒤에도 복원되고, 하단 유리 탭바는 같은 칸 드래그 오인·다중 손가락·바 밖 떼기를 막고 경계 햅틱을 45ms로 제한하며, `AppUpdater`는 리다이렉트·태그·다운로드를 이 저장소 경로로만 허용합니다.

**v0.1.22**는 하차 알림 [다시 타기]와 최근 하차 기록의 [다시 타기]가 지난 탑승의 ±분 보정값을 프리셋으로 이어 시작하도록 하고, ★즐겨찾기 두 구간을 연결해 첫 구간이 끝나면 '환승 대기'에서 다음 노선·방향·목적지를 크게 보여 준 뒤 [탑승 확인]을 눌러야 두 번째 타이머를 시작합니다(대기 시간은 실측 평균에 미포함 · `TransferLink` · `RideRestart`). 숫자 입력칸의 입력 초안은 다시 그리기·재생성 뒤에도 글자와 오류를 유지하고(`NumericInput.Draft`), 업데이트 카드에 릴리스 노트 요약·APK 크기(MB)·대기 APK 메타 정보를 표시합니다.

**v0.1.21**은 미리 알림·환승역·하차 알림 모두에 탑승 알림 액션([+5분 연장] · [도착 완료] · [일시정지/재개], 하차 알림 [확인] · [다시 타기])을 붙이고, 미확인 시 한 번 더 진동(기본 꺼짐 · 10/20/30초 · 1회)과 음성 안내 속도(0.8×/1.0×/1.3×)·짧게 읽기·알림 종류별 토글을 더했습니다. 모든 숫자 입력칸은 휠 피커 선택 · −/+ 1단위 스텝 · 숫자 직접 입력으로 통일했고, 범위 밖 입력은 `잘못된 값입니다 (허용 범위: …)`로 즉시 거절합니다(`Views.numberBox` · `NumericInput` · `AlertFollowUp`).

**v0.1.20**은 탑승 중 알림에서 앱을 열지 않고 누르는 **알림 액션** 버튼([+5분 연장] · [도착 완료] · [일시정지/재개])과 설정의 음성 안내 **[미리 듣기]**·**이어폰·블루투스 연결 시에만 말하기**를 더했습니다(`VoiceRoute` · `VoiceAnnouncer`). 알림 액션은 새 권한·새 리시버 없이 기존 서비스로 가는 불변 `PendingIntent`만 쓰고, v0.1.19의 크리스탈 유리 탭 바와 히어로 화면은 그대로입니다.

## 하차 알림 설정

<div align="left">

1. **지하철**에서 노선과 출발역·도착역을 고르거나 **버스**에서 자주 타는 노선을 등록합니다.
2. 예상 소요 시간과 미리 알림 시점을 확인하고 카운트다운을 시작합니다. 자주 가는 구간은 즐겨찾기에 저장하세요.
3. **연동·설정**에서 알림 방식을 조정합니다. GPS가 없는 태블릿은 iPhone 단축어의 위치 자동화로 NextStop의 로컬 웹훅을 호출할 수 있습니다.

</div>

도착 예정 시각을 공유하거나, 같은 구간의 실측 평균과 편차를 확인할 수 있습니다. **예상 시간에는 환승과 대기 시간이 포함되지 않습니다.**

남은 정거장은 실시간 위치가 아니라 남은 시간 비례로 계산한 추정치라 **`시간 기준 약 N정거장`**으로 표시합니다(`StopEstimate`). 정거장 수를 모르는 버스 노선은 출발 전에 미리 알림이 분 단위로 바뀜을 안내하고 바꿀 수 있습니다. 정체·지연으로 시간을 보정하면 **도착 예정 시각 변경**(`DelayNotice`)을 카드 맨 위에 먼저 보여 줍니다.

설정 › 하차 알림 동작의 **음성 안내**를 켜면 미리 알림·환승역·하차 알림을 기기의 TTS(TextToSpeech)로 짧게 읽어 줍니다(`VoiceGuide`). 새 권한 없이 이어폰·헤드폰으로 영상을 보거나 음악을 듣는 중에도 하차를 놓치지 않게 합니다.

**v0.1.19** 첫 화면은 남은 정거장(또는 남은 분)을 40sp **히어로** 숫자로 보여 주고 진행선·핵심 버튼 하나만 두며, 나머지 상세 안내는 접이식 "자세히 보기"에 담았습니다(`UiSpec` 8·16·24dp 여백·동심원 모서리 9대 공식). 하단 탭 바는 **서리 블러 0%**의 선명한 반투명 **크리스탈 유리** 캡슐(`LiquidGlassTabBar`)로, 바깥 캡슐·선택 알약 모두 반투명 유리이고 얇은 스펙큘러 림·상단 렌즈 하이라이트는 탭 바 유리 조각에만 있습니다(드래그 선택·1.07× 확대·스프링 스냅·햅틱).

## 노선과 소요 시간

노선별 평균 속도로 이동 시간을 추정합니다. 버스 시간표와 요금은 바뀔 수 있으니 탑승 전에 운영기관 안내를 확인하세요.

[데이터 출처](docs/SOURCES.md) · [참고 앱](docs/BENCHMARK.md) · [v0.1.19 릴리스 노트](docs/releases/v0.1.19.md)

## 권한 (최소)

`INTERNET`, `ACCESS_NETWORK_STATE`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`,
`POST_NOTIFICATIONS`, `VIBRATE`, 선택 `ACCESS_FINE_LOCATION`(GPS를 켤 때만 요청),
`REQUEST_INSTALL_PACKAGES`(앱 내 업데이트의 시스템 설치 화면용).

`ACCESS_BACKGROUND_LOCATION`·`SYSTEM_ALERT_WINDOW`·저장소 권한 없음. 루트·Xposed·Zygisk 없음.
백업 파일은 추가 권한 없는 SAF(시스템 파일 선택 화면)로 주고받습니다.

<details>
<summary>빌드, 화면 구성 및 프로젝트 구조</summary>

## 빌드

필요: JDK 17, Android SDK platform 35 + build-tools 35.0.0(`aapt2`, `d8`, `zipalign`, `apksigner`). Gradle 없음.

<div align="left">

```bash
./build.sh                 # → nextstop-unsigned.apk (ANDROID_HOME 또는 /workspace/.cache/toolchain/sdk 사용)
sh tests/run-tests.sh      # 데스크톱 JVM 단위 테스트 (5970 체크)
```

</div>

서명(APK Signature Scheme v3 전용, minSdk 28):

<div align="left">

```bash
set -a; . /workspace/nextstop-keystore/keystore.env; set +a
apksigner sign --ks "$NEXTSTOP_KEYSTORE" --ks-type JKS --ks-key-alias "$NEXTSTOP_KEY_ALIAS" \
  --ks-pass env:NEXTSTOP_STORE_PASS --key-pass env:NEXTSTOP_KEY_PASS \
  --v1-signing-enabled false --v2-signing-enabled false --v3-signing-enabled true \
  --min-sdk-version 28 --out NextStop-0.1.43.apk nextstop-unsigned.apk
```

</div>

릴리스 keystore는 저장소 밖 `/workspace/nextstop-keystore/`에 있습니다(`*.jks`·`keystore.env` 커밋 금지).
인증서 SHA-256: `1388fdf8eb952390812d4a30ff7d79f1005c4764c6921c3809973ec0f6b38219`.

## 프로젝트 구조

<div align="left">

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
  BackupCodec.java         JSON 백업·복원 코덱(내 노선·즐겨찾기/최근·별칭, schema 1, 합치기/덮어쓰기, 최상위 멤버만·깊이 64 v0.0.9, 엄격 \uXXXX·멱등 내보내기 v0.1.0) — 순수 Java (v0.0.6) · v0.1.5 U+2028/U+2029 cleanup · strict ASCII string numbers · JSON 상한 2MB
  BackupFiles.java         SAF 백업 파일 내보내기/불러오기 도우미(제안 파일명·4MB 상한·엄격 UTF-8) — 순수 Java (v0.0.9) · v0.1.2 symlink/0-byte-stream guard · v0.1.4 NOFOLLOW_LINKS open · 파일로 내보내기/파일에서 불러오기
  AppSummary.java          앱 정보 · 진단 한 줄 요약 배지와 백업 내보내기 요약 문구(버전·권한·노선/역·내 노선 수) — 순수 Java (v0.1.0)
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
  StopEstimate.java        시간 비례 추정 정거장을 `시간 기준 약 N정거장`·`… N정거장 전`으로 표기, 정거장 수 미상 분 단위 안내·카드 미리 알림 줄 — 순수 Java (v0.1.17)
  DelayNotice.java         정체·지연 시 예상 도착 시각 변경 한 줄(±분 보정 + 실측 평균, 변경 없음·일시정지 중 생략) — 순수 Java (v0.1.17)
  VoiceGuide.java          하차 알림 음성 안내 문구(미리 알림·환승역·하차 · 읽기 정리) — 순수 Java (v0.1.18)
  RideRestart.java         [다시 타기] 지연 보정 프리셋·최근 하차 기록에서 같은 구간 재시작 규칙 — 순수 Java (v0.1.22)
  TransferLink.java        ★즐겨찾기 두 구간 환승 연결·연결 목록 편집(move·withoutThird·dropThird)·'환승 대기' 문구 — 순수 Java (v0.1.22, v0.1.24, v0.1.25)
  NumericInput.java        숫자 입력 검증·1단위 스텝·입력 초안(Draft) 규칙 — 순수 Java (v0.1.21~22)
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

</div>

## 디자인 규칙

<div align="left">

- **순수 무채색 단색 배경만**: 라이트 `#FFFFFF`, 다크 `#000000`. 그라데이션·앰비언트 오브·색조 배경 없음.
- **Liquid Glass 프레임**: PadFont/PadCTS와 같은 플로팅 하단 독, `dock_glass_pct`·`card_glass_pct` 슬라이더(0% 불투명 → 100% 맑은 유리), 그림자는 유리 바깥에만. v0.1.19부터 서리 블러 없이 선명한 반투명 크리스탈 유리(`LiquidGlassTabBar`)이고 스펙큘러 림·렌즈 하이라이트는 탭 바 유리 조각에만 있습니다.
- **다이얼로그는 항상 불투명**(`GlassOpacity.DIALOG_PERCENT = 0`) — 두 슬라이더와 무관.
- 슬라이더는 플랫폼 `SeekBar`(스크롤 컨테이너 안에서 세로 스와이프를 양보하고 터치 슬롭 뒤에만 드래그) + 8 dp 얇은 트랙(`GlassSliderTrack`).
- 명확한 섹션 머리글, 카드당 하나의 책임, 터치 대상 48×48 dp 이상, 좁은 창에서 버튼 세로 배치, 아이콘 선택 타일은 같은 크기 그리드 + 체크 배지, 라이트/다크 텍스트 대비 WCAG AA(4.5:1) 이상.

</div>

</details>

가로 태블릿의 업데이트 팝업 등 실기기 확인이 필요한 항목과 버전별 기록은 [이전 README 전문](https://github.com/WaraGe/NextStop/blob/2bfbfb53a7f96512d7bd5d6f21becd11233f6056/README.md)에 정리되어 있습니다.

<details>
<summary>추가 링크</summary>

[v1.0.0](docs/releases/v1.0.0.md) · [v0.1.43](docs/releases/v0.1.43.md) · [v0.1.42](docs/releases/v0.1.42.md) · [v0.1.41](docs/releases/v0.1.41.md) · [v0.1.40](docs/releases/v0.1.40.md) · [v0.1.39](docs/releases/v0.1.39.md) · [v0.1.38](docs/releases/v0.1.38.md) · [v0.1.37](docs/releases/v0.1.37.md) · [v0.1.36](docs/releases/v0.1.36.md) · [v0.1.35](docs/releases/v0.1.35.md) · [v0.1.34](docs/releases/v0.1.34.md) · [v0.1.33](docs/releases/v0.1.33.md) · [v0.1.32](docs/releases/v0.1.32.md) · [v0.1.31](docs/releases/v0.1.31.md) · [v0.1.30](docs/releases/v0.1.30.md) · [v0.1.29](docs/releases/v0.1.29.md) · [v0.1.28](docs/releases/v0.1.28.md) · [v0.1.27](docs/releases/v0.1.27.md) · [v0.1.26](docs/releases/v0.1.26.md) · [v0.1.25](docs/releases/v0.1.25.md) · [v0.1.24](docs/releases/v0.1.24.md) · [v0.1.23](docs/releases/v0.1.23.md) · [v0.1.22](docs/releases/v0.1.22.md) · [v0.1.21](docs/releases/v0.1.21.md) · [v0.1.20](docs/releases/v0.1.20.md) · [v0.1.19](docs/releases/v0.1.19.md) · [v0.1.18](docs/releases/v0.1.18.md) · [v0.1.17](docs/releases/v0.1.17.md) · [v0.1.16](docs/releases/v0.1.16.md) · [v0.1.15](docs/releases/v0.1.15.md) · [v0.1.14](docs/releases/v0.1.14.md) · [v0.1.13](docs/releases/v0.1.13.md) · [v0.1.12](docs/releases/v0.1.12.md) · [v0.1.11](docs/releases/v0.1.11.md) · [v0.1.10](docs/releases/v0.1.10.md) · [v0.1.9](docs/releases/v0.1.9.md) · [v0.1.8](docs/releases/v0.1.8.md) · [v0.1.7](docs/releases/v0.1.7.md) · [v0.1.6](docs/releases/v0.1.6.md) · [v0.1.5](docs/releases/v0.1.5.md) · [v0.1.4](docs/releases/v0.1.4.md) · [v0.1.3](docs/releases/v0.1.3.md) · [v0.1.2](docs/releases/v0.1.2.md) · [v0.1.1](docs/releases/v0.1.1.md) · [v0.1.0](docs/releases/v0.1.0.md) · [v0.0.9](docs/releases/v0.0.9.md) · [v0.0.8](docs/releases/v0.0.8.md) · [v0.0.7](docs/releases/v0.0.7.md) · [v0.0.6](docs/releases/v0.0.6.md) · [참고 앱](docs/BENCHMARK.md) · [데이터 출처](docs/SOURCES.md)

</details>

## 라이선스

GPL-3.0-only. `LICENSE`와 `THIRD_PARTY_NOTICES.md`를 보세요.

</div>
