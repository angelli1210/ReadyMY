"""Builds a version 1 ReadyMY.db exactly as the old SQLiteOpenHelper code created it (CREATE TABLE statements copied
from DatabaseHelper.onCreate at tag assignment2-before-room), with real-looking data, to test Migration1To2.

    python make_v1_db.py <out.db> <source-with-15-lessons.db>

Data: admin Cikgu Rosnah (id 1, Rosnah#2026), a deleted student (id 2, so the users sequence is ahead of the
highest id), student Aisyah Tan (id 3, aisyah123) with one practice question and two quiz results, the 15 guide
lessons plus one lesson the admin added (created_by 1). Prints the row counts it wrote.
"""
import base64, hashlib, os, sqlite3, sys

out, lessons_src = sys.argv[1], sys.argv[2]
if os.path.exists(out):
    os.remove(out)

DISASTERS = "'HAZE','FLOOD','LANDSLIDE','FIRE','EARTHQUAKE'"
TYPES = "'TRUE_FALSE','MULTIPLE_CHOICE','SCENARIO'"
db = sqlite3.connect(out)
db.execute("PRAGMA foreign_keys=ON")
db.execute("CREATE TABLE users (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, "
           "email TEXT NOT NULL UNIQUE COLLATE NOCASE, password_hash TEXT NOT NULL, password_salt TEXT NOT NULL, "
           "role TEXT NOT NULL DEFAULT 'user' CHECK(role IN ('user','admin')))")
db.execute(f"CREATE TABLE lessons (id INTEGER PRIMARY KEY AUTOINCREMENT, disaster TEXT NOT NULL CHECK(disaster IN ({DISASTERS})), "
           "heading TEXT NOT NULL, bullets TEXT NOT NULL, photo TEXT, "
           "created_by INTEGER REFERENCES users(id) ON DELETE SET NULL)")
db.execute(f"CREATE TABLE practice_questions (id INTEGER PRIMARY KEY AUTOINCREMENT, "
           "user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE, "
           f"disaster TEXT NOT NULL CHECK(disaster IN ({DISASTERS})), type TEXT NOT NULL CHECK(type IN ({TYPES})), "
           "text TEXT NOT NULL, options TEXT NOT NULL, answer_index INTEGER NOT NULL CHECK(answer_index >= 0), "
           "explanation TEXT NOT NULL DEFAULT '')")
db.execute(f"CREATE TABLE quiz_results (id INTEGER PRIMARY KEY AUTOINCREMENT, "
           "user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE, "
           f"disaster TEXT NOT NULL CHECK(disaster IN ({DISASTERS})), score INTEGER NOT NULL CHECK(score BETWEEN 0 AND 5), "
           "taken_on TEXT NOT NULL)")

src = sqlite3.connect(f"file:{lessons_src}?mode=ro", uri=True)
for row in src.execute("SELECT disaster, heading, bullets, photo FROM lessons ORDER BY id"):
    db.execute("INSERT INTO lessons (disaster, heading, bullets, photo) VALUES (?,?,?,?)", row)


def user(name, email, password, role):
    salt = base64.b64encode(os.urandom(16)).decode()
    key = hashlib.pbkdf2_hmac("sha256", password.encode(), base64.b64decode(salt), 600_000, 32)
    db.execute("INSERT INTO users (name, email, password_hash, password_salt, role) VALUES (?,?,?,?,?)",
               (name, email, base64.b64encode(key).decode(), salt, role))


user("Cikgu Rosnah", "rosnah@example.com", "Rosnah#2026", "admin")    # id 1
user("Daniel Lim", "daniel@example.com", "daniel123", "user")         # id 2, deleted below
user("Aisyah Tan", "aisyah@example.com", "aisyah123", "user")         # id 3
db.execute("INSERT INTO practice_questions (user_id, disaster, type, text, options, answer_index, explanation) "
           "VALUES (2, 'HAZE', 'TRUE_FALSE', 'Daniel question', 'True\nFalse', 0, '')")
db.execute("DELETE FROM users WHERE id = 2")  # CASCADE removes Daniel's question (id 1), sequences stay ahead
db.execute("INSERT INTO practice_questions (user_id, disaster, type, text, options, answer_index, explanation) "
           "VALUES (3, 'FLOOD', 'TRUE_FALSE', 'Moving flood water only 15 cm deep can knock you down.', 'True\nFalse', 0, "
           "'Fast water is strong.')")
db.execute("INSERT INTO quiz_results (user_id, disaster, score, taken_on) VALUES (3, 'HAZE', 4, '2026-12-01')")
db.execute("INSERT INTO quiz_results (user_id, disaster, score, taken_on) VALUES (3, 'FLOOD', 2, '2026-12-02')")
db.execute("INSERT INTO lessons (disaster, heading, bullets, photo, created_by) "
           "VALUES ('FLOOD', 'Migration test lesson', 'Keep this row\nwith its author', NULL, 1)")
db.execute("PRAGMA user_version = 1")
db.commit()
counts = {t: db.execute(f"SELECT COUNT(*) FROM {t}").fetchone()[0] for t in ("users", "lessons", "practice_questions", "quiz_results")}
seq = dict(db.execute("SELECT name, seq FROM sqlite_sequence").fetchall())
print("v1 written", counts, "seq", seq)
db.close()
