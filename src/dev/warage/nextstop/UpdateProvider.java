// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.nextstop;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import android.system.ErrnoException;
import android.system.Os;
import android.system.OsConstants;
import java.io.File;
import java.io.FileDescriptor;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.regex.Pattern;

/**
 * App-private ContentProvider for the in-app updater (v1.0.0).
 *
 * <p>Not exported and grants nothing globally: it can only serve a single validated file
 * directly inside the app's own {@code cache/updates/} directory whose name matches
 * {@code NextStop-<version>.apk}. The install screen gets a temporary read grant through the
 * {@code ACTION_VIEW} intent ({@code FLAG_GRANT_READ_URI_PERMISSION}). No external storage,
 * no user files, no directory traversal.
 */
public final class UpdateProvider extends ContentProvider {

  /** v0.1.18: AppUpdater.SAFE_APK_NAME과 같은 규칙(SemVer 빌드 메타데이터 '+' 포함). */
  private static final Pattern SAFE_APK = Pattern.compile("NextStop-[0-9A-Za-z._+-]+\\.apk");

  /** Directory that holds downloaded update APKs (app cache only). */
  static File updatesDir(Context c) {
    return new File(c.getCacheDir(), "updates");
  }

  /** content://dev.warage.nextstop.updates/<file name> for a validated APK in cache/updates. */
  static Uri uriFor(String fileName) {
    return new Uri.Builder()
        .scheme("content")
        .authority(AppUpdater.PROVIDER_AUTHORITY)
        .appendPath(fileName)
        .build();
  }

  /** True for a plain "NextStop-….apk" file name (no slashes, no ".."). */
  static boolean isSafeName(String name) {
    return name != null && SAFE_APK.matcher(name).matches();
  }

  /**
   * Resolves the requested Uri to a real file inside {@code cache/updates/}, or null. The
   * canonical path check guarantees nothing outside that single directory can ever be served.
   */
  static File resolveApk(Context c, Uri uri) {
    if (c == null || uri == null) return null;
    String path = uri.getPath();
    if (path == null) return null;
    while (path.startsWith("/")) path = path.substring(1);
    if (path.isEmpty() || path.indexOf('/') >= 0) return null;
    if (!isSafeName(path)) return null;
    try {
      // v0.1.3: 심볼릭 링크 거부 — cache/updates 자체나 요청한 APK 항목이 링크면 서빙하지 않는다.
      // 링크를 따라간 정규 경로가 같은 디렉터리 안이어도 링크는 다른 파일을 가리킬 수 있으므로
      // 링크를 따라가지 않은(NOFOLLOW) 실제 일반 파일만 허용한다(디렉터리·FIFO 등도 거절).
      File rawDir = updatesDir(c);
      if (AppUpdater.isSymlink(rawDir)) return null;
      File raw = new File(rawDir, path);
      if (AppUpdater.isSymlink(raw) || !AppUpdater.isRegularNoFollow(raw)) return null;
      File dir = rawDir.getCanonicalFile();
      File f = raw.getCanonicalFile();
      if (!dir.equals(f.getParentFile())) return null;
      if (!f.isFile() || AppUpdater.isSymlink(f) || !AppUpdater.isRegularNoFollow(f)) return null;
      return f;
    } catch (Exception e) {
      return null;
    }
  }

  @Override
  public boolean onCreate() {
    return true;
  }

  @Override
  public Cursor query(
      Uri uri,
      String[] projection,
      String selection,
      String[] selectionArgs,
      String sortOrder) {
    Context c = getContext();
    File f = resolveApk(c, uri);
    if (f == null) return null;
    // v1.1.5: sanitize the caller's projection (drop null/blank column names, default to
    // _display_name + _size). Unknown columns such as _data stay in the cursor with a null value,
    // so a caller that asks for more columns than this provider serves still gets a valid rows
    // cursor instead of a MatrixCursor crash.
    String[] cols = AppUpdater.sanitizeProjection(projection);
    MatrixCursor cursor = new MatrixCursor(cols, 1);
    Object[] row = new Object[cols.length];
    for (int i = 0; i < cols.length; i++) {
      String col = cols[i];
      if (OpenableColumns.DISPLAY_NAME.equals(col)) row[i] = f.getName();
      else if (OpenableColumns.SIZE.equals(col)) row[i] = f.length();
      else row[i] = null;
    }
    cursor.addRow(row);
    return cursor;
  }

  @Override
  public String getType(Uri uri) {
    return resolveApk(getContext(), uri) == null ? null : AppUpdater.APK_MIME;
  }

  @Override
  public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
    File f = resolveApk(getContext(), uri);
    if (f == null) throw new FileNotFoundException("not an update APK");
    if (mode != null && mode.contains("w")) throw new SecurityException("read-only");
    // v0.1.6: resolveApk의 NOFOLLOW 확인과 실제 열기 사이에 항목이 심볼릭 링크로 바뀌는 TOCTOU를 막는다.
    // 경로를 다시 여는 ParcelFileDescriptor.open(f, …)은 링크를 따라가므로, O_NOFOLLOW로 한 번에 열고
    // 연 fd가 실제 일반 파일(레귤러)인지 fstat으로 확인한 뒤에만 dup해 넘긴다.
    FileDescriptor fd;
    try {
      fd = Os.open(f.getPath(), OsConstants.O_RDONLY | OsConstants.O_NOFOLLOW | OsConstants.O_CLOEXEC, 0);
    } catch (ErrnoException | RuntimeException e) {
      throw new FileNotFoundException("not an update APK");
    }
    int modeBits;
    try {
      modeBits = Os.fstat(fd).st_mode;
    } catch (ErrnoException | RuntimeException e) {
      closeQuietly(fd);
      throw new FileNotFoundException("not an update APK");
    }
    if (!OsConstants.S_ISREG(modeBits)) {
      closeQuietly(fd);
      throw new FileNotFoundException("not a regular update APK");
    }
    try {
      return ParcelFileDescriptor.dup(fd);
    } catch (IOException | RuntimeException e) {
      throw new FileNotFoundException("not an update APK");
    } finally {
      closeQuietly(fd);
    }
  }

  private static void closeQuietly(FileDescriptor fd) {
    try {
      Os.close(fd);
    } catch (ErrnoException | RuntimeException ignored) {
    }
  }

  @Override
  public Uri insert(Uri uri, ContentValues values) {
    throw new UnsupportedOperationException("read-only provider");
  }

  @Override
  public int delete(Uri uri, String selection, String[] selectionArgs) {
    throw new UnsupportedOperationException("read-only provider");
  }

  @Override
  public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
    throw new UnsupportedOperationException("read-only provider");
  }
}
