<p align="center">
  <img src="design/buddy/pixel/04_ranger.png" width="150" alt="Kenyalang, the ReadyMY mascot">
</p>

<h1 align="center">ReadyMY</h1>

<p align="center">
  An offline Android app that teaches Malaysian high-school students how to get ready for floods, haze, landslides, fires and earthquakes.
</p>

<p align="center">
  <a href="https://angelli1210.github.io/ReadyMY/"><b>Design case study</b></a> ·
  <a href="https://github.com/angelli1210/ReadyMY/releases/latest"><b>Download the APK</b></a> ·
  <a href="#screenshots"><b>Screenshots</b></a> ·
  <a href="#how-it-is-built"><b>Architecture</b></a>
</p>

<p align="center">
  <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-XML%20Views-0B2A6B">
  <img alt="Room" src="https://img.shields.io/badge/Room-SQLite-1E7BF2">
  <img alt="Offline" src="https://img.shields.io/badge/permissions-none-1F7A4D">
  <img alt="Tests" src="https://img.shields.io/badge/unit%20tests-88-E05A00">
</p>

---

## Demo

Each clip is cut from the full demo video and plays at 2x speed.

| Sign up | Learn | Quiz | My practice | Admin |
|:---:|:---:|:---:|:---:|:---:|
| <img src="docs/gifs/1-sign-up.gif" width="160"> | <img src="docs/gifs/2-learn.gif" width="160"> | <img src="docs/gifs/3-quiz.gif" width="160"> | <img src="docs/gifs/4-practice.gif" width="160"> | <img src="docs/gifs/5-admin.gif" width="160"> |
| Form checks and the one-time Admin role | Guide, flip cards, a full round earns XP | Five questions, instant feedback, streaks | A student adds, edits and deletes their own questions | Users and lessons, role changes |

**Try it on a phone:** download `ReadyMY.apk` from [Releases](https://github.com/angelli1210/ReadyMY/releases/latest) and install it on Android 8.0 or newer. The app needs no permissions and no network.

## What the app does

- **Five disasters, three ways to learn.** Each disaster has a step-by-step guide, a deck of flip cards, and links to short official videos from Malaysian agencies.
- **Quizzes that teach.** True/false and multiple-choice questions with instant feedback, a streak counter and a "Not sure? Show me" hint. Wrong answers come back in a short practice round.
- **A mascot that grows.** Kenyalang, a hornbill, levels up from Baby to Ranger as the student earns XP. Each disaster badge gives it one piece of safety gear.
- **Go-bag checklist** for the items an emergency bag should hold, and a button that opens the phone dialer with 999.
- **Accounts with roles.** Students keep their own practice questions and quiz history. The first person who signs up as Admin manages users and lessons; after that the Admin role is locked.

## Screenshots

**Student**

| Get started | Home | Disaster guide | Flip cards | Quiz | Result |
|:---:|:---:|:---:|:---:|:---:|:---:|
| <img src="docs/screens/01-get-started.png" width="130"> | <img src="docs/screens/04-home.png" width="130"> | <img src="docs/screens/08-disaster-guide.png" width="130"> | <img src="docs/screens/09-disaster-cards.png" width="130"> | <img src="docs/screens/11-quiz.png" width="130"> | <img src="docs/screens/13-result.png" width="130"> |

| Create account | Go-bag | Badges | Profile | My practice | Edit question |
|:---:|:---:|:---:|:---:|:---:|:---:|
| <img src="docs/screens/03-create-account.png" width="130"> | <img src="docs/screens/05-go-bag.png" width="130"> | <img src="docs/screens/06-badges.png" width="130"> | <img src="docs/screens/07-profile.png" width="130"> | <img src="docs/screens/14-my-practice.png" width="130"> | <img src="docs/screens/16-edit-question.png" width="130"> |

**Admin**

| Users | Change role | Delete user | Lessons | Edit lesson | Delete lesson |
|:---:|:---:|:---:|:---:|:---:|:---:|
| <img src="docs/screens/17-admin-users.png" width="130"> | <img src="docs/screens/18-admin-role-dialog.png" width="130"> | <img src="docs/screens/19-admin-delete-user.png" width="130"> | <img src="docs/screens/20-admin-lessons.png" width="130"> | <img src="docs/screens/21-edit-lesson.png" width="130"> | <img src="docs/screens/22-delete-lesson.png" width="130"> |

All 22 screens are in [`docs/screens`](docs/screens). The accounts shown are test accounts.

## Design

The look is a **handheld RPG on white paper**: text you read sits on plain white, and anything you tap or score is pixel-game chrome.

- **Two fonts, two jobs.** Jersey 10 (a pixel font) is for buttons, scores and titles. DM Sans is for anything you read or type.
- **One panel style everywhere.** Cards, fields and dialogs share a navy pixel border with a stepped corner and a hard drop edge. No rounded corners, no blur shadows.
- **Colour has meaning.** Orange (`#E05A00`) is the main action, yellow (`#FFD21F`) marks where you are, sky blue (`#1E7BF2`) is game space, green and red are right and wrong.
- **Kenyalang** shows progress: four growth stages (one level per 100 XP) and three poses that blink, plus five pieces of gear, one per badge.

The [design case study](https://angelli1210.github.io/ReadyMY/) walks through the process, from the first style experiments to the final screens, and links to the interactive HTML mockups. The assets are explained in [`design/README.md`](design/README.md).

## How it is built

| Part | Choice |
|---|---|
| Language and UI | Kotlin, XML layouts with View Binding, Material Components |
| Database | Room 2.6.1 on SQLite (`ReadyMY.db`, version 2) with a hand-written migration from version 1 |
| Data sharing | `LessonProvider`, a Content Provider that exposes lessons through `ContentResolver` |
| Passwords | PBKDF2-HMAC-SHA256, 600,000 iterations, a random 16-byte salt per user, run off the main thread |
| Platform | minSdk 26, targetSdk 36, no `INTERNET` permission. Videos open in the YouTube app through an implicit intent |

```
app/src/main/java/com/swe401/readymy/
├── data/
│   ├── local/        Room database, entities, DAOs, contract class, seed content
│   ├── provider/     LessonProvider (Content Provider)
│   ├── repository/   UserRepository, LessonRepository, PracticeQuestionRepository, QuizResultRepository
│   └── model/        plain data classes used by the screens
├── domain/           rules with no Android code: scoring, quiz picking, streaks, XP levels, passwords, form checks
├── ui/               one package per area: start, auth, home, learn, quiz, practice, gobag, profile, progress, admin
└── util/             intents, sound, small helpers
```

**Database:** four tables, `users`, `lessons`, `practice_questions` and `quiz_results`. Foreign keys are switched on when the database opens. Deleting a student also deletes their questions and results; deleting an admin keeps their lessons. The diagrams are in [`docs/README.md`](docs/README.md).

| ERD | Log-in flow |
|:---:|:---:|
| <img src="docs/diagrams/erd.png" width="420"> | <img src="docs/diagrams/flow-1-login.png" width="300"> |

## Tests

- **88 unit tests in 16 files** (`app/src/test`) cover the quiz session, scoring, streaks, the mascot's levels, form validation, password hashing, the go-bag and the Room type converters.
- **Device smoke tests** in [`tools/smoke`](tools/smoke) drive the app on an emulator with `adb`, including a check that the version 1 database upgrades to version 2 without losing data.

## Build and run

1. Install Android Studio with JDK 17 and the Android 36 SDK.
2. Clone the repository and open it in Android Studio, or build from the command line:

   ```bash
   ./gradlew testDebugUnitTest   # run the unit tests
   ./gradlew assembleDebug       # build app/build/outputs/apk/debug/app-debug.apk
   ```

## How this project was made

ReadyMY started as a university Android course project (2026). I set the requirements, chose the design direction, made the decisions on screens and data, and reviewed and tested every feature. Much of the code was written with an AI coding assistant (Claude Code) under that direction, and Kenyalang's artwork was made with AI image generation.

## Credits

- Fonts: [Jersey 10](https://fonts.google.com/specimen/Jersey+10) and [DM Sans](https://fonts.google.com/specimen/DM+Sans), SIL Open Font License.
- Icons: [Material Symbols Rounded](https://fonts.google.com/icons), Apache License 2.0.
- Safety facts and videos come from official Malaysian agencies (MET Malaysia, NADMA, APM, JBPM, JKR, the Department of Environment and the Ministry of Health). The videos belong to their channels.

© 2026 angelli1210. All rights reserved.
