// SPDX-License-Identifier: GPL-3.0-only
// NextStop v0.1.22 — 즐겨찾기 두 구간을 연결한 환승 이어 타기 규칙(순수 Java, Android 의존 없음).
package dev.warage.nextstop;

import java.util.ArrayList;
import java.util.List;

/**
 * v0.1.22 (이슈 #1 2차 검수): 즐겨찾기 두 구간을 연결해, 첫 구간이 끝나면 <b>'환승 대기'</b> 상태로
 * 다음 노선·방향·목적지를 크게 보여 주고 사용자가 <b>[탑승 확인]</b>을 눌러야 두 번째 타이머를 시작한다.
 *
 * <p>환승역 알림(1정거장 전)만 울린 시점에는 두 번째 타이머가 시작되지 않는다. 두 번째 탑승의 시작
 * 시각은 [탑승 확인]을 누른 순간이라, 환승 대기 시간은 두 번째 구간의 소요 시간(= 실측 평균)에 들어가지
 * 않는다. 첫 구간은 도착 알림 시점에 평소처럼 기록된다.
 *
 * <ul>
 *   <li>{@link Segment} — 노선·승차역·하차역 한 구간(유효성·인덱스·제목).</li>
 *   <li>{@link Link} — 첫 구간({@code first})과 이어 탈 두 번째 구간({@code second}). 두 번째 구간의
 *       승차역은 첫 구간의 하차역과 같은 역이어야 한다.</li>
 *   <li>{@link #encode}·{@link #decode} — 설정 저장 형식 {@code line1|from1|to1|line2|from2|to2}
 *       (퍼센트 인코딩, 6필드). 깨진 값·다른 형식·역이 맞지 않는 쌍은 null(연결 없음).</li>
 *   <li>{@link #secondCandidates} — 첫 구간의 하차역에서 출발하는 ★즐겨찾기 두 번째 구간 후보.</li>
 *   <li>{@link #directionText}·{@link #waitingDetail}·{@link #waitingFgText}·{@link #waitingNote}·
 *       {@link #boardToast} — 환승 대기 화면·알림·토스트 문구.</li>
 * </ul>
 *
 * <p>Android 의존이 없어 JVM 테스트가 인코딩 왕복·변조 거절·후보 고르기·방향/목적지 문구를 그대로 검증한다.
 */
public final class TransferLink {
  private TransferLink() {}

  /** 설정 저장 키({@link AlightSettings#KEY_TRANSFER_LINK})의 값 최대 길이(보수적 상한). */
  public static final int MAX_ENCODED = 512;

  /** 화면·알림 버튼 라벨. */
  public static final String BOARD_LABEL = "탑승 확인";
  public static final String CANCEL_LABEL = "환승 취소";
  public static final String CONNECT_LABEL = "↪ 환승 연결";
  public static final String DISCONNECT_LABEL = "연결 해제";

  /** 한 구간 — 노선 id와 승차역·하차역 이름. */
  public static final class Segment {
    public final String lineId;
    public final String from;
    public final String to;

    public Segment(String lineId, String from, String to) {
      MetroData.Line line = MetroData.line(lineId == null ? null : lineId.trim());
      String lid = line == null ? "" : line.id;
      String f = from == null ? "" : from.trim();
      String t = to == null ? "" : to.trim();
      if (line != null) {
        int fi = line.indexOf(f);
        int ti = line.indexOf(t);
        if (fi < 0 || ti < 0 || fi == ti) {
          lid = "";
          f = "";
          t = "";
        } else {
          // 노선의 정식 역 이름으로 맞춘다.
          f = line.stations[fi].name;
          t = line.stations[ti].name;
        }
      }
      this.lineId = lid;
      this.from = f;
      this.to = t;
    }

    public boolean valid() {
      return !lineId.isEmpty() && !from.isEmpty() && !to.isEmpty();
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

    public String key() {
      return lineId + "\u0000" + from + "\u0000" + to;
    }

    /** 승차역 → 하차역. */
    public String title() {
      return from + " → " + to;
    }
  }

  /** 환승 연결 한 쌍 — 첫 구간과 이어 탈 두 번째 구간. */
  public static final class Link {
    public final Segment first;
    public final Segment second;

    public Link(Segment first, Segment second) {
      this.first = first;
      this.second = second;
    }

    /** 두 구간이 모두 유효하고, 두 번째 구간이 첫 구간의 하차역에서 출발하며, 같은 구간이 아닌지. */
    public boolean valid() {
      if (first == null || second == null || !first.valid() || !second.valid()) return false;
      return first.to.equals(second.from) && !first.key().equals(second.key());
    }

    public boolean isFirst(String lineId, String from, String to) {
      if (first == null || !first.valid()) return false;
      return first.lineId.equals(lineId) && first.from.equals(from) && first.to.equals(to);
    }
  }

  /** 첫 구간(★즐겨찾기)과 두 번째 구간(★즐겨찾기)을 연결한다. 이어 탈 수 없는 쌍이면 null. */
  public static Link of(RideBook.Ride first, RideBook.Ride second) {
    if (first == null || second == null || !first.valid() || !second.valid()) return null;
    Link link = new Link(
        new Segment(first.lineId, first.from, first.to),
        new Segment(second.lineId, second.from, second.to));
    return link.valid() ? link : null;
  }

  /** 저장 형식: line1|from1|to1|line2|from2|to2 (퍼센트 인코딩). 유효하지 않으면 "". */
  public static String encode(Link link) {
    if (link == null || !link.valid()) return "";
    return RouteCodec.enc(link.first.lineId) + "|" + RouteCodec.enc(link.first.from) + "|"
        + RouteCodec.enc(link.first.to) + "|" + RouteCodec.enc(link.second.lineId) + "|"
        + RouteCodec.enc(link.second.from) + "|" + RouteCodec.enc(link.second.to);
  }

  /** 저장값을 읽는다. 6필드가 아니거나 구간이 유효하지 않거나 이어 탈 수 없으면 null. */
  public static Link decode(String raw) {
    if (raw == null) return null;
    // v0.1.22 감사: 앞뒤 공백을 자르기 전에 줄 구분자를 거부한다(설정 저장값 한 줄 규칙).
    if (raw.length() > MAX_ENCODED || raw.indexOf('\n') >= 0 || raw.indexOf('\r') >= 0) return null;
    String s = raw.trim();
    if (s.isEmpty()) return null;
    String[] p = s.split("\\|", -1);
    if (p.length != 6) return null;
    try {
      Link link = new Link(
          new Segment(RouteCodec.dec(p[0]), RouteCodec.dec(p[1]), RouteCodec.dec(p[2])),
          new Segment(RouteCodec.dec(p[3]), RouteCodec.dec(p[4]), RouteCodec.dec(p[5])));
      return link.valid() ? link : null;
    } catch (RuntimeException ignored) {
      return null;
    }
  }

  /** 저장값 중 지금 시작하려는 첫 구간에 연결된 링크만 돌려준다. 없거나 다르면 null. */
  public static Link forFirst(String raw, String lineId, String from, String to) {
    Link link = decode(raw);
    if (link == null || lineId == null || from == null || to == null) return null;
    return link.isFirst(lineId.trim(), from.trim(), to.trim()) ? link : null;
  }

  /**
   * 첫 구간의 하차역에서 출발하는 ★즐겨찾기 두 번째 구간 후보(원래 순서 유지).
   * 저장된 즐겨찾기 목록이 없거나 첫 구간이 유효하지 않으면 빈 목록.
   */
  public static List<RideBook.Ride> secondCandidates(List<RideBook.Ride> pinned, RideBook.Ride first) {
    List<RideBook.Ride> out = new ArrayList<>();
    if (pinned == null || first == null || !first.valid()) return out;
    for (RideBook.Ride r : pinned) {
      if (r == null || !r.valid() || !r.pinned) continue;
      if (r.key().equals(first.key())) continue;
      if (!r.from.equals(first.to)) continue;
      if (of(first, r) == null) continue;
      out.add(r);
    }
    return out;
  }

  /** 두 구간 설명: {@code 1호선 서면 → 연산 ↪ 3호선 연산 → 수영}. 유효하지 않으면 "". */
  public static String describe(Link link) {
    if (link == null || !link.valid()) return "";
    return describeSegment(link.first) + " ↪ " + describeSegment(link.second);
  }

  /** 한 구간 설명: {@code 3호선 연산 → 수영}. */
  public static String describeSegment(Segment s) {
    if (s == null || !s.valid()) return "";
    MetroData.Line line = s.line();
    String shortName = line == null ? s.lineId : line.shortName;
    return shortName + " " + s.from + " → " + s.to;
  }

  /**
   * 진행 방향의 종착역 기준 방향 문구: 예) 3호선 연산→수영 → {@code 수영 방면}, 1호선 서면→노포 → {@code 노포 방면}.
   * 유효하지 않으면 "".
   */
  public static String directionText(Segment s) {
    if (s == null || !s.valid()) return "";
    MetroData.Line line = s.line();
    int from = s.fromIndex();
    int to = s.toIndex();
    if (line == null || from < 0 || to < 0 || from == to) return "";
    int end = to > from ? line.stations.length - 1 : 0;
    return line.stations[end].name + " 방면";
  }

  /** 환승 대기 화면의 큰 제목(히어로). 별칭이 있으면 별칭, 없으면 {@code 연산 → 수영}. */
  public static String waitingHero(Segment s, String alias) {
    if (s == null || !s.valid()) return "환승 대기";
    String a = alias == null ? "" : alias.trim();
    return a.isEmpty() ? s.title() : a;
  }

  /** 환승 대기 화면 윗줄: {@code TRANSFER · 3호선 · 수영 방면}. */
  public static String waitingOverline(Segment s) {
    if (s == null || !s.valid()) return "TRANSFER · 환승 대기";
    return "TRANSFER · " + describeLine(s) + " · " + directionText(s);
  }

  private static String describeLine(Segment s) {
    MetroData.Line line = s.line();
    return line == null ? s.lineId : line.shortName;
  }

  /** 환승 대기 화면 한 줄: {@code 3호선 · 수영 방면 · 연산 → 수영 · 정거장 4개 · 약 10분}. */
  public static String waitingDetail(Segment s) {
    if (s == null || !s.valid()) return "";
    StringBuilder sb = new StringBuilder();
    sb.append(describeLine(s)).append(" · ").append(directionText(s)).append(" · ").append(s.title());
    MetroData.Line line = s.line();
    MetroData.Trip trip = line == null ? null : MetroData.trip(line, s.fromIndex(), s.toIndex());
    if (trip != null) {
      sb.append(" · 정거장 ").append(trip.stops).append("개 · 약 ").append(trip.estMinutes).append("분");
    }
    return sb.toString();
  }

  /** 환승 대기 안내: 탑승 확인을 눌러야 두 번째 타이머가 시작되고, 대기 시간은 평균에 들지 않는다. */
  public static String waitingNote() {
    return "[" + BOARD_LABEL + "]을 누르면 두 번째 타이머가 시작됩니다. 환승 대기 시간은 실측 평균에 포함되지 않습니다.";
  }

  /** 상시 알림 문구: {@code 환승 대기 · 3호선 연산 → 수영}. */
  public static String waitingFgText(Segment s) {
    if (s == null || !s.valid()) return "환승 대기";
    return "환승 대기 · " + describeSegment(s);
  }

  /** 두 번째 탑승 알림 제목: {@code 환승 대기 · 3호선 연산 → 수영}. */
  public static String waitingTitle(Segment s) {
    return waitingFgText(s);
  }

  /** [탑승 확인]으로 두 번째 타이머를 시작했을 때의 토스트. */
  public static String boardToast(Segment s) {
    if (s == null || !s.valid()) return "두 번째 구간 타이머를 시작했습니다";
    return "환승 2구간 · " + describeSegment(s) + " 타이머를 시작했습니다";
  }

  /** 두 번째 구간의 탑승 제목(별칭이 있으면 별칭, 없으면 {@code 연산 → 수영}). */
  public static String boardLabel(Segment s, String alias) {
    if (s == null || !s.valid()) return "";
    String a = alias == null ? "" : alias.trim();
    return a.isEmpty() ? s.title() : a;
  }

  /** 연결했을 때의 토스트: {@code 환승 연결: 1호선 서면 → 연산 ↪ 3호선 연산 → 수영}. */
  public static String connectToast(Link link) {
    String d = describe(link);
    return d.isEmpty() ? "" : "환승 연결: " + d;
  }
}
