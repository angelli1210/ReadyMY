# Migration test: an old version 1 ReadyMY.db (made by the SQLiteOpenHelper code) is opened by the Room app.
# Checks that Migration1To2 keeps every account, question, result and lesson with the same ids, that a migrated
# account can log in and see its data, and that a new account does not reuse a deleted account's id.
# The app's saved data is backed up first and put back at the end, like smoke.sh.
#
#   bash tools/smoke/migration.sh   ->  PASS/FAIL per check (MT-01 ...), then a total; exit code 1 if anything failed.
# Needs: the debug APK installed on the Pixel_7 AVD (1080x2400), python on PATH.
source "$(dirname "$0")/drive.sh"
pass=0; fail=0
ok() { echo "PASS $1"; pass=$((pass+1)); }
no() { echo "FAIL $1: $2"; fail=$((fail+1)); }
top() { $A shell dumpsys activity activities | grep -m1 topResumedActivity | grep -o '\.ui\.[A-Za-z.]*' | sed 's/.*\.//'; }
wait_for() { local i; for i in $(seq 1 25); do [ "$(top)" = "$1" ] && return 0; sleep 1; done; return 1; }
ui_has() { local i; for i in 1 2 3; do $A shell rm -f /data/local/tmp/ui.xml; $A shell uiautomator dump /data/local/tmp/ui.xml >/dev/null 2>&1
  $A shell cat /data/local/tmp/ui.xml 2>/dev/null | grep -qF "$1" && return 0; sleep 1; done; return 1; }
pull_db() { $A exec-out run-as $PKG cat databases/ReadyMY.db > "$OUT/mig_after.db" 2>/dev/null; }
sql() { python -c "import sqlite3,sys; c=sqlite3.connect(sys.argv[1]); print(c.execute(sys.argv[2]).fetchone()[0])" "$OUT/mig_after.db" "$1"; }

[ "$($A get-state 2>/dev/null)" = "device" ] || { echo "FAIL setup: no emulator connected"; exit 1; }
python "$(dirname "$0")/make_v1_db.py" "$OUT/mig_v1.db" "$OUT/rec_db.db" || { echo "FAIL setup: could not build the v1 database"; exit 1; }

# ---- back up the real data, then put the version 1 database in place ----
$A exec-out run-as $PKG cat shared_prefs/readymy.xml > "$OUT/mig_prefs.xml" 2>/dev/null
head -c 5 "$OUT/mig_prefs.xml" | grep -q "<?xml" || rm -f "$OUT/mig_prefs.xml"
$A exec-out run-as $PKG cat databases/ReadyMY.db > "$OUT/mig_db.db" 2>/dev/null
head -c 15 "$OUT/mig_db.db" | grep -q "SQLite format 3" || rm -f "$OUT/mig_db.db"
for k in animator_duration_scale transition_animation_scale window_animation_scale; do $A shell settings put global $k 0; done
$A shell pm clear $PKG >/dev/null
$A shell run-as $PKG mkdir -p databases
$A exec-in run-as $PKG sh -c 'cat > databases/ReadyMY.db' < "$OUT/mig_v1.db"

# ---- first open: Room migrates; accounts exist and nobody is logged in, so the app shows Log in ----
for i in 1 2 3; do home_app 6; wait_for LoginActivity && break; sleep 5; done
wait_for LoginActivity && ok "MT-01_app_opens_on_old_database" || no "MT-01_app_opens_on_old_database" "on '$(top)', expected LoginActivity"

pull_db
[ "$(sql 'PRAGMA user_version')" = "2" ] && ok "MT-02_version_is_2" || no "MT-02_version_is_2" "user_version $(sql 'PRAGMA user_version')"
counts="$(sql "SELECT (SELECT COUNT(*) FROM users)||','||(SELECT COUNT(*) FROM lessons)||','||(SELECT COUNT(*) FROM practice_questions)||','||(SELECT COUNT(*) FROM quiz_results)")"
[ "$counts" = "2,16,1,2" ] && ok "MT-03_every_row_kept" || no "MT-03_every_row_kept" "users,lessons,questions,results = $counts, expected 2,16,1,2"
ids="$(sql "SELECT group_concat(id) FROM (SELECT id FROM users ORDER BY id)")"
[ "$ids" = "1,3" ] && ok "MT-04_user_ids_kept" || no "MT-04_user_ids_kept" "user ids $ids, expected 1,3"
author="$(sql "SELECT created_by FROM lessons WHERE heading = 'Migration test lesson'")"
[ "$author" = "1" ] && ok "MT-05_lesson_author_kept" || no "MT-05_lesson_author_kept" "created_by $author"
idx="$(sql "SELECT COUNT(*) FROM sqlite_master WHERE type = 'index' AND name IN ('index_users_email','index_lessons_created_by','index_practice_questions_user_id','index_quiz_results_user_id')")"
[ "$idx" = "4" ] && ok "MT-06_room_indexes_created" || no "MT-06_room_indexes_created" "$idx of 4 indexes"
fk="$(python -c "import sqlite3,sys; print(len(sqlite3.connect(sys.argv[1]).execute('PRAGMA foreign_key_check').fetchall()))" "$OUT/mig_after.db")"
[ "$fk" = "0" ] && ok "MT-07_foreign_keys_valid" || no "MT-07_foreign_keys_valid" "$fk broken references"

# ---- a migrated student logs in and sees her own question ----
type_in 1 "aisyah@example.com"; type_in 2 "aisyah123"; tapt "LOG IN" 1
wait_for MainActivity && ok "MT-08_migrated_student_logs_in" || no "MT-08_migrated_student_logs_in" "on '$(top)'"
ui_has "GOT IT" && tapt "GOT IT" 1.5
tapt "PRACTICE" 2.5; wait_for MyPracticeActivity
ui_has "Moving flood water" && ok "MT-09_migrated_question_listed" || no "MT-09_migrated_question_listed" "question not on screen"

# ---- a new account gets id 4, not the deleted account's id 2 ----
home_app 6; tapt "PROFILE" 2.5; wait_for ProfileActivity
for i in 1 2 3 4 5; do [ -n "$(center "LOG OUT")" ] && break; $A shell input swipe 540 1900 540 300 300; sleep 1.5; done
tapt "LOG OUT" 2; wait_for LoginActivity
tapt "Create account" 2; wait_for SignupActivity; sleep 1
type_in 1 "Mei%sLing"; type_in 2 "meiling@example.com"; type_in 3 "meiling123"; tapt "CREATE ACCOUNT" 1
wait_for MainActivity; sleep 2; pull_db
newid="$(sql "SELECT id FROM users WHERE email = 'meiling@example.com'")"
[ "$newid" = "4" ] && ok "MT-10_new_account_does_not_reuse_id" || no "MT-10_new_account_does_not_reuse_id" "new id '$newid', expected 4"

# ---- put the real data back ----
$A shell pm clear $PKG >/dev/null
$A shell run-as $PKG mkdir -p shared_prefs databases
[ -s "$OUT/mig_prefs.xml" ] && $A exec-in run-as $PKG sh -c 'cat > shared_prefs/readymy.xml' < "$OUT/mig_prefs.xml"
[ -s "$OUT/mig_db.db" ] && $A exec-in run-as $PKG sh -c 'cat > databases/ReadyMY.db' < "$OUT/mig_db.db"
for k in animator_duration_scale transition_animation_scale window_animation_scale; do $A shell settings put global $k 1; done
echo "TOTAL: $pass passed, $fail failed"
[ "$fail" -eq 0 ]
