// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.nextstop;

import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import java.io.File;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Android glue for the in-app updater (v1.0.0): SharedPreferences state, the background check
 * and download (delegated to the pure-Java {@link AppUpdater}), writing the verified APK into
 * {@code cache/updates/}, and opening the system install screen through {@link UpdateProvider}.
 *
 * <p>Release checks ({@code CHECK_NET}) and downloads ({@code NET}) each run on their own single
 * background thread (v1.1.7: separate queues, so a check never waits behind a download); every
 * callback is posted back
 * to the main thread.
 */
final class UpdateCenter {
  private UpdateCenter() {}

  static final String PREFS = "update";
  static final String KEY_LAST_CHECK = "last_check_ms";
  static final String KEY_LATEST_VERSION = "latest_version";
  static final String KEY_LATEST_NAME = "latest_name";
  static final String KEY_LATEST_BODY = "latest_body";
  static final String KEY_LATEST_URL = "latest_html_url";
  /** v0.1.22: APK asset size recorded by the last successful check (0 when unknown). */
  static final String KEY_LATEST_APK_SIZE = "latest_apk_size";
  static final String KEY_AVAILABLE = "available";
  static final String KEY_LAST_ERROR = "last_error";
  /** v0.1.26: 최근 확인 결과 이력(최신 10건 — v0.1.39) — UpdateHistory가 만든 JSON 배열 문자열. */
  static final String KEY_CHECK_HISTORY = "check_history";
  /** v0.1.33: 최근 다운로드 결과 이력(최신 3건) — DownloadHistory가 만든 JSON 배열 문자열. */
  static final String KEY_DOWNLOAD_HISTORY = "download_history";
  /**
   * v0.1.33: 받기 이력 필터 칩(전체/성공/실패) — 기록이 0건인 렌더에서는 덮어쓰지 않는다.
   * v0.1.41: 필터는 공유 "ui" 저장소의 {@link DownloadHistory#PREF_FILTER}로 옮겼다. 이 상수는
   * v0.1.40까지의 옛 저장 키로, 시작 시 한 번 이전·정리(download_history_filter)할 때만 쓴다.
   */
  static final String KEY_DOWNLOAD_FILTER = "download_filter";
  /** Whether the last check succeeded: a failed check retries after FAILED_RETRY_MS, not a day. */
  static final String KEY_LAST_OK = "last_ok";
  /** [나중에] snoozes the automatic prompt for the same version for SNOOZE_MS (not forever). */
  static final String KEY_SNOOZE_VERSION = "snooze_version";
  static final String KEY_SNOOZE_UNTIL = "snooze_until_ms";
  static final String KEY_PENDING_APK = "pending_apk";
  static final String KEY_PENDING_SHA = "pending_sha";
  /** True while the user is in the "Install unknown apps" settings screen for the pending APK. */
  static final String KEY_WAIT_INSTALL = "waiting_install_permission";
  /** v0.1.24: whether the long release notes on the update card are expanded (kept across renders/restarts). */
  static final String KEY_NOTES_OPEN = "update_notes_open";
  /** v0.1.25: whether the pending APK's full 64-hex SHA-256 is expanded (default: short form). */
  static final String KEY_SHA_OPEN = "update_sha_open";
  /** v0.1.26: 릴리스 노트 펼침 상태가 어느 새 버전에 속하는지 — 버전이 바뀌면 펼침 상태를 지운다. */
  static final String KEY_NOTES_VERSION = "update_notes_version";
  /** v0.1.26: SHA-256 펼침 상태가 어느 대기 APK에 속하는지 — 파일이 바뀌거나 없으면 펼침 상태를 지운다. */
  static final String KEY_SHA_APK = "update_sha_apk";

  /** Result of comparing the installed app's signer with a downloaded APK (v1.1.1). */
  static final int SIGNER_UNKNOWN = 0;
  static final int SIGNER_MATCH = 1;
  static final int SIGNER_MISMATCH = 2;

  private static final ExecutorService NET = Executors.newSingleThreadExecutor();
  /**
   * v1.1.7: release checks get their own single thread. Checks and downloads used to share
   * {@link #NET}, so a release check submitted while a download was queued/running waited behind
   * the whole APK transfer (and vice versa).
   */
  private static final ExecutorService CHECK_NET = Executors.newSingleThreadExecutor();
  private static final Handler MAIN = new Handler(Looper.getMainLooper());

  /**
   * v1.1.5/v1.1.7: one download at a time can be in flight. A screen recreated while it runs (system
   * recreation, "don't keep activities" in the background, low-memory recreate) takes the
   * completion callback over with {@link #adoptDownload}, so the finished pending APK shows on
   * the recreated screen right away instead of waiting for its next manual refresh. The slot
   * stays adoptable until the result is delivered on the main thread (SingleFlight DELIVERING),
   * so an adoption in the window between the end of the background work and that delivery is no
   * longer lost to the destroyed activity's callback.
   */
  private static final SingleFlight<DownloadCallback> DOWNLOAD = new SingleFlight<>();
  /**
   * v1.1.6/v1.1.7: one release check at a time, with the same callback handover as the download. A
   * screen recreated while a manual check ran used to lose the busy state, the guard and the
   * result (dialog / error) because the result was posted to the destroyed activity's callback.
   */
  private static final Object CHECK_LOCK = new Object();

  private static final SingleFlight<CheckCallback> CHECK = new SingleFlight<>();
  /** True when the in-flight check came from a screen that showed the busy state (manual). */
  private static boolean checkAdoptable;
  /**
   * v0.1.29 (SmoothOS v0.4.8 방식): 확인이 도는 동안 도착한 비-adoptable 호출자의 콜백 큐.
   * 최대 {@link UpdateCheck#MAX_QUEUED_CALLBACKS}(4)개 — 가득 차면 오래된 것부터 버린다.
   * CHECK_LOCK이 지킨다.
   */
  private static Runnable[] checkQueue;
  /** v0.1.29: 방금 끝난 확인의 결과 — 같은 메인 스레드 실행 안에서 큐에 쌓인 콜백들이 읽는다. */
  private static CheckOutcome lastOutcome;

  /** v0.1.29: 확인 결과 한 묶음 — 기본 콜백과 큐에 쌓인 콜백에 같은 결과를 보낸다. */
  private static final class CheckOutcome {
    final boolean ok;
    final AppUpdater.ReleaseInfo release;
    final boolean newer;
    final String error;

    CheckOutcome(boolean ok, AppUpdater.ReleaseInfo release, boolean newer, String error) {
      this.ok = ok;
      this.release = release;
      this.newer = newer;
      this.error = error;
    }

    void send(CheckCallback cb) {
      if (cb != null) cb.onChecked(ok, release, newer, error);
    }
  }

  interface CheckCallback {
    /** Called on the main thread. {@code release} is null when the check failed. */
    void onChecked(boolean ok, AppUpdater.ReleaseInfo release, boolean newer, String error);
  }

  interface DownloadCallback {
    /** Called on the main thread; {@code ok} false means failure with a localized reason key. */
    void onDownloaded(
        boolean ok, String fileName, String sha256, String reasonKey, String detail);
  }

  /** True while a download+verify is running in this process (v1.1.5). */
  static boolean isDownloadInFlight() {
    return DOWNLOAD.isBusy();
  }

  /** v0.1.11: 지금 진행 중인 내려받기의 마지막 진행 상황(화면이 200ms마다 읽어 표시). */
  private static volatile long dlDone;
  private static volatile long dlTotal = -1L;
  private static volatile boolean dlVerifying;
  /**
   * v0.1.31: retry progress of the in-flight download — the retry about to start ("다시 시도 1/2")
   * and how many retries exist (tries - 1). 0 / 0 when not retrying.
   * v0.1.33: {@link #dlAttempts} records how many tries the current download has made so far
   * (1 + completed retries) for the download history record.
   */
  private static volatile int dlRetry;
  private static volatile int dlRetryMax;
  private static volatile int dlAttempts;
  /**
   * v0.1.37 (PayCal v0.6.2 · PadCTS v1.3.18 파리티): 전송·재시도가 시작된 단조 시계 시각(nanoTime) —
   * 평균 속도로 남은 시간을 계산하는 데 쓴다. 0이면 아직 시작 전.
   */
  private static volatile long dlStartedNanos;
  /** v0.1.31: the worker thread of the in-flight download, so [다운로드 취소] can interrupt it. */
  private static volatile Thread downloadWorker;
  /**
   * v0.1.31 audit: a cancel that arrives before the worker thread has even started (or between
   * tries) is remembered here and applied as a self-interrupt when the worker wakes up.
   */
  private static volatile boolean downloadCancelRequested;
  /**
   * v0.1.33 audit: [다운로드 취소]가 눌린 뒤에야 검증이 끝난 성공 결과가 도착한 경우 — 결과는
   * 성공(받아 둔 APK 유지)이지만 화면은 설치 화면을 자동으로 열지 않고 "이미 끝나 취소하지
   * 못했습니다" 안내를 보여 준다(한 번 읽고 지운다).
   */
  private static volatile boolean downloadCancelTooLate;
  /**
   * v0.1.33 audit: writers change the progress fields together and the UI reads them as one
   * tuple — without this lock a 200ms tick could see the new done with the old total (or a cleared
   * retry number with the new one) and paint a torn 100% / 0% bar.
   */
  private static final Object DL_LOCK = new Object();
  /**
   * v0.1.37 (PayCal v0.6.3 · PadCTS v1.3.19 파리티): 받아 둔 APK의 SHA-256 일치 여부 캐시 —
   * 경로·크기·수정 시각·기대 해시가 그대로면 카드 그리기마다 다시 해시하지 않는다.
   * 다운로드 성공·PENDING_CLEAR·[파일 지우기]·불일치 뒤에 비운다.
   */
  private static final AppUpdater.ShaMatchCache pendingShaCache = new AppUpdater.ShaMatchCache();
  /**
   * v0.1.38 (PadGuard v0.3.11 · PadCTS v1.3.20 · PadFont v1.3.17 패리티): 대기 APK 서명 키 지문·
   * 일치 상태 캐시 — 경로·NOFOLLOW 크기·수정 시각이 그대로면 아카이브를 다시 읽지 않는다.
   * 새 다운로드 성공·PENDING_CLEAR·[파일 지우기]·SHA 불일치 삭제 뒤에 비운다.
   */
  private static final AppUpdater.SignerCache pendingSignerCache = new AppUpdater.SignerCache();
  /**
   * v0.1.39(PadCTS v1.3.21 · PadFont v1.3.18 파리티): 대기 APK 매니페스트 메타 캐시 — 경로·NOFOLLOW
   * 크기·수정 시각이 그대로면 아카이브를 다시 읽지 않는다. {@link #pendingSignerCache}와 함께 한 번
   * 읽은 아카이브 결과({@link #readPendingArchive})를 나눠 쓴다. 새 다운로드 성공·PENDING_CLEAR·
   * [파일 지우기]·SHA 불일치 삭제 뒤에 비운다.
   */
  private static final AppUpdater.PendingMetaCache pendingMetaCache =
      new AppUpdater.PendingMetaCache();
  /**
   * v0.1.40(PadCTS v1.3.22 · PayCal v0.6.7 · PadGuard v0.3.13 파리티): 대기 APK 설치 호환성 필드
   * (패키지명·서명 이력 지문·버전 코드) 캐시 — 경로·NOFOLLOW 크기·수정 시각이 그대로면 아카이브를
   * 다시 읽지 않는다. 서명 캐시·메타 캐시와 한 번의 아카이브 읽기({@link #readPendingArchive})를
   * 나눠 쓰며, 설치 직전 {@code installCompatibility}가 이 캐시를 재사용한다. 새 다운로드 성공·
   * PENDING_CLEAR·[파일 지우기]·SHA 불일치 삭제 뒤에 함께 비운다.
   */
  private static final AppUpdater.InstallArchiveCache pendingInstallCache =
      new AppUpdater.InstallArchiveCache();
  /**
   * v0.1.40(PadCTS v1.3.22 · PayCal v0.6.6 · PadGuard v0.3.12 파리티): 확인 기록 pref의 읽기-고치기-
   * 쓰기(작업 스레드의 append vs 화면의 [기록 비우기] · [되돌리기])를 직렬화한다 — 잠금 없이
   * 겹치면 지운 기록이 되살아나거나 되돌리기가 새 기록과 섞일 수 있다.
   */
  private static final Object CHECK_HISTORY_LOCK = new Object();
  /**
   * v0.1.40 → v0.1.43(SmoothOS v0.6.5 · PadCTS v1.3.26 패리티): 바로 지운 확인·다운로드 기록의 1회용
   * 보관(원문 JSON + 건수)을 {@link UndoStash} 홀더로 옮겼다. 정적 홀더라 회전·재생성 뒤에도 남고,
   * 모든 접근은 기록 잠금({@code CHECK_HISTORY_LOCK} · {@code DOWNLOAD_HISTORY_LOCK}) 안에서 한다.
   */
  private static final UndoStash undoStash = new UndoStash();
  /**
   * v0.1.43(SmoothOS v0.6.5 파리티): 설치 상태 캐시(설치 서명 지문 · versionCode · 대기 APK 캐시)가
   * 어느 설치 패키지 기준으로 채워졌는지 나타내는 스탬프({@code versionCode|lastUpdateTime},
   * {@link InstallCheck#installedStamp}) — 첫 onResume 읽기 전에는 빈 문자열이다.
   */
  private static volatile String installedStateStamp = "";
  /**
   * v0.1.38 (PadGuard v0.3.11 패리티): 최근 4초 구간(ETA_WINDOW_MS) 속도로 남은 시간을 계산하는 표본
   * 창 — DL_LOCK 안에서 워커가 표본을 더하고 화면이 스냅샷을 읽는다.
   */
  private static final UpdateProgress.EtaWindow dlEtaWindow = new UpdateProgress.EtaWindow();

  /**
   * v0.1.33: immutable snapshot of the in-flight download for one UI read (PadGuard v0.3.6 ·
   * PadCTS v1.3.14 패리티). Every field is final — the screen never combines two reads.
   */
  static final class DownloadProgress {
    final boolean active;
    final boolean canceling;
    final boolean verifying;
    final long done;
    final long total;
    final int retry;
    final int retryMax;
    final int attempts;
    /** v0.1.37: 전송·재시도가 시작된 뒤 흘러간 단조 시계 ms(활성일 때만, 아니면 0) — 남은 시간 추정용. */
    final long elapsedMs;
    /**
     * v0.1.38 (PadGuard v0.3.11 패리티): 최근 4초 구간 속도의 남은 시간 문구 — 스냅샷을 만드는 같은
     * DL_LOCK 안에서 계산한 불변 값이다(비었으면 생략, 재시도·취소·검증 중에도 생략).
     */
    final String etaText;

    DownloadProgress(
        boolean active, boolean canceling, boolean verifying, long done, long total,
        int retry, int retryMax, int attempts) {
      this(active, canceling, verifying, done, total, retry, retryMax, attempts, 0L, "");
    }

    DownloadProgress(
        boolean active, boolean canceling, boolean verifying, long done, long total,
        int retry, int retryMax, int attempts, long elapsedMs) {
      this(active, canceling, verifying, done, total, retry, retryMax, attempts, elapsedMs,
          active && retry <= 0 ? UpdateProgress.etaText(done, total, elapsedMs) : "");
    }

    DownloadProgress(
        boolean active, boolean canceling, boolean verifying, long done, long total,
        int retry, int retryMax, int attempts, long elapsedMs, String etaText) {
      this.active = active;
      this.canceling = canceling;
      this.verifying = verifying;
      this.done = done;
      this.total = total;
      this.retry = retry;
      this.retryMax = retryMax;
      this.attempts = attempts;
      this.elapsedMs = elapsedMs;
      this.etaText = etaText == null ? "" : etaText;
    }

    /** 가로 진행 막대 상태 — {@link UpdateProgress#barState}. */
    int barState() {
      return UpdateProgress.barState(active, canceling, done, total);
    }
  }

  /** v0.1.33: 지금 내려받기 진행 상황을 한 번에 읽은 불변 스냅샷. */
  static DownloadProgress downloadProgressSnapshot() {
    synchronized (DL_LOCK) {
      boolean active = DOWNLOAD.isBusy();
      long started = dlStartedNanos;
      long elapsedMs = active && started > 0L ? UpdateProgress.elapsedMs(started, System.nanoTime()) : 0L;
      // v0.1.38: 최근 4초 구간 속도로 남은 시간을 계산한다 — 현재 경과 시간(elapsedMs)을 넘겨
      // 표본이 없는 멈춤 시간도 반영한다(추정이 얼지 않음). 재시도·취소·검증 중에는 생략한다.
      String eta = active && dlRetry <= 0 && !downloadCancelRequested && !dlVerifying
          ? dlEtaWindow.etaText(dlTotal, elapsedMs)
          : "";
      return new DownloadProgress(
          active, downloadCancelRequested, dlVerifying, dlDone, dlTotal,
          dlRetry, dlRetryMax, dlAttempts, elapsedMs, eta);
    }
  }

  static long downloadDone() {
    return downloadProgressSnapshot().done;
  }

  /** 전체 크기(바이트). 모르면 -1 — 화면은 퍼센트를 지어내지 않고 미정 막대로 보여 준다. */
  static long downloadTotal() {
    return downloadProgressSnapshot().total;
  }

  /** 본문을 다 받고 .part의 크기·SHA-256·APK 검증 단계인지. */
  static boolean downloadVerifying() {
    return downloadProgressSnapshot().verifying;
  }

  /** v0.1.31: 지금 재시도 중인 번호(1..2), 재시도가 아니면 0. */
  static int downloadRetry() {
    return downloadProgressSnapshot().retry;
  }

  /** v0.1.31: 재시도 최대 횟수(첫 시도를 뺀 2). */
  static int downloadRetryMax() {
    return downloadProgressSnapshot().retryMax;
  }

  /** v0.1.33: [다운로드 취소]가 눌려 아직 내려받기가 진행 중인지(진행 막대·문구를 숨긴다). */
  static boolean isDownloadCanceling() {
    return DOWNLOAD.isBusy() && downloadCancelRequested;
  }

  /** v0.1.33: 취소를 눌렀지만 이미 검증까지 끝나 취소하지 못한 결과인지 — 한 번 읽고 지운다. */
  static boolean consumeCancelTooLate() {
    boolean v = downloadCancelTooLate;
    downloadCancelTooLate = false;
    return v;
  }

  /**
   * v0.1.31: [다운로드 취소] — 내려받기 작업 스레드를 인터럽트한다. 재시도 대기({\@code Thread.sleep})는
   * 즉시, 본문 읽기는 다음 청크마다 인터럽트를 확인해 거기서 끝난다. 실패한 시도의 {@code .part}는
   * 지워지고 기존 대기 APK는 그대로 남는다. 진행 중인 내려받기가 없으면 false.
   * v0.1.33 audit (PadCTS v1.3.14 패리티): 검증까지 끝나 결과를 화면에 넘기는 중(DELIVERING)이면
   * 더 이상 멈출 수 없으므로 false를 돌려준다 — 예전에는 true를 돌려놓고 성공 결과가 그대로 와
   * 설치 화면을 열어 버렸다.
   * v0.1.34 audit (SmoothOS v0.5.4 패리티): 검사와 플래그 쓰기를 진행 스냅샷·{@link #deliver}와
   * 같은 {@code DL_LOCK} 안에서 한다. 예전에는 워커가 결과 전에 마지막으로 확인한 뒤 플래그를
   * 지우고 완료(complete)를 세우는 사이에 취소가 끼어들면 true를 돌려놓고 묵는 채로 설치 화면이
   * 열렸다 — 이제 그 창은 워커가 플래그를 보고(cancelTooLate: 자동 설치 중단) 아니면 이쪽이
   * 이미 DELIVERING을 보고 false를 돌려준다.
   */
  static boolean cancelDownload() {
    Thread worker;
    synchronized (DL_LOCK) {
      if (!DOWNLOAD.isBusy()) return false;
      if (DOWNLOAD.isDelivering()) return false;
      downloadCancelRequested = true;
      worker = downloadWorker;
    }
    if (worker != null) worker.interrupt();
    return true;
  }

  /**
   * 내려받기 진행 문구: {@code "내려받는 중 42% · 66.27 KB / 139.90 KB"}(십진 KB/MB) 또는 미정이면
   * {@code "내려받는 중 662.68 KB 수신 · 전체 크기 확인 중"}. v0.1.31: 재시도 중이면 앞에
   * {@code "다시 시도 1/2 · "}을 붙인다. v0.1.33: 취소 중이면 {@code "다운로드를 취소하는 중…"}을
   * 먼저 보여 주고, 모든 판단은 한 번에 읽은 불변 스냅샷으로 한다.
   */
  static String downloadProgressText(DownloadProgress p) {
    if (p == null) return "";
    if (p.canceling) return "다운로드를 취소하는 중…";
    if (p.verifying) return "SHA-256 · APK 검증 중…";
    if (UpdateProgress.isDeterminate(p.total)) {
      String body = "내려받는 중 " + UpdateProgress.format(p.done, p.total);
      // v0.1.38 (PadGuard v0.3.11 패리티): 평균 속도 대신 최근 4초 구간 속도로 계산한 남은 시간을 붙인다 —
      // 스냅샷이 DL_LOCK 안에서 계산한 p.etaText(재시도·취소·검증·1초 미만·1시간 초과·멈춤이면 생략).
      if (p.retry <= 0 && p.etaText != null && !p.etaText.isEmpty()) return body + " · " + p.etaText;
      return UpdateProgress.withRetry(p.retry, p.retryMax, body);
    }
    // v0.1.36 (PadCTS v1.3.17 · PadFont v1.3.15 · PayCal v0.6.2 파리티): 크기를 모르는(chunked)
    // 내려받기는 퍼센트를 지어내지 않고 0 B 부터 십진 수신 크기를 보여 준다 — 예전에는 첫 청크 전에
    // "내려받는 중…"만 보였다.
    return UpdateProgress.withRetry(p.retry, p.retryMax, "내려받는 중 " + UpdateProgress.unknown(p.done));
  }

  /** v0.1.33: 지금 스냅샷으로 만든 진행 문구(이전 호출부 호환). */
  static String downloadProgressText() {
    return downloadProgressText(downloadProgressSnapshot());
  }

  /**
   * v0.1.34: 진행 줄 contentDescription을 다시 바꿀지 정하는 키 — 낭독 구간(10% · 1 MB)에 취소·검증·
   * 재시도 단계를 합친다({@link UpdateProgress#announceKey}, {@link UpdateProgress#announceBucket}).
   * 진행 줄은 polite live region이라 이 키가 바뀔 때만 설명을 고쳐, TalkBack이 64 KB 단계마다 읽지 않고
   * 최대 11번 안팎만 읽는다.
   */
  static String downloadAnnounceKey(DownloadProgress p) {
    if (p == null) return "";
    return UpdateProgress.announceKey(p.canceling, p.verifying, p.retry, p.done, p.total);
  }

  /**
   * A recreated screen takes over the completion callback of the in-flight download (v1.1.5).
   * Returns false when no download is running, so the caller leaves its busy state alone.
   */
  static boolean adoptDownload(DownloadCallback cb) {
    return DOWNLOAD.adopt(cb);
  }

  /** True while a manual release check is running in this process (v1.1.6). */
  static boolean isCheckInFlight() {
    synchronized (CHECK_LOCK) {
      return CHECK.isBusy() && checkAdoptable;
    }
  }

  /**
   * A recreated screen takes over the completion callback of the in-flight manual check
   * (v1.1.6). Returns false when no adoptable check is running, so the caller leaves its busy
   * state alone. A quiet automatic check keeps its original callback (it showed no busy state).
   */
  static boolean adoptCheck(CheckCallback cb) {
    synchronized (CHECK_LOCK) {
      if (!CHECK.isBusy() || !checkAdoptable) return false;
      return CHECK.adopt(cb);
    }
  }

  private static SharedPreferences prefs(Context c) {
    return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
  }

  /**
   * v0.1.3: typed reads go through {@link SafePrefs} over an {@code getAll()} snapshot, so a
   * stored value of another type (corrupted prefs XML, restored file) falls back to the default
   * instead of throwing ClassCastException in the updater UI.
   * v0.1.27 (SmoothOS v0.4.6 · PadGuard v0.3.0 · PayCal v0.5.1 cross-patch): the snapshot itself
   * is taken inside try/catch — a broken prefs file that makes getAll() throw must not crash the
   * update card or a background check; the read falls back to an empty snapshot (defaults).
   */
  private static SafePrefs safe(Context c) {
    try {
      return SafePrefs.of(prefs(c).getAll());
    } catch (RuntimeException e) {
      return SafePrefs.of(null);
    }
  }

  // ---------------------------------------------------------------- state

  static long lastCheckedMs(Context c) {
    return safe(c).getLong(KEY_LAST_CHECK, 0L);
  }

  static String latestVersion(Context c) {
    return safe(c).getString(KEY_LATEST_VERSION, "");
  }

  static String latestName(Context c) {
    return safe(c).getString(KEY_LATEST_NAME, "");
  }

  static String latestBody(Context c) {
    return safe(c).getString(KEY_LATEST_BODY, "");
  }

  /** v0.1.22: APK asset size recorded by the last successful check, or 0 when unknown. */
  static long latestApkSize(Context c) {
    long v = safe(c).getLong(KEY_LATEST_APK_SIZE, 0L);
    // v0.1.25 (SmoothOS v0.4.4 cross-patch): a tampered or absurd stored size (0 · 음수 · 64MB 초과) is
    // treated as unknown rather than printed on the card.
    return AppUpdater.isAllowedAssetSize(v) ? v : 0L;
  }

  /**
   * v0.1.39(PadCTS v1.3.21 · PadFont v1.3.18 파리티): 대기 APK의 서명 지문·일치 상태·매니페스트
   * 메타를 한 번의 {@code PackageManager.getPackageArchiveInfo}로 읽은 결과(서명 캐시와 메타 캐시가
   * 나눠 쓴다).
   */
  private static final class PendingArchive {
    final String fingerprint;
    final int signerState;
    final AppUpdater.PendingMeta meta;
    /** v0.1.40: 같은 단일 읽기에서 얻는 설치 호환성 필드(패키지명 · 서명 이력 · 버전 코드). */
    final AppUpdater.InstallArchive install;

    PendingArchive(
        String fingerprint, int signerState, AppUpdater.PendingMeta meta, AppUpdater.InstallArchive install) {
      this.fingerprint = fingerprint == null ? "" : fingerprint;
      this.signerState = signerState;
      this.meta = meta;
      this.install = install;
    }
  }

  /**
   * v0.1.39(PadCTS v1.3.21 · PadFont v1.3.18 파리티): 아카이브를 {@code GET_SIGNING_CERTIFICATES}로
   * <b>한 번</b> 읽어 짧은 서명 지문 · 서명 일치 상태 · 매니페스트 메타({@link AppUpdater.PendingMeta})를
   * 함께 만든다 — 카드 한 번 그리기에 서명용·메타용으로 아카이브를 두 번 읽던 것을 하나로 줄였다.
   */
  private static PendingArchive readPendingArchive(Context c, File f) {
    PackageInfo info = archiveSignerInfo(c, f);
    String[] installed = installedSignerDigests(c);
    String[] apk = signerDigests(info);
    int state = SIGNER_UNKNOWN;
    if (installed != null && apk != null) {
      // v1.1.3: with signing-key rotation the APK's history (getSigningCertificateHistory) also
      // lists the previous key that signed the installed app, so the installed set can be a strict
      // subset of the archive's. Parity with PadFont's InstallCheck.signersCoverInstalled.
      boolean compatible =
          AppUpdater.sameSignerSets(installed, apk)
              || AppUpdater.signerSetCoveredBy(installed, apk);
      state = compatible ? SIGNER_MATCH : SIGNER_MISMATCH;
    }
    String fp = currentSignerFingerprint(info);
    int minSdk = 0;
    long code = 0L;
    String versionName = "";
    String packageName = "";
    if (info != null) {
      if (info.applicationInfo != null) minSdk = info.applicationInfo.minSdkVersion;
      if (Build.VERSION.SDK_INT >= 28) code = info.getLongVersionCode();
      else code = info.versionCode;
      versionName = info.versionName == null ? "" : info.versionName.trim();
      packageName = info.packageName == null ? "" : info.packageName;
    }
    long size = AppUpdater.regularFileSizeNoFollow(f);
    // v0.1.40(PadCTS v1.3.22 파리티): 같은 단일 읽기에서 설치 호환성 필드(패키지명 · 정규형 서명 이력
    // 지문 · 버전 코드)도 뽑아 InstallArchiveCache가 재사용한다.
    AppUpdater.InstallArchive install =
        new AppUpdater.InstallArchive(packageName, InstallCheck.normalizeFingerprints(apk), code);
    return new PendingArchive(
        fp, state, new AppUpdater.PendingMeta(minSdk, code, versionName, size), install);
  }

  /**
   * v0.1.22 · v0.1.39: reads the pending APK's manifest metadata (minSdk, version code and name)
   * plus its byte size. The result is remembered in {@link #pendingMetaCache} (path · NOFOLLOW
   * size · modified time keyed) and a cache miss shares ONE archive read with {@link
   * #pendingSignerCache} — PadCTS v1.3.21 · PadFont v1.3.18 parity. Returns null when the name is
   * not a safe file in the updates folder or the file is missing / a symbolic link / not a regular
   * file; fields the platform could not parse stay 0 / "" instead of being guessed. A transient
   * unreadable archive (no parsed field) is not cached so the next render retries.
   */
  static AppUpdater.PendingMeta pendingMeta(Context c, String fileName) {
    if (c == null || !UpdateProvider.isSafeName(fileName)) return null;
    File dir = UpdateProvider.updatesDir(c);
    if (AppUpdater.isSymlink(dir)) {
      pendingMetaCache.clear();
      pendingInstallCache.clear();
      return null;
    }
    File f = new File(dir, fileName);
    // v0.1.36 (SmoothOS v0.5.7 파리티): 링크를 따라가지 않은 실제 일반 파일만 읽는다.
    if (!AppUpdater.isRegularNoFollow(f)) {
      pendingMetaCache.clear();
      pendingInstallCache.clear();
      return null;
    }
    if (pendingMetaCache.matches(f) && pendingMetaCache.meta() != null) {
      return pendingMetaCache.meta();
    }
    PendingArchive archive = readPendingArchive(c, f);
    if (!archive.fingerprint.isEmpty() && pendingSignerCache.get(f) == null) {
      pendingSignerCache.put(f, archive.fingerprint, archive.signerState);
    }
    pendingMetaCache.store(f, archive.meta);
    if (!pendingInstallCache.matches(f)) pendingInstallCache.store(f, archive.install);
    return archive.meta;
  }

  /**
   * v0.1.40(PadCTS v1.3.22 · PayCal v0.6.7 파리티): 대기 APK의 설치 호환성 필드(패키지명·서명 이력
   * 지문·버전 코드). 파일이 그대로면 {@link #pendingInstallCache}를 재사용하고, 미스면 카드가
   * 쓰는 같은 단일 아카이브 읽기({@link #readPendingArchive})로 서명·메타·설치 캐시를 함께 채운다 —
   * 설치 화면을 열기 직전에 PackageManager를 다시 부르지 않는다. 안전하지 않은 이름·링크·무효
   * 파일이면 null.
   */
  static AppUpdater.InstallArchive pendingInstallArchive(Context c, String fileName) {
    if (c == null || !UpdateProvider.isSafeName(fileName)) return null;
    File dir = UpdateProvider.updatesDir(c);
    if (AppUpdater.isSymlink(dir)) {
      pendingSignerCache.clear();
      pendingMetaCache.clear();
      pendingInstallCache.clear();
      return null;
    }
    File f = new File(dir, fileName);
    if (!AppUpdater.isRegularNoFollow(f)) {
      pendingSignerCache.clear();
      pendingMetaCache.clear();
      pendingInstallCache.clear();
      return null;
    }
    if (pendingInstallCache.matches(f) && pendingInstallCache.value() != null) {
      return pendingInstallCache.value();
    }
    PendingArchive archive = readPendingArchive(c, f);
    if (!archive.fingerprint.isEmpty() && pendingSignerCache.get(f) == null) {
      pendingSignerCache.put(f, archive.fingerprint, archive.signerState);
    }
    if (!pendingMetaCache.matches(f) || pendingMetaCache.meta() == null) {
      pendingMetaCache.store(f, archive.meta);
    }
    pendingInstallCache.store(f, archive.install);
    return archive.install;
  }

  static String latestUrl(Context c) {
    String url = safe(c).getString(KEY_LATEST_URL, "");
    // v0.1.21 audit: older builds stored html_url without validation; re-check on read so only an
    // https GitHub release page URL is ever returned.
    return AppUpdater.isAllowedCheckUrl(url) ? url : "";
  }

  /**
   * True when the latest known release is still newer than the installed version. v1.1.2: once
   * the update has been installed the stale flag is cleared here, instead of the card claiming
   * "new version v1.1.2 available (current v1.1.2)" until the next daily check (up to 24h).
   * v0.1.29 audit: the clearing write is guarded — this runs on every card render, so a damaged
   * prefs file that throws on edit() must not crash the UPDATE card.
   */
  static boolean available(Context c) {
    if (!safe(c).getBoolean(KEY_AVAILABLE, false)) return false;
    String latest = latestVersion(c);
    if (latest.isEmpty()) return false;
    if (!AppUpdater.isNewer(currentVersion(c), latest)) {
      try {
        prefs(c).edit().putBoolean(KEY_AVAILABLE, false).apply();
      } catch (RuntimeException ignored) {
      }
      return false;
    }
    return true;
  }

  /** True while the user went to the install-permission settings and the install continues on return. */
  static boolean waitingInstallPermission(Context c) {
    return safe(c).getBoolean(KEY_WAIT_INSTALL, false);
  }

  /** Persisted so returning from Settings still continues the install after the activity was recreated. */
  static void setWaitingInstallPermission(Context c, boolean waiting) {
    try {
      prefs(c).edit().putBoolean(KEY_WAIT_INSTALL, waiting).apply();
    } catch (RuntimeException ignored) {
    }
  }

  static String lastError(Context c) {
    return safe(c).getString(KEY_LAST_ERROR, "");
  }

  static String snoozedVersion(Context c) {
    return safe(c).getString(KEY_SNOOZE_VERSION, "");
  }

  /** [나중에]: holds back the automatic prompt for this version for 24 hours. */
  static void snoozeVersion(Context c, String version) {
    try {
      prefs(c)
          .edit()
          .putString(KEY_SNOOZE_VERSION, version == null ? "" : version)
          .putLong(KEY_SNOOZE_UNTIL, System.currentTimeMillis() + AppUpdater.SNOOZE_MS)
          .apply();
    } catch (RuntimeException ignored) {
    }
  }

  static boolean isSnoozed(Context c, String version) {
    return AppUpdater.snoozeActive(
        version,
        safe(c).getString(KEY_SNOOZE_VERSION, ""),
        safe(c).getLong(KEY_SNOOZE_UNTIL, 0L),
        System.currentTimeMillis());
  }

  static boolean shouldAutoCheck(Context c) {
    return AppUpdater.shouldAutoCheck(
        lastCheckedMs(c),
        safe(c).getBoolean(KEY_LAST_OK, true),
        System.currentTimeMillis());
  }

  /** Whether the last recorded release check succeeded (defaults to true before any check). */
  static boolean lastCheckOk(Context c) {
    return safe(c).getBoolean(KEY_LAST_OK, true);
  }

  /** v1.2: the "update popup on launch" toggle (stored under UpdatePopup.KEY_ENABLED, default ON). */
  static boolean popupEnabled(Context c) {
    // getAll() is type-safe: a stray non-string value can never throw ClassCastException here.
    // v0.1.27 교차 패치: getAll() 자체가 던지는 손상 prefs 예외도 기본값(ON)으로 흡수한다.
    Object value = null;
    try {
      value = prefs(c).getAll().get(UpdatePopup.KEY_ENABLED);
    } catch (RuntimeException ignored) {
    }
    return UpdatePopup.enabled(value == null ? null : String.valueOf(value));
  }

  static void setPopupEnabled(Context c, boolean enabled) {
    try {
      prefs(c).edit().putString(UpdatePopup.KEY_ENABLED, UpdatePopup.store(enabled)).apply();
    } catch (RuntimeException ignored) {
    }
  }

  /** Installed app versionName, e.g. "1.0.0" (never null; "" when unreadable). */
  static String currentVersion(Context c) {
    try {
      PackageManager pm = c.getPackageManager();
      String v =
          Build.VERSION.SDK_INT >= 33
              ? pm.getPackageInfo(c.getPackageName(), PackageManager.PackageInfoFlags.of(0))
                  .versionName
              : pm.getPackageInfo(c.getPackageName(), 0).versionName;
      return v == null ? "" : v.trim();
    } catch (PackageManager.NameNotFoundException | RuntimeException e) {
      return "";
    }
  }

  /** True when a verified APK is waiting in cache/updates to be installed. */
  static String pendingApk(Context c) {
    String name = safe(c).getString(KEY_PENDING_APK, "");
    boolean safe = UpdateProvider.isSafeName(name);
    File dir = UpdateProvider.updatesDir(c);
    boolean dirLink = AppUpdater.isSymlink(dir);
    File file = safe && !dirLink ? new File(dir, name) : null;
    // v0.1.36 감사 (SmoothOS v0.5.7 파리티): 심볼릭 링크를 따라가지 않는다 — 링크는 대기 APK가 아니다.
    boolean exists = file != null && AppUpdater.isRegularNoFollow(file);
    // v0.0.8: 이름만 남고 내용이 깨진(0바이트·잘린) APK는 설치 화면을 열기 전에 걸러 낸다.
    boolean intact = exists && AppUpdater.isIntactApk(file);
    // v1.1.6: a recorded name whose file is gone (cache cleared, file deleted) or that is not a
    // safe name is forgotten together with its SHA key — not only the stale installed version.
    int state = AppUpdater.pendingState(name, safe, exists, intact, currentVersion(c));
    if (state == AppUpdater.PENDING_CLEAR) {
      try {
        prefs(c).edit().remove(KEY_PENDING_APK).remove(KEY_PENDING_SHA).apply();
      } catch (RuntimeException ignored) {
      }
      // v0.1.37: 남아 있던 대기 기록을 지운 뒤에는 SHA 캐시도 비운다.
      pendingShaCache.clear();
      // v0.1.38: 서명 키 캐시도 함께 비운다.
      pendingSignerCache.clear();
      pendingMetaCache.clear();
      pendingInstallCache.clear();
      // v0.0.8: 손상되었거나 이미 설치된 버전의 APK · 지난 다운로드 찌꺼기를 함께 정리한다.
      AppUpdater.cleanupStaleApks(dir, "", currentVersion(c));
      return "";
    }
    if (state == AppUpdater.PENDING_USE) {
      // v0.1.37 감사 (PayCal v0.6.3 · PadCTS v1.3.19 파리티): 받아 둔 APK가 검증 직후에 바뀌었거나
      // 손상됐을 수 있다 — 다운로드 때 기록한 SHA-256과 대조해 다르거나 기록이 64-hex가 아니면
      // 설치 안내에 쓰지 않고 지운다(심볼릭 링크는 링크만 지운다). 같은 파일·같은 기대 해시는
      // ShaMatchCache로 다시 해시하지 않는다.
      String pendingShaRaw = safe(c).getString(KEY_PENDING_SHA, "");
      if (!AppUpdater.isSha256Hex(pendingShaRaw) || !pendingShaCache.matches(file, pendingShaRaw)) {
        AppUpdater.deletePendingFile(file);
        pendingShaCache.clear();
        pendingSignerCache.clear();
        pendingMetaCache.clear();
        pendingInstallCache.clear();
        try {
          prefs(c).edit().remove(KEY_PENDING_APK).remove(KEY_PENDING_SHA).apply();
        } catch (RuntimeException ignored) {
        }
        AppUpdater.cleanupStaleApks(dir, "", currentVersion(c));
        return "";
      }
      // v0.0.8: 남겨 둔 APK는 그대로 두고, 그 밖의 오래된 APK만 치운다.
      AppUpdater.cleanupStaleApks(dir, name, currentVersion(c));
      return name;
    }
    return "";
  }

  static String pendingSha(Context c) {
    if (pendingApk(c).isEmpty()) return "";
    return verifiedPendingSha(c);
  }

  /**
   * v0.1.37: 이미 {@link #pendingApk(Context)}로 검증된 대기 APK의 SHA-256만 읽는다(파일 재해시 없음) —
   * 저장된 값이 64-hex가 아니면 빈 문자열. 카드가 pendingApk와 pendingSha를 이어 읽을 때
   * {@code pendingApk}를 두 번 부르지 않고 이 값을 쓴다.
   */
  static String verifiedPendingSha(Context c) {
    String sha = safe(c).getString(KEY_PENDING_SHA, "");
    // v0.1.25 (PadCTS v1.3.4 / PayCal v0.4.9 cross-patch): only a real 64-hex digest is reported as
    // "SHA-256 검증 통과" — a stale or corrupted value is not shown as a passed check.
    return AppUpdater.isSha256Hex(sha) ? sha.toLowerCase(Locale.ROOT) : "";
  }

  /**
   * v0.1.36 (PayCal v0.6.1 · PadCTS v1.3.17 파리티): 받아 둔 업데이트 파일의 바이트 크기를 링크를
   * 따라가지 않고(NOFOLLOW_LINKS) 읽는다 — 없는 파일 · 심볼릭 링크 · 디렉터리는 0. 캐시 디렉터리
   * 자체가 링크이면 0.
   */
  static long pendingSizeBytes(Context c, String fileName) {
    if (!UpdateProvider.isSafeName(fileName)) return 0L;
    File dir = UpdateProvider.updatesDir(c);
    if (AppUpdater.isSymlink(dir)) return 0L;
    return AppUpdater.regularFileSizeNoFollow(new File(dir, fileName));
  }

  /**
   * v0.1.42(v0.1.41 후보 3 — 저장 공간 정리 안내): cache/updates에 남은 오래된 {@code .idsig}·{@code .part}
   * 잔존 목록(이름 순). 디렉터리가 링크이거나 디렉터리가 아니면 빈 목록이며, 심볼릭 링크는 링크 자체만
   * 보고(NOFOLLOW), 디렉터리·특수 파일은 세지 않는다({@link UpdateStorage#scan}).
   */
  static List<UpdateStorage.Leftover> staleUpdateLeftovers(Context c, String pendingFileName) {
    return staleUpdateScan(c, pendingFileName).leftovers;
  }

  /**
   * v1.0.0 최종 감사: 잔존 스캔을 상한 잘림 여부({@link UpdateStorage.ScanResult#truncated})까지 돌려준다 —
   * 카드·진단 보고서가 512건 상한에 잘린 결과를 전체 잔존처럼 적지 않게 한다.
   */
  static UpdateStorage.ScanResult staleUpdateScan(Context c, String pendingFileName) {
    File dir = UpdateProvider.updatesDir(c);
    return UpdateStorage.scanResult(dir, pendingFileName, System.currentTimeMillis());
  }

  /**
   * v0.1.42(v0.1.41 후보 3 — 원탭 정리): 오래된 {@code .idsig}·{@code .part} 잔존만 지운다. 내려받기가
   * 진행 중이면({@link #DOWNLOAD} 비행 중) 시작·삭제 경합을 막기 위해 거부하며 null을 돌려준다.
   * 디렉터리가 링크이거나 디렉터리가 아니면 아무것도 지우지 않고 0건을 돌려준다(NOFOLLOW·디렉터리 안전).
   */
  static UpdateStorage.CleanResult cleanStaleUpdateFiles(Context c, String pendingFileName) {
    File dir = UpdateProvider.updatesDir(c);
    synchronized (DL_LOCK) {
      if (DOWNLOAD.isBusy()) return null;
      return UpdateStorage.clean(dir, pendingFileName, System.currentTimeMillis());
    }
  }

  /** v0.1.36: [파일 지우기] 결과 — 내려받기 중이라 거부. */
  static final int DELETE_BUSY = 0;
  /** v0.1.36: [파일 지우기] 결과 — 지웠고 대기 prefs도 정리했다. */
  static final int DELETE_OK = 1;
  /** v0.1.36: [파일 지우기] 결과 — 지우지 못했다. */
  static final int DELETE_FAILED = 2;

  /**
   * v0.1.36 (PayCal v0.6.1 · PadCTS v1.3.17 파리티): [파일 지우기] — 받아 둔 업데이트 APK를 지우고
   * 대기 상태(prefs · SHA 접이식)를 정리한다.
   *
   * <ul>
   *   <li>내려받기가 진행 중이면 거부한다({@link #DELETE_BUSY}). {@link #downloadAndVerify}의
   *       시작({@code DOWNLOAD.begin})과 같은 {@code DL_LOCK} 안에서 확인·삭제를 해, 방금 시작한
   *       다운로드의 {@code .part}를 정리가 지우거나 대기 파일을 지우는 경합을 막는다.</li>
   *   <li>심볼릭 링크는 링크만 지우고 대상을 따라가지 않는다({@link AppUpdater#deletePendingFile}).
   *       실제 디렉터리·특수 파일은 그대로 둔다.</li>
   *   <li>지운 뒤 남은 오래된 {@code NextStop-*.apk} 찌꺼기를 정리하고 ({@code update_sha_open} ·
   *       {@code update_sha_apk} · {@code pending_apk} · {@code pending_sha})를 지운다.</li>
   * </ul>
   */
  static int deletePendingApk(Context c) {
    File dir = UpdateProvider.updatesDir(c);
    String name = safe(c).getString(KEY_PENDING_APK, "");
    boolean removed;
    synchronized (DL_LOCK) {
      if (DOWNLOAD.isBusy()) return DELETE_BUSY;
      if (name == null || name.isEmpty()) {
        removed = true;
      } else if (!UpdateProvider.isSafeName(name)) {
        removed = false;
      } else if (AppUpdater.isSymlink(dir)) {
        // v0.1.36 감사: 캐시 디렉터리 자체가 링크면 그 안의 파일을 지우지 않는다.
        removed = false;
      } else {
        removed = AppUpdater.deletePendingFile(new File(dir, name));
        if (removed) AppUpdater.cleanupStaleApks(dir, "", currentVersion(c));
      }
    }
    if (!removed) return DELETE_FAILED;
    // v0.1.37: 지운 뒤에는 SHA 캐시도 비운다(다음 파일의 오래된 해시 결과를 재사용하지 않는다).
    pendingShaCache.clear();
    // v0.1.38: 서명 키 캐시도 비운다.
    pendingSignerCache.clear();
    pendingMetaCache.clear();
    pendingInstallCache.clear();
    try {
      prefs(c)
          .edit()
          .remove(KEY_PENDING_APK)
          .remove(KEY_PENDING_SHA)
          .remove(KEY_SHA_OPEN)
          .remove(KEY_SHA_APK)
          .apply();
    } catch (RuntimeException ignored) {
    }
    return DELETE_OK;
  }

  /** v0.1.25: whether the pending APK's full SHA-256 caption is expanded (default collapsed). */
  static boolean shaOpen(Context c) {
    return safe(c).getBoolean(KEY_SHA_OPEN, false);
  }

  /** v0.1.25: remembers the SHA-256 전문 보기/접기 state so a re-render or app restart keeps it. */
  static void setShaOpen(Context c, boolean open) {
    try {
      prefs(c).edit().putBoolean(KEY_SHA_OPEN, open).apply();
    } catch (RuntimeException ignored) {
    }
  }

  /** v0.1.26: 최근 업데이트 확인 결과 이력(최신 순, 최대 10건 — v0.1.39). 손상된 값은 빈 목록. */
  static List<UpdateHistory.Record> checkHistory(Context c) {
    return UpdateHistory.parse(safe(c).getString(KEY_CHECK_HISTORY, ""));
  }

  /** v0.1.26: [기록 비우기] — 저장된 확인 기록만 지운다(마지막 확인 결과·대기 APK는 그대로).
   * v0.1.40(PayCal v0.6.7 · PadCTS v1.3.22 파리티): {@link #CHECK_HISTORY_LOCK} 안에서 지우기
   * 직전 원문과 건수를 1회용으로 보관해 [되돌리기]가 원문 그대로 돌려줄 수 있게 한다. */
  static void clearCheckHistory(Context c) {
    synchronized (CHECK_HISTORY_LOCK) {
      // v0.1.43 감사(UndoStash): 읽기·파싱이 실패해도 이전 비우기의 보관분이 남아 되살아나지 않도록
      // 먼저 비운 뒤, 이번 비우기가 지운 기록만 보관한다.
      undoStash.stashCheck("", 0);
      try {
        String raw = safe(c).getString(KEY_CHECK_HISTORY, "");
        List<UpdateHistory.Record> list = UpdateHistory.parse(raw);
        undoStash.stashCheck(list.isEmpty() ? "" : raw, list.size());
      } catch (RuntimeException ignored) {
      }
      try {
        prefs(c).edit().remove(KEY_CHECK_HISTORY).apply();
      } catch (RuntimeException ignored) {
      }
    }
  }

  /**
   * v0.1.40(PayCal v0.6.7 · PadCTS v1.3.22 파리티): 바로 지운 확인 기록을 한 번만 되돌린다. 보관분은
   * 첫 호출에서 성공과 무관하게 비운다. 그사이 새 확인이 기록됐으면(저장 이력이 비어 있지 않으면)
   * 덮어쓰지 않고 0을 돌려준다. 성공하면 복원한 건수를 돌려준다.
   */
  static int undoClearCheckHistory(Context c) {
    synchronized (CHECK_HISTORY_LOCK) {
      // v0.1.43(UndoStash 홀더): 1회용 소비 — 성공·실패와 무관하게 보관분이 비워진다.
      UndoStash.Check stash = undoStash.takeCheck();
      if (stash == null || stash.raw.isEmpty() || stash.count <= 0) return 0;
      try {
        SharedPreferences sp = prefs(c);
        if (!UpdateHistory.parse(safe(c).getString(KEY_CHECK_HISTORY, "")).isEmpty()) return 0;
        sp.edit().putString(KEY_CHECK_HISTORY, stash.raw).apply();
        return UpdateHistory.parse(stash.raw).size();
      } catch (RuntimeException ignored) {
        return 0;
      }
    }
  }

  /**
   * v0.1.41(PayCal v0.6.8 · PadGuard v0.3.14 파리티): 화면 재생성 뒤 [되돌리기] 확인 창을 다시 띄워도
   * 되는지 — 보관분이 남아 있고 그사이 새 확인 기록이 저장되지 않았을 때만 보관 건수(> 0)를 돌려준다.
   * 아니면 0. 잠금 안에서 보관분과 저장 이력을 같은 순간에 본다.
   */
  static int undoableCheckCount(Context c) {
    synchronized (CHECK_HISTORY_LOCK) {
      return undoStash.undoableCheckCount(safe(c).getString(KEY_CHECK_HISTORY, ""));
    }
  }

  /** v0.1.33: 최근 다운로드 결과 이력(최신 순, 최대 3건). 손상된 값은 빈 목록. */
  static List<DownloadHistory.Record> downloadHistory(Context c) {
    return DownloadHistory.parse(safe(c).getString(KEY_DOWNLOAD_HISTORY, ""));
  }

  /**
   * v0.1.33: [받기 이력 비우기] — 저장된 다운로드 기록과 그 필터만 지운다(받아 둔 업데이트·확인
   * 기록은 그대로). 필터 키도 함께 지워 다음 기록이 전체 칩으로 시작하게 한다.
   * v0.1.40(PayCal v0.6.7 · PadCTS v1.3.22 파리티): {@link #DOWNLOAD_HISTORY_LOCK} 안에서 지우기
   * 직전 원문과 건수를 1회용으로 보관해 [되돌리기]가 원문 그대로 돌려줄 수 있게 한다.
   */
  static void clearDownloadHistory(Context c) {
    synchronized (DOWNLOAD_HISTORY_LOCK) {
      // v0.1.43 감사(UndoStash): 읽기·파싱 실패 때도 이전 보관분이 남지 않게 먼저 비우고 이번 것만 보관.
      undoStash.stashDownload("", 0);
      try {
        String raw = safe(c).getString(KEY_DOWNLOAD_HISTORY, "");
        List<DownloadHistory.Record> list = DownloadHistory.parse(raw);
        undoStash.stashDownload(list.isEmpty() ? "" : raw, list.size());
      } catch (RuntimeException ignored) {
      }
      try {
        prefs(c).edit().remove(KEY_DOWNLOAD_HISTORY).remove(KEY_DOWNLOAD_FILTER).apply();
      } catch (RuntimeException ignored) {
      }
    }
  }

  /**
   * v0.1.40(PayCal v0.6.7 · PadCTS v1.3.22 파리티): 바로 지운 다운로드 기록을 한 번만 되돌린다.
   * 보관분은 첫 호출에서 비우며, 그사이 새 받기 기록이 들어왔으면 덮어쓰지 않고 0을 돌려준다.
   */
  static int undoClearDownloadHistory(Context c) {
    synchronized (DOWNLOAD_HISTORY_LOCK) {
      // v0.1.43(UndoStash 홀더): 1회용 소비 — 성공·실패와 무관하게 보관분이 비워진다.
      UndoStash.Download stash = undoStash.takeDownload();
      if (stash == null || stash.raw.isEmpty() || stash.count <= 0) return 0;
      try {
        if (!downloadHistory(c).isEmpty()) return 0;
        prefs(c).edit().putString(KEY_DOWNLOAD_HISTORY, stash.raw).apply();
        return DownloadHistory.parse(stash.raw).size();
      } catch (RuntimeException ignored) {
        return 0;
      }
    }
  }

  /**
   * v0.1.41(PayCal v0.6.8 · PadGuard v0.3.14 파리티): 화면 재생성 뒤 [되돌리기] 확인 창을 다시 띄워도
   * 되는지 — 보관분이 남아 있고 그사이 새 받기 기록이 저장되지 않았을 때만 보관 건수(> 0)를 돌려준다.
   * 아니면 0. 잠금 안에서 보관분과 저장 이력을 같은 순간에 본다.
   */
  static int undoableDownloadCount(Context c) {
    synchronized (DOWNLOAD_HISTORY_LOCK) {
      return undoStash.undoableDownloadCount(safe(c).getString(KEY_DOWNLOAD_HISTORY, ""));
    }
  }

  /** v0.1.41: 기록 필터 prefs가 사는 공유 "ui" 저장소(GlassOpacity.PREFS) — 회전·재시작에도 유지. */
  private static SharedPreferences uiPrefs(Context c) {
    return c.getApplicationContext().getSharedPreferences(GlassOpacity.PREFS, Context.MODE_PRIVATE);
  }

  /**
   * v0.1.33: 저장된 받기 이력 필터(전체/성공/실패 분류) — 손상·타입 불일치는 전체.
   * v0.1.41(PayCal v0.6.8 · PadGuard v0.3.14 파리티): 저장 위치를 update prefs의 download_filter에서
   * 공유 "ui" 저장소의 {@link DownloadHistory#PREF_FILTER}(download_history_filter)로 옮겼다. 옛 키의
   * 이전·정리는 시작 시 MainActivity.cleanUpdateFilterPrefs가 한 번만 한다.
   */
  static String downloadFilter(Context c) {
    try {
      return DownloadHistory.normalizeFilter(
          SafePrefs.of(uiPrefs(c).getAll())
              .getString(DownloadHistory.PREF_FILTER, DownloadHistory.FILTER_ALL));
    } catch (RuntimeException e) {
      return DownloadHistory.FILTER_ALL;
    }
  }

  /** v0.1.33: 받기 이력 필터를 저장한다(회전·재시작에도 유지). 손상 prefs 예외는 무시. */
  static void setDownloadFilter(Context c, String filter) {
    try {
      uiPrefs(c).edit()
          .putString(DownloadHistory.PREF_FILTER, DownloadHistory.normalizeFilter(filter)).apply();
    } catch (RuntimeException ignored) {
    }
  }

  /** v0.1.34: 다운로드 이력 저장소의 read-modify-write 잠금 — 작업 스레드의 append와 화면의 비우기가
   * 섞이면 비우기 직후 이전 읽기의 옛 기록 + 새 기록이 되살아날 수 있다. */
  private static final Object DOWNLOAD_HISTORY_LOCK = new Object();
  /**
   * v0.1.33: 다운로드 결과 한 건을 받기 이력에 기록한다. 손상된 prefs가 edit()에서 던져도 이미
   * 끝난 다운로드의 결과 전달을 막지 않는다(자체 try/catch). v0.1.34: 읽기-고치기-쓰기를
   * {@link #DOWNLOAD_HISTORY_LOCK}으로 묶어 [받기 이력 비우기]와의 경합을 막는다.
   */
  private static void appendDownloadRecord(
      Context c, boolean ok, String reasonKey, String detail, String file, int attempts,
      long elapsedMs, long atMs, String shaExpected, String shaActual) {
    try {
      synchronized (DOWNLOAD_HISTORY_LOCK) {
        String result = DownloadHistory.resultFor(ok, reasonKey, detail);
        String raw = safe(c).getString(KEY_DOWNLOAD_HISTORY, "");
        String updated = DownloadHistory.append(
            raw, result, atMs, ok ? file : "", detail == null ? "" : detail, attempts, elapsedMs,
            shaExpected == null ? "" : shaExpected, shaActual == null ? "" : shaActual);
        if (!updated.isEmpty()) {
          prefs(c).edit().putString(KEY_DOWNLOAD_HISTORY, updated).apply();
        }
      }
    } catch (RuntimeException ignored) {
    }
  }

  /**
   * v0.1.26 (PayCal v0.5.0 / PadGuard v0.2.10 / SmoothOS v0.4.5 cross-patch): update_notes_open /
   * update_sha_open 위생 — 새 버전이 없거나 바뀌면 지난 릴리스 노트 펼침 상태를, 대기 APK/SHA가
   * 없거나 바뀌면 지난 SHA-256 펼침 상태를 지우고 어느 버전·파일의 상태인지 표식
   * (update_notes_version · update_sha_apk)을 맞춘다. 판정은 순수 Java
   * {@link AppUpdater#toggleHygiene}가 한다.
   */
  static void hygieneUpdatePrefs(
      Context c, boolean hasNewerRelease, String latestVersion, boolean notesCollapsible,
      String pendingApk, boolean hasPendingSha) {
    try {
      SharedPreferences p = prefs(c);
      SafePrefs sp = safe(c);
      String notesVer = sp.getString(KEY_NOTES_VERSION, "");
      String shaApk = sp.getString(KEY_SHA_APK, "");
      AppUpdater.ToggleHygiene h = AppUpdater.toggleHygiene(
          hasNewerRelease, latestVersion, notesCollapsible, pendingApk, hasPendingSha, notesVer, shaApk);
      SharedPreferences.Editor ed = p.edit();
      boolean changed = false;
      if (h.clearNotesOpen && sp.contains(KEY_NOTES_OPEN)) {
        ed.remove(KEY_NOTES_OPEN);
        changed = true;
      }
      if (h.notesVersion.isEmpty()) {
        if (sp.contains(KEY_NOTES_VERSION)) {
          ed.remove(KEY_NOTES_VERSION);
          changed = true;
        }
      } else if (!h.notesVersion.equals(notesVer)) {
        ed.putString(KEY_NOTES_VERSION, h.notesVersion);
        changed = true;
      }
      if (h.clearShaOpen && sp.contains(KEY_SHA_OPEN)) {
        ed.remove(KEY_SHA_OPEN);
        changed = true;
      }
      if (h.shaApk.isEmpty()) {
        if (sp.contains(KEY_SHA_APK)) {
          ed.remove(KEY_SHA_APK);
          changed = true;
        }
      } else if (!h.shaApk.equals(shaApk)) {
        ed.putString(KEY_SHA_APK, h.shaApk);
        changed = true;
      }
      if (changed) ed.apply();
    } catch (RuntimeException ignored) {
    }
  }

  /** v0.1.24: whether the update card's long release notes are expanded (default collapsed). */
  static boolean notesOpen(Context c) {
    return safe(c).getBoolean(KEY_NOTES_OPEN, false);
  }

  /** v0.1.24: remembers the 더 보기/접기 state so a re-render or app restart keeps it. */
  static void setNotesOpen(Context c, boolean open) {
    try {
      prefs(c).edit().putBoolean(KEY_NOTES_OPEN, open).apply();
    } catch (RuntimeException ignored) {
    }
  }

  // ---------------------------------------------------------------- check

  /**
   * Checks GitHub's latest release on a background thread and posts {@link CheckCallback} to the
   * main thread. A failed automatic check (offline / 403) is recorded quietly and returns ok=false.
   *
   * <p>v1.1.6: only one check runs at a time; a caller arriving while one is in flight takes over
   * the completion callback (same handover as {@link #adoptDownload}), so a recreated screen gets
   * the result instead of the destroyed one. Any unchecked failure is reported as a failed check
   * and always clears the in-flight state.
   */
  static void check(final Context c, final CheckCallback cb) {
    startCheck(c, cb, true);
  }

  /**
   * Silent automatic check (daily launch check): shows no busy state, so a recreated screen does
   * not adopt it (v1.1.6). Shares the one-check-at-a-time slot with {@link #check}.
   */
  static void checkQuiet(final Context c, final CheckCallback cb) {
    startCheck(c, cb, false);
  }

  /** v0.1.26: 저장된 확인 이력 원문(JSON 배열). 타입이 어긋나면 빈 문자열. */
  private static String historyRaw(Context c) {
    return safe(c).getString(KEY_CHECK_HISTORY, "");
  }

  private static void startCheck(final Context c, final CheckCallback cb, boolean adoptable) {
    final Context app = c.getApplicationContext();
    synchronized (CHECK_LOCK) {
      if (!CHECK.begin(cb)) {
        // A check is already running.
        if (adoptable) {
          // v0.1.29 연타 가드: a manual tap / recreated screen takes the result over (the newest
          // screen wins; repeated taps never start a second fetch or queue duplicate dialogs).
          CHECK.adopt(cb);
          checkAdoptable = true;
        } else if (!checkAdoptable) {
          // v0.1.31 cross-patch (PadCTS v1.3.11 · PayCal v0.5.5): a quiet automatic check arriving
          // while a manual check runs must never take the manual callback over (the screen would stay
          // "확인 중…" forever) nor queue a duplicate dialog behind it — it just skips. Only when a
          // quiet check is already running do other quiet callers wait in the bounded queue below
          // (v0.1.29 SmoothOS v0.4.8 방식: max 4, oldest dropped).
          final CheckCallback queued = cb;
          checkQueue = UpdateCheck.enqueue(checkQueue, new Runnable() {
            @Override
            public void run() {
              final CheckOutcome out = lastOutcome;
              if (out != null && queued != null) out.send(queued);
            }
          });
        }
        return;
      }
      checkAdoptable = adoptable;
    }
    try {
    CHECK_NET.execute(
        new Runnable() {
          @Override
          public void run() {
            boolean ok = false;
            AppUpdater.ReleaseInfo release = null;
            boolean newer = false;
            String error = null;
            // v0.1.30 (PadCTS v1.3.10 패리티): how long this check took (monotonic clock) — stored
            // with the record and shown on the card line and in the diagnostics report.
            long elapsedMs = 0L;
            final long startNanos = System.nanoTime();
            try {
              final AppUpdater.CheckResult r = AppUpdater.fetchLatest();
              // v0.1.36 감사: 확인 소요 ms도 다운로드와 같은 단조 시계 규칙(1 ms 미만 올림 · 상한)을 쓴다.
              elapsedMs = UpdateProgress.elapsedMs(startNanos, System.nanoTime());
              final long now = System.currentTimeMillis();
              if (!r.ok) {
                error = r.error;
                // v0.1.28 cross-patch (SmoothOS v0.4.7 · PadFont v1.3.6 · PadCTS v1.3.8): every prefs
                // write in this worker is guarded — a throwing SharedPreferences edit must never skip
                // CHECK.complete() below (which would lock the one-check-at-a-time slot until the
                // process dies) and must not overwrite the real network error with the prefs error.
                try {
                  synchronized (CHECK_HISTORY_LOCK) {
                    prefs(app)
                        .edit()
                        .putLong(KEY_LAST_CHECK, now)
                        .putBoolean(KEY_LAST_OK, false)
                        .putString(KEY_LAST_ERROR, r.error)
                        .putString(KEY_CHECK_HISTORY, UpdateHistory.append(historyRaw(app), false, now, r.error, elapsedMs))
                        .apply();
                  }
                } catch (RuntimeException ignored) {
                }
              } else {
                final String current = currentVersion(app);
                newer = AppUpdater.isNewer(current, r.release.version);
                ok = true;
                release = r.release;
                try {
                  synchronized (CHECK_HISTORY_LOCK) {
                    prefs(app)
                        .edit()
                        .putLong(KEY_LAST_CHECK, now)
                        .putString(KEY_LATEST_VERSION, r.release.version)
                        .putString(KEY_LATEST_NAME, r.release.name)
                        .putString(KEY_LATEST_BODY, r.release.body)
                        .putString(KEY_LATEST_URL, r.release.htmlUrl)
                        .putLong(KEY_LATEST_APK_SIZE, AppUpdater.apkAssetSize(r.release, r.release.version))
                        .putBoolean(KEY_AVAILABLE, newer)
                        .putBoolean(KEY_LAST_OK, true)
                        .putString(KEY_LAST_ERROR, "")
                        .putString(KEY_CHECK_HISTORY, UpdateHistory.append(historyRaw(app), true, now, "", elapsedMs))
                        .apply();
                  }
                } catch (RuntimeException ignored) {
                }
              }
            } catch (Throwable t) {
              // v0.1.26: the unchecked-failure path is a failed check in every respect — clear the
              // old success state, record last_ok=false, the reason and the history entry.
              elapsedMs = UpdateProgress.elapsedMs(startNanos, System.nanoTime());
              ok = false;
              release = null;
              newer = false;
              error = t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage();
              final long failedAt = System.currentTimeMillis();
              // v0.0.6: 예상하지 못한 실패도 마지막 검사 시각·실패를 기록한다. 기록하지 않으면
              // last_check가 옛 값으로 남아 매 실행마다 자동 확인이 다시 돌고, 이전 성공의
              // last_ok=true도 그대로 남았다.
              try {
                synchronized (CHECK_HISTORY_LOCK) {
                  prefs(app)
                      .edit()
                      .putLong(KEY_LAST_CHECK, failedAt)
                      .putBoolean(KEY_LAST_OK, false)
                      .putString(KEY_LAST_ERROR, error)
                      .putString(KEY_CHECK_HISTORY, UpdateHistory.append(historyRaw(app), false, failedAt, error, elapsedMs))
                      .apply();
                }
              } catch (RuntimeException ignored) {
                // v0.1.26: a failing prefs write must never leave the one-check slot busy forever.
              }
            }
            // v1.1.7: the flight stays adoptable (DELIVERING) until the main-thread take, so a
            // screen recreated between the end of the fetch and this delivery still gets it.
            CHECK.complete();
            final boolean fOk = ok;
            final AppUpdater.ReleaseInfo fRelease = release;
            final boolean fNewer = newer;
            final String fError = error;
            try {
              MAIN.post(
                  new Runnable() {
                    @Override
                    public void run() {
                      final CheckCallback target;
                      final Runnable[] queued;
                      synchronized (CHECK_LOCK) {
                        target = CHECK.take();
                        checkAdoptable = false;
                        queued = checkQueue;
                        checkQueue = null;
                      }
                      final CheckOutcome out = new CheckOutcome(fOk, fRelease, fNewer, fError);
                      lastOutcome = out;
                      Runnable primary = null;
                      if (target != null) {
                        primary = new Runnable() {
                          @Override
                          public void run() {
                            out.send(target);
                          }
                        };
                      }
                      // v0.1.29: iterative runner isolates each callback in its own try/catch.
                      UpdateCheck.runAll(primary, queued);
                    }
                  });
            } catch (RuntimeException e) {
              // v0.1.31 audit (PadCTS v1.3.11 · PayCal v0.5.5 parity): a rejected main-thread post
              // used to leave CHECK DELIVERING forever (no take() would ever run). Release the slot.
              synchronized (CHECK_LOCK) {
                CHECK.reset();
                checkAdoptable = false;
                checkQueue = null;
              }
            }
          }
        });
    } catch (RuntimeException e) {
      // v0.1.31 audit (PadCTS v1.3.11 · PadFont v1.3.8 · PayCal v0.5.5 parity): a rejected
      // execute() (shutdown or exhausted queue) used to leave CHECK RUNNING and every screen stuck
      // in "확인 중…". Release the slot and report a failed check.
      synchronized (CHECK_LOCK) {
        CHECK.reset();
        checkAdoptable = false;
        checkQueue = null;
      }
      final String err = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
      Runnable fail =
          new Runnable() {
            @Override
            public void run() {
              try {
                cb.onChecked(false, null, false, err);
              } catch (RuntimeException ignored) {
              }
            }
          };
      try {
        if (Looper.myLooper() == Looper.getMainLooper()) fail.run();
        else MAIN.post(fail);
      } catch (RuntimeException ignored) {
      }
    }
  }

  // ---------------------------------------------------------------- download + verify

  /**
   * Downloads the release APK, resolves the expected SHA-256 (API digest or the .sha256 asset),
   * verifies it, and writes the verified bytes to {@code cache/updates/NextStop-<version>.apk}.
   * Nothing is written before the SHA-256 matches.
   */
  static void downloadAndVerify(
      final Context c, final AppUpdater.ReleaseInfo release, final String version, final DownloadCallback cb) {
    final Context app = c.getApplicationContext();
    // v1.1.5: record the in-flight download before the background work starts, so a screen
    // recreated while it runs can adopt the completion callback (see adoptDownload).
    // v1.1.7: one download at a time — a duplicate request hands its callback over instead of
    // queuing a second transfer that would deliver its result to the wrong callback.
    // v0.1.36 감사: [파일 지우기]의 진행 확인·삭제({@link #deletePendingApk})와 같은 DL_LOCK 안에서
    // 슬롯을 잡는다 — 삭제 확인 직후 시작한 다운로드가 같은 파일을 쓰는 창을 막는다.
    synchronized (DL_LOCK) {
      if (!DOWNLOAD.begin(cb)) {
        DOWNLOAD.adopt(cb);
        return;
      }
      downloadCancelRequested = false;
      downloadCancelTooLate = false;
      // v0.1.37: 남은 시간 추정의 기준 시각(단조 시계)을 전송 시작에 맞춘다.
      dlStartedNanos = System.nanoTime();
      // v0.1.38: 새 다운로드는 최근 4초 구간 표본 창을 비운다.
      dlEtaWindow.reset();
    }
    try {
    NET.execute(
        new Runnable() {
          @Override
          public void run() {
            // v0.1.34: 워커 등록도 DL_LOCK 안에서 — cancelDownload()가 같은 잠금으로 읽는다.
            synchronized (DL_LOCK) {
              downloadWorker = Thread.currentThread();
            }
            // v0.1.31 audit: a cancel tapped before this runnable started arrives as a self-interrupt.
            final boolean preCanceled = downloadCancelRequested;
            if (preCanceled) Thread.currentThread().interrupt();
            // v0.1.33: 다운로드 결과를 받기 이력에 남길 시작 시각·시도 횟수(재시도 포함).
            // v0.1.34 (PadCTS v1.3.15 패리티): 소요 ms는 시각이 아닌 단조 시계(System.nanoTime)로
            // 잰다 — 기기 시각이 바뀌어도 음수·거대한 값이 되지 않는다.
            final long startNanos = System.nanoTime();
            final int[] attempts = {preCanceled ? 0 : 1};
            // v1.1.6: the whole task is wrapped so EVERY exit path — including an unchecked
            // failure in asset selection, the SHA downloads or the store step — goes through
            // deliver() once. Before, a Throwable outside the inner try never called back and
            // left the download slot busy forever (a recreated screen showed "downloading…" and
            // every button stayed disabled until the app was restarted).
            boolean ok = false;
            String outFile = null;
            String sha = null;
            String reasonKey = null;
            String detail = null;
            // v0.1.35 (SmoothOS v0.5.5 · PadRemote v0.1.33 패리티): 체크섬·무결성 실패 때
            // 다운로드 코어가 알려 주는 기대/실제 SHA-256 앞부분(이력·상세 창에 요약 한 줄로).
            String shaWant = null;
            String shaGot = null;
            final String[] shaOut = new String[2];
            // v0.1.11: 새 내려받기마다 진행 상황을 0으로 되돌린다. v0.1.31: 재시도 표시도 되돌린다.
            // v0.1.33: 진행 필드는 DL_LOCK 안에서 함께 바꿔 화면이 한 번에 읽은 스냅샷이 찢어지지 않게 한다.
            synchronized (DL_LOCK) {
              dlDone = 0L;
              dlTotal = -1L;
              dlVerifying = false;
              dlRetry = 0;
              dlRetryMax = 0;
              dlAttempts = preCanceled ? 0 : 1;
              // v0.1.38: 워커가 시작하면 최근 4초 구간 표본을 비운다.
              dlEtaWindow.reset();
            }
            try {
              final AppUpdater.Asset apk = AppUpdater.pickApkAsset(release, version);
              if (apk == null || apk.url.isEmpty()) {
                reasonKey = "update_download_failed";
                detail = "APK asset not found";
              } else {
                // v1.1.2: use both SHA-256 sources. The API digest and the release's .sha256
                // asset are independent; when both exist they must agree before anything is
                // installed (parity with PadFont v1.1.1). The fallback path has no API digest,
                // so the .sha256 asset is its only source.
                // v0.1.36 (SmoothOS v0.5.7 · PayCal v0.6.2 · PadCTS v1.3.17 파리티): 세 가지 체크섬
                // 실패를 서로 다른 라벨·토큰으로 나뉜다 — ① API 다이제스트와 .sha256 값이 다름
                // (digest-disagree · update_digest_failed · API 다이제스트 불일치) ② 게시된 .sha256
                // 자산 자체가 손상(sha-asset:<원인> · 체크섬 파일 손상) ③ 받은 파일 해시가 다름
                // (SHA-256 mismatch · 체크섬 불일치, downloadVerified 예외).
                String apiDigest = AppUpdater.parseDigestSha256(apk.digest);
                String shaFileText = null;
                AppUpdater.Asset shaAsset = AppUpdater.pickShaAsset(release, apk);
                if (shaAsset != null && !shaAsset.url.isEmpty()) {
                  byte[] shaBytes = AppUpdater.downloadBytes(shaAsset.url);
                  if (shaBytes != null) {
                    shaFileText =
                        new String(shaBytes, java.nio.charset.Charset.forName("UTF-8"));
                  }
                }
                String fromFile = "";
                String shaAssetError = "";
                if (shaAsset != null && !shaAsset.url.isEmpty() && shaFileText != null) {
                  AppUpdater.ShaAsset parsed = AppUpdater.parseSha256Asset(shaFileText);
                  if (parsed.ok()) {
                    fromFile = parsed.digest;
                  } else {
                    shaAssetError = AppUpdater.SHA_ASSET + ":" + parsed.cause;
                  }
                }
                String expected = null;
                if (!shaAssetError.isEmpty()) {
                  reasonKey = "update_sha_failed";
                  detail = shaAssetError;
                } else if (apiDigest != null && !fromFile.isEmpty() && !apiDigest.equals(fromFile)) {
                  reasonKey = "update_digest_failed";
                  detail = "digest-disagree";
                  shaWant = apiDigest;
                  shaGot = fromFile;
                } else {
                  expected = apiDigest != null ? apiDigest : (fromFile.isEmpty() ? null : fromFile);
                  if (expected == null) {
                    reasonKey = "update_sha_failed";
                    detail = "no usable SHA-256 (missing or sources disagree)";
                  }
                }
                if (expected != null) {
                  final String fileName =
                      AppUpdater.apkFileName(version.isEmpty() ? release.version : version);
                  // v0.1.11: 스트리밍으로 .part에 받아 진행률을 알리고, .part에서 크기(Content-Length ·
                  // 릴리스 자산 크기) · SHA-256 · APK 온전함 검사를 모두 통과한 뒤에만 원자적 rename으로
                  // 기존 APK를 바꾼다. 실패하면 .part만 지우고 기존 APK는 그대로 남는다(다시 시도 가능).
                  AppUpdater.downloadVerified(
                      apk.url,
                      UpdateProvider.updatesDir(app),
                      fileName,
                      expected,
                      apk.size,
                      new AppUpdater.ProgressListener() {
                        @Override
                        public void onProgress(long bytesRead, long total) {
                          synchronized (DL_LOCK) {
                            dlDone = bytesRead;
                            dlTotal = total;
                            // v0.1.38: 최근 4초 구간 남은 시간 표본을 더한다 — 경과는 전송 시작 기준
                            // 단조 시계로만 잰다.
                            long etaStart = dlStartedNanos;
                            if (etaStart > 0L) {
                              dlEtaWindow.add(bytesRead,
                                  UpdateProgress.elapsedMs(etaStart, System.nanoTime()));
                            }
                          }
                        }

                        @Override
                        public void onVerifying() {
                          synchronized (DL_LOCK) {
                            dlVerifying = true;
                          }
                        }

                        @Override
                        public void onRetry(int retryNumber, int maxRetries) {
                          // v0.1.31: "다시 시도 1/2" — 진행 줄이 "다시 시도 1/2 · 내려받는 중…"로 바뀐다.
                          // max를 먼저 써서 화면이 중간 상태(1/0)를 읽지 않게 한다.
                          // v0.1.33: 시도 횟수 = 이번 재시도 번호 + 1(받기 이력 기록용).
                          // v0.1.37: 재시도가 시작되면 남은 시간 기준 시각도 다시 잡는다(재시도 중에는 표시 생략).
                          synchronized (DL_LOCK) {
                            dlRetryMax = maxRetries;
                            dlRetry = retryNumber;
                            dlAttempts = retryNumber + 1;
                            dlStartedNanos = System.nanoTime();
                            // v0.1.38: 재시도가 시작되면 구간 표본 창도 비운다.
                            dlEtaWindow.reset();
                          }
                          attempts[0] = retryNumber + 1;
                        }
                      },
                      shaOut);
                  // v0.1.32 audit (PadCTS v1.3.12 parity): a damaged prefs file throwing on edit()
                  // must not turn a verified, already-committed download into a reported failure.
                  try {
                    prefs(app)
                        .edit()
                        .putString(KEY_PENDING_APK, fileName)
                        .putString(KEY_PENDING_SHA, expected)
                        .apply();
                  } catch (RuntimeException ignored) {
                  }
                  // v0.1.37: 새로 받은 APK는 방금 검증한 해시와 함께 다시 대조해야 하므로 캐시를 비운다.
                  pendingShaCache.clear();
                  // v0.1.38: 새 대기 APK는 서명 키 지문·일치 상태도 새로 읽어야 한다.
                  pendingSignerCache.clear();
                  pendingMetaCache.clear();
                  pendingInstallCache.clear();
                  ok = true;
                  outFile = fileName;
                  sha = expected;
                }
              }
            } catch (Throwable t) {
              ok = false;
              outFile = null;
              sha = null;
              // v0.1.35 audit: an APK integrity failure is a verification failure like a SHA-256
              // mismatch, so it is recorded as sha (classified title, sha next step) instead of a
              // generic download failure.
              reasonKey =
                  t.getMessage() != null
                          && (t.getMessage().contains("SHA-256")
                              || t.getMessage().contains("integrity"))
                      ? "update_sha_failed"
                      : "update_download_failed";
              detail = t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage();
              // v0.1.35: a checksum mismatch or integrity failure after the digest matched keeps
              // both digest fronts reported by the download core.
              if (shaOut[0] != null && !shaOut[0].isEmpty()
                  && shaOut[1] != null && !shaOut[1].isEmpty()) {
                shaWant = shaOut[0];
                shaGot = shaOut[1];
              }
            }
            // v0.1.33: 다운로드 결과(성공·취소·실패 · 시도 횟수 · 경과 ms · 실패 분류)를 받기 이력에
            // 남긴다. 결과를 화면에 넘기기 전에 기록해 콜백이 다시 그릴 때 이력이 이미 보인다.
            // v0.1.34 audit: 한 번의 종료 시각(endedAt)을 시각·기록에 같이 쓰고, 소요 ms는 단조
            // 시계(startNanos → 지금)로만 잰다. 늦은 취소(cancelTooLate) 판정은 아래 deliver의
            // DL_LOCK 안에서 한다 — 워커의 마지막 확인 뒤에 도착한 취소도 묵지 않는다.
            final long endedAt = System.currentTimeMillis();
            final long elapsedMs = UpdateProgress.elapsedMs(startNanos, System.nanoTime());
            synchronized (DL_LOCK) {
              dlVerifying = false;
              dlRetry = 0;
              dlRetryMax = 0;
              dlAttempts = 0;
              // v0.1.38: 다운로드가 끝나면 구간 표본 창을 비운다.
              dlEtaWindow.reset();
            }
            appendDownloadRecord(app, ok, reasonKey, detail, outFile, attempts[0], elapsedMs, endedAt,
                shaWant, shaGot);
            // v0.1.31 audit: clear the interrupt flag a cancel left on this pooled single-thread
            // executor — otherwise the next download on the same thread would see it at once.
            Thread.interrupted();
            deliver(cb, ok, outFile, sha, reasonKey, detail);
          }
        });
    } catch (RuntimeException e) {
      // v0.1.31 audit (PadCTS v1.3.11 · PadFont v1.3.8 · PayCal v0.5.5 parity): a rejected download
      // queue must not leave DOWNLOAD busy forever (every later tap ignored) — reset and report it.
      synchronized (DL_LOCK) {
        DOWNLOAD.reset();
        downloadWorker = null;
        downloadCancelRequested = false;
      }
      final String msg = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
      appendDownloadRecord(app, false, "update_download_failed", msg, null, 0, 0L,
          System.currentTimeMillis(), null, null);
      deliver(cb, false, null, null, "update_download_failed", msg);
    }
  }

  private static void deliver(
      final DownloadCallback cb,
      final boolean ok,
      final String fileName,
      final String sha,
      final String reasonKey,
      final String detail) {
    // v1.1.7: the background work is done but the flight stays busy (DELIVERING) until the
    // main-thread delivery runs, so a screen recreated in that window can still adopt it and
    // the result reaches the current screen instead of the destroyed activity's callback.
    //
    // v0.1.34 audit (SmoothOS v0.5.4 패리티): 늦은 취소 판정 · 워커 정리 · DOWNLOAD.complete()를
    // [다운로드 취소]가 쓰는 것과 같은 DL_LOCK 안에서 한 번에 한다. 취소가 워커의 마지막 확인과
    // 결과 전달 사이에 도착하면 여기서 downloadCancelRequested를 보아 cancelTooLate를 세우거나
    // (자동 설치 중단), cancelDownload()가 이미 DELIVERING을 보고 false를 돌려준다. 오래된 워커는
    // 자기가 아직 downloadWorker일 때만 정리한다 — 새 다운로드의 취소를 지우지 않는다.
    synchronized (DL_LOCK) {
      if (ok && downloadCancelRequested) downloadCancelTooLate = true;
      if (downloadWorker == Thread.currentThread()) {
        downloadWorker = null;
        downloadCancelRequested = false;
      }
      DOWNLOAD.complete();
    }
    try {
      MAIN.post(
          new Runnable() {
            @Override
            public void run() {
              DownloadCallback target = DOWNLOAD.take();
              if (target == null) target = cb;
              if (target != null) target.onDownloaded(ok, fileName, sha, reasonKey, detail);
            }
          });
    } catch (RuntimeException e) {
      // v0.1.31 audit (PadCTS v1.3.11 · PayCal v0.5.5 parity): a rejected main-thread post clears
      // the slot so a later download is not refused as still in flight.
      DOWNLOAD.reset();
    }
  }

  // ---------------------------------------------------------------- signer compatibility

  /**
   * v0.1.38 (PadGuard v0.3.11 · PadCTS v1.3.20 · PadFont v1.3.17 파리티): 대기 APK의 서명 일치 상태와
   * 짧은 서명 키 지문을 {@link AppUpdater.SignerCache}로 한 번에 읽어 기억한다 — 경로·NOFOLLOW 크기·
   * 수정 시각 키라 카드를 다시 그리거나 성공 상세를 다시 열어도 PackageManager 아카이브를 다시 읽지
   * 않는다. 캐시 미스에서는 아카이브를 한 번만 읽어 지문과 일치 상태를 함께 계산한다.
   * 심볼릭 링크·특수 파일·빈 지문은 캐시하지 않는다(NOFOLLOW · PadGuard v0.3.11 감사).
   */
  static AppUpdater.SignerCache.Entry pendingSignerInfo(Context c, String fileName) {
    if (c == null || !UpdateProvider.isSafeName(fileName)) {
      return new AppUpdater.SignerCache.Entry("", SIGNER_UNKNOWN);
    }
    File dir = UpdateProvider.updatesDir(c);
    if (AppUpdater.isSymlink(dir)) {
      pendingSignerCache.clear();
      pendingMetaCache.clear();
      pendingInstallCache.clear();
      return new AppUpdater.SignerCache.Entry("", SIGNER_UNKNOWN);
    }
    File f = new File(dir, fileName);
    // v0.1.38 (PadGuard v0.3.11 파리티): 링크를 따라가지 않은 일반 파일만 읽는다(NOFOLLOW).
    if (!AppUpdater.isRegularNoFollow(f)) {
      pendingSignerCache.clear();
      pendingMetaCache.clear();
      pendingInstallCache.clear();
      return new AppUpdater.SignerCache.Entry("", SIGNER_UNKNOWN);
    }
    AppUpdater.SignerCache.Entry hit = pendingSignerCache.get(f);
    if (hit != null) return hit;
    // v0.1.39: 서명 지문·일치 상태·매니페스트 메타를 한 번의 아카이브 읽기로 함께 얻는다.
    PendingArchive archive = readPendingArchive(c, f);
    String fp = archive.fingerprint;
    int state = archive.signerState;
    if (fp.isEmpty()) {
      // v0.1.38 감사: 아카이브를 읽지 못해 빈 지문이면 캐시하지 않는다(일시적 실패가 굳지 않게).
      pendingSignerCache.clear();
      return new AppUpdater.SignerCache.Entry("", SIGNER_UNKNOWN);
    }
    pendingSignerCache.put(f, fp, state);
    if (!pendingMetaCache.matches(f)) pendingMetaCache.store(f, archive.meta);
    // v0.1.40: 설치 호환성 필드도 같은 읽기에서 채워 둔다(installCompatibility 재읽기 없음).
    if (!pendingInstallCache.matches(f)) pendingInstallCache.store(f, archive.install);
    return new AppUpdater.SignerCache.Entry(fp.trim().toLowerCase(Locale.ROOT), state);
  }

  /**
   * Compares the signing certificates of the installed app with a downloaded update APK
   * (v1.1.1) through the one-entry {@link AppUpdater.SignerCache} ({@link #pendingSignerInfo}).
   */
  static int signerState(Context c, String fileName) {
    return pendingSignerInfo(c, fileName).state;
  }

  private static String[] installedSignerDigests(Context c) {
    try {
      PackageManager pm = c.getPackageManager();
      PackageInfo info =
          Build.VERSION.SDK_INT >= 33
              ? pm.getPackageInfo(
                  c.getPackageName(),
                  PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES))
              : pm.getPackageInfo(c.getPackageName(), PackageManager.GET_SIGNING_CERTIFICATES);
      return signerDigests(info);
    } catch (PackageManager.NameNotFoundException | RuntimeException e) {
      return null;
    }
  }

  /**
   * v0.1.40(PadCTS v1.3.22 · PayCal v0.6.7 파리티): 설치된 앱의 서명 이력 지문을 정규형(소문자·정렬
   * ·쉼표)으로 돌려준다 — 설치 직전 호환성 검사({@link InstallCheck})가 쓴다. 성공한 비어 있지 않은
   * 값은 프로세스 수명 동안 기억하고(설치된 서명은 이 프로세스가 사는 동안 바뀌지 않는다), 실패·빈
   * 값은 기억하지 않는다.
   */
  private static volatile String installedSignerFingerprintsCache = "";

  static String installedSignerFingerprints(Context c) {
    String cached = installedSignerFingerprintsCache;
    if (!cached.isEmpty()) return cached;
    String fps = InstallCheck.normalizeFingerprints(installedSignerDigests(c));
    if (!fps.isEmpty()) installedSignerFingerprintsCache = fps;
    return fps;
  }

  /** v0.1.40: 설치된 앱의 versionCode — 설치 직전 다운그레이드 검사에 쓴다. 읽지 못하면 0(막지 않음).
   * v0.1.42 감사(PadRemote v0.1.41 파리티): 이제 카드 렌더마다 대기 APK 사전 안내에도 쓰이므로, 한 번
   * 읽은 양수 값을 프로세스 수명 동안 기억한다(설치된 versionCode는 재설치 전까지 바뀌지 않는다).
   * 읽기 실패(0)는 캐시하지 않고 다음 호출에 다시 시도한다. */
  private static volatile long installedVersionCodeCache = 0L;

  static long installedVersionCode(Context c) {
    long cached = installedVersionCodeCache;
    if (cached > 0L) return cached;
    try {
      PackageManager pm = c.getPackageManager();
      PackageInfo info =
          Build.VERSION.SDK_INT >= 33
              ? pm.getPackageInfo(c.getPackageName(), PackageManager.PackageInfoFlags.of(0))
              : pm.getPackageInfo(c.getPackageName(), 0);
      long code = Build.VERSION.SDK_INT >= 28 ? info.getLongVersionCode() : info.versionCode;
      if (code > 0L) installedVersionCodeCache = code;
      return code;
    } catch (PackageManager.NameNotFoundException | RuntimeException e) {
      return 0L;
    }
  }

  /**
   * v0.1.43(SmoothOS v0.6.5 패리티): 설치 상태 캐시 수명주기 — 설치된 패키지의 versionCode·lastUpdateTime
   * 스탬프({@link InstallCheck#installedStamp})가 바뀌면 설치 앱 서명 지문 · versionCode · 대기 APK
   * 서명/메타/설치 필드/SHA 캐시를 모두 비운다. 첫 읽기(스탬프 없음)는 스탬프만 기억하고, 스탬프가 알려진
   * 서로 다른 값일 때만({@link InstallCheck#installedStateStale}) 비운다. 동기화로 노트·읽기가 엇갈리지 않는다.
   */
  static synchronized void noteInstalledState(long versionCode, long lastUpdateTime) {
    final String stamp = InstallCheck.installedStamp(versionCode, lastUpdateTime);
    if (stamp.isEmpty()) return;
    final String previous = installedStateStamp;
    if (previous.isEmpty()) {
      installedStateStamp = stamp;
      return;
    }
    if (!InstallCheck.installedStateStale(previous, stamp)) return;
    installedSignerFingerprintsCache = "";
    installedVersionCodeCache = 0L;
    installedFingerprintCache = "";
    pendingShaCache.clear();
    pendingSignerCache.clear();
    pendingMetaCache.clear();
    pendingInstallCache.clear();
    installedStateStamp = stamp;
  }

  /**
   * v0.1.43(SmoothOS v0.6.5 패리티): 설치된 패키지의 versionCode · lastUpdateTime을 한 번 읽어
   * {@link #noteInstalledState(long, long)}에 넘긴다 — MainActivity.onResume에서 불러 설치 화면에서 돌아온
   * 뒤(패키지가 바뀐 뒤) 설치 상태 캐시가 옛 값을 붙잡지 않게 한다. 읽지 못하면 캐시와 스탬프를 그대로 둔다.
   */
  static void refreshInstalledState(Context c) {
    if (c == null) return;
    try {
      PackageManager pm = c.getPackageManager();
      PackageInfo info =
          Build.VERSION.SDK_INT >= 33
              ? pm.getPackageInfo(c.getPackageName(), PackageManager.PackageInfoFlags.of(0))
              : pm.getPackageInfo(c.getPackageName(), 0);
      long code = Build.VERSION.SDK_INT >= 28 ? info.getLongVersionCode() : info.versionCode;
      noteInstalledState(code, info.lastUpdateTime);
    } catch (PackageManager.NameNotFoundException | RuntimeException e) {
      // 읽지 못하면 캐시와 스탬프를 그대로 둔다
    }
  }

  /** v0.1.38: 아카이브 APK의 PackageInfo를 한 번 읽는다(서명 지문·일치 상태 공용). */
  private static PackageInfo archiveSignerInfo(Context c, File apk) {
    try {
      PackageManager pm = c.getPackageManager();
      return
          Build.VERSION.SDK_INT >= 33
              ? pm.getPackageArchiveInfo(
                  apk.getAbsolutePath(),
                  PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES))
              : pm.getPackageArchiveInfo(apk.getAbsolutePath(), PackageManager.GET_SIGNING_CERTIFICATES);
    } catch (RuntimeException e) {
      return null;
    }
  }

  private static String[] signerDigests(PackageInfo info) {
    if (info == null || info.signingInfo == null) return null;
    // v1.1.2: a rotated signing key keeps its lineage in getSigningCertificateHistory(); a
    // multi-signer APK has no single history and uses getApkContentsSigners(). Same rule as
    // PadFont's InstallCheck, and since v1.1.3 both apps compare the history as a set the
    // installed signers must be covered by (a rotation lineage keeps the previous key).
    Signature[] signers =
        info.signingInfo.hasMultipleSigners()
            ? info.signingInfo.getApkContentsSigners()
            : info.signingInfo.getSigningCertificateHistory();
    if (signers == null || signers.length == 0) {
      signers = info.signingInfo.getApkContentsSigners();
    }
    if (signers == null || signers.length == 0) return null;
    String[] out = new String[signers.length];
    for (int i = 0; i < signers.length; i++) {
      out[i] = AppUpdater.sha256Hex(signers[i].toByteArray());
    }
    return out;
  }

  /**
   * v0.1.24 (PadCTS v1.3.2 / PadRemote v0.1.21 cross-patch): short fingerprint (first 8…last 6 hex)
   * of the installed app's signing certificate — the release key future updates must match to
   * overwrite in place. "" when unknown.
   * v0.1.25 (SmoothOS v0.4.3 / PadCTS v1.3.4 cross-patch): a successful non-empty fingerprint is
   * cached for the process lifetime (the installed signer cannot change while this process lives —
   * reinstalling kills it) instead of re-querying PackageManager on every re-render. Failures and
   * empty reads are NOT cached, so a transient failure is retried next time.
   */
  private static volatile String installedFingerprintCache = "";

  static String installedSignerFingerprint(Context c) {
    String cached = installedFingerprintCache;
    if (!cached.isEmpty()) return cached;
    try {
      PackageManager pm = c.getPackageManager();
      PackageInfo info =
          Build.VERSION.SDK_INT >= 33
              ? pm.getPackageInfo(
                  c.getPackageName(),
                  PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES))
              : pm.getPackageInfo(c.getPackageName(), PackageManager.GET_SIGNING_CERTIFICATES);
      String fp = currentSignerFingerprint(info);
      if (!fp.isEmpty()) installedFingerprintCache = fp;
      return fp;
    } catch (PackageManager.NameNotFoundException | RuntimeException e) {
      return "";
    }
  }

  /** v0.1.24 → v0.1.38: short fingerprint of a verified pending APK's signing certificate, or "" —
   * read through the {@link AppUpdater.SignerCache} in {@link #pendingSignerInfo}. */
  static String pendingSignerFingerprint(Context c, String fileName) {
    return pendingSignerInfo(c, fileName).fingerprint;
  }

  /** The certificate that signed the APK contents (current signer), short fingerprint or "". */
  private static String currentSignerFingerprint(PackageInfo info) {
    if (info == null || info.signingInfo == null) return "";
    Signature[] signers = info.signingInfo.getApkContentsSigners();
    if (signers == null || signers.length == 0) {
      signers = info.signingInfo.getSigningCertificateHistory();
    }
    if (signers == null || signers.length == 0) return "";
    return AppUpdater.shortFingerprint(AppUpdater.sha256Hex(signers[0].toByteArray()));
  }

  // ---------------------------------------------------------------- install

  /** True when the user already allowed NextStop to open APK install screens. */
  static boolean canInstall(Context c) {
    if (Build.VERSION.SDK_INT < 26) return true;
    try {
      return c.getPackageManager().canRequestPackageInstalls();
    } catch (RuntimeException e) {
      return false;
    }
  }

  /** Opens Settings → Install unknown apps → NextStop (falls back to app details). */
  static boolean openInstallPermissionSettings(Context c) {
    String pkg = c.getPackageName();
    try {
      Intent i = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES);
      i.setData(Uri.parse("package:" + pkg));
      i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
      c.startActivity(i);
      return true;
    } catch (RuntimeException e) {
      try {
        Intent fallback = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
        fallback.setData(Uri.parse("package:" + pkg));
        fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        c.startActivity(fallback);
        return true;
      } catch (RuntimeException ignored) {
        return false;
      }
    }
  }

  /**
   * Opens the system APK install screen for the verified APK via ACTION_VIEW with a temporary
   * read grant on the app-private ContentProvider Uri. Returns false when no handler exists.
   */
  static boolean launchInstall(Context c, String fileName) {
    if (!UpdateProvider.isSafeName(fileName)) return false;
    File dir = UpdateProvider.updatesDir(c);
    if (AppUpdater.isSymlink(dir)) return false;
    File f = new File(dir, fileName);
    // v0.1.36 감사: 링크를 따라가지 않은 일반 파일만 설치 화면에 넘긴다.
    if (!AppUpdater.isRegularNoFollow(f)) return false;
    try {
      Uri uri = UpdateProvider.uriFor(fileName);
      Intent i = new Intent(Intent.ACTION_VIEW);
      i.setDataAndType(uri, AppUpdater.APK_MIME);
      i.addFlags(
          Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
      // v1.1.2: the same URI in ClipData keeps the read grant with OEM installers that copy the
      // clip.
      i.setClipData(ClipData.newRawUri("apk", uri));
      // v1.1.6: start the install screen directly and catch ActivityNotFoundException. Since
      // Android 11 (targetSdk 35 here) Intent.resolveActivity() is filtered by package
      // visibility, so it can return null for the system installer even though startActivity()
      // opens it fine (Android's own guidance: invoke the intent and handle the exception). The
      // old resolveActivity gate could refuse a working install with "no installer".
      c.startActivity(i);
      // Keep the pending entry (and the verified file) so the Settings card can reopen the
      // install screen if the user backs out of it.
      return true;
    } catch (android.content.ActivityNotFoundException e) {
      return false;
    } catch (RuntimeException e) {
      return false;
    }
  }
}
