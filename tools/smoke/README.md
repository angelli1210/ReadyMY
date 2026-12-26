# Device smoke tests

Bash scripts that drive ReadyMY on an Android emulator over `adb`, tap through the screens and check what comes back. Each script backs up the app's saved data first and puts it back at the end, so running a test never wipes your own accounts.

| Script | What it checks |
|---|---|
| `smoke.sh` | A walkthrough of every screen. Each step taps its way to a screen and checks the activity that opened and, where it matters, the text on screen. |
| `system.sh` | The things a tester would try: bad input at sign-up and log-in, the first-admin lock, a duplicate email, a student editing and deleting a question, a quiz result reaching the admin list, a role change, a new lesson reaching the student's guide, and deleting a student (the cascade is checked in the pulled database). |
| `migration.sh` | Opens an old version 1 database with the current app and checks that `Migration1To2` keeps every account, question, result and lesson with the same ids, and that a migrated account can still log in. |
| `make_v1_db.py` | Builds that version 1 database with the exact `CREATE TABLE` statements of the old `SQLiteOpenHelper` code. |
| `drive.sh` | Shared helpers: find a node by its text, tap it, take a screenshot. |

## Run

Needs bash (Git Bash on Windows), `adb`, Python, and a running emulator. The tap coordinates assume a Pixel 7 screen (1080 x 2400).

```bash
./gradlew installDebug
bash tools/smoke/smoke.sh       # PASS/FAIL per step, then a total
bash tools/smoke/system.sh
bash tools/smoke/migration.sh
```

Each script exits with code 1 if any check failed. Screenshots go to `tools/smoke/out/`, which git ignores.
