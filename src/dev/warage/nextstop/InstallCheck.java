// SPDX-License-Identifier: GPL-3.0-only
// NextStop — pure-Java pre-install compatibility check for the in-app update (v0.1.40, PadCTS v1.3.22 ·
// PadFont v1.3.19 · PayCal v0.6.7 · PadGuard v0.3.13 parity). Android's package installer only says
// "App not installed" when the downloaded APK was signed with a different key, when its versionCode is
// lower than the installed one, or when the package name differs. This class decides that up front so
// the app can show a clear explanation instead of letting the installer fail silently.
package dev.warage.nextstop;

import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

/**
 * Pure-Java install compatibility rules (no Android imports, JVM-testable). Unknown archive values
 * (empty package name · empty signers · versionCode 0) never block: the system installer stays the
 * final authority.
 */
public final class InstallCheck {
  /** The downloaded APK may be installed over the running app. */
  public static final String OK = "ok";
  /** Installed app and downloaded APK are signed by different keys. */
  public static final String SIGNER_MISMATCH = "signer_mismatch";
  /** Downloaded APK has a lower versionCode than the installed app. */
  public static final String DOWNGRADE = "downgrade";
  /** Downloaded APK is a different package. */
  public static final String PACKAGE_MISMATCH = "package_mismatch";
  /** v0.1.40: conflicted-install dialog title — {@code 업데이트를 설치할 수 없어요}. */
  public static final String BLOCKED_TITLE = "업데이트를 설치할 수 없어요";
  /**
   * v0.1.43(SmoothOS v0.6.4 · PadCTS v1.3.25 · PadFont v1.3.23 패리티): downloaded APK requires an Android
   * API newer than this device's SDK.
   */
  public static final String MIN_SDK = "minsdk";
  /**
   * v0.1.43: downloaded APK's versionCode equals the installed app's — installing changes nothing.
   */
  public static final String SAME_VERSION = "same";
  /** v0.1.43: label of the disabled primary button on a blocked waiting APK — {@code 설치할 수 없어요}. */
  public static final String BLOCKED_CTA = "설치할 수 없어요";
  /** v0.1.43: hint under a blocked callout pointing at the [파일 지우기] shortcut. */
  public static final String DELETE_HINT = "[파일 지우기]로 지우고 공식 릴리스를 다시 확인해 주세요.";

  private InstallCheck() {}

  /**
   * Turns a set of certificate fingerprints (lower/upper-case SHA-256 hex) into one canonical
   * comma-joined value: trimmed, lower-cased, de-duplicated and sorted so signer order does not
   * matter. Returns "" when nothing usable was supplied.
   */
  public static String normalizeFingerprints(String[] sha256Hexes) {
    if (sha256Hexes == null) return "";
    TreeSet<String> set = new TreeSet<>();
    for (String h : sha256Hexes) {
      if (h == null) continue;
      String t = h.trim().toLowerCase(Locale.ROOT);
      if (!t.isEmpty()) set.add(t);
    }
    StringBuilder sb = new StringBuilder();
    for (String h : set) {
      if (sb.length() > 0) sb.append(',');
      sb.append(h);
    }
    return sb.toString();
  }

  /** True when both canonical signer sets are known and identical. */
  public static boolean sameSigners(String installedSigners, String archiveSigners) {
    if (installedSigners == null || archiveSigners == null) return false;
    String a = installedSigners.trim().toLowerCase(Locale.ROOT);
    String b = archiveSigners.trim().toLowerCase(Locale.ROOT);
    if (a.isEmpty() || b.isEmpty()) return false;
    return a.equals(b);
  }

  /**
   * True when every signer fingerprint of the installed app also appears in the archive's signer
   * list. An ordinary re-sign gives two equal sets, which {@link #sameSigners} already accepts.
   * With Android's APK Signature Scheme v3 key rotation the new APK's signing history
   * ({@code getSigningCertificateHistory()}) lists its new key first and the previous key that
   * signed the installed app after it, so the installed set is a strict subset while Android
   * still accepts the update through the lineage proof. Parity with UpdateCenter's
   * signerSetCoveredBy rule.
   */
  public static boolean signersCoverInstalled(String installedSigners, String archiveSigners) {
    if (installedSigners == null || archiveSigners == null) return false;
    String a = installedSigners.trim().toLowerCase(Locale.ROOT);
    String b = archiveSigners.trim().toLowerCase(Locale.ROOT);
    if (a.isEmpty() || b.isEmpty()) return false;
    Set<String> archive = new TreeSet<>();
    for (String s : b.split(",")) {
      String t = s.trim();
      if (!t.isEmpty()) archive.add(t);
    }
    if (archive.isEmpty()) return false;
    int count = 0;
    for (String s : a.split(",")) {
      String t = s.trim();
      if (t.isEmpty()) continue;
      count++;
      if (!archive.contains(t)) return false;
    }
    return count > 0;
  }

  /** True when the archive would be refused with INSTALL_FAILED_VERSION_DOWNGRADE. */
  public static boolean isDowngrade(long installedVersionCode, long archiveVersionCode) {
    return installedVersionCode > 0
        && archiveVersionCode > 0
        && archiveVersionCode < installedVersionCode;
  }

  /**
   * Returns one of {@link #OK}, {@link #PACKAGE_MISMATCH}, {@link #SIGNER_MISMATCH} or
   * {@link #DOWNGRADE}. Unknown archive values (null/blank signers, versionCode 0) never block
   * the install: the system installer stays the final authority.
   */
  public static String check(
      String installedPackage,
      String archivePackage,
      String installedSigners,
      String archiveSigners,
      long installedVersionCode,
      long archiveVersionCode) {
    if (installedPackage != null
        && archivePackage != null
        && !archivePackage.trim().isEmpty()
        && !installedPackage.equals(archivePackage.trim())) {
      return PACKAGE_MISMATCH;
    }
    if (archiveSigners != null
        && !archiveSigners.trim().isEmpty()
        && installedSigners != null
        && !installedSigners.trim().isEmpty()
        && !sameSigners(installedSigners, archiveSigners)
        && !signersCoverInstalled(installedSigners, archiveSigners)) {
      return SIGNER_MISMATCH;
    }
    if (isDowngrade(installedVersionCode, archiveVersionCode)) return DOWNGRADE;
    return OK;
  }

  /** Dialog title for a blocked install. */
  public static String titleText() {
    return BLOCKED_TITLE;
  }

  /** Dialog body explaining {@code reason} (the blocking reasons only; "" otherwise). */
  public static String messageText(String reason) {
    if (SIGNER_MISMATCH.equals(reason)) {
      return "설치된 NextStop과 내려받은 APK의 서명 키가 달라 안드로이드가 덮어쓰기 설치를 거부해요. 설정에서 NextStop을 삭제한 뒤 릴리스 페이지의 새 APK를 설치해 주세요.";
    }
    if (DOWNGRADE.equals(reason)) {
      return "내려받은 APK의 버전 코드가 지금 설치된 NextStop보다 낮아 안드로이드가 다운그레이드 설치를 거부해요. 릴리스 페이지에서 최신 APK를 다시 받아 주세요.";
    }
    if (PACKAGE_MISMATCH.equals(reason)) {
      return "내려받은 APK의 패키지 이름이 NextStop과 달라 설치할 수 없어요. 릴리스 페이지에서 NextStop의 정식 APK를 받아 주세요.";
    }
    return "";
  }

  /** Short one-line status shown in the update card for {@code reason} ("" otherwise). */
  public static String statusText(String reason) {
    if (SIGNER_MISMATCH.equals(reason)) {
      return "서명 키가 달라 덮어쓰기 설치가 거부돼요. 안내를 확인해 주세요.";
    }
    if (DOWNGRADE.equals(reason)) {
      return "내려받은 APK가 설치된 버전보다 낮아 설치할 수 없어요.";
    }
    if (PACKAGE_MISMATCH.equals(reason)) {
      return "패키지 이름이 달라 이 앱 위에 설치할 수 없어요.";
    }
    return "";
  }

  /**
   * v0.1.43(SmoothOS v0.6.4 · PadCTS v1.3.25 · PadFont v1.3.23 패리티): one decision for whether the waiting
   * APK can be installed at all. An install-check block ({@link #SIGNER_MISMATCH} · {@link #DOWNGRADE} ·
   * {@link #PACKAGE_MISMATCH}) comes first, then a minSdk newer than the device SDK ({@link #MIN_SDK}) and
   * finally a versionCode equal to the installed app's ({@link #SAME_VERSION}). Unknown values (0) never raise
   * a false block and minSdk is checked before the same versionCode. Returns {@link #OK} when it may proceed.
   */
  public static String pendingBlock(
      String blockReason,
      int minSdk,
      long archiveVersionCode,
      int deviceSdk,
      long installedVersionCode) {
    if (blockReason != null && !blockReason.trim().isEmpty() && !OK.equals(blockReason.trim())) {
      return blockReason.trim();
    }
    if (minSdk > 0 && deviceSdk > 0 && minSdk > deviceSdk) return MIN_SDK;
    if (archiveVersionCode > 0L
        && installedVersionCode > 0L
        && archiveVersionCode == installedVersionCode) {
      return SAME_VERSION;
    }
    return OK;
  }

  /** v0.1.43: true when {@code block} is any blocking reason (not null, not blank, not OK). */
  public static boolean isBlocked(String block) {
    return block != null && !block.trim().isEmpty() && !OK.equals(block.trim());
  }

  /** v0.1.43: label of the disabled primary button for a blocked waiting APK ({@code 설치할 수 없어요}). */
  public static String blockedCta() {
    return BLOCKED_CTA;
  }

  /**
   * v0.1.43: one-paragraph reason a blocked waiting APK cannot be installed. A minSdk / same-versionCode block
   * uses the waiting APK's own compat notice ({@code compatNotice}); a signer · downgrade · package block uses
   * {@link #messageText(String)}. Non-blocking values and unknown reasons fall back to the generic title.
   */
  public static String blockedBody(String block, String compatNotice) {
    if (!isBlocked(block)) return "";
    if (MIN_SDK.equals(block) || SAME_VERSION.equals(block)) {
      String notice = compatNotice == null ? "" : compatNotice.trim();
      if (!notice.isEmpty()) return notice;
    } else {
      String msg = messageText(block);
      if (!msg.isEmpty()) return msg;
    }
    return BLOCKED_TITLE;
  }

  /**
   * v0.1.43: blocked callout body — the reason followed by {@link #DELETE_HINT} so the card and popup point at
   * the [파일 지우기] shortcut. Empty for a non-blocking value.
   */
  public static String blockedCalloutBody(String block, String compatNotice) {
    if (!isBlocked(block)) return "";
    return blockedBody(block, compatNotice) + "\n" + DELETE_HINT;
  }

  /**
   * v1.0.0 최종 감사: 차단 사유의 짧은 이름 — 진단 보고서 한 줄과 요약에 쓴다.
   * {@code 서명 불일치} · {@code 다운그레이드} · {@code 패키지 불일치} · {@code minSdk 초과} · {@code 같은 versionCode}.
   * 차단이 아니거나 모르는 값이면 빈 문자열.
   */
  public static String shortLabel(String block) {
    if (block == null) return "";
    String b = block.trim();
    if (SIGNER_MISMATCH.equals(b)) return "서명 불일치";
    if (DOWNGRADE.equals(b)) return "다운그레이드";
    if (PACKAGE_MISMATCH.equals(b)) return "패키지 불일치";
    if (MIN_SDK.equals(b)) return "minSdk 초과";
    if (SAME_VERSION.equals(b)) return "같은 versionCode";
    return "";
  }

  /**
   * v1.0.0 최종 감사: 진단 보고서에 남기는 설치 차단 한 줄 —
   * {@code 설치 차단: 서명 불일치 — [파일 지우기]로 지우고 공식 릴리스를 다시 확인해 주세요.}.
   *
   * <p>예전에는 진단 보고서가 대기 APK의 정보·사전 안내는 적었지만, 서명 불일치·다운그레이드·패키지 불일치로
   * 설치가 막힌 파일이라는 사실은 어디에도 없어서 사용자가 [진단 공유]를 보내도 "설치할 수 없어요"의
   * 이유를 알 수 없었다. minSdk 초과·같은 versionCode는 이미 사전 안내 줄(pendingCompatNotice)이
   * 이름을 대므로 여기서는 빈 문자열을 돌려 중복 줄을 만들지 않는다. 차단이 아니어도 빈 문자열.
   */
  public static String blockReportLine(String block) {
    if (!isBlocked(block)) return "";
    String b = block.trim();
    if (MIN_SDK.equals(b) || SAME_VERSION.equals(b)) return "";
    String label = shortLabel(b);
    if (label.isEmpty()) return "";
    return "설치 차단: " + label + " — " + DELETE_HINT;
  }

  /**
   * v0.1.43(SmoothOS v0.6.5 패리티): 설치 상태 캐시 스탬프 — {@code versionCode|lastUpdateTime}. 둘 다 0 이하이면
   * 빈 문자열(모름)이고, 음수는 0으로 다듬는다.
   */
  public static String installedStamp(long versionCode, long lastUpdateTime) {
    if (versionCode <= 0L && lastUpdateTime <= 0L) return "";
    return Math.max(0L, versionCode) + "|" + Math.max(0L, lastUpdateTime);
  }

  /**
   * v0.1.43(SmoothOS v0.6.5 패리티): 설치 상태 캐시가 옛 패키지 기준인지 — 캐시 스탬프와 현재 스탬프가 둘 다
   * 알려져 있고 서로 다를 때만 참. 첫 읽기(빈 스탬프)나 읽기 실패(빈 스탬프)는 아무것도 버리지 않는다.
   */
  public static boolean installedStateStale(String cachedStamp, String currentStamp) {
    final String cached = cachedStamp == null ? "" : cachedStamp;
    final String current = currentStamp == null ? "" : currentStamp;
    if (cached.isEmpty() || current.isEmpty()) return false;
    return !cached.equals(current);
  }
}
