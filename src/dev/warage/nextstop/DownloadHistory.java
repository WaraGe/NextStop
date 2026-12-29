// SPDX-License-Identifier: GPL-3.0-only
// NextStop v0.1.33 — last three update-download outcomes (result · time · attempts · elapsed ms · reason), pure Java.
package dev.warage.nextstop;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * NextStop v0.1.33 (PadCTS v1.3.14 · PayCal v0.5.9 · SmoothOS v0.5.3 패리티): 앱 업데이트를
 * 내려받은 마지막 {@link #MAX_RECORDS}(3)건의 결과를 구조화해 보관한다.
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
 * 예외 없이 버리며 3건이 최악의 크기(따옴표 200자)여도 {@link #MAX_RAW_CHARS} 안에 왕복한다.
 * 성공/실패 필터({@link #FILTER_ALL} · {@link #FILTER_SUCCESS} · {@link #FILTER_FAILURE})와
 * 건수 배지({@link #chipLabel}) · 요약({@link #summaryLine}) · 빈 필터 문구({@link #emptyFilterText})를
 * 제공한다. 실패 분류는 {@link UpdateHistory#failureReason(String)}를 그대로 재사용한다.
 */
public final class DownloadHistory {
  private DownloadHistory() {}

  /** 카드·진단 보고서에 남기는 최대 기록 수(최근 3건). */
  public static final int MAX_RECORDS = 3;
  /** 저장된 이력 문자열의 최대 길이 — 넘으면 손상된 값으로 보고 읽지 않는다(3건 최악치 왕복). */
  public static final int MAX_RAW_CHARS = 6144;
  /** 한 기록에 남기는 파일 이름의 최대 글자 수(서로게이트 안전). */
  public static final int MAX_FILE_CHARS = 80;
  /** 한 기록에 남기는 취소·실패 원문의 최대 글자 수(서로게이트 안전). */
  public static final int MAX_DETAIL_CHARS = 200;
  /** 시도 횟수로 받아들이는 최대 값 — 넘거나 0 이하이면 기록하지 않는다. */
  public static final int MAX_ATTEMPTS = 10;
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

  /** 받기 이력 필터 칩 — 전체(알 수 없는 값도 전체로 본다). */
  public static final String FILTER_ALL = "all";
  /** 받기 이력 필터 칩 — 성공만. */
  public static final String FILTER_SUCCESS = "success";
  /** 받기 이력 필터 칩 — 실패(취소·저장 공간 부족·SHA·실패)만. */
  public static final String FILTER_FAILURE = "failure";

  /** 다운로드 결과 한 건. */
  public static final class Record {
    public final String result;
    public final long atMs;
    public final String file;
    public final String detail;
    public final int attempts;
    public final long elapsedMs;

    Record(
        String result, long atMs, String file, String detail, int attempts, long elapsedMs) {
      this.result = normalizeResult(result);
      this.atMs = atMs;
      this.file = cleanFile(file);
      this.detail = cleanDetail(detail);
      this.attempts = cleanAttempts(attempts);
      this.elapsedMs = cleanElapsed(elapsedMs);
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
    if ("update_sha_failed".equals(reasonKey)) return RESULT_SHA;
    String d = detail == null ? "" : detail.trim().toLowerCase(Locale.ROOT);
    if (d.equals("interrupted")) return RESULT_CANCELED;
    if (AppUpdater.isSpaceFailure(detail)) return RESULT_SPACE;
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

  /** 실패 원인 분류 — 저장 공간 부족 · SHA-256 검증 실패 · 분류된 사유 · 정제한 원문. 없으면 "". */
  public static String reason(Record rec) {
    if (rec == null) return "";
    if (RESULT_OK.equals(rec.result) || RESULT_CANCELED.equals(rec.result)) return "";
    if (RESULT_SPACE.equals(rec.result)) return "저장 공간 부족";
    if (RESULT_SHA.equals(rec.result)) return "SHA-256 검증 실패";
    String why = UpdateHistory.failureReason(rec.detail);
    if (!why.isEmpty()) return why;
    return rec.detail;
  }

  /** v0.1.33: 안전한 한 줄 파일 이름 — 정리·토큰 마스킹 후 80자 상한. */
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
   * 2,400 ms — HTTP 503}. null이면 "". 시각이 비면 시각을 생략한다.
   */
  public static String line(Record rec, String timeText) {
    if (rec == null) return "";
    String label = resultLabel(rec.result);
    if (label.isEmpty()) return "";
    String t = timeText == null ? "" : timeText.trim();
    StringBuilder sb = new StringBuilder();
    sb.append(label);
    if (!t.isEmpty()) sb.append(" · ").append(t);
    if (rec.attempts > 0) sb.append(" · 시도 ").append(rec.attempts).append("회");
    String el = elapsedText(rec.elapsedMs);
    if (!el.isEmpty()) sb.append(" · ").append(el);
    String why = reason(rec);
    if (!why.isEmpty()) sb.append(" \u2014 ").append(why);
    if (rec.ok() && !rec.file.isEmpty()) sb.append(" · ").append(rec.file);
    return sb.toString();
  }

  // ---------------------------------------------------------------- v0.1.33 필터 · 요약

  /** 알 수 없는 필터 값(null 포함)은 전체로 본다. */
  public static String normalizeFilter(String filter) {
    if (FILTER_SUCCESS.equals(filter)) return FILTER_SUCCESS;
    if (FILTER_FAILURE.equals(filter)) return FILTER_FAILURE;
    return FILTER_ALL;
  }

  /** 필터 칩 이름 — 전체 · 성공 · 실패. */
  public static String filterLabel(String filter) {
    String f = normalizeFilter(filter);
    if (FILTER_SUCCESS.equals(f)) return "성공";
    if (FILTER_FAILURE.equals(f)) return "실패";
    return "전체";
  }

  /** 필터(전체/성공/실패)에 맞는 기록만 원래 순서(최신 순)대로 돌려준다. */
  public static List<Record> filter(List<Record> source, String filter) {
    List<Record> out = new ArrayList<>();
    if (source == null) return Collections.unmodifiableList(out);
    String f = normalizeFilter(filter);
    for (Record r : source) {
      if (r == null) continue;
      if (FILTER_SUCCESS.equals(f) && !r.ok()) continue;
      if (FILTER_FAILURE.equals(f) && r.ok()) continue;
      out.add(r);
    }
    return Collections.unmodifiableList(out);
  }

  /** 필터에 맞는 기록 수 — null 목록·null 기록은 세지 않는다. */
  public static int count(List<Record> source, String filter) {
    if (source == null) return 0;
    String f = normalizeFilter(filter);
    int n = 0;
    for (Record r : source) {
      if (r == null) continue;
      if (FILTER_SUCCESS.equals(f) && !r.ok()) continue;
      if (FILTER_FAILURE.equals(f) && r.ok()) continue;
      n++;
    }
    return n;
  }

  /** 필터 칩 글자에 건수를 붙인다 — {@code 전체 3} · {@code 성공 2} · {@code 실패 1}. */
  public static String chipLabel(String filter, List<Record> history) {
    String f = normalizeFilter(filter);
    return filterLabel(f) + " " + count(history, f);
  }

  /** 필터에 맞는 기록이 없을 때의 한 줄(전체는 빈 문자열). */
  public static String emptyFilterText(String filter) {
    String f = normalizeFilter(filter);
    if (FILTER_SUCCESS.equals(f)) return "성공 기록이 없습니다.";
    if (FILTER_FAILURE.equals(f)) return "실패 기록이 없습니다.";
    return "";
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
      if (!(atVal instanceof Long)) continue;
      long at = (Long) atVal;
      if (at <= 0L || at > MAX_TIME_MS) continue;
      Object fileVal = m.get("file");
      Object detailVal = m.get("detail");
      int attempts = 0;
      Object attemptsVal = m.get("attempts");
      if (attemptsVal instanceof Long) {
        long a = (Long) attemptsVal;
        if (a > 0L && a <= MAX_ATTEMPTS) attempts = (int) a;
      }
      long elapsedMs = 0L;
      Object msVal = m.get("ms");
      if (msVal instanceof Long) elapsedMs = cleanElapsed((Long) msVal);
      out.add(
          new Record(
              result,
              at,
              fileVal instanceof String ? (String) fileVal : "",
              detailVal instanceof String ? (String) detailVal : "",
              attempts,
              elapsedMs));
    }
    return out;
  }

  /**
   * 새 다운로드 결과를 맨 앞에 넣고 최신 {@link #MAX_RECORDS}건으로 직렬화한다. 결과 코드가
   * 없거나(null/모름) 시각이 범위 밖이면 새 기록은 버리고 이전 기록만 다시 쓴다.
   */
  public static String append(
      String raw, String result, long atMs, String file, String detail, int attempts, long elapsedMs) {
    List<Record> prev = parse(raw);
    List<Record> all = new ArrayList<>(MAX_RECORDS);
    String res = normalizeResult(result);
    if (!res.isEmpty() && atMs > 0L && atMs <= MAX_TIME_MS) {
      all.add(new Record(res, atMs, file, detail, attempts, elapsedMs));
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
      b.append('}');
    }
    return b.append(']').toString();
  }

  /** 짧은 편의 append — 시도 횟수·경과 ms 없이(둘 다 모름). */
  public static String append(String raw, String result, long atMs, String file, String detail) {
    return append(raw, result, atMs, file, detail, 0, 0L);
  }
}
