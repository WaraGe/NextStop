# Third-party notices

NextStop is licensed under **GPL-3.0-only** (see `LICENSE`). It reuses and adapts work from the projects below.

## wolfdate25/ember (GPL-3.0-only)

- Source: <https://github.com/wolfdate25/ember>
- License: GNU General Public License v3.0 only
- What NextStop adapts (through the PadFont/PadCTS twin apps' design system):
  - `src/dev/warage/nextstop/Views.java`, `ThemePreference.java`, `ThemeMode.java`,
    `res/values*/colors.xml`, `res/values*/styles.xml`, `res/drawable/op_dialog_background.xml` and the
    `op_ic_*` icons layout — semantic `op_*` palette, rounded cards, status pills, callouts, choice cells,
    glass slider styling.
- Changes in NextStop: pure neutral solid backgrounds (`#F5F6F8` light / `#0E1014` dark, no ambient gradient
  or orb layer), Korean-only accessibility strings, and the next-stop screen composition.

## PadFont / PadCTS (same author, GPL-3.0-only)

- NextStop's Liquid Glass dock and surfaces (`GlassOpacity.java`, `LiquidGlassDrawable.java`, `GlassDock.java`,
  `GlassSliderTrack.java`, `NarrowLayout.java`, `SingleFlight.java`), in-app updater
  (`AppUpdater.java`, `UpdateCenter.java`, `UpdatePopup.java`, `UpdateProvider.java`) and launcher-icon
  switching pattern (`IconChoice.java`, `LauncherIcons.java`) are adapted from the author's PadCTS v1.2.2 /
  PadFont sources, with the repository, package, version and naming changed to NextStop.

## Material Design icons (Apache-2.0)

- `res/drawable/op_ic_*.xml` vector paths follow Google Material Design icons
  (<https://fonts.google.com/icons>), licensed under Apache License 2.0. Tinted at runtime.

## Map / transit data

- Station lists: Korean Wikipedia (CC BY-SA 4.0) station tables of each Busan Metro / Donghae Line /
  Busan–Gimhae LRT / Yangsan Line article; timetable and route facts from public sources listed in
  `docs/SOURCES.md`. Facts themselves are not copyrightable; NextStop's own compiled data files
  (`MetroData.java`, `BusData.java`) are part of this GPL-3.0-only project.
