# System test: the Assignment 2 brief, end to end on the emulator, as a marker would try it.
# Covers what smoke.sh does not: bad input at signup and login, the first-admin lock, a duplicate email, a student's
# question edited and deleted, a quiz result reaching the admin's list, a role change, a new lesson reaching the
# student's Guide, and deleting a student (CASCADE checked in the pulled database).
# The app's saved data is backed up first and put back at the end, like smoke.sh.
#
#   bash tools/smoke/system.sh   ->  PASS/FAIL per test (ST-01 ...), then a total; exit code 1 if anything failed.
# Needs: the debug APK installed on the Pixel_7 AVD (1080x2400), python on PATH.
source "$(dirname "$0")/drive.sh"
pass=0; fail=0
[ "$($A get-state 2>/dev/null)" = "device" ] || { echo "FAIL setup: no emulator connected"; exit 1; }

top() { $A shell dumpsys activity activities | grep -m1 topResumedActivity | grep -o '\.ui\.[A-Za-z.]*' | sed 's/.*\.//'; }
ui_text() {
  $A shell rm -f /data/local/tmp/ui.xml
  for i in 1 2 3; do $A shell uiautomator dump /data/local/tmp/ui.xml >/dev/null 2>&1 && break; sleep 1; done
  $A shell cat /data/local/tmp/ui.xml 2>/dev/null
}
check() { # check ID ACTIVITY [TEXT]
  local name=$1 want=$2 text=$3 got i
  for i in 1 2 3 4 5; do got=$(top); [ "$got" = "$want" ] && break; sleep 1; done
  if [ "$got" != "$want" ]; then
    echo "FAIL $name: on '$got', expected '$want'"; fail=$((fail+1)); shot "system_$name" >/dev/null; return
  fi
  local found=""
  [ -n "$text" ] && for i in 1 2 3; do ui_text | grep -qF "$text" && { found=1; break; }; sleep 1; done
  if [ -n "$text" ] && [ -z "$found" ]; then
    echo "FAIL $name: '$text' not on screen"; fail=$((fail+1)); shot "system_$name" >/dev/null; return
  fi
  echo "PASS $name"; pass=$((pass+1))
}
wait_for() { local i; for i in $(seq 1 20); do [ "$(top)" = "$1" ] && return; sleep 1; done; }
# Sign up form, fresh: from Log in, open Create account (Back first if the form is already open).
new_signup() { [ "$(top)" = "SignupActivity" ] && back 1.5; tapt "Create account" 2; wait_for SignupActivity; sleep 1; }
log_out_from_profile() {
  tapt "PROFILE" 2.5; wait_for ProfileActivity
  for i in 1 2 3 4 5; do [ -n "$(center "LOG OUT")" ] && break; $A shell input swipe 540 1900 540 300 300; sleep 1.5; done
  tapt "LOG OUT" 2; wait_for LoginActivity
}
log_in() { type_in 1 "$1"; type_in 2 "$2"; tapt "LOG IN" 1; }

for i in $(seq 1 40); do l=$($A shell cat /proc/loadavg | cut -d' ' -f1); [ "${l%.*}" -lt 5 ] && break; sleep 3; done
$A exec-out run-as $PKG cat shared_prefs/readymy.xml > "$OUT/sys_prefs.xml" 2>/dev/null
head -c 5 "$OUT/sys_prefs.xml" | grep -q "<?xml" || rm -f "$OUT/sys_prefs.xml"
$A exec-out run-as $PKG cat databases/ReadyMY.db > "$OUT/sys_db.db" 2>/dev/null
head -c 15 "$OUT/sys_db.db" | grep -q "SQLite format 3" || rm -f "$OUT/sys_db.db"
for k in animator_duration_scale transition_animation_scale window_animation_scale; do $A shell settings put global $k 0; done
$A shell pm clear $PKG >/dev/null

# Right after boot the emulator can low-memory-kill even the foreground app; relaunch until Get started stays up.
for i in 1 2 3 4; do home_app 6; [ "$(top)" = "GetStartedActivity" ] && break; echo "note: launch $i did not stay up, retrying"; sleep 10; done
sleep 3; tapt "GET STARTED" 2; wait_for LoginActivity

# ---- a. Signup page: bad input is refused with the right message ----
new_signup; type_in 1 "Aisyah"; type_in 2 "aisyah@school..my"; type_in 3 "aisyah123"
tapt "CREATE ACCOUNT" 1;   check ST-01_bad_email SignupActivity "Enter a valid email address"
new_signup; type_in 1 "Aisyah"; type_in 2 "aisyah@example.com"; type_in 3 "safetyfirst"
tapt "CREATE ACCOUNT" 1;   check ST-02_letters_only_password SignupActivity "Use both letters and numbers"
new_signup; type_in 1 "Aisyah"; type_in 2 "aisyah@example.com"; type_in 3 "Qwerty123"
tapt "CREATE ACCOUNT" 1;   check ST-03_common_password SignupActivity "This password is too common"

# ---- a, d. The first admin signs up; after that the Admin role is locked ----
new_signup; type_in 1 "Cikgu%sRosnah"; type_in 2 "rosnah@example.com"; type_in 3 "Rosnah#2026"
tapt "ADMIN" 1; tapt "CREATE ACCOUNT" 1; wait_for AdminActivity
check ST-04_first_admin_signup AdminActivity "USERS 1"
tapt "LOG OUT" 2; wait_for LoginActivity
new_signup;                check ST-05_admin_role_locked SignupActivity "Not available"

# ---- a. A student signs up ----
type_in 1 "Aisyah"; type_in 2 "aisyah@example.com"; type_in 3 "aisyah123"
tapt "CREATE ACCOUNT" 1; wait_for MainActivity
check ST-06_student_signup MainActivity "How ReadyMY works"
tapt "GOT IT" 1.5

# ---- c. User's page: add, list, update, delete a practice question ----
tapt "PRACTICE" 2.5; tapid add 1 2
type_in 1 "Moving%sflood%swater%sonly%s15%scm%sdeep%scan%sknock%syou%sdown."
tapt "SAVE" 2;             check ST-07_question_added_and_listed MyPracticeActivity "Moving flood water"
tapid card 1 2; tapid edit 1 2; wait_for EditPracticeQuestionActivity
# SAVE goes back to the question it came from, which now shows the new text
type_in 1 "%sEDITED"; tapt "SAVE" 2; wait_for PracticeViewActivity
check ST-08_question_updated PracticeViewActivity "EDITED"
tapid edit 1 2; wait_for EditPracticeQuestionActivity
tapid more 1 1; tapt "Delete question" 1; tapid action 1 2; wait_for MyPracticeActivity
check ST-09_question_deleted MyPracticeActivity "No questions yet"

# ---- A quiz result is saved (shown later in the admin's list) ----
tapt "HOME" 2.5; home_app 6; tapt "Haze" 3; tap 540 2218 3
for i in 1 2 3 4 5 6 7; do [ "$(top)" = "FixActivity" ] && break; tap 540 2245 1.5; tap 540 2229 2.5; done
tapt "SKIP TO RESULT" 3;   check ST-10_quiz_finished ResultActivity "RIGHT"
home_app 6; log_out_from_profile

# ---- a, b. Duplicate email and a spaces-only password ----
new_signup; type_in 1 "Copy"; type_in 2 "AISYAH@example.com"; type_in 3 "copycat123"
tapt "CREATE ACCOUNT" 1; sleep 4
check ST-11_duplicate_email SignupActivity "This email is already registered"
back 1.5; wait_for LoginActivity
log_in "aisyah@example.com" "%s%s%s"; check ST-12_spaces_only_password LoginActivity "Enter your password"

# ---- b, d. The admin logs in: users with quiz results, a role change, a new lesson ----
home_app 6; wait_for LoginActivity
log_in "rosnah@example.com" "Rosnah#2026"; wait_for AdminActivity
check ST-13_admin_login_lists_users AdminActivity "USERS 2"
check ST-14_quiz_result_in_admin_row AdminActivity "1 quiz · best"
tapt "Aisyah" 1; tapt "MAKE ADMIN" 1; tapid action 1 2
tapt "Aisyah" 1;           check ST-15_role_changed_to_admin AdminActivity "MAKE STUDENT"
tapt "MAKE STUDENT" 1; tapid action 1 2
tapt "Aisyah" 1;           check ST-16_role_changed_back AdminActivity "MAKE ADMIN"
tapt "LESSONS" 1.5; tapt "NEW LESSON" 2; wait_for EditLessonActivity
type_in 1 "System%stest%slesson"; type_in 2 "Close%sall%swindows"
tapt "SAVE" 2; wait_for AdminActivity
check ST-17_lesson_added AdminActivity "LESSONS 16"
tapt "LOG OUT" 2; wait_for LoginActivity

# ---- The student sees the admin's new lesson in the Flood Guide (a new lesson starts as Flood; 3 seeded cards + 1) ----
log_in "aisyah@example.com" "aisyah123"; wait_for MainActivity; sleep 2
tapt "Flood" 3;            check ST-18_new_lesson_in_student_guide DisasterDetailActivity "CARD 1 OF 4"
home_app 6; log_out_from_profile

# ---- d. The admin deletes the student; CASCADE removes her questions and results ----
log_in "rosnah@example.com" "Rosnah#2026"; wait_for AdminActivity
tapt "USERS" 1.5; tapt "Aisyah" 1; tapt "DELETE" 1; tapid action 1 2
before=$fail; check ST-19_student_deleted AdminActivity "USERS 1"
$A exec-out run-as $PKG cat databases/ReadyMY.db > "$OUT/sys_after.db" 2>/dev/null
left=$(python -c "
import sqlite3, sys
c = sqlite3.connect(sys.argv[1])
print(sum(c.execute(q).fetchone()[0] for q in ('SELECT COUNT(*) FROM quiz_results', 'SELECT COUNT(*) FROM practice_questions', \"SELECT COUNT(*) FROM users WHERE email = 'aisyah@example.com'\")))
" "$OUT/sys_after.db" 2>&1)
# Only meaningful after the delete really happened (an empty database would also show 0 rows).
if [ "$left" = "0" ] && [ "$fail" = "$before" ]; then echo "PASS ST-20_cascade_in_database"; pass=$((pass+1)); else echo "FAIL ST-20_cascade_in_database: $left rows left"; fail=$((fail+1)); fi
tapt "LOG OUT" 2; wait_for LoginActivity
log_in "aisyah@example.com" "aisyah123"; sleep 6
check ST-21_deleted_student_cannot_log_in LoginActivity "Email or password is wrong"

$A shell pm clear $PKG >/dev/null
$A shell run-as $PKG mkdir -p shared_prefs databases
[ -s "$OUT/sys_prefs.xml" ] && $A exec-in run-as $PKG sh -c 'cat > shared_prefs/readymy.xml' < "$OUT/sys_prefs.xml"
[ -s "$OUT/sys_db.db" ] && $A exec-in run-as $PKG sh -c 'cat > databases/ReadyMY.db' < "$OUT/sys_db.db"
for k in animator_duration_scale transition_animation_scale window_animation_scale; do $A shell settings put global $k 1; done
echo "TOTAL: $pass passed, $fail failed"
[ "$fail" -eq 0 ]
