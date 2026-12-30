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
| **Security review and pen test** | Whether someone can reach another user's data, and what is left on the phone | Firebase emulators; an Android emulator for the app checks | `scripts/pen-test.sh`, `/security-review` |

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
scripts/pen-test.sh                                  # attacks the Firestore rules; start the Firebase emulators first
```

Unit and screen tests also run in CI on every pull request. E2E runs locally, or on GitHub
when someone starts it: setup and options are in the
[main README](../../README.md#end-to-end-tests-e2e), and when to run it is in
[`test-execution.md`](../../.claude/rules/test-execution.md).

## What screen tests don't check

- Real saves to Firebase (E2E does), or the Firestore rules (the pen test does).
- How the app looks on a phone.
- The newest Android version. They run on the JVM with [Robolectric](https://robolectric.org), simulating SDK 35 rather than
  the app's target of 37, because Compose's test library brings in an older Espresso. The setting is in
  `app/src/test/resources/robolectric.properties`.

## End-to-end flows

Every flow signs up its own account and makes its own data, so any flow or section runs alone and in any order. There
is no seed data. The smoke test signs up, saves a glass of water and a meal, and checks the water is still there; the
other sections' saves are in their own flows. That independence costs a sign-up per flow, which is why a check on one screen belongs in a screen test.

## Security review and pen test

Run it before a release, and when a change touches sign-in, the Firestore rules or anything else listed in
[`security.md`](../../.claude/rules/security.md). Decided in [#149](https://github.com/ClaudiaMarques1/one/issues/149).

In Claude Code, `/security-review` and `/pen-test` do the same thing:

1. **Review the code** for security problems.
2. **Attack the backend** with `scripts/pen-test.sh`: another user, or nobody signed in, tries to read, search, change or
   delete someone's data. Every attack must be refused.
3. **Check the app** on an Android emulator: what is left after signing out, what the sign-in messages give away, and what
   ends up in the device log.
4. **Write the reports** in [`docs/security/`](../security/README.md). A check that couldn't run is listed as "not tested".

It asks before fixing anything.

To run the attacks on their own, start the Firebase emulators in a second terminal first:

```bash
firebase emulators:start --only auth,firestore --project demo-one
scripts/pen-test.sh
```

It says "Every attack was refused", or lists the ones that got through. It only works on the local emulators and removes
what it creates.

**Never test against the real Firebase project.** When opening the app by script, use `scripts/ui.sh launch-e2e`; plain
`launch` connects to the real one.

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
| Sign-in and account | `SignInScreenTest`, `AccountDetailsScreenTest` | `auth-*`: needs the real sign-in, and a changed password |
| Whole app | None | `smoke`: signs up, saves water and a meal, and checks the water is still there |

Not tested yet, by any kind of screen or E2E test: cardio, recipes, the shopping list, and deleting things.
