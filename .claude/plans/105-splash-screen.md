# #105 Splash screen while the app loads

Branch `feature/cmarques/105-splash-screen` (from `develop` at 34e435b, 2026-12-20). Issue #105.

## Status

Simple version built, QA'd (light + dark) and merged 2026-12-20 (PR #118, 8159597). The handover restyle is a
separate Ideas card ("Splash screen: restyle to the design handover", user 2026-12-20) - not part of #105.

## Decisions (user, 2026-12-20)

- Look: the launcher icon centred on the Home surface - `#FFFBFE` light, `#141312` dark (`values-night`),
  icon on its black launcher circle (`windowSplashScreenIconBackgroundColor`). No handover yet.
- Built with `androidx.core:core-splashscreen` 1.0.1 (new dependency, the user's choice) - same splash on
  API 24+.
- The splash follows the phone's light/dark mode, not the app's Theme setting (it shows before settings load).

## Files

`gradle/libs.versions.toml` + `app/build.gradle.kts` (dependency), `res/values/themes.xml`
(`Theme.One.Splash`, post-splash `Theme.One`), `res/values/colors.xml` + `res/values-night/colors.xml`
(`splash_background`), `AndroidManifest.xml` (MainActivity theme), `MainActivity.kt` (`installSplashScreen()`
before `super.onCreate`). No keep-on-screen condition: Sign-in vs Home is known on the first frame
(`AuthViewModel.currentUser` starts from the cached user).

## Gotcha

Android 12+ shows the splash **icon** only when the app is opened from the launcher; `am start` (and
`scripts/emulator.sh`) gives a plain background. To see / screenshot it: home, tap the "One" icon
(`input tap` on its launcher position), screencap ~0.6 s later.

## Checklist

- [x] Outward: retitle, `enhancement`, body + `## Checks` (5 Manual), card In Progress (user OK 2026-12-20)
- [x] Build: dependency, theme, colours, manifest, `installSplashScreen()`
- [x] `./gradlew test lint assembleDebug` green; installed; splash seen from the launcher (`01-splash-light.png`)
- [x] Handover restyle split out to an Ideas card (user, 2026-12-20)
- [x] QA: light + dark from the launcher (`01`, `02`), no crash; signed out + from a notification left to the user (real account)
- [x] Outward (user OK 2026-12-20): commit, push, PR `Closes #105`, /verify, screenshots comment
- [ ] User: Manual steps, CI, review, "merge"

## Next

PR waits on CI (the user reports it), the Manual ticks and "merge".
