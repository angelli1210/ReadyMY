# Automated walkthrough of every ReadyMY screen on the emulator.
# Each step taps its way to a screen and checks the resumed activity (and, where it matters, text on screen).
# The app's saved data (prefs and the SQLite database) is backed up first, the app starts clean, and the backup is
# put back at the end, because the walkthrough creates accounts, writes a practice question and plays a quiz.
#
#   bash tools/smoke/smoke.sh   ->  PASS/FAIL per step, then a total; exit code 1 if anything failed.
#   Screenshots of failures go to tools/smoke/out/smoke_<step>.png.
# Needs: the debug APK installed on the Pixel_7 AVD (1080x2400). Accounts are created by the walkthrough itself.
source "$(dirname "$0")/drive.sh"
pass=0; fail=0
[ "$($A get-state 2>/dev/null)" = "device" ] || { echo "FAIL setup: no emulator connected"; exit 1; }

# The resumed activity's class name, e.g. ".ui.home.MainActivity" -> "MainActivity".
top() { $A shell dumpsys activity activities | grep -m1 topResumedActivity | grep -o '\.ui\.[A-Za-z.]*' | sed 's/.*\.//'; }

# fresh dump that comes back empty instead of returning the last file
ui_text() {
  $A shell rm -f /data/local/tmp/ui.xml
  for i in 1 2 3; do $A shell uiautomator dump /data/local/tmp/ui.xml >/dev/null 2>&1 && break; sleep 1; done
  $A shell cat /data/local/tmp/ui.xml 2>/dev/null
}

check() { # check NAME ACTIVITY [TEXT]
  local name=$1 want=$2 text=$3 got i
  for i in 1 2 3 4 5; do got=$(top); [ "$got" = "$want" ] && break; sleep 1; done
  if [ "$got" != "$want" ]; then
    echo "FAIL $name: on '$got', expected '$want'"; fail=$((fail+1)); shot "smoke_$name" >/dev/null; return
  fi
  local found=""
  [ -n "$text" ] && for i in 1 2 3; do ui_text | grep -qF "$text" && { found=1; break; }; sleep 1; done
  if [ -n "$text" ] && [ -z "$found" ]; then
    echo "FAIL $name: '$text' not on screen"; fail=$((fail+1)); shot "smoke_$name" >/dev/null; return
  fi
  echo "PASS $name"; pass=$((pass+1))
}

# A freshly booted emulator is still busy for a minute or two; wait until the load drops.
for i in $(seq 1 40); do l=$($A shell cat /proc/loadavg | cut -d' ' -f1); [ "${l%.*}" -lt 5 ] && break; sleep 3; done
# run-as prints its error into the output when a file is missing, so a backup is kept only if it starts like the real file.
$A exec-out run-as $PKG cat shared_prefs/readymy.xml > "$OUT/prefs_backup.xml" 2>/dev/null
head -c 5 "$OUT/prefs_backup.xml" | grep -q "<?xml" || rm -f "$OUT/prefs_backup.xml"
$A exec-out run-as $PKG cat databases/ReadyMY.db > "$OUT/db_backup.db" 2>/dev/null
head -c 15 "$OUT/db_backup.db" | grep -q "SQLite format 3" || rm -f "$OUT/db_backup.db"
for k in animator_duration_scale transition_animation_scale window_animation_scale; do $A shell settings put global $k 0; done
$A shell pm clear $PKG >/dev/null

# Waits for the password hash (PBKDF2, a few seconds on the emulator) to finish and the next screen to open.
wait_for() { local i; for i in $(seq 1 15); do [ "$(top)" = "$1" ] && return; sleep 1; done; }

# First launch with no accounts: Get started, then Log in. Right after boot a 2 GB emulator can low-memory-kill even the
# foreground app; relaunch (and say so) instead of failing everything after it.
for i in 1 2 3; do home_app 6; [ "$(top)" = "GetStartedActivity" ] && break; echo "note: launch $i did not stay up (see 'lowmemorykiller' in logcat), retrying"; sleep 10; done
check get_started GetStartedActivity "GET STARTED"
tapt "GET STARTED" 2;               check login LoginActivity "Welcome back"
tapt "LOG IN" 1;                    check login_empty LoginActivity "Enter your email"
tapt "Create account" 2;            check signup SignupActivity "Only the first account"
type_in 1 "Smoke%sStudent"; type_in 2 "smoke@example.com"; type_in 3 "short"
tapt "CREATE ACCOUNT" 1;            check signup_short SignupActivity "Use at least 8 characters"
type_in 3 "smoke1234"
tapt "CREATE ACCOUNT" 1; wait_for MainActivity
check first_home MainActivity "How ReadyMY works"   # a new account sees how the app works once
tapt "GOT IT" 1.5;                  check home MainActivity "Learn and quiz"
tap 984 232 2;                      check options_menu MainActivity "How ReadyMY works"
tapt "How ReadyMY works";           check how_it_works MainActivity "GOT IT"
back
tap 984 232 2; tapt "About ReadyMY"; check about MainActivity "PHOTO CREDITS"
tapt "PHOTO CREDITS" 2;             check credits MainActivity "CC BY-SA"
back
tapt "Go-bag" 2.5;                  check gobag ChecklistActivity "GO-BAG"   # the tab's description; Home's HUD also says GO-BAG
tapt "BADGES" 2.5;                  check badges ProgressActivity "SCORE ANALYSIS"
tapt "PRACTICE" 2.5;                check practice_empty MyPracticeActivity "No questions yet"
tapid add 1 2;                      check practice_new EditPracticeQuestionActivity "New question"
tapt "SAVE" 1;                      check practice_error EditPracticeQuestionActivity "Enter the question"
type_in 1 "Moving%sflood%swater%sonly%s15%scm%sdeep%scan%sknock%syou%sdown."
tapt "SAVE" 2;                      check practice_saved MyPracticeActivity "Moving flood water"
tapid card 1 2;                     check practice_view PracticeViewActivity "SHOW ANSWER"
tapt "SHOW ANSWER" 1;               check practice_answer PracticeViewActivity 'text="TRUE"'
back
tapt "PROFILE" 2.5;                 check profile ProfileActivity "SAFETY GEAR"
tapt "HOME" 2.5;                    check back_home MainActivity
home_app 6; tapt "Haze" 3;          check detail_guide DisasterDetailActivity "CARD 1 OF 3"
# swipe to card 2; a slow emulator can read one swipe as a scroll, so swipe once more if the card did not change
for i in 1 2; do $A shell input swipe 900 1300 150 1300 400; sleep 1.5; [ -n "$(center "CARD 2 OF 3")" ] && break; done
check guide_swipe DisasterDetailActivity "CARD 2 OF 3"
tapt "Next card" 1.5;               check guide_next DisasterDetailActivity "CARD 3 OF 3"
tap 539 775 2;                      check cards DisasterDetailActivity "FLIP"
tap 797 1933 2;                     check card_flip DisasterDetailActivity "KNOW IT"
tap 879 775 2;                      check videos DisasterDetailActivity "Opens YouTube"
tap 540 2218 3;                     check quiz QuizActivity   # the timer keeps uiautomator from going idle, so activity only
# "not sure" then NEXT on each question, stopping as soon as the mistakes list opens (a stray tap there would hit SKIP)
for i in 1 2 3 4 5 6 7; do [ "$(top)" = "FixActivity" ] && break; tap 540 2245 1.5; tap 540 2229 2.5; done
check fix_intro FixActivity "TO FIX"
tapt "Show more mistakes" 2;        check more_button FixActivity "Q5"
tapt "SKIP TO RESULT" 3;            check result ResultActivity "RIGHT"
# NEXT TOPIC opens the next page with Home under it, so Back goes Home (not to the Haze page the quiz came from)
$A shell input swipe 540 1900 540 500 400; sleep 1.5
tapt "Next topic" 3;                check next_topic DisasterDetailActivity "CARD 1 OF 3"
back 2;                             check next_topic_back_home MainActivity
home_app 6;                         check relaunch MainActivity "Learn and quiz"

# Log out from Profile, a wrong password, then a second account as the admin (the phone has none yet).
tapt "PROFILE" 2.5; wait_for ProfileActivity
# Profile is long: swipe until LOG OUT is on screen (one early swipe can land before the page has drawn).
for i in 1 2 3 4 5; do [ -n "$(center "LOG OUT")" ] && break; $A shell input swipe 540 1900 540 300 300; sleep 1.5; done
tapt "LOG OUT" 2;                  check logout LoginActivity "Welcome back"
type_in 1 "smoke@example.com"; type_in 2 "wrongpass1"
tapt "LOG IN" 1; for i in $(seq 1 10); do ui_text | grep -qF "Email or password is wrong" && break; sleep 1; done
check login_wrong LoginActivity "Email or password is wrong"
tapt "Create account" 2; type_in 1 "Smoke%sAdmin"; type_in 2 "admin@example.com"; type_in 3 "admin1234"
tapt "ADMIN" 1; tapt "CREATE ACCOUNT" 1; wait_for AdminActivity
check admin_users AdminActivity "USERS 2"
tapt "LESSONS 15" 1.5;              check admin_lessons AdminActivity "NEW LESSON"
tapt "LOG OUT" 2;                   check admin_logout LoginActivity "Welcome back"

for k in animator_duration_scale transition_animation_scale window_animation_scale; do $A shell settings put global $k 1; done
# Put the saved data back: clear what the walkthrough wrote, then restore the prefs and the database.
$A shell pm clear $PKG >/dev/null
$A shell run-as $PKG mkdir -p shared_prefs databases
[ -s "$OUT/prefs_backup.xml" ] && $A exec-in run-as $PKG sh -c 'cat > shared_prefs/readymy.xml' < "$OUT/prefs_backup.xml"
[ -s "$OUT/db_backup.db" ] && $A exec-in run-as $PKG sh -c 'cat > databases/ReadyMY.db' < "$OUT/db_backup.db"
echo "TOTAL: $pass passed, $fail failed"
[ "$fail" -eq 0 ]
