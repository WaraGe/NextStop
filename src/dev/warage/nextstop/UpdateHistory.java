// SPDX-License-Identifier: GPL-3.0-only
// NextStop v0.1.32 — 업데이트 확인 결과 이력(성공/실패·시각·사유, 최신 5건)·토큰 마스킹·(16초 예산) 시간 초과 라벨·실패별 다음 행동 안내·전체/성공/실패 필터·건수 배지·최근 성공률·접이식 기록·실패 상세(최대 400자)·진단 공유 템플릿 — 순수 Java(Android 의존 없음).
package dev.warage.nextstop;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * v0.1.26 (교차 패치 PayCal v0.4.9 · SmoothOS v0.4.5 · PadGuard v0.2.10): 업데이트 카드에 보여 줄
 * <b>마지막 확인 결과 3줄</b>을 만드는 작은 이력 저장소다.
 *
 * <ul>
 *   <li>{@link #append(String, boolean, long, String)} — 이전 이력(JSON 배열 문자열) 맨 앞에 새 결과를
 *       넣고 최대 {@link #MAX_RECORDS}(3)건만 남긴다. 시각이 0 이하이거나 {@link BackupStamp#MAX_AT_MS}
 *       밖이면 새 기록을 넣지 않는다.</li>
 *   <li>{@link #parse(String)} — 손상·조작된 값(비배열·{@link #MAX_RAW_CHARS} 초과·형식 불일치·정수가 아닌
 *       시각·범위 밖 시각)은 조용히 버리고 읽을 수 있는 기록만 돌려준다.</li>
 *   <li>실패 사유는 {@link DiagnosticLog#clean(String)}로 ANSI/제어/FORMAT 문자를 걷어 내고 공백을 접은 뒤
 *       {@link #MAX_ERROR_CHARS}(120자, 서로게이트 안전) 안으로 자른다 — 예외 메시지는 원격·기기 글자라
 *       카드·TalkBack에 그대로 흘리지 않는다.</li>
 *   <li>{@link #failureReason(String)} — 실패 사유를 짧은 분류 라벨로 바꾼다(오프라인 · 시간 초과 ·
 *       HTTP 403 · 보안 연결 실패 · 응답 형식 오류). 분류할 수 없으면 빈 문자열.</li>
 *   <li>{@link #line(Record, String)} — 카드 한 줄 {@code 성공 · 12-29 17:40} 또는
 *       {@code 실패 · 12-29 17:40 — 오프라인}.</li>
 *   <li>v0.1.27: {@link #nextAction(String)} / {@link #nextAction(Record)} — 마지막 확인이 실패했을 때
 *       원인(오프라인 · HTTP 403 · 시간 초과)에 맞는 한 줄 다음 행동을 돌려준다(그 밖은 빈 문자열).</li>
 *   <li>v0.1.28: {@link #FILTER_ALL} · {@link #FILTER_SUCCESS} · {@link #FILTER_FAILURE} 와
 *       {@link #normalizeFilter} · {@link #filterLabel} · {@link #filter(List, String)} ·
 *       {@link #emptyFilterText} — 확인 기록 카드의 전체/성공/실패 필터 칩(기록이 0건이면 칩 자체를
 *       그리지 않고, 비우면 전체로 되돌린다).</li>
 *   <li>v0.1.29: {@link #count} · {@link #chipLabel(String, List)} — 필터 칩에 건수를 붙인다
 *       ({@code 전체 3} · {@code 성공 2} · {@code 실패 1}). {@link #summaryLine(List)} — 최근 3건의
 *       성공률을 한 줄로 요약한다({@code 최근 3건 중 성공 2건 (67%)}).</li>
 *   <li>v0.1.30 (PadCTS v1.3.10 패리티): {@link #MAX_ELAPSED_MS} · {@link #cleanElapsed(long)} ·
 *       {@link #elapsedText(long)} — 확인 소요 시간(ms)을 기록에 저장(JSON {@code "ms"}, 정상 범위
 *       1..60,000 ms만)하고 카드 줄({@code 성공 · 12-29 17:40 · 1,200 ms})과 진단 보고서에 표시한다.
 *       옛 기록(elapsed 0)과 손상된 {@code "ms"} 값은 시간을 생략한다.</li>
 *   <li>v0.1.31 (PadCTS v1.3.11 · SmoothOS v0.5.0 교차 패치): {@link #MAX_RECORDS}를 5건으로 늘리고
 *       (저장 문자열 상한 {@link #MAX_RAW_CHARS} = 8,192자) 5건이 모두 왕복한다.
 *       {@link #maskTokens(String)} — 실패 사유에 섞여 들어온 GitHub 토큰·Authorization/X-Api-Key
 *       헤더 값·Bearer 토큰·URL 자격 증명·비밀스러운 쿼리 파라미터 값을 {@code ***}로 가린다
 *       (멱등: 두 번 가려도 같은 문자열). {@link #sanitizeError(String)}가 정제 직후 마스킹하므로
 *       카드·진단·저장 기록 어디에도 자격 증명이 남지 않는다.
 *       {@link #timeoutBudgetLabel()} — 시간 초과 사유는 확인 전체 예산을 붙인
 *       {@code 시간 초과 (16초 예산)}으로 분류한다({@link UpdateCheck#TOTAL_MS}).</li>
 *   <li>v0.1.32 (PadCTS v1.3.11 · PayCal v0.5.7 · SmoothOS v0.5.2 교차 패치):
 *       {@link Record#detail} — 카드 120자 상한과 별개로 보관하는 토큰 가린 원문 사유(최대
 *       {@link #MAX_DETAIL_CHARS} = 400자, JSON {@code "detail"}, 카드 상한을 넘을 때만 저장).
 *       {@link #sanitizeDetail(String)} · {@link #collapsible(List)} · {@link #visibleRecords(List, boolean)}
 *       — 3건({@link #MIN_COLLAPSE_RECORDS}) 이상이면 최신 1건만 남기고 접는다({@link #toggleLabel(boolean)},
 *       {@link #toggleA11y(List, boolean)}). {@link #detailTitle(Record)} · {@link #detailMessage(Record, String)}
 *       · {@link #detailA11y(Record, String)} — 실패 줄 탭 시 보여 줄 확인 실패 상세 다이얼로그.
 *       {@link #diagShareSubject(String)} · {@link #diagShareBody(String, String, String, List)} ·
 *       {@link #filterStateLine(String, List)} · {@link #shareFallbackMessage(boolean)} — [진단 공유]
 *       {@code EXTRA_SUBJECT}({@code NextStop v<버전> 진단})와 머리말({@code 필터 선택: … · 요약: …}),
 *       공유 앱이 없을 때의 안내({@code 공유 앱이 없어 복사했습니다}).</li>
 *   <li>v0.1.29 (PadRemote v0.1.26 · PadFont v1.3.7 · SmoothOS v0.4.8 교차 패치): {@link #httpStatus(String)}은
 *       단어 경계의 {@code HTTP 400~599}만 읽고({@code myhttp 500} 거부), 실패 분류는 HTTP를
 *       오프라인·시간 초과보다 먼저 본다({@code HTTP 403 / timed out} → HTTP 403). 호스트 이름만
 *       남은 DNS 실패({@code api.github.com})는 GitHub 호스트가 실제로 있을 때만 오프라인으로
 *       본다(구분자만 있는 문자열은 오프라인이 아니다).</li>
 * </ul>
 */
public final class UpdateHistory {
  private UpdateHistory() {}

  /**
   * 카드에 남기는 최대 기록 수 — v0.1.39(PayCal v0.6.6 · PadCTS v1.3.21 파리티): 최근 5건에서
   * 10건으로 늘렸다(기존 5건 이하 저장 JSON은 그대로 읽힌다).
   */
  public static final int MAX_RECORDS = 10;
  /** 실패 사유 한 줄의 최대 글자 수(서로게이트 안전, 자르면 말줄임 …). */
  public static final int MAX_ERROR_CHARS = 120;
  /**
   * 저장된 이력 문자열의 최대 길이 — 이보다 길면 손상된 값으로 보고 읽지 않는다. v0.1.39: 10건
   * 최악치(따옴표 120/400자 · ms 포함)가 왕복하도록 16,384자(PayCal v0.6.6 · PadCTS v1.3.21 패리티).
   */
  public static final int MAX_RAW_CHARS = 16384;
  /** v0.1.30 (PadCTS v1.3.10 패리티): 확인 소요 시간으로 저장·표시할 수 있는 최대 ms(60초). */
  public static final long MAX_ELAPSED_MS = 60000L;
  /** v0.1.32: 실패 상세 다이얼로그에 보여 줄 토큰 가린 원문 사유의 최대 글자 수(400자, 서로게이트 안전). */
  public static final int MAX_DETAIL_CHARS = 400;
  /**
   * v0.1.41(PayCal v0.6.8 · PadGuard v0.3.14 파리티): 확인 기록 접이식이 접힌 상태에서 남기는
   * 최신 건수 — v0.1.32의 1건에서 5건으로 늘렸다(6건 이상일 때만 접고 [자세히 보기]로 10건까지 펼친다).
   */
  public static final int COLLAPSED_VISIBLE_RECORDS = 5;
  /** v0.1.41: 확인 기록을 접을 수 있는 최소 표시 건수(6건 이상 — 5건 이하는 그대로 전부 보인다). */
  public static final int MIN_COLLAPSE_RECORDS = COLLAPSED_VISIBLE_RECORDS + 1;
  /**
   * v0.1.41(PayCal v0.6.8 · PadGuard v0.3.14 파리티): 선택한 확인 기록 필터를 기억하는 ui prefs 키
   * (공유 "ui" 저장소). 앱을 다시 열어도 선택한 칩이 유지된다.
   */
  public static final String PREF_FILTER = "update_history_filter";
  /** v0.1.41: 저장된 확인 필터 값으로 인정하는 최대 글자 수(가장 긴 실제 키는 "http403" = 7). */
  public static final int MAX_FILTER_CHARS = 16;
  /**
   * v0.1.37 (PayCal v0.6.3 · PadCTS v1.3.18 · PadFont v1.3.16 파리티): 기록 영역을 한 줄로 압축하는
   * 허용 pref 키 — 공유 "ui" 저장소의 {@code open.update_records}. 확인·다운로드 기록이 둘 다
   * {@link #MIN_COMPRESS_RECORDS}(3)건 이상일 때만 압축한다.
   */
  public static final String RECORDS_PREF_KEY = "update_records";
  /** v0.1.37: 기록 영역 압축 최소 건수(확인·다운로드 둘 다 이 값 이상일 때). */
  public static final int MIN_COMPRESS_RECORDS = DownloadHistory.MIN_COMPRESS_RECORDS;
  /** v0.1.37 (PayCal v0.6.3 · PadCTS v1.3.18 파리티): 기록 요약 다이얼로그 제목. */
  public static final String SUMMARY_DIALOG_TITLE = "업데이트 기록 요약";
  /** v0.1.37: 기록 요약 공유 제목. */
  public static final String SUMMARY_SHARE_SUBJECT = "NextStop 업데이트 기록 요약";

  /** v0.1.27: 오프라인(호스트 해석·연결 실패)일 때의 한 줄 다음 행동. */
  public static final String ACTION_OFFLINE =
      "인터넷 연결을 확인한 뒤 [업데이트 확인]을 다시 누르세요.";
  /** v0.1.27: HTTP 403(요청 한도·접근 거부)일 때의 한 줄 다음 행동. */
  public static final String ACTION_FORBIDDEN =
      "GitHub 요청 한도일 수 있습니다. 15분 뒤 다시 확인하거나 [릴리스 페이지 열기]를 누르세요.";
  /** v0.1.27: 시간 초과일 때의 한 줄 다음 행동. */
  public static final String ACTION_TIMEOUT =
      "네트워크가 느립니다. 연결을 확인한 뒤 [업데이트 확인]을 다시 누르세요.";
  /**
   * v0.1.40(PayCal v0.6.7 · PadGuard v0.3.13 · SmoothOS v0.6.1 파리티): HTTP 5xx(500~599) 서버 오류로
   * 확인이 실패했을 때의 전용 다음 행동 — 잠시 뒤 다시 확인하도록 안내한다.
   */
  public static final String ACTION_HTTP_5XX =
      "서버가 잠시 응답하지 않았어요(HTTP 5xx). 잠시 뒤 [업데이트 확인]을 눌러 주세요.";
  /**
   * v0.1.42(PayCal v0.6.9 · PadFont v1.3.22 · PadGuard v0.3.15 파리티): 보안 연결(TLS) 실패로 확인이
   * 실패했을 때의 전용 다음 행동 — 기기 날짜·시간과 네트워크를 확인한 뒤 다시 확인하도록 안내한다.
   */
  public static final String ACTION_TLS =
      "보안 연결(TLS)을 확인하지 못했어요. 기기의 날짜·시간과 Wi-Fi·모바일 네트워크를 확인한 뒤 [업데이트 확인]을 눌러 주세요.";

  /** v0.1.28: 확인 기록 필터 칩 — 전체. 알 수 없는 값도 전체로 본다. */
  public static final String FILTER_ALL = "all";
  /** v0.1.28: 확인 기록 필터 칩 — 성공한 확인만. */
  public static final String FILTER_SUCCESS = "success";
  /**
   * v0.1.28: v0.1.38까지 쓰던 3번째 칩 값(실패 전체). v0.1.39부터 실패를 분류별 칩으로 나누므로
   * 이 값은 알 수 없는 값과 같이 전체로 본다(옛 상태·손상 값은 {@link #normalizeFilter}가 전체로 돌려준다).
   */
  public static final String FILTER_FAILURE = "failure";
  /** v0.1.39(PayCal v0.6.6 파리티): HTTP 403(요청 한도·접근 거부) 실패만. */
  public static final String FILTER_HTTP_403 = "http403";
  /** v0.1.39: HTTP 5xx(500~599) 서버 오류 실패만. */
  public static final String FILTER_HTTP_5XX = "http5xx";
  /** v0.1.39: 시간 초과(16초 예산) 실패만. */
  public static final String FILTER_TIMEOUT = "timeout";
  /** v0.1.39: 오프라인(호스트 해석·연결 실패) 실패만. */
  public static final String FILTER_OFFLINE = "offline";
  /**
   * v0.1.42(PayCal v0.6.9 · PadFont v1.3.22 · PadGuard v0.3.15 파리티): 보안 연결(TLS) 실패만 —
   * 그 밖의 실패와 분리한 전용 분류 칩·건수.
   */
  public static final String FILTER_TLS = "tls";
  /** v0.1.39: 이름 붙은 분류 밖의 모든 실패(응답 형식 오류·리다이렉트 차단·403 아닌 4xx·알 수 없는 오류). */
  public static final String FILTER_OTHER = "other";
  private static final String[] FILTER_KEYS = {
    FILTER_ALL, FILTER_SUCCESS, FILTER_HTTP_403, FILTER_HTTP_5XX, FILTER_TIMEOUT, FILTER_OFFLINE,
    FILTER_TLS, FILTER_OTHER
  };

  /** v0.1.29: 호스트 이름만 남은 DNS 실패(UnknownHostException)로 오프라인으로 볼 수 있는 GitHub 호스트. */
  private static final String[] GITHUB_HOSTS = {
    "api.github.com", "github.com", "objects.githubusercontent.com", "release-assets.githubusercontent.com"
  };

  /** 확인 결과 한 건. */
  public static final class Record {
    public final boolean ok;
    public final long atMs;
    public final String error;
    /** v0.1.30: 확인에 걸린 시간(ms). 0 = 기록 없음(옛 기록) 또는 손상된 값. */
    public final long elapsedMs;
    /**
     * v0.1.32: 실패 상세 다이얼로그용 토큰 가린 원문 사유(최대 {@link #MAX_DETAIL_CHARS}자).
     * 옛 기록(JSON에 {@code "detail"} 없음)과 직접 만든 기록에서는 {@link #error}(120자 상한)와 같다.
     * 성공 기록은 항상 빈 문자열.
     */
    public final String detail;

    Record(boolean ok, long atMs, String error) {
      this(ok, atMs, error, 0L, "");
    }

    /** v0.1.30: 확인 소요 시간(ms)을 함께 담은 기록. */
    Record(boolean ok, long atMs, String error, long elapsedMs) {
      this(ok, atMs, error, elapsedMs, "");
    }

    /** v0.1.32: 긴 실패 사유(detail)까지 담은 기록. detail이 비면 error로 대체한다. */
    Record(boolean ok, long atMs, String error, long elapsedMs, String detail) {
      this.ok = ok;
      this.atMs = atMs;
      this.error = error == null ? "" : error;
      this.elapsedMs = cleanElapsed(elapsedMs);
      String d = detail == null ? "" : detail;
      this.detail = ok ? "" : (d.isEmpty() ? this.error : d);
    }

    /** 실패했고 사유가 있을 때만 참. */
    public boolean hasError() {
      return !ok && !error.isEmpty();
    }
  }

  /** v0.1.30: 쓸 수 있는 소요 시간 — 1 이상 {@link #MAX_ELAPSED_MS} 이하일 때만 그 값, 아니면 0. */
  public static long cleanElapsed(long elapsedMs) {
    return elapsedMs > 0L && elapsedMs <= MAX_ELAPSED_MS ? elapsedMs : 0L;
  }

  /** v0.1.30: 카드·진단용 소요 시간 조각 {@code 1,200 ms} — 값이 없거나 범위 밖이면 빈 문자열. */
  public static String elapsedText(long elapsedMs) {
    long ms = cleanElapsed(elapsedMs);
    if (ms <= 0L) return "";
    return String.format(Locale.ROOT, "%,d", ms) + " ms";
  }

  /**
   * 실패 사유를 카드에 한 줄로 보여 줄 안전한 글자로 정리한다: ANSI/제어·양방향/제로폭 문자 제거,
   * 공백 접기, 짝 없는 서로게이트 제거, 토큰·서명 마스킹({@link #maskTokens(String)}),
   * {@link #MAX_ERROR_CHARS} 상한(…).
   */
  public static String sanitizeError(String raw) {
    return cleanMaskClip(raw, MAX_ERROR_CHARS);
  }

  /**
   * v0.1.32: 실패 상세 다이얼로그에 보여 줄 긴 사유 — {@link #sanitizeError(String)}와 같은 정리
   * (ANSI/제어 제거 · 공백 접기 · 토큰 마스킹)를 거쳐 {@link #MAX_DETAIL_CHARS}(400자) 상한으로
   * 자릅니다(서로게이트 안전, 자르면 말줄임 …). null·빈 값은 "".
   */
  public static String sanitizeDetail(String raw) {
    return cleanMaskClip(raw, MAX_DETAIL_CHARS);
  }

  /** v0.1.32: 정리 → 마스킹 → 상한 자르기(공통). 원문은 4,096자까지만 본다. */
  private static String cleanMaskClip(String raw, int maxChars) {
    if (raw == null) return "";
    String bounded = raw.length() > 4096 ? raw.substring(0, 4096) : raw;
    String clean = DiagnosticLog.clean(bounded);
    if (clean.isEmpty()) return "";
    String s = maskTokens(RouteCodec.stripLoneSurrogates(clean));
    if (s.length() > maxChars) {
      int end = maxChars - 1;
      if (end > 0 && Character.isHighSurrogate(s.charAt(end - 1))) end--;
      s = s.substring(0, end).trim() + "\u2026";
    }
    return s;
  }

  // ---- v0.1.31 (PadCTS v1.3.11 교차 패치): 실패 사유 토큰 마스킹

  /** GitHub 토큰(ghp_/gho_/ghu_/ghs_/ghr_/github_pat_) — 접두 뒤 토큰 전체를 가린다. */
  private static final Pattern GITHUB_TOKEN =
      Pattern.compile("(?i)\\b(gh[pousr]_|github_pat_)[A-Za-z0-9_]{8,}");
  /**
   * "Authorization: Bearer x" / "authorization=token x" / "X-Api-Key: x" 헤더 값.
   * v0.1.33 (PadCTS v1.3.14 · PadFont v1.3.11 · PayCal v0.5.8 교차 패치): 값 전체를 한 값으로 소비한다 —
   * 1글자 값({@code X-Api-Key: ab})도 가리고, GitHub 토큰 규칙이 먼저 만든 마스킹 꼬리
   * ({@code ghp_***})나 이전 버전이 남긴 별표 뭉치({@code ******})를 통째로 소비해
   * {@code Authorization: Bearer ghp_…}가 {@code Authorization: Bearer ***}가 된다(이전엔
   * {@code Bearer ******}).
   */
  private static final Pattern AUTH_HEADER =
      Pattern.compile(
          "(?i)\\b((?:proxy-)?authorization\\s*[:=]\\s*|(?:x-api-key|x-auth-token)\\s*[:=]\\s*)"
              + "(?:(bearer|token|basic)\\s+)?(?:[A-Za-z0-9._~+/=-]+\\*{0,3}|\\*{3,})");
  /**
   * 문장 어딘가의 "Bearer <token>"(이미 가린 "Bearer ***"·마스킹 꼬리 "ghp_***"·옛 별표 뭉치
   * "******"도 한 값으로 소비해 "Bearer ***"로 정규화한다).
   */
  private static final Pattern BEARER =
      Pattern.compile("(?i)\\b(bearer)\\s+(?:[A-Za-z0-9._~+/=-]{8,}\\*{0,3}|[A-Za-z0-9._~+/=-]*\\*{3,})");
  /** URL 안의 자격 증명: https://user:pass@host → https://***@host. */
  private static final Pattern URL_USERINFO =
      Pattern.compile("(?i)\\b(https?://)[^/\\s:@]+:[^/\\s@]+@");
  /** 쿼리·폼 파라미터 name=value 쌍 — 비밀스러운 이름일 때만 값을 가린다. */
  private static final Pattern QUERY_PARAM =
      Pattern.compile("(?i)(([?&;,\\s]|^)([A-Za-z0-9_.-]+))=([^&#\\s\"'<>]+)");

  /** v0.1.31: 비밀을 담는 파라미터 이름인가(token · signature · key · credential…). */
  static boolean sensitiveParamName(String name) {
    if (name == null) return false;
    String n = name.toLowerCase(Locale.ROOT);
    if (n.equals("key") || n.equals("sig") || n.equals("pwd") || n.equals("sas") || n.equals("sid")) {
      return true;
    }
    return n.contains("token")
        || n.contains("secret")
        || n.contains("signature")
        || n.contains("credential")
        || n.contains("password")
        || n.contains("passwd")
        || n.contains("auth")
        || n.contains("apikey")
        || n.contains("api_key")
        || n.endsWith("_key")
        || n.endsWith("_sig");
  }

  /**
   * v0.1.31 (PadCTS v1.3.11 교차 패치): 이미 정제한 실패 사유 안의 자격 증명을 가린다 — GitHub 토큰,
   * Authorization / X-Api-Key 헤더 값, 단독 Bearer 토큰, URL user:pass 자격 증명, 비밀스러운
   * 쿼리·폼 파라미터 값(token·access_token·sig·signature·X-Amz-Signature·X-Amz-Credential·key·
   * api_key·password…). 비밀이 아닌 파라미터(sp·sv·se·sr…)는 그대로 둔다. 멱등이고 null을 내지 않는다.
   */
  public static String maskTokens(String raw) {
    if (raw == null || raw.isEmpty()) return "";
    String s = raw;
    s = GITHUB_TOKEN.matcher(s).replaceAll("$1***");
    s = replaceAuthHeader(s);
    s = BEARER.matcher(s).replaceAll("$1 ***");
    s = URL_USERINFO.matcher(s).replaceAll("$1***@");
    s = maskQueryParams(s);
    return s;
  }

  private static String replaceAuthHeader(String s) {
    Matcher m = AUTH_HEADER.matcher(s);
    StringBuffer sb = new StringBuffer();
    while (m.find()) {
      String scheme = m.group(2);
      String masked = m.group(1) + (scheme == null ? "" : scheme + " ") + "***";
      m.appendReplacement(sb, Matcher.quoteReplacement(masked));
    }
    m.appendTail(sb);
    return sb.toString();
  }

  /** 인증 헤더 이름 — AUTH_HEADER가 이미 값 전체(스킴 포함)를 가리므로 쿼리 규칙이 다시 가리지 않는다. */
  private static boolean isAuthHeaderName(String name) {
    if (name == null) return false;
    String n = name.toLowerCase(Locale.ROOT);
    return n.equals("authorization")
        || n.equals("proxy-authorization")
        || n.equals("x-api-key")
        || n.equals("x-auth-token");
  }

  private static String maskQueryParams(String s) {
    Matcher m = QUERY_PARAM.matcher(s);
    StringBuffer sb = new StringBuffer();
    boolean changed = false;
    while (m.find()) {
      String name = m.group(3);
      // v0.1.33: authorization=token xyz처럼 AUTH_HEADER가 이미 "authorization=token ***"로 가린
      // 값을 쿼리 규칙이 또 가리면 "authorization=*** ***"가 되던 것을 막는다(인증 헤더 이름 제외).
      if (sensitiveParamName(name) && !isAuthHeaderName(name)) {
        m.appendReplacement(sb, Matcher.quoteReplacement(m.group(1) + "=***"));
        changed = true;
      }
    }
    if (!changed) return s;
    m.appendTail(sb);
    return sb.toString();
  }

  /**
   * v0.1.31: 시간 초과 사유에 붙는 확인 전체 시간 예산 라벨 — {@code 시간 초과 (16초 예산)}
   * ({@link UpdateCheck#TOTAL_MS} = 16,000 ms).
   */
  public static String timeoutBudgetLabel() {
    return "시간 초과 (" + (UpdateCheck.TOTAL_MS / 1000) + "초 예산)";
  }

  /**
   * 실패 사유 분류 라벨 — {@code 오프라인} · {@code 시간 초과} · {@code HTTP 403 (한도 초과·접근 거부)} ·
   * {@code HTTP 5xx} · {@code 보안 연결 실패} · {@code 응답 형식 오류} · {@code 리다이렉트 차단}.
   * 분류할 수 없으면 빈 문자열(카드는 정제한 원문을 보여 준다).
   *
   * <p>v0.1.29 (PadRemote v0.1.26 · PadFont v1.3.7 cross-patch): HTTP 상태를 가장 먼저 본다.
   * {@code fetchLatestFromUrls}는 API 오류와 웹 폴백 오류를 " / "로 이어 붙이므로
   * {@code HTTP 403 / timed out}은 요청 한도에 걸린 API가 먼저 원인이다(예전에는 시간 초과로 분류).
   */
  public static String failureReason(String rawError) {
    String error = sanitizeError(rawError);
    if (error.isEmpty()) return "";
    return classifyReason(error);
  }

  /**
   * v0.1.40(PayCal v0.6.7 · PadGuard v0.3.13 파리티): 실패 상세(detail, 최대 400자) 기준 분류 —
   * 카드용 120자 오류({@link #sanitizeError}) 뒤에 HTTP 상태·시간 초과 문구가 잘려도 올바른
   * 분류를 돌려준다. 규칙은 {@link #failureReason(String)}과 같다.
   */
  public static String failureReasonDetail(String rawError) {
    String error = sanitizeDetail(rawError);
    if (error.isEmpty()) return "";
    return classifyReason(error);
  }

  /** 정제된 오류 한 줄의 분류 규칙(failureReason · failureReasonDetail 공용). */
  private static String classifyReason(String error) {
    String lower = error.toLowerCase(Locale.ROOT);
    int code = httpStatusLower(lower);
    if (code == 403) return "HTTP 403 (한도 초과·접근 거부)";
    if (code > 0) return "HTTP " + code;
    if (containsAny(lower, "unable to resolve host", "unknownhost", "no address associated",
        "failed to connect", "network is unreachable", "network unreachable", "no route to host",
        "enetcunnreach", "enetunreach", "errname not resolved", "could not resolve host")
        || isHostOnlyOffline(lower)) {
      return "오프라인";
    }
    if (containsAny(lower, "timed out", "timeout", "time out")) return timeoutBudgetLabel();
    if (containsAny(lower, "ssl", "handshake", "certificate", "trust anchor")) return "보안 연결 실패";
    if (containsAny(lower, "invalid release json", "bad release tag", "not found in page",
        "invalid json", "draft release", "prerelease release")) {
      return "응답 형식 오류";
    }
    if (containsAny(lower, "blocked redirect", "disallowed download url", "bad redirect",
        "redirect without location", "too many redirects")) {
      return "리다이렉트 차단";
    }
    return "";
  }

  /**
   * v0.1.29: 정제한 오류가 이 프로젝트의 GitHub 호스트 이름만으로 이루어졌는지(데스크톱 JVM의
   * UnknownHostException 메시지 {@code api.github.com}). GitHub 호스트가 하나도 없으면 false —
   * 구분자("/", ",", 공백)만 있는 문자열을 오프라인으로 잘못 분류하지 않는다.
   */
  private static boolean isHostOnlyOffline(String lower) {
    boolean anyHost = false;
    String rest = lower;
    for (String host : GITHUB_HOSTS) {
      if (rest.contains(host)) {
        anyHost = true;
        rest = rest.replace(host, " ");
      }
    }
    if (!anyHost) return false;
    rest = rest.replace("/", " ").replace(",", " ").replace(" ", "");
    return rest.isEmpty();
  }

  private static boolean containsAny(String text, String... needles) {
    for (String n : needles) {
      if (n != null && !n.isEmpty() && text.contains(n)) return true;
    }
    return false;
  }

  /**
   * v0.1.29 (PadRemote v0.1.26 · PadFont v1.3.7 cross-patch): 정제한 실패 사유에서 첫
   * {@code HTTP <3자리>} 상태 코드(400~599, 단어 경계)를 찾는다 — 리다이렉트 확인의
   * {@code redirect HTTP 404} 문구도 찾는다. 없으면 0. {@code myhttp 500}·{@code http_403}처럼
   * 더 긴 단어 안의 {@code http }는 상태 코드가 아니다.
   */
  public static int httpStatus(String rawError) {
    return httpStatusLower(sanitizeError(rawError).toLowerCase(Locale.ROOT));
  }

  /**
   * v0.1.40(PadGuard v0.3.13 파리티): 실패 상세(400자) 기준 HTTP 상태 코드 — 120자 카드 오류 뒤에
   * 있는 상태 코드도 찾는다. 없으면 0.
   */
  public static int httpStatusDetail(String rawError) {
    return httpStatusLower(sanitizeDetail(rawError).toLowerCase(Locale.ROOT));
  }

  /** 소문자로 정제된 사유에서 상태 코드를 찾는다(failureReason과 httpStatus가 함께 쓴다). */
  private static int httpStatusLower(String lower) {
    int from = 0;
    while (from < lower.length()) {
      int i = lower.indexOf("http ", from);
      if (i < 0) return 0;
      // v0.1.29: "http "가 더 긴 단어 안에 있으면("myhttp 500") 상태 코드가 아니다.
      boolean wordStart = i == 0 || !isWordChar(lower.charAt(i - 1));
      if (!wordStart) {
        from = i + 5;
        continue;
      }
      int p = i + 5;
      if (p + 3 <= lower.length()) {
        char a = lower.charAt(p);
        char b = lower.charAt(p + 1);
        char c = lower.charAt(p + 2);
        boolean digits = a >= '0' && a <= '9' && b >= '0' && b <= '9' && c >= '0' && c <= '9';
        boolean end = p + 3 == lower.length() || lower.charAt(p + 3) < '0' || lower.charAt(p + 3) > '9';
        if (digits && end) {
          int code = (a - '0') * 100 + (b - '0') * 10 + (c - '0');
          if (code >= 400 && code <= 599) return code;
        }
      }
      from = i + 5;
    }
    return 0;
  }

  private static boolean isWordChar(char c) {
    return (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '_';
  }

  /**
   * 카드 한 줄: {@code 성공 · 12-29 17:40 · 1,200 ms} 또는
   * {@code 실패 · 12-29 17:40 · 2,500 ms — HTTP 403 (한도 초과·접근 거부)}.
   * v0.1.30: 소요 시간(ms)은 시각 뒤·사유 앞에 붙고, 기록에 없으면(옛 기록) 생략한다.
   * 분류되지 않는 실패 사유는 정제한 원문을 붙인다. {@code timeText}가 비면 시각을 생략한다.
   */
  public static String line(Record rec, String timeText) {
    if (rec == null) return "";
    String t = timeText == null ? "" : timeText.trim();
    StringBuilder sb = new StringBuilder();
    sb.append(rec.ok ? "성공" : "실패");
    if (!t.isEmpty()) sb.append(" · ").append(t);
    String elapsed = elapsedText(rec.elapsedMs);
    if (!elapsed.isEmpty()) sb.append(" · ").append(elapsed);
    if (rec.hasError()) {
      // v0.1.40 감사: 카드 120자 오류가 아니라 400자 상세(detail) 기준으로 분류한다.
      String why = failureReasonDetail(detailOf(rec));
      if (why.isEmpty()) why = rec.error;
      if (!why.isEmpty()) sb.append(" \u2014 ").append(why);
    }
    return sb.toString();
  }

  /**
   * v0.1.27: 실패 사유(정제한 원문)에 맞는 한 줄 다음 행동. 오프라인 · HTTP 403 · HTTP 5xx ·
   * 시간 초과만 안내하고 다른 사유는 빈 문자열(카드에 별도 안내를 만들지 않는다).
   * v0.1.40(PayCal v0.6.7 · PadGuard v0.3.13 파리티): HTTP 5xx(500~599)에는 전용
   * {@link #ACTION_HTTP_5XX}를 돌려준다.
   */
  public static String nextAction(String rawError) {
    // v0.1.42 감사(PayCal v0.6.9 파리티): String 오버로드도 400자 상세 기준 분류(failureReasonDetail·
    // httpStatusDetail)로 — 카드 압축·fallback 경로의 잘린 120자 뒤 HTTP 상태·TLS 문구가 다음 행동을 잃지 않게.
    return nextActionFor(failureReasonDetail(rawError), httpStatusDetail(rawError));
  }

  /**
   * v0.1.42 감사(PadRemote v0.1.40 파리티): 선택한 실패 분류 필터에 맞는 다음 행동 — 분류 칩을 고른
   * 상태에서는 걸러진 실패에 맞는 안내를 보여 준다(가장 최근 확인이 성공이거나 다른 분류여도).
   * 전체·성공·그 밖의 실패·미지 값은 ""이라 이전처럼 최신 실패 기록의 다음 행동을 쓴다.
   */
  public static String categoryNextAction(String filter) {
    if (filter == null) return "";
    String f = normalizeFilter(filter);
    if (FILTER_HTTP_403.equals(f)) return ACTION_FORBIDDEN;
    if (FILTER_HTTP_5XX.equals(f)) return ACTION_HTTP_5XX;
    if (FILTER_TIMEOUT.equals(f)) return ACTION_TIMEOUT;
    if (FILTER_OFFLINE.equals(f)) return ACTION_OFFLINE;
    if (FILTER_TLS.equals(f)) return ACTION_TLS;
    return "";
  }

  /** 분류된 사유와 상태 코드에 맞는 다음 행동 한 줄(오프라인 · HTTP 403 · HTTP 5xx · 시간 초과 · TLS). */
  private static String nextActionFor(String reason, int code) {
    if ("오프라인".equals(reason)) return ACTION_OFFLINE;
    if (reason.startsWith("HTTP 403")) return ACTION_FORBIDDEN;
    if (code >= 500 && code <= 599) return ACTION_HTTP_5XX;
    if (reason.startsWith("시간 초과")) return ACTION_TIMEOUT;
    // v0.1.42(PayGuard v0.3.15 파리티): 보안 연결(TLS) 실패에는 전용 다음 행동.
    if ("보안 연결 실패".equals(reason)) return ACTION_TLS;
    return "";
  }

  /**
   * v0.1.27: 마지막 확인 결과가 실패일 때만 그 사유에 맞는 다음 행동을 돌려준다.
   * v0.1.40 감사: 120자 카드 오류가 아니라 400자 상세(detail)를 먼저 분류해, 잘린 오류 뒤의
   * HTTP 상태·시간 초과 문구도 알맞은 다음 행동을 받는다.
   */
  public static String nextAction(Record rec) {
    if (rec == null || rec.ok) return "";
    String raw = detailOf(rec);
    return nextActionFor(failureReasonDetail(raw), httpStatusDetail(raw));
  }

  /** v0.1.40: 한 기록의 분류용 원문 — 저장된 상세(detail, 최대 400자)를 먼저 보고, 비면 카드 오류. */
  private static String detailOf(Record rec) {
    if (rec == null) return "";
    String d = rec.detail == null ? "" : rec.detail;
    if (!d.isEmpty()) return d;
    return rec.error == null ? "" : rec.error;
  }

  // ---------------------------------------------------------------- v0.1.39 확인 기록 실패 분류 필터 (PayCal v0.6.6 · PadCTS v1.3.21 · DownloadHistory v0.1.38 패리티)

  /**
   * v0.1.39(PayCal v0.6.6 파리티): 실패한 확인 기록 한 건의 분류 — {@link #FILTER_HTTP_403} ·
   * {@link #FILTER_HTTP_5XX} · {@link #FILTER_TIMEOUT} · {@link #FILTER_OFFLINE} · {@link #FILTER_OTHER}.
   * 성공 기록·null은 "". 이름 붙은 분류 밖의 모든 실패는 {@link #FILTER_OTHER}로 보내 실패가 어느 칩에도
   * 속하지 않는 일을 막는다(DownloadHistory.failureClassOf와 같은 규칙).
   */
  public static String failureClassOf(Record rec) {
    if (rec == null || rec.ok) return "";
    // v0.1.40 감사(PadGuard v0.3.13 파리티): 카드용 120자 오류가 아니라 저장된 400자 상세를 먼저
    // 분류한다 — 120자 뒤에 있는 HTTP 503·시간 초과 문구도 올바른 분류 칩으로 들어간다.
    String raw = detailOf(rec);
    String why = failureReasonDetail(raw);
    int code = httpStatusDetail(raw);
    if (why.startsWith("HTTP 403") || code == 403) return FILTER_HTTP_403;
    if (code >= 500 && code <= 599) return FILTER_HTTP_5XX;
    if (why.startsWith("시간 초과")) return FILTER_TIMEOUT;
    if ("오프라인".equals(why)) return FILTER_OFFLINE;
    // v0.1.42(PayCal v0.6.9 · PadFont v1.3.22 · PadGuard v0.3.15 파리티): 보안 연결(TLS) 실패는
    // 그 밖의 실패 안에 숨기지 않고 전용 분류 칩·건수로 분리한다(HTTP·시간 초과·오프라인은 위에서 먼저).
    if ("보안 연결 실패".equals(why)) return FILTER_TLS;
    return FILTER_OTHER;
  }

  /** v0.1.39: 확인 기록 필터 키 수(전체·성공·HTTP 403·HTTP 5xx·시간 초과·오프라인·TLS·그 밖의 실패 = 8). */
  public static int filterCount() {
    return FILTER_KEYS.length;
  }

  /** v0.1.39: index번째 필터 키, 범위 밖이면 "". */
  public static String filterKeyAt(int index) {
    return index < 0 || index >= FILTER_KEYS.length ? "" : FILTER_KEYS[index];
  }

  /** v0.1.39: 저장된 값이 지금 쓰는 확인 기록 필터 키인지(옛 "failure"·손상 값은 거짓 — 정리에 쓴다). */
  public static boolean isValidFilterKey(String raw) {
    if (raw == null) return false;
    String v = raw.trim();
    for (String k : FILTER_KEYS) {
      if (k.equals(v)) return true;
    }
    return false;
  }

  /**
   * v0.1.39: 알 수 없는 필터 값(null · 옛 "failure" 포함)은 전체로 본다. 앞뒤 공백은 다듬는다.
   */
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
   * v0.1.41(PayCal v0.6.8 · PadGuard v0.3.14 파리티): {@code raw}가 확인 기록 필터 키(전체·성공·실패
   * 분류 5키)에 정확히 해당하고 길이 상한 안이면 참. 앞뒤 공백·대문자·미지 값·긴 값은 거짓.
   */
  public static boolean isValidFilter(String raw) {
    if (raw == null || raw.isEmpty() || raw.length() > MAX_FILTER_CHARS) return false;
    for (String k : FILTER_KEYS) {
      if (k.equals(raw)) return true;
    }
    return false;
  }

  /** v0.1.41: prefs에서 읽은 확인 필터 값 — 유효한 키는 그대로, 손상·미지·길이 초과는 빈 문자열(호출자가 지운다). */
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

  /**
   * v0.1.39: 필터 칩 이름 — 전체 · 성공 · HTTP 403 · HTTP 5xx · 시간 초과 · 오프라인 · 그 밖의 실패.
   */
  public static String filterLabel(String filter) {
    String f = normalizeFilter(filter);
    if (FILTER_SUCCESS.equals(f)) return "성공";
    if (FILTER_HTTP_403.equals(f)) return "HTTP 403";
    if (FILTER_HTTP_5XX.equals(f)) return "HTTP 5xx";
    if (FILTER_TIMEOUT.equals(f)) return "시간 초과";
    if (FILTER_OFFLINE.equals(f)) return "오프라인";
    if (FILTER_TLS.equals(f)) return "TLS";
    if (FILTER_OTHER.equals(f)) return "그 밖의 실패";
    return "전체";
  }

  /**
   * v0.1.39: 필터에 맞는 확인 기록만 원래 순서(최신 순)대로 돌려준다. null 항목은 건너뛰고
   * 최신 {@link #MAX_RECORDS}건 창 밖은 세지 않는다(칩·통계·목록이 같은 창을 본다). 성공 칩은 ok만,
   * 분류 칩은 {@link #failureClassOf}가 같은 실패만 고른다. 알 수 없는 필터는 전체로 본다.
   */
  public static List<Record> filter(List<Record> source, String filter) {
    List<Record> out = new ArrayList<>();
    if (source == null) return Collections.unmodifiableList(out);
    String f = normalizeFilter(filter);
    int seen = 0;
    for (Record r : source) {
      if (r == null) continue;
      if (seen >= MAX_RECORDS) break;
      seen++;
      if (FILTER_SUCCESS.equals(f)) {
        if (!r.ok) continue;
      } else if (!FILTER_ALL.equals(f)) {
        if (!f.equals(failureClassOf(r))) continue;
      }
      out.add(r);
    }
    return Collections.unmodifiableList(out);
  }

  /** v0.1.39: 필터에 맞는 기록이 없을 때 카드에 보여 줄 한 줄(전체는 빈 문자열). */
  public static String emptyFilterText(String filter) {
    String f = normalizeFilter(filter);
    if (FILTER_ALL.equals(f)) return "";
    return "\u2022 " + filterLabel(f) + " 기록이 없습니다.";
  }

  /**
   * v0.1.39: 필터에 맞는 확인 기록 수 — null 목록·null 기록은 세지 않고 최신 10건 창만 본다.
   * 알 수 없는 필터는 전체로 본다.
   */
  public static int count(List<Record> source, String filter) {
    return filter(source, filter).size();
  }

  /** v0.1.39: {@link #count}의 다른 이름(DownloadHistory.countFilter 패리티). */
  public static int countFilter(List<Record> source, String filter) {
    return filter(source, filter).size();
  }

  /** v0.1.39: 필터 칩 글자에 건수를 붙인다 — {@code 전체 10} · {@code 성공 2} · {@code HTTP 403 1} · {@code 그 밖의 실패 1}. */
  public static String chipLabel(String filter, List<Record> history) {
    String f = normalizeFilter(filter);
    return filterLabel(f) + " " + countFilter(history, f);
  }

  /**
   * v0.1.39(PayCal v0.6.6 · DownloadHistory v0.1.38 패리티): 카드에 그릴 확인 기록 필터 칩 —
   * 전체·성공은 항상, 실패 분류는 1건 이상 있는 것만 그린다(0건 분류 배지로 카드를 채우지 않는다).
   * 지금 선택된 분류 칩은 기록이 1건 이상 있을 때만 남긴다 — 빈 기록에서 복원된 분류 필터가
   * 고아 칩으로 보이지 않게 한다(기록이 없으면 전체·성공 두 칩만).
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
   * v0.1.39(PayCal v0.6.6 · DownloadHistory v0.1.38 패리티): 실제로 보여 줄 필터 — 저장된 실패 분류
   * 필터의 기록이 최근 {@link #MAX_RECORDS}건 창에서 모두 밀려나면 전체로 돌아가 새 기록을 숨기지
   * 않는다. 항상 보이는 전체·성공 칩은 사용자의 선택을 유지하고(성공 0건은 빈 안내를 정직하게 보여
   * 준다), 기록이 하나도 없으면 견줄 기록이 없으므로 복원된 필터를 그대로 둔다.
   */
  public static String effectiveFilter(String saved, List<Record> records) {
    String f = normalizeFilter(saved);
    if (FILTER_ALL.equals(f) || FILTER_SUCCESS.equals(f)) return f;
    if (validCount(records) == 0) return f;
    if (countFilter(records, f) > 0) return f;
    return FILTER_ALL;
  }

  /**
   * v0.1.42(SmoothOS v0.6.4 · PadRemote v0.1.41 · PadFont v1.3.22 · PadGuard v0.3.15 파리티): 확인 기록
   * 실패 분류 필터 키인지 — 전체·성공을 뺀 6개 분류 키(HTTP 403 · HTTP 5xx · 시간 초과 · 오프라인 · TLS ·
   * 그 밖의 실패)만 참. null·미지 값·전체·성공은 거짓.
   */
  public static boolean isCategoryFilter(String filter) {
    if (filter == null) return false;
    for (int i = 2; i < FILTER_KEYS.length; i++) {
      if (FILTER_KEYS[i].equals(filter)) return true;
    }
    return false;
  }

  /**
   * v0.1.42(SmoothOS v0.6.4 · PadRemote v0.1.41 · PadFont v1.3.22 · PadGuard v0.3.15 파리티): 확인 기록
   * 칩 한 번 탭 뒤의 필터 — 이미 선택된 분류 칩을 다시 탭하면 전체로 해제하고, 다른 칩을 탭하면 그 칩을
   * 고른다(정규화). 전체·성공 같은 기본 칩은 해제되지 않는다.
   */
  public static String toggleClassFilter(String current, String tapped) {
    String f = normalizeFilter(tapped);
    if (!isCategoryFilter(f)) return f;
    return f.equals(normalizeFilter(current)) ? FILTER_ALL : f;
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
   * v0.1.42(PadGuard v0.3.15 파리티): [기록 요약] 실패 분류 바로가기 한 건 — 확인 기록({@code downloads=false})
   * 또는 다운로드 기록({@code downloads=true})의 분류 필터 키.
   */
  public static final class SummaryShortcut {
    public final boolean downloads;
    public final String filter;

    public SummaryShortcut(boolean downloads, String filter) {
      this.downloads = downloads;
      this.filter = filter;
    }
  }

  /**
   * v0.1.42(PadGuard v0.3.15 파리티): [기록 요약] 실패 분류 바로가기 버튼(남은 버튼 수 {@code max}개 안).
   * 최근 10건 창에서 1건 이상 있는 분류만 칩 순서로 제안한다. 남은 자리가 1개뿐이고 양쪽 모두 실패
   * 분류가 있으면 가장 최근 실패가 더 새로운 쪽이 먼저 나오고(같은 시각이면 확인 우선), 자리가 2개
   * 이상이면 확인 → 다운로드 → 확인 … 순으로 교대 배분해 다운로드 바로가기가 굶지 않는다.
   * 기록이 없거나 {@code max <= 0}이면 빈 목록.
   */
  public static List<SummaryShortcut> summaryFilterShortcuts(
      List<Record> checks,
      List<DownloadHistory.Record> downloads,
      String checkFilter,
      String downloadFilter,
      int max) {
    List<SummaryShortcut> out = new ArrayList<>();
    if (max <= 0) return out;
    List<String> c = new ArrayList<>();
    for (String k : visibleCategoryFilters(checks)) {
      if (isCategoryFilter(k) && countFilter(checks, k) > 0) c.add(k);
    }
    List<String> d = new ArrayList<>();
    for (String k : DownloadHistory.visibleCategoryFilters(downloads)) {
      if (DownloadHistory.isClassFilter(k) && DownloadHistory.countFilter(downloads, k) > 0) d.add(k);
    }
    boolean dlFirst =
        !c.isEmpty()
            && !d.isEmpty()
            && max == 1
            && newestDownloadFailureAt(downloads) > newestCheckFailureAt(checks);
    int ci = 0;
    int di = 0;
    while (out.size() < max && (ci < c.size() || di < d.size())) {
      if (dlFirst) {
        if (di < d.size()) out.add(new SummaryShortcut(true, d.get(di++)));
        else if (ci < c.size()) out.add(new SummaryShortcut(false, c.get(ci++)));
      } else {
        if (ci < c.size()) out.add(new SummaryShortcut(false, c.get(ci++)));
        else if (di < d.size()) out.add(new SummaryShortcut(true, d.get(di++)));
      }
      dlFirst = !dlFirst;
    }
    return out;
  }

  /** v0.1.42: 가장 최근의 실패한 확인 기록 시각, 없으면 0. */
  private static long newestCheckFailureAt(List<Record> checks) {
    Record r = newestCheckFailure(checks);
    return r == null ? 0L : r.atMs;
  }

  /** v0.1.42: 가장 최근의 실패한(취소 제외) 받기 기록 시각, 없으면 0. */
  private static long newestDownloadFailureAt(List<DownloadHistory.Record> downloads) {
    DownloadHistory.Record r = DownloadHistory.newestFailure(downloads);
    return r == null ? 0L : r.atMs;
  }

  /**
   * v0.1.41: [기록 요약] 분류 건수 바로가기 버튼 이름 — {@code 확인 · HTTP 5xx 1}. 확인 기록 칩과 같은
   * 분류 이름·건수 배지를 쓴다. 전체·성공·모르는 키는 빈 문자열.
   */
  public static String filterShortcutLabel(String filter, List<Record> records) {
    String f = normalizeFilter(filter);
    if (FILTER_ALL.equals(f) || FILTER_SUCCESS.equals(f)) return "";
    // v0.1.41 감사: 0건 분류에는 바로가기 버튼을 만들지 않는다 — 유령 "HTTP 5xx 0" 버튼 방지.
    if (countFilter(records, f) <= 0) return "";
    return "확인 · " + chipLabel(f, records);
  }

  /**
   * v0.1.39: 확인 기록 제목 — 전체면 {@code 확인 기록 (최근 10건)}, 분류 필터면
   * {@code 확인 기록 · HTTP 403 1건 / 전체 10건}.
   */
  public static String filteredTitle(String filter, List<Record> records) {
    String f = normalizeFilter(filter);
    if (FILTER_ALL.equals(f)) return "확인 기록 (최근 " + validCount(records) + "건)";
    return "확인 기록 · " + filterLabel(f) + " " + countFilter(records, f) + "건 / 전체 "
        + validCount(records) + "건";
  }

  /**
   * v0.1.40(PayCal v0.6.7 · PadCTS v1.3.22 · PadGuard v0.3.13 파리티): 최근 {@link #MAX_RECORDS}건
   * 창 안의 실패한 확인 기록 수(성공 기록은 세지 않는다).
   */
  public static int failureCount(List<Record> records) {
    if (records == null) return 0;
    int seen = 0;
    int fail = 0;
    for (Record r : records) {
      if (r == null) continue;
      if (seen >= MAX_RECORDS) break;
      seen++;
      if (!r.ok) fail++;
    }
    return fail;
  }

  /**
   * v0.1.40(PayCal v0.6.7 · PadCTS v1.3.22 파리티): 확인 실패 분류별 건수 한 줄 —
   * {@code HTTP 403 0 · HTTP 5xx 1 · 시간 초과 0 · 오프라인 0 · 그 밖의 실패 0}(칩 순서, 0건 포함).
   * 기록이 없으면 "", 실패가 없으면 {@code 실패 없음}.
   */
  public static String categoryCountsLine(List<Record> records) {
    if (validCount(records) == 0) return "";
    if (failureCount(records) == 0) return "실패 없음";
    StringBuilder sb = new StringBuilder();
    for (int i = 2; i < FILTER_KEYS.length; i++) {
      if (sb.length() > 0) sb.append(" \u00b7 ");
      sb.append(filterLabel(FILTER_KEYS[i])).append(' ').append(countFilter(records, FILTER_KEYS[i]));
    }
    return sb.toString();
  }

  /**
   * v0.1.40(PayCal v0.6.7 · PadCTS v1.3.22 파리티): [기록 요약]용 짧은 확인 실패 분류 줄 — 1건
   * 이상인 분류만 칩 순서대로 {@code HTTP 5xx 1 · 시간 초과 2}처럼 적는다(360dp · 1.15× 예산).
   * 실패가 없으면 "". 0건까지 적는 {@link #categoryCountsLine}는 진단 공유용으로 남긴다.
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

  /**
   * v0.1.40(PayCal v0.6.7 · PadCTS v1.3.22 파리티): 확인 기록을 비운 직후 1회 [되돌리기] 확인 창 제목.
   */
  public static String clearUndoTitle() {
    return "확인 기록을 지웠습니다";
  }

  /** v0.1.40: 지운 확인 기록 수와 한 번만 되돌릴 수 있다는 안내(0 이하면 ""). */
  public static String clearUndoBody(int count) {
    if (count <= 0) return "";
    return "업데이트 확인 기록 " + count + "건을 지웠어요. 지금 [되돌리기]를 누르면 지운 기록이 그대로 돌아옵니다(한 번만 되돌릴 수 있어요).";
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
   * v0.1.41(PayCal v0.6.8 · PadGuard v0.3.14 파리티): 화면 재생성(테마·언어 recreate(), 시스템 재생성)
   * 뒤 [되돌리기] 확인 창을 다시 띄워도 되는지 — 보관분이 남아 있고(count > 0), 그사이 새 확인
   * 기록이 저장되지 않았을 때만 참(undoClearCheckHistory가 덮어쓰지 않는 조건과 같다).
   */
  public static boolean canUndo(String stashRaw, int count, String storedRaw) {
    if (stashRaw == null || stashRaw.isEmpty() || count <= 0) return false;
    return storedRaw == null || parse(storedRaw).isEmpty();
  }

  /** v0.1.39: 유효 확인 기록 수(널 아님, 최신 {@link #MAX_RECORDS}건 창) — 요약·압축 판단·제목에 쓴다. */
  public static int validCount(List<Record> records) {
    if (records == null) return 0;
    int n = 0;
    for (Record r : records) {
      if (r == null) continue;
      if (++n >= MAX_RECORDS) break;
    }
    return n;
  }

  /**
   * v0.1.29: 최근 기록(최신 순, 최대 {@link #MAX_RECORDS}건)의 성공률 한 줄 —
   * {@code 최근 3건 중 성공 2건 (67%)}. 기록이 없으면 빈 문자열(null 기록은 건너뜀).
   * 퍼센트는 반올림한 정수({@code 1/3 → 33%}, {@code 2/3 → 67%}).
   */
  public static String summaryLine(List<Record> history) {
    if (history == null) return "";
    int total = 0;
    int ok = 0;
    for (Record r : history) {
      if (r == null) continue;
      if (total >= MAX_RECORDS) break;
      total++;
      if (r.ok) ok++;
    }
    if (total == 0) return "";
    int pct = (int) Math.round(ok * 100.0 / total);
    if (pct < 0) pct = 0;
    if (pct > 100) pct = 100;
    return "최근 " + total + "건 중 성공 " + ok + "건 (" + pct + "%)";
  }

  // ---------------------------------------------------------------- v0.1.32 접이식 기록 · 실패 상세

  /**
   * v0.1.32: 표시 중인 기록이 접을 수 있을 만큼({@link #MIN_COLLAPSE_RECORDS}건 이상) 있는지.
   * v0.1.41(PayCal v0.6.8 · PadGuard v0.3.14 파리티): 최소 건수를 3 → 6건으로 올렸다.
   * null 목록·null 기록은 건너뛴다.
   */
  public static boolean collapsible(List<Record> shown) {
    if (shown == null) return false;
    int n = 0;
    for (Record r : shown) {
      if (r != null && ++n >= MIN_COLLAPSE_RECORDS) return true;
    }
    return false;
  }

  /**
   * v0.1.32: 화면에 그릴 기록 — 접힘({@code expanded=false})이면 최신 {@link #COLLAPSED_VISIBLE_RECORDS}(5)건만,
   * 펼침이면 전체(최대 {@link #MAX_RECORDS}건)를 최신 순으로 돌려준다. null 목록·null 기록은 안전하게 건너뛴다.
   * v0.1.41: 접힘 기본 건수를 1 → 5건으로 늘렸다(6건 이상일 때만 접는다).
   */
  public static List<Record> visibleRecords(List<Record> shown, boolean expanded) {
    List<Record> out = new ArrayList<>();
    if (shown == null) return Collections.unmodifiableList(out);
    int limit = expanded ? MAX_RECORDS : COLLAPSED_VISIBLE_RECORDS;
    for (Record r : shown) {
      if (r == null) continue;
      out.add(r);
      if (out.size() >= limit) break;
    }
    return Collections.unmodifiableList(out);
  }

  /** v0.1.32: 접이식 토글 버튼 이름 — 펼쳤으면 "접기", 접혀 있으면 "자세히 보기". */
  public static String toggleLabel(boolean expanded) {
    return expanded ? "접기" : "자세히 보기";
  }

  /** v0.1.32: 접이식 토글의 TalkBack 설명 — {@code 확인 기록 5건 자세히 보기}(최신 10건 창 기준). */
  public static String toggleA11y(List<Record> shown, boolean expanded) {
    return "확인 기록 " + validCount(shown) + "건 " + toggleLabel(expanded);
  }

  /**
   * v0.1.32: 실패 상세 다이얼로그 제목 — {@code 확인 실패 상세 · HTTP 403 (한도 초과·접근 거부)}
   * (분류되면), 아니면 {@code 확인 실패 상세}. null·성공 기록도 기본 제목.
   */
  public static String detailTitle(Record rec) {
    if (rec == null || rec.ok) return "확인 실패 상세";
    // v0.1.40 감사: 400자 상세 기준 분류(detail-first) — 잘린 카드 오류가 아니라 상세의 분류를 보여 준다.
    String why = failureReasonDetail(detailOf(rec));
    return why.isEmpty() ? "확인 실패 상세" : "확인 실패 상세 · " + why;
  }

  /**
   * v0.1.32: 실패 상세 다이얼로그 본문 — 시각(+ 소요 ms), 결과, 토큰을 가린 원문 사유
   * ({@link Record#detail}, 없으면 error, 최대 400자)와 분류된 다음 행동(오프라인 · HTTP 403 ·
   * 시간 초과만). null은 "".
   */
  public static String detailMessage(Record rec, String timeText) {
    if (rec == null) return "";
    String t = timeText == null ? "" : timeText.trim();
    StringBuilder sb = new StringBuilder();
    sb.append("시각 · ").append(t.isEmpty() ? "알 수 없음" : t);
    String elapsed = elapsedText(rec.elapsedMs);
    if (!elapsed.isEmpty()) sb.append(" · ").append(elapsed);
    sb.append('\n').append("결과 · ").append(rec.ok ? "성공" : "실패");
    if (!rec.ok) {
      String reason = sanitizeDetail(rec.detail);
      if (reason.isEmpty()) reason = sanitizeDetail(rec.error);
      sb.append("\n\n").append("오류 사유").append('\n')
          .append(reason.isEmpty() ? "기록된 사유가 없습니다" : reason);
      String next = nextAction(rec);
      if (!next.isEmpty()) sb.append("\n\n").append("다음 행동").append('\n').append(next);
    }
    return sb.toString();
  }

  /**
   * v0.1.32: 실패 기록 줄의 TalkBack 설명 — 보이는 줄 그대로에 "탭하여 오류 사유를 자세히 봅니다"
   * (다음 행동이 있으면 "…와 다음 행동을")를 붙인다. 성공 기록은 줄 그대로
   */
  public static String detailA11y(Record rec, String timeText) {
    if (rec == null) return "";
    String line = line(rec, timeText);
    if (rec.ok) return line;
    String tail = nextAction(rec).isEmpty()
        ? "탭하여 오류 사유를 자세히 봅니다"
        : "탭하여 오류 사유와 다음 행동을 자세히 봅니다";
    return line + ". " + tail;
  }

  // ---------------------------------------------------------------- v0.1.37 기록 3건 이상 압축 · 통합 요약 다이얼로그

  /**
   * v0.1.37 (PayCal v0.6.3 · PadCTS v1.3.18 · PadGuard v0.3.9 파리티): 확인 기록과 다운로드 기록이
   * 둘 다 {@link #MIN_COMPRESS_RECORDS}(3)건 이상이면 카드의 기록 영역을 한 줄 요약으로 접을 수 있다.
   * 어느 쪽이든 3건 미만이면 기존처럼 각각의 기록 블록을 보여 준다.
   */
  public static boolean recordsCompressible(
      List<Record> checks, List<DownloadHistory.Record> downloads) {
    return validCount(checks) >= MIN_COMPRESS_RECORDS
        && DownloadHistory.validCount(downloads) >= MIN_COMPRESS_RECORDS;
  }

  /** 0..100으로 반올림한 성공률(0건이면 0). */
  private static int percentOf(int part, int total) {
    if (total <= 0) return 0;
    int pct = (int) Math.round(part * 100.0 / total);
    if (pct < 0) pct = 0;
    if (pct > 100) pct = 100;
    return pct;
  }

  /**
   * v0.1.37 (PadGuard v0.3.9 · PayCal v0.6.3 파리티): 압축된 기록 영역의 한 줄 요약 —
   * {@code 확인 5건(성공률 60%) · 다운로드 3건(성공률 33%)}. 성공은 확인 {@code ok}·다운로드 {@code ok}
   * 결과만 세고 취소·실패는 전체에만 든다. 둘 다 없으면 빈 문자열.
   */
  public static String recordsSummary(
      List<Record> checks, List<DownloadHistory.Record> downloads) {
    int checkTotal = 0;
    int checkOk = 0;
    if (checks != null) {
      for (Record r : checks) {
        if (r == null) continue;
        if (checkTotal >= MAX_RECORDS) break;
        checkTotal++;
        if (r.ok) checkOk++;
      }
    }
    int dlTotal = 0;
    int dlOk = 0;
    if (downloads != null) {
      for (DownloadHistory.Record r : downloads) {
        if (r == null) continue;
        if (dlTotal >= DownloadHistory.MAX_RECORDS) break;
        dlTotal++;
        if (DownloadHistory.RESULT_OK.equals(r.result)) dlOk++;
      }
    }
    if (checkTotal == 0 && dlTotal == 0) return "";
    return "확인 " + checkTotal + "건(성공률 " + percentOf(checkOk, checkTotal) + "%) · 다운로드 "
        + dlTotal + "건(성공률 " + percentOf(dlOk, dlTotal) + "%)";
  }

  /** v0.1.37: 압축된 기록 영역의 토글 버튼 이름 — 기록 펼치기 / 기록 접기. */
  public static String recordsToggleLabel(boolean expanded) {
    return expanded ? "기록 접기" : "기록 펼치기";
  }

  /** v0.1.37: 기록 영역 토글 TalkBack — {@code 기록 요약, 확인 5건 · 다운로드 3건, 기록 펼치기}. */
  public static String recordsToggleA11y(
      List<Record> checks, List<DownloadHistory.Record> downloads, boolean expanded) {
    return "기록 요약, 확인 " + validCount(checks) + "건 · 다운로드 "
        + DownloadHistory.validCount(downloads) + "건, " + recordsToggleLabel(expanded);
  }

  /** v0.1.37: 가장 최근의 실패한 확인 기록 — 최신이 성공뿐이거나 없으면 null. */
  public static Record newestCheckFailure(List<Record> checks) {
    if (checks == null) return null;
    int n = 0;
    for (Record r : checks) {
      if (r == null) continue;
      if (++n > MAX_RECORDS) break;
      if (!r.ok) return r;
    }
    return null;
  }

  /** v0.1.37: 확인 실패 한 건의 분류 이름 — 분류 라벨 우선, 그 밖은 정제한 사유, 없으면 "알 수 없는 오류". */
  public static String checkFailureSummary(Record rec) {
    if (rec == null || rec.ok) return "";
    // v0.1.40 감사: 최댓 확인 실패 요약도 400자 상세 기준 분류(detail-first).
    String label = failureReasonDetail(detailOf(rec));
    if (!label.isEmpty()) return label;
    String raw = detailOf(rec);
    String reason = DiagnosticLog.clean(raw).trim();
    return reason.isEmpty() ? "알 수 없는 오류" : reason;
  }

  /** v0.1.37: 요약 다이얼로그에 넣는 한 줄 — 정제·토큰 가림·한 줄 접기(최대 120자). */
  private static String cleanLine(String raw) {
    return sanitizeError(raw);
  }

  /**
   * v0.1.38 (PayCal v0.6.4 · PadCTS v1.3.20 · PadGuard v0.3.11 파리티): 확인 기록 한도(최근
   * {@link #MAX_RECORDS}건) 안의 성공률 추세 — 최신 확인의 성공 여부와 그 이전 확인들의 성공률을
   * 비교한 {@code 확인 성공률 추세 · 이전 2건 50% → 최신 1건 100% (상승)}. 기록이 2건 미만이면 "".
   */
  public static String checkTrendLine(List<Record> records) {
    List<Record> valid = new ArrayList<>();
    if (records != null) {
      for (Record r : records) {
        if (r == null) continue;
        valid.add(r);
        if (valid.size() >= MAX_RECORDS) break;
      }
    }
    if (valid.size() < 2) return "";
    int newestPct = valid.get(0).ok ? 100 : 0;
    int olderOk = 0;
    for (int i = 1; i < valid.size(); i++) {
      if (valid.get(i).ok) olderOk++;
    }
    int olderTotal = valid.size() - 1;
    int olderPct = percentOf(olderOk, olderTotal);
    String dir = newestPct > olderPct ? "상승" : (newestPct < olderPct ? "하락" : "유지");
    return "확인 성공률 추세 · 이전 " + olderTotal + "건 " + olderPct + "% → 최신 1건 " + newestPct
        + "% (" + dir + ")";
  }

  /**
   * v0.1.37 (PayCal v0.6.3 · PadCTS v1.3.19 파리티): 확인 기록·다운로드 기록 통합 요약 다이얼로그 본문 —
   * 최근 성공률·평균 소요 ms·건수·최신 실패 분류를 한 화면에 모은다. 기록이 없는 쪽은 "없음"으로 적는다.
   * v0.1.38 (PadCTS v1.3.20 파리티): 기록이 2건 이상인 쪽에는 통계 줄 바로 아래 성공률 추세 줄
   * ({@link #checkTrendLine} · {@link DownloadHistory#trendLine})을 덧붙인다.
   *
   * <pre>
   * 확인 기록 · 최근 3건 중 성공 2건 (67%)
   * 확인 성공률 추세 · 이전 2건 50% → 최신 1건 100% (상승)
   * 최신 확인 실패 · 시간 초과 (16초 예산)
   *
   * 다운로드 기록 · 최근 3건 중 성공 1건 (33%) · 평균 447 ms
   * 성공률 추세 · 이전 2건 50% → 최신 1건 100% (상승)
   * 최신 다운로드 실패 · 체크섬 파일 손상
   * </pre>
   */
  public static String summaryDialogBody(
      List<Record> checks, List<DownloadHistory.Record> downloads) {
    return summaryDialogBody(checks, downloads, null, null);
  }

  /**
   * v0.1.41(PayCal v0.6.8 · PadGuard v0.3.14 파리티): [기록 요약] 본문에 지금 선택된 확인·다운로드
   * 필터 상태 줄({@code 필터 선택: HTTP 5xx 1})을 각 기록 블록에 더하는 4인자 오버로드. 필터 인자가
   * null이면 기존 2인자 본문과 같다. 상태 줄은 {@link #filterStateLine}·
   * {@link DownloadHistory#filterStateLine}이 실제 적용 필터(effectiveFilter)로 만든다.
   */
  public static String summaryDialogBody(
      List<Record> checks, List<DownloadHistory.Record> downloads,
      String checkFilter, String downloadFilter) {
    StringBuilder sb = new StringBuilder();
    String checkSummary = summaryLine(checks);
    if (checkSummary.isEmpty()) {
      sb.append("확인 기록 · 없음");
    } else {
      sb.append("확인 기록 · ").append(checkSummary);
      String checkTrend = cleanLine(checkTrendLine(checks));
      if (!checkTrend.isEmpty()) sb.append("\n").append(checkTrend);
      // v0.1.41: 선택한 확인 필터 상태 줄 — 기록이 있을 때만.
      if (checkFilter != null) {
        String checkState = cleanLine(filterStateLine(checkFilter, checks));
        if (!checkState.isEmpty()) sb.append("\n").append(checkState);
      }
      Record fail = newestCheckFailure(checks);
      sb.append("\n최신 확인 실패 · ")
          .append(fail == null ? "없음" : cleanLine(checkFailureSummary(fail)));
      // v0.1.40(PayCal v0.6.7 · PadCTS v1.3.22 파리티): 확인 실패가 있을 때만 1건 이상인 분류만
      // 축약한 실패 분류 건수 줄을 덧붙인다(360dp · 1.15× 예산).
      if (failureCount(checks) > 0) {
        String checkClasses = cleanLine(summaryCategoryLine(checks));
        if (!checkClasses.isEmpty()) sb.append("\n확인 실패 분류 · ").append(checkClasses);
      }
    }
    sb.append("\n\n");
    String dlSummary = DownloadHistory.statsLine(downloads);
    if (dlSummary.isEmpty()) {
      sb.append("다운로드 기록 · 없음");
    } else {
      sb.append("다운로드 기록 · ").append(dlSummary);
      String dlTrend = cleanLine(DownloadHistory.trendLine(downloads));
      if (!dlTrend.isEmpty()) sb.append("\n").append(dlTrend);
      // v0.1.41: 선택한 다운로드 필터 상태 줄 — 기록이 있을 때만.
      if (downloadFilter != null) {
        String dlState = cleanLine(DownloadHistory.filterStateLine(downloadFilter, downloads));
        if (!dlState.isEmpty()) sb.append("\n").append(dlState);
      }
      String dlFail = DownloadHistory.newestFailureLabel(downloads);
      sb.append("\n최신 다운로드 실패 · ").append(dlFail.isEmpty() ? "없음" : cleanLine(dlFail));
      if (DownloadHistory.failureCount(downloads) > 0) {
        String dlClasses = cleanLine(DownloadHistory.summaryCategoryLine(downloads));
        if (!dlClasses.isEmpty()) sb.append("\n다운로드 실패 분류 · ").append(dlClasses);
      }
    }
    return sb.toString();
  }

  // ---------------------------------------------------------------- v0.1.32 진단 공유 템플릿

  /**
   * v0.1.32: [진단 공유]가 공유 앱을 열지 못해 클립보드로 대신할 때의 안내 — 복사했으면
   * {@code 공유 앱이 없어 복사했습니다}.
   */
  public static String shareFallbackMessage(boolean copied) {
    return copied ? "공유 앱이 없어 복사했습니다" : "공유 앱이 없고 진단 정보도 복사하지 못했습니다";
  }

  /** v0.1.32: 진단 공유 제목(EXTRA_SUBJECT) — {@code NextStop v0.1.32 진단}. 버전이 없으면 {@code ?}. */
  public static String diagShareSubject(String version) {
    String v = safeShareVersion(version);
    return "NextStop v" + (v.isEmpty() ? "?" : v) + " 진단";
  }

  /**
   * v0.1.32: 지금 선택된 필터 칩과 건수 한 줄 — {@code 필터 선택: 전체 5}. 기록이 없으면 빈 문자열.
   * 진단 보고서는 필터와 무관하게 전체 기록을 담고, 이 줄은 선택 상태만 알린다.
   */
  public static String filterStateLine(String filter, List<Record> records) {
    if (validCount(records) == 0) return "";
    // v0.1.41 감사(PadGuard v0.3.14 파리티): 화면이 실제로 쓰는 필터(effectiveFilter)를 적는다 —
    // 최근 10건 창에서 사라진 분류 필터가 "필터 선택: HTTP 5xx 0" 같은 유령 선택을 남기지 않는다.
    return "필터 선택: " + chipLabel(effectiveFilter(filter, records), records);
  }

  /**
   * v0.1.32: 진단 공유 본문 — 보고서 위에 머리말 한 줄({@code NextStop v0.1.32 업데이트 진단 ·
   * 필터 선택: 전체 5 · 최근 5건 중 성공 3건 (60%)})을 붙인다. 보고서가 비면 빈 문자열(빈 공유를\n   * 열지 않는다). 기록이 없으면 필터·요약 조각은 뺀다. 결과는 토큰·서명을 가진 보고서를 그대로 둔
   * 뒤 머리말만 정리한다.
   */
  public static String diagShareBody(String version, String report, String filter, List<Record> records) {
    return diagShareBody(version, report, filter, records, null);
  }

  /**
   * v0.1.37 (v0.1.37 후보 3 — 받기 통계 상세 · 진단 공유 확장): 다운로드 기록 통계(최근 성공률·
   * 평균 소요 ms, {@link DownloadHistory#statsLine})를 머리말에 덧붙이는 5인자 오버로드.
   * 보고서 본문에는 {@code download counts:} 줄(결과별 건수)과 {@code download stats:} 줄이 함께
   * 들어간다. 다운로드 기록이 없으면 4인자와 같은 머리말이다.
   */
  public static String diagShareBody(
      String version, String report, String filter, List<Record> records,
      List<DownloadHistory.Record> downloads) {
    String rep = report == null ? "" : report.trim();
    if (rep.isEmpty()) return "";
    String v = safeShareVersion(version);
    StringBuilder header =
        new StringBuilder(DiagnosticLog.clean("NextStop v" + (v.isEmpty() ? "?" : v) + " 업데이트 진단"));
    if (records != null && validCount(records) > 0) {
      // v0.1.41 감사: non-null 기록이 10건 창 밖에만 있어도 머리말 조각을 달던 any 루프를
      // validCount(최신 MAX_RECORDS건 창) 기준으로 맞춘다(filterStateLine·summaryLine과 같은 창).
      String fs = filterStateLine(filter, records);
      if (!fs.isEmpty()) header.append(" \u00b7 ").append(DiagnosticLog.clean(fs));
      String sum = summaryLine(records);
      if (!sum.isEmpty()) header.append(" \u00b7 ").append(DiagnosticLog.clean(sum));
    }
    if (downloads != null) {
      String dlStats = DownloadHistory.statsLine(downloads);
      if (!dlStats.isEmpty()) {
        header.append(" \u00b7 다운로드 ").append(DiagnosticLog.clean(dlStats));
      }
    }
    // v0.1.39(PayCal v0.6.6 · PadCTS v1.3.21 파리티): 머리말 둘째 줄에 다운로드 실패 분류별 건수와
    // 성공률 추세를 붙인다 — 다운로드 기록이 없으면 빈 문자열이라 4인자 머리말 그대로다.
    String dlLine = diagShareDownloadLine(downloads);
    if (!dlLine.isEmpty()) header.append('\n').append(DiagnosticLog.clean(dlLine));
    return header + "\n\n" + rep;
  }

  /**
   * v0.1.39(PayCal v0.6.6 · PadCTS v1.3.21 파리티): [진단 공유] 머리말 둘째 줄 —
   * {@code 다운로드 실패 분류: HTTP 403 1 · HTTP 5xx 1 · 시간 초과 0 · 오프라인 0 · 그 밖의 실패 0 · 성공률 추세 · 이전 2건 50% → 최신 1건 100% (상승)}.
   * 다운로드 기록이 없거나 유효한 기록이 없으면 ""이고, 실패가 없으면 {@code 실패 없음}이며
   * 추세는 기록이 2건 미만이면 생략한다.
   */
  public static String diagShareDownloadLine(List<DownloadHistory.Record> downloads) {
    String counts = DownloadHistory.categoryCountsLine(downloads);
    if (counts.isEmpty()) return "";
    String line = "다운로드 실패 분류: " + counts;
    String trend = DownloadHistory.trendLine(downloads);
    if (!trend.isEmpty()) line += " \u00b7 " + trend;
    return line;
  }

  /** v0.1.32: 공유 제목·머리말에 넣는 짧고 안전한 버전 문자열(24자 상한, 서로게이트 안전). */
  private static String safeShareVersion(String version) {
    String v = DiagnosticLog.clean(version == null ? "" : version.trim());
    if (v.length() > 24) {
      int end = 23;
      if (end > 0 && Character.isHighSurrogate(v.charAt(end - 1))) end--;
      v = v.substring(0, end).trim();
    }
    return v;
  }

  /** 저장된 이력 문자열을 최신 순 목록으로 읽는다. 손상된 값은 빈 목록. */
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
      Object okVal = m.get("ok");
      Object atVal = m.get("at");
      if (!(okVal instanceof Boolean) || !(atVal instanceof Long)) continue;
      long at = (Long) atVal;
      if (at <= 0L || at > BackupStamp.MAX_AT_MS) continue;
      boolean ok = (Boolean) okVal;
      Object errVal = m.get("error");
      String err = errVal instanceof String ? (String) errVal : "";
      // v0.1.30 (PadCTS v1.3.10 parity): the optional elapsed ms — strings, negative, fractional,
      // exponential (Double) or over-cap values read as 0 (no elapsed shown); old records without
      // "ms" stay valid.
      long elapsedMs = 0L;
      Object msVal = m.get("ms");
      if (msVal instanceof Long) elapsedMs = cleanElapsed((Long) msVal);
      // v0.1.32: the optional full failure detail (string only, cleaned + token-masked, 400 max);
      // an old record without "detail" or with a wrong-typed value falls back to the card error.
      Object detailVal = m.get("detail");
      String detail = !ok && detailVal instanceof String ? sanitizeDetail((String) detailVal) : "";
      out.add(new Record(ok, at, ok ? "" : sanitizeError(err), elapsedMs, detail));
    }
    return out;
  }

  /**
   * 새 확인 결과를 맨 앞에 넣어 최신 {@link #MAX_RECORDS}건으로 직렬화한다. 시각이 0 이하이거나
   * {@link BackupStamp#MAX_AT_MS} 밖인 새 기록은 버리고, 이전 이력이 손상됐으면 빈 이력에서 시작한다.
   */
  public static String append(String raw, boolean ok, long atMs, String error) {
    return append(raw, ok, atMs, error, 0L);
  }

  /**
   * v0.1.30 (PadCTS v1.3.10 패리티): 확인 소요 시간(ms)을 함께 저장하는 append — 정상 범위
   * (1..{@link #MAX_ELAPSED_MS})일 때만 JSON에 {@code "ms"}로 적고, 범위 밖이면 적지 않는다.
   */
  public static String append(String raw, boolean ok, long atMs, String error, long elapsedMs) {
    List<Record> prev = parse(raw);
    List<Record> all = new ArrayList<>(MAX_RECORDS);
    if (atMs > 0L && atMs <= BackupStamp.MAX_AT_MS) {
      // v0.1.32: the card error stays capped at 120 chars; the detail keeps up to 400 chars and
      // is stored only when it adds something over the card error.
      all.add(new Record(ok, atMs, ok ? "" : sanitizeError(error), elapsedMs,
          ok ? "" : sanitizeDetail(error)));
    }
    for (Record r : prev) {
      if (r == null) continue;
      if (all.size() >= MAX_RECORDS) break;
      all.add(r);
    }
    if (all.isEmpty()) return "";
    // v0.1.39(PayCal v0.6.6 · PadCTS v1.3.21 파리티): 정제 덕분에 10건이 상한 안에 넉넉히 들어가지만,
    // 예외적으로 저장 문자열 상한을 넘으면 오래된 기록부터 하나씩 떨어뜨린다(drop-oldest 가드) —
    // parse가 상한 초과를 손상으로 보고 이력 전체를 버리던 문제를 막는다.
    String json = toJson(all);
    while (json.length() > MAX_RAW_CHARS && all.size() > 1) {
      all.remove(all.size() - 1);
      json = toJson(all);
    }
    return json.length() <= MAX_RAW_CHARS ? json : "";
  }

  /** v0.1.39: 정제된 확인 기록 목록을 저장용 JSON 배열 문자열로 만든다(append의 직렬화 한 곳 — 테스트에서 직접 잰다). */
  static String toJson(List<Record> all) {
    StringBuilder b = new StringBuilder("[");
    for (int i = 0; i < all.size(); i++) {
      Record r = all.get(i);
      if (i > 0) b.append(',');
      b.append("{\"ok\":").append(r.ok).append(",\"at\":").append(r.atMs)
          .append(",\"error\":").append(quote(r.error));
      if (r.elapsedMs > 0L) b.append(",\"ms\":").append(r.elapsedMs);
      if (!r.ok && !r.detail.isEmpty() && !r.detail.equals(r.error)) {
        b.append(",\"detail\":").append(quote(r.detail));
      }
      b.append('}');
    }
    return b.append(']').toString();
  }

  /** JSON 문자열 하나 — 따옴표·역슬래시와 제어 문자를 이스케이프한다(정제된 사유라 제어 문자는 없다). */
  static String quote(String s) {
    if (s == null) return "\"\"";
    StringBuilder b = new StringBuilder(s.length() + 2);
    b.append('"');
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (c == '"' || c == '\\') b.append('\\').append(c);
      else if (c < 0x20 || c == 0x7F) b.append(String.format(Locale.ROOT, "\\u%04x", (int) c));
      else b.append(c);
    }
    return b.append('"').toString();
  }
}
