// SPDX-License-Identifier: GPL-3.0-only
// NextStop v0.1.43 — [되돌리기] 1회용 스태시 홀더 (SmoothOS v0.6.5 · PadCTS v1.3.26 패리티, 순수 Java).
package dev.warage.nextstop;

/**
 * v0.1.43(SmoothOS v0.6.5 · PadCTS v1.3.26 패리티): [기록 비우기] 직후 한 번만 [되돌리기]할 수 있도록
 * 지운 확인·다운로드 기록의 원문 JSON과 건수를 잠깐 들고 있는 홀더.
 *
 * <p>v0.1.40~v0.1.42까지 UpdateCenter의 정적 volatile 필드 넷({@code clearedCheckSnapshot} ·
 * {@code clearedCheckCount} · {@code clearedDownloadSnapshot} · {@code clearedDownloadCount})과 그 주변
 * 분기가 하던 일을 하나의 순수 Java 홀더로 옮겼습니다. {@link UpdateCenter}는 정적 인스턴스 하나를
 * 기록 잠금({@code CHECK_HISTORY_LOCK} · {@code DOWNLOAD_HISTORY_LOCK}) 안에서 씁니다.
 *
 * <ul>
 *   <li>{@link #stashCheck(String, int)} · {@link #stashDownload(String, int)} — 지운 기록 원문과 건수를
 *       보관합니다. null 원문은 빈 문자열, 음수 건수는 0으로 다듬습니다. 빈 원문·0건으로 부르면 이전
 *       보관분을 지웁니다(손상 prefs에서 옛 스태시가 새 비우기 뒤에 되살아나지 않게).</li>
 *   <li>{@link #undoableCheckCount(String)} · {@link #undoableDownloadCount(String)} — 보관분이 남아 있고
 *       건수 &gt; 0이며 그사이 새 기록이 저장되지 않았을 때만({@link UpdateHistory#canUndo} ·
 *       {@link DownloadHistory#canUndo}) 보관 건수를 돌려줍니다. 아니면 0.</li>
 *   <li>{@link #takeCheck()} · {@link #takeDownload()} — 1회용 소비. 성공·실패와 무관하게 보관분을 비우고
 *       남아 있으면 그 값을, 없으면 null을 돌려줍니다.</li>
 * </ul>
 */
final class UndoStash {
  /** 보관한 확인 기록 한 벌 — 원문 JSON과 그 안의 유효 기록 건수. */
  static final class Check {
    final String raw;
    final int count;

    Check(String raw, int count) {
      this.raw = raw == null ? "" : raw;
      this.count = Math.max(0, count);
    }
  }

  /** 보관한 다운로드 기록 한 벌 — 원문 JSON과 그 안의 유효 기록 건수. */
  static final class Download {
    final String raw;
    final int count;

    Download(String raw, int count) {
      this.raw = raw == null ? "" : raw;
      this.count = Math.max(0, count);
    }
  }

  private String checkRaw = "";
  private int checkCount = 0;
  private String downloadRaw = "";
  private int downloadCount = 0;

  /** 지운 확인 기록을 한 번의 [되돌리기] 동안 보관한다. 빈 원문·0건이면 이전 보관분을 비운다. */
  synchronized void stashCheck(String raw, int count) {
    checkRaw = raw == null ? "" : raw;
    checkCount = Math.max(0, count);
    if (checkRaw.isEmpty() || checkCount <= 0) {
      checkRaw = "";
      checkCount = 0;
    }
  }

  /**
   * [되돌리기] 확인 창을 다시 띄워도 되는지 — 보관분이 남아 있고(count &gt; 0) 그사이 새 확인 기록이
   * 저장되지 않았을 때만 보관 건수(양수)를 돌려준다. 아니면 0.
   */
  synchronized int undoableCheckCount(String storedRaw) {
    return UpdateHistory.canUndo(checkRaw, checkCount, storedRaw) ? checkCount : 0;
  }

  /** 마지막으로 지운 확인 기록 건수(그사이 새 기록이 되돌리기를 막았어도 보관 건수). 없으면 0. */
  synchronized int clearedCheckCount() {
    return checkCount;
  }

  /** 확인 기록 보관분을 1회용으로 꺼낸다 — 부르는 즉시 비운다. 보관분이 없으면 null. */
  synchronized Check takeCheck() {
    final Check out = checkRaw.isEmpty() || checkCount <= 0 ? null : new Check(checkRaw, checkCount);
    checkRaw = "";
    checkCount = 0;
    return out;
  }

  /** 지운 다운로드 기록을 한 번의 [되돌리기] 동안 보관한다. 빈 원문·0건이면 이전 보관분을 비운다. */
  synchronized void stashDownload(String raw, int count) {
    downloadRaw = raw == null ? "" : raw;
    downloadCount = Math.max(0, count);
    if (downloadRaw.isEmpty() || downloadCount <= 0) {
      downloadRaw = "";
      downloadCount = 0;
    }
  }

  /**
   * [되돌리기] 확인 창을 다시 띄워도 되는지 — 보관분이 남아 있고(count &gt; 0) 그사이 새 다운로드 기록이
   * 저장되지 않았을 때만 보관 건수(양수)를 돌려준다. 아니면 0.
   */
  synchronized int undoableDownloadCount(String storedRaw) {
    return DownloadHistory.canUndo(downloadRaw, downloadCount, storedRaw) ? downloadCount : 0;
  }

  /** 마지막으로 지운 다운로드 기록 건수. 없으면 0. */
  synchronized int clearedDownloadCount() {
    return downloadCount;
  }

  /** 다운로드 기록 보관분을 1회용으로 꺼낸다 — 부르는 즉시 비운다. 보관분이 없으면 null. */
  synchronized Download takeDownload() {
    final Download out =
        downloadRaw.isEmpty() || downloadCount <= 0 ? null : new Download(downloadRaw, downloadCount);
    downloadRaw = "";
    downloadCount = 0;
    return out;
  }
}
