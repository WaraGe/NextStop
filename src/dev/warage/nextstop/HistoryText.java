// SPDX-License-Identifier: GPL-3.0-only
// NextStop v0.1.14 — 최근 하차 알림 기록 문구(완료 시각·소요 시간 요약, 자정 넘김) · 순수 Java(Android 의존 없음).
package dev.warage.nextstop;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/**
 * v0.1.14: 최근 하차 알림 기록 카드에 보여 줄 문구를 만든다.
 *
 * <ul>
 *   <li>{@link #when(long, long, TimeZone)} — 완료 시각을 기기 시간대의 날짜 기준으로
 *       {@code 오늘 08:32} / {@code 어제 23:58} / {@code 12월 25일 18:40} / {@code 2025년 12월 31일 23:59}로 적는다.
 *       자정을 넘겨 완료된 탑승(12/27 23:58 시작 → 12/28 00:03 완료)은 '오늘 00:03'으로, 어제 것은 '어제 …'로
 *       정확히 나뉜다.</li>
 *   <li>{@link #duration(long)} — 소요 시간을 {@code 1분 미만} / {@code 약 18분} / {@code 약 1시간 5분}으로 적는다.
 *       0 이하면(노선 정보가 없는 단축어 기록 등) 빈 문자열(미상).</li>
 *   <li>{@link #line(HistoryEntry, long, TimeZone)} — {@code 1호선 · 오늘 08:32 · 약 18분}.</li>
 *   <li>{@link #summary(List, long, TimeZone)} — 접힌 카드의 한 줄 요약.</li>
 * </ul>
 *
 * <p>Android 의존이 없어 JVM 테스트가 자정·월말·연말 경계와 긴 라벨을 그대로 검증한다.
 */
public final class HistoryText {
  private HistoryText() {}

  /** 시각을 알 수 없을 때의 표기. */
  public static final String UNKNOWN_WHEN = "시각 미상";

  /** 기록이 하나도 없을 때의 안내 한 줄. */
  public static final String EMPTY_SUMMARY =
      "아직 하차 알림 기록이 없습니다 — 탑승을 시작해 하차 알림이 울리면 여기에 남습니다.";

  /** 완료 시각(atMs)을 지금(nowMs) 기준 날짜 문구 + 24시간제 HH:MM으로 적는다. */
  public static String when(long atMs, long nowMs, TimeZone tz) {
    if (atMs <= 0L) return UNKNOWN_WHEN;
    ZoneId zone = tz == null ? ZoneId.systemDefault() : tz.toZoneId();
    long safeAt = Math.min(RideBook.MAX_HISTORY_AT_MS, atMs);
    long safeNow = Math.max(0L, Math.min(RideBook.MAX_HISTORY_AT_MS, nowMs));
    ZonedDateTime t = Instant.ofEpochMilli(safeAt).atZone(zone);
    LocalDate date = t.toLocalDate();
    LocalDate today = Instant.ofEpochMilli(safeNow).atZone(zone).toLocalDate();
    String hm = String.format(Locale.US, "%02d:%02d", t.getHour(), t.getMinute());
    if (date.equals(today)) return "오늘 " + hm;
    if (date.equals(today.minusDays(1))) return "어제 " + hm;
    if (date.getYear() == today.getYear()) {
      return date.getMonthValue() + "월 " + date.getDayOfMonth() + "일 " + hm;
    }
    return date.getYear() + "년 " + date.getMonthValue() + "월 " + date.getDayOfMonth() + "일 " + hm;
  }

  /** 소요 시간(ms)을 사람이 읽는 요약으로. 0 이하(미상)면 빈 문자열. */
  public static String duration(long durationMs) {
    if (durationMs <= 0L) return "";
    long capped = Math.min(RideBook.MAX_HISTORY_DURATION_MS, durationMs);
    if (capped < 60000L) return "1분 미만";
    long mins = Math.round(capped / 60000.0);
    if (mins < 1L) mins = 1L;
    if (mins < 60L) return "약 " + mins + "분";
    long h = mins / 60L;
    long m = mins % 60L;
    return m == 0L ? "약 " + h + "시간" : "약 " + h + "시간 " + m + "분";
  }

  /** 노선명(있으면) · 완료 시각 · 소요 시간(있으면) 한 줄. */
  public static String line(RideBook.HistoryEntry e, long nowMs, TimeZone tz) {
    if (e == null) return "";
    StringBuilder sb = new StringBuilder();
    if (!e.lineName.isEmpty()) sb.append(e.lineName);
    String w = when(e.completedAt, nowMs, tz);
    if (sb.length() > 0) sb.append(" · ");
    sb.append(w);
    String d = duration(e.durationMs());
    if (!d.isEmpty()) sb.append(" · ").append(d);
    return sb.toString();
  }

  /** 접힌 카드의 한 줄 요약: "총 3건 · 최근 출근 · 1호선 · 오늘 08:32 · 약 18분". 기록이 없으면 안내. */
  public static String summary(List<RideBook.HistoryEntry> history, long nowMs, TimeZone tz) {
    if (history == null || history.isEmpty()) return EMPTY_SUMMARY;
    RideBook.HistoryEntry latest = history.get(0);
    return "총 " + history.size() + "건 · 최근 " + latest.label + " · " + line(latest, nowMs, tz);
  }

  /** TalkBack용 한 줄 설명: "기록 2 · 출근 · 1호선 · 오늘 08:32 · 약 18분". */
  public static String describe(int index, RideBook.HistoryEntry e, long nowMs, TimeZone tz) {
    return "기록 " + (index + 1) + " · " + (e == null ? "" : e.label) + " · "
        + line(e, nowMs, tz) + " · 삭제 버튼으로 이 기록을 지웁니다";
  }
}
