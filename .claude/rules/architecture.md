# Architecture Rules

Invariants this codebase already follows. New code extends these patterns rather than inventing
new ones — cite the reference, don't restate it.

## Layering

Two top-level parents, `backend/` and `frontend/` (#143), each split by component (`auth/ calendar/ dashboard/ diary/ exercise/
meals/ settings/ workout/`); a component's parts are nested folders (`diary/journal/`). Never a `backend/` or `frontend/` below the top.
- `backend/<component>/`: what works or reacts to a button - ViewModels, calculations, labels they need. Never imports `frontend/`.
- `backend/database/`: the only code that reads and writes data. `FirebaseModule`; `<component>/` has the repository interfaces,
  `dao/` their implementations (Firestore, DataStore, web, assets), `dto/` the stored models. Imports nothing outside `database/`.
- `frontend/<component>/`: what is displayed. `frontend/shared/` has shared UI and `theme/`, `frontend/navigation/` the NavHost.
- Helpers used across components go in `backend/utils/` or `frontend/utils/`; a component gets its own `utils/` or `libs/` when needed.
- A large screen keeps its state in the screen file and its cards, sheets and rows in `components/` (`frontend/calendar/components/`).
- Only `notifications/` (WorkManager persists the worker class name) and `MainActivity` stay outside. Tests mirror the paths.

- **New screens**: three-step registration, always together — `Destination.kt` (add a `data
  object` + list entry) and a `composable(...) { SectionTheme(...) { XScreen() } }` entry in
  `OneNavHost.kt`. Full example: `.claude/skills/android-conventions/SKILL.md`.

## Data Access

Only repositories touch `backend/database/FirebaseModule.kt` (sole Firebase singleton, `auth`/`firestore` `by lazy`; local
settings: `backend/database/settings/dao/DataStoreSettingsRepository.kt`) - except `MainActivity`'s E2E `useEmulators()` (#80).
ViewModels and composables never call Firestore or `FirebaseModule` directly — no `*Screen.kt` or
`frontend/shared/` file imports a Firebase class (screens get the signed-in user as `backend/auth/UserProfile`).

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
Reference: `backend/diary/journal/DiaryViewModel.kt:24-35` (default-arg repository injection + `stateIn`).
`Color(0x...)` literals live only in `frontend/shared/theme/`; screens use `MaterialTheme.colorScheme` roles
(in `SectionTheme`, `primary` is the section accent), else a named val from `frontend/shared/theme/Color.kt`.
Dates: `java.time` only (desugaring on for minSdk 24). Store ISO `yyyy-MM-dd` keys (they sort as text); show numeric dates via
`backend/utils/formatDisplayDate` (dd-MM-yyyy). Units (#83): store metric, convert only when showing / typing (`Units.kt`, `frontend/utils/LocalUnits`).

## The Error Pattern

Reference: `backend/auth/AuthViewModel.kt:38-39` (`_authError: MutableStateFlow<String?>` exposed as
`authError: StateFlow<String?>`) with mutations in `signInWithEmail`/`signUpWithEmail`
(`:49-54`, `:58-63`) wrapped in `runCatching { }.onFailure { }`. New ViewModels that need error
state follow this shape — field named `_<domain>Error`, `runCatching` around the failable call.
If the call already returns a `Result`, chain `.onFailure { }` on it directly (`signInWithGoogle`).

## Deliberate Non-Goals

No Hilt/Koin, no Room, no multi-module split, no `domain/` layer, no Retrofit. Propose changes
here in a PR description; don't add them unprompted.
