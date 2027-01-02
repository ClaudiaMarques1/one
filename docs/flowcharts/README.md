# Flowcharts

How the app is put together. GitHub draws these from text (Mermaid), so a change to the app is a change to a few lines here.
The rules behind them are in `.claude/rules/architecture.md`.

| Chart | Answers |
|---|---|
| [The whole system](#the-whole-system) | What runs on the phone and what runs elsewhere |
| [Opening the app](#opening-the-app) | When you see sign-in and when you see Home |
| [Screens](#screens) | How you get from one screen to another |
| [Showing and saving data](#showing-and-saving-data) | What happens between a tap and Firebase |
| [Screens and their data](#screens-and-their-data) | Which ViewModels and repositories a section uses |
| [What is stored where](#what-is-stored-where) | Firestore, the phone, bundled files, websites |
| [Habit reminders](#habit-reminders) | From a habit to a notification |
| [Signing out](#signing-out) | How changes are kept and personal data is removed |
| [From a branch to a release](#from-a-branch-to-a-release) | Checks, `develop`, `master` and the tag |

## The whole system

```mermaid
flowchart LR
    subgraph phone["Phone"]
        direction TB
        frontend["frontend/<br>screens, cards, sheets"]
        backend["backend/<br>ViewModels, calculations"]
        database["backend/database/<br>repositories"]
        notifications["notifications/<br>habit reminders, do not disturb"]
        local[("On the phone<br>settings, bundled files,<br>Firestore's offline copy")]
        frontend --> backend --> database --> local
        frontend --> notifications
        backend --> notifications
    end
    subgraph firebase["Firebase"]
        auth["Authentication"]
        firestore[("Firestore")]
    end
    subgraph web["Other websites"]
        mealdb["TheMealDB<br>recipes and photos"]
        off["Open Food Facts<br>foods and barcodes"]
        cdn["jsDelivr<br>exercise GIFs"]
    end
    backend -->|sign in| auth
    database <--> firestore
    database --> mealdb
    database --> off
    frontend -->|images| cdn
    frontend -->|images| mealdb
```

`backend/` never imports `frontend/`, and only `backend/database/` reads and writes data. Signing in is the exception:
`AuthViewModel` talks to Firebase Authentication through `FirebaseModule`.

## Opening the app

```mermaid
flowchart TD
    open(["Open the app"]) --> main["MainActivity<br>theme, week start and units from the settings"]
    main --> signedIn{"Signed in?"}
    signedIn -->|yes| seen{"App tour closed<br>on this phone?"}
    seen -->|yes| home["Home"]
    seen -->|no| tour["App tour<br>a popup on each tab"] -->|Skip or Get started| home
    signedIn -->|no| cleaning{"Still removing the<br>last user's data?"}
    cleaning -->|yes| blank["Empty screen"] --> signIn
    cleaning -->|no| signIn["Sign-in screen"]
    signIn --> google["Continue with Google"] --> check
    signIn --> email["Email and password"] --> check
    signIn --> signUp["Sign up"] --> rules{"Password follows<br>the rules?"}
    rules -->|no| error
    rules -->|yes| check{"Accepted by<br>Firebase?"}
    signIn --> forgot["Forgot password?"] --> mail["Firebase emails a link"] --> signIn
    check -->|no| error["Message under the form"] --> signIn
    check -->|yes| seen
```

## Screens

```mermaid
flowchart LR
    subgraph tabs["Bottom bar"]
        direction TB
        home["Home"]
        calendar["Calendar"]
        workout["Workout"]
        meals["Meals"]
        diary["Diary"]
    end
    home -->|profile picture| drawer["Profile drawer"]
    home --> guide["Nutrition guide"]
    drawer --> account["Account details"]
    drawer --> settings["Settings"]
    drawer --> support["Support"]
    drawer --> faq["FAQ"]
    drawer --> contact["Contact us"]
    drawer --> report["Report a problem"]
    faq --> contact
    settings --> tour["App tour"]
    settings --> section["Calendar, Workout, Meals<br>or Diary settings"]
    settings --> terms["Terms and conditions"]
    settings --> privacy["Privacy policy"]
    workout --> session["Session detail"]
    workout --> course["Course detail"] --> run["Course in progress"]
    workout --> routine["Mobility routine"]
    meals --> week["Week plan"] --> shopping["Shopping list"]
    meals --> shopping
```

Some buttons switch tab instead of opening a screen on top:

```mermaid
flowchart LR
    home["Home"] -->|start a workout| workout["Workout"]
    home -->|that day| meals["Meals"]
    home -->|diary or goals| diary["Diary"]
    guide["Nutrition guide"] -->|plan meals| meals
    calendar["Calendar"] -->|workout or session| workout
    calendar -->|that day| meals
    calendar -->|diary| diary
```

Routes: `frontend/navigation/Destination.kt`. Links: `frontend/navigation/OneNavHost.kt`.

## Showing and saving data

Every section works the same way. This one is water in Meals.

```mermaid
sequenceDiagram
    actor User
    participant Screen as Screen (frontend)
    participant VM as ViewModel (backend)
    participant Repo as Repository (database)
    participant FS as Firestore
    Note over Screen,FS: Showing
    Screen->>VM: collects the state
    VM->>Repo: observe the data
    Repo->>FS: listens to users/{uid}/...
    FS-->>Repo: data now, and again after every change
    Repo-->>VM: models
    VM-->>Screen: state, ready to draw
    Note over Screen,FS: Saving
    User->>Screen: adds a glass
    Screen->>VM: calls a function
    VM->>Repo: save
    Repo->>FS: writes the document
    FS-->>Repo: the listener gets the change
    Repo-->>VM: models
    VM-->>Screen: new state
```

Firestore keeps a copy on the phone, so this also works offline: the screen updates at once and the change goes to the server
later.

## Screens and their data

Each repository is an interface; the app uses the `Firestore*` class behind it, and tests use a `Fake*` one. Settings are left
out of these charts: several ViewModels also read `SettingsRepository`.

### Home and Calendar

```mermaid
flowchart LR
    home["DashboardScreen"] --> StrengthViewModel & TrainingPlanViewModel & MealsViewModel & DiaryViewModel & GoalViewModel & NutritionViewModel
    calendar["CalendarScreen"] --> CalendarViewModel & TrainingPlanViewModel & CycleViewModel
    CalendarViewModel --> StrengthRepository & CardioRepository & MealsRepository & DiaryRepository
    TrainingPlanViewModel --> TrainingPlanRepository & StrengthRepository & CardioRepository & WorkoutTemplateRepository
    NutritionViewModel --> content["NutritionContentLoader<br>tips and guides"]
```

The ViewModels Home shares with other tabs are drawn in full below.

### Workout

```mermaid
flowchart LR
    workout["WorkoutScreen"] --> StrengthViewModel & WorkoutTemplateViewModel & CardioViewModel & MobilityViewModel
    session["SessionDetailScreen"] --> SessionDetailViewModel
    course["CourseDetailScreen<br>CourseRunScreen"] --> CardioViewModel & CourseRunViewModel
    StrengthViewModel --> StrengthRepository
    WorkoutTemplateViewModel --> WorkoutTemplateRepository
    SessionDetailViewModel --> StrengthRepository & WorkoutTemplateRepository
    CardioViewModel --> CardioRepository
    CourseRunViewModel --> CardioRepository
    routine["MobilityRoutineScreen"] --> MobilityViewModel
    MobilityViewModel --> mobility["mobility.json (bundled)"]
```

### Meals

```mermaid
flowchart LR
    meals["MealsScreen"] --> MealsViewModel & RecipesViewModel & FoodsViewModel & RecipeSearchViewModel
    week["MealsWeekScreen"] --> MealsWeekViewModel
    shopping["ShoppingListScreen"] --> ShoppingListViewModel
    MealsViewModel --> MealsRepository & StrengthRepository & CardioRepository
    MealsWeekViewModel --> MealsRepository & StrengthRepository & CardioRepository
    ShoppingListViewModel --> MealsRepository & RecipesRepository
    RecipesViewModel --> RecipesRepository
    FoodsViewModel --> FoodsRepository & FoodLookupRepository
    RecipeSearchViewModel --> RecipeSearchRepository
    FoodLookupRepository --> off["Open Food Facts"]
    RecipeSearchRepository --> mealdb["TheMealDB"]
```

Meals reads workouts too, for the calories burned.

### Diary, Settings and support

```mermaid
flowchart LR
    diary["DiaryScreen"] --> DiaryViewModel & GoalViewModel & BodyCheckInViewModel & CycleViewModel
    DiaryViewModel --> DiaryRepository & CycleRepository
    GoalViewModel --> GoalRepository & HabitCheckRepository
    BodyCheckInViewModel --> BodyCheckInRepository
    CycleViewModel --> CycleRepository
    settings["SettingsScreen"] --> SettingsViewModel & CycleViewModel
    SettingsViewModel --> SettingsRepository
    contact["ContactScreen"] --> ContactViewModel --> SupportRepository
    report["ReportProblemScreen"] --> ReportProblemViewModel --> SupportRepository
```

## What is stored where

```mermaid
flowchart LR
    subgraph firestore["Firestore: users/{uid}/..."]
        direction TB
        w["<b>Workout</b><br>strengthSessions, cardioSessions,<br>workoutTemplates, trainingRoutines,<br>trainingOverrides"]
        m["<b>Meals</b><br>meals, mealDays, water, favourites,<br>recipes, shopping, foods"]
        d["<b>Diary</b><br>diaryEntries, goals, habitChecks,<br>bodyMeasurements, periods"]
        s["<b>Support</b><br>supportMessages"]
    end
    subgraph device["Only on the phone"]
        direction TB
        prefs["DataStore 'settings'<br>theme, units, week start and<br>the other settings"]
        work["WorkManager<br>planned habit reminders"]
    end
    subgraph bundled["Comes with the app (assets)"]
        direction TB
        ex["exercises.json"]
        nut["ingredient_nutrition.tsv"]
        tips["tips.json, guides.json"]
        mob["mobility.json"]
        rec["recipes.json"]
    end
```

`firestore.rules` lets only the signed-in owner read or write under `users/{uid}/`; everything else is refused.

## Habit reminders

```mermaid
flowchart TD
    save["Save a habit with reminders"] --> sync["HabitReminderSync<br>compares old and new reminders"]
    sync -->|new or changed| schedule["HabitReminderScheduler<br>plans it every day with WorkManager"]
    sync -->|removed| cancel["Cancels it"]
    schedule --> wait["Android waits for the time,<br>also when the app is closed"]
    wait --> worker["HabitReminderWorker"] --> notification(["Notification"])
```

Planned workouts are reminded once per session:

```mermaid
flowchart TD
    plan["The training plan changes,<br>or the app opens"] --> sync["WorkoutReminderSync<br>replaces the next 4 weeks"]
    sync --> schedule["WorkoutReminderScheduler<br>one WorkManager job each"]
    schedule --> worker["WorkoutReminderWorker"] --> started{"A nudge, and a workout<br>already started today?"}
    started -->|no| notification(["Notification"])
    started -->|yes| none(["Nothing"])
```

The plan can also go into Google Calendar:

```mermaid
flowchart TD
    button["Day editor button"] --> google{"Signed in with Google?"}
    google -->|yes| app(["Calendar app, filled in"])
    google -->|no| file([".ics file"])
    switch["Switch on the training plan"] --> sync["CalendarSync<br>adds, updates and removes<br>the next 4 weeks"]
    sync --> phone(["Google calendar of the signed-in account,<br>else the first one on the phone"])
```

## Signing out

```mermaid
flowchart TD
    tap["Sign out"] --> saved{"All changes on the server<br>within 3 seconds?"}
    saved -->|yes| out
    saved -->|no| ask{"Some changes aren't saved yet"}
    ask -->|Stay signed in| stay(["Nothing changes"])
    ask -->|Sign out anyway| out["Firebase signs out"]
    out --> clean["Removes the reminders, personal settings<br>(not the seen tour),<br>saved Google account and Firestore's offline copy,<br>and puts do not disturb back as it was"]
    clean --> signIn(["Sign-in screen"])
```

## From a branch to a release

```mermaid
flowchart LR
    branch["feature/... branch"] -->|pull request| ci{"test, lint, build<br>and your review"}
    ci -->|merge| develop[("develop")]
    develop -->|cut| release["release/X.Y.Z<br>version and notes"]
    release -->|pull request| check{"The same checks<br>and Release check"}
    check -->|merge| master[("master")]
    master -->|tag X.Y.Z| publish["Release workflow<br>GitHub release"]
    publish -->|back-merge pull request| develop
```

Details: `docs/releases/README.md` and `.claude/ci-cd/ci-cd-rules.md`.
