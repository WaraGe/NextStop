// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.nextstop;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.graphics.drawable.Icon;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;
import java.security.SecureRandom;
import java.util.Locale;
import java.util.Map;

/**
 * NextStop 포그라운드 서비스.
 *
 * <ul>
 *   <li>iPhone 단축어용 로컬 HTTP 트리거 서버({@link TriggerServer}) 호스팅
 *   <li>하차 카운트다운({@link RideCountdown}) 진행 — 미리 알림/도착 이벤트를 1초마다 판정
 *   <li>선택 시 GPS 위치 수신(상태 표시용, v0.0.1)
 * </ul>
 *
 * 서버·카운트다운·GPS가 모두 꺼지면 서비스는 스스로 종료한다.
 */
public final class NextStopService extends Service {
  public static final int NOTI_FG = 4301;

  public static final String ACTION_SERVER_ON = "dev.warage.nextstop.action.SERVER_ON";
  public static final String ACTION_SERVER_OFF = "dev.warage.nextstop.action.SERVER_OFF";
  public static final String ACTION_TRIP_START = "dev.warage.nextstop.action.TRIP_START";
  public static final String ACTION_TRIP_PAUSE = "dev.warage.nextstop.action.TRIP_PAUSE";
  public static final String ACTION_TRIP_RESUME = "dev.warage.nextstop.action.TRIP_RESUME";
  public static final String ACTION_TRIP_CANCEL = "dev.warage.nextstop.action.TRIP_CANCEL";
  /** v0.0.5: 진행 중인 카운트다운을 ±1분/±2분 미세 조정(출발 지연·조기 도착 보정). */
  public static final String ACTION_TRIP_ADJUST = "dev.warage.nextstop.action.TRIP_ADJUST";
  /** v0.1.20: 알림 [도착 완료] 버튼 — 앱을 열지 않고 탑승을 사용자가 직접 끝낸다. */
  public static final String ACTION_TRIP_COMPLETE = "dev.warage.nextstop.action.TRIP_COMPLETE";
  /** v0.1.21: 하차 알림 [다시 타기] — 저장한 마지막 구간을 같은 설정으로 다시 시작한다. */
  public static final String ACTION_TRIP_AGAIN = "dev.warage.nextstop.action.TRIP_AGAIN";
  /** v0.1.21: 하차 알림 [확인] — 한 번 더 진동 예약을 취소하고 알림을 지운다. */
  public static final String ACTION_ALERT_ACK = "dev.warage.nextstop.action.ALERT_ACK";
  /** v0.1.22: 환승 대기 [탑승 확인] — 두 번째 구간 타이머를 시작한다(대기 시간은 평균에 들지 않는다). */
  public static final String ACTION_TRANSFER_BOARD = "dev.warage.nextstop.action.TRANSFER_BOARD";
  /** v0.1.22: 환승 대기 [환승 취소] — 환승 대기 상태를 버린다. */
  public static final String ACTION_TRANSFER_CANCEL = "dev.warage.nextstop.action.TRANSFER_CANCEL";
  public static final String ACTION_GPS_SYNC = "dev.warage.nextstop.action.GPS_SYNC";
  public static final String ACTION_SYNC = "dev.warage.nextstop.action.SYNC";

  public static final String EXTRA_LABEL = "label";
  public static final String EXTRA_SOURCE = "source";
  public static final String EXTRA_MESSAGE = "message";
  public static final String EXTRA_PAUSE_TEXT = "pause_text";
  public static final String EXTRA_PAUSE_RESULT = "pause_result";
  public static final String EXTRA_MINUTES = "minutes";
  public static final String EXTRA_STOPS = "stops";
  public static final String EXTRA_PRE_MODE = "pre_mode";
  public static final String EXTRA_PRE_VALUE = "pre_value";
  /** v0.0.5: 카운트다운 보정량(분, 양수=지연 연장 / 음수=조기 도착 단축). */
  public static final String EXTRA_ADJUST_MINUTES = "adjust_minutes";
  /** v0.1.22: 진행 중인 탑승 구간(노선 id·승차역·하차역) — 마지막 탑승 보정 프리셋 비교용. */
  public static final String EXTRA_SEG_LINE = "seg_line";
  public static final String EXTRA_SEG_FROM = "seg_from";
  public static final String EXTRA_SEG_TO = "seg_to";
  /** v0.1.22: [다시 타기] 지연 보정 프리셋(분, ±60). */
  public static final String EXTRA_ADJUST_PRESET = "adjust_preset_min";
  /** v0.1.22: 첫 구간이 끝나면 '환승 대기'로 이어 탈 두 번째 구간(노선 id·승차역·하차역). */
  public static final String EXTRA_NEXT_LINE = "next_line";
  public static final String EXTRA_NEXT_FROM = "next_from";
  public static final String EXTRA_NEXT_TO = "next_to";
  /** v0.1.24: 3구간 연결 — 두 번째 구간 뒤에 이어 탈 세 번째 구간(노선 id·승차역·하차역). */
  public static final String EXTRA_AFTER_LINE = "after_line";
  public static final String EXTRA_AFTER_FROM = "after_from";
  public static final String EXTRA_AFTER_TO = "after_to";
  /** v0.1.20: 알림 액션 버튼에서 들어온 요청 표시 — 같은 버튼 중복 탭을 한 번만 반영한다. */
  public static final String EXTRA_FROM_NOTIFICATION = "from_notification";
  /** v0.1.20: 알림 [+5분 연장] 버튼이 더하는 분. */
  public static final int NOTIFY_EXTEND_MINUTES = 5;
  /** v0.1.20: 알림 [+5분 연장] 중복 탭 무시 창(ms). */
  private static final long NOTIFY_ADJUST_DEBOUNCE_MS = 800L;

  public static final String BROADCAST_STATE = "dev.warage.nextstop.STATE_CHANGED";
  public static final String BROADCAST_ALIGHT = "dev.warage.nextstop.ALIGHT";
  public static final String BROADCAST_PRE = "dev.warage.nextstop.PRE_ALERT";

  // ---- 프로세스 내 공유 상태(UI가 읽는다) ----
  private static volatile boolean running;
  private static volatile boolean serverOn;
  private static volatile int boundPort = -1;
  private static volatile RideCountdown trip;
  private static volatile String tripLabel = "";
  private static volatile String tripWhenText = "";
  private static volatile long tripTotalMs = 0L;
  /** v0.1.16: 환승역 알림 — 고른 환승역 이름과 울릴 남은 정거장 기준(0이면 없음), 이미 울렸는지. */
  private static volatile String transferStation = "";
  private static volatile int transferStopsLeft = 0;
  private static volatile boolean transferFired = false;
  /** v0.1.22: 환승 대기 중인 다음 구간(없으면 null) — [탑승 확인] 전까지 두 번째 타이머를 시작하지 않는다. */
  private static volatile TransferLink.Segment transferWait;
  /** v0.1.23: 환승 대기 시작 시각(벽시계 ms) — 경과 시간 표시·재시작 복원에 쓴다(대기 시간은 실측 평균 제외). */
  private static volatile long transferWaitAt = 0L;
  /** v0.1.24: 3구간 연결 — 환승 대기 뒤에 이어질 세 번째 구간(없으면 null). */
  private static volatile TransferLink.Segment transferAfter;
  /** v0.1.24: 지금 환승 대기가 연결의 몇 번째 구간인지(2 또는 3). */
  private static volatile int transferOrder = 2;
  /** v0.1.22: 진행 중인 첫 구간이 끝나면 환승 대기로 넘길 다음 구간(없으면 null). */
  private static volatile TransferLink.Segment pendingNext;
  /** v0.1.24: 진행 중인 구간 뒤에 환승 대기로 넘길 세 번째 구간(3구간 연결의 마지막, 없으면 null). */
  private static volatile TransferLink.Segment pendingAfter;
  /** v0.1.24: 예정된 환승 대기가 연결의 몇 번째 구간인지(2 또는 3). */
  private static volatile int pendingOrder = 0;
  /** v0.1.22: 진행 중인 탑승의 구간(노선 id·승차역·하차역) — [다시 타기] 보정 프리셋 저장용. */
  private static volatile String tripLineId = "";
  private static volatile String tripFrom = "";
  private static volatile String tripTo = "";
  private static volatile String gpsFix = "";
  private static volatile long gpsFixAt = 0L;
  private static volatile boolean gpsListening = false;
  /** v0.0.2: 마지막 서버 시작 실패 사유(성공·중지 시 빈 문자열). */
  private static volatile String serverError = "";

  private Handler handler;
  private TriggerServer server;
  private LocationManager locationManager;
  private LocationListener locationListener;
  private boolean tickerScheduled;
  /** v0.0.5: 마지막 onStartCommand의 startId. stopSelf(startId)에 써서 도착 직후 새 출발을 끄지 않는다. */
  private int lastStartId = -1;
  /** v0.1.20: 알림 [+5분 연장] 버튼이 마지막으로 반영된 단조 시각(중복 탭 방어). */
  private long lastNotifyAdjustAt = -100000L;
  /** v0.0.7: onDestroy 뒤 서버 스레드가 늦게 부른 콜백이 파괴된 서비스에서 알림을 울리지 않게 한다. */
  private volatile boolean destroyed;

  // ---------------------------------------------------------------- static UI helpers

  public static boolean isRunning() { return running; }
  public static boolean isServerOn() { return serverOn; }
  public static int serverPort() { return boundPort; }
  public static boolean tripActive() { return trip != null; }
  /** v0.1.22: 첫 구간이 끝나 [탑승 확인]을 기다리는 환승 대기 상태인지. */
  public static boolean transferWaiting() { return transferWait != null; }
  /** v0.1.22: 환승 대기 중인 다음 구간(없으면 null). */
  public static TransferLink.Segment transferNext() { return transferWait; }
  /** v0.1.23: 환승 대기 시작 시각(벽시계 ms, 모르면 0). */
  public static long transferWaitStartedAt() { return transferWaitAt; }
  /** v0.1.24: 환승 대기 뒤에 이어질 세 번째 구간(없으면 null). */
  public static TransferLink.Segment transferAfterNext() { return transferAfter; }
  /** v0.1.24: 지금 환승 대기가 연결의 몇 번째 구간인지(2 또는 3). */
  public static int transferOrder() { return transferOrder; }

  /** v0.1.23: 환승 대기 상태를 설정에 저장한다 — Activity·서비스 프로세스가 재시작돼도 카드가 남는다. */
  private static void saveTransferWait(Context c, TransferLink.Segment s, long startedAtMs) {
    try {
      // v0.1.24: 3구간 연결이면 이어질 세 번째 구간과 순번까지 함께 저장한다.
      String raw = TransferLink.encodeWait(s, startedAtMs, transferAfter, transferOrder);
      if (raw.isEmpty()) prefs(c).edit().remove(AlightSettings.KEY_TRANSFER_WAIT).apply();
      else prefs(c).edit().putString(AlightSettings.KEY_TRANSFER_WAIT, raw).apply();
    } catch (RuntimeException ignored) {
    }
  }

  /** v0.1.23: 저장해 둔 환승 대기 상태를 지운다. */
  private static void clearTransferWaitSaved(Context c) {
    try {
      prefs(c).edit().remove(AlightSettings.KEY_TRANSFER_WAIT).apply();
    } catch (RuntimeException ignored) {
    }
  }

  /**
   * v0.1.23: 저장해 둔 환승 대기 상태를 메모리로 복원한다(서비스·Activity 재시작 뒤). 아직 대기가
   * 없고, 저장값이 유효하며, 6시간이 지나지 않은 경우에만 살린다. 깨진 값·오래된 값은 지운다.
   */
  public static void restoreTransferWait(Context c) {
    // v0.1.24 감사: 이미 탑승이 진행 중이면 지난 환승 대기 저장값을 되살리지 않는다.
    if (c == null || transferWait != null || trip != null) return;
    // v0.1.36 감사: 손상된 설정 prefs에서 getAll()이 던져도 서비스 복원이 죽지 않게 한다.
    String raw = AlightSettings.prefText(safeAll(c).get(AlightSettings.KEY_TRANSFER_WAIT));
    if (raw == null || raw.trim().isEmpty()) return;
    TransferLink.Wait w = TransferLink.decodeWait(raw);
    long now = System.currentTimeMillis();
    if (w == null || TransferLink.waitExpired(w.startedAtMs, now)) {
      clearTransferWaitSaved(c);
      return;
    }
    transferWait = w.segment;
    transferWaitAt = w.startedAtMs;
    // v0.1.24: 3구간 연결이면 이어질 세 번째 구간과 순번도 되살린다.
    transferAfter = w.after;
    transferOrder = w.order;
    // v0.1.26 감사: 저장된 시작 시각이 지금보다 미래면(시계 역행·손상) 지금으로 당겨 경과 시간과
    // 6시간 만료가 정상 동작하게 하고 고친 값을 다시 저장한다.
    long fixed = TransferLink.normalizeWaitStart(transferWaitAt, now);
    if (fixed != transferWaitAt) {
      transferWaitAt = fixed;
      saveTransferWait(c, transferWait, fixed);
    }
  }

  /**
   * v0.1.26 감사: Activity가 저장된 환승 대기를 복원했는데 서비스가 없으면(프로세스 재시작 뒤)
   * 서비스를 깨워 상시 알림([탑승 확인]·[환승 취소]·경과 시간 30초 갱신)을 이어 준다.
   */
  public static void resumeTransferWait(Context c) {
    if (c == null || transferWait == null || trip != null || running) return;
    try {
      launch(c, new Intent(ACTION_SYNC));
    } catch (RuntimeException ignored) {
    }
  }
  public static String serverError() { return serverError == null ? "" : serverError; }
  public static String tripLabel() { return tripLabel; }
  public static long tripTotalMs() { return tripTotalMs; }
  public static String gpsFixText() { return gpsFix; }
  public static long gpsFixAt() { return gpsFixAt; }
  public static boolean gpsListening() { return gpsListening; }

  public static boolean tripPaused() {
    RideCountdown t = trip;
    return t != null && t.isStarted() && !t.isRunning() && !t.isAlighted() && !t.isCancelled();
  }

  public static long tripRemainingMs() {
    RideCountdown t = trip;
    return t == null ? 0L : t.remainingMs(SystemClock.elapsedRealtime());
  }

  /** v0.1.3: 진행 중인 카운트다운에 지금까지 적용된 시간 보정(ms, 양수=연장 / 음수=단축). 없으면 0. */
  public static long tripAdjustMs() {
    RideCountdown t = trip;
    return t == null ? 0L : t.adjustMs();
  }

  public static int tripRemainingStops() {
    RideCountdown t = trip;
    return t == null ? 0 : t.remainingStops(SystemClock.elapsedRealtime());
  }

  public static int tripTotalStops() {
    RideCountdown t = trip;
    return t == null ? 0 : t.totalStops();
  }

  public static String tripPreText() {
    RideCountdown t = trip;
    if (t == null) return "";
    // v0.1.17: 시간 비례 추정 정거장은 '시간 기준 약 N정거장 전'으로 정직하게 표기한다.
    return StopEstimate.preAlertLabel(t.mode(), t.preValue(), t.totalStops());
  }

  /** v0.1.16: 진행 중인 탑승의 미리 알림 모드·값과 이미 울렸는지(공유 문구의 미리 알림 시각 계산용). */
  public static int tripPreMode() {
    RideCountdown t = trip;
    return t == null ? RideCountdown.MODE_STOPS : t.mode();
  }

  public static int tripPreValue() {
    RideCountdown t = trip;
    return t == null ? 0 : t.preValue();
  }

  public static boolean tripPreAlertFired() {
    RideCountdown t = trip;
    return t != null && t.preAlertFired();
  }

  /** v0.1.16: 지금 설정된 환승역 알림 — 역 이름(없으면 ""), 남은 정거장 기준, 이미 울렸는지. */
  public static String transferStation() {
    return transferStation == null ? "" : transferStation;
  }

  public static int transferStopsLeft() {
    return transferStopsLeft;
  }

  public static boolean transferAlertFired() {
    return transferFired;
  }

  /**
   * v0.1.16: 탑승 중인 카운트다운에 환승역 알림을 설정한다({@code stopsLeft <= 0}이면 해제).
   * 진행 중인 탑승이 없으면 아무것도 하지 않는다. 다음 틱부터 남은 정거장을 판정해 한 번 울린다.
   */
  public static void setTransferAlert(String station, int stopsLeft) {
    if (trip == null) return;
    if (stopsLeft <= 0 || station == null || station.trim().isEmpty()) {
      transferStation = "";
      transferStopsLeft = 0;
      transferFired = false;
      return;
    }
    transferStation = station.trim();
    transferStopsLeft = Math.min(600, stopsLeft);
    transferFired = false;
  }

  private static void resetTransferAlert() {
    transferStation = "";
    transferStopsLeft = 0;
    transferFired = false;
  }

  /** mm:ss 형태의 남은 시간. */
  public static String formatClock(long ms) {
    long total = Math.max(0L, ms) / 1000L;
    long m = total / 60L;
    long s = total % 60L;
    return String.format(Locale.US, "%02d:%02d", m, s);
  }

  /** GPS 프로바이더(하드웨어) 존재 여부. OPD2515처럼 GPS가 없는 기기는 false. */
  public static boolean hasGpsProvider(Context c) {
    try {
      if (!c.getPackageManager().hasSystemFeature(PackageManager.FEATURE_LOCATION_GPS)) return false;
      LocationManager lm = (LocationManager) c.getSystemService(Context.LOCATION_SERVICE);
      if (lm == null) return false;
      java.util.List<String> providers = lm.getAllProviders();
      return providers != null && providers.contains(LocationManager.GPS_PROVIDER);
    } catch (RuntimeException e) {
      return false;
    }
  }

  public static GpsSupport.Status computeGpsStatus(Context c) {
    boolean provider = hasGpsProvider(c);
    boolean enabled = false;
    if (provider) {
      try {
        LocationManager lm = (LocationManager) c.getSystemService(Context.LOCATION_SERVICE);
        enabled = lm != null && lm.isProviderEnabled(LocationManager.GPS_PROVIDER);
      } catch (RuntimeException e) {
        enabled = false;
      }
    }
    boolean perm =
        c.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    return GpsSupport.evaluate(provider, enabled, perm);
  }

  // ---------------------------------------------------------------- static commands

  private static SharedPreferences prefs(Context c) {
    return c.getApplicationContext().getSharedPreferences(AlightSettings.PREFS, Context.MODE_PRIVATE);
  }

  /**
   * v0.1.14: 최근 하차 기록 저장소 — MainActivity의 rideBook()과 같은 SharedPreferences("rides")를 읽고 쓴다.
   * 하차 알림은 화면이 꺼져 있거나 앱이 백그라운드일 때도 울리므로, 기록도 서비스에서 남겨
   * 화면 브로드캐스트를 놓쳐도 빠지지 않는다.
   */
  private static final String PREFS_RIDES = "rides";

  private RideBook rideBookForHistory() {
    return new RideBook(new RideBook.Storage() {
      @Override
      public String get(String key) {
        // v0.1.36 감사: 손상된 rides prefs의 getAll() 예외를 하차 알림 기록 경로가 흡수한다.
        try {
          SharedPreferences p = getSharedPreferences(PREFS_RIDES, Context.MODE_PRIVATE);
          Map<String, ?> all = p.getAll();
          Object v = all == null ? null : all.get(key);
          return v == null ? null : String.valueOf(v);
        } catch (RuntimeException e) {
          return null;
        }
      }

      @Override
      public void put(String key, String value) {
        // v0.1.37 감사: 하차 기록 쓰기가 손상된 rides prefs의 edit() 예외로 알림 경로를 죽이지 않게 흡수한다.
        try {
          getSharedPreferences(PREFS_RIDES, Context.MODE_PRIVATE).edit().putString(key, value).apply();
        } catch (RuntimeException ignored) {
        }
      }
    });
  }

  /**
   * v0.1.36 감사 (v0.1.32 감사 연장): 설정 prefs의 getAll() 스냅샷을 try/catch로 감싼다 —
   * 손상된 prefs 파일이 getAll()에서 RuntimeException을 던져도 서비스·진단·알림 경로가 죽지
   * 않고 기본값으로 동작한다(NextStopService의 prefText·ensureToken·portOf·restoreTransferWait·
   * restartLastTripInternal·boardTransferInternal·hasLastTrip 공용).
   */
  private static Map<String, ?> safeAll(Context c) {
    try {
      Map<String, ?> all = prefs(c).getAll();
      return all == null ? java.util.Collections.<String, Object>emptyMap() : all;
    } catch (RuntimeException e) {
      return java.util.Collections.<String, Object>emptyMap();
    }
  }

  /** v0.1.1: 설정값을 getAll()로 읽어 저장 타입이 어긋나도 ClassCastException이 나지 않게 한다. */
  private static String prefText(Context c, String key) {
    return AlightSettings.prefText(safeAll(c).get(key));
  }

  /** 설치당 한 번 만드는 32자리 16진 트리거 토큰. */
  public static String ensureToken(Context c) {
    SharedPreferences p = prefs(c);
    String token = AlightSettings.prefText(safeAll(c).get(AlightSettings.KEY_TOKEN));
    if (AlightSettings.isTokenFormat(token)) return token;
    byte[] raw = new byte[16];
    new SecureRandom().nextBytes(raw);
    StringBuilder sb = new StringBuilder(32);
    for (byte b : raw) {
      sb.append(Character.forDigit((b >> 4) & 0xf, 16));
      sb.append(Character.forDigit(b & 0xf, 16));
    }
    token = sb.toString();
    try {
      p.edit().putString(AlightSettings.KEY_TOKEN, token).apply();
    } catch (RuntimeException ignored) {
    }
    return token;
  }

  public static void regenerateToken(Context c) {
    // v0.1.37 감사: 손상된 설정 prefs에서 edit()가 예외를 던져도 토큰 재생성이 죽지 않는다(ensureToken이 새 토큰을 만든다).
    try {
      prefs(c).edit().remove(AlightSettings.KEY_TOKEN).apply();
    } catch (RuntimeException ignored) {
    }
    ensureToken(c);
  }

  public static int portOf(Context c) {
    Object v = safeAll(c).get(AlightSettings.KEY_PORT);
    return AlightSettings.portOrDefault(v == null ? null : String.valueOf(v));
  }

  public static boolean serverWanted(Context c) {
    return AlightSettings.parseBool(prefText(c, AlightSettings.KEY_SERVER_WANTED), false);
  }

  public static boolean gpsWanted(Context c) {
    return AlightSettings.parseBool(prefText(c, AlightSettings.KEY_GPS), AlightSettings.DEFAULT_GPS);
  }

  private static void launch(Context c, Intent i) {
    i.setClass(c.getApplicationContext(), NextStopService.class);
    if (Build.VERSION.SDK_INT >= 26) c.getApplicationContext().startForegroundService(i);
    else c.getApplicationContext().startService(i);
  }

  public static void startServer(Context c) {
    // v0.1.37 감사: 설정 prefs 쓰기 실패(손상 파일·디스크 오류)로 서버 시작 요청이 던져지지 않게 한다.
    try {
      prefs(c).edit().putString(AlightSettings.KEY_SERVER_WANTED, AlightSettings.storeBool(true)).apply();
    } catch (RuntimeException ignored) {
    }
    launch(c, new Intent(ACTION_SERVER_ON));
  }

  /**
   * v0.0.2: 포트·토큰이 바뀌었을 때 서비스를 내렸다 다시 깨우는 대신, 한 번의 ACTION_SERVER_ON으로
   * 옛 서버를 내리고 새 포트/토큰으로 다시 바인딩하게 한다. 예전의 "중지 → 300ms 뒤 시작" 방식은
   * stopSelf()로 서비스가 파괴되는 사이에 새 시작 요청이 겹치면 서버가 꺼진 채로 남을 수 있었다.
   */
  public static void restartServer(Context c) {
    try {
      prefs(c).edit().putString(AlightSettings.KEY_SERVER_WANTED, AlightSettings.storeBool(true)).apply();
    } catch (RuntimeException ignored) {
    }
    launch(c, new Intent(ACTION_SERVER_ON));
  }

  public static void stopServer(Context c) {
    try {
      prefs(c).edit().putString(AlightSettings.KEY_SERVER_WANTED, AlightSettings.storeBool(false)).apply();
    } catch (RuntimeException ignored) {
    }
    if (!running) return;
    try {
      launch(c, new Intent(ACTION_SERVER_OFF));
    } catch (RuntimeException ignored) {
    }
  }

  public static void startTrip(Context c, String label, int minutes, int stops, int preMode, int preValue) {
    startTrip(c, label, minutes, stops, preMode, preValue, "", "", "", 0, "", "", "");
  }

  /**
   * v0.1.22: 구간·지연 보정 프리셋·환승 다음 구간까지 함께 넘기는 탑승 시작.
   *
   * @param segLineId/segFrom/segTo 진행 중인 구간(지하철 구간이 아니면 빈 값)
   * @param presetAdjustMinutes 지난 탑승의 ±분 보정 프리셋(0이면 없음, ±60 밖은 0으로 무시)
   * @param nextLineId/nextFrom/nextTo 첫 구간이 끝나면 '환승 대기'로 이어 탈 두 번째 구간(없으면 빈 값)
   */
  public static void startTrip(
      Context c, String label, int minutes, int stops, int preMode, int preValue,
      String segLineId, String segFrom, String segTo, int presetAdjustMinutes,
      String nextLineId, String nextFrom, String nextTo) {
    startTrip(
        c, label, minutes, stops, preMode, preValue, segLineId, segFrom, segTo, presetAdjustMinutes,
        nextLineId, nextFrom, nextTo, "", "", "");
  }

  /**
   * v0.1.24: 3구간(환승 2회) 연결까지 함께 넘기는 탑승 시작 — {@code afterLineId·afterFrom·afterTo}는
   * 두 번째 구간이 끝난 뒤 이어 탈 세 번째 구간(없으면 빈 값).
   */
  public static void startTrip(
      Context c, String label, int minutes, int stops, int preMode, int preValue,
      String segLineId, String segFrom, String segTo, int presetAdjustMinutes,
      String nextLineId, String nextFrom, String nextTo,
      String afterLineId, String afterFrom, String afterTo) {
    Intent i = new Intent(ACTION_TRIP_START);
    i.putExtra(EXTRA_LABEL, label);
    i.putExtra(EXTRA_MINUTES, Math.max(1, Math.min(600, minutes)));
    // v0.1.22 감사: 외부 Intent로 들어온 정거장 수도 상한(600)을 둔다.
    i.putExtra(EXTRA_STOPS, Math.max(0, Math.min(600, stops)));
    i.putExtra(EXTRA_PRE_MODE, preMode);
    i.putExtra(EXTRA_PRE_VALUE, preValue);
    i.putExtra(EXTRA_SEG_LINE, segLineId == null ? "" : segLineId);
    i.putExtra(EXTRA_SEG_FROM, segFrom == null ? "" : segFrom);
    i.putExtra(EXTRA_SEG_TO, segTo == null ? "" : segTo);
    i.putExtra(EXTRA_ADJUST_PRESET, RideRestart.normalizeAdjust(presetAdjustMinutes));
    i.putExtra(EXTRA_NEXT_LINE, nextLineId == null ? "" : nextLineId);
    i.putExtra(EXTRA_NEXT_FROM, nextFrom == null ? "" : nextFrom);
    i.putExtra(EXTRA_NEXT_TO, nextTo == null ? "" : nextTo);
    i.putExtra(EXTRA_AFTER_LINE, afterLineId == null ? "" : afterLineId);
    i.putExtra(EXTRA_AFTER_FROM, afterFrom == null ? "" : afterFrom);
    i.putExtra(EXTRA_AFTER_TO, afterTo == null ? "" : afterTo);
    launch(c, i);
  }

  /**
   * v0.0.4: 진행 중인 카운트다운이 없으면(trip == null) 서비스를 깨우지 않는다. 예전에는 도착 직후
   * [일시정지]·[취소]를 누르면 할 일이 없는데도 포그라운드 서비스를 새로 시작해 "NextStop 준비됨"
   * 알림을 띄우다 곧바로 스스로 종료했다.
   */
  public static void pauseTrip(Context c) {
    if (trip == null) return;
    launch(c, new Intent(ACTION_TRIP_PAUSE));
  }

  public static void resumeTrip(Context c) {
    if (trip == null) return;
    launch(c, new Intent(ACTION_TRIP_RESUME));
  }

  public static void cancelTrip(Context c) {
    if (trip == null) return;
    launch(c, new Intent(ACTION_TRIP_CANCEL));
  }

  /**
   * v0.1.20: 알림 [도착 완료] — 진행 중인 탑승이 있을 때만 서비스를 깨워 탑승을 끝내고 기록을 남긴다.
   * 이미 끝난 탑승이면(알림 버튼 중복 탭·오래된 알림) 아무 일도 하지 않는다.
   */
  public static void completeTrip(Context c) {
    if (trip == null) return;
    launch(c, new Intent(ACTION_TRIP_COMPLETE));
  }

  /**
   * v0.1.22: 환승 대기 [탑승 확인] — 두 번째 구간 타이머를 시작한다. 환승 대기 중이 아니거나
   * 다른 탑승이 이미 진행 중이면 아무 일도 하지 않는다(오래된 알림의 늦은 탭 방어).
   */
  public static void boardTransfer(Context c) {
    if (transferWait == null || trip != null) return;
    launch(c, new Intent(ACTION_TRANSFER_BOARD));
  }

  /** v0.1.22: 환승 대기 [환승 취소] — 환승 대기 상태를 버린다. */
  public static void cancelTransfer(Context c) {
    if (transferWait == null) return;
    launch(c, new Intent(ACTION_TRANSFER_CANCEL));
  }

  /**
   * v0.0.5: 진행 중인 카운트다운의 남은 시간을 {@code deltaMinutes}분만큼 미세 조정한다(음수=단축).
   * 진행 중인 카운트다운이 없으면 서비스를 깨우지 않는다. 보정 범위는 서비스에서 ±30분으로 제한한다.
   */
  public static void adjustTrip(Context c, int deltaMinutes) {
    if (trip == null) return;
    int d = Math.max(-30, Math.min(30, deltaMinutes));
    if (d == 0) return;
    Intent i = new Intent(ACTION_TRIP_ADJUST);
    i.putExtra(EXTRA_ADJUST_MINUTES, d);
    launch(c, i);
  }

  /** GPS 설정 변경을 서비스에 반영한다(켜져 있으면 서비스도 시작). */
  public static void syncGps(Context c) {
    boolean wanted = gpsWanted(c);
    if (wanted) launch(c, new Intent(ACTION_GPS_SYNC));
    else if (running) {
      try {
        launch(c, new Intent(ACTION_GPS_SYNC));
      } catch (RuntimeException ignored) {
      }
    }
  }

  // ---------------------------------------------------------------- lifecycle

  @Override
  public void onCreate() {
    super.onCreate();
    running = true;
    handler = new Handler(Looper.getMainLooper());
    AlightRunner.ensureChannels(this);
    ensureToken(this);
    // v0.1.23: 프로세스가 재시작돼도 저장해 둔 환승 대기(다음 구간·시작 시각)를 되살린다.
    restoreTransferWait(this);
  }

  @Override
  public int onStartCommand(Intent intent, int flags, int startId) {
    lastStartId = startId;
    AlightRunner.ensureChannels(this);
    // 포그라운드 서비스는 onStartCommand 안에서 즉시 알림을 걸어야 한다(Android 8+).
    promote();
    String action = intent == null ? null : intent.getAction();
    if (ACTION_SERVER_ON.equals(action)) {
      startServerInternal();
    } else if (ACTION_SERVER_OFF.equals(action)) {
      stopServerInternal();
    } else if (ACTION_TRIP_START.equals(action)) {
      int minutes = intent.getIntExtra(EXTRA_MINUTES, 10);
      int stops = intent.getIntExtra(EXTRA_STOPS, 0);
      int preMode = AlightSettings.normalizePreMode(intent.getIntExtra(EXTRA_PRE_MODE, AlightSettings.DEFAULT_PRE_MODE));
      // v0.1.2: preAlertPlan의 결과(1분 구간 = 0 · 미리 알림 없음)를 서비스 입구에서 1로 되돌리지 않는다.
      int preValue = AlightSettings.normalizePlanValue(preMode, intent.getIntExtra(EXTRA_PRE_VALUE, AlightSettings.DEFAULT_PRE_VALUE));
      if (preMode == RideCountdown.MODE_STOPS && stops <= 0) {
        // 정거장 수를 모르면 분 단위 미리 알림으로 대체(값은 분으로 해석).
        // v0.1.17: 정거장 모드의 1~2 클램프를 먼저 적용해 외부 Intent의 분 값을 2로 꺾지 않고
        // 분 모드(0~30)로 다시 해석한다.
        preValue = AlightSettings.normalizePlanValue(
            RideCountdown.MODE_MINUTES, intent.getIntExtra(EXTRA_PRE_VALUE, AlightSettings.DEFAULT_PRE_VALUE));
        preMode = RideCountdown.MODE_MINUTES;
      }
      startTripInternal(
          intent.getStringExtra(EXTRA_LABEL), minutes, stops, preMode, preValue,
          intent.getStringExtra(EXTRA_SEG_LINE), intent.getStringExtra(EXTRA_SEG_FROM),
          intent.getStringExtra(EXTRA_SEG_TO), intent.getIntExtra(EXTRA_ADJUST_PRESET, 0),
          intent.getStringExtra(EXTRA_NEXT_LINE), intent.getStringExtra(EXTRA_NEXT_FROM),
          intent.getStringExtra(EXTRA_NEXT_TO),
          intent.getStringExtra(EXTRA_AFTER_LINE), intent.getStringExtra(EXTRA_AFTER_FROM),
          intent.getStringExtra(EXTRA_AFTER_TO), 2);
    } else if (ACTION_TRIP_PAUSE.equals(action)) {
      if (trip != null) trip.pause(SystemClock.elapsedRealtime());
      broadcastState();
      updateNotification();
    } else if (ACTION_TRIP_RESUME.equals(action)) {
      if (trip != null) trip.resume(SystemClock.elapsedRealtime());
      broadcastState();
      updateNotification();
    } else if (ACTION_TRIP_CANCEL.equals(action)) {
      if (trip != null) trip.cancel();
      trip = null;
      tripLabel = "";
      tripWhenText = "";
      tripTotalMs = 0L;
      tripLineId = "";
      tripFrom = "";
      tripTo = "";
      // v0.1.22: 탑승을 취소하면 예정된 환승·환승 대기도 버린다(끝난 구간의 알림이 재발하지 않는다).
      transferWait = null;
      pendingNext = null;
      transferWaitAt = 0L;
      clearTransferWaitSaved(this);
      // v0.1.24: 3구간 연결의 남은 구간·순번도 버린다.
      transferAfter = null;
      pendingAfter = null;
      transferOrder = 2;
      pendingOrder = 0;
      resetTransferAlert();
      // v0.1.14: 알림을 취소하면 진행 중인 탑승의 시작 정보를 버린다(나중에 울린 다른 알림이 이 탑승으로 기록되지 않게).
      try {
        rideBookForHistory().cancelPendingRide();
      } catch (RuntimeException ignored) {
      }
      // v0.1.9: 카운트다운을 취소하면 이미 떠 있던 미리 알림·하차 알림도 알림창에서 지운다.
      AlightRunner.clearNotifications(this);
      broadcastState();
      updateNotification();
    } else if (ACTION_TRIP_COMPLETE.equals(action)) {
      completeTripInternal();
    } else if (ACTION_TRIP_AGAIN.equals(action)) {
      // v0.1.21: 하차 알림 [다시 타기] — 진행 중인 다른 탑승이 있으면 덮어쓰지 않는다.
      restartLastTripInternal();
    } else if (ACTION_TRANSFER_BOARD.equals(action)) {
      // v0.1.22: 환승 대기 [탑승 확인] — 두 번째 타이머를 시작한다(대기 시간은 평균에 들지 않는다).
      boardTransferInternal();
    } else if (ACTION_TRANSFER_CANCEL.equals(action)) {
      // v0.1.22: 환승 대기 [환승 취소] — 대기 상태를 버린다.
      if (transferWait != null) {
        transferWait = null;
        transferWaitAt = 0L;
        transferAfter = null;
        transferOrder = 2;
        clearTransferWaitSaved(this);
        broadcastState();
        updateNotification();
      }
    } else if (ACTION_ALERT_ACK.equals(action)) {
      // v0.1.21: 하차 알림 [확인] — 미확인 재진동 예약을 폐기하고 알림창을 비운다.
      AlightRunner.acknowledgeAlert(this);
      broadcastState();
    } else if (ACTION_TRIP_ADJUST.equals(action)) {
      // v0.1.20: 알림 [+5분 연장] 버튼은 800ms 안의 중복 탭을 한 번만 반영한다(종료된 탑승이면 무시).
      boolean fromNotification = intent.getBooleanExtra(EXTRA_FROM_NOTIFICATION, false);
      long now = SystemClock.elapsedRealtime();
      boolean duplicateTap = fromNotification && now - lastNotifyAdjustAt < NOTIFY_ADJUST_DEBOUNCE_MS;
      if (trip != null && !duplicateTap) {
        int d = Math.max(-30, Math.min(30, intent.getIntExtra(EXTRA_ADJUST_MINUTES, 0)));
        if (d != 0) {
          trip.adjust(now, d * 60000L);
          if (fromNotification) lastNotifyAdjustAt = now;
          // v0.1.22: 이번 탑승의 누적 보정을 [다시 타기] 지연 보정 프리셋으로 저장한다.
          updateLastTripAdjust();
        }
      }
      broadcastState();
      updateNotification();
    } else if (ACTION_GPS_SYNC.equals(action)) {
      applyGps();
    } else {
      // ACTION_SYNC: 저장된 서버 의사에 맞춰 서버만 맞춘다.
      if (serverWanted(this) && !serverOn) startServerInternal();
      applyGps();
    }
    if (action != null && !ACTION_SERVER_OFF.equals(action) && !ACTION_TRIP_CANCEL.equals(action)) {
      // 서버 의사가 꺼져 있어도 트립이 끝났을 수 있으니 정리 기회를 준다.
    }
    // v0.1.24: 재시작 뒤 되여온 환승 대기도 경과 시간 알림을 30초마다 갱신한다.
    if (transferWait != null && trip == null) scheduleWaitTicker();
    maybeStopSelf();
    return START_NOT_STICKY;
  }

  @Override
  public void onDestroy() {
    destroyed = true;
    trip = null;
    tripLabel = "";
    tripWhenText = "";
    tripTotalMs = 0L;
    tripLineId = "";
    tripFrom = "";
    tripTo = "";
    transferWait = null;
    pendingNext = null;
    transferWaitAt = 0L;
    clearTransferWaitSaved(this);
    resetTransferAlert();
    stopServerInternal();
    // v0.1.24: 3구간 연결의 남은 구간·순번도 버린다.
    transferAfter = null;
    pendingAfter = null;
    transferOrder = 2;
    pendingOrder = 0;
    stopGps();
    Handler h = handler;
    if (h != null) h.removeCallbacksAndMessages(null);
    handler = null;
    tickerScheduled = false;
    running = false;
    broadcastState();
    super.onDestroy();
  }

  @Override
  public IBinder onBind(Intent intent) {
    return null;
  }

  // ---------------------------------------------------------------- trip

  private void startTripInternal(String label, int minutes, int stops, int preMode, int preValue) {
    startTripInternal(label, minutes, stops, preMode, preValue, "", "", "", 0, "", "", "", "", "", "", 0);
  }

  /**
   * v0.1.22: 탑승 시작 — 구간([segLineId·segFrom·segTo])·지연 보정 프리셋(presetAdjustMinutes)·
   * 환승 다음 구간(nextLine·nextFrom·nextTo)까지 함께 받는다.
   * v0.1.24: 3구간 연결의 세 번째 구간(afterLine·afterFrom·afterTo)과 다음 환승 대기 순번(nextOrder)까지 받는다.
   *
   * <p>새 탑승을 시작하면 지난 환승 대기·예정된 환승은 버리고, 지난 탑승의 보정 프리셋은 이번 탑승의
   * 시작 보정으로만 적용한다(RideCountdown.adjust가 ±60분·남은 시간 안에서 다시 제한한다).
   */
  private void startTripInternal(
      String label, int minutes, int stops, int preMode, int preValue,
      String segLineId, String segFrom, String segTo, int presetAdjustMinutes,
      String nextLineId, String nextFrom, String nextTo,
      String afterLineId, String afterFrom, String afterTo, int nextOrder) {
    if (trip != null) trip.cancel();
    resetTransferAlert();
    // v0.1.22: 새 탑승·[다시 타기]를 시작하면 지난 환승 대기와 예정된 환승은 버린다.
    transferWait = null;
    pendingNext = null;
    // v0.1.9: 새 출발을 시작하면 지난 탑승의 미리 알림·하차 알림이 알림창에 남아 있지 않게 지운다.
    AlightRunner.clearNotifications(this);
    // v0.1.23: 저장해 둔 환승 대기와 시작 시각도 함께 지운다.
    transferWaitAt = 0L;
    clearTransferWaitSaved(this);
    // v0.1.24: 3구간 연결의 남은 구간·순번도 새 탑승과 함께 초기화한다.
    transferAfter = null;
    pendingAfter = null;
    transferOrder = 2;
    pendingOrder = 0;
    // v0.0.6: startTrip()의 1~600분 상한을 서비스 진입부에서도 똑같이 적용한다(외부 Intent로 들어온
    // 비정상 minutes가 그대로 카운트다운·알림 표기를 넘치게 하지 않게).
    int safeMinutes = Math.max(1, Math.min(600, minutes));
    // v0.1.22 감사: 정거장 수도 0~600으로 제한한다(외부 Intent·손상된 저장값이 표기를 넘치게 하지 않게).
    int safeStops = Math.max(0, Math.min(600, stops));
    long totalMs = safeMinutes * 60000L;
    RideCountdown t = new RideCountdown(totalMs, preMode, preValue, safeStops);
    t.start(SystemClock.elapsedRealtime());
    tripLabel = label == null || label.trim().isEmpty() ? "하차 지점" : label.trim();
    // v0.1.17: 정거장 모드면 '시간 기준 약 N정거장 전', 총 정거장 수를 모르면 분으로 해석됐음을 밝힌다.
    tripWhenText = StopEstimate.preAlertLabel(preMode, preValue, safeStops);
    tripTotalMs = totalMs;
    lastNotifyAdjustAt = -100000L;
    tripLineId = segLineId == null ? "" : segLineId.trim();
    tripFrom = segFrom == null ? "" : segFrom.trim();
    tripTo = segTo == null ? "" : segTo.trim();
    // v0.1.22: [다시 타기] 지연 보정 프리셋 — 지난 탑승의 ±분 보정값을 이어서 시작한다.
    // v0.1.22 감사: 음수 프리셋은 남는 시간이 최소 1분 이상이 되도록 제한한다(직후 즉시 도착 방지).
    int preset = RideRestart.clampPresetForTrip(presetAdjustMinutes, safeMinutes);
    if (preset != 0) t.adjust(SystemClock.elapsedRealtime(), preset * 60000L);
    // v0.1.22: 환승 두 구간 이어 타기 — 첫 구간이 끝나면 '환승 대기'로 넘길 다음 구간을 기억한다.
    // v0.1.24 감사: 외부 Intent로 들어온 다음 구간이 지금 구간과 같으면 버린다(같은 구간 무한 이어 타기 방지).
    TransferLink.Segment next = new TransferLink.Segment(nextLineId, nextFrom, nextTo);
    boolean nextIsCurrent = next.valid() && !tripLineId.isEmpty()
        && next.lineId.equals(tripLineId) && next.from.equals(tripFrom) && next.to.equals(tripTo);
    if (next.valid() && !nextIsCurrent) {
      pendingNext = next;
      // v0.1.24: 세 번째 구간은 두 번째가 끝나는 역에서 출발하는 다른 구간일 때만 사슬로 잇는다.
      TransferLink.Segment after = new TransferLink.Segment(afterLineId, afterFrom, afterTo);
      pendingAfter = (after.valid() && after.from.equals(next.to) && !after.key().equals(next.key())) ? after : null;
      pendingOrder = nextOrder == 3 ? 3 : 2;
    }
    trip = t;
    // v0.1.21: 하차 알림 [다시 타기]가 같은 구간·설정으로 다시 시작할 수 있게 저장한다.
    // v0.1.22: 이번 탑승의 구간과 실제로 적용된 보정(프리셋 포함)도 함께 저장한다.
    saveLastTrip(
        tripLabel, safeMinutes, safeStops, preMode, preValue, tripLineId, tripFrom, tripTo,
        RideRestart.adjustMinutesFromMs(t.adjustMs()));
    broadcastState();
    updateNotification();
    scheduleTicker();
  }

  /** v0.1.21: 마지막 탑승 구간을 저장한다(앱을 다시 열거나 서비스가 재시작돼도 남는다). v0.1.22: 구간·보정값 포함. */
  private void saveLastTrip(
      String label, int minutes, int stops, int preMode, int preValue,
      String lineId, String from, String to, int adjustMinutes) {
    try {
      prefs(this)
          .edit()
          .putString(AlightSettings.KEY_LAST_TRIP_LABEL, label == null ? "" : label)
          .putInt(AlightSettings.KEY_LAST_TRIP_MINUTES, minutes)
          .putInt(AlightSettings.KEY_LAST_TRIP_STOPS, stops)
          .putInt(AlightSettings.KEY_LAST_TRIP_PRE_MODE, preMode)
          .putInt(AlightSettings.KEY_LAST_TRIP_PRE_VALUE, preValue)
          .putString(AlightSettings.KEY_LAST_TRIP_LINE, lineId == null ? "" : lineId)
          .putString(AlightSettings.KEY_LAST_TRIP_FROM, from == null ? "" : from)
          .putString(AlightSettings.KEY_LAST_TRIP_TO, to == null ? "" : to)
          .putInt(AlightSettings.KEY_LAST_TRIP_ADJUST, RideRestart.normalizeAdjust(adjustMinutes))
          .apply();
    } catch (RuntimeException ignored) {
    }
  }

  /** v0.1.22: 탑승 중 누적 보정이 바뀔 때마다 [다시 타기] 프리셋을 갱신한다. */
  private void updateLastTripAdjust() {
    RideCountdown t = trip;
    if (t == null) return;
    try {
      prefs(this)
          .edit()
          .putInt(AlightSettings.KEY_LAST_TRIP_ADJUST, RideRestart.adjustMinutesFromMs(t.adjustMs()))
          .apply();
    } catch (RuntimeException ignored) {
    }
  }

  /**
   * v0.1.21: 하차 알림 [다시 타기] — 저장된 마지막 구간을 같은 설정으로 다시 시작한다.
   * v0.1.22: 지난 탑승의 ±분 보정값을 프리셋으로 이어 시작하고, 그 구간에 환승 연결이 있으면
   * 첫 구간이 끝날 때 다시 '환승 대기'로 넘긴다.
   * 이미 다른 탑승이 진행 중이면(오래된 알림의 늦은 탭) 새 탑승을 덮어쓰지 않고 아무것도 하지 않는다.
   */
  private void restartLastTripInternal() {
    if (trip != null) {
      broadcastState();
      updateNotification();
      return;
    }
    Map<String, ?> all = safeAll(this);
    int minutes = AlightSettings.intPref(all.get(AlightSettings.KEY_LAST_TRIP_MINUTES), 0);
    if (minutes < 1 || minutes > 600) return;
    int stops = Math.max(0, Math.min(600, AlightSettings.intPref(all.get(AlightSettings.KEY_LAST_TRIP_STOPS), 0)));
    int rawPreMode = AlightSettings.intPref(
        all.get(AlightSettings.KEY_LAST_TRIP_PRE_MODE), AlightSettings.DEFAULT_PRE_MODE);
    int preMode = AlightSettings.normalizePreMode(rawPreMode);
    int rawPreValue = AlightSettings.intPref(
        all.get(AlightSettings.KEY_LAST_TRIP_PRE_VALUE), AlightSettings.DEFAULT_PRE_VALUE);
    int preValue = AlightSettings.normalizePlanValue(preMode, rawPreValue);
    if (preMode == RideCountdown.MODE_STOPS && stops <= 0) {
      preValue = AlightSettings.normalizePlanValue(RideCountdown.MODE_MINUTES, rawPreValue);
      preMode = RideCountdown.MODE_MINUTES;
    }
    // v0.1.22 감사: 저장된 라벨을 기록용 글자 정제기(제어문자 제거·60 코드 포인트)로 다듬는다.
    String rawLabel = AlightSettings.prefText(all.get(AlightSettings.KEY_LAST_TRIP_LABEL));
    String label = RideBook.sanitizeHistoryText(rawLabel, RideBook.MAX_HISTORY_LABEL);
    String lineId = AlightSettings.prefText(all.get(AlightSettings.KEY_LAST_TRIP_LINE));
    String from = AlightSettings.prefText(all.get(AlightSettings.KEY_LAST_TRIP_FROM));
    String to = AlightSettings.prefText(all.get(AlightSettings.KEY_LAST_TRIP_TO));
    int preset = RideRestart.normalizeAdjust(
        AlightSettings.intPref(all.get(AlightSettings.KEY_LAST_TRIP_ADJUST), 0));
    // v0.1.22: 이 구간에 저장된 환승 연결이 있으면 첫 구간이 끝난 뒤 다시 환승 대기로 넘긴다.
    // v0.1.24: 연결 목록에서 찾고, 3구간 연결이면 세 번째 구간도 함께 넘긴다.
    String nextLine = "";
    String nextFrom = "";
    String nextTo = "";
    String afterLine = "";
    String afterFrom = "";
    String afterTo = "";
    TransferLink.Link link = TransferLink.forFirst(
        AlightSettings.prefText(all.get(AlightSettings.KEY_TRANSFER_LINK)), lineId, from, to);
    if (link != null) {
      nextLine = link.second.lineId;
      nextFrom = link.second.from;
      nextTo = link.second.to;
      if (link.third != null) {
        afterLine = link.third.lineId;
        afterFrom = link.third.from;
        afterTo = link.third.to;
      }
    }
    startTripInternal(
        label, minutes, stops, preMode, preValue, lineId == null ? "" : lineId,
        from == null ? "" : from, to == null ? "" : to, preset, nextLine, nextFrom, nextTo,
        afterLine, afterFrom, afterTo, 2);
  }

  /**
   * v0.1.22: 환승 대기 [탑승 확인] — 두 번째 구간 타이머를 시작한다. 두 번째 탑승의 시작 시각은
   * 지금(확인을 누른 순간)이라, 첫 구간이 끝난 뒤 기다린 시간은 두 번째 구간의 소요 시간(실측 평균)에
   * 들어가지 않는다. 진행 중인 다른 탑승이 있으면 덮어쓰지 않는다.
   */
  private void boardTransferInternal() {
    TransferLink.Segment next = transferWait;
    if (next == null) {
      broadcastState();
      updateNotification();
      return;
    }
    if (trip != null) {
      // 이미 다른 탑승이 진행 중이면 환승 대기만 정리하고 덮어쓰지 않는다.
      transferWait = null;
      transferWaitAt = 0L;
      transferAfter = null;
      transferOrder = 2;
      clearTransferWaitSaved(this);
      broadcastState();
      updateNotification();
      return;
    }
    if (TransferLink.waitExpired(transferWaitAt, System.currentTimeMillis())) {
      // v0.1.26 감사: 재시작으로 복원된 6시간 넘은 대기는 알림 경로(onCreate 복원)에서 이미 버려진다 —
      // 서비스가 살아 있을 때만 오래된 대기에 탑승되던 비일관성을 막고 여기서도 만료를 적용한다.
      transferWait = null;
      transferWaitAt = 0L;
      transferAfter = null;
      transferOrder = 2;
      clearTransferWaitSaved(this);
      broadcastState();
      updateNotification();
      return;
    }
    MetroData.Line line = next.line();
    MetroData.Trip plan = line == null ? null : MetroData.trip(line, next.fromIndex(), next.toIndex());
    if (plan == null) {
      transferWait = null;
      transferWaitAt = 0L;
      transferAfter = null;
      transferOrder = 2;
      clearTransferWaitSaved(this);
      broadcastState();
      updateNotification();
      return;
    }
    Map<String, ?> all = safeAll(this);
    int preMode = AlightSettings.normalizePreMode(
        AlightSettings.intPref(all.get(AlightSettings.KEY_PRE_MODE), AlightSettings.DEFAULT_PRE_MODE));
    int preValue = AlightSettings.normalizePreValue(
        preMode, AlightSettings.intPref(all.get(AlightSettings.KEY_PRE_VALUE), AlightSettings.DEFAULT_PRE_VALUE));
    int[] pre = AlightSettings.preAlertPlan(plan.stops, plan.estMinutes, preMode, preValue);
    String alias = "";
    try {
      alias = rideBookForHistory().alias(line.id, next.from, next.to);
    } catch (RuntimeException ignored) {
    }
    // v0.1.24: 3구간 연결이면 [탑승 확인] 뒤에 이어질 세 번째 구간까지 넘겨 두 번째 구간이 끝나면 다시 환승 대기한다.
    final TransferLink.Segment after = transferAfter;
    final boolean hasAfter = after != null && after.valid() && after.from.equals(next.to) && !after.key().equals(next.key());
    final String label = TransferLink.boardLabel(next, alias);
    final long startedAt = System.currentTimeMillis();
    transferAfter = null;
    transferOrder = 2;
    transferWait = null;
    transferWaitAt = 0L;
    clearTransferWaitSaved(this);
    startTripInternal(
        label, plan.estMinutes, plan.stops, pre[0], pre[1], line.id, next.from, next.to, 0,
        hasAfter ? after.lineId : "", hasAfter ? after.from : "", hasAfter ? after.to : "", "", "", "", 3);
    // v0.1.22: 두 번째 구간의 하차 기록 시작 시각 = [탑승 확인] 시각(대기 시간 제외).
    try {
      rideBookForHistory().beginRide(line.id, next.from, next.to, line.shortName, label, startedAt);
    } catch (RuntimeException ignored) {
    }
  }

  /**
   * v0.1.22: 진행 중인 첫 구간이 끝나면 환승 대기로 넘긴다(다음 구간이 예정된 경우).
   * 두 번째 타이머는 아직 시작하지 않는다 — 사용자가 [탑승 확인]을 눌러야 시작한다.
   * v0.1.24: 3구간 연결이면 대기 뒤에 이어질 세 번째 구간과 순번도 함께 기억한다.
   */
  private void enterTransferWaitIfPlanned() {
    TransferLink.Segment next = pendingNext;
    pendingNext = null;
    if (next != null && next.valid()) {
      transferWait = next;
      // v0.1.24: 3구간 연결 — 대기 뒤에 이어질 마지막 구간과 순번을 같이 기억한다.
      transferAfter = (pendingAfter != null && pendingAfter.valid()) ? pendingAfter : null;
      transferOrder = pendingOrder == 3 ? 3 : 2;
      // v0.1.23: 대기 시작 시각을 기록·저장한다(경과 시간 표시용, 실측 평균에는 들지 않는다).
      transferWaitAt = System.currentTimeMillis();
      saveTransferWait(this, next, transferWaitAt);
    }
    pendingAfter = null;
    pendingOrder = 0;
  }

  /** v0.1.21: [다시 타기]로 다시 시작할 마지막 탑승이 저장돼 있는지(하차 알림 버튼 표시용). */
  public static boolean hasLastTrip(Context c) {
    try {
      int minutes = AlightSettings.intPref(
          safeAll(c).get(AlightSettings.KEY_LAST_TRIP_MINUTES), 0);
      return minutes >= 1 && minutes <= 600;
    } catch (RuntimeException e) {
      return false;
    }
  }

  /**
   * v0.1.20: 알림 [도착 완료] 처리 — 진동·음성·하차 알림을 다시 울리지 않고 탑승만 끝내고 최근 하차
   * 기록을 남긴 뒤 남은 알림(미리 알림·환승역 알림)을 정리한다. 진행 중인 탑승이 없으면 아무 일도
   * 하지 않는다(종료 상태 방어 — 중복 탭·오래된 알림).
   * v0.1.22: 환승 연결이 있으면 [도착 완료]로 끝난 첫 구간도 환승 대기로 넘긴다.
   */
  private void completeTripInternal() {
    if (trip == null) {
      updateNotification();
      return;
    }
    final String label = tripLabel;
    try {
      trip.cancel();
    } catch (RuntimeException ignored) {
    }
    trip = null;
    tripLabel = "";
    tripWhenText = "";
    tripTotalMs = 0L;
    tripLineId = "";
    tripFrom = "";
    tripTo = "";
    resetTransferAlert();
    try {
      rideBookForHistory().completeRide(System.currentTimeMillis(), label, "도착 완료");
    } catch (RuntimeException ignored) {
    }
    enterTransferWaitIfPlanned();
    AlightRunner.clearNotifications(this);
    broadcastState();
    updateNotification();
  }

  private void scheduleTicker() {
    if (handler == null) return;
    handler.removeCallbacks(ticker);
    tickerScheduled = true;
    handler.postDelayed(ticker, 500L);
  }

  /** v0.1.24: 환승 대기 알림 경과 시간 갱신 간격(카드의 30초 갱신과 같은 주기). */
  public static final long WAIT_NOTIFY_TICK_MS = 30000L;

  /** v0.1.24: 환승 대기 중 상시 알림의 경과 시간을 30초마다 다시 그린다(대기가 끝나면 멈춘다). */
  private final Runnable waitTicker =
      new Runnable() {
        @Override
        public void run() {
          if (handler == null) return;
          if (transferWait != null && trip == null) {
            updateNotification();
            handler.postDelayed(this, WAIT_NOTIFY_TICK_MS);
          }
        }
      };

  private void scheduleWaitTicker() {
    Handler h = handler;
    if (h == null) return;
    h.removeCallbacks(waitTicker);
    if (transferWait != null && trip == null) h.postDelayed(waitTicker, WAIT_NOTIFY_TICK_MS);
  }

  private final Runnable ticker =
      new Runnable() {
        @Override
        public void run() {
          tickerScheduled = false;
          RideCountdown t = trip;
          if (t == null) {
            updateNotification();
            maybeStopSelf();
            return;
          }
          RideCountdown.Event e = t.tick(SystemClock.elapsedRealtime());
          if (e == RideCountdown.Event.PRE_ALERT) {
            // v0.1.3: 알림을 울리다 예외가 나도 티커가 멈추거나 앱이 죽지 않게 한다(다음 틱과 도착 알림은 계속).
            try {
              AlightRunner.preAlert(NextStopService.this, tripLabel, tripWhenText);
            } catch (RuntimeException ignored) {
            }
            broadcastState();
            updateNotification();
          } else if (e == RideCountdown.Event.ALIGHT) {
            // v0.1.3: 도착 알림 실행이 예외를 내도 카운트다운은 반드시 정리한다 — 예전에는 fire()가 던지면
            // trip = null·maybeStopSelf·다음 틱 예약이 건너뛰어져 "00:00 진행 중" 카운트다운이 남았다.
            final String label = tripLabel;
            // v0.1.22: 환승 두 구간 이어 타기 — 첫 구간이 끝나면 '환승 대기'로 넘긴다(두 번째 타이머는
            // [탑승 확인] 전까지 시작하지 않는다). 하차 알림이 [탑승 확인] 버튼을 붙일 수 있게 fire 전에 넘긴다.
            enterTransferWaitIfPlanned();
            try {
              AlightRunner.fire(NextStopService.this, label, "카운트다운 도착");
            } catch (RuntimeException ignored) {
            }
            // v0.1.14: 화면이 꺼져 있어도 최근 하차 알림 기록을 남긴다(시작 정보의 구간·시각으로 소요 시간 계산).
            try {
              rideBookForHistory().completeRide(System.currentTimeMillis(), label, "카운트다운 도착");
            } catch (RuntimeException ignored) {
            }
            trip = null;
            tripLabel = "";
            tripWhenText = "";
            tripTotalMs = 0L;
            tripLineId = "";
            tripFrom = "";
            tripTo = "";
            resetTransferAlert();
            broadcastState();
            updateNotification();
            // v0.1.24: 환승 대기 중에는 30초마다 상시 알림의 경과 시간을 갱신한다.
            if (transferWait != null) scheduleWaitTicker();
            maybeStopSelf();
            return;
          } else if (t.isRunning()) {
            updateNotification();
          }
          // v0.1.16: 환승역 알림 — 고른 환승역 1정거장 전(또는 바로 다음 역이면 그 도착 시점)에 한 번만 울린다.
          if (trip != null && transferStopsLeft > 0 && !transferFired && t.isRunning()) {
            int remStops = t.remainingStops(SystemClock.elapsedRealtime());
            if (TransferAlert.shouldFire(transferStopsLeft, remStops, transferFired)) {
              transferFired = true;
              try {
                AlightRunner.transferAlert(NextStopService.this, transferStation);
              } catch (RuntimeException ignored) {
              }
              broadcastState();
            }
          }
          if (trip != null) {
            tickerScheduled = true;
            handler.postDelayed(this, 500L);
          }
        }
      };

  // ---------------------------------------------------------------- server

  private void startServerInternal() {
    String token = ensureToken(this);
    int port = portOf(this);
    TriggerServer current = server;
    if (serverOn && current != null && current.isRunning()
        && current.port() == port && token.equals(current.token())) {
      serverError = "";
      broadcastState();
      return;
    }
    // 포트·토큰이 바뀐 재시작이면 옛 서버를 먼저 내린다(메인 스레드를 막지 않는 stopAsync).
    if (current != null) stopServerInternal();
    // v0.0.7: 서버 콜백 가드. stopAsync/재시작/onDestroy 뒤에 연결 스레드가 늦게 콜백을 불러도
    // (1) 이 서버 인스턴스가 아직 현재 서버인지, (2) 서비스가 파괴되지 않았는지, (3) 핸들러가 있는지
    // 확인한 뒤에만 메인 스레드로 넘겨 하차 알림을 울린다.
    final TriggerServer[] self = new TriggerServer[1];
    TriggerServer s = new TriggerServer(port, token, (label, source, remote) -> {
      // 서버 스레드 → 메인 스레드: 하차 알림 실행
      Handler h = handler;
      if (destroyed || h == null) return;
      final String fLabel = label;
      final String fSource = source;
      h.post(() -> {
        if (destroyed || handler == null || server != self[0]) return;
        try {
          AlightRunner.fire(NextStopService.this, fLabel, fSource);
        } catch (RuntimeException ignored) {
        }
        // v0.1.14: 단축어 웹훅 알림도 최근 하차 기록에 남긴다(진행 중인 카운트다운의 시작 정보는 건드리지 않는다).
        try {
          rideBookForHistory().recordExternalAlert(fLabel, fSource, System.currentTimeMillis());
        } catch (RuntimeException ignored) {
        }
      });
    });
    self[0] = s;
    server = s;
    try {
      boundPort = s.start();
      serverOn = true;
      serverError = "";
    } catch (Exception e) {
      server = null;
      serverOn = false;
      boundPort = -1;
      serverError = "포트 " + port + "을(를) 열 수 없습니다 — 다른 앱이 쓰고 있거나 접근이 막혀 있을 수 있습니다";
    }
    broadcastState();
    updateNotification();
  }

  private void stopServerInternal() {
    TriggerServer s = server;
    server = null;
    serverOn = false;
    boundPort = -1;
    serverError = "";
    if (s != null) {
      try {
        // v0.0.2: 메인 스레드에서 accept 스레드를 join(최대 1.5초)하지 않고 리스닝 소켓만 닫는다.
        s.stopAsync();
      } catch (RuntimeException ignored) {
      }
    }
    broadcastState();
  }

  // ---------------------------------------------------------------- GPS (v0.0.1: status/fix display)

  private void applyGps() {
    boolean wanted = gpsWanted(this);
    GpsSupport.Status status = computeGpsStatus(this);
    boolean shouldListen = wanted && status == GpsSupport.Status.OK;
    if (shouldListen) {
      if (!gpsListening) startGps();
    } else {
      stopGps();
    }
    broadcastState();
    updateNotification();
  }

  private void startGps() {
    try {
      LocationManager lm = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
      if (lm == null) return;
      if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) return;
      locationManager = lm;
      locationListener = new LocationListener() {
        @Override
        public void onLocationChanged(Location location) {
          if (location == null) return;
          gpsFix = GpsSupport.formatFix(location.getLatitude(), location.getLongitude(), location.getAccuracy());
          gpsFixAt = System.currentTimeMillis();
          broadcastState();
        }

        @Override
        public void onStatusChanged(String provider, int status, Bundle extras) {}

        @Override
        public void onProviderEnabled(String provider) {
          broadcastState();
        }

        @Override
        public void onProviderDisabled(String provider) {
          stopGps();
          broadcastState();
        }
      };
      Location last = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER);
      if (last != null) {
        gpsFix = GpsSupport.formatFix(last.getLatitude(), last.getLongitude(), last.getAccuracy());
        gpsFixAt = System.currentTimeMillis();
      }
      lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 3000L, 0f, locationListener, Looper.getMainLooper());
      gpsListening = true;
    } catch (RuntimeException e) {
      gpsListening = false;
    }
  }

  private void stopGps() {
    if (!gpsListening) return;
    gpsListening = false;
    try {
      if (locationManager != null && locationListener != null) {
        locationManager.removeUpdates(locationListener);
      }
    } catch (RuntimeException ignored) {
    }
    locationManager = null;
    locationListener = null;
  }

  // ---------------------------------------------------------------- foreground notification

  private boolean shouldStay() {
    return serverWanted(this) || trip != null || transferWait != null
        || (gpsWanted(this) && computeGpsStatus(this) == GpsSupport.Status.OK);
  }

  private void maybeStopSelf() {
    if (!shouldStay()) {
      try {
        if (Build.VERSION.SDK_INT >= 24) stopForeground(STOP_FOREGROUND_REMOVE);
        else stopForeground(true);
      } catch (RuntimeException ignored) {
      }
      // v0.0.5: stopSelf() 대신 마지막 startId로 멈춘다. 도착(ALIGHT) 직후 티커가 부른 stopSelf()가
      // 곧바로 들어온 새 [출발](TRIP_START)까지 꺼 버려 onDestroy가 새 trip을 지우던 경합을 막는다.
      if (lastStartId >= 0) stopSelf(lastStartId);
      else stopSelf();
    }
  }

  private void promote() {
    Notification n = buildForegroundNotification(fgText());
    try {
      if (Build.VERSION.SDK_INT >= 34) {
        startForeground(NOTI_FG, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
      } else {
        startForeground(NOTI_FG, n);
      }
    } catch (RuntimeException e) {
      // 알림 권한/타입 문제로 승격이 막히면 서비스는 계속 돌지만 알림이 없을 수 있다.
    }
  }

  private String fgText() {
    RideCountdown t = trip;
    if (t != null) {
      long rem = t.remainingMs(SystemClock.elapsedRealtime());
      String clock = formatClock(rem);
      if (!t.isRunning()) return "하차 카운트다운 일시정지 · " + clock + " · " + tripLabel;
      return "하차 카운트다운 · " + clock + " 남음 · " + tripLabel;
    }
    // v0.1.22: 첫 구간이 끝나 [탑승 확인]을 기다리는 환승 대기.
    // v0.1.24: 경과 시간을 함께 보여 주고 대기 중에는 30초마다 알림을 갱신한다.
    if (transferWait != null) return TransferLink.waitingFgText(transferWait, transferWaitAt, System.currentTimeMillis());
    if (serverOn) return "단축어 트리거 서버 실행 중 · 포트 " + (boundPort > 0 ? boundPort : portOf(this));
    if (gpsListening) return "GPS 위치 수신 중";
    return "NextStop 준비됨";
  }

  private Notification buildForegroundNotification(String text) {
    Notification.Builder b =
        Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(this, AlightRunner.CH_SERVICE)
            : new Notification.Builder(this);
    b.setSmallIcon(R.drawable.ic_stat_nextstop)
        .setContentTitle("NextStop")
        .setContentText(text)
        .setStyle(new Notification.BigTextStyle().bigText(text))
        .setContentIntent(AlightRunner.openAppIntent(this))
        .setOngoing(true)
        .setOnlyAlertOnce(true)
        .setShowWhen(false)
        .setCategory(Notification.CATEGORY_SERVICE)
        .setPriority(Notification.PRIORITY_LOW)
        .setVisibility(Notification.VISIBILITY_PUBLIC);
    // v0.1.20: 탑승 중 알림 액션 버튼(카카오지하철·Transit 스타일) — 앱을 열지 않고 바로 누른다.
    // 새 권한·새 리시버 없이, 앱 전용 NextStopService(exported=false)로 가는 불변 PendingIntent만 쓴다.
    RideCountdown t = trip;
    if (t != null) {
      boolean paused = !t.isRunning();
      b.addAction(
          tripAction(
              "+5분 연장", 61, ACTION_TRIP_ADJUST, NOTIFY_EXTEND_MINUTES));
      b.addAction(tripAction("도착 완료", 62, ACTION_TRIP_COMPLETE, 0));
      b.addAction(
          paused
              ? tripAction("재개", 63, ACTION_TRIP_RESUME, 0)
              : tripAction("일시정지", 64, ACTION_TRIP_PAUSE, 0));
    } else if (transferWait != null) {
      // v0.1.22: 환승 대기 — [탑승 확인]을 눌러야 두 번째 타이머가 시작된다(대기 시간은 평균에 들지 않는다).
      b.addAction(transferAction(TransferLink.BOARD_LABEL, 67, ACTION_TRANSFER_BOARD));
      b.addAction(transferAction(TransferLink.CANCEL_LABEL, 68, ACTION_TRANSFER_CANCEL));
    }
    return b.build();
  }

  /**
   * v0.1.22: 환승 대기 알림 버튼 — tripAction과 같은 규칙(명시적 앱 전용 서비스 Intent + 불변
   * PendingIntent + 고유 requestCode 67/68). 새 권한·새 리시버 없음.
   */
  private Notification.Action transferAction(String label, int requestCode, String action) {
    Intent i = new Intent(this, NextStopService.class);
    i.setAction(action);
    i.putExtra(EXTRA_FROM_NOTIFICATION, true);
    PendingIntent pi =
        PendingIntent.getForegroundService(
            this,
            requestCode,
            i,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    return new Notification.Action.Builder(
            Icon.createWithResource(this, R.drawable.ic_stat_nextstop), label, pi)
        .build();
  }

  /**
   * v0.1.20: 알림 액션 버튼의 PendingIntent — 명시적 서비스 Intent + FLAG_IMMUTABLE(다른 앱이 빈 칸을
   * 채우지 못함) + 버튼마다 다른 requestCode(같은 버튼끼리만 최신 내용으로 갱신). 알림 탭에서
   * 백그라운드로 서비스를 깨워도 되도록 getForegroundService를 쓰고, onStartCommand가 즉시 promote한다.
   */
  private Notification.Action tripAction(String label, int requestCode, String action, int adjustMinutes) {
    Intent i = new Intent(this, NextStopService.class);
    i.setAction(action);
    i.putExtra(EXTRA_FROM_NOTIFICATION, true);
    if (adjustMinutes != 0) i.putExtra(EXTRA_ADJUST_MINUTES, adjustMinutes);
    PendingIntent pi =
        PendingIntent.getForegroundService(
            this,
            requestCode,
            i,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    return new Notification.Action.Builder(
            Icon.createWithResource(this, R.drawable.ic_stat_nextstop), label, pi)
        .build();
  }

  /**
   * v0.1.21: 알림 액션 PendingIntent 빌더(AlightRunner의 미리 알림·환승역·하차 알림용).
   * tripAction과 같은 규칙 — 앱 전용 서비스로 가는 명시적 Intent + FLAG_IMMUTABLE + 고유 requestCode.
   */
  static Notification.Action tripActionFor(
      Context c, String label, int requestCode, String action, int adjustMinutes) {
    Intent i = new Intent(c, NextStopService.class);
    i.setAction(action);
    i.putExtra(EXTRA_FROM_NOTIFICATION, true);
    if (adjustMinutes != 0) i.putExtra(EXTRA_ADJUST_MINUTES, adjustMinutes);
    PendingIntent pi =
        PendingIntent.getForegroundService(
            c,
            requestCode,
            i,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    return new Notification.Action.Builder(
            Icon.createWithResource(c, R.drawable.ic_stat_nextstop), label, pi)
        .build();
  }

  private void updateNotification() {
    if (handler == null) return;
    NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
    if (nm == null) return;
    try {
      nm.notify(NOTI_FG, buildForegroundNotification(fgText()));
    } catch (RuntimeException ignored) {
    }
  }

  private void broadcastState() {
    try {
      Intent i = new Intent(BROADCAST_STATE);
      i.setPackage(getPackageName());
      sendBroadcast(i);
    } catch (RuntimeException ignored) {
    }
  }
}
