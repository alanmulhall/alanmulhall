# Changelog

All notable changes to the Android app are recorded here. This project follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and semantic versioning.

Every entry includes a short "Why" so future readers know the reason behind the
change, not just what happened.

## [Unreleased]

### Changed

- Keep phone gallery controls at the bottom of the safe area so they stay reachable while browsing.

- Increased artwork titles to 14sp with 4dp below to separate them from the details.

### Added

- Added arrows beside the phone gallery counter to make more artwork easier to discover.

- Gallery captions stack year, medium and dimensions below a bold title to match the website.

- Artwork models now read optional dimensions to stay in sync with the gallery API.

### Fixed

- Captions follow the artwork’s left edge so narrow slides and wide slides have consistent spacing.

- Lightbox overlay now renders above the gallery: `MainActivity` emits `GalleryScreen`
  first and `ViewerScreen` last inside a full-screen `Box`. Why: Compose draws later
  siblings on top, so the previous order (viewer emitted before the gallery) composed
  the lightbox underneath the gallery's opaque `Paper` background — tapping an image
  set the viewer state but the overlay was never visible on screen.

### Added

- Test coverage gaps filled: `clampOffset` made `internal` and covered with five
  pure-arithmetic unit tests; `GalleryScreenTest` extended with loading-spinner,
  error-message, no-caption, and tablet-layout assertions; `ViewerScreenTest` extended
  with blank-title content-description fallback test. Why: audit revealed several
  untested branches — the tablet layout path, the no-caption guard, and the pinch-zoom
  clamp function were completely dark.
- `testTag("loading_indicator")` on `CircularProgressIndicator` and
  `testTag("slide_caption")` on the caption `Text` in `GalleryScreen`. Why: allows
  test assertions to target specific composables without fragile text matching.

- `testLogging` so `./gradlew test` prints each test name and its result
  (`passed`/`skipped`/`failed`) as it runs. Why: previously the console showed only
  the task line, making it hard to see which tests actually executed.
- Project scaffolding (AGENTS.md, changelog, decision record) — establish conventions
  before implementation so every future change is tracked with rationale.
- Backlog and implementation plan — record upcoming work and the agreed milestone
  breakdown (stack, design parity with `web/`, API base URL) so implementation can
  proceed without re-deriving decisions. Why: the plan documents the choices made
  with the maintainer, including how the app reaches the deployed Rails API.
- Gradle project scaffold: version catalog (`libs.versions.toml`), AGP 8.13.2 +
  Gradle wrapper 8.14.5, JetBrains Mono bundled in `res/font/`, Material 3 theme
  matching the web palette, adaptive launcher icon, and a `BuildConfigTest` guarding
  the app id/version wiring. Why: a verified base (build + unit test + lint green,
  APK smoke-tested on the Pixel 10 Pro emulator) before feature work; see
  DECISIONS 002 for the toolchain rationale.
- Data layer: `WorkImage` model + `WorkImageDto` mapper, `ImagesRepository` with an
  OkHttp implementation hitting `GET /api/images`, shared `ApiJson` codec, and
  `API_BASE_URL` BuildConfig (defaults to the deployed Railway API, overridable via
  `-Pportfolio.apiBaseUrl`). Why: implements DECISIONS 001; the model mirrors the
  API contract exactly (`title`/`medium` null -> `""`) and the repository hides the
  transport so ViewModels depend only on the interface.
- Gallery screen: `GalleryViewModel` (Loading/Success/Empty/Error state, viewer
  selection) and `GalleryScreen` — header, footer, full-height pager slider with
  swipe navigation, mobile position counter (`01 / 15` style, matching `web/`),
  tablet side arrows (>= 840dp), caption under each work, and empty/error states
  with retry. Why: milestone 3; parity with `web/app/components/WorkSlider.tsx`.
- Viewer screen: `ViewerScreen` overlay with black backdrop, tap-anywhere/close
  button to dismiss, system back handling, and pinch-zoom clamped to 5x.
  Why: milestone 3; parity with `web/app/components/Lightbox.tsx` plus the agreed
  pinch-zoom addition. `web/`'s lightbox has no zoom, so this is a deliberate,
  documented divergence.
- Compose UI tests run as JVM tests via Robolectric instead of on-device
  instrumented tests. Why: DECISIONS 003 — the only installed system image is
  API 37 and Compose 1.8's test framework cannot run there
  (`InputManager.getInstance` removed); Robolectric keeps screen tests fast and
  CI-friendly. `testReleaseUnitTest` is disabled because AGP 8 creates unit-test
  tasks for every build type but the release manifest lacks the ui-test-manifest
  activity.
- Safe-area handling: the gallery root uses `safeDrawingPadding()` so the header,
  counter and footer clear the status bar and camera cutout, and the viewer's
  close button uses `statusBarsPadding()`. Why: with edge-to-edge (enforced on
  Android 15+), the "Alan Mulhall" header was drawn underneath the punch-hole
  camera on the Pixel 10 Pro emulator; the padding keeps the design clear of
  notches and system bars.
