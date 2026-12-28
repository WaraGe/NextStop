// SPDX-License-Identifier: GPL-3.0-only
// NextStop v0.1.16 — 탑승 중 거치는 환승역을 한 번 미리 알려 주는 환승역 알림 규칙 · 순수 Java(Android 의존 없음).
package dev.warage.nextstop;

import java.util.ArrayList;
import java.util.List;

/**
 * v0.1.16: 탑승 중 카운트다운 카드의 "환승역 알림" 규칙 — 자체 벤치마크 발굴 반영.
 * v0.1.17: 환승역 알림도 남은 시간 비례 추정 정거장({@link RideCountdown#remainingStops})을 기준으로
 * 울리므로 카드 상태·토스트에 '시간 기준 약 N정거장'으로 밝힌다.
 *
 * <p>지하철종결자(Smarter Subway)의 "하차알람으로 환승역과 도착역을 놓치지 않아요"·"환승역/목적지역
 * 하차알람"에서 착안해, 승차역과 하차역 사이에 끼어 있는 환승역(예: 1호선 서면→노포의 연산·교대·동래)을
 * 골라 두면 그 환승역 <b>1정거장 전</b>에 짧은 진동과 알림으로 한 번 알려 준다(도착 알림과 별개, 추가 권한 없음).
 *
 * <ul>
 *   <li>{@link #candidates} — 구간 안에 있는 환승역 후보(진행 방향 순서, 승차·하차역 제외).</li>
 *   <li>{@link #alertStopsLeft} — 알림을 울릴 남은 정거장 수 기준(1정거장 전, 1정거장짜리 환승역은 그 역 도착 시점).</li>
 *   <li>{@link #shouldFire} — 아직 울리지 않았고 남은 정거장이 기준 이하가 되면 한 번만.</li>
 *   <li>{@link #title}·{@link #alertBody}·{@link #status} — 알림 제목·본문·카드 한 줄.</li>
 * </ul>
 *
 * <p>Android 의존이 없어 JVM 테스트가 후보·기준·발화·문구를 그대로 검증한다.
 */
public final class TransferAlert {
  private TransferAlert() {}

  /** 환승역 후보 한 개. */
  public static final class Candidate {
    public final String station;
    public final String transferText;
    /** 승차역에서 이 환승역까지의 정거장 수(1 이상). */
    public final int stopsBefore;
    /** 노선 역 배열의 인덱스. */
    public final int index;

    Candidate(String station, String transferText, int stopsBefore, int index) {
      this.station = station == null ? "" : station;
      this.transferText = transferText == null ? "" : transferText;
      this.stopsBefore = stopsBefore;
      this.index = index;
    }
  }

  /** 카드의 "환승역 알림 없음" 칩 이름. */
  public static final String NONE_LABEL = "환승역 알림 없음";

  /**
   * 승차역({@code from})에서 하차역({@code to})까지 가는 방향으로 거치는 환승역 후보를 순서대로 돌려준다.
   * 승차역·하차역 자신과 환승 정보가 없는 역은 뺀다. 잘못된 인덱스·같은 역이면 빈 목록.
   */
  public static List<Candidate> candidates(MetroData.Line line, int from, int to) {
    List<Candidate> out = new ArrayList<>();
    if (line == null || line.stations == null) return out;
    if (from < 0 || to < 0 || from >= line.stations.length || to >= line.stations.length || from == to) return out;
    int step = to > from ? 1 : -1;
    for (int i = from + step; i != to; i += step) {
      MetroData.Station st = line.stations[i];
      if (st == null || st.transfers == null || st.transfers.length == 0) continue;
      out.add(new Candidate(st.name, st.transferText(), Math.abs(i - from), i));
    }
    return out;
  }

  /** 편의: 하차 기록의 노선·승차역·하차역으로 후보를 찾는다(지하철 구간이 아니면 빈 목록). */
  public static List<Candidate> candidates(RideBook.HistoryEntry ride) {
    if (ride == null || !ride.subway()) return new ArrayList<>();
    MetroData.Line line = MetroData.line(ride.lineId);
    if (line == null) return new ArrayList<>();
    return candidates(line, line.indexOf(ride.from), line.indexOf(ride.to));
  }

  /**
   * 알림을 울릴 "남은 정거장 수" 기준. 환승역까지 {@code stopsBefore}정거장이면 1정거장 전 =
   * 하차역까지 남은 정거장 {@code totalStops - stopsBefore + 1}일 때 울린다.
   * 환승역이 바로 다음 역({@code stopsBefore == 1})이면 출발 직후가 아니라 그 환승역에 닿는
   * 시점({@code totalStops - 1})에 울린다. 범위를 벗어나면 0(알림 없음).
   */
  public static int alertStopsLeft(int totalStops, int stopsBefore) {
    if (totalStops < 2 || stopsBefore <= 0 || stopsBefore >= totalStops) return 0;
    int left = totalStops - stopsBefore + 1;
    if (left > totalStops - 1) left = totalStops - 1;
    if (left < 1) left = 1;
    return left;
  }

  /** 남은 정거장이 기준 이하가 되면 한 번만 울린다(남은 정거장 0 = 도착 뒤에는 울리지 않음). */
  public static boolean shouldFire(int stopsLeft, int remainingStops, boolean fired) {
    if (fired || stopsLeft <= 0 || remainingStops <= 0) return false;
    return remainingStops <= stopsLeft;
  }

  /** 카드의 환승역 칩 이름: {@code 환승 연산}. */
  public static String chipLabel(Candidate c) {
    return c == null || c.station.isEmpty() ? "" : "환승 " + c.station;
  }

  /** 환승역 알림을 켰을 때의 토스트. */
  public static String setToast(String station) {
    return setToast(station, 0);
  }

  /**
   * v0.1.18: 바로 다음 역이 환승역({@code stopsBefore == 1})이면 울림 기준이 '그 역 도착 시점'으로
   * 낮춰져 있으므로 토스트도 '1정거장 전'이라고 잘못 적지 않는다.
   */
  public static String setToast(String station, int stopsBefore) {
    String s = station == null ? "" : station.trim();
    if (s.isEmpty()) return "";
    if (stopsBefore == 1) return "환승역 알림 설정 — " + s + " · 다음 역에 닿을 때 알려 드립니다";
    return "환승역 알림 설정 — " + s + " · 시간 기준 약 1정거장 전에 알려 드립니다";
  }

  /** 환승역 알림을 껐을 때의 토스트. */
  public static String clearToast() {
    return "환승역 알림을 껐습니다";
  }

  /** 알림 제목: {@code 환승역 알림 · 연산}. */
  public static String title(String station) {
    String s = station == null || station.trim().isEmpty() ? "환승역" : station.trim();
    return "환승역 알림 · " + s;
  }

  /** 알림 본문: {@code 곧 환승역 도착 — 연산 (1호선·3호선 환승) · 내릴 준비를 하세요}. */
  public static String alertBody(String station, String transferText) {
    String s = station == null || station.trim().isEmpty() ? "환승역" : station.trim();
    String t = transferText == null ? "" : transferText.trim();
    StringBuilder sb = new StringBuilder();
    sb.append("곧 환승역 도착 — ").append(s);
    if (!t.isEmpty()) sb.append(" (").append(t).append(" 환승)");
    sb.append(" · 내릴 준비를 하세요");
    return sb.toString();
  }

  /**
   * 카드 한 줄 상태: 울렸으면 {@code 환승역 알림 보냄 · 연산}, 아직이면
   * {@code 환승역 알림: 연산 · 시간 기준 약 3정거장 남음}, 이미 그 역에 닿았으면 {@code 환승역 도착 · 연산}.
   * 남은 정거장은 시간 비례 추정이므로 v0.1.17부터 '시간 기준 약'을 붙인다. 설정이 없으면 "".
   */
  public static String status(String station, int stopsLeft, int remainingStops, boolean fired) {
    return status(station, stopsLeft, remainingStops, fired, 0);
  }

  /**
   * v0.1.18 감사: 바로 다음 역이 환승역({@code stopsBefore == 1})이면 {@link #alertStopsLeft}가 울림
   * 기준을 '그 역 도착 시점(총 정거장 − 1)'으로 낮춰 둔 탓에, 기존 식 `remainingStops - (stopsLeft - 1)`은
   * 실제 1정거장 남은 환승역을 `2정거장 남음`으로 잘못 적었다. stopsBefore를 함께 받아 이 경우
   * `remainingStops - stopsLeft`로 실제 거리를 적는다.
   */
  public static String status(String station, int stopsLeft, int remainingStops, boolean fired, int stopsBefore) {
    String s = station == null ? "" : station.trim();
    if (s.isEmpty() || stopsLeft <= 0) return "";
    if (fired) return "환승역 알림 보냄 · " + s;
    int toTransfer = stopsBefore == 1
        ? remainingStops - stopsLeft
        : remainingStops - (stopsLeft - 1);
    if (toTransfer <= 0) return "환승역 도착 · " + s;
    return "환승역 알림: " + s + " · 시간 기준 약 " + toTransfer + "정거장 남음";
  }
}
