# #104 Help, feedback and About

Branch `feature/cmarques/104-help-feedback-about` (from `develop` at 8159597, 2026-12-20). Issue #104.
Handover: `OneApp-designs/Home/design_handoff_help_feedback/` (README + `Home Redesign.dc.html` 1e, 4a/4d, 5a-5j).

## Status: merged 2026-12-21 (PR #119, 92a3f6e). Notes below are history.

Code done, `./gradlew test lint assembleDebug` green (ContactViewModelTest 6, ReportProblemViewModelTest 6),
installed on the emulator - **nothing committed or pushed yet**. QA pass half done (below). Next:
1. ~~Finish the QA pass~~ - done 2026-12-21 (Checklist). Never tap Send - steps 5-8 are the user's.
2. ~~Redact + README~~ - done 2026-12-21.
3. Ask the user for the outward batch: commit (feat + docs), push, PR `Closes #104`, /verify ticks +
   results comment, screenshots comment.

The app's own Theme setting is Dark (the user's) - 01-09 are dark, 10-12 light (switched back after).

## Decisions (user, 2026-12-20)

- Forms save to Firestore `users/{uid}/supportMessages` (existing owner-only rule, no new dependency).
  Emailing them to the inbox = Ideas card "Email support messages to the team inbox (Cloud Function or
  Trigger Email extension)". The inbox address is never in the app.
- Report a problem's screenshot left out = Ideas card "Report a problem: attach a screenshot (Firebase
  Storage)".
- Outward batch done: issue retitled `feat(support): help, feedback and About screens`, `enhancement`,
  body + `## Checks` (9 Manual steps), the two Ideas cards. Card already In Progress.

## Decisions (mine)

- Screens in `dashboard/support/{frontend,backend}/` next to Support (#102), not the handover's top-level
  `support/` - keeps CLAUDE.md's package list as is.
- Offline: `FirestoreSupportRepository.send` waits up to 4 s for the server, then treats the write as
  queued (Firestore sends it when back online) and shows the sent state - handover "Offline" allows this.
  A quick rejection still throws -> snackbar "Couldn't send..." + Retry, form kept.
- App version from `BuildConfig` (`buildFeatures.buildConfig = true`), shared as `ui/appVersionLabel`
  ("0.1.0 (1)"). Device line built in `ReportProblemScreen` from `Build.MODEL` / `Build.VERSION.RELEASE`.
- Contact us hides the reply switch when the profile has no email.
- Messages capped at 2000 chars in the ViewModels. Rate limiting stays server-side (inbox card).
- `SupportMessage` + `DeviceInfo` added to `src/main/keepRules/rules.keep` (R8).
- Routes: `faq`, `contact`, `report-problem`, `terms`, `privacy` (not `settings/terms` - would clash with
  `settings/{section}`).

## Files

New: `dashboard/support/backend/` (`SupportMessage.kt`, `SupportRepository.kt`, `FirestoreSupportRepository.kt`,
`SupportFormViewModels.kt` - ContactViewModel, ReportProblemViewModel, chip enums), `dashboard/support/frontend/`
(`ComingSoonScreen.kt`, `SupportFormParts.kt`, `ContactScreen.kt`, `ReportProblemScreen.kt`), `ui/AppVersion.kt`,
tests `dashboard/support/backend/` (Fake repo + 2 test classes), `docs/screenshots/104-help-feedback-about/` (4 so far).
Changed: `strings.xml`, `app/build.gradle.kts` (buildConfig), `keepRules/rules.keep`, `navigation/Destination.kt`,
`navigation/OneNavHost.kt`, `dashboard/frontend/ProfileDrawer.kt` (3 rows), `settings/frontend/SettingsScreen.kt` +
`SettingsSections.kt` (`AboutCard`). Some files were converted CRLF -> LF to edit; git normalises, no churn.

## Checklist

- [x] Outward start batch (user OK 2026-12-20)
- [x] Build: backend + tests, screens, drawer rows, About, routes
- [x] `./gradlew test lint assembleDebug` green; installed
- [x] QA pass (finished 2026-12-21, nothing sent): drawer rows, FAQ + Contact us button, Contact us layout,
      Send enabled once typed; Report a problem (Send needs section + text, device-info switch toggles);
      Settings › About (Terms, Privacy, 0.1.0 (1)); Terms + Privacy Coming soon; light mode (10-12), theme
      set back to Dark. Note for the user: a selected chip's check widens it, so chips reflow a row.
- [x] Redact screenshots (01, 03, 04, 10, 13 - name/email painted over), README (01-13)
- [x] Real test send (user OK 2026-12-21): Contact us, Question, reply on, "QA test from Claude for 104 -
      safe to delete" -> "Thanks for writing", no Firestore errors in logcat. Saved to Firestore only - no
      email is sent until the inbox Ideas card is built. The doc is in the user's `supportMessages`.
- [x] Outward (user OK 2026-12-21): commits e1be916 (feat) + c776f31 (docs), pushed, draft PR #119,
      Automated items ticked, /verify + screenshots comments on #104
- [x] CI green; user ticked all Manual steps (2026-12-21); PR #119 ready, card In Review
- [x] Merged 2026-12-21 (PR #119, 92a3f6e); issue closed, card Done

## Also pending

`.claude/plans/105-splash-screen.md` status line still says "PR opened" - #105 merged 2026-12-20 (PR #118,
8159597). Fix it in this branch's docs commit.
