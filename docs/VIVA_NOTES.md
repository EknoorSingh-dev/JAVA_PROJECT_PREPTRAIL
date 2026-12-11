# Viva Notes (Java + DBMS)

## Java Concepts
1. Producer-consumer: student thread calls `JobQueue.put()`; `Evaluator-Thread` calls `take()`. `put` waits when full, `take` waits when empty, `notifyAll` wakes the other side.
2. Why `synchronized` on `addPoints`, `updateStreak`, `grade`? Prevents race conditions when multiple threads access shared state.
3. `start()` vs `run()`: `start()` creates a new OS thread; `run()` executes synchronously on the caller thread.
4. `TimerThread`: sleeps 1s in a loop; main calls `interrupt()` when answer is submitted, then `join()`.
5. Daemon threads: `Evaluator-Thread` and `Timer-Thread` are daemon so they don't block JVM exit.
6. Coding Judge (`CodeRunner`): writes submitted code to a temp directory, compiles via `javac` and runs each `TestCase` via `java` with stdin/stdout and a 3s timeout.
7. Lambdas & Streams: `@FunctionalInterface ProblemCheck`, method references (`Problem::getTopic`), lazy pipelines with `filter`, `map`, `distinct`, `sorted`, `skip`, `limit`.
8. Generics: `Page<T>` for paginated display, `<T extends Problem>` bounded type, `List<? extends Number>` upper-bounded wildcard.
9. File I/O: `FileWriter`/`FileReader` for CSV export/import, `FileInputStream`/`FileOutputStream` for byte-stream `.bak` backup, `StreamTokenizer` for counting resume words and numbers.
10. `StringBuffer` vs `StringBuilder`: `StringBuffer` is synchronized (thread-safe for `evalLog`); `StringBuilder` is faster for single-thread string building.

## DBMS Concepts
1. Normalization (3NF): `bookmarks` was moved out of `users` into its own table with composite PK `(username, problem_id)` so there are no comma-separated multi-valued attributes (1NF).
2. Referential Integrity: `test_cases`, `bookmarks`, `submissions`, and `interview_sessions` reference `users`/`problems` with `FOREIGN KEY ... ON DELETE CASCADE`.
3. Transaction: `SubmissionDao.saveWithPoints()` sets `autoCommit(false)`, inserts the submission, updates user points/streak, and calls `commit()` (or `rollback()` on error).
4. PreparedStatement & CallableStatement: `PreparedStatement` prevents SQL injection; `CallableStatement` invokes stored procedure `sp_user_summary(?)`.
5. Trigger (`trg_log_submission`): automatically inserts an audit record into `activity_log` after every `INSERT` on `submissions`.
6. Views & Subqueries: `v_leaderboard`, `v_problem_stats`, and `NOT EXISTS` subquery in `ProblemDao.unsolvedIds()` for unsolved problems.
