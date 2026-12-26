// SPDX-License-Identifier: GPL-3.0-only
// NextStop v0.1.1 — iPhone 단축어 웹훅 설정 점검 요약(순수 Java, Android 의존 없음).
package dev.warage.nextstop;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * v0.1.1: iPhone 단축어 위치 트리거(로컬 웹훅)가 실제로 동작하려면 필요한 조건 4가지를 한 줄로
 * 점검한다. 연동·설정 탭의 "iPhone 단축어 설정 (5단계)" 카드 위에 배지와 콜아웃으로 보여 줘,
 * "단축어가 왜 안 울리지?" 할 때 어디를 먼저 봐야 하는지 바로 알 수 있게 한다.
 *
 * <ol>
 *   <li><b>서버</b> — 단축어 트리거 서버가 실행 중인가(꺼짐·시작 중·시작 실패 구분)
 *   <li><b>토큰</b> — 설치 토큰이 32자리 소문자 16진 형식인가
 *   <li><b>LAN 주소</b> — iPhone이 접속할 비루프백 IPv4 주소가 하나 이상 있는가(Wi-Fi·핫스팟)
 *   <li><b>알림 권한</b> — POST_NOTIFICATIONS가 허용됐는가(Android 13+)
 * </ol>
 *
 * <p>하차 지점 이름은 알림 문구에 쓰일 뿐 동작을 막지는 않으므로 실패 항목으로 세지 않는다.
 * Android 의존이 없어 JVM 테스트가 모든 조합과 문구·360dp 폭 예산을 그대로 검증한다.
 */
public final class ShortcutCheck {
  private ShortcutCheck() {}

  /** 점검 항목 수(서버 · 토큰 · LAN 주소 · 알림 권한). */
  public static final int TOTAL = 4;

  /** 결과 한 벌. */
  public static final class Result {
    public final int passed;
    public final int failed;
    public final boolean allOk;
    /** 카드 머리 배지: {@code "단축어 점검 4/4"}. */
    public final String badge;
    /** 콜아웃 제목: 통과면 "단축어 설정 점검 통과", 아니면 "단축어 설정 점검 3/4 — 1개 확인 필요". */
    public final String title;
    /** 항목별 상태 한 줄: "서버 실행 중 · 토큰 정상 · LAN 주소 1개 · 알림 권한 허용". */
    public final String summary;
    /** 실패한 항목마다의 해결 안내(통과면 빈 목록). */
    public final List<String> fixes;

    Result(int passed, String title, String summary, List<String> fixes) {
      this.passed = passed;
      this.failed = TOTAL - passed;
      this.allOk = this.failed == 0;
      this.badge = "단축어 점검 " + passed + "/" + TOTAL;
      this.title = title;
      this.summary = summary;
      this.fixes = Collections.unmodifiableList(fixes);
    }
  }

  /**
   * 단축어 웹훅 설정을 점검한다.
   *
   * @param serverWanted 사용자가 서버를 켜 두었는지({@code server_wanted})
   * @param serverOn 서버가 실제로 바인딩돼 실행 중인지
   * @param serverError 서버 시작 실패 사유(없으면 null/빈 문자열)
   * @param port 설정된 포트(시작 실패 안내에 쓴다)
   * @param tokenValid 토큰이 32자리 16진 형식인지
   * @param lanAddressCount iPhone이 접속할 LAN·핫스팟 IPv4 주소 수(루프백 제외)
   * @param notificationsGranted POST_NOTIFICATIONS가 허용됐는지
   * @param label 하차 지점 이름(비어 있으면 기본값으로 본다 — 점검 항목에는 세지 않는다)
   */
  public static Result evaluate(
      boolean serverWanted,
      boolean serverOn,
      String serverError,
      int port,
      boolean tokenValid,
      int lanAddressCount,
      boolean notificationsGranted,
      String label) {
    List<String> parts = new ArrayList<>();
    List<String> fixes = new ArrayList<>();
    int passed = 0;

    // 1) 서버
    if (serverOn) {
      passed++;
      parts.add("서버 실행 중");
    } else if (serverWanted && serverError != null && !serverError.trim().isEmpty()) {
      parts.add("서버 시작 실패");
      fixes.add("서버가 켜지지 않았습니다 — 포트 " + port + "을 다른 앱이 쓰고 있는지 확인하고 포트를 바꿔 보세요");
    } else if (serverWanted) {
      parts.add("서버 시작 중");
      fixes.add("서버를 켜는 중입니다 — 잠시 뒤 [테스트]로 응답을 확인하세요");
    } else {
      parts.add("서버 꺼짐");
      fixes.add("단축어 트리거 서버가 꺼져 있습니다 — 위 [단축어 트리거 서버 켜기]를 누르세요");
    }

    // 2) 토큰
    if (tokenValid) {
      passed++;
      parts.add("토큰 정상");
    } else {
      parts.add("토큰 이상");
      fixes.add("토큰 형식이 올바르지 않습니다 — [토큰 새로 만들기]를 누르고 단축어 URL을 다시 복사하세요");
    }

    // 3) iPhone 접속 주소
    int lan = Math.max(0, lanAddressCount);
    if (lan >= 1) {
      passed++;
      parts.add("LAN 주소 " + lan + "개");
    } else {
      parts.add("LAN 주소 없음");
      fixes.add("iPhone이 접속할 주소가 없습니다 — 같은 Wi-Fi에 연결하거나 이 기기의 핫스팟을 켜세요");
    }

    // 4) 알림 권한
    if (notificationsGranted) {
      passed++;
      parts.add("알림 권한 허용");
    } else {
      parts.add("알림 권한 없음");
      fixes.add("알림 권한이 없어 하차 알림이 보이지 않습니다 — 앱 알림을 허용하세요");
    }

    StringBuilder summary = new StringBuilder();
    for (int i = 0; i < parts.size(); i++) {
      if (i > 0) summary.append(" · ");
      summary.append(parts.get(i));
    }
    String title =
        passed == TOTAL
            ? "단축어 설정 점검 통과"
            : "단축어 설정 점검 " + passed + "/" + TOTAL + " — " + (TOTAL - passed) + "개 확인 필요";
    return new Result(passed, title, summary.toString(), fixes);
  }

  /**
   * v0.1.2: 로컬 트리거 서버의 보안 경계 한 줄 — 단축어 안내 카드에 그대로 보여 준다.
   * 서버는 이 기기의 IP·localhost 같은 로컬 Host와 같은 출처의 요청만 받고, 외부 도메인(DNS
   * 리바인딩) · 다른 웹페이지(Origin)의 요청은 403으로 거절한다(TriggerServer v0.1.2).
   */
  public static String boundaryNote() {
    return "보안: 로컬 주소(Host)로 온 요청만 응답합니다 — 외부 도메인·다른 웹페이지의 요청은 403으로 거절합니다.";
  }

  /**
   * v0.1.1: 360dp 화면의 카드 안쪽(288dp)에 들어가는지 보는 배지 폭 추정(dp, 좌우 패딩 16dp 포함).
   * {@link AppSummary#badgeWidthDp(String)}와 같은 보수적 글자 폭을 쓴다.
   */
  public static float badgeWidthDp(String text) {
    return AppSummary.badgeWidthDp(text);
  }
}
