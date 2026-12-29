// SPDX-License-Identifier: GPL-3.0-only
// NextStop v0.1.31 — 업데이트 확인 결과 이력(성공/실패·시각·사유, 최신 5건)·토큰 마스킹·(16초 예산) 시간 초과 라벨·실패별 다음 행동 안내·전체/성공/실패 필터·건수 배지·최근 성공률 — 순수 Java(Android 의존 없음).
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
 *   <li>v0.1.29 (PadRemote v0.1.26 · PadFont v1.3.7 · SmoothOS v0.4.8 교차 패치): {@link #httpStatus(String)}은
 *       단어 경계의 {@code HTTP 400~599}만 읽고({@code myhttp 500} 거부), 실패 분류는 HTTP를
 *       오프라인·시간 초과보다 먼저 본다({@code HTTP 403 / timed out} → HTTP 403). 호스트 이름만
 *       남은 DNS 실패({@code api.github.com})는 GitHub 호스트가 실제로 있을 때만 오프라인으로
 *       본다(구분자만 있는 문자열은 오프라인이 아니다).</li>
 * </ul>
 */
public final class UpdateHistory {
  private UpdateHistory() {}

  /** 카드에 남기는 최대 기록 수(v0.1.31: 5줄 — PadCTS v1.3.11 · SmoothOS v0.5.0 교차 패치). */
  public static final int MAX_RECORDS = 5;
  /** 실패 사유 한 줄의 최대 글자 수(서로게이트 안전, 자르면 말줄임 …). */
  public static final int MAX_ERROR_CHARS = 120;
  /** 저장된 이력 문자열의 최대 길이 — 이보다 길면 손상된 값으로 보고 읽지 않는다. v0.1.31: 5건이 왕복하도록 8,192자. */
  public static final int MAX_RAW_CHARS = 8192;
  /** v0.1.30 (PadCTS v1.3.10 패리티): 확인 소요 시간으로 저장·표시할 수 있는 최대 ms(60초). */
  public static final long MAX_ELAPSED_MS = 60000L;

  /** v0.1.27: 오프라인(호스트 해석·연결 실패)일 때의 한 줄 다음 행동. */
  public static final String ACTION_OFFLINE =
      "인터넷 연결을 확인한 뒤 [업데이트 확인]을 다시 누르세요.";
  /** v0.1.27: HTTP 403(요청 한도·접근 거부)일 때의 한 줄 다음 행동. */
  public static final String ACTION_FORBIDDEN =
      "GitHub 요청 한도일 수 있습니다. 15분 뒤 다시 확인하거나 [릴리스 페이지 열기]를 누르세요.";
  /** v0.1.27: 시간 초과일 때의 한 줄 다음 행동. */
  public static final String ACTION_TIMEOUT =
      "네트워크가 느립니다. 연결을 확인한 뒤 [업데이트 확인]을 다시 누르세요.";

  /** v0.1.28: 확인 기록 필터 칩 — 전체. 알 수 없는 값도 전체로 본다. */
  public static final String FILTER_ALL = "all";
  /** v0.1.28: 확인 기록 필터 칩 — 성공한 확인만. */
  public static final String FILTER_SUCCESS = "success";
  /** v0.1.28: 확인 기록 필터 칩 — 실패한 확인만. */
  public static final String FILTER_FAILURE = "failure";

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

    Record(boolean ok, long atMs, String error) {
      this(ok, atMs, error, 0L);
    }

    /** v0.1.30: 확인 소요 시간(ms)을 함께 담은 기록. */
    Record(boolean ok, long atMs, String error, long elapsedMs) {
      this.ok = ok;
      this.atMs = atMs;
      this.error = error == null ? "" : error;
      this.elapsedMs = cleanElapsed(elapsedMs);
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
    if (raw == null) return "";
    String bounded = raw.length() > 4096 ? raw.substring(0, 4096) : raw;
    String clean = DiagnosticLog.clean(bounded);
    if (clean.isEmpty()) return "";
    String s = maskTokens(RouteCodec.stripLoneSurrogates(clean));
    if (s.length() > MAX_ERROR_CHARS) {
      int end = MAX_ERROR_CHARS - 1;
      if (end > 0 && Character.isHighSurrogate(s.charAt(end - 1))) end--;
      s = s.substring(0, end).trim() + "\u2026";
    }
    return s;
  }

  // ---- v0.1.31 (PadCTS v1.3.11 교차 패치): 실패 사유 토큰 마스킹

  /** GitHub 토큰(ghp_/gho_/ghu_/ghs_/ghr_/github_pat_) — 접두 뒤 토큰 전체를 가린다. */
  private static final Pattern GITHUB_TOKEN =
      Pattern.compile("(?i)\\b(gh[pousr]_|github_pat_)[A-Za-z0-9_]{8,}");
  /** "Authorization: Bearer x" / "authorization=token x" / "X-Api-Key: x" 헤더 값. */
  private static final Pattern AUTH_HEADER =
      Pattern.compile(
          "(?i)\\b((?:proxy-)?authorization\\s*[:=]\\s*|(?:x-api-key|x-auth-token)\\s*[:=]\\s*)"
              + "(?:(bearer|token|basic)\\s+)?(?:[A-Za-z0-9._~+/=-]{4,}|\\*{3})");
  /** 문장 어딘가의 "Bearer <token>"(이미 가린 "Bearer ***"는 그대로). */
  private static final Pattern BEARER =
      Pattern.compile("(?i)\\b(bearer)\\s+(?:[A-Za-z0-9._~+/=-]{8,}|\\*{3})");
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

  private static String maskQueryParams(String s) {
    Matcher m = QUERY_PARAM.matcher(s);
    StringBuffer sb = new StringBuffer();
    boolean changed = false;
    while (m.find()) {
      String name = m.group(3);
      if (sensitiveParamName(name)) {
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
      String why = failureReason(rec.error);
      if (why.isEmpty()) why = rec.error;
      if (!why.isEmpty()) sb.append(" \u2014 ").append(why);
    }
    return sb.toString();
  }

  /**
   * v0.1.27: 실패 사유(정제한 원문)에 맞는 한 줄 다음 행동. 오프라인 · HTTP 403 · 시간 초과만
   * 안내하고 다른 사유는 빈 문자열(카드에 별도 안내를 만들지 않는다).
   */
  public static String nextAction(String rawError) {
    String reason = failureReason(rawError);
    if ("오프라인".equals(reason)) return ACTION_OFFLINE;
    if (reason.startsWith("HTTP 403")) return ACTION_FORBIDDEN;
    if (reason.startsWith("시간 초과")) return ACTION_TIMEOUT;
    return "";
  }

  /** v0.1.27: 마지막 확인 결과가 실패일 때만 그 사유에 맞는 다음 행동을 돌려준다. */
  public static String nextAction(Record rec) {
    if (rec == null || rec.ok) return "";
    return nextAction(rec.error);
  }

  /** v0.1.28: 알 수 없는 필터 값(null 포함)은 전체로 본다. */
  public static String normalizeFilter(String filter) {
    if (FILTER_SUCCESS.equals(filter)) return FILTER_SUCCESS;
    if (FILTER_FAILURE.equals(filter)) return FILTER_FAILURE;
    return FILTER_ALL;
  }

  /** v0.1.28: 필터 칩 이름 — 전체 · 성공 · 실패. */
  public static String filterLabel(String filter) {
    String f = normalizeFilter(filter);
    if (FILTER_SUCCESS.equals(f)) return "성공";
    if (FILTER_FAILURE.equals(f)) return "실패";
    return "전체";
  }

  /**
   * v0.1.28: 필터(전체/성공/실패)에 맞는 기록만 원래 순서(최신 순)대로 돌려준다. null 목록·null 기록은
   * 건너뛰고, 알 수 없는 필터는 전체로 본다.
   */
  public static List<Record> filter(List<Record> source, String filter) {
    List<Record> out = new ArrayList<>();
    if (source == null) return Collections.unmodifiableList(out);
    String f = normalizeFilter(filter);
    for (Record r : source) {
      if (r == null) continue;
      if (FILTER_SUCCESS.equals(f) && !r.ok) continue;
      if (FILTER_FAILURE.equals(f) && r.ok) continue;
      out.add(r);
    }
    return Collections.unmodifiableList(out);
  }

  /** v0.1.28: 필터에 맞는 기록이 없을 때 카드에 보여 줄 한 줄(전체는 빈 문자열 — 카드가 따로 문구를 만들지 않는다). */
  public static String emptyFilterText(String filter) {
    String f = normalizeFilter(filter);
    if (FILTER_SUCCESS.equals(f)) return "성공 기록이 없습니다.";
    if (FILTER_FAILURE.equals(f)) return "실패 기록이 없습니다.";
    return "";
  }

  /**
   * v0.1.29: 필터(전체/성공/실패)에 맞는 기록 수 — null 목록·null 기록은 세지 않는다. 알 수 없는
   * 필터는 전체로 본다.
   */
  public static int count(List<Record> source, String filter) {
    if (source == null) return 0;
    String f = normalizeFilter(filter);
    int n = 0;
    for (Record r : source) {
      if (r == null) continue;
      if (FILTER_SUCCESS.equals(f) && !r.ok) continue;
      if (FILTER_FAILURE.equals(f) && r.ok) continue;
      n++;
    }
    return n;
  }

  /** v0.1.29: 필터 칩 글자에 건수를 붙인다 — {@code 전체 3} · {@code 성공 2} · {@code 실패 1}. */
  public static String chipLabel(String filter, List<Record> history) {
    String f = normalizeFilter(filter);
    return filterLabel(f) + " " + count(history, f);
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
      out.add(new Record(ok, at, ok ? "" : sanitizeError(err), elapsedMs));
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
      all.add(new Record(ok, atMs, ok ? "" : sanitizeError(error), elapsedMs));
    }
    for (Record r : prev) {
      if (r == null) continue;
      if (all.size() >= MAX_RECORDS) break;
      all.add(r);
    }
    if (all.isEmpty()) return "";
    StringBuilder b = new StringBuilder("[");
    for (int i = 0; i < all.size(); i++) {
      Record r = all.get(i);
      if (i > 0) b.append(',');
      b.append("{\"ok\":").append(r.ok).append(",\"at\":").append(r.atMs)
          .append(",\"error\":").append(quote(r.error));
      if (r.elapsedMs > 0L) b.append(",\"ms\":").append(r.elapsedMs);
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
