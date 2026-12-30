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
}
