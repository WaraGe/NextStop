#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-only
# NextStop v0.1.19 — desktop JVM unit tests (pure-Java core, no Android imports).
set -eu

ROOT=$(cd "$(dirname "$0")/.." && pwd)
cd "$ROOT"
JAVAC="${JAVAC:-javac}"
JAVA="${JAVA:-java}"
if ! command -v "$JAVAC" >/dev/null 2>&1 && [ -x /workspace/.cache/toolchain/jdk/bin/javac ]; then
  JAVAC=/workspace/.cache/toolchain/jdk/bin/javac
  JAVA=/workspace/.cache/toolchain/jdk/bin/java
fi

echo "== Compiling pure-Java core =="
rm -rf build/test-classes
mkdir -p build/test-classes
"$JAVAC" -encoding UTF-8 --release 8 -nowarn -d build/test-classes \
  src/dev/warage/nextstop/Palette.java \
  src/dev/warage/nextstop/ThemeMode.java \
  src/dev/warage/nextstop/GlassOpacity.java \
  src/dev/warage/nextstop/GlassSliderTrack.java \
  src/dev/warage/nextstop/NarrowLayout.java \
  src/dev/warage/nextstop/DialogFit.java \
  src/dev/warage/nextstop/UiScale.java \
  src/dev/warage/nextstop/SingleFlight.java \
  src/dev/warage/nextstop/Lang.java \
  src/dev/warage/nextstop/MetroData.java \
  src/dev/warage/nextstop/BusRoute.java \
  src/dev/warage/nextstop/BusData.java \
  src/dev/warage/nextstop/RouteCodec.java \
  src/dev/warage/nextstop/RouteStore.java \
  src/dev/warage/nextstop/RideBook.java \
  src/dev/warage/nextstop/BackupCodec.java \
  src/dev/warage/nextstop/BackupFiles.java \
  src/dev/warage/nextstop/RideCountdown.java \
  src/dev/warage/nextstop/StopEstimate.java \
  src/dev/warage/nextstop/DelayNotice.java \
  src/dev/warage/nextstop/ClockText.java \
  src/dev/warage/nextstop/UrlBuilder.java \
  src/dev/warage/nextstop/QuickFilter.java \
  src/dev/warage/nextstop/TriggerServer.java \
  src/dev/warage/nextstop/MediaPause.java \
  src/dev/warage/nextstop/GpsSupport.java \
  src/dev/warage/nextstop/AlightSettings.java \
  src/dev/warage/nextstop/VibrationChoice.java \
  src/dev/warage/nextstop/IconChoice.java \
  src/dev/warage/nextstop/UpdatePopup.java \
  src/dev/warage/nextstop/AppSummary.java \
  src/dev/warage/nextstop/ShortcutCheck.java \
  src/dev/warage/nextstop/AlertMode.java \
  src/dev/warage/nextstop/AppUpdater.java \
  src/dev/warage/nextstop/SafePrefs.java \
  src/dev/warage/nextstop/CountdownNote.java \
  src/dev/warage/nextstop/CopyNote.java \
  src/dev/warage/nextstop/BackupStamp.java \
  src/dev/warage/nextstop/SettingsGroups.java \
  src/dev/warage/nextstop/DockMotion.java \
  src/dev/warage/nextstop/SecretMask.java \
  src/dev/warage/nextstop/DiagnosticLog.java \
  src/dev/warage/nextstop/UpdateProgress.java \
  src/dev/warage/nextstop/CommuteShortcuts.java \
  src/dev/warage/nextstop/HistoryText.java \
  src/dev/warage/nextstop/BatteryGuide.java \
  src/dev/warage/nextstop/RideAverage.java \
  src/dev/warage/nextstop/ArrivalShare.java \
  src/dev/warage/nextstop/TransferAlert.java \
  src/dev/warage/nextstop/VoiceGuide.java \
  src/dev/warage/nextstop/VoiceRoute.java \
  src/dev/warage/nextstop/AlertFollowUp.java \
  src/dev/warage/nextstop/NumericInput.java \
  src/dev/warage/nextstop/UiSpec.java \
  src/dev/warage/nextstop/LiquidGlassTabBarModel.java \
  src/dev/warage/nextstop/RideRestart.java \
  src/dev/warage/nextstop/TransferLink.java \
  src/dev/warage/nextstop/UpdateHistory.java \
  src/dev/warage/nextstop/DownloadHistory.java \
  src/dev/warage/nextstop/UpdateStorage.java \
  src/dev/warage/nextstop/UndoStash.java \
  src/dev/warage/nextstop/InstallCheck.java \
  src/dev/warage/nextstop/UpdateCheck.java \
  src/dev/warage/nextstop/AccordionPrefs.java \
  tests/dev/warage/nextstop/NextStopTest.java

echo "== Running JVM unit tests =="
"$JAVA" -cp build/test-classes dev.warage.nextstop.NextStopTest
echo ""
echo "ALL TESTS PASSED"
