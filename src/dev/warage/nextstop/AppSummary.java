// SPDX-License-Identifier: GPL-3.0-only
// NextStop v0.1.0 — 앱 정보·진단 요약 문구(버전·권한·노선/역·내 노선 수, 백업 내보내기 요약) · 순수 Java.
package dev.warage.nextstop;

import java.util.Locale;

/**
 * v0.1.0: 화면에 한 줄로 보여 주는 요약 배지와 백업 내보내기 안내 문구를 만든다.
 *
 * <p>Android 의존이 없어 JVM 테스트가 문구와 360dp 폭 예산을 그대로 검증한다. 숫자는 모두 호출자가
 * 실제 저장소·매니페스트·내장 데이터에서 읽어 넘긴다(하드코딩하지 않는다).
 */
public final class AppSummary {
  private AppSummary() {}

  /**
   * 앱 정보·진단 카드의 한 줄 요약 배지:
   * {@code v0.1.0 · 권한 8개 · 166역 · 15노선 · 내 노선 3개}.
   */
  public static String badge(
      String version, int permissions, int stations, int curatedRoutes, int myRoutes) {
    String v = version == null ? "" : version.trim();
    if (v.startsWith("v") || v.startsWith("V")) v = v.substring(1);
    if (v.isEmpty()) v = "?";
    return "v" + v
        + " · 권한 " + Math.max(0, permissions) + "개"
        + " · " + Math.max(0, stations) + "역"
        + " · " + Math.max(0, curatedRoutes) + "노선"
        + " · 내 노선 " + Math.max(0, myRoutes) + "개";
  }

  /** 내장 데이터 요약: {@code 지하철 7개 노선 · 166개 역 · 대표 버스 15개 노선}. */
  public static String dataLine(int subwayLines, int stations, int curatedBusRoutes) {
    return "지하철 " + Math.max(0, subwayLines) + "개 노선 · " + Math.max(0, stations) + "개 역 · 대표 버스 "
        + Math.max(0, curatedBusRoutes) + "개 노선";
  }

  /** 내 저장 데이터 요약: {@code 내 노선 3개 · ★ 즐겨찾기 2개 · 최근 1개 · 별칭 4개}. */
  public static String savedLine(int routes, int pinned, int recent, int aliases) {
    return "내 노선 " + Math.max(0, routes) + "개 · ★ 즐겨찾기 " + Math.max(0, pinned) + "개 · 최근 "
        + Math.max(0, recent) + "개 · 별칭 " + Math.max(0, aliases) + "개";
  }

  /**
   * 백업 내보내기 성공 안내의 요약 부분:
   * {@code 노선 3개 · ★ 즐겨찾기 2개 · 최근 1개 · 별칭 4개 (1,234자)}.
   * 즐겨찾기(고정)와 최근(고정 안 한 구간)을 나눠 실제로 내보낸 수를 보여 준다.
   */
  public static String backupSummary(int routes, int pinned, int recent, int aliases, int chars) {
    return "노선 " + Math.max(0, routes) + "개 · ★ 즐겨찾기 " + Math.max(0, pinned) + "개 · 최근 "
        + Math.max(0, recent) + "개 · 별칭 " + Math.max(0, aliases) + "개 ("
        + String.format(Locale.US, "%,d", Math.max(0, chars)) + "자)";
  }

  /**
   * 11sp 배지 글자의 보수적 폭 추정(dp, 태그 좌우 패딩 16dp 포함).
   * 한글/전각 11.5dp · ASCII 6.2dp · 공백 3.2dp · 가운뎃점 5dp로 잡아 360dp 카드 안쪽(288dp)에
   * 들어가는지 테스트한다.
   */
  public static float badgeWidthDp(String text) {
    if (text == null) return 16f;
    float w = 16f;
    for (int i = 0; i < text.length(); i++) {
      char c = text.charAt(i);
      if (c == ' ') w += 3.2f;
      else if (c == '·' || c == '★' || c == '☆') w += 5f;
      else if (c < 0x80) w += 6.2f;
      else w += 11.5f;
    }
    return w;
  }
}
