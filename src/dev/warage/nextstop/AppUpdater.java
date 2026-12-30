// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.nextstop;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Pure-Java update core for NextStop v1.2 (no Android imports, so the desktop JVM tests cover
 * every decision the app makes: GitHub release JSON parsing, semver comparison, SHA-256
 * verification and the daily check interval).
 *
 * <p>The app side ({@link UpdateCenter}) only adds Android glue: SharedPreferences, the download
 * cache, the glass pop-up dialog and the install intent.
 */
public final class AppUpdater {
  private AppUpdater() {}

  /** GitHub repository the in-app updater checks. */
  public static final String REPO = "WaraGe/NextStop";
  /** Latest published (non-prerelease) release API endpoint. */
  public static final String API_LATEST = "https://api.github.com/repos/" + REPO + "/releases/latest";
  /** Human-readable release page (also used for the manual link). */
  public static final String RELEASES_LATEST = "https://github.com/" + REPO + "/releases/latest";
  /**
   * Release page of one tag. Used when the REST API is unavailable (v1.1.2): the
   * {@code /releases/latest} redirect gives the tag, the download URLs follow the repository's
   * {@code NextStop-<version>.apk} naming rule.
   */
  public static final String RELEASES_TAG_BASE = "https://github.com/" + REPO + "/releases/tag/";
  /** Tagged asset download base (fallback path). */
  public static final String RELEASES_DOWNLOAD_BASE =
      "https://github.com/" + REPO + "/releases/download/";
  /** v0.0.2: single source of the app version for the updater User-Agent and the trigger server /ping. */
  public static final String VERSION = "0.1.42";
  /** User-Agent sent with every update request. */
  public static final String USER_AGENT = "NextStop/" + VERSION;
  /**
   * v0.1.24 (PadCTS v1.3.3 / PadRemote v0.1.21 cross-patch): maximum length of any update URL
   * (check, tag Location, download and redirect hops). GitHub's real release-asset 302 Location
   * carries a signed query of about 955 characters (measured 2026-12-29), so the cap must stay at
   * 2048.
   */
  public static final int DOWNLOAD_URL_MAX = 2048;
  /** v0.1.23: 리다이렉트를 직접 따라갈 때 최대 홉 수 — API 확인·태그 확인·다운로드 모두 같은 상한(5홉). */
  public static final int MAX_REDIRECT_HOPS = 5;
  /** Connect/read timeout for the release check. */
  public static final int TIMEOUT_MS = 8000;
  /** Download timeout for the APK (bytes can be slower than the JSON check). */
  public static final int DOWNLOAD_TIMEOUT_MS = 20000;
  /** Maximum APK size accepted from the update asset (sanity cap). v0.1.30: 64 MB (PadFont v1.3.8 parity). */
  public static final int MAX_APK_BYTES = 64 * 1024 * 1024;
  /** v0.1.30: maximum download tries (the first attempt + two retries) for one update APK. */
  public static final int DOWNLOAD_MAX_TRIES = 3;
  /**
   * v0.1.30: pause before a retry grows linearly by failed attempt — 800 ms after the first
   * failure, 1,600 ms after the second (PadFont v1.3.8 / SmoothOS UpdateFeed.downloadWithRetries).
   */
  public static final long DOWNLOAD_RETRY_BASE_MS = 800L;
  /**
   * v0.1.31 (PayCal v0.5.6 cross-patch): whole-download time budget (3 minutes) for one update
   * APK — every attempt, retry pause, redirect hop and read shares this one monotonic deadline
   * ({@link #downloadDeadline(long)}, {@link UpdateCheck#expired(long, long)}).
   */
  public static final int DOWNLOAD_TOTAL_MS = 180_000;
  /** Automatic check interval: once a day after a successful check. */
  public static final long CHECK_INTERVAL_MS = 24L * 60L * 60L * 1000L;
  /** After a failed check (offline / 403), try again quietly this much sooner than a full day. */
  public static final long FAILED_RETRY_MS = 15L * 60L * 1000L;
  /** How long [나중에] (later) holds back the automatic prompt for the same version. */
  public static final long SNOOZE_MS = 24L * 60L * 60L * 1000L;

  public static final String APK_PREFIX = "NextStop-";
  public static final String APK_SUFFIX = ".apk";
  public static final String SHA_SUFFIX = ".apk.sha256";
  /** Authority of the app-private ContentProvider that serves only cache/updates/*.apk. */
  public static final String PROVIDER_AUTHORITY = "dev.warage.nextstop.updates";
  public static final String APK_MIME = "application/vnd.android.package-archive";

  // ---------------------------------------------------------------- data

  /** One release asset from the GitHub API. */
  public static final class Asset {
    public final String name;
    public final String url;
    public final long size;
    /** API "digest" field, e.g. "sha256:ab12…"; may be null on older GitHub responses. */
    public final String digest;

    public Asset(String name, String url, long size, String digest) {
      this.name = name == null ? "" : name;
      this.url = url == null ? "" : url;
      this.size = size;
      this.digest = digest;
    }
  }

  /** Parsed subset of GitHub's /releases/latest response. */
  public static final class ReleaseInfo {
    public final String tag;
    public final String version;
    public final String name;
    public final String body;
    public final String htmlUrl;
    public final List<Asset> assets;
    public final boolean prerelease;
    public final boolean draft;

    public ReleaseInfo(
        String tag,
        String version,
        String name,
        String body,
        String htmlUrl,
        List<Asset> assets) {
      this(tag, version, name, body, htmlUrl, assets, false, false);
    }

    public ReleaseInfo(
        String tag,
        String version,
        String name,
        String body,
        String htmlUrl,
        List<Asset> assets,
        boolean prerelease,
        boolean draft) {
      this.tag = tag == null ? "" : tag;
      this.version = version == null ? "" : version;
      this.name = name == null ? "" : name;
      this.body = body == null ? "" : body;
      this.htmlUrl = htmlUrl == null ? "" : htmlUrl;
      this.assets = assets == null ? Collections.<Asset>emptyList() : assets;
      this.prerelease = prerelease;
      this.draft = draft;
    }

    /** First line of the release notes, for compact status text. */
    public String title() {
      if (!name.isEmpty()) return name;
      return version.isEmpty() ? tag : "v" + version;
    }
  }

  /** Result of checking the latest release: either ok with a release, or an error message. */
  public static final class CheckResult {
    public final boolean ok;
    public final ReleaseInfo release;
    public final String error;

    private CheckResult(boolean ok, ReleaseInfo release, String error) {
      this.ok = ok;
      this.release = release;
      this.error = error;
    }

    public static CheckResult ok(ReleaseInfo release) {
      return new CheckResult(true, release, null);
    }

    public static CheckResult error(String error) {
      return new CheckResult(false, null, error == null ? "" : error);
    }
  }

  // ---------------------------------------------------------------- versions

  /** Strips a leading "v"/"V" and whitespace from a release tag ("v1.0.0" → "1.0.0"). */
  public static String normalizeVersion(String tag) {
    if (tag == null) return "";
    String v = tag.trim();
    if (v.startsWith("v") || v.startsWith("V")) v = v.substring(1);
    return v.trim();
  }

  /** Builds the APK file name for a version ("1.0.0" → "NextStop-1.0.0.apk"). v0.1.16: 버전이 아닌 값은 "". */
  public static String apkFileName(String version) {
    String v = normalizeVersion(version);
    if (!isVersionToken(v)) return "";
    return APK_PREFIX + v + APK_SUFFIX;
  }

  /**
   * v0.1.16: 정규화한 버전 문자열이 실제 버전으로 쓸 수 있는지 판정한다.
   *
   * <p>비지 않고 64자 이하이며, 릴리스 태그 문자(a-z A-Z 0-9 . _ - +)만 쓰고, ASCII 숫자를 하나 이상
   * 포함해야 한다. {@code normalizeVersion("v")}·{@code "vv"→"v"}·{@code "v-"}·{@code "v."}처럼
   * 숫자가 없는 값은 버전이 아니라 빈 정규화 버전으로 보고 거절한다(예전에는 "vv"·"v-"·"v."가
   * 버전으로 통과하고 {@code apkFileName("v")}가 "NextStop-.apk"를 만들었다).
   */
  public static boolean isVersionToken(String version) {
    if (version == null) return false;
    String v = normalizeVersion(version);
    if (v.isEmpty() || v.length() > 64) return false;
    boolean digit = false;
    for (int i = 0; i < v.length(); i++) {
      char c = v.charAt(i);
      if (c >= '0' && c <= '9') {
        digit = true;
        continue;
      }
      if (!isReleaseTagChar(c)) return false;
    }
    return digit;
  }

  /**
   * Compares two dotted versions numerically: negative when {@code a < b}, zero when equal,
   * positive when {@code a > b}. A pre-release suffix ("-beta.2" / "+build") sorts before the
   * plain release of the same core version; missing numeric parts count as 0.
   */
  public static int compareVersions(String a, String b) {
    String va = normalizeVersion(a);
    String vb = normalizeVersion(b);
    String coreA = core(va);
    String coreB = core(vb);
    String[] pa = coreA.isEmpty() ? new String[0] : coreA.split("\\.");
    String[] pb = coreB.isEmpty() ? new String[0] : coreB.split("\\.");
    int n = Math.max(pa.length, pb.length);
    for (int i = 0; i < n; i++) {
      // v0.1.14: 숫자 부분은 ASCII 0~9만 읽고 자릿수 제한 없이 비교한다 — 예전 `Integer.parseInt`는
      // 전각·아랍어 숫자("١٢")까지 받아들이고, int를 넘는 숫자(0.1.10000000000)를 0으로 꺾어 버렸다.
      String na = i < pa.length ? leadingDigits(pa[i]) : "";
      String nb = i < pb.length ? leadingDigits(pb[i]) : "";
      int c = compareNumeric(na.isEmpty() ? "0" : na, nb.isEmpty() ? "0" : nb);
      if (c != 0) return c < 0 ? -1 : 1;
    }
    boolean preA = hasPrerelease(va);
    boolean preB = hasPrerelease(vb);
    if (preA != preB) return preA ? -1 : 1;
    if (preA) return comparePrerelease(preSuffix(va), preSuffix(vb));
    return 0;
  }

  /**
   * v0.0.4: 시맨틱 버전의 사전 릴리스 식별자를 점으로 나눠 비교한다.
   * 숫자 식별자는 수로 비교해 "beta.2 < beta.10"이 되고(예전에는 문자열 비교라 반대였다),
   * 숫자 식별자는 영숫자 식별자보다 낮으며, 식별자가 적은 쪽이 낮다(1.0-alpha < 1.0-alpha.1).
   */
  private static int comparePrerelease(String a, String b) {
    String[] pa = a.split("\\.", -1);
    String[] pb = b.split("\\.", -1);
    int n = Math.max(pa.length, pb.length);
    for (int i = 0; i < n; i++) {
      if (i >= pa.length) return -1;
      if (i >= pb.length) return 1;
      String x = pa[i];
      String y = pb[i];
      boolean nx = isDigits(x);
      boolean ny = isDigits(y);
      int c;
      if (nx && ny) {
        c = compareNumeric(x, y);
      } else if (nx != ny) {
        c = nx ? -1 : 1;
      } else {
        c = x.compareTo(y);
      }
      if (c != 0) return c < 0 ? -1 : 1;
    }
    return 0;
  }

  private static boolean isDigits(String s) {
    if (s == null || s.isEmpty()) return false;
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (c < '0' || c > '9') return false;
    }
    return true;
  }

  /** 앞의 0을 무시하고 자릿수 → 사전순으로 비교한다(아주 긴 숫자도 int 범위 넘김 없음). */
  private static int compareNumeric(String x, String y) {
    String a = stripLeadingZeros(x);
    String b = stripLeadingZeros(y);
    if (a.length() != b.length()) return a.length() < b.length() ? -1 : 1;
    int c = a.compareTo(b);
    return c == 0 ? 0 : (c < 0 ? -1 : 1);
  }

  private static String stripLeadingZeros(String s) {
    int i = 0;
    while (i < s.length() - 1 && s.charAt(i) == '0') i++;
    return s.substring(i);
  }

  /** True when {@code latest} is strictly newer than {@code current}. */
  public static boolean isNewer(String current, String latest) {
    return compareVersions(latest, current) > 0;
  }

  private static String core(String v) {
    int cut = v.length();
    int dash = v.indexOf('-');
    if (dash >= 0 && dash < cut) cut = dash;
    int plus = v.indexOf('+');
    if (plus >= 0 && plus < cut) cut = plus;
    return v.substring(0, cut).trim();
  }

  private static boolean hasPrerelease(String v) {
    int cut = v.indexOf('+');
    String noBuild = cut >= 0 ? v.substring(0, cut) : v;
    return noBuild.indexOf('-') >= 0;
  }

  private static String preSuffix(String v) {
    int cut = v.indexOf('+');
    String noBuild = cut >= 0 ? v.substring(0, cut) : v;
    int dash = noBuild.indexOf('-');
    return dash >= 0 ? noBuild.substring(dash + 1) : "";
  }

  /**
   * v0.1.14: 버전 부분의 앞쪽 ASCII 0~9 숫자만. 전각·아랍어 숫자(Character.isDigit)는 숫자로 보지 않는다.
   * 길이 제한 없이 문자열로 돌려줘 {@link #compareNumeric}으로 자릿수·값을 비교한다(overflow 없음).
   */
  private static String leadingDigits(String part) {
    if (part == null || part.isEmpty()) return "";
    int i = 0;
    while (i < part.length() && part.charAt(i) >= '0' && part.charAt(i) <= '9') i++;
    return i == 0 ? "" : part.substring(0, i);
  }

  /** True when the automatic daily check should run now. */
  public static boolean shouldAutoCheck(long lastCheckMs, long nowMs) {
    return shouldAutoCheck(lastCheckMs, true, nowMs);
  }

  /**
   * True when the automatic check should run now: a full day after a successful check, but only
   * {@link #FAILED_RETRY_MS} after a failed one (offline / 403) so one transient error no longer
   * hides a new release for 24 hours.
   */
  public static boolean shouldAutoCheck(long lastCheckMs, boolean lastCheckOk, long nowMs) {
    if (lastCheckMs <= 0L) return true;
    if (nowMs < lastCheckMs) return true; // clock moved back: check rather than wait forever
    return nowMs - lastCheckMs >= (lastCheckOk ? CHECK_INTERVAL_MS : FAILED_RETRY_MS);
  }

  /** True while [나중에] (later) holds back the automatic prompt for the same version. */
  public static boolean snoozeActive(
      String version, String snoozedVersion, long snoozedUntilMs, long nowMs) {
    if (version == null || version.isEmpty() || snoozedVersion == null) return false;
    if (!version.equals(snoozedVersion)) return false;
    return snoozedUntilMs > 0L && nowMs < snoozedUntilMs && nowMs >= snoozedUntilMs - SNOOZE_MS;
  }

  /** Version inside a release APK file name ("NextStop-1.1.1.apk" → "1.1.1"), or "". */
  public static String versionFromApkName(String name) {
    if (name == null) return "";
    String n = name.trim();
    if (!n.startsWith(APK_PREFIX) || !n.endsWith(APK_SUFFIX)) return "";
    String v = n.substring(APK_PREFIX.length(), n.length() - APK_SUFFIX.length());
    return v.trim();
  }

  /**
   * True when a downloaded pending APK is still newer than the installed version. Once the user
   * has installed it (same or older), the cached file is stale and the card must stop offering it.
   */
  public static boolean pendingStillUseful(String pendingFileName, String currentVersion) {
    String pendingVersion = versionFromApkName(pendingFileName);
    if (pendingVersion.isEmpty()) return false;
    return isNewer(currentVersion, pendingVersion);
  }

  /** No pending APK was ever recorded (nothing to show, nothing to forget). */
  public static final int PENDING_NONE = 0;
  /** The recorded APK is a safe name, exists on disk and is still newer: offer it. */
  public static final int PENDING_USE = 1;
  /** A pending name is recorded but cannot be used (file gone, bad name, already installed): forget it. */
  public static final int PENDING_CLEAR = 2;

  /**
   * Decides what UpdateCenter.pendingApk() should do with the recorded pending APK name (v1.1.6).
   *
   * <p>v1.1.5 cleared the {@code pending_apk}/{@code pending_sha} preferences only when the APK was
   * stale (already installed). When the file was missing (the OS cleared {@code cache/updates},
   * the user removed it) or the stored name was not a safe file name, the method returned "" but
   * left both keys behind, so the stale name/SHA stayed in preferences forever. PENDING_CLEAR
   * tells the caller to remove both keys in every one of those cases.
   */
  public static int pendingState(
      String pendingFileName, boolean validName, boolean fileExists, String currentVersion) {
    return pendingState(pendingFileName, validName, fileExists, true, currentVersion);
  }

  /**
   * v0.0.8: 파일이 존재하는지({@code fileExists})뿐 아니라 실제로 온전한 APK인지({@code intact})까지
   * 본다. 이름만 남고 내용이 0바이트이거나 ZIP 서명이 깨진(다운로드 중단·손상) 파일은 설치 화면을
   * 열어 봐야 실패하므로 지금 지우도록 PENDING_CLEAR를 돌려준다.
   */
  public static int pendingState(
      String pendingFileName, boolean validName, boolean fileExists, boolean intact, String currentVersion) {
    if (pendingFileName == null || pendingFileName.isEmpty()) return PENDING_NONE;
    if (!validName || !fileExists || !intact) return PENDING_CLEAR;
    if (!pendingStillUseful(pendingFileName, currentVersion)) return PENDING_CLEAR;
    return PENDING_USE;
  }

  /**
   * v0.0.8: 받아 둔 APK 한 개가 온전한지 싸게 확인한다. 22바이트 미만·ZIP 로컬 헤더(PK\u0003\u0004)가
   * 아닌 파일은 거절하고, ZIP을 열어 {@code AndroidManifest.xml}과 {@code classes.dex} 항목이
   * 비어 있지 않고 실제로 첫 바이트를 읽을 수 있어야 한다(잘린 APK 거절).
   */
  public static boolean isIntactApk(File file) {
    // v0.1.3: 심볼릭 링크·디렉터리·특수 파일은 링크를 따라가지 않고 거절한다(다른 파일을 APK인 척 넘기지 않게).
    // v0.1.6: isRegularNoFollow 확인과 열기 사이에 파일이 심볼릭 링크로 바뀌는 TOCTOU를 막도록 파일을
    // NOFOLLOW_LINKS 스트림 하나로만 연다(예전에는 FileInputStream·ZipFile이 경로를 각각 다시 열며 링크를
    // 따라갔다). ZIP 항목도 같은 스트림 위의 ZipInputStream으로 읽는다.
    if (file == null || !isRegularNoFollow(file)) return false;
    try {
      java.nio.file.Path path = file.toPath();
      if (java.nio.file.Files.size(path) < 22L) return false;
      try (InputStream raw = java.nio.file.Files.newInputStream(path, java.nio.file.LinkOption.NOFOLLOW_LINKS);
          java.io.BufferedInputStream in = new java.io.BufferedInputStream(raw)) {
        in.mark(4);
        byte[] magic = new byte[4];
        int read = 0;
        while (read < 4) {
          int k = in.read(magic, read, 4 - read);
          if (k < 0) return false;
          read += k;
        }
        in.reset();
        if (magic[0] != 'P' || magic[1] != 'K' || magic[2] != 3 || magic[3] != 4) return false;
        boolean manifest = false;
        boolean dex = false;
        try (java.util.zip.ZipInputStream zip = new java.util.zip.ZipInputStream(in)) {
          java.util.zip.ZipEntry e;
          while ((!manifest || !dex) && (e = zip.getNextEntry()) != null) {
            String name = e.getName();
            boolean isManifest = "AndroidManifest.xml".equals(name);
            boolean isDex = "classes.dex".equals(name);
            if (!isManifest && !isDex) continue;
            if ((isManifest && manifest) || (isDex && dex)) continue;
            if (e.getSize() == 0L) return false;
            if (zip.read() < 0) return false; // 빈 항목(비어 있는 classes.dex 등)은 잘린 APK로 본다
            if (isManifest) manifest = true;
            else dex = true;
          }
        }
        return manifest && dex;
      }
    } catch (IOException | RuntimeException e) {
      return false;
    }
  }

  /**
   * v0.0.8: {@code cache/updates}에 남은 오래된·손상 APK를 정리한다. 기록된 {@code pendingFileName}이
   * 온전하고 지금 설치된 버전보다 새로울 때만 그 한 개를 남기고, 나머지 {@code NextStop-*.apk}(지난
   * 버전·손상 파일·기록이 가리키는 쓸 수 없는 파일 포함)를 지운 새 파일 이름 목록을 돌려준다.
   * {@code *.part}는 진행 중인 저장과 경합할 수 있어 건드리지 않는다(성공·실패 시 storeVerifiedApk가 정리).
   *
   * <p>v0.1.0: 정리 대상은 모두 {@code NextStop-} 접두 파일로 한정한다 — 지난 APK의
   * {@code NextStop-*.apk.idsig} 동반 파일도 함께 지우되, 남겨 둘 대기 APK의 idsig와 다른 앱의
   * {@code .apk}·{@code .idsig}·{@code .part}, 무관한 파일은 절대 건드리지 않는다.
   */
  public static List<String> cleanupStaleApks(File dir, String pendingFileName, String currentVersion) {
    List<String> removed = new ArrayList<>();
    // v0.1.5: cache/updates 자체가 심볼릭 링크면 그 대상 디렉터리의 파일을 정리하지 않는다(링크를 따라가지 않음).
    if (dir == null || isSymlink(dir) || !dir.isDirectory()) return removed;
    File[] files = dir.listFiles();
    if (files == null) return removed;
    String keep = pendingFileName == null ? "" : pendingFileName;
    if (!keep.isEmpty()) {
      boolean safe = isSafeApkName(keep);
      // v0.1.3: 링크를 따라가지 않는다 — 심볼릭 링크는 "온전한 대기 APK"가 아니다(지우고 링크만 제거).
      boolean exists = safe && isRegularNoFollow(new File(dir, keep));
      boolean intact = exists && isIntactApk(new File(dir, keep));
      if (pendingState(keep, safe, exists, intact, currentVersion) != PENDING_USE) keep = "";
    }
    long nowMs = System.currentTimeMillis();
    for (File f : files) {
      if (f == null) continue;
      boolean link = isSymlink(f);
      // 디렉터리·특수 파일(FIFO 등)은 건드리지 않는다. 링크는 링크 자체만 지운다(대상 파일은 그대로).
      if (!link && !isRegularNoFollow(f)) continue;
      String n = f.getName();
      boolean apk = n.startsWith(APK_PREFIX) && n.endsWith(APK_SUFFIX);
      boolean idsig = n.startsWith(APK_PREFIX) && n.endsWith(APK_SUFFIX + ".idsig");
      boolean part = n.startsWith(APK_PREFIX) && n.endsWith(APK_SUFFIX + ".part");
      if (!apk && !idsig && !part) continue;
      if (part && !link) {
        // v0.1.3: 진행 중인 저장과 경합하지 않도록 오래된(6시간 이상) NextStop-*.apk.part만 지운다.
        // 남겨 둘 대기 APK의 .part와 최근 파일, 다른 앱의 *.part는 절대 건드리지 않는다.
        if (n.equals(keep + ".part")) continue;
        long modified = f.lastModified();
        if (modified <= 0L || nowMs - modified < STALE_PART_AGE_MS) continue;
      }
      if (!keep.isEmpty() && (n.equals(keep) || n.equals(keep + ".idsig"))) continue;
      //noinspection ResultOfMethodCallIgnored
      if (f.delete()) removed.add(n);
    }
    Collections.sort(removed);
    return removed;
  }

  /** v0.1.3: 이만큼 오래된 고아 NextStop-*.apk.part(쓰다 중단된 찌꺼기)만 정리한다(6시간). */
  public static final long STALE_PART_AGE_MS = 6L * 60L * 60L * 1000L;

  /**
   * v0.1.3: 심볼릭 링크 자체인지 확인한다(대상을 따라가지 않음).
   * v0.1.32 감사 (PadCTS v1.3.12 패리티): 검사 자체가 예외(SecurityException 등)로 실패하면
   * 보안 검사는 fail-closed — 링크로 본다(예전에는 false로 통과시켰다).
   */
  public static boolean isSymlink(File f) {
    if (f == null) return false;
    try {
      return java.nio.file.Files.isSymbolicLink(f.toPath());
    } catch (RuntimeException e) {
      return true;
    }
  }

  /**
   * v0.1.36 (PayCal v0.6.2 · PadCTS v1.3.17 파리티): [파일 지우기] — 일반 파일은 지우고, 심볼릭
   * 링크는 링크 자체만 지운다(대상은 절대 따라가지 않음). 실제 디렉터리·특수 파일은 건드리지 않으며,
   * 이미 없는 경로는 지워진 것으로 본다. 지우고 나서 경로에 아무것도 남지 않았을 때만 true.
   */
  public static boolean deletePendingFile(File f) {
    if (f == null) return false;
    try {
      java.nio.file.Path p = f.toPath();
      if (java.nio.file.Files.isSymbolicLink(p)
          || java.nio.file.Files.isRegularFile(p, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
        java.nio.file.Files.deleteIfExists(p);
      }
      return !java.nio.file.Files.exists(p, java.nio.file.LinkOption.NOFOLLOW_LINKS);
    } catch (IOException | RuntimeException e) {
      return false;
    }
  }

  /**
   * v0.1.36 감사: 링크를 따라가지 않은 일반 파일의 크기(NOFOLLOW_LINKS) — 심볼릭 링크·디렉터리·특수
   * 파일·없는 경로는 0. pendingSizeBytes가 링크 대상 파일의 크기를 대기 APK 크기로 읽지 않게 한다.
   */
  public static long regularFileSizeNoFollow(File f) {
    if (f == null) return 0L;
    try {
      java.nio.file.attribute.BasicFileAttributes a =
          java.nio.file.Files.readAttributes(
              f.toPath(),
              java.nio.file.attribute.BasicFileAttributes.class,
              java.nio.file.LinkOption.NOFOLLOW_LINKS);
      return a.isRegularFile() ? Math.max(0L, a.size()) : 0L;
    } catch (IOException | RuntimeException e) {
      return 0L;
    }
  }

  /** v0.1.3: 링크를 따라가지 않았을 때 실제 일반 파일인지(NOFOLLOW_LINKS). 디렉터리·링크·특수 파일은 false. */
  public static boolean isRegularNoFollow(File f) {
    if (f == null) return false;
    try {
      return java.nio.file.Files.isRegularFile(f.toPath(), java.nio.file.LinkOption.NOFOLLOW_LINKS);
    } catch (RuntimeException e) {
      return false;
    }
  }

  /**
   * v0.1.37 (PayCal v0.6.3 · PadCTS v1.3.19 파리티): 받아 둔 APK의 SHA-256이 기록된 기대값과 같은지
   * 확인한다. 사라진 파일 · 빈 파일 · {@link #MAX_APK_BYTES}를 넘는 파일 · 심볼릭 링크 · 디렉터리 ·
   * 특수 파일 · 64-hex가 아닌 기대값은 해시하지 않고 거짓이다. 해시는 NOFOLLOW 스트림
   * ({@link #sha256Hex(File)})으로 읽는다.
   */
  public static boolean fileMatchesSha256(File file, String expectedHex) {
    if (file == null || isSymlink(file) || !isRegularNoFollow(file) || !isSha256Hex(expectedHex)) return false;
    long len = regularFileSizeNoFollow(file);
    if (len <= 0L || len > MAX_APK_BYTES) return false;
    try {
      return sha256Hex(file).equalsIgnoreCase(expectedHex.trim());
    } catch (IOException | RuntimeException e) {
      return false;
    }
  }

  /**
   * v0.1.37 (PayCal v0.6.3 · PadCTS v1.3.19 파리티): 받아 둔 APK의 SHA-256 일치 여부를 기억하는
   * 작은 캐시 — 경로·크기·수정 시각·기대 해시가 그대로면 679 KB APK를 카드 그리기마다 다시 해시하지
   * 않는다. 파일이 바뀌거나(다른 크기·수정 시각) 기대 해시가 바뀌면 다시 해시한다. 심볼릭 링크 ·
   * 디렉터리 · 특수 파일 · 잘못된 해시는 캐시하지 않고 거짓이며, 해시하지 못한 시도는 misses로 센다.
   */
  public static final class ShaMatchCache {
    private String key = "";
    private boolean matched;
    /** v0.1.37: 캐시가 그대로 맞은 횟수(해시 재실행 없음). */
    public int hits;
    /** v0.1.37: 실제로 파일을 해시한 횟수. */
    public int misses;

    public synchronized boolean matches(File file, String expectedHex) {
      String k = cacheKey(file, expectedHex);
      if (k.isEmpty()) {
        key = "";
        matched = false;
        // 링크·잘못된 해시·읽기 불가: 해시하지 않고 거짓.
        if (file == null || !isSha256Hex(expectedHex) || isSymlink(file) || !isRegularNoFollow(file)) return false;
        key = "";
        misses++;
        return fileMatchesSha256(file, expectedHex);
      }
      if (k.equals(key)) {
        hits++;
        return matched;
      }
      boolean ok = fileMatchesSha256(file, expectedHex);
      key = k;
      matched = ok;
      misses++;
      return ok;
    }

    /** v0.1.37: 기억한 결과를 버린다(다운로드 완료·[파일 지우기]·불일치 뒤 호출). */
    public synchronized void clear() {
      key = "";
      matched = false;
    }

    /** v0.1.37: 캐시 키 — 경로·크기·수정 시각·기대 해시. 링크·비정상 파일·시각 0이면 빈 문자열(캐시 안 함). */
    static String cacheKey(File file, String expectedHex) {
      if (file == null || !isSha256Hex(expectedHex)) return "";
      try {
        if (isSymlink(file) || !isRegularNoFollow(file)) return "";
        long len = regularFileSizeNoFollow(file);
        long mtime = file.lastModified();
        if (len <= 0L || len > MAX_APK_BYTES || mtime <= 0L) return "";
        return file.getAbsolutePath() + "|" + len + "|" + mtime + "|" + expectedHex.trim().toLowerCase(Locale.ROOT);
      } catch (RuntimeException e) {
        return "";
      }
    }
  }

  /**
   * v0.1.38 (PadGuard v0.3.11 · PadCTS v1.3.20 · PadFont v1.3.17 파리티): 지문 요약이 만드는
   * 8…6 hex 모양(8자 + 말줄임표 + 6자, 모두 소문자/대문자 hex)인지 검사한다.
   */
  public static boolean isShortFingerprint(String fp) {
    if (fp == null) return false;
    String s = fp.trim();
    if (s.length() != 15 || s.charAt(8) != '\u2026') return false;
    for (int i = 0; i < s.length(); i++) {
      if (i == 8) continue;
      char c = s.charAt(i);
      boolean hex = (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f') || (c >= 'A' && c <= 'F');
      if (!hex) return false;
    }
    return true;
  }

  /**
   * v0.1.38 (PadGuard v0.3.11 · PadCTS v1.3.20 · PadFont v1.3.17 파리티): 대기 APK의 짧은 서명 키
   * 지문과 일치 상태({@link UpdateCenter#SIGNER_UNKNOWN} · {@link UpdateCenter#SIGNER_MATCH} ·
   * {@link UpdateCenter#SIGNER_MISMATCH})를 경로·크기·수정 시각 키로 기억한다. 카드를 다시 그릴 때,
   * 설치 권한 설정에서 돌아올 때, 성공 상세를 다시 열 때 PackageManager 아카이브를 다시 읽지 않고
   * 기억한 결과를 쓴다. 심볼릭 링크·디렉터리·특수 파일은 캐시하지 않고(기억한 값을 지운다), 빈 지문은
   * 캐시하지 않는다(일시적인 읽기 실패가 캐시에 굳지 않게 — PadGuard v0.3.11 감사). {@link #hits}는
   * 캐시로 답한 횟수, {@link #misses}는 새로 저장한 횟수다.
   */
  public static final class SignerCache {
    /** 기억한 한 결과 — 짧은 지문(""이면 모름)과 일치 상태. */
    public static final class Entry {
      public final String fingerprint;
      public final int state;

      public Entry(String fingerprint, int state) {
        this.fingerprint = fingerprint == null ? "" : fingerprint;
        this.state = state;
      }
    }

    private String key = "";
    private String fingerprint = "";
    private int state;
    private boolean has;
    /** 캐시로 답한 횟수(아카이브 재읽기 없음). */
    public int hits;
    /** 새로 읽은 지문·상태를 저장한 횟수. */
    public int misses;

    /** 파일 키가 그대로면 기억한 결과, 아니면 null(호출부가 읽고 put한다). */
    public synchronized Entry get(File file) {
      String k = cacheKey(file);
      if (k.isEmpty() || !has || !k.equals(key)) return null;
      hits++;
      return new Entry(fingerprint, state);
    }

    /**
     * 한 번 읽은 결과를 파일 키 아래 기억한다. 링크·특수·빈 파일과 빈 지문(읽지 못한 값)은
     * 기억하지 않는다. 지문 모양이 8…6 hex가 아니면 빈 문자열로, 모르는 상태는 0으로 정리한다.
     */
    public synchronized void put(File file, String fp, int signerState) {
      String k = cacheKey(file);
      if (k.isEmpty()) return;
      String clean = isShortFingerprint(fp) ? fp.trim().toLowerCase(Locale.ROOT) : "";
      if (clean.isEmpty()) return;
      key = k;
      fingerprint = clean;
      state = signerState == 1 || signerState == 2 ? signerState : 0;
      has = true;
      misses++;
    }

    /** 기억한 결과를 버린다(새 대기 APK · PENDING_CLEAR · [파일 지우기] · SHA 불일치 뒤). */
    public synchronized void clear() {
      key = "";
      fingerprint = "";
      state = 0;
      has = false;
    }

    /**
     * 캐시 키 — 절대 경로 · NOFOLLOW 크기 · 수정 시각. 없는 파일·심볼릭 링크·디렉터리·특수 파일·
     * 빈 파일·64 MB 초과·시각 0 이하는 빈 문자열(캐시 안 함).
     */
    static String cacheKey(File file) {
      if (file == null) return "";
      try {
        if (isSymlink(file) || !isRegularNoFollow(file)) return "";
        long len = regularFileSizeNoFollow(file);
        long mtime = file.lastModified();
        if (len <= 0L || len > MAX_APK_BYTES || mtime <= 0L) return "";
        return file.getAbsolutePath() + "|" + len + "|" + mtime;
      } catch (RuntimeException e) {
        return "";
      }
    }
  }

  /**
   * v0.1.39(PadCTS v1.3.21 · PadFont v1.3.18 파리티): 대기 APK 아카이브에서 읽은 매니페스트 메타 —
   * 버전 이름·버전 코드·minSdk·바이트 크기. 플랫폼이 읽지 못한 값은 지어내지 않고 0 / ""로 둔다.
   */
  public static final class PendingMeta {
    public final int minSdk;
    public final long versionCode;
    public final String versionName;
    public final long sizeBytes;

    public PendingMeta(int minSdk, long versionCode, String versionName, long sizeBytes) {
      this.minSdk = Math.max(0, minSdk);
      this.versionCode = Math.max(0L, versionCode);
      String v = versionName == null ? "" : versionName.trim();
      this.versionName = v;
      this.sizeBytes = Math.max(0L, sizeBytes);
    }

    /** 아카이브에서 버전·minSdk를 하나라도 읽었는지 — 하나도 없으면 일시적인 읽기 실패로 보고 캐시하지 않는다. */
    public boolean parsed() {
      return versionCode > 0L || minSdk > 0 || !versionName.isEmpty();
    }
  }

  /**
   * v0.1.39(PadCTS v1.3.21 · PadFont v1.3.18 PendingMetaCache 파리티): 대기 APK의 매니페스트 메타
   * ({@link PendingMeta})를 경로 · 크기 · 수정 시각 키({@link SignerCache#cacheKey})로 기억해, 카드
   * 재그리기·성공 상세·진단 보고서가 PackageManager 아카이브를 다시 읽지 않고 기억한 버전·minSdk·
   * 크기를 다시 쓴다. 심볼릭 링크·디렉터리·특수 파일·빈 파일은 캐시하지 않고 기억한 값을 지운다.
   * 파싱된 값이 하나도 없는 메타(일시적 읽기 실패)도 캐시하지 않는다. {@link #hits}는 캐시로 답한
   * 횟수, {@link #misses}는 새로 저장한 횟수다.
   */
  public static final class PendingMetaCache {
    private String key = "";
    private PendingMeta meta;
    /** 캐시로 답한 횟수(아카이브 재읽기 없음). */
    public int hits;
    /** 새로 읽은 메타를 저장한 횟수. */
    public int misses;

    /**
     * 기억한 메타가 이 파일을 그대로 설명하는지. 다른 파일(경로·크기·수정 시각)이나 유효하지 않은
     * 경로(링크·디렉터리·없는 파일·0바이트)는 기억한 값을 지우고 거짓을 돌려준다 — 거짓을 돌려준
     * 뒤에는 {@link #meta()}가 null이라 옛 값이 읽히지 않는다.
     */
    public synchronized boolean matches(File file) {
      String k = SignerCache.cacheKey(file);
      if (k.isEmpty()) {
        key = "";
        meta = null;
        return false;
      }
      if (k.equals(key) && meta != null) {
        hits++;
        return true;
      }
      key = "";
      meta = null;
      return false;
    }

    /** 기억한 메타 — 현재 파일에 맞는 값이 없으면 null. */
    public synchronized PendingMeta meta() {
      return meta;
    }

    /**
     * 새로 읽은 메타를 파일 키 아래 기억한다. null · 파싱된 값이 없는 메타 · 유효하지 않은 파일은
     * 기억하지 않고 기존 값을 지운다.
     */
    public synchronized void store(File file, PendingMeta value) {
      String k = SignerCache.cacheKey(file);
      if (k.isEmpty() || value == null || !value.parsed()) {
        key = "";
        meta = null;
        return;
      }
      misses++;
      key = k;
      meta = value;
    }

    /** 기억한 메타를 버린다(새 대기 APK · PENDING_CLEAR · [파일 지우기] · SHA 불일치 삭제 뒤). */
    public synchronized void clear() {
      key = "";
      meta = null;
    }
  }

  /**
   * v0.1.40(PadCTS v1.3.22 · PayCal v0.6.7 · PadGuard v0.3.13 · PadFont v1.3.19 파리티): 대기 APK
   * 아카이브에서 한 번의 읽기로 얻는 설치 호환성 필드 — 패키지명·서명 이력 지문(정규형, 쉼표로
   * 이은 소문자)·버전 코드. 플랫폼이 읽지 못한 값은 "" / 0으로 두고 설치는 막지 않는다({@link InstallCheck}).
   */
  public static final class InstallArchive {
    public final String packageName;
    public final String signers;
    public final long versionCode;

    public InstallArchive(String packageName, String signers, long versionCode) {
      String p = packageName == null ? "" : packageName.trim();
      this.packageName = p.length() > 255 ? p.substring(0, 255) : p;
      this.signers = signers == null ? "" : signers.trim().toLowerCase(Locale.ROOT);
      this.versionCode = Math.max(0L, versionCode);
    }
  }

  /**
   * v0.1.40(PadCTS v1.3.22 · PayCal v0.6.7 · PadGuard v0.3.13 파리티): 대기 APK의 설치 호환성 필드
   * ({@link InstallArchive})를 {@link SignerCache#cacheKey}(절대 경로 · NOFOLLOW 크기 · 수정 시각)
   * 로 기억한다 — 설치 직전 호환성 검사({@code installCompatibility})가 카드가 이미 한 번의 아카이브
   * 읽기로 채운 값을 그대로 쓰고, PackageManager를 다시 부르지 않는다. 심볼릭 링크 · 디렉터리 ·
   * 특수 파일 · 빈 파일 · 64 MB 초과 · 시각 0 이하는 캐시하지 않고 기억한 값을 지운다. {@link #hits}는
   * 캐시로 답한 횟수, {@link #misses}는 새로 저장한 횟수다.
   */
  public static final class InstallArchiveCache {
    private String key = "";
    private InstallArchive value;
    /** 캐시로 답한 횟수(아카이브 재읽기 없음). */
    public int hits;
    /** 새로 읽은 설치 필드를 저장한 횟수. */
    public int misses;

    /**
     * 기억한 설치 필드가 이 파일을 그대로 설명하는지. 다른 파일(경로·크기·수정 시각)이나 유효하지
     * 않은 경로(링크·디렉터리·없는 파일·0바이트)는 기억한 값을 지우고 거짓을 돌려준다 — 거짓을
     * 돌려준 뒤에는 {@link #value()}가 null이라 옛 값이 읽히지 않는다.
     */
    public synchronized boolean matches(File file) {
      String k = SignerCache.cacheKey(file);
      if (k.isEmpty()) {
        key = "";
        value = null;
        return false;
      }
      if (k.equals(key) && value != null) {
        hits++;
        return true;
      }
      key = "";
      value = null;
      return false;
    }

    /** 기억한 설치 필드 — 현재 파일에 맞는 값이 없으면 null. */
    public synchronized InstallArchive value() {
      return value;
    }

    /**
     * 새로 읽은 설치 필드를 파일 키 아래 기억한다. null · 유효하지 않은 파일은 기억하지 않고
     * 기존 값을 지운다.
     */
    public synchronized void store(File file, InstallArchive v) {
      String k = SignerCache.cacheKey(file);
      if (k.isEmpty() || v == null) {
        key = "";
        value = null;
        return;
      }
      misses++;
      key = k;
      value = v;
    }

    /** 기억한 설치 필드를 버린다(새 대기 APK · PENDING_CLEAR · [파일 지우기] · SHA 불일치 삭제 뒤). */
    public synchronized void clear() {
      key = "";
      value = null;
    }
  }

  /**
   * Compares the signing-certificate SHA-256 digests of the installed app and a downloaded APK
   * (order-insensitive, case-insensitive). Android refuses to overwrite an app when the signer
   * differs (INSTALL_FAILED_UPDATE_INCOMPATIBLE); the app checks first so it can say so plainly.
   * This is the exact-set test; {@link #signerSetCoveredBy} additionally accepts a rotated APK
   * whose signing lineage still names the installed signer.
   */
  public static boolean sameSignerSets(String[] installed, String[] apk) {
    if (installed == null || apk == null || installed.length == 0 || apk.length == 0) return false;
    List<String> a = normalizedDigests(installed);
    List<String> b = normalizedDigests(apk);
    if (a.isEmpty() || b.isEmpty() || a.size() != b.size()) return false;
    Collections.sort(a);
    Collections.sort(b);
    return a.equals(b);
  }

  private static List<String> normalizedDigests(String[] digests) {
    List<String> out = new ArrayList<>();
    for (String d : digests) {
      if (d == null) continue;
      String t = d.trim().toLowerCase(Locale.ROOT);
      if (isSha256Hex(t)) out.add(t);
    }
    return out;
  }

  /**
   * True when every signer digest of the installed app is also in the APK's signer list
   * (v1.1.3). For an ordinary re-sign the two sets are equal and {@link #sameSignerSets} already
   * says so. With Android's APK Signature Scheme v3 key rotation, the new APK's
   * {@code getSigningCertificateHistory()} lists its new key first and the previous key that
   * signed the installed app after it — the installed set is then a strict subset, and Android
   * accepts the update through the lineage proof. Demanding equality there raised a false
   * "different signing key — uninstall first" warning. The archive's multiple-signer set never
   * grows in practice; if it did, this check only says "same key family", never blocks.
   */
  public static boolean signerSetCoveredBy(String[] installed, String[] apk) {
    if (installed == null || apk == null || installed.length == 0 || apk.length == 0) return false;
    List<String> a = normalizedDigests(installed);
    List<String> b = normalizedDigests(apk);
    if (a.isEmpty() || b.isEmpty()) return false;
    return b.containsAll(a);
  }

  // ---------------------------------------------------------------- JSON parsing

  /** Parses GitHub's /releases/latest JSON. Returns null when the payload is not usable. */
  public static ReleaseInfo parseReleaseJson(String json) {
    if (json == null) return null;
    Object root;
    try {
      // v0.1.15: 문서 전체를 읽는다 — 닫힌 객체 뒤의 쓰레기 문자({"tag_name":…} x)는 거절한다.
      root = new JsonParser(json).parseDocument();
    } catch (RuntimeException e) {
      return null;
    }
    if (!(root instanceof Map)) return null;
    Map<?, ?> map = (Map<?, ?>) root;
    // v0.1.15: tag_name은 문자열이어야 한다 — 배열·숫자·불리언·객체를 String.valueOf로 문자열로 바꿔
    // 받아들이던 것과 공백만 있는 tag_name이 빈 버전으로 통과하던 것을 막는다.
    Object tagRaw = map.get("tag_name");
    if (!(tagRaw instanceof String)) return null;
    String tag = ((String) tagRaw).trim();
    if (tag.isEmpty()) return null;
    String version = normalizeVersion(tag);
    // v0.1.16: 정규화 뒤 빈 버전("v")이나 숫자 없는 값("vv"→"v", "v-", "v.")은 버전이 아니다.
    if (!isVersionToken(version)) return null;
    String name = str(map.get("name"));
    String body = str(map.get("body"));
    // v0.1.21 audit: html_url comes from remote JSON and is stored for display/opening, so it must
    // be a safe https GitHub URL (no other host/scheme, user-info, unusual port, backslash or
    // invisible character). Anything else becomes "".
    String htmlUrl = str(map.get("html_url"));
    if (!isAllowedCheckUrl(htmlUrl)) htmlUrl = "";
    boolean prerelease = bool(map.get("prerelease"));
    boolean draft = bool(map.get("draft"));
    List<Asset> assets = new ArrayList<>();
    Object rawAssets = map.get("assets");
    if (rawAssets instanceof List) {
      for (Object o : (List<?>) rawAssets) {
        if (!(o instanceof Map)) continue;
        Map<?, ?> m = (Map<?, ?>) o;
        // v0.1.15: 자산 이름·URL은 문자열만 받는다 — 숫자·배열을 문자열로 바꿔 자산을 만들던 것 수정.
        Object assetNameRaw = m.get("name");
        if (!(assetNameRaw instanceof String)) continue;
        String assetName = ((String) assetNameRaw).trim();
        if (assetName.isEmpty()) continue;
        // v0.1.18 교차 감사(PadGuard v0.1.18 엄격 JSON 타입과 같은 기준):
        // (1) browser_download_url은 문자열이어야 한다(없던 v0.1.5 호환으로 null은 빈 URL로 두지만,
        //     pickApkAsset은 URL이 빈 자산을 고르지 않는다 — 예전에는 없는/빈 URL 자산을 골라 "no url"로
        //     실패했다). 배열·숫자 같은 비문자열 URL은 자산을 버린다.
        // (2) digest는 문자열 또는 null만 — 객체·숫자·배열을 ""로 바꿔 받지 않고 자산을 버린다.
        // (3) size는 유한한 음수 아닌 JSON 숫자(또는 기존 호환대로 ASCII 숫자 문자열)만 — 배열·불리언·
        //     객체·음수·1e308처럼 long을 넘는 값은 자산을 버린다.
        Object urlRaw = m.get("browser_download_url");
        if (urlRaw != null && !(urlRaw instanceof String)) continue;
        String url = urlRaw == null ? "" : (String) urlRaw;
        Object digestRaw = m.get("digest");
        if (digestRaw != null && !(digestRaw instanceof String)) continue;
        // v0.1.28 (SmoothOS v0.4.7 · PadFont v1.3.6 · PadCTS v1.3.8 cross-patch): only a SHA-256
        // digest is kept — "sha256:<64 hex>" or a bare 64-hex value. Another algorithm
        // ("sha512:…", "md5:…") or a malformed value is refused (empty digest → the release's
        // .sha256 asset remains the only source).
        String digest = parseDigestSha256(digestRaw == null ? null : (String) digestRaw);
        if (digest == null) digest = "";
        long size;
        Object sizeRaw = m.get("size");
        if (sizeRaw == null) {
          size = 0L;
        } else if (sizeRaw instanceof Number) {
          double d = ((Number) sizeRaw).doubleValue();
          if (Double.isNaN(d) || Double.isInfinite(d) || d < 0d || d > (double) Long.MAX_VALUE) continue;
          size = (long) d;
          // v0.1.25 (SmoothOS v0.4.4 cross-patch): 0과 MAX_APK_BYTES를 넘는 크기는 버린다 —
          // GitHub 자산은 64MB를 넘지 않으며(v0.1.30), 변조된 응답의 거대값이 카드에 찍히지 않게 한다.
          if (!isAllowedAssetSize(size)) continue;
        } else if (sizeRaw instanceof String) {
          String sizeText = ((String) sizeRaw).trim();
          size = num(sizeRaw);
          if (size < 0L) continue;
          // v0.1.25: ASCII 정수 문자열이면 실제 크기다 — 0·상한 초과는 버린다. 숫자가 아닌 문자열
          // ("+12", 전각 숫자)은 기존 호환대로 0으로 남긴다.
          if (isAsciiNumberText(sizeText) && !isAllowedAssetSize(size)) continue;
        } else {
          continue;
        }
        assets.add(new Asset(assetName, url, size, digest));
      }
    }
    return new ReleaseInfo(
        tag,
        version,
        name,
        body,
        htmlUrl,
        Collections.unmodifiableList(assets),
        prerelease,
        draft);
  }

  /** v0.1.15: JSON 불리언만 true로 본다 — 문자열 "true"·숫자 등 다른 타입을 참으로 읽지 않는다. */
  private static boolean bool(Object o) {
    return o instanceof Boolean && (Boolean) o;
  }

  /** v0.1.15: JSON 문자열만 그대로, 다른 타입은 빈 문자열 — 숫자·배열·객체를 String.valueOf로 바꾸지 않는다. */
  private static String str(Object o) {
    return o instanceof String ? (String) o : "";
  }

  private static long num(Object o) {
    if (o instanceof Number) return ((Number) o).longValue();
    if (o instanceof String) {
      // v0.1.5: 0~9 ASCII 숫자만 읽는다 — Long.parseLong이 받아 주던 앞의 '+'·전각·아랍어 숫자는 거절.
      String s = ((String) o).trim();
      int start = !s.isEmpty() && s.charAt(0) == '-' ? 1 : 0;
      if (start == s.length()) return 0L;
      for (int i = start; i < s.length(); i++) {
        char c = s.charAt(i);
        if (c < '0' || c > '9') return 0L;
      }
      try {
        return Long.parseLong(s);
      } catch (NumberFormatException ignored) {
      }
    }
    return 0L;
  }

  /**
   * v0.1.26: strict parse of a small stored JSON value (UpdateHistory's 3-record array). Returns
   * the parsed value (Map / List / String / Long / Double / Boolean / null) or null when the text
   * is not one complete, well-formed JSON document. Never throws.
   */
  static Object parseJsonValue(String json) {
    if (json == null) return null;
    try {
      return new JsonParser(json).parseDocument();
    } catch (RuntimeException e) {
      return null;
    }
  }

  /** Minimal recursive-descent JSON reader (objects → LinkedHashMap, arrays → ArrayList). */
  private static final class JsonParser {
    /** v0.0.7: 깊게 중첩된 응답(예: [[[[… 2MB)이 스택을 넘치게 하지 않도록 깊이를 제한한다. */
    private static final int MAX_DEPTH = 64;
    private final String s;
    private int i;
    private int depth;

    JsonParser(String s) {
      this.s = s;
    }

    Object parseValue() {
      ws();
      if (i >= s.length()) throw new IllegalArgumentException("empty JSON");
      char c = s.charAt(i);
      switch (c) {
        case '{':
          return object();
        case '[':
          return array();
        case '"':
          return string();
        case 't':
          expect("true");
          return Boolean.TRUE;
        case 'f':
          expect("false");
          return Boolean.FALSE;
        case 'n':
          expect("null");
          return null;
        default:
          return number();
      }
    }

    /** v0.1.15: 문서 전체가 정확히 한 JSON 값이어야 한다 — 값 뒤 공백이 아닌 쓰레기 문자를 거절. */
    Object parseDocument() {
      Object v = parseValue();
      ws();
      if (i != s.length()) throw new IllegalArgumentException("trailing data at " + i);
      return v;
    }

    private void ws() {
      while (i < s.length()) {
        char c = s.charAt(i);
        // v0.1.5: U+2028(줄 구분자)·U+2029(문단 구분자)도 공백으로 본다.
        if (c == ' ' || c == '\n' || c == '\r' || c == '\t' || c == '\uFEFF' || c == '\u2028' || c == '\u2029') i++;
        else break;
      }
    }

    private void expect(String word) {
      if (!s.startsWith(word, i)) throw new IllegalArgumentException("bad literal at " + i);
      i += word.length();
    }

    private Map<String, Object> object() {
      if (++depth > MAX_DEPTH) throw new IllegalArgumentException("JSON nested too deep");
      Map<String, Object> map = new LinkedHashMap<>();
      i++; // {
      ws();
      if (i < s.length() && s.charAt(i) == '}') {
        i++;
        depth--;
        return map;
      }
      while (true) {
        ws();
        if (i >= s.length() || s.charAt(i) != '"')
          throw new IllegalArgumentException("expected key at " + i);
        String key = string();
        ws();
        if (i >= s.length() || s.charAt(i) != ':')
          throw new IllegalArgumentException("expected : at " + i);
        i++;
        map.put(key, parseValue());
        ws();
        if (i >= s.length()) throw new IllegalArgumentException("unterminated object");
        char c = s.charAt(i++);
        if (c == '}') {
          depth--;
          return map;
        }
        if (c != ',') throw new IllegalArgumentException("expected , or } at " + (i - 1));
      }
    }

    private List<Object> array() {
      if (++depth > MAX_DEPTH) throw new IllegalArgumentException("JSON nested too deep");
      List<Object> list = new ArrayList<>();
      i++; // [
      ws();
      if (i < s.length() && s.charAt(i) == ']') {
        i++;
        depth--;
        return list;
      }
      while (true) {
        list.add(parseValue());
        ws();
        if (i >= s.length()) throw new IllegalArgumentException("unterminated array");
        char c = s.charAt(i++);
        if (c == ']') {
          depth--;
          return list;
        }
        if (c != ',') throw new IllegalArgumentException("expected , or ] at " + (i - 1));
      }
    }

    private String string() {
      StringBuilder sb = new StringBuilder();
      i++; // opening quote
      while (i < s.length()) {
        char c = s.charAt(i++);
        if (c == '"') return sb.toString();
        if (c != '\\') {
          // v0.1.13: RFC 8259 — 문자열 안의 날것 제어 문자(U+0000..U+001F)는 거절한다(BackupCodec.JsonReader와 같은 규칙).
          // 예전에는 escapes 없이 들어온 \n·\t·NUL을 그대로 문자열에 넣었다.
          if (c < 0x20) throw new IllegalArgumentException("control char in string");
          sb.append(c);
          continue;
        }
        if (i >= s.length()) throw new IllegalArgumentException("bad escape");
        char e = s.charAt(i++);
        switch (e) {
          case '"':
            sb.append('"');
            break;
          case '\\':
            sb.append('\\');
            break;
          case '/':
            sb.append('/');
            break;
          case 'b':
            sb.append('\b');
            break;
          case 'f':
            sb.append('\f');
            break;
          case 'n':
            sb.append('\n');
            break;
          case 'r':
            sb.append('\r');
            break;
          case 't':
            sb.append('\t');
            break;
          case 'u':
            if (i + 4 > s.length()) throw new IllegalArgumentException("bad \\u escape");
            // v0.1.0: 정확히 4자리 ASCII 16진수만. Integer.parseInt(..., 16)은 부호("\\u+123")와
            // 전각 숫자까지 받아들이므로 자리마다 직접 검사한다.
            int code = 0;
            for (int k = 0; k < 4; k++) {
              int d = hexDigit(s.charAt(i + k));
              if (d < 0) throw new IllegalArgumentException("bad \\u escape");
              code = (code << 4) | d;
            }
            sb.append((char) code);
            i += 4;
            break;
          default:
            throw new IllegalArgumentException("bad escape \\" + e);
        }
      }
      throw new IllegalArgumentException("unterminated string");
    }

    private Object number() {
      // v0.1.14: RFC 8259 §6 숫자 문법 그대로 — `-? (0|[1-9][0-9]*) (\.[0-9]+)? ([eE][+-]?[0-9]+)?`.
      // 예전에는 숫자 비슷한 글자를 모아 Long/Double 파서에 넘겨 `01`·`1.`·`.5`도 통과했다.
      int start = i;
      if (i < s.length() && s.charAt(i) == '-') i++;
      if (i >= s.length()) throw new IllegalArgumentException("bad number at " + start);
      char first = s.charAt(i);
      if (first == '0') {
        i++;
        if (i < s.length() && isAsciiDigit(s.charAt(i))) throw new IllegalArgumentException("bad number at " + start);
      } else if (first >= '1' && first <= '9') {
        i++;
        while (i < s.length() && isAsciiDigit(s.charAt(i))) i++;
      } else {
        throw new IllegalArgumentException("unexpected char at " + start);
      }
      boolean isInt = true;
      if (i < s.length() && s.charAt(i) == '.') {
        isInt = false;
        i++;
        if (i >= s.length() || !isAsciiDigit(s.charAt(i))) throw new IllegalArgumentException("bad number at " + start);
        while (i < s.length() && isAsciiDigit(s.charAt(i))) i++;
      }
      if (i < s.length() && (s.charAt(i) == 'e' || s.charAt(i) == 'E')) {
        isInt = false;
        i++;
        if (i < s.length() && (s.charAt(i) == '+' || s.charAt(i) == '-')) i++;
        if (i >= s.length() || !isAsciiDigit(s.charAt(i))) throw new IllegalArgumentException("bad number at " + start);
        while (i < s.length() && isAsciiDigit(s.charAt(i))) i++;
      }
      String n = s.substring(start, i);
      try {
        if (isInt) {
          return Long.valueOf(Long.parseLong(n));
        }
        double d = Double.parseDouble(n);
        // v0.1.15: 1e999 같은 유한하지 않은 double(Infinity/NaN)은 거절한다(BackupCodec과 같은 규칙).
        if (Double.isNaN(d) || Double.isInfinite(d)) throw new IllegalArgumentException("bad number " + n);
        return Double.valueOf(d);
      } catch (NumberFormatException e) {
        throw new IllegalArgumentException("bad number " + n);
      }
    }

    private static boolean isAsciiDigit(char c) {
      return c >= '0' && c <= '9';
    }
  }

  // ---------------------------------------------------------------- assets

  /**
   * Picks the NextStop APK asset for a release: the exact "NextStop-<version>.apk" asset only.
   *
   * <p>v0.1.27 (SmoothOS v0.4.6 · PadGuard v0.3.0 · PayCal v0.5.1 cross-patch): the asset is bound
   * to this release's own version — the requested version (normalized) must equal the release's
   * version and only the exact {@code NextStop-<version>.apk} name with a non-empty URL is
   * accepted. Before, any {@code NextStop-*.apk} whose name normalized to the same version (for
   * example {@code NextStop-v0.1.27.apk}) was taken as a fallback, and a caller could ask for a
   * different version's asset from the same release; both are refused now.
   */
  public static Asset pickApkAsset(ReleaseInfo release, String version) {
    if (release == null) return null;
    String asked = version == null || version.isEmpty() ? release.version : version;
    String askedNorm = normalizeVersion(asked);
    String expected = apkFileName(askedNorm);
    if (expected.isEmpty()) return null;
    if (!release.version.isEmpty() && !release.version.equals(askedNorm)) return null;
    for (Asset a : release.assets) {
      // v0.1.18 감사: URL이 빈 자산은 고르지 않는다(예전에는 URL 누락 자산을 골라 다운로드가 "no url"로 실패).
      if (a.name.equals(expected) && !a.url.isEmpty()) return a;
    }
    return null;
  }

  /**
   * Picks the ".apk.sha256" companion asset, if the release includes one.
   * v0.1.19 감사: pickApkAsset과 같은 규칙으로 URL이 빈 자산은 건너뛴다. 예전에는 URL이 빈 sha256 자산을
   * 먼저 골라(다음에 유효한 자산이 있어도) 다운로드를 건너뛰고, API digest도 없는 폴백 경로에서
   * "no usable SHA-256"으로 실패했습니다.
   * v0.1.27 (SmoothOS v0.4.6 · PadGuard v0.3.0 · PayCal v0.5.1 cross-patch): only the exact
   * {@code <apk>.sha256} name (e.g. {@code NextStop-0.1.27.apk.sha256}) is bound — the alt
   * {@code NextStop-<ver>.sha256} spelling is no longer accepted.
   */
  public static Asset pickShaAsset(ReleaseInfo release, Asset apk) {
    if (release == null || apk == null) return null;
    String want = apk.name + ".sha256";
    for (Asset a : release.assets) {
      if (a.name.equals(want) && !a.url.isEmpty()) return a;
    }
    return null;
  }

  /**
   * v0.1.30 (PadFont v1.3.8 교차 패치): strict line parser for the downloaded {@code .sha256} asset
   * text. Each non-empty line must start with a 64-hex digest followed by end, whitespace or
   * {@code '*'} (the usual {@code "<hex>  <file>"} form); CR/LF/U+2028/U+2029 line breaks and
   * stray BOMs are handled. A line that embeds another 64-hex run (for example a digest inside a
   * file name), two conflicting digests, a 65-hex line or any malformed hash line rejects the
   * whole file (null). The same digest repeated on two lines is allowed. Before (v0.0.8), only the
   * first token of the first line was read, so a file name holding a hash, a second conflicting
   * digest on another line, a {@code sha256:}-prefixed line or a leading blank line were all
   * accepted or ignored instead of being refused.
   */
  public static String parseSha256File(String content) {
    ShaAsset a = parseSha256Asset(content);
    return a.ok() ? a.digest : null;
  }

  // ---- v0.1.36 (SmoothOS v0.5.7 · PayCal v0.6.2 · PadCTS v1.3.17 파리티): .sha256 자산 손상 원인

  /** v0.1.36: 실패 사유 토큰의 접두 — 게시된 {@code .sha256} 자산 자체의 내용이 손상된 경우. */
  public static final String SHA_ASSET = "sha-asset";
  /** v0.1.36: 손상 원인 코드 — 65자 이상 hex, 파일명 속 해시, 서로 다른 해시 2개, 빈 파일, 그 밖의 형식 오류. */
  public static final String ASSET_LEN65 = "len65";
  public static final String ASSET_NAME = "name";
  public static final String ASSET_TWO = "two";
  public static final String ASSET_EMPTY = "empty";
  public static final String ASSET_FORMAT = "format";

  /** v0.1.36: {@link #parseSha256Asset(String)}의 결과 — 유효하면 64-hex 소문자 digest와 빈 cause, 아니면 빈 digest와 원인 코드. */
  public static final class ShaAsset {
    public final String digest;
    public final String cause;

    public ShaAsset(String digest, String cause) {
      this.digest = digest == null ? "" : digest;
      this.cause = cause == null ? "" : cause;
    }

    public boolean ok() {
      return cause.isEmpty() && !digest.isEmpty();
    }
  }

  /**
   * v0.1.36 (SmoothOS v0.5.7 · PayCal v0.6.2 파리티): {@link #parseSha256File(String)}과 같은 엄격한
   * 줄 파서이면서, 자산이 거절된 이유를 함께 돌려준다 — 65자 이상 hex 실행(len65), 파일명·다른 위치의
   * 해시(name), 서로 다른 유효 해시 두 개(two), 빈/공백 파일(empty), 그 밖의 잘못된 줄(format). 원인은
   * 고정 순서(len65 → name → two → format)로 고르고, 해시가 없는 평범한 줄은 예전처럼 무시한다.
   */
  public static ShaAsset parseSha256Asset(String content) {
    if (content == null || content.isEmpty()) return new ShaAsset("", ASSET_EMPTY);
    String body = content.replace("\uFEFF", "");
    String normalized =
        body.replace("\r\n", "\n")
            .replace('\r', '\n')
            .replace('\u2028', '\n')
            .replace('\u2029', '\n');
    String found = null;
    boolean any = false;
    boolean bad = false;
    boolean len65 = false;
    boolean name = false;
    boolean two = false;
    boolean format = false;
    for (String raw : normalized.split("\n")) {
      String line = raw.trim();
      if (line.isEmpty()) continue;
      any = true;
      boolean startsHex64 = line.length() >= 64 && isSha256Hex(line.substring(0, 64));
      boolean validLine =
          startsHex64
              && (line.length() == 64
                  || line.charAt(64) == ' '
                  || line.charAt(64) == '\t'
                  || line.charAt(64) == '*');
      if (!validLine) {
        if (startsHex64) {
          bad = true;
          if (isHexDigit(line.charAt(64))) len65 = true;
          else format = true;
        } else if (containsSha256HexRun(line)) {
          bad = true;
          if (containsHexRun(line, 65)) len65 = true;
          else name = true;
        }
        continue;
      }
      String rest = line.length() > 64 ? line.substring(65) : "";
      if (containsSha256HexRun(rest)) {
        bad = true;
        if (containsHexRun(rest, 65)) len65 = true;
        else name = true;
        continue;
      }
      String hex = line.substring(0, 64).toLowerCase(Locale.ROOT);
      if (found != null && !found.equals(hex)) {
        two = true;
        bad = true;
      } else if (found == null) {
        found = hex;
      }
    }
    if (!any) return new ShaAsset("", ASSET_EMPTY);
    if (!bad && found != null) return new ShaAsset(found, "");
    String cause = len65 ? ASSET_LEN65 : name ? ASSET_NAME : two ? ASSET_TWO : format ? ASSET_FORMAT : ASSET_FORMAT;
    return new ShaAsset("", cause);
  }

  private static boolean isHexDigit(char c) {
    return (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f') || (c >= 'A' && c <= 'F');
  }

  /** v0.1.36: true when a run of at least {@code min} consecutive hex characters appears anywhere in {@code s}. */
  private static boolean containsHexRun(String s, int min) {
    if (s == null || s.length() < min) return false;
    int run = 0;
    for (int i = 0; i < s.length(); i++) {
      run = isHexDigit(s.charAt(i)) ? run + 1 : 0;
      if (run >= min) return true;
    }
    return false;
  }

  /** v0.1.30: true when a run of 64 consecutive hex characters appears anywhere in {@code s}. */
  private static boolean containsSha256HexRun(String s) {
    return containsHexRun(s, 64);
  }

  /**
   * v0.1.28 (SmoothOS v0.4.7 · PadFont v1.3.6 · PadCTS v1.3.8 cross-patch): strict SHA-256 digest
   * parsing. Only "sha256:<64 hex>" (case-insensitive prefix) or a bare 64-hex value is accepted
   * and returned lower-cased; another algorithm ("sha512:<128 hex>", "md5:<32 hex>") or anything
   * malformed returns null. Before, the algorithm name was not checked at parse time and a
   * non-SHA-256 digest string was kept on the asset verbatim.
   */
  public static String parseDigestSha256(String digest) {
    if (digest == null) return null;
    String d = digest.trim();
    if (d.isEmpty() || d.length() > 71) return null;
    int colon = d.indexOf(':');
    if (colon >= 0) {
      if (!"sha256".equals(d.substring(0, colon).trim().toLowerCase(Locale.ROOT))) return null;
      d = d.substring(colon + 1).trim();
    }
    if (!isSha256Hex(d)) return null;
    return d.toLowerCase(Locale.ROOT);
  }

  /**
   * Resolves the expected SHA-256 hex digest: the API {@code digest} field ("sha256:…" or a bare
   * 64-hex value, via the strict {@link #parseDigestSha256(String)}) when present, otherwise the
   * digest from the downloaded {@code .sha256} file ({@link #parseSha256File(String)}: v0.1.30 strict
   * line parser — every non-empty line must be a plain 64-hex digest line and conflicting digests
   * reject the file).
   */
  public static String expectedSha(Asset apk, String shaFileText) {
    if (apk != null) {
      String d = parseDigestSha256(apk.digest);
      if (d != null) return d;
    }
    return parseSha256File(shaFileText);
  }

  /**
   * Reconciles the two independent SHA-256 sources: the API asset {@code digest} (64-hex, or
   * null) and the text of the release's {@code .sha256} asset. Returns the digest to verify
   * against, or null when neither source has a usable digest OR when both are present and
   * disagree (a swapped asset must never pass). v1.1.2 pairs this with the 403 fallback.
   * v0.0.8: the file side uses the strict {@link #parseSha256File(String)}.
   */
  public static String reconcileSha(String apiDigestHex, String shaFileText) {
    String fromApi = isSha256Hex(apiDigestHex) ? apiDigestHex.toLowerCase(Locale.ROOT) : null;
    String fromFile = parseSha256File(shaFileText);
    if (fromApi != null && fromFile != null) {
      return fromApi.equals(fromFile) ? fromApi : null;
    }
    return fromApi != null ? fromApi : fromFile;
  }

  /**
   * Extracts the tag (e.g. "v1.1.2") from a github.com {@code /releases/tag/<tag>} location.
   * Returns null when the location is not a release-tag URL. Query, fragment and extra path
   * parts are ignored.
   */
  public static String tagFromReleaseLocation(String location) {
    if (location == null) return null;
    String l = location.trim();
    int i = l.indexOf("/releases/tag/");
    if (i < 0) return null;
    String t = l.substring(i + "/releases/tag/".length());
    // v0.0.3: 허용 문자만 읽고 나머지(따옴표·공백·<·?·#·/ 등)에서 멈춘다. HTML 본문에서
    // /releases/tag/v0.0.3" class=... 뒤의 따옴표까지 붙어 오던 문제를 고쳤다.
    int end = 0;
    while (end < t.length() && isReleaseTagChar(t.charAt(end))) end++;
    t = t.substring(0, end);
    return t.isEmpty() ? null : t;
  }

  /** 릴리스 태그에 허용되는 문자(a-z A-Z 0-9 . _ - +). */
  private static boolean isReleaseTagChar(char ch) {
    return (ch >= 'a' && ch <= 'z')
        || (ch >= 'A' && ch <= 'Z')
        || (ch >= '0' && ch <= '9')
        || ch == '.'
        || ch == '_'
        || ch == '-'
        || ch == '+';
  }

  /** v0.0.3: fallbackRelease가 경로·공백이 섞인 태그를 URL에 넣지 않도록 검증한다. */
  private static boolean isReleaseTag(String tag) {
    if (tag == null || tag.isEmpty() || tag.length() > 64) return false;
    for (int i = 0; i < tag.length(); i++) if (!isReleaseTagChar(tag.charAt(i))) return false;
    return true;
  }

  /**
   * Builds a {@link ReleaseInfo} from just a tag using the repository's asset naming rule:
   * {@code .../releases/download/<tag>/NextStop-<version>.apk} plus its {@code .sha256}. Release
   * notes and the API digest are unavailable on this path (empty / null); the .sha256 asset is
   * still downloaded and checked before installing.
   */
  public static ReleaseInfo fallbackRelease(String tag) {
    if (tag == null) return null;
    String t = tag.trim();
    if (!isReleaseTag(t)) return null;
    String version = normalizeVersion(t);
    // v0.1.16: 빈 정규화 버전("v")·숫자 없는 태그("vv"→"v", "v-", "v.")는 폴백 릴리스로도 받지 않는다.
    if (!isVersionToken(version)) return null;
    // v0.1.27 감사: 폴백 자산 URL은 다운로드 허용 규칙(releaseDownloadPath)과 같은 모양이어야 한다.
    // 대문자 V · 프리릴리스 꼬리 · 5마디 버전 태그는 여기서 릴리스를 만들면 받을 수 없는 자산
    // (/download/<tag>/NextStop-<ver>.apk)이 되어 다운로드가 "disallowed download url"로 실패했다.
    if (!version.equals(releaseTagVersion(t))) return null;
    String apkName = apkFileName(version);
    String base = RELEASES_DOWNLOAD_BASE + t + "/";
    List<Asset> assets = new ArrayList<>();
    assets.add(new Asset(apkName, base + apkName, 0L, null));
    assets.add(new Asset(apkName + ".sha256", base + apkName + ".sha256", 0L, null));
    return new ReleaseInfo(
        t,
        version,
        "NextStop " + t,
        "",
        RELEASES_TAG_BASE + t,
        Collections.unmodifiableList(assets),
        false,
        false);
  }

  /**
   * v0.1.25 (SmoothOS v0.4.4 cross-patch): a release asset size is a positive byte count no
   * larger than {@link #MAX_APK_BYTES}. 0, negative and absurdly large sizes are refused.
   */
  public static boolean isAllowedAssetSize(long size) {
    return size > 0L && size <= MAX_APK_BYTES;
  }

  /**
   * v0.1.26 (PayCal v0.5.0 / PadGuard v0.2.10 / SmoothOS v0.4.5 cross-patch): which remembered
   * expand/collapse toggles on the update card belong to an outdated state and must be cleared.
   *
   * <ul>
   *   <li>{@code clearNotesOpen} — the release-notes expansion ({@code update_notes_open}) belongs
   *       to one version: cleared when there is no newer release, the newer version changed, or
   *       its notes are short (not collapsible).</li>
   *   <li>{@code notesVersion} — the version marker ({@code update_notes_version}) to keep; ""
   *       means remove it.</li>
   *   <li>{@code clearShaOpen} — the pending-SHA expansion ({@code update_sha_open}) belongs to one
   *       pending APK file: cleared when there is no usable pending SHA or the pending file
   *       changed.</li>
   *   <li>{@code shaApk} — the pending-file marker ({@code update_sha_apk}) to keep; "" means
   *       remove it.</li>
   * </ul>
   */
  public static final class ToggleHygiene {
    public final boolean clearNotesOpen;
    public final String notesVersion;
    public final boolean clearShaOpen;
    public final String shaApk;

    ToggleHygiene(boolean clearNotesOpen, String notesVersion, boolean clearShaOpen, String shaApk) {
      this.clearNotesOpen = clearNotesOpen;
      this.notesVersion = notesVersion == null ? "" : notesVersion;
      this.clearShaOpen = clearShaOpen;
      this.shaApk = shaApk == null ? "" : shaApk;
    }
  }

  /**
   * v0.1.26: decides which update-card expansion prefs must be cleared when the newer version or
   * the pending APK changed (or disappeared). Pure so the JVM tests pin every transition.
   */
  public static ToggleHygiene toggleHygiene(
      boolean hasNewerRelease, String latestVersion, boolean notesCollapsible,
      String pendingApk, boolean hasPendingSha,
      String notesVersionStored, String shaApkStored) {
    String latest = latestVersion == null ? "" : latestVersion.trim();
    String pending = pendingApk == null ? "" : pendingApk.trim();
    String storedNotesVer = notesVersionStored == null ? "" : notesVersionStored.trim();
    String storedShaApk = shaApkStored == null ? "" : shaApkStored.trim();
    boolean clearNotes;
    String notesVersion;
    if (!hasNewerRelease || latest.isEmpty()) {
      clearNotes = true;
      notesVersion = "";
    } else if (!latest.equals(storedNotesVer)) {
      clearNotes = true;
      notesVersion = latest;
    } else if (!notesCollapsible) {
      clearNotes = true;
      notesVersion = latest;
    } else {
      clearNotes = false;
      notesVersion = latest;
    }
    boolean clearSha;
    String shaApk;
    if (pending.isEmpty() || !hasPendingSha) {
      clearSha = true;
      shaApk = "";
    } else if (!pending.equals(storedShaApk)) {
      clearSha = true;
      shaApk = pending;
    } else {
      clearSha = false;
      shaApk = pending;
    }
    return new ToggleHygiene(clearNotes, notesVersion, clearSha, shaApk);
  }

  /** v0.1.25: true only for "123"/"-12" style ASCII integer text (no '+' / full-width digits). */
  private static boolean isAsciiNumberText(String s) {
    if (s == null || s.isEmpty()) return false;
    int start = s.charAt(0) == '-' ? 1 : 0;
    if (start == s.length()) return false;
    for (int i = start; i < s.length(); i++) {
      char c = s.charAt(i);
      if (c < '0' || c > '9') return false;
    }
    return true;
  }

  /**
   * v0.1.25 (PadCTS v1.3.4 cross-patch): short form of a pending APK's SHA-256 for the update card
   * — first 12 hex characters and an ellipsis ({@code de9f4816b53d…}); values of 16 characters or
   * fewer are returned unchanged, null becomes "".
   */
  public static String shortSha(String sha) {
    if (sha == null) return "";
    String s = sha.trim();
    if (s.length() <= 16) return s;
    return s.substring(0, 12) + "\u2026";
  }

  /**
   * v0.1.25 (PadCTS v1.3.4 cross-patch): the release page the update card opens. The checked
   * release's {@code html_url} is used only when it passes {@link #isAllowedReleasePageUrl};
   * otherwise the fixed https latest-releases page of this repository. Never a non-https or
   * off-GitHub URL.
   */
  public static String releasePageUrl(String checkedHtmlUrl) {
    if (checkedHtmlUrl != null && isAllowedReleasePageUrl(checkedHtmlUrl)) return checkedHtmlUrl;
    return RELEASES_LATEST;
  }

  /**
   * v0.1.25 (PadCTS v1.3.4 cross-patch): the release page the update card opens must be an https
   * github.com page of THIS repository's releases ({@code /WaraGe/NextStop/releases/...}) — not
   * the API host, another repository or a path with dot segments.
   */
  public static boolean isAllowedReleasePageUrl(String url) {
    if (url == null) return false;
    String u = url.trim();
    if (u.isEmpty() || u.length() > DOWNLOAD_URL_MAX || !u.equals(url)) return false;
    if (!hasUrlSafeChars(u)) return false;
    if (!u.startsWith("https://github.com/" + REPO + "/releases/")) return false;
    return isAllowedCheckUrl(u);
  }

  public static boolean isSha256Hex(String s) {
    if (s == null || s.length() != 64) return false;
    for (int i = 0; i < 64; i++) {
      char c = s.charAt(i);
      boolean hex = (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f') || (c >= 'A' && c <= 'F');
      if (!hex) return false;
    }
    return true;
  }

  /**
   * v0.1.24 (PadCTS v1.3.2 / PadRemote v0.1.21 cross-patch): short signing-certificate fingerprint
   * for the update card — the first 8 hex characters, an ellipsis and the last 6 hex characters of
   * a SHA-256 (e.g. "1388fdf8…b38219"). Anything that is not a 64-hex digest returns "".
   */
  public static String shortFingerprint(String sha256) {
    if (!isSha256Hex(sha256)) return "";
    String s = sha256.toLowerCase(Locale.ROOT);
    return s.substring(0, 8) + "\u2026" + s.substring(s.length() - 6);
  }

  /**
   * v0.1.37 (PayCal v0.6.3 파리티): 대기 APK 설치 요약·성공 상세에 쓰는 서명 상태 문구 —
   * {@code 서명 일치} · {@code 서명 불일치} · {@code 서명 확인 불가}. 값은
   * {@link UpdateCenter#SIGNER_MATCH}(1)·{@link UpdateCenter#SIGNER_MISMATCH}(2)와 같다.
   */
  public static String signerSummaryText(int signerState) {
    if (signerState == 1) return "서명 일치";
    if (signerState == 2) return "서명 불일치";
    return "서명 확인 불가";
  }

  /** Lowercase hex SHA-256 of the given bytes. */
  public static String sha256Hex(byte[] data) {
    try {
      MessageDigest md = MessageDigest.getInstance("SHA-256");
      byte[] digest = md.digest(data == null ? new byte[0] : data);
      StringBuilder sb = new StringBuilder(digest.length * 2);
      for (byte b : digest) {
        sb.append(Character.forDigit((b >> 4) & 0xf, 16));
        sb.append(Character.forDigit(b & 0xf, 16));
      }
      return sb.toString();
    } catch (Exception e) {
      return "";
    }
  }

  /** True only when the data's SHA-256 matches a 64-hex expected digest. */
  public static boolean verifySha256(byte[] data, String expectedHex) {
    if (!isSha256Hex(expectedHex)) return false;
    String actual = sha256Hex(data);
    return actual.equalsIgnoreCase(expectedHex);
  }

  /**
   * v0.1.18 감사: isVersionToken·apkFileName은 SemVer 빌드 메타데이터의 '+'를 허용하는데 이 패턴은
   * '+'를 빼서 `apkFileName("1.0.0+build.7")`이 downloadVerified/storeVerifiedApk에서 "unsafe update
   * file name"으로 거부되던 불일치를 맞춘다(+는 경로 구분자·공백·따옴표가 아니라 파일명에 안전).
   */
  private static final Pattern SAFE_APK_NAME = Pattern.compile("NextStop-[0-9A-Za-z._+-]+\\.apk");

  /** True for a plain "NextStop-<version>.apk" file name with no path parts (same rule as UpdateProvider). */
  public static boolean isSafeApkName(String name) {
    return name != null && name.length() <= 96 && SAFE_APK_NAME.matcher(name).matches();
  }

  /**
   * Writes SHA-256-verified update bytes into {@code dir} atomically (v1.1.4).
   *
   * <p>The bytes go to {@code <name>.part} first and are renamed over the destination only once
   * the write and fsync finished, so the replacement is a single same-filesystem rename. Older
   * {@code NextStop-*.apk} files and stale {@code *.part} files are removed only <em>after</em> the
   * new APK is in place: a failed write (storage full, I/O error) leaves the previously verified
   * pending APK untouched and removes only the new partial file, instead of first deleting the
   * old APK and then failing. UpdateCenter used to delete old downloads before writing, so a
   * failed write lost the pending APK the install screen was about to use.
   */
  /** Opener of the {@code .part} file; the desktop tests inject a stream that fails unchecked. */
  interface StreamOpener {
    FileOutputStream open(File f) throws IOException;
  }

  public static File storeVerifiedApk(File dir, String fileName, byte[] bytes) throws IOException {
    return storeVerifiedApk(
        dir,
        fileName,
        bytes,
        new StreamOpener() {
          @Override
          public FileOutputStream open(File f) throws IOException {
            return new FileOutputStream(f);
          }
        });
  }

  static File storeVerifiedApk(File dir, String fileName, byte[] bytes, StreamOpener opener)
      throws IOException {
    if (dir == null || !isSafeApkName(fileName)) throw new IOException("unsafe update file name");
    if (bytes == null || bytes.length == 0) throw new IOException("empty update");
    // v0.1.3: cache/updates 자체가 심볼릭 링크면 다른 곳에 APK를 쓰게 되므로 거절한다.
    // v0.1.32: mkdirs보다 먼저 본다(링크 디렉터리를 만들거나 따라가지 않게).
    if (isSymlink(dir)) throw new IOException("cache dir");
    if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("cache dir");
    File tmp = new File(dir, fileName + ".part");
    File dest = new File(dir, fileName);
    // v0.1.3: 미리 만들어 둔 링크인 .part를 따라 FileOutputStream이 그 대상 파일에 쓰지 않도록,
    // 링크·디렉터리·특수 파일인 .part는 먼저 링크만 지우고 일반 파일이 아니면 거절한다.
    // v0.1.6: 남아 있던 일반 .part(중단된 저장의 찌꺼기)도 지우고 새 파일로 만든다 — 예전에는 그 자리에서
    // O_TRUNC로 열어, 다른 파일과 하드 링크된 .part라면 그 파일 내용까지 잘렸다. 디렉터리처럼 지울 수 없는
    // 항목이 남으면 거절한다.
    try {
      if (java.nio.file.Files.exists(tmp.toPath(), java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
        java.nio.file.Files.delete(tmp.toPath());
      }
      if (java.nio.file.Files.exists(tmp.toPath(), java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
        throw new IOException("unsafe partial file");
      }
    } catch (IOException | RuntimeException deleteFailed) {
      throw new IOException("unsafe partial file");
    }
    try {
      try (FileOutputStream out = opener.open(tmp)) {
        // v0.1.6: 열기 직전에 링크로 바뀌었으면 쓰기 전에 거절한다.
        if (isSymlink(tmp) || !isRegularNoFollow(tmp)) throw new IOException("unsafe partial file");
        out.write(bytes);
        out.getFD().sync();
      }
    } catch (IOException e) {
      // v0.1.32 감사: 남은 .part는 일반 파일(NOFOLLOW_LINKS)일 때만 지운다(링크·디렉터리·특수 파일은
      // 건드리지 않는다 — 링크는 대상이 아니라 링크 자체만 unlink).
      deletePart(tmp);
      throw e;
    } catch (RuntimeException | Error e) {
      // v1.1.6: an unchecked failure while writing/syncing/closing (e.g. an OOM or a ROM storage
      // wrapper throwing RuntimeException) also leaves no partial file behind.
      deletePart(tmp);
      throw e;
    }
    if (!tmp.renameTo(dest)) {
      // rename(2) replaces dest atomically on Android; fall back only if the rename refused.
      if (dest.exists() && !dest.delete()) {
        deletePart(tmp);
        throw new IOException("old file");
      }
      if (!tmp.renameTo(dest)) {
        deletePart(tmp);
        throw new IOException("rename failed");
      }
    }
    // v0.1.3: rename 결과가 링크나 일반 파일이 아니면 성공으로 보지 않는다.
    if (isSymlink(dest) || !isRegularNoFollow(dest)) {
      try {
        java.nio.file.Files.deleteIfExists(dest.toPath());
      } catch (IOException | RuntimeException ignored) {
      }
      throw new IOException("rename failed");
    }
    // v0.1.32: 정리 범위를 한 함수로 묶는다 — NextStop- 접두 파일(.apk · .part · .idsig)만 지우고
    // 무관한 *.part 파일은 보존한다(downloadVerified와 같은 규칙).
    cleanupAfterVerified(dir, fileName);
    return dest;
  }

  // ---------------------------------------------------------------- update provider projection

  /** Column names of {@link android.provider.OpenableColumns} used by UpdateProvider.query(). */
  public static final String COLUMN_DISPLAY_NAME = "_display_name";

  public static final String COLUMN_SIZE = "_size";

  /**
   * Sanitizes the projection a ContentResolver caller passed to UpdateProvider.query()
   * (v1.1.5). Unknown columns (for example {@code _data}) are kept so the caller sees the column
   * with a null value, but a null or blank column name is dropped: MatrixCursor would otherwise
   * be built with a null column name, which crashes callers that scan the cursor with
   * columnName.equals(...) and can break the window bridge when the cursor crosses a process.
   *
   * <p>A null projection (all columns) or one with no usable name falls back to
   * [_display_name, _size], the same two columns AndroidX FileProvider reports. The returned
   * array is always a fresh copy.
   */
  public static String[] sanitizeProjection(String[] projection) {
    String[] defaults = {COLUMN_DISPLAY_NAME, COLUMN_SIZE};
    if (projection == null) return defaults;
    String[] out = new String[projection.length];
    int n = 0;
    for (String col : projection) {
      if (isBlankColumn(col)) continue;
      out[n++] = col;
    }
    if (n == 0) return defaults;
    return n == out.length ? out : java.util.Arrays.copyOf(out, n);
  }

  /**
   * v0.1.13: MatrixCursor의 열 이름으로 쓸 수 없는 값 — null·빈 문자열뿐 아니라 ASCII 공백(" ")과
   * String.trim()이 지우지 못하는 비ASCII 공백(NBSP U+00A0 · 전각 공백 U+3000), BOM(U+FEFF),
   * 너비 0 문자(U+200B–U+200D · U+2060)만 있는 이름도 빈 열 이름으로 본다.
   */
  static boolean isBlankColumn(String col) {
    if (col == null) return true;
    for (int i = 0; i < col.length(); i++) {
      char c = col.charAt(i);
      // v0.1.19: 유니코드 FORMAT 문자(방향 표시·소프트 하이픈·BOM 등)도 빈 열 이름으로 본다.
      if (Character.getType(c) == Character.FORMAT) continue;
      if (c == '\uFEFF' || c == '\u200B' || c == '\u200C' || c == '\u200D' || c == '\u2060'
          || c == '\u00AD' || c == '\u034F' || c == '\u061C') continue;
      if (Character.isWhitespace(c) || Character.isSpaceChar(c)) continue;
      return false;
    }
    return true;
  }

  // ---------------------------------------------------------------- release notes summary

  /**
   * Turns the markdown release body into a short plain-text summary for the update dialog:
   * markdown markers are removed, blank lines collapsed, and the text cut at {@code maxChars}.
   */
  public static String summarizeBody(String body, int maxChars) {
    if (body == null) return "";
    StringBuilder sb = new StringBuilder();
    String[] lines = body.replace("\r\n", "\n").replace('\r', '\n').split("\n");
    for (String raw : lines) {
      // v0.1.21 audit (cross-patch PadCTS v1.2.8): release notes are remote text shown in the update
      // dialog. Clean every line with the same DiagnosticLog rule as diagnostic output (ANSI/VT
      // escapes, C0/C1 controls, bidi/zero-width FORMAT characters, Unicode whitespace) first.
      String line = DiagnosticLog.clean(raw);
      if (line.isEmpty()) continue;
      // v0.1.12: 릴리스 노트의 표 구분선(|:--|--:|)과 가로줄(---)은 팝업 본문에 그대로 보이지 않게 건너뛴다.
      if (isMarkdownRule(line)) continue;
      // v0.1.25 (SmoothOS v0.4.3 / PadCTS v1.3.4 / PayCal v0.4.9 cross-patch): strip the heading
      // '#' run with one index scan — repeated substring(1).trim() was O(n²) on a hostile release
      // note of hundreds of thousands of '#' and ran on the UI thread when the update card rendered.
      line = stripLeadingMarker(line, '#');
      if (line.isEmpty()) continue;
      if (line.startsWith("- ") || line.startsWith("* ")) line = "• " + line.substring(2).trim();
      // v0.1.12: `| a | b |` 표 한 줄은 `a · b`로 접는다(파이프·구분 열이 글자가 커진 팝업에서 줄을 깬다).
      if (line.length() >= 3 && line.startsWith("|") && line.endsWith("|")) line = tableRow(line);
      line = line.replace("**", "").replace("`", "").replace("__", "");
      if (line.isEmpty()) continue;
      if (sb.length() > 0) sb.append('\n');
      sb.append(line);
      if (maxChars > 0 && sb.length() >= maxChars) break;
    }
    // v0.1.13: 짝 없는 서로게이트(잘린 \\uD83D 이스케이프 등)를 먼저 버려 팝업에 깨진 글자가 남지 않게 한다.
    String out = RouteCodec.stripLoneSurrogates(sb.toString());
    if (maxChars > 0 && out.length() > maxChars) {
      // v0.0.5: 잘라질 경계가 이모지(서로게이트 쌍) 한가운데면 쌍 전체를 버리고 자른다.
      int cut = Math.max(0, maxChars - 1);
      if (cut > 0 && cut < out.length() && Character.isHighSurrogate(out.charAt(cut - 1))) cut--;
      out = out.substring(0, cut).trim() + "…";
    }
    return out;
  }

  /**
   * v0.1.25: strips a leading run of markdown {@code marker} characters (and the spaces/tabs
   * between them) in one linear scan — the same result as the old
   * {@code while (line.startsWith(marker)) line = line.substring(1).trim();} loop, in O(n).
   */
  static String stripLeadingMarker(String line, char marker) {
    if (line == null || line.isEmpty()) return "";
    int i = 0;
    int n = line.length();
    while (i < n) {
      char c = line.charAt(i);
      if (c == marker || c == ' ' || c == '\t') {
        i++;
        continue;
      }
      break;
    }
    return i == 0 ? line : line.substring(i).trim();
  }

  /**
   * v0.1.22 (cross-patch PadCTS v1.3.0): compact one-line form of {@link #summarizeBody} for the
   * update card — the cleaned lines are joined with " · " and the result is capped at
   * {@code maxChars} (surrogate-safe, never a doubled ellipsis). Empty input returns "".
   */
  public static String summarizeLine(String body, int maxChars) {
    String s = summarizeBody(body, maxChars);
    if (s.isEmpty()) return "";
    StringBuilder sb = new StringBuilder();
    for (String raw : s.split("\n")) {
      String line = raw.trim();
      if (line.isEmpty()) continue;
      if (sb.length() > 0) sb.append(" \u00b7 ");
      sb.append(line);
    }
    String out = sb.toString();
    if (maxChars > 0 && out.length() > maxChars) {
      int end = Math.max(0, maxChars - 1);
      if (end > 0 && Character.isHighSurrogate(out.charAt(end - 1))) end--;
      out = out.substring(0, end).trim();
      if (!out.endsWith("\u2026")) out = out + "\u2026";
    }
    return out;
  }

  /** v0.1.24: collapsed one-line release-note summary length on the update card. */
  public static final int NOTES_SUMMARY_CHARS = 220;
  /** v0.1.24: safety cap of the expanded release notes shown on the update card. */
  public static final int NOTES_FULL_MAX_CHARS = 4000;

  /**
   * v0.1.24 (PadCTS v1.3.2 / PadRemote v0.1.21 cross-patch): true when the cleaned release notes
   * are longer than the collapsed summary, so the update card offers the 더 보기/접기 control.
   * Short notes never show a toggle.
   */
  public static boolean notesCollapsible(String body) {
    String full = summarizeBody(body, 0);
    return !full.isEmpty() && full.length() > NOTES_SUMMARY_CHARS;
  }

  /**
   * v0.1.24: the expanded release notes for the update card — the same cleaned, markdown-stripped
   * multi-line text as the dialog, capped at {@link #NOTES_FULL_MAX_CHARS} (surrogate-safe).
   */
  public static String notesFull(String body) {
    return summarizeBody(body, NOTES_FULL_MAX_CHARS);
  }

  /**
   * v0.1.22 (cross-patch PadCTS v1.3.0): decimal size label using only KB/MB/GB/TB
   * (1,000 B = 1 KB, 1,000,000 B = 1 MB). Negative input returns "". Never emits binary units.
   * v0.1.24: promote the unit when the value ROUNDS to 1000.00 (999,999 B printed "1000.00 KB"
   * instead of "1.00 MB" before).
   */
  public static String formatBytes(long bytes) {
    if (bytes < 0L) return "";
    if (bytes < 1000L) return bytes + " B";
    double v = bytes / 1000.0;
    String[] units = {"KB", "MB", "GB", "TB"};
    int u = 0;
    while (u < units.length - 1 && Math.round(v * 100.0) >= 100000L) {
      v /= 1000.0;
      u++;
    }
    return String.format(Locale.ROOT, "%.2f %s", v, units[u]);
  }

  /**
   * v0.1.22: APK asset size (bytes) of a release — the exact NextStop-<version>.apk asset first,
   * otherwise 0 when no valid APK asset with a positive size exists.
   */
  public static long apkAssetSize(ReleaseInfo release, String version) {
    Asset apk = pickApkAsset(release, version);
    if (apk == null || !isAllowedAssetSize(apk.size)) return 0L;
    return apk.size;
  }

  /**
   * v0.1.22 (cross-patch PadCTS v1.3.0): pending APK metadata line for the update card —
   * {@code 대기 APK: v0.1.22 · 버전 코드 32 · minSdk 28 · 0.63 MB}. Unknown fields show {@code ?}.
   */
  public static String pendingMetaLine(String versionName, long versionCode, int minSdk, long sizeBytes) {
    String v = versionName == null || versionName.trim().isEmpty() ? "?" : "v" + versionName.trim();
    String code = versionCode > 0L ? String.valueOf(versionCode) : "?";
    String sdk = minSdk > 0 ? String.valueOf(minSdk) : "?";
    // v0.1.25 audit: a size outside (0, MAX_APK_BYTES] is shown as ? instead of printing an absurd
    // number (the same bound every update asset is checked against).
    String size = isAllowedAssetSize(sizeBytes) ? formatBytes(sizeBytes) : "?";
    return "대기 APK: " + v + " · 버전 코드 " + code + " · minSdk " + sdk + " · " + size;
  }

  /** v0.1.12: '---' · '***' · '___' · '|---|---|' 처럼 마크다운 가로줄·표 구분선만 있는 줄인지. */
  static boolean isMarkdownRule(String line) {
    if (line == null) return false;
    String s = line.trim();
    if (s.length() < 3) return false;
    int ruleChars = 0;
    boolean pipe = false;
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (c == '-' || c == '*' || c == '_') ruleChars++;
      else if (c == '|' || c == ':') pipe = true;
      else if (c == ' ') continue;
      else return false;
    }
    return ruleChars >= 3 || (pipe && ruleChars >= 1);
  }

  /** v0.1.12: 표 한 줄 `| a | b |` → `a · b` (빈 칸은 건너뜀). */
  static String tableRow(String line) {
    if (line == null || line.length() < 3) return line == null ? "" : line;
    String inner = line.substring(1, line.length() - 1);
    String[] cells = inner.split("\\|", -1);
    StringBuilder out = new StringBuilder();
    for (String cell : cells) {
      String v = cell.trim();
      if (v.isEmpty()) continue;
      if (out.length() > 0) out.append(" · ");
      out.append(v);
    }
    return out.toString();
  }

  // ---------------------------------------------------------------- network

  /**
   * Fetches and parses the latest published GitHub release (8 s timeout). Never throws.
   *
   * <p>v1.1.2 — when the REST API fails (HTTP 403 rate-limit on a shared carrier IP, 5xx,
   * timeout), falls back to the plain github.com {@code /releases/latest} redirect to read the
   * tag and builds the download URLs from the {@code NextStop-<version>.apk} naming rule (parity
   * with PadFont v1.1.1).
   */
  public static CheckResult fetchLatest() {
    return fetchLatestFromUrls(API_LATEST, RELEASES_LATEST);
  }

  /**
   * Test seam for {@link #fetchLatest()}: the API URL and web redirect URL are injectable.
   * v0.1.29 (SmoothOS v0.4.8 cross-patch): one monotonic deadline ({@link UpdateCheck#TOTAL_MS})
   * bounds the whole check — the API attempt, the pause and the web fallback.
   */
  static CheckResult fetchLatestFromUrls(final String apiUrl, final String webLatestUrl) {
    return fetchLatestFromUrls(apiUrl, webLatestUrl, UpdateCheck.deadline(System.nanoTime()));
  }

  /** v0.1.29: the same check under an explicit deadline (tests pass a tiny budget to prove the cap). */
  static CheckResult fetchLatestFromUrls(
      final String apiUrl, final String webLatestUrl, final long deadlineNanos) {
    CheckResult api = fetchLatestApi(apiUrl, UpdateCheck.FIRST_WAIT_MS, deadlineNanos);
    if (api.ok && api.release != null && !api.release.version.isEmpty()) return api;
    String apiError = api.error == null || api.error.isEmpty() ? "API failed" : api.error;
    // v0.1.29: a spent budget (or one that cannot outlive the retry pause) stops here — no
    // further connection is opened, so a black-holed network cannot stretch the check past 16 s.
    if (!UpdateCheck.canRetry(UpdateCheck.remainingMs(deadlineNanos, System.nanoTime()))) {
      return CheckResult.error(apiError + " / timeout");
    }
    try {
      Thread.sleep(UpdateCheck.RETRY_PAUSE_MS);
    } catch (InterruptedException interrupted) {
      Thread.currentThread().interrupt();
      return CheckResult.error(apiError + " / timeout");
    }
    try {
      String tag = fetchLatestTag(webLatestUrl, UpdateCheck.RETRY_WAIT_MS, deadlineNanos);
      ReleaseInfo rel = fallbackRelease(tag);
      if (rel == null) throw new IOException("bad release tag");
      return CheckResult.ok(rel);
    } catch (Exception e) {
      String fallbackError = e.getMessage();
      if (fallbackError == null || fallbackError.isEmpty()) {
        fallbackError = e.getClass().getSimpleName();
      }
      return CheckResult.error(apiError + " / " + fallbackError);
    }
  }

  /** v0.1.29: per-hop timeout capped by the check deadline ({@link UpdateCheck#hopTimeout}). */
  private static CheckResult fetchLatestApi(
      String apiUrl, int waitMs, long deadlineNanos) {
    HttpURLConnection conn = null;
    // v0.1.21 audit: follow redirects manually (at most 5 hops) and require every hop to stay on
    // https api.github.com / github.com — HttpURLConnection's built-in follower would silently
    // chase a tampered Location to any server or scheme.
    String target = apiUrl;
    try {
      for (int hop = 0; hop < MAX_REDIRECT_HOPS; hop++) {
        // v0.1.29: the wait of each hop shrinks to the time left in the whole-check budget — a
        // 5-hop redirect chain can no longer spend TIMEOUT_MS on every hop.
        final int hopWait = UpdateCheck.hopTimeout(waitMs, deadlineNanos, System.nanoTime());
        if (hopWait <= 0) return CheckResult.error("timeout");
        URL url = new URL(target);
        conn = (HttpURLConnection) url.openConnection();
        conn.setConnectTimeout(hopWait);
        conn.setReadTimeout(hopWait);
        conn.setRequestMethod("GET");
        conn.setRequestProperty("User-Agent", USER_AGENT);
        conn.setRequestProperty("Accept", "application/vnd.github+json");
        conn.setRequestProperty("X-GitHub-Api-Version", "2022-11-28");
        conn.setRequestProperty("Cache-Control", "no-cache");
        conn.setUseCaches(false);
        conn.setInstanceFollowRedirects(false);
        int code = conn.getResponseCode();
        if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
          String loc = conn.getHeaderField("Location");
          if (loc == null) loc = conn.getHeaderField("location");
          conn.disconnect();
          conn = null;
          if (loc == null || loc.isEmpty()) return CheckResult.error("HTTP " + code);
          // v0.1.23 (PadGuard v0.2.7 / PadFont v1.3.0 cross-patch): the raw Location must be
          // plain URL characters (no whitespace/control/bidi/backslash) before it is resolved,
          // and the resolved hop must still be an https api.github.com / github.com URL of THIS
          // repository. A protocol-relative "//evil.example/..." Location resolves to another
          // host and is refused; a backslash form is refused by the character rule.
          String rawLoc = loc.trim();
          if (!hasUrlSafeChars(rawLoc)) return CheckResult.error("blocked redirect");
          URL next;
          try {
            next = new URL(url, rawLoc);
          } catch (Exception badLoc) {
            return CheckResult.error("bad redirect location");
          }
          if (!isAllowedCheckUrl(next.toString())) return CheckResult.error("blocked redirect");
          target = next.toString();
          continue;
        }
        if (code != HttpURLConnection.HTTP_OK) {
          return CheckResult.error("HTTP " + code);
        }
        String body = readText(conn.getInputStream(), deadlineNanos);
        ReleaseInfo info = parseReleaseJson(body);
        if (info == null || info.version.isEmpty()) return CheckResult.error("invalid release JSON");
        if (info.draft) return CheckResult.error("draft release");
        // v0.0.6: /releases/latest는 사전 릴리스(pre-release)를 돌려주지 않는 게 정상이다. 응답이
        // prerelease=true면 받아들이지 않고 웹 태그 폴백으로 넘긴다.
        if (info.prerelease) return CheckResult.error("prerelease release");
        return CheckResult.ok(info);
      }
      return CheckResult.error("too many redirects");
    } catch (Exception e) {
      String msg = e.getMessage();
      return CheckResult.error(msg == null ? e.getClass().getSimpleName() : msg);
    } finally {
      if (conn != null) conn.disconnect();
    }
  }

  /**
   * Reads the latest release tag from the {@code /releases/latest} redirect without following
   * it. GitHub answers 302 with {@code Location: https://github.com/WaraGe/NextStop/releases/tag/v1.1.2}.
   */
  static String fetchLatestTag(String webLatestUrl) throws IOException {
    return fetchLatestTag(webLatestUrl, TIMEOUT_MS, UpdateCheck.NO_DEADLINE);
  }

  /**
   * v0.1.29: the same web fallback under the check deadline — its connect/read timeouts and the
   * HTML tag scan are all capped by the time left ({@link UpdateCheck#hopTimeout}).
   */
  static String fetchLatestTag(String webLatestUrl, int waitMs, long deadlineNanos) throws IOException {
    HttpURLConnection c = null;
    try {
      final int hopWait = UpdateCheck.hopTimeout(waitMs, deadlineNanos, System.nanoTime());
      if (hopWait <= 0) throw new IOException("timeout");
      c = (HttpURLConnection) new URL(webLatestUrl).openConnection();
      c.setConnectTimeout(hopWait);
      c.setReadTimeout(hopWait);
      c.setRequestMethod("GET");
      c.setInstanceFollowRedirects(false);
      c.setRequestProperty("User-Agent", USER_AGENT);
      c.setRequestProperty("Cache-Control", "no-cache");
      c.setUseCaches(false);
      int code = c.getResponseCode();
      String location = c.getHeaderField("Location");
      if (location == null) location = c.getHeaderField("location");
      // v0.1.21 audit: a redirect to another host/scheme (or a backslash/control trick) is not a
      // GitHub release-tag location. Only root-relative or https GitHub /releases/tag/ URLs pass.
      String tag =
          location != null && isAllowedTagLocation(location)
              ? tagFromReleaseLocation(location)
              : null;
      if (tag != null && (code == 301 || code == 302 || code == 303 || code == 307 || code == 308)) {
        return tag;
      }
      if (code == HttpURLConnection.HTTP_OK) {
        // Some networks/proxies already resolve the redirect: look for /releases/tag/<tag> in the body.
        // v0.0.7: read the body with a byte-incremental scanner (readHtmlTag) so the tag is found
        // even when the marker or tag is split across arbitrary 1..N-byte read chunks, and without
        // buffering the whole (possibly multi-megabyte) page in memory.
        String htmlTag = readHtmlTag(c.getInputStream(), HTML_SCAN_MAX_BYTES, deadlineNanos);
        if (htmlTag != null) return htmlTag;
        throw new IOException("latest release tag not found in page");
      }
      throw new IOException("redirect HTTP " + code);
    } finally {
      if (c != null) c.disconnect();
    }
  }

  /** v0.0.7: HTML 릴리스 페이지에서 태그를 찾을 때 읽는 최대 바이트 수. */
  public static final int HTML_SCAN_MAX_BYTES = 2 * 1024 * 1024;

  /**
   * v0.1.21 audit, v0.1.23 hardened (PadGuard v0.2.7 / PadFont v1.3.0 / PayCal v0.4.6
   * cross-patch): release metadata and API redirects may only use https on GitHub's two API/web
   * hosts and only on THIS repository's own paths — {@code api.github.com/repos/WaraGe/NextStop/…}
   * and {@code github.com/WaraGe/NextStop/…}. No user-info, unusual port, whitespace, control or
   * bidi FORMAT character, backslash, dot segment ({@code /../}) or non-ASCII path character is
   * accepted. Before, any path on those two hosts passed (for example another repository's API
   * path {@code /repos/Other/Repo/releases/latest}).
   */
  public static boolean isAllowedCheckUrl(String url) {
    if (url == null) return false;
    String u = url.trim();
    if (u.isEmpty() || u.length() > DOWNLOAD_URL_MAX || !u.equals(url)) return false;
    if (!hasUrlSafeChars(u)) return false;
    try {
      URL parsed = new URL(u);
      if (!"https".equalsIgnoreCase(parsed.getProtocol())) return false;
      if (parsed.getUserInfo() != null) return false;
      int port = parsed.getPort();
      if (port != -1 && port != 443) return false;
      String host = parsed.getHost();
      if (host == null || host.isEmpty()) return false;
      host = host.toLowerCase(Locale.ROOT);
      String path = parsed.getPath();
      if (!hasSafePath(path)) return false;
      if (host.equals("api.github.com")) {
        return path.equals("/repos/" + REPO) || path.startsWith("/repos/" + REPO + "/");
      }
      if (host.equals("github.com")) {
        return path.equals("/" + REPO) || path.startsWith("/" + REPO + "/");
      }
      return false;
    } catch (Exception e) {
      return false;
    }
  }

  /**
   * v0.1.23: plain URL characters only — no C0/C1 control, space, DEL, backslash or invisible
   * FORMAT character (bidi overrides, zero-width joiners). Browsers treat a backslash as a slash,
   * so {@code https://github.com\\@evil.example} could parse as another host.
   */
  static boolean hasUrlSafeChars(String s) {
    if (s == null) return false;
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (c <= 0x20 || c == 0x7F || c == '\\' || (c >= 0x80 && c <= 0x9F)
          || Character.getType(c) == Character.FORMAT) {
        return false;
      }
    }
    return true;
  }

  /**
   * v0.1.23: path segments must stay literal — no "." or ".." dot segment (a path like
   * {@code /repos/WaraGe/NextStop/../../Other/Repo} would escape the allowed prefix once the
   * server normalises it), and only plain URL path characters (letters, digits, '-', '_', '.',
   * '~', '/').
   */
  static boolean hasSafePath(String path) {
    if (path == null || path.isEmpty() || !path.startsWith("/")) return false;
    for (int i = 0; i < path.length(); i++) {
      char ch = path.charAt(i);
      boolean ok =
          (ch >= 'a' && ch <= 'z')
              || (ch >= 'A' && ch <= 'Z')
              || (ch >= '0' && ch <= '9')
              || ch == '/'
              || ch == '-'
              || ch == '_'
              || ch == '.'
              || ch == '~';
      if (!ok) return false;
    }
    for (String seg : path.split("/", -1)) {
      if (seg.equals(".") || seg.equals("..")) return false;
    }
    return true;
  }

  /**
   * v0.1.21 audit, v0.1.23 hardened: a /releases/latest redirect Location must be root-relative or
   * an https GitHub release-tag URL of THIS repository. Rejects protocol-relative {@code //evil},
   * other repositories, {@code .}/{@code ..} segments, other hosts, http, backslashes and
   * invisible/whitespace characters, and requires a real tag after /releases/tag/.
   */
  static boolean isAllowedTagLocation(String location) {
    if (location == null) return false;
    String l = location.trim();
    if (l.isEmpty() || l.length() > DOWNLOAD_URL_MAX || !l.equals(location)) return false;
    if (!hasUrlSafeChars(l)) return false;
    String repoPath = "/" + REPO + "/releases/tag/";
    if (l.startsWith("/")) {
      if (l.startsWith("//")) return false;
      String path = l;
      int cut = path.length();
      for (char stop : new char[] {'?', '#'}) {
        int k = path.indexOf(stop);
        if (k >= 0 && k < cut) cut = k;
      }
      path = path.substring(0, cut);
      return hasSafePath(path) && path.startsWith(repoPath) && tagFromReleaseLocation(path) != null;
    }
    if (!isAllowedCheckUrl(l)) return false;
    try {
      URL u = new URL(l);
      String path = u.getPath();
      return path != null && hasSafePath(path) && path.startsWith(repoPath)
          && tagFromReleaseLocation(path) != null;
    } catch (Exception e) {
      return false;
    }
  }

  /**
   * v0.1.23 (PadGuard v0.2.6 / PadFont v1.2.8 cross-patch), v0.1.24 hardened (PadCTS v1.3.3 /
   * PadRemote v0.1.21 parity): update downloads and every redirect hop must be https on GitHub's
   * release hosts only — the asset URL comes from GitHub's API JSON / the release naming rule,
   * and GitHub redirects release downloads to objects.githubusercontent.com or
   * release-assets.githubusercontent.com. The old wildcard {@code *.githubusercontent.com} also
   * admitted raw/user-images hosts, so only the two exact release-asset hosts are allowed now.
   * github.com and api.github.com downloads must stay on THIS repository's literal paths
   * ({@code /WaraGe/NextStop/releases/download/…}, {@code /repos/WaraGe/NextStop/…}) with no dot
   * segment or escape; the signed githubusercontent query string is not part of the path.
   * Every URL is capped at {@link #DOWNLOAD_URL_MAX} characters. A tampered redirect (other
   * scheme, host, {@code user@host} or non-standard port) is refused before any byte is written.
   * Loopback HTTP is kept only as the local test-server seam.
   */
  public static boolean isAllowedDownloadUrl(String url) {
    if (url == null) return false;
    String raw = url.trim();
    if (raw.isEmpty() || raw.length() > DOWNLOAD_URL_MAX || !raw.equals(url)) return false;
    if (!hasUrlSafeChars(raw)) return false;
    try {
      URL u = new URL(url);
      if (u.getUserInfo() != null) return false;
      String host = u.getHost();
      if (host == null || host.isEmpty()) return false;
      host = host.toLowerCase(Locale.ROOT);
      boolean loopback = host.equals("127.0.0.1") || host.equals("localhost") || host.equals("[::1]");
      if (loopback) return "http".equalsIgnoreCase(u.getProtocol()) || "https".equalsIgnoreCase(u.getProtocol());
      int port = u.getPort();
      if (port != -1 && port != 443) return false;
      if (!"https".equalsIgnoreCase(u.getProtocol())) return false;
      String path = u.getPath();
      if (!hasSafePath(path)) return false;
      if (host.equals("github.com")) {
        // v0.1.26 (SmoothOS v0.4.5 / PayCal v0.5.0 / PadGuard v0.2.10 cross-patch): the path must be
        // exactly <tag>/<asset> for this project's own release asset — not any file under
        // releases/download/ — and no query or fragment is allowed on the github.com hop.
        if (u.getQuery() != null || u.getRef() != null) return false;
        return releaseDownloadPath(path);
      }
      if (host.equals("api.github.com")) {
        // v0.1.27 (SmoothOS v0.4.6 · PadGuard v0.3.0 · PayCal v0.5.1 cross-patch): the API branch
        // used to allow every path under /repos/WaraGe/NextStop/ (issues, pulls, contents, bare
        // repo). Downloads may only use this repository's releases endpoints — releases,
        // releases/latest, releases/tags/<tag>, releases/assets/<id> — nothing else.
        return isAllowedReleasesApiPath(path);
      }
      return host.equals("objects.githubusercontent.com")
          || host.equals("release-assets.githubusercontent.com");
    } catch (Exception e) {
      return false;
    }
  }

  /**
   * v0.1.27 (SmoothOS v0.4.6 · PadGuard v0.3.0 · PayCal v0.5.1 cross-patch): true only for this
   * repository's GitHub REST releases paths — {@code /repos/WaraGe/NextStop/releases} and its
   * sub-paths. Update downloads never touch issues, pulls, contents or the bare repository API.
   */
  static boolean isAllowedReleasesApiPath(String path) {
    if (path == null) return false;
    String base = "/repos/" + REPO + "/releases";
    return path.equals(base) || path.startsWith(base + "/");
  }

  /**
   * v0.1.26 (SmoothOS v0.4.5 / PayCal v0.5.0 / PadGuard v0.2.10 cross-patch): a github.com release
   * download path after {@code /WaraGe/NextStop/releases/download/} must be exactly
   * {@code <tag>/<asset>} — two segments — for one of this project's own release assets:
   * {@code v<ver>/NextStop-<ver>.apk} or {@code v<ver>/NextStop-<ver>.apk.sha256}
   * ({@code ver} = 2..4 dot-separated numbers of 1..4 digits; the tag and the asset version must
   * match). Any other tag, asset name, version mismatch, uppercase {@code V}, extra path segment
   * or dot segment is refused — before, the prefix-only check admitted any file of this
   * repository's releases.
   */
  public static boolean releaseDownloadPath(String path) {
    String prefix = "/" + REPO + "/releases/download/";
    if (path == null || !path.startsWith(prefix)) return false;
    String rest = path.substring(prefix.length());
    int slash = rest.indexOf('/');
    if (slash <= 0 || slash == rest.length() - 1 || rest.indexOf('/', slash + 1) >= 0) return false;
    String tag = rest.substring(0, slash);
    String asset = rest.substring(slash + 1);
    String version = releaseTagVersion(tag);
    if (version.isEmpty()) return false;
    return asset.equals(APK_PREFIX + version + APK_SUFFIX)
        || asset.equals(APK_PREFIX + version + APK_SUFFIX + ".sha256");
  }

  /**
   * v0.1.26: the version part of a release tag {@code v<digits>.<digits>[.<digits>[.<digits>]]}
   * (2..4 dot-separated numbers of 1..4 digits each), or "" for anything else (no {@code v},
   * uppercase {@code V}, pre-release suffix, 5 parts, punctuation).
   */
  static String releaseTagVersion(String tag) {
    if (tag == null || tag.length() < 2 || tag.charAt(0) != 'v') return "";
    String v = tag.substring(1);
    if (v.length() > 20) return "";
    String[] parts = v.split("\\.", -1);
    if (parts.length < 2 || parts.length > 4) return "";
    for (String p : parts) {
      if (p.isEmpty() || p.length() > 4) return "";
      for (int i = 0; i < p.length(); i++) {
        char c = p.charAt(i);
        if (c < '0' || c > '9') return "";
      }
    }
    return v;
  }
  /**
   * v0.1.4: {@link InputStream#read(byte[])}가 데이터 없이 0을 연달아 돌려주는 깨진 스트림에서 멈추는 횟수.
   * 64번 연속 0까지는 참고, 65번째 연속 0에서 읽기를 그만둔다(무한 루프 차단).
   */
  public static final int HTML_ZERO_READ_LIMIT = 64;
  private static final byte[] RELEASE_TAG_MARKER =
      "/releases/tag/".getBytes(Charset.forName("US-ASCII"));
  private static final int[] RELEASE_TAG_FAILURE = buildFailure(RELEASE_TAG_MARKER);

  /** KMP 실패 함수: 마커가 겹쳐 나타나도(/releases/releases/tag/…) 건너뛰지 않게 한다. */
  private static int[] buildFailure(byte[] pat) {
    int[] f = new int[pat.length];
    int k = 0;
    for (int i = 1; i < pat.length; i++) {
      while (k > 0 && pat[i] != pat[k]) k = f[k - 1];
      if (pat[i] == pat[k]) k++;
      f[i] = k;
    }
    return f;
  }

  // ---------------------------------------------------------------- v0.1.5 HTML5 attribute state machine

  /** 태그 이름을 읽는 중. */
  static final int ATTR_TAG_NAME = 0;
  /** 특성 이름 앞(공백 무시). */
  static final int ATTR_BEFORE_NAME = 1;
  /** 특성 이름을 읽는 중. */
  static final int ATTR_NAME = 2;
  /** 특성 이름 뒤(공백 뒤 '='를 기다리는 중). */
  static final int ATTR_AFTER_NAME = 3;
  /** 특성 값 앞(공백 뒤 따옴표 또는 따옴표 없는 값을 기다리는 중). */
  static final int ATTR_BEFORE_VALUE = 4;
  /** 큰따옴표로 묶은 특성 값 안. */
  static final int ATTR_VALUE_DQ = 5;
  /** 작은따옴표로 묶은 특성 값 안. */
  static final int ATTR_VALUE_SQ = 6;
  /** 따옴표 없는 특성 값 안. */
  static final int ATTR_VALUE_UNQUOTED = 7;
  /** 닫힌 인용부호 값 뒤. */
  static final int ATTR_AFTER_VALUE = 8;
  /** 자기 닫힘 '/' 뒤(다음 '>'를 기다림). */
  static final int ATTR_SELF_CLOSING = 9;

  /**
   * v0.1.5: HTML5 토크나이저의 태그 내부 단계를 그대로 옮긴 특성 상태 기계다.
   *
   * <p>v0.1.4까지는 "직전 비공백 글자가 '='인가(prevSig)"라는 어림으로 인용부호를 열었다. 그래서
   * (1) 따옴표 없는 특성 값 속의 '=' 뒤에 온 인용부호를 값의 시작으로 오인했고,
   * (2) 닫힌 값 뒤 '='·인용부호가 이어지는 비정상 태그에서 진짜 경계를 잃었으며,
   * (3) 태그 안의 '<'를 새 태그 시작으로 보고 태그를 쪼개 canonical 링크를 놓쳤다.
   *
   * <p>여기서는 HTML5처럼 {@code '='} 다음(공백 허용)에서만 인용부호 값을 열고, 따옴표 없는 값은
   * 공백에서만 끝나며, 닫힌 인용부호 뒤에 바로 붙은 특성 이름({@code rel="canonical"href=…})도
   * 받아들인다. 이 함수는 재소비(reconsume) 경우까지 한 호출 안에서 처리해 새 상태만 돌려준다.
   * 태그의 끝('>')은 호출자({@link #readHtmlTag})가 인용부호 안이 아닐 때만 자른다.
   */
  static int attrStep(int state, char c) {
    switch (state) {
      case ATTR_TAG_NAME:
        if (isHtmlSpace(c)) return ATTR_BEFORE_NAME;
        if (c == '/') return ATTR_SELF_CLOSING;
        return ATTR_TAG_NAME; // '>'는 호출자가 태그 끝으로 처리하고, 인용부호·'='도 HTML5처럼 이름의 글자다
      case ATTR_BEFORE_NAME:
        if (isHtmlSpace(c)) return ATTR_BEFORE_NAME;
        if (c == '/') return ATTR_SELF_CLOSING;
        return c == '>' ? ATTR_BEFORE_NAME : ATTR_NAME; // 인용부호·'='도 HTML5처럼 특성 이름의 글자
      case ATTR_NAME:
        if (isHtmlSpace(c)) return ATTR_AFTER_NAME;
        if (c == '/') return ATTR_SELF_CLOSING;
        if (c == '=') return ATTR_BEFORE_VALUE;
        return ATTR_NAME;
      case ATTR_AFTER_NAME:
        if (isHtmlSpace(c)) return ATTR_AFTER_NAME;
        if (c == '/') return ATTR_SELF_CLOSING;
        if (c == '=') return ATTR_BEFORE_VALUE;
        return c == '>' ? ATTR_AFTER_NAME : attrStep(ATTR_BEFORE_NAME, c);
      case ATTR_BEFORE_VALUE:
        if (isHtmlSpace(c)) return ATTR_BEFORE_VALUE;
        if (c == '"') return ATTR_VALUE_DQ;
        if (c == '\'') return ATTR_VALUE_SQ;
        return c == '>' ? ATTR_BEFORE_VALUE : attrStep(ATTR_VALUE_UNQUOTED, c);
      case ATTR_VALUE_DQ:
        return c == '"' ? ATTR_AFTER_VALUE : ATTR_VALUE_DQ;
      case ATTR_VALUE_SQ:
        return c == '\'' ? ATTR_AFTER_VALUE : ATTR_VALUE_SQ;
      case ATTR_VALUE_UNQUOTED:
        if (isHtmlSpace(c)) return ATTR_BEFORE_NAME;
        return ATTR_VALUE_UNQUOTED; // 따옴표도 값의 글자다
      case ATTR_AFTER_VALUE:
        if (isHtmlSpace(c)) return ATTR_BEFORE_NAME;
        if (c == '/') return ATTR_SELF_CLOSING;
        return c == '>' ? ATTR_AFTER_VALUE : attrStep(ATTR_BEFORE_NAME, c);
      case ATTR_SELF_CLOSING:
        return c == '>' ? ATTR_SELF_CLOSING : attrStep(ATTR_BEFORE_NAME, c);
      default:
        return ATTR_NAME;
    }
  }

  /** v0.1.5: 지금 상태가 따옴표로 묶은 특성 값 안인지(그 안의 '>'는 태그를 끝내지 않는다). */
  static boolean attrInQuotedValue(int state) {
    return state == ATTR_VALUE_DQ || state == ATTR_VALUE_SQ;
  }

  /**
   * v0.0.8: github.com 릴리스 HTML 본문에서 릴리스 태그를 <b>바이트 증분 스캐너</b>로 읽는다.
   *
   * <p>우선순위: {@code <link rel="canonical" href="…/releases/tag/<tag>">} → {@code <meta
   * property="og:url" content="…">} → {@code <meta name="twitter:url" content="…">} → 문서 어디든
   * 처음 나오는 {@code /releases/tag/<tag>} 폴백. v0.0.7까지는 첫 링크를 그대로 썼는데, 릴리스
   * 페이지 머리·탐색에 다른 릴리스 링크가 먼저 나오면 엉뚱한 태그로 업데이트를 확인할 수 있었다.
   * canonical을 찾는 즉시 멈추고, 없으면 og:url → twitter:url → 첫 링크 순으로 고른다.
   *
   * <p>바이트 단위 상태 기계라 {@link InputStream#read(byte[])}가 1바이트씩 돌려주든 N바이트씩
   * 돌려주든 태그·속성·인용부호가 청크 경계에서 잘리지 않는다. 페이지 전체를 메모리에 올리지 않고,
   * {@code maxBytes} 안에서 찾은 최선의 후보를 돌려준다(없으면 null). HTML 주석({@code <!-- … -->})과
   * {@code <!DOCTYPE>}·{@code <?…?>}는 태그 후보에서 제외한다.
   *
   * <p>v0.0.9: 예산({@code maxBytes})이 링크 태그(<code>/releases/tag/v0.0…</code>) 한가운데서 끝나면
   * 그동안 모은 잘린 조각을 태그로 돌려주지 않는다. v0.0.7까지는 2MB 예산이 태그 중간을 자르면
   * {@code v0.0} 같은 잘린 태그를 업데이트 버전으로 받아들일 수 있었다 — 이제는 태그를 끝내는 구분
   * 글자(인용부호·공백·문서 끝)까지 실제로 읽었을 때만 후보로 인정한다.
   *
   * <p>v0.1.1: <b>폴백 스캔도 태그 스캐너와 같은 규칙으로 주석·선언·처리 명령어를 건너뛴다.</b>
   * v0.0.9까지는 폴백 KMP가 문서 전체 바이트를 그대로 훑어, 주석 처리된
   * {@code <!-- /releases/tag/v9.9.9 -->}·{@code <!DOCTYPE …>}·{@code <?…?>} 안의 링크가
   * canonical/og:url 없는 페이지에서 진짜 링크보다 먼저 나오면 그 태그를 버전으로 받아들였다.
   * 또한 HTML5의 빈 주석 {@code <!-->}·{@code <!--->}는 여는 즉시 닫히도록 했다(예전에는 문서 끝까지
   * 주석으로 삼켜 뒤의 canonical 링크를 보지 못했다). 두 규칙 모두 바이트 단위 상태 기계라
   * 청크 경계와 무관하고, 모든 바이트를 한 번씩만 보므로 선형 시간이다.
   *
   * <p>v0.1.2: 주석을 HTML5의 6상태(comment start · comment start dash · comment · comment end
   * dash · comment end · comment end bang)로 구현하고, {@code <!} 선언 뒤를 주석("<!--") ·
   * {@code <![CDATA[…]]>} · {@code <!DOCTYPE …>} · bogus comment로 나눈다. 이전에는
   * {@code <!-- x --!>}가 주석을 닫지 않아 뒤의 canonical을 놓쳤고, {@code <!>}·{@code <!->}
   * bogus comment가 다음 '>'까지 삼켰으며, CDATA 내용의 '>'·DOCTYPE 인용 문자열 안의 '>'에서
   * 구역이 일찍 끝나 가짜 canonical/링크를 집었다. 모두 상태 기계 안에서 고치고 1바이트 청크까지
   * 같은 결과를 낸다.
   *
   * <p>v0.1.4: {@link InputStream#read(byte[])}가 0을 연달아 돌려주는 깨진 스트림에서 무한 루프를 막는다
   * ({@link #HTML_ZERO_READ_LIMIT}번 연속 0까지 허용). 그 중단은 EOF가 아니라서 잘린 태그 조각을 후보로
   * 받지 않는다. 닫힌 인용부호 뒤에 길 잃은 인용부호가 온 경우를 새 값의 시작으로 오인하던 prevSig 흔적도
   * 고쳐(닫는 인용부호를 prevSig로 남김) 다음 태그의 canonical을 놓치지 않는다.
   *
   * <p>v0.1.5: 태그 안 인용부호·경계 판정을 prevSig 어림 대신 {@link #attrStep(int, char)} HTML5 특성
   * 상태 기계로 바꿨다 — '=' 뒤에서만(공백 허용) 인용부호 값이 열리고, 따옴표 없는 값 안의 인용부호·'='는
   * 글자이며, 닫힌 값 뒤에 바로 붙은 특성({@code rel="canonical"href=…})도 읽고, 태그 안의 '<'는 새 태그를
   * 시작하지 않는다(HTML5처럼 특성 이름의 글자). 그래서 깨진 태그 하나가 뒤의 canonical 링크를 가르지 않는다.
   *
   * <p>v0.1.6: 태그 길이 예산({@code MAX_TAG_CHARS})을 <b>바이트가 아니라 글자(코드 포인트)</b>로 센다.
   * 스캐너는 바이트를 Latin-1 글자로 그대로 받아 HTML5처럼 비ASCII 바이트를 문자(U+FFFD 치환과 같은
   * 효과)로 다루는데 — 구분자·키워드는 모두 ASCII라 토큰 판정은 HTML5와 같다 — 길이 예산만 바이트로
   * 세면 한글 제목(한 글자 3바이트)이 든 링크 태그가 4096바이트에서 먼저 넘쳐 canonical 링크를 놓쳤다.
   * 이제 UTF-8 연속 바이트(10xxxxxx)는 앞 글자의 일부로 보고 새 글자만 센다.
   *
   * <p>v0.1.7: HTML5의 <b>태그 열기(tag open) · 종료 태그 열기(end tag open)</b> 상태를 그대로 따른다.
   * 데이터 상태의 {@code '<'}는 뒤에 ASCII 영문자(또는 {@code !}·{@code ?}·{@code /})가 올 때만 태그를
   * 연다 — {@code '<'} 다음이 그 밖의 글자(예: {@code <3}, {@code < b}, {@code <<})이면 HTML5처럼 그냥
   * 글자로 보고 다음 글자를 데이터 상태에서 다시 본다. 예전에는 {@code <3 <link rel="canonical" …>}를
   * 한 태그로 삼켜 뒤의 canonical 링크를 놓쳤다(앞의 링크 v9.9.9가 반환됨).
   * {@code </} 다음이 ASCII 영문자가 아니면 bogus comment(첫 '>'까지)로 건너뛴다.
   * 속성 값 안의 {@code <!--}·{@code <![CDATA[}·{@code <?}는 v0.1.5의 {@link #attrStep} 상태 기계가
   * 인용부호 안 글자로 처리하므로 주석/CDATA/선언으로 오인해 canonical을 삼키지 않는다(회귀 테스트).
   */
  static String readHtmlTag(InputStream in, int maxBytes) throws IOException {
    return readHtmlTag(in, maxBytes, UpdateCheck.NO_DEADLINE);
  }

  /**
   * v0.1.29: the same HTML scan with the whole-check deadline — checked between reads so a slow
   * drip of page bytes cannot stretch the fallback past the 16 s budget (IOException "timeout").
   */
  static String readHtmlTag(InputStream in, int maxBytes, long deadlineNanos) throws IOException {
    if (in == null || maxBytes <= 0) return null;
    final int m = RELEASE_TAG_MARKER.length;
    final int MAX_TAG_CHARS = 4096;
    final int MAX_TAG_BYTES = MAX_TAG_CHARS * 4; // 잘못된 UTF-8 바이트까지 넉넉히 담을 상한

    // 폴백: 문서 어디든 처음 나오는 /releases/tag/<tag> (KMP)
    String fallbackTag = null;
    int matched = 0;
    StringBuilder tagBuf = null;
    // canonical > og:url > twitter:url
    String ogTag = null;
    String twitterTag = null;

    long total = 0L;
    boolean budgetStopped = false;
    boolean brokenStream = false;
    int zeroReads = 0;
    byte[] buf = new byte[8 * 1024];

    // v0.1.2: HTML5 토크나이저의 주석 6상태(comment start · comment start dash · comment · comment
    // end dash · comment end · comment end bang)와 bogus comment · DOCTYPE · CDATA 구역을 명시적
    // 상태로 나눈다. 상태 번호 2 이상은 모두 "건너뛰는 구역"(폴백 KMP를 끊는다).
    final int ST_DATA = 0;
    final int ST_TAG = 1;
    final int ST_COMMENT_START = 2;
    final int ST_COMMENT_START_DASH = 3;
    final int ST_COMMENT = 4;
    final int ST_COMMENT_END_DASH = 5;
    final int ST_COMMENT_END = 6;
    final int ST_COMMENT_END_BANG = 7;
    final int ST_BOGUS = 8;
    final int ST_DOCTYPE = 9;
    final int ST_CDATA = 10;
    final String DOCTYPE_OPEN = "<!doctype"; // ASCII 대소문자 무시
    final String CDATA_OPEN = "<![CDATA["; // 대소문자 구분(HTML5 외래 콘텐츠·XML)

    int state = ST_DATA;
    boolean tagOverflow = false;
    char doctypeQuote = 0;
    int cdataBrackets = 0;
    int attrState = ATTR_TAG_NAME;
    int tagChars = 0; // v0.1.6: 태그 안에서 센 글자(코드 포인트) 수 — 연속 바이트는 세지 않는다
    boolean endTagOpen = false; // v0.1.7: "</" 직후 — 다음 글자가 ASCII 영문자면 종료 태그, 아니면 bogus comment
    StringBuilder currentTag = new StringBuilder();

    while (true) {
      if (deadlineNanos != UpdateCheck.NO_DEADLINE && System.nanoTime() >= deadlineNanos) {
        throw new IOException("timeout");
      }
      int n = in.read(buf);
      if (n < 0) break;
      if (n == 0) {
        // v0.1.4: 0바이트를 계속 돌려주는 깨진 스트림에서 무한히 맴돌지 않는다(64회 연속 0까지 허용,
        // 65번째에 멈춤). 이런 중단은 EOF가 아니므로 끝나지 않은 태그 조각(tagBuf)을 받아들이지 않는다.
        if (++zeroReads > HTML_ZERO_READ_LIMIT) {
          brokenStream = true;
          break;
        }
        continue;
      }
      zeroReads = 0;
      boolean stop = false;
      for (int k = 0; k < n; k++) {
        if (total >= maxBytes) {
          stop = true;
          budgetStopped = true;
          break;
        }
        total++;
        byte b = buf[k];
        char c = (char) (b & 0xff);

        // ---- 폴백 KMP: 첫 /releases/tag/<tag> ----
        // v0.1.1: 주석·선언(<!DOCTYPE>·<![CDATA[…]]>)·처리 명령어(<?…?>)·bogus comment 안의 링크는
        // 링크가 아니다. 건너뛰는 구역은 글자 흐름을 끊으므로 진행 중이던 마커/태그 후보를 버린다.
        if (state >= ST_COMMENT_START) {
          tagBuf = null;
          matched = 0;
        } else if (fallbackTag == null) {
          if (tagBuf != null) {
            if (b >= 0 && isReleaseTagByte(b)) {
              if (tagBuf.length() < 64) {
                tagBuf.append((char) b);
              } else {
                // 64자를 넘는 태그는 잘못된 링크로 보고 다음 마커를 계속 찾는다.
                tagBuf = null;
                matched = 0;
              }
            } else {
              if (tagBuf.length() > 0 && isReleaseTag(tagBuf.toString())) {
                fallbackTag = tagBuf.toString();
              }
              tagBuf = null;
              matched = b == RELEASE_TAG_MARKER[0] ? 1 : 0;
            }
          } else {
            while (matched > 0 && b != RELEASE_TAG_MARKER[matched]) {
              matched = RELEASE_TAG_FAILURE[matched - 1];
            }
            if (b == RELEASE_TAG_MARKER[matched]) matched++;
            if (matched == m) {
              matched = 0;
              tagBuf = new StringBuilder();
            }
          }
        }

        // ---- HTML5 주석 6상태 · bogus comment · DOCTYPE · CDATA ----
        switch (state) {
          case ST_COMMENT_START:
            // "<!--" 직후. '-'면 comment start dash, '>'면 빈 주석 즉시 닫힘(<!-->), 그 밖은 주석 본문.
            if (c == '-') state = ST_COMMENT_START_DASH;
            else if (c == '>') state = ST_DATA;
            else state = ST_COMMENT;
            continue;
          case ST_COMMENT_START_DASH:
            // "<!--" + '-' 직후. '-'면 comment end("<!---->"), '>'면 즉시 닫힘(<!--->).
            if (c == '-') state = ST_COMMENT_END;
            else if (c == '>') state = ST_DATA;
            else state = ST_COMMENT;
            continue;
          case ST_COMMENT:
            if (c == '-') state = ST_COMMENT_END_DASH;
            continue;
          case ST_COMMENT_END_DASH:
            // 본문의 '-' 하나 뒤. '-'가 이어지면 comment end, 아니면 다시 본문.
            state = c == '-' ? ST_COMMENT_END : ST_COMMENT;
            continue;
          case ST_COMMENT_END:
            // 본문의 "--" 뒤. '>'면 닫힘, '!'면 comment end bang("--!>"), '-'면 end 유지, 그 밖은 본문.
            if (c == '>') state = ST_DATA;
            else if (c == '!') state = ST_COMMENT_END_BANG;
            else if (c != '-') state = ST_COMMENT;
            continue;
          case ST_COMMENT_END_BANG:
            // v0.1.2: HTML5 comment end bang 상태 — "--!>"도 주석을 닫는다.
            // "--!-" 뒤의 '>'는 닫지 않는다(스펙: comment end dash로 가고 '>'는 본문 글자).
            if (c == '>') state = ST_DATA;
            else if (c == '-') state = ST_COMMENT_END_DASH;
            else state = ST_COMMENT;
            continue;
          case ST_BOGUS:
            // "<?…" · "<!…"(주석·DOCTYPE·CDATA가 아닌 선언) — 첫 '>'에서 닫힌다.
            if (c == '>') state = ST_DATA;
            continue;
          case ST_DOCTYPE:
            // v0.1.2: DOCTYPE의 PUBLIC/SYSTEM 인용 문자열 안 '>'는 선언을 끝내지 않는다.
            if (doctypeQuote != 0) {
              if (c == doctypeQuote) doctypeQuote = 0;
            } else if (c == '"' || c == '\'') {
              doctypeQuote = c;
            } else if (c == '>') {
              state = ST_DATA;
            }
            continue;
          case ST_CDATA:
            // v0.1.2: "<![CDATA["는 "]]>"까지 통째로 건너뛴다(내용에 '>'가 있어도 링크가 아니다).
            if (c == ']') {
              cdataBrackets++;
            } else if (c == '>' && cdataBrackets >= 2) {
              state = ST_DATA;
              cdataBrackets = 0;
            } else {
              cdataBrackets = 0;
            }
            continue;
          case ST_DATA:
            if (c == '<') {
              state = ST_TAG;
              tagOverflow = false;
              attrState = ATTR_TAG_NAME;
              tagChars = 0;
              currentTag.setLength(0);
              currentTag.append('<');
            }
            continue;
          default:
            break; // ST_TAG — 아래 태그 처리
        }
        // --- 태그 안 (v0.1.5: HTML5 특성 상태 기계 attrStep) ---
        int tagLen = currentTag.length();
        if (tagLen == 1) {
          if (c == '!') {
            currentTag.append(c);
            continue;
          }
          if (c == '?') {
            state = ST_BOGUS; // 처리 명령어 <?… 는 bogus comment로서 첫 '>'까지
            continue;
          }
          if (c == '/') {
            // v0.1.7: "</" — 다음 글자를 end tag open 상태에서 본다.
            currentTag.append(c);
            endTagOpen = true;
            continue;
          }
          if (!isAsciiAlpha(c)) {
            // v0.1.7: HTML5 tag open 상태 — '<' 뒤에 ASCII 영문자가 아니면 '<'는 그냥 글자이고
            // 다음 글자를 데이터 상태에서 다시 본다. 이 '<'가 뒤의 canonical 링크를 태그 안으로
            // 삼키지 않게 한다(<3 · < b · << 등). 새 태그가 될 수 있도록 '<'만 다시 태그로 연다.
            state = ST_DATA;
            tagOverflow = false;
            attrState = ATTR_TAG_NAME;
            tagChars = 0;
            currentTag.setLength(0);
            if (c == '<') {
              state = ST_TAG;
              currentTag.append('<');
            }
            continue;
          }
        } else if (endTagOpen) {
          // v0.1.7: HTML5 end tag open 상태 — "</" 뒤에 ASCII 영문자가 아니면 종료 태그가 아니라
          // 첫 '>'까지의 bogus comment다(HTML5처럼 '>' 하나면 그 자리에서 닫힌다).
          endTagOpen = false;
          if (!isAsciiAlpha(c)) {
            currentTag.setLength(0);
            state = c == '>' ? ST_DATA : ST_BOGUS;
            continue;
          }
        }
        if (tagLen >= 2 && currentTag.charAt(1) == '!') {
          // v0.1.2: "<!" 뒤는 "<!--"(주석) · "<![CDATA[" · "<!DOCTYPE" · 그 밖(bogus comment)로 나눈다.
          // bogus comment는 바로 그 '>'에서 닫히므로(<!>, <!->) 닫는 '>'를 따로 소비하지 않는다.
          if (tagLen == 2) {
            if (c == '-') {
              currentTag.append(c);
              continue;
            }
            if (c == '[') {
              currentTag.append(c);
              continue;
            }
            if (c == 'd' || c == 'D') {
              currentTag.append('d');
              continue;
            }
            state = c == '>' ? ST_DATA : ST_BOGUS;
            continue;
          }
          if (tagLen == 3 && currentTag.charAt(2) == '-') {
            // "<!-": 다음이 '-'면 "<!--" 주석 시작, 아니면 bogus(이 '>' 하나로 닫힐 수 있다).
            if (c == '-') {
              state = ST_COMMENT_START;
            } else {
              state = c == '>' ? ST_DATA : ST_BOGUS;
            }
            continue;
          }
          if (currentTag.charAt(2) == '[') {
            // "<![CDATA[" 후보 — 한 글자라도 다르면 bogus comment.
            if (tagLen < CDATA_OPEN.length() && c == CDATA_OPEN.charAt(tagLen)) {
              currentTag.append(c);
              if (tagLen + 1 == CDATA_OPEN.length()) {
                state = ST_CDATA;
                cdataBrackets = 0;
              }
            } else {
              state = c == '>' ? ST_DATA : ST_BOGUS;
            }
            continue;
          }
          // "<!DOCTYPE" 후보(currentTag의 'd'는 소문자로 보관). 한 글자라도 다르면 bogus comment.
          if (tagLen < DOCTYPE_OPEN.length() && asciiLower(c) == DOCTYPE_OPEN.charAt(tagLen)) {
            currentTag.append(c);
            if (tagLen + 1 == DOCTYPE_OPEN.length()) {
              state = ST_DOCTYPE;
              doctypeQuote = 0;
            }
          } else {
            state = c == '>' ? ST_DATA : ST_BOGUS;
          }
          continue;
        }
        // v0.1.5: 태그 안의 '<'는 HTML5처럼 그냥 특성 이름·값의 글자다(새 태그를 시작하지 않는다).
        // 따옴표로 묶은 특성 값 안의 '>'도 태그를 끝내지 않는다 — 인용부호 밖의 '>'만 태그의 끝이다.
        if (c == '>' && !attrInQuotedValue(attrState)) {
          state = ST_DATA;
          if (!tagOverflow) {
            currentTag.append(c);
            String[] found = parseReleaseMetaTag(currentTag.toString());
            if (found != null) {
              if (found[0] != null) return found[0]; // canonical이 최우선 — 즉시 멈춘다
              if (found[1] != null && ogTag == null) ogTag = found[1];
              if (found[2] != null && twitterTag == null) twitterTag = found[2];
            }
          }
          continue;
        }
        attrState = attrStep(attrState, c);
        if (!tagOverflow) {
          // v0.1.6: UTF-8 연속 바이트(10xxxxxx)는 앞 글자의 일부라 새 글자로 세지 않는다.
          boolean continuation = (b & 0xC0) == 0x80;
          if (!continuation) {
            if (tagChars >= MAX_TAG_CHARS) {
              tagOverflow = true;
            } else {
              tagChars++;
            }
          }
          if (!tagOverflow) {
            if (currentTag.length() < MAX_TAG_BYTES) currentTag.append(c);
            else tagOverflow = true;
          }
        }
      }
      if (stop) break;
    }
    if (ogTag != null) return ogTag;
    if (twitterTag != null) return twitterTag;
    if (fallbackTag != null) return fallbackTag;
    // v0.0.9: 예산이 태그 중간에서 끝났으면(budgetStopped) 모은 조각은 잘린 태그이므로 버린다.
    // 파일 끝(EOF)까지 읽어 태그가 끝난 경우에만 마지막 후보를 인정한다.
    // v0.1.4: 0바이트 스트림 중단(brokenStream)도 EOF가 아니므로 같은 규칙으로 잘린 조각을 버린다.
    if (!budgetStopped && !brokenStream && tagBuf != null && tagBuf.length() > 0 && isReleaseTag(tagBuf.toString())) {
      return tagBuf.toString();
    }
    return null;
  }

  /** ASCII 16진수 한 글자(0-9a-fA-F)의 값, 아니면 -1. v0.1.0: \\u 이스케이프 검사용. */
  private static int hexDigit(char c) {
    if (c >= '0' && c <= '9') return c - '0';
    if (c >= 'a' && c <= 'f') return c - 'a' + 10;
    if (c >= 'A' && c <= 'F') return c - 'A' + 10;
    return -1;
  }

  /**
   * v0.1.6: {@code rel} 특성값이 HTML5의 <b>공백으로 나눈 토큰 집합</b>에 {@code canonical}을 담았는지.
   *
   * <p>HTML5의 "space-separated tokens"는 <b>ASCII 공백</b>(U+0009 탭 · U+000A LF · U+000C FF · U+000D CR ·
   * U+0020 스페이스)만으로 나누고 키워드는 ASCII 대소문자를 가리지 않는다. 예전에는 Java 정규식
   * {@code \\s+}로 나눠 수직 탭(U+000B)까지 구분자로 봤고(LF·FF는 HTML5와 같음), 앞뒤 {@code trim()}도
   * U+0000–U+0020 전체를 잘라 HTML5에 없는 글자를 구분자처럼 다뤘다. NBSP(U+00A0)·U+2028·U+3000 같은
   * 비ASCII 공백은 HTML5처럼 <b>나누지 않는다</b> — {@code rel="canonical\u00a0alternate"}는 canonical이 아니다.
   */
  static boolean relHasCanonical(String rel) {
    if (rel == null) return false;
    int n = rel.length();
    int i = 0;
    while (i < n) {
      while (i < n && isHtmlSpace(rel.charAt(i))) i++;
      int start = i;
      while (i < n && !isHtmlSpace(rel.charAt(i))) i++;
      if (asciiEqualsIgnoreCase(rel, start, i, "canonical")) return true;
    }
    return false;
  }

  /**
   * v0.1.6/v0.1.7: ASCII 대소문자만 가린다(HTML5 ASCII case-insensitive). {@code s[from, to)}가
   * {@code word}와 같으면 true. {@link String#equalsIgnoreCase}·{@code toLowerCase(Locale.ROOT)}는
   * 유니코드 대소문자 접기를 해 터키어 점 없는 i(U+0131)·점 있는 İ(U+0130)·켈빈 기호(U+212A)처럼
   * ASCII처럼 보이는 글자를 'i'·'k'와 같은 글자로 받아들일 수 있어, HTML5가 ASCII로만 정의한
   * 키워드 비교(태그·속성 이름, rel 토큰, meta property/name)에는 쓰지 않는다.
   */
  static boolean asciiEqualsIgnoreCase(CharSequence s, int from, int to, String word) {
    if (s == null || word == null || from < 0 || to < from || to > s.length()) return false;
    if (to - from != word.length()) return false;
    for (int k = 0; k < word.length(); k++) {
      if (asciiLower(s.charAt(from + k)) != asciiLower(word.charAt(k))) return false;
    }
    return true;
  }

  /** v0.1.7: ASCII 대문자만 소문자로 바꾼 문자열(다른 글자는 그대로 — 유니코드 접기 없음). */
  private static String asciiLower(String s) {
    if (s == null) return null;
    StringBuilder sb = null;
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      char l = asciiLower(c);
      if (sb != null) {
        sb.append(l);
      } else if (l != c) {
        sb = new StringBuilder(s.length());
        sb.append(s, 0, i).append(l);
      }
    }
    return sb == null ? s : sb.toString();
  }

  /**
   * v0.0.8: 완결된 태그 하나({@code <link …>} 또는 {@code <meta …>})를 해석해
   * {@code {canonical, og:url, twitter:url}} 후보 태그를 돌려준다(해당 없음 null). 태그·속성 이름은
   * ASCII 대소문자만 가리고, 속성 순서·인용부호("…"/'…')·여러 rel 토큰·자기 닫힘('/>')을 지원한다.
   *
   * <p>v0.1.7: HTML5처럼 태그 이름은 태그의 첫 글자부터 <b>공백·'/'·'&gt;'까지 전체</b>다. 예전에는
   * 앞의 ASCII 영문자만 읽고 거기서 멈춰 {@code <link<link rel="canonical" href=…>}처럼 깨진 태그를
   * {@code <link>}+특성으로 읽어 canonical을 받아들였다(HTML5 태그 이름은 "link<link"). 태그·속성
   * 이름·meta 종류 비교도 {@link #asciiEqualsIgnoreCase}로만 한다 — 점 없는 i·켈빈 기호 같은 유니코드
   * 비슷한 글자가 ASCII 키워드로 접히지 않는다.
   *
   * <p>v0.1.8: 속성 값을 HTML5처럼 숫자 문자 참조 디코드({@link #decodeNumericRefs})한 뒤 판정한다 —
   * {@code href="/releases&#47;tag&#47;v0.1.8"}·{@code rel="canon&#105;cal"}·{@code property="og:u&#114;l"}을
   * HTML5와 같은 뜻으로 읽는다. 디코드 결과가 U+FFFD거나 ASCII 키워드가 아니면 받아들이지 않는다.
   */
  private static String[] parseReleaseMetaTag(String rawTag) {
    if (rawTag == null || rawTag.length() < 3) return null;
    int n = rawTag.length();
    int p = 1;
    while (p < n && isHtmlSpace(rawTag.charAt(p))) p++;
    int nameStart = p;
    // HTML5 tag name 상태: 공백·'/'·'>' 전까지가 태그 이름이다(인용부호·'='·'<'도 이름의 글자).
    while (p < n) {
      char ch = rawTag.charAt(p);
      if (isHtmlSpace(ch) || ch == '/' || ch == '>') break;
      p++;
    }
    int nameEnd = p;
    boolean isLink = asciiEqualsIgnoreCase(rawTag, nameStart, nameEnd, "link");
    boolean isMeta = !isLink && asciiEqualsIgnoreCase(rawTag, nameStart, nameEnd, "meta");
    if (!isLink && !isMeta) return null;
    Map<String, String> attrs = new LinkedHashMap<>();
    while (p < n) {
      while (p < n && (isHtmlSpace(rawTag.charAt(p)) || rawTag.charAt(p) == '/')) p++;
      if (p >= n || rawTag.charAt(p) == '>') break;
      int ns = p;
      while (p < n) {
        char ch = rawTag.charAt(p);
        if (isHtmlSpace(ch) || ch == '=' || ch == '>' || ch == '/') break;
        p++;
      }
      if (p == ns) {
        p++;
        continue;
      }
      String attr = asciiLower(rawTag.substring(ns, p));
      while (p < n && isHtmlSpace(rawTag.charAt(p))) p++;
      String value = "";
      if (p < n && rawTag.charAt(p) == '=') {
        p++;
        while (p < n && isHtmlSpace(rawTag.charAt(p))) p++;
        if (p < n && (rawTag.charAt(p) == '"' || rawTag.charAt(p) == '\'')) {
          char q = rawTag.charAt(p++);
          int vs = p;
          while (p < n && rawTag.charAt(p) != q) p++;
          value = rawTag.substring(vs, p);
          if (p < n) p++;
        } else {
          int vs = p;
          while (p < n && !isHtmlSpace(rawTag.charAt(p)) && rawTag.charAt(p) != '>') p++;
          value = rawTag.substring(vs, p);
        }
      }
      // v0.1.8: HTML5는 속성 값의 문자 참조를 디코드한다 — &#47; · &#x2F; 같은 숫자 참조가 든
      // canonical/og:url/twitter:url 링크와 rel·property를 HTML5와 같은 뜻으로 읽는다.
      if (!value.isEmpty()) value = decodeNumericRefs(value);
      if (!attr.isEmpty() && !attrs.containsKey(attr)) attrs.put(attr, value);
    }
    if (isLink) {
      // v0.1.6: HTML5 공백 토큰 집합 규칙(relHasCanonical) — rel="canonical alternate"·"alternate canonical" 등
      if (!relHasCanonical(attrs.get("rel"))) return null;
      String tag = tagFromReleaseLocation(attrs.get("href"));
      if (tag != null && isReleaseTag(tag)) return new String[] {tag, null, null};
      return null;
    }
    String kind = attrs.get("property");
    if (kind == null) kind = attrs.get("name");
    if (kind == null) return null;
    int ks = 0;
    int ke = kind.length();
    while (ks < ke && kind.charAt(ks) <= ' ') ks++;
    while (ke > ks && kind.charAt(ke - 1) <= ' ') ke--;
    if (asciiEqualsIgnoreCase(kind, ks, ke, "og:url")) {
      String tag = tagFromReleaseLocation(attrs.get("content"));
      if (tag != null && isReleaseTag(tag)) return new String[] {null, tag, null};
    } else if (asciiEqualsIgnoreCase(kind, ks, ke, "twitter:url")) {
      String tag = tagFromReleaseLocation(attrs.get("content"));
      if (tag != null && isReleaseTag(tag)) return new String[] {null, null, tag};
    }
    return null;
  }

  /**
   * v0.1.8: HTML5 숫자 문자 참조(character reference)를 속성 값에서 디코드한다 — {@code &#65;}(10진수) ·
   * {@code &#x41;}(16진수, x/X)이며 끝의 {@code ;}는 선택이다(HTML5 속성 값의 역사적 규칙).
   *
   * <ul>
   *   <li>{@code &#0;} · 서로게이트({@code 0xD800–0xDFFF}) · {@code 0x10FFFF} 초과는 U+FFFD — NUL이나
   *       짝 없는 서로게이트가 비교를 빠져나가지 못한다.
   *   <li>C1 제어 문자 {@code 0x80–0x9F}는 HTML5가 정한 windows-1252 표로 매핑한다
   *       ({@code &#128;} → € U+20AC, {@code &#x99;} → ™ …; 표에 없는 0x81·0x8D·0x8F·0x90·0x9D는 그대로).
   *   <li>속성 값에서 {@code ;} 없이 바로 뒤에 {@code =}나 ASCII 영숫자가 오면(역사적 규칙) 디코드하지 않는다 —
   *       {@code href="/x&#47=2"} 는 글자 그대로다. 따옴표·공백·값 끝이 뒤에 오면 디코드한다.
   *   <li>{@code &#} · {@code &#x} 뒤에 ASCII 숫자가 없거나, 전각 숫자({@code &#４７;})·비ASCII 글자는
   *       글자 그대로 둔다.
   * </ul>
   *
   * <p>이름 있는 참조({@code &amp;} · {@code &sol;} …)는 디코드하지 않는다 — 스캐너가 필요로 하는 것은
   * 숫자 참조이고, 뒤의 태그·rel 판정은 ASCII만 받아들이므로 U+FFFD·비슷한 글자가 릴리스 태그나
   * {@code canonical}로 이어지지 않는다. 모든 글자는 한 번씩만 보며(선형), 숫자 열의 누적 값은
   * {@code 0x110000}에서 포화시켜 1MB짜리 숫자 열에서도 넘치지 않는다. 단일 패스라
   * {@code &#38;#47;} 은 {@code &#47;} 로 남고 다시 치환되지 않는다.
   */
  static String decodeNumericRefs(String raw) {
    if (raw == null || raw.indexOf('&') < 0) return raw == null ? "" : raw;
    StringBuilder sb = new StringBuilder(raw.length());
    int n = raw.length();
    for (int i = 0; i < n; i++) {
      char c = raw.charAt(i);
      if (c != '&' || i + 2 >= n || raw.charAt(i + 1) != '#') {
        sb.append(c);
        continue;
      }
      int j = i + 2;
      boolean hex = raw.charAt(j) == 'x' || raw.charAt(j) == 'X';
      if (hex) j++;
      int digitsStart = j;
      int base = hex ? 16 : 10;
      int value = 0;
      while (j < n) {
        int d = refDigit(raw.charAt(j), hex);
        if (d < 0) break;
        if (value <= 0x10FFFF) {
          value = value * base + d;
          if (value > 0x10FFFF) value = 0x110000;
        }
        j++;
      }
      if (j == digitsStart) {
        // "&#" / "&#x" with no ASCII digit is not a character reference: literal text.
        sb.append(c);
        continue;
      }
      boolean semicolon = j < n && raw.charAt(j) == ';';
      char next = j < n ? raw.charAt(j) : 0;
      if (!semicolon && (next == '=' || isAsciiAlnum(next))) {
        // HTML5 historical attribute rule: an unterminated reference before '=' or a letter/digit stays literal.
        sb.append(c);
        continue;
      }
      sb.appendCodePoint(numericRefCodePoint(value));
      i = semicolon ? j : j - 1;
    }
    return sb.toString();
  }

  /** One ASCII digit of {@code &#…} (decimal) or {@code &#x…} (hex), or -1. */
  private static int refDigit(char c, boolean hex) {
    if (c >= '0' && c <= '9') return c - '0';
    if (hex) {
      if (c >= 'a' && c <= 'f') return c - 'a' + 10;
      if (c >= 'A' && c <= 'F') return c - 'A' + 10;
    }
    return -1;
  }

  private static boolean isAsciiAlnum(char c) {
    return (c >= '0' && c <= '9') || (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z');
  }

  /** HTML5 numeric character reference end state → code point. */
  private static int numericRefCodePoint(int value) {
    if (value == 0 || value > 0x10FFFF || (value >= 0xD800 && value <= 0xDFFF)) return 0xFFFD;
    if (value >= 0x80 && value <= 0x9F) {
      switch (value) {
        case 0x80: return 0x20AC;
        case 0x82: return 0x201A;
        case 0x83: return 0x0192;
        case 0x84: return 0x201E;
        case 0x85: return 0x2026;
        case 0x86: return 0x2020;
        case 0x87: return 0x2021;
        case 0x88: return 0x02C6;
        case 0x89: return 0x2030;
        case 0x8A: return 0x0160;
        case 0x8B: return 0x2039;
        case 0x8C: return 0x0152;
        case 0x8E: return 0x017D;
        case 0x91: return 0x2018;
        case 0x92: return 0x2019;
        case 0x93: return 0x201C;
        case 0x94: return 0x201D;
        case 0x95: return 0x2022;
        case 0x96: return 0x2013;
        case 0x97: return 0x2014;
        case 0x98: return 0x02DC;
        case 0x99: return 0x2122;
        case 0x9A: return 0x0161;
        case 0x9B: return 0x203A;
        case 0x9C: return 0x0153;
        case 0x9E: return 0x017E;
        case 0x9F: return 0x0178;
        default: return value; // 0x81, 0x8D, 0x8F, 0x90, 0x9D are not mapped by windows-1252
      }
    }
    return value;
  }

  private static boolean isHtmlSpace(char c) {
    return c == ' ' || c == '\t' || c == '\n' || c == '\r' || c == '\f';
  }

  /** ASCII 대문자만 소문자로(HTML5의 ASCII case-insensitive 비교용). */
  private static char asciiLower(char c) {
    return (c >= 'A' && c <= 'Z') ? (char) (c + 32) : c;
  }

  /** v0.1.7: ASCII 영문자(A–Z · a–z)인지 — HTML5 tag open / end tag open 상태 판정용. */
  private static boolean isAsciiAlpha(char c) {
    return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z');
  }

  private static boolean isReleaseTagByte(byte b) {
    return (b >= 'a' && b <= 'z')
        || (b >= 'A' && b <= 'Z')
        || (b >= '0' && b <= '9')
        || b == '.'
        || b == '_'
        || b == '-'
        || b == '+';
  }

  /**
   * v0.1.19 감사: {@link InputStream#read(byte[])}가 데이터 없이 0을 연달아 돌려주는 깨진 스트림에서
   * 멈추는 횟수(64번까지 참고, 65번째 연속 0에서 중단). 다운로드·해시·JSON 읽기 루프가 무한히 돌던 것을
   * 막는다(readHtmlTag의 HTML_ZERO_READ_LIMIT와 같은 값).
   */
  public static final int ZERO_READ_LIMIT = 64;

  /** v0.1.11: 진행률 콜백 — 작업 스레드에서 호출된다. {@code totalBytes}는 Content-Length가 없으면 -1. */
  public interface ProgressListener {
    /** 지금까지 받은 바이트 수와 전체 크기(-1 = 모름). */
    void onProgress(long bytesRead, long totalBytes);

    /** 본문을 다 받고 크기 확인을 마친 뒤, SHA-256·APK 검증을 시작하기 직전에 불린다. */
    default void onVerifying() {}

    /**
     * v0.1.31: a failed try is about to be retried — {@code retryNumber} is 1 for the first retry
     * ("다시 시도 1/2") and {@code maxRetries} is {@code tries - 1}. Called on the worker thread
     * right before the retry starts (after the pause).
     */
    default void onRetry(int retryNumber, int maxRetries) {}
  }

  /**
   * v0.1.11: HTTP {@code Content-Length} 헤더 읽기 — 없거나 공백·음수·숫자가 아니면 -1(크기 모름),
   * 아니면 바이트 수(0은 빈 본문으로 유효). 0~9 ASCII 숫자만 받는다.
   */
  public static long parseContentLength(String header) {
    if (header == null) return -1L;
    String s = header.trim();
    if (s.isEmpty() || s.length() > 18) return -1L;
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (c < '0' || c > '9') return -1L;
    }
    try {
      return Long.parseLong(s);
    } catch (NumberFormatException e) {
      return -1L;
    }
  }

  /** 파일의 SHA-256 소문자 16진수(심볼릭 링크를 따르지 않는 스트림으로 스트리밍 해시). */
  public static String sha256Hex(File file) throws IOException {
    if (file == null || !isRegularNoFollow(file)) throw new IOException("not a regular file");
    MessageDigest md;
    try {
      md = MessageDigest.getInstance("SHA-256");
    } catch (Exception e) {
      throw new IOException("SHA-256 unavailable");
    }
    try (InputStream in = java.nio.file.Files.newInputStream(
        file.toPath(), java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
      byte[] buf = new byte[16 * 1024];
      int n;
      int zeros = 0;
      while ((n = in.read(buf)) >= 0) {
        // v0.1.19 감사: 데이터 없이 0을 되돌리는 깨진 스트림에서 무한히 돌지 않는다(readHtmlTag와 같은 규칙).
        if (n == 0) {
          if (++zeros > ZERO_READ_LIMIT) throw new IOException("stream stalled");
          continue;
        }
        zeros = 0;
        md.update(buf, 0, n);
      }
    }
    byte[] digest = md.digest();
    StringBuilder sb = new StringBuilder(digest.length * 2);
    for (byte b : digest) {
      sb.append(Character.forDigit((b >> 4) & 0xf, 16));
      sb.append(Character.forDigit(b & 0xf, 16));
    }
    return sb.toString();
  }

  /**
   * v0.1.30 (PadFont v1.3.8 · SmoothOS v0.4.5 교차 패치): 업데이트 APK 내려받기 재시도 코어.
   * 최대 {@link #DOWNLOAD_MAX_TRIES}(3)회 시도하고, 실패한 시도 뒤에는
   * {@link #downloadRetryPauseMs(int)}(800 ms → 1,600 ms)만큼 쉰 뒤 새 {@code .part}로 다시 받는다.
   * 저장공간 부족(ENOSPC)은 첫 실패에서 곧바로 멈추고, 4xx(408/429 제외)·정책 거부·크기 초과·
   * SHA-256 불일치·APK 무결성 실패처럼 다시 해도 같은 실패는 반복하지 않는다. 실패한 시도의
   * {@code .part}는 남기지 않는다.
   */
  public static final class DownloadResult {
    public final boolean ok;
    public final long bytes;
    public final int attempts;
    public final String error;

    DownloadResult(boolean ok, long bytes, int attempts, String error) {
      this.ok = ok;
      this.bytes = bytes;
      this.attempts = attempts;
      this.error = error == null ? "" : error;
    }

    /** True when the failure was a full cache volume (ENOSPC / "No space left on device"). */
    public boolean isSpace() {
      return !ok && isSpaceFailure(error);
    }

    /** v0.1.31: true when the user cancelled the download (thread interrupt) — not a network failure. */
    public boolean isCancelled() {
      return !ok && "interrupted".equals(error);
    }
  }

  /** v0.1.30: the pause between download tries (tests record the pauses). */
  interface Sleeper {
    void sleep(long ms) throws InterruptedException;
  }

  /** v0.1.30: opens the .part file exclusively (tests inject an ENOSPC failure). */
  interface PartOpener {
    java.nio.channels.FileChannel open(File part) throws IOException;
  }

  private static final Sleeper THREAD_SLEEPER = new Sleeper() {
    @Override
    public void sleep(long ms) throws InterruptedException {
      Thread.sleep(ms);
    }
  };

  /** v0.1.30: the production .part opener — CREATE_NEW(배타 생성)으로 링크 따라쓰기를 막는다. */
  private static final PartOpener CREATENEW_PART_OPENER = new PartOpener() {
    @Override
    public java.nio.channels.FileChannel open(File part) throws IOException {
      return java.nio.channels.FileChannel.open(
          part.toPath(),
          java.nio.file.StandardOpenOption.CREATE_NEW,
          java.nio.file.StandardOpenOption.WRITE);
    }
  };

  /** v0.1.30: pause after failed attempt 1 → 800 ms, after failed attempt 2 → 1,600 ms. */
  public static long downloadRetryPauseMs(int failedAttempt) {
    if (failedAttempt < 1) return 0L;
    long pause = DOWNLOAD_RETRY_BASE_MS * failedAttempt;
    return pause > 60_000L ? 60_000L : pause;
  }

  /**
   * v0.1.31 (PayCal v0.5.6 cross-patch): the monotonic deadline of a download that started at
   * {@code startNanos} — {@link #DOWNLOAD_TOTAL_MS} (3 minutes) later, clamped at Long.MAX_VALUE so
   * the addition can never wrap into the past.
   */
  public static long downloadDeadline(long startNanos) {
    final long add = DOWNLOAD_TOTAL_MS * 1_000_000L;
    return startNanos > Long.MAX_VALUE - add ? Long.MAX_VALUE : startNanos + add;
  }

  /** v0.1.30: true for a full cache volume (ENOSPC / "No space left on device"). */
  public static boolean isSpaceFailure(String error) {
    if (error == null) return false;
    String lower = error.toLowerCase(Locale.ROOT);
    return lower.contains("enospc")
        || lower.contains("no space left")
        || lower.equals("space")
        || lower.startsWith("space:");
  }

  /**
   * v0.1.30: whether a failed download try is worth repeating. A full volume (ENOSPC), a refused
   * URL or redirect, an oversized asset, a bad digest/name/size, an APK integrity failure, a
   * local rename failure and a 4xx response other than 408/429 are final; network errors, short
   * reads, stalled streams and HTTP 5xx / 408 / 429 are retried after the pause.
   */
  public static boolean isRetryableDownloadError(String error) {
    if (error == null || error.isEmpty()) return false;
    if (isSpaceFailure(error)) return false;
    String lower = error.toLowerCase(Locale.ROOT);
    if (lower.contains("disallowed")
        || lower.contains("redirect")
        || lower.contains("too many redirects")
        || lower.contains("64 mb")
        || lower.contains("unsafe")
        || lower.contains("cache dir")
        || lower.contains("no usable sha")
        || lower.contains("sha-256 mismatch")
        || lower.contains("size mismatch")
        || lower.contains("integrity")
        || lower.contains("rename failed")
        || lower.contains("old file")
        || lower.contains("mkdirs failed")
        || lower.contains("no url")
        || lower.contains("interrupted")) {
      // v0.1.31: a user cancel (thread interrupt) is final — never retried.
      return false;
    }
    if (lower.startsWith("http ")) {
      if (lower.startsWith("http 408") || lower.startsWith("http 429")) return true;
      return !lower.startsWith("http 4") && !lower.startsWith("http 3");
    }
    return lower.contains("timed out")
        || lower.contains("timeout")
        || lower.contains("connect")
        || lower.contains("reset")
        || lower.contains("broken pipe")
        || lower.contains("short read")
        || lower.contains("socket")
        || lower.contains("stream")
        || lower.contains("unexpected end")
        || lower.contains("eof")
        || lower.contains("network")
        || lower.contains("unreachable")
        || lower.contains("unknownhost")
        || lower.contains("host")
        || lower.contains("incomplete")
        || lower.contains("stalled")
        || lower.contains("refused");
  }

  /**
   * v0.1.30: the pure-Java download retry core. Each try runs {@link #downloadAttempt} on a fresh
   * {@code .part}; a failed try deletes its {@code .part} before a retry, a successful try
   * renames it over {@code dir/fileName} (so no {@code .part} stays behind), and the loop stops
   * at once on ENOSPC or any non-retryable failure. Package-private test seam: the sleeper and
   * the .part opener are injectable (null opener = the production CREATE_NEW opener).
   */
  static DownloadResult downloadWithRetries(
      String url, File dir, String fileName, String expectedSha256, long expectedSize,
      ProgressListener listener, int maxTries, Sleeper sleeper, PartOpener opener) {
    // v0.1.31: a call without an explicit deadline still gets the 3-minute whole-download budget.
    return downloadWithRetries(url, dir, fileName, expectedSha256, expectedSize, listener, maxTries,
        sleeper, opener, downloadDeadline(System.nanoTime()), null);
  }

  /**
   * v0.1.31 (PayCal v0.5.6 cross-patch): the retry core with the whole-download deadline
   * ({@link #downloadDeadline(long)}). The deadline bounds every attempt, every retry pause and
   * every read ({@link UpdateCheck#expired(long, long)} — exact at nanosecond precision); when the
   * budget is spent no further attempt starts. A thread interrupt (user cancel) stops at once with
   * {@code interrupted}, is never retried, and the thread's interrupt flag is restored for the
   * caller. Before each retry starts the listener's {@link ProgressListener#onRetry(int, int)}
   * fires ("다시 시도 1/2") and the progress resets to (0, -1).
   */
  static DownloadResult downloadWithRetries(
      String url, File dir, String fileName, String expectedSha256, long expectedSize,
      ProgressListener listener, int maxTries, Sleeper sleeper, PartOpener opener,
      long deadlineNanos) {
    return downloadWithRetries(url, dir, fileName, expectedSha256, expectedSize, listener, maxTries,
        sleeper, opener, deadlineNanos, null);
  }

  /**
   * v0.1.35 (SmoothOS v0.5.5 · PadRemote v0.1.33 패리티): the same retry core, and when {@code
   * shaOut} is a two-element array it receives the expected digest ({@code shaOut[0]}) and the
   * digest actually computed from the downloaded {@code .part} ({@code shaOut[1]}) of the final
   * try — a SHA-256 mismatch or an APK integrity failure after the digest matched — so the
   * download history can keep the masked front of both. Cleared at the start of every try; a
   * failure before any digest was computed leaves both empty.
   */
  static DownloadResult downloadWithRetries(
      String url, File dir, String fileName, String expectedSha256, long expectedSize,
      ProgressListener listener, int maxTries, Sleeper sleeper, PartOpener opener,
      long deadlineNanos, String[] shaOut) {
    final int tries = Math.max(1, maxTries);
    String lastError = "";
    for (int attempt = 1; attempt <= tries; attempt++) {
      // v0.1.31: a cancel that arrived between tries (or before the first one) stops here.
      if (Thread.currentThread().isInterrupted()) {
        return new DownloadResult(false, 0L, attempt - 1, "interrupted");
      }
      if (UpdateCheck.expired(deadlineNanos, System.nanoTime())) {
        return new DownloadResult(false, 0L, attempt - 1,
            lastError.isEmpty() ? "download timeout" : lastError);
      }
      if (attempt > 1) {
        // v0.1.31: tell the UI which retry is starting ("다시 시도 1/2") and zero the progress row.
        notifyRetry(listener, attempt - 1, tries - 1);
        notifyProgress(listener, 0L, -1L);
      }
      if (shaOut != null && shaOut.length >= 2) {
        shaOut[0] = "";
        shaOut[1] = "";
      }
      try {
        long bytes =
            downloadAttempt(url, dir, fileName, expectedSha256, expectedSize, listener, opener,
                deadlineNanos, shaOut);
        return new DownloadResult(true, bytes, attempt, "");
      } catch (IOException e) {
        lastError = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
      } catch (RuntimeException e) {
        lastError = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
      }
      // v0.1.31 audit: a cancel that landed while this try was failing wins over the failure —
      // the user asked to stop, so report interrupted instead of a network error or another retry.
      if (Thread.currentThread().isInterrupted()) {
        return new DownloadResult(false, 0L, attempt, "interrupted");
      }
      if (isSpaceFailure(lastError) || !isRetryableDownloadError(lastError) || attempt >= tries) {
        return new DownloadResult(false, 0L, attempt, lastError);
      }
      final long pause = downloadRetryPauseMs(attempt);
      // v0.1.31: a pause the remaining budget cannot cover means no next try.
      if (UpdateCheck.remainingMs(deadlineNanos, System.nanoTime()) <= pause) {
        return new DownloadResult(false, 0L, attempt,
            lastError.isEmpty() ? "download timeout" : lastError);
      }
      try {
        if (sleeper != null) sleeper.sleep(pause);
      } catch (InterruptedException ie) {
        Thread.currentThread().interrupt();
        return new DownloadResult(false, 0L, attempt, "interrupted");
      }
      if (UpdateCheck.expired(deadlineNanos, System.nanoTime())) {
        return new DownloadResult(false, 0L, attempt,
            lastError.isEmpty() ? "download timeout" : lastError);
      }
    }
    return new DownloadResult(false, 0L, tries, lastError);
  }

  /**
   * v0.1.11: 릴리스 APK를 {@code dir/fileName} 로 안전하게 내려받는다 (v0.1.30: 재시도 코어 경유).
   *
   * <p>본문은 {@code <fileName>.part} 에 먼저 쓰고, (1) Content-Length와 릴리스 자산 크기(expectedSize)
   * 일치, (2) .part 파일의 SHA-256 일치, (3) .part가 실제 APK(ZIP + AndroidManifest.xml + classes.dex)인지
   * {@link #isIntactApk(File)} 검사 — 세 가지를 <b>모두</b> 통과한 뒤에만 기존 APK를 한 번의 rename으로
   * 바꾼다. 어느 하나라도 실패하면 새 .part만 지우고 기존 APK는 그대로 둔다(다시 시도 가능). 진행률은
   * {@link ProgressListener}로 {@code Content-Length} 기준(없거나 자산 크기도 모르면 -1)을 알린다.
   * v0.1.30: up to {@link #DOWNLOAD_MAX_TRIES} tries with an 800 ms / 1,600 ms pause through
   * {@link #downloadWithRetries}; ENOSPC and non-retryable failures stop at once.
   */
  public static long downloadVerified(
      String url, File dir, String fileName, String expectedSha256, long expectedSize,
      ProgressListener listener) throws IOException {
    return downloadVerified(url, dir, fileName, expectedSha256, expectedSize, listener, null);
  }

  /**
   * v0.1.35: the same verified download, and when {@code shaOut} is a two-element array it
   * carries back the expected and the actually computed SHA-256 of a checksum / integrity
   * failure (see {@link #downloadWithRetries(String, File, String, String, long,
   * ProgressListener, int, Sleeper, PartOpener, long, String[])}).
   */
  public static long downloadVerified(
      String url, File dir, String fileName, String expectedSha256, long expectedSize,
      ProgressListener listener, String[] shaOut) throws IOException {
    DownloadResult r =
        downloadWithRetries(
            url, dir, fileName, expectedSha256, expectedSize, listener,
            DOWNLOAD_MAX_TRIES, THREAD_SLEEPER, CREATENEW_PART_OPENER,
            downloadDeadline(System.nanoTime()), shaOut);
    if (r.ok) return r.bytes;
    throw new IOException(r.error);
  }

  /**
   * v0.1.30: one download try — validates the arguments, writes {@code <fileName>.part}, checks
   * the declared Content-Length against {@link #MAX_APK_BYTES} (64 MB) before reading a byte,
   * streams the body, fails a body cut short of its declared length with {@code short read N/M},
   * verifies size/SHA-256/APK integrity and renames over the destination only after all pass.
   * On any failure — including an unchecked Error — the partial file is removed in {@code finally}
   * and the existing pending APK is left untouched.
   */
  static long downloadAttempt(
      String url, File dir, String fileName, String expectedSha256, long expectedSize,
      ProgressListener listener, PartOpener opener, long deadlineNanos) throws IOException {
    return downloadAttempt(url, dir, fileName, expectedSha256, expectedSize, listener, opener,
        deadlineNanos, null);
  }

  /** v0.1.35: the same one try, reporting the expected / actual SHA-256 on a checksum or integrity failure. */
  static long downloadAttempt(
      String url, File dir, String fileName, String expectedSha256, long expectedSize,
      ProgressListener listener, PartOpener opener, long deadlineNanos, String[] shaOut)
      throws IOException {
    if (url == null || url.trim().isEmpty()) throw new IOException("no url");
    // v0.1.31: a cancel or spent budget before the first byte is final for this try.
    if (Thread.currentThread().isInterrupted()) throw new IOException("interrupted");
    if (UpdateCheck.expired(deadlineNanos, System.nanoTime())) throw new IOException("download timeout");
    if (dir == null || !isSafeApkName(fileName)) throw new IOException("unsafe update file name");
    if (isSymlink(dir)) throw new IOException("cache dir");
    if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("cache dir");
    String expected = expectedSha256 == null ? "" : expectedSha256.trim().toLowerCase(Locale.ROOT);
    if (!isSha256Hex(expected)) throw new IOException("no usable SHA-256");
    if (expectedSize > MAX_APK_BYTES) throw new IOException("APK is larger than 64 MB");
    File part = new File(dir, fileName + ".part");
    File dest = new File(dir, fileName);
    // 미리 만들어 둔 심볼릭/하드 링크 .part를 따라 쓰지 않도록 남아 있던 항목을 먼저 지운다(v0.1.6 규칙).
    try {
      if (java.nio.file.Files.exists(part.toPath(), java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
        java.nio.file.Files.delete(part.toPath());
      }
      if (java.nio.file.Files.exists(part.toPath(), java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
        throw new IOException("unsafe partial file");
      }
    } catch (IOException | RuntimeException deleteFailed) {
      throw new IOException("unsafe partial file");
    }
    HttpURLConnection conn = null;
    long total = 0L;
    boolean stored = false;
    try {
      conn = openFollowingRedirects(url, deadlineNanos);
      int code = conn.getResponseCode();
      if (code != HttpURLConnection.HTTP_OK) throw new IOException("HTTP " + code);
      long contentLength = parseContentLength(conn.getHeaderField("Content-Length"));
      // v0.1.30: a declared Content-Length beyond the 64 MB cap is refused before reading a byte.
      if (contentLength > MAX_APK_BYTES) throw new IOException("APK is larger than 64 MB");
      if (expectedSize > 0 && contentLength > 0 && contentLength != expectedSize) {
        throw new IOException("APK size mismatch");
      }
      long progressTotal = contentLength > 0 ? contentLength : (expectedSize > 0 ? expectedSize : -1L);
      notifyProgress(listener, 0L, progressTotal);
      try (InputStream in = conn.getInputStream()) {
        // v0.1.19 감사: .part를 CREATE_NEW(배타 생성)로 열어, 지우기 직후 경합으로 생긴 심볼릭 링크를
        // 따라가 다른 파일을 잘라 쓰는 TOCTOU를 막는다(FileOutputStream은 O_CREAT|O_TRUNC로 링크를 따른다).
        java.nio.channels.FileChannel out;
        try {
          out = opener == null ? CREATENEW_PART_OPENER.open(part) : opener.open(part);
        } catch (java.nio.file.FileAlreadyExistsException exists) {
          throw new IOException("unsafe partial file");
        }
        if (isSymlink(part) || !isRegularNoFollow(part)) {
          try {
            out.close();
          } catch (IOException ignored) {
          }
          throw new IOException("unsafe partial file");
        }
        try {
          byte[] buf = new byte[16 * 1024];
          int n;
          int zeros = 0;
          while ((n = in.read(buf)) >= 0) {
            // v0.1.31: a user cancel (thread interrupt) ends the transfer; the .part is removed in
            // finally and the existing pending APK is left untouched.
            if (Thread.currentThread().isInterrupted()) throw new IOException("interrupted");
            if (UpdateCheck.expired(deadlineNanos, System.nanoTime())) {
              throw new IOException("download timeout");
            }
            if (n == 0) {
              if (++zeros > ZERO_READ_LIMIT) throw new IOException("download stalled");
              continue;
            }
            zeros = 0;
            total += n;
            if (total > MAX_APK_BYTES) throw new IOException("APK is larger than 64 MB");
            java.nio.ByteBuffer bb = java.nio.ByteBuffer.wrap(buf, 0, n);
            while (bb.hasRemaining()) out.write(bb);
            notifyProgress(listener, total, progressTotal);
          }
          out.force(true);
        } finally {
          out.close();
        }
      }
      // v0.1.30: a body cut short of its declared Content-Length is a truncated download (retried).
      if (contentLength >= 0 && total != contentLength) {
        throw new IOException("short read " + total + "/" + contentLength);
      }
      if (expectedSize > 0 && total != expectedSize) throw new IOException("APK size mismatch");
      notifyVerifying(listener);
      String got = sha256Hex(part);
      if (!expected.equals(got)) {
        // v0.1.35: the download history keeps the masked front of both digests.
        if (shaOut != null && shaOut.length >= 2) {
          shaOut[0] = expected;
          shaOut[1] = got;
        }
        throw new IOException("SHA-256 mismatch");
      }
      if (!isIntactApk(part)) {
        if (shaOut != null && shaOut.length >= 2) {
          shaOut[0] = expected;
          shaOut[1] = got;
        }
        throw new IOException("APK integrity check failed");
      }
      if (!part.renameTo(dest)) {
        if (dest.exists() && !dest.delete()) throw new IOException("old file");
        if (!part.renameTo(dest)) throw new IOException("rename failed");
      }
      if (isSymlink(dest) || !isRegularNoFollow(dest)) {
        try {
          java.nio.file.Files.deleteIfExists(dest.toPath());
        } catch (IOException | RuntimeException ignored) {
        }
        throw new IOException("rename failed");
      }
      cleanupAfterVerified(dir, fileName);
      stored = true;
      return total;
    } catch (IOException | RuntimeException e) {
      if (e instanceof IOException) throw (IOException) e;
      throw new IOException(e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
    } finally {
      if (conn != null) conn.disconnect();
      // v0.1.30 audit: also clean a partial file left by an Error (e.g. OOM) — before, only
      // IOException/RuntimeException removed it.
      if (!stored) deletePart(part);
    }
  }

  /** v0.1.30: deletes only a regular, non-symlink .part (never follows a planted link). */
  private static void deletePart(File part) {
    try {
      if (!isSymlink(part) && isRegularNoFollow(part)) part.delete();
    } catch (RuntimeException ignored) {
    }
  }

  /**
   * 리다이렉트(301/302/303/307/308)를 최대 {@link #MAX_REDIRECT_HOPS}번 따라가 200 응답 연결을 돌려준다.
   * v0.1.23 감사: 첫 URL과 모든 홉을 {@link #isAllowedDownloadUrl}로 검증한다(예전에는 GitHub 자산
   * 주소에서 다른 호스트로 튀는 302를 그대로 따라갔다).
   */
  private static HttpURLConnection openFollowingRedirects(String url, long deadlineNanos)
      throws IOException {
    String target = url;
    for (int hop = 0; hop < MAX_REDIRECT_HOPS; hop++) {
      if (!isAllowedDownloadUrl(target)) throw new IOException("disallowed download url");
      // v0.1.31: the whole-download budget caps every hop's connect/read wait as well.
      if (UpdateCheck.expired(deadlineNanos, System.nanoTime())) {
        throw new IOException("download timeout");
      }
      final int readWait = UpdateCheck.hopTimeout(DOWNLOAD_TIMEOUT_MS, deadlineNanos, System.nanoTime());
      if (readWait <= 0) throw new IOException("download timeout");
      URL u = new URL(target);
      HttpURLConnection conn = (HttpURLConnection) u.openConnection();
      // v0.1.30 audit: disconnect in every non-return path (including an exception thrown while
      // reading the status/headers) — the retry loop would otherwise leak one socket per try.
      boolean handedOff = false;
      try {
        conn.setConnectTimeout(Math.min(TIMEOUT_MS, readWait));
        conn.setReadTimeout(readWait);
        conn.setRequestMethod("GET");
        conn.setRequestProperty("User-Agent", USER_AGENT);
        conn.setRequestProperty("Cache-Control", "no-cache");
        conn.setUseCaches(false);
        conn.setInstanceFollowRedirects(false);
        int code = conn.getResponseCode();
        if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
          String loc = conn.getHeaderField("Location");
          if (loc == null || loc.isEmpty()) throw new IOException("redirect without location");
          String rawLoc = loc.trim();
          if (!hasUrlSafeChars(rawLoc)) throw new IOException("blocked redirect");
          String next;
          try {
            next = new URL(u, rawLoc).toString();
          } catch (Exception e) {
            throw new IOException("bad redirect location");
          }
          if (!isAllowedDownloadUrl(next)) throw new IOException("blocked redirect");
          target = next;
          continue;
        }
        if (code != HttpURLConnection.HTTP_OK) throw new IOException("HTTP " + code);
        handedOff = true;
        return conn;
      } finally {
        if (!handedOff) conn.disconnect();
      }
    }
    throw new IOException("too many redirects");
  }

  private static void notifyProgress(ProgressListener listener, long done, long total) {
    if (listener == null) return;
    try {
      listener.onProgress(done, total);
    } catch (RuntimeException ignored) {
    }
  }

  private static void notifyVerifying(ProgressListener listener) {
    if (listener == null) return;
    try {
      listener.onVerifying();
    } catch (RuntimeException ignored) {
    }
  }

  /** v0.1.31: tells the listener a retry is starting ("다시 시도 1/2"). Listener exceptions are ignored. */
  private static void notifyRetry(ProgressListener listener, int retryNumber, int maxRetries) {
    if (listener == null) return;
    try {
      listener.onRetry(retryNumber, maxRetries);
    } catch (RuntimeException ignored) {
    }
  }

  /** 새 APK가 자리를 잡은 뒤에만 예전 NextStop-*.apk/.idsig/.part 찌꺼기를 치운다(storeVerifiedApk · downloadVerified 공통).
   * v0.1.32: NextStop- 접두가 아닌 무관한 *.part 파일과 디렉터리·특수 파일은 건드리지 않는다(링크는 링크 자체만 unlink). */
  private static void cleanupAfterVerified(File dir, String fileName) {
    File[] old = dir.listFiles();
    if (old == null) return;
    for (File f : old) {
      String n = f.getName();
      if (n.equals(fileName) || n.equals(fileName + ".idsig")) continue;
      boolean link = isSymlink(f);
      if (!link && !isRegularNoFollow(f)) continue;
      boolean own = n.startsWith(APK_PREFIX);
      boolean oldApk = own && n.endsWith(APK_SUFFIX);
      boolean stalePart = own && n.endsWith(APK_SUFFIX + ".part");
      boolean staleIdsig = own && n.endsWith(APK_SUFFIX + ".idsig");
      if (oldApk || stalePart || staleIdsig) {
        //noinspection ResultOfMethodCallIgnored
        f.delete();
      }
    }
  }

  /**
   * Downloads a URL into memory (redirects followed, timeout, size cap). Never throws.
   * v0.1.23 감사: 모든 홉을 {@link #isAllowedDownloadUrl}로 검증한다(.sha256 자산이 다른 호스트로
   * 리다이렉트돼도 따라가지 않는다).
   */
  public static byte[] downloadBytes(String url) {
    HttpURLConnection conn = null;
    try {
      String target = url;
      for (int hop = 0; hop < MAX_REDIRECT_HOPS; hop++) {
        if (!isAllowedDownloadUrl(target)) return null;
        URL u = new URL(target);
        conn = (HttpURLConnection) u.openConnection();
        conn.setConnectTimeout(TIMEOUT_MS);
        conn.setReadTimeout(DOWNLOAD_TIMEOUT_MS);
        conn.setRequestMethod("GET");
        conn.setRequestProperty("User-Agent", USER_AGENT);
        conn.setRequestProperty("Cache-Control", "no-cache");
        conn.setUseCaches(false);
        conn.setInstanceFollowRedirects(false);
        int code = conn.getResponseCode();
        if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
          String loc = conn.getHeaderField("Location");
          conn.disconnect();
          conn = null;
          if (loc == null || loc.isEmpty()) return null;
          String rawLoc = loc.trim();
          if (!hasUrlSafeChars(rawLoc)) return null;
          String next;
          try {
            next = new URL(u, rawLoc).toString();
          } catch (Exception e) {
            return null;
          }
          if (!isAllowedDownloadUrl(next)) return null;
          target = next;
          continue;
        }
        if (code != HttpURLConnection.HTTP_OK) return null;
        InputStream in = conn.getInputStream();
        try {
          ByteArrayOutputStream out = new ByteArrayOutputStream();
          byte[] buf = new byte[16 * 1024];
          int n;
          int zeros = 0;
          while ((n = in.read(buf)) >= 0) {
            if (n == 0) {
              if (++zeros > ZERO_READ_LIMIT) return null;
              continue;
            }
            zeros = 0;
            out.write(buf, 0, n);
            if (out.size() > MAX_APK_BYTES) return null;
          }
          return out.toByteArray();
        } finally {
          in.close();
        }
      }
      return null;
    } catch (Exception e) {
      return null;
    } finally {
      if (conn != null) conn.disconnect();
    }
  }

  private static String readText(InputStream in, long deadlineNanos) throws IOException {
    try {
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      byte[] buf = new byte[8 * 1024];
      int n;
      int zeros = 0;
      while ((n = in.read(buf)) >= 0) {
        if (deadlineNanos != UpdateCheck.NO_DEADLINE && System.nanoTime() >= deadlineNanos) {
          throw new IOException("timeout");
        }
        if (n == 0) {
          if (++zeros > ZERO_READ_LIMIT) throw new IOException("stream stalled");
          continue;
        }
        zeros = 0;
        out.write(buf, 0, n);
        if (out.size() > 2 * 1024 * 1024) break;
      }
      return new String(out.toByteArray(), "UTF-8");
    } finally {
      in.close();
    }
  }
}
