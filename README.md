# Course Selection System Project 2

This Java Swing application extends the course browsing, enrollment, withdrawal, and timetable workflows described in the Project 1 DeepSeek export. The first Git commit reconstructs the console baseline from the available record. The original Maven source folder, data files, and Git history were unavailable, so this build starts with a fresh demo database.

## Build and run

Use JDK 17 or later and Maven 3.9+. Run these commands from the project folder.

```text
mvn clean package
java -jar target/course-selection-system.jar
```

Run `mvn test` to execute the JUnit 4 suite. The packaged JAR includes Derby. The application creates the schema and sample accounts once under `data/courseDB` relative to the working directory. Use the same working directory on each launch to keep using the same database. The `-Dcourse.db` system property can point to a separate database directory.

## Demo accounts and workflows

| Role | Accounts | Actions |
| --- | --- | --- |
| Student | Alice Chen (S001), Ben Lin (S002) | Search courses, enroll, view meeting times and grades, and withdraw from ungraded courses |
| Lecturer | Dr. Morgan (T001), Dr. Patel (T002) | View assigned course rosters and enter or update grades |
| Administrator | Course Office (A001) | Add, edit, and delete courses and assign a lecturer and meeting time |

Choose a local demo profile in the account selector. These sample profiles require no password. Use **Switch account** to return to the selector.

On a fresh database, try enrolling Alice in CS102. The application will ask her to enroll in CS101 first, following Project 1's prerequisite rule. Enroll in CS101 and try CS102 again. CS103 overlaps with CS101. CS105 has one seat, so it can demonstrate the capacity limit with Alice and Ben. A lecturer can grade an enrolled student, and the grade will appear on the student's timetable after switching accounts or restarting.

## Code structure

- `view` contains the three role workspaces and their Swing event handlers.
- `service` owns course validation, all mutation permissions, timetable and enrollment rules, and grading.
- `dao` defines the account, course, and enrollment DAO interfaces. `DaoFactory` creates JDBC implementations scoped to one connection.
- `db` creates the Derby schema automatically and runs service operations in transactions.

The DeepSeek sample saved an enrollment and updated a separate count in two steps. If the second write failed, the count could disagree with the enrollments. Here Derby computes the count from the enrollment rows. The capacity check and insert share a write transaction. `onlyOneStudentCanTakeTheLastSeat` checks the capacity boundary under concurrent requests, and `foreignKeyFailureRollsBackEarlierWritesInTheTransaction` checks rollback.

The supplied Swing sample already used separate tabs and a withdrawal confirmation. This implementation also shows business rule feedback in the GUI and opens the updated timetable immediately after a successful enrollment. The table converts the displayed row index to a model index before acting on it, which is covered by `sortingAndFilteringKeepActionsBoundToTheDisplayedRow`.

Use `git log --oneline --reverse` to see the reconstruction and the subsequent Derby, Swing, testing, and concurrency commits. The commits identify the AI-assisted work as Codex.
