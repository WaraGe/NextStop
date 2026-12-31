// SPDX-License-Identifier: GPL-3.0-only
// NextStop v0.1.1 — 부산·양산 하차 알림 & 영상 일시정지.
// UI: PadFont/PadCTS 계열의 Liquid Glass 프레임(단색 무채색 배경, 플로팅 독, 불투명 다이얼로그).
package dev.warage.nextstop;

import android.Manifest;
import android.app.Activity;
import android.app.Dialog;
import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.database.Cursor;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.OpenableColumns;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.nio.charset.StandardCharsets;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

public final class MainActivity extends Activity {
  private static final int REQ_NOTIF = 5201;
  private static final int REQ_GPS = 5202;
  /**
   * v0.0.9: SAF(시스템 파일 선택 화면) 요청 코드. 결과의 종류를 요청 코드가 담으므로 파일 선택 중
   * 화면이 재생성되어도 onActivityResult가 같은 동작을 이어 간다(별도 필드 없음).
   */
  private static final int REQ_SAF_EXPORT = 5203;
  private static final int REQ_SAF_IMPORT = 5204;

  private static final String TAB_SUBWAY = "subway";
  private static final String TAB_BUS = "bus";
  private static final String TAB_SETTINGS = "settings";
  private static final String[] TABS = {TAB_SUBWAY, TAB_BUS, TAB_SETTINGS};
  private static final int[] TAB_ICONS = {
    R.drawable.op_ic_subway, R.drawable.op_ic_bus, R.drawable.op_ic_settings
  };

  private static final String PREFS_ROUTES = "routes";
  private static final String PREFS_RIDES = "rides";

  private String tab = TAB_SUBWAY;
  private int lastRenderedTabIndex = 0;
  private boolean animateIndicator;
  private boolean scrollToTopNext;
  private int pendingScrollY;

  // 지하철 탭 상태
  private String selectedLineId = "1";
  private int boardIdx = -1;
  private int targetIdx = -1;
  private String stationQuery = "";
  private EditText stationSearchEdit;
  private LinearLayout stationListBox;

  // 버스 탭 상태
  private String busFilter = "전체";
  private String busQuery = "";
  private LinearLayout busListBox;
  private EditText apiKeyEdit;

  // 설정 탭 상태
  private EditText portEdit;
  /** v0.1.21: 포트 숫자 입력칸(−/+ 스텝 · 직접 입력 · 휠 피커). */
  private Views.NumberBox portBox;
  private EditText triggerLabelEdit;
  private EditText preMinutesEdit;
  private String triggerLabel = "하차 지점";
  // v0.1.22 (교차 패치 PadCTS v1.3.0): 숫자 입력 초안 — onPause · 재생성(recreate) · 다시 그리기 뒤에도
  // 입력 중 글자와 인라인 오류를 복원한다. 유효한 값으로 저장하면 지운다.
  private NumericInput.Draft portDraft;
  private NumericInput.Draft preStopsDraft;
  private NumericInput.Draft preMinutesDraft;
  private NumericInput.Draft busPreDraft;
  /** v0.1.23: 환승 대기 [환승 취소]의 첫 탭 시각(ms) — 4초 안에 한 번 더 누르면 취소한다. */
  private long transferCancelArmedAt = 0L;
  /** v0.1.22: 환승 연결 후보를 펼쳐 둔 ★즐겨찾기 구간 키(빈 값이면 닫힘). */
  private String transferPickKey = "";
  /**
   * v0.1.11: 설정 탭에서 지금 펼쳐 둔 묶음 id(빈 값 = 모두 접힘). render·테마 전환·회전에도 유지된다.
   */
  private String expandedSettingsGroup = SettingsGroups.NONE;
  /**
   * v0.1.14: 최근 하차 알림 기록 카드를 펼쳐 두었는지(접힌 상태에서는 최신 1건 요약만 보여 준다).
   * 회전·재생성에도 유지한다.
   */
  private boolean historyExpanded;
  /**
   * v0.1.11: 단축어 웹훅 토큰·트리거 URL을 화면에 펼쳐 보일지 여부. 기본은 가림(false) —
   * 복사 버튼은 보이지 않아도 전체 값을 클립보드에 넣는다(안전 복사).
   */
  private boolean tokenVisible;

  // 활성 카운트다운 뷰(1초 갱신용)
  private TextView tripClockView;
  private TextView tripRemainView;
  private TextView tripHeroSubView;
  private TextView tripRemainDetailView;
  private TextView tripEtaView;
  private TextView tripGpsView;
  private ProgressBar tripProgress;

  // 최근 하차 알림(세션 내)
  private String lastAlightTitle;
  private String lastAlightMessage;
  private String lastAlightPauseText;
  private long lastAlightAt;
  /** 테스트 버튼이 직접 결과 다이얼로그를 띄우는 동안 브로드캐스트 쪽 팝업은 건너뛴다. */
  private boolean testInFlight;

  // 아이콘
  private String iconChoice = IconChoice.DEFAULT_ID;
  private String iconNotice;
  private String iconProblem;

  // 백업 · 복원 (v0.0.6)
  private String backupNotice;
  private boolean backupNoticeError;

  // 업데이트
  private boolean updateBusy;
  private boolean updateChecking;
  private String updateBusyText = "";
  private String updateNotice;
  private boolean updateNoticeError;
  /** v0.1.11: 마지막 업데이트 동작("check" / "install") — 실패 뒤 [다시 시도]가 이 동작을 다시 실행한다. */
  private String lastUpdateAction = "check";
  /**
   * v0.1.41(PayCal v0.6.8 · PadGuard v0.3.14 파리티): 선택한 확인 기록 필터를 기억하는 ui prefs 키 —
   * 앱을 다시 열어도 고른 칩이 남는다. [기록 비우기]는 전체로 되돌린다.
   */
  private static final String KEY_UPDATE_HISTORY_FILTER = UpdateHistory.PREF_FILTER;
  /** v0.1.41: 선택한 다운로드 기록 필터를 기억하는 ui prefs 키(v0.1.40까지의 update prefs download_filter에서 이전). */
  private static final String KEY_DOWNLOAD_HISTORY_FILTER = DownloadHistory.PREF_FILTER;
  /**
   * v0.1.28: 확인 기록 필터 칩 상태(전체/성공/실패 분류). 회전·테마 전환으로 화면이 재생성돼도 유지되고,
   * v0.1.41부터는 ui prefs(update_history_filter)에 기억해 앱을 다시 열어도 유지된다. [기록 비우기]를
   * 누르면 전체로 되돌린다. 기록이 0건이면 칩 자체를 그리지 않는다.
   */
  private String historyFilter = UpdateHistory.FILTER_ALL;
  /**
   * v0.1.33: 받기 이력 필터 칩 상태(전체/성공/실패 분류). v0.1.41부터 ui prefs(download_history_filter)에
   * 저장해 회전·재시작에도 유지하고, [받기 이력 비우기]를 누를 때만 전체로 되돌린다. 기록이 0건인
   * 렌더에서는 저장된 필터를 전체로 덮어쓰지 않는다.
   */
  private String downloadFilter = DownloadHistory.FILTER_ALL;
  /**
   * v0.1.41(PayCal v0.6.8 · PadGuard v0.3.14 파리티): 지금 떠 있는 [되돌리기] 확인 창의 종류
   * ("check" · "download" · ""). 화면 재생성(테마·언어 recreate(), 시스템 재생성) 뒤에도 보관분이
   * 아직 쓸 수 있으면 같은 확인 창을 다시 띄우려고 인스턴스 상태에 저장한다.
   */
  private String undoDialogKind = "";
  /**
   * v0.1.41: 방금 띄운 다이얼로그가 어떤 이유로든(버튼·뒤로·바깥 탭·다른 다이얼로그로 교체) 닫히면
   * 한 번 실행할 훅 — [되돌리기] 확인 창이 닫히면 undoDialogKind를 비운다.
   */
  private Runnable dialogDismissHook;
  /**
   * v0.1.43(SmoothOS v0.6.4 · PadCTS v1.3.25 파리티): 필터 칩·[기록 요약] 바로가기 뒤 다시 그린 카드에서
   * TalkBack 포커스를 옮길 칩의 태그({@code check:<필터>} · {@code dl:<필터>}). render() 끝에서 한 번만
   * 소비해 그 칩에 포커스하고 보이도록 스크롤한다. 비어 있으면 아무것도 하지 않는다.
   */
  private String pendingChipFocusTag = "";
  /**
   * v0.1.43: 직전 렌더에 적용된 확인·다운로드 기록 필터 — 칩 탭이나 [기록 요약] 바로가기로 필터가 바뀐
   * 렌더에서만 그 필터의 칩으로 TalkBack 포커스를 옮기기 위해 비교한다. 첫 렌더 전에는 null(포커스 없음).
   */
  private String lastRenderedCheckFilter;
  private String lastRenderedDlFilter;
  /**
   * v0.1.32: 확인 기록 접이식의 펼침 상태 키 — 공유 "ui" 저장소의 {@code open.update_history}
   * (AccordionPrefs 허용 목록 안). 회전·재시작에도 유지되고, 기록이 6건 미만(접을 수 없음)이거나
   * [기록 비우기] 뒤에는 지운다.
   */
  private static final String KEY_HISTORY_OPEN =
      AccordionPrefs.openPref(AccordionPrefs.UPDATE_HISTORY);
  /**
   * v0.1.37: 기록 영역 3건 이상 압축의 펼침 상태 키 — 공유 "ui" 저장소의 {@code open.update_records}
   * (AccordionPrefs 허용 목록 안). 압축할 수 없게 되면 지운다.
   */
  private static final String KEY_RECORDS_OPEN =
      AccordionPrefs.openPref(AccordionPrefs.UPDATE_RECORDS);
  /**
   * v0.1.40(PadCTS v1.3.22 · PayCal v0.6.7 파리티): 다운로드 기록 블록(표시 목록 6건 이상이면 최신
   * 5건만 접힘)의 펼침 상태 pref 키 — 공유 "ui" 저장소의 일반 키(open./help. 접두가 아니라서 아코디언
   * 고아 정리 대상이 아니다). 접을 수 없게 되거나 [받기 이력 비우기] 때 지운다.
   */
  private static final String KEY_DOWNLOAD_HISTORY_OPEN = "update_dl_history_open";
  /** v0.1.11: 내려받기 진행률을 200ms마다 갱신할 진행 줄·막대(업데이트 카드가 열려 있을 때만). */
  private TextView updateBusyView;
  private ProgressBar updateBusySpinner;
  /**
   * v0.1.34: 진행 줄(polite live region)의 마지막 TalkBack 낭독 키 — 낭독 구간(10% · 1 MB)이나
   * 단계(취소 중 · 검증 중 · 재시도 번호)가 바뀔 때만 contentDescription을 고쳐, 200ms 틱마다
   * 같은 문구를 다시 읽지 않는다. 전체 렌더마다 빈 문자열로 돌아간다.
   */
  private String updateAnnounceKey = "";

  // v0.0.7: iPhone 단축어 URL 도우미 — 미리 알림 선택지 인덱스(UrlBuilder.PRE_OPTION_*).
  private int shortcutPreOption;
  private TextView shortcutSummaryView;
  // v0.1.4: 단축어 URL 복사 상태 강조 — 마지막으로 복사한 URL과 그때 만든 상태 한 줄, 점검 카드 안내.
  private String copiedShortcutUrl;
  private String copiedShortcutLine;
  private TextView shortcutCopyView;
  private LinearLayout shortcutCheckCallout;
  private String shortcutCheckSummary;

  // v0.0.8: 빠른 시작(지하철 최근·즐겨찾기)과 내 노선(저장 버스) 검색·필터 상태.
  private String quickQuery = "";
  private String quickScope = QuickFilter.SCOPE_ALL;
  private LinearLayout quickRidesBox;
  private String savedQuery = "";
  private LinearLayout savedRoutesBox;
  /** v0.0.8: 마지막으로 그린 팔레트(다크 여부). 야간/주간이 바뀌면 열려 있는 다이얼로그를 닫는다. */
  private boolean lastDark;

  /**
   * v0.0.7: 지금 떠 있는 다이얼로그 한 개. 새 다이얼로그를 열 때 이전 것을 닫아 겹침·중복을 막고,
   * onDestroy에서 닫아 창 누수(WindowLeaked)를 막는다.
   */
  private Dialog activeDialog;
  /**
   * v0.1.0: 열려 있는 다이얼로그의 배경·글자·입력칸·버튼을 현재 테마 색으로 다시 칠하는 훅들.
   * 야간/주간이 바뀌어도 다이얼로그를 닫지 않고 이 훅을 실행해 팔레트만 즉시 바꾼다.
   */
  private final List<Runnable> dialogPaletteHooks = new ArrayList<>();
  /**
   * v0.1.13: 글꼴 배율·밀도가 세션 중에 바뀌었을 때(설정의 글꼴 크기·화면 크기 변경 — manifest configChanges라
   * Activity가 재생성되지 않음) 열려 있는 다이얼로그의 글자 크기를 다시 계산하려고 (뷰, sp)를 기억한다.
   * resetDialogPaletteHooks·다이얼로그 종료 때 같이 비운다.
   */
  private final List<DialogTextSize> dialogTextSizes = new ArrayList<>();
  /** v0.1.13: 마지막으로 반영한 시스템 글꼴 배율·밀도 — onConfigurationChanged에서 바뀜을 감지한다. */
  private float lastFontScale = 1f;
  private float lastDensity = 1f;

  /** v0.1.13: 다이얼로그의 크기 제한 글자(TextView + sp) 한 쌍. */
  private static final class DialogTextSize {
    final TextView view;
    final int sp;

    DialogTextSize(TextView view, int sp) {
      this.view = view;
      this.sp = sp;
    }
  }

  private final Handler main = new Handler(Looper.getMainLooper());
  private FrameLayout frame;
  private ScrollView scroll;
  /** v0.1.9: 화면 맨 아래에 떠 있는 하단 독. 키보드가 올라오면 숨겨 입력칸을 가리지 않게 한다. */
  private View dockView;
  /** v0.1.9: 지금 키보드(IME)가 시스템 내비게이션 바보다 위로 올라와 있는지. */
  private boolean imeShowing;
  private boolean resumed;
  private RouteStore store;
  private RideBook rides;

  // ---------------------------------------------------------------- lifecycle

  @Override
  protected void attachBaseContext(Context base) {
    super.attachBaseContext(base);
    applyOverrideConfiguration(ThemePreference.override(base));
  }

  @Override
  protected void onCreate(Bundle state) {
    super.onCreate(state);
    // v0.1.32: drop accordion state left over from removed sections (open.*/help.* whitelist) and
    // wrong-typed values under a real key — theme, glass, dock, update and other prefs are untouched.
    cleanOrphanAccordionPrefs();
    // v0.1.41(PayCal v0.6.8 · PadGuard v0.3.14 파리티): 기억해 둔 확인·다운로드 기록 필터를 시작 시
    // 1회 정리(손상·미지·앞뒤 공백 이전 · 옛 update prefs download_filter 이전)하고, 새로 시작할
    // 때(state 없음) 저장된 선택을 되살린다. 화면 재생성(state 있음)은 Bundle 복원 값을 그대로 쓴다.
    cleanUpdateFilterPrefs();
    if (Build.VERSION.SDK_INT >= 30) getWindow().setDecorFitsSystemWindows(false);
    frame = new FrameLayout(this);
    // 단색 무채색 배경만 사용한다 (#F5F6F8 라이트 / #0E1014 다크). 그라데이션·오브 없음.
    frame.setBackgroundColor(ink(R.color.op_background));
    if (Build.VERSION.SDK_INT >= 30) {
      frame.setOnApplyWindowInsetsListener((v, insets) -> {
        android.graphics.Insets b = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
        // v0.1.9: edge-to-edge(decorFitsSystemWindows=false)에서는 시스템이 키보드만큼 창을 줄여 주지
        // 않는다. 예전에는 IME 인셋을 무시해 검색·입력칸이 키보드에 그대로 가렸다 → IME 인셋만큼
        // 프레임 아래를 비우고(adjustResize와 같은 효과) 떠 있는 하단 독은 숨긴다.
        android.graphics.Insets ime = insets.getInsets(WindowInsets.Type.ime());
        v.setPadding(b.left, b.top, b.right, DialogFit.frameBottomPadding(b.bottom, ime.bottom));
        applyImeDock(DialogFit.imeVisible(ime.bottom, b.bottom));
        return insets;
      });
    }
    setContentView(frame);

    if (state != null) {
      tab = normalizeTab(state.getString("tab"));
      lastRenderedTabIndex = tabIndex(tab);
      selectedLineId = state.getString("line", "1");
      boardIdx = state.getInt("board", -1);
      targetIdx = state.getInt("target", -1);
      busFilter = state.getString("busFilter", "전체");
      busQuery = state.getString("busQuery", "");
      stationQuery = state.getString("stationQuery", "");
      triggerLabel = state.getString("triggerLabel", "하차 지점");
      iconNotice = state.getString("iconNotice");
      iconProblem = state.getString("iconProblem");
      lastAlightTitle = state.getString("lastAlightTitle");
      lastAlightMessage = state.getString("lastAlightMessage");
      lastAlightPauseText = state.getString("lastAlightPauseText");
      lastAlightAt = state.getLong("lastAlightAt", 0L);
      updateNotice = state.getString("updateNotice");
      updateNoticeError = state.getBoolean("updateNoticeError", false);
      backupNotice = state.getString("backupNotice");
      backupNoticeError = state.getBoolean("backupNoticeError", false);
      shortcutPreOption = state.getInt("shortcutPreOption", 0);
      if (shortcutPreOption < 0 || shortcutPreOption >= UrlBuilder.PRE_OPTION_STOPS.length) shortcutPreOption = 0;
      copiedShortcutUrl = state.getString("copiedShortcutUrl");
      copiedShortcutLine = state.getString("copiedShortcutLine");
      quickQuery = state.getString("quickQuery", "");
      quickScope = QuickFilter.normalizeScope(state.getString("quickScope", QuickFilter.SCOPE_ALL));
      savedQuery = state.getString("savedQuery", "");
      pendingScrollY = state.getInt("scrollY", 0);
      expandedSettingsGroup = SettingsGroups.normalize(state.getString("expandedSettingsGroup", ""));
      tokenVisible = state.getBoolean("tokenVisible", false);
      historyExpanded = state.getBoolean("historyExpanded", false);
      lastUpdateAction = state.getString("lastUpdateAction", "check");
      historyFilter = UpdateHistory.normalizeFilter(state.getString("historyFilter", UpdateHistory.FILTER_ALL));
      // v0.1.33: 받기 이력 필터도 재생성 전 상태에서 복원한다(없으면 저장된 prefs).
      downloadFilter = DownloadHistory.normalizeFilter(
          state.getString("downloadFilter", UpdateCenter.downloadFilter(this)));
      // v0.1.41: 재생성 직전에 떠 있던 [되돌리기] 확인 창 종류를 기억해 둔다(보관분이 아직 쓸 수
      // 있으면 render 뒤 restoreUndoDialogAfterRecreate가 다시 띄운다).
      String undoKind = state.getString("undoDialog", "");
      undoDialogKind =
          "check".equals(undoKind) || "download".equals(undoKind) ? undoKind : "";
      // v0.1.22: 입력 중이던 숫자 초안 복원 — 재생성 뒤에도 입력 글자·오류가 그대로 보인다.
      portDraft = draftFromState(state.getString("portDraft"), AlightSettings.MIN_PORT, AlightSettings.MAX_PORT, "");
      preStopsDraft = draftFromState(state.getString("preStopsDraft"), 1, 2, "정거장 전");
      preMinutesDraft = draftFromState(state.getString("preMinutesDraft"), 1, 30, "분");
      busPreDraft = draftFromState(state.getString("busPreDraft"), 1, 30, "분");
    } else {
      // v0.1.33: 첫 생성에서는 저장해 둔 받기 이력 필터를 읽는다(빈 기록이어도 지우지 않는다).
      downloadFilter = UpdateCenter.downloadFilter(this);
      // v0.1.41(PayCal v0.6.8 패리티): 첫 생성에서는 저장해 둔 확인 기록 필터도 읽는다.
      historyFilter = UpdateHistory.normalizeFilter(
          SafePrefs.of(uiPrefs()).getString(KEY_UPDATE_HISTORY_FILTER, UpdateHistory.FILTER_ALL));
    }
    lastDark = ThemePreference.dark(this);
    lastFontScale = getResources().getConfiguration().fontScale;
    lastDensity = getResources().getDisplayMetrics().density;
    iconChoice = LauncherIcons.selected(this);
    LauncherIcons.sync(this);

    if (UpdateCenter.isDownloadInFlight()) {
      updateBusy = true;
      updateBusyText = "업데이트 내려받는 중…";
      UpdateCenter.adoptDownload(this::handleUpdateDownloadResult);
    } else if (UpdateCenter.isCheckInFlight()) {
      updateChecking = true;
      updateBusy = true;
      updateBusyText = "업데이트 확인 중…";
      UpdateCenter.adoptCheck(this::handleAdoptedCheckResult);
    }
    // 저장된 의사(서버 켬)가 있으면 서비스를 다시 깨운다.
    if (NextStopService.serverWanted(this) && !NextStopService.isServerOn()) {
      try {
        NextStopService.startServer(this);
      } catch (RuntimeException ignored) {
      }
    }
    // v0.1.23: 프로세스가 재시작돼도 저장해 둔 환승 대기(다음 구간·시작 시각)를 카드에 보여 준다.
    NextStopService.restoreTransferWait(this);
    // v0.1.26 감사: 서비스가 없던 재시작 뒤에는 서비스를 깨워 상시 알림·경과 시간 갱신을 이어 준다.
    NextStopService.resumeTransferWait(this);
    render();
    // v0.1.41(PayCal v0.6.8 · PadGuard v0.3.14 파리티): 화면이 재생성됐고 [되돌리기] 확인 창이 떠 있었으면
    // 1회용 보관분이 아직 쓸 수 있을 때만 같은 확인 창을 다시 띄운다.
    if (state != null) restoreUndoDialogAfterRecreate();
    maybeAutoUpdateCheck();
  }

  @Override
  protected void onSaveInstanceState(Bundle out) {
    super.onSaveInstanceState(out);
    out.putString("tab", tab);
    out.putString("line", selectedLineId);
    out.putInt("board", boardIdx);
    out.putInt("target", targetIdx);
    out.putString("busFilter", busFilter);
    out.putString("busQuery", busQuery);
    out.putString("stationQuery", stationQuery);
    out.putString("triggerLabel", triggerLabel);
    out.putString("iconNotice", iconNotice);
    out.putString("iconProblem", iconProblem);
    out.putString("lastAlightTitle", lastAlightTitle);
    out.putString("lastAlightMessage", lastAlightMessage);
    out.putString("lastAlightPauseText", lastAlightPauseText);
    out.putLong("lastAlightAt", lastAlightAt);
    out.putString("updateNotice", updateNotice);
    out.putBoolean("updateNoticeError", updateNoticeError);
    out.putString("backupNotice", backupNotice);
    out.putBoolean("backupNoticeError", backupNoticeError);
    out.putInt("shortcutPreOption", shortcutPreOption);
    out.putString("copiedShortcutUrl", copiedShortcutUrl);
    out.putString("copiedShortcutLine", copiedShortcutLine);
    out.putString("quickQuery", quickQuery);
    out.putString("quickScope", quickScope);
    out.putString("historyFilter", historyFilter);
    out.putString("downloadFilter", DownloadHistory.normalizeFilter(downloadFilter));
    // v0.1.41: 떠 있는 [되돌리기] 확인 창 종류를 재생성 뒤에도 이어 간다.
    out.putString("undoDialog", undoDialogKind);
    out.putString("savedQuery", savedQuery);
    out.putInt("scrollY", currentScrollY());
    out.putString("expandedSettingsGroup", SettingsGroups.normalize(expandedSettingsGroup));
    out.putBoolean("tokenVisible", tokenVisible);
    out.putBoolean("historyExpanded", historyExpanded);
    out.putString("lastUpdateAction", lastUpdateAction == null ? "check" : lastUpdateAction);
    // v0.1.22: 입력 중인 숫자 초안(원문 글자)을 저장해 재생성 뒤에도 그대로 복원한다.
    out.putString("portDraft", portDraft == null ? null : portDraft.raw);
    out.putString("preStopsDraft", preStopsDraft == null ? null : preStopsDraft.raw);
    out.putString("preMinutesDraft", preMinutesDraft == null ? null : preMinutesDraft.raw);
    out.putString("busPreDraft", busPreDraft == null ? null : busPreDraft.raw);
  }

  /** v0.1.22: 저장된 입력 초안 글자로부터 초안을 만든다(상태에 없으면 null). */
  private static NumericInput.Draft draftFromState(String raw, int min, int max, String unit) {
    if (raw == null) return null;
    return NumericInput.Draft.of(raw, min, max, unit);
  }

  /**
   * v0.1.6: 다른 앱·시스템 화면에 다녀온(onPause → onResume) 뒤 한 번 다시 그려야 하는지.
   * 그동안 도착 알림이 울려 카운트다운이 끝났거나, 알림 권한·서버 상태가 바뀌었어도 onResume이 아무것도
   * 다시 그리지 않아 stale한 "진행 중" 카드와 AlertMode 한 줄이 남았다.
   */
  private boolean needsResumeRender;

  @Override
  protected void onResume() {
    super.onResume();
    resumed = true;
    // v0.1.43(SmoothOS v0.6.5 파리티): 설치 화면·설정에서 돌아오면 설치된 패키지의 versionCode·
    // lastUpdateTime 스탬프를 한 번 읽어, 바뀐 경우에만 설치 상태 캐시(서명 지문·versionCode·대기 APK
    // 캐시)를 비운다. 초당 카드 갱신은 여전히 PackageManager를 부르지 않는다.
    UpdateCenter.refreshInstalledState(this);
    boolean returning = needsResumeRender;
    needsResumeRender = false;
    registerEvents();
    // v0.1.21: 앱을 열어 하차 알림을 확인했으면 예약된 '한 번 더 진동'을 폅기한다.
    AlightRunner.cancelFollowUp(this);
    if (UpdateCenter.waitingInstallPermission(this)
        && UpdateCenter.canInstall(this)
        && !UpdateCenter.pendingApk(this).isEmpty()) {
      UpdateCenter.setWaitingInstallPermission(this, false);
      launchPendingInstall();
    }
    // v0.1.6: 돌아왔으면 AlertMode(알림 권한)·CountdownNote(탑승 종료)·CopyNote(호스트)·BackupStamp를 다시 계산한다.
    if (returning) render();
    scheduleTripTick();
  }

  @Override
  protected void onPause() {
    super.onPause();
    resumed = false;
    needsResumeRender = true;
    main.removeCallbacks(tripTick);
    try {
      unregisterReceiver(events);
    } catch (RuntimeException ignored) {
    }
  }

  @Override
  protected void onDestroy() {
    // v0.0.7: 떠 있는 다이얼로그와 대기 중인 지연 렌더·틱 콜백을 모두 정리한다.
    // (전에는 tripTick만 지워, 남은 postDelayed(this::render, …)가 파괴된 Activity를 붙잡았다.)
    dismissActiveDialog();
    main.removeCallbacksAndMessages(null);
    super.onDestroy();
  }

  @Override
  protected void onNewIntent(Intent intent) {
    super.onNewIntent(intent);
    setIntent(intent);
    render();
  }

  @Override
  public void onConfigurationChanged(Configuration newConfig) {
    super.onConfigurationChanged(newConfig);
    // v0.0.8: 회전만 바뀔 때는 다이얼로그와 입력을 그대로 둔다(재생성·recreate 없음).
    // v0.1.0: 시스템 야간/주간이 바뀌면 열려 있던 다이얼로그를 닫지 않고, 페이지를 다시 그린 뒤
    // 등록된 팔레트 훅으로 다이얼로그의 배경·글자·입력칸·버튼 색을 새 테마로 즉시 다시 칠한다.
    // v0.1.9: 회전·멀티윈도우 크기 변경 때 열려 있는 다이얼로그 창 폭도 새 화면에 맞춘다(resizeActiveDialog).
    // v0.1.13: fontScale·밀도도 configChanges라 재생성되지 않는다 — 바뀌면 페이지는 render()가 새 배율로
    // 다시 그리고, 열려 있는 팝업 글자는 refitActiveDialogText()가 1.25배 상한으로 다시 계산한다.
    float scaleNow = newConfig == null ? lastFontScale : newConfig.fontScale;
    float densityNow = getResources().getDisplayMetrics().density;
    boolean textMetricsChanged = Math.abs(scaleNow - lastFontScale) > 0.001f
        || Math.abs(densityNow - lastDensity) > 0.001f;
    lastFontScale = scaleNow;
    lastDensity = densityNow;
    boolean darkNow = ThemePreference.dark(this);
    boolean paletteChanged = darkNow != lastDark;
    lastDark = darkNow;
    render();
    resizeActiveDialog();
    if (paletteChanged) restyleActiveDialog();
    if (textMetricsChanged) refitActiveDialogText();
  }

  /** v0.1.9: 키보드가 올라오면 화면 맨 아래에 떠 있는 하단 독을 숨겨 입력칸을 가리지 않게 한다. */
  private void applyImeDock(boolean showing) {
    imeShowing = showing;
    if (dockView != null) dockView.setVisibility(showing ? View.GONE : View.VISIBLE);
  }

  private void registerEvents() {
    IntentFilter f = new IntentFilter();
    f.addAction(NextStopService.BROADCAST_STATE);
    f.addAction(NextStopService.BROADCAST_ALIGHT);
    f.addAction(NextStopService.BROADCAST_PRE);
    try {
      if (Build.VERSION.SDK_INT >= 33) registerReceiver(events, f, Context.RECEIVER_NOT_EXPORTED);
      else registerReceiver(events, f);
    } catch (RuntimeException ignored) {
    }
  }

  private final BroadcastReceiver events = new BroadcastReceiver() {
    @Override
    public void onReceive(Context context, Intent intent) {
      if (intent == null) return;
      String action = intent.getAction();
      if (NextStopService.BROADCAST_ALIGHT.equals(action)) {
        String label = intent.getStringExtra(NextStopService.EXTRA_LABEL);
        String message = intent.getStringExtra(NextStopService.EXTRA_MESSAGE);
        String pauseText = intent.getStringExtra(NextStopService.EXTRA_PAUSE_TEXT);
        lastAlightTitle = label == null ? "하차 알림" : label;
        lastAlightMessage = message == null ? "" : message;
        lastAlightPauseText = pauseText == null ? "" : pauseText;
        lastAlightAt = System.currentTimeMillis();
        render();
        if (testInFlight) {
          testInFlight = false;
        } else {
          showInfoDialog("하차 알림", lastAlightTitle + "\n" + lastAlightMessage);
        }
      } else if (NextStopService.BROADCAST_PRE.equals(action)) {
        String msg = intent.getStringExtra(NextStopService.EXTRA_MESSAGE);
        if (msg != null) toast(msg);
        render();
      } else {
        render();
      }
    }
  };

  // ---------------------------------------------------------------- prefs

  private SharedPreferences settings() {
    return getSharedPreferences(AlightSettings.PREFS, Context.MODE_PRIVATE);
  }

  private boolean boolSetting(String key, boolean fallback) {
    Object v;
    try {
      // v0.1.28 감사: 손상된 설정 prefs에서 getAll() 자체가 RuntimeException을 던져도 화면 렌더·
      // 진단 보고서가 죽지 않도록 기본값으로 흡수한다(UpdateCenter.safe와 같은 기준).
      v = settings().getAll().get(key);
    } catch (RuntimeException e) {
      return fallback;
    }
    return AlightSettings.parseBool(v == null ? null : String.valueOf(v), fallback);
  }

  private void setBoolSetting(String key, boolean value) {
    // v0.1.37 감사: 손상된 설정 prefs의 edit() 예외로 토글 탭이 죽지 않는다.
    try {
      settings().edit().putString(key, AlightSettings.storeBool(value)).apply();
    } catch (RuntimeException ignored) {
    }
  }

  /** v0.1.11: 'ui' 저장소 스냅샷(테마·글래스 투명도·하단 독 설정) — 타입 안전 읽기용. */
  private Map<String, ?> uiPrefs() {
    try {
      return getSharedPreferences(GlassOpacity.PREFS, Context.MODE_PRIVATE).getAll();
    } catch (RuntimeException e) {
      return Collections.emptyMap();
    }
  }

  /** v0.1.11: 하단 독 자동 숨김 저장(공유 ui 저장소). */
  private void saveDockAutoHide(boolean on) {
    try {
      getSharedPreferences(GlassOpacity.PREFS, Context.MODE_PRIVATE)
          .edit().putString(DockMotion.P_AUTOHIDE, DockMotion.storeAutoHide(on)).apply();
    } catch (RuntimeException ignored) {
    }
  }

  /** v0.1.11: 하단 독 애니메이션 속도 저장(공유 ui 저장소). */
  private void saveDockSpeed(int speed) {
    try {
      getSharedPreferences(GlassOpacity.PREFS, Context.MODE_PRIVATE)
          .edit().putString(DockMotion.P_SPEED, DockMotion.storeSpeed(speed)).apply();
    } catch (RuntimeException ignored) {
    }
  }

  /**
   * v0.1.2: 지금 도착 알림이 어떻게 울리는지 한 줄(소리 + 진동 / 진동만 / 무음 / 알림 권한 없음).
   * AlightRunner.fire의 실제 동작과 같은 규칙(AlertMode)을 그대로 보여 준다.
   */
  private String alertModeLine() {
    return AlertMode.line(
        boolSetting(AlightSettings.KEY_VIBRATE_POPUP, AlightSettings.DEFAULT_VIBRATE_POPUP),
        boolSetting(AlightSettings.KEY_ALERT_SOUND, AlightSettings.DEFAULT_ALERT_SOUND),
        AlightRunner.notificationsAllowed(this));
  }

  /**
   * v0.1.7: 지금 도착 알림 방식(소리 + 진동 / 진동만 / 무음 / 진동만 · 권한 없음)을 카드 머리의
   * 상태 배지로 보여 준다. 무음(진동 + 알림 팝업 꺼짐)이나 알림 권한이 없으면 경고 색으로 눈에 띄게
   * 하고, 설정을 바꾸면 토글 콜백의 render()로 카드 머리 배지와 아래 한 줄이 함께 바로 바뀐다.
   */
  private TextView alertModeBadge() {
    boolean vib = boolSetting(AlightSettings.KEY_VIBRATE_POPUP, AlightSettings.DEFAULT_VIBRATE_POPUP);
    boolean sound = boolSetting(AlightSettings.KEY_ALERT_SOUND, AlightSettings.DEFAULT_ALERT_SOUND);
    boolean allowed = AlightRunner.notificationsAllowed(this);
    boolean warn = AlertMode.badgeWarning(vib, sound, allowed);
    return tag(
        AlertMode.badge(vib, sound, allowed),
        warn ? R.color.op_warning : R.color.op_primary,
        warn ? R.color.op_warning_container : R.color.op_primary_container);
  }

  /**
   * v0.1.1: 정수 설정값을 getAll()로 읽어 해석한다. 예전의 typed getInt 호출은
   * 저장된 값의 타입이 어긋나면(문자열·불리언 등) ClassCastException으로 화면을 그리다 앱을 죽였다.
   * boolSetting을 v0.0.2에서 getAll()로 바꿔 둔 것과 같은 이유다.
   */
  private int intSetting(String key, int fallback) {
    Object v;
    try {
      // v0.1.32 감사: boolSetting(v0.1.28)과 같은 기준 — 손상된 설정 prefs에서 getAll() 자체가
      // RuntimeException을 던져도 화면 렌더가 죽지 않게 기본값으로 흡수한다.
      v = settings().getAll().get(key);
    } catch (RuntimeException e) {
      return fallback;
    }
    return AlightSettings.intPref(v, fallback);
  }

  /** v0.1.1: 문자열 설정값을 getAll()로 읽는다(타입이 어긋난 값은 String.valueOf로 넘긴다). */
  private String stringSetting(String key, String fallback) {
    Object v;
    try {
      // v0.1.32 감사: intSetting·boolSetting과 같은 손상 prefs 가드.
      v = settings().getAll().get(key);
    } catch (RuntimeException e) {
      return fallback;
    }
    return v == null ? fallback : String.valueOf(v);
  }

  private int preMode() {
    return AlightSettings.normalizePreMode(intSetting(AlightSettings.KEY_PRE_MODE, AlightSettings.DEFAULT_PRE_MODE));
  }

  private int preValue() {
    return AlightSettings.normalizePreValue(preMode(), intSetting(AlightSettings.KEY_PRE_VALUE, AlightSettings.DEFAULT_PRE_VALUE));
  }

  private RouteStore routeStore() {
    if (store == null) {
      store = new RouteStore(new RouteStore.Storage() {
        @Override
        public String get(String key) {
          // v0.0.2: 저장된 값의 타입이 잘못돼도 ClassCastException으로 앱이 죽지 않게 getAll()로 읽는다.
          // v0.1.37 감사: 손상된 routes prefs 파일이 getAll()에서 RuntimeException을 던져도 화면 렌더가
          // 죽지 않게 흡수한다(settings·ui prefs와 같은 기준).
          try {
            Map<String, ?> all = getSharedPreferences(PREFS_ROUTES, Context.MODE_PRIVATE).getAll();
            Object v = all == null ? null : all.get(key);
            return v == null ? null : String.valueOf(v);
          } catch (RuntimeException e) {
            return null;
          }
        }

        @Override
        public void put(String key, String value) {
          try {
            getSharedPreferences(PREFS_ROUTES, Context.MODE_PRIVATE).edit().putString(key, value).apply();
          } catch (RuntimeException ignored) {
          }
        }
      });
    }
    return store;
  }

  /** v0.0.2: 최근 탑승 · 즐겨찾기(고정) 구간 저장소. */
  private RideBook rideBook() {
    if (rides == null) {
      rides = new RideBook(new RideBook.Storage() {
        @Override
        public String get(String key) {
          // v0.1.37 감사: 손상된 rides prefs 파일의 getAll()·edit() 예외를 흡수한다.
          try {
            Map<String, ?> all = getSharedPreferences(PREFS_RIDES, Context.MODE_PRIVATE).getAll();
            Object v = all == null ? null : all.get(key);
            return v == null ? null : String.valueOf(v);
          } catch (RuntimeException e) {
            return null;
          }
        }

        @Override
        public void put(String key, String value) {
          try {
            getSharedPreferences(PREFS_RIDES, Context.MODE_PRIVATE).edit().putString(key, value).apply();
          } catch (RuntimeException ignored) {
          }
        }
      });
    }
    return rides;
  }

  // ---------------------------------------------------------------- small helpers

  private int ink(int res) {
    return getColor(res);
  }

  private int dp(int n) {
    return Views.dp(this, n);
  }

  private void toast(String msg) {
    Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
  }

  private boolean alive() {
    return !isDestroyed() && !isFinishing();
  }

  /** v0.0.7: 지연 렌더는 파괴·종료된 화면에서 돌지 않는다. */
  private void postRender(long delayMs) {
    main.postDelayed(() -> {
      if (alive()) render();
    }, delayMs);
  }

  /** v0.0.7: 다이얼로그는 한 번에 하나만 — 새로 열 때 이전 것을 닫고, 닫히면 참조를 지운다. */
  private void presentDialog(final Dialog dialog) {
    if (dialog == null || !alive()) return;
    if (activeDialog != null && activeDialog != dialog) {
      // v0.1.0: 새 다이얼로그의 팔레트 훅을 지우지 않도록, 이전 것을 닫기 전에 참조를 먼저 비운다
      // (그렇지 않으면 이전 다이얼로그의 dismiss 리스너가 새 훅을 clear()해 버린다).
      Dialog previous = activeDialog;
      activeDialog = null;
      try {
        previous.dismiss();
      } catch (RuntimeException ignored) {
      }
    }
    activeDialog = dialog;
    // v0.1.41(PadGuard v0.3.14 파리티): 방금 띄운 다이얼로그가 어떤 이유로든 닫힐 때 한 번 실행할
    // 훅 — [되돌리기] 확인 창은 이 훅으로 undoDialogKind를 비운다(버튼·뒤로·바깥 탭·교체 모두).
    final Runnable onDismissed = dialogDismissHook;
    dialogDismissHook = null;
    dialog.setOnDismissListener(d -> {
      if (activeDialog == d) {
        activeDialog = null;
        dialogPaletteHooks.clear();
        dialogTextSizes.clear();
      }
      if (onDismissed != null) onDismissed.run();
    });
    dialog.show();
  }

  /** v0.0.7: onDestroy에서 열려 있는 다이얼로그를 닫아 창 누수를 막는다. */
  private void dismissActiveDialog() {
    Dialog d = activeDialog;
    activeDialog = null;
    dialogPaletteHooks.clear();
    dialogTextSizes.clear();
    if (d != null) {
      try {
        d.dismiss();
      } catch (RuntimeException ignored) {
      }
    }
  }

  // ---------------------------------------------------------------- v0.1.0 dialog palette refresh

  /** 새 다이얼로그를 만들기 전에 이전 다이얼로그의 팔레트 훅을 비운다. */
  private void resetDialogPaletteHooks() {
    dialogPaletteHooks.clear();
    dialogTextSizes.clear();
  }

  /** 다이얼로그 글자색을 현재 테마로 칠하고, 야간/주간 전환 시 다시 칠할 훅을 등록한다. */
  private TextView trackDialogText(TextView v, int colorRes) {
    if (v != null) {
      v.setTextColor(dialogTextColor(colorRes));
      dialogPaletteHooks.add(() -> v.setTextColor(dialogTextColor(colorRes)));
    }
    return v;
  }

  /**
   * v0.1.10: 다이얼로그 글자색은 항상 불투명(알파 255)이다. 다이얼로그 표면(LiquidGlassDrawable.dialog)은
   * 밝은/어두운 불투명 단색이므로 반투명 글자색이 섞이면 배경에 묻혀 글자가 안 보일 수 있다.
   */
  private int dialogTextColor(int colorRes) {
    return ink(colorRes) | 0xFF000000;
  }

  /** 불투명 Liquid Glass 다이얼로그 배경과 그 훅을 등록한다. */
  private void trackDialogBackground(View box) {
    if (box == null) return;
    box.setBackground(LiquidGlassDrawable.dialog(this));
    dialogPaletteHooks.add(() -> box.setBackground(LiquidGlassDrawable.dialog(this)));
  }

  /** 다이얼로그 입력칸(글자·힌트·배경)을 현재 테마로 칠한다. */
  private void applyDialogFieldPalette(EditText e) {
    if (e == null) return;
    e.setTextColor(ink(R.color.op_text));
    e.setHintTextColor(ink(R.color.op_text_muted));
    e.setBackground(Views.rounded(this, ink(R.color.op_choice_fill), 12));
  }

  /** 다이얼로그 입력칸을 현재 테마로 칠하고 다시 칠할 훅을 등록한다. */
  private EditText trackDialogField(EditText e) {
    if (e != null) {
      applyDialogFieldPalette(e);
      dialogPaletteHooks.add(() -> applyDialogFieldPalette(e));
    }
    return e;
  }

  /** 다이얼로그 버튼을 현재 테마 색으로 칠하고 다시 칠할 훅을 등록한다. */
  private Button trackDialogButton(Button b, int fillRes, int textRes) {
    if (b != null) {
      Views.applyButtonPalette(b, this, fillRes, textRes);
      dialogPaletteHooks.add(() -> Views.applyButtonPalette(b, this, fillRes, textRes));
    }
    return b;
  }

  /**
   * v0.1.12: 다이얼로그 글자 크기 — 시스템 글꼴 배율은 {@link UiScale#DIALOG_MAX_FONT_SCALE}(1.25배)까지만
   * 따른다. 기기 글꼴을 아무리 키워도 팝업 제목·본문·버튼·캡션이 상자를 밀어내거나 잘리지 않는다.
   */
  private void sizeDialogText(TextView v, int sp) {
    Views.cappedText(v, this, sp, UiScale.DIALOG_MAX_FONT_SCALE);
    // v0.1.13: 글꼴 배율·밀도가 바뀌면 열려 있는 팝업 글자도 다시 계산할 수 있게 기억한다.
    if (v != null && sp > 0) dialogTextSizes.add(new DialogTextSize(v, sp));
  }

  /**
   * v0.1.13: 시스템 글꼴 크기·화면 밀도가 바뀜 뒤 열려 있는 다이얼로그의 크기 제한 글자(제목·본문·버튼·
   * 오류·캡처·입력칸)를 새 배율(다시 1.25배 상한)로 다시 칠하고 창을 다시 잰다. v0.1.12까지는 팝업이
   * 열린 채 글꼴을 바꾸면 페이지는 다시 그려지는데 팝업 글자만 옛 px 크기로 남았다.
   */
  private void refitActiveDialogText() {
    Dialog d = activeDialog;
    if (d == null) return;
    for (DialogTextSize s : new ArrayList<>(dialogTextSizes)) {
      try {
        if (s.view != null) Views.cappedText(s.view, this, s.sp, UiScale.DIALOG_MAX_FONT_SCALE);
      } catch (RuntimeException ignored) {
      }
    }
    resizeActiveDialog();
  }

  /** 다이얼로그 보통 버튼(Views.button과 같은 모양) + 팔레트 훅. */
  private Button dialogButton(LinearLayout row, String label, Runnable action) {
    Button b = trackDialogButton(
        Views.button(row, label, action), R.color.op_primary_container, R.color.op_on_primary_container);
    sizeDialogText(b, UiScale.DIALOG_BUTTON_SP);
    return b;
  }

  /** 다이얼로그 주요 버튼(Views.primaryButton과 같은 모양) + 팔레트 훅. */
  private Button dialogPrimaryButton(LinearLayout row, String label, Runnable action) {
    Button b = trackDialogButton(Views.primaryButton(row, label, action), R.color.op_primary, R.color.op_on_primary);
    sizeDialogText(b, UiScale.DIALOG_BUTTON_SP);
    return b;
  }

  /** 다이얼로그 위험 버튼(Views.dangerButton과 같은 모양) + 팔레트 훅. */
  private Button dialogDangerButton(LinearLayout row, String label, Runnable action) {
    Button b = trackDialogButton(Views.dangerButton(row, label, action), R.color.op_danger_container, R.color.op_danger);
    sizeDialogText(b, UiScale.DIALOG_BUTTON_SP);
    return b;
  }

  /** 다이얼로그 캡션(Views.caption과 같은 색) + 팔레트 훅. */
  private TextView dialogCaption(LinearLayout parent, String text) {
    TextView v = trackDialogText(Views.caption(parent, text), R.color.op_text_muted);
    sizeDialogText(v, UiScale.DIALOG_CAPTION_SP);
    return v;
  }

  /** 다이얼로그 안 선택 칩을 선택 상태에 맞춰 다시 칠한다(choiceChip과 같은 모양: 채움 강조 대신 테두리 강조). */
  private void styleDialogChip(TextView chip, boolean selected) {
    if (chip == null) return;
    chip.setTextColor(ink(selected ? R.color.op_primary : R.color.op_text));
    GradientDrawable bg = new GradientDrawable();
    bg.setCornerRadius(dp(999));
    bg.setColor(ink(selected ? R.color.op_surface_high : R.color.op_choice_fill));
    bg.setStroke(
        selected ? dp(2) : Math.max(1, dp(1)),
        ink(selected ? R.color.op_primary : R.color.op_choice_stroke));
    chip.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33000000), bg, null));
    // v0.1.8: 다시 칠할 때 선택 상태와 TalkBack 설명도 같이 바꾼다 — 예전에는 노선 다이얼로그의
    // 지역 칩을 바꿔도 setSelected·contentDescription이 처음 선택에 머물러 TalkBack이 옛 선택을 읽었다.
    chip.setSelected(selected);
    String label = chip.getText() == null ? "" : chip.getText().toString();
    chip.setContentDescription(selected ? Lang.f("a11y_chip_selected", label) : label);
  }

  /**
   * v0.1.0: 야간/주간이 바뀐 뒤 열려 있는 다이얼로그를 닫지 않고, 등록된 훅으로 배경·글자·입력칸·
   * 버튼 색을 새 테마로 즉시 다시 칠한다.
   */
  private void restyleActiveDialog() {
    if (activeDialog == null) return;
    for (Runnable hook : new ArrayList<>(dialogPaletteHooks)) {
      try {
        hook.run();
      } catch (RuntimeException ignored) {
      }
    }
    try {
      Window w = activeDialog.getWindow();
      if (w != null) w.getDecorView().invalidate();
    } catch (RuntimeException ignored) {
    }
  }

  // ---------------------------------------------------------------- v0.1.9 dialog layout (85% height cap, scroll body, fixed buttons)

  /**
   * v0.1.9: 다이얼로그 창 폭(px) = min(520dp, 화면 폭 − 32dp). 생성할 때와 회전·멀티윈도우 크기
   * 변경 때마다 지금 configuration(가로/세로)에서 다시 계산한다.
   */
  private int dialogWindowWidthPx() {
    int widthDp = getResources().getConfiguration().screenWidthDp;
    return Math.max(1, dp(DialogFit.windowWidthDp(widthDp)));
  }

  /** v0.1.9: 다이얼로그가 쓸 수 있는 높이(px) — 현재 창 크기에서 시스템 바·컷아웃 인셋을 뺀 값. */
  private int dialogAvailableHeightPx() {
    int screenH;
    int top = 0;
    int bottom = 0;
    if (Build.VERSION.SDK_INT >= 30) {
      WindowManager wm = getWindowManager();
      android.graphics.Rect bounds = wm.getCurrentWindowMetrics().getBounds();
      screenH = bounds.height();
      WindowInsets wi = wm.getCurrentWindowMetrics().getWindowInsets();
      android.graphics.Insets sb = wi.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
      top = sb.top;
      bottom = sb.bottom;
    } else {
      screenH = getResources().getDisplayMetrics().heightPixels;
    }
    return DialogFit.availableHeightPx(screenH, top, bottom);
  }

  /**
   * v0.1.10: 다이얼로그 상자. 먼저 스크롤 본문을 뺀 <b>고정 영역</b>(패딩 + 제목 + 오류 줄 + 하단 버튼
   * 줄)을 재고, 예산 {@link DialogFit#measureCapPx}(쓸 수 있는 높이의 85% 또는 창이 준 높이)에서 그
   * 높이를 뺀 만큼을 스크롤 본문({@link CappedScrollView})의 최대 높이로 준다.
   *
   * <p>v0.1.9는 {@code ScrollView}에 {@code height=0, weight=1}을 주고 {@code onMeasure} 안에서
   * {@code lp.weight}/{@code lp.height}를 바꿨다 되돌렸다. 가로 태블릿처럼 남는 높이가 작은 창에서
   * 그 변형은 스크롤 본문을 0px로 접어 업데이트 팝업 글자가 통째로 사라졌다. 이제 스크롤 본문은
   * weight 0 · {@code WRAP_CONTENT}로 두고(LayoutParams를 측정 중에 바꾸지 않는다) 높이만
   * {@link CappedScrollView#setMaxHeight}로 제한하므로, 글자 영역은 항상 양수(남는 높이가 없을 때도
   * 72dp 바닥값)이고 내용이 짧으면 상자는 내용만큼만 커지며 길면 스크롤된다.
   */
  private final class DialogBox extends LinearLayout {
    private CappedScrollView scroll;

    DialogBox(Context c) {
      super(c);
      setOrientation(LinearLayout.VERTICAL);
    }

    /** v0.1.10: 이 상자의 스크롤 본문을 등록한다(dialogScrollBody만 호출). */
    void setScrollBody(CappedScrollView sv) {
      scroll = sv;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
      int mode = MeasureSpec.getMode(heightMeasureSpec);
      int windowSize = mode == MeasureSpec.UNSPECIFIED ? 0 : MeasureSpec.getSize(heightMeasureSpec);
      int budget = DialogFit.measureCapPx(dialogAvailableHeightPx(), windowSize);
      // 1) 고정 영역(패딩 + 제목 + 오류 줄 + 버튼 줄)의 자연 높이를 먼저 잰다. 예산에 맞춰 잘라 재면
      //    버튼 줄이 줄어든 채로 크롬에 들어가 스크롤 예산을 잘못 계산하므로, 높이는 UNSPECIFIED로 잰다.
      int padVertical = getPaddingTop() + getPaddingBottom();
      int padHorizontal = getPaddingLeft() + getPaddingRight();
      int used = padVertical;
      int naturalHeight = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);
      for (int i = 0; i < getChildCount(); i++) {
        View child = getChildAt(i);
        if (child.getVisibility() == View.GONE) continue;
        LinearLayout.LayoutParams lp = child.getLayoutParams() instanceof LinearLayout.LayoutParams
            ? (LinearLayout.LayoutParams) child.getLayoutParams()
            : new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        if (child == scroll) {
          // v0.1.39(PadCTS v1.3.21 감사 파리티): 스크롤 영역 자신의 위아래 여백도 스크롤 밖 고정 높이로
          // 센다 — 스크롤 상자가 예산을 넘기지 않게 한다.
          used += lp.topMargin + lp.bottomMargin;
          continue;
        }
        int childWidthSpec = getChildMeasureSpec(widthMeasureSpec,
            padHorizontal + lp.leftMargin + lp.rightMargin, lp.width);
        int childHeightSpec = getChildMeasureSpec(naturalHeight,
            used + lp.topMargin + lp.bottomMargin, lp.height);
        child.measure(childWidthSpec, childHeightSpec);
        used += child.getMeasuredHeight() + lp.topMargin + lp.bottomMargin;
      }
      int chromeHeight = DialogFit.chromeHeightPx(padVertical, used - padVertical);
      // 2) 예산에서 고정 영역을 뺀 나머지만 스크롤 본문에 준다(남는 높이가 없을 때만 72dp 바닥값).
      int scrollMax = 0;
      if (scroll != null) {
        scrollMax = DialogFit.scrollMaxHeightPx(budget, chromeHeight, dp(DialogFit.MIN_SCROLL_DP));
        scroll.setMaxHeight(scrollMax);
      }
      // 3) v0.1.39: 버튼이 5개 이상 세로로 쌓인 [기록 요약]처럼 고정 영역 + 최소 스크롤 높이가 85%
      // 예산을 넘으면, 예산에서 상자를 자르면 하단 버튼이 화면 밖으로 밀린다 — 그때만 상자 상한을
      // 고정 영역 + 최소 스크롤까지 늘려 버튼을 지킨다(DialogFit.boxCapPx). 내용이 짧으면 AT_MOST라
      // 상자는 자연 높이까지만 커진다.
      int boxCap = DialogFit.boxCapPx(budget, chromeHeight, scrollMax);
      // ScrollView는 weight 0 · WRAP_CONTENT라 자연 높이(최대 scrollMaxHeightPx)로 잰다.
      super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(boxCap, MeasureSpec.AT_MOST));
    }
  }

  /**
   * v0.1.10: 다이얼로그의 스크롤 본문. {@link DialogBox}가 계산한 최대 높이를 넘지 않는 AT_MOST로 잰다.
   * 부모가 준 높이 제한이 0이거나 아주 작아도(짧은 가로 창·weight 계산) 최대 높이만큼은 유지해 팝업
   * 글자가 0px로 사라지지 않는다. LayoutParams는 {@code (MATCH_PARENT, WRAP_CONTENT, weight 0)} 고정.
   */
  private static final class CappedScrollView extends ScrollView {
    private int maxHeightPx = -1;

    CappedScrollView(Context c) {
      super(c);
    }

    void setMaxHeight(int px) {
      int next = Math.max(0, px);
      if (next != maxHeightPx) {
        maxHeightPx = next;
        requestLayout();
      }
    }

    int maxHeight() {
      return maxHeightPx;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
      if (maxHeightPx >= 0) {
        int offered = MeasureSpec.getMode(heightMeasureSpec) == MeasureSpec.UNSPECIFIED
            ? maxHeightPx : MeasureSpec.getSize(heightMeasureSpec);
        heightMeasureSpec = MeasureSpec.makeMeasureSpec(
            Math.max(0, Math.min(offered, maxHeightPx)), MeasureSpec.AT_MOST);
      }
      super.onMeasure(widthMeasureSpec, heightMeasureSpec);
    }
  }

  /**
   * v0.1.10: 다이얼로그의 스크롤 본문(weight 0, WRAP_CONTENT). 내용이 길면 여기서만 스크롤되고 하단
   * 버튼은 고정된다. height=0·weight=1로 두고 측정 중에 LayoutParams를 바꾸는 v0.1.9 방식은 쓰지 않는다.
   */
  private ScrollView dialogScrollBody(DialogBox box, LinearLayout body) {
    CappedScrollView sv = new CappedScrollView(this);
    sv.setVerticalScrollBarEnabled(false);
    sv.setFillViewport(false);
    body.setOrientation(LinearLayout.VERTICAL);
    sv.addView(body, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT));
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
    lp.weight = 0f;
    box.addView(sv, lp);
    box.setScrollBody(sv);
    return sv;
  }

  /**
   * v0.1.9: 다이얼로그 창 공통 설정 — 투명 배경·폭(min(520dp, 화면−32dp))·WRAP_CONTENT 높이.
   * SOFT_INPUT_ADJUST_RESIZE로 키보드가 올라오면 창을 키보드 위로 줄여 스크롤 본문·하단 버튼이 가리지
   * 않게 하고, SOFT_INPUT_STATE_HIDDEN으로 다이얼로그를 여는 순간 첫 입력칸에 포커스가 가 키보드가
   * 저절로 올라와 폼을 가리는 일을 막는다.
   */
  private void applyDialogWindow(Window w) {
    if (w == null) return;
    w.setBackgroundDrawable(new ColorDrawable(0x00000000));
    w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        | WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN);
    w.setLayout(dialogWindowWidthPx(), WindowManager.LayoutParams.WRAP_CONTENT);
  }

  /**
   * v0.1.9: 회전·멀티윈도우 크기 변경 때 열려 있는 다이얼로그 창 폭을 새 화면에 맞춘다.
   * v0.1.10: 창 폭이 바뀌면 내용도 새 폭·새 높이 예산으로 다시 재야 하므로 데코 뷰에 requestLayout을 건다
   * (DialogBox.onMeasure가 DialogFit으로 스크롤 최대 높이를 다시 계산한다 — 스크롤 영역은 접히지 않는다).
   */
  private void resizeActiveDialog() {
    Dialog d = activeDialog;
    if (d == null) return;
    try {
      Window w = d.getWindow();
      if (w != null) {
        w.setLayout(dialogWindowWidthPx(), WindowManager.LayoutParams.WRAP_CONTENT);
        View decor = w.getDecorView();
        if (decor != null) decor.requestLayout();
      }
    } catch (RuntimeException ignored) {
    }
  }

  private void styleSystemBars() {
    boolean dark = ThemePreference.dark(this);
    Window w = getWindow();
    if (Build.VERSION.SDK_INT >= 30) {
      WindowInsetsController c = w.getInsetsController();
      if (c != null) {
        int mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
        c.setSystemBarsAppearance(dark ? 0 : mask, mask);
      }
    } else {
      w.setStatusBarColor(ink(R.color.op_background));
      w.setNavigationBarColor(ink(R.color.op_background));
      View d = w.getDecorView();
      int flags = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
      int cur = d.getSystemUiVisibility();
      d.setSystemUiVisibility(dark ? (cur & ~flags) : (cur | flags));
    }
  }

  private int currentScrollY() {
    if (scroll != null && scroll.getHeight() > 0) return scroll.getScrollY();
    return pendingScrollY;
  }

  private boolean copyToClipboard(String text) {
    // v0.1.25 (PadCTS v1.3.4 cross-patch): null text, a missing service, a null ClipData or a
    // runtime failure all report false instead of throwing.
    // v0.1.26 (PayCal v0.5.0 / PadGuard v0.2.10 cross-patch): an empty string is refused up front —
    // nothing is copied and the caller shows the failure toast instead of claiming success.
    if (text == null || text.isEmpty()) return false;
    try {
      ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
      if (cm == null) return false;
      ClipData clip = ClipData.newPlainText("NextStop", text);
      if (clip == null) return false;
      cm.setPrimaryClip(clip);
      return true;
    } catch (RuntimeException e) {
      return false;
    }
  }

  private void requestNotifPermissionIfNeeded() {
    if (Build.VERSION.SDK_INT >= 33
        && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
      try {
        requestPermissions(new String[] {Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIF);
      } catch (RuntimeException ignored) {
      }
    }
  }

  @Override
  public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
    super.onRequestPermissionsResult(requestCode, permissions, grantResults);
    if (requestCode == REQ_GPS) {
      boolean granted = grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED;
      if (granted) {
        setBoolSetting(AlightSettings.KEY_GPS, true);
        NextStopService.syncGps(this);
      } else {
        setBoolSetting(AlightSettings.KEY_GPS, false);
        toast("위치 권한이 필요합니다");
      }
      render();
    } else {
      render();
    }
  }

  // ---------------------------------------------------------------- section / chips

  /** 탭 안의 뚜렷하게 구분되는 섹션 머리글: 보조 라벨 + 제목 + 설명. */
  private void section(LinearLayout page, String overline, String title, String summary) {
    LinearLayout box = new LinearLayout(this);
    box.setOrientation(LinearLayout.VERTICAL);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
    // v0.1.19: 8 / 16 / 24 spacing — section title 24 dp above, 8 dp internal, same left start line.
    lp.setMargins(0, dp(UiSpec.SECTION_GAP), 0, dp(UiSpec.GROUP_GAP));
    TextView ov = new TextView(this);
    ov.setText(overline);
    ov.setTextSize(Views.LABEL);
    ov.setTypeface(Views.medium());
    ov.setLetterSpacing(0.12f);
    ov.setTextColor(ink(R.color.op_text_secondary));
    box.addView(ov);
    TextView tt = new TextView(this);
    tt.setText(title);
    tt.setTextSize(Views.HEADING);
    tt.setTypeface(Views.medium());
    tt.setTextColor(ink(R.color.op_text));
    LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-1, -2);
    tlp.setMargins(0, dp(UiSpec.GROUP_GAP), 0, 0);
    box.addView(tt, tlp);
    if (summary != null && !summary.isEmpty()) {
      TextView ss = new TextView(this);
      ss.setText(summary);
      ss.setTextSize(Views.CAPTION);
      ss.setTextColor(ink(R.color.op_text_secondary));
      ss.setLineSpacing(0, 1.15f);
      LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
      slp.setMargins(0, dp(UiSpec.GROUP_GAP), 0, 0);
      box.addView(ss, slp);
    }
    page.addView(box, lp);
  }

  private HorizontalScrollView scrollRow(LinearLayout row) {
    HorizontalScrollView h = new HorizontalScrollView(this);
    h.setHorizontalScrollBarEnabled(false);
    h.setClipToPadding(false);
    h.addView(row, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT));
    return h;
  }

  private LinearLayout chipRow() {
    LinearLayout row = new LinearLayout(this);
    row.setOrientation(LinearLayout.HORIZONTAL);
    row.setPadding(0, 0, 0, 0);
    return row;
  }

  private TextView choiceChip(String label, boolean selected, Runnable onClick) {
    TextView t = new TextView(this);
    t.setText(label);
    // v0.1.19: 칩 터치 영역 48dp · 13sp 상한 · 좌우 16dp/위아래 8dp 패딩 · 선택은 채움 강조가 아닌
    // 테두리 강조(강조색은 핵심 CTA 한 곳만).
    Views.cappedText(t, this, UiScale.CHIP_SP, UiScale.BUTTON_MAX_FONT_SCALE);
    t.setTypeface(Views.medium());
    t.setTextColor(ink(selected ? R.color.op_primary : R.color.op_text));
    GradientDrawable bg = new GradientDrawable();
    bg.setCornerRadius(dp(999));
    if (selected) {
      bg.setColor(ink(R.color.op_surface_high));
      bg.setStroke(dp(2), ink(R.color.op_primary));
    } else {
      bg.setColor(ink(R.color.op_choice_fill));
      bg.setStroke(Math.max(1, dp(1)), ink(R.color.op_choice_stroke));
    }
    t.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33000000), bg, null));
    t.setPadding(dp(16), dp(8), dp(16), dp(8));
    t.setMinHeight(dp(UiScale.CHIP_MIN_HEIGHT_DP));
    t.setGravity(Gravity.CENTER);
    t.setClickable(true);
    t.setFocusable(true);
    // v0.1.7: TalkBack이 "전체"인지 "전체 (선택됨)"인지 읽어 주도록 선택 상태를 알린다.
    t.setSelected(selected);
    t.setContentDescription(selected ? Lang.f("a11y_chip_selected", label) : label);
    t.setOnClickListener(v -> onClick.run());
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
    lp.setMargins(0, 0, dp(8), 0);
    t.setLayoutParams(lp);
    return t;
  }

  private TextView tag(String text, int fgRes, int bgRes) {
    TextView t = new TextView(this);
    t.setText(text);
    t.setTextSize(11);
    t.setTypeface(Views.medium());
    t.setTextColor(ink(fgRes));
    t.setBackground(Views.rounded(this, ink(bgRes), 999));
    t.setPadding(dp(8), dp(8), dp(8), dp(8));
    t.setSingleLine(true);
    return t;
  }

  /**
   * v0.1.19: 보조 필 버튼 — 13sp 상한, 48dp 터치 높이, 좌우 16dp 패딩, 최소 폭 48dp.
   * 줄 안에서 나란히 놓인 버튼 사이 간격은 8dp다.
   */
  private Button smallButton(String label, boolean primary, Runnable action) {
    Button b = new Button(this);
    b.setText(label);
    b.setAllCaps(false);
    Views.cappedText(b, this, UiScale.SMALL_BUTTON_SP, UiScale.BUTTON_MAX_FONT_SCALE);
    b.setTypeface(Views.medium());
    b.setTextColor(ink(primary ? R.color.op_on_primary : R.color.op_on_primary_container));
    b.setStateListAnimator(null);
    b.setBackgroundTintList(null);
    b.setBackground(new RippleDrawable(
        ColorStateList.valueOf(0x33000000),
        Views.rounded(this, ink(primary ? R.color.op_primary : R.color.op_primary_container), 12),
        null));
    b.setMinHeight(dp(UiScale.SMALL_BUTTON_HEIGHT_DP));
    b.setMinimumHeight(dp(UiScale.SMALL_BUTTON_HEIGHT_DP));
    b.setMinWidth(dp(UiScale.BUTTON_MIN_WIDTH_DP));
    b.setPadding(dp(UiScale.SMALL_BUTTON_SIDE_PAD_DP), dp(8), dp(UiScale.SMALL_BUTTON_SIDE_PAD_DP), dp(8));
    b.setOnClickListener(v -> action.run());
    return b;
  }

  /**
   * v0.1.19: 입력칸 — 14sp 상한, 48dp 터치 높이, 좌우 16dp · 위아래 8dp 패딩, 동심원 8dp 모서리.
   */
  private EditText field(String hint, String value, int inputType) {
    EditText e = new EditText(this);
    e.setHint(hint);
    e.setText(value == null ? "" : value);
    Views.cappedText(e, this, UiScale.INPUT_SP, UiScale.BUTTON_MAX_FONT_SCALE);
    e.setTextColor(ink(R.color.op_text));
    e.setHintTextColor(ink(R.color.op_text_muted));
    e.setBackground(Views.rounded(this, ink(R.color.op_choice_fill), 12));
    e.setPadding(dp(16), dp(8), dp(16), dp(8));
    e.setInputType(inputType);
    e.setSingleLine(true);
    e.setMinHeight(dp(UiScale.FIELD_MIN_HEIGHT_DP));
    return e;
  }
  // ---------------------------------------------------------------- render

  private void render() {
    if (!alive()) return;
    // v0.1.14: 하차 기록은 서비스가 알림 순간에 저장한다(화면이 꺼져 있어도) — 그리기 전에 다시 읽는다.
    if (rides != null) rides.reloadHistory();
    int oldY = scrollToTopNext ? 0 : currentScrollY();
    scrollToTopNext = false;
    pendingScrollY = oldY;
    styleSystemBars();
    frame.setBackgroundColor(ink(R.color.op_background));
    frame.removeAllViews();
    dockView = null;
    tripClockView = null;
    tripRemainView = null;
    tripHeroSubView = null;
    tripRemainDetailView = null;
    tripEtaView = null;
    tripGpsView = null;
    tripProgress = null;
    stationSearchEdit = null;
    stationListBox = null;
    busListBox = null;
    portEdit = null;
    triggerLabelEdit = null;
    preMinutesEdit = null;
    portBox = null;
    apiKeyEdit = null;
    urlRowBox = null;
    urlRowRefs.clear();
    shortcutSummaryView = null;
    shortcutCopyView = null;
    shortcutCheckCallout = null;
    shortcutCheckSummary = null;
    quickRidesBox = null;
    savedRoutesBox = null;
    updateBusyView = null;
    updateBusySpinner = null;
    updateAnnounceKey = "";

    LinearLayout shell = new LinearLayout(this);
    shell.setOrientation(LinearLayout.VERTICAL);
    shell.addView(topBar());

    LinearLayout page = Views.page(this);
    buildPage(page);
    // v0.1.43(SmoothOS v0.6.4 · PadCTS v1.3.25 파리티): 칩·바로가기로 적용 필터가 직전 렌더와 달라졌으면
    // 새로 그린 칩 중 그 필터의 칩(해제는 전체 칩)에 TalkBack 포커스를 옮길 준비를 한다 — 페이지를 통째로
    // 다시 그리므로 아래 frame 조립 뒤에 태그로 찾아 포커스한다.
    final String checkNow = UpdateHistory.normalizeFilter(historyFilter);
    final String dlNow = DownloadHistory.normalizeFilter(downloadFilter);
    if (lastRenderedCheckFilter != null && !checkNow.equals(lastRenderedCheckFilter)) {
      pendingChipFocusTag = "check:" + checkNow;
    }
    if (lastRenderedDlFilter != null && !dlNow.equals(lastRenderedDlFilter)) {
      pendingChipFocusTag = "dl:" + dlNow;
    }
    lastRenderedCheckFilter = checkNow;
    lastRenderedDlFilter = dlNow;
    scroll = Views.scroll(page);
    scroll.setBackgroundColor(0x00000000);
    shell.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
    frame.addView(shell, new FrameLayout.LayoutParams(-1, -1));

    // v0.1.19: 바깥 28dp 캡슐 + 4dp 패딩 = 24dp 선택 알약(동심원) · 높이 64dp · 좌우 16dp 여백.
    int navWidth = Math.min(dp(UiSpec.BAR_MAX_WIDTH),
        Math.max(dp(UiSpec.BAR_MIN_WIDTH),
            getResources().getDisplayMetrics().widthPixels - dp(UiSpec.BAR_MARGIN_H) * 2));
    FrameLayout.LayoutParams navLp = new FrameLayout.LayoutParams(navWidth, dp(Views.NAV_BAR_HEIGHT_DP));
    navLp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
    navLp.bottomMargin = dp(Views.NAV_BAR_MARGIN_DP);
    dockView = GlassDock.wrap(scroll, bottomNav(), UiSpec.BAR_SHADOW_PAD);
    // v0.1.9: 페이지를 다시 그리는 동안 키보드가 떠 있었으면 새 독도 숨긴 채로 그린다.
    dockView.setVisibility(imeShowing ? View.GONE : View.VISIBLE);
    frame.addView(dockView, navLp);
    lastRenderedTabIndex = tabIndex(tab);
    animateIndicator = false;

    final ScrollView target = scroll;
    if (oldY > 0) {
      target.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
        @Override
        public void onLayoutChange(View v, int left, int top, int right, int bottom, int oldLeft, int oldTop, int oldRight, int oldBottom) {
          target.removeOnLayoutChangeListener(this);
          if (target == scroll) target.scrollTo(0, oldY);
        }
      });
    }
    scheduleTripTick();
    scheduleUpdateProgressTick();
    // v0.1.43(SmoothOS v0.6.4 · PadCTS v1.3.25 파리티): 필터 칩·[기록 요약] 바로가기 뒤 새로 그린 칩에
    // TalkBack 포커스를 옮기고 보이도록 스크롤한다(페이지를 통째로 다시 그리므로 참조가 아니라 태그로 찾는다).
    final String chipFocusTag = pendingChipFocusTag;
    pendingChipFocusTag = "";
    if (!chipFocusTag.isEmpty()) {
      final ScrollView chipHost = scroll;
      chipHost.post(() -> {
        if (chipHost != scroll || !alive()) return;
        View chip = chipHost.findViewWithTag(chipFocusTag);
        if (chip != null) focusChipView(chip);
      });
    }
  }

  /**
   * v0.1.43(SmoothOS v0.6.4 · PadCTS v1.3.25 파리티): 새로 그린 필터 칩 하나에 포커스를 주고 그 스크롤
   * 조상이 화면 안으로 가져오게 한다 — TalkBack이 방금 고른 칩(또는 해제 뒤 전체 칩)을 이어 읽는다.
   */
  private static void focusChipView(View chip) {
    chip.setFocusableInTouchMode(true);
    chip.requestFocus();
    android.graphics.Rect r = new android.graphics.Rect();
    chip.getDrawingRect(r);
    chip.requestRectangleOnScreen(r, false);
  }

  private View topBar() {
    // v0.1.21 landscape/wide audit (PadCTS v1.2.8 교차): 페이지가 960dp 상한으로 가운데 정렬되므로
    // 상단 바도 같은 960dp 상한 컨테이너로 감싸 왼쪽 시작선을 페이지와 일치시킨다.
    FrameLayout wrap = new FrameLayout(this);
    LinearLayout bar = Views.clamped(this);
    bar.setGravity(Gravity.CENTER_VERTICAL);
    // v0.1.19: 한 시작선 — 왼쪽 패딩을 페이지 여백(16/24dp)과 맞춘다.
    bar.setPadding(dp(Views.wide(this) ? UiSpec.PAGE_SIDE_WIDE : UiSpec.PAGE_SIDE_NARROW), dp(UiSpec.GROUP_GAP), dp(UiSpec.GROUP_GAP), dp(UiSpec.GROUP_GAP));
    ImageView logo = new ImageView(this);
    logo.setImageResource(logoRes(iconChoice));
    logo.setContentDescription("NextStop");
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(32), dp(32));
    lp.setMargins(0, 0, dp(UiSpec.GROUP_GAP), 0);
    bar.addView(logo, lp);
    LinearLayout words = new LinearLayout(this);
    words.setOrientation(LinearLayout.VERTICAL);
    TextView brand = new TextView(this);
    brand.setText("NextStop");
    brand.setTextSize(Views.TITLE);
    brand.setTypeface(Views.medium());
    brand.setTextColor(ink(R.color.op_text));
    words.addView(brand);
    TextView sub = new TextView(this);
    sub.setText("부산·양산 하차 알림 & 영상 일시정지");
    sub.setTextSize(11);
    sub.setTextColor(ink(R.color.op_text_muted));
    // v0.1.21 큰 글꼴: 1.3×~2.0×에서 한 줄 잘림 대신 두 줄까지 줄바꿈.
    sub.setSingleLine(false);
    sub.setMaxLines(2);
    sub.setEllipsize(TextUtils.TruncateAt.END);
    words.addView(sub);
    bar.addView(words, new LinearLayout.LayoutParams(0, -2, 1));
    final boolean dark = ThemePreference.dark(this);
    ImageButton themeBtn = Views.iconButton(
        this,
        dark ? R.drawable.op_ic_light_mode : R.drawable.op_ic_dark_mode,
        dark ? "라이트 모드로 전환" : "다크 모드로 전환",
        () -> {
          if (updateBusy || updateChecking) return;
          ThemePreference.setDark(this, !dark);
          recreate();
        });
    // v0.1.11: 업데이트 확인·내려받기 중에는 테마 전환이 잠긴다(예전에는 왜 안 되는지 표시가 없었다).
    if (updateBusy || updateChecking) themeBtn.setAlpha(0.45f);
    bar.addView(themeBtn);
    wrap.addView(bar, new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER_HORIZONTAL));
    return wrap;
  }

  private static int logoRes(String id) {
    switch (IconChoice.normalize(id)) {
      case "dark":
        return R.mipmap.ic_launcher_dark_round;
      case "light":
        return R.mipmap.ic_launcher_light_round;
      case "subway":
        return R.mipmap.ic_launcher_subway_round;
      case "bus":
        return R.mipmap.ic_launcher_bus_round;
      default:
        return R.mipmap.ic_launcher_classic_round;
    }
  }

  private static int iconPreviewRes(String id) {
    switch (IconChoice.normalize(id)) {
      case "dark":
        return R.drawable.ic_icon_preview_dark;
      case "light":
        return R.drawable.ic_icon_preview_light;
      case "subway":
        return R.drawable.ic_icon_preview_subway;
      case "bus":
        return R.drawable.ic_icon_preview_bus;
      default:
        return R.drawable.ic_icon_preview_classic;
    }
  }

  private static String normalizeTab(String value) {
    return TAB_BUS.equals(value) || TAB_SETTINGS.equals(value) ? value : TAB_SUBWAY;
  }

  private static int tabIndex(String value) {
    for (int i = 0; i < TABS.length; i++) if (TABS[i].equals(value)) return i;
    return 0;
  }

  private void selectTab(String next) {
    String target = normalizeTab(next);
    if (target.equals(tab)) return;
    tab = target;
    scrollToTopNext = true;
    animateIndicator = true;
    render();
  }

  /**
   * v0.1.19: 하단 플로팅 캡슐 탭 바 — {@link LiquidGlassTabBar} 가 드래그 선택·1.07× 잡기 확대·스프링
   * 스냅·햅틱을 맡고, 선택 알약은 캡슐 드로어블 안에서 24dp 동심원으로 그려진다. 탭 전후 위치는
   * {@link #lastRenderedTabIndex} → 현재 탭으로 스프링 슬라이드된다.
   */
  private View bottomNav() {
    String[] labels = {"지하철", "버스", "연동·설정"};
    int speed = DockMotion.speedFrom(uiPrefs());
    return new LiquidGlassTabBar(
        this, labels, TAB_ICONS, tabIndex(tab), lastRenderedTabIndex, animateIndicator, speed,
        index -> selectTab(TABS[index]));
  }

  private void buildPage(LinearLayout page) {
    if (TAB_BUS.equals(tab)) {
      buildBusPage(page);
    } else if (TAB_SETTINGS.equals(tab)) {
      buildSettingsPage(page);
    } else {
      buildSubwayPage(page);
    }
    footer(page);
  }

  private void footer(LinearLayout page) {
    String ver = versionLabel();
    TextView f = Views.caption(page, "NextStop" + (ver.isEmpty() ? "" : " " + ver) + " · 부산·양산 하차 알림 & 영상 일시정지 · WaraGe");
    f.setGravity(Gravity.CENTER_HORIZONTAL);
    LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) f.getLayoutParams();
    lp.setMargins(0, dp(16), 0, dp(24));
  }

  private String versionLabel() {
    try {
      String v = Build.VERSION.SDK_INT >= 33
          ? getPackageManager().getPackageInfo(getPackageName(), PackageManager.PackageInfoFlags.of(0)).versionName
          : getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
      return v == null || v.trim().isEmpty() ? "" : "v" + v.trim();
    } catch (PackageManager.NameNotFoundException | RuntimeException e) {
      return "";
    }
  }

  // ================================================================ TAB 1 — 지하철

  private void buildSubwayPage(LinearLayout page) {
    // v0.1.19: 장황한 설명문은 걷어 내고, 첫 화면은 히어로 카드 → 빠른 시작 → 역 선택 순으로 정리한다.
    Views.header(page, "지하철", "부산·양산 도시철도", null);

    boolean active = NextStopService.tripActive();
    // v0.1.22: 첫 구간이 끝나 [탑승 확인]을 기다리는 환승 대기 상태.
    final TransferLink.Segment waitingNext = active ? null : NextStopService.transferNext();
    boolean waiting = waitingNext != null && waitingNext.valid();
    section(page, "RIDE", active ? "하차 카운트다운" : (waiting ? "환승 대기" : "탑승 준비"), null);
    if (active) {
      buildActiveTripCard(page);
    } else {
      if (waiting) {
        // v0.1.22: 환승 대기 — 다음 노선·방향·목적지를 크게 보여 주고 [탑승 확인]을 기다린다.
        buildTransferWaitCard(page, waitingNext);
      } else {
        // v0.1.19: 첫 화면 히어로 — 고른 구간을 크게 보여 주고 핵심 [출발] 버튼 하나만 둔다.
        buildIdleHeroCard(page);
      }
      // v0.0.2: 최근 탑승 · 즐겨찾기(고정) · 추천 프리셋을 RIDE 맨 위에 둔다(1탭 시작).
      // v0.1.14: 출퇴근/귀가 원탭 바로가기 한 줄을 맨 위에 두고, 최근 하차 알림 기록 카드를 아래에 둔다.
      buildCommuteBar(page);
      buildQuickStartCard(page);
      buildIdleTripCard(page);
      buildTripHistoryCard(page);
      buildTransferLinksCard(page);
    }

    section(page, "LINE", "노선 선택", "양산선 · 2호선 양산중앙은 2026-12-31 개통 예정");
    buildLineChips(page);
    MetroData.Line line = MetroData.line(selectedLineId);
    if (line == null) {
      line = MetroData.line("1");
      selectedLineId = line.id;
    }
    buildLineInfoCard(page, line);

    section(page, "STATION", "역 선택 · " + line.shortName, null);
    buildSelectionCard(page, line);
    buildStationListCard(page, line);
  }

  /**
   * v0.1.22 (이슈 #1 2차 검수): 환승 대기 카드 — 첫 구간이 끝난 뒤 다음 노선·방향·목적지를 큰 글씨로
   * 보여 주고, 사용자가 [탑승 확인]을 누를 때에만 두 번째 타이머를 시작한다(대기 시간은 실측 평균에 들지 않는다).
   */
  private void buildTransferWaitCard(LinearLayout page, final TransferLink.Segment next) {
    transferCancelArmedAt = 0L;
    LinearLayout card = Views.card(page);
    final MetroData.Line line = next.line();
    final String alias = line == null ? "" : rideBook().alias(line.id, next.from, next.to);
    final long waitStartedAt = NextStopService.transferWaitStartedAt();
    Views.overline(card, TransferLink.waitingOverline(next));
    TextView hero = Views.heroNumber(card, TransferLink.waitingHero(next, alias));
    hero.setSingleLine(false);
    hero.setMaxLines(2);
    hero.setContentDescription("환승 대기 · " + TransferLink.describeSegment(next));
    // v0.1.23: 첫 구간이 끝난 뒤 기다린 시간 — 대기 시간은 실측 평균에 들지 않는다.
    final TextView elapsed = Views.caption(
        card, TransferLink.waitingElapsedText(waitStartedAt, System.currentTimeMillis()));
    // v0.1.26 TalkBack: contentDescription이 글자를 덮어쓰지 않도록 실제 경과 시간까지 읽는다.
    elapsed.setContentDescription("환승 대기 경과 시간 · " + elapsed.getText());
    Views.caption(card, TransferLink.waitingDetail(next));
    // v0.1.23: 다음 구간 요약(별칭·방향·정거장·예상 시간·미리 알림 계획).
    Views.caption(card, TransferLink.waitingNextSummary(next, alias, preMode(), preValue()));
    // v0.1.24: 3구간 연결(환승 2회)이면 대기 뒤에 이어질 세 번째 구간도 한 줄로 보여 준다.
    final TransferLink.Segment after = NextStopService.transferAfterNext();
    if (after != null && after.valid()) {
      final MetroData.Line afterLine = after.line();
      final String afterAlias = afterLine == null ? "" : rideBook().alias(afterLine.id, after.from, after.to);
      Views.caption(card, TransferLink.waitingAfterLine(after, afterAlias));
    }
    View rule = new View(this);
    rule.setBackgroundColor(ink(R.color.op_outline));
    LinearLayout.LayoutParams ruleLp = new LinearLayout.LayoutParams(-1, Math.max(1, dp(1)));
    ruleLp.setMargins(0, dp(UiSpec.GROUP_GAP), 0, dp(UiSpec.TWO));
    card.addView(rule, ruleLp);
    LinearLayout btns = Views.actions(card);
    // v0.1.24: 연결의 몇 번째 구간인지(2 또는 3)를 토스트로 밝힌다 — 서비스가 대기를 지우기 전에 읽는다.
    final int boardOrder = NextStopService.transferOrder();
    Button board = Views.primaryButton(btns, TransferLink.BOARD_LABEL, () -> {
      // v0.1.26 감사: 6시간을 넘긴 대기는 재시작 복원 경로처럼 여기서도 만료로 보고 탑승하지 않는다.
      if (TransferLink.waitExpired(waitStartedAt, System.currentTimeMillis())) {
        transferCancelArmedAt = 0L;
        NextStopService.cancelTransfer(this);
        toast("환승 대기 시간이 6시간을 넘어 만료되었습니다");
        postRender(200);
        return;
      }
      transferCancelArmedAt = 0L;
      NextStopService.boardTransfer(this);
      toast(TransferLink.boardToast(next, boardOrder));
      postRender(250);
    });
    // v0.1.26 TalkBack: 3구간 연결의 마지막 대기는 "세 번째 타이머 시작"으로 바르게 읽는다.
    board.setContentDescription(TransferLink.boardDescription(next, boardOrder));
    // v0.1.23: [환승 취소]는 두 번 눌러 확인한다 — 첫 탭에 라벨이 [환승 취소 확인]으로 바뀌고 4초 안에
    // 한 번 더 누르면 버린다(실수로 다음 구간을 잃지 않게). 새 다이얼로그 없이 인라인 확인.
    final Button cancel = Views.dangerButton(btns, TransferLink.CANCEL_LABEL, () -> {});
    cancel.setOnClickListener(v -> {
      long now = System.currentTimeMillis();
      boolean waitingNow = NextStopService.transferWaiting();
      if (TransferLink.cancelConfirmDue(transferCancelArmedAt, now)) {
        transferCancelArmedAt = 0L;
        NextStopService.cancelTransfer(this);
        toast(waitingNow ? "환승 대기를 취소했습니다" : "이미 끝난 환승 대기입니다");
        postRender(200);
        return;
      }
      transferCancelArmedAt = now;
      cancel.setText(TransferLink.CANCEL_CONFIRM_LABEL);
      cancel.setContentDescription(TransferLink.cancelConfirmNote());
      toast(TransferLink.cancelConfirmNote());
      cancel.postDelayed(() -> {
        if (transferCancelArmedAt > 0L
            && !TransferLink.cancelConfirmDue(transferCancelArmedAt, System.currentTimeMillis())) {
          transferCancelArmedAt = 0L;
          cancel.setText(TransferLink.CANCEL_LABEL);
          cancel.setContentDescription(TransferLink.cancelDescription(next));
        }
      }, TransferLink.CANCEL_CONFIRM_MS + 50L);
    });
    cancel.setContentDescription(TransferLink.cancelDescription(next));
    Views.caption(card, TransferLink.waitingNote(boardOrder));
    // v0.1.23: 경과 시간은 카드가 화면에 붙어 있는 동안 30초마다 갱신한다(떼면 멈춤).
    scheduleWaitElapsedTick(elapsed, waitStartedAt);
  }

  /** v0.1.23: 환승 대기 경과 시간을 30초마다 다시 그린다 — 화면을 떠난 TextView는 멈춘다. */
  private void scheduleWaitElapsedTick(final TextView elapsed, final long waitStartedAt) {
    if (elapsed == null || waitStartedAt <= 0L) return;
    elapsed.postDelayed(new Runnable() {
      @Override
      public void run() {
        if (!elapsed.isAttachedToWindow()) return;
        elapsed.setText(TransferLink.waitingElapsedText(waitStartedAt, System.currentTimeMillis()));
        elapsed.setContentDescription("환승 대기 경과 시간 · " + elapsed.getText());
        elapsed.postDelayed(this, 30000L);
      }
    }, 30000L);
  }

  /**
   * v0.1.19 첫 화면 히어로(탑승 전): 고른 구간을 초대형 숫자 자리에 크게 보여 주고, 도착 예정·걸리는
   * 시간을 한 줄로, 심플한 1dp 구분선과 핵심 [출발] 버튼 하나만 둔다. 구간을 아직 고르지 않았으면
   * "어디로 갈까요?"와 안내 한 줄만 보여 준다.
   */
  private void buildIdleHeroCard(LinearLayout page) {
    LinearLayout card = Views.card(page);
    MetroData.Line line = MetroData.line(selectedLineId);
    if (line == null) {
      line = MetroData.line("1");
      selectedLineId = line.id;
    }
    boolean valid = boardIdx >= 0 && boardIdx < line.stations.length
        && targetIdx >= 0 && targetIdx < line.stations.length;
    MetroData.Trip trip = valid ? MetroData.trip(line, boardIdx, targetIdx) : null;
    if (trip == null) valid = false;
    String big = valid
        ? line.stations[boardIdx].name + " → " + line.stations[targetIdx].name
        : "어디로 갈까요?";
    Views.overline(card, valid ? "NEXT TRIP · " + line.shortName : "NEXT STOP");
    TextView hero = Views.heroNumber(card, big);
    hero.setSingleLine(false);
    hero.setMaxLines(2);
    Views.caption(card, valid
        ? "정거장 " + trip.stops + "개 · " + trip.estMinutes + "분 · " + etaForMinutes(trip.estMinutes)
        : "아래에서 노선과 승차역 · 하차역을 고르세요");
    View rule = new View(this);
    rule.setBackgroundColor(ink(R.color.op_outline));
    LinearLayout.LayoutParams ruleLp = new LinearLayout.LayoutParams(-1, Math.max(1, dp(1)));
    ruleLp.setMargins(0, dp(UiSpec.GROUP_GAP), 0, dp(UiSpec.TWO));
    card.addView(rule, ruleLp);
    if (valid) {
      final MetroData.Line fl = line;
      final int fb = boardIdx;
      final int ft = targetIdx;
      LinearLayout btns = Views.actions(card);
      Views.primaryButton(btns, "출발", () -> startSubwayTrip(fl, fb, ft));
    }
  }

  private void buildActiveTripCard(LinearLayout page) {
    LinearLayout card = Views.card(page);
    // v0.1.19: 첫 화면은 히어로 숫자 + 진행선 + 핵심 버튼만 남기고, 나머지 상세 안내·보정·공유는
    // "자세히 보기" 안으로 접는다. 화면이 접혀 있어도 기능과 동작은 그대로다.
    LinearLayout details = new LinearLayout(this);
    details.setOrientation(LinearLayout.VERTICAL);

    // v0.1.17: 정체·지연(±분 보정 또는 실측 평균보다 긴 예상)이면 예상 도착 시각이 어떻게 바뀌었는지
    // 자세히 보기 맨 위에서 먼저 보여 준다. 바뀐 것이 없으면 아무것도 붙이지 않고, 일시정지 중에는
    // 예정 시각이 흐르지 않으므로(아래 일시정지 안내가 이미 있음) 중복해서 붙이지 않는다.
    if (!NextStopService.tripPaused()) {
      final RideBook.HistoryEntry delayRide = rideBook().pendingRide();
      final int delayAvg = tripAverageMinutes(delayRide);
      final long delayTotal = NextStopService.tripTotalMs();
      final long delayAdjust = NextStopService.tripAdjustMs();
      final String delayLine = DelayNotice.line(
          System.currentTimeMillis(), NextStopService.tripRemainingMs(), delayTotal, delayAdjust,
          delayAvg, TimeZone.getDefault());
      if (!delayLine.isEmpty()) {
        Views.callout(details, DelayNotice.late(delayTotal, delayAdjust, delayAvg) ? Views.Tone.WARNING : Views.Tone.INFO,
            DelayNotice.TITLE, delayLine);
      }
    }

    // ---- HERO: 남은 정거장(또는 남은 분) 초대형 숫자 + 도착 예정 시각 + 심플한 진행선 ----
    LinearLayout heroHead = new LinearLayout(this);
    heroHead.setOrientation(LinearLayout.HORIZONTAL);
    heroHead.setGravity(Gravity.CENTER_VERTICAL);
    TextView heroLabel = new TextView(this);
    heroLabel.setText(NextStopService.tripLabel());
    heroLabel.setTextSize(Views.CAPTION);
    heroLabel.setTypeface(Views.medium());
    heroLabel.setTextColor(ink(R.color.op_text_secondary));
    heroLabel.setSingleLine(true);
    heroLabel.setEllipsize(TextUtils.TruncateAt.END);
    heroHead.addView(heroLabel, new LinearLayout.LayoutParams(0, -2, 1f));
    heroHead.addView(tag(NextStopService.tripPaused() ? "일시정지" : "진행 중", R.color.op_primary, R.color.op_primary_container));
    LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(-1, -2);
    hlp.setMargins(0, 0, 0, dp(UiSpec.GROUP_GAP));
    card.addView(heroHead, hlp);

    tripRemainView = Views.heroNumber(card, heroLine());
    tripRemainView.setContentDescription(remainLine());

    LinearLayout subRow = new LinearLayout(this);
    subRow.setOrientation(LinearLayout.HORIZONTAL);
    subRow.setGravity(Gravity.CENTER_VERTICAL);
    tripEtaView = new TextView(this);
    tripEtaView.setText(tripEtaText());
    tripEtaView.setTextSize(Views.BODY);
    tripEtaView.setTypeface(Views.medium());
    tripEtaView.setTextColor(ink(R.color.op_text_secondary));
    subRow.addView(tripEtaView, new LinearLayout.LayoutParams(-2, -2));
    tripHeroSubView = new TextView(this);
    tripHeroSubView.setText(StopEstimate.heroSubline(NextStopService.tripRemainingMs()));
    tripHeroSubView.setTextSize(Views.BODY);
    tripHeroSubView.setTypeface(Views.medium());
    tripHeroSubView.setTextColor(ink(R.color.op_text_secondary));
    LinearLayout.LayoutParams shlp = new LinearLayout.LayoutParams(-2, -2);
    shlp.setMargins(dp(UiSpec.GROUP_GAP), 0, 0, 0);
    subRow.addView(tripHeroSubView, shlp);
    LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(-1, -2);
    subLp.setMargins(0, 0, 0, dp(UiSpec.TWO));
    card.addView(subRow, subLp);

    tripProgress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
    tripProgress.setMax(1000);
    tripProgress.setProgress(progressOf());
    tripProgress.setProgressTintList(ColorStateList.valueOf(ink(R.color.op_primary)));
    tripProgress.setProgressBackgroundTintList(ColorStateList.valueOf(ink(R.color.op_surface_high)));
    LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(-1, dp(8));
    plp.setMargins(0, 0, 0, dp(UiSpec.TWO));
    card.addView(tripProgress, plp);

    // ---- 핵심 원탭 버튼 1개(일시정지/재개) + 알림 취소 ----
    LinearLayout btns = Views.actions(card);
    if (NextStopService.tripPaused()) {
      Views.primaryButton(btns, "재개", () -> {
        NextStopService.resumeTrip(this);
        postRender(200);
      });
    } else {
      Views.primaryButton(btns, "일시정지", () -> {
        NextStopService.pauseTrip(this);
        postRender(200);
      });
    }
    Views.dangerButton(btns, "알림 취소", () -> {
      NextStopService.cancelTrip(this);
      postRender(200);
    });

    // ---- 자세히 보기: 남은 시간 시계 · 추정/보정 · 실측 평균 · 환승역 · 공유 · 상태 한 줄 ----
    LinearLayout row = new LinearLayout(this);
    row.setOrientation(LinearLayout.HORIZONTAL);
    row.setGravity(Gravity.CENTER_VERTICAL);
    LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
    rlp.setMargins(0, 0, 0, dp(UiSpec.GROUP_GAP));
    details.addView(row, rlp);

    tripClockView = new TextView(this);
    tripClockView.setText(NextStopService.formatClock(NextStopService.tripRemainingMs()));
    // v0.1.13: 카운트다운 시계도 글꼴 배율 1.2배 상한(32sp → 최대 38.4sp) — 시스템 글꼴을 키운 기기에서
    // 시계만 64sp로 커져 오른쪽 남은 정거장·도착 시각 줄을 밀어내지 않게 한다.
    Views.cappedText(tripClockView, this, UiScale.CLOCK_SP, UiScale.BUTTON_MAX_FONT_SCALE);
    tripClockView.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
    tripClockView.setFontFeatureSettings(UiSpec.TABULAR_FEATURES);
    tripClockView.setTextColor(ink(R.color.op_text));
    row.addView(tripClockView, new LinearLayout.LayoutParams(0, -2, 1f));

    tripRemainDetailView = new TextView(this);
    tripRemainDetailView.setText(remainLine());
    tripRemainDetailView.setTextSize(Views.CAPTION);
    tripRemainDetailView.setTypeface(Views.medium());
    tripRemainDetailView.setTextColor(ink(R.color.op_text_secondary));
    tripRemainDetailView.setGravity(Gravity.END);
    row.addView(tripRemainDetailView, new LinearLayout.LayoutParams(-2, -2));

    // v0.1.15: 같은 구간 최근 하차 기록이 2회 이상 쌓였으면 실측 평균 소요 시간 제안 칩을 보여 준다.
    // 하차 기록(RideBook.HistoryEntry)은 최신순 최대 10건이고, 같은 노선·승차역·하차역(같은 방향)의
    // 소요 시간 평균만 쓴다. 누르면 지금 예상 시간(원래 예상 + 지금 보정)을 그 평균에 맞춘다.
    final RideBook.HistoryEntry pendingRide = rideBook().pendingRide();
    if (pendingRide != null && pendingRide.subway()) {
      final List<RideBook.HistoryEntry> recentHistory = rideBook().history();
      final int avgCount = RideAverage.sampleCount(recentHistory, pendingRide.lineId, pendingRide.from, pendingRide.to);
      if (avgCount >= RideAverage.MIN_SAMPLES) {
        final int avgMinutes = RideAverage.averageMinutes(recentHistory, pendingRide.lineId, pendingRide.from, pendingRide.to);
        final long avgMinMs = RideAverage.minMs(recentHistory, pendingRide.lineId, pendingRide.from, pendingRide.to);
        final long avgMaxMs = RideAverage.maxMs(recentHistory, pendingRide.lineId, pendingRide.from, pendingRide.to);
        final int avgDelta = RideAverage.deltaMinutes(NextStopService.tripTotalMs(), NextStopService.tripAdjustMs(), avgMinutes);
        LinearLayout avgRow = new LinearLayout(this);
        avgRow.setOrientation(LinearLayout.HORIZONTAL);
        avgRow.setGravity(Gravity.CENTER_VERTICAL);
        avgRow.setPadding(0, dp(8), dp(8), 0);
        Button applyAvg = smallButton(
            avgDelta == 0 ? RideAverage.appliedLabel(avgMinutes) : RideAverage.chipLabel(avgMinutes),
            avgDelta != 0, () -> {
              if (avgDelta == 0) {
                toast(RideAverage.alreadyToast());
                return;
              }
              NextStopService.adjustTrip(this, avgDelta);
              toast(RideAverage.appliedToast(avgMinutes));
              postRender(200);
            });
        // v0.1.16: TalkBack에도 표본 수·신뢰도 배지·편차를 함께 알린다.
        applyAvg.setContentDescription("최근 " + avgCount + "회(신뢰도 " + RideAverage.reliability(avgCount)
            + ") 실측 평균 " + avgMinutes + "분으로 남은 시간 맞추기");
        avgRow.addView(applyAvg);
        details.addView(scrollRow(avgRow), new LinearLayout.LayoutParams(-1, -2));
        // v0.1.16: 평균 소요시간과 함께 편차(최소~최대 범위)·표본 수·실측 신뢰도 배지를 한 줄로 보여 준다.
        Views.caption(details, RideAverage.note(avgCount, avgMinutes, avgMinMs, avgMaxMs));
      }
      // v0.1.16: 환승역 알림 — 구간 안에 거치는 환승역(예: 연산·교대·동래)을 골라 1정거장 전에 한 번 알림.
      final List<TransferAlert.Candidate> transferPicks = TransferAlert.candidates(pendingRide);
      if (!transferPicks.isEmpty()) {
        final int transferTotalStops = NextStopService.tripTotalStops();
        Views.caption(details, "환승역 알림 — 거치는 환승역을 고르면 시간 기준 약 1정거장 전에 한 번 알려 드립니다.");
        LinearLayout transferRow = new LinearLayout(this);
        transferRow.setOrientation(LinearLayout.HORIZONTAL);
        transferRow.setGravity(Gravity.CENTER_VERTICAL);
        transferRow.setPadding(0, dp(8), dp(8), 0);
        final String currentStation = NextStopService.transferStation();
        final int currentLeft = NextStopService.transferStopsLeft();
        boolean noneSelected = currentLeft <= 0;
        // v0.1.18: 고른 환승역의 stopsBefore — 바로 다음 역(1)이면 남은 정거장 표시를 실제 거리로 고친다.
        int currentStopsBefore = 0;
        if (!noneSelected) {
          for (int k = 0; k < transferPicks.size(); k++) {
            TransferAlert.Candidate cand = transferPicks.get(k);
            if (cand.station.equals(currentStation)
                && TransferAlert.alertStopsLeft(transferTotalStops, cand.stopsBefore) == currentLeft) {
              currentStopsBefore = cand.stopsBefore;
              break;
            }
          }
        }
        TextView noneChip = choiceChip(TransferAlert.NONE_LABEL, noneSelected, () -> {
          NextStopService.setTransferAlert("", 0);
          toast(TransferAlert.clearToast());
          postRender(150);
        });
        transferRow.addView(noneChip);
        for (int k = 0; k < transferPicks.size(); k++) {
          final TransferAlert.Candidate c = transferPicks.get(k);
          final int left = TransferAlert.alertStopsLeft(transferTotalStops, c.stopsBefore);
          if (left <= 0) continue;
          boolean sel = !noneSelected && left == currentLeft && c.station.equals(currentStation);
          TextView chip = choiceChip(TransferAlert.chipLabel(c), sel, () -> {
            NextStopService.setTransferAlert(c.station, left);
            toast(TransferAlert.setToast(c.station, c.stopsBefore));
            postRender(150);
          });
          chip.setContentDescription(c.station + (c.transferText.isEmpty() ? "" : " (" + c.transferText + " 환승)")
              + (c.stopsBefore == 1 ? " — 다음 역에 닿을 때 환승역 알림" : " — 시간 기준 약 1정거장 전 환승역 알림"));
          transferRow.addView(chip);
        }
        details.addView(scrollRow(transferRow), new LinearLayout.LayoutParams(-1, -2));
        String transferStatus = TransferAlert.status(currentStation, currentLeft,
            NextStopService.tripRemainingStops(), NextStopService.transferAlertFired(), currentStopsBefore);
        if (!transferStatus.isEmpty()) Views.caption(details, transferStatus);
      }
    }

    // v0.1.15: 출발 지연 / 조기 도착에 맞춰 남은 시간을 −1분 / +1분 / +5분으로 실시간 미세 조정.
    // 가로 스크롤 안에 두어 360dp에서도 잘리지 않는다.
    Views.caption(details, "출발이 늦어지거나 일찍 오면 남은 시간을 조정하세요(−1분 · +1분 · +5분).");
    LinearLayout adjustRow = new LinearLayout(this);
    adjustRow.setOrientation(LinearLayout.HORIZONTAL);
    adjustRow.setGravity(Gravity.CENTER_VERTICAL);
    adjustRow.setPadding(0, dp(8), dp(8), 0);
    details.addView(scrollRow(adjustRow), new LinearLayout.LayoutParams(-1, -2));
    final int[] deltas = {-1, 1, 5};
    for (int k = 0; k < deltas.length; k++) {
      final int delta = deltas[k];
      String label = (delta > 0 ? "+" : "−") + Math.abs(delta) + "분";
      Button adj = smallButton(label, false, () -> {
        NextStopService.adjustTrip(this, delta);
        toast(delta > 0 ? Math.abs(delta) + "분 늦춰 도착 시각을 연장했습니다" : Math.abs(delta) + "분 앞당겨 도착 시각을 줄였습니다");
        postRender(200);
      });
      adj.setContentDescription(delta > 0 ? Math.abs(delta) + "분 지연 보정" : Math.abs(delta) + "분 조기 도착 보정");
      if (k > 0) {
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(-2, -2);
        alp.setMargins(dp(8), 0, 0, 0);
        adjustRow.addView(adj, alp);
      } else {
        adjustRow.addView(adj);
      }
    }

    if (NextStopService.tripPaused()) {
      Views.callout(details, Views.Tone.WARNING, "일시정지됨", "재개를 누르면 남은 시간부터 이어서 셉니다.");
    }
    Views.caption(details, StopEstimate.cardPreLine(
        NextStopService.tripPreMode(), NextStopService.tripPreValue(), NextStopService.tripTotalStops()));
    // v0.1.2: 이 구간에서 도착 알림이 소리·진동·무음 중 무엇으로 울리는지 한 줄로 표시한다.
    Views.caption(details, alertModeLine());
    // v0.1.3: 보정이 실제로 적용됐는지·얼마나 더해졌는지 한 줄로 보여 준다.
    Views.caption(details, CountdownNote.adjustLine(NextStopService.tripAdjustMs(), NextStopService.tripTotalMs()));
    // v0.1.15: 도착 예정 시각 공유용 한 줄 복사(카카오지하철·지하철종결자의 '도착시간 공유'에서 착안 —
    // 앱 SDK 없이 클립보드에 넣어 메신저에 붙여넣는다). 일시정지 중에는 예정 시각 대신 일시정지 중으로 적는다.
    LinearLayout shareRow = new LinearLayout(this);
    shareRow.setOrientation(LinearLayout.HORIZONTAL);
    shareRow.setGravity(Gravity.CENTER_VERTICAL);
    shareRow.setPadding(0, dp(8), dp(8), 0);
    Button shareBtn = smallButton("도착 시각 복사", false, () -> {
      final boolean paused = NextStopService.tripPaused();
      final long remaining = NextStopService.tripRemainingMs();
      final String lineName = pendingRide != null ? pendingRide.lineName : "";
      final int preMode = NextStopService.tripPreMode();
      final int preValue = NextStopService.tripPreValue();
      // v0.1.16: 노선명·예정 도착·미리 알림 시각을 선택적으로 담은 상세 한 줄(빈 값은 구간째 빠진다).
      final String msg = paused
          ? ArrivalShare.pausedDetailMessage(NextStopService.tripLabel(), lineName,
              ArrivalShare.preAlertSetting(preMode, preValue))
          : ArrivalShare.detailMessage(NextStopService.tripLabel(), lineName,
              System.currentTimeMillis(), remaining,
              ArrivalShare.preAlertText(System.currentTimeMillis(), remaining, NextStopService.tripTotalMs(),
                  preMode, preValue, NextStopService.tripTotalStops(), NextStopService.tripPreAlertFired(),
                  TimeZone.getDefault()),
              TimeZone.getDefault());
      toast(copyToClipboard(msg) ? ArrivalShare.copiedToast() : ArrivalShare.failedToast());
    });
    shareBtn.setContentDescription("도착 예정 시각을 메신저 공유용 한 줄로 복사");
    shareRow.addView(shareBtn);
    details.addView(scrollRow(shareRow), new LinearLayout.LayoutParams(-1, -2));
    if (NextStopService.gpsListening()) {
      tripGpsView = Views.caption(details, "GPS: " + (NextStopService.gpsFixText().isEmpty() ? "위치 받는 중…" : NextStopService.gpsFixText()));
    }

    // 자세히 보기는 기본 접힘 — 필요할 때만 펼쳐 본다.
    LinearLayout more = Views.disclosure(card, "자세히 보기", "trip_details", false);
    more.addView(details, new LinearLayout.LayoutParams(-1, -2));
  }

  private String remainLine() {
    // v0.1.17: 남은 정거장은 실시간 위치가 아니라 남은 시간 비율로 계산한 추정치라 '시간 기준 약 N정거장'으로 적는다.
    return StopEstimate.remainingLabel(
        NextStopService.tripRemainingMs(), NextStopService.tripTotalMs(), NextStopService.tripTotalStops());
  }

  /** v0.1.19 첫 화면 히어로 숫자: 남은 정거장(시간 기준 추정) 또는 남은 분, 도착이면 "곧 도착". */
  private String heroLine() {
    return StopEstimate.heroHeadline(
        NextStopService.tripRemainingMs(), NextStopService.tripTotalMs(), NextStopService.tripTotalStops());
  }

  /**
   * v0.1.17: 진행 중인 탑승 구간의 실측 평균 분(같은 구간 표본 2회 이상일 때만, 없으면 0).
   * 정체·지연 안내({@link DelayNotice})가 실측 평균과 ±분 보정을 함께 쓰도록 한다.
   */
  private int tripAverageMinutes(RideBook.HistoryEntry pendingRide) {
    if (pendingRide == null || !pendingRide.subway()) return 0;
    List<RideBook.HistoryEntry> hist = rideBook().history();
    if (RideAverage.sampleCount(hist, pendingRide.lineId, pendingRide.from, pendingRide.to) < RideAverage.MIN_SAMPLES) {
      return 0;
    }
    return RideAverage.averageMinutes(hist, pendingRide.lineId, pendingRide.from, pendingRide.to);
  }

  /** v0.0.2: 지금 시각 + 남은 시간 = 도착 예정 HH:MM. 일시정지 중에는 시각이 흐르지 않으므로 문구만 둔다. */
  private String tripEtaText() {
    if (NextStopService.tripPaused()) return "일시정지 중";
    return ClockText.arrivalLabel(System.currentTimeMillis(), NextStopService.tripRemainingMs(), TimeZone.getDefault());
  }

  /** v0.0.2: "지금 출발하면 도착 예정 HH:MM" (구간 선택 카드용). */
  private String etaForMinutes(int minutes) {
    return ClockText.arrivalLabel(System.currentTimeMillis(), Math.max(1, minutes) * 60000L, TimeZone.getDefault());
  }

  private int progressOf() {
    // v0.1.3: 보정(±1/±2분)을 반영한 전체 시간 기준 진행률 — 연장하면 뒤로, 단축하면 앞으로 간다.
    return CountdownNote.progressPermille(
        NextStopService.tripTotalMs(), NextStopService.tripAdjustMs(), NextStopService.tripRemainingMs());
  }

  private void buildIdleTripCard(LinearLayout page) {
    LinearLayout card = Views.card(page);
    Views.cardHeader(card, "STATUS", "탑승 중인 노선이 없습니다", "위 빠른 시작에서 한 번에 출발하거나, 아래에서 승차역과 하차역을 고르면 예상 소요 시간과 정거장 수를 계산해 드립니다.");
    if (lastAlightTitle != null) {
      Views.callout(card, Views.Tone.SUCCESS, "최근 하차 알림 · " + lastAlightTitle,
          lastAlightMessage + (lastAlightPauseText == null || lastAlightPauseText.isEmpty() ? "" : "\n" + lastAlightPauseText));
    } else {
      Views.caption(card, "미리 알림 설정: " + AlightSettings.preLabel(preMode(), preValue()) + " (연동·설정 탭에서 변경)");
    }
  }

  /**
   * v0.0.2: RIDE 맨 위 빠른 시작 카드.
   *
   * <p>하차 알림을 시작한 구간은 최근 탑승에 자동 기록되고 ★로 고정(즐겨찾기)할 수 있다. 기록이
   * 없으면 추천 프리셋(노포→양산중앙 · 서면→노포 · 서면→해운대)을 보여 주고, 각 항목은
   * [시작] 1탭으로 카운트다운을 바로 시작하며 ↔ 버튼으로 반대 방향도 바로 시작한다.
   */
  private void buildQuickStartCard(LinearLayout page) {
    LinearLayout card = Views.card(page);
    final List<RideBook.Ride> quick = rideBook().quickList();
    Views.cardHeaderBadge(card, "QUICK START",
        tag(quick.isEmpty() ? "추천 프리셋" : "최근 " + quick.size() + "개", R.color.op_primary, R.color.op_primary_container),
        "빠른 시작 · 최근 탑승 / 즐겨찾기",
        quick.isEmpty()
            ? "아직 최근 탑승 기록이 없습니다. 아래 추천 프리셋으로 1탭 출발해 보세요."
            : "한 번 누르면 바로 카운트다운을 시작합니다. ↔ 반대 방향 · ★ 고정(즐겨찾기) · ✎ 별칭.");

    if (quick.isEmpty()) {
      for (RideBook.Ride r : RideBook.presets()) addQuickRideRow(card, r, true);
      return;
    }
    // v0.0.8: 최근·즐겨찾기 구간 빠른 검색(별칭·역 이름 부분 일치) + 범위 필터(전체 / ★ 즐겨찾기 / 최근).
    boolean hasPinned = false;
    boolean hasUnpinned = false;
    for (RideBook.Ride r : quick) {
      if (r.pinned) hasPinned = true;
      else hasUnpinned = true;
    }
    // v0.1.11: 범위 안에 구간이 사라졌으면(마지막 고정 해제 등) 전체로 되돌려 빈 목록·사라진 칩을 막는다.
    String reconciledScope = QuickFilter.reconcileScope(quickScope, hasPinned, hasUnpinned);
    if (!reconciledScope.equals(QuickFilter.normalizeScope(quickScope))) quickScope = reconciledScope;
    String[] scopes = {QuickFilter.SCOPE_ALL, QuickFilter.SCOPE_PINNED, QuickFilter.SCOPE_RECENT};
    LinearLayout scopeRow = chipRow();
    for (String sc : scopes) {
      if (QuickFilter.SCOPE_PINNED.equals(sc) && !hasPinned) continue;
      if (QuickFilter.SCOPE_RECENT.equals(sc) && !hasUnpinned) continue;
      scopeRow.addView(choiceChip(QuickFilter.scopeLabel(sc), sc.equals(QuickFilter.normalizeScope(quickScope)), () -> {
        quickScope = QuickFilter.normalizeScope(sc);
        render();
      }));
    }
    LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
    slp.setMargins(0, dp(8), 0, dp(8));
    card.addView(scrollRow(scopeRow), slp);

    EditText quickSearch = field("빠른 시작 검색 (별칭·역)", quickQuery, InputType.TYPE_CLASS_TEXT);
    quickSearch.setSingleLine(true);
    quickSearch.setContentDescription("빠른 시작 구간 검색 · 별칭과 역 이름");
    quickSearch.addTextChangedListener(new TextWatcher() {
      @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
      @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
      @Override public void afterTextChanged(Editable s) {
        quickQuery = s == null ? "" : s.toString();
        renderQuickRides();
      }
    });
    LinearLayout.LayoutParams qlp = new LinearLayout.LayoutParams(-1, -2);
    qlp.setMargins(0, 0, 0, dp(8));
    card.addView(quickSearch, qlp);

    quickRidesBox = new LinearLayout(this);
    quickRidesBox.setOrientation(LinearLayout.VERTICAL);
    card.addView(quickRidesBox, new LinearLayout.LayoutParams(-1, -2));
    renderQuickRides();

    if (hasUnpinned) {
      LinearLayout row = new LinearLayout(this);
      row.setOrientation(LinearLayout.HORIZONTAL);
      LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
      rp.setMargins(0, dp(8), 0, 0);
      card.addView(row, rp);
      row.addView(smallButton("최근 기록 지우기", false, () -> {
        rideBook().clearRecent();
        render();
      }));
    }
    Views.caption(card, "최근 탑승은 " + RideBook.MAX_RECENT + "개, 고정한 즐겨찾기는 " + RideBook.MAX_PINNED + "개까지 보관합니다. 검색은 별칭·역 이름 부분 일치입니다.");
  }

  /**
   * v0.1.14: 출퇴근/귀가 원탭 바로가기 — 메인을 어지럽히지 않는 한 줄 컴팩트 영역(최대 2개).
   * 출근·퇴근·귀가 같은 별칭을 먼저 고르고, 없으면 ★ 즐겨찾기 상위, 그다음 최근 탑승 순이다.
   * 기록이 없으면 영역 자체를 그리지 않는다. 버튼을 한 번 누르면 바로 카운트다운을 시작한다.
   */
  private void buildCommuteBar(LinearLayout page) {
    final List<RideBook.Ride> picks = CommuteShortcuts.picks(rideBook());
    if (picks.isEmpty()) return;
    LinearLayout card = Views.card(page);
    // 한 줄 컴팩트: 기본 카드(위 18dp·아래 20dp)보다 좁은 위아래 여백.
    card.setPadding(dp(24), dp(8), dp(24), dp(8));
    LinearLayout row = new LinearLayout(this);
    row.setOrientation(LinearLayout.HORIZONTAL);
    row.setGravity(Gravity.CENTER_VERTICAL);
    card.addView(row, new LinearLayout.LayoutParams(-1, -2));
    TextView title = new TextView(this);
    title.setText("원탭 출퇴근");
    title.setTextSize(Views.CAPTION + 1);
    title.setTypeface(Views.medium());
    title.setTextColor(ink(R.color.op_primary));
    title.setSingleLine(true);
    row.addView(title, new LinearLayout.LayoutParams(-2, -2));
    LinearLayout btns = new LinearLayout(this);
    btns.setOrientation(LinearLayout.HORIZONTAL);
    btns.setGravity(Gravity.CENTER_VERTICAL);
    btns.setPadding(dp(8), 0, dp(8), 0);
    for (int i = 0; i < picks.size(); i++) {
      final RideBook.Ride ride = picks.get(i);
      final MetroData.Line line = ride.line();
      if (line == null) continue;
      final String rideAlias = rideBook().alias(line.id, ride.from, ride.to);
      Button b = smallButton(CommuteShortcuts.label(ride, rideAlias), i == 0,
          () -> startSubwayTrip(line, ride.fromIndex(), ride.toIndex()));
      b.setContentDescription(CommuteShortcuts.description(ride, rideAlias, line.shortName));
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
      if (i > 0) lp.setMargins(dp(8), 0, 0, 0);
      btns.addView(b, lp);
    }
    // 360dp에서도 버튼이 잘리지 않게 가로 스크롤 안에 둔다.
    row.addView(scrollRow(btns), new LinearLayout.LayoutParams(0, -2, 1f));
  }

  /**
   * v0.1.14: 최근 하차 알림 기록 카드 — 로컬 전용(최대 10건). 접힌 상태에서는 최신 1건 요약 한 줄,
   * 펼치면 건별 노선명·완료 시각·소요 시간과 [삭제], 아래에 [기록 전체 지우기].
   */
  private void buildTripHistoryCard(LinearLayout page) {
    final List<RideBook.HistoryEntry> entries = rideBook().history();
    LinearLayout card = Views.card(page);
    Views.cardHeaderBadge(card, "RECENT ALIGHTS",
        tag(entries.isEmpty() ? "기록 없음" : entries.size() + "건", R.color.op_primary, R.color.op_primary_container),
        "최근 하차 알림 기록",
        "하차 알림이 울린 탑승을 최근 " + RideBook.MAX_HISTORY + "건까지 이 기기에만 저장합니다(노선명 · 완료 시각 · 소요 시간).");
    final long now = System.currentTimeMillis();
    final TimeZone tz = TimeZone.getDefault();
    if (entries.isEmpty()) {
      Views.caption(card, HistoryText.EMPTY_SUMMARY);
      return;
    }
    Views.caption(card, HistoryText.summary(entries, now, tz));
    // v0.1.16: 최신 기록의 구간에 같은 방향 실측 표본이 2회 이상이면 평균·편차(최소~최대)·신뢰도 배지를 한 줄 더 보여 준다.
    final RideBook.HistoryEntry latestEntry = entries.get(0);
    if (latestEntry.subway()) {
      String segSummary = RideAverage.summary(entries, latestEntry.lineId, latestEntry.from, latestEntry.to);
      if (!segSummary.isEmpty()) Views.caption(card, segSummary);
    }
    if (!historyExpanded) {
      LinearLayout row = Views.actions(card);
      Button open = Views.button(row, "기록 펼치기 · " + entries.size() + "건", () -> {
        historyExpanded = true;
        render();
      });
      open.setContentDescription("최근 하차 기록 " + entries.size() + "건 펼치기");
      return;
    }
    for (int i = 0; i < entries.size(); i++) {
      if (i > 0) Views.divider(card);
      addHistoryRow(card, i, entries.get(i), now, tz);
    }
    LinearLayout row = Views.actions(card);
    Views.button(row, "접기", () -> {
      historyExpanded = false;
      render();
    });
    Views.dangerButton(row, "기록 전체 지우기", this::confirmClearHistory);
  }

  /** v0.1.14: 하차 기록 한 줄 — 제목(별칭/구간), 노선명 · 완료 시각 · 소요 시간, [삭제]. */
  private void addHistoryRow(LinearLayout card, final int index, final RideBook.HistoryEntry e, long now, TimeZone tz) {
    LinearLayout box = new LinearLayout(this);
    box.setOrientation(LinearLayout.VERTICAL);
    box.setPadding(0, dp(8), 0, dp(8));
    final String desc = HistoryText.describe(index, e, now, tz);
    // v0.1.16: 이 기록이 평소(같은 구간 실측 평균)보다 얼마나 다른지·신뢰도 배지. 표본 1회 이하면 빈 문자열.
    final String badge = RideAverage.entryBadge(e, rideBook().history());
    box.setContentDescription(badge.isEmpty() ? desc : desc + " · " + badge);
    TextView title = new TextView(this);
    title.setText(e.label);
    title.setTextSize(Views.BODY + 1);
    title.setTypeface(Views.medium());
    title.setTextColor(ink(R.color.op_text));
    // 긴 노선명·별칭(합법 상한 60자)은 두 줄까지 보여 주고 그 뒤는 말줄임 — 360dp에서도 버튼을 밀지 않는다.
    title.setMaxLines(2);
    title.setEllipsize(TextUtils.TruncateAt.END);
    box.addView(title, new LinearLayout.LayoutParams(-1, -2));
    LinearLayout metaRow = new LinearLayout(this);
    metaRow.setOrientation(LinearLayout.HORIZONTAL);
    metaRow.setGravity(Gravity.CENTER_VERTICAL);
    TextView meta = Views.caption(metaRow, HistoryText.line(e, now, tz));
    meta.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
    // v0.1.22: 지하철 구간 기록은 같은 구간으로 바로 다시 탈 수 있다(지난 탑승과 같은 구간이면 보정 프리셋도 이어서).
    if (RideRestart.restarteable(e)) {
      Button again = smallButton("다시 타기", true, () -> restartFromHistory(e));
      again.setContentDescription(e.label + " 구간으로 다시 타기");
      LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(-2, -2);
      alp.setMargins(dp(8), 0, 0, 0);
      metaRow.addView(again, alp);
    }
    Button del = smallButton("삭제", false, () -> {
      if (rideBook().removeHistoryAt(index)) {
        toast("기록을 지웠습니다");
      }
      render();
    });
    del.setContentDescription(desc);
    LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(-2, -2);
    dlp.setMargins(dp(8), 0, 0, 0);
    metaRow.addView(del, dlp);
    box.addView(metaRow, new LinearLayout.LayoutParams(-1, -2));
    if (!badge.isEmpty()) Views.caption(box, badge);
    card.addView(box, new LinearLayout.LayoutParams(-1, -2));
  }

  /**
   * v0.1.22: 최근 하차 기록 한 건을 같은 구간으로 [다시 타기]. 저장된 마지막 탑승과 같은 구간이면 지난 탑승의
   * ±분 보정값을 프리셋으로 이어 쓰고, 아니면 보정 없이 시작한다(다른 구간의 보정을 섞지 않는다).
   */
  private void restartFromHistory(final RideBook.HistoryEntry e) {
    if (!RideRestart.restarteable(e)) return;
    MetroData.Line line = MetroData.line(e.lineId);
    if (line == null) return;
    final int from = line.indexOf(e.from);
    final int to = line.indexOf(e.to);
    final Map<String, ?> all = settings().getAll();
    final int preset = RideRestart.presetFor(
        line.id, e.from, e.to,
        AlightSettings.intPref(all.get(AlightSettings.KEY_LAST_TRIP_ADJUST), 0),
        AlightSettings.prefText(all.get(AlightSettings.KEY_LAST_TRIP_LINE)),
        AlightSettings.prefText(all.get(AlightSettings.KEY_LAST_TRIP_FROM)),
        AlightSettings.prefText(all.get(AlightSettings.KEY_LAST_TRIP_TO)));
    // v0.1.23 안정화: 계획(Plan)을 한 번 더 검증해 깨진 기록·범위 밖 값으로는 시작하지 않는다.
    RideRestart.Plan plan = RideRestart.fromHistory(
        e, "", preMode(), preValue(),
        AlightSettings.intPref(all.get(AlightSettings.KEY_LAST_TRIP_ADJUST), 0),
        AlightSettings.prefText(all.get(AlightSettings.KEY_LAST_TRIP_LINE)),
        AlightSettings.prefText(all.get(AlightSettings.KEY_LAST_TRIP_FROM)),
        AlightSettings.prefText(all.get(AlightSettings.KEY_LAST_TRIP_TO)));
    if (plan == null || !plan.valid() || plan.adjustMinutes != preset) return;
    startSubwayTrip(line, from, to, preset, RideRestart.restartNote(preset));
  }

  /** v0.1.14: 최근 하차 기록 전체 지우기 확인(기존 유리 다이얼로그, 새 다이얼로그 없음). */
  private void confirmClearHistory() {
    showGlassDialog("최근 하차 기록을 지울까요?",
        "이 기기에 저장된 최근 하차 알림 기록 " + rideBook().historyCount()
            + "건을 모두 지웁니다. 즐겨찾기·최근 탑승과는 별개이며 되돌릴 수 없습니다.",
        "전체 지우기", "취소", () -> {
          rideBook().clearHistory();
          historyExpanded = false;
          toast("최근 하차 기록을 지웠습니다");
          render();
        }, null, false);
  }

  /** v0.0.8: 빠른 시작 목록만 다시 그린다(검색 입력의 포커스를 유지하기 위해 카드 전체를 다시 그리지 않는다). */
  private void renderQuickRides() {
    if (quickRidesBox == null) return;
    quickRidesBox.removeAllViews();
    List<RideBook.Ride> all = rideBook().quickList();
    String scope = QuickFilter.normalizeScope(quickScope);
    List<RideBook.Ride> shown = QuickFilter.filterRides(all, rideBook(), quickQuery, scope);
    String q = quickQuery == null ? "" : quickQuery.trim();
    boolean filtered = !q.isEmpty() || !QuickFilter.SCOPE_ALL.equals(scope);
    if (shown.isEmpty()) {
      Views.caption(quickRidesBox, q.isEmpty()
          ? "이 범위에 보여 줄 구간이 없습니다."
          : "'" + q + "'에 해당하는 최근·즐겨찾기 구간이 없습니다.");
      LinearLayout clearRow = Views.actions(quickRidesBox);
      Views.button(clearRow, "검색·필터 지우기", () -> {
        quickQuery = "";
        quickScope = QuickFilter.SCOPE_ALL;
        render();
      });
      return;
    }
    if (filtered) {
      Views.caption(quickRidesBox, "검색 결과 " + shown.size() + "개 · 전체 " + all.size() + "개 · " + QuickFilter.scopeLabel(scope));
    }
    for (int i = 0; i < shown.size(); i++) {
      if (i > 0) Views.divider(quickRidesBox);
      addQuickRideRow(quickRidesBox, shown.get(i), false);
    }
  }

  private void addQuickRideRow(LinearLayout card, final RideBook.Ride ride, boolean preset) {
    final MetroData.Line line = ride.line();
    final int from = ride.fromIndex();
    final int to = ride.toIndex();
    final MetroData.Trip trip = line == null ? null : MetroData.trip(line, from, to);
    if (trip == null) return;

    LinearLayout box = new LinearLayout(this);
    box.setOrientation(LinearLayout.VERTICAL);
    box.setPadding(0, dp(8), 0, dp(8));
    card.addView(box, new LinearLayout.LayoutParams(-1, -2));

    TextView title = new TextView(this);
    // v0.0.4: 구간 별칭(예: 출근길)을 붙였으면 제목으로 보여 주고, 아래 메타에 원래 구간을 적는다.
    final String rideAlias = rideBook().alias(line.id, ride.from, ride.to);
    title.setText((ride.pinned ? "★ " : "") + (rideAlias.isEmpty() ? ride.title() : rideAlias));
    title.setTextSize(Views.BODY + 1);
    title.setTypeface(Views.medium());
    title.setTextColor(ink(R.color.op_text));
    title.setSingleLine(true);
    title.setEllipsize(TextUtils.TruncateAt.END);
    box.addView(title, new LinearLayout.LayoutParams(-1, -2));

    String meta = (preset ? "추천 · " : "") + (rideAlias.isEmpty() ? "" : ride.title() + " · ") + line.shortName + " · 정거장 " + trip.stops + "개 · 약 " + trip.estMinutes + "분";
    if (line.openingSoon()) meta += " · 개통 예정";
    // v0.0.3: 양산선은 1호선(노포)·2호선(양산중앙) 환승 노선임을 메타에 분명히 적는다.
    if ("yangsan".equals(line.id)) meta += " · 노포(1호선)·양산중앙(2호선) 환승";
    Views.caption(box, meta);

    LinearLayout btns = new LinearLayout(this);
    btns.setOrientation(LinearLayout.HORIZONTAL);
    btns.setGravity(Gravity.CENTER_VERTICAL);
    btns.setPadding(0, dp(8), 0, 0);
    // v0.0.3: 360dp 창·큰 글꼴에서도 세 버튼이 잘리지 않게 가로 스크롤 안에 둔다.
    box.addView(scrollRow(btns), new LinearLayout.LayoutParams(-1, -2));

    Button start = smallButton("시작", true, () -> startSubwayTrip(line, from, to));
    start.setContentDescription(ride.title() + " 하차 알림 시작");
    btns.addView(start);

    Button reverse = smallButton("↔ 반대로", false, () -> startSubwayTrip(line, to, from));
    reverse.setContentDescription("반대 방향으로 시작: " + ride.to + " → " + ride.from);
    LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-2, -2);
    rlp.setMargins(dp(8), 0, 0, 0);
    btns.addView(reverse, rlp);

    final boolean pinnedNow = rideBook().isPinned(line.id, ride.from, ride.to);
    Button pin = smallButton(pinnedNow ? "★ 고정됨" : "☆ 고정", false, () -> {
      rideBook().togglePin(line.id, ride.from, ride.to, System.currentTimeMillis());
      render();
    });
    pin.setContentDescription(pinnedNow ? ride.title() + " 고정 해제" : ride.title() + " 즐겨찾기 고정");
    LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(-2, -2);
    plp.setMargins(dp(8), 0, 0, 0);
    btns.addView(pin, plp);

    // v0.0.4: 구간 별칭(이름 붙이기) — 예: "출근길", "양가 가는 길".
    Button aliasBtn = smallButton(rideAlias.isEmpty() ? "✎ 별칭" : "✎ 별칭 편집", false, () -> showAliasDialog(line, ride));
    aliasBtn.setContentDescription(ride.title() + " 별칭 설정");
    LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(-2, -2);
    alp.setMargins(dp(8), 0, 0, 0);
    btns.addView(aliasBtn, alp);

    // v0.1.22 (이슈 #1 2차 검수): ★즐겨찾기 두 구간을 연결해 첫 구간이 끝나면 '환승 대기'로 이어 탄다.
    // v0.1.24: 연결 목록(여러 쌍)에서 찾고, 2구간 연결에는 세 번째 구간(환승 2회)도 이어 붙인다.
    final String linkRaw = AlightSettings.prefText(settings().getAll().get(AlightSettings.KEY_TRANSFER_LINK));
    final TransferLink.Link link = pinnedNow ? TransferLink.forFirst(linkRaw, line.id, ride.from, ride.to) : null;
    if (pinnedNow) {
      LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-2, -2);
      tlp.setMargins(dp(8), 0, 0, 0);
      if (link != null) {
        Button unlink = smallButton(TransferLink.DISCONNECT_LABEL, false, () -> {
          saveTransferLinks(TransferLink.remove(transferLinksRaw(), line.id, ride.from, ride.to));
          transferPickKey = "";
          toast("환승 연결을 해제했습니다");
          render();
        });
        unlink.setContentDescription(TransferLink.describe(link) + " 환승 연결 해제");
        btns.addView(unlink, tlp);
      } else {
        final boolean listFull = TransferLink.decodeList(linkRaw).size() >= TransferLink.MAX_LINKS;
        Button connect = smallButton(TransferLink.CONNECT_LABEL, false, () -> {
          if (listFull) {
            toast("환승 연결은 " + TransferLink.MAX_LINKS + "개까지 저장할 수 있습니다");
            return;
          }
          transferPickKey = ride.key().equals(transferPickKey) ? "" : ride.key();
          render();
        });
        connect.setContentDescription(ride.title() + " 에 이어 탈 ★즐겨찾기 구간 연결");
        btns.addView(connect, tlp);
      }
    }
    if (link != null) {
      Views.caption(box, "환승 연결: " + TransferLink.describe(link));
      // v0.1.24: 2구간 연결이면 두 번째 구간의 하차역에서 출발하는 세 번째 ★즐겨찾기 구간을 이어 붙인다.
      if (link.third == null) {
        final List<RideBook.Ride> thirds = TransferLink.thirdCandidates(rideBook().pinned(), link);
        if (!thirds.isEmpty()) {
          Views.caption(box, "세 번째 구간을 이어 붙이면 환승 2회(3구간)로 이어 탑니다.");
          LinearLayout thirdRow = new LinearLayout(this);
          thirdRow.setOrientation(LinearLayout.HORIZONTAL);
          thirdRow.setGravity(Gravity.CENTER_VERTICAL);
          thirdRow.setPadding(0, dp(8), dp(8), 0);
          box.addView(scrollRow(thirdRow), new LinearLayout.LayoutParams(-1, -2));
          for (int k = 0; k < thirds.size(); k++) {
            final TransferLink.Link threeLink = TransferLink.withThird(link, thirds.get(k));
            if (threeLink == null) continue;
            final String lbl = "＋ 3구간: " + TransferLink.describeSegment(threeLink.third);
            Button addThird = smallButton(lbl, false, () -> {
              String nextRaw = TransferLink.put(transferLinksRaw(), threeLink);
              if (nextRaw == null) {
                toast("환승 연결을 저장하지 못했습니다");
                return;
              }
              saveTransferLinks(nextRaw);
              transferPickKey = "";
              toast(TransferLink.connectToast(threeLink));
              render();
            });
            addThird.setContentDescription(lbl + " 을(를) 세 번째 구간으로 이어 붙이기");
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-2, -2);
            if (k > 0) clp.setMargins(dp(8), 0, 0, 0);
            thirdRow.addView(addThird, clp);
          }
        }
      }
    }
    // 후보 펼침: 이 구간의 하차역에서 출발하는 ★즐겨찾기 구간을 고른다(새 다이얼로그 없이 인라인).
    if (pinnedNow && link == null && ride.key().equals(transferPickKey)) {
      List<RideBook.Ride> cands = TransferLink.secondCandidates(rideBook().pinned(), ride);
      if (cands.isEmpty()) {
        Views.caption(box, ride.to + "역에서 출발하는 다른 ★즐겨찾기 구간이 없습니다. 두 번째 구간을 먼저 ☆ 고정해 주세요.");
      } else {
        Views.caption(box, "이어 탈 두 번째 ★즐겨찾기 구간을 고르세요.");
        LinearLayout candRow = new LinearLayout(this);
        candRow.setOrientation(LinearLayout.HORIZONTAL);
        candRow.setGravity(Gravity.CENTER_VERTICAL);
        candRow.setPadding(0, dp(8), dp(8), 0);
        box.addView(scrollRow(candRow), new LinearLayout.LayoutParams(-1, -2));
        for (int k = 0; k < cands.size(); k++) {
          final TransferLink.Link candidateLink = TransferLink.of(ride, cands.get(k));
          if (candidateLink == null) continue;
          final String lbl = TransferLink.describeSegment(candidateLink.second);
          Button pick = smallButton(lbl, true, () -> {
            String nextRaw = TransferLink.put(transferLinksRaw(), candidateLink);
            if (nextRaw == null) {
              toast("환승 연결을 저장하지 못했습니다");
              return;
            }
            saveTransferLinks(nextRaw);
            transferPickKey = "";
            toast(TransferLink.connectToast(candidateLink));
            render();
          });
          pick.setContentDescription(lbl + " 을(를) 두 번째 구간으로 연결");
          LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-2, -2);
          if (k > 0) clp.setMargins(dp(8), 0, 0, 0);
          candRow.addView(pick, clp);
        }
      }
    }
  }

  /** v0.1.24: 저장된 환승 연결 목록 저장값(연결들은 ';'로 잇는다). */
  private String transferLinksRaw() {
    return AlightSettings.prefText(settings().getAll().get(AlightSettings.KEY_TRANSFER_LINK));
  }

  /** v0.1.24: 환승 연결 목록을 저장한다 — 빈 목록이면 키를 지운다. */
  private void saveTransferLinks(String raw) {
    if (raw == null || raw.isEmpty()) settings().edit().remove(AlightSettings.KEY_TRANSFER_LINK).apply();
    else settings().edit().putString(AlightSettings.KEY_TRANSFER_LINK, raw).apply();
  }

  /**
   * v0.1.24: 환승 연결 목록 카드 — 저장된 연결(최대 8개, 각 2~3구간)을 한 곳에서 보고 [시작]으로 첫 구간부터
   * 이어 타거나 [해제]로 지운다. 연결이 하나도 없으면 그리지 않는다. 다이얼로그는 새로 만들지 않는다.
   */
  private void buildTransferLinksCard(LinearLayout page) {
    final List<TransferLink.Link> links = TransferLink.decodeList(transferLinksRaw());
    if (links.isEmpty()) return;
    LinearLayout card = Views.card(page);
    Views.cardHeaderBadge(card, "TRANSFER LINKS",
        tag(links.size() + "개", R.color.op_primary, R.color.op_primary_container),
        "환승 연결 목록",
        "저장된 환승 연결입니다. [시작]을 누르면 첫 구간부터 이어 타고, [해제]는 이 연결만 지웁니다.");
    for (int i = 0; i < links.size(); i++) {
      final TransferLink.Link link = links.get(i);
      // v0.1.25: 순서 바꾸기·세 번째 구간 빼기는 이 항목의 현재 자리(0부터)를 쓴다.
      final int idx = i;
      if (i > 0) Views.divider(card);
      LinearLayout box = new LinearLayout(this);
      box.setOrientation(LinearLayout.VERTICAL);
      box.setPadding(0, dp(8), 0, dp(8));
      TextView title = new TextView(this);
      // v0.1.25: 첫 구간에 붙인 별칭(RideBook)을 연결 이름으로 보여 준다. 없으면 전체 설명.
      final String firstAlias = rideBook().alias(link.first.lineId, link.first.from, link.first.to);
      title.setText(firstAlias.isEmpty() ? TransferLink.describe(link) : firstAlias);
      title.setTextSize(Views.BODY + 1);
      title.setTypeface(Views.medium());
      title.setTextColor(ink(R.color.op_text));
      // 긴 연결 이름은 세 줄까지 보여 주고 그 뒤는 말줄임 — 360dp에서도 버튼을 밀지 않는다.
      title.setMaxLines(3);
      title.setEllipsize(TextUtils.TruncateAt.END);
      box.addView(title, new LinearLayout.LayoutParams(-1, -2));
      if (!firstAlias.isEmpty()) Views.caption(box, TransferLink.describe(link));
      Views.caption(box, link.size() + "구간 · 환승 " + (link.size() - 1) + "회");
      LinearLayout btns = new LinearLayout(this);
      btns.setOrientation(LinearLayout.HORIZONTAL);
      btns.setGravity(Gravity.CENTER_VERTICAL);
      btns.setPadding(0, dp(8), 0, 0);
      box.addView(scrollRow(btns), new LinearLayout.LayoutParams(-1, -2));
      Button startBtn = smallButton("시작", true, () -> startLinkedFirst(link));
      startBtn.setContentDescription(TransferLink.describe(link) + " 첫 구간부터 이어 타기 시작");
      btns.addView(startBtn);
      // v0.1.25: 편집 UX — 이름(별칭) · [위]/[아래] 순서 바꾸기 · 3구간에서 세 번째 구간 빼기.
      Button nameBtn = smallButton(firstAlias.isEmpty() ? TransferLink.NAME_LABEL : TransferLink.NAME_EDIT_LABEL, false,
          () -> showLinkAliasDialog(link));
      nameBtn.setContentDescription(TransferLink.describe(link) + (firstAlias.isEmpty() ? " 이름 붙이기" : " 이름 편집"));
      addLinkRowButton(btns, nameBtn);
      if (idx > 0) {
        Button up = smallButton(TransferLink.MOVE_UP_LABEL, false, () -> moveTransferLink(link, -1));
        up.setContentDescription(TransferLink.describe(link) + " 환승 연결을 위로 이동");
        addLinkRowButton(btns, up);
      }
      if (idx < links.size() - 1) {
        Button down = smallButton(TransferLink.MOVE_DOWN_LABEL, false, () -> moveTransferLink(link, 1));
        down.setContentDescription(TransferLink.describe(link) + " 환승 연결을 아래로 이동");
        addLinkRowButton(btns, down);
      }
      if (link.third != null) {
        Button dropThird = smallButton(TransferLink.DROP_THIRD_LABEL, false, () -> {
          // v0.1.26 감사: 카드에 담아 둔 자리(idx) 대신 첫 구간 키로 찾아 지금 목록의 그 연결만 바꾼다.
          String nextRaw = TransferLink.dropThirdFirst(transferLinksRaw(),
              link.first.lineId, link.first.from, link.first.to);
          if (nextRaw == null) {
            toast("연결 목록이 바뀌어 세 번째 구간을 빼지 못했습니다");
            render();
            return;
          }
          saveTransferLinks(nextRaw);
          toast("세 번째 구간을 뺐습니다 — 2구간 연결로 바꿨습니다");
          render();
        });
        dropThird.setContentDescription(TransferLink.describe(link) + " 세 번째 구간 빼기 — 2구간 연결로 바꾸기");
        addLinkRowButton(btns, dropThird);
      }
      Button del = smallButton(TransferLink.DISCONNECT_LABEL, false, () -> {
        saveTransferLinks(TransferLink.remove(transferLinksRaw(), link.first.lineId, link.first.from, link.first.to));
        toast("환승 연결을 해제했습니다");
        render();
      });
      del.setContentDescription(TransferLink.describe(link) + " 환승 연결 해제");
      LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(-2, -2);
      dlp.setMargins(dp(8), 0, 0, 0);
      btns.addView(del, dlp);
      card.addView(box, new LinearLayout.LayoutParams(-1, -2));
    }
    Views.caption(card, "환승 연결은 " + TransferLink.MAX_LINKS + "개까지 저장합니다. [" + TransferLink.MOVE_UP_LABEL + "]/["
        + TransferLink.MOVE_DOWN_LABEL + "]로 순서를 바꾸고, [" + TransferLink.NAME_LABEL + "]로 이름을 붙이며, 3구간 연결은 ["
        + TransferLink.DROP_THIRD_LABEL + "]로 세 번째 구간을 뺍니다. 즐겨찾기 구간의 [" + TransferLink.CONNECT_LABEL
        + "]로 잇고, 두 번째 구간의 하차역에서 출발하는 즐겨찾기 구간이 있으면 세 번째 구간(환승 2회)도 이어 붙입니다.");
  }

  /** v0.1.25: 연결 목록 버튼 줄에 8dp 간격으로 버튼을 붙인다(360dp에서는 가로 스크롤). */
  private void addLinkRowButton(LinearLayout row, Button b) {
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
    lp.setMargins(dp(8), 0, 0, 0);
    row.addView(b, lp);
  }

  /**
   * v0.1.26 감사: 연결 목록에서 첫 구간 키로 찾은 연결을 delta(-1 = 위, +1 = 아래)만큼 옮긴다.
   * 목록이 그사이 바뀌어 연결이 없어졌으면 옮기지 않고 다시 그린다 — 예전에는 카드에 담아 둔
   * 자리 번호를 현재 목록에 그대로 써서 다른 연결을 옮길 수 있었다.
   */
  private void moveTransferLink(final TransferLink.Link link, int delta) {
    if (link == null || link.first == null) return;
    String before = transferLinksRaw();
    String nextRaw = TransferLink.moveFirst(before, link.first.lineId, link.first.from, link.first.to, delta);
    if (nextRaw == null) {
      toast("연결 목록이 바뀌어 옮기지 못했습니다");
      render();
      return;
    }
    if (nextRaw.equals(before)) return;
    saveTransferLinks(nextRaw);
    toast(delta < 0 ? "환승 연결을 위로 옮겼습니다" : "환승 연결을 아래로 옮겼습니다");
    render();
  }

  /** v0.1.24: 연결 목록의 [시작] — 연결의 첫 구간을 시작하면 서비스가 나머지 구간을 환승 대기로 잇는다. */
  private void startLinkedFirst(final TransferLink.Link link) {
    if (link == null || !link.valid()) return;
    final MetroData.Line line = link.first.line();
    if (line == null) return;
    final int from = link.first.fromIndex();
    final int to = link.first.toIndex();
    if (from < 0 || to < 0 || from == to) return;
    startSubwayTrip(line, from, to);
  }

  /**
   * v0.0.4: 구간 별칭 편집 다이얼로그(불투명 Liquid Glass). blank로 저장하면 별칭이 지워진다.
   * 벤치마크: 하차벨·카카오지하철처럼 즐겨찾는 구간에 내가 알아보는 이름을 붙인다.
   */
  private void showAliasDialog(final MetroData.Line line, final RideBook.Ride ride) {
    showAliasDialog(line, ride, "구간 별칭",
        "최대 " + RideBook.MAX_ALIAS + "글자. 빠른 시작 카드에 이 이름이 먼저 보입니다.");
  }

  /**
   * v0.1.25: 환승 연결 목록의 이름(별칭) — 첫 구간의 별칭(RideBook)을 연결 이름으로 재사용한다.
   * 기존 별칭 다이얼로그 하나를 그대로 쓰고 새 다이얼로그는 만들지 않는다.
   */
  private void showLinkAliasDialog(final TransferLink.Link link) {
    if (link == null || !link.valid()) return;
    final MetroData.Line line = link.first.line();
    if (line == null) return;
    RideBook.Ride ride = new RideBook.Ride(line.id, link.first.from, link.first.to, false, 0L);
    if (!ride.valid()) return;
    showAliasDialog(line, ride, "환승 연결 이름",
        "최대 " + RideBook.MAX_ALIAS + "글자. 환승 연결 목록과 빠른 시작 카드에 이 이름이 먼저 보입니다.");
  }

  private void showAliasDialog(
      final MetroData.Line line, final RideBook.Ride ride, final String heading, final String hint) {
    resetDialogPaletteHooks();
    final Dialog dialog = new Dialog(this);
    dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
    // v0.1.9: 높이 상한(85%) 안에서 본문만 스크롤되고 [취소]/[저장] 버튼은 항상 아래에 고정된다.
    DialogBox box = new DialogBox(this);
    trackDialogBackground(box);
    // v0.1.12: 팝업 안쪽 여백 20dp(예전 28dp/24dp) — 짧은 가로 화면에서도 본문 스크롤 영역을 넓게 남긴다.
    int pad = dp(UiScale.DIALOG_PAD_DP);
    box.setPadding(pad, pad, pad, pad);

    TextView title = new TextView(this);
    title.setText(heading);
    sizeDialogText(title, UiScale.DIALOG_TITLE_SP);
    title.setTypeface(Views.medium());
    trackDialogText(title, R.color.op_text);
    box.addView(title);

    LinearLayout body = new LinearLayout(this);
    body.setPadding(0, dp(8), 0, dp(8));
    dialogScrollBody(box, body);
    final String current = rideBook().alias(line.id, ride.from, ride.to);
    dialogCaption(body, ride.title() + " · " + line.shortName);
    final EditText input = trackDialogField(field("예: 출근길 (비우면 지워짐)", current, InputType.TYPE_CLASS_TEXT));
    LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(-1, -2);
    ilp.setMargins(0, dp(8), 0, 0);
    body.addView(input, ilp);
    dialogCaption(body, hint);

    LinearLayout btns = Views.actions(box);
    // v0.1.9: 붙인 별칭이 없을 때는 [별칭 지우기]를 보여 주지 않는다(지울 것이 없는데 지웠다고 안내하던 버튼).
    if (!current.isEmpty()) {
      dialogButton(btns, "별칭 지우기", () -> {
        rideBook().setAlias(line.id, ride.from, ride.to, "");
        dialog.dismiss();
        toast("별칭을 지웠습니다");
        render();
      });
    }
    dialogButton(btns, "취소", dialog::dismiss);
    dialogPrimaryButton(btns, "저장", () -> {
      String clean = RideBook.sanitizeAlias(input.getText().toString());
      rideBook().setAlias(line.id, ride.from, ride.to, clean);
      dialog.dismiss();
      toast(clean.isEmpty() ? "별칭을 지웠습니다" : "별칭: " + clean);
      render();
    });

    dialog.setContentView(box);
    applyDialogWindow(dialog.getWindow());
    presentDialog(dialog);
  }

  /** 구간을 선택한 상태로 만들고 하차 카운트다운을 시작한다. 최근 탑승에도 기록한다. */
  private void startSubwayTrip(MetroData.Line line, int from, int to) {
    startSubwayTrip(line, from, to, 0, "하차 카운트다운을 시작했습니다");
  }

  /**
   * v0.1.22: 지연 보정 프리셋(±분)과 저장된 환승 연결을 함께 적용하는 지하철 탑승 시작.
   * 이 구간이 저장된 환승 연결의 첫 구간이면 첫 구간이 끝난 뒤 '환승 대기'로 이어 탄다.
   */
  private void startSubwayTrip(MetroData.Line line, int from, int to, int presetAdjustMinutes, String startToast) {
    if (line == null) return;
    MetroData.Trip trip = MetroData.trip(line, from, to);
    if (trip == null || from < 0 || to < 0 || from >= line.stations.length || to >= line.stations.length) return;
    selectedLineId = line.id;
    boardIdx = from;
    targetIdx = to;
    stationQuery = "";
    // v0.1.1: 버스처럼 지하철도 preAlertPlan을 거친다. 예전에는 1정거장 구간(예: 서면→부전)에서
    // "1정거장 전"이 출발 0.5초 뒤 첫 틱에 바로 울리고, 2정거장 구간에 "2정거장 전"을 고르면
    // 마찬가지로 출발하자마자 미리 알림이 울렸다.
    int[] plan = AlightSettings.preAlertPlan(trip.stops, trip.estMinutes, preMode(), preValue());
    final String fromName = line.stations[from].name;
    final String toName = line.stations[to].name;
    // v0.1.22: 저장된 환승 연결(즐겨찾기 두 구간)이 이 구간에서 시작하면 첫 구간이 끝날 때 '환승 대기'로 넘긴다.
    final String linkRaw = AlightSettings.prefText(settings().getAll().get(AlightSettings.KEY_TRANSFER_LINK));
    final TransferLink.Link link = TransferLink.forFirst(linkRaw, line.id, fromName, toName);
    final int preset = RideRestart.normalizeAdjust(presetAdjustMinutes);
    NextStopService.startTrip(
        this, trip.label, trip.estMinutes, trip.stops, plan[0], plan[1],
        line.id, fromName, toName, preset,
        link == null ? "" : link.second.lineId,
        link == null ? "" : link.second.from,
        link == null ? "" : link.second.to,
        link == null || link.third == null ? "" : link.third.lineId,
        link == null || link.third == null ? "" : link.third.from,
        link == null || link.third == null ? "" : link.third.to);
    rideBook().record(line.id, fromName, toName, System.currentTimeMillis());
    // v0.1.14: 하차 알림이 울리면 서비스가 최근 하차 기록을 남길 수 있게 구간·제목·시작 시각을 기억한다.
    final String rideAlias = rideBook().alias(line.id, fromName, toName);
    final String rideLabel = rideAlias.isEmpty() ? fromName + " → " + toName : rideAlias;
    rideBook().beginRide(line.id, fromName, toName, line.shortName, rideLabel, System.currentTimeMillis());
    requestNotifPermissionIfNeeded();
    toast(startToast);
    postRender(250);
  }

  /**
   * v0.1.1: 이 구간에 실제로 적용될 미리 알림 문구. 설정값이 그대로 쓰이면 "1정거장 전",
   * 짧은 구간이라 자동으로 바꿔야 하면 예: "2분 전 (짧은 구간이라 자동 조정)".
   */
  private String effectivePreLabel(int stops, int minutes) {
    int mode = preMode();
    int value = preValue();
    int[] plan = AlightSettings.preAlertPlan(stops, minutes, mode, value);
    // v0.1.17: 정거장 전 미리 알림은 시간 비례 추정이라 '시간 기준 약 N정거장 전'으로 미리 보여 준다.
    String label = StopEstimate.preAlertLabel(plan[0], plan[1], stops);
    if (plan[0] != mode || plan[1] != value) label += " (짧은 구간이라 자동 조정)";
    return label;
  }

  private void buildLineChips(LinearLayout page) {
    LinearLayout row = chipRow();
    for (MetroData.Line l : MetroData.lines()) {
      String label = l.shortName + (l.openingSoon() ? " · 예정" : "");
      if (l.yangsanCount() > 0 && !l.openingSoon()) label += " · 양산";
      row.addView(choiceChip(label, l.id.equals(selectedLineId), () -> {
        if (l.id.equals(selectedLineId)) return;
        selectedLineId = l.id;
        boardIdx = -1;
        targetIdx = -1;
        stationQuery = "";
        scrollToTopNext = false;
        render();
      }));
    }
    page.addView(scrollRow(row), new LinearLayout.LayoutParams(-1, -2));
  }

  private void buildLineInfoCard(LinearLayout page, MetroData.Line line) {
    LinearLayout card = Views.card(page);
    LinearLayout.LayoutParams cp = (LinearLayout.LayoutParams) card.getLayoutParams();
    cp.setMargins(0, dp(8), 0, dp(16));
    Views.cardHeaderBadge(card, "LINE · " + line.shortName, tag(line.stations.length + "개 역", R.color.op_primary, R.color.op_primary_container),
        line.name, line.range + " · " + (line.yangsanCount() > 0 ? "양산 " + line.yangsanCount() + "개 역 포함" : "부산 구간"));
    if (line.openingSoon()) {
      Views.callout(card, Views.Tone.WARNING, "개통 예정 노선", line.status);
    }
    Views.caption(card, line.note);
  }

  private void buildSelectionCard(LinearLayout page, MetroData.Line line) {
    LinearLayout card = Views.card(page);
    Views.cardHeader(card, "TRIP", "승차역 → 하차역", null);
    if (boardIdx < 0 || boardIdx >= line.stations.length) {
      Views.body(card, "아래 역 목록에서 승차역을 먼저 탭하세요.");
      return;
    }
    MetroData.Station from = line.stations[boardIdx];
    if (targetIdx < 0 || targetIdx >= line.stations.length) {
      LinearLayout row = new LinearLayout(this);
      row.setOrientation(LinearLayout.HORIZONTAL);
      row.setGravity(Gravity.CENTER_VERTICAL);
      TextView t = new TextView(this);
      t.setText("승차역 · " + from.name);
      t.setTextSize(Views.BODY);
      t.setTypeface(Views.medium());
      t.setTextColor(ink(R.color.op_text));
      row.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
      row.addView(smallButton("다시 선택", false, () -> {
        boardIdx = -1;
        targetIdx = -1;
        render();
      }));
      card.addView(row, new LinearLayout.LayoutParams(-1, -2));
      Views.caption(card, "이제 역 목록에서 하차역을 탭하세요.");
      return;
    }
    MetroData.Station to = line.stations[targetIdx];
    MetroData.Trip trip = MetroData.trip(line, boardIdx, targetIdx);
    if (trip == null) return;
    Views.title(card, from.name + " → " + to.name);
    String detail = "정거장 " + trip.stops + "개 · " + String.format(Locale.US, "%.1f", trip.km) + "km · 예상 " + trip.estMinutes + "분 · " + etaForMinutes(trip.estMinutes);
    Views.body(card, detail);
    String transferNote = MetroData.transferNote(line, boardIdx, targetIdx);
    if (!transferNote.isEmpty()) Views.caption(card, transferNote);
    LinearLayout btns = Views.actions(card);
    // v0.1.19: 채움 강조 CTA는 첫 화면 히어로의 [출발] 한 곳만 — 여기는 같은 동작의 보조 버튼으로 둔다.
    Views.button(btns, "하차 알림 시작", () -> startSubwayTrip(line, boardIdx, targetIdx));
    Views.button(btns, "↔ 출발·도착 바꾸기", () -> {
      int tmp = boardIdx;
      boardIdx = targetIdx;
      targetIdx = tmp;
      render();
    });
    Views.button(btns, "다시 선택", () -> {
      boardIdx = -1;
      targetIdx = -1;
      render();
    });
    // 장황한 예상 시간 설명은 접어 둔다.
    LinearLayout more = Views.disclosure(card, "예상 시간 안내", "trip_estimate", false);
    Views.caption(more, "예상 시간은 " + line.shortName + " 평균 " + MetroData.speedText(line) + "km/분 기준 근사치이며 환승·대기 시간은 포함하지 않습니다. 미리 알림: " + effectivePreLabel(trip.stops, trip.estMinutes));
    Views.caption(more, "미리 알림은 시간 비율로 계산한 추정 정거장 수를 기준으로 합니다(실시간 열차 위치가 아닙니다).");
  }

  private void buildStationListCard(LinearLayout page, MetroData.Line line) {
    LinearLayout card = Views.card(page);
    LinearLayout head = new LinearLayout(this);
    head.setOrientation(LinearLayout.HORIZONTAL);
    head.setGravity(Gravity.CENTER_VERTICAL);
    TextView t = Views.title(head, line.name + " 역 목록");
    t.setPadding(0, 0, 0, 0);
    LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1, -2);
    hp.setMargins(0, 0, 0, dp(8));
    card.addView(head, hp);

    stationSearchEdit = field("역 이름 검색 (예: 노포, 양산, 서면)", stationQuery, InputType.TYPE_CLASS_TEXT);
    stationSearchEdit.setSingleLine(true);
    stationSearchEdit.addTextChangedListener(new TextWatcher() {
      @Override
      public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

      @Override
      public void onTextChanged(CharSequence s, int start, int before, int count) {}

      @Override
      public void afterTextChanged(Editable s) {
        stationQuery = s == null ? "" : s.toString();
        renderStationList();
      }
    });
    LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
    slp.setMargins(0, 0, 0, dp(8));
    card.addView(stationSearchEdit, slp);

    stationListBox = new LinearLayout(this);
    stationListBox.setOrientation(LinearLayout.VERTICAL);
    card.addView(stationListBox, new LinearLayout.LayoutParams(-1, -2));
    renderStationList();
  }

  private void renderStationList() {
    if (stationListBox == null) return;
    stationListBox.removeAllViews();
    String q = stationQuery == null ? "" : stationQuery.trim();
    if (!q.isEmpty()) {
      List<MetroData.Hit> hits = MetroData.search(q);
      if (hits.isEmpty()) {
        Views.caption(stationListBox, "'" + q + "'에 해당하는 역이 없습니다.");
        return;
      }
      Views.caption(stationListBox, "검색 결과 " + hits.size() + "개 · 탭하면 그 노선에서 선택됩니다");
      int max = Math.min(hits.size(), 40);
      for (int k = 0; k < max; k++) {
        MetroData.Hit hit = hits.get(k);
        stationListBox.addView(hitRow(hit), new LinearLayout.LayoutParams(-1, -2));
        if (k < max - 1) stationListBox.addView(hairline());
      }
      return;
    }
    MetroData.Line line = MetroData.line(selectedLineId);
    if (line == null) return;
    MetroData.Station[] stations = line.stations;
    for (int i = 0; i < stations.length; i++) {
      stationListBox.addView(stationRow(line, i, stations[i]), new LinearLayout.LayoutParams(-1, -2));
      if (i < stations.length - 1) stationListBox.addView(hairline());
    }
  }

  private View hairline() {
    View v = new View(this);
    v.setBackgroundColor(ink(R.color.op_outline));
    v.setAlpha(0.55f);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, Math.max(1, dp(1)));
    lp.setMargins(dp(8), 0, dp(8), 0);
    v.setLayoutParams(lp);
    return v;
  }

  private View stationRow(MetroData.Line line, int i, MetroData.Station s) {
    boolean isBoard = line.id.equals(selectedLineId) && i == boardIdx;
    boolean isTarget = line.id.equals(selectedLineId) && i == targetIdx;
    LinearLayout row = new LinearLayout(this);
    row.setOrientation(LinearLayout.HORIZONTAL);
    row.setGravity(Gravity.CENTER_VERTICAL);
    row.setMinimumHeight(dp(56));
    row.setPadding(dp(8), dp(8), dp(8), dp(8));
    if (isBoard || isTarget) {
      GradientDrawable bg = new GradientDrawable();
      bg.setCornerRadius(dp(16));
      bg.setColor(ink(isBoard ? R.color.op_primary_container : R.color.op_success_container));
      bg.setStroke(dp(2), ink(R.color.op_primary));
      row.setBackground(bg);
      row.setClickable(true);
    }
    TextView no = new TextView(this);
    no.setText(s.no);
    no.setTextSize(12);
    no.setTypeface(Typeface.MONOSPACE);
    no.setTextColor(ink(R.color.op_text_muted));
    no.setMinWidth(dp(48));
    no.setMaxWidth(dp(56));
    row.addView(no);

    LinearLayout words = new LinearLayout(this);
    words.setOrientation(LinearLayout.VERTICAL);
    TextView name = new TextView(this);
    name.setText(s.name);
    name.setTextSize(Views.BODY);
    name.setTypeface(Views.medium());
    name.setTextColor(ink(R.color.op_text));
    name.setSingleLine(true);
    name.setEllipsize(TextUtils.TruncateAt.END);
    words.addView(name, new LinearLayout.LayoutParams(-1, -2));
    if (s.transfers.length > 0) {
      TextView tr = new TextView(this);
      tr.setText("환승 · " + s.transferText());
      tr.setTextSize(12);
      tr.setTextColor(ink(R.color.op_primary));
      words.addView(tr, new LinearLayout.LayoutParams(-1, -2));
    }
    LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(0, -2, 1f);
    wlp.setMargins(dp(8), 0, dp(8), 0);
    row.addView(words, wlp);

    LinearLayout tags = new LinearLayout(this);
    tags.setOrientation(LinearLayout.HORIZONTAL);
    tags.setGravity(Gravity.CENTER_VERTICAL);
    if (s.isYangsan()) tags.addView(tag("양산", R.color.op_primary, R.color.op_primary_container));
    if (s.openingSoon()) {
      TextView st = tag("개통 예정", R.color.op_warning, R.color.op_warning_container);
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
      lp.setMargins(dp(8), 0, 0, 0);
      tags.addView(st, lp);
    }
    if (isBoard) tags.addView(marginLeft(tag("승차", R.color.op_on_primary, R.color.op_primary)));
    if (isTarget) tags.addView(marginLeft(tag("하차", R.color.op_success, R.color.op_success_container)));
    row.addView(tags, new LinearLayout.LayoutParams(-2, -2));

    row.setOnClickListener(v -> onStationTap(line, i));
    return row;
  }

  private View hitRow(MetroData.Hit hit) {
    LinearLayout row = new LinearLayout(this);
    row.setOrientation(LinearLayout.HORIZONTAL);
    row.setGravity(Gravity.CENTER_VERTICAL);
    row.setMinimumHeight(dp(56));
    row.setPadding(dp(8), dp(8), dp(8), dp(8));
    LinearLayout words = new LinearLayout(this);
    words.setOrientation(LinearLayout.VERTICAL);
    TextView name = new TextView(this);
    name.setText(hit.station.name);
    name.setTextSize(Views.BODY);
    name.setTypeface(Views.medium());
    name.setTextColor(ink(R.color.op_text));
    words.addView(name);
    TextView sub = new TextView(this);
    sub.setText(hit.line.shortName + " · " + hit.station.no + (hit.station.transfers.length > 0 ? " · 환승 " + hit.station.transferText() : ""));
    sub.setTextSize(12);
    sub.setTextColor(ink(R.color.op_text_secondary));
    words.addView(sub);
    row.addView(words, new LinearLayout.LayoutParams(0, -2, 1f));
    if (hit.station.isYangsan()) row.addView(tag("양산", R.color.op_primary, R.color.op_primary_container));
    if (hit.station.openingSoon()) row.addView(marginLeft(tag("개통 예정", R.color.op_warning, R.color.op_warning_container)));
    row.setOnClickListener(v -> {
      selectedLineId = hit.line.id;
      boardIdx = hit.index;
      targetIdx = -1;
      stationQuery = "";
      render();
    });
    return row;
  }

  private View marginLeft(View v) {
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
    lp.setMargins(dp(8), 0, 0, 0);
    v.setLayoutParams(lp);
    return v;
  }

  private void onStationTap(MetroData.Line line, int i) {
    if (!line.id.equals(selectedLineId)) {
      selectedLineId = line.id;
      boardIdx = i;
      targetIdx = -1;
      stationQuery = "";
      render();
      return;
    }
    if (boardIdx < 0) {
      boardIdx = i;
      targetIdx = -1;
    } else if (i == boardIdx) {
      boardIdx = -1;
      targetIdx = -1;
    } else if (i == targetIdx) {
      targetIdx = -1;
    } else {
      targetIdx = i;
    }
    render();
  }

  // 1초마다 활성 카운트다운 표시만 가볍게 갱신한다.
  private void scheduleTripTick() {
    main.removeCallbacks(tripTick);
    if (resumed && NextStopService.tripActive()) main.postDelayed(tripTick, 500L);
  }

  private final Runnable tripTick = new Runnable() {
    @Override
    public void run() {
      if (!resumed || !alive()) return;
      if (!NextStopService.tripActive()) {
        render();
        return;
      }
      if (tripClockView != null) tripClockView.setText(NextStopService.formatClock(NextStopService.tripRemainingMs()));
      if (tripRemainView != null) {
        tripRemainView.setText(heroLine());
        tripRemainView.setContentDescription(remainLine());
      }
      if (tripHeroSubView != null) tripHeroSubView.setText(StopEstimate.heroSubline(NextStopService.tripRemainingMs()));
      if (tripRemainDetailView != null) tripRemainDetailView.setText(remainLine());
      if (tripEtaView != null) tripEtaView.setText(tripEtaText());
      if (tripProgress != null) tripProgress.setProgress(progressOf());
      if (tripGpsView != null) tripGpsView.setText("GPS: " + (NextStopService.gpsFixText().isEmpty() ? "위치 받는 중…" : NextStopService.gpsFixText()));
      main.postDelayed(this, 500L);
    }
  };

  // ================================================================ TAB 2 — 버스

  private void buildBusPage(LinearLayout page) {
    // v0.1.19: 장황한 설명문을 걷어 내고 짧은 제목·리스트 중심으로 정리한다.
    Views.header(page, "버스", "부산·양산 시내버스 · 시외버스", null);

    section(page, "MY ROUTES", "내 노선", null);
    buildSavedRoutesCard(page);
    buildBackupCard(page);

    section(page, "CURATED", "대표 노선", null);
    buildBusFilterChips(page);
    // v0.0.3: 부산↔양산 버스 노선을 번호·정류장 이름으로 바로 찾는다. 입력 중에는 목록만 다시 그린다.
    EditText routeSearch = field("노선 번호·정류장 검색 (예: 17, 노포, 통도사)", busQuery, InputType.TYPE_CLASS_TEXT);
    routeSearch.setSingleLine(true);
    routeSearch.addTextChangedListener(new TextWatcher() {
      @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
      @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
      @Override public void afterTextChanged(Editable s) {
        busQuery = s == null ? "" : s.toString();
        renderBusList();
      }
    });
    LinearLayout.LayoutParams qlp = new LinearLayout.LayoutParams(-1, -2);
    qlp.setMargins(0, dp(8), 0, dp(8));
    page.addView(routeSearch, qlp);
    busListBox = new LinearLayout(this);
    busListBox.setOrientation(LinearLayout.VERTICAL);
    page.addView(busListBox, new LinearLayout.LayoutParams(-1, -2));
    renderBusList();

    section(page, "REALTIME API", "실시간 도착정보 API (선택)", null);
    buildApiCard(page);
  }

  /** v0.0.3: 대표 노선 목록만 다시 그린다(검색 입력의 포커스를 유지하기 위해 페이지 전체를 다시 그리지 않는다). */
  private void renderBusList() {
    if (busListBox == null) return;
    busListBox.removeAllViews();
    List<BusRoute> curated = BusData.search(busFilter, busQuery);
    if (curated.isEmpty()) {
      String q = busQuery == null ? "" : busQuery.trim();
      Views.caption(busListBox, "'" + q + "'에 해당하는 대표 노선이 없습니다.");
      return;
    }
    if (busQuery != null && !busQuery.trim().isEmpty()) {
      Views.caption(busListBox, "검색 결과 " + curated.size() + "개 · " + busFilter);
    }
    for (BusRoute r : curated) buildCuratedRouteCard(busListBox, r);
  }

  private void buildSavedRoutesCard(LinearLayout page) {
    LinearLayout card = Views.card(page);
    final List<BusRoute> saved = routeStore().all();
    LinearLayout head = new LinearLayout(this);
    head.setOrientation(LinearLayout.HORIZONTAL);
    head.setGravity(Gravity.CENTER_VERTICAL);
    TextView ov = new TextView(this);
    ov.setText("SAVED · " + saved.size() + "개");
    ov.setTextSize(12);
    ov.setTypeface(Views.medium());
    ov.setLetterSpacing(0.12f);
    ov.setTextColor(ink(R.color.op_primary));
    head.addView(ov, new LinearLayout.LayoutParams(0, -2, 1f));
    head.addView(smallButton("＋ 노선 추가", true, () -> showRouteDialog(null)));
    card.addView(head, new LinearLayout.LayoutParams(-1, -2));
    Views.title(card, "저장한 노선");
    if (saved.isEmpty()) {
      Views.body(card, "저장한 노선이 없습니다. 아래 대표 노선 카드의 [내 노선에 추가]를 누르거나 [＋ 노선 추가]로 직접 만들어 보세요.");
    } else {
      // v0.0.8: 저장 노선 빠른 검색 — 노선 번호·승하차/경유 정류장·유형·요금·메모 부분 일치.
      EditText savedSearch = field("내 노선 검색 (번호·정류장)", savedQuery, InputType.TYPE_CLASS_TEXT);
      savedSearch.setSingleLine(true);
      savedSearch.setContentDescription("내 노선 검색 · 노선 번호와 정류장");
      savedSearch.addTextChangedListener(new TextWatcher() {
        @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
        @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
        @Override public void afterTextChanged(Editable s) {
          savedQuery = s == null ? "" : s.toString();
          renderSavedRoutes();
        }
      });
      LinearLayout.LayoutParams qlp = new LinearLayout.LayoutParams(-1, -2);
      qlp.setMargins(0, dp(8), 0, dp(8));
      card.addView(savedSearch, qlp);
      savedRoutesBox = new LinearLayout(this);
      savedRoutesBox.setOrientation(LinearLayout.VERTICAL);
      card.addView(savedRoutesBox, new LinearLayout.LayoutParams(-1, -2));
      renderSavedRoutes();
    }
    Views.caption(card, "출발을 누르면 하차 카운트다운과 함께 영상 일시정지·진동·알림 팝업이 동작합니다.");
  }

  /** v0.0.8: 내 노선 목록만 다시 그린다(검색 입력의 포커스를 유지). */
  private void renderSavedRoutes() {
    if (savedRoutesBox == null) return;
    savedRoutesBox.removeAllViews();
    List<BusRoute> all = routeStore().all();
    List<BusRoute> shown = QuickFilter.filterRoutes(all, savedQuery);
    String q = savedQuery == null ? "" : savedQuery.trim();
    if (shown.isEmpty()) {
      Views.caption(savedRoutesBox, "'" + q + "'에 해당하는 내 노선이 없습니다.");
      LinearLayout clearRow = Views.actions(savedRoutesBox);
      Views.button(clearRow, "검색 지우기", () -> {
        savedQuery = "";
        render();
      });
      return;
    }
    if (!q.isEmpty()) Views.caption(savedRoutesBox, "검색 결과 " + shown.size() + "개 · 전체 " + all.size() + "개");
    for (int i = 0; i < shown.size(); i++) {
      if (i > 0) Views.divider(savedRoutesBox);
      addRouteActions(savedRoutesBox, shown.get(i), true);
    }
  }

  /**
   * v0.0.6: 내 노선·최근 탑승/즐겨찾기·별칭을 하나의 JSON으로 복사(백업)하거나, 붙여넣은 JSON으로
   * 합치기/덮어쓰기 복원하는 카드. MY ROUTES 섹션 안에 둔다.
   * v0.0.9: 클립보드 복사/붙여넣기와 함께 SAF 파일로 내보내기 / 파일에서 불러오기를 추가했다
   * (추가 권한 없음, 제안 파일명 NextStop-backup-YYYYMMDD-HHmm.json, 불러오기 최대 4MB).
   */
  private void buildBackupCard(LinearLayout page) {
    LinearLayout card = Views.card(page);
    Views.cardHeader(card, "BACKUP · JSON", "백업 · 복원 (JSON)",
        "내 노선 " + routeStore().size() + "개 · 즐겨찾기/최근 " + rideBook().quickList().size()
            + "개 · 별칭 " + rideBook().aliasCount() + "개를 하나의 JSON으로 복사하거나 파일로 내보내고, 붙여넣거나 불러온 JSON으로 복원합니다.");
    // v0.1.5: 마지막 JSON 백업 시각·당시 수(노선·★즐겨찾기·최근·별칭)와 그 뒤 변경 여부를 한 줄로 보여 준다.
    Views.caption(card, backupStampLine());
    if (backupNotice != null && !backupNotice.isEmpty()) {
      Views.callout(card, backupNoticeError ? Views.Tone.WARNING : Views.Tone.SUCCESS,
          backupNoticeError ? "복원 문제" : "백업 결과", backupNotice);
    }
    LinearLayout btns = Views.actions(card);
    Views.primaryButton(btns, "백업 복사", this::doBackupCopy);
    Views.button(btns, "붙여넣기 복원", this::showBackupRestoreDialog);
    // v0.0.9: SAF 파일 내보내기·불러오기 — 시스템 파일 선택 화면만 빌리고 저장소 권한은 요구하지 않는다.
    LinearLayout fileBtns = Views.actions(card);
    Views.button(fileBtns, "파일로 내보내기", this::onBackupExportFileClick);
    Views.button(fileBtns, "파일에서 불러오기", this::onBackupImportFileClick);
    Views.caption(card, "복사한 JSON은 클립보드·메모에 보관하세요. 최대 " + BackupCodec.limitLabel()
        + " · UTF-8 BOM 허용 · schema " + BackupCodec.SCHEMA_VERSION
        + " · 복원은 [합치기] 또는 [덮어쓰기]를 고릅니다.");
    Views.caption(card, "파일로 내보내기·불러오기는 추가 권한 없이 시스템 파일 선택 화면을 씁니다 · 제안 파일명 "
        + BackupFiles.NAME_PATTERN + " · 불러오기 최대 " + BackupFiles.limitLabel() + ".");
  }

  private void doBackupCopy() {
    long now = System.currentTimeMillis();
    String json = BackupCodec.exportJson(routeStore(), rideBook(), now);
    // v0.1.5: 클립보드 쓰기 성공 여부를 확인한다 — 실패했는데 복사했다고 안내하거나 백업 시각을 남기지 않는다.
    if (copyToClipboard(json)) {
      recordBackupStamp(now);
      backupNotice = "백업 JSON을 복사했습니다 — " + backupCounts(json.length());
      backupNoticeError = false;
      toast("백업 JSON을 복사했습니다");
    } else {
      backupNotice = "백업 JSON을 클립보드에 복사하지 못했습니다 — [파일로 내보내기]를 이용하세요";
      backupNoticeError = true;
      toast("백업 JSON을 복사하지 못했습니다");
    }
    render();
  }

  /**
   * v0.1.5: 마지막 JSON 백업 시각과 당시 수를 설정 저장소에 문자열로 남긴다(백업 카드 한 줄).
   * v0.1.8: 내보낸 내용의 SHA-256 지문({@link BackupCodec#backupSignature})도 함께 남겨 개수가 같아도
   * 내용이 바뀐 백업을 감지한다.
   */
  private void recordBackupStamp(long atMs) {
    try {
      settings().edit().putString(BackupStamp.KEY,
          BackupStamp.encode(atMs, routeStore().size(), rideBook().pinned().size(),
              rideBook().recent().size(), rideBook().aliasCount(),
              BackupCodec.backupSignature(routeStore(), rideBook()))).apply();
    } catch (RuntimeException ignored) {
    }
  }

  /** v0.1.5: 백업 카드의 "마지막 JSON 백업" 한 줄. 저장값은 getAll()로 형 안전하게 읽는다. v0.1.8: 지금 내용 지문과 비교한다. */
  private String backupStampLine() {
    Object raw = null;
    try {
      raw = settings().getAll().get(BackupStamp.KEY);
    } catch (RuntimeException ignored) {
    }
    String signature = null;
    try {
      signature = BackupCodec.backupSignature(routeStore(), rideBook());
    } catch (RuntimeException ignored) {
    }
    return BackupStamp.line(
        raw == null ? null : String.valueOf(raw),
        routeStore().size(), rideBook().pinned().size(), rideBook().recent().size(),
        rideBook().aliasCount(), signature, TimeZone.getDefault());
  }

  /** v0.1.0: 내보낸 내용 요약 — 노선 · ★즐겨찾기 · 최근 · 별칭 수와 글자 수. */
  private String backupCounts(int chars) {
    return AppSummary.backupSummary(
        routeStore().size(), rideBook().pinned().size(), rideBook().recent().size(), rideBook().aliasCount(), chars);
  }

  private String readClipboardText() {
    try {
      ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
      if (cm == null || !cm.hasPrimaryClip()) return "";
      ClipData clip = cm.getPrimaryClip();
      if (clip == null || clip.getItemCount() == 0) return "";
      CharSequence t = clip.getItemAt(0).coerceToText(this);
      return t == null ? "" : t.toString();
    } catch (RuntimeException e) {
      return "";
    }
  }

  // ---------------------------------------------------------------- SAF backup files (v0.0.9)

  /**
   * v0.0.9: SAF로 백업 JSON을 파일로 내보낸다. 시스템 저장 화면(ACTION_CREATE_DOCUMENT)만 빌리므로
   * 저장소 권한이 필요 없고, 제안 파일명은 NextStop-backup-YYYYMMDD-HHmm.json이다.
   */
  private void onBackupExportFileClick() {
    if (!alive()) return;
    Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
    i.addCategory(Intent.CATEGORY_OPENABLE);
    i.setType("application/json");
    i.putExtra(Intent.EXTRA_TITLE, BackupFiles.suggestedName(System.currentTimeMillis(), TimeZone.getDefault()));
    try {
      startActivityForResult(i, REQ_SAF_EXPORT);
    } catch (ActivityNotFoundException e) {
      backupFileUnavailable("파일 선택 화면을 열 수 없습니다 — 클립보드 [백업 복사]를 이용하세요");
    } catch (RuntimeException e) {
      backupFileUnavailable("파일 선택 화면을 열 수 없습니다 — 클립보드 [백업 복사]를 이용하세요");
    }
  }

  /**
   * v0.0.9: SAF로 백업 JSON 파일을 불러온다. 시스템 문서 선택 화면(ACTION_OPEN_DOCUMENT)만 빌리므로
   * 저장소 권한이 필요 없다. 고른 파일은 최대 4MB까지 읽어 복원 다이얼로그에 채운다.
   */
  private void onBackupImportFileClick() {
    if (!alive()) return;
    Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
    i.addCategory(Intent.CATEGORY_OPENABLE);
    // 일부 파일 관리자는 .json을 text/plain·octet-stream으로 보고하므로 후보 MIME을 넓게 받는다.
    i.setType("*/*");
    i.putExtra(
        Intent.EXTRA_MIME_TYPES,
        new String[] {"application/json", "text/plain", "application/octet-stream"});
    try {
      startActivityForResult(i, REQ_SAF_IMPORT);
    } catch (ActivityNotFoundException e) {
      backupFileUnavailable("파일 선택 화면을 열 수 없습니다 — 클립보드 [붙여넣기 복원]을 이용하세요");
    } catch (RuntimeException e) {
      backupFileUnavailable("파일 선택 화면을 열 수 없습니다 — 클립보드 [붙여넣기 복원]을 이용하세요");
    }
  }

  private void backupFileUnavailable(String message) {
    backupNotice = message;
    backupNoticeError = true;
    toast("파일 선택 화면을 열 수 없습니다");
    render();
  }

  /**
   * v0.0.9: SAF 파일 선택 결과. 요청 코드가 결과의 종류를 담으므로 화면이 재생성된 뒤 결과가 와도
   * 그대로 동작하고, 파괴·종료된 화면(alive()==false)에서는 아무것도 하지 않는다. 사용자가 취소하면
   * (resultCode != RESULT_OK 또는 uri 없음) 조용히 돌아간다.
   */
  @Override
  protected void onActivityResult(int requestCode, int resultCode, Intent data) {
    super.onActivityResult(requestCode, resultCode, data);
    if (requestCode != REQ_SAF_EXPORT && requestCode != REQ_SAF_IMPORT) return;
    if (!alive()) return;
    Uri uri = (resultCode == RESULT_OK && data != null) ? data.getData() : null;
    if (uri == null) return;
    if (requestCode == REQ_SAF_EXPORT) writeBackupToUri(uri);
    else readBackupFromUri(uri);
  }

  /** 문서 URI의 표시 이름(없으면 경로 마지막 조각) — 결과 안내 문구용. */
  private String displayNameOf(Uri uri) {
    if (uri == null) return "백업 파일";
    try (Cursor c =
        getContentResolver().query(uri, new String[] {OpenableColumns.DISPLAY_NAME}, null, null, null)) {
      if (c != null && c.moveToFirst()) {
        int idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
        if (idx >= 0) {
          String n = c.getString(idx);
          if (n != null && !n.trim().isEmpty()) return n.trim();
        }
      }
    } catch (RuntimeException ignored) {
    }
    String last = uri.getLastPathSegment();
    return last == null || last.trim().isEmpty() ? "백업 파일" : last.trim();
  }

  /** v0.0.9: 고른 문서 URI에 현재 백업 JSON을 UTF-8로 쓴다. 실패해도 예외로 화면이 죽지 않는다. */
  private void writeBackupToUri(Uri uri) {
    final String name = displayNameOf(uri);
    long now = System.currentTimeMillis();
    String json = BackupCodec.exportJson(routeStore(), rideBook(), now);
    try (OutputStream out = getContentResolver().openOutputStream(uri, "wt")) {
      if (out == null) throw new IOException("openOutputStream returned null");
      out.write(json.getBytes(StandardCharsets.UTF_8));
      out.flush();
    } catch (IOException | RuntimeException e) {
      backupNotice = "백업 파일을 저장하지 못했습니다 — 다른 위치를 고르거나 클립보드 [백업 복사]를 이용하세요";
      backupNoticeError = true;
      toast("백업 파일을 저장하지 못했습니다");
      render();
      return;
    }
    recordBackupStamp(now);
    backupNotice = "백업 파일을 저장했습니다 — " + name + " · " + backupCounts(json.length());
    backupNoticeError = false;
    toast("백업 파일을 저장했습니다");
    render();
  }

  /**
   * v0.0.9: 고른 문서 URI에서 백업 JSON을 읽어(최대 4MB) 검증한 뒤 복원 다이얼로그를 연다.
   * 읽기·인코딩·검증 실패는 카드 안내(backupNotice)로 이유를 보여 준다.
   */
  private void readBackupFromUri(Uri uri) {
    final String name = displayNameOf(uri);
    BackupFiles.ReadResult read;
    try (InputStream in = getContentResolver().openInputStream(uri)) {
      if (in == null) {
        backupNotice = "선택한 파일을 열 수 없습니다 — 다른 파일을 고르거나 클립보드 [붙여넣기 복원]을 이용하세요";
        backupNoticeError = true;
        toast("파일을 열 수 없습니다");
        render();
        return;
      }
      read = BackupFiles.read(in, BackupFiles.MAX_FILE_BYTES);
    } catch (IOException | RuntimeException e) {
      backupNotice = "백업 파일을 읽지 못했습니다 — 다른 파일을 고르거나 클립보드 [붙여넣기 복원]을 이용하세요";
      backupNoticeError = true;
      toast("백업 파일을 읽지 못했습니다");
      render();
      return;
    }
    if (!read.ok) {
      backupNotice = read.message;
      backupNoticeError = true;
      toast("백업 파일을 불러오지 못했습니다");
      render();
      return;
    }
    BackupCodec.Result parsed = BackupCodec.parse(read.text);
    if (!parsed.ok) {
      backupNotice = "백업 파일을 복원할 수 없습니다 — " + parsed.message;
      backupNoticeError = true;
      toast("백업 파일을 확인하지 못했습니다");
      render();
      return;
    }
    String note = "파일 '" + name + "'에서 백업 JSON을 불러왔습니다 ("
        + String.format(Locale.US, "%,d", read.text.length())
        + "자 · " + parsed.message + "). 내용을 확인하고 [합치기] 또는 [덮어쓰기]를 고르세요.";
    showBackupRestoreDialog(read.text, note);
  }

  /** 붙여넣기 복원 다이얼로그(불투명 Liquid Glass): 여러 줄 입력칸 + [취소] [합치기] [덮어쓰기]. */
  private void showBackupRestoreDialog() {
    showBackupRestoreDialog(null, null);
  }

  /**
   * v0.0.9: 복원 다이얼로그. prefillText가 null이면 예전처럼 클립보드 내용을 읽어 채우고,
   * 파일에서 불러온 경우에는 그 파일 텍스트와 안내 문구(prefillNote)를 미리 채운다.
   */
  private void showBackupRestoreDialog(String prefillText, String prefillNote) {
    resetDialogPaletteHooks();
    final Dialog dialog = new Dialog(this);
    dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
    // v0.1.9: 높이 상한(85%) 안에서 안내·입력칸만 스크롤되고 오류·[취소]/[합치기]/[덮어쓰기] 버튼은
    // 항상 아래에 고정된다(예전에는 WRAP_CONTENT 상자에 키보드가 올라오면 버튼이 가렸다).
    DialogBox box = new DialogBox(this);
    trackDialogBackground(box);
    // v0.1.12: 팝업 안쪽 여백 20dp.
    int pad = dp(UiScale.DIALOG_PAD_DP);
    box.setPadding(pad, pad, pad, pad);

    TextView title = new TextView(this);
    title.setText("JSON 백업 복원");
    sizeDialogText(title, UiScale.DIALOG_TITLE_SP);
    title.setTypeface(Views.medium());
    trackDialogText(title, R.color.op_text);
    box.addView(title);

    String prefill = "";
    String clipNote = null;
    if (prefillText != null) {
      prefill = prefillText.trim();
      clipNote = prefillNote;
    } else {
      String clip = readClipboardText();
      if (!clip.trim().isEmpty()) {
        if (clip.length() > BackupCodec.MAX_CHARS) {
          clipNote = "클립보드 내용이 너무 큽니다 (" + String.format(Locale.US, "%,d", clip.length())
              + "자 · 최대 " + String.format(Locale.US, "%,d", BackupCodec.MAX_CHARS)
              + "자). 백업 JSON을 아래 칸에 직접 붙여넣으세요.";
        } else {
          prefill = clip.trim();
          clipNote = "클립보드에서 백업 JSON을 불러왔습니다. 내용을 확인하고 [합치기] 또는 [덮어쓰기]를 고르세요.";
        }
      }
    }
    LinearLayout body = new LinearLayout(this);
    body.setPadding(0, dp(8), 0, dp(8));
    dialogScrollBody(box, body);
    if (clipNote != null) dialogCaption(body, clipNote);

    final EditText input = trackDialogField(field("여기에 백업 JSON을 붙여넣으세요", prefill,
        InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS));
    input.setSingleLine(false);
    input.setMaxLines(8);
    input.setHorizontallyScrolling(false);
    input.setGravity(Gravity.TOP | Gravity.START);
    sizeDialogText(input, 12);
    input.setTypeface(Typeface.MONOSPACE);
    LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(-1, -2);
    ilp.setMargins(0, dp(8), 0, 0);
    body.addView(input, ilp);
    dialogCaption(body, "최대 " + BackupCodec.limitLabel() + " · UTF-8 BOM 허용 · schema " + BackupCodec.SCHEMA_VERSION
        + ". 합치기는 기존 데이터에 더하고(중복 노선 건너뜀), 덮어쓰기는 지금 데이터를 지우고 백업 내용으로 바꿉니다.");

    final TextView error = new TextView(this);
    sizeDialogText(error, UiScale.DIALOG_ERROR_SP);
    error.setTextColor(ink(R.color.op_danger));
    trackDialogText(error, R.color.op_danger);
    error.setPadding(0, dp(8), 0, 0);
    error.setVisibility(View.GONE);
    box.addView(error);

    LinearLayout btns = Views.actions(box);
    dialogButton(btns, "취소", dialog::dismiss);
    dialogButton(btns, "합치기", () -> onBackupRestorePressed(dialog, input, error, BackupCodec.Mode.MERGE));
    dialogDangerButton(btns, "덮어쓰기", () -> onBackupRestorePressed(dialog, input, error, BackupCodec.Mode.OVERWRITE));

    dialog.setContentView(box);
    applyDialogWindow(dialog.getWindow());
    presentDialog(dialog);
  }

  /** 입력된 JSON을 검증(상세 오류는 다이얼로그 안에 표시)하고, 통과하면 복원 방식을 확인받는다. */
  private void onBackupRestorePressed(
      final Dialog dialog, final EditText input, final TextView error, final BackupCodec.Mode mode) {
    String raw = input.getText() == null ? "" : input.getText().toString();
    BackupCodec.Result parsed = BackupCodec.parse(raw);
    if (!parsed.ok || parsed.parsed == null) {
      error.setText(parsed.message);
      error.setVisibility(View.VISIBLE);
      return;
    }
    dialog.dismiss();
    final BackupCodec.Parsed data = parsed.parsed;
    final int curRoutes = routeStore().size();
    final int curRides = rideBook().quickList().size();
    final int curAliases = rideBook().aliasCount();
    String title = mode == BackupCodec.Mode.OVERWRITE ? "덮어쓰기 복원" : "합치기 복원";
    String body = parsed.message + "\n\n";
    if (mode == BackupCodec.Mode.OVERWRITE) {
      body += "지금 저장된 노선 " + curRoutes + "개 · 구간 " + curRides + "개 · 별칭 " + curAliases
          + "개를 지우고 백업 내용으로 바꿉니다. 되돌릴 수 없습니다.";
    } else {
      body += "지금 데이터(노선 " + curRoutes + "개 · 구간 " + curRides + "개 · 별칭 " + curAliases
          + "개)에 합칩니다. 같은 노선은 건너뜁니다.";
    }
    showGlassDialog(title, body, mode == BackupCodec.Mode.OVERWRITE ? "덮어쓰기" : "합치기", "취소",
        () -> applyBackupRestore(data, mode), null, mode == BackupCodec.Mode.OVERWRITE);
  }

  private void applyBackupRestore(BackupCodec.Parsed data, BackupCodec.Mode mode) {
    BackupCodec.Result res = BackupCodec.apply(data, mode, routeStore(), rideBook());
    backupNotice = res.message;
    backupNoticeError = !res.ok;
    toast(res.ok
        ? (mode == BackupCodec.Mode.OVERWRITE ? "백업으로 덮어썼습니다" : "백업을 합쳤습니다")
        : "복원하지 못했습니다");
    render();
  }

  private void addRouteActions(LinearLayout parent, BusRoute r, boolean editable) {
    LinearLayout tags = new LinearLayout(this);
    tags.setOrientation(LinearLayout.HORIZONTAL);
    tags.setGravity(Gravity.CENTER_VERTICAL);
    tags.addView(tag(r.badge(), R.color.op_primary, R.color.op_primary_container));
    TextView dur = new TextView(this);
    dur.setText(" · " + r.durationText());
    dur.setTextSize(13);
    dur.setTextColor(ink(R.color.op_text_secondary));
    tags.addView(dur);
    parent.addView(tags, new LinearLayout.LayoutParams(-1, -2));

    routeTitleRow(parent, r);

    if (!r.keyStops.isEmpty()) {
      Views.caption(parent, "경유: " + joinStops(r.keyStops));
    }
    if (!r.fare.isEmpty()) Views.caption(parent, "요금: " + r.fare);
    if (!r.note.isEmpty()) Views.caption(parent, r.note);
    // v0.1.17: 정거장 수를 모르면 미리 알림이 분 단위로 바뀜을 시작 전에 안내하고 바꿀 수 있게 한다.
    buildUnknownStopsPreNotice(parent, r);

    LinearLayout btns = Views.actions(parent);
    Views.primaryButton(btns, "출발", () -> startBusTrip(r));
    if (editable) {
      Views.button(btns, "수정", () -> showRouteDialog(r));
      Views.dangerButton(btns, "삭제", () -> confirmDeleteRoute(r));
    } else {
      Views.button(btns, "내 노선에 추가", () -> addCuratedRoute(r));
    }
  }

  /** v0.1.11: 저장 노선 삭제는 되돌릴 수 없어 확인 창을 거친다(예전에는 한 번 누르면 바로 지워졌다). */
  private void confirmDeleteRoute(final BusRoute r) {
    if (r == null) return;
    showGlassDialog("노선을 삭제할까요?",
        r.badge() + " · " + r.title() + "\n내 노선에서 지웁니다. 되돌릴 수 없습니다.",
        "삭제", "취소", () -> {
          routeStore().delete(r.id);
          toast("노선을 삭제했습니다");
          render();
        }, null, false);
  }

  /** v0.0.5: 대표 노선을 내 노선에 추가한다. 최대 개수에 닿았으면 이유를 분명히 알린다. */
  private void addCuratedRoute(BusRoute r) {
    if (routeStore().isFull()) {
      toast("저장 노선은 최대 " + RouteStore.MAX_ROUTES + "개까지입니다");
      return;
    }
    BusRoute added = routeStore().addFromCurated(r);
    toast(added == null ? "이미 저장된 노선입니다" : "내 노선에 추가했습니다");
    render();
  }

  private String joinStops(List<String> stops) {
    StringBuilder sb = new StringBuilder();
    for (String s : stops) {
      if (sb.length() > 0) sb.append(" → ");
      sb.append(s);
    }
    return sb.toString();
  }

  /**
   * v0.0.2: 노선 제목 줄 + (왕복 시내버스만) 1탭 [↔ 반대] 버튼. 내 노선과 대표 노선 카드가 같은 모양을
   * 쓴다. 시외버스·안내 카드는 방향별 운행이 달라 {@link BusRoute#canReverse()}가 false라 버튼이 없다.
   */
  private void routeTitleRow(LinearLayout parent, final BusRoute r) {
    LinearLayout row = new LinearLayout(this);
    row.setOrientation(LinearLayout.HORIZONTAL);
    row.setGravity(Gravity.CENTER_VERTICAL);
    TextView title = new TextView(this);
    title.setText(r.title());
    title.setTextSize(Views.BODY + 1);
    title.setTypeface(Views.medium());
    title.setTextColor(ink(R.color.op_text));
    title.setPadding(0, dp(8), 0, dp(8));
    row.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));
    if (r.canReverse()) {
      Button rev = smallButton("↔ 반대", false, () -> startBusTrip(r.reversed()));
      rev.setContentDescription("반대 방향으로 출발: " + r.targetStop + " → " + r.boardingStop);
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
      lp.setMargins(dp(8), 0, 0, 0);
      row.addView(rev, lp);
    }
    parent.addView(row, new LinearLayout.LayoutParams(-1, -2));
  }

  private void buildBusFilterChips(LinearLayout page) {
    LinearLayout row = chipRow();
    String[] filters = {"전체", "부산", "양산", "시외"};
    for (String f : filters) {
      int count = BusData.curatedByRegion(f).size();
      String label = f + " " + count;
      row.addView(choiceChip(label, f.equals(busFilter), () -> {
        if (f.equals(busFilter)) return;
        busFilter = f;
        render();
      }));
    }
    page.addView(scrollRow(row), new LinearLayout.LayoutParams(-1, -2));
    TextView c = Views.caption(page, "검증일 " + BusData.VERIFIED_ON + " · 운행 시각·요금은 바뀔 수 있습니다.");
    LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) c.getLayoutParams();
    lp.setMargins(dp(8), dp(8), dp(8), dp(16));
  }

  private void buildCuratedRouteCard(LinearLayout page, BusRoute r) {
    LinearLayout card = Views.card(page);
    LinearLayout head = new LinearLayout(this);
    head.setGravity(Gravity.CENTER_VERTICAL);
    TextView ov = Views.overline(head, "CURATED · " + r.badge());
    ov.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
    head.addView(tag(r.durationText(), R.color.op_primary, R.color.op_primary_container));
    card.addView(head, new LinearLayout.LayoutParams(-1, -2));
    routeTitleRow(card, r);
    if (!r.keyStops.isEmpty()) Views.body(card, "경유: " + joinStops(r.keyStops));
    if (!r.fare.isEmpty()) Views.caption(card, "요금: " + r.fare);
    if ("안내".equals(r.routeType)) {
      // 실제 노선이 아니라 참고 안내(예: 노포↔양산시내 직통 시외버스 없음)는 출발 버튼 없이 안내만 보여 준다.
      Views.callout(card, Views.Tone.INFO, "참고 안내", r.note);
      return;
    }
    Views.caption(card, r.note);
    // v0.1.17: 정거장 수를 모르면 미리 알림이 분 단위로 바뀜을 시작 전에 안내하고 바꿀 수 있게 한다.
    buildUnknownStopsPreNotice(card, r);
    LinearLayout btns = Views.actions(card);
    Views.primaryButton(btns, "출발", () -> startBusTrip(r));
    Views.button(btns, "내 노선에 추가", () -> addCuratedRoute(r));
  }

  /**
   * v0.1.17: 총 정거장 수를 모르는 노선(경유 정류장 미입력 버스 등)은 미리 알림 조건이 정거장 수가 아니라
   * 분 단위로 바뀐다. [출발]을 누르기 전에 그 사실과 지금 적용될 분을 알리고, 여기서 분 단위로 바꿀 수 있게 한다.
   */
  private void buildUnknownStopsPreNotice(LinearLayout card, BusRoute r) {
    if (r == null || r.stopsBetween() > 0) return;
    int mode = preMode();
    int value = r.alertBefore > 0 && mode == RideCountdown.MODE_STOPS ? r.alertBefore : preValue();
    int[] plan = AlightSettings.preAlertPlan(r.stopsBetween(), r.estMinutes, mode, value);
    final int minutes = plan[0] == RideCountdown.MODE_MINUTES ? plan[1] : 0;
    Views.callout(card, Views.Tone.INFO, "정거장 수 미상 — 미리 알림은 분 단위",
        StopEstimate.unknownStopsNotice(minutes));
    LinearLayout row = new LinearLayout(this);
    row.setOrientation(LinearLayout.HORIZONTAL);
    row.setGravity(Gravity.CENTER_VERTICAL);
    row.setPadding(0, dp(8), 0, dp(8));
    // v0.1.21: 숫자 입력칸 통일 — [−] [직접 입력] [+] [선택(휠 피커)] + 즉시 범위 오류.
    final Views.NumberBox minutesBox =
        Views.numberBox(this, "미리 알림 분", "분", 1, 30, minutes > 0 ? minutes : 2, busPreDraft);
    minutesBox.setOnDraftChanged(() -> busPreDraft = minutesBox.draft());
    final EditText minutesEdit = minutesBox.edit();
    minutesEdit.setContentDescription("정거장 수 미상 노선의 미리 알림 분");
    row.addView(minutesBox.view(), new LinearLayout.LayoutParams(0, -2, 1f));
    Button save = smallButton("분 저장", true, () -> {
      NumericInput.Result res = minutesBox.validate();
      Integer parsed = AlightSettings.parsePreMinutes(minutesEdit.getText().toString());
      if (parsed == null || !res.ok()) {
        toast(res.message.isEmpty() ? "잘못된 값입니다 (허용 범위: 1~30분)" : res.message);
        return;
      }
      busPreDraft = null;
      setPreAlert(RideCountdown.MODE_MINUTES, parsed.intValue());
    });
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
    lp.setMargins(dp(8), 0, 0, 0);
    row.addView(save, lp);
    card.addView(row, new LinearLayout.LayoutParams(-1, -2));
  }

  private void startBusTrip(BusRoute r) {
    int stops = r.stopsBetween();
    int mode = preMode();
    int value = preValue();
    if (r.alertBefore > 0 && mode == RideCountdown.MODE_STOPS) value = r.alertBefore;
    // v0.0.4: 중간 정류장 정보가 없어 1개로 세어지는 구간(예: 노포→석계 시외버스)은 출발 직후
    // "1정거장 전"이 바로 울리므로 분 단위로 대신한다(AlightSettings.preAlertPlan).
    // v0.1.1: 예상 분까지 넘겨 짧은 구간에서 미리 알림이 출발 직후 바로 울리지 않게 한다.
    int[] plan = AlightSettings.preAlertPlan(stops, r.estMinutes, mode, value);
    mode = plan[0];
    value = plan[1];
    String label = r.badge() + " · " + r.title();
    NextStopService.startTrip(this, label, r.estMinutes, stops, mode, value);
    // v0.1.14: 버스 탑승도 하차 알림 기록(노선명=배지, 제목=승차 → 하차)으로 남긴다.
    rideBook().beginRide("", "", "", r.badge(), r.title(), System.currentTimeMillis());
    requestNotifPermissionIfNeeded();
    toast("출발 · " + r.durationText() + " 카운트다운을 시작했습니다");
    postRender(250);
  }

  /** 노선 추가/수정 다이얼로그(불투명 Liquid Glass). existing == null이면 새 노선. */
  private void showRouteDialog(final BusRoute existing) {
    resetDialogPaletteHooks();
    final Dialog dialog = new Dialog(this);
    dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
    final String[] region = {existing == null ? busFilter.equals("전체") ? BusRoute.REGION_BUSAN : BusRoute.normalizeRegion(busFilter) : existing.region};

    // v0.1.9: 높이 상한을 화면의 86%(시스템 바 미고려)에서 쓸 수 있는 높이의 85%로 바꾸고,
    // 스크롤 본문(weight=1)만 늘어나게 해 [취소]/[저장] 버튼을 항상 아래에 고정한다.
    DialogBox box = new DialogBox(this);
    trackDialogBackground(box);
    // v0.1.12: 팝업 안쪽 여백 20dp — 노선 추가·수정 폼 8칸이 짧은 가로 화면에서도 스크롤된다.
    int pad = dp(UiScale.DIALOG_PAD_DP);
    box.setPadding(pad, pad, pad, pad);

    TextView title = new TextView(this);
    title.setText(existing == null ? "노선 추가" : "노선 수정");
    sizeDialogText(title, UiScale.DIALOG_TITLE_SP);
    title.setTypeface(Views.medium());
    trackDialogText(title, R.color.op_text);
    box.addView(title);

    LinearLayout form = new LinearLayout(this);
    form.setPadding(0, dp(8), 0, dp(8));
    dialogScrollBody(box, form);

    final LinearLayout regionRow = new LinearLayout(this);
    regionRow.setOrientation(LinearLayout.HORIZONTAL);
    form.addView(trackDialogText(label("지역"), R.color.op_text_secondary), formLp(dp(8)));
    form.addView(regionRow, new LinearLayout.LayoutParams(-1, -2));
    final TextView[] cells = new TextView[BusRoute.REGIONS.length];
    for (int i = 0; i < BusRoute.REGIONS.length; i++) {
      final String reg = BusRoute.REGIONS[i];
      final int idx = i;
      cells[i] = choiceChip(reg, reg.equals(region[0]), () -> {
        region[0] = reg;
        for (int j = 0; j < BusRoute.REGIONS.length; j++) {
          styleDialogChip(cells[j], BusRoute.REGIONS[j].equals(region[0]));
        }
      });
      dialogPaletteHooks.add(() -> styleDialogChip(cells[idx], reg.equals(region[0])));
      regionRow.addView(cells[i]);
    }

    final EditText routeNo = trackDialogField(field("예: 1003, 17, 2100, 시외", existing == null ? "" : existing.routeNo, InputType.TYPE_CLASS_TEXT));
    final EditText routeType = trackDialogField(field("유형 (간선·급행·일반·직행좌석·시외)", existing == null ? "" : existing.routeType, InputType.TYPE_CLASS_TEXT));
    final EditText boarding = trackDialogField(field("승차 정류장 / 터미널", existing == null ? "" : existing.boardingStop, InputType.TYPE_CLASS_TEXT));
    final EditText target = trackDialogField(field("하차 정류장 / 터미널", existing == null ? "" : existing.targetStop, InputType.TYPE_CLASS_TEXT));
    final EditText stops = trackDialogField(field("경유 정류장 (쉼표로 구분, 선택)", existing == null ? "" : joinStopsComma(existing.keyStops), InputType.TYPE_CLASS_TEXT));
    // v0.1.21: 예상 소요 시간도 통일된 숫자 입력칸([−] [직접 입력] [+] [선택]) — 1~600분.
    final Views.NumberBox minutesBox =
        Views.numberBox(this, "예상 소요 시간 (분)", "분", 1, 600, existing == null ? 20 : existing.estMinutes);
    final EditText minutes = minutesBox.edit();
    trackDialogField(minutes);
    minutes.setContentDescription("예상 소요 시간 (1~600분)");
    final EditText fare = trackDialogField(field("요금 안내 (선택)", existing == null ? "" : existing.fare, InputType.TYPE_CLASS_TEXT));
    final EditText note = trackDialogField(field("메모 (선택)", existing == null ? "" : existing.note, InputType.TYPE_CLASS_TEXT));

    addField(form, "노선 번호", routeNo);
    addField(form, "노선 유형", routeType);
    addField(form, "승차 정류장", boarding);
    addField(form, "하차 정류장", target);
    addField(form, "경유 정류장", stops);
    form.addView(trackDialogText(label("예상 소요 시간 (분)"), R.color.op_text_secondary), formLp(10));
    form.addView(minutesBox.view(), new LinearLayout.LayoutParams(-1, -2));
    addField(form, "요금", fare);
    addField(form, "메모", note);

    final TextView error = new TextView(this);
    sizeDialogText(error, UiScale.DIALOG_ERROR_SP);
    error.setTextColor(ink(R.color.op_danger));
    trackDialogText(error, R.color.op_danger);
    error.setPadding(0, dp(8), 0, 0);
    error.setVisibility(View.GONE);
    box.addView(error);

    LinearLayout btns = Views.actions(box);
    dialogButton(btns, "취소", dialog::dismiss);
    dialogPrimaryButton(btns, "저장", () -> {
      String b = boarding.getText().toString().trim();
      String t = target.getText().toString().trim();
      if (b.isEmpty() || t.isEmpty()) {
        error.setText("승차 정류장과 하차 정류장을 모두 입력하세요.");
        error.setVisibility(View.VISIBLE);
        return;
      }
      if (b.equals(t)) {
        error.setText("승차 정류장과 하차 정류장이 같습니다.");
        error.setVisibility(View.VISIBLE);
        return;
      }
      // v0.1.9: 빈 칸이면 새 노선은 기본 20분, 수정은 지금 저장된 예상 시간을 유지한다(예전에는 수정에서도
      // 비우면 조용히 20분으로 바뀌었다).
      int m = existing == null ? 20 : existing.estMinutes;
      // v0.1.5: 입력칸의 숫자는 0~9 ASCII 숫자만 받는다(전각·아랍어 숫자·앞의 '+' 거절).
      // v0.1.8: 17~18자리 같은 잘못된 입력을 조용히 20분으로 바꿔 저장하지 않고 사유를 보여 준다.
      // v0.1.21: 범위 밖·비숫자 입력은 인라인 오류 + 토스트로 안내하고 저장을 막는다(조용한 클램프 없음).
      NumericInput.Result mres = minutesBox.validate();
      Integer raw = RouteCodec.parseAsciiInt(minutes.getText().toString());
      if (mres.ok() && raw != null && raw.intValue() >= 1 && raw.intValue() <= 600) m = raw.intValue();
      else {
        String msg = mres.message.isEmpty() ? "잘못된 값입니다 (허용 범위: 1~600분)" : mres.message;
        error.setText(msg);
        error.setVisibility(View.VISIBLE);
        toast(msg);
        return;
      }
      List<String> stopList = splitStops(stops.getText().toString());
      String routeNoText = routeNo.getText().toString().trim();
      String routeTypeText = routeType.getText().toString().trim();
      String fareText = fare.getText().toString().trim();
      String noteText = note.getText().toString().trim();
      // v0.0.7: 백업 복원 코덱과 같은 길이 상한 — 내 데이터가 자기 JSON 백업으로 항상 왕복하게 한다.
      String lengthProblem = routeLengthProblem(routeNoText, routeTypeText, b, t, stopList, fareText, noteText);
      if (lengthProblem != null) {
        error.setText(lengthProblem);
        error.setVisibility(View.VISIBLE);
        return;
      }
      BusRoute route = new BusRoute(
          existing == null ? "" : existing.id, region[0], routeNoText,
          routeTypeText, b, t, stopList, m, existing == null ? 0 : existing.alertBefore,
          fareText, noteText, false);
      boolean ok;
      if (existing == null) ok = routeStore().add(route) != null;
      else ok = routeStore().update(route) != null;
      if (!ok) {
        boolean full = existing == null && routeStore().isFull();
        error.setText(full
            ? "저장 노선은 최대 " + RouteStore.MAX_ROUTES + "개까지입니다. 필요 없는 노선을 지운 뒤 다시 시도하세요."
            : "같은 노선(지역·번호·승차·하차)이 이미 저장되어 있습니다.");
        error.setVisibility(View.VISIBLE);
        return;
      }
      dialog.dismiss();
      toast(existing == null ? "노선을 저장했습니다" : "노선을 수정했습니다");
      render();
    });

    dialog.setContentView(box);
    applyDialogWindow(dialog.getWindow());
    presentDialog(dialog);
  }

  /** v0.0.7: 노선 입력이 BackupCodec의 필드 상한(노선번호 40·유형 30·정류장 80·경유 60개·요금 120·메모 500)을 넘으면 사유. */
  private static String routeLengthProblem(
      String routeNo, String routeType, String boarding, String target,
      List<String> stops, String fare, String note) {
    if (codePoints(routeNo) > BackupCodec.MAX_ROUTE_NO) return "노선 번호는 " + BackupCodec.MAX_ROUTE_NO + "자까지 저장할 수 있습니다.";
    if (codePoints(routeType) > BackupCodec.MAX_ROUTE_TYPE) return "노선 유형은 " + BackupCodec.MAX_ROUTE_TYPE + "자까지 저장할 수 있습니다.";
    if (codePoints(boarding) > BackupCodec.MAX_STOP || codePoints(target) > BackupCodec.MAX_STOP) {
      return "정류장 이름은 " + BackupCodec.MAX_STOP + "자까지 저장할 수 있습니다.";
    }
    if (stops.size() > BackupCodec.MAX_STOPS) return "경유 정류장은 " + BackupCodec.MAX_STOPS + "개까지 저장할 수 있습니다.";
    for (String st : stops) {
      if (codePoints(st) > BackupCodec.MAX_STOP) return "정류장 이름은 " + BackupCodec.MAX_STOP + "자까지 저장할 수 있습니다.";
    }
    if (codePoints(fare) > BackupCodec.MAX_FARE) return "요금 안내는 " + BackupCodec.MAX_FARE + "자까지 저장할 수 있습니다.";
    if (codePoints(note) > BackupCodec.MAX_NOTE) return "메모는 " + BackupCodec.MAX_NOTE + "자까지 저장할 수 있습니다.";
    return null;
  }

  private static int codePoints(String s) {
    return s == null ? 0 : s.codePointCount(0, s.length());
  }

  private LinearLayout.LayoutParams formLp(int top) {
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
    lp.setMargins(0, dp(top), 0, dp(8));
    return lp;
  }

  private TextView label(String text) {
    TextView t = new TextView(this);
    t.setText(text);
    t.setTextSize(13);
    t.setTypeface(Views.medium());
    t.setTextColor(ink(R.color.op_text_secondary));
    return t;
  }

  private void addField(LinearLayout form, String labelText, EditText input) {
    form.addView(trackDialogText(label(labelText), R.color.op_text_secondary), formLp(10));
    form.addView(input, new LinearLayout.LayoutParams(-1, -2));
  }

  private String joinStopsComma(List<String> list) {
    StringBuilder sb = new StringBuilder();
    for (String s : list) {
      if (sb.length() > 0) sb.append(", ");
      sb.append(s);
    }
    return sb.toString();
  }

  private List<String> splitStops(String raw) {
    List<String> out = new ArrayList<>();
    if (raw == null) return out;
    for (String s : raw.split("[,\n>→]")) {
      String t = s.trim();
      if (!t.isEmpty()) out.add(t);
    }
    return out;
  }

  private void buildApiCard(LinearLayout page) {
    LinearLayout card = Views.card(page);
    Views.cardHeader(card, "PUBLIC DATA", "공공데이터포털 인증키", "TAGO(국가대중교통정보센터) 버스 도착정보 API에 쓸 사용자 인증키입니다.");
    String saved = stringSetting(AlightSettings.KEY_API_KEY, "");
    boolean set = AlightSettings.keySet(saved);
    card.addView(Views.statusRow(card, "API 키 상태", set, set ? "저장됨 · " + AlightSettings.maskKey(saved) : "미설정"), new LinearLayout.LayoutParams(-1, -2));
    apiKeyEdit = field("서비스 키 입력 (data.go.kr)", "", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
    lp.setMargins(0, dp(8), 0, dp(8));
    card.addView(apiKeyEdit, lp);
    LinearLayout btns = Views.actions(card);
    Views.primaryButton(btns, "키 저장", () -> {
      String key = apiKeyEdit == null ? "" : apiKeyEdit.getText().toString().trim();
      if (key.isEmpty()) {
        toast("키를 입력하세요");
        return;
      }
      settings().edit().putString(AlightSettings.KEY_API_KEY, key).apply();
      toast("API 키를 저장했습니다");
      render();
    });
    Views.button(btns, "키 지우기", () -> {
      settings().edit().remove(AlightSettings.KEY_API_KEY).apply();
      toast("API 키를 지웠습니다");
      render();
    });
    Views.caption(card, "v0.0.1: 키 보관 훅만 제공하며 실시간 도착 조회는 아직 구현·검증되지 않았습니다.");
  }

  // ================================================================ TAB 3 — 연동 · 설정

  /**
   * v0.1.11: 설정 탭 — 6개의 접이식 묶음. 처음에는 모두 접혀 한 화면에 다 보이고, 묶음을 누르면
   * 그 묶음만 펼쳐진다(하나만 펼침). 펼친 내용은 기존 설정 카드 빌더를 그대로 불러 기능 손실이 없다.
   */
  private void buildSettingsPage(LinearLayout page) {
    Views.header(page, "연동 · 설정", "6묶음 설정 · 묶음을 누르면 펼쳐집니다. 처음에는 모두 접혀 한 화면에 들어옵니다.", null);

    LinearLayout groupCard = null;
    for (int i = 0; i < SettingsGroups.count(); i++) {
      final String id = SettingsGroups.idAt(i);
      if (groupCard == null) {
        groupCard = Views.card(page);
      } else {
        addSettingsHairline(groupCard);
      }
      boolean expanded = SettingsGroups.isExpanded(expandedSettingsGroup, id);
      groupCard.addView(settingsGroupRow(i, expanded));
      if (expanded) {
        groupCard = null;
        buildSettingsGroupContent(page, id);
      }
    }
  }

  /** v0.1.11: 묶음 사이 1dp 머리카락 구분선. */
  private void addSettingsHairline(LinearLayout card) {
    View line = new View(this);
    line.setBackgroundColor(ink(R.color.op_outline));
    card.addView(line, new LinearLayout.LayoutParams(-1, Math.max(1, dp(1))));
  }

  /** v0.1.11: 묶음 머리줄 — 왼쪽 제목·오른쪽 현재 상태 요약·펼침/접힘 셰브론. 높이 56dp. */
  private LinearLayout settingsGroupRow(final int index, final boolean expanded) {
    final String id = SettingsGroups.idAt(index);
    final String title = SettingsGroups.titleAt(index);
    final String subtitle = settingsGroupSubtitle(id);
    LinearLayout row = new LinearLayout(this);
    row.setOrientation(LinearLayout.HORIZONTAL);
    row.setGravity(Gravity.CENTER_VERTICAL);
    row.setMinimumHeight(dp(UiScale.ACCORDION_ROW_MIN_DP));
    row.setPadding(0, dp(8), 0, dp(8));
    row.setClickable(true);
    row.setFocusable(true);
    row.setBackground(new RippleDrawable(ColorStateList.valueOf(ink(R.color.op_outline)), null, Views.rounded(this, 0xffffffff, 12)));
    TextView tv = new TextView(this);
    tv.setText(title);
    // v0.1.12: 제목 14sp · 요약 11sp · 머리줄 최소 52dp. 360dp 폭에서 긴 제목("화면 · 테마 · 글래스 · 아이콘")이
    // 한 줄에 안 들어가면 말줄임으로 잘리는 대신 두 줄로 줄바꿈해 끝까지 보이게 한다.
    Views.cappedText(tv, this, UiScale.ACCORDION_TITLE_SP, UiScale.BUTTON_MAX_FONT_SCALE);
    tv.setTypeface(Views.medium());
    tv.setTextColor(ink(R.color.op_text));
    tv.setSingleLine(false);
    tv.setMaxLines(2);
    tv.setEllipsize(TextUtils.TruncateAt.END);
    // v0.1.33: TalkBack은 행 하나(제목 · 요약 · 펼침/접힘 설명)만 읽도록 자식 글자는 건너뛴다.
    tv.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, -2, 1f);
    tlp.setMargins(0, 0, dp(UiScale.ACCORDION_GAP_DP), 0);
    row.addView(tv, tlp);
    TextView sub = new TextView(this);
    sub.setText(subtitle);
    sub.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    Views.cappedText(sub, this, UiScale.ACCORDION_SUBTITLE_SP, UiScale.BUTTON_MAX_FONT_SCALE);
    sub.setTextColor(ink(R.color.op_text_secondary));
    sub.setSingleLine(true);
    sub.setEllipsize(TextUtils.TruncateAt.END);
    sub.setGravity(Gravity.END);
    row.addView(sub, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, -2));
    ImageView chev = new ImageView(this);
    chev.setImageResource(R.drawable.op_ic_expand_more);
    chev.setImageTintList(ColorStateList.valueOf(ink(R.color.op_text_secondary)));
    chev.setRotation(expanded ? 180 : 0);
    chev.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    // v0.1.33 (사용자 지시 — 헤더 전체 탭): 셰브런은 자기 클릭·포커스를 갖지 않고 행 높이 전체를
    // 채운다 — 화살표·화살표 아래 여백·제목·빈 공간 어디를 눌러도 행의 클릭 리스너가 토글한다.
    chev.setClickable(false);
    chev.setFocusable(false);
    chev.setScaleType(ImageView.ScaleType.CENTER);
    LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(dp(UiScale.ACCORDION_CHEVRON_DP), LinearLayout.LayoutParams.MATCH_PARENT);
    clp.setMargins(dp(UiScale.ACCORDION_CHEVRON_GAP_DP), 0, 0, 0);
    row.addView(chev, clp);
    row.setContentDescription(title + " · " + subtitle + " · " + Lang.f(expanded ? "a11y_expanded" : "a11y_collapsed", title));
    row.setOnClickListener(v -> {
      expandedSettingsGroup = SettingsGroups.toggle(expandedSettingsGroup, id);
      render();
    });
    return row;
  }

  /** v0.1.11: 묶음 오른쪽 한 줄 요약 — 실제 현재 값에서 바로 만든다(토글·저장 직후 render로 갱신). */
  private String settingsGroupSubtitle(String id) {
    if (SettingsGroups.TRIGGER.equals(id)) {
      boolean on = NextStopService.isServerOn();
      int port = on && NextStopService.serverPort() > 0 ? NextStopService.serverPort() : NextStopService.portOf(this);
      return SettingsGroups.triggerSubtitle(
          NextStopService.serverWanted(this), on, !NextStopService.serverError().isEmpty(), port);
    }
    if (SettingsGroups.ALERT.equals(id)) {
      return SettingsGroups.alertSubtitle(
          boolSetting(AlightSettings.KEY_VIBRATE_POPUP, AlightSettings.DEFAULT_VIBRATE_POPUP),
          boolSetting(AlightSettings.KEY_ALERT_SOUND, AlightSettings.DEFAULT_ALERT_SOUND),
          AlightRunner.notificationsAllowed(this),
          AlightSettings.preLabel(preMode(), preValue()),
          boolSetting(AlightSettings.KEY_VOICE_GUIDE, AlightSettings.DEFAULT_VOICE_GUIDE));
    }
    if (SettingsGroups.GPS.equals(id)) {
      return SettingsGroups.gpsSubtitle(NextStopService.computeGpsStatus(this));
    }
    if (SettingsGroups.DISPLAY.equals(id)) {
      return SettingsGroups.displaySubtitle(ThemePreference.mode(this), LiquidGlassDrawable.currentCardPercent(this));
    }
    if (SettingsGroups.DOCK.equals(id)) {
      return SettingsGroups.dockSubtitle(DockMotion.autoHideFrom(uiPrefs()), DockMotion.speedFrom(uiPrefs()));
    }
    if (SettingsGroups.UPDATE.equals(id)) {
      String cur = UpdateCenter.currentVersion(this);
      if (UpdateCenter.lastCheckedMs(this) <= 0L) return SettingsGroups.updateSubtitle(cur, "");
      String latest = UpdateCenter.latestVersion(this);
      if (!UpdateCenter.available(this)) latest = cur;
      return SettingsGroups.updateSubtitle(cur, latest);
    }
    return "";
  }

  /** v0.1.11: 펼친 묶음의 내용 — 기존 설정 섹션·카드 빌더를 그대로 불러 기능 손실이 없다. */
  private void buildSettingsGroupContent(LinearLayout page, String id) {
    if (SettingsGroups.TRIGGER.equals(id)) buildSettingsTriggerGroup(page);
    else if (SettingsGroups.ALERT.equals(id)) buildSettingsAlertGroup(page);
    else if (SettingsGroups.GPS.equals(id)) buildSettingsGpsGroup(page);
    else if (SettingsGroups.DISPLAY.equals(id)) buildSettingsDisplayGroup(page);
    else if (SettingsGroups.DOCK.equals(id)) buildSettingsDockGroup(page);
    else if (SettingsGroups.UPDATE.equals(id)) buildSettingsUpdateGroup(page);
  }

  private void buildSettingsTriggerGroup(LinearLayout page) {
    section(page, "TRIGGER · iPhone 단축어 위치 트리거", "단축어 웹훅 서버", "iPhone 단축어 '자동화'의 '도착'에서 이 서버 주소를 부르면 하차 알림이 울립니다. NextStop을 닫아도 포그라운드 서비스로 계속 듣습니다.");
    buildServerCard(page);
    buildAddressCard(page);
    buildShortcutGuideCard(page);
  }

  private void buildSettingsAlertGroup(LinearLayout page) {
    section(page, "ALERT · 하차 알림 동작", "영상 정지 · 진동 패턴 · 알림 소리 · 미리 알림", "하차 알림이 울릴 때 하는 일을 정합니다.");
    buildAlertCard(page);
    buildTestCard(page);
    // v0.1.14: 배터리 최적화·백그라운드 제한 점검 카드(새 권한 없이 상태 확인 + 안전한 설정 화면 열기).
    section(page, "BATTERY · 백그라운드 제한 점검", "배터리 최적화 · 백그라운드 제한",
        "ColorOS·Android가 백그라운드 앱의 타이머를 늦추면 하차 알림이 늦거나 울리지 않을 수 있습니다. 지금 상태를 확인하고 허용 화면으로 바로 이동합니다.");
    buildBatteryCard(page);
  }

  private void buildSettingsGpsGroup(LinearLayout page) {
    section(page, "GPS · 직접 감지 (실험적)", "GPS 상태", "GPS가 없는 기기(OPPO Pad Mini OPD2515)에서는 자동으로 잠기고 절대 오류를 내지 않습니다.");
    buildGpsCard(page);
  }

  private void buildSettingsDisplayGroup(LinearLayout page) {
    section(page, "THEME · 테마", "화면 테마", "배경은 라이트 #F5F6F8 / 다크 #0E1014 단색 무채색만 사용합니다.");
    buildThemeCard(page);

    section(page, "GLASS · LIQUID GLASS 투명도", "하단 독 · 카드 투명도", "0% 불투명 ~ 100% 완전 투명. 팝업/다이얼로그는 슬라이더와 무관하게 항상 불투명(고정)입니다.");
    buildGlassCard(page);

    section(page, "ICON · 앱 아이콘", "런처 아이콘 (5종)", "선택하면 홈 화면 아이콘과 앱 안 상단 로고가 함께 바뀝니다.");
    buildIconCard(page);
  }

  private void buildSettingsDockGroup(LinearLayout page) {
    section(page, "DOCK · 하단 독", "하단 독 자동 숨김 · 애니메이션 속도", "스크롤할 때 하단 독을 숨길지, 하단 독 숨김·표시와 탭 선택 표시 이동 애니메이션을 얼마나 빠르게 할지 정합니다.");
    buildDockCard(page);
  }

  private void buildSettingsUpdateGroup(LinearLayout page) {
    section(page, "UPDATE · 업데이트", "앱 업데이트", "GitHub WaraGe/NextStop Releases에서 새 버전을 확인하고 SHA-256 검증 후 설치 화면을 엽니다.");
    buildUpdateCard(page);

    section(page, "APP · 앱 정보 · 진단", "앱 정보 · 진단", "설치된 버전·권한·내장 노선/역·내 저장 노선 수를 한 줄 요약 배지로 보여 줍니다.");
    buildAppInfoCard(page);
  }

  // ---- APP INFO · 진단 (v0.1.0)

  /**
   * v0.1.0: 앱 정보·진단 카드. 버전 · 선언 권한 수 · 166역/대표 버스 15노선 · 내 노선 수를 한 줄 배지로
   * 요약하고, 같은 값을 실제 설치 정보·매니페스트·저장소에서 계산해 나란히 보여 준다.
   */
  private void buildAppInfoCard(LinearLayout page) {
    LinearLayout card = Views.card(page);
    String ver = UpdateCenter.currentVersion(this);
    if (ver.isEmpty()) ver = "?";
    int perms = declaredPermissionCount();
    int stations = MetroData.totalStationCount();
    int subwayLines = MetroData.lines().length;
    int curatedBus = BusData.curated().size();
    int myRoutes = routeStore().size();
    int pinned = rideBook().pinned().size();
    int recent = rideBook().recent().size();
    int aliases = rideBook().aliasCount();
    String badgeText = AppSummary.badge(ver, perms, stations, curatedBus, myRoutes);
    Views.cardHeader(card, "APP · INFO", "앱 정보 · 진단",
        "설치된 앱의 버전·권한·내장 노선/역·내 저장 데이터를 한 줄로 요약합니다.");
    TextView badge = tag(badgeText, R.color.op_primary, R.color.op_primary_container);
    badge.setEllipsize(TextUtils.TruncateAt.END);
    badge.setContentDescription("앱 요약 배지: " + badgeText);
    LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-1, -2);
    blp.setMargins(0, dp(8), 0, dp(8));
    card.addView(badge, blp);
    card.addView(Views.statusRow(card, "버전", true, versionBadge()), new LinearLayout.LayoutParams(-1, -2));
    card.addView(Views.statusRow(card, "권한", true, perms + "개 · 저장소 권한 없음"), new LinearLayout.LayoutParams(-1, -2));
    card.addView(Views.statusRow(card, "내 노선", true, myRoutes + "개"), new LinearLayout.LayoutParams(-1, -2));
    Views.body(card, "내장 데이터: " + AppSummary.dataLine(subwayLines, stations, curatedBus));
    Views.body(card, "내 저장: " + AppSummary.savedLine(myRoutes, pinned, recent, aliases));
    LinearLayout btns = Views.actions(card);
    Views.primaryButton(btns, "앱 정보 열기", this::openAppDetails);
    Views.button(btns, "진단 로그 내보내기", this::exportDiagnosticLog);
    Views.caption(card, "이 카드의 숫자는 설치된 패키지 정보·매니페스트 권한·내장 데이터·저장소에서 매번 계산합니다. [진단 로그 내보내기]는 토큰·URL·경로를 가린 요약을 보여 주고 복사할 수 있게 합니다.");
  }

  /** v0.1.11: 토큰·URL·경로를 가린 진단 로그를 보여 주고 [복사]로 클립보드에 넣는다(다이얼로그는 기존 공용 빌더). */
  private void exportDiagnosticLog() {
    final String log = buildDiagnosticLog();
    showGlassDialog("진단 로그", log, "복사", "닫기", () -> {
      if (copyToClipboard(log)) toast("진단 로그를 복사했습니다 — 토큰·URL·경로는 가렸습니다");
      else toast("진단 로그를 복사하지 못했습니다");
    }, null, false);
  }

  /** v0.1.11: 진단 보고서 한 장 — 실제 상태에서 계산하고 토큰·URL·경로는 넣지 않는다. */
  private String buildDiagnosticLog() {
    DiagnosticLog.Report r = new DiagnosticLog.Report();
    r.appVersion = UpdateCenter.currentVersion(this);
    r.versionCode = packageVersionCode();
    r.time = formatCheckTime(System.currentTimeMillis());
    r.sdkInt = Build.VERSION.SDK_INT;
    String man = Build.MANUFACTURER == null ? "" : Build.MANUFACTURER.trim();
    String model = Build.MODEL == null ? "" : Build.MODEL.trim();
    r.device = man.isEmpty() ? model : man + " " + model;
    r.permissionsDeclared = declaredPermissionCount();
    r.permissionsGranted = grantedPermissionCount();
    r.theme = ThemePreference.mode(this);
    r.routes = routeStore().size();
    r.pinned = rideBook().pinned().size();
    r.recent = rideBook().recent().size();
    r.aliases = rideBook().aliasCount();
    r.backupRecorded = false;
    try {
      // v0.1.28 감사: 진단 보고서는 어떤 설정 상태에서도 만들어져야 한다 — 손상 prefs의 getAll() 예외를 흡수한다.
      r.backupRecorded = settings().getAll().get(BackupStamp.KEY) != null;
    } catch (RuntimeException ignored) {
    }
    r.backupSchema = BackupCodec.SCHEMA_VERSION;
    r.serverWanted = NextStopService.serverWanted(this);
    r.serverOn = NextStopService.isServerOn();
    r.serverFailed = !NextStopService.serverError().isEmpty();
    r.port = r.serverOn && NextStopService.serverPort() > 0 ? NextStopService.serverPort() : NextStopService.portOf(this);
    r.tokenState = AlightSettings.isTokenFormat(NextStopService.ensureToken(this)) ? "ok" : "invalid";
    r.alert = AlertMode.badge(
        boolSetting(AlightSettings.KEY_VIBRATE_POPUP, AlightSettings.DEFAULT_VIBRATE_POPUP),
        boolSetting(AlightSettings.KEY_ALERT_SOUND, AlightSettings.DEFAULT_ALERT_SOUND),
        AlightRunner.notificationsAllowed(this));
    r.preLabel = AlightSettings.preLabel(preMode(), preValue());
    if (lastAlightAt > 0L) {
      String pause = lastAlightPauseText == null || lastAlightPauseText.isEmpty() ? "알림" : lastAlightPauseText;
      r.lastAlight = formatCheckTime(lastAlightAt) + " · " + pause;
    } else {
      r.lastAlight = "none";
    }
    r.tripActive = NextStopService.tripActive();
    r.tripPaused = NextStopService.tripPaused();
    Map<String, ?> ui = uiPrefs();
    r.dockAutoHide = DockMotion.autoHideFrom(ui);
    r.dockSpeed = DockMotion.speedFrom(ui);
    long checked = UpdateCenter.lastCheckedMs(this);
    String latest = UpdateCenter.latestVersion(this);
    // v0.1.30 (PadCTS v1.3.10 패리티): 최근 확인 기록을 한 번만 읽어 마지막 확인 소요 시간(ms)을
    // 상태 줄에도 붙이고, 기록 줄마다(line)에도 같은 ms를 표시한다.
    List<UpdateHistory.Record> histRecords = UpdateCenter.checkHistory(this);
    String lastElapsed = histRecords.isEmpty() ? "" : UpdateHistory.elapsedText(histRecords.get(0).elapsedMs);
    if (checked <= 0L) r.updateState = "not checked";
    else r.updateState = (UpdateCenter.lastCheckOk(this) ? "check ok" : "check failed")
        + (latest.isEmpty() ? "" : " · latest v" + latest)
        + (lastElapsed.isEmpty() ? "" : " · " + lastElapsed);
    StringBuilder histText = new StringBuilder();
    for (UpdateHistory.Record rec : histRecords) {
      if (histText.length() > 0) histText.append('\n');
      histText.append(UpdateHistory.line(rec, formatHistoryTime(rec.atMs)));
    }
    r.updateHistory = histText.toString();
    // v0.1.33: 최근 받기 기록 3건 — 다운로드 결과·시도 횟수·경과 ms·실패 분류를 진단 보고서 블록에 담는다.
    List<DownloadHistory.Record> dlRecords = UpdateCenter.downloadHistory(this);
    StringBuilder dlText = new StringBuilder();
    for (DownloadHistory.Record rec : dlRecords) {
      if (rec == null) continue;
      String dlRow = DownloadHistory.line(rec, formatHistoryTime(rec.atMs));
      // v0.1.36: 빈 시각으로 만들어진 빈 줄은 진단 보고서에도 넣지 않는다.
      if (dlRow.isEmpty()) continue;
      if (dlText.length() > 0) dlText.append('\n');
      dlText.append(dlRow);
    }
    r.downloadHistory = dlText.toString();
    // v0.1.35 (PadCTS v1.3.16 · SmoothOS v0.5.5 패리티): 받기 이력의 성공률·평균 소요 ms 한 줄을
    // 진단 블록에도 붙인다.
    r.downloadStats = DownloadHistory.statsLine(dlRecords);
    // v0.1.37 (PadCTS v1.3.18 · PadFont v1.3.16 파리티): 결과별 건수(성공·취소·실패·실패 사유별 횟수)를
    // 진단 보고서의 download counts: 줄로 남긴다.
    r.downloadCounts = DownloadHistory.countsLine(dlRecords);
    // v0.1.43(v0.1.42 후보 3 — 진단 보고서 대기 APK 줄): 대기 APK 정보(versionCode · minSdk)와 설치 전
    // 호환성 안내(사전 안내), 저장 공간 정리 한 줄(받아 둔 파일 · 오래된 .idsig/.part 잔존 건수·십진 크기)을
    // 진단 보고서에도 남긴다. 대기 파일이 없으면 정보·안내 줄은 생략되고 저장 공간 줄은 잔존이 있을 때만 남는다.
    final String pendingForDiag = UpdateCenter.pendingApk(this);
    if (!pendingForDiag.isEmpty()) {
      AppUpdater.PendingMeta diagMeta = UpdateCenter.pendingMeta(this, pendingForDiag);
      if (diagMeta != null) {
        r.pendingApkInfo = DownloadHistory.pendingMetaInfoLine(diagMeta.versionCode, diagMeta.minSdk);
        r.pendingCompat =
            DownloadHistory.pendingCompatNotice(
                diagMeta.minSdk, diagMeta.versionCode, Build.VERSION.SDK_INT,
                UpdateCenter.installedVersionCode(this));
      }
      // v1.0.0 최종 감사: 서명 불일치·다운그레이드·패키지 불일치로 설치가 막힌 대기 APK라면 그 사유를
      // 진단 보고서에 한 줄로 남긴다(예전에는 카드·팝업에만 보이고 [진단 공유] 보고서에는 없었다).
      r.pendingBlock = InstallCheck.blockReportLine(pendingInstallBlockState(pendingForDiag));
      final long diagPendingSize = UpdateCenter.pendingSizeBytes(this, pendingForDiag);
      final UpdateStorage.ScanResult diagScan =
          UpdateCenter.staleUpdateScan(this, pendingForDiag);
      final List<UpdateStorage.Leftover> diagStale = diagScan.leftovers;
      r.updateStorage =
          UpdateStorage.spaceLine(true, diagPendingSize, diagStale.size(),
              UpdateStorage.totalBytes(diagStale), diagScan.truncated);
    } else {
      final UpdateStorage.ScanResult diagScan = UpdateCenter.staleUpdateScan(this, "");
      final List<UpdateStorage.Leftover> diagStale = diagScan.leftovers;
      r.updateStorage =
          UpdateStorage.spaceLine(false, 0L, diagStale.size(), UpdateStorage.totalBytes(diagStale),
              diagScan.truncated);
    }
    return DiagnosticLog.build(r);
  }

  /** v0.1.11: 선언 권한 중 지금 허용된 개수(진단용). */
  private int grantedPermissionCount() {
    try {
      PackageManager pm = getPackageManager();
      String[] requested = Build.VERSION.SDK_INT >= 33
          ? pm.getPackageInfo(getPackageName(), PackageManager.PackageInfoFlags.of(0)).requestedPermissions
          : pm.getPackageInfo(getPackageName(), 0).requestedPermissions;
      if (requested == null) return 0;
      int granted = 0;
      for (String p : requested) {
        if (p != null && checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED) granted++;
      }
      return granted;
    } catch (PackageManager.NameNotFoundException | RuntimeException e) {
      return 0;
    }
  }

  /** v0.1.11: 설치된 앱의 versionCode(읽지 못하면 -1). */
  private long packageVersionCode() {
    try {
      android.content.pm.PackageInfo info = Build.VERSION.SDK_INT >= 33
          ? getPackageManager().getPackageInfo(getPackageName(), PackageManager.PackageInfoFlags.of(0))
          : getPackageManager().getPackageInfo(getPackageName(), 0);
      return info.getLongVersionCode();
    } catch (PackageManager.NameNotFoundException | RuntimeException e) {
      return -1L;
    }
  }

  /** 매니페스트에 선언된 권한 수(보통 8개). 읽을 수 없으면 0. */
  private int declaredPermissionCount() {
    try {
      PackageManager pm = getPackageManager();
      String[] requested = Build.VERSION.SDK_INT >= 33
          ? pm.getPackageInfo(getPackageName(), PackageManager.PackageInfoFlags.of(0)).requestedPermissions
          : pm.getPackageInfo(getPackageName(), 0).requestedPermissions;
      return requested == null ? 0 : requested.length;
    } catch (PackageManager.NameNotFoundException | RuntimeException e) {
      return 0;
    }
  }

  /** 배지·진단용 짧은 버전 표기: "v0.1.0 · 10" (versionName · versionCode). */
  private String versionBadge() {
    try {
      android.content.pm.PackageInfo info = Build.VERSION.SDK_INT >= 33
          ? getPackageManager().getPackageInfo(getPackageName(), PackageManager.PackageInfoFlags.of(0))
          : getPackageManager().getPackageInfo(getPackageName(), 0);
      String name = info.versionName == null || info.versionName.trim().isEmpty() ? "?" : info.versionName.trim();
      return "v" + name + " · " + info.getLongVersionCode();
    } catch (PackageManager.NameNotFoundException | RuntimeException e) {
      return "v?";
    }
  }

  // ---- TRIGGER

  private void buildServerCard(LinearLayout page) {
    LinearLayout card = Views.card(page);
    Views.cardHeader(card, "SHORTCUT WEBHOOK", "단축어 트리거 서버", "아래 스위치를 켜면 로컬 HTTP 서버가 켜지고, iPhone 단축어가 보낸 요청을 기다립니다.");
    final boolean on = NextStopService.isServerOn();
    final boolean wanted = NextStopService.serverWanted(this);
    final String serverErr = NextStopService.serverError();
    // v0.0.2: 바인딩 실패(포트 사용 중 등)를 "시작 중…"으로 영원히 두지 않고 실패로 보여 준다.
    String serverStatus = on
        ? "실행 중 · 포트 " + (NextStopService.serverPort() > 0 ? NextStopService.serverPort() : NextStopService.portOf(this))
        : (!wanted ? "중지됨" : (!serverErr.isEmpty() ? "시작 실패" : "시작 중…"));
    card.addView(Views.statusRow(card, "서버 상태", on, serverStatus), new LinearLayout.LayoutParams(-1, -2));
    if (!on && wanted && !serverErr.isEmpty()) {
      Views.callout(card, Views.Tone.WARNING, "서버를 시작하지 못했습니다", serverErr + " 포트를 바꾸거나 잠시 뒤 다시 켜 보세요.");
    }
    Views.toggleRow(card, "단축어 트리거 서버 켜기", "같은 Wi-Fi·핫스팟에 iPhone이 연결되어 있어야 합니다. 알림 권한이 있으면 상태 알림이 표시됩니다.",
        wanted, (buttonView, isChecked) -> onServerToggle(isChecked));

    Views.divider(card);
    TextView hl = Views.heading(card, "포트");
    hl.setPadding(0, 0, 0, dp(8));
    LinearLayout portRow = new LinearLayout(this);
    portRow.setOrientation(LinearLayout.HORIZONTAL);
    portRow.setGravity(Gravity.CENTER_VERTICAL);
    // v0.1.21: 포트 입력칸도 통일된 숫자 입력칸([−] [직접 입력] [+] [선택]) — 1024~65535.
    portBox = Views.numberBox(this, "서버 포트", "", AlightSettings.MIN_PORT, AlightSettings.MAX_PORT,
        NextStopService.portOf(this), portDraft);
    portBox.setOnDraftChanged(() -> portDraft = portBox.draft());
    portEdit = portBox.edit();
    portRow.addView(portBox.view(), new LinearLayout.LayoutParams(0, -2, 1f));
    Button savePort = smallButton("포트 저장", true, () -> onSavePort());
    LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-2, -2);
    sp.setMargins(dp(8), 0, 0, 0);
    portRow.addView(savePort, sp);
    card.addView(portRow, new LinearLayout.LayoutParams(-1, -2));
    Views.caption(card, "기본 8765 · 범위 1024~65535. 서버가 켜져 있으면 바뀌는 포트로 다시 시작합니다.");
  }

  private void onServerToggle(boolean enable) {
    if (enable) {
      requestNotifPermissionIfNeeded();
      NextStopService.startServer(this);
    } else {
      NextStopService.stopServer(this);
    }
    postRender(300);
    postRender(900);
  }

  private void onSavePort() {
    if (portEdit == null) return;
    // v0.1.21: 범위 밖·비숫자 입력은 인라인 오류 + 토스트로 안내하고 저장을 막는다.
    NumericInput.Result res =
        portBox != null
            ? portBox.validate()
            : NumericInput.validate(portEdit.getText().toString(), AlightSettings.MIN_PORT, AlightSettings.MAX_PORT, "");
    Integer p = AlightSettings.parsePort(portEdit.getText().toString());
    if (p == null || !res.ok()) {
      toast(res.message.isEmpty() ? "잘못된 값입니다 (허용 범위: 1024~65535)" : res.message);
      return;
    }
    boolean wasOn = NextStopService.isServerOn() || NextStopService.serverWanted(this);
    // v0.1.11: 같은 포트를 다시 저장했을 때 서버를 괜한 재시작 없이 그대로 둔다.
    if (wasOn && p.intValue() == NextStopService.portOf(this)) {
      settings().edit().putInt(AlightSettings.KEY_PORT, p).apply();
      portDraft = null;
      toast("이미 포트 " + p + "로 실행 중입니다");
      render();
      return;
    }
    settings().edit().putInt(AlightSettings.KEY_PORT, p).apply();
    portDraft = null;
    if (wasOn) {
      // v0.0.2: 중지 후 300ms 뒤 다시 시작하는 대신, 서비스가 한 번에 옛 소켓을 닫고 새 포트로 다시 바인딩한다.
      NextStopService.restartServer(this);
    }
    toast("포트를 " + p + "로 저장했습니다");
    render();
    if (wasOn) postRender(350);
  }

  private void buildAddressCard(LinearLayout page) {
    LinearLayout card = Views.card(page);
    Views.cardHeader(card, "ADDRESS · TOKEN", "연결 주소와 토큰", "iPhone과 같은 네트워크에 있는 주소의 URL을 단축어에 붙여넣으세요. 주소마다 토큰이 포함된 하차 트리거 URL을 복사할 수 있습니다.");

    final String token = NextStopService.ensureToken(this);
    final int port = NextStopService.portOf(this);

    LinearLayout labelRow = new LinearLayout(this);
    labelRow.setOrientation(LinearLayout.VERTICAL);
    TextView hl = Views.heading(labelRow, "하차 지점 이름 (label)");
    hl.setPadding(0, 0, 0, dp(8));
    triggerLabelEdit = field("예: 양산 시외버스터미널", triggerLabel, InputType.TYPE_CLASS_TEXT);
    triggerLabelEdit.addTextChangedListener(new TextWatcher() {
      @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
      @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
      @Override public void afterTextChanged(Editable s) {
        triggerLabel = s == null || s.toString().trim().isEmpty() ? "하차 지점" : s.toString().trim();
        // 주소 행의 미리보기 글자만 가볍게 바꾼다(전체 다시 그리지 않음).
        refreshUrlRows();
      }
    });
    labelRow.addView(triggerLabelEdit, new LinearLayout.LayoutParams(-1, -2));
    LinearLayout.LayoutParams lrp = new LinearLayout.LayoutParams(-1, -2);
    lrp.setMargins(0, 0, 0, dp(8));
    card.addView(labelRow, lrp);

    // v0.0.7: iPhone 단축어 자동화 URL 도우미 — 하차 지점 빠른 선택 + 미리 알림 선택으로 완성된 웹훅
    // URL(…&pre=1 또는 …&preMin=3)을 미리 보고 [URL 복사]로 복사한다.
    TextView sh = Views.heading(card, "단축어 URL 도우미");
    sh.setPadding(0, 0, 0, dp(8));
    Views.caption(card, "최근·즐겨찾기 구간이나 저장한 버스 노선의 하차 지점을 누르면 라벨이 채워집니다. 미리 알림을 고르면 아래 [URL 복사]가 &pre= / &preMin=까지 포함한 완성 URL을 담습니다.");
    List<String> labelPicks = shortcutLabelPicks();
    if (!labelPicks.isEmpty()) {
      LinearLayout pickRow = chipRow();
      for (String pick : labelPicks) {
        final String value = pick;
        pickRow.addView(choiceChip(value, value.equals(triggerLabel), () -> {
          triggerLabel = value;
          render();
        }));
      }
      LinearLayout.LayoutParams prlp = new LinearLayout.LayoutParams(-1, -2);
      prlp.setMargins(0, dp(8), 0, dp(8));
      card.addView(scrollRow(pickRow), prlp);
    }
    TextView preHl = Views.heading(card, "미리 알림 포함");
    preHl.setPadding(0, dp(8), 0, dp(8));
    LinearLayout preRow = chipRow();
    for (int i = 0; i < UrlBuilder.PRE_OPTION_STOPS.length; i++) {
      final int idx = i;
      preRow.addView(choiceChip(UrlBuilder.preOptionLabel(i), i == shortcutPreOption, () -> {
        shortcutPreOption = idx;
        render();
      }));
    }
    card.addView(scrollRow(preRow), new LinearLayout.LayoutParams(-1, -2));
    shortcutSummaryView = Views.caption(card, "라벨: " + triggerLabel + " · 미리 알림: " + UrlBuilder.preOptionLabel(shortcutPreOption));
    // v0.1.4: [URL 복사] 성공 시 복사한 주소·라벨·미리 알림을 여기에 강조해 남긴다(아직 복사 전이면 숨김).
    shortcutCopyView = Views.caption(card, "");
    shortcutCopyView.setVisibility(View.GONE);

    final List<String> addrs = localAddresses();
    boolean lan = false;
    for (String a : addrs) if (!a.startsWith("127.")) lan = true;
    if (!lan) {
      Views.callout(card, Views.Tone.WARNING, "Wi-Fi/핫스팟에 연결되지 않음",
          "지금은 이 기기 안(127.0.0.1)에서만 열리는 주소입니다. iPhone이 같은 Wi-Fi 또는 이 기기의 핫스팟에 연결된 뒤 다시 열면 LAN 주소가 표시됩니다.");
    }
    urlRowBox = new LinearLayout(this);
    urlRowBox.setOrientation(LinearLayout.VERTICAL);
    card.addView(urlRowBox, new LinearLayout.LayoutParams(-1, -2));
    refreshUrlRows();

    Views.divider(card);
    TextView tl = Views.heading(card, "비밀 토큰");
    tl.setPadding(0, 0, 0, dp(8));
    // v0.1.11: 토큰은 기본으로 가려서 표시하고, [토큰 보기]를 눌렀을 때만 펼친다(안전 복사는 언제나 전체 값).
    TextView tokenView = new TextView(this);
    tokenView.setText(tokenVisible ? token : SecretMask.maskSecret(token));
    tokenView.setTextSize(12);
    tokenView.setTypeface(Typeface.MONOSPACE);
    tokenView.setTextIsSelectable(tokenVisible);
    tokenView.setTextColor(ink(R.color.op_text_secondary));
    tokenView.setBackground(Views.rounded(this, ink(R.color.op_surface_high), 10));
    tokenView.setPadding(dp(16), dp(8), dp(16), dp(8));
    tokenView.setContentDescription(tokenVisible ? "비밀 토큰 표시 중" : "비밀 토큰 가림 — 보려면 토큰 보기");
    card.addView(tokenView, new LinearLayout.LayoutParams(-1, -2));
    LinearLayout tokRow = Views.actions(card);
    Views.button(tokRow, tokenVisible ? "토큰 숨기기" : "토큰 보기", () -> {
      tokenVisible = !tokenVisible;
      render();
    });
    Views.button(tokRow, "토큰 복사", () -> {
      // v0.1.5: 클립보드 쓰기 결과를 확인해 실패하면 성공이라고 안내하지 않는다.
      if (copyToClipboard(token)) {
        toast("토큰을 복사했습니다");
      } else {
        toast("토큰을 복사하지 못했습니다 — 토큰을 길게 눌러 직접 복사하세요");
      }
    });
    Views.button(tokRow, "토큰 새로 만들기", this::confirmRegenerateToken);
    Views.caption(card, "토큰은 이 기기에만 저장되는 무작위 32자리 값입니다. 주소를 아는 다른 기기라도 토큰이 없으면 401로 거절합니다. 화면에는 앞뒤 4자만 보이고, [토큰 복사]는 가려져 있어도 전체 값을 클립보드에 복사합니다.");
  }

  /**
   * v0.1.11: 토큰 새로 만들기는 지금 토큰으로 만든 iPhone 단축어 URL을 모두 401로 만들기 때문에
   * 확인 창을 거친다(예전에는 한 번 누르면 바로 바뀌었다).
   */
  private void confirmRegenerateToken() {
    showGlassDialog("토큰을 새로 만들까요?",
        "지금 토큰으로 만든 iPhone 단축어 URL은 모두 401로 거절됩니다. 새로 만든 뒤 단축어 URL을 다시 복사해야 합니다.",
        "새로 만들기", "취소", () -> {
          NextStopService.regenerateToken(this);
          boolean wasOn = NextStopService.serverWanted(this);
          if (wasOn) {
            // v0.0.2: 같은 방식으로 서비스가 한 번에 새 토큰 서버로 다시 바인딩한다.
            NextStopService.restartServer(this);
          }
          toast("토큰을 새로 만들었습니다 — 단축어 URL도 다시 복사하세요");
          render();
          if (wasOn) postRender(350);
        }, null, false);
  }

  /** v0.0.7: 단축어 URL 도우미의 빠른 하차 지점(최근·즐겨찾기 구간의 하차역 → 저장 노선의 하차 정류장). */
  private List<String> shortcutLabelPicks() {
    List<String> out = new ArrayList<>();
    List<RideBook.Ride> quick = rideBook().quickList();
    if (quick.isEmpty()) quick = RideBook.presets();
    for (RideBook.Ride r : quick) addLabelPick(out, r.to);
    for (BusRoute r : routeStore().all()) addLabelPick(out, r.targetStop);
    return out;
  }

  private static void addLabelPick(List<String> out, String name) {
    if (out.size() >= 8 || name == null) return;
    String s = name.trim();
    if (s.isEmpty() || s.length() > 60 || out.contains(s)) return;
    out.add(s);
  }

  private LinearLayout urlRowBox;
  private final List<String[]> urlRowRefs = new ArrayList<>();

  private void refreshUrlRows() {
    if (urlRowBox == null) return;
    if (shortcutSummaryView != null) {
      shortcutSummaryView.setText("라벨: " + triggerLabel + " · 미리 알림: " + UrlBuilder.preOptionLabel(shortcutPreOption));
    }
    urlRowBox.removeAllViews();
    urlRowRefs.clear();
    String token = NextStopService.ensureToken(this);
    int port = NextStopService.portOf(this);
    List<String> addrs = localAddresses();
    for (String host : addrs) {
      final String url = UrlBuilder.triggerUrlForOption(host, port, token, triggerLabel, shortcutPreOption);
      LinearLayout row = new LinearLayout(this);
      row.setOrientation(LinearLayout.HORIZONTAL);
      row.setGravity(Gravity.CENTER_VERTICAL);
      row.setPadding(0, dp(8), 0, dp(8));
      TextView tv = new TextView(this);
      // v0.1.11: 표시용 URL은 토큰 질의 값만 가운데를 가린다(복사 버튼은 전체 URL을 담는다).
      tv.setText(tokenVisible ? url : SecretMask.maskUrl(url));
      tv.setTextSize(12);
      tv.setTypeface(Typeface.MONOSPACE);
      tv.setTextColor(ink(R.color.op_text_secondary));
      tv.setSingleLine(true);
      tv.setEllipsize(TextUtils.TruncateAt.MIDDLE);
      tv.setContentDescription((tokenVisible ? "트리거 URL" : "트리거 URL (토큰 가림)") + " · " + host + " · " + UrlBuilder.preOptionLabel(shortcutPreOption));
      row.addView(tv, new LinearLayout.LayoutParams(0, -2, 1f));
      // v0.0.5: 이 주소로 /ping을 실제로 보내 확인한다(백그라운드 스레드 — 메인 스레드 네트워크 금지 회피).
      Button ping = smallButton("테스트", false, () -> probeHostsAsync(Collections.singletonList(host), port));
      ping.setContentDescription(host + " 트리거 서버 연결 테스트");
      LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(-2, -2);
      pp.setMargins(dp(8), 0, 0, 0);
      row.addView(ping, pp);
      Button b = smallButton(CopyNote.copyButtonLabel(CopyNote.isCurrent(copiedShortcutUrl, url)), true, () -> onCopyShortcutUrl(host, url));
      b.setContentDescription(host + " 트리거 URL 복사 · " + UrlBuilder.preOptionLabel(shortcutPreOption));
      LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-2, -2);
      bp.setMargins(dp(8), 0, 0, 0);
      row.addView(b, bp);
      urlRowBox.addView(row, new LinearLayout.LayoutParams(-1, -2));
      urlRowRefs.add(new String[] {host, url});
    }
    refreshShortcutCopyViews();
  }

  /** v0.1.4: [URL 복사] 처리 — 성공한 URL을 기억해 버튼·상태 줄·단축어 점검 카드를 강조한다. */
  private void onCopyShortcutUrl(String host, String url) {
    boolean ok = copyToClipboard(url);
    if (ok) {
      copiedShortcutUrl = url;
      copiedShortcutLine = CopyNote.copiedLine(
          host, NextStopService.portOf(this), triggerLabel, UrlBuilder.preOptionLabel(shortcutPreOption));
      toast("트리거 URL을 복사했습니다");
    } else {
      // v0.1.5: 실패하면 클립보드는 바뀌지 않는다 — 앞서 성공한 복사 상태를 지우지 않고 그대로 둔다
      // (예전에는 실패해도 상태를 지워, 실제 클립보드에는 남아 있는 URL 표시가 사라졌다).
      toast(CopyNote.failedToast());
    }
    refreshUrlRows();
  }

  /** v0.1.4: 지금 주소 목록 중 하나를 복사해 둔 상태면 그 복사 상태 줄, 아니면 null. */
  private String currentCopiedShortcutLine() {
    if (copiedShortcutUrl == null || copiedShortcutUrl.isEmpty()) return null;
    for (String[] ref : urlRowRefs) {
      if (CopyNote.isCurrent(copiedShortcutUrl, ref[1])) return copiedShortcutLine;
    }
    return null;
  }

  /** v0.1.4: 복사 상태 한 줄을 주소 목록 아래와 단축어 점검 카드 콜아웃에 반영한다. */
  private void refreshShortcutCopyViews() {
    String line = currentCopiedShortcutLine();
    boolean anyCurrent = line != null;
    if (shortcutCopyView != null) {
      String status = CopyNote.listStatus(copiedShortcutLine, anyCurrent);
      shortcutCopyView.setText(status);
      shortcutCopyView.setVisibility(status.isEmpty() ? View.GONE : View.VISIBLE);
      shortcutCopyView.setTextColor(ink(anyCurrent ? R.color.op_success : R.color.op_text_muted));
    }
    TextView body = Views.calloutBody(shortcutCheckCallout);
    if (body != null && shortcutCheckSummary != null) {
      body.setText(CopyNote.guideSummary(shortcutCheckSummary, line));
    }
  }

  private void buildShortcutGuideCard(LinearLayout page) {
    LinearLayout card = Views.card(page);
    // v0.1.1: 단축어 웹훅이 실제로 동작하는지 4가지를 한 줄로 점검한다(서버 · 토큰 · LAN 주소 · 알림 권한).
    // [테스트]가 "응답 없음"이라고 나올 때 어디를 먼저 봐야 하는지 이 카드 맨 위에서 바로 보인다.
    int lanCount = 0;
    for (String addr : localAddresses()) {
      if (!addr.startsWith("127.")) lanCount++;
    }
    final ShortcutCheck.Result check = ShortcutCheck.evaluate(
        NextStopService.serverWanted(this),
        NextStopService.isServerOn(),
        NextStopService.serverError(),
        NextStopService.portOf(this),
        AlightSettings.isTokenFormat(NextStopService.ensureToken(this)),
        lanCount,
        AlightRunner.notificationsAllowed(this),
        triggerLabel);
    Views.cardHeaderBadge(card, "SHORTCUTS GUIDE",
        tag(check.badge, check.allOk ? R.color.op_primary : R.color.op_warning,
            check.allOk ? R.color.op_primary_container : R.color.op_warning_container),
        "iPhone 단축어 설정 (5단계)",
        "iPhone '단축어' 앱의 '자동화'로 장소에 도착할 때 위 URL을 부르게 합니다.");
    if (check.allOk) {
      shortcutCheckSummary = check.summary;
      shortcutCheckCallout = Views.callout(card, Views.Tone.SUCCESS, check.title,
          CopyNote.guideSummary(shortcutCheckSummary, currentCopiedShortcutLine()));
    } else {
      StringBuilder checkText = new StringBuilder(check.summary);
      for (String fix : check.fixes) checkText.append('\n').append("• ").append(fix);
      shortcutCheckSummary = checkText.toString();
      shortcutCheckCallout = Views.callout(card, Views.Tone.WARNING, check.title,
          CopyNote.guideSummary(shortcutCheckSummary, currentCopiedShortcutLine()));
    }
    // v0.1.2: 로컬 서버 보안 경계(Host/Origin 403)를 단축어 안내 카드에 한 줄로 적는다.
    Views.caption(card, ShortcutCheck.boundaryNote());
    // v0.1.9: iPhone 단축어 앱의 실제 한국어 메뉴 이름으로 맞췄다 — 탭은 '자동화', 위치 트리거는 '도착',
    // URL 동작은 'URL의 내용 가져오기', 실행 확인은 '실행 전에 묻기 → 묻지 않음'.
    String[] steps = {
      "1. iPhone '단축어' 앱 → 하단 '자동화' → ＋ 버튼 → '새로운 자동화'",
      "2. '도착' 선택 → 위치에서 하차할 장소 고르기(파란 원으로 반경 조정) → 시간 '언제든지' → 다음",
      "3. '동작 추가' → 'URL의 내용 가져오기' 검색 → 위 [URL 복사]로 복사한 주소 붙여넣기",
      "4. '실행 전에 묻기' 끄기 → '묻지 않음' → 완료 (iOS 버전에 따라 고급 옵션 안에 있음)",
      "5. 이 화면에서 '단축어 트리거 서버'를 켜 둔 채 NextStop을 백그라운드로 두세요"
    };
    for (String step : steps) {
      TextView t = new TextView(this);
      t.setText(step);
      t.setTextSize(Views.BODY);
      t.setTextColor(ink(R.color.op_text));
      t.setLineSpacing(0, 1.18f);
      t.setPadding(0, dp(8), 0, 0);
      card.addView(t, new LinearLayout.LayoutParams(-1, -2));
    }
    // v0.0.9: 단계만으로는 URL이 어떻게 완성되는지 보이지 않아 실제 예시를 짧게 덧붙인다.
    Views.caption(card, "예: 하차 지점 '노포역' · 미리 알림 '1정거장 전'을 고르면 위 도우미가 "
        + "…/alight?token=<토큰>&label=%EB%85%B8%ED%8F%AC%EC%97%AD&pre=1 처럼 한글 라벨을 인코딩하고 "
        + "&pre=1(또는 &preMin=3)을 붙인 완성 URL을 보여 줍니다. 미리 알림이 '없음'이면 &pre 파라미터는 붙지 않습니다.");
    LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, -2);
    clp.setMargins(0, dp(8), 0, 0);
    LinearLayout callout = Views.callout(card, Views.Tone.INFO, "연결 조건",
        "iPhone과 이 기기가 같은 Wi-Fi 또는 iPhone 핫스팟에 연결되어 있어야 합니다. OPPO Pad Mini(OPD2515)는 GPS가 없어서 iPhone 위치 트리거가 더 확실합니다.");
    callout.setLayoutParams(clp);
    LinearLayout btns = Views.actions(card);
    Button test = Views.primaryButton(btns, "모든 주소 연결 테스트", () -> {
      probeHostsAsync(localAddresses(), NextStopService.portOf(this));
    });
    test.setContentDescription("로컬 트리거 서버 연결 테스트 (모든 주소)");
  }

  /**
   * v0.0.5: /ping 연결 테스트를 백그라운드 스레드에서 보낸다.
   *
   * <p>v0.0.4까지는 버튼 클릭 핸들러(메인 스레드)에서 {@link TriggerServer#probe}를 바로 불렀다.
   * Android(targetSdk 11+)는 메인 스레드의 소켓 연결을 NetworkOnMainThreadException으로 막고,
   * probe는 그 RuntimeException을 -1로 바꾸므로 <b>실기기에서는 연결 테스트가 항상 "응답 없음"으로
   * 나오는 결함</b>이 있었다. 이제 각 주소를 작업 스레드에서 차례로 확인하고 결과만 UI 스레드로 알린다.
   */
  private void probeHostsAsync(final List<String> hosts, final int port) {
    final List<String> targets = new ArrayList<>(hosts == null ? Collections.<String>emptyList() : hosts);
    new Thread(() -> {
      final List<String> okHosts = new ArrayList<>();
      for (String h : targets) {
        if (TriggerServer.probe(h, port, 800) == 200) okHosts.add(h);
      }
      final String msg;
      if (okHosts.isEmpty()) {
        msg = "서버 응답 없음 — [단축어 트리거 서버 켜기]를 먼저 켜세요" + (port > 0 ? " (포트 " + port + ")" : "");
      } else {
        msg = "서버 응답 정상 (200 OK · 포트 " + port + ") · " + joinHosts(okHosts);
      }
      main.post(() -> {
        if (alive()) toast(msg);
      });
    }, "NextStopPing").start();
  }

  private static String joinHosts(List<String> hosts) {
    StringBuilder sb = new StringBuilder();
    for (String h : hosts) {
      if (sb.length() > 0) sb.append(", ");
      sb.append(h);
    }
    return sb.toString();
  }

  // ---- ALERT

  private void buildAlertCard(LinearLayout page) {
    LinearLayout card = Views.card(page);
    // v0.1.7: 카드 머리에 지금 알림 방식 배지를 두어 토글을 만지기 전에도 소리·진동 상태를 바로 보게 한다.
    Views.cardHeaderBadge(card, "ALERT ACTIONS", alertModeBadge(), "하차 알림 동작", "하차 시점과 미리 알림에서 할 일을 정합니다.");
    Views.toggleRow(card, "영상·미디어 일시정지",
        "KEYCODE_MEDIA_PAUSE 정지 키를 먼저 보내고, 안 되면 오디오 포커스를 잠깐 가져와 재생을 멈춥니다.",
        boolSetting(AlightSettings.KEY_MEDIA_PAUSE, AlightSettings.DEFAULT_MEDIA_PAUSE),
        (buttonView, isChecked) -> {
          setBoolSetting(AlightSettings.KEY_MEDIA_PAUSE, isChecked);
          // v0.1.11: 다른 토글처럼 render()로 카드·묶음 요약을 즉시 갱신한다.
          render();
        });
    Views.toggleRow(card, "진동 + 알림 팝업",
        "하차 시 진동과 상단 알림을 띄우고, 앱이 열려 있으면 화면 팝업으로도 알립니다.",
        boolSetting(AlightSettings.KEY_VIBRATE_POPUP, AlightSettings.DEFAULT_VIBRATE_POPUP),
        (buttonView, isChecked) -> {
          setBoolSetting(AlightSettings.KEY_VIBRATE_POPUP, isChecked);
          // v0.1.6: 바로 아래 AlertMode 한 줄·테스트 미리보기가 새 설정으로 바뀌도록 다시 그린다.
          render();
        });
    Views.toggleRow(card, "알림 소리",
        "끄면 소리 없이 진동·알림 팝업만 울립니다(무음 알림 채널을 사용).",
        boolSetting(AlightSettings.KEY_ALERT_SOUND, AlightSettings.DEFAULT_ALERT_SOUND),
        (buttonView, isChecked) -> {
          setBoolSetting(AlightSettings.KEY_ALERT_SOUND, isChecked);
          render();
        });
    // v0.1.18: 음성 안내 — 카카오지하철의 "이어폰 착용 시 음성 안내"에서 착안한 자체 발굴 기능.
    // 기기의 TTS 엔진을 쓰므로 새 권한이 없고, 꺼져 있으면 아무 일도 일어나지 않는다.
    Views.toggleRow(card, "음성 안내 (이어폰·헤드폰 권장)",
        "켜면 미리 알림·환승역·하차 알림을 짧은 한국어 음성으로도 읽어 줍니다. 기기의 TTS(음성 합성) 엔진을 사용하며, 엔진이나 한국어 음성이 없는 기기에서는 조용히 생략합니다.",
        boolSetting(AlightSettings.KEY_VOICE_GUIDE, AlightSettings.DEFAULT_VOICE_GUIDE),
        (buttonView, isChecked) -> {
          setBoolSetting(AlightSettings.KEY_VOICE_GUIDE, isChecked);
          render();
        });
    // v0.1.20: [미리 듣기] — 켜기 전에도 실제로 읽히는 문장을 원탭으로 확인한다(카카오지하철·네이버지도 벤치마크).
    // v0.1.21: 짧게 읽기 설정에 맞는 문구를 보여 주고 그 문구를 그대로 읽는다.
    final boolean voiceBrief = boolSetting(AlightSettings.KEY_VOICE_BRIEF, AlightSettings.DEFAULT_VOICE_BRIEF);
    Views.caption(card, "미리 듣기 문구: " + VoiceGuide.previewText(voiceBrief));
    LinearLayout voiceBtns = Views.actions(card);
    Button previewVoice = smallButton("미리 듣기", true, () -> {
      VoiceAnnouncer.preview(this, VoiceGuide.previewText(voiceBrief));
      toast("미리 듣기 — 기기 TTS로 재생합니다(음성 엔진이 없으면 들리지 않습니다)");
    });
    previewVoice.setContentDescription("음성 안내 미리 듣기 — " + VoiceGuide.previewText(voiceBrief));
    voiceBtns.addView(previewVoice);
    // v0.1.20: 이어폰·블루투스 연결 시에만 말하기 — 오디오 출력 확인(새 권한 없음).
    Views.toggleRow(card, "이어폰·블루투스 연결 시에만 말하기",
        "켜면 이어폰·헤드폰·블루투스 출력이 연결되어 있고 실제로 그 기기로 소리가 나갈 때만 음성 안내를 읽습니다. 연결이 없거나 판단할 수 없으면 말하지 않습니다(진동·알림은 그대로). [미리 듣기]는 설정과 상관없이 항상 재생됩니다. Android 12 이하에서는 연결된 출력 장치 기준으로 판단합니다.",
        boolSetting(AlightSettings.KEY_VOICE_EARPHONE_ONLY, AlightSettings.DEFAULT_VOICE_EARPHONE_ONLY),
        (buttonView, isChecked) -> {
          setBoolSetting(AlightSettings.KEY_VOICE_EARPHONE_ONLY, isChecked);
          render();
        });
    Views.caption(card, VoiceRoute.outputStatus(new AndroidMediaOutput(this).personalAudioConnected()));

    // v0.1.21: 음성 안내 세부 선택 — 속도(0.8×·1.0×·1.3×) · 짧게 읽기 · 알림 종류별 읽기.
    Views.divider(card);
    TextView vh = Views.heading(card, "음성 안내 세부");
    vh.setPadding(0, 0, 0, dp(8));
    final String speed =
        VoiceGuide.normalizeSpeed(
            stringSetting(AlightSettings.KEY_VOICE_SPEED, AlightSettings.DEFAULT_VOICE_SPEED));
    Views.caption(card, "현재 속도: " + VoiceGuide.speedLabel(speed) + " · 짧게 읽기: "
        + (voiceBrief ? "켜짐" : "꺼짐"));
    LinearLayout speedRow = new LinearLayout(this);
    speedRow.setOrientation(LinearLayout.HORIZONTAL);
    speedRow.setPadding(dp(8), dp(8), dp(8), 0);
    for (String opt : VoiceGuide.SPEED_OPTIONS) {
      Views.langChoiceCell(speedRow, VoiceGuide.speedLabel(opt), opt.equals(speed), () -> {
        settings().edit().putString(AlightSettings.KEY_VOICE_SPEED, opt).apply();
        toast("음성 안내 속도: " + VoiceGuide.speedLabel(opt));
        render();
      });
    }
    card.addView(speedRow, new LinearLayout.LayoutParams(-1, -2));
    Views.toggleRow(card, "짧게 읽기",
        "켜면 구간 이름을 빼고 목적지 역과 시점만 짧게 읽습니다. 예: 안내 문구가 '곧 하차합니다. 노포. 시간 기준 약 1정거장 전.'으로 짧아집니다.",
        voiceBrief,
        (buttonView, isChecked) -> {
          setBoolSetting(AlightSettings.KEY_VOICE_BRIEF, isChecked);
          render();
        });
    Views.toggleRow(card, "미리 알림에서 읽기", "미리 알림이 울릴 때 음성으로 읽습니다.",
        boolSetting(AlightSettings.KEY_VOICE_PRE, AlightSettings.DEFAULT_VOICE_PRE),
        (buttonView, isChecked) -> {
          setBoolSetting(AlightSettings.KEY_VOICE_PRE, isChecked);
          render();
        });
    Views.toggleRow(card, "환승역 알림에서 읽기", "환승역 알림이 울릴 때 음성으로 읽습니다.",
        boolSetting(AlightSettings.KEY_VOICE_TRANSFER, AlightSettings.DEFAULT_VOICE_TRANSFER),
        (buttonView, isChecked) -> {
          setBoolSetting(AlightSettings.KEY_VOICE_TRANSFER, isChecked);
          render();
        });
    Views.toggleRow(card, "하차 알림에서 읽기", "하차 알림이 울릴 때 음성으로 읽습니다.",
        boolSetting(AlightSettings.KEY_VOICE_ALIGHT, AlightSettings.DEFAULT_VOICE_ALIGHT),
        (buttonView, isChecked) -> {
          setBoolSetting(AlightSettings.KEY_VOICE_ALIGHT, isChecked);
          render();
        });
    // v0.1.2: 위 세 설정(진동+알림 팝업 · 알림 소리 · 알림 권한)이 합쳐진 현재 알림 방식을 한 줄로 보여 준다.
    Views.caption(card, alertModeLine());

    // v0.0.4: 도착 진동 패턴 선택(기본 · 강하게 · 길게 · 짧게). 2×2 격자로 360dp에서도 잘리지 않는다.
    Views.divider(card);
    TextView vl = Views.heading(card, "도착 진동 패턴");
    vl.setPadding(0, 0, 0, dp(8));
    final String vibId =
        VibrationChoice.normalize(
            stringSetting(AlightSettings.KEY_VIBRATE_PATTERN, AlightSettings.DEFAULT_VIBRATE_PATTERN));
    Views.caption(card, "현재 설정: " + VibrationChoice.label(vibId) + " · " + VibrationChoice.detail(vibId));
    List<VibrationChoice.Option> vopts = VibrationChoice.options();
    for (int i = 0; i < vopts.size(); i += 2) {
      LinearLayout vrow = new LinearLayout(this);
      vrow.setOrientation(LinearLayout.HORIZONTAL);
      vrow.setPadding(dp(8), dp(8), dp(8), 0);
      for (int j = i; j < Math.min(i + 2, vopts.size()); j++) {
        final VibrationChoice.Option opt = vopts.get(j);
        Views.langChoiceCell(vrow, opt.label, opt.id.equals(vibId), () -> setVibratePattern(opt.id));
      }
      card.addView(vrow, new LinearLayout.LayoutParams(-1, -2));
    }
    Views.caption(card, "하차 시점 진동만 바뀝니다. 미리 알림 진동(짧게 한 번)은 그대로입니다.");

    // v0.1.21: 미확인 시 한 번 더 진동 (이슈 #1 3차 검수 제안) — 기본 꺼짐 · 10/20/30초 · 1회만.
    Views.divider(card);
    TextView fh = Views.heading(card, "미확인 시 한 번 더 진동");
    fh.setPadding(0, 0, 0, dp(8));
    final boolean followOn = boolSetting(AlightSettings.KEY_FOLLOW_UP, AlightSettings.DEFAULT_FOLLOW_UP);
    final boolean vibOnNow = boolSetting(AlightSettings.KEY_VIBRATE_POPUP, AlightSettings.DEFAULT_VIBRATE_POPUP);
    final int followDelay =
        AlertFollowUp.parseDelay(
            stringSetting(AlightSettings.KEY_FOLLOW_UP_DELAY, String.valueOf(AlightSettings.DEFAULT_FOLLOW_UP_DELAY)));
    Views.caption(card, AlertFollowUp.statusLine(
        followOn, vibOnNow, AlightRunner.notificationsAllowed(this), followDelay));
    Views.toggleRow(card, "미확인 시 한 번 더 진동",
        "하차 알림을 확인하지 않으면 지정한 시간 뒤 한 번만 더 짧게 진동합니다. 영상 정지·소리·음성은 반복하지 않으며 확인·취소·다음 출발·도착 완료 때 예약이 사라집니다.",
        followOn,
        (buttonView, isChecked) -> {
          setBoolSetting(AlightSettings.KEY_FOLLOW_UP, isChecked);
          render();
        });
    LinearLayout delayRow = new LinearLayout(this);
    delayRow.setOrientation(LinearLayout.HORIZONTAL);
    delayRow.setPadding(dp(8), dp(8), dp(8), 0);
    for (int i = 0; i < AlertFollowUp.DELAY_OPTIONS.length; i++) {
      final int sec = AlertFollowUp.DELAY_OPTIONS[i];
      Views.langChoiceCell(delayRow, AlertFollowUp.delayLabel(sec), sec == followDelay, () -> {
        settings().edit().putInt(AlightSettings.KEY_FOLLOW_UP_DELAY, sec).apply();
        toast("미확인 시 한 번 더 진동: " + sec + "초 뒤");
        render();
      });
    }
    card.addView(delayRow, new LinearLayout.LayoutParams(-1, -2));

    Views.divider(card);
    TextView hl = Views.heading(card, "미리 알림");
    hl.setPadding(0, 0, 0, dp(8));
    Views.caption(card, "현재 설정: " + AlightSettings.preLabel(preMode(), preValue()));
    final int mode = preMode();
    final int value = preValue();
    // v0.1.21: 모든 숫자 입력·선택 칸 통일 — [−] [숫자 직접 입력] [+] [선택(휠 피커)] + 범위 밖 즉시 오류.
    // ① 정거장 전 수(1~2). 예전의 1·2정거장 전 칩을 1단위 스텝·직접 입력·휠 피커가 있는 칸으로 바꿨다.
    final Views.NumberBox stopsBox =
        Views.numberBox(this, "미리 알림 정거장 수", "정거장 전", 1, 2,
            mode == RideCountdown.MODE_STOPS ? value : 1, preStopsDraft);
    // v0.1.22: 입력 중 글자를 초안으로 보관해 onPause·다시 그리기·재생성 뒤에도 그대로 보인다.
    stopsBox.setOnDraftChanged(() -> preStopsDraft = stopsBox.draft());
    stopsBox.edit().setContentDescription("미리 알림 정거장 수 (1~2정거장 전)");
    LinearLayout stopsRow = new LinearLayout(this);
    stopsRow.setOrientation(LinearLayout.HORIZONTAL);
    stopsRow.setGravity(Gravity.CENTER_VERTICAL);
    stopsRow.setPadding(dp(8), dp(8), dp(8), 0);
    card.addView(stopsRow, new LinearLayout.LayoutParams(-1, -2));
    stopsRow.addView(stopsBox.view(), new LinearLayout.LayoutParams(0, -2, 1f));
    Button saveStops = smallButton("정거장 저장", true, () -> {
      NumericInput.Result res = stopsBox.validate();
      if (!res.ok()) {
        toast(res.message);
        return;
      }
      preStopsDraft = null;
      setPreAlert(RideCountdown.MODE_STOPS, res.value);
    });
    LinearLayout.LayoutParams stp = new LinearLayout.LayoutParams(-2, -2);
    stp.setMargins(dp(8), 0, 0, 0);
    stopsRow.addView(saveStops, stp);

    // ② N분 전(1~30분).
    final Views.NumberBox minutesBox =
        Views.numberBox(this, "N분 전 미리 알림", "분", 1, 30,
            mode == RideCountdown.MODE_MINUTES ? value : 3, preMinutesDraft);
    minutesBox.setOnDraftChanged(() -> preMinutesDraft = minutesBox.draft());
    preMinutesEdit = minutesBox.edit();
    preMinutesEdit.setContentDescription("N분 전 미리 알림 (1~30분)");
    LinearLayout minEditRow = new LinearLayout(this);
    minEditRow.setOrientation(LinearLayout.HORIZONTAL);
    minEditRow.setGravity(Gravity.CENTER_VERTICAL);
    minEditRow.setPadding(dp(8), dp(8), dp(8), 0);
    card.addView(minEditRow, new LinearLayout.LayoutParams(-1, -2));
    minEditRow.addView(minutesBox.view(), new LinearLayout.LayoutParams(0, -2, 1f));
    Button saveMin = smallButton("분 저장", true, () -> {
      // v0.1.5: 0~9 ASCII 숫자만 받는다(전각·아랍어 숫자는 거절하고 저장하지 않는다).
      // v0.1.8: 17~18자리 같은 잘못된 입력은 조용히 넘기지 않고 안내한다.
      // v0.1.9: 0·31 이상·빈 칸도 조용히 1분/30분/이전 값으로 바꾸지 않고 같은 범위 안내로 거절한다.
      // v0.1.21: 인라인 오류 + 토스트로 "잘못된 값입니다 (허용 범위: 1~30분)"를 보여 주고 저장하지 않는다.
      NumericInput.Result res = minutesBox.validate();
      Integer parsed = AlightSettings.parsePreMinutes(preMinutesEdit.getText().toString());
      if (parsed == null || !res.ok()) {
        toast(res.message.isEmpty() ? "잘못된 값입니다 (허용 범위: 1~30분)" : res.message);
        return;
      }
      preMinutesDraft = null;
      setPreAlert(RideCountdown.MODE_MINUTES, parsed.intValue());
    });
    LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-2, -2);
    bp.setMargins(dp(8), 0, 0, 0);
    minEditRow.addView(saveMin, bp);
    Views.caption(card, "정거장 전 미리 알림은 실시간 위치가 아니라 남은 시간 비례로 계산한 '시간 기준 약 N정거장 전'에 울립니다. 구간 정거장 수를 모르는 노선(버스 등)은 분 단위 미리 알림으로 바뀝니다.");
  }

  private void setPreAlert(int mode, int value) {
    int m = AlightSettings.normalizePreMode(mode);
    int v = AlightSettings.normalizePreValue(m, value);
    settings().edit().putInt(AlightSettings.KEY_PRE_MODE, m).putInt(AlightSettings.KEY_PRE_VALUE, v).apply();
    toast("미리 알림: " + AlightSettings.preLabel(m, v));
    render();
  }

  /** v0.0.4: 도착 진동 패턴을 저장한다(기본·강하게·길게·짧게). */
  private void setVibratePattern(String id) {
    String v = VibrationChoice.normalize(id);
    settings().edit().putString(AlightSettings.KEY_VIBRATE_PATTERN, v).apply();
    toast("도착 진동 패턴: " + VibrationChoice.label(v));
    render();
  }

  private void buildTestCard(LinearLayout page) {
    LinearLayout card = Views.card(page);
    // v0.1.7: 테스트 카드 머리에도 지금 알림 방식 배지를 두어 미리보기 한 줄과 함께 한눈에 보게 한다.
    Views.cardHeaderBadge(card, "TEST", alertModeBadge(), "하차 알림 테스트", "설치 직후 이 버튼으로 영상 일시정지·진동·알림 팝업을 바로 확인하세요. 재생 중인 영상이 있으면 함께 멈춥니다.");
    // v0.1.6: 지금 설정(진동+알림 팝업 · 알림 소리 · 알림 권한)에서 테스트가 실제로 무엇을 울리는지 먼저 알려 준다.
    Views.caption(card, AlertMode.previewLine(
        boolSetting(AlightSettings.KEY_VIBRATE_POPUP, AlightSettings.DEFAULT_VIBRATE_POPUP),
        boolSetting(AlightSettings.KEY_ALERT_SOUND, AlightSettings.DEFAULT_ALERT_SOUND),
        AlightRunner.notificationsAllowed(this)));
    Views.primaryButton(card, "하차 알림 + 영상 정지 테스트", () -> {
      testInFlight = true;
      final boolean vibPreview = boolSetting(AlightSettings.KEY_VIBRATE_POPUP, AlightSettings.DEFAULT_VIBRATE_POPUP);
      final boolean soundPreview = boolSetting(AlightSettings.KEY_ALERT_SOUND, AlightSettings.DEFAULT_ALERT_SOUND);
      final boolean notifAllowed = AlightRunner.notificationsAllowed(this);
      MediaPause.Result result = AlightRunner.fire(this, "테스트 하차 알림", "테스트 버튼");
      lastAlightTitle = "테스트 하차 알림";
      lastAlightMessage = MediaPause.describe(result);
      lastAlightPauseText = MediaPause.describe(result);
      lastAlightAt = System.currentTimeMillis();
      render();
      showInfoDialog("하차 알림 테스트", "영상 일시정지 결과\n" + MediaPause.describe(result)
          + "\n\n" + AlertMode.testOutcome(vibPreview, soundPreview, notifAllowed));
    });
    if (lastAlightPauseText != null && !lastAlightPauseText.isEmpty()) {
      Views.caption(card, "최근 결과: " + lastAlightPauseText);
    }
  }

  // ---- BATTERY · 백그라운드 제한 점검 (v0.1.14)

  /**
   * v0.1.14: 배터리 최적화/백그라운드 제한 점검 카드.
   * 새 권한 없이 PowerManager.isIgnoringBatteryOptimizations(내 패키지) · isPowerSaveMode ·
   * ActivityManager.isBackgroundRestricted(API 28+)만 읽고, [배터리 최적화 설정 열기]는 권한이
   * 필요 없는 설정 목록(ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)만 연다. 실패하면 앱 정보
   * 화면으로 대신하고, 그것도 안 되면 토스트로 경로를 안내한다.
   */
  private void buildBatteryCard(LinearLayout page) {
    LinearLayout card = Views.card(page);
    Boolean ignoring = null;
    boolean powerSave = false;
    boolean backgroundRestricted = false;
    try {
      android.os.PowerManager pm = (android.os.PowerManager) getSystemService(Context.POWER_SERVICE);
      if (pm != null) {
        try {
          ignoring = pm.isIgnoringBatteryOptimizations(getPackageName()) ? Boolean.TRUE : Boolean.FALSE;
        } catch (RuntimeException ignored) {
        }
        try {
          powerSave = pm.isPowerSaveMode();
        } catch (RuntimeException ignored) {
        }
      }
    } catch (RuntimeException ignored) {
    }
    if (Build.VERSION.SDK_INT >= 28) {
      try {
        android.app.ActivityManager am = (android.app.ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
        if (am != null) backgroundRestricted = am.isBackgroundRestricted();
      } catch (RuntimeException ignored) {
      }
    }
    final boolean attention = BatteryGuide.needsAttention(ignoring, powerSave, backgroundRestricted);
    Views.cardHeaderBadge(card, "BATTERY",
        tag(BatteryGuide.badge(ignoring, powerSave, backgroundRestricted),
            attention ? R.color.op_warning : R.color.op_primary,
            attention ? R.color.op_warning_container : R.color.op_primary_container),
        "배터리 최적화 · 백그라운드 제한",
        "기존 권한만으로 지금 상태를 확인합니다(새 권한 없음). 하차 알림 타이머가 백그라운드에서 밀리지 않게 점검하세요.");
    Views.callout(card, attention ? Views.Tone.WARNING : Views.Tone.SUCCESS,
        BatteryGuide.calloutTitle(ignoring, powerSave, backgroundRestricted),
        BatteryGuide.advice(ignoring, powerSave, backgroundRestricted));
    card.addView(Views.statusRow(card, "배터리 최적화 예외", ignoring, BatteryGuide.statusLabel(ignoring)),
        new LinearLayout.LayoutParams(-1, -2));
    card.addView(Views.statusRow(card, "절전 모드", !powerSave, powerSave ? "켜짐" : "꺼짐"),
        new LinearLayout.LayoutParams(-1, -2));
    card.addView(Views.statusRow(card, "백그라운드 제한", !backgroundRestricted, backgroundRestricted ? "제한됨" : "제한 없음"),
        new LinearLayout.LayoutParams(-1, -2));
    LinearLayout btns = Views.actions(card);
    Views.primaryButton(btns, "배터리 최적화 설정 열기", this::openBatteryOptimizationSettings);
    Views.button(btns, "새로 확인", this::render);
    Views.caption(card, BatteryGuide.pathHint());
    Views.caption(card, "이 카드는 휴대폰 설정 앱에서 돌아올 때마다 새로 계산합니다.");
  }

  /**
   * v0.1.14: 배터리 최적화 설정 목록 열기 — 별도 권한이 필요한 직접 요청 대화상자 대신 권한 없는
   * 목록 화면(ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)을 연다.
   * 그 화면을 처리하지 못하는 ROM에서는 앱 정보(ACTION_APPLICATION_DETAILS_SETTINGS)로 대신하고,
   * 둘 다 실패하면 토스트로 경로를 안내한다.
   */
  private void openBatteryOptimizationSettings() {
    try {
      startActivity(new Intent(BatteryGuide.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
      return;
    } catch (RuntimeException e) {
      // 다음 대체 화면으로(ActivityNotFoundException 포함)
    }
    try {
      Intent details = new Intent(BatteryGuide.ACTION_APPLICATION_DETAILS_SETTINGS,
          Uri.parse("package:" + getPackageName()));
      startActivity(details);
      toast("배터리 최적화 화면을 열지 못해 앱 정보 화면을 열었습니다 — 배터리에서 '제한 없음'을 고르세요");
      return;
    } catch (RuntimeException e) {
      // 다음 토스트(ActivityNotFoundException 포함)
    }
    toast("설정 화면을 열 수 없습니다 — 설정 › 앱 › NextStop › 배터리에서 '제한 없음'을 골라 주세요");
  }

  // ---- GPS

  private void buildGpsCard(LinearLayout page) {
    LinearLayout card = Views.card(page);
    final GpsSupport.Status status = NextStopService.computeGpsStatus(this);
    final boolean wanted = boolSetting(AlightSettings.KEY_GPS, AlightSettings.DEFAULT_GPS);
    final boolean can = GpsSupport.canToggle(status);
    Views.cardHeaderBadge(card, "GPS", tag(GpsSupport.label(status), can ? R.color.op_primary : R.color.op_warning,
        can ? R.color.op_primary_container : R.color.op_warning_container), "GPS 직접 감지 (실험적)",
        can ? "GPS 상태와 현재 위치를 보여 줍니다." : "이 기기엔 GPS가 없거나 꺼져 있음 — 토글이 잠깁니다.");
    android.widget.Switch sw = Views.toggleRow(card, "GPS 직접 감지", GpsSupport.label(status), wanted && can,
        (buttonView, isChecked) -> onGpsToggle(isChecked, status));
    if (!can) {
      sw.setEnabled(false);
      sw.setAlpha(0.5f);
    }
    card.addView(Views.statusRow(card, "GPS 상태", status == GpsSupport.Status.OK, GpsSupport.label(status)),
        new LinearLayout.LayoutParams(-1, -2));
    if (status == GpsSupport.Status.OK) {
      String fix = NextStopService.gpsFixText();
      if (!fix.isEmpty()) Views.caption(card, "현재 위치: " + fix);
      else Views.caption(card, "현재 위치: 아직 수신 전 (GPS를 켜면 몇 초 안에 들어옵니다)");
    }
    if (status == GpsSupport.Status.NO_PROVIDER) {
      Views.callout(card, Views.Tone.WARNING, "이 기기엔 GPS가 없거나 꺼져 있음",
          "OPPO Pad Mini(OPD2515)처럼 GPS 하드웨어가 없는 기기에서는 자동으로 꺼집니다. iPhone 단축어 위치 트리거를 사용하세요.");
    } else if (GpsSupport.needsLocationSettings(status) && wanted) {
      LinearLayout btns = Views.actions(card);
      Views.primaryButton(btns, "위치 설정 열기", () -> {
        try {
          startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS));
        } catch (RuntimeException e) {
          toast("위치 설정을 열 수 없습니다");
        }
      });
    }
    Views.caption(card, "v0.0.1: GPS 수신 상태·현재 위치 표시까지 제공합니다. 목적지 좌표 기반 자동 하차 알림은 차기 버전에서 지원할 예정입니다.");
  }

  private void onGpsToggle(boolean enable, GpsSupport.Status status) {
    if (!enable) {
      setBoolSetting(AlightSettings.KEY_GPS, false);
      NextStopService.syncGps(this);
      render();
      return;
    }
    if (!GpsSupport.canToggle(status)) {
      toast("이 기기엔 GPS가 없거나 꺼져 있음");
      render();
      return;
    }
    if (GpsSupport.needsPermissionRequest(status)) {
      try {
        requestPermissions(new String[] {Manifest.permission.ACCESS_FINE_LOCATION}, REQ_GPS);
      } catch (RuntimeException e) {
        toast("위치 권한을 요청할 수 없습니다");
      }
      return;
    }
    setBoolSetting(AlightSettings.KEY_GPS, true);
    NextStopService.syncGps(this);
    requestNotifPermissionIfNeeded();
    render();
  }

  // ---- THEME

  private void buildThemeCard(LinearLayout page) {
    LinearLayout card = Views.card(page);
    Views.cardHeader(card, "THEME", "화면 테마", "라이트는 #F5F6F8, 다크는 #0E1014 단색 배경입니다. 자동은 기기 설정을 따릅니다.");
    // v0.1.11: 업데이트 중에는 테마 전환이 잠긴다 — 눈에 보이게 이유를 적는다(예전에는 토글을 눌러도 조용히 무시됐다).
    if (updateBusy || updateChecking) {
      Views.callout(card, Views.Tone.WARNING, "업데이트 진행 중", "업데이트 확인·내려받기가 끝난 뒤 테마를 바꿀 수 있습니다.");
    }
    final String mode = ThemePreference.mode(this);
    LinearLayout row = new LinearLayout(this);
    row.setOrientation(LinearLayout.HORIZONTAL);
    LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
    rp.setMargins(0, dp(8), 0, 0);
    card.addView(row, rp);
    Views.langChoiceCell(row, "다크", ThemeMode.DARK.equals(mode), () -> onThemeModeChoice(ThemeMode.DARK));
    Views.langChoiceCell(row, "라이트", ThemeMode.LIGHT.equals(mode), () -> onThemeModeChoice(ThemeMode.LIGHT));
    LinearLayout autoRow = new LinearLayout(this);
    autoRow.setOrientation(LinearLayout.VERTICAL);
    autoRow.setPadding(dp(8), 0, dp(8), 0);
    card.addView(autoRow, new LinearLayout.LayoutParams(-1, -2));
    Views.langChoiceCell(autoRow, "자동 (시스템)", ThemeMode.SYSTEM.equals(mode), () -> onThemeModeChoice(ThemeMode.SYSTEM));
    Views.caption(card, "상단 막대의 해/달 버튼으로도 다크·라이트를 바로 바꿀 수 있습니다.");
  }

  private void onThemeModeChoice(String mode) {
    if (updateBusy || updateChecking) return;
    final String chosen = ThemeMode.normalize(mode);
    if (ThemePreference.mode(this).equals(chosen)) return;
    ThemePreference.setMode(this, chosen);
    recreate();
  }

  // ---- GLASS

  private void buildGlassCard(LinearLayout page) {
    LinearLayout card = Views.card(page);
    Views.cardHeader(card, "LIQUID GLASS", "하단 독 · 카드 투명도", "각 슬라이더는 0%(불투명) ~ 100%(완전 투명)이며 즉시 저장됩니다.");
    addGlassSlider(card, "하단 독 투명도", LiquidGlassDrawable.currentDockPercent(this), true, true);
    Views.divider(card);
    addGlassSlider(card, "카드 투명도", LiquidGlassDrawable.currentCardPercent(this), false, false);
    Views.caption(card, "팝업·다이얼로그는 두 슬라이더와 무관하게 항상 불투명(0%)입니다.");
  }

  private void addGlassSlider(LinearLayout card, String labelText, int saved, final boolean dock, boolean first) {
    LinearLayout head = new LinearLayout(this);
    head.setOrientation(LinearLayout.HORIZONTAL);
    head.setGravity(Gravity.CENTER_VERTICAL);
    TextView name = new TextView(this);
    name.setText(labelText);
    name.setTextSize(Views.BODY);
    name.setTypeface(Views.medium());
    name.setTextColor(ink(R.color.op_text));
    LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(0, -2, 1f);
    np.setMargins(0, 0, dp(8), 0);
    head.addView(name, np);
    final TextView value = new TextView(this);
    value.setText(GlassOpacity.label(saved));
    value.setTextSize(Views.BODY + 1);
    value.setTypeface(Views.medium());
    value.setTextColor(ink(R.color.op_primary));
    value.setBackground(Views.rounded(this, ink(R.color.op_primary_container), 999));
    value.setPadding(dp(8), dp(8), dp(8), dp(8));
    value.setSingleLine(true);
    value.setGravity(Gravity.CENTER);
    head.addView(value, new LinearLayout.LayoutParams(-2, -2));
    LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1, -2);
    hp.setMargins(0, dp(first ? 10 : 0), 0, dp(8));
    card.addView(head, hp);

    final SeekBar bar = new SeekBar(this);
    Views.styleGlassSlider(this, bar, saved, GlassOpacity.MAX);
    card.addView(bar, new LinearLayout.LayoutParams(-1, -2));

    LinearLayout ends = new LinearLayout(this);
    ends.setOrientation(LinearLayout.HORIZONTAL);
    TextView opaque = new TextView(this);
    opaque.setText("0% 불투명");
    opaque.setTextSize(Views.CAPTION);
    opaque.setTextColor(ink(R.color.op_text_muted));
    ends.addView(opaque, new LinearLayout.LayoutParams(0, -2, 1f));
    TextView clear = new TextView(this);
    clear.setText("100% 완전 투명");
    clear.setTextSize(Views.CAPTION);
    clear.setTextColor(ink(R.color.op_text_muted));
    clear.setGravity(Gravity.END);
    ends.addView(clear, new LinearLayout.LayoutParams(0, -2, 1f));
    LinearLayout.LayoutParams ep = new LinearLayout.LayoutParams(-1, -2);
    ep.setMargins(0, 0, 0, dp(8));
    card.addView(ends, ep);

    bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
      private void apply(int progress) {
        int pct = GlassOpacity.clamp(progress);
        value.setText(GlassOpacity.label(pct));
        if (dock) {
          LiquidGlassDrawable.saveDockPercent(MainActivity.this, pct);
          LiquidGlassDrawable.previewDockTransparency(pct);
        } else {
          LiquidGlassDrawable.saveCardPercent(MainActivity.this, pct);
          LiquidGlassDrawable.previewCardTransparency(pct);
        }
      }

      @Override
      public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
        apply(progress);
      }

      @Override
      public void onStartTrackingTouch(SeekBar seekBar) {}

      @Override
      public void onStopTrackingTouch(SeekBar seekBar) {
        apply(seekBar.getProgress());
      }
    });
  }

  // ---- DOCK (v0.1.11)

  /**
   * v0.1.11: 하단 독 자동 숨김 ON/OFF + 애니메이션 속도(0.5×~2.0×). 공유 'ui' 저장소에 즉시 저장되고
   * 하단 독(GlassDock)·탭 선택 표시(LiquidGlassDrawable)가 다음 render부터 새 값을 읽는다.
   */
  private void buildDockCard(LinearLayout page) {
    LinearLayout card = Views.card(page);
    Views.cardHeader(card, "DOCK · 하단 독", "하단 독 자동 숨김 · 애니메이션 속도",
        "스크롤할 때 하단 독을 숨길지 고르고, 하단 독 숨김·표시와 탭 선택 표시 이동 애니메이션의 속도를 조절합니다.");
    final Map<String, ?> all = uiPrefs();
    final boolean autoHide = DockMotion.autoHideFrom(all);
    final int speed = DockMotion.speedFrom(all);
    Views.toggleRow(card, "스크롤할 때 하단 독 자동 숨김",
        "켜면 아래로 스크롤할 때 하단 독이 아래로 숨고, 위로 스크롤하면 다시 나타납니다. 끄면 항상 표시합니다. TalkBack(터치 탐색)이 켜져 있으면 자동 숨김은 동작하지 않습니다.",
        autoHide, (buttonView, isChecked) -> {
          saveDockAutoHide(isChecked);
          toast(isChecked ? "하단 독 자동 숨김 켬" : "하단 독 항상 표시");
          render();
        });
    Views.divider(card);
    LinearLayout head = new LinearLayout(this);
    head.setOrientation(LinearLayout.HORIZONTAL);
    head.setGravity(Gravity.CENTER_VERTICAL);
    TextView name = new TextView(this);
    name.setText("애니메이션 속도");
    name.setTextSize(Views.BODY);
    name.setTypeface(Views.medium());
    name.setTextColor(ink(R.color.op_text));
    LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(0, -2, 1f);
    np.setMargins(0, 0, dp(8), 0);
    head.addView(name, np);
    final TextView value = new TextView(this);
    value.setText(DockMotion.speedLabel(speed) + "×");
    value.setTextSize(Views.BODY + 1);
    value.setTypeface(Views.medium());
    value.setTextColor(ink(R.color.op_primary));
    value.setBackground(Views.rounded(this, ink(R.color.op_primary_container), 999));
    value.setPadding(dp(8), dp(8), dp(8), dp(8));
    value.setSingleLine(true);
    value.setGravity(Gravity.CENTER);
    head.addView(value, new LinearLayout.LayoutParams(-2, -2));
    card.addView(head, new LinearLayout.LayoutParams(-1, -2));

    final SeekBar bar = new SeekBar(this);
    Views.styleGlassSlider(this, bar, DockMotion.speedToSlider(speed), DockMotion.SLIDER_MAX);
    card.addView(bar, new LinearLayout.LayoutParams(-1, -2));
    LinearLayout ends = new LinearLayout(this);
    ends.setOrientation(LinearLayout.HORIZONTAL);
    TextView slow = new TextView(this);
    slow.setText("0.5× 느리게");
    slow.setTextSize(Views.CAPTION);
    slow.setTextColor(ink(R.color.op_text_muted));
    ends.addView(slow, new LinearLayout.LayoutParams(0, -2, 1f));
    TextView fast = new TextView(this);
    fast.setText("2.0× 빠르게");
    fast.setTextSize(Views.CAPTION);
    fast.setTextColor(ink(R.color.op_text_muted));
    fast.setGravity(Gravity.END);
    ends.addView(fast, new LinearLayout.LayoutParams(0, -2, 1f));
    card.addView(ends, new LinearLayout.LayoutParams(-1, -2));

    bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
      private void apply(int progress) {
        int next = DockMotion.sliderToSpeed(progress);
        value.setText(DockMotion.speedLabel(next) + "×");
        saveDockSpeed(next);
      }

      @Override
      public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
        apply(progress);
      }

      @Override
      public void onStartTrackingTouch(SeekBar seekBar) {}

      @Override
      public void onStopTrackingTouch(SeekBar seekBar) {
        apply(seekBar.getProgress());
      }
    });
    Views.caption(card, "지금 설정: " + SettingsGroups.dockSubtitle(autoHide, speed)
        + " · 속도는 하단 독 숨김·표시(기준 170/215ms)와 탭 선택 표시 이동(기준 200ms)에 적용됩니다. 묶음을 접었다 펼치면 요약이 새 값으로 바뀝니다.");
  }

  // ---- ICON

  private void buildIconCard(LinearLayout page) {
    LinearLayout card = Views.card(page);
    Views.cardHeader(card, "ICON", "런처 아이콘 (5종)", "선택하면 홈 화면 아이콘과 앱 안 상단 로고가 함께 바뀝니다.");
    final int columns = NarrowLayout.iconColumns(getResources().getConfiguration().screenWidthDp);
    final List<IconChoice.Option> options = IconChoice.options();
    for (int start = 0; start < options.size(); start += columns) {
      LinearLayout row = new LinearLayout(this);
      row.setOrientation(LinearLayout.HORIZONTAL);
      LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
      rp.setMargins(0, dp(start == 0 ? 6 : 4), 0, 0);
      card.addView(row, rp);
      int end = Math.min(start + columns, options.size());
      for (int i = start; i < end; i++) {
        final IconChoice.Option option = options.get(i);
        Views.iconChoiceCell(row, iconPreviewRes(option.id), option.label, option.id.equals(iconChoice), () -> onIconChoice(option.id));
      }
      for (int i = end - start; i < columns; i++) {
        row.addView(new View(this), new LinearLayout.LayoutParams(0, -2, 1f));
      }
    }
    if (iconProblem != null) {
      Views.callout(card, Views.Tone.WARNING, "아이콘 전환 실패", iconProblem);
    } else if (iconNotice != null) {
      Views.callout(card, Views.Tone.SUCCESS, "아이콘을 바꿨습니다", iconNotice);
    }
    Views.caption(card, "현재 아이콘: " + IconChoice.label(iconChoice));
    Views.caption(card, IconChoice.launcherDelayNote());
  }

  private void onIconChoice(final String id) {
    final String chosen = IconChoice.normalize(id);
    if (chosen.equals(iconChoice) && iconProblem == null) return;
    LauncherIcons.Result result = LauncherIcons.apply(this, chosen);
    if (result.ok) {
      iconChoice = chosen;
      iconProblem = null;
      iconNotice = IconChoice.switchNotice(chosen);
    } else {
      iconChoice = LauncherIcons.selected(this);
      iconNotice = null;
      iconProblem = result.error == null ? "아이콘을 바꾸지 못했습니다" : result.error;
    }
    render();
  }

  // ---- UPDATE

  private void buildUpdateCard(LinearLayout page) {
    LinearLayout card = Views.card(page);
    Views.cardHeader(card, "UPDATE", "앱 업데이트", "GitHub WaraGe/NextStop Releases의 최신 버전을 확인합니다.");

    Views.toggleRow(card, "실행 시 업데이트 알림 팝업", "앱을 열 때 새 버전이 있으면 바로 알려 줍니다. 끄면 [업데이트 확인] 버튼만 동작합니다.",
        UpdateCenter.popupEnabled(this),
        (buttonView, isChecked) -> UpdateCenter.setPopupEnabled(this, isChecked));

    if (updateChecking || updateBusy) {
      // v0.1.11: 내려받는 중에는 진행률 문구(XX% · X.X / Y.Y MB 또는 크기 미정)로 시작한다.
      String busyStart = UpdateCenter.isDownloadInFlight()
          ? UpdateCenter.downloadProgressText()
          : (updateBusyText == null || updateBusyText.isEmpty() ? "업데이트 확인 중…" : updateBusyText);
      addBusyRow(card, busyStart);
      // v0.1.31: 내려받는 중에는 [다운로드 취소]를 보여 준다 — 재시도 대기(Thread.sleep)는 즉시, 본문
      // 읽기는 다음 청크에서 인터럽트를 확인해 멈추고, 실패한 시도의 .part만 지우며 대기 APK는 보존한다.
      if (updateBusy && UpdateCenter.isDownloadInFlight()) {
        LinearLayout cancelRow = Views.actions(card);
        Button cancelBtn = Views.button(cancelRow, "다운로드 취소", this::onUpdateCancelClick);
        cancelBtn.setContentDescription("업데이트 다운로드 취소");
      }
    }
    if (updateNotice != null && !updateNotice.isEmpty()) {
      LinearLayout noticeBox = Views.callout(card, updateNoticeError ? Views.Tone.WARNING : Views.Tone.SUCCESS, updateNoticeError ? "문제" : "완료", updateNotice);
      // v0.1.34: 결과 콜아웃을 polite live region으로 두어, 진행 줄이 사라질 때 TalkBack이 받기 결과
      // (성공·취소·실패 안내)를 한 번 읽는다.
      TextView noticeBody = Views.calloutBody(noticeBox);
      if (noticeBody != null) noticeBody.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
    }
    // v0.1.11: 확인·내려받기가 실패하면 기존 APK는 그대로 남고, [다시 시도]로 같은 동작을 바로 다시 돌린다.
    if (updateNoticeError && !updateBusy && !updateChecking) {
      LinearLayout rr = Views.actions(card);
      Button retry = Views.primaryButton(rr, "다시 시도", this::onUpdateRetryClick);
      retry.setContentDescription("업데이트 작업 다시 시도");
    }

    String cur = "v" + UpdateCenter.currentVersion(this);
    long last = UpdateCenter.lastCheckedMs(this);
    String latest = UpdateCenter.latestVersion(this);
    String err = UpdateCenter.lastError(this);
    final boolean hasNewer = UpdateCenter.available(this) && !latest.isEmpty();
    final String pending = UpdateCenter.pendingApk(this);
    final String pendingSha = pending.isEmpty() ? "" : UpdateCenter.pendingSha(this);
    final boolean hasPendingApk = !pending.isEmpty();
    final long pendingSize = hasPendingApk ? UpdateCenter.pendingSizeBytes(this, pending) : 0L;
    // v0.1.38 (PadGuard v0.3.11 · PadCTS v1.3.20 · PadFont v1.3.17 파리티): 대기 APK 서명 지문·일치 상태를
    // 한 번에 읽는다 — SignerCache가 경로·NOFOLLOW 크기·수정 시각 키로 기억해 렌더마다 아카이브를 다시
    // 읽지 않는다. 카드·성공 상세·롱프레스 복사에 같은 값을 쓴다.
    final AppUpdater.SignerCache.Entry pendingSignerEntry = hasPendingApk
        ? UpdateCenter.pendingSignerInfo(this, pending)
        : new AppUpdater.SignerCache.Entry("", UpdateCenter.SIGNER_UNKNOWN);
    final String pendingFp = pendingSignerEntry.fingerprint;
    final int pendingSigner = pendingSignerEntry.state;
    // v0.1.42(PadRemote v0.1.41 · PadGuard v0.3.15 파리티): 대기 APK 매니페스트 메타로 설치 전 사전
    // 안내(minSdk가 기기보다 높거나 versionCode가 설치된 앱과 같음)를 만들고, 성공 상세·복사 본문의
    // 메타 줄에도 같은 값을 쓴다(아카이브 읽기는 PendingMetaCache를 공유해 다시 읽지 않는다).
    final AppUpdater.PendingMeta pendingMeta = hasPendingApk ? UpdateCenter.pendingMeta(this, pending) : null;
    final String pendingMetaInfo =
        pendingMeta == null
            ? "" : DownloadHistory.pendingMetaInfoLine(pendingMeta.versionCode, pendingMeta.minSdk);
    final String pendingCompat =
        pendingMeta == null
            ? "" : DownloadHistory.pendingCompatNotice(
                pendingMeta.minSdk, pendingMeta.versionCode, Build.VERSION.SDK_INT,
                UpdateCenter.installedVersionCode(this));
    // v0.1.43(SmoothOS v0.6.4 · PadCTS v1.3.25 · PadFont v1.3.23 패리티): 대기 APK 설치 가능 여부를 한 결정으로
    // 판정한다 — 설치 호환성(서명·다운그레이드·패키지) → minSdk 초과 → 같은 versionCode. 모르는 값(0)은 막지 않는다.
    // pendingSignerInfo가 방금 채운 아카이브 캐시를 그대로 쓰므로 여기서 아카이브를 다시 읽지 않는다.
    final String pendingBlock =
        hasPendingApk ? pendingInstallBlockState(pending) : InstallCheck.OK;
    final boolean pendingBlocked = InstallCheck.isBlocked(pendingBlock);
    // v0.1.37: 기록 영역 압축 판단에 쓰도록 확인 블록보다 먼저 받기 이력을 읽는다.
    final List<DownloadHistory.Record> dlHistory = UpdateCenter.downloadHistory(this);
    // v0.1.37 (PadGuard v0.3.9 · PadCTS v1.3.18 · PayCal v0.6.3 파리티): 확인·다운로드 기록이 둘 다 3건 이상이면
    // 카드의 기록 영역을 한 줄 요약으로 접는다(펼침 상태는 ui prefs open.update_records — AccordionPrefs 허용).
    final boolean recordsCompressible = UpdateHistory.recordsCompressible(UpdateCenter.checkHistory(this), dlHistory);
    if (!recordsCompressible) {
      try {
        if (uiPrefs().containsKey(KEY_RECORDS_OPEN)) {
          getSharedPreferences(GlassOpacity.PREFS, Context.MODE_PRIVATE)
              .edit().remove(KEY_RECORDS_OPEN).apply();
        }
      } catch (RuntimeException ignored) {
      }
    }
    final boolean recordsExpanded =
        recordsCompressible && AccordionPrefs.bool(uiPrefs(), KEY_RECORDS_OPEN, false);
    final boolean recordsCompressed = recordsCompressible && !recordsExpanded;
    // v0.1.26 (PayCal v0.5.0 / PadGuard v0.2.10 / SmoothOS v0.4.5 교차 패치): update_notes_open /
    // update_sha_open 위생 — 새 버전·대기 APK가 바뀌거나 없어지면 지난 펼침 상태를 지운다.
    UpdateCenter.hygieneUpdatePrefs(this, hasNewer, latest,
        hasNewer && AppUpdater.notesCollapsible(UpdateCenter.latestBody(this)), pending, !pendingSha.isEmpty());
    if (last <= 0L) {
      Views.body(card, "아직 업데이트를 확인하지 않았습니다.");
    } else {
      // v0.1.27 감사: 마지막 확인이 실패했으면, 예전에 성공해 둔 latest가 남아 있어도 "최신 버전입니다"라고
      // 적지 않는다(확인 실패 사실과 다음 행동을 먼저 보여 준다).
      final boolean lastCheckOk = UpdateCenter.lastCheckOk(this);
      if (hasNewer) Views.body(card, "새 버전 v" + latest + " 있음 (현재 " + cur + ")");
      else if (!lastCheckOk) Views.body(card, "확인 실패: " + cleanUpdateError(err));
      else if (!latest.isEmpty()) Views.body(card, "최신 버전입니다 (" + cur + ")");
      else if (!err.isEmpty()) Views.body(card, "확인 실패: " + cleanUpdateError(err));
      Views.caption(card, "마지막 확인: " + formatCheckTime(last));
      // v0.1.26: 최근 확인 결과 3줄 — 성공/실패·시각·(실패 시) 분류한 사유(오프라인·HTTP 403 등).
      List<UpdateHistory.Record> history = UpdateCenter.checkHistory(this);
      if (recordsCompressed) {
        String recordsSummary = UpdateHistory.recordsSummary(history, dlHistory);
        if (!recordsSummary.isEmpty()) Views.caption(card, recordsSummary);
        LinearLayout recordsRow = Views.actions(card);
        Button recordsToggle = Views.button(recordsRow, UpdateHistory.recordsToggleLabel(false), () -> {
          try {
            getSharedPreferences(GlassOpacity.PREFS, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_RECORDS_OPEN, true).apply();
          } catch (RuntimeException ignored) {
          }
          render();
        });
        recordsToggle.setContentDescription(UpdateHistory.recordsToggleA11y(history, dlHistory, false));
      }
      // v0.1.27: 마지막 확인이 실패면 그 사유(오프라인·HTTP 403·시간 초과)에 맞는 한 줄 다음 행동을 제안한다.
      String historyAction = "";
      if (!recordsCompressed) {
      if (!history.isEmpty()) {
        // v0.1.39(PayCal v0.6.6 · DownloadHistory v0.1.38 파리티): 저장된 실패 분류 필터의 기록이 최근
        // 10건 창에서 사라졌으면 전체로 돌아가고(새 기록을 숨기지 않는다), 전체·성공 칩은 선택을 유지한다.
        final String currentFilter = UpdateHistory.effectiveFilter(historyFilter, history);
        if (!currentFilter.equals(UpdateHistory.normalizeFilter(historyFilter))) {
          historyFilter = currentFilter;
          // v0.1.41: 사라진 분류 필터는 저장된 선택도 전체로 되돌린다(effectiveFilter가 이미 전체를 돌려줬다).
          saveHistoryFilter(KEY_UPDATE_HISTORY_FILTER, currentFilter);
        }
        // v0.1.39: 전체는 기존 제목 그대로, 분류 필터면 '확인 기록 · HTTP 403 1건 / 전체 10건'.
        Views.caption(card, UpdateHistory.filteredTitle(currentFilter, history));
        // v0.1.29: 최근 기록 성공률 한 줄 — 기록이 0건이면 summaryLine이 빈 문자열이라 그리지 않는다.
        String historySummary = UpdateHistory.summaryLine(history);
        if (!historySummary.isEmpty()) Views.caption(card, historySummary);
        // v0.1.28 → v0.1.39: 확인 기록 필터 칩 — 전체·성공은 항상, 1건 이상 있는 실패 분류(HTTP 403 ·
        // HTTP 5xx · 시간 초과 · 오프라인 · 그 밖의 실패)와 선택된 칩만 그린다(visibleFilters · 빈 기록
        // 에서는 분류 칩 없음). 기록이 0건이면 이 블록을 그리지 않아 칩도 숨는다.
        // 칩 글자에 건수를 붙인다(전체 10 · 성공 7 · HTTP 403 1) — chipLabel.
        // 선택한 필터는 회전·재생성에도 유지되고 [기록 비우기] 때 전체로 돌아간다.
        LinearLayout filterRow = chipRow();
        List<String> historyFilters = UpdateHistory.visibleFilters(history, currentFilter);
        for (String hf : historyFilters) {
          filterRow.addView(choiceChip(UpdateHistory.chipLabel(hf, history), hf.equals(currentFilter), () -> {
            // v0.1.42(SmoothOS v0.6.4 · PadRemote v0.1.41 · PadFont v1.3.22 · PadGuard v0.3.15 파리티):
            // 분류 칩을 다시 탭하면 전체로 해제한다(전체·성공 칩은 해제되지 않는다).
            final String nextFilter = UpdateHistory.toggleClassFilter(historyFilter, hf);
            if (nextFilter.equals(UpdateHistory.effectiveFilter(historyFilter, history))) return;
            historyFilter = nextFilter;
            saveHistoryFilter(KEY_UPDATE_HISTORY_FILTER, nextFilter);
            render();
          }));
        }
        // v0.1.43: 새로 그린 칩에 필터 태그를 달아 render() 끝의 포커스 복귀가 태그로 찾게 한다.
        for (int ci = 0; ci < filterRow.getChildCount() && ci < historyFilters.size(); ci++) {
          View chipView = filterRow.getChildAt(ci);
          if (chipView != null) chipView.setTag("check:" + historyFilters.get(ci));
        }
        LinearLayout.LayoutParams hflp = new LinearLayout.LayoutParams(-1, -2);
        hflp.setMargins(0, dp(8), 0, dp(8));
        card.addView(scrollRow(filterRow), hflp);
        List<UpdateHistory.Record> shownHistory = UpdateHistory.filter(history, currentFilter);
        if (shownHistory.isEmpty()) {
          Views.caption(card, UpdateHistory.emptyFilterText(currentFilter));
        }
        // v0.1.32: collapsible history — v0.1.41(PayCal v0.6.8 파리티): 표시 목록이 6건 이상이면
        // 접힌 상태로 최신 5건만 그리고 [자세히 보기]/[접기]로 최대 10건을 펼친다. 펼침 상태는 ui prefs
        // open.update_history(AccordionPrefs 허용)에 기억하고, 접을 수 없게 되면(5건 이하) 지운다.
        final boolean historyCollapsible = UpdateHistory.collapsible(shownHistory);
        if (!historyCollapsible && uiPrefs().containsKey(KEY_HISTORY_OPEN)) {
          try {
            getSharedPreferences(GlassOpacity.PREFS, Context.MODE_PRIVATE)
                .edit().remove(KEY_HISTORY_OPEN).apply();
          } catch (RuntimeException ignored) {
          }
        }
        // v0.1.32 감사: 같은 이름의 필드(최근 하차 기록 아코디언)를 가리지 않도록 지역 변수는 histOpen.
        final boolean histOpen =
            historyCollapsible && AccordionPrefs.bool(uiPrefs(), KEY_HISTORY_OPEN, false);
        // v0.1.32 audit: a list shorter than the collapse threshold (e.g. a filter with 2 hits) is
        // always shown in full — passing the collapsed flag there would hide the second row with
        // no toggle to bring it back.
        List<UpdateHistory.Record> visibleHistory =
            UpdateHistory.visibleRecords(shownHistory, !historyCollapsible || histOpen);
        for (UpdateHistory.Record rec : visibleHistory) {
          if (rec == null) continue;
          final String recTime = formatHistoryTime(rec.atMs);
          final String recLine = "• " + UpdateHistory.line(rec, recTime);
          if (!rec.ok) {
            // v0.1.32: tapping a failed line opens the token-masked failure-detail dialog.
            final UpdateHistory.Record detailRec = rec;
            Views.tapCaption(card, recLine, UpdateHistory.detailA11y(rec, recTime),
                () -> showHistoryDetail(detailRec, recTime));
          } else {
            Views.caption(card, recLine);
          }
        }
        if (historyCollapsible) {
          LinearLayout toggleRow = Views.actions(card);
          Button histToggle = Views.button(toggleRow, UpdateHistory.toggleLabel(histOpen), () -> {
            try {
              getSharedPreferences(GlassOpacity.PREFS, Context.MODE_PRIVATE)
                  .edit().putBoolean(KEY_HISTORY_OPEN, !histOpen).apply();
            } catch (RuntimeException ignored) {
            }
            render();
          });
          histToggle.setContentDescription(
              UpdateHistory.toggleA11y(shownHistory, histOpen));
        }
        historyAction = UpdateHistory.nextAction(history.get(0));
        // v0.1.42 감사(PadRemote v0.1.40 파리티): 실패 분류 필터를 고른 상태면 그 분류의 다음 행동을
        // 먼저 보여 준다 — 가장 최근 확인이 성공이거나 다른 분류여도 걸러진 실패에 맞는 안내.
        final String categoryAction = UpdateHistory.categoryNextAction(currentFilter);
        if (!categoryAction.isEmpty()) historyAction = categoryAction;
        // v0.1.29 감사: 마지막 확인은 실패인데 그 기록 쓰기가 prefs 예외로 실패해 남은 옛 성공
        // 기록이 맨 앞에 있으면 [다음 행동]이 사라졌습니다 → 마지막 오류로도 한 번 더 계산합니다.
        if (historyAction.isEmpty() && !lastCheckOk) historyAction = UpdateHistory.nextAction(err);
      } else if (last > 0L && !UpdateCenter.lastCheckOk(this)) {
        historyAction = UpdateHistory.nextAction(err);
      }
      }
      // v0.1.37: 기록이 압축돼도 마지막 확인 실패의 다음 행동 안내는 그대로 보여 준다.
      if (recordsCompressed) historyAction = UpdateHistory.nextAction(err);
      if (!historyAction.isEmpty()) {
        Views.callout(card, Views.Tone.WARNING, "다음 행동", historyAction);
      }
      if (!history.isEmpty()) {
        LinearLayout histRow = Views.actions(card);
        Button clearHistory = Views.button(histRow, "기록 비우기", this::confirmClearCheckHistory);
        clearHistory.setContentDescription("업데이트 확인 기록 " + history.size() + "건 비우기");
        // v0.1.27: 최근 확인 기록이 담긴 진단 로그를 카드에서 바로 복사한다(복사 성공/실패 토스트 구분).
        Button copyDiag = Views.button(histRow, "진단 복사", this::copyDiagnosticLog);
        copyDiag.setContentDescription("최근 확인 기록이 담긴 진단 로그 복사");
        // v0.1.28: [진단 공유] — ACTION_SEND(text/plain)로 가린 진단 보고서를 공유한다(새 권한 0개).
        // 공유 창을 열지 못하면 같은 보고서를 클립보드에 복사하고 토스트로 알린다.
        Button shareDiag = Views.button(histRow, "진단 공유", this::shareDiagnosticLog);
        shareDiag.setContentDescription("최근 확인 기록이 담긴 진단 로그 공유");
      }
      // v0.1.22 (교차 패치 PadCTS v1.3.0): 새 버전이 있으면 릴리스 노트 요약과 APK 크기(십진 MB)를 보여 준다.
      // v0.1.24 (교차 패치 PadCTS v1.3.2 · PadRemote v0.1.21): 긴 릴리스 노트는 [더 보기]/[접기]로 펼치고
      // 펼침 상태는 UpdateCenter.notesOpen에 저장해 다시 그리거나 앱을 다시 열어도 유지한다.
      if (hasNewer) {
        final String body = UpdateCenter.latestBody(this);
        String notes = AppUpdater.summarizeLine(body, AppUpdater.NOTES_SUMMARY_CHARS);
        if (!notes.isEmpty()) {
          final boolean collapsible = AppUpdater.notesCollapsible(body);
          final boolean expanded = collapsible && UpdateCenter.notesOpen(this);
          Views.caption(card, expanded
              ? "릴리스 노트: " + AppUpdater.notesFull(body)
              : "릴리스 노트 요약: " + notes);
          if (collapsible) {
            LinearLayout notesRow = Views.actions(card);
            Button notesToggle = Views.button(notesRow, expanded ? "접기" : "더 보기", () -> {
              UpdateCenter.setNotesOpen(this, !expanded);
              render();
            });
            notesToggle.setContentDescription(expanded ? "릴리스 노트 접기" : "릴리스 노트 전체 더 보기");
          }
        }
      }
      long latestSize = UpdateCenter.latestApkSize(this);
      if (!latest.isEmpty() && latestSize > 0L) {
        Views.caption(card, "APK 크기: " + AppUpdater.formatBytes(latestSize));
      }
      // v0.1.24: 설치된 앱의 서명 키 지문 요약(첫 8…끝 6 hex) — 앞으로 받을 업데이트가 덮어쓸 수 있는 키인지 보여 준다.
      String installedFp = UpdateCenter.installedSignerFingerprint(this);
      if (!installedFp.isEmpty()) Views.caption(card, "설치된 앱 서명 키 지문: " + installedFp);
    }

    // v0.1.33: 받기 이력 (최근 3건) — 다운로드 결과(성공·취소·실패 · 시도 횟수 · 경과 ms · 실패 분류).
    // v0.1.41: 필터는 ui prefs(download_history_filter)에 저장하고, 기록이 0건인 렌더에서는 저장된 필터를
    // 덮어쓰지 않는다(비우기만 전체로 초기화). 기록이 있을 때만 칩·줄·[받기 이력 비우기]를 그린다.
    // v0.1.37 (PayCal v0.6.3 · PadCTS v1.3.19 파리티): 확인·다운로드 기록을 한 화면에 모은 [기록 요약] —
    // 기록이 압축돼 있어도 열 수 있다(기존 공용 다이얼로그 — 새 다이얼로그 0개).
    if (!UpdateCenter.checkHistory(this).isEmpty() || !dlHistory.isEmpty()) {
      LinearLayout summaryRow = Views.actions(card);
      Button summaryBtn = Views.button(summaryRow, "기록 요약", this::showUpdateSummaryDialog);
      summaryBtn.setContentDescription("확인·다운로드 기록 요약을 보고 복사하거나 공유");
    }

    if (!recordsCompressed && !dlHistory.isEmpty()) {
      // v0.1.38 (PadGuard v0.3.11 · PadCTS v1.3.20 파리티): 저장된 실패 분류 필터의 기록이 최근
      // 10건 창에서 사라졌으면 전체로 돌아가고(새 기록을 숨기지 않는다), 전체·성공 칩은 선택을 유지한다.
      final String currentDlFilter = DownloadHistory.effectiveFilter(downloadFilter, dlHistory);
      if (!currentDlFilter.equals(DownloadHistory.normalizeFilter(downloadFilter))) {
        downloadFilter = currentDlFilter;
        // v0.1.41: 사라진 분류 필터는 저장된 선택도 전체로 되돌린다.
        saveHistoryFilter(KEY_DOWNLOAD_HISTORY_FILTER, currentDlFilter);
      }
      // v0.1.38: 전체는 기존 제목 그대로, 분류 필터면 '받기 이력 · HTTP 403 1건 / 전체 10건'.
      Views.caption(card, DownloadHistory.filteredTitle(currentDlFilter, dlHistory));
      // v0.1.35 (PadCTS v1.3.16 · SmoothOS v0.5.5 패리티): 성공률 + 평균 소요 ms 한 줄.
      String dlStats = DownloadHistory.statsLine(dlHistory);
      if (!dlStats.isEmpty()) Views.caption(card, dlStats);
      // v0.1.37 (PadCTS v1.3.18 · PadFont v1.3.16 · PayCal v0.6.3 파리티): 결과별 건수 한 줄 —
      // 성공·취소·실패와 실패 사유별 횟수(체크섬 파일 손상 ×1 등).
      String dlCounts = DownloadHistory.countsLine(dlHistory);
      if (!dlCounts.isEmpty()) Views.caption(card, dlCounts);
      // v0.1.38 (PadGuard v0.3.11 · PadCTS v1.3.19·v1.3.20 · PadFont v1.3.17 파리티): 실패 분류별 필터 칩 —
      // 전체·성공은 항상, 1건 이상 있는 실패 분류(HTTP 403 · HTTP 5xx · 시간 초과 · 체크섬 불일치 ·
      // 체크섬 파일 손상 · 저장 공간 부족 · 그 밖의 실패)와 선택된 칩만 그린다(visibleFilters).
      LinearLayout dlFilterRow = chipRow();
      List<String> dlFilters = DownloadHistory.visibleFilters(dlHistory, currentDlFilter);
      for (String df : dlFilters) {
        dlFilterRow.addView(choiceChip(DownloadHistory.chipLabel(df, dlHistory), df.equals(currentDlFilter), () -> {
          // v0.1.42(SmoothOS v0.6.4 · PadRemote v0.1.41 · PadFont v1.3.22 · PadGuard v0.3.15 파리티):
          // 분류 칩을 다시 탭하면 전체로 해제한다(전체·성공 칩은 해제되지 않는다).
          final String nextFilter = DownloadHistory.toggleClassFilter(downloadFilter, df);
          if (nextFilter.equals(DownloadHistory.effectiveFilter(downloadFilter, dlHistory))) return;
          downloadFilter = nextFilter;
          UpdateCenter.setDownloadFilter(this, nextFilter);
          render();
        }));
      }
      // v0.1.43: 받기 이력 칩에도 필터 태그를 달아 render() 끝의 포커스 복귀가 태그로 찾게 한다.
      for (int di = 0; di < dlFilterRow.getChildCount() && di < dlFilters.size(); di++) {
        View dlChipView = dlFilterRow.getChildAt(di);
        if (dlChipView != null) dlChipView.setTag("dl:" + dlFilters.get(di));
      }
      LinearLayout.LayoutParams dflp = new LinearLayout.LayoutParams(-1, -2);
      dflp.setMargins(0, dp(8), 0, dp(8));
      card.addView(scrollRow(dlFilterRow), dflp);
      List<DownloadHistory.Record> shownDownloads = DownloadHistory.filter(dlHistory, currentDlFilter);
      if (shownDownloads.isEmpty()) Views.caption(card, DownloadHistory.emptyFilterText(currentDlFilter));
      // v0.1.40(PadCTS v1.3.22 · PayCal v0.6.7 파리티): 표시 목록이 6건 이상이면 기본으로 최신 5건만
      // 보이고 [자세히 보기]/[접기]로 최대 10건을 펼친다. 펼침 상태는 ui prefs update_dl_history_open에
      // 기억하고 접을 수 없게 되면 지운다.
      if (!DownloadHistory.collapsible(shownDownloads)
          && uiPrefs().containsKey(KEY_DOWNLOAD_HISTORY_OPEN)) {
        try {
          getSharedPreferences(GlassOpacity.PREFS, Context.MODE_PRIVATE)
              .edit().remove(KEY_DOWNLOAD_HISTORY_OPEN).apply();
        } catch (RuntimeException ignored) {
        }
      }
      final boolean dlCollapsible = DownloadHistory.collapsible(shownDownloads);
      final boolean dlExpanded =
          dlCollapsible && AccordionPrefs.bool(uiPrefs(), KEY_DOWNLOAD_HISTORY_OPEN, false);
      List<DownloadHistory.Record> visibleDownloads =
          DownloadHistory.visibleRecords(shownDownloads, !dlCollapsible || dlExpanded);
      for (DownloadHistory.Record rec : visibleDownloads) {
        if (rec == null) continue;
        final String dlTime = formatHistoryTime(rec.atMs);
        // v0.1.36 (PadGuard v0.3.8 · PadCTS v1.3.17 파리티): 빈 시각으로 만들어진 줄은 그리지 않는다.
        final String dlBody = DownloadHistory.line(rec, dlTime);
        if (dlBody.isEmpty()) continue;
        final String dlLine = "• " + dlBody;
        // v0.1.36 (PayCal v0.6.1 · PadCTS v1.3.17 파리티): 실패 줄뿐 아니라 대기 APK 가 남아 있는
        // 성공 줄도 탭할 수 있다 — 성공 상세에서 대기 파일 요약과 [파일 지우기]를 보여 준다.
        if (DownloadHistory.detailOpenable(rec, hasPendingApk)) {
          // v0.1.34 (PadCTS v1.3.15 · SmoothOS v0.5.4 패리티): 실패한 받기 줄을 탭하면(48dp · TalkBack)
          // 토큰 가린 전체 사유(최대 200자)·소요 ms·시각·다음 행동을 다이얼로그로 보여 주고 [다시 받기]를 붙인다.
          // v0.1.35 (PadCTS v1.3.16 · PadRemote v0.1.33 패리티): 길게 누르면 같은 가린 상세 본문을 복사한다.
          final DownloadHistory.Record dlRec = rec;
          final String dlPending = hasPendingApk ? pending : "";
          final long dlPendingSize = hasPendingApk ? pendingSize : 0L;
          final String dlPendingSha = hasPendingApk ? pendingSha : "";
          Views.tapCaption(card, dlLine, DownloadHistory.rowA11y(rec, dlTime, hasPendingApk),
              () -> showDownloadHistoryDetail(dlRec, dlTime),
              () -> copyDownloadDetail(
                  DownloadHistory.detailMessage(dlRec, dlTime, dlPending, dlPendingSize, dlPendingSha,
                      hasPendingApk ? pendingFp : "", hasPendingApk ? pendingSigner : UpdateCenter.SIGNER_UNKNOWN,
                      hasPendingApk ? pendingMetaInfo : "", hasPendingApk ? pendingCompat : ""),
                  rec.ok()));
        } else {
          Views.caption(card, dlLine);
        }
      }
      LinearLayout dlRow = Views.actions(card);
      // v0.1.40: 접힌 상태에서 [자세히 보기], 펼친 상태에서 [접기] 토글.
      if (dlCollapsible) {
        Button dlToggle = Views.button(dlRow, DownloadHistory.toggleLabel(dlExpanded), () -> {
          try {
            getSharedPreferences(GlassOpacity.PREFS, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_DOWNLOAD_HISTORY_OPEN, !dlExpanded).apply();
          } catch (RuntimeException ignored) {
          }
          render();
        });
        dlToggle.setContentDescription(DownloadHistory.toggleA11y(shownDownloads, dlExpanded));
      }
      Button clearDownloads = Views.button(dlRow, "받기 이력 비우기", this::confirmClearDownloadHistory);
      clearDownloads.setContentDescription("업데이트 받기 이력 " + dlHistory.size() + "건 비우기");
      // v0.1.37: 펼친 상태에서도 맨 아래 [기록 접기]로 다시 접을 수 있다.
      if (recordsCompressible && recordsExpanded) {
        LinearLayout recordsRow = Views.actions(card);
        Button recordsToggleBottom = Views.button(recordsRow, UpdateHistory.recordsToggleLabel(true), () -> {
          try {
            getSharedPreferences(GlassOpacity.PREFS, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_RECORDS_OPEN, false).apply();
          } catch (RuntimeException ignored) {
          }
          render();
        });
        recordsToggleBottom.setContentDescription(
            UpdateHistory.recordsToggleA11y(UpdateCenter.checkHistory(this), dlHistory, true));
      }
    }

    if (!pending.isEmpty()) {
      Views.caption(card, "받아 둔 업데이트: " + pending);
      // v0.1.36 (PayCal v0.6.1 · PadCTS v1.3.17 파리티): 대기 파일 요약(이름 · 십진 크기 · SHA-256 앞 12자)과
      // [파일 지우기] — 다운로드 중에는 거부하고, 셔볼릭 링크는 링크만 지운다(NOFOLLOW).
      String pendingLine = DownloadHistory.pendingSummary(pending, pendingSize, pendingSha);
      if (!pendingLine.isEmpty()) Views.caption(card, pendingLine);
      LinearLayout pendingDelRow = Views.actions(card);
      Button deletePendingBtn = Views.button(pendingDelRow, "파일 지우기", this::deletePendingApkFromCard);
      deletePendingBtn.setContentDescription("받아 둔 업데이트 파일 지우기");
      boolean pendingDeleteEnabled = !updateBusy && !updateChecking && !UpdateCenter.isDownloadInFlight();
      deletePendingBtn.setEnabled(pendingDeleteEnabled);
      deletePendingBtn.setAlpha(pendingDeleteEnabled ? 1f : 0.45f);
      // v0.1.43: 차단된 대기 APK는 [설치할 수 없어요] 옆의 [파일 지우기] 바로가기 하나만 보이도록 위쪽
      // 버튼과 그 행(8dp 위 여백 포함)을 통째로 숨긴다 — 빈 행이 카드에 남지 않게.
      if (pendingBlocked) pendingDelRow.setVisibility(View.GONE);
      // v0.1.22: 대기 APK의 버전·버전 코드·minSdk·크기를 함께 보여 준다(못 읽은 값은 ?).
      // v0.1.39: 대기 APK 메타는 PendingMetaCache가 기억하고, 서명 캐시와 한 번의 아카이브 읽기를 나눠 쓴다.
      AppUpdater.PendingMeta meta = UpdateCenter.pendingMeta(this, pending);
      if (meta != null) {
        Views.caption(card, AppUpdater.pendingMetaLine(meta.versionName, meta.versionCode, meta.minSdk, meta.sizeBytes));
        // v0.1.42(PadRemote v0.1.41 · PadGuard v0.3.15 파리티): 대기 APK의 minSdk가 이 기기보다 높거나
        // 설치된 앱과 versionCode가 같으면 설치 전에 미리 알린다.
        // v0.1.43: 차단된 경우에는 아래 "업데이트를 설치할 수 없어요" 콜아웃의 사유와 [파일 지우기] 안내에
        // 합쳐 보여 주고(같은 문장을 두 번 띄우지 않는다), 차단으로 판정되지 않은 안내만 여기서 보여 준다.
        if (!pendingBlocked && !pendingCompat.isEmpty()) {
          Views.callout(card, Views.Tone.WARNING, "설치 전 안내", pendingCompat);
        }
      }
      String sha = pendingSha;
      if (sha != null && !sha.isEmpty() && AppUpdater.isSha256Hex(sha)) {
        // v0.1.25 (PadCTS v1.3.4 / PayCal v0.4.8 cross-patch): the 64-hex SHA-256 is long, so the
        // caption shows the short form (first 12 hex + …) and the full digest sits behind
        // [SHA-256 전문 보기] / [SHA-256 접기]; the open state is kept in UpdateCenter.shaOpen.
        final boolean shaOpen = UpdateCenter.shaOpen(this);
        Views.caption(card, "SHA-256 검증 통과: " + (shaOpen ? sha : AppUpdater.shortSha(sha)));
        LinearLayout shaRow = Views.actions(card);
        Button shaToggle = Views.button(shaRow, shaOpen ? "SHA-256 접기" : "SHA-256 전문 보기", () -> {
          UpdateCenter.setShaOpen(this, !shaOpen);
          render();
        });
        shaToggle.setContentDescription(shaOpen ? "대기 APK SHA-256 전문 접기" : "대기 APK SHA-256 전문 보기");
      }
      // v0.1.24: 받아 둔 APK의 서명 키 지문 요약 — 설치된 앱 지문과 비교할 수 있게 보여 준다.
      if (!pendingFp.isEmpty()) Views.caption(card, "대기 APK 서명 키 지문: " + pendingFp);
      if (pendingBlocked) {
        // v0.1.43(SmoothOS v0.6.4 · v0.6.5 · PadCTS v1.3.25 · PadFont v1.3.23 패리티): 차단된 대기 APK —
        // 이유(minSdk/동일 versionCode는 사전 안내, 그 밖은 설명)와 [파일 지우기] 안내를 보여 주고,
        // [업데이트 설치] 대신 비활성 [설치할 수 없어요]와 확인 창으로 이어지는 [파일 지우기] 바로가기를 둔다.
        Views.callout(card, Views.Tone.WARNING, InstallCheck.titleText(),
            InstallCheck.blockedCalloutBody(pendingBlock, pendingCompat));
        LinearLayout pr = Views.actions(card);
        Button blockedBtn = Views.primaryButton(pr, InstallCheck.blockedCta(), () -> {});
        blockedBtn.setEnabled(false);
        blockedBtn.setAlpha(0.45f);
        Button blockedDel = Views.button(pr, "파일 지우기", this::deletePendingApkFromCard);
        blockedDel.setContentDescription("받아 둔 업데이트 파일 지우기");
        boolean blockedDelEnabled = !updateBusy && !updateChecking && !UpdateCenter.isDownloadInFlight();
        blockedDel.setEnabled(blockedDelEnabled);
        blockedDel.setAlpha(blockedDelEnabled ? 1f : 0.45f);
        if (InstallCheck.SIGNER_MISMATCH.equals(pendingBlock)) {
          // 서명 키가 다르면 앱 정보에서 제거한 뒤 새로 설치하는 길을 함께 안내한다.
          LinearLayout sr = Views.actions(card);
          Views.primaryButton(sr, "앱 정보 열기", this::openAppDetails);
          Views.button(sr, "그래도 설치 시도", () -> launchPendingInstallForce());
        }
      } else if (!UpdateCenter.canInstall(this)) {
        Views.callout(card, Views.Tone.WARNING, "설치 권한이 필요합니다", "'알 수 없는 앱 설치'에서 NextStop을 허용하면 업데이트 설치 화면이 열립니다.");
        LinearLayout pr = Views.actions(card);
        Views.primaryButton(pr, "설정 열기", this::openInstallPermission);
      } else {
        LinearLayout pr = Views.actions(card);
        Views.primaryButton(pr, "업데이트 설치", this::launchPendingInstall);
      }
    } else if (hasNewer) {
      LinearLayout ir = Views.actions(card);
      Button installBtn = Views.primaryButton(ir, "v" + latest + " 설치", this::onUpdateInstallClick);
      boolean enabled = !updateBusy && !updateChecking;
      installBtn.setEnabled(enabled);
      installBtn.setAlpha(enabled ? 1f : 0.45f);
    }

    // v0.1.42(v0.1.41 후보 3 — 저장 공간 정리 안내): 받아 둔 업데이트 파일과 오래된 .idsig/.part 잔존
    // 용량을 십진 KB·MB로 보여 주고, 잔존이 있으면 원탭 정리 버튼을 붙인다(NOFOLLOW·디렉터리 안전).
    final UpdateStorage.ScanResult staleScan =
        UpdateCenter.staleUpdateScan(this, hasPendingApk ? pending : "");
    final List<UpdateStorage.Leftover> staleLeftovers = staleScan.leftovers;
    final long staleBytes = UpdateStorage.totalBytes(staleLeftovers);
    final String storageLine =
        UpdateStorage.spaceLine(hasPendingApk, pendingSize, staleLeftovers.size(), staleBytes,
            staleScan.truncated);
    if (!storageLine.isEmpty()) {
      Views.caption(card, storageLine);
      if (!staleLeftovers.isEmpty()) {
        LinearLayout cleanRow = Views.actions(card);
        Button cleanBtn = Views.button(cleanRow, "오래된 파일 정리", this::cleanStaleUpdateFiles);
        cleanBtn.setContentDescription(
            UpdateStorage.cleanButtonA11y(staleLeftovers.size(), staleBytes, staleScan.truncated));
        boolean cleanEnabled = !updateBusy && !updateChecking && !UpdateCenter.isDownloadInFlight();
        cleanBtn.setEnabled(cleanEnabled);
        cleanBtn.setAlpha(cleanEnabled ? 1f : 0.45f);
      }
    }

    LinearLayout row = Views.actions(card);
    // v0.1.9: 내려받는 중에도 버튼이 "확인 중…"으로 바뀌어 무슨 일인지 알 수 없던 것을 지금 단계 문구로 보여 준다.
    Button checkBtn = Views.primaryButton(row,
        (updateChecking || updateBusy)
            ? (updateBusyText == null || updateBusyText.isEmpty() ? "확인 중…" : updateBusyText)
            : "업데이트 확인",
        this::onUpdateCheckClick);
    boolean enabled = !updateBusy && !updateChecking;
    checkBtn.setEnabled(enabled);
    checkBtn.setAlpha(enabled ? 1f : 0.45f);
    // v0.1.25 (PadCTS v1.3.4 / PayCal v0.4.8 cross-patch): the verified release page. [릴리스 페이지 열기]
    // gets its own row and [주소 복사] · [공유] share the next row: three buttons in one 600 dp
    // tablet row left too little width for the labels at 1.15× font, while two-up keeps each
    // button readable. Every action re-checks isAllowedReleasePageUrl before acting.
    final String releasePage = AppUpdater.releasePageUrl(UpdateCenter.latestUrl(this));
    if (AppUpdater.isAllowedReleasePageUrl(releasePage)) {
      LinearLayout rr = Views.actions(card);
      Button openRelease = Views.button(rr, "릴리스 페이지 열기", () -> openReleasePage(releasePage));
      openRelease.setContentDescription("GitHub 릴리스 페이지 열기 · " + releasePage);
      LinearLayout rl = Views.actions(card);
      Button copyUrl = Views.button(rl, "주소 복사", () -> {
        if (!AppUpdater.isAllowedReleasePageUrl(releasePage)) return;
        copyWithToast(releasePage, "릴리스 페이지 주소를 복사했습니다", "릴리스 페이지 주소를 복사하지 못했습니다");
      });
      copyUrl.setContentDescription("릴리스 페이지 주소 복사 · " + releasePage);
      Button shareUrl = Views.button(rl, "공유", () -> shareReleasePage(releasePage));
      shareUrl.setContentDescription("릴리스 페이지 주소 공유 · " + releasePage);
      Views.caption(card, "릴리스 페이지: " + releasePage);
    }
    Views.caption(card, "하루 한 번 자동으로 확인하며, 받은 APK는 SHA-256을 검증한 뒤에만 설치 화면을 엽니다.");
  }

  /**
   * v0.1.25 (PadCTS v1.3.4 cross-patch): opens the verified release page in the external browser.
   * Only an https github.com release page of this repository is opened; when no browser handles
   * it, the address is copied to the clipboard instead.
   */
  private void openReleasePage(final String url) {
    if (!AppUpdater.isAllowedReleasePageUrl(url)) return;
    try {
      Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
      i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
      startActivity(i);
    } catch (RuntimeException e) {
      copyWithToast(url, "브라우저를 열지 못해 릴리스 페이지 주소를 복사했습니다", "브라우저를 열지 못했고 주소도 복사하지 못했습니다");
    }
  }

  /**
   * v0.1.25 (PadCTS v1.3.4 cross-patch): shares the verified release page address (ACTION_SEND
   * chooser). Only an https github.com release page of this repository is shared; when no share
   * target opens, the address is copied to the clipboard instead.
   */
  private void shareReleasePage(final String url) {
    if (!AppUpdater.isAllowedReleasePageUrl(url)) return;
    try {
      Intent send = new Intent(Intent.ACTION_SEND);
      send.setType("text/plain");
      send.putExtra(Intent.EXTRA_TEXT, url);
      startActivity(Intent.createChooser(send, "릴리스 페이지 공유"));
    } catch (RuntimeException e) {
      copyWithToast(url, "공유 창을 열지 못해 릴리스 페이지 주소를 복사했습니다", "공유 창을 열지 못했고 주소도 복사하지 못했습니다");
    }
  }

  /** v0.1.25: copies text and reports success/failure with the matching toast. */
  private void copyWithToast(String text, String okMessage, String failMessage) {
    toast(copyToClipboard(text) ? okMessage : failMessage);
  }

  /**
   * v0.1.27: [진단 복사] — 최근 확인 기록 3건이 담긴 진단 로그를 업데이트 카드에서 바로 복사한다.
   * 복사 성공과 실패 토스트를 구분한다(빈 글자는 copyToClipboard가 먼저 거절).
   */
  private void copyDiagnosticLog() {
    copyWithToast(buildDiagnosticLog(),
        "진단 로그를 복사했습니다 — 토큰·URL·경로는 가렸습니다",
        "진단 로그를 복사하지 못했습니다");
  }

  /**
   * v0.1.28: [진단 공유] — 최근 확인 기록이 담긴 진단 로그(토큰·URL·경로 가림)를 ACTION_SEND
   * text/plain으로 공유한다. 새 권한은 없고, 공유 창을 열지 못하면(RuntimeException) 같은 보고서를
   * 클립보드에 복사하고 토스트로 알린다.
   * v0.1.32 (PadCTS v1.3.12 · PayCal v0.5.7 · SmoothOS v0.5.2 교차 패치): 제목은
   * {@code NextStop v0.1.32 진단}(EXTRA_SUBJECT), 본문에는 머리말 한 줄(버전 · 필터 선택: … ·
   * 최근 성공률)을 붙인다(UpdateHistory.diagShareBody). 공유 앱이 없으면 클립보드로 대신하고
   * {@code 공유 앱이 없어 복사했습니다}를 알린다. [진단 복사]는 맨 보고서 그대로다.
   */
  private void shareDiagnosticLog() {
    final String report = buildDiagnosticLog();
    final String curVersion = UpdateCenter.currentVersion(this);
    final List<UpdateHistory.Record> shareHist = UpdateCenter.checkHistory(this);
    // v0.1.37 (v0.1.37 후보 3): 다운로드 기록 통계(최근 성공률·평균 소요 ms)도 머리말에 포함한다.
    final List<DownloadHistory.Record> shareDl = UpdateCenter.downloadHistory(this);
    // v0.1.39 감사: 저장된 분류 필터의 기록이 최근 10건 창에서 사라졌으면 카드처럼 전체로 되돌려
    // 공유 머리말이 카드와 어긋나지 않게 한다("필터 선택: HTTP 403 0"이 아니라 "전체 N").
    final String body = UpdateHistory.diagShareBody(curVersion, report,
        UpdateHistory.effectiveFilter(historyFilter, shareHist), shareHist, shareDl);
    if (body.isEmpty()) {
      toast("공유할 진단 정보가 없습니다");
      return;
    }
    final String subject = UpdateHistory.diagShareSubject(curVersion);
    try {
      Intent send = new Intent(Intent.ACTION_SEND);
      send.setType("text/plain");
      send.putExtra(Intent.EXTRA_SUBJECT, subject);
      send.putExtra(Intent.EXTRA_TEXT, body);
      startActivity(Intent.createChooser(send, "진단 로그 공유"));
    } catch (RuntimeException e) {
      boolean copied = copyToClipboard(body);
      toast(UpdateHistory.shareFallbackMessage(copied));
    }
  }

  /** v0.1.41(PayCal v0.6.8 · PadGuard v0.3.14 파리티): [기록 요약] 분류 바로가기 버튼 상한 — 버튼이 쌓여 다이얼로그 높이 예산을 넘지 않게 최대 2개(전체 6버튼 이하). */
  private static final int SUMMARY_MAX_FILTER_SHORTCUTS = 2;

  /**
   * v0.1.38 (PadCTS v1.3.20 · PayCal v0.6.4 파리티): [기록 요약] — 확인 기록과 다운로드 기록의
   * 최근 성공률·평균 소요 ms·성공률 추세·최신 실패 분류를 한 화면에 모아 보여 주고, [복사] ·
   * [확인 기록 지우기] · [다운로드 기록 지우기](기록이 있는 쪽만) · [공유] · [확인]을 둔다
   * (기존 공용 showGlassDialog — 새 다이얼로그 0개). 기록 지우기는 기존 건수 확인 창을 거친다.
   * v0.1.41(PayCal v0.6.8 · PadGuard v0.3.14 파리티): 본문에 선택된 필터 상태 줄을 더하고
   * (4인자 summaryDialogBody), 1건 이상인 실패 분류의 바로가기 버튼(최대 2개, 전체 ≤6버튼)으로
   * 카드 필터를 켜고 기록 영역을 펼친다.
   */
  private void showUpdateSummaryDialog() {
    if (!alive()) return;
    final List<UpdateHistory.Record> checks = UpdateCenter.checkHistory(this);
    final List<DownloadHistory.Record> downloads = UpdateCenter.downloadHistory(this);
    // v0.1.41(PayCal v0.6.8 · PadGuard v0.3.14 파리티): 본문의 필터 상태 줄(필터 선택: …)은 화면이
    // 실제로 쓰는 필터(effectiveFilter)로 만든다 — 사라진 분류의 유령 선택이 남지 않는다.
    final String checkFilterNow = UpdateHistory.effectiveFilter(historyFilter, checks);
    final String dlFilterNow = DownloadHistory.effectiveFilter(downloadFilter, downloads);
    final String body = UpdateHistory.summaryDialogBody(checks, downloads, checkFilterNow, dlFilterNow);
    if (body.isEmpty()) return;
    final String subject = UpdateHistory.SUMMARY_SHARE_SUBJECT;
    List<String> extraLabels = new ArrayList<>();
    List<Runnable> extraActions = new ArrayList<>();
    // v0.1.43(SmoothOS v0.6.4 파리티): 버튼별 TalkBack 문구 — 실패 분류 바로가기는 "필터 적용: <이름>"으로
    // 무엇을 하는 버튼인지 읽어 준다(나머지 버튼은 null이라 기본 글자 그대로).
    List<String> extraDescs = new ArrayList<>();
    extraLabels.add("복사");
    extraDescs.add(null);
    extraActions.add(() -> {
      if (copyToClipboard(body)) toast("기록 요약을 복사했습니다");
      else toast("기록 요약을 복사하지 못했습니다");
    });
    if (!checks.isEmpty()) {
      extraLabels.add("확인 기록 지우기");
      extraActions.add(this::confirmClearCheckHistory);
      extraDescs.add(null);
    }
    if (!downloads.isEmpty()) {
      extraLabels.add("다운로드 기록 지우기");
      extraActions.add(this::confirmClearDownloadHistory);
      extraDescs.add(null);
    }
    // v0.1.41(PayCal v0.6.8 · PadGuard v0.3.14 파리티): 1건 이상 있는 실패 분류는 [확인 · HTTP 5xx 1] ·
    // [다운로드 · HTTP 5xx 1] 바로가기 버튼으로 카드 필터를 켜고 기록 영역을 펼친다. 바로가기는 최대 2개,
    // 버튼은 합계 6개(복사·지우기·바로가기·공유·확인)를 넘기지 않는다.
    // v0.1.42(PadGuard v0.3.15 파리티): 자리가 1개면 가장 최근 실패가 더 새로운 쪽이 먼저 나오고(같으면
    // 확인 우선), 자리가 2개 이상이면 확인 → 다운로드 → 확인 … 교대 배분해 다운로드 바로가기도 보인다.
    final int maxShortcuts = Math.min(SUMMARY_MAX_FILTER_SHORTCUTS,
        Math.max(0, 6 - (extraLabels.size() + 2)));
    for (UpdateHistory.SummaryShortcut sc :
        UpdateHistory.summaryFilterShortcuts(
            checks, downloads, checkFilterNow, dlFilterNow, maxShortcuts)) {
      if (sc == null) continue;
      if (sc.downloads) {
        final String dlKey = sc.filter;
        final String dlLabel = DownloadHistory.filterShortcutLabel(dlKey, downloads);
        extraLabels.add(dlLabel);
        extraDescs.add(Lang.f("a11y_filter_shortcut", dlLabel));
        extraActions.add(() -> {
          downloadFilter = dlKey;
          saveHistoryFilter(KEY_DOWNLOAD_HISTORY_FILTER, dlKey);
          try {
            getSharedPreferences(GlassOpacity.PREFS, Context.MODE_PRIVATE).edit()
                .putBoolean(KEY_RECORDS_OPEN, true).apply();
          } catch (RuntimeException ignored) {
          }
          render();
        });
      } else {
        final String checkKey = sc.filter;
        final String checkLabel = UpdateHistory.filterShortcutLabel(checkKey, checks);
        extraLabels.add(checkLabel);
        extraDescs.add(Lang.f("a11y_filter_shortcut", checkLabel));
        extraActions.add(() -> {
          historyFilter = checkKey;
          saveHistoryFilter(KEY_UPDATE_HISTORY_FILTER, checkKey);
          try {
            getSharedPreferences(GlassOpacity.PREFS, Context.MODE_PRIVATE).edit()
                .putBoolean(KEY_RECORDS_OPEN, true).apply();
          } catch (RuntimeException ignored) {
          }
          render();
        });
      }
    }
    showGlassDialogFull(UpdateHistory.SUMMARY_DIALOG_TITLE, body, "확인", "공유",
        null, () -> shareSummaryText(subject, body), true,
        extraLabels.toArray(new String[0]), extraActions.toArray(new Runnable[0]),
        extraDescs.toArray(new String[0]), false);
  }

  /** v0.1.37: 기록 요약 공유 — 공유 창을 열지 못하면 같은 본문을 클립보드에 복사하고 토스트로 알린다. */
  private void shareSummaryText(final String subject, final String body) {
    if (body == null || body.trim().isEmpty()) {
      toast("공유할 기록 요약이 없습니다");
      return;
    }
    try {
      Intent send = new Intent(Intent.ACTION_SEND);
      send.setType("text/plain");
      send.putExtra(Intent.EXTRA_SUBJECT, subject);
      send.putExtra(Intent.EXTRA_TEXT, body);
      startActivity(Intent.createChooser(send, "기록 요약 공유"));
    } catch (RuntimeException e) {
      boolean copied = copyToClipboard(body);
      toast(UpdateHistory.shareFallbackMessage(copied));
    }
  }

  /**
   * v0.1.32: 확인 기록의 실패 줄을 탭했을 때 — 토큰을 가린 원문 사유(최대 400자), 소요 시간,
   * 분류, 다음 행동을 기존 공용 다이얼로그로 보여 주고 [복사] 버튼으로 같은 본문을 클립보드에
   * 넣는다(새 다이얼로그 0개). 성공 기록은 열지 않는다.
   */
  private void showHistoryDetail(final UpdateHistory.Record rec, final String timeText) {
    if (!alive() || rec == null || rec.ok) return;
    final String title = UpdateHistory.detailTitle(rec);
    final String message = UpdateHistory.detailMessage(rec, timeText);
    showGlassDialog(title, message, "복사", "닫기", () -> {
      if (copyToClipboard(message)) toast("실패 상세를 복사했습니다");
      else toast("실패 상세를 복사하지 못했습니다");
    }, null, false);
  }

  /**
   * v0.1.32: 공유 "ui" 저장소의 아코디언 open.* 와 help.* 키 중 허용 목록 밖의 고아 키와 Boolean이
   * 아닌 손상 키만 지운다(AccordionPrefs). 테마·유리 투명도·독·언어·업데이트 pref는 건드리지 않는다.
   */
  private void cleanOrphanAccordionPrefs() {
    try {
      SharedPreferences p = getSharedPreferences(GlassOpacity.PREFS, Context.MODE_PRIVATE);
      List<String> stale = AccordionPrefs.staleKeys(p.getAll());
      if (stale.isEmpty()) return;
      SharedPreferences.Editor ed = p.edit();
      for (String k : stale) ed.remove(k);
      ed.apply();
    } catch (RuntimeException ignored) {
    }
  }

  /**
   * v0.1.41(PayCal v0.6.8 · PadGuard v0.3.14 파리티): 시작 시 기억해 둔 확인·다운로드 기록 필터
   * ({@code update_history_filter} / {@code download_history_filter}) 정리.
   * 문자열이 아니거나 모르는 값·길이 초과는 지우고, 앞뒤 공백이 붙은 유효 키({@code " http5xx "})는
   * 정확한 키로 한 번만 이전한다. v0.1.40까지 update prefs에 있던 옛 {@code download_filter} 값은
   * 한 번만 옮기고 지운다(ui pref에 이미 값이 있으면 ui pref가 이긴다).
   */
  private void cleanUpdateFilterPrefs() {
    try {
      SharedPreferences p = getSharedPreferences(GlassOpacity.PREFS, Context.MODE_PRIVATE);
      Map<String, ?> all = p.getAll();
      if (all == null) all = Collections.emptyMap();
      SharedPreferences.Editor ed = p.edit();
      boolean write = false;
      String[] keys = {KEY_UPDATE_HISTORY_FILTER, KEY_DOWNLOAD_HISTORY_FILTER};
      for (String key : keys) {
        if (!all.containsKey(key)) continue;
        Object raw = all.get(key);
        String valid = KEY_UPDATE_HISTORY_FILTER.equals(key)
            ? UpdateHistory.migrateStoredFilter(raw) : DownloadHistory.migrateStoredFilter(raw);
        if (valid.isEmpty()) {
          ed.remove(key);
          write = true;
        } else if (!valid.equals(raw)) {
          ed.putString(key, valid);
          write = true;
        }
      }
      // v0.1.41 감사: ui pref이 없거나 손상 값이어서 지운 경우에만 옛 download_filter를 이전한다
      // (스냅샷 all에 키가 있었다고 유효하다고 보면 손상 ui pref 뒤의 멀쩡한 옛 선택을 잃는다).
      final String uiDownload = all.containsKey(KEY_DOWNLOAD_HISTORY_FILTER)
          ? DownloadHistory.migrateStoredFilter(all.get(KEY_DOWNLOAD_HISTORY_FILTER)) : "";
      // v0.1.41: v0.1.40까지 update prefs의 download_filter — ui prefs download_history_filter로 1회 이전.
      try {
        SharedPreferences legacy = getSharedPreferences(UpdateCenter.PREFS, Context.MODE_PRIVATE);
        Map<String, ?> old = legacy.getAll();
        if (old != null && old.containsKey(UpdateCenter.KEY_DOWNLOAD_FILTER)) {
          String valid = DownloadHistory.migrateStoredFilter(old.get(UpdateCenter.KEY_DOWNLOAD_FILTER));
          if (!valid.isEmpty() && uiDownload.isEmpty()) {
            ed.putString(KEY_DOWNLOAD_HISTORY_FILTER, valid);
            write = true;
          }
          legacy.edit().remove(UpdateCenter.KEY_DOWNLOAD_FILTER).apply();
        }
      } catch (RuntimeException ignored) {
      }
      if (write) ed.apply();
    } catch (RuntimeException ignored) {
    }
  }

  /** v0.1.41: 선택한 기록 필터를 ui prefs에 저장한다 — 앱을 다시 열어도 고른 칩이 유지된다. */
  private void saveHistoryFilter(String prefKey, String filter) {
    try {
      getSharedPreferences(GlassOpacity.PREFS, Context.MODE_PRIVATE)
          .edit().putString(prefKey, filter).apply();
    } catch (RuntimeException ignored) {
    }
  }

  /**
   * v0.1.41(PayCal v0.6.8 · PadGuard v0.3.14 파리티): 화면이 재생성됐을 때 [되돌리기] 확인 창이 떠
   * 있었으면 1회용 보관분이 아직 쓸 수 있을 때만 같은 확인 창을 다시 띄운다. 보관분이 이미 쓰였거나
   * 그사이 새 기록이 들어왔으면 아무것도 띄우지 않는다.
   */
  private void restoreUndoDialogAfterRecreate() {
    final String kind = undoDialogKind;
    undoDialogKind = "";
    if ("check".equals(kind)) {
      final int count = UpdateCenter.undoableCheckCount(this);
      if (count <= 0) return;
      showUndoClearCheckDialog(count);
    } else if ("download".equals(kind)) {
      final int count = UpdateCenter.undoableDownloadCount(this);
      if (count <= 0) return;
      showUndoClearDownloadDialog(count);
    }
  }

  /**
   * v0.1.27 감사: 원격·예외에서 온 업데이트 오류 문구를 화면·TalkBack·토스트에 보여 주기 전에
   * 정제한다(ANSI/제어·양방향 문자 제거, 공백 접기, 120자 서로게이트 안전 상한). 빈 값이면
   * "알 수 없는 오류".
   */
  private String cleanUpdateError(String raw) {
    String s = UpdateHistory.sanitizeError(raw);
    return s.isEmpty() ? "알 수 없는 오류" : s;
  }

  /**
   * v0.1.26: [기록 비우기] — 저장된 확인 기록만 지우는 확인 창(기존 공용 다이얼로그, 새 다이얼로그 0개).
   */
  private void confirmClearCheckHistory() {
    final int count = UpdateCenter.checkHistory(this).size();
    if (count <= 0) return;
    showGlassDialog("확인 기록을 비울까요?",
        "최근 업데이트 확인 기록 " + count + "건을 지웁니다. 마지막 확인 결과와 받아 둔 업데이트는 그대로 남습니다.",
        "비우기", "취소", () -> {
          UpdateCenter.clearCheckHistory(this);
          // v0.1.28: 기록을 비우면 필터도 전체로 돌아간다(실패/성공 필터가 남아 빈 목록을 가리지 않게).
          historyFilter = UpdateHistory.FILTER_ALL;
          // v0.1.32: 기록을 비우면 접이식 펼침 상태도 지운다(다음 기록은 접힌 채로 시작).
          // v0.1.41(PayCal v0.6.8 패리티): remembered check filter pref도 전체로 되돌린다.
          try {
            getSharedPreferences(GlassOpacity.PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_UPDATE_HISTORY_FILTER, UpdateHistory.FILTER_ALL)
                .remove(KEY_HISTORY_OPEN).apply();
          } catch (RuntimeException ignored) {
          }
          toast("업데이트 확인 기록을 비웠습니다");
          render();
          // v0.1.40(PayCal v0.6.7 · PadCTS v1.3.22 파리티): 지운 직후 1회 [되돌리기] 확인 창.
          showUndoClearCheckDialog(count);
        }, null, false);
  }

  /**
   * v0.1.40(PayCal v0.6.7 · PadCTS v1.3.22 파리티): 확인 기록을 비운 직후 한 번만 [되돌리기]로 되돌릴
   * 수 있는 확인 창 — 보관은 UpdateCenter의 정적 volatile이라 회전·재생성 뒤에도 남는다.
   */
  private void showUndoClearCheckDialog(final int cleared) {
    if (!alive() || cleared <= 0) return;
    // v0.1.41(PayCal v0.6.8 · PadGuard v0.3.14 파리티): 닫히면(버튼·뒤로·바깥 탭·교체) undoDialogKind를
    // 비우고, 화면이 재생성되면 instance state로 이 종류를 저장해 restoreUndoDialogAfterRecreate가 다시 띄운다.
    dialogDismissHook = () -> undoDialogKind = "";
    showGlassDialog(UpdateHistory.clearUndoTitle(), UpdateHistory.clearUndoBody(cleared),
        "되돌리기", "닫기", () -> {
          int restored = UpdateCenter.undoClearCheckHistory(this);
          toast(restored > 0 ? UpdateHistory.undoDoneToast(restored) : UpdateHistory.undoNoneToast());
          render();
        }, null, false);
    undoDialogKind = "check";
  }

  /**
   * v0.1.33: [받기 이력 비우기] — 저장된 다운로드 기록과 필터만 지우는 확인 창(기존 공용 다이얼로그,
   * 새 다이얼로그 0개). 받아 둔 업데이트와 확인 기록은 그대로 남는다.
   */
  private void confirmClearDownloadHistory() {
    final int count = UpdateCenter.downloadHistory(this).size();
    if (count <= 0) return;
    showGlassDialog("받기 이력을 비울까요?",
        "최근 다운로드 기록 " + count + "건을 지웁니다. 받아 둔 업데이트는 그대로 남습니다.",
        "비우기", "취소", () -> {
          UpdateCenter.clearDownloadHistory(this);
          downloadFilter = DownloadHistory.FILTER_ALL;
          // v0.1.40: 기록을 비우면 받기 기록 접이식 펼침 상태도 지운다(다음 기록은 접힌 채로 시작).
          // v0.1.41(PayCal v0.6.8 · PadGuard v0.3.14 파리티): remembered download filter pref도 전체로 되돌린다.
          try {
            getSharedPreferences(GlassOpacity.PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_DOWNLOAD_HISTORY_FILTER, DownloadHistory.FILTER_ALL)
                .remove(KEY_DOWNLOAD_HISTORY_OPEN).apply();
          } catch (RuntimeException ignored) {
          }
          toast("받기 이력을 비웠습니다");
          render();
          // v0.1.40(PayCal v0.6.7 · PadCTS v1.3.22 파리티): 지운 직후 1회 [되돌리기] 확인 창.
          showUndoClearDownloadDialog(count);
        }, null, false);
  }

  /**
   * v0.1.40(PayCal v0.6.7 · PadCTS v1.3.22 파리티): 받기 기록을 비운 직후 한 번만 [되돌리기]로 되돌릴 수
   * 있는 확인 창.
   */
  private void showUndoClearDownloadDialog(final int cleared) {
    if (!alive() || cleared <= 0) return;
    // v0.1.41(PayCal v0.6.8 · PadGuard v0.3.14 파리티): 닫히면 undoDialogKind를 비우고, 재생성되면
    // 저장한 종류로 restoreUndoDialogAfterRecreate가 보관분이 남아 있을 때만 다시 띄운다.
    dialogDismissHook = () -> undoDialogKind = "";
    showGlassDialog(DownloadHistory.clearUndoTitle(), DownloadHistory.clearUndoBody(cleared),
        "되돌리기", "닫기", () -> {
          int restored = UpdateCenter.undoClearDownloadHistory(this);
          toast(restored > 0 ? UpdateHistory.undoDoneToast(restored) : UpdateHistory.undoNoneToast());
          render();
        }, null, false);
    undoDialogKind = "download";
  }

  /** v0.1.26: 확인 기록 3줄용 짧은 시각(MM-dd HH:mm) — 360dp·1.15×에서 줄을 길게 늘리지 않는다. */
  private String formatHistoryTime(long ms) {
    try {
      long t = Math.min(BackupStamp.MAX_AT_MS, Math.max(0L, ms));
      return new SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(new Date(t));
    } catch (RuntimeException e) {
      return String.valueOf(ms);
    }
  }

  private String formatCheckTime(long ms) {
    try {
      return DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(new Date(ms));
    } catch (RuntimeException e) {
      return String.valueOf(ms);
    }
  }

  private void maybeAutoUpdateCheck() {
    if (updateBusy || updateChecking) return;
    if (!UpdatePopup.shouldCheckOnLaunch(
        UpdateCenter.popupEnabled(this), UpdateCenter.lastCheckedMs(this), UpdateCenter.lastCheckOk(this), System.currentTimeMillis())) return;
    UpdateCenter.checkQuiet(this, (ok, release, newer, error) -> {
      if (!alive()) return;
      if (!ok || release == null) return;
      // v0.1.26: 조용한 자동 확인이 성공하면 이전에 실패해서 남아 있던 오류 문구를 지운다.
      if (updateNoticeError && updateNotice != null && updateNotice.startsWith("업데이트 확인 실패")) {
        updateNotice = null;
        updateNoticeError = false;
      }
      if (TAB_SETTINGS.equals(tab)) render();
      if (UpdateCenter.popupEnabled(this)
          && UpdatePopup.shouldShowDialog(ok, newer, UpdateCenter.isSnoozed(this, release.version))) {
        showUpdateDialog(release);
      }
    });
  }

  private void onUpdateCheckClick() {
    // v0.1.29 연타 가드: busy 플래그를 렌더보다 먼저 세워 연속 탭이 확인을 두 번 시작하지 않는다.
    if (updateBusy || updateChecking) return;
    lastUpdateAction = "check";
    updateChecking = true;
    updateBusy = true;
    updateBusyText = "업데이트 확인 중…";
    updateNotice = null;
    updateNoticeError = false;
    render();
    UpdateCenter.check(this, (ok, release, newer, error) -> {
      if (!alive()) return;
      updateChecking = false;
      updateBusy = false;
      updateBusyText = "";
      if (!ok) {
        updateNotice = "업데이트 확인 실패: " + cleanUpdateError(error);
        updateNoticeError = true;
        render();
      } else if (newer && release != null) {
        render();
        showUpdateDialog(release);
      } else {
        updateNotice = "최신 버전입니다 (v" + UpdateCenter.currentVersion(this) + ")";
        updateNoticeError = false;
        render();
      }
    });
  }

  private void onUpdateInstallClick() {
    // v0.1.29 연타 가드: 확인·내려받기가 진행 중이면 두 번째 탭을 무시한다.
    if (updateBusy || updateChecking) return;
    lastUpdateAction = "install";
    String pending = UpdateCenter.pendingApk(this);
    if (!pending.isEmpty()) {
      launchPendingInstall();
      return;
    }
    // v0.1.34: 재확인·내려받기 경로는 [다시 받기]와 공유한다(checkThenDownload).
    checkThenDownload();
  }

  /**
   * v0.1.34 (PadCTS v1.3.15 · SmoothOS v0.5.4 패리티): 실패한 받기 이력 줄의 상세 다이얼로그 —
   * 시각 · 소요 ms, 결과와 분류, 토큰을 가린 전체 사유(최대 200자), 다음 행동을 기존 공용 다이얼로그로
   * 보여 준다. 다시 받을 수 있는 실패이고 새 버전이 아직 남아 있으며 받기·확인이 진행 중이 아니면
   * [다시 받기]/[닫기](세로 버튼 줄)를, 아니면 확인 기록 상세처럼 [복사]/[닫기]를 둔다(새 다이얼로그 0개).
   */
  private void showDownloadHistoryDetail(final DownloadHistory.Record rec, final String timeText) {
    if (!alive() || rec == null) return;
    final String pendingName = UpdateCenter.pendingApk(this);
    final boolean hasPending = !pendingName.isEmpty();
    if (!DownloadHistory.detailOpenable(rec, hasPending)) return;
    final String pendingShaNow = hasPending ? UpdateCenter.pendingSha(this) : "";
    final long pendingSizeNow = hasPending ? UpdateCenter.pendingSizeBytes(this, pendingName) : 0L;
    // v0.1.38 (PadGuard v0.3.11 · PadCTS v1.3.20 파리티): 대기 APK 서명 지문·상태를 SignerCache에서 한 번에
    // 읽어 성공 상세·복사 본문에 붙인다.
    final AppUpdater.SignerCache.Entry signerEntry = hasPending
        ? UpdateCenter.pendingSignerInfo(this, pendingName)
        : new AppUpdater.SignerCache.Entry("", UpdateCenter.SIGNER_UNKNOWN);
    final String pendingFpNow = signerEntry.fingerprint;
    final int pendingSignerNow = signerEntry.state;
    final String title = DownloadHistory.detailTitle(rec);
    // v0.1.42(PadRemote v0.1.41 · PadGuard v0.3.15 파리티): 성공 상세에 대기 APK 정보 줄과 설치 전
    // 사전 안내(minSdk/동일 versionCode)를 서명 키 줄 아래에 덧붙인다.
    final String detailMetaInfo;
    final String detailCompat;
    if (hasPending) {
      AppUpdater.PendingMeta pmeta = UpdateCenter.pendingMeta(this, pendingName);
      detailMetaInfo =
          pmeta == null ? "" : DownloadHistory.pendingMetaInfoLine(pmeta.versionCode, pmeta.minSdk);
      detailCompat =
          pmeta == null
              ? "" : DownloadHistory.pendingCompatNotice(
                  pmeta.minSdk, pmeta.versionCode, Build.VERSION.SDK_INT,
                  UpdateCenter.installedVersionCode(this));
    } else {
      detailMetaInfo = "";
      detailCompat = "";
    }
    final String message =
        DownloadHistory.detailMessage(rec, timeText, pendingName, pendingSizeNow, pendingShaNow,
            pendingFpNow, pendingSignerNow, detailMetaInfo, detailCompat);
    if (message.isEmpty()) return;
    final boolean okRecord = rec.ok();
    final Runnable copyDetail = () -> copyDownloadDetail(message, okRecord);
    if (okRecord) {
      // v0.1.36 (PayCal v0.6.1 · PadCTS v1.3.17 파리티): 대기 APK 가 남아 있는 성공 상세 —
      // [복사] · [닫기] · [파일 지우기] 세로 버튼 줄.
      showGlassDialog(title, message, "파일 지우기", "닫기", this::deletePendingApkFromDetail, null, true,
          "복사", copyDetail);
      return;
    }
    // v0.1.38 (PadCTS v1.3.19 · PadGuard v0.3.11 파리티): [다시 받기]는 가장 최근 실패 기록에만 붙인다 —
    // 지난 실패는 읽기 전용([복사]·[닫기])이다.
    final boolean canRetry = DownloadHistory.isNewestFailure(rec, UpdateCenter.downloadHistory(this))
        && DownloadHistory.retryable(rec) && UpdateCenter.available(this)
        && !updateBusy && !updateChecking;
    if (canRetry) {
      // v0.1.35 (PadCTS v1.3.16 · PadRemote v0.1.33 패리티): 다시 받을 수 있는 실패에도 [복사]를
      // 함께 둔다(중립 [복사] · [닫기] · 주요 [다시 받기] 세로 버튼 줄, 360dp·1.15×에서 줄바꿈 없음).
      showGlassDialog(title, message, "다시 받기", "닫기", this::startRedownload, null, true,
          "복사", copyDetail);
    } else {
      showGlassDialog(title, message, "복사", "닫기", copyDetail, null, false, null, null);
    }
  }

  /**
   * v0.1.35 (PadCTS v1.3.16 · PadRemote v0.1.33 패리티): 실패한 받기 상세 본문(토큰 가림)을
   * 상세 창의 [복사] 나 실패 줄 롱프레스로 클립보드에 넣는다. 빈 값은 아무것도 복사하지 않고
   * 복사할 내용이 없다고 정직하게 알리며, 클립보드가 거절하면 실패 토스트를 보여 준다.
   */
  /** v0.1.37 (PayCal v0.6.3 · PadCTS v1.3.18 파리티): [파일 지우기] 확인 창 — 파일명·십진 크기·
   * SHA-256 앞 12자를 보여 주고 한 번 더 묻는다(오조작 방지 · 기존 공용 다이얼로그, 새 다이얼로그 0개). */
  private void confirmDeletePendingApk() {
    if (!alive()) return;
    if (UpdateCenter.isDownloadInFlight()) {
      toast("다운로드 중에는 받아 둔 파일을 지울 수 없습니다");
      return;
    }
    final String pendingName = UpdateCenter.pendingApk(this);
    if (pendingName.isEmpty()) {
      deletePendingApkNow();
      return;
    }
    final String body = DownloadHistory.deleteConfirmBody(pendingName,
        UpdateCenter.pendingSizeBytes(this, pendingName), UpdateCenter.verifiedPendingSha(this));
    if (body.isEmpty()) {
      deletePendingApkNow();
      return;
    }
    showGlassDialog(DownloadHistory.DELETE_CONFIRM_TITLE, body, "지우기", "취소",
        this::deletePendingApkNow, null, false);
  }

  /** v0.1.36: 대기 APK 카드의 [파일 지우기] / 성공 상세의 [파일 지우기] — 같은 확인 창을 먼저 연다. */
  private void deletePendingApkFromCard() {
    confirmDeletePendingApk();
  }

  private void deletePendingApkFromDetail() {
    confirmDeletePendingApk();
  }

  /**
   * v0.1.36 (PayCal v0.6.1 · PadCTS v1.3.17 파리티): 받아 둔 업데이트 파일을 지운다 —
   * 내려받기 중이면 거부하고, 성공·실패를 정직한 토스트로 알린 뒤 다시 그린다.
   */
  private void deletePendingApkNow() {
    int result = UpdateCenter.deletePendingApk(this);
    if (result == UpdateCenter.DELETE_BUSY) {
      toast("다운로드 중에는 받아 둔 파일을 지울 수 없습니다");
      return;
    }
    if (result == UpdateCenter.DELETE_OK) {
      updateNotice = null;
      updateNoticeError = false;
      toast("받아 둔 업데이트 파일을 지웠습니다");
    } else {
      toast("받아 둔 업데이트 파일을 지우지 못했습니다");
    }
    if (alive()) render();
  }

  /**
   * v0.1.42(v0.1.41 후보 3 — 원탭 정리): 오래된 {@code .idsig}·{@code .part} 잔존을 지운다.
   * 내려받기 중에는 시작·삭제 경합을 막기 위해 거부하고(버튼도 비활성), 결과를 토스트로 알린 뒤
   * 다시 그린다. 디렉터리가 링크이거나 링크·디렉터리 항목은 NOFOLLOW·디렉터리 안전 규칙으로 건드리지 않는다.
   */
  private void cleanStaleUpdateFiles() {
    if (!alive()) return;
    final String pendingNow = UpdateCenter.pendingApk(this);
    UpdateStorage.CleanResult res = UpdateCenter.cleanStaleUpdateFiles(this, pendingNow);
    if (res == null) {
      toast("다운로드 중에는 정리할 수 없습니다");
      return;
    }
    toast(UpdateStorage.cleanToast(res.removedCount, res.freedBytes, res.failedCount));
    render();
  }

  private void copyDownloadDetail(String text) {
    copyDownloadDetail(text, false);
  }

  /** v0.1.36: 성공 상세 복사에는 "받기 상세" 토스트를 쓴다(실패는 "받기 실패 상세"). */
  private void copyDownloadDetail(String text, boolean okRecord) {
    if (text == null || text.trim().isEmpty()) {
      toast("복사할 내용이 없어요.");
      return;
    }
    boolean copied = copyToClipboard(text);
    if (okRecord) {
      toast(copied ? "받기 상세를 복사했습니다" : "받기 상세를 복사하지 못했습니다");
    } else {
      toast(copied ? "받기 실패 상세를 복사했습니다" : "받기 실패 상세를 복사하지 못했습니다");
    }
  }

  /**
   * v0.1.34: [다시 받기] — 실패한 받기 이력 상세 다이얼로그에서 같은 릴리스를 다시 확인해 내려받는다.
   * [업데이트 설치]와 같은 재확인 경로를 쓰되 대기 APK 바로가기는 건너뛰어, 실패한 시도를 실제로
   * 다시 받는다. 확인·내려받기가 이미 진행 중이면 아무 일도 하지 않는다.
   */
  private void startRedownload() {
    if (!alive() || updateBusy || updateChecking) return;
    lastUpdateAction = "install";
    checkThenDownload();
  }

  /**
   * v0.1.34: 최신 릴리스를 다시 확인하고 새 버전이면 내려받기를 시작한다([업데이트 설치] · [다시 받기]
   * 공용). 확인에 실패하면 [다시 시도]로 이 동작을 다시 실행할 수 있게 lastUpdateAction은 호출부가 정한다.
   */
  private void checkThenDownload() {
    updateChecking = true;
    updateBusy = true;
    updateBusyText = "업데이트 확인 중…";
    updateNotice = null;
    updateNoticeError = false;
    render();
    UpdateCenter.check(this, (ok, release, newer, error) -> {
      if (!alive()) return;
      updateChecking = false;
      updateBusy = false;
      updateBusyText = "";
      if (!ok || release == null) {
        updateNotice = "업데이트 확인 실패: " + cleanUpdateError(error);
        updateNoticeError = true;
        render();
      } else if (newer) {
        startUpdateDownload(release);
      } else {
        updateNotice = "최신 버전입니다 (v" + UpdateCenter.currentVersion(this) + ")";
        updateNoticeError = false;
        render();
      }
    });
  }

  /** v0.1.11: [다시 시도] — 마지막으로 실패한 업데이트 동작(확인 또는 설치·내려받기)을 다시 실행한다. */
  private void onUpdateRetryClick() {
    if (updateBusy || updateChecking) return;
    if ("install".equals(lastUpdateAction)) onUpdateInstallClick();
    else onUpdateCheckClick();
  }

  private void showUpdateDialog(final AppUpdater.ReleaseInfo release) {
    if (!alive() || release == null) return;
    String cur = "v" + UpdateCenter.currentVersion(this);
    String newer = "v" + release.version;
    String msg = "현재 " + cur + " → 새 버전 " + newer + "이 있습니다.";
    // v0.1.12: 릴리스 노트 요약을 지금 화면의 스크롤 영역에 보이는 만큼만 자른다(360×640dp 폰 ≈ 300자,
    // 가로 태블릿 480자 상한) — 예전 700자는 글자가 커지면 스크롤을 한참 내려야 끝을 볼 수 있었다.
    Configuration cfg = getResources().getConfiguration();
    int limit = UiScale.popupSummaryLimit(cfg.screenWidthDp, cfg.screenHeightDp, cfg.fontScale);
    String summary = AppUpdater.summarizeBody(release.body, limit);
    if (!summary.isEmpty()) msg = msg + "\n\n" + summary;
    // v0.1.42(PadRemote v0.1.41 · PadGuard v0.3.15 파리티): 받아 둔 APK가 바로 이 릴리스이면 팝업에도
    // 대기 APK 정보(versionCode · minSdk)와 설치 전 사전 안내를 붙인다.
    // v0.1.43(SmoothOS v0.6.4 · v0.6.5 파리티): 그 대기 파일이 설치 차단(서명 불일치·다운그레이드·패키지·
    // minSdk 초과·같은 versionCode)이면 [업데이트] 대신 비활성 [설치할 수 없어요]와 [파일 지우기] 바로가기
    // (카드와 같은 확인 창)를 둔다. 판정은 대기 파일 자신의 메타·설치 필드로 한다.
    final String pendingName = UpdateCenter.pendingApk(this);
    String pendingBlock = InstallCheck.OK;
    String pendingNotice = "";
    if (!pendingName.isEmpty()) {
      AppUpdater.PendingMeta pmeta = UpdateCenter.pendingMeta(this, pendingName);
      if (pmeta != null) {
        String notice =
            DownloadHistory.pendingCompatNotice(
                pmeta.minSdk, pmeta.versionCode, Build.VERSION.SDK_INT,
                UpdateCenter.installedVersionCode(this));
        pendingNotice = notice;
        if (!pmeta.versionName.isEmpty()
            && AppUpdater.normalizeVersion(pmeta.versionName)
                .equals(AppUpdater.normalizeVersion(release.version))) {
          String metaInfo = DownloadHistory.pendingMetaInfoLine(pmeta.versionCode, pmeta.minSdk);
          if (!metaInfo.isEmpty()) msg = msg + "\n\n" + metaInfo;
          if (!notice.isEmpty()) msg = msg + "\n" + notice;
          pendingBlock = pendingInstallBlockState(pendingName);
          if (InstallCheck.isBlocked(pendingBlock)) {
            String blockedBody = InstallCheck.blockedBody(pendingBlock, pendingNotice);
            if (!notice.isEmpty() && blockedBody.equals(notice.trim())) {
              // 사전 안내 줄이 이미 사유를 말하므로 [파일 지우기] 안내만 덧붙인다(중복 방지).
              msg = msg + "\n" + InstallCheck.DELETE_HINT;
            } else {
              msg = msg + "\n\n" + InstallCheck.blockedCalloutBody(pendingBlock, pendingNotice);
            }
          }
        }
      }
    }
    if (InstallCheck.isBlocked(pendingBlock)) {
      showGlassDialogFull("업데이트 " + newer, msg, InstallCheck.blockedCta(), "나중에", null,
          () -> UpdateCenter.snoozeVersion(this, release.version), true,
          new String[] {"파일 지우기"}, new Runnable[] {this::confirmDeletePendingApk}, null, true);
    } else {
      showGlassDialog("업데이트 " + newer, msg, "업데이트", "나중에",
          () -> startUpdateDownload(release), () -> UpdateCenter.snoozeVersion(this, release.version), false);
    }
  }

  private void handleAdoptedCheckResult(boolean ok, AppUpdater.ReleaseInfo release, boolean newer, String error) {
    if (!alive()) return;
    updateChecking = false;
    updateBusy = false;
    updateBusyText = "";
    // v0.1.26: 재실행으로 넘겨받은 확인이 성공하면 재실행 전에 남아 있던 실패 문구를 지운다.
    updateNotice = null;
    updateNoticeError = false;
    if (!ok) {
      updateNotice = "업데이트 확인 실패: " + cleanUpdateError(error);
      updateNoticeError = true;
      render();
    } else if (newer && release != null) {
      render();
      showUpdateDialog(release);
    } else {
      updateNotice = "최신 버전입니다 (v" + UpdateCenter.currentVersion(this) + ")";
      updateNoticeError = false;
      render();
    }
  }

  private void startUpdateDownload(final AppUpdater.ReleaseInfo release) {
    if (updateBusy) return;
    updateBusy = true;
    updateBusyText = "업데이트 내려받는 중…";
    updateNotice = null;
    updateNoticeError = false;
    // v0.1.33 audit (PadCTS v1.3.14 패리티): 내려받기 비행을 먼저 시작하고 그다음에 그린다 —
    // render()를 먼저 부르면 첫 렌더 시점에 isDownloadInFlight()가 아직 false라 [다운로드 취소]와
    // 진행 막대가 다음 재렌더 전까지 보이지 않았다.
    UpdateCenter.downloadAndVerify(this, release, release.version, this::handleUpdateDownloadResult);
    render();
  }

  /**
   * v0.1.31: [다운로드 취소] — 내려받기 작업 스레드를 인터럽트한다. 결과는 평소처럼
   * {@link #handleUpdateDownloadResult}로 메인 스레드에 돌아오며, 취소는 실패가 아니라 중립 안내로 보여 준다.
   */
  private void onUpdateCancelClick() {
    // v0.1.33 audit: 검증까지 끝나 결과를 넘기는 중이면 취소할 수 없다 — false를 받으면 이미 끝난
    // 다운로드를 취소한 척하지 않고 안내만 보여 준다(성공 결과가 오면 설치 화면은 평소대로 열린다).
    if (!UpdateCenter.cancelDownload()) {
      updateNotice = "다운로드가 이미 끝나 취소하지 못했습니다 — 받아 둔 업데이트는 [업데이트 설치]에서 설치할 수 있습니다";
      updateNoticeError = false;
      render();
    }
  }

  private void handleUpdateDownloadResult(boolean ok, String fileName, String sha, String reasonKey, String detail) {
    if (!alive()) return;
    main.removeCallbacks(updateProgressTick);
    updateBusy = false;
    updateBusyText = "";
    // v0.1.33 audit (PadCTS v1.3.14 패리티): 취소를 눌렀지만 이미 검증까지 끝난 성공이면 설치
    // 화면을 자동으로 열지 않고 안내만 보여 준다(받아 둔 APK는 [업데이트 설치]로 남는다).
    final boolean cancelTooLate = UpdateCenter.consumeCancelTooLate();
    if (ok && !UpdateProgress.shouldOpenInstallAfterResult(true, cancelTooLate)) {
      updateNotice = "다운로드가 이미 끝나 취소하지 못했습니다 — 받아 둔 업데이트는 [업데이트 설치]에서 설치할 수 있습니다";
      updateNoticeError = false;
      render();
      return;
    }
    if (!ok) {
      // v0.1.36 (PadCTS v1.3.17 · PayCal v0.6.2 · SmoothOS v0.5.7 파리티): 체크섬 실패를 서로 다른
      // 안내로 보여 준다 — API 다이제스트 불일치 · .sha256 자산 손상 · 받은 파일 체크섬 불일치.
      if ("update_digest_failed".equals(reasonKey) || "digest-disagree".equals(detail)) {
        updateNotice = "API 다이제스트 불일치 — 설치하지 않았습니다";
        updateNoticeError = true;
      } else if (detail != null && detail.startsWith(AppUpdater.SHA_ASSET)) {
        updateNotice = "체크섬 파일이 손상됐습니다 — 설치하지 않았습니다";
        updateNoticeError = true;
      } else if ("update_sha_failed".equals(reasonKey)) {
        updateNotice = "체크섬 불일치 — 설치하지 않았습니다";
        updateNoticeError = true;
      } else if ("interrupted".equals(detail)) {
        // v0.1.31: 사용자가 [다운로드 취소]로 끊은 경우 — 실패 경고·[다시 시도]가 아니라 중립 안내로
        // 보여 준다. 실패한 시도의 .part는 지워졌고 실패한 검사는 없으므로 대기 APK는 그대로 남는다.
        updateNotice = "다운로드를 취소했습니다 — 받아 둔 업데이트는 그대로입니다";
        updateNoticeError = false;
      } else if (AppUpdater.isSpaceFailure(detail)) {
        // v0.1.30: ENOSPC(저장공간 부족)는 재시도하지 않고 바로 멈춘다 — 원문 OS 오류 대신 안내.
        updateNotice = "저장 공간이 부족해 내려받지 못했습니다 — 불필요한 파일을 정리한 뒤 다시 시도하세요";
        updateNoticeError = true;
      } else {
        updateNotice = "다운로드 실패: " + cleanUpdateError(detail);
        updateNoticeError = true;
      }
      render();
      return;
    }
    updateNotice = "SHA-256 검증 완료 — 설치 화면을 엽니다";
    updateNoticeError = false;
    render();
    if (!UpdateCenter.canInstall(this)) {
      UpdateCenter.setWaitingInstallPermission(this, true);
      showInstallPermissionDialog();
    } else {
      launchPendingInstall();
    }
  }

  private void showInstallPermissionDialog() {
    if (!alive()) return;
    showGlassDialog("설치 권한이 필요합니다",
        "'알 수 없는 앱 설치'에서 NextStop을 허용한 뒤 돌아오면 설치가 이어집니다.",
        "설정 열기", "나중에", this::openInstallPermission,
        () -> {
          UpdateCenter.setWaitingInstallPermission(this, false);
          render();
        }, false);
  }

  private void openInstallPermission() {
    UpdateCenter.setWaitingInstallPermission(this, true);
    if (UpdateCenter.openInstallPermissionSettings(this)) {
      updateNotice = "설정에서 NextStop의 설치를 허용해 주세요";
      updateNoticeError = false;
    } else {
      updateNotice = "설정 화면을 열지 못했습니다";
      updateNoticeError = true;
    }
    render();
  }

  private void launchPendingInstall() {
    String pending = UpdateCenter.pendingApk(this);
    if (pending.isEmpty()) {
      updateNotice = "받아 둔 업데이트 APK가 없습니다";
      updateNoticeError = true;
      render();
      return;
    }
    if (UpdateCenter.signerState(this, pending) == UpdateCenter.SIGNER_MISMATCH) {
      updateNotice = "서명 키가 달라 덮어쓰기 설치가 안 됩니다";
      updateNoticeError = true;
      showSignerMismatchDialog();
      return;
    }
    // v0.1.40(PadCTS v1.3.22 · PayCal v0.6.7 · PadGuard v0.3.13 파리티): 설치 직전 호환성 검사가
    // 카드가 이미 읽은 한 번의 아카이브 읽기(InstallArchiveCache)를 공유한다 — 패키지 불일치·
    // 다운그레이드·서명 불일치를 설치 화면 전에 설명하고 막는다.
    // v0.1.43(SmoothOS v0.6.4 파리티): 같은 결정이 minSdk 초과·같은 versionCode 차단도 막는다.
    final String blocked = installCompatibility(pending);
    if (!InstallCheck.OK.equals(blocked)) {
      // v0.1.43 감사: minSdk/동일 versionCode 차단은 그 파일의 사전 안내 문장으로 알린다(예전에는
      // 카드 경고만 있고 설치 화면은 그대로 열렸다). 안내는 검사한 그 파일명으로 다시 읽는다 —
      // 사이에 대기 기록이 지워져도 일반 제목으로 떨어지지 않는다(PadCTS v1.3.26 감사 패리티).
      updateNotice = InstallCheck.blockedBody(blocked, pendingCompatNoticeFor(pending));
      updateNoticeError = true;
      showInstallBlockedDialog(blocked, pending);
      return;
    }
    launchPendingInstallForce();
  }

  /**
   * v0.1.40 · v0.1.43(PadCTS v1.3.22 · PadFont v1.3.19 · SmoothOS v0.6.4 파리티): 실행 중인 앱과 대기 APK의
   * 설치 가능 여부 — 패키지명 · 서명 이력 · 버전 코드({@link InstallCheck#check})에 이어 minSdk가 기기 API보다
   * 높거나 versionCode가 설치본과 같은지({@link InstallCheck#pendingBlock})까지 한 결정으로 판정한다. 아카이브
   * 필드는 {@link UpdateCenter#pendingInstallArchive}의 캐시에서 오며, 모르는 값은 막지 않고 시스템 설치기를
   * 최종 판정으로 둔다.
   */
  private String installCompatibility(String fileName) {
    AppUpdater.InstallArchive install = UpdateCenter.pendingInstallArchive(this, fileName);
    String archivePkg = install == null ? "" : install.packageName;
    String archiveSigners = install == null ? "" : install.signers;
    long archiveCode = install == null ? 0L : install.versionCode;
    String base = InstallCheck.check(
        getPackageName(),
        archivePkg,
        UpdateCenter.installedSignerFingerprints(this),
        archiveSigners,
        UpdateCenter.installedVersionCode(this),
        archiveCode);
    AppUpdater.PendingMeta meta = UpdateCenter.pendingMeta(this, fileName);
    int minSdk = meta == null ? 0 : meta.minSdk;
    long code = archiveCode > 0L ? archiveCode : (meta == null ? 0L : meta.versionCode);
    return InstallCheck.pendingBlock(
        base, minSdk, code, Build.VERSION.SDK_INT, UpdateCenter.installedVersionCode(this));
  }

  /**
   * v0.1.43: 카드·업데이트 팝업이 쓰는 대기 APK 차단 상태 — {@link #installCompatibility(String)}와 같은 한
   * 결정(카드 렌더 앞에서 pendingSignerInfo·pendingMeta가 채운 아카이브 캐시를 그대로 쓴다).
   */
  private String pendingInstallBlockState(String fileName) {
    if (fileName == null || fileName.isEmpty()) return InstallCheck.OK;
    return installCompatibility(fileName);
  }

  /** v0.1.43: 그 파일의 설치 전 호환성 안내(사전 안내) — 메타를 모르거나 정상이면 "". */
  private String pendingCompatNoticeFor(String fileName) {
    AppUpdater.PendingMeta meta =
        fileName == null || fileName.isEmpty() ? null : UpdateCenter.pendingMeta(this, fileName);
    if (meta == null) return "";
    return DownloadHistory.pendingCompatNotice(
        meta.minSdk, meta.versionCode, Build.VERSION.SDK_INT, UpdateCenter.installedVersionCode(this));
  }

  /**
   * v0.1.40: 대기 APK를 이 앱 위에 설치할 수 없는 이유(다운그레이드 · 패키지 · 서명 · minSdk · 같은
   * versionCode)를 설명한다 — v0.1.43: 사유 본문 뒤에 [파일 지우기] 안내를 덧붙이고, 사전 안내는 검사한
   * {@code fileName}의 메타로 만든다(대기 기록이 그사이 지워져도 일반 제목으로 떨어지지 않는다).
   */
  private void showInstallBlockedDialog(final String reason, final String fileName) {
    if (!alive()) return;
    final String body = InstallCheck.blockedCalloutBody(reason, pendingCompatNoticeFor(fileName));
    showGlassDialog(InstallCheck.titleText(), body, "확인", null, null, null, false);
  }

  private void launchPendingInstallForce() {
    String pending = UpdateCenter.pendingApk(this);
    if (pending.isEmpty()) {
      updateNotice = "받아 둔 업데이트 APK가 없습니다";
      updateNoticeError = true;
      render();
      return;
    }
    if (!UpdateCenter.launchInstall(this, pending)) {
      updateNotice = "설치 화면을 열지 못했습니다: " + pending;
      updateNoticeError = true;
      render();
      return;
    }
    updateNotice = "설치 화면을 열었습니다";
    updateNoticeError = false;
    render();
  }

  private void showSignerMismatchDialog() {
    if (!alive()) return;
    showGlassDialog("서명 키가 다릅니다",
        "이전 버전과 서명 키가 다른 APK라서 덮어쓰기 설치가 안 됩니다. 앱 정보에서 제거한 뒤 새로 설치하세요.",
        "앱 정보 열기", "나중에", this::openAppDetails, null, true);
  }

  private void openAppDetails() {
    try {
      Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
      i.setData(Uri.parse("package:" + getPackageName()));
      i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
      startActivity(i);
    } catch (RuntimeException e) {
      updateNotice = "앱 정보 화면을 열지 못했습니다";
      updateNoticeError = true;
      render();
    }
  }

  private void addBusyRow(LinearLayout parent, String text) {
    LinearLayout busyRow = new LinearLayout(this);
    busyRow.setOrientation(LinearLayout.VERTICAL);
    busyRow.setPadding(0, dp(8), 0, dp(8));
    TextView bt = new TextView(this);
    bt.setText(text);
    // v0.1.12: 진행 줄은 14sp · 글꼴 배율 1.2배 상한 — "내려받는 중 100% · 20.0 / 20.0 MB"가 360dp 카드
    // 안쪽 폭(288dp)에서 한 줄에 들어가고, 더 커지면 두 줄로 자연스럽게 줄바꿈된다.
    Views.cappedText(bt, this, Views.BODY, UiScale.BUTTON_MAX_FONT_SCALE);
    bt.setTypeface(Views.medium());
    bt.setTextColor(ink(R.color.op_primary));
    // v0.1.26 TalkBack: 상태 문구를 덮어쓰지 않도록 실제 진행 문구까지 함께 읽는다.
    bt.setContentDescription("업데이트 진행 상태 · " + text);
    // v0.1.34: 진행 줄은 polite live region — 내용 설명이 바뀔 때만 TalkBack이 읽는다. 설명은 틱에서
    // 낭독 구간(10% · 1 MB)과 단계가 바뀔 때만 고쳐지므로 64 KB 단계마다 읽지 않는다.
    bt.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
    busyRow.addView(bt, new LinearLayout.LayoutParams(-1, -2));
    // v0.1.11: 전체 크기를 알면 채워지는 막대, 모르면 미정(흐르는) 막대로 보여 준다.
    // v0.1.33: 막대 상태는 UpdateProgress.barState(활성·총량 있음=퍼센트, 총량 미정=-1, 비활성·취소
    // 중=-2)로 정하고, 결정적 막대는 Views.SliderTrack(단색 트랙 + 단색 채움, 그라데이션 0%)을 쓴다.
    ProgressBar pb = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
    pb.setMax(100);
    pb.setIndeterminate(true);
    pb.setIndeterminateTintList(ColorStateList.valueOf(ink(R.color.op_primary)));
    pb.setProgressTintList(ColorStateList.valueOf(ink(R.color.op_primary)));
    pb.setProgressBackgroundTintList(ColorStateList.valueOf(ink(R.color.op_surface_high)));
    int barState = UpdateProgress.BAR_INDETERMINATE;
    updateAnnounceKey = "";
    if (UpdateCenter.isDownloadInFlight()) {
      UpdateCenter.DownloadProgress first = UpdateCenter.downloadProgressSnapshot();
      barState = first.barState();
      // v0.1.34: 첫 설명은 이미 오늘 진행 문구를 담고 있으니 첫 낭독은 다음 구간(10% · 1 MB)부터.
      updateAnnounceKey = UpdateCenter.downloadAnnounceKey(first);
    }
    // v0.1.33: 진행 막대는 장식용 보조 표시 — TalkBack은 바로 위 진행 줄(contentDescription)만 읽는다.
    pb.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(-1, dp(8));
    plp.setMargins(0, dp(8), 0, 0);
    busyRow.addView(pb, plp);
    applyUpdateProgressBar(pb, barState);
    parent.addView(busyRow, new LinearLayout.LayoutParams(-1, -2));
    updateBusyView = bt;
    updateBusySpinner = pb;
  }

  /**
   * v0.1.33: 진행 막대 한 개에 {@link UpdateProgress#barState} 값을 적용한다 — -2 숨김, -1 미정 흐름,
   * 0..100 결정적 퍼센트(단색 SliderTrack, 그라데이션 0%). 전체 렌더 없이 200ms 틱에서 호출한다.
   */
  private void applyUpdateProgressBar(ProgressBar pb, int state) {
    if (pb == null) return;
    if (state == UpdateProgress.BAR_HIDDEN) {
      pb.setVisibility(View.GONE);
      return;
    }
    pb.setVisibility(View.VISIBLE);
    if (state == UpdateProgress.BAR_INDETERMINATE) {
      pb.setIndeterminate(true);
      return;
    }
    pb.setIndeterminate(false);
    if (!(pb.getProgressDrawable() instanceof Views.SliderTrack)) {
      pb.setProgressDrawable(new Views.SliderTrack(this));
    }
    pb.setProgress(Math.max(0, Math.min(100, state)));
  }

  /** v0.1.11: 업데이트 확인·내려받기 중에는 200ms마다 진행 줄·막대만 가볍게 바꾼다(전체 render 없음). */
  private void scheduleUpdateProgressTick() {
    main.removeCallbacks(updateProgressTick);
    if (resumed && updateBusy) main.postDelayed(updateProgressTick, 200L);
  }

  private final Runnable updateProgressTick = new Runnable() {
    @Override
    public void run() {
      if (!resumed || !alive() || !updateBusy) return;
      if (updateBusyView != null) {
        // v0.1.33: 진행 상황을 한 번에 읽은 불변 스냅샷으로 문구·막대를 함께 갱신한다(찢어진
        // 100% / 0% 표시 방지). 막대 상태는 UpdateProgress.barState 하나로 정한다.
        UpdateCenter.DownloadProgress p = UpdateCenter.downloadProgressSnapshot();
        if (p.active) {
          final String text = UpdateCenter.downloadProgressText(p);
          // v0.1.34: 진행 줄은 polite live region이라 같은 글자를 다시 setText하지 않는다(낭독 중복 방지).
          if (!text.contentEquals(updateBusyView.getText())) updateBusyView.setText(text);
          // v0.1.34: contentDescription은 낭독 구간(10% · 1 MB)이나 단계(취소 중 · 검증 중 · 재시도 번호)가
          // 바뀔 때만 고친다. 보이는 글자는 매 틱 갱신된다.
          final String key = UpdateCenter.downloadAnnounceKey(p);
          if (!key.equals(updateAnnounceKey)) {
            updateAnnounceKey = key;
            updateBusyView.setContentDescription("업데이트 진행 상태 · " + text);
          }
          if (updateBusySpinner != null) applyUpdateProgressBar(updateBusySpinner, p.barState());
        } else {
          final String text = updateBusyText == null || updateBusyText.isEmpty() ? "업데이트 확인 중…" : updateBusyText;
          if (!text.contentEquals(updateBusyView.getText())) {
            updateBusyView.setText(text);
            updateAnnounceKey = "";
            updateBusyView.setContentDescription("업데이트 진행 상태 · " + text);
          }
          if (updateBusySpinner != null) {
            applyUpdateProgressBar(updateBusySpinner, UpdateProgress.BAR_INDETERMINATE);
          }
        }
      }
      main.postDelayed(this, 200L);
    }
  };

  // ---------------------------------------------------------------- dialogs (always opaque)

  private void showInfoDialog(String title, String message) {
    showGlassDialog(title, message, "확인", null, null, null, false);
  }

  private void showGlassDialog(String title, String message, String positiveLabel, String negativeLabel,
      final Runnable onPositive, final Runnable onNegative, final boolean alwaysColumn) {
    showGlassDialog(title, message, positiveLabel, negativeLabel, onPositive, onNegative, alwaysColumn,
        null, null);
  }

  /**
   * v0.1.35 (PadCTS v1.3.16 · SmoothOS v0.5.4 패리티): the same shared dialog with one optional
   * neutral action ({@code extraLabel}) — the failed 받기 상세 dialog's [복사]. In a button column
   * it sits above the negative and primary buttons (복사 · 닫기 · 다시 받기); a null extraLabel
   * keeps every two-button dialog unchanged.
   */
  private void showGlassDialog(String title, String message, String positiveLabel, String negativeLabel,
      final Runnable onPositive, final Runnable onNegative, final boolean alwaysColumn,
      final String extraLabel, final Runnable onExtra) {
    showGlassDialogExtras(title, message, positiveLabel, negativeLabel, onPositive, onNegative, alwaysColumn,
        extraLabel == null ? null : new String[] {extraLabel},
        onExtra == null ? null : new Runnable[] {onExtra});
  }

  /**
   * v0.1.38 (PadCTS v1.3.20 · PayCal v0.6.4 파리티): 같은 공용 다이얼로그에 중립 버튼을 원하는 만큼
   * 둔다 — extraLabels[i]를 누르면 extraActions[i]가 실행된다(버튼 열에서는 음성·주요 버튼 위에 쌓인다).
   * null/빈 배열이면 기존 9인자 호출과 같다.
   */
  private void showGlassDialogExtras(String title, String message, String positiveLabel, String negativeLabel,
      final Runnable onPositive, final Runnable onNegative, final boolean alwaysColumn,
      final String[] extraLabels, final Runnable[] extraActions) {
    showGlassDialogFull(title, message, positiveLabel, negativeLabel, onPositive, onNegative, alwaysColumn,
        extraLabels, extraActions, null, false);
  }

  /**
   * v0.1.43(SmoothOS v0.6.4 · SmoothOS v0.6.5 파리티): 공용 다이얼로그의 전체 옵션 — 추가로
   * {@code extraDescs[i]}가 있으면 그 중립 버튼의 TalkBack contentDescription으로 쓰고(없으면 기본 글자),
   * {@code primaryDisabled}가 참이면 주요 버튼을 비활성("설치할 수 없어요" 흐림 0.45)으로 그린다.
   * 9인자 {@link #showGlassDialogExtras}는 이 메서드에 (null, false)로 위임한다.
   */
  private void showGlassDialogFull(String title, String message, String positiveLabel, String negativeLabel,
      final Runnable onPositive, final Runnable onNegative, final boolean alwaysColumn,
      final String[] extraLabels, final Runnable[] extraActions, final String[] extraDescs,
      final boolean primaryDisabled) {
    if (!alive()) return;
    resetDialogPaletteHooks();
    final Dialog dialog = new Dialog(this);
    dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
    // v0.1.9: 업데이트 릴리스 노트처럼 긴 본문도 높이 상한(85%) 안에서 스크롤되고 [확인]/[나중에]
    // 버튼은 항상 아래에 고정된다.
    DialogBox box = new DialogBox(this);
    trackDialogBackground(box);
    // v0.1.12: 팝업 글자·여백을 컴팩트하게 — 제목 17sp · 본문 14sp · 버튼 14sp/40dp · 패딩 20dp.
    // 예전에는 제목 20sp · 본문 15sp · 버튼 15sp/50dp · 패딩 28dp라 짧은 가로 화면에서 본문이 가려졌다.
    int pad = dp(UiScale.DIALOG_PAD_DP);
    box.setPadding(pad, pad, pad, pad);

    TextView t = new TextView(this);
    t.setText(title);
    sizeDialogText(t, UiScale.DIALOG_TITLE_SP);
    t.setTypeface(Views.medium());
    trackDialogText(t, R.color.op_text);
    box.addView(t);

    LinearLayout body = new LinearLayout(this);
    body.setPadding(0, dp(8), 0, dp(8));
    dialogScrollBody(box, body);
    TextView m = new TextView(this);
    m.setText(message == null ? "" : message);
    sizeDialogText(m, UiScale.DIALOG_BODY_SP);
    trackDialogText(m, R.color.op_text_secondary);
    m.setLineSpacing(0f, 1.18f);
    LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(-1, -2);
    mp.setMargins(0, dp(8), 0, 0);
    body.addView(m, mp);

    boolean twoButtons = negativeLabel != null;
    LinearLayout row = (twoButtons && !alwaysColumn) ? Views.actions(box) : Views.buttonColumn(box);
    if (extraLabels != null) {
      for (int i = 0; i < extraLabels.length; i++) {
        final String label = extraLabels[i];
        if (label == null) continue;
        final Runnable action =
            extraActions != null && i < extraActions.length ? extraActions[i] : null;
        Button eb = dialogButton(row, label, () -> {
          dialog.dismiss();
          if (!alive()) return;
          if (action != null) action.run();
        });
        // v0.1.43: 버튼별 TalkBack 문구 — [기록 요약] 바로가기의 "필터 적용: …" 같은 설명.
        if (extraDescs != null && i < extraDescs.length
            && extraDescs[i] != null && !extraDescs[i].isEmpty()) {
          eb.setContentDescription(extraDescs[i]);
        }
      }
    }
    if (twoButtons) {
      dialogButton(row, negativeLabel, () -> {
        dialog.dismiss();
        if (!alive()) return;
        if (onNegative != null) onNegative.run();
        if (alive()) render();
      });
    }
    if (primaryDisabled) {
      // v0.1.43(SmoothOS v0.6.4 파리티): 차단된 대기 APK의 업데이트 팝업 — 주요 버튼을 비활성
      // "설치할 수 없어요"로 바꿔 설치·내려받기로 이어지지 않게 한다(클릭 경로 없음).
      Button pb = dialogPrimaryButton(row, positiveLabel == null ? "확인" : positiveLabel, () -> {});
      pb.setEnabled(false);
      pb.setAlpha(0.45f);
    } else {
      Button primary = dialogPrimaryButton(row, positiveLabel == null ? "확인" : positiveLabel, () -> {});
      primary.setOnClickListener(v -> {
        dialog.dismiss();
        if (!alive()) return;
        if (onPositive != null) onPositive.run();
      });
    }

    dialog.setContentView(box);
    applyDialogWindow(dialog.getWindow());
    presentDialog(dialog);
  }

  // ---------------------------------------------------------------- addresses

  private List<String> localAddresses() {
    List<String> out = new ArrayList<>();
    try {
      for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces())) {
        if (!ni.isUp() || ni.isLoopback()) continue;
        for (InetAddress a : Collections.list(ni.getInetAddresses())) {
          if (a instanceof Inet4Address && !a.isLoopbackAddress()) {
            String host = a.getHostAddress();
            if (host != null && !out.contains(host)) out.add(host);
          }
        }
      }
    } catch (Exception ignored) {
    }
    if (out.isEmpty()) out.add("127.0.0.1");
    return out;
  }
}
