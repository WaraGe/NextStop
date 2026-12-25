// SPDX-License-Identifier: GPL-3.0-only
// NextStop — GPS 유무/상태 판정(순수 Java). OPD2515처럼 GPS가 없는 기기에서도 절대 죽지 않는다.
package dev.warage.nextstop;

/**
 * 기기의 GPS 상태를 4가지로 판정한다. GPS 하드웨어/프로바이더가 아예 없는 기기
 * (예: OPPO Pad Mini OPD2515)에서는 {@link Status#NO_PROVIDER}로 정직하게 표시하고 토글을 잠근다.
 */
public final class GpsSupport {
  private GpsSupport() {}

  public enum Status { OK, NO_PROVIDER, LOCATION_OFF, NO_PERMISSION }

  /**
   * @param gpsProviderExists 기기에 GPS 프로바이더/하드웨어가 있는지
   * @param locationEnabled 시스템 위치 서비스가 켜져 있는지
   * @param permissionGranted ACCESS_FINE_LOCATION이 허용됐는지
   */
  public static Status evaluate(boolean gpsProviderExists, boolean locationEnabled, boolean permissionGranted) {
    if (!gpsProviderExists) return Status.NO_PROVIDER;
    if (!permissionGranted) return Status.NO_PERMISSION;
    if (!locationEnabled) return Status.LOCATION_OFF;
    return Status.OK;
  }

  /** 사용자에게 보여 줄 한 줄 상태. */
  public static String label(Status s) {
    if (s == null) return "GPS 상태 확인 불가";
    switch (s) {
      case OK:
        return "GPS 사용 가능";
      case NO_PROVIDER:
        return "이 기기엔 GPS가 없거나 꺼져 있음";
      case LOCATION_OFF:
        return "위치 서비스(GPS)가 꺼져 있음 — 설정에서 켜 주세요";
      default:
        return "위치 권한 필요 — GPS를 켤 때 허용해 주세요";
    }
  }

  /** 토글을 누를 수 있는 상태인지(프로바이더가 없으면 잠금). */
  public static boolean canToggle(Status s) {
    return s != null && s != Status.NO_PROVIDER;
  }

  /** GPS를 켜기 전에 위치 권한을 요청해야 하는지. */
  public static boolean needsPermissionRequest(Status s) {
    return s == Status.NO_PERMISSION;
  }

  /** 위치 설정 화면으로 보내야 하는지. */
  public static boolean needsLocationSettings(Status s) {
    return s == Status.LOCATION_OFF;
  }

  /** 좌표를 "35.123456, 129.012345 (±12m)" 형태로 표현. 알 수 없으면 빈 문자열. */
  public static String formatFix(double lat, double lng, float accuracyMeters) {
    if (Double.isNaN(lat) || Double.isNaN(lng) || (lat == 0.0 && lng == 0.0)) return "";
    String acc = accuracyMeters > 0 ? String.format(java.util.Locale.US, " (±%.0fm)", accuracyMeters) : "";
    return String.format(java.util.Locale.US, "%.5f, %.5f", lat, lng) + acc;
  }
}
