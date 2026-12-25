// SPDX-License-Identifier: GPL-3.0-only
// NextStop — 최근 탑승 · 즐겨찾기(고정) 지하철 구간 + 추천 프리셋 (순수 Java, Android 의존 없음).
package dev.warage.nextstop;

import java.util.ArrayList;
import java.util.Collections;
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
 */
public final class RideBook {
  /** 영속화 백엔드(RouteStore와 같은 모양). */
  public interface Storage {
    String get(String key);
    void put(String key, String value);
  }

  public static final String KEY = "rides_v1";
  public static final String BACKUP_KEY = "rides_v1_backup";
  public static final int MAX_RECENT = 4;
  public static final int MAX_PINNED = 4;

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
    if (raw != null && !raw.trim().isEmpty() && rides.isEmpty()) {
      // 해석할 수 없는 원문은 덮어쓰기 전에 백업해 둔다.
      try {
        if (storage != null) storage.put(BACKUP_KEY, raw);
      } catch (RuntimeException ignored) {
      }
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
      long lastAt = Long.parseLong(p[4].trim());
      if (lastAt < 0L) lastAt = 0L;
      return new Ride(lineId, from, to, pinned, lastAt);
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
      updated = new Ride(prev.lineId, prev.from, prev.to, prev.pinned, now);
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

  /** 마지막으로 백업된 비정상 원문이 있는지(테스트·진단용). */
  public String backupRaw() {
    try {
      return storage == null ? null : storage.get(BACKUP_KEY);
    } catch (RuntimeException e) {
      return null;
    }
  }
}
