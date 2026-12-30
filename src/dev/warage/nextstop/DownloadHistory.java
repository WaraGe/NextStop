// SPDX-License-Identifier: GPL-3.0-only
// NextStop v0.1.33 → v0.1.34 — last three update-download outcomes (result · time · attempts ·
// elapsed ms · reason) with a failed-row detail dialog and [다시 받기] shortcut, pure Java.
package dev.warage.nextstop;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * NextStop v0.1.33 (PadCTS v1.3.14 · PayCal v0.5.9 · SmoothOS v0.5.3 패리티): 앱 업데이트를
 * 내려받은 마지막 {@link #MAX_RECORDS}(10)건의 결과를 구조화해 보관한다.
 *
 * <ul>
 *   <li>{@link Record#result} — {@link #RESULT_OK}({@code ok}) · {@link #RESULT_CANCELED}
 *       ({@code canceled}, 사용자 [다운로드 취소]) · {@link #RESULT_SPACE}({@code space}, 저장 공간
 *       부족) · {@link #RESULT_SHA}({@code sha}, SHA-256 검증 실패) · {@link #RESULT_FAILED}
 *       ({@code failed}, 그 밖의 실패);</li>
 *   <li>{@link Record#atMs} — 다운로드가 끝난 시각(정상 범위만);</li>
 *   <li>{@link Record#attempts} — 실제로 시도한 횟수(1..{@link #MAX_ATTEMPTS}, 재시도 포함);</li>
 *   <li>{@link Record#elapsedMs} — 끝까지 걸린 시간(ms, 1..{@link #MAX_ELAPSED_MS});</li>
 *   <li>{@link Record#file} — 성공한 검증 APK 파일 이름(정리·토큰 마스킹·{@link #MAX_FILE_CHARS});</li>
 *   <li>{@link Record#detail} — 취소·실패 원문(정리·토큰 마스킹·{@link #MAX_DETAIL_CHARS}).</li>
 * </ul>
 *
 * <p>{@link #line(Record, String)}이 카드 한 줄 — {@code 성공 · 12-29 22:40 · 시도 1회 · 376 ms ·
 * NextStop-0.1.33.apk} / {@code 취소 · 12-29 22:40 · 시도 1회 · 120 ms} / {@code 실패 · 12-29 22:40 ·
 * 시도 3회 · 2,400 ms — HTTP 503} — 을 만들고, {@link #append} · {@link #parse}는 손상·조작된 값을
 * 예외 없이 버리며 10건이 최악의 크기(따옴표 200자)여도 {@link #MAX_RAW_CHARS} 안에 왕복한다.
 * 성공/실패 필터({@link #FILTER_ALL} · {@link #FILTER_SUCCESS} · {@link #FILTER_FAILURE})와
 * 건수 배지({@link #chipLabel}) · 요약({@link #summaryLine}) · 빈 필터 문구({@link #emptyFilterText})를
 * 제공한다. 실패 분류는 {@link UpdateHistory#failureReason(String)}를 그대로 재사용한다.
 *
 * <p>v0.1.34 (PadCTS v1.3.15 · SmoothOS v0.5.4 패리티): 실패 기록({@code space} · {@code sha} ·
 * {@code failed})은 상세 다이얼로그를 연다 — {@link #detailTitle(Record)}, {@link
 * #detailMessage(Record, String)}, {@link #detailA11y(Record, String)} — 토큰을 가린 전체 사유(최대
 * {@link #MAX_DETAIL_CHARS} = 200자), 소요 ms, 시각, 다음 행동({@link #nextAction(Record)})을 보여
 * 주고 {@link #retryable(Record)}이 참이면 {@code [다시 받기]} 바로가기를 붙인다.
 */
public final class DownloadHistory {
  private DownloadHistory() {}

  /**
   * v0.1.38: 카드·진단 보고서에 남기는 최대 기록 수 — 최근 3건에서 10건으로 늘렸다(PayCal v0.6.4 10건
   * 기록 한도 패리티, 기존 3건 데이터는 그대로 읽힌다).
   */
  public static final int MAX_RECORDS = 10;
  /**
   * v0.1.38: 저장된 이력 문자열의 최대 길이 — 넘으면 손상된 값으로 보고 읽지 않는다.
   * 10건 최악치(따옴표 80/200자, 시도·ms·SHA 앞부분 포함)가 왕복하도록 16,384자(PayCal v0.6.4 패리티).
   */
  public static final int MAX_RAW_CHARS = 16384;
  /** 한 기록에 남기는 파일 이름의 최대 글자 수(서로게이트 안전). */
  public static final int MAX_FILE_CHARS = 80;
  /** 한 기록에 남기는 취소·실패 원문의 최대 글자 수(서로게이트 안전). */
  public static final int MAX_DETAIL_CHARS = 200;
  /** 시도 횟수로 받아들이는 최대 값 — 넘거나 0 이하이면 기록하지 않는다. */
  public static final int MAX_ATTEMPTS = 10;
  /**
   * v0.1.35 (SmoothOS v0.5.5 · PadRemote v0.1.33 패리티): 기대/실제 SHA-256 에서 보관하는 hex
   * 글자 수 — 다이제스트 앞부분만 저장해 전체 해시를 이력·진단에 남기지 않는다.
   */
  public static final int MAX_SHA_STORE_CHARS = 16;
  /** v0.1.35: 요약 줄({@code SHA 기대 … · 실제 …})에 보여 주는 SHA-256 hex 앞 글자 수. */
  public static final int SHA_PREFIX_CHARS = 8;
  /** 경과 시간(ms)으로 받아들이는 최대 값(10분) — 넘으면 손상된 값으로 본다. */
  public static final long MAX_ELAPSED_MS = 600000L;
  /** 정리 전에 들여다보는 원문 최대 길이(거대한 예외 문구 방어). */
  static final int MAX_RAW_DETAIL_CHARS = 2048;
  /** 저장 시각의 정상 상한 — {@link UpdateHistory}와 같은 기준({@link BackupStamp#MAX_AT_MS}). */
  public static final long MAX_TIME_MS = BackupStamp.MAX_AT_MS;

  /** 검증된 APK를 받아 대기 상태로 둔 성공. */
  public static final String RESULT_OK = "ok";
  /** 사용자가 [다운로드 취소]로 끊은 결과. */
  public static final String RESULT_CANCELED = "canceled";
  /** 저장 공간 부족(ENOSPC)으로 멈춘 결과. */
  public static final String RESULT_SPACE = "space";
  /** SHA-256 검증 실패. */
  public static final String RESULT_SHA = "sha";
  /** 그 밖의 다운로드 실패. */
  public static final String RESULT_FAILED = "failed";

  /** v0.1.34: 저장 공간 부족일 때의 다음 행동 — 공간을 비우기 전에는 [다시 받기]가 없어 그 버튼을 언급하지 않는다. */
  public static final String ACTION_SPACE = "저장 공간을 확보한 뒤 [업데이트 설치]를 다시 눌러 받으세요.";
  /** v0.1.34: SHA-256 검증 실패일 때의 다음 행동. */
  public static final String ACTION_SHA = "같은 릴리스를 [다시 받기]로 다시 내려받아 SHA-256을 다시 확인하세요.";
  /** v0.1.34: 오프라인일 때의 다음 행동. */
  public static final String ACTION_OFFLINE = "인터넷 연결을 확인한 뒤 [다시 받기]를 누르세요.";
  /** v0.1.34: HTTP 403(요청 한도·접근 거부)일 때의 다음 행동. */
  public static final String ACTION_FORBIDDEN =
      "GitHub 요청 한도일 수 있습니다. 15분 뒤 다시 시도하거나 [릴리스 페이지 열기]를 누르세요.";
  /**
   * v0.1.40(PayCal v0.6.7 · PadGuard v0.3.13 · SmoothOS v0.6.1 파리티): HTTP 5xx(500~599) 서버 오류
   * 실패 때의 전용 다음 행동 — 잠시 뒤 다시 받도록 안내한다(기존 "GitHub 서버가 잠시 바빴습니다" 문장을 대신한다).
   */
  public static final String ACTION_HTTP_5XX = "서버가 잠시 응답하지 않았어요(HTTP 5xx). 잠시 뒤 [다시 받기]를 눌러 주세요.";
  /**
   * v0.1.40(PayCal v0.6.7 · PadGuard v0.3.13 파리티): 403 아닌 HTTP 4xx(요청 거부·파일 없음) 실패 때의
   * 전용 다음 행동 — 릴리스 페이지에서 직접 받도록 안내한다.
   */
  public static final String ACTION_HTTP_4XX = "요청한 파일을 찾을 수 없거나 요청이 거부됐어요(HTTP 4xx). 릴리스 페이지에서 다시 받아 주세요.";
  /**
   * v0.1.40(PayCal v0.6.7 · PadGuard v0.3.13 파리티): 차단(리다이렉트 차단·허용되지 않은 받기 주소) 전용
   * 다음 행동 — 릴리스 페이지에서 직접 받도록 안내한다.
   */
  public static final String ACTION_BLOCKED = "안전하지 않은 주소로 판단해 멈췄어요. 릴리스 페이지에서 직접 받아 주세요.";
  /** v0.1.34: 시간 초과일 때의 다음 행동. */
  public static final String ACTION_TIMEOUT = "네트워크가 느립니다. 연결을 확인한 뒤 [다시 받기]를 누르세요.";
  /** v0.1.34: 보안 연결 실패일 때의 다음 행동. */
  public static final String ACTION_TLS = "기기의 날짜·시간을 확인한 뒤 [다시 받기]를 누르세요.";
  /** v0.1.34: 리다이렉트 차단·응답 형식 오류일 때의 다음 행동. */
  public static final String ACTION_BAD_RESPONSE =
      "받기 주소가 차단되었거나 응답 형식이 올바르지 않습니다. 잠시 뒤 [업데이트 확인]을 다시 누르세요.";
  /** v0.1.34: 분류되지 않는 실패일 때의 다음 행동. */
  public static final String ACTION_GENERIC = "잠시 뒤 [다시 받기]를 누르세요.";
  /** v0.1.36 (PadCTS v1.3.17 · SmoothOS v0.5.7 파리티): API 다이제스트와 .sha256 자산이 다를 때의 다음 행동. */
  public static final String ACTION_DIGEST =
      "API 다이제스트와 체크섬 파일의 값이 서로 달라 업데이트를 중단했어요. 잠시 뒤 [다시 받기]를 눌러 보세요.";
  /** v0.1.36 (SmoothOS v0.5.7 파리티): 게시된 .sha256 자산 자체가 손상되었을 때의 다음 행동. */
  public static final String ACTION_SHA_ASSET =
      "게시된 체크섬 파일이 손상되었습니다. 잠시 뒤 [다시 받기]를 눌러 보세요.";
  /** v0.1.36: 성공 기록의 상세 다이얼로그 제목. */
  public static final String DETAIL_TITLE_OK = "다운로드 성공 상세";
  /** v0.1.36: 실패 상세 다이얼로그의 기본 제목. */
  public static final String DETAIL_TITLE_PLAIN = "받기 실패 상세";
  /**
   * v0.1.37 (PayCal v0.6.3 · PadCTS v1.3.18 파리티): 기록 영역을 한 줄 요약으로 접을 수 있는
   * 최소 건수 — 확인 기록과 받기 기록이 둘 다 이 값 이상일 때.
   */
  public static final int MIN_COMPRESS_RECORDS = 3;
  /** v0.1.37 (PayCal v0.6.3 파리티): [파일 지우기] 확인 창 제목. */
  public static final String DELETE_CONFIRM_TITLE = "대기 파일 지우기";
  /**
   * v0.1.40(PadCTS v1.3.22 · PayCal v0.6.7 파리티): 다운로드 기록 블록을 접었을 때 남기는 행 수 —
   * 최신 5건만 보여 주고 [자세히 보기]로 최대 10건을 펼친다.
   */
  public static final int COLLAPSED_VISIBLE_RECORDS = 5;
  /**
   * v0.1.40: 다운로드 기록 블록이 접히는 최소 건수 — 표시 목록에 유효 기록이 6건 이상일 때만
   * 접는다(5건 이하는 그대로 전부 보인다).
   */
  public static final int MIN_COLLAPSE_RECORDS = COLLAPSED_VISIBLE_RECORDS + 1;

  // ---------------------------------------------------------------- v0.1.38 필터 칩 확장 (PadGuard v0.3.11 · PadCTS v1.3.20 · PadFont v1.3.17 패리티)

  /** 받기 이력 필터 칩 — 전체(알 수 없는 값도 전체로 본다). */
  public static final String FILTER_ALL = "all";
  /** 받기 이력 필터 칩 — 성공만(기존 값 유지). */
  public static final String FILTER_SUCCESS = "success";
  /** v0.1.38: HTTP 403(요청 한도·접근 거부) 실패만. */
  public static final String FILTER_HTTP_403 = "http403";
  /** v0.1.38: HTTP 5xx(500~599) 서버 오류 실패만. */
  public static final String FILTER_HTTP_5XX = "http5xx";
  /** v0.1.38: 시간 초과 실패만. */
  public static final String FILTER_TIMEOUT = "timeout";
  /** v0.1.38: 체크섬 불일치(받은 파일 해시 불일치·API 다이제스트 불일치·해시 검증 실패)만. */
  public static final String FILTER_CHECKSUM = "checksum";
  /** v0.1.38: 게시된 체크섬 파일(.sha256) 손상 실패만. */
  public static final String FILTER_SHA_ASSET = "shaasset";
  /** v0.1.38: 저장 공간 부족 실패만. */
  public static final String FILTER_SPACE = "space";
  /**
   * v0.1.42(PayCal v0.6.9 · PadFont v1.3.22 · PadGuard v0.3.15 파리티): 보안 연결(TLS) 실패만 —
   * 그 밖의 실패와 분리한 전용 분류 칩·건수.
   */
  public static final String FILTER_TLS = "tls";
  /** v0.1.38: 이름 붙은 분류 밖의 모든 실패(오프라인·403 아닌 4xx·리다이렉트 차단·알 수 없는 오류). */
  public static final String FILTER_OTHER = "other";
  private static final String[] FILTER_KEYS = {
    FILTER_ALL, FILTER_SUCCESS, FILTER_HTTP_403, FILTER_HTTP_5XX, FILTER_TIMEOUT, FILTER_CHECKSUM,
    FILTER_SHA_ASSET, FILTER_SPACE, FILTER_TLS, FILTER_OTHER
  };
  /**
   * v0.1.38: v0.1.37까지 쓰던 3번째 칩 값. v0.1.38부터는 실패를 분류별 칩으로 나누므로 이 값은
   * 알 수 없는 값과 같게 전체로 본다(옛 저장값·회전 상태는 normalizeFilter가 전체로 돌려준다).
   */
  public static final String FILTER_FAILURE = "failure";
  /**
   * v0.1.41(PayCal v0.6.8 · PadGuard v0.3.14 파리티): 선택한 다운로드 기록 필터를 기억하는 ui prefs 키
   * (공유 "ui" 저장소) — v0.1.40까지 update prefs의 {@code download_filter}에서 옮겨 왔다.
   */
  public static final String PREF_FILTER = "download_history_filter";
  /** v0.1.41: 저장된 다운로드 필터 값으로 인정하는 최대 글자 수(가장 긴 실제 키는 "checksum" = 8). */
  public static final int MAX_FILTER_CHARS = 16;

  /** 다운로드 결과 한 건. */
  public static final class Record {
    public final String result;
    public final long atMs;
    public final String file;
    public final String detail;
    public final int attempts;
    public final long elapsedMs;
    /** v0.1.35: 체크섬 실패 기록의 기대 SHA-256 앞부분(hex 소문자, 최대 16자), 아니면 "". */
    public final String shaExpected;
    /** v0.1.35: 체크섬 실패 기록의 실제 SHA-256 앞부분(hex 소문자, 최대 16자), 아니면 "". */
    public final String shaActual;

    Record(
        String result, long atMs, String file, String detail, int attempts, long elapsedMs) {
      this(result, atMs, file, detail, attempts, elapsedMs, "", "");
    }

    /**
     * v0.1.35 (SmoothOS v0.5.5 · PadRemote v0.1.33 패리티): 기대/실제 SHA-256 앞부분을 함께 담는
     * 기록. 값은 실패 기록({@code sha} · {@code space} · {@code failed})에만 보관하고 hex
     * 소문자 {@link #MAX_SHA_STORE_CHARS}자로 정리한다 — 성공·취소 기록은 빈 값이다.
     */
    public Record(
        String result, long atMs, String file, String detail, int attempts, long elapsedMs,
        String shaExpected, String shaActual) {
      this.result = normalizeResult(result);
      this.atMs = atMs;
      this.file = cleanFile(file);
      this.detail = cleanDetail(detail);
      this.attempts = cleanAttempts(attempts);
      this.elapsedMs = cleanElapsed(elapsedMs);
      boolean failure = RESULT_SHA.equals(this.result)
          || RESULT_SPACE.equals(this.result) || RESULT_FAILED.equals(this.result);
      this.shaExpected = failure ? cleanSha(shaExpected) : "";
      this.shaActual = failure ? cleanSha(shaActual) : "";
    }

    /** 검증된 다운로드 성공일 때만 참. */
    public boolean ok() {
      return RESULT_OK.equals(result);
    }
  }

  /** 소문자 결과 코드가 다섯 가지 중 하나면 그 값, 아니면 "". */
  public static String normalizeResult(String raw) {
    if (raw == null) return "";
    String r = raw.trim().toLowerCase(Locale.ROOT);
    if (RESULT_OK.equals(r)
        || RESULT_CANCELED.equals(r)
        || RESULT_SPACE.equals(r)
        || RESULT_SHA.equals(r)
        || RESULT_FAILED.equals(r)) {
      return r;
    }
    return "";
  }

  /**
   * 다운로드 결과(성공 여부·reasonKey·detail)를 저장용 결과 코드로 바꾼다. 취소는
   * {@code interrupted}(AppUpdater의 인터럽트 오류), 공간 부족은 {@link AppUpdater#isSpaceFailure},
   * SHA 실패는 {@code update_sha_failed}다.
   */
  public static String resultFor(boolean ok, String reasonKey, String detail) {
    if (ok) return RESULT_OK;
    // v0.1.36: API 다이제스트 불일치(update_digest_failed)와 .sha256 자산 손상(sha-asset)도
    // 체크섬 실패(sha)로 기록한다 — 분류된 제목 · SHA 다음 행동 · [다시 받기]를 받는다.
    if ("update_sha_failed".equals(reasonKey) || "update_digest_failed".equals(reasonKey)) return RESULT_SHA;
    String d = detail == null ? "" : detail.trim().toLowerCase(Locale.ROOT);
    if (d.equals("interrupted")) return RESULT_CANCELED;
    if (AppUpdater.isSpaceFailure(detail)) return RESULT_SPACE;
    if (d.equals("digest-disagree") || d.equals("sha-256 mismatch")
        || d.equals("apk integrity check failed") || d.startsWith("sha-asset")) {
      return RESULT_SHA;
    }
    return RESULT_FAILED;
  }

  /** 결과 코드의 짧은 이름 — 성공 · 취소 · 실패. 알 수 없는 코드는 빈 문자열. */
  public static String resultLabel(String result) {
    String r = normalizeResult(result);
    if (RESULT_OK.equals(r)) return "성공";
    if (RESULT_CANCELED.equals(r)) return "취소";
    if (r.isEmpty()) return "";
    return "실패";
  }

  /**
   * 실패 원인 분류 — 저장 공간 부족 · 체크섬 불일치 · API 다이제스트 불일치 · 체크섬 파일 손상 ·
   * SHA-256 검증 실패 · 분류된 사유 · 정제한 원문. 없으면 "".
   *
   * <p>v0.1.36 (PadCTS v1.3.17 · PayCal v0.6.2 · SmoothOS v0.5.7 파리티): 예전에는 모든 체크섬 실패를
   * "SHA-256 검증 실패" 하나로 보여 주어, 받은 파일이 손상된 것(체크섬 불일치) · 두 공개 값이 서로
   * 다른 것(API 다이제스트 불일치) · 게시된 .sha256 자산 자체가 깨진 것(체크섬 파일 손상)을 구분할 수 없었다.
   */
  public static String reason(Record rec) {
    if (rec == null) return "";
    if (RESULT_OK.equals(rec.result) || RESULT_CANCELED.equals(rec.result)) return "";
    if (RESULT_SPACE.equals(rec.result)) return "저장 공간 부족";
    if (isShaAssetDamaged(rec)) return "체크섬 파일 손상";
    if (isDigestDisagree(rec)) return "API 다이제스트 불일치";
    if (isChecksumMismatch(rec)) return "체크섬 불일치";
    if (RESULT_SHA.equals(rec.result)) return "SHA-256 검증 실패";
    String why = UpdateHistory.failureReasonDetail(rec.detail);
    if (!why.isEmpty()) return why;
    return rec.detail;
  }

  /** v0.1.36: 두 공개 출처(API 자산 digest 와 .sha256 자산)가 서로 달라 실패한 기록인지. */
  public static boolean isDigestDisagree(Record rec) {
    if (rec == null || rec.ok() || RESULT_CANCELED.equals(rec.result)) return false;
    return "digest-disagree".equalsIgnoreCase(cleanDetail(rec.detail));
  }

  /** v0.1.36: 게시된 .sha256 자산 자체의 내용이 손상되어 실패한 기록인지 ("sha-asset" / "sha-asset:len65"). */
  public static boolean isShaAssetDamaged(Record rec) {
    if (rec == null || rec.ok() || RESULT_CANCELED.equals(rec.result)) return false;
    String d = cleanDetail(rec.detail).toLowerCase(Locale.ROOT);
    return d.equals(AppUpdater.SHA_ASSET) || d.startsWith(AppUpdater.SHA_ASSET + ":");
  }

  /** v0.1.36: 내려받은 파일의 SHA-256 이 기대값과 다르거나 무결성 검사에서 걸린 기록인지. */
  public static boolean isChecksumMismatch(Record rec) {
    if (rec == null || rec.ok() || RESULT_CANCELED.equals(rec.result)) return false;
    String d = cleanDetail(rec.detail);
    return "SHA-256 mismatch".equalsIgnoreCase(d) || "APK integrity check failed".equalsIgnoreCase(d);
  }

  /**
   * v0.1.36 (SmoothOS v0.5.7 파리티): 손상된 {@code .sha256} 자산 실패 토큰("sha-asset:len65")의 원인
   * 코드 — len65 · name · two · empty, 원인이 없거나 알 수 없으면 format. 다른 오류는 "".
   */
  public static String shaAssetCause(String rawError) {
    String clean = UpdateHistory.sanitizeError(rawError);
    if (clean.isEmpty()) return "";
    String lower = clean.toLowerCase(Locale.ROOT);
    if (!lower.equals(AppUpdater.SHA_ASSET) && !lower.startsWith(AppUpdater.SHA_ASSET + ":")) return "";
    String rest = lower.substring(AppUpdater.SHA_ASSET.length());
    if (rest.startsWith(":")) rest = rest.substring(1);
    if (rest.equals(AppUpdater.ASSET_LEN65) || rest.equals(AppUpdater.ASSET_NAME)
        || rest.equals(AppUpdater.ASSET_TWO) || rest.equals(AppUpdater.ASSET_EMPTY)) {
      return rest;
    }
    return AppUpdater.ASSET_FORMAT;
  }

  /** v0.1.36: 손상 원인 코드의 짧은 한국어 이름 — 65자 해시 · 파일명 속 해시 · 서로 다른 해시 2개 · 빈 파일 · 형식 오류. */
  public static String shaAssetCauseWord(String cause) {
    if (AppUpdater.ASSET_LEN65.equals(cause)) return "65자 해시";
    if (AppUpdater.ASSET_NAME.equals(cause)) return "파일명 속 해시";
    if (AppUpdater.ASSET_TWO.equals(cause)) return "서로 다른 해시 2개";
    if (AppUpdater.ASSET_EMPTY.equals(cause)) return "빈 파일";
    if (AppUpdater.ASSET_FORMAT.equals(cause)) return "형식 오류";
    return "";
  }

  /** v0.1.36 (SmoothOS v0.5.7 파리티): {@code 체크섬 파일 손상 · 원인: 65자 해시}. 다른 오류면 "". */
  public static String shaAssetSummaryLine(String rawError) {
    String cause = shaAssetCause(rawError);
    if (cause.isEmpty()) return "";
    String word = shaAssetCauseWord(cause);
    return word.isEmpty() ? "" : "체크섬 파일 손상 · 원인: " + word;
  }

  /**
   * v0.1.36 (SmoothOS v0.5.6 · PadCTS v1.3.17 파리티): API 다이제스트 불일치의 두 공개 값 앞부분 —
   * {@code API 다이제스트 01234567… · 체크섬 fedcba98…}. 한쪽이라도 비면 "". 파일 해시 불일치의
   * {@link #shaSummaryLine(String, String)}과 다른 문구다.
   */
  public static String shaApiSummaryLine(String apiDigest, String checksumAsset) {
    String e = shaPrefix(apiDigest);
    String a = shaPrefix(checksumAsset);
    if (e.isEmpty() || a.isEmpty()) return "";
    return "API 다이제스트 " + e + " · 체크섬 " + a;
  }

  /**
   * v0.1.37 (PayCal v0.6.3 · PadCTS v1.3.18 · PadFont v1.3.16 파리티): 받기 기록의 결과별 건수 한 줄 —
   * {@code 성공 1 · 취소 1 · 실패 1 · 체크섬 파일 손상 ×1, API 다이제스트 불일치 ×1}. 성공은
   * {@code ok}, 취소는 {@code canceled}, 그 밖의 결과(space · sha · failed)는 실패로 세고 실패 사유는
   * 처음 나온 순서로 엮는다. 기록이 없으면 "".
   */
  public static String countsLine(List<Record> records) {
    if (records == null) return "";
    int total = 0;
    int ok = 0;
    int canceled = 0;
    int failed = 0;
    Map<String, Integer> reasons = new java.util.LinkedHashMap<>();
    for (Record r : records) {
      if (r == null) continue;
      if (total >= MAX_RECORDS) break;
      String res = normalizeResult(r.result);
      if (res.isEmpty()) continue;
      total++;
      if (RESULT_OK.equals(res)) {
        ok++;
      } else if (RESULT_CANCELED.equals(res)) {
        canceled++;
      } else {
        failed++;
        String why = countReasonLabel(r);
        if (!why.isEmpty()) {
          Integer prev = reasons.get(why);
          reasons.put(why, prev == null ? 1 : prev + 1);
        }
      }
    }
    if (total == 0) return "";
    StringBuilder sb = new StringBuilder("성공 ").append(ok).append(" · 취소 ").append(canceled)
        .append(" · 실패 ").append(failed);
    if (!reasons.isEmpty()) {
      sb.append(" · ");
      boolean first = true;
      for (Map.Entry<String, Integer> e : reasons.entrySet()) {
        if (!first) sb.append(", ");
        first = false;
        sb.append(e.getKey()).append(" ×").append(e.getValue());
      }
    }
    return sb.toString();
  }

  /** v0.1.37: 건수 줄에 쓰는 짧은 실패 사유 — 분류 라벨(HTTP 403의 괄호 설명은 뗌) 또는 "알 수 없는 오류". */
  public static String countReasonLabel(Record rec) {
    if (rec == null) return "";
    if (RESULT_SPACE.equals(rec.result)) return "저장 공간 부족";
    if (isShaAssetDamaged(rec)) return "체크섬 파일 손상";
    if (isDigestDisagree(rec)) return "API 다이제스트 불일치";
    if (isChecksumMismatch(rec)) return "체크섬 불일치";
    if (RESULT_SHA.equals(rec.result)) return "SHA-256 검증 실패";
    // v0.1.40 감사: 200자 상세의 120자 뒤에 있는 HTTP 상태·시간 초과 문구도 분류해서 짧은 라벨로 적는다.
    String why = UpdateHistory.failureReasonDetail(rec.detail);
    if (why.startsWith("HTTP 403")) return "HTTP 403";
    if (!why.isEmpty()) return why;
    return "알 수 없는 오류";
  }

  /** v0.1.37: 정상 기록 수(널 아님 · 알 수 없는 결과 건너뜀, 최대 {@link #MAX_RECORDS}건) — 압축 표시 판단에 쓴다. */
  public static int validCount(List<Record> records) {
    if (records == null) return 0;
    int n = 0;
    for (Record r : records) {
      if (r == null) continue;
      // v0.1.38 감사: filter·countsLine과 같은 기준 — 알 수 없는 결과 코드는 세지 않는다.
      if (normalizeResult(r.result).isEmpty()) continue;
      if (++n >= MAX_RECORDS) break;
    }
    return n;
  }

  /**
   * v0.1.37 (PayCal v0.6.3 · PadCTS v1.3.19 파리티): 가장 최근 실패(성공이 아닌 기록)의 짧은 분류
   * 이름 — 취소는 "취소", 실패는 사유 라벨({@link #countReasonLabel}). 최신이 성공뿐이거나 기록이
   * 없으면 "".
   * v0.1.40(PayCal v0.6.7 · PadGuard v0.3.13 파리티): 실패 라벨에 분류 이름을 함께 보여 준다 —
   * {@code HTTP 5xx · HTTP 503} · {@code 그 밖의 실패 · HTTP 404}. 이미 분류 이름으로 시작하면
   * (`HTTP 403` · `저장 공간 부족` · `시간 초과 (16초 예산)`) 중복해서 붙이지 않는다.
   */
  public static String newestFailureLabel(List<Record> records) {
    if (records == null) return "";
    int n = 0;
    for (Record r : records) {
      if (r == null) continue;
      if (++n > MAX_RECORDS) break;
      String res = normalizeResult(r.result);
      if (res.isEmpty() || RESULT_OK.equals(res)) continue;
      if (RESULT_CANCELED.equals(res)) return "취소";
      String label = failureLabelWithClass(r);
      return label.isEmpty() ? "실패" : label;
    }
    return "";
  }

  /**
   * v0.1.40(PayCal v0.6.7 · PadGuard v0.3.13 파리티): 실패 기록 하나의 라벨에 분류 이름을 병기한다 —
   * {@code HTTP 5xx · HTTP 503}. 취소·성공·null은 "".
   */
  public static String failureLabelWithClass(Record rec) {
    if (rec == null) return "";
    if (RESULT_CANCELED.equals(normalizeResult(rec.result))) return "취소";
    if (!isFailure(rec)) return "";
    String reason = countReasonLabel(rec);
    String cls = failureClassOf(rec);
    if (cls.isEmpty()) return reason;
    String label = filterLabel(cls);
    if (reason.isEmpty()) return label;
    if (reason.equals(label) || reason.startsWith(label)) return reason;
    return label + " \u00b7 " + reason;
  }

  /**
   * v0.1.42(PadRemote v0.1.41 · PadGuard v0.3.15 파리티): 대기 APK의 매니페스트 메타 한 값 —
   * {@code versionCode 52 · minSdk 28}. 모르는 값(0)은 빼고 둘 다 0이면 "".
   */
  public static String pendingMetaLine(long versionCode, int minSdk) {
    StringBuilder b = new StringBuilder();
    if (versionCode > 0L) b.append("versionCode ").append(Math.min(versionCode, 9_999_999_999L));
    if (minSdk > 0) {
      if (b.length() > 0) b.append(" \u00b7 ");
      b.append("minSdk ").append(Math.min(minSdk, 999));
    }
    return b.toString();
  }

  /**
   * v0.1.42(PadRemote v0.1.41 · PadGuard v0.3.15 파리티): 성공 상세·팝업에 들어가는 대기 APK 정보 줄 —
   * {@code 대기 APK 정보 · versionCode 52 · minSdk 28}. 메타를 모르면 "".
   */
  public static String pendingMetaInfoLine(long versionCode, int minSdk) {
    String meta = pendingMetaLine(versionCode, minSdk);
    return meta.isEmpty() ? "" : "대기 APK 정보 \u00b7 " + meta;
  }

  /**
   * v0.1.42(PadRemote v0.1.41 · PadGuard v0.3.15 파리티): 대기 APK의 설치 전 사전 안내 — 매니페스트
   * minSdk가 이 기기보다 높거나 versionCode가 이미 설치된 앱과 같으면 미리 알린다. 둘 다 정상이거나
   * 모르는 값(0)이면 ""(없는 값을 오해로 만들지 않는다). 둘 다 해당하면 minSdk 안내가 우선한다.
   */
  public static String pendingCompatNotice(
      int minSdk, long versionCode, int deviceSdk, long installedVersionCode) {
    if (minSdk > 0 && deviceSdk > 0 && minSdk > deviceSdk) {
      return "이 APK는 Android API " + Math.min(minSdk, 999) + " 이상이 필요해 이 기기(API "
          + Math.min(deviceSdk, 999) + ")에는 설치할 수 없어요.";
    }
    if (versionCode > 0L && installedVersionCode > 0L && versionCode == installedVersionCode) {
      return "이미 설치된 버전과 versionCode가 같아요(" + Math.min(versionCode, 9_999_999_999L)
          + "). 설치해도 버전이 바뀌지 않아요.";
    }
    return "";
  }

  /**
   * v0.1.37 (PayCal v0.6.3 · PadCTS v1.3.19 파리티): 대기 APK 요약 뒤에 서명 키 줄({@link #signerLine})을
   * 덧붙이는 7인자 상세 본문 — 성공·실패 상세와 롱프레스 복사가 같은 본문을 쓴다. 지문이 없으면
   * 5인자 본문 그대로다.
   */
  public static String detailMessage(
      Record rec, String timeText, String pendingName, long pendingSizeBytes, String pendingSha256,
      String pendingFingerprint, int signerState) {
    String base = detailMessage(rec, timeText, pendingName, pendingSizeBytes, pendingSha256);
    if (base.isEmpty()) return "";
    String pending = pendingSummary(pendingName, pendingSizeBytes, pendingSha256);
    if (pending.isEmpty()) return base;
    String signer = signerLine(pendingFingerprint, signerState);
    return signer.isEmpty() ? base : base + "\n" + signer;
  }

  /**
   * v0.1.42(PadRemote v0.1.41 · PadGuard v0.3.15 파리티): 대기 APK 정보 줄({@link #pendingMetaInfoLine})과
   * 설치 전 사전 안내({@link #pendingCompatNotice})를 서명 키 줄 아래에 덧붙이는 9인자 상세 본문 —
   * 성공 상세·복사 본문에서 대기 APK의 versionCode · minSdk · 설치 가능 여부를 먼저 보여 준다.
   * 덧붙일 내용이 비면 7인자 본문과 같다.
   */
  public static String detailMessage(
      Record rec,
      String timeText,
      String pendingName,
      long pendingSizeBytes,
      String pendingSha256,
      String pendingFingerprint,
      int signerState,
      String pendingMetaInfo,
      String compatNotice) {
    String base =
        detailMessage(
            rec, timeText, pendingName, pendingSizeBytes, pendingSha256, pendingFingerprint, signerState);
    if (base.isEmpty()) return "";
    StringBuilder sb = new StringBuilder(base);
    String meta = UpdateHistory.sanitizeError(pendingMetaInfo == null ? "" : pendingMetaInfo);
    if (!meta.isEmpty()) sb.append('\n').append(meta);
    String notice = UpdateHistory.sanitizeError(compatNotice == null ? "" : compatNotice);
    if (!notice.isEmpty()) sb.append('\n').append(notice);
    return sb.toString();
  }

  /**
   * v0.1.36 (PayCal v0.6.1 · PadCTS v1.3.17 파리티): 받아 둔 업데이트 파일 한 줄 —
   * {@code 받아 둔 업데이트 파일 · NextStop-0.1.36.apk · 674.97 KB · SHA-256 6b9dcba340e3…}.
   * 십진 크기(KB/MB/GB/TB)와 SHA-256 앞 12자(hex 검증 통과 값만)는 모르면 생략하고, 파일 이름이
   * 비면 "".
   */
  public static String pendingSummary(String name, long sizeBytes, String sha256) {
    String file = cleanFile(name);
    if (file.isEmpty()) return "";
    StringBuilder sb = new StringBuilder("받아 둔 업데이트 파일");
    sb.append(" \u00b7 ").append(file);
    if (sizeBytes > 0L) {
      String size = AppUpdater.formatBytes(sizeBytes);
      if (!size.isEmpty()) sb.append(" \u00b7 ").append(size);
    }
    String sha =
        AppUpdater.isSha256Hex(sha256)
            ? AppUpdater.shortSha(sha256.trim().toLowerCase(Locale.ROOT))
            : "";
    if (!sha.isEmpty()) sb.append(" \u00b7 SHA-256 ").append(sha);
    return sb.toString();
  }

  /**
   * v0.1.37 (SmoothOS v0.5.7 · PadCTS v1.3.18 · PayCal v0.6.3 파리티): 대기 APK 서명 키 요약 한 줄 —
   * {@code 대기 APK 서명 키 · 1388fdf8…38219 · 서명 일치}. 지문이 8자…6자 hex 모양이 아니면 빈 문자열.
   * 상태 문구는 {@link AppUpdater#signerSummaryText(int)}.
   */
  public static String signerLine(String fingerprint, int signerState) {
    if (fingerprint == null) return "";
    String fp = fingerprint.trim().toLowerCase(Locale.ROOT);
    if (fp.length() != 15 || fp.charAt(8) != '\u2026') return "";
    for (int i = 0; i < fp.length(); i++) {
      if (i == 8) continue;
      char c = fp.charAt(i);
      if (!((c >= '0' && c <= '9') || (c >= 'a' && c <= 'f'))) return "";
    }
    return "대기 APK 서명 키 · " + fp + " · " + AppUpdater.signerSummaryText(signerState);
  }

  /**
   * v0.1.37 (PayCal v0.6.3 · PadCTS v1.3.18 파리티): [파일 지우기] 확인 창 본문 — 파일 이름 ·
   * 십진 크기 · SHA-256 앞 12자와 경고를 보여 주고 한 번 더 누르게 한다(오조작 방지). 이름이 비면 "".
   */
  public static String deleteConfirmBody(String name, long sizeBytes, String sha256) {
    String file = cleanFile(name);
    if (file.isEmpty()) return "";
    StringBuilder sb = new StringBuilder("받아 둔 업데이트 파일을 지울까요?");
    sb.append("\n\n파일 · ").append(file);
    if (sizeBytes > 0L) {
      String size = AppUpdater.formatBytes(sizeBytes);
      if (!size.isEmpty()) sb.append("\n크기 · ").append(size);
    }
    String sha =
        AppUpdater.isSha256Hex(sha256)
            ? AppUpdater.shortSha(sha256.trim().toLowerCase(Locale.ROOT))
            : "";
    if (!sha.isEmpty()) sb.append("\nSHA-256 · ").append(sha);
    sb.append("\n\n지우면 [업데이트 설치]가 사라지고 다시 내려받아야 합니다.");
    return sb.toString();
  }

  /** v0.1.37: 안전한 한 줄 파일 이름 — 정리·토큰 마스킹 후 80자 상한. */
  public static String cleanFile(String raw) {
    if (raw == null) return "";
    return clip(UpdateHistory.sanitizeError(raw), MAX_FILE_CHARS);
  }

  /** v0.1.33: 안전한 한 줄 원문 — 정리·토큰 마스킹 후 200자 상한. */
  public static String cleanDetail(String raw) {
    if (raw == null) return "";
    String bounded =
        raw.length() > MAX_RAW_DETAIL_CHARS ? raw.substring(0, MAX_RAW_DETAIL_CHARS) : raw;
    return clip(UpdateHistory.sanitizeDetail(bounded), MAX_DETAIL_CHARS);
  }

  /** v0.1.33: 시도 횟수 — 1..{@link #MAX_ATTEMPTS}만 유지하고 아니면 0(모름). */
  public static int cleanAttempts(int attempts) {
    return attempts > 0 && attempts <= MAX_ATTEMPTS ? attempts : 0;
  }

  /** v0.1.33: 경과 ms — 1..{@link #MAX_ELAPSED_MS}만 유지하고 아니면 0(모름). */
  public static long cleanElapsed(long elapsedMs) {
    return elapsedMs > 0L && elapsedMs <= MAX_ELAPSED_MS ? elapsedMs : 0L;
  }

  /** v0.1.33: 카드·진단용 경과 시간 조각 — {@code 1,200 ms}, 값이 없으면 빈 문자열. */
  public static String elapsedText(long elapsedMs) {
    long ms = cleanElapsed(elapsedMs);
    if (ms <= 0L) return "";
    return String.format(Locale.ROOT, "%,d", ms) + " ms";
  }

  /**
   * v0.1.35 (SmoothOS v0.5.5 · PadRemote v0.1.33 패리티): 한 SHA-256 값에서 hex 숫자만 소문자로
   * 남기고 앞 {@link #MAX_SHA_STORE_CHARS}(16)자로 자른다 — 조작·외부 문자열이 다른 글자를
   * 이력이나 상세 창에 밀어 넣지 못하게 한다. hex 글자가 하나도 없으면 "".
   */
  public static String cleanSha(String raw) {
    if (raw == null) return "";
    StringBuilder b = new StringBuilder(MAX_SHA_STORE_CHARS);
    for (int i = 0; i < raw.length() && b.length() < MAX_SHA_STORE_CHARS; i++) {
      char c = Character.toLowerCase(raw.charAt(i));
      if ((c >= '0' && c <= '9') || (c >= 'a' && c <= 'f')) b.append(c);
    }
    return b.toString();
  }

  /**
   * v0.1.35: 한 SHA-256 의 앞 {@link #SHA_PREFIX_CHARS}(8)자 + 말줄임표 — 나머지는 가린다.
   * hex 글자가 없으면 "". 항상 9자 이하.
   */
  public static String shaPrefix(String raw) {
    String hex = cleanSha(raw);
    if (hex.isEmpty()) return "";
    return hex.substring(0, Math.min(SHA_PREFIX_CHARS, hex.length())) + "\u2026";
  }

  /**
   * v0.1.35 (SmoothOS v0.5.5 · PadRemote v0.1.33 패리티): 체크섬·무결성 실패의 기대/실제 SHA
   * 앞부분을 비교하는 한 줄 — {@code SHA 기대 01234567… · 실제 fedcba98…}. 둘 중 하나라도
   * 비면 부분 줄을 보여 주지 않도록 "".
   */
  public static String shaSummaryLine(String expected, String actual) {
    String e = shaPrefix(expected);
    String a = shaPrefix(actual);
    if (e.isEmpty() || a.isEmpty()) return "";
    return "SHA 기대 " + e + " · 실제 " + a;
  }

  /** 서로게이트 안전 상한 자르기(자르면 …). */
  private static String clip(String s, int maxChars) {
    if (s == null) return "";
    if (s.length() <= maxChars) return s;
    int end = Math.max(0, maxChars - 1);
    if (end > 0 && Character.isHighSurrogate(s.charAt(end - 1))) end--;
    return s.substring(0, end).trim() + "\u2026";
  }

  /**
   * 받기 이력 한 줄: {@code 성공 · 12-29 22:40 · 시도 1회 · 376 ms · NextStop-0.1.33.apk},
   * {@code 취소 · 12-29 22:40 · 시도 1회 · 120 ms}, {@code 실패 · 12-29 22:40 · 시도 3회 ·
   * 2,400 ms — HTTP 503}. null이면 "".
   * v0.1.36 (PadGuard v0.3.8 · PadCTS v1.3.17 파리티): 시각이 비거나 공백뿐이면 빈 문자열 — 읽을 수
   * 있는 시각이 없는 기록은 {@code " · 275 ms"}처럼 시각 없이 시작하는 줄을 만들지 않는다.
   */
  public static String line(Record rec, String timeText) {
    if (rec == null) return "";
    String label = resultLabel(rec.result);
    if (label.isEmpty()) return "";
    String t = timeText == null ? "" : timeText.trim();
    if (t.isEmpty()) return "";
    StringBuilder sb = new StringBuilder();
    sb.append(label);
    sb.append(" · ").append(t);
    if (rec.attempts > 0) sb.append(" · 시도 ").append(rec.attempts).append("회");
    String el = elapsedText(rec.elapsedMs);
    if (!el.isEmpty()) sb.append(" · ").append(el);
    String why = reason(rec);
    if (!why.isEmpty()) sb.append(" \u2014 ").append(why);
    if (rec.ok() && !rec.file.isEmpty()) sb.append(" · ").append(rec.file);
    return sb.toString();
  }

  // ---------------------------------------------------------------- v0.1.33 필터 · 요약 · v0.1.38 분류별 칩

  /**
   * v0.1.38 (PadGuard v0.3.11 · PadCTS v1.3.20 · PadFont v1.3.17 파리티): 실패 기록 한 건의 분류 —
   * {@link #FILTER_HTTP_403} · {@link #FILTER_HTTP_5XX} · {@link #FILTER_TIMEOUT} · {@link #FILTER_CHECKSUM} ·
   * {@link #FILTER_SHA_ASSET} · {@link #FILTER_SPACE} · {@link #FILTER_OTHER}. 성공·취소 기록은 "".
   * 이름 붙은 분류 밖의 모든 실패는 {@link #FILTER_OTHER}로 보내 실패가 어느 칩에도 속하지 않는 일을 막는다.
   */
  public static String failureClassOf(Record rec) {
    if (rec == null) return "";
    String res = normalizeResult(rec.result);
    if (res.isEmpty() || RESULT_OK.equals(res) || RESULT_CANCELED.equals(res)) return "";
    if (RESULT_SPACE.equals(res) || AppUpdater.isSpaceFailure(rec.detail)) return FILTER_SPACE;
    if (isShaAssetDamaged(rec)) return FILTER_SHA_ASSET;
    if (isDigestDisagree(rec) || isChecksumMismatch(rec) || RESULT_SHA.equals(res)) return FILTER_CHECKSUM;
    String detail = cleanDetail(rec.detail);
    // v0.1.40 감사(PadGuard v0.3.13 파리티): 200자 상세의 120자 뒤에 있는 HTTP 상태도 찾도록 상세 기준 분류.
    String why = UpdateHistory.failureReasonDetail(detail);
    int status = UpdateHistory.httpStatusDetail(detail);
    if (why.startsWith("HTTP 403") || status == 403) return FILTER_HTTP_403;
    if (status >= 500 && status <= 599) return FILTER_HTTP_5XX;
    if (why.startsWith("시간 초과")) return FILTER_TIMEOUT;
    // v0.1.42(PayCal v0.6.9 · PadFont v1.3.22 · PadGuard v0.3.15 파리티): 보안 연결(TLS) 실패는
    // 그 밖의 실패 안에 숨기지 않고 전용 분류 칩·건수로 분리한다(HTTP·시간 초과는 위에서 먼저).
    if ("보안 연결 실패".equals(why)) return FILTER_TLS;
    return FILTER_OTHER;
  }

  /**
   * v0.1.42(PadGuard v0.3.15 파리티): 다운로드 실패 분류 필터 키인지 — 전체·성공을 뺀 모든 분류 키.
   * 분류 칩 다시 탭 해제와 [기록 요약] 바로가기에 쓴다.
   */
  public static boolean isClassFilter(String filter) {
    if (!isValidFilter(filter)) return false;
    return !FILTER_ALL.equals(filter) && !FILTER_SUCCESS.equals(filter);
  }

  /**
   * v0.1.42(SmoothOS v0.6.4 · PadRemote v0.1.41 · PadFont v1.3.22 · PadGuard v0.3.15 파리티): 받기 이력
   * 칩 한 번 탭 뒤의 필터 — 이미 선택된 분류 칩을 다시 탭하면 전체로 해제하고, 다른 칩을 탭하면 그 칩을
   * 고른다(정규화). 전체·성공 같은 기본 칩은 해제되지 않는다.
   */
  public static String toggleClassFilter(String current, String tapped) {
    String f = normalizeFilter(tapped);
    if (!isClassFilter(f)) return f;
    return f.equals(normalizeFilter(current)) ? FILTER_ALL : f;
  }

  /** v0.1.42: 필터 칩 키 수(전체·성공·HTTP 403·HTTP 5xx·시간 초과·체크섬 불일치·체크섬 파일 손상·저장 공간 부족·TLS·그 밖의 실패 = 10). */
  public static int filterCount() {
    return FILTER_KEYS.length;
  }

  /** v0.1.38: index번째 필터 키, 범위 밖이면 "". */
  public static String filterKeyAt(int index) {
    return index < 0 || index >= FILTER_KEYS.length ? "" : FILTER_KEYS[index];
  }

  /** v0.1.38: 저장된 값이 지금 쓰는 필터 키인지(옛 "failure"·손상 값은 거짓 — pref 정리에 쓴다). */
  public static boolean isValidFilterKey(String raw) {
    if (raw == null) return false;
    String v = raw.trim();
    for (String k : FILTER_KEYS) {
      if (k.equals(v)) return true;
    }
    return false;
  }

  /** 알 수 없는 필터 값(null · 옛 "failure" 포함)은 전체로 본다. */
  public static String normalizeFilter(String filter) {
    if (filter == null) return FILTER_ALL;
    String v = filter.trim();
    if (v.isEmpty() || v.length() > MAX_FILTER_CHARS) return FILTER_ALL;
    for (String k : FILTER_KEYS) {
      if (k.equals(v)) return k;
    }
    return FILTER_ALL;
  }

  /**
   * v0.1.41(PayCal v0.6.8 · PadGuard v0.3.14 파리티): {@code raw}가 다운로드 기록 필터 키(전체·성공·실패
   * 분류 7키)에 정확히 해당하고 길이 상한 안이면 참. 앞뒤 공백·대문자·미지 값·긴 값은 거짓.
   */
  public static boolean isValidFilter(String raw) {
    if (raw == null || raw.isEmpty() || raw.length() > MAX_FILTER_CHARS) return false;
    for (String k : FILTER_KEYS) {
      if (k.equals(raw)) return true;
    }
    return false;
  }

  /** v0.1.41: prefs에서 읽은 다운로드 필터 값 — 유효한 키는 그대로, 손상·미지·길이 초과는 빈 문자열(호출자가 지운다). */
  public static String sanitizeStoredFilter(String raw) {
    return isValidFilter(raw) ? raw : "";
  }

  /**
   * v0.1.41(PayCal v0.6.8 · PadGuard v0.3.14 파리티): 시작 시 1회 정리용 결정 함수 — 정확한 유효 키는
   * 그대로, 앞뒤 공백이 붙은 유효 키({@code " http5xx "})는 한 번만 정확한 키로 이전, 문자열이 아니거나
   * 미지·길이 초과는 빈 문자열을 돌려줘 지운다.
   */
  public static String migrateStoredFilter(Object raw) {
    if (!(raw instanceof String)) return "";
    String text = (String) raw;
    if (isValidFilter(text)) return text;
    String trimmed = text.trim();
    return isValidFilter(trimmed) ? trimmed : "";
  }

  /** 필터 칩 이름 — 전체 · 성공 · HTTP 403 · HTTP 5xx · 시간 초과 · 체크섬 불일치 · 체크섬 파일 손상 · 저장 공간 부족 · TLS · 그 밖의 실패. */
  public static String filterLabel(String filter) {
    String f = normalizeFilter(filter);
    if (FILTER_SUCCESS.equals(f)) return "성공";
    if (FILTER_HTTP_403.equals(f)) return "HTTP 403";
    if (FILTER_HTTP_5XX.equals(f)) return "HTTP 5xx";
    if (FILTER_TIMEOUT.equals(f)) return "시간 초과";
    if (FILTER_CHECKSUM.equals(f)) return "체크섬 불일치";
    if (FILTER_SHA_ASSET.equals(f)) return "체크섬 파일 손상";
    if (FILTER_SPACE.equals(f)) return "저장 공간 부족";
    if (FILTER_TLS.equals(f)) return "TLS";
    if (FILTER_OTHER.equals(f)) return "그 밖의 실패";
    return "전체";
  }

  /**
   * v0.1.38: 필터에 맞는 기록만 원래 순서(최신 순)대로 돌려준다 — null 항목·알 수 없는 결과·
   * {@link #MAX_RECORDS}건 밖은 건너뛴다. 성공 칩은 ok만, 분류 칩은 {@link #failureClassOf}가 같은 실패만.
   */
  public static List<Record> filter(List<Record> source, String filter) {
    List<Record> out = new ArrayList<>();
    if (source == null) return Collections.unmodifiableList(out);
    String f = normalizeFilter(filter);
    int n = 0;
    for (Record r : source) {
      if (r == null) continue;
      String res = normalizeResult(r.result);
      if (res.isEmpty()) continue;
      if (n >= MAX_RECORDS) break;
      n++;
      if (FILTER_SUCCESS.equals(f)) {
        if (!RESULT_OK.equals(res)) continue;
      } else if (!FILTER_ALL.equals(f)) {
        if (!f.equals(failureClassOf(r))) continue;
      }
      out.add(r);
    }
    return Collections.unmodifiableList(out);
  }

  /** v0.1.38: 필터에 맞는 기록 수(칩 배지). */
  public static int count(List<Record> source, String filter) {
    return filter(source, filter).size();
  }

  /** v0.1.38: 필터에 맞는 기록 수의 다른 이름(PadCTS v1.3.19·PadFont v1.3.17 패리티). */
  public static int countFilter(List<Record> source, String filter) {
    return filter(source, filter).size();
  }

  /** 필터 칩 글자에 건수를 붙인다 — {@code 전체 10} · {@code 성공 1} · {@code HTTP 403 2}. */
  public static String chipLabel(String filter, List<Record> history) {
    String f = normalizeFilter(filter);
    return filterLabel(f) + " " + countFilter(history, f);
  }

  /**
   * v0.1.38 (PadGuard v0.3.11 · PadCTS v1.3.20 파리티): 카드에 그릴 칩 — 전체·성공은 항상, 실패 분류는
   * 1건 이상 있는 것만(0건 분류 배지로 카드를 채우지 않는다). 지금 선택된 칩은 1건 이상 있는
   * 기록이 있을 때만 남긴다.
   * v0.1.39 감사: 기록이 비었거나 유효한 기록이 없으면 복원된 분류 필터가 있어도 분류 칩을 넣지
   * 않는다 — 0건 목록에서 고아 칩으로 보이던 것을 막는다(전체·성공 두 칩만).
   */
  public static List<String> visibleFilters(List<Record> records, String selected) {
    List<String> out = new ArrayList<>();
    String current = normalizeFilter(selected);
    out.add(FILTER_ALL);
    out.add(FILTER_SUCCESS);
    boolean any = validCount(records) > 0;
    for (int i = 2; i < FILTER_KEYS.length; i++) {
      String k = FILTER_KEYS[i];
      if (countFilter(records, k) > 0 || (any && k.equals(current))) out.add(k);
    }
    return out;
  }

  /**
   * v0.1.39(PayCal v0.6.6 · PadCTS v1.3.21 파리티): [진단 공유]·[기록 요약]에 쓰는 받기 실패 분류별
   * 건수 한 줄 — {@code HTTP 403 1 · HTTP 5xx 1 · 시간 초과 0 · 체크섬 불일치 0 · 체크섬 파일 손상 0 · 저장 공간 부족 0 · 그 밖의 실패 0}.
   * 유효한 기록이 없으면 ""(잘못된 결과 코드만 있는 목록도 ""), 실패가 하나도 없으면 {@code 실패 없음}.
   */
  public static String categoryCountsLine(List<Record> records) {
    if (filter(records, FILTER_ALL).isEmpty()) return "";
    int failures = 0;
    for (int i = 2; i < FILTER_KEYS.length; i++) {
      failures += countFilter(records, FILTER_KEYS[i]);
    }
    if (failures == 0) return "실패 없음";
    StringBuilder sb = new StringBuilder();
    for (int i = 2; i < FILTER_KEYS.length; i++) {
      if (sb.length() > 0) sb.append(" \u00b7 ");
      sb.append(filterLabel(FILTER_KEYS[i])).append(' ').append(countFilter(records, FILTER_KEYS[i]));
    }
    return sb.toString();
  }

  /**
   * v0.1.40(PayCal v0.6.7 · PadCTS v1.3.22 파리티): [기록 요약]용 짧은 다운로드 실패 분류 줄 — 1건
   * 이상인 분류만 칩 순서대로 {@code HTTP 5xx 1 · 체크섬 파일 손상 1}처럼 적는다(360dp · 1.15×
   * 예산). 실패가 없으면 "". 0건까지 적는 {@link #categoryCountsLine}는 진단 공유용으로 남긴다.
   */
  public static String summaryCategoryLine(List<Record> records) {
    if (failureCount(records) == 0) return "";
    StringBuilder sb = new StringBuilder();
    for (int i = 2; i < FILTER_KEYS.length; i++) {
      int n = countFilter(records, FILTER_KEYS[i]);
      if (n <= 0) continue;
      if (sb.length() > 0) sb.append(" \u00b7 ");
      sb.append(filterLabel(FILTER_KEYS[i])).append(' ').append(n);
    }
    return sb.toString();
  }

  /** v0.1.40: 최근 {@link #MAX_RECORDS}건 창 안의 실패한 받기 기록 수(성공·취소·모르는 결과는 세지 않는다). */
  public static int failureCount(List<Record> records) {
    if (records == null) return 0;
    int seen = 0;
    int fail = 0;
    for (Record r : records) {
      if (r == null) continue;
      if (normalizeResult(r.result).isEmpty()) continue;
      if (seen >= MAX_RECORDS) break;
      seen++;
      if (isFailure(r)) fail++;
    }
    return fail;
  }

  /**
   * v0.1.40(PadCTS v1.3.22 · PayCal v0.6.7 파리티): 다운로드 기록 블록이 접히는지 — 표시 목록에
   * 유효 기록이 {@link #MIN_COLLAPSE_RECORDS}(6)건 이상이면 최신 5건만 보이고 [자세히 보기]로 펼친다.
   */
  public static boolean collapsible(List<Record> shown) {
    return validCount(shown) >= MIN_COLLAPSE_RECORDS;
  }

  /**
   * v0.1.40: 화면에 그릴 받기 기록 — 접힘이면 최신 {@link #COLLAPSED_VISIBLE_RECORDS}(5)건만,
   * 펼치면 최대 {@link #MAX_RECORDS}(10)건을 최신 순으로 돌려준다. null·모르는 결과는 건너뛴다.
   */
  public static List<Record> visibleRecords(List<Record> shown, boolean expanded) {
    List<Record> out = new ArrayList<>();
    if (shown == null) return Collections.unmodifiableList(out);
    int limit = expanded ? MAX_RECORDS : COLLAPSED_VISIBLE_RECORDS;
    for (Record r : shown) {
      if (r == null) continue;
      if (normalizeResult(r.result).isEmpty()) continue;
      out.add(r);
      if (out.size() >= limit) break;
    }
    return Collections.unmodifiableList(out);
  }

  /** v0.1.40: 받기 기록 접이식 토글 이름 — 펼쳤으면 "접기", 접혀 있으면 "자세히 보기". */
  public static String toggleLabel(boolean expanded) {
    return expanded ? "접기" : "자세히 보기";
  }

  /** v0.1.40: 받기 기록 토글의 TalkBack 설명 — {@code 다운로드 기록 10건 자세히 보기}(최신 10건 창 기준). */
  public static String toggleA11y(List<Record> shown, boolean expanded) {
    return "다운로드 기록 " + validCount(shown) + "건 " + toggleLabel(expanded);
  }

  /**
   * v0.1.40(PayCal v0.6.7 · PadCTS v1.3.22 파리티): 받기 기록을 비운 직후 1회 [되돌리기] 확인 창 제목.
   */
  public static String clearUndoTitle() {
    return "다운로드 기록을 지웠습니다";
  }

  /** v0.1.40: 지운 다운로드 기록 수와 한 번만 되돌릴 수 있다는 안내(0 이하면 ""). */
  public static String clearUndoBody(int count) {
    if (count <= 0) return "";
    return "다운로드 기록 " + count + "건을 지웠어요. 지금 [되돌리기]를 누르면 지운 기록이 그대로 돌아옵니다(한 번만 되돌릴 수 있어요).";
  }

  /** v0.1.40: [되돌리기] 성공 토스트 — {@code 3건을 되돌렸습니다}. */
  public static String undoDoneToast(int count) {
    return count > 0 ? count + "건을 되돌렸습니다" : undoNoneToast();
  }

  /** v0.1.40: 되돌릴 보관분이 없을 때(이미 되돌렸거나 그사이 새 기록이 들어온 경우) 토스트. */
  public static String undoNoneToast() {
    return "되돌릴 기록이 없어요.";
  }

  /**
   * v0.1.38 (PadFont v1.3.17 · PadCTS v1.3.20 파리티): 실제로 보여 줄 필터 — 저장된 실패 분류 필터의
   * 기록이 최근 {@link #MAX_RECORDS}건 창에서 모두 밀려나면 전체로 돌아가 새 기록을 숨기지 않는다.
   * 항상 보이는 전체·성공 칩은 사용자의 선택을 유지하고(성공 0건은 빈 안내를 정직하게 보여 준다),
   * 기록이 하나도 없으면 견줄 기록이 없으므로 복원된 필터를 그대로 둔다.
   */
  public static String effectiveFilter(String saved, List<Record> records) {
    String f = normalizeFilter(saved);
    if (FILTER_ALL.equals(f) || FILTER_SUCCESS.equals(f)) return f;
    if (validCount(records) == 0) return f;
    if (countFilter(records, f) > 0) return f;
    return FILTER_ALL;
  }

  /**
   * v0.1.41(PayCal v0.6.8 · PadGuard v0.3.14 파리티): [기록 요약] 바로가기·분류 칩에 쓸 실패 분류 —
   * 최근 {@link #MAX_RECORDS}건 창에서 1건 이상 있는 분류만 칩 순서대로 돌려준다. 실패가 없으면 빈 목록.
   */
  public static List<String> visibleCategoryFilters(List<Record> records) {
    List<String> out = new ArrayList<>();
    if (failureCount(records) == 0) return out;
    for (int i = 2; i < FILTER_KEYS.length; i++) {
      if (countFilter(records, FILTER_KEYS[i]) > 0) out.add(FILTER_KEYS[i]);
    }
    return out;
  }

  /**
   * v0.1.41: [기록 요약] 분류 건수 바로가기 버튼 이름 — {@code 다운로드 · HTTP 5xx 1}. 받기 이력 칩과
   * 같은 분류 이름·건수 배지를 쓴다. 전체·성공·모르는 키는 빈 문자열.
   */
  public static String filterShortcutLabel(String filter, List<Record> records) {
    String f = normalizeFilter(filter);
    if (FILTER_ALL.equals(f) || FILTER_SUCCESS.equals(f)) return "";
    // v0.1.41 감사: 0건 분류에는 바로가기 버튼을 만들지 않는다 — 유령 "HTTP 5xx 0" 버튼 방지.
    if (countFilter(records, f) <= 0) return "";
    return "다운로드 · " + chipLabel(f, records);
  }

  /**
   * v0.1.41(PayCal v0.6.8 · PadGuard v0.3.14 파리티): [기록 요약] 다이얼로그의 {@code 필터 선택: …}
   * 상태 줄 — {@code 필터 선택: 전체 3} · {@code 필터 선택: HTTP 5xx 1}을 실제 적용 필터(effectiveFilter)
   * 위에서 만든다. 유효한 기록이 없으면 빈 문자열.
   */
  public static String filterStateLine(String filter, List<Record> records) {
    if (validCount(records) == 0) return "";
    return "필터 선택: " + chipLabel(effectiveFilter(filter, records), records);
  }

  /**
   * v0.1.41(PayCal v0.6.8 · PadGuard v0.3.14 파리티): 화면 재생성 뒤 [되돌리기] 확인 창을 다시 띄워도
   * 되는지 — 보관분이 남아 있고(count > 0), 그사이 새 받기 기록이 저장되지 않았을 때만 참
   * (undoClearDownloadHistory가 덮어쓰지 않는 조건과 같다).
   */
  public static boolean canUndo(String stashRaw, int count, String storedRaw) {
    if (stashRaw == null || stashRaw.isEmpty() || count <= 0) return false;
    return storedRaw == null || parse(storedRaw).isEmpty();
  }

  /** v0.1.38: 필터에 맞는 기록이 없을 때의 한 줄(전체는 빈 문자열). */
  public static String emptyFilterText(String filter) {
    String f = normalizeFilter(filter);
    if (FILTER_ALL.equals(f)) return "";
    return "\u2022 " + filterLabel(f) + " 기록이 없습니다.";
  }

  /**
   * v0.1.38: 받기 이력 제목 — 전체면 {@code 받기 이력 (최근 10건)}, 분류 필터면
   * {@code 받기 이력 · HTTP 403 1건 / 전체 10건}.
   */
  public static String filteredTitle(String filter, List<Record> records) {
    String f = normalizeFilter(filter);
    if (FILTER_ALL.equals(f)) return "받기 이력 (최근 " + validCount(records) + "건)";
    return "받기 이력 · " + filterLabel(f) + " " + countFilter(records, f) + "건 / 전체 "
        + validCount(records) + "건";
  }

  /**
   * v0.1.38 (PadGuard v0.3.11 · PadCTS v1.3.20 패리티): 최근 {@link #MAX_RECORDS}건 창의 성공률 추세 —
   * 최신 1건의 성공 여부와 그 이전 기록들의 성공률을 비교한다. 예:
   * {@code 성공률 추세 · 이전 2건 50% → 최신 1건 100% (상승)}. 성공은 {@code ok} 결과만 세고 취소·실패는
   * 성공 아님으로 센다. 유효 기록이 2건 미만이면 "".
   */
  public static String trendLine(List<Record> records) {
    List<Record> valid = new ArrayList<>();
    if (records != null) {
      for (Record r : records) {
        if (r == null) continue;
        if (normalizeResult(r.result).isEmpty()) continue;
        valid.add(r);
        if (valid.size() >= MAX_RECORDS) break;
      }
    }
    if (valid.size() < 2) return "";
    int newestPct = RESULT_OK.equals(normalizeResult(valid.get(0).result)) ? 100 : 0;
    int olderOk = 0;
    for (int i = 1; i < valid.size(); i++) {
      if (RESULT_OK.equals(normalizeResult(valid.get(i).result))) olderOk++;
    }
    int olderTotal = valid.size() - 1;
    int olderPct = (int) Math.round(olderOk * 100.0 / olderTotal);
    if (olderPct < 0) olderPct = 0;
    if (olderPct > 100) olderPct = 100;
    String dir = newestPct > olderPct ? "상승" : (newestPct < olderPct ? "하락" : "유지");
    return "성공률 추세 · 이전 " + olderTotal + "건 " + olderPct + "% → 최신 1건 " + newestPct + "% (" + dir + ")";
  }

  /**
   * v0.1.38 (PadGuard v0.3.11 · PadCTS v1.3.19 파리티): 가장 최근의 실패한 받기 기록 — 최신 순서에서
   * 첫 실패(성공·취소가 아닌 기록)를 돌려주고, 실패가 없으면 null.
   */
  public static Record newestFailure(List<Record> records) {
    if (records == null) return null;
    int n = 0;
    for (Record r : records) {
      if (r == null) continue;
      if (normalizeResult(r.result).isEmpty()) continue;
      if (n >= MAX_RECORDS) break;
      n++;
      if (isFailure(r)) return r;
    }
    return null;
  }

  /**
   * v0.1.38 (PadGuard v0.3.11 · PadCTS v1.3.19 파리티): {@code rec}이 최근 창의 가장 최근 실패인지 —
   * 최신 실패 기록에만 [다시 받기] 바로가기를 붙인다. 결과·시각·소요 ms·파일·사유·SHA 앞부분까지 모두
   * 같아야 같은 기록으로 본다(같은 ms의 다른 체크섬 실패를 섞지 않는다).
   */
  public static boolean isNewestFailure(Record rec, List<Record> records) {
    if (rec == null) return false;
    Record newest = newestFailure(records);
    return newest != null
        && newest.result.equals(rec.result)
        && newest.atMs == rec.atMs
        && newest.elapsedMs == rec.elapsedMs
        && newest.file.equals(rec.file)
        && newest.detail.equals(rec.detail)
        && newest.shaExpected.equals(rec.shaExpected)
        && newest.shaActual.equals(rec.shaActual);
  }

  /**
   * 최근 기록(최신 순, 최대 {@link #MAX_RECORDS}건)의 성공률 한 줄 — {@code 최근 3건 중 성공 2건
   * (67%)}. 기록이 없으면 빈 문자열.
   */
  public static String summaryLine(List<Record> history) {
    if (history == null) return "";
    int total = 0;
    int ok = 0;
    for (Record r : history) {
      if (r == null) continue;
      if (total >= MAX_RECORDS) break;
      total++;
      if (r.ok()) ok++;
    }
    if (total == 0) return "";
    int pct = (int) Math.round(ok * 100.0 / total);
    if (pct < 0) pct = 0;
    if (pct > 100) pct = 100;
    return "최근 " + total + "건 중 성공 " + ok + "건 (" + pct + "%)";
  }

  /**
   * v0.1.35 (PadCTS v1.3.16 · SmoothOS v0.5.5 패리티): 최근 기록(최대 {@link #MAX_RECORDS}건)의
   * 성공률과 평균 소요 ms 한 줄 — {@code 최근 3건 중 성공 1건 (33%) · 평균 447 ms}. 평균은
   * 소요 ms가 있는 기록만으로 내고, 하나도 없으면 성공률 문장만 보여 준다. 기록이 없으면 "".
   */
  public static String statsLine(List<Record> history) {
    if (history == null) return "";
    int total = 0;
    int ok = 0;
    int timed = 0;
    long sum = 0L;
    for (Record r : history) {
      if (r == null) continue;
      if (total >= MAX_RECORDS) break;
      total++;
      if (r.ok()) ok++;
      long e = cleanElapsed(r.elapsedMs);
      if (e > 0L) {
        sum += e;
        timed++;
      }
    }
    if (total == 0) return "";
    int pct = (int) Math.round(ok * 100.0 / total);
    if (pct < 0) pct = 0;
    if (pct > 100) pct = 100;
    String rate = "최근 " + total + "건 중 성공 " + ok + "건 (" + pct + "%)";
    if (timed == 0) return rate;
    long avg = Math.round((double) sum / timed);
    if (avg < 0L) avg = 0L;
    return rate + " · 평균 " + String.format(Locale.ROOT, "%,d", avg) + " ms";
  }

  // ---------------------------------------------------------------- v0.1.34 실패 상세 · [다시 받기]

  /** v0.1.34: 실패한 받기 기록(space · sha · failed)인지 — 성공·취소 기록은 상세 창을 열지 않는다. */
  public static boolean isFailure(Record rec) {
    if (rec == null) return false;
    return RESULT_SPACE.equals(rec.result) || RESULT_SHA.equals(rec.result) || RESULT_FAILED.equals(rec.result);
  }

  /**
   * v0.1.34: 실패한 받기 기록의 한 줄 다음 행동. 저장 공간 부족·SHA 실패는 전용 문장을 쓰고,
   * 오프라인·HTTP·시간 초과·보안 연결·리다이렉트 차단은 실패 분류({@link #reason(Record)})에
   * 맞춰 안내한다. 성공·취소·null 기록은 빈 문자열.
   */
  public static String nextAction(Record rec) {
    if (!isFailure(rec)) return "";
    if (RESULT_SPACE.equals(rec.result)) return ACTION_SPACE;
    if (isShaAssetDamaged(rec)) return ACTION_SHA_ASSET;
    if (isDigestDisagree(rec)) return ACTION_DIGEST;
    if (RESULT_SHA.equals(rec.result)) return ACTION_SHA;
    // v0.1.40 감사: 200자 상세 기준 분류(detail-first) — 잘린 카드 오류 뒤의 HTTP 상태도 찾는다.
    String detail = cleanDetail(rec.detail);
    String why = UpdateHistory.failureReasonDetail(detail);
    if ("오프라인".equals(why)) return ACTION_OFFLINE;
    if (why.startsWith("HTTP 403")) return ACTION_FORBIDDEN;
    // v0.1.40(PayCal v0.6.7 · PadGuard v0.3.13 파리티): HTTP 5xx 와 403 아닌 4xx 를 나눠 전용 문장을
    // 안내하고, 차단은 릴리스 페이지로 보낸다.
    if (why.startsWith("HTTP ")) {
      int code = UpdateHistory.httpStatusDetail(detail);
      return code >= 500 && code <= 599 ? ACTION_HTTP_5XX : ACTION_HTTP_4XX;
    }
    if (UpdateHistory.timeoutBudgetLabel().equals(why)) return ACTION_TIMEOUT;
    if ("보안 연결 실패".equals(why)) return ACTION_TLS;
    if ("리다이렉트 차단".equals(why)) return ACTION_BLOCKED;
    if ("응답 형식 오류".equals(why)) return ACTION_BAD_RESPONSE;
    return ACTION_GENERIC;
  }

  /**
   * v0.1.34: 실패 상세 다이얼로그에 {@code [다시 받기]} 바로가기를 붙여도 되는지 — SHA 실패, 또는
   * 같은 릴리스를 다시 받으면 성공할 수 있는 실패(오프라인 · 시간 초과 · HTTP 5xx/408/429 · 기타).
   * 저장 공간 부족은 공간을 비우기 전에는, HTTP 403·그 밖의 4xx·리다이렉트 차단·응답 형식 오류는
   * 곧바로 다시 받아도 나아지지 않으므로 거짓이다. 성공·취소 기록도 거짓.
   */
  public static boolean retryable(Record rec) {
    if (!isFailure(rec)) return false;
    if (RESULT_SHA.equals(rec.result)) return true;
    if (RESULT_SPACE.equals(rec.result)) return false;
    String detail = cleanDetail(rec.detail);
    String why = UpdateHistory.failureReasonDetail(detail);
    if (why.startsWith("HTTP 403")) return false;
    if ("리다이렉트 차단".equals(why) || "응답 형식 오류".equals(why)) return false;
    if (why.startsWith("HTTP ")) {
      int code = UpdateHistory.httpStatusDetail(detail);
      return code >= 500 || code == 408 || code == 429;
    }
    return true;
  }

  /**
   * v0.1.34: 실패한 받기 기록의 상세 다이얼로그 제목 — 분류된 사유만 붙인다({@link #reason(Record)}
   * 대신 분류된 라벨만 쓴다 — 분류되지 않는 200자 원문이 제목을 여러 줄로늘리지 않게).
   * {@code 받기 실패 상세 · HTTP 503} / {@code 받기 실패 상세 · 저장 공간 부족} / 분류가 없으면
   * {@code 받기 실패 상세}. null·성공·취소 기록도 기본 제목.
   */
  public static String detailTitle(Record rec) {
    // v0.1.36 (PadCTS v1.3.17 파리티): 대기 APK 가 남아 있으면 여는 성공 기록의 상세 제목.
    if (rec != null && rec.ok()) return DETAIL_TITLE_OK;
    if (!isFailure(rec)) return DETAIL_TITLE_PLAIN;
    String why;
    if (RESULT_SPACE.equals(rec.result)) why = "저장 공간 부족";
    else if (isShaAssetDamaged(rec)) why = "체크섬 파일 손상";
    else if (isDigestDisagree(rec)) why = "API 다이제스트 불일치";
    else if (isChecksumMismatch(rec)) why = "체크섬 불일치";
    else if (RESULT_SHA.equals(rec.result)) why = "SHA-256 검증 실패";
    else why = UpdateHistory.failureReasonDetail(rec.detail);
    // v0.1.40(PayCal v0.6.7 · PadGuard v0.3.13 파리티): HTTP 5xx 실패 제목은 상태 코드 하나가 아니라
    // 분류 이름 HTTP 5xx를 쓴다(4xx·저장 공간 부족·체크섬 파일 손상 등은 기존 그대로).
    if (FILTER_HTTP_5XX.equals(failureClassOf(rec))) why = filterLabel(FILTER_HTTP_5XX);
    return why.isEmpty() ? DETAIL_TITLE_PLAIN : DETAIL_TITLE_PLAIN + " · " + why;
  }

  /**
   * v0.1.34: 실패한 받기 기록의 상세 다이얼로그 본문 — 시각(과 소요 ms), 결과와 분류, 토큰을
   * 가린 전체 사유(기록의 {@link #MAX_DETAIL_CHARS} = 200자)와 다음 행동. 성공·취소·null 기록은
   * 빈 문자열(다이얼로그를 열지 않는다).
   */
  public static String detailMessage(Record rec, String timeText) {
    if (!isFailure(rec)) return "";
    String t = timeText == null ? "" : timeText.trim();
    StringBuilder sb = new StringBuilder();
    sb.append("시각 · ").append(t.isEmpty() ? "알 수 없음" : t);
    String elapsed = elapsedText(rec.elapsedMs);
    if (!elapsed.isEmpty()) sb.append(" · ").append(elapsed);
    // v0.1.40(PayCal v0.6.7 · PadGuard v0.3.13 파리티): 결과 줄에 분류 이름을 병기한다 —
    // 결과 · 실패 · HTTP 5xx · 결과 · 실패 · 저장 공간 부족 (사유는 아래 오류 사유 블록에 그대로 남는다).
    sb.append('\n').append("결과 · 실패");
    String clsLabel = failureClassOf(rec);
    if (!clsLabel.isEmpty()) sb.append(" · ").append(filterLabel(clsLabel));
    sb.append("\n\n").append("오류 사유").append('\n').append(reasonBody(rec));
    // v0.1.36: 해시 실패마다 다른 요약 줄 — API 다이제스트 불일치는 두 공개 값, 받은 파일 해시 불일치는
    // 기대/실제, .sha256 자산 손상은 원인. 전체 해시나 비hex 문자열은 절대 들어가지 않는다.
    String shaShown =
        isDigestDisagree(rec)
            ? shaApiSummaryLine(rec.shaExpected, rec.shaActual)
            : shaSummaryLine(rec.shaExpected, rec.shaActual);
    if (!shaShown.isEmpty()) sb.append("\n\n").append(shaShown);
    String assetLine = isShaAssetDamaged(rec) ? shaAssetSummaryLine(rec.detail) : "";
    if (!assetLine.isEmpty()) sb.append("\n\n").append(assetLine);
    String next = nextAction(rec);
    if (!next.isEmpty()) sb.append("\n\n").append("다음 행동").append('\n').append(next);
    return sb.toString();
  }

  /** v0.1.36: 상세 창의 오류 사유 본문 — 기술 토큰은 화면 라벨로 바꾸고 나머지는 마스킹된 원문 그대로. */
  private static String reasonBody(Record rec) {
    if (rec == null) return "";
    if (isDigestDisagree(rec)) return "API 다이제스트 불일치";
    if (isShaAssetDamaged(rec)) return "게시된 체크섬 파일(.sha256)의 형식이 올바르지 않습니다";
    if (isChecksumMismatch(rec)) return "체크섬 불일치";
    return rec.detail.isEmpty() ? "기록된 사유가 없습니다" : rec.detail;
  }

  /** v0.1.36: 성공한 받기 기록의 상세 본문(시각 · 소요 ms, 결과, 파일, 안내). */
  private static String successDetailMessage(Record rec, String timeText) {
    String t = timeText == null ? "" : timeText.trim();
    StringBuilder sb = new StringBuilder();
    sb.append("시각 · ").append(t.isEmpty() ? "알 수 없음" : t);
    String elapsed = elapsedText(rec.elapsedMs);
    if (!elapsed.isEmpty()) sb.append(" · ").append(elapsed);
    sb.append('\n').append("결과 · 성공");
    if (!rec.file.isEmpty()) sb.append('\n').append("파일 · ").append(rec.file);
    sb.append("\n\n").append("SHA-256 검증까지 끝난 업데이트 파일이에요.");
    return sb.toString();
  }

  /**
   * v0.1.36 (PayCal v0.6.1 · PadCTS v1.3.17 파리티): 대기 APK 요약을 덧붙이는 상세 본문 — 실패 기록은
   * 기존 실패 상세 뒤에, 대기 APK 가 남아 있는 성공 기록은 {@link #successDetailMessage} 뒤에
   * {@link #pendingSummary} 블록을 붙인다. 대기 파일 정보가 없으면 2인자 실패 상세와 같다(성공은 "").
   */
  public static String detailMessage(
      Record rec, String timeText, String pendingName, long pendingSizeBytes, String pendingSha256) {
    if (rec == null) return "";
    String base = detailMessage(rec, timeText);
    if (base.isEmpty()) {
      if (!rec.ok()) return "";
      base = successDetailMessage(rec, timeText);
    }
    String pending = pendingSummary(pendingName, pendingSizeBytes, pendingSha256);
    if (pending.isEmpty()) return base;
    return base + "\n\n" + pending;
  }

  /** v0.1.36 (PayCal v0.6.1 · PadCTS v1.3.17 파리티): 상세 창을 열 수 있는 기록인지 — 실패 기록, 또는
   * 검증된 대기 APK 가 아직 남아 있는 성공 기록. */
  public static boolean detailOpenable(Record rec, boolean hasPendingApk) {
    if (rec == null) return false;
    if (isFailure(rec)) return true;
    return hasPendingApk && rec.ok();
  }

  /** v0.1.36 (PayCal v0.6.1 · PadCTS v1.3.17 파리티): 탭으로 열 수 있는 받기 줄의 TalkBack 설명 —
   * 실패 줄은 탭 상세 안내, 대기 APK 가 있는 성공 줄은 받아 둔 파일 상세 안내를 붙이고 둘 다 길게
   * 눌러 복사 안내를 더한다. 열 수 없는 줄(성공·취소)은 줄 그대로이며, 시각이 비면 "". */
  public static String rowA11y(Record rec, String timeText, boolean hasPendingApk) {
    String line = line(rec, timeText);
    if (line.isEmpty()) return "";
    if (!detailOpenable(rec, hasPendingApk)) return line;
    String base =
        isFailure(rec)
            ? line + ". 탭하여 받기 실패 사유와 다음 행동을 자세히 봅니다"
            : line + ". 탭하여 받아 둔 업데이트 파일을 자세히 봅니다";
    return base + ". 길게 눌러 상세를 복사합니다";
  }

  /**
   * v0.1.34: 실패한 받기 줄의 TalkBack 설명 — 보이는 줄 그대로에 "탭하여 받기 실패 사유와 다음 행동을
   * 자세히 봅니다"를 붙인다. 성공·취소 줄은 줄 그대로.
   */
  public static String detailA11y(Record rec, String timeText) {
    String line = line(rec, timeText);
    if (line.isEmpty() || !isFailure(rec)) return line;
    return line + ". 탭하여 받기 실패 사유와 다음 행동을 자세히 봅니다";
  }

  /**
   * v0.1.35 (PadCTS v1.3.16 · PadRemote v0.1.33 패리티): 받기 카드의 실패 줄 TalkBack 설명 —
   * 탭 상세 안내에 길게 눌러 복사하는 안내를 덧붙인다. 성공·취소 줄은 줄 그대로.
   */
  public static String detailRowA11y(Record rec, String timeText) {
    String base = detailA11y(rec, timeText);
    if (!isFailure(rec) || base.isEmpty()) return base;
    return base + ". 길게 눌러 상세를 복사합니다";
  }

  // ---------------------------------------------------------------- v0.1.33 저장 · 읽기

  /** 저장된 문자열을 최신 순 목록으로 읽는다. 손상·타입 불일치·범위 밖 값은 조용히 버린다. */
  public static List<Record> parse(String raw) {
    List<Record> out = new ArrayList<>();
    if (raw == null) return out;
    String text = raw.trim();
    if (text.isEmpty() || text.length() > MAX_RAW_CHARS) return out;
    Object root = AppUpdater.parseJsonValue(text);
    if (!(root instanceof List)) return out;
    for (Object o : (List<?>) root) {
      if (out.size() >= MAX_RECORDS) break;
      if (!(o instanceof Map)) continue;
      Map<?, ?> m = (Map<?, ?>) o;
      Object resultVal = m.get("result");
      if (!(resultVal instanceof String)) continue;
      String result = normalizeResult((String) resultVal);
      if (result.isEmpty()) continue;
      Object atVal = m.get("at");
      long at = wholeTime(atVal);
      if (at <= 0L || at > MAX_TIME_MS) continue;
      Object fileVal = m.get("file");
      Object detailVal = m.get("detail");
      int attempts = 0;
      Object attemptsVal = m.get("attempts");
      if (attemptsVal instanceof Long) {
        long a = (Long) attemptsVal;
        if (a > 0L && a <= MAX_ATTEMPTS) attempts = (int) a;
      }
      // v0.1.36 (PadGuard v0.3.8 · PadCTS v1.3.17 파리티): JSON 정수 리터럴만 소요 ms로 읽는다.
      long elapsedMs = wholeElapsed(m.get("ms"));
      Object shaWantVal = m.get("shaWant");
      Object shaGotVal = m.get("shaGot");
      out.add(
          new Record(
              result,
              at,
              fileVal instanceof String ? (String) fileVal : "",
              detailVal instanceof String ? (String) detailVal : "",
              attempts,
              elapsedMs,
              shaWantVal instanceof String ? (String) shaWantVal : "",
              shaGotVal instanceof String ? (String) shaGotVal : ""));
    }
    return out;
  }

  /**
   * v0.1.36 (PadGuard v0.3.8 · PadCTS v1.3.17 파리티): 저장된 {@code ms}는 진짜 JSON 정수 리터럴
   * (Long/Integer/Short/Byte)이어야 한다 — 지수 표기({@code 1e3} · {@code 1e300}) · 소수({@code 1.9}) ·
   * 문자열 · 불리언 · NaN 은 모두 0(모름)으로 읽는다. 1..{@link #MAX_ELAPSED_MS} 밖도 0.
   */
  public static long wholeElapsed(Object v) {
    if (v instanceof Long || v instanceof Integer || v instanceof Short || v instanceof Byte) {
      return cleanElapsed(((Number) v).longValue());
    }
    return 0L;
  }

  /** v0.1.36: 저장된 {@code at}도 정수 리터럴만 인정한다. 범위 밖이거나 다른 타입이면 -1. */
  private static long wholeTime(Object v) {
    if (v instanceof Long || v instanceof Integer || v instanceof Short || v instanceof Byte) {
      long n = ((Number) v).longValue();
      return n <= 0L || n > MAX_TIME_MS ? -1L : n;
    }
    return -1L;
  }

  /**
   * 새 다운로드 결과를 맨 앞에 넣고 최신 {@link #MAX_RECORDS}건으로 직렬화한다. 결과 코드가
   * 없거나(null/모름) 시각이 범위 밖이면 새 기록은 버리고 이전 기록만 다시 쓴다.
   */
  public static String append(
      String raw, String result, long atMs, String file, String detail, int attempts, long elapsedMs) {
    return append(raw, result, atMs, file, detail, attempts, elapsedMs, "", "");
  }

  /**
   * v0.1.35: 기대/실제 SHA-256 앞부분까지 함께 저장하는 append — 실패 기록에만 hex 앞 16자가
   * {@code "shaWant"} · {@code "shaGot"}로 들어가고 비면 생략한다.
   */
  public static String append(
      String raw, String result, long atMs, String file, String detail, int attempts,
      long elapsedMs, String shaExpected, String shaActual) {
    List<Record> prev = parse(raw);
    List<Record> all = new ArrayList<>(MAX_RECORDS);
    String res = normalizeResult(result);
    if (!res.isEmpty() && atMs > 0L && atMs <= MAX_TIME_MS) {
      all.add(new Record(res, atMs, file, detail, attempts, elapsedMs, shaExpected, shaActual));
    }
    for (Record r : prev) {
      if (all.size() >= MAX_RECORDS) break;
      if (r != null) all.add(r);
    }
    if (all.isEmpty()) return "";
    StringBuilder b = new StringBuilder("[");
    for (int i = 0; i < all.size(); i++) {
      Record r = all.get(i);
      if (i > 0) b.append(',');
      b.append("{\"result\":").append(UpdateHistory.quote(r.result))
          .append(",\"at\":").append(r.atMs)
          .append(",\"file\":").append(UpdateHistory.quote(r.file));
      if (!r.detail.isEmpty()) {
        b.append(",\"detail\":").append(UpdateHistory.quote(r.detail));
      }
      if (r.attempts > 0) b.append(",\"attempts\":").append(r.attempts);
      if (r.elapsedMs > 0L) b.append(",\"ms\":").append(r.elapsedMs);
      if (!r.shaExpected.isEmpty()) {
        b.append(",\"shaWant\":").append(UpdateHistory.quote(r.shaExpected));
      }
      if (!r.shaActual.isEmpty()) {
        b.append(",\"shaGot\":").append(UpdateHistory.quote(r.shaActual));
      }
      b.append('}');
    }
    return b.append(']').toString();
  }

  /** 짧은 편의 append — 시도 횟수·경과 ms 없이(둘 다 모름). */
  public static String append(String raw, String result, long atMs, String file, String detail) {
    return append(raw, result, atMs, file, detail, 0, 0L);
  }
}
