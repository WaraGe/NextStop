// SPDX-License-Identifier: GPL-3.0-only
// NextStop — 최근 탑승 · 즐겨찾기(고정) 지하철 구간 + 추천 프리셋 (순수 Java, Android 의존 없음).
package dev.warage.nextstop;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * v0.0.2: 지하철 탭 RIDE 맨 위 "빠른 시작" 카드의 데이터.
 *
 * <p>벤치마크(카카오지하철의 즐겨찾기 경로·지하철종결자의 빠른 검색/최근 검색·카카오버스 홈의
 * 즐겨찾기)처럼 자주 타는 구간을 한 번에 시작할 수 있게, 하차 알림을 시작할 때마다 그 구간을
 * "최근 탑승"에 기록하고 ★로 고정(즐겨찾기)할 수 있게 한다.
 *
 * <ul>
 *   <li>{@link #MAX_RECENT} — 고정하지 않은 최근 탑승은 최신 {@value #MAX_RECENT}개만 남긴다.
 *   <li>{@link #MAX_PINNED} — 고정한 즐겨찾기는 최신 {@value #MAX_PINNED}개까지.
 *   <li>{@link #presets()} — 기록이 없을 때 보여 줄 추천 프리셋(노포↔양산중앙·서면↔노포·서면↔해운대).
 *       노선 id와 역 이름으로 저장하므로 노선 데이터가 바뀌어도 깨지지 않고, 없는 역이면 조용히 건너뛴다.
 * </ul>
 *
 * <p>저장 형식은 줄 하나에 구간 하나: {@code lineId|from|to|pinned|lastAt} (값은 퍼센트 인코딩).
 * 깨진 줄은 건너뛰고, 저장소가 비정상 텍스트로 덮여 해석할 수 없으면 원문을 백업 키
 * ({@link #BACKUP_KEY})에 보관한 뒤 빈 목록으로 시작한다. 저장소 입출력 예외는 밖으로 던지지 않는다.
 *
 * <p>v0.0.4: 즐겨찾기·최근 탑승 구간에 사용자가 붙인 **별칭**(예: "출근길")을 별도 키
 * ({@link #ALIAS_KEY}, 줄당 {@code lineId|from|to|alias} 4필드)에 보관한다. 구간 저장 형식(5필드)은
 * 그대로라 v0.0.3 이전 저장과 완전히 호환된다. 별칭은 최대 {@value #MAX_ALIAS}글자, 최대
 * {@link #MAX_ALIASES}개이며, 빈 별칭을 넣으면 지운다.
 */
public final class RideBook {
  /** 영속화 백엔드(RouteStore와 같은 모양). */
  public interface Storage {
    String get(String key);
    void put(String key, String value);
  }

  public static final String KEY = "rides_v1";
  public static final String BACKUP_KEY = "rides_v1_backup";
  /** v0.0.4: 구간 별칭 저장 키(줄당 lineId|from|to|alias 4필드). */
  public static final String ALIAS_KEY = "rides_v1_alias";
  /** v0.0.5: 해석할 수 없는 별칭 원문을 덮어쓰기 전에 보관하는 백업 키. */
  public static final String ALIAS_BACKUP_KEY = "rides_v1_alias_backup";
  public static final int MAX_RECENT = 4;
  public static final int MAX_PINNED = 4;
  /** 별칭 최대 글자 수(코드 포인트 기준). */
  public static final int MAX_ALIAS = 16;
  /** 보관하는 별칭 최대 개수(초과하면 가장 오래전에 넣은 별칭부터 정리). */
  public static final int MAX_ALIASES = 16;

  // ---------------------------------------------------------------- v0.1.14 최근 하차 알림 기록

  /** v0.1.14: 완료된 하차 알림 기록 저장 키(줄당 7필드, 최신이 앞). */
  public static final String HISTORY_KEY = "ride_history_v1";
  /** v0.1.14: 해석할 수 없는 기록 원문을 덮어쓰기 전에 보관하는 백업 키. */
  public static final String HISTORY_BACKUP_KEY = "ride_history_v1_backup";
  /** v0.1.14: 진행 중인 탑승의 시작 정보 저장 키(하나만, 완료·취소 때 지운다). */
  public static final String PENDING_KEY = "ride_history_pending";
  /** v0.1.14: 보관하는 최근 하차 기록 최대 개수. */
  public static final int MAX_HISTORY = 10;
  /** v0.1.14: 기록 제목(라벨) 최대 글자 수(코드 포인트). */
  public static final int MAX_HISTORY_LABEL = 60;
  /** v0.1.14: 기록 노선명 최대 글자 수(코드 포인트). */
  public static final int MAX_HISTORY_LINE = 24;
  /** v0.1.14: 기록 시각 상한 — UTC+14에서도 9999-12-31 23:59(BackupStamp.MAX_AT_MS와 같은 값). */
  public static final long MAX_HISTORY_AT_MS = 253402300799999L;
  /** v0.1.14: 소요 시간 상한(24시간) — 이보다 긴 시작~완료 간격은 기록하지 않는다. */
  public static final long MAX_HISTORY_DURATION_MS = 24L * 60L * 60L * 1000L;
  /** v0.1.14: 시작 정보(PENDING_KEY)를 유효한 탑승으로 보는 최대 나이(12시간). */
  public static final long PENDING_MAX_AGE_MS = 12L * 60L * 60L * 1000L;

  /**
   * v0.1.14: 완료된 하차 알림 기록 한 건.
   *
   * <p>지하철 구간이면 {@code lineId}·{@code from}·{@code to}가 유효한 역이고, 단축어 웹훅처럼
   * 노선 정보가 없는 알림은 셋이 모두 비어 있으며 {@code label}(하차 지점 이름)만 있다.
   * {@code lineName}은 노선 짧은 이름(예: {@code 1호선}) 또는 출처(예: {@code iPhone 단축어})의 스냅샷,
   * {@code label}은 별칭이 있으면 별칭, 없으면 {@code 승차역 → 하차역} 제목의 스냅샷이다.
   * {@code startedAt}은 탑승 시작 시각, {@code completedAt}은 하차 알림이 울린 시각이며, 소요 시간은
   * 두 시각의 차이로만 계산한다({@link #durationMs()}). 노선 정보가 없는 기록은 시작 시각을 알 수 없어
   * {@code startedAt == completedAt}(소요 시간 0 = 미상)이다.
   */
  public static final class HistoryEntry {
    public final String lineId;
    public final String from;
    public final String to;
    public final String lineName;
    public final String label;
    public final long startedAt;
    public final long completedAt;

    public HistoryEntry(
        String lineId, String from, String to, String lineName, String label, long startedAt, long completedAt) {
      MetroData.Line line = MetroData.line(lineId == null ? null : lineId.trim());
      String lid = line == null ? sanitizeHistoryText(lineId, MAX_HISTORY_LINE) : line.id;
      String f = sanitizeHistoryText(from, MAX_HISTORY_LABEL);
      String t = sanitizeHistoryText(to, MAX_HISTORY_LABEL);
      this.lineId = lid;
      this.from = lid.isEmpty() ? "" : f;
      this.to = lid.isEmpty() ? "" : t;
      this.lineName = sanitizeHistoryText(lineName, MAX_HISTORY_LINE);
      String lbl = sanitizeHistoryText(label, MAX_HISTORY_LABEL);
      if (lbl.isEmpty() && !this.from.isEmpty() && !this.to.isEmpty()) lbl = this.from + " → " + this.to;
      this.label = lbl;
      this.startedAt = Math.max(0L, Math.min(MAX_HISTORY_AT_MS, startedAt));
      this.completedAt = Math.max(0L, Math.min(MAX_HISTORY_AT_MS, completedAt));
    }

    /** 노선·역이 유효한 지하철 구간인지. */
    public boolean subway() {
      MetroData.Line line = MetroData.line(lineId);
      if (line == null || from.isEmpty() || to.isEmpty() || from.equals(to)) return false;
      return line.indexOf(from) >= 0 && line.indexOf(to) >= 0;
    }

    /** 노선 정보가 없는 일반(단축어·출처) 기록인지. */
    public boolean generic() {
      return lineId.isEmpty() && from.isEmpty() && to.isEmpty() && !label.isEmpty();
    }

    /** 기록으로 유효한지: 완료 시각 1 이상, 시작 ≤ 완료, 라벨 비지 않음, 지하철 구간이면 역이 유효. */
    public boolean valid() {
      if (completedAt < 1L || startedAt < 0L || startedAt > completedAt) return false;
      if (label.isEmpty() || lineName.isEmpty()) return false;
      if (lineId.isEmpty() && from.isEmpty() && to.isEmpty()) return true;
      return subway();
    }

    /** 소요 시간(ms) — 시작 시각을 알 때만. 노선 정보가 없는 기록·시계 역행은 0(미상). */
    public long durationMs() {
      if (startedAt <= 0L || completedAt <= startedAt) return 0L;
      return Math.min(MAX_HISTORY_DURATION_MS, completedAt - startedAt);
    }

    /** 같은 기록인지 판단하는 키(노선·역·라벨·완료 시각·노선명). */
    public String key() {
      return lineId + "\u0000" + from + "\u0000" + to + "\u0000" + lineName + "\u0000" + label + "\u0000" + completedAt;
    }

    /** 기록 제목 — 라벨(별칭 또는 승차 → 하차) 또는 하차 지점 이름. */
    public String title() {
      return label;
    }
  }

  /** 기록 문구용 한 줄 텍스트: 제어 문자·줄 구분자는 공백, 짝 없는 서로게이트는 버리고, 코드 포인트 상한. */
  public static String sanitizeHistoryText(String raw, int maxCodePoints) {
    if (raw == null || raw.isEmpty()) return "";
    StringBuilder clean = new StringBuilder(raw.length());
    for (int i = 0; i < raw.length(); ) {
      char ch = raw.charAt(i);
      if (Character.isHighSurrogate(ch)) {
        if (i + 1 < raw.length() && Character.isLowSurrogate(raw.charAt(i + 1))) {
          clean.append(ch).append(raw.charAt(i + 1));
          i += 2;
        } else {
          i++;
        }
        continue;
      }
      if (Character.isLowSurrogate(ch)) {
        i++;
        continue;
      }
      int cp = ch;
      i++;
      if (cp == '\n' || cp == '\r' || cp == '\t' || cp == 0x2028 || cp == 0x2029) cp = ' ';
      if (Character.isISOControl(cp)) continue;
      clean.append((char) cp);
    }
    String trimmed = clean.toString().trim();
    StringBuilder sb = new StringBuilder();
    int count = 0;
    int max = Math.max(1, maxCodePoints);
    for (int i = 0; i < trimmed.length() && count < max; ) {
      int cp = trimmed.codePointAt(i);
      i += Character.charCount(cp);
      sb.appendCodePoint(cp);
      count++;
    }
    return sb.toString().trim();
  }

  /** v0.0.6: 구간 별칭 한 개(백업 JSON 내보내기용). */
  public static final class AliasEntry {
    public final String lineId;
    public final String from;
    public final String to;
    public final String alias;

    public AliasEntry(String lineId, String from, String to, String alias) {
      this.lineId = lineId == null ? "" : lineId;
      this.from = from == null ? "" : from;
      this.to = to == null ? "" : to;
      this.alias = alias == null ? "" : alias;
    }
  }

  /** 저장된 지하철 구간 한 개. */
  public static final class Ride {
    public final String lineId;
    public final String from;
    public final String to;
    public final boolean pinned;
    public final long lastAt;

    public Ride(String lineId, String from, String to, boolean pinned, long lastAt) {
      MetroData.Line line = MetroData.line(lineId == null ? null : lineId.trim());
      this.lineId = line == null ? "" : line.id;
      this.from = from == null ? "" : from.trim();
      this.to = to == null ? "" : to.trim();
      this.pinned = pinned;
      this.lastAt = Math.max(0L, lastAt);
    }

    public String key() {
      return lineId + "\u0000" + from + "\u0000" + to;
    }

    /** 노선이 있고 두 역이 모두 그 노선에 있으며 서로 다른 역인지. */
    public boolean valid() {
      MetroData.Line line = MetroData.line(lineId);
      if (line == null || from.isEmpty() || to.isEmpty() || from.equals(to)) return false;
      return line.indexOf(from) >= 0 && line.indexOf(to) >= 0;
    }

    public MetroData.Line line() {
      return MetroData.line(lineId);
    }

    public int fromIndex() {
      MetroData.Line l = line();
      return l == null ? -1 : l.indexOf(from);
    }

    public int toIndex() {
      MetroData.Line l = line();
      return l == null ? -1 : l.indexOf(to);
    }

    /** 같은 구간의 반대 방향(출발 ↔ 도착). 저장하지는 않는다. */
    public Ride reverse() {
      return new Ride(lineId, to, from, false, lastAt);
    }

    public String title() {
      return from + " → " + to;
    }
  }

  private final Storage storage;
  private final List<Ride> rides = new ArrayList<>();
  /** 구간 키(Ride.key()) → 별칭. 삽입 순서를 유지해 상한을 넘으면 오래된 것부터 정리한다. */
  private final Map<String, String> aliases = new LinkedHashMap<>();
  /** v0.1.14: 최근 하차 알림 기록(최신이 앞, 최대 MAX_HISTORY개). */
  private final List<HistoryEntry> history = new ArrayList<>();
  /** v0.1.14: 진행 중인 탑승의 시작 정보(완료·취소하면 비운다). */
  private HistoryEntry pendingInfo;

  public RideBook(Storage storage) {
    this.storage = storage;
    load();
  }

  // ---------------------------------------------------------------- presets

  /**
   * 기록이 없을 때 보여 줄 추천 프리셋 3개(한 방향; 반대 방향은 ↔ 버튼이 만든다).
   * 노포→양산중앙은 2026-12-31 개통 예정인 양산선, 서면↔노포는 1호선, 서면↔해운대는 2호선.
   */
  public static List<Ride> presets() {
    List<Ride> out = new ArrayList<>();
    out.add(new Ride("yangsan", "노포", "양산중앙", false, 0L));
    out.add(new Ride("1", "서면", "노포", false, 0L));
    out.add(new Ride("2", "서면", "해운대", false, 0L));
    return Collections.unmodifiableList(out);
  }

  // ---------------------------------------------------------------- persistence

  private void load() {
    rides.clear();
    String raw = null;
    try {
      raw = storage == null ? null : storage.get(KEY);
    } catch (RuntimeException ignored) {
    }
    Map<String, Ride> unique = new LinkedHashMap<>();
    for (String line : decodeLines(raw)) {
      Ride r = parseLine(line);
      if (r == null || !r.valid()) continue;
      Ride prev = unique.get(r.key());
      if (prev == null) {
        unique.put(r.key(), r);
      } else if (r.pinned != prev.pinned || r.lastAt > prev.lastAt) {
        unique.put(r.key(), new Ride(prev.lineId, prev.from, prev.to, prev.pinned || r.pinned, Math.max(prev.lastAt, r.lastAt)));
      }
    }
    rides.addAll(unique.values());
    trim();
    // v0.1.4: BOM(U+FEFF)만 있는 저장값은 공백과 같이 빈 값으로 본다 — 손상 원문으로 보관하지 않는다.
    if (raw != null && !BackupFiles.isBlankIgnoringBom(raw) && rides.isEmpty()) {
      // 해석할 수 없는 원문은 덮어쓰기 전에 백업해 둔다.
      try {
        if (storage != null) storage.put(BACKUP_KEY, raw);
      } catch (RuntimeException ignored) {
      }
    }
    loadAliases();
    loadHistory();
    loadPending();
  }

  // ---------------------------------------------------------------- v0.1.14 alight history

  private void loadHistory() {
    history.clear();
    String raw = null;
    try {
      raw = storage == null ? null : storage.get(HISTORY_KEY);
    } catch (RuntimeException ignored) {
    }
    if (raw == null || raw.isEmpty()) return;
    int parsed = 0;
    for (String line : decodeLines(raw)) {
      HistoryEntry e = parseHistoryLine(line);
      if (e == null) continue;
      if (findHistory(e.key()) != null) continue;
      history.add(e);
      parsed++;
    }
    sortHistory();
    trimHistory();
    if (parsed == 0 && !BackupFiles.isBlankIgnoringBom(raw)) {
      try {
        if (storage != null) storage.put(HISTORY_BACKUP_KEY, raw);
      } catch (RuntimeException ignored) {
      }
    }
  }

  private void loadPending() {
    pendingInfo = null;
    String raw = null;
    try {
      raw = storage == null ? null : storage.get(PENDING_KEY);
    } catch (RuntimeException ignored) {
    }
    if (raw == null || raw.isEmpty()) return;
    pendingInfo = parsePendingLine(raw);
  }

  private void sortHistory() {
    Collections.sort(
        history,
        (a, b) -> {
          if (a.completedAt != b.completedAt) return Long.compare(b.completedAt, a.completedAt);
          int c = a.label.compareTo(b.label);
          return c != 0 ? c : a.key().compareTo(b.key());
        });
  }

  private void trimHistory() {
    while (history.size() > MAX_HISTORY) {
      history.remove(history.size() - 1);
    }
  }

  private HistoryEntry findHistory(String key) {
    for (HistoryEntry e : history) if (e.key().equals(key)) return e;
    return null;
  }

  private static HistoryEntry parseHistoryLine(String line) {
    if (line == null) return null;
    String s = line.trim();
    if (s.isEmpty()) return null;
    String[] p = s.split("\\|", -1);
    // 줄당 정확히 7필드: lineId|from|to|lineName|label|startedAt|completedAt
    if (p.length != 7) return null;
    try {
      Long started = RouteCodec.parseAsciiLong(p[5]);
      Long completed = RouteCodec.parseAsciiLong(p[6]);
      if (started == null || completed == null) return null;
      HistoryEntry e = new HistoryEntry(
          RouteCodec.dec(p[0]), RouteCodec.dec(p[1]), RouteCodec.dec(p[2]), RouteCodec.dec(p[3]),
          RouteCodec.dec(p[4]), started.longValue(), completed.longValue());
      return e.valid() ? e : null;
    } catch (RuntimeException ignored) {
      return null;
    }
  }

  private static HistoryEntry parsePendingLine(String raw) {
    if (raw == null) return null;
    String s = raw.trim();
    if (s.isEmpty() || s.indexOf('\n') >= 0) return null;
    String[] p = s.split("\\|", -1);
    // 진행 중 정보: lineId|from|to|lineName|label|startedAt (6필드)
    if (p.length != 6) return null;
    try {
      Long started = RouteCodec.parseAsciiLong(p[5]);
      if (started == null) return null;
      long t = started.longValue();
      if (t < 1L || t > MAX_HISTORY_AT_MS) return null;
      HistoryEntry e = new HistoryEntry(
          RouteCodec.dec(p[0]), RouteCodec.dec(p[1]), RouteCodec.dec(p[2]), RouteCodec.dec(p[3]),
          RouteCodec.dec(p[4]), t, t);
      return e.valid() ? e : null;
    } catch (RuntimeException ignored) {
      return null;
    }
  }

  private void persistHistory() {
    StringBuilder sb = new StringBuilder();
    for (HistoryEntry e : history) {
      if (sb.length() > 0) sb.append('\n');
      sb.append(RouteCodec.enc(e.lineId)).append('|')
          .append(RouteCodec.enc(e.from)).append('|')
          .append(RouteCodec.enc(e.to)).append('|')
          .append(RouteCodec.enc(e.lineName)).append('|')
          .append(RouteCodec.enc(e.label)).append('|')
          .append(e.startedAt).append('|')
          .append(e.completedAt);
    }
    try {
      if (storage != null) storage.put(HISTORY_KEY, sb.toString());
    } catch (RuntimeException ignored) {
    }
  }

  private void persistPending() {
    String value = "";
    HistoryEntry p = pendingInfo;
    if (p != null) {
      value = RouteCodec.enc(p.lineId) + "|" + RouteCodec.enc(p.from) + "|" + RouteCodec.enc(p.to) + "|"
          + RouteCodec.enc(p.lineName) + "|" + RouteCodec.enc(p.label) + "|" + p.startedAt;
    }
    try {
      if (storage != null) storage.put(PENDING_KEY, value);
    } catch (RuntimeException ignored) {
    }
  }

  /** v0.1.14: 최근 하차 기록만 저장소에서 다시 읽는다 — 서비스(NextStopService)가 알림 때 기록을 남긴 뒤 화면이 갱신할 때 쓴다. */
  public void reloadHistory() {
    loadHistory();
    loadPending();
  }

  /** v0.1.14: 최근 하차 알림 기록(최신이 앞, 최대 {@value #MAX_HISTORY}건). 읽기 전용 사본. */
  public List<HistoryEntry> history() {
    return Collections.unmodifiableList(new ArrayList<>(history));
  }

  /** v0.1.14: 보관 중인 최근 하차 기록 수. */
  public int historyCount() {
    return history.size();
  }

  /** v0.1.14: 마지막으로 백업된 해석 불가 기록 원문(진단·테스트용). */
  public String historyBackupRaw() {
    try {
      return storage == null ? null : storage.get(HISTORY_BACKUP_KEY);
    } catch (RuntimeException e) {
      return null;
    }
  }

  /** v0.1.14: 진행 중인 탑승의 시작 정보(없으면 null). */
  public HistoryEntry pendingRide() {
    return pendingInfo;
  }

  /**
   * v0.1.14: 하차 카운트다운을 시작할 때 구간·시작 시각을 기억한다. 하차 알림이 울리면
   * {@link #completeRide(long, String, String)}가 이 정보로 기록을 완성한다. 유효하지 않은 값이면
   * 기억하지 않고 비운다.
   *
   * <p>지하철: {@code lineId}·{@code from}·{@code to}가 유효한 구간, {@code lineName}=노선 짧은 이름,
   * {@code label}=별칭 또는 {@code 승차 → 하차}. 버스: 노선 정보 없이 {@code lineName}=노선 배지,
   * {@code label}={@code 승차 → 하차}.
   */
  public boolean beginRide(
      String lineId, String from, String to, String lineName, String label, long startedAt) {
    long t = Math.max(1L, Math.min(MAX_HISTORY_AT_MS, startedAt));
    HistoryEntry candidate = new HistoryEntry(lineId, from, to, lineName, label, t, t);
    if (!candidate.valid()) {
      pendingInfo = null;
      persistPending();
      return false;
    }
    pendingInfo = candidate;
    persistPending();
    return true;
  }

  /** v0.1.14: 진행 중인 탑승 정보를 버린다(알림 취소·도착 뒤 기록하지 않을 때). */
  public void cancelPendingRide() {
    if (pendingInfo == null) return;
    pendingInfo = null;
    persistPending();
  }

  /**
   * v0.1.14: 하차 알림이 울렸을 때 기록을 완성한다.
   *
   * <p>진행 중인 탑승 정보가 있고 시작 시각이 12시간 이내(시계 역행 아님)면 그 구간·제목·노선명으로,
   * 없으면 방송으로 받은 {@code fallbackLabel}(하차 지점 이름)·{@code fallbackLineName}(출처)으로
   * 노선 정보 없는 기록을 남긴다. 어느 쪽이든 시작 정보는 지우고, 최신 순 최대 {@value #MAX_HISTORY}건만
   * 남기며 저장한다. 기록을 만들 수 없으면 null.
   */
  public HistoryEntry completeRide(long completedAt, String fallbackLabel, String fallbackLineName) {
    long now = Math.max(1L, Math.min(MAX_HISTORY_AT_MS, completedAt));
    HistoryEntry entry = null;
    HistoryEntry p = pendingInfo;
    if (p != null && p.startedAt >= 1L && now >= p.startedAt && now - p.startedAt <= PENDING_MAX_AGE_MS) {
      HistoryEntry done = new HistoryEntry(p.lineId, p.from, p.to, p.lineName, p.label, p.startedAt, now);
      if (done.valid()) entry = done;
    }
    if (entry == null) {
      String lbl = sanitizeHistoryText(fallbackLabel, MAX_HISTORY_LABEL);
      if (lbl.isEmpty()) lbl = "하차 알림";
      String nm = sanitizeHistoryText(fallbackLineName, MAX_HISTORY_LINE);
      if (nm.isEmpty()) nm = "알림";
      HistoryEntry generic = new HistoryEntry("", "", "", nm, lbl, now, now);
      if (generic.valid()) entry = generic;
    }
    pendingInfo = null;
    persistPending();
    if (entry == null) return null;
    addHistoryEntry(entry);
    return findHistory(entry.key());
  }

  /**
   * v0.1.14: 진행 중인 탑승 정보를 건드리지 않고 노선 정보가 없는 하차 알림 기록을 남긴다
   * (iPhone 단축어 웹훅처럼 카운트다운 밖에서 울린 하차 알림).
   */
  public HistoryEntry recordExternalAlert(String label, String lineName, long completedAt) {
    long now = Math.max(1L, Math.min(MAX_HISTORY_AT_MS, completedAt));
    String lbl = sanitizeHistoryText(label, MAX_HISTORY_LABEL);
    if (lbl.isEmpty()) lbl = "하차 알림";
    String nm = sanitizeHistoryText(lineName, MAX_HISTORY_LINE);
    if (nm.isEmpty()) nm = "알림";
    HistoryEntry e = new HistoryEntry("", "", "", nm, lbl, now, now);
    if (!e.valid()) return null;
    addHistoryEntry(e);
    return findHistory(e.key());
  }

  private void addHistoryEntry(HistoryEntry entry) {
    if (findHistory(entry.key()) == null) history.add(entry);
    sortHistory();
    trimHistory();
    persistHistory();
  }

  /** v0.1.14: 최근 하차 기록 한 건을 지운다(최신이 0번). 범위 밖이면 false. */
  public boolean removeHistoryAt(int index) {
    if (index < 0 || index >= history.size()) return false;
    history.remove(index);
    persistHistory();
    return true;
  }

  /** v0.1.14: 최근 하차 기록을 모두 지운다(로컬 기록만, 백업·노선과 무관). */
  public void clearHistory() {
    if (history.isEmpty()) return;
    history.clear();
    persistHistory();
  }

  /**
   * v0.1.14: 백업에서 읽은 하차 기록을 반영한다. 유효하지 않으면 false. 같은 기록이 이미 있으면
   * 중복 추가하지 않고 true. 최신 순 상한 밖으로 밀리면 false(반영되지 않음).
   */
  public boolean importHistory(
      String lineId, String from, String to, String lineName, String label, long startedAt, long completedAt) {
    HistoryEntry candidate = new HistoryEntry(lineId, from, to, lineName, label, startedAt, completedAt);
    if (!candidate.valid()) return false;
    if (findHistory(candidate.key()) != null) return true;
    history.add(candidate);
    sortHistory();
    trimHistory();
    persistHistory();
    return findHistory(candidate.key()) != null;
  }

  // ---------------------------------------------------------------- v0.0.4 aliases

  private void loadAliases() {
    aliases.clear();
    String raw = null;
    try {
      raw = storage == null ? null : storage.get(ALIAS_KEY);
    } catch (RuntimeException ignored) {
    }
    if (raw == null || raw.isEmpty()) return;
    int parsed = 0;
    for (String line : decodeLines(raw)) {
      String s = line == null ? "" : line.trim();
      if (s.isEmpty()) continue;
      String[] p = s.split("\\|", -1);
      if (p.length != 4) continue; // lineId|from|to|alias 정확히 4필드
      try {
        String lineId = RouteCodec.dec(p[0]);
        String from = RouteCodec.dec(p[1]).trim();
        String to = RouteCodec.dec(p[2]).trim();
        String alias = sanitizeAlias(RouteCodec.dec(p[3]));
        Ride candidate = new Ride(lineId, from, to, false, 0L);
        if (!candidate.valid() || alias.isEmpty()) continue;
        aliases.put(candidate.key(), alias);
        parsed++;
      } catch (RuntimeException ignored) {
      }
    }
    // v0.0.6: 저장소가 손상·복제되어 상한(16개)을 넘는 별칭이 들어 있어도 가장 최근 것 16개만 남긴다.
    // (파일 순서 = 오래된 것 → 최신. setAlias가 상한을 넘으면 앞(오래된 것)부터 지우는 것과 같은 규칙.)
    while (aliases.size() > MAX_ALIASES) {
      Iterator<String> it = aliases.keySet().iterator();
      if (!it.hasNext()) break;
      it.next();
      it.remove();
    }
    if (parsed == 0 && !BackupFiles.isBlankIgnoringBom(raw)) {
      // v0.0.5: 알 수 있는 별칭이 하나도 없는 원문은 덮어쓰기 전에 백업해 둔다(구간 기록의 rides_v1_backup과 같은 규칙).
      try {
        if (storage != null) storage.put(ALIAS_BACKUP_KEY, raw);
      } catch (RuntimeException ignored) {
      }
    }
  }

  /** v0.0.6: 보관 중인 별칭 전체(오래된 것 → 최신 순, 백업 내보내기용). */
  public List<AliasEntry> aliases() {
    List<AliasEntry> out = new ArrayList<>();
    for (Map.Entry<String, String> e : aliases.entrySet()) {
      String[] k = e.getKey().split("\u0000", -1);
      if (k.length != 3) continue;
      out.add(new AliasEntry(k[0], k[1], k[2], e.getValue()));
    }
    return Collections.unmodifiableList(out);
  }

  /** v0.0.6: 보관 중인 별칭 개수. */
  public int aliasCount() {
    return aliases.size();
  }

  /** 마지막으로 백업된 손상 별칭 원문(진단·테스트용). 없으면 null. */
  public String aliasBackupRaw() {
    try {
      return storage == null ? null : storage.get(ALIAS_BACKUP_KEY);
    } catch (RuntimeException e) {
      return null;
    }
  }

  /**
   * 별칭을 공백·줄바꿈 정리 후 최대 {@link #MAX_ALIAS}코드 포인트로 다듬는다. 없으면 "".
   * v0.0.5: 앞뒤 공백을 먼저 자른 뒤 길이를 제한하고(예전에는 " 출근길…"의 앞 공백이 16글자
   * 예산을 먹었다), 짝이 없는 서로게이트는 버려 UTF-8 저장이 깨지지 않게 한다.
   */
  public static String sanitizeAlias(String raw) {
    if (raw == null) return "";
    StringBuilder full = new StringBuilder();
    for (int i = 0; i < raw.length(); ) {
      char ch = raw.charAt(i);
      if (Character.isHighSurrogate(ch)) {
        if (i + 1 < raw.length() && Character.isLowSurrogate(raw.charAt(i + 1))) {
          full.append(ch).append(raw.charAt(i + 1));
          i += 2;
          continue;
        }
        i++;
        continue;
      }
      if (Character.isLowSurrogate(ch)) {
        i++;
        continue;
      }
      int cp = ch;
      i++;
      // v0.1.5: U+2028·U+2029(줄·문단 구분자)도 줄바꿈으로 보고 공백으로 바꿘다 — 별칭은 한 줄 표시다.
      if (cp == '\n' || cp == '\r' || cp == '\t' || cp == 0x2028 || cp == 0x2029) cp = ' ';
      if (Character.isISOControl(cp)) continue;
      full.append((char) cp);
    }
    String trimmed = full.toString().trim();
    StringBuilder sb = new StringBuilder();
    int count = 0;
    for (int i = 0; i < trimmed.length() && count < MAX_ALIAS; ) {
      int cp = trimmed.codePointAt(i);
      i += Character.charCount(cp);
      sb.appendCodePoint(cp);
      count++;
    }
    return sb.toString().trim();
  }

  /** 구간에 붙인 별칭. 없으면 빈 문자열. */
  public String alias(String lineId, String from, String to) {
    Ride candidate = new Ride(lineId, from, to, false, 0L);
    String a = aliases.get(candidate.key());
    return a == null ? "" : a;
  }

  /**
   * 구간의 별칭을 설정한다(빈 문자열·공백이면 지움). 유효하지 않은 구간이면 아무것도 하지 않고 null.
   * 반환값은 저장소에 있는 해당 구간(고정되지 않은 추천 구간이면 null)이다.
   */
  public Ride setAlias(String lineId, String from, String to, String alias) {
    Ride candidate = new Ride(lineId, from, to, false, 0L);
    if (!candidate.valid()) return null;
    String clean = sanitizeAlias(alias);
    if (clean.isEmpty()) {
      aliases.remove(candidate.key());
    } else {
      boolean existed = aliases.remove(candidate.key()) != null;
      if (!existed && aliases.size() >= MAX_ALIASES) {
        Iterator<String> it = aliases.keySet().iterator();
        if (it.hasNext()) {
          it.next();
          it.remove();
        }
      }
      // v0.0.5: 수정한 별칭은 LinkedHashMap 끝으로 옮겨 "가장 최근에 손댄 별칭"으로 센다.
      // 예전에는 오래된 항목을 고쳐도 순서가 그대로여서 상한을 넘을 때 먼저 지워졌다.
      aliases.put(candidate.key(), clean);
    }
    persistAliases();
    return find(candidate.lineId, candidate.from, candidate.to);
  }

  private void persistAliases() {
    StringBuilder sb = new StringBuilder();
    for (Map.Entry<String, String> e : aliases.entrySet()) {
      String[] k = e.getKey().split("\u0000", -1);
      if (k.length != 3) continue;
      if (sb.length() > 0) sb.append('\n');
      sb.append(RouteCodec.enc(k[0])).append('|')
          .append(RouteCodec.enc(k[1])).append('|')
          .append(RouteCodec.enc(k[2])).append('|')
          .append(RouteCodec.enc(e.getValue()));
    }
    try {
      if (storage != null) storage.put(ALIAS_KEY, sb.toString());
    } catch (RuntimeException ignored) {
    }
  }

  private void persist() {
    StringBuilder sb = new StringBuilder();
    for (Ride r : rides) {
      if (sb.length() > 0) sb.append('\n');
      sb.append(RouteCodec.enc(r.lineId)).append('|')
          .append(RouteCodec.enc(r.from)).append('|')
          .append(RouteCodec.enc(r.to)).append('|')
          .append(r.pinned ? '1' : '0').append('|')
          .append(r.lastAt);
    }
    try {
      if (storage != null) storage.put(KEY, sb.toString());
    } catch (RuntimeException ignored) {
    }
  }

  private static String[] decodeLines(String raw) {
    if (raw == null || raw.isEmpty()) return new String[0];
    return raw.split("\n");
  }

  private static Ride parseLine(String line) {
    if (line == null) return null;
    String s = line.trim();
    if (s.isEmpty()) return null;
    String[] p = s.split("\\|", -1);
    // v0.0.3: 저장 형식은 정확히 5필드(lineId|from|to|pinned|lastAt)다. 필드가 더 붙은 깨진 줄은 받지 않는다.
    if (p.length != 5) return null;
    try {
      String lineId = RouteCodec.dec(p[0]);
      String from = RouteCodec.dec(p[1]);
      String to = RouteCodec.dec(p[2]);
      boolean pinned = "1".equals(p[3].trim());
      // v0.1.3: Long.parseLong의 "+5"·전각 숫자 허용을 막고 0~9 ASCII 숫자만 읽는다(아니면 깨진 줄).
      Long parsedAt = RouteCodec.parseAsciiLong(p[4]);
      if (parsedAt == null) return null;
      return new Ride(lineId, from, to, pinned, parsedAt.longValue());
    } catch (RuntimeException e) {
      return null;
    }
  }

  /** 고정은 최신 {@link #MAX_PINNED}개, 고정 안 한 최근은 최신 {@link #MAX_RECENT}개만 남긴다. */
  private void trim() {
    List<Ride> pinned = new ArrayList<>();
    List<Ride> recent = new ArrayList<>();
    for (Ride r : rides) {
      if (r.pinned) pinned.add(r);
      else recent.add(r);
    }
    sortByRecent(pinned);
    sortByRecent(recent);
    rides.clear();
    for (int i = 0; i < pinned.size() && i < MAX_PINNED; i++) rides.add(pinned.get(i));
    for (int i = 0; i < recent.size() && i < MAX_RECENT; i++) rides.add(recent.get(i));
  }

  private static void sortByRecent(List<Ride> list) {
    Collections.sort(
        list,
        (a, b) -> {
          if (a.lastAt != b.lastAt) return Long.compare(b.lastAt, a.lastAt);
          return a.title().compareTo(b.title());
        });
  }

  // ---------------------------------------------------------------- queries

  /** 고정(즐겨찾기) 먼저, 그다음 최근 탑승 순. 화면의 빠른 시작 목록. */
  public List<Ride> quickList() {
    List<Ride> pinned = new ArrayList<>();
    List<Ride> recent = new ArrayList<>();
    for (Ride r : rides) {
      if (r.pinned) pinned.add(r);
      else recent.add(r);
    }
    sortByRecent(pinned);
    sortByRecent(recent);
    List<Ride> out = new ArrayList<>(pinned);
    out.addAll(recent);
    return Collections.unmodifiableList(out);
  }

  public List<Ride> pinned() {
    List<Ride> out = new ArrayList<>();
    for (Ride r : rides) if (r.pinned) out.add(r);
    sortByRecent(out);
    return Collections.unmodifiableList(out);
  }

  public List<Ride> recent() {
    List<Ride> out = new ArrayList<>();
    for (Ride r : rides) if (!r.pinned) out.add(r);
    sortByRecent(out);
    return Collections.unmodifiableList(out);
  }

  public int size() {
    return rides.size();
  }

  public Ride find(String lineId, String from, String to) {
    String k = new Ride(lineId, from, to, false, 0L).key();
    for (Ride r : rides) if (r.key().equals(k)) return r;
    return null;
  }

  public boolean isPinned(String lineId, String from, String to) {
    Ride r = find(lineId, from, to);
    return r != null && r.pinned;
  }

  // ---------------------------------------------------------------- mutations

  /**
   * 하차 알림을 시작한 구간을 최근 탑승에 기록한다. 이미 있으면 시각만 갱신하고 고정 여부는 유지한다.
   * 노선·역이 유효하지 않으면 저장하지 않고 null.
   */
  public Ride record(String lineId, String from, String to, long now) {
    Ride candidate = new Ride(lineId, from, to, false, now);
    if (!candidate.valid()) return null;
    Ride updated = new Ride(candidate.lineId, candidate.from, candidate.to, candidate.pinned, now);
    int at = -1;
    for (int i = 0; i < rides.size(); i++) {
      if (rides.get(i).key().equals(candidate.key())) {
        at = i;
        break;
      }
    }
    if (at >= 0) {
      Ride prev = rides.get(at);
      // v0.0.4: 기기 시계가 뒤로 간 경우에도 최근 탑승 시각은 뒤로 가지 않게 최댓값을 유지한다.
      updated = new Ride(prev.lineId, prev.from, prev.to, prev.pinned, Math.max(prev.lastAt, now));
      rides.set(at, updated);
    } else {
      rides.add(updated);
    }
    trim();
    persist();
    return find(updated.lineId, updated.from, updated.to);
  }

  /**
   * ★ 고정을 켜고 끈다. 저장에 없는 유효한 구간이면 고정 상태로 새로 추가한다.
   * 유효하지 않은 구간이면 아무것도 하지 않고 null.
   */
  public Ride togglePin(String lineId, String from, String to, long now) {
    Ride candidate = new Ride(lineId, from, to, false, now);
    if (!candidate.valid()) return null;
    Ride prev = find(candidate.lineId, candidate.from, candidate.to);
    if (prev == null) {
      rides.add(new Ride(candidate.lineId, candidate.from, candidate.to, true, now));
    } else {
      // v0.0.3: 고정을 풀면 "최근 탑승"의 맨 앞으로 온다(최근이 4개로 가득 차 있어도 사라지지 않게).
      // 고정할 때도 시각을 갱신해 방금 고정한 항목이 즐겨찾기 맨 앞에 오게 한다.
      long touchedAt = Math.max(0L, Math.max(prev.lastAt, now));
      rides.set(
          rides.indexOf(prev),
          new Ride(prev.lineId, prev.from, prev.to, !prev.pinned, touchedAt));
    }
    trim();
    persist();
    return find(candidate.lineId, candidate.from, candidate.to);
  }

  /** 최근 탑승(고정 안 한 구간)만 지운다. 고정한 즐겨찾기는 남는다. */
  public void clearRecent() {
    for (int i = rides.size() - 1; i >= 0; i--) {
      if (!rides.get(i).pinned) rides.remove(i);
    }
    persist();
  }

  /** v0.0.6: 저장된 구간(최근·즐겨찾기)과 별칭을 모두 비운다(백업 덮어쓰기 복원의 첫 단계). v0.1.14: 최근 하차 기록·진행 정보도 비운다. */
  public void clearAll() {
    rides.clear();
    aliases.clear();
    history.clear();
    pendingInfo = null;
    persist();
    persistAliases();
    persistHistory();
    persistPending();
  }

  /**
   * v0.0.6: 백업에서 읽은 구간을 반영한다. 유효하지 않은 구간(없는 노선·역, 같은 역)이면 false.
   * 같은 구간이 이미 있으면 고정 여부는 OR, 최근 시각은 최댓값으로 합친다(최신 순 정리·상한 유지).
   */
  public boolean importRide(String lineId, String from, String to, boolean pinned, long lastAt) {
    Ride candidate = new Ride(lineId, from, to, pinned, Math.max(0L, lastAt));
    if (!candidate.valid()) return false;
    Ride prev = find(candidate.lineId, candidate.from, candidate.to);
    if (prev == null) {
      rides.add(candidate);
    } else {
      Ride merged =
          new Ride(
              prev.lineId,
              prev.from,
              prev.to,
              prev.pinned || pinned,
              Math.max(prev.lastAt, candidate.lastAt));
      rides.set(rides.indexOf(prev), merged);
    }
    trim();
    persist();
    // v0.0.7: 상한(최근 4·고정 4) 밖으로 밀려 trim에서 사라진 구간을 "반영"으로 세지 않는다.
    return find(candidate.lineId, candidate.from, candidate.to) != null;
  }

  /** v0.0.6: 백업에서 읽은 별칭을 반영한다. 유효하지 않거나 빈 별칭이면 false. */
  public boolean importAlias(String lineId, String from, String to, String alias) {
    Ride candidate = new Ride(lineId, from, to, false, 0L);
    if (!candidate.valid()) return false;
    String clean = sanitizeAlias(alias);
    if (clean.isEmpty()) return false;
    setAlias(candidate.lineId, candidate.from, candidate.to, clean);
    // v0.0.7: 상한(16개) 밖으로 밀려 바로 지워진 별칭까지 반영됐다고 세지 않는다.
    return clean.equals(alias(candidate.lineId, candidate.from, candidate.to));
  }

  /** 마지막으로 백업된 비정상 원문이 있는지(테스트·진단용). */
  public String backupRaw() {
    try {
      return storage == null ? null : storage.get(BACKUP_KEY);
    } catch (RuntimeException e) {
      return null;
    }
  }
}
