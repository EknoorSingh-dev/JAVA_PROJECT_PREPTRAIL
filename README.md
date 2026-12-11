# PrepTrail - Java Console Backend

Console application for placement preparation: practice problems with real Java test-case execution, timed answers, mock interviews and resume check.
Plain Java + JDBC + MySQL. No comments in Java code, covers all Java syllabus topics and DBMS evaluation requirements.

## Setup (MySQL Workbench + Java)
1. Install JDK 17+.
2. Open MySQL Workbench and run `schema.sql` then `seed.sql` (if upgrading from an older DB, run `DROP DATABASE IF EXISTS preptrail;` first).
3. Put your MySQL password in `db.properties`.
4. Windows: `run.bat`   Linux/Mac: `./run.sh`
5. Demo logins: `admin / admin123`, `student1 / student123`, `student2 / student123`

## Question Bank (in MySQL via `seed.sql`)
- 50 MCQ problems (IDs 1-50)
- 50 Java Coding problems (IDs 51-100) with 100 test cases in `test_cases`
- 50 Aptitude problems (IDs 101-150)
- 50 Interview questions (17 HR, 18 Technical, 15 Managerial)

## Java Syllabus Coverage
- OOP & Strategy: `Problem` abstract class (`McqProblem`, `CodingProblem`, `AptitudeProblem`), `ScoringStrategy` interface
- Strings, Arrays, Wrappers: `StringBuilder`, thread-safe `StringBuffer`, 2D array stats, `Integer.parseInt`, `Double.parseDouble`
- Real Coding Judge (`CodeRunner`): compiles & runs Java answers using `javac` + `java` (`ProcessBuilder`) against `test_cases`
- Exceptions: custom exceptions, `try`/`catch`/`finally`, multi-catch, `throws`, try-with-resources
- Collections & Sorting: `ArrayList`, `LinkedList`, `HashSet`, `LinkedHashSet`, `TreeSet`, `HashMap`, `LinkedHashMap`, `TreeMap`, `ArrayDeque`, `PriorityQueue`, `Iterator`, `ListIterator`, `Comparable`, `Comparator`
- Multithreading: `EvaluatorWorker` (`Runnable`), `TimerThread` (`Thread`), `ScoreTask`, `synchronized`, `wait`/`notifyAll` (`JobQueue`), daemon/priority/`getState()`
- Lambdas & Streams: `@FunctionalInterface` (`ProblemCheck`), lambda expressions, method references (`Problem::getTopic`, `System.out::println`), `stream()`, `filter()`, `map()`, `sorted()`, `distinct()`, `skip()`, `limit()`
- Generics: `Page<T>` generic class, generic pagination method, bounded `<T extends Problem>`, wildcard `<? extends Number>`
- File I/O: `FileInputStream`/`FileOutputStream` (report `.bak` backup), `FileReader`/`FileWriter` (CSV import/export & report), `StreamTokenizer` (resume token/number analysis)

## DBMS Evaluation Coverage
- 3NF Normalized Schema: `bookmarks` separated into a junction table with composite PK `(username, problem_id)`
- Foreign Keys with `ON DELETE CASCADE` (`test_cases`, `bookmarks`, `submissions`, `interview_sessions`)
- Indexes: `idx_problems_type_diff`, `idx_submissions_user_prob`
- Views: `v_leaderboard`, `v_problem_stats`
- Trigger: `trg_log_submission` logs every submission into `activity_log`
- Stored Procedure: `sp_user_summary` called from JDBC using `CallableStatement`
- SQL Queries: `JOIN`, `LEFT JOIN`, `GROUP BY`, `HAVING`, `NOT EXISTS` subquery, JDBC transaction (`commit`/`rollback`)
