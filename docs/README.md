# Screens, diagrams and demo clips

| Folder | What is inside |
|---|---|
| [`screens/`](screens) | 22 screenshots of the finished app, numbered in the order a student and then an admin meet them. |
| [`gifs/`](gifs) | Five short clips cut from the demo video, at 2x speed. |
| [`diagrams/`](diagrams) | The database diagrams and the flowcharts, as PNG. The editable sources are in [`diagrams/drawio/`](diagrams/drawio) and open in [draw.io](https://app.diagrams.net). |

## Database

ReadyMY keeps everything in one SQLite file, `ReadyMY.db`, through Room. There are four tables:

| Table | Holds | When its owner is deleted |
|---|---|---|
| `users` | name, email, salted password hash, role (student or admin) | |
| `lessons` | the guide steps for each disaster, with the admin who wrote them | the lesson stays, `created_by` becomes empty (`SET NULL`) |
| `practice_questions` | the true/false, multiple-choice and scenario questions a student writes | deleted with the student (`CASCADE`) |
| `quiz_results` | one row per finished quiz: disaster, score out of 5, date | deleted with the student (`CASCADE`) |

| Entity-relationship diagram | Table schema |
|:---:|:---:|
| <img src="diagrams/erd.png" width="420"> | <img src="diagrams/schema.png" width="420"> |

## Flowcharts

The flowcharts follow ISO 5807 symbols. Dashed lines show where a step reads or writes the database.

| # | Flow | File |
|---|---|---|
| 1 | Log in and sign up, then route by role | [`flow-1-login.png`](diagrams/flow-1-login.png) |
| 2 | A student's Home and navigation | [`flow-2-student.png`](diagrams/flow-2-student.png) |
| 3 | Learning a disaster: guide, cards, videos | [`flow-3-learn.png`](diagrams/flow-3-learn.png) |
| 4a | Taking a quiz: five questions (two easy, two medium, one hard), the timer and feedback | [`flow-4a-quiz-questions.png`](diagrams/flow-4a-quiz-questions.png) |
| 4b | After the quiz: practising mistakes, then the result and badges | [`flow-4b-quiz-practice.png`](diagrams/flow-4b-quiz-practice.png) |
| 5 | My practice: add, view, edit, delete a question | [`flow-5-practice.png`](diagrams/flow-5-practice.png) |
| 6a | Admin: list users, change a role, delete a user | [`flow-6a-admin-users.png`](diagrams/flow-6a-admin-users.png) |
| 6b | Admin: add, edit and delete lessons | [`flow-6b-admin-lessons.png`](diagrams/flow-6b-admin-lessons.png) |

The screen maps [`screens-1-student.png`](diagrams/screens-1-student.png) and [`screens-2-admin.png`](diagrams/screens-2-admin.png) show how the student and admin screens connect.
