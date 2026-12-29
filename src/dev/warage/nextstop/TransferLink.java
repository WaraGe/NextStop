// SPDX-License-Identifier: GPL-3.0-only
// NextStop v0.1.25 — 즐겨찾기 구간을 잇는 환승 이어 타기 규칙(순수 Java, Android 의존 없음).
// v0.1.24: 연결 목록(여러 쌍, 최대 MAX_LINKS개) · 최대 3구간(환승 2회) 사슬 · 대기 알림 경과 시간.
// v0.1.25: 연결 편집 — 순서 바꾸기(move) · 세 번째 구간 빼기(withoutThird/dropThird).
package dev.warage.nextstop;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * v0.1.22 (이슈 #1 2차 검수): 즐겨찾기 두 구간을 연결해, 첫 구간이 끝나면 <b>'환승 대기'</b> 상태로
 * 다음 노선·방향·목적지를 크게 보여 주고 사용자가 <b>[탑승 확인]</b>을 눌러야 두 번째 타이머를 시작한다.
 *
 * <p>환승역 알림(1정거장 전)만 울린 시점에는 두 번째 타이머가 시작되지 않는다. 두 번째 탑승의 시작
 * 시각은 [탑승 확인]을 누른 순간이라, 환승 대기 시간은 두 번째 구간의 소요 시간(= 실측 평균)에 들어가지
 * 않는다. 첫 구간은 도착 알림 시점에 평소처럼 기록된다.
 *
 * <p>v0.1.24: 한 연결은 <b>최대 3구간(환승 2회)</b>까지 이어질 수 있고({@link #MAX_SEGMENTS}), 설정에는
 * 연결을 <b>여러 개(최대 {@link #MAX_LINKS}개)</b> 저장한다({@link #encodeList}/{@link #decodeList}/
 * {@link #put}/{@link #remove}). 예전 6필드 한 쌍 저장값은 그대로 2구간 연결 하나로 읽힌다.
 *
 * <ul>
 *   <li>{@link Segment} — 노선·승차역·하차역 한 구간(유효성·인덱스·제목).</li>
 *   <li>{@link Link} — 첫 구간({@code first})·두 번째 구간({@code second})·있으면 세 번째({@code third}).
 *       각 구간의 승차역은 앞 구간의 하차역과 같아야 하고 같은 구간을 되풀이할 수 없다.</li>
 *   <li>{@link #encode}·{@link #decode} — 연결 하나의 저장 형식 {@code line1|from1|to1|line2|from2|to2}
 *       (2구간, 6필드) 또는 {@code …|line3|from3|to3} (3구간, 9필드). 깨진 값·다른 필드 수·역이 맞지
 *       않는 사슬은 null(연결 없음).</li>
 *   <li>{@link #encodeList}·{@link #decodeList} — 연결 목록은 각 연결을 {@code ;}로 잇는다(퍼센트
 *       인코딩이 {@code ;}를 바꾸므로 구분자와 값이 섞이지 않는다). 예전 한 쌍 저장값은 목록 하나로 읽힌다.</li>
 *   <li>{@link #secondCandidates}·{@link #thirdCandidates} — 다음에 이어 붙일 ★즐겨찾기 구간 후보.</li>
 *   <li>{@link #directionText}·{@link #waitingDetail}·{@link #waitingFgText}·{@link #waitingNote}·{@link #boardToast}
 *       — 환승 대기 화면·알림·토스트 문구.</li>
 * </ul>
 *
 * <p>Android 의존이 없어 JVM 테스트가 인코딩 왕복·변조 거절·후보 고르기·방향/목적지 문구를 그대로 검증한다.
 */
public final class TransferLink {
  private TransferLink() {}

  /** 한 연결의 최대 구간 수(환승 2회 = 3구간). */
  public static final int MAX_SEGMENTS = 3;
  /** 설정에 저장할 수 있는 환승 연결의 최대 개수. */
  public static final int MAX_LINKS = 8;
  /** 설정 저장 키({@link AlightSettings#KEY_TRANSFER_LINK})의 연결 하나 최대 길이(3구간 9필드 퍼센트 인코딩). */
  public static final int MAX_ENCODED = 1024;
  /** 연결 목록 전체 저장값의 최대 길이. */
  public static final int MAX_LIST_ENCODED = MAX_ENCODED * MAX_LINKS;
  /** 연결 목록에서 연결과 연결을 잇는 구분자. 필드 값은 퍼센트 인코딩되어 ';'가 값 안에 나오지 않는다. */
  public static final String LIST_SEP = ";";

  /** 화면·알림 버튼 라벨. */
  public static final String BOARD_LABEL = "탑승 확인";
  public static final String CANCEL_LABEL = "환승 취소";
  public static final String CONNECT_LABEL = "↪ 환승 연결";
  public static final String DISCONNECT_LABEL = "연결 해제";
  /** v0.1.25: 연결 목록 편집 버튼 라벨 — 순서 바꾸기([위]/[아래]) · 이름 붙이기 · 세 번째 구간 빼기. */
  public static final String MOVE_UP_LABEL = "위";
  public static final String MOVE_DOWN_LABEL = "아래";
  public static final String NAME_LABEL = "✎ 이름";
  public static final String NAME_EDIT_LABEL = "✎ 이름 편집";
  public static final String DROP_THIRD_LABEL = "3구간 빼기";

  /** v0.1.23: 화면의 [환승 취소]는 두 번 눌러 확인한다 — 첫 탭 뒤 이 라벨로 바뀐다. */
  public static final String CANCEL_CONFIRM_LABEL = "환승 취소 확인";
  /** v0.1.23: 취소 확인 대기 시간(ms) — 이 시간 안에 한 번 더 누르면 취소한다. */
  public static final long CANCEL_CONFIRM_MS = 4000L;
  /** v0.1.23: 환승 대기 상태를 재시작 뒤 복원하는 저장값의 최대 길이. */
  public static final int MAX_WAIT_ENCODED = 512;
  /** v0.1.23: 이보다 오래된 환승 대기는 어제의 대기로 보고 버린다(6시간). */
  public static final long WAIT_EXPIRE_MS = 6L * 60L * 60L * 1000L;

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

  /** 환승 연결 하나 — 첫 구간, 이어 탈 두 번째 구간, 있으면 세 번째 구간(3구간 · 환승 2회). */
  public static final class Link {
    public final Segment first;
    public final Segment second;
    /** v0.1.24: 세 번째 구간. 2구간 연결이면 null. */
    public final Segment third;

    public Link(Segment first, Segment second) {
      this(first, second, null);
    }

    /** v0.1.24: 3구간 연결(세 번째가 null이면 2구간 연결과 같다). */
    public Link(Segment first, Segment second, Segment third) {
      this.first = first;
      this.second = second;
      this.third = third;
    }

    /** 구간 수(2 또는 3). 유효하지 않은 연결이면 0. */
    public int size() {
      if (first == null || second == null) return 0;
      return third == null ? 2 : 3;
    }

    /** i번째 구간(0부터). 범위 밖이면 null. */
    public Segment segment(int i) {
      if (i == 0) return first;
      if (i == 1) return second;
      if (i == 2) return third;
      return null;
    }

    /** 구간 목록(읽기 전용, 2~3개). */
    public List<Segment> segments() {
      List<Segment> out = new ArrayList<>(3);
      if (first != null) out.add(first);
      if (second != null) out.add(second);
      if (third != null) out.add(third);
      return Collections.unmodifiableList(out);
    }

    /**
     * v0.1.24: 모든 구간이 유효하고, 각 구간이 앞 구간의 하차역에서 출발하며, 같은 구간을 되풀이하지
     * 않는지. 세 번째 구간이 있다면 그 구간도 유효해야 한다(빈 세 번째 구간은 유효하지 않은 연결).
     */
    public boolean valid() {
      if (first == null || second == null || !first.valid() || !second.valid()) return false;
      if (!first.to.equals(second.from) || first.key().equals(second.key())) return false;
      if (third != null) {
        if (!third.valid()) return false;
        if (!second.to.equals(third.from)) return false;
        if (third.key().equals(second.key()) || third.key().equals(first.key())) return false;
      }
      return true;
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

  /**
   * v0.1.24: 세 구간(환승 2회) 연결을 만든다. {@code third}가 null이면 2구간 연결과 같고, 세 번째
   * 구간이 이어지지 않거나 앞 구간과 같으면 null.
   */
  public static Link of(RideBook.Ride first, RideBook.Ride second, RideBook.Ride third) {
    Link base = of(first, second);
    if (base == null) return null;
    if (third == null) return base;
    if (!third.valid()) return null;
    Link link = new Link(base.first, base.second, new Segment(third.lineId, third.from, third.to));
    return link.valid() ? link : null;
  }

  /** v0.1.24: 2구간 연결에 세 번째 구간(★즐겨찾기)을 붙인 새 연결. 이어 탈 수 없으면 null. */
  public static Link withThird(Link link, RideBook.Ride third) {
    if (link == null || !link.valid() || link.third != null || third == null || !third.valid()) return null;
    Link out = new Link(link.first, link.second, new Segment(third.lineId, third.from, third.to));
    return out.valid() ? out : null;
  }

  /** 저장 형식: line1|from1|to1|line2|from2|to2 (2구간 6필드) 또는 …|line3|from3|to3 (3구간 9필드). 유효하지 않으면 "". */
  public static String encode(Link link) {
    if (link == null || !link.valid()) return "";
    StringBuilder sb = new StringBuilder();
    sb.append(RouteCodec.enc(link.first.lineId)).append('|').append(RouteCodec.enc(link.first.from)).append('|')
        .append(RouteCodec.enc(link.first.to)).append('|').append(RouteCodec.enc(link.second.lineId)).append('|')
        .append(RouteCodec.enc(link.second.from)).append('|').append(RouteCodec.enc(link.second.to));
    if (link.third != null) {
      sb.append('|').append(RouteCodec.enc(link.third.lineId)).append('|').append(RouteCodec.enc(link.third.from))
          .append('|').append(RouteCodec.enc(link.third.to));
    }
    String out = sb.toString();
    return out.length() > MAX_ENCODED ? "" : out;
  }

  /** 저장값을 읽는다. 6필드(2구간) 또는 9필드(3구간)가 아니거나 구간이 유효하지 않거나 이어 탈 수 없으면 null. */
  public static Link decode(String raw) {
    if (raw == null) return null;
    // v0.1.22 감사: 앞뒤 공백을 자르기 전에 줄 구분자를 거부한다(설정 저장값 한 줄 규칙).
    if (raw.length() > MAX_ENCODED || raw.indexOf('\n') >= 0 || raw.indexOf('\r') >= 0) return null;
    String s = raw.trim();
    if (s.isEmpty()) return null;
    String[] p = s.split("\\|", -1);
    if (p.length != 6 && p.length != 9) return null;
    try {
      Link link;
      if (p.length == 6) {
        link = new Link(
            new Segment(RouteCodec.dec(p[0]), RouteCodec.dec(p[1]), RouteCodec.dec(p[2])),
            new Segment(RouteCodec.dec(p[3]), RouteCodec.dec(p[4]), RouteCodec.dec(p[5])));
      } else {
        link = new Link(
            new Segment(RouteCodec.dec(p[0]), RouteCodec.dec(p[1]), RouteCodec.dec(p[2])),
            new Segment(RouteCodec.dec(p[3]), RouteCodec.dec(p[4]), RouteCodec.dec(p[5])),
            new Segment(RouteCodec.dec(p[6]), RouteCodec.dec(p[7]), RouteCodec.dec(p[8])));
      }
      return link.valid() ? link : null;
    } catch (RuntimeException ignored) {
      return null;
    }
  }

  // ---------------------------------------------------------------- v0.1.24: 연결 목록(여러 쌍)

  /**
   * v0.1.24: 연결 목록을 저장값으로 만든다 — 유효한 연결만 순서대로, 같은 첫 구간은 먼저 것만,
   * 최대 {@link #MAX_LINKS}개, 전체 {@link #MAX_LIST_ENCODED}자 안에서 ';'로 잇는다. 빈 목록이면 "".
   */
  public static String encodeList(List<Link> links) {
    if (links == null) return "";
    StringBuilder sb = new StringBuilder();
    List<String> firstKeys = new ArrayList<>();
    for (Link link : links) {
      if (link == null || !link.valid()) continue;
      if (firstKeys.contains(link.first.key())) continue;
      if (firstKeys.size() >= MAX_LINKS) break;
      String e = encode(link);
      if (e.isEmpty()) continue;
      if (sb.length() > 0 && sb.length() + 1 + e.length() > MAX_LIST_ENCODED) break;
      if (sb.length() > 0) sb.append(LIST_SEP);
      sb.append(e);
      firstKeys.add(link.first.key());
    }
    return sb.toString();
  }

  /**
   * v0.1.24: 저장값을 연결 목록으로 읽는다. 빈 값·줄바꿈 포함·{@link #MAX_LIST_ENCODED} 초과는 빈 목록,
   * 깨진 항목만 건너뛰며, 같은 첫 구간은 먼저 것만 최대 {@link #MAX_LINKS}개. 예전 6필드 한 쌍 저장값도
   * 2구간 연결 하나로 읽힌다.
   */
  public static List<Link> decodeList(String raw) {
    List<Link> out = new ArrayList<>();
    if (raw == null) return out;
    if (raw.length() > MAX_LIST_ENCODED || raw.indexOf('\n') >= 0 || raw.indexOf('\r') >= 0) return out;
    String s = raw.trim();
    if (s.isEmpty()) return out;
    for (String part : s.split(LIST_SEP, -1)) {
      if (out.size() >= MAX_LINKS) break;
      Link l = decode(part);
      if (l == null) continue;
      boolean dup = false;
      for (Link e : out) {
        if (e.first.key().equals(l.first.key())) {
          dup = true;
          break;
        }
      }
      if (!dup) out.add(l);
    }
    return out;
  }

  /**
   * v0.1.24: 연결 목록에서 첫 구간이 {@code lineId·from·to}인 연결을 찾는다(없으면 null). 예전 한 쌍
   * 저장값도 목록 하나로 읽으므로 두 형식 모두에서 동작한다.
   */
  public static Link forFirst(String raw, String lineId, String from, String to) {
    if (lineId == null || from == null || to == null) return null;
    String l = lineId.trim();
    String f = from.trim();
    String t = to.trim();
    for (Link link : decodeList(raw)) {
      if (link.isFirst(l, f, t)) return link;
    }
    return null;
  }

  /**
   * v0.1.24: 연결 목록에 연결을 넣거나(같은 첫 구간이 있으면 교체) 바꾼 새 저장값을 돌려준다.
   * 연결이 유효하지 않거나 이미 {@link #MAX_LINKS}개가 다 차서 새로 넣을 수 없으면 null(저장하지 않음).
   */
  public static String put(String raw, Link link) {
    if (link == null || !link.valid()) return null;
    List<Link> list = decodeList(raw);
    int at = -1;
    for (int i = 0; i < list.size(); i++) {
      if (list.get(i).first.key().equals(link.first.key())) {
        at = i;
        break;
      }
    }
    if (at >= 0) list.set(at, link);
    else {
      if (list.size() >= MAX_LINKS) return null;
      list.add(link);
    }
    String enc = encodeList(list);
    if (enc.isEmpty() || enc.length() > MAX_LIST_ENCODED) return null;
    if (forFirst(enc, link.first.lineId, link.first.from, link.first.to) == null) return null;
    return enc;
  }

  /**
   * v0.1.24: 연결 목록에서 첫 구간이 {@code lineId·from·to}인 연결을 뺀 새 저장값. 해당 연결이 없으면
   * 정리된 목록을 그대로 돌려준다(빈 목록이면 ""). null 입력은 빈 목록으로 본다.
   */
  public static String remove(String raw, String lineId, String from, String to) {
    List<Link> list = decodeList(raw);
    if (lineId == null || from == null || to == null) return encodeList(list);
    String key = lineId.trim() + "\u0000" + from.trim() + "\u0000" + to.trim();
    List<Link> keep = new ArrayList<>();
    for (Link l : list) {
      if (!l.first.key().equals(key)) keep.add(l);
    }
    return encodeList(keep);
  }

  // ---------------------------------------------------------------- v0.1.25: 연결 목록 편집

  /**
   * v0.1.25: 연결 목록에서 {@code index}번째 연결을 {@code delta}(보통 -1 = 위, +1 = 아래)만큼
   * 옮긴 새 저장값. 목록·이동 칸이 범위 밖이거나 delta가 0이면 정리된 현재 목록을 그대로 돌려준다.
   * 정리된 목록(깨진 항목·중복 첫 구간 제거, 최대 {@link #MAX_LINKS}개)은 {@link #decodeList}와
   * {@link #encodeList} 검증을 그대로 거친다.
   */
  public static String move(String raw, int index, int delta) {
    List<Link> list = decodeList(raw);
    int step = delta > 0 ? 1 : (delta < 0 ? -1 : 0);
    int target = index + step;
    if (index >= 0 && index < list.size() && target >= 0 && target < list.size() && target != index) {
      Link moved = list.get(index);
      list.set(index, list.get(target));
      list.set(target, moved);
    }
    return encodeList(list);
  }

  /**
   * v0.1.25: 3구간 연결에서 세 번째 구간을 뺀 2구간 연결. 세 번째 구간이 없거나 연결이 유효하지
   * 않으면 null. 결과는 {@link Link#valid()}로 다시 검증한다.
   */
  public static Link withoutThird(Link link) {
    if (link == null || link.third == null || !link.valid()) return null;
    Link two = new Link(link.first, link.second);
    return two.valid() ? two : null;
  }

  /**
   * v0.1.25: 연결 목록에서 {@code index}번째 연결의 세 번째 구간을 뺀 새 저장값.
   * 3구간 연결이 아니거나 저장하지 못하면 null(저장하지 않음). 같은 첫 구간의 연결을 2구간으로 바꿔
   * {@link #put} 검증(왕복 확인)을 거친다.
   */
  public static String dropThird(String raw, int index) {
    List<Link> list = decodeList(raw);
    if (index < 0 || index >= list.size()) return null;
    Link two = withoutThird(list.get(index));
    if (two == null) return null;
    return put(raw, two);
  }

  // ---------------------------------------------------------------- v0.1.26 감사: 안정 키로 편집

  /**
   * v0.1.26 감사: 연결 목록에서 첫 구간이 {@code lineId·from·to}인 연결의 현재 자리(0부터).
   * 없으면 -1.
   */
  public static int indexOfFirst(String raw, String lineId, String from, String to) {
    if (lineId == null || from == null || to == null) return -1;
    String l = lineId.trim();
    String f = from.trim();
    String t = to.trim();
    List<Link> list = decodeList(raw);
    for (int i = 0; i < list.size(); i++) {
      if (list.get(i).isFirst(l, f, t)) return i;
    }
    return -1;
  }

  /**
   * v0.1.26 감사: 화면을 그릴 때의 자리(index) 대신 연결의 첫 구간(안정 키)으로 찾아
   * {@code delta}만큼 옮긴다. 그사이 목록이 바뀌어 그 연결이 없어졌으면 null(옮기지 않음) —
   * 예전에는 카드에 담아 둔 자리 번호를 현재 목록에 그대로 써서 다른 연결을 옮길 수 있었다.
   */
  public static String moveFirst(String raw, String lineId, String from, String to, int delta) {
    int idx = indexOfFirst(raw, lineId, from, to);
    if (idx < 0) return null;
    return move(raw, idx, delta);
  }

  /**
   * v0.1.26 감사: 첫 구간 키로 찾아 그 연결의 세 번째 구간을 뺀다. 연결이 없거나 3구간이
   * 아니면 null.
   */
  public static String dropThirdFirst(String raw, String lineId, String from, String to) {
    int idx = indexOfFirst(raw, lineId, from, to);
    if (idx < 0) return null;
    return dropThird(raw, idx);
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

  /**
   * v0.1.24: 2구간 연결의 두 번째 구간 하차역에서 출발하는 ★즐겨찾기 세 번째 구간 후보(원래 순서 유지).
   * 이미 3구간이거나 연결이 유효하지 않으면 빈 목록.
   */
  public static List<RideBook.Ride> thirdCandidates(List<RideBook.Ride> pinned, Link link) {
    List<RideBook.Ride> out = new ArrayList<>();
    if (pinned == null || link == null || !link.valid() || link.third != null) return out;
    for (RideBook.Ride r : pinned) {
      if (r == null || !r.valid() || !r.pinned) continue;
      if (r.key().equals(link.first.key()) || r.key().equals(link.second.key())) continue;
      if (!r.from.equals(link.second.to)) continue;
      if (withThird(link, r) == null) continue;
      out.add(r);
    }
    return out;
  }

  /** 두 구간(또는 세 구간) 설명: {@code 1호선 서면 → 연산 ↪ 3호선 연산 → 수영}. 유효하지 않으면 "". */
  public static String describe(Link link) {
    if (link == null || !link.valid()) return "";
    String s = describeSegment(link.first) + " ↪ " + describeSegment(link.second);
    if (link.third != null) s += " ↪ " + describeSegment(link.third);
    return s;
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
    return waitingNote(2);
  }

  /**
   * v0.1.26: 환승 대기 안내 문구 — 3구간 연결의 마지막 대기는 "세 번째 타이머"라고 바르게 적는다
   * (예전에는 3구간 대기에도 "두 번째 타이머"라고 적었다).
   */
  public static String waitingNote(int order) {
    int n = order == 3 ? 3 : 2;
    return "[" + BOARD_LABEL + "]을 누르면 " + (n == 3 ? "세 번째" : "두 번째")
        + " 타이머가 시작됩니다. 환승 대기 시간은 실측 평균에 포함되지 않습니다.";
  }

  /** 상시 알림 문구: {@code 환승 대기 · 3호선 연산 → 수영}. */
  public static String waitingFgText(Segment s) {
    if (s == null || !s.valid()) return "환승 대기";
    return "환승 대기 · " + describeSegment(s);
  }

  /**
   * v0.1.24: 환승 대기 알림 문구에 경과 시간을 붙인다 —
   * {@code 환승 대기 · 3호선 연산 → 수영 · 4분째}. 대기 시작 시각을 모르면 기본 문구 그대로다.
   */
  public static String waitingFgText(Segment s, long startedAtMs, long nowMs) {
    if (s == null || !s.valid()) return "환승 대기";
    String base = waitingFgText(s);
    String el = waitingElapsedShort(startedAtMs, nowMs);
    return el.isEmpty() ? base : base + " · " + el;
  }

  /** 두 번째 탑승 알림 제목: {@code 환승 대기 · 3호선 연산 → 수영}. */
  public static String waitingTitle(Segment s) {
    return waitingFgText(s);
  }

  /** [탑승 확인]으로 두 번째 타이머를 시작했을 때의 토스트. */
  public static String boardToast(Segment s) {
    return boardToast(s, 2);
  }

  /**
   * v0.1.24: [탑승 확인] 토스트 — 연결의 몇 번째 구간인지(2 또는 3)를 밝힌다:
   * {@code 환승 2구간 · 3호선 연산 → 수영 타이머를 시작했습니다}. 범위 밖 순번은 2로 본다.
   */
  public static String boardToast(Segment s, int order) {
    int n = order == 3 ? 3 : 2;
    if (s == null || !s.valid()) return "두 번째 구간 타이머를 시작했습니다";
    return "환승 " + n + "구간 · " + describeSegment(s) + " 타이머를 시작했습니다";
  }

  /** 두 번째 구간의 탑승 제목(별칭이 있으면 별칭, 없으면 {@code 연산 → 수영}). */
  public static String boardLabel(Segment s, String alias) {
    if (s == null || !s.valid()) return "";
    String a = alias == null ? "" : alias.trim();
    return a.isEmpty() ? s.title() : a;
  }

  /**
   * v0.1.26 TalkBack: 환승 대기 [탑승 확인] 버튼 설명 — 대기 중인 구간과 시작될 타이머의 순번을
   * 바르게 읽는다(3구간 연결의 마지막 대기는 "세 번째 타이머 시작").
   */
  public static String boardDescription(Segment s, int order) {
    int n = order == 3 ? 3 : 2;
    return waitingFgText(s) + " · " + BOARD_LABEL + " · " + (n == 3 ? "세 번째" : "두 번째") + " 타이머 시작";
  }

  /** 연결했을 때의 토스트: {@code 환승 연결: 1호선 서면 → 연산 ↪ 3호선 연산 → 수영}. */
  public static String connectToast(Link link) {
    String d = describe(link);
    return d.isEmpty() ? "" : "환승 연결: " + d;
  }

  // ---------------------------------------------------------------- v0.1.23: 환승 대기 UX

  /**
   * v0.1.23: 환승 대기 경과 시간 — 대기 시작 시각({@code startedAtMs})부터 지금까지.
   * 1분 미만은 {@code 환승 대기 1분 미만}, 1시간 미만은 {@code 환승 대기 N분째}, 그 이상은
   * {@code 환승 대기 N시간 M분째}. 시작 시각이 없거나 0 이하/시계가 뒤로 간 경우에는
   * {@code 환승 대기 중}. 오래된 값은 24시간에서 멈춘다(넘침 없음).
   */
  public static String waitingElapsedText(long startedAtMs, long nowMs) {
    if (startedAtMs <= 0L) return "환승 대기 중";
    if (nowMs <= startedAtMs) return "환승 대기 방금 시작";
    long minutes = (nowMs - startedAtMs) / 60000L;
    if (minutes < 1L) return "환승 대기 1분 미만";
    if (minutes >= 24L * 60L) return "환승 대기 24시간 이상";
    long hours = minutes / 60L;
    long rest = minutes % 60L;
    if (hours <= 0L) return "환승 대기 " + rest + "분째";
    if (rest == 0L) return "환승 대기 " + hours + "시간째";
    return "환승 대기 " + hours + "시간 " + rest + "분째";
  }

  /**
   * v0.1.24: 환승 대기 알림용 짧은 경과 시간 — {@code 4분째} · {@code 1시간 5분째} · {@code 1분 미만} ·
   * {@code 24시간 이상} · {@code 방금 시작}. 대기 시작 시각을 모르면(0 이하) 빈 문자열.
   */
  public static String waitingElapsedShort(long startedAtMs, long nowMs) {
    if (startedAtMs <= 0L) return "";
    if (nowMs <= startedAtMs) return "방금 시작";
    long minutes = (nowMs - startedAtMs) / 60000L;
    if (minutes < 1L) return "1분 미만";
    if (minutes >= 24L * 60L) return "24시간 이상";
    long hours = minutes / 60L;
    long rest = minutes % 60L;
    if (hours <= 0L) return rest + "분째";
    if (rest == 0L) return hours + "시간째";
    return hours + "시간 " + rest + "분째";
  }

  /**
   * v0.1.23: 환승 대기 카드의 다음 구간 요약 — {@code 다음 구간: 연산 → 수영 · 3호선 · 수영 방면 ·
   * 정거장 4개 · 약 10분 · 미리 알림 시간 기준 약 1정거장 전}. 별칭이 있으면 구간 이름 자리에 별칭,
   * 유효하지 않으면 "". 미리 알림은 지금 설정으로 두 번째 구간에 적용될 계획({@link AlightSettings#preAlertPlan})을
   * 보여 준다.
   */
  public static String waitingNextSummary(Segment s, String alias, int preMode, int preValue) {
    if (s == null || !s.valid()) return "";
    StringBuilder sb = new StringBuilder("다음 구간: ").append(boardLabel(s, alias));
    sb.append(" · ").append(describeLine(s)).append(" · ").append(directionText(s));
    MetroData.Line line = s.line();
    MetroData.Trip trip = line == null ? null : MetroData.trip(line, s.fromIndex(), s.toIndex());
    if (trip != null) {
      sb.append(" · 정거장 ").append(trip.stops).append("개 · 약 ").append(trip.estMinutes).append("분");
      int[] plan = AlightSettings.preAlertPlan(trip.stops, trip.estMinutes, preMode, preValue);
      sb.append(" · 미리 알림 ").append(StopEstimate.preAlertLabel(plan[0], plan[1], trip.stops));
    }
    return sb.toString();
  }

  /**
   * v0.1.24: 환승 대기 카드의 그다음 구간 한 줄(3구간 연결 전용) — {@code 그다음 구간: 수영 → … · 2호선 ·
   * … 방면 · 정거장 N개 · 약 M분}. 세 번째 구간이 없거나 유효하지 않으면 "".
   */
  public static String waitingAfterLine(Segment after, String alias) {
    if (after == null || !after.valid()) return "";
    StringBuilder sb = new StringBuilder("그다음 구간: ").append(boardLabel(after, alias));
    sb.append(" · ").append(describeLine(after)).append(" · ").append(directionText(after));
    MetroData.Line line = after.line();
    MetroData.Trip trip = line == null ? null : MetroData.trip(line, after.fromIndex(), after.toIndex());
    if (trip != null) {
      sb.append(" · 정거장 ").append(trip.stops).append("개 · 약 ").append(trip.estMinutes).append("분");
    }
    return sb.toString();
  }

  /** v0.1.23: [환승 취소] 첫 탭 안내 — 한 번 더 눌러야 취소된다. */
  public static String cancelConfirmNote() {
    return "한 번 더 누르면 환승 대기를 취소합니다";
  }

  /** v0.1.23: [환승 취소] 버튼의 TalkBack 설명 — 대기 중인 다음 구간과 하는 일을 밝힌다. */
  public static String cancelDescription(Segment s) {
    return waitingFgText(s) + " · " + CANCEL_LABEL + " · 환승 대기 버리기";
  }

  /**
   * v0.1.23: 첫 탭 뒤 {@link #CANCEL_CONFIRM_MS} 안에 다시 눌렀는지. {@code armedAtMs}가 0 이하
   * (아직 첫 탭이 아님)이거나 시계가 뒤로 갔으면 false다. 범위를 넘으면 확인이 풀린다.
   */
  public static boolean cancelConfirmDue(long armedAtMs, long nowMs) {
    if (armedAtMs <= 0L) return false;
    if (nowMs < armedAtMs) return false;
    return nowMs - armedAtMs <= CANCEL_CONFIRM_MS;
  }

  /**
   * v0.1.23: 저장된 환승 대기 상태 — 다음 구간과 대기 시작 시각(벽시계 ms, 모르면 0).
   * 앱 Activity·서비스 프로세스가 재시작돼도 '환승 대기' 카드와 경과 시간이 남는다.
   * v0.1.24: 3구간 연결이면 대기 뒤에 이어질 세 번째 구간({@code after})과 순번({@code order}, 2/3)도 담는다.
   */
  public static final class Wait {
    public final Segment segment;
    public final long startedAtMs;
    /** v0.1.24: 대기 뒤에 이어질 세 번째 구간(없으면 null). */
    public final Segment after;
    /** v0.1.24: 연결에서 몇 번째 구간을 기다리는지(2 또는 3, 기본 2). */
    public final int order;

    Wait(Segment segment, long startedAtMs) {
      this(segment, startedAtMs, null, 2);
    }

    Wait(Segment segment, long startedAtMs, Segment after, int order) {
      this.segment = segment;
      this.startedAtMs = startedAtMs;
      this.after = after;
      this.order = order == 3 ? 3 : 2;
    }
  }

  /**
   * v0.1.23: 환승 대기 상태 저장값 {@code line|from|to|startedAt} (앞 세 필드만 퍼센트 인코딩,
   * 시작 시각은 0 이상 정수). 유효하지 않은 구간이면 "".
   */
  public static String encodeWait(Segment s, long startedAtMs) {
    return encodeWait(s, startedAtMs, null, 2);
  }

  /** v0.1.24: 대기 상태 + 이어질 세 번째 구간(없으면 4필드 그대로). */
  public static String encodeWait(Segment s, long startedAtMs, Segment after) {
    return encodeWait(s, startedAtMs, after, 2);
  }

  /**
   * v0.1.24: 대기 상태 저장값 — 기본 4필드 {@code line|from|to|startedAt}.
   * <ul>
   *   <li>세 번째 구간이 있으면(사슬이 이어지고 같은 구간이 아닐 때) 8필드
   *       {@code line|from|to|startedAt|order|line3|from3|to3}.</li>
   *   <li>세 번째 구간은 없고 순번이 3이면(3구간 연결의 마지막) 5필드 {@code line|from|to|startedAt|3}.</li>
   *   <li>그 밖에는 4필드. 저장값은 {@link #MAX_WAIT_ENCODED}자를 넘지 않는다(넘으면 4필드로 줄인다).</li>
   * </ul>
   */
  public static String encodeWait(Segment s, long startedAtMs, Segment after, int order) {
    if (s == null || !s.valid()) return "";
    long at = Math.max(0L, startedAtMs);
    String base = RouteCodec.enc(s.lineId) + "|" + RouteCodec.enc(s.from) + "|" + RouteCodec.enc(s.to)
        + "|" + at;
    int ord = order == 3 ? 3 : 2;
    boolean chain = after != null && after.valid() && after.from.equals(s.to) && !after.key().equals(s.key());
    if (chain) {
      String full = base + "|" + ord + "|" + RouteCodec.enc(after.lineId) + "|" + RouteCodec.enc(after.from)
          + "|" + RouteCodec.enc(after.to);
      if (full.length() <= MAX_WAIT_ENCODED) return full;
    }
    if (ord == 3) {
      String five = base + "|3";
      if (five.length() <= MAX_WAIT_ENCODED) return five;
    }
    return base;
  }

  /**
   * v0.1.23: 저장된 환승 대기 상태를 읽는다. 줄바꿈·{@link #MAX_WAIT_ENCODED}자 초과·4/5/7/8필드가
   * 아님·구간이 유효하지 않으면 null. 시작 시각이 깨졌거나 음수면 구간은 살리고 시작 시각만 0(경과
   * 시간은 "환승 대기 중"). v0.1.24: 이어질 세 번째 구간이 깨졌으면 그 구간만 버린다.
   */
  public static Wait decodeWait(String raw) {
    if (raw == null) return null;
    if (raw.length() > MAX_WAIT_ENCODED || raw.indexOf('\n') >= 0 || raw.indexOf('\r') >= 0) return null;
    String s = raw.trim();
    if (s.isEmpty()) return null;
    String[] p = s.split("\\|", -1);
    if (p.length != 4 && p.length != 5 && p.length != 7 && p.length != 8) return null;
    try {
      Segment seg = new Segment(RouteCodec.dec(p[0]), RouteCodec.dec(p[1]), RouteCodec.dec(p[2]));
      if (!seg.valid()) return null;
      long at = parseWaitTime(p[3]);
      int order = 2;
      Segment after = null;
      if (p.length == 5) {
        order = parseWaitOrder(p[4]);
        if (order == 0) return null;
      } else if (p.length == 7) {
        after = chainAfter(seg, RouteCodec.dec(p[4]), RouteCodec.dec(p[5]), RouteCodec.dec(p[6]));
      } else if (p.length == 8) {
        order = parseWaitOrder(p[4]);
        if (order == 0) return null;
        after = chainAfter(seg, RouteCodec.dec(p[5]), RouteCodec.dec(p[6]), RouteCodec.dec(p[7]));
      }
      return new Wait(seg, at, after, order);
    } catch (RuntimeException ignored) {
      return null;
    }
  }

  /** v0.1.24: 대기 순번 필드 — "2"·"3"만, 그 밖은 0(거절). */
  private static int parseWaitOrder(String raw) {
    if ("2".equals(raw)) return 2;
    if ("3".equals(raw)) return 3;
    return 0;
  }

  /** v0.1.24: 대기 뒤 세 번째 구간 — 이어지는 유효한 구간일 때만, 아니면 null(대기는 유지). */
  private static Segment chainAfter(Segment seg, String lineId, String from, String to) {
    Segment a = new Segment(lineId, from, to);
    if (!a.valid() || !a.from.equals(seg.to) || a.key().equals(seg.key())) return null;
    return a;
  }

  /** 저장된 대기 시작 시각(ASCII 0~9, 1~13자리, 0 이상)만 읽는다. 그 밖은 0. */
  private static long parseWaitTime(String raw) {
    if (raw == null) return 0L;
    if (raw.isEmpty() || raw.length() > 13) return 0L;
    for (int i = 0; i < raw.length(); i++) {
      char c = raw.charAt(i);
      if (c < '0' || c > '9') return 0L;
    }
    try {
      return Long.parseLong(raw);
    } catch (NumberFormatException ignored) {
      return 0L;
    }
  }

  /**
   * v0.1.23: 복원한 환승 대기가 너무 오래됐는지(6시간 초과). 시작 시각을 모르면(0 이하) 버리지 않는다.
   * 시계가 뒤로 간 경우에도 버리지 않는다.
   */
  public static boolean waitExpired(long startedAtMs, long nowMs) {
    if (startedAtMs <= 0L || nowMs <= startedAtMs) return false;
    return nowMs - startedAtMs > WAIT_EXPIRE_MS;
  }

  /** v0.1.23: 대기 시작 시각이 지금 시각보다 미래인지(시계 오차·손상 값) — 경과 시간은 0으로 본다. */
  public static boolean waitStartInFuture(long startedAtMs, long nowMs) {
    return startedAtMs > nowMs;
  }

  /**
   * v0.1.26 감사: 복원할 환승 대기 시작 시각 정리 — 저장된 시작 시각이 지금보다 미래면(시계를
   * 뒤로 돌렸거나 손상된 값) 지금으로 당겨 온다. 그대로 두면 경과 시간이 영원히 "방금 시작"이고
   * 6시간 만료({@link #waitExpired})도 걸리지 않아 환승 대기가 끝없이 남는다. 0 이하(모름)는 그대로 둔다.
   */
  public static long normalizeWaitStart(long startedAtMs, long nowMs) {
    if (startedAtMs <= 0L) return 0L;
    if (nowMs <= 0L) return startedAtMs;
    return startedAtMs > nowMs ? nowMs : startedAtMs;
  }
}
