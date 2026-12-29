// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.nextstop;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;

/**
 * 하차 알림 한 번의 전체 동작: (1) 영상·미디어 일시정지, (2) 진동, (3) 고우선 알림 게시,
 * (4) 앱 내 팝업을 위한 로컬 브로드캐스트. 테스트 버튼과 실제 알림이 같은 경로를 쓴다.
 */
final class AlightRunner {
  private AlightRunner() {}

  static final String CH_ALERTS = AlightSettings.CHANNEL_ALERTS;
  static final String CH_ALERTS_QUIET = AlightSettings.CHANNEL_ALERTS_QUIET;
  static final String CH_SERVICE = "nextstop_service";
  static final int NOTI_ALERT_ID = 4302;
  /** v0.1.9: 미리 알림 알림 ID. 도착 알림·알림 취소 때 함께 지워 알림창에 엉뚱한 "곧 하차합니다"가 남지 않게 한다. */
  static final int NOTI_PRE_ID = 4303;
  /** v0.1.16: 환승역 알림 알림 ID — 도착 알림·알림 취소·새 출발 때 함께 지운다. */
  static final int NOTI_TRANSFER_ID = 4304;

  private static final Handler MAIN = new Handler(Looper.getMainLooper());

  static void ensureChannels(Context context) {
    if (Build.VERSION.SDK_INT < 26) return;
    // v0.1.3: 일부 ROM에서 알림 서비스 조회·채널 생성이 예외를 내도 하차 알림의 나머지 단계는 진행한다.
    try {
      ensureChannelsUnchecked(context);
    } catch (RuntimeException ignored) {
    }
  }

  private static void ensureChannelsUnchecked(Context context) {
    NotificationManager nm = context.getSystemService(NotificationManager.class);
    if (nm == null) return;
    NotificationChannel service =
        new NotificationChannel(CH_SERVICE, context.getString(R.string.channel_service), NotificationManager.IMPORTANCE_LOW);
    service.setDescription(context.getString(R.string.channel_service_desc));
    service.enableVibration(false);
    service.setShowBadge(false);
    nm.createNotificationChannel(service);

    NotificationChannel alerts =
        new NotificationChannel(CH_ALERTS, context.getString(R.string.channel_alerts), NotificationManager.IMPORTANCE_HIGH);
    alerts.setDescription(context.getString(R.string.channel_alerts_desc));
    alerts.enableVibration(false); // 진동은 VIBRATE 권한의 패턴으로 직접 울린다
    alerts.enableLights(false);
    alerts.setShowBadge(true);
    nm.createNotificationChannel(alerts);

    // v0.0.3: 알림 소리 꺼짐 모드 — 소리 없는 별도 채널(진동·팝업은 그대로).
    NotificationChannel quiet =
        new NotificationChannel(
            CH_ALERTS_QUIET,
            context.getString(R.string.channel_alerts_quiet),
            NotificationManager.IMPORTANCE_HIGH);
    quiet.setDescription(context.getString(R.string.channel_alerts_quiet_desc));
    quiet.setSound(null, null);
    quiet.enableVibration(false);
    quiet.enableLights(false);
    quiet.setShowBadge(true);
    nm.createNotificationChannel(quiet);
  }

  private static SharedPreferences prefs(Context c) {
    return c.getApplicationContext().getSharedPreferences(AlightSettings.PREFS, Context.MODE_PRIVATE);
  }

  /**
   * v0.1.1: 설정값을 getAll()로 읽는다. typed getString은 저장 타입이 어긋나면
   * ClassCastException으로 하차 알림 도중 앱을 죽일 수 있다.
   */
  static String prefText(Context c, String key) {
    Object v;
    try {
      // v0.1.32 감사: 손상된 설정 prefs에서 getAll()이 RuntimeException을 던져도 하차 알림 루프가
      // 죽지 않게 기본값(null → 호출부 기본값)으로 흡수한다.
      v = prefs(c).getAll().get(key);
    } catch (RuntimeException e) {
      return null;
    }
    return AlightSettings.prefText(v);
  }

  static boolean mediaPauseEnabled(Context c) {
    return AlightSettings.parseBool(
        prefText(c, AlightSettings.KEY_MEDIA_PAUSE), AlightSettings.DEFAULT_MEDIA_PAUSE);
  }

  static boolean vibratePopupEnabled(Context c) {
    return AlightSettings.parseBool(
        prefText(c, AlightSettings.KEY_VIBRATE_POPUP), AlightSettings.DEFAULT_VIBRATE_POPUP);
  }

  /** v0.0.3: 알림 소리 설정(기본 켜짐). 꺼져 있으면 무음 알림 채널을 쓴다. */
  static boolean alertSoundEnabled(Context c) {
    return AlightSettings.parseBool(
        prefText(c, AlightSettings.KEY_ALERT_SOUND), AlightSettings.DEFAULT_ALERT_SOUND);
  }

  /** 지금 게시할 알림 채널 ID. 소리 설정이 꺼져 있으면 무음 채널. */
  static String alertChannelId(Context c) {
    return AlightSettings.alertChannel(alertSoundEnabled(c));
  }

  /** v0.0.4: 도착 알림 진동 패턴 id(기본·강하게·길게·짧게). 모르는 저장값은 기본. */
  static String vibratePatternId(Context c) {
    return VibrationChoice.normalize(prefText(c, AlightSettings.KEY_VIBRATE_PATTERN));
  }

  /** 하차 알림을 실행하고 영상 일시정지 결과를 돌려준다. */
  static MediaPause.Result fire(Context context, String label, String source) {
    final Context ctx = context.getApplicationContext();
    ensureChannels(ctx);
    String safeLabel = label == null || label.trim().isEmpty() ? "하차 지점" : label.trim();
    String safeSource = source == null ? "" : source;

    // 1) 영상·미디어 일시정지
    boolean mediaOn = mediaPauseEnabled(ctx);
    final AndroidMediaOutput out = new AndroidMediaOutput(ctx);
    final MediaPause mp = new MediaPause(out);
    MediaPause.Result result = mp.pause(mediaOn);
    if (result == MediaPause.Result.PAUSED_BY_FOCUS) {
      MAIN.postDelayed(mp::releaseFocus, 2500L);
    } else if (result == MediaPause.Result.PAUSED_BY_KEY) {
      // v0.0.2: dispatchMediaKeyEvent()는 반환값이 없어 정지 키가 실제로 먹었는지 알 수 없다.
      // 450ms 뒤 아직 소리가 재생 중이면(키를 무시하는 앱) 임시 오디오 포커스 폴백을 시도한다.
      MAIN.postDelayed(() -> {
        if (!out.isMusicActive()) return;
        if (mp.confirmPausedAfterKey(true) == MediaPause.Result.PAUSED_BY_FOCUS) {
          MAIN.postDelayed(mp::releaseFocus, 2500L);
        }
      }, 450L);
    }
    String pauseText = MediaPause.describe(result);

    // 2) 진동 + 3) 알림
    boolean vib = vibratePopupEnabled(ctx);
    if (vib) vibrate(ctx);
    if (vib) {
      String alertText = safeSource.isEmpty() ? pauseText : safeSource + " · " + pauseText;
      postAlertNotification(ctx, "하차 알림 · " + safeLabel, withTransferWait(alertText));
    }

    // v0.1.18: 음성 안내(설정이 켜져 있을 때만) — 이어폰으로 듣는 중에도 하차를 놓치지 않게.
    // v0.1.21: 알림 종류별 토글(KIND_ALIGHT) · 짧게 읽기 설정을 따른다.
    VoiceAnnouncer.announce(
        ctx, VoiceGuide.alightText(safeLabel, briefVoice(ctx)), VoiceGuide.KIND_ALIGHT);

    // v0.1.21 (이슈 #1 3차 검수): 미확인 시 한 번 더 진동 — 확인·취소·다음 출발 전까지 1회.
    scheduleFollowUp(ctx, safeLabel);

    // 4) 앱 내 팝업/카드 갱신용 브로드캐스트
    Intent event = new Intent(NextStopService.BROADCAST_ALIGHT);
    event.setPackage(ctx.getPackageName());
    event.putExtra(NextStopService.EXTRA_LABEL, safeLabel);
    event.putExtra(NextStopService.EXTRA_SOURCE, safeSource);
    event.putExtra(NextStopService.EXTRA_PAUSE_TEXT, pauseText);
    event.putExtra(NextStopService.EXTRA_PAUSE_RESULT, result.name());
    event.putExtra(NextStopService.EXTRA_MESSAGE, safeLabel + " · " + pauseText);
    ctx.sendBroadcast(event);

    return result;
  }

  /** 미리 알림(1~2정거장 전 / N분 전): 짧은 진동 + 알림 + 앱 내 안내. */
  static void preAlert(Context context, String label, String whenText) {
    final Context ctx = context.getApplicationContext();
    ensureChannels(ctx);
    String safeLabel = label == null ? "하차 지점" : label;
    String text = "곧 하차합니다 · " + whenText;
    if (vibratePopupEnabled(ctx)) {
      vibrateShort(ctx);
      postNotification(ctx, NOTI_PRE_ID, "미리 알림 · " + safeLabel, text);
    }
    Intent event = new Intent(NextStopService.BROADCAST_PRE);
    event.setPackage(ctx.getPackageName());
    event.putExtra(NextStopService.EXTRA_LABEL, safeLabel);
    event.putExtra(NextStopService.EXTRA_MESSAGE, text);
    ctx.sendBroadcast(event);
    // v0.1.18: 음성 안내(설정이 켜져 있을 때만). v0.1.21: 알림 종류별 토글 · 짧게 읽기.
    VoiceAnnouncer.announce(
        ctx, VoiceGuide.preText(safeLabel, whenText, briefVoice(ctx)), VoiceGuide.KIND_PRE);
  }

  /** v0.1.16: 환승역 알림 — 환승역 1정거장 전에 짧은 진동 + 알림 한 번(도착 알림과 별개, 새 권한 없음). */
  static void transferAlert(Context context, String station) {
    final Context ctx = context.getApplicationContext();
    ensureChannels(ctx);
    if (vibratePopupEnabled(ctx)) {
      try {
        vibrateShort(ctx);
        postNotification(ctx, NOTI_TRANSFER_ID, TransferAlert.title(station), TransferAlert.alertBody(station, ""));
      } catch (RuntimeException ignored) {
      }
    }
    // v0.1.18: 음성 안내는 진동·알림 설정과 별개(자기 설정이 켜져 있을 때만).
    // v0.1.21: 알림 종류별 토글(KIND_TRANSFER) · 짧게 읽기.
    VoiceAnnouncer.announce(
        ctx, VoiceGuide.transferText(station, briefVoice(ctx)), VoiceGuide.KIND_TRANSFER);
  }

  /** v0.1.21: 하차 알림 짧게 읽기 설정(기본 꺼짐 — 전체 문장). */
  static boolean briefVoice(Context c) {
    return AlightSettings.parseBool(
        prefText(c, AlightSettings.KEY_VOICE_BRIEF), AlightSettings.DEFAULT_VOICE_BRIEF);
  }

  // ---------------------------------------------------------------- v0.1.21 follow-up nudge

  /**
   * v0.1.21: 미확인 시 한 번 더 진동 예약. 하차 알림 뒤 설정된 시간(10/20/30초)에 진동만 한 번
   * 더 울린다(미디어 정지·소리·음성은 반복하지 않음). 확인·취소·새 출발·도착 완료·앱 열기 때
   * {@link #cancelFollowUp(Context)}가 예약을 폐기한다. 예약과 실행 모두 메인 스레드 핸들러에서만
   * 다룬다.
   */
  private static Runnable followUpTask;

  static void scheduleFollowUp(Context context, String label) {
    if (context == null) return;
    final Context ctx = context.getApplicationContext() == null ? context : context.getApplicationContext();
    cancelFollowUp(ctx);
    boolean enabled = AlightSettings.parseBool(
        prefText(ctx, AlightSettings.KEY_FOLLOW_UP), AlightSettings.DEFAULT_FOLLOW_UP);
    if (!AlertFollowUp.shouldSchedule(enabled, vibratePopupEnabled(ctx))) return;
    int delaySec = AlertFollowUp.parseDelay(prefText(ctx, AlightSettings.KEY_FOLLOW_UP_DELAY));
    followUpTask =
        new Runnable() {
          @Override
          public void run() {
            followUpTask = null;
            // 진동만 한 번 — 영상 정지·소리·음성은 반복하지 않는다.
            vibrateShort(ctx);
          }
        };
    MAIN.postDelayed(followUpTask, AlertFollowUp.delayMs(delaySec));
  }

  /** 예약된 한 번 더 진동을 폐기한다(확인·취소·새 출발·도착 완료·앱 열기). */
  static void cancelFollowUp(Context context) {
    if (followUpTask != null) {
      MAIN.removeCallbacks(followUpTask);
      followUpTask = null;
    }
  }

  /** 지금 한 번 더 진동 예약이 살아 있는지(진단·테스트용). */
  static boolean followUpPending() {
    return followUpTask != null;
  }

  /** v0.1.21: 알림 [확인] — 예약을 폐기하고 알림창의 하차·미리·환승 알림을 지운다. */
  static void acknowledgeAlert(Context context) {
    if (context == null) return;
    Context ctx = context.getApplicationContext() == null ? context : context.getApplicationContext();
    cancelFollowUp(ctx);
    clearNotifications(ctx);
  }

  private static void vibrate(Context ctx) {
    Vibrator v = vibrator(ctx);
    if (v == null) return;
    try {
      // v0.0.4: 연동·설정의 "도착 진동 패턴"(기본·강하게·길게·짧게). 기본은 v0.0.1과 같은 파형이다.
      long[] pattern = VibrationChoice.pattern(vibratePatternId(ctx));
      if (Build.VERSION.SDK_INT >= 26) {
        v.vibrate(VibrationEffect.createWaveform(pattern, -1));
      } else {
        v.vibrate(pattern, -1);
      }
    } catch (RuntimeException ignored) {
    }
  }

  private static void vibrateShort(Context ctx) {
    Vibrator v = vibrator(ctx);
    if (v == null) return;
    try {
      if (Build.VERSION.SDK_INT >= 26) {
        v.vibrate(VibrationEffect.createOneShot(260L, VibrationEffect.DEFAULT_AMPLITUDE));
      } else {
        v.vibrate(260L);
      }
    } catch (RuntimeException ignored) {
    }
  }

  private static Vibrator vibrator(Context ctx) {
    try {
      if (Build.VERSION.SDK_INT >= 31) {
        VibratorManager vm = (VibratorManager) ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
        return vm == null ? null : vm.getDefaultVibrator();
      }
      return (Vibrator) ctx.getSystemService(Context.VIBRATOR_SERVICE);
    } catch (RuntimeException e) {
      return null;
    }
  }

  static PendingIntent openAppIntent(Context ctx) {
    Intent open = new Intent(ctx, MainActivity.class);
    open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
    int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
    if (Build.VERSION.SDK_INT >= 23) return PendingIntent.getActivity(ctx, 50, open, flags);
    return PendingIntent.getActivity(ctx, 50, open, PendingIntent.FLAG_UPDATE_CURRENT);
  }

  /**
   * v0.1.24: 하차 알림 본문 뒤에 환승 대기 안내(다음 구간 + 경과 시간)를 붙인다. 예:
   * {@code 카운트다운 도착 · 일시정지됨 · 환승 대기 · 3호선 연산 → 수영 · 방금 시작}.
   */
  private static String withTransferWait(String text) {
    if (!NextStopService.transferWaiting()) return text;
    TransferLink.Segment next = NextStopService.transferNext();
    String wait = TransferLink.waitingFgText(next, NextStopService.transferWaitStartedAt(), System.currentTimeMillis());
    if (wait.isEmpty()) return text;
    return text == null || text.isEmpty() ? wait : text + " · " + wait;
  }

  private static void postAlertNotification(Context ctx, String title, String text) {
    if (!notificationsAllowed(ctx)) return;
    boolean sound = alertSoundEnabled(ctx);
    Notification.Builder b =
        Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(ctx, alertChannelId(ctx))
            : new Notification.Builder(ctx);
    b.setSmallIcon(R.drawable.ic_stat_nextstop)
        .setContentTitle(title)
        .setContentText(text)
        .setStyle(new Notification.BigTextStyle().bigText(text))
        .setContentIntent(openAppIntent(ctx))
        .setAutoCancel(true)
        .setCategory(Notification.CATEGORY_ALARM)
        .setPriority(Notification.PRIORITY_HIGH)
        .setVisibility(Notification.VISIBILITY_PUBLIC);
    // v0.1.21: 하차 알림에서 바로 [확인](한 번 더 진동 취소) · [다시 타기](마지막 구간 재시작).
    // v0.1.22: 첫 구간이 끝나 환승 대기로 넘어간 경우에는 [탑승 확인]으로 두 번째 타이머를 시작한다.
    // 새 권한·새 리시버 없이 앱 전용 서비스로 가는 불변 PendingIntent만 쓴다.
    b.addAction(NextStopService.tripActionFor(ctx, "확인", 65, NextStopService.ACTION_ALERT_ACK, 0));
    if (NextStopService.transferWaiting()) {
      b.addAction(
          NextStopService.tripActionFor(
              ctx, TransferLink.BOARD_LABEL, 67, NextStopService.ACTION_TRANSFER_BOARD, 0));
    } else if (NextStopService.hasLastTrip(ctx)) {
      b.addAction(NextStopService.tripActionFor(ctx, "다시 타기", 66, NextStopService.ACTION_TRIP_AGAIN, 0));
    }
    if (Build.VERSION.SDK_INT < 26) b.setDefaults(sound ? Notification.DEFAULT_SOUND : 0);
    NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
    if (nm != null) {
      try {
        // v0.1.9: 도착 알림이 울리면 지난 미리 알림("곧 하차합니다")은 이미 지난 안내라 함께 지워한다.
        nm.cancel(NOTI_PRE_ID);
        // v0.1.16: 지난 환승역 알림도 함께 지운다.
        nm.cancel(NOTI_TRANSFER_ID);
        nm.notify(NOTI_ALERT_ID, b.build());
      } catch (RuntimeException ignored) {
      }
    }
  }

  /** v0.1.9: 하차 알림·미리 알림 알림을 알림창에서 지운다(알림 취소·새 출발 때). v0.1.21: 예약된 한 번 더 진동도 폅기한다. */
  static void clearNotifications(Context ctx) {
    cancelFollowUp(ctx);
    try {
      NotificationManager nm = (NotificationManager) ctx.getApplicationContext().getSystemService(Context.NOTIFICATION_SERVICE);
      if (nm == null) return;
      nm.cancel(NOTI_ALERT_ID);
      nm.cancel(NOTI_PRE_ID);
      nm.cancel(NOTI_TRANSFER_ID);
    } catch (RuntimeException ignored) {
    }
  }

  private static void postNotification(Context ctx, int id, String title, String text) {
    if (!notificationsAllowed(ctx)) return;
    boolean sound = alertSoundEnabled(ctx);
    Notification.Builder b =
        Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(ctx, alertChannelId(ctx))
            : new Notification.Builder(ctx);
    b.setSmallIcon(R.drawable.ic_stat_nextstop)
        .setContentTitle(title)
        .setContentText(text)
        .setContentIntent(openAppIntent(ctx))
        .setAutoCancel(true)
        .setCategory(Notification.CATEGORY_REMINDER)
        .setPriority(Notification.PRIORITY_HIGH);
    // v0.1.21: 미리 알림·환승역 알림에도 탑승 중 알림과 같은 액션 3개를 붙인다(카카오지하철·Transit).
    addTripActions(ctx, b);
    if (Build.VERSION.SDK_INT < 26) b.setDefaults(sound ? Notification.DEFAULT_SOUND : 0);
    NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
    if (nm != null) {
      try {
        nm.notify(id, b.build());
      } catch (RuntimeException ignored) {
      }
    }
  }

  /**
   * v0.1.21: 미리 알림·환승역 알림의 탑승 중 액션 — 상시 알림([+5분 연장]·[도착 완료]·[일시정지/재개])과
   * 같은 requestCode(61~64)라 같은 PendingIntent를 공유한다. 진행 중인 탑승이 없으면 붙이지 않는다.
   */
  private static void addTripActions(Context ctx, Notification.Builder b) {
    if (!NextStopService.tripActive()) return;
    b.addAction(
        NextStopService.tripActionFor(
            ctx, "+5분 연장", 61, NextStopService.ACTION_TRIP_ADJUST,
            NextStopService.NOTIFY_EXTEND_MINUTES));
    b.addAction(NextStopService.tripActionFor(ctx, "도착 완료", 62, NextStopService.ACTION_TRIP_COMPLETE, 0));
    b.addAction(
        NextStopService.tripPaused()
            ? NextStopService.tripActionFor(ctx, "재개", 63, NextStopService.ACTION_TRIP_RESUME, 0)
            : NextStopService.tripActionFor(ctx, "일시정지", 64, NextStopService.ACTION_TRIP_PAUSE, 0));
  }

  static boolean notificationsAllowed(Context ctx) {
    if (Build.VERSION.SDK_INT < 33) return true;
    try {
      return ctx.checkSelfPermission("android.permission.POST_NOTIFICATIONS") == android.content.pm.PackageManager.PERMISSION_GRANTED;
    } catch (RuntimeException e) {
      return false;
    }
  }
}
