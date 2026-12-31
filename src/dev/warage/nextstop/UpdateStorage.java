// SPDX-License-Identifier: GPL-3.0-only
// NextStop v0.1.42 — cache/updates 저장 공간 정리 안내(받아 둔 업데이트 파일 + 오래된 .idsig/.part 잔존 용량을
// 십진 KB·MB로 보여 주고 원탭 정리) — NOFOLLOW·디렉터리 안전 — 순수 Java(Android 의존 없음).
package dev.warage.nextstop;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * v0.1.42 (v0.1.41 후보 3 — 저장 공간 정리 안내): 앱 캐시의 {@code cache/updates} 디렉터리에 남은
 * <b>오래된 {@code .idsig}·{@code .part} 잔존</b>을 찾아 용량(십진 KB·MB)을 알려 주고 한 번에 정리한다.
 *
 * <ul>
 *   <li>{@link #scan(File, String, long)} — 잔존 목록을 이름 순으로 돌려준다. 대상은
 *       {@code NextStop-*.apk.idsig}와 {@code NextStop-*.apk.part}뿐이며, 지금 대기 중인 APK의
 *       동반 파일({@code <pending>.idsig} · {@code <pending>.part})과 최근(6시간 미만) {@code .part}는
 *       진행 중인 저장과 경합하지 않도록 건드리지 않는다({@link AppUpdater#cleanupStaleApks}와 같은 규칙).</li>
 *   <li>심볼릭 링크는 대상을 따라가지 않는다(NOFOLLOW) — 링크 자체의 크기는 0바이트로 세고 링크만
 *       정리한다. 실제 디렉터리·특수 파일은 세지도 지우지도 않는다(디렉터리 안전). 디렉터리 자체가
 *       심볼릭 링크이거나 디렉터리가 아니면 아무것도 하지 않는다.</li>
 *   <li>{@link #clean(File, String, long)} — 지금 다시 {@link #scan}한 잔존만 링크이거나 일반
 *       파일(NOFOLLOW)일 때 링크/파일 자체만 지운다. 지운 건수·확보한 바이트·실패 건수를 돌려준다.</li>
 *   <li>{@link #spaceLine(boolean, long, int, long)} — 카드에 보여 줄 한 줄,
 *       {@code 저장 공간 정리 · 받아 둔 업데이트 파일 695.45 KB · 오래된 .idsig/.part 2건 3.15 KB}.
 *       십진 단위({@link AppUpdater#formatBytes(long)})만 쓴다.</li>
 * </ul>
 */
public final class UpdateStorage {
  private UpdateStorage() {}

  /**
   * 한 번의 스캔에서 볼 최대 <b>후보</b> 항목 수 — 비정상적으로 큰 디렉터리에서 렌더가 멈추지 않게.
   * v1.0.0: 상한을 넘으면 가장 오래된 것부터 이 수만큼만 검사한다({@link #scanResult}).
   */
  public static final int MAX_SCAN_FILES = 512;

  /** 잔존 파일 한 건. {@code symlink}는 링크 자체(크기 0), {@code part}는 {@code .part} 여부. */
  public static final class Leftover {
    public final String name;
    public final long sizeBytes;
    public final boolean symlink;
    public final boolean part;

    Leftover(String name, long sizeBytes, boolean symlink, boolean part) {
      this.name = name;
      this.sizeBytes = sizeBytes;
      this.symlink = symlink;
      this.part = part;
    }
  }

  /**
   * v1.0.0 최종 감사: 한 번의 스캔 결과 — 잔존 목록과 {@link #MAX_SCAN_FILES} 상한에 잘렸는지.
   * 상한이 잘렸을 때 카드·진단 보고서는 512건을 전체 잔존처럼 적지 않고 마지막에
   * {@code · 512건까지만 검사(오래된 것 우선)}를 붙인다.
   */
  public static final class ScanResult {
    public final List<Leftover> leftovers;
    public final boolean truncated;

    ScanResult(List<Leftover> leftovers, boolean truncated) {
      this.leftovers = leftovers == null ? Collections.<Leftover>emptyList() : leftovers;
      this.truncated = truncated;
    }
  }

  /** 디렉터리가 없거나 링크·비디렉터리일 때 돌려주는 빈 결과(잘림 없음). */
  private static final ScanResult EMPTY_SCAN = new ScanResult(Collections.<Leftover>emptyList(), false);

  /** 원탭 정리 결과 — 지운 건수 · 확보한 바이트 · 지우지 못한 건수. */
  public static final class CleanResult {
    public final int removedCount;
    public final long freedBytes;
    public final int failedCount;

    public CleanResult(int removedCount, long freedBytes, int failedCount) {
      this.removedCount = Math.max(0, removedCount);
      this.freedBytes = Math.max(0L, freedBytes);
      this.failedCount = Math.max(0, failedCount);
    }
  }

  /**
   * 잔존 {@code .idsig}·{@code .part} 목록(이름 순). 디렉터리가 링크이거나 디렉터리가 아니면 빈 목록.
   * {@code pendingFileName}이 안전한 APK 이름일 때만 그 동반 파일을 지킨다.
   */
  public static List<Leftover> scan(File dir, String pendingFileName, long nowMs) {
    return scanResult(dir, pendingFileName, nowMs).leftovers;
  }

  /**
   * v1.0.0 최종 감사: 상한을 정직하게 알려 주는 스캔 — {@link #scan}과 같은 잔존 목록에
   * {@code truncated}를 함께 돌려준다. 후보({@code NextStop-*.apk.idsig|.part} 이름)를 먼저
   * 이름만으로 모으고(파일시스템 조회 없음), 후보가 {@link #MAX_SCAN_FILES}를 넘으면 NOFOLLOW 수정
   * 시각이 가장 오래된 것부터 512건만 검사한다(오래된 것 우선 정리 — 예전에는 디렉터리 열거 순서대로
   * 모든 항목을 세다 512개에서 멈춰, 잔존을 놓치고도 그 사실을 알리지 않았다). 읽을 수 없는
   * 항목의 시각은 맨 뒤로 보내 가장 오래된 것으로 뽑히지 않게 한다.
   */
  public static ScanResult scanResult(File dir, String pendingFileName, long nowMs) {
    if (dir == null || AppUpdater.isSymlink(dir) || !dir.isDirectory()) {
      return EMPTY_SCAN;
    }
    File[] files = dir.listFiles();
    if (files == null) return EMPTY_SCAN;
    List<File> candidates = new ArrayList<>();
    for (File f : files) {
      if (f == null) continue;
      String n = f.getName();
      if (!n.startsWith(AppUpdater.APK_PREFIX)) continue;
      boolean idsig = n.endsWith(AppUpdater.APK_SUFFIX + ".idsig");
      boolean part = n.endsWith(AppUpdater.APK_SUFFIX + ".part");
      if (!idsig && !part) continue;
      candidates.add(f);
    }
    final boolean truncated = candidates.size() > MAX_SCAN_FILES;
    if (truncated) {
      Collections.sort(candidates, new Comparator<File>() {
        @Override
        public int compare(File a, File b) {
          long ma = entryMtimeNoFollow(a);
          long mb = entryMtimeNoFollow(b);
          if (ma != mb) return ma < mb ? -1 : 1;
          return a.getName().compareTo(b.getName());
        }
      });
      candidates = new ArrayList<>(candidates.subList(0, MAX_SCAN_FILES));
    }
    List<Leftover> out = new ArrayList<>();
    String keep = pendingFileName == null ? "" : pendingFileName;
    if (!keep.isEmpty() && !AppUpdater.isSafeApkName(keep)) keep = "";
    for (File f : candidates) {
      if (f == null) continue;
      boolean link = AppUpdater.isSymlink(f);
      // 디렉터리·특수 파일(FIFO 등)은 세지도 지우지도 않는다. 링크는 링크 자체만 본다(NOFOLLOW).
      if (!link && !AppUpdater.isRegularNoFollow(f)) continue;
      String n = f.getName();
      boolean idsig = n.endsWith(AppUpdater.APK_SUFFIX + ".idsig");
      boolean part = n.endsWith(AppUpdater.APK_SUFFIX + ".part");
      if (!idsig && !part) continue;
      // 대기 중인 APK의 동반 파일은 지금 설치에 쓰일 수 있으므로 남긴다(cleanupStaleApks와 같은 규칙).
      if (!keep.isEmpty() && (n.equals(keep + ".idsig") || n.equals(keep + ".part"))) continue;
      if (part && !link) {
        // 진행 중인 저장과 경합하지 않도록 오래된(6시간 이상) .part만 잔존으로 본다.
        long modified = f.lastModified();
        if (modified <= 0L || nowMs - modified < AppUpdater.STALE_PART_AGE_MS) continue;
      }
      long size = link ? 0L : AppUpdater.regularFileSizeNoFollow(f);
      out.add(new Leftover(n, Math.max(0L, size), link, part));
    }
    Collections.sort(out, new Comparator<Leftover>() {
      @Override
      public int compare(Leftover a, Leftover b) {
        return a.name.compareTo(b.name);
      }
    });
    return new ScanResult(Collections.unmodifiableList(out), truncated);
  }

  /**
   * v1.0.0: 링크를 따라가지 않은 수정 시각(ms). 읽지 못하면 {@link Long#MAX_VALUE}(맨 뒤 — 가장 오래된
   * 것으로 뽑히지 않게).
   */
  public static long entryMtimeNoFollow(File f) {
    if (f == null) return Long.MAX_VALUE;
    try {
      BasicFileAttributes a =
          Files.readAttributes(f.toPath(), BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
      return Math.max(0L, a.lastModifiedTime().toMillis());
    } catch (IOException | RuntimeException e) {
      return Long.MAX_VALUE;
    }
  }

  /** 잔존 목록의 합계 바이트(십진 표기용). null이면 0. */
  public static long totalBytes(List<Leftover> leftovers) {
    if (leftovers == null) return 0L;
    long sum = 0L;
    for (Leftover l : leftovers) {
      if (l == null) continue;
      sum += Math.max(0L, l.sizeBytes);
    }
    return sum;
  }

  /**
   * 원탭 정리 — 지금 다시 스캔한 잔존만 지운다. 디렉터리가 링크·비디렉터리면 아무것도 하지 않고
   * 0건을 돌려준다. 링크는 링크만, 일반 파일(NOFOLLOW)은 파일만 지우며, 디렉터리·특수 파일은 건드리지
   * 않는다. 스캔 뒤 디렉터리·특수 파일로 바뀐 항목은 실패로 센다.
   */
  public static CleanResult clean(File dir, String pendingFileName, long nowMs) {
    if (dir == null || AppUpdater.isSymlink(dir) || !dir.isDirectory()) {
      return new CleanResult(0, 0L, 0);
    }
    List<Leftover> found = scanResult(dir, pendingFileName, nowMs).leftovers;
    int removed = 0;
    int failed = 0;
    long freed = 0L;
    for (Leftover l : found) {
      if (l == null) continue;
      File f = new File(dir, l.name);
      boolean link = AppUpdater.isSymlink(f);
      if (!link && !AppUpdater.isRegularNoFollow(f)) {
        failed++;
        continue;
      }
      if (AppUpdater.deletePendingFile(f)) {
        removed++;
        freed += Math.max(0L, l.sizeBytes);
      } else {
        failed++;
      }
    }
    return new CleanResult(removed, freed, failed);
  }

  /**
   * 카드에 보여 줄 저장 공간 정리 한 줄 — {@code 저장 공간 정리 · 받아 둔 업데이트 파일 695.45 KB ·
   * 오래된 .idsig/.part 2건 3.15 KB}. 받아 둔 파일도 잔존도 없으면 ""(그리지 않는다). 받아 둔 파일만
   * 있으면 {@code · 오래된 .idsig/.part 없음}, 잔존만 있으면 받아 둔 파일 조각을 뺀다.
   */
  public static String spaceLine(boolean hasPending, long pendingBytes, int leftoverCount, long leftoverBytes) {
    return spaceLine(hasPending, pendingBytes, leftoverCount, leftoverBytes, false);
  }

  /**
   * v1.0.0 최종 감사: 상한에 잘린 스캔이면 한 줄 끝에 {@link #truncatedNote()}를 붙인다 — 남은 잔존이
   * 512건보다 많은데 512건을 전체처럼 적지 않게.
   */
  public static String spaceLine(
      boolean hasPending, long pendingBytes, int leftoverCount, long leftoverBytes, boolean truncated) {
    if (!hasPending && leftoverCount <= 0) return "";
    StringBuilder sb = new StringBuilder("저장 공간 정리");
    if (hasPending) {
      sb.append(" \u00b7 받아 둔 업데이트 파일 ");
      sb.append(pendingBytes > 0L ? AppUpdater.formatBytes(pendingBytes) : "0 B");
    }
    if (leftoverCount > 0) {
      sb.append(" \u00b7 오래된 .idsig/.part ").append(leftoverCount).append("건 ")
          .append(AppUpdater.formatBytes(Math.max(0L, leftoverBytes)));
    } else if (hasPending) {
      sb.append(" \u00b7 오래된 .idsig/.part 없음");
    }
    return truncated ? withTruncatedNote(sb.toString()) : sb.toString();
  }

  /** v1.0.0: 상한 안내 문구 — {@code 512건까지만 검사(오래된 것 우선)}. */
  public static String truncatedNote() {
    return MAX_SCAN_FILES + "건까지만 검사(오래된 것 우선)";
  }

  /** v1.0.0: 한 줄 끝에 상한 안내를 붙인다(빈 줄은 그대로 빈 줄). */
  public static String withTruncatedNote(String line) {
    if (line == null || line.isEmpty()) return "";
    return line + " \u00b7 " + truncatedNote();
  }

  /** 원탭 정리 버튼의 TalkBack 설명 — {@code 오래된 .idsig·.part 파일 2건 (3.15 KB) 정리}. */
  public static String cleanButtonA11y(int leftoverCount, long leftoverBytes) {
    return cleanButtonA11y(leftoverCount, leftoverBytes, false);
  }

  /** v1.0.0: 상한에 잘린 스캔이면 {@link #truncatedNote()}를 덧붙인 TalkBack 설명. */
  public static String cleanButtonA11y(int leftoverCount, long leftoverBytes, boolean truncated) {
    if (leftoverCount <= 0) return "";
    String label = "오래된 .idsig·.part 파일 " + leftoverCount + "건 ("
        + AppUpdater.formatBytes(Math.max(0L, leftoverBytes)) + ") 정리";
    return truncated ? withTruncatedNote(label) : label;
  }

  /** 원탭 정리 뒤 토스트 — 정직한 0건·전부 정리·일부 실패 문구. */
  public static String cleanToast(int removedCount, long freedBytes, int failedCount) {
    if (removedCount <= 0 && failedCount <= 0) return "정리할 오래된 파일이 없어요.";
    if (removedCount <= 0) return "오래된 파일을 지우지 못했습니다";
    if (failedCount > 0) {
      return "오래된 파일 " + removedCount + "건 정리 \u00b7 " + failedCount + "건은 지우지 못했습니다";
    }
    return "오래된 파일 " + removedCount + "건 \u00b7 " + AppUpdater.formatBytes(Math.max(0L, freedBytes))
        + "를 정리했습니다";
  }
}
