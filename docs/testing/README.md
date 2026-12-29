# Testing

How the app is tested, and which kind of test to write. Decided in
[#132](https://github.com/ClaudiaMarques1/one/issues/132).

## Which test to write

Use the first one that can prove it, and don't repeat it in the next.

| Kind | Use it for | Needs | Where |
| ---- | ---------- | ----- | ----- |
| **Unit test** | Rules, limits, labels, ViewModel state | Nothing | `app/src/test/`, next to the class it tests |
| **Screen test** | What one screen shows, and what its buttons do | Nothing | `app/src/test/`, `<Screen>Test.kt` |
| **End-to-end (E2E)** | Signing in, and a real save per section | Emulator, Firebase emulators, Maestro | `e2e/flows/` |

Example, adding a meal:

- "3.5 is not a valid amount" is a **unit test**.
- "A bad amount keeps the Add button disabled" is a **screen test**.
- "A meal is really saved to Firestore" is **E2E**, and the smoke test already does it.

## Start on the screen you are testing

A test about meals shouldn't sign up, log in or tap through menus first. That is slow, and it fails when something
unrelated breaks. A screen test opens the screen directly, with the data it needs already there.

It uses the real screen and the real ViewModels. Only the repositories are replaced, by the in-memory
`Fake*Repository` classes that the unit tests already use.

## Writing a screen test

Copy the shape of
[`MealsScreenTest.kt`](../../app/src/test/kotlin/app/theone/android/frontend/meals/MealsScreenTest.kt):

1. Annotate the class with `@RunWith(RobolectricTestRunner::class)` and add
   `@get:Rule val compose = createComposeRule()`.
2. Build the ViewModels with fake repositories, already holding the data the test needs.
3. Pass **every** ViewModel the screen takes. One left out falls back to the real one, which uses Firebase.
4. Use a fixed date, such as `LocalDate.of(2026, 11, 19)`, so the test gives the same result every day.
   The Workout and Diary screens read today's date themselves, so their tests use the real one and could fail if they
   run across midnight.
5. Find things by the text on screen, act, then check the screen and what the fake repository stored.

Two things that can catch you out: a running rest timer never lets the screen settle, so give test exercises
`restSeconds = 0`; and saving a goal needs WorkManager started first (see `DiaryScreenTest`).

```kotlin
@Test
fun `a new meal is saved to its slot and listed`() {
    val meals = openMeals()
    openNewMealForm()

    field("Meal name").performTextInput("Oats")
    field("Calories").performTextInput("350")
    addButton().performClick()

    compose.onNodeWithText("Oats").assertIsDisplayed()
    assertEquals(350, meals.storedMeals.single().kcal)
}
```

Before trusting a new test, break the app on purpose and check that it fails.

## Running them

```bash
./gradlew test                                       # unit and screen tests
./gradlew testDebugUnitTest --tests "*MealsScreenTest"   # one class
scripts/e2e.sh --smoke                               # E2E: the quick check
```

Unit and screen tests also run in CI on every pull request. E2E runs locally, or on GitHub
when someone starts it: setup and options are in the
[main README](../../README.md#end-to-end-tests-e2e), and when to run it is in
[`test-execution.md`](../../.claude/rules/test-execution.md).

## What screen tests don't check

- Real saves to Firebase, or the Firestore rules.
- How the app looks on a phone.
- The newest Android version. They run on the JVM with [Robolectric](https://robolectric.org), simulating SDK 35 rather than
  the app's target of 37, because Compose's test library brings in an older Espresso. The setting is in
  `app/src/test/resources/robolectric.properties`.

## End-to-end flows

Every flow signs up its own account and makes its own data, so any flow or section runs alone and in any order. There
is no seed data. That independence costs a sign-up per flow, which is why a check on one screen belongs in a screen test.

## Where each section stands

Each section has a screen test, and keeps one flow that saves for real what the smoke test doesn't. Decided in
[#146](https://github.com/ClaudiaMarques1/one/issues/146).

| Section | Screen test | E2E flow, and why it stays |
| ------- | ----------- | -------------------------- |
| Meals | `MealsScreenTest` | `foods-happy`: saves an own food |
| Workout | `WorkoutScreenTest` | `workout-happy`: saves a finished workout |
| Calendar and planner | `CalendarScreenTest` | `routine-happy`: saves a training plan and a change to one day |
| Diary | `DiaryScreenTest` | `diary-happy`: saves a goal and a body check-in |
| Home | `DashboardScreenTest` | `smoke`: saves a glass of water |
| Settings | `SettingsScreenTest` | `settings-happy`: a setting is stored on the device and reaches the other screens |
| Sign-in | None | `auth-*`: needs the real sign-in |
| Whole app | None | `smoke`: opens every section and saves in most of them |

Not tested yet, by any kind of screen or E2E test: cardio, recipes, the shopping list, and deleting things.
