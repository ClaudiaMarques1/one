# Architecture Rules

Invariants this codebase already follows. New code extends these patterns rather than inventing
new ones — cite the reference, don't restate it.

## Layering

All data access is in `backend/database/<section>/` (#143): repository interfaces at the top, `dao/` what reads and writes (Firestore,
DataStore, web, assets), `dto/` the stored models. `backend/database/` never imports a feature or `ui/`. Each feature package
(`auth/ calendar/ dashboard/ diary/ exercise/ meals/ settings/ workout/`) owns its screens, ViewModels and calculations;
cross-feature reuse goes in `ui/`. Inside a feature: overview in `<feature>/frontend/` (+`backend/`), each part in
`<feature>/<part>/{backend,frontend}/` - displayed = frontend, functional/button-driven (VMs, logic) = backend, until #143 step 2.
Reference: `diary/` (`frontend/DiaryScreen.kt` tab bar; `journal/`, `measurements/`, `goals/`); tests mirror it.
`navigation/`, `notifications/` (WorkManager persists the worker class name), `ui/` stay flat.

- **New screens**: three-step registration, always together — `Destination.kt` (add a `data
  object` + list entry) and a `composable(...) { SectionTheme(...) { XScreen() } }` entry in
  `OneNavHost.kt`. Full example: `.claude/skills/android-conventions/SKILL.md`.

## Data Access

Only repositories touch `backend/database/FirebaseModule.kt` (sole Firebase singleton, `auth`/`firestore` `by lazy`; local
settings: `backend/database/settings/dao/DataStoreSettingsRepository.kt`) - except `MainActivity`'s E2E `useEmulators()` (#80).
ViewModels and composables never call Firestore or `FirebaseModule` directly — no `*Screen.kt` or `ui/`
file imports a Firebase class (screens get the signed-in user as `auth/backend/UserProfile`).

- **Reads**: `callbackFlow` + `.addSnapshotListener` + `awaitClose`.
  Reference: `backend/database/workout/dao/FirestoreStrengthRepository.kt:17-39`.
- **Writes**: `suspend fun` + `.await()`. Reference: `backend/database/workout/dao/FirestoreStrengthRepository.kt:41-43`.
- **Models**: all fields defaulted; the repository applies `.copy(id = doc.id)` after
  `toObject()` (model files themselves stay plain data classes). Reference: `FirestoreStrengthRepository.kt:34`
  — same shape in `FirestoreDiaryRepository.kt`, `FirestoreGoalRepository.kt`, `FirestoreWorkoutTemplateRepository.kt`.
- **Repositories**: an interface + `Firestore*` implementation (`StrengthRepository.kt`); ViewModels take the
  interface as a default arg (`= FirestoreStrengthRepository()`), tests pass a `Fake*Repository` (#37).
- **uid lookup**: `FirebaseModule.userCollection(name)` gives `users/{uid}/<name>` (null when signed out) -
  use it, never re-derive the uid in a repository.
- **Atomic multi-write**: `runTransaction` in `FirestoreStrengthRepository.kt:64` (session + template),
  `batch()` in `FirestoreMealsRepository.kt:124`.

## State Ownership

Composables render; ViewModels own state. No Firestore-shaped logic in `@Composable` functions.
ViewModels expose `stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), <empty>)`.
Reference: `diary/journal/backend/DiaryViewModel.kt:24-35` (default-arg repository injection + `stateIn`).
`Color(0x...)` literals live only in `ui/theme/`; screens use `MaterialTheme.colorScheme` roles
(in `SectionTheme`, `primary` is the section accent), else a named val from `ui/theme/Color.kt`.
Dates: `java.time` only (desugaring on for minSdk 24). Store ISO `yyyy-MM-dd` keys (they sort as text); show numeric dates via
`ui/formatDisplayDate` (dd-MM-yyyy). Units (#83): store metric, convert only when showing / typing (`Units.kt`, `ui/LocalUnits`).

## The Error Pattern

Reference: `auth/backend/AuthViewModel.kt:38-39` (`_authError: MutableStateFlow<String?>` exposed as
`authError: StateFlow<String?>`) with mutations in `signInWithEmail`/`signUpWithEmail`
(`:49-54`, `:58-63`) wrapped in `runCatching { }.onFailure { }`. New ViewModels that need error
state follow this shape — field named `_<domain>Error`, `runCatching` around the failable call.
If the call already returns a `Result`, chain `.onFailure { }` on it directly (`signInWithGoogle`).

## Deliberate Non-Goals

No Hilt/Koin, no Room, no multi-module split, no `domain/` layer, no Retrofit. Propose changes
here in a PR description; don't add them unprompted.
