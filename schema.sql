CREATE DATABASE IF NOT EXISTS preptrail;
USE preptrail;

CREATE TABLE IF NOT EXISTS users (
  username VARCHAR(30) PRIMARY KEY,
  password VARCHAR(100) NOT NULL,
  role VARCHAR(10) NOT NULL DEFAULT 'STUDENT',
  streak INT NOT NULL DEFAULT 0,
  last_active VARCHAR(12),
  points INT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS problems (
  id INT PRIMARY KEY,
  title VARCHAR(120) NOT NULL,
  topic VARCHAR(40) NOT NULL,
  language VARCHAR(20) NOT NULL,
  difficulty VARCHAR(10) NOT NULL,
  type VARCHAR(12) NOT NULL,
  statement TEXT NOT NULL,
  answer_key TEXT NOT NULL,
  extra TEXT
);

CREATE TABLE IF NOT EXISTS test_cases (
  id INT AUTO_INCREMENT PRIMARY KEY,
  problem_id INT NOT NULL,
  input_data TEXT NOT NULL,
  expected_output TEXT NOT NULL,
  is_sample TINYINT(1) NOT NULL DEFAULT 1,
  FOREIGN KEY (problem_id) REFERENCES problems(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS bookmarks (
  username VARCHAR(30) NOT NULL,
  problem_id INT NOT NULL,
  saved_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (username, problem_id),
  FOREIGN KEY (username) REFERENCES users(username) ON DELETE CASCADE,
  FOREIGN KEY (problem_id) REFERENCES problems(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS submissions (
  id INT AUTO_INCREMENT PRIMARY KEY,
  username VARCHAR(30) NOT NULL,
  problem_id INT NOT NULL,
  submitted_code TEXT,
  status VARCHAR(20) NOT NULL,
  passed_cases INT NOT NULL DEFAULT 0,
  total_cases INT NOT NULL DEFAULT 0,
  correct TINYINT(1) NOT NULL,
  points INT NOT NULL DEFAULT 0,
  submitted_at VARCHAR(25) NOT NULL,
  FOREIGN KEY (username) REFERENCES users(username) ON DELETE CASCADE,
  FOREIGN KEY (problem_id) REFERENCES problems(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS interview_questions (
  id INT PRIMARY KEY,
  type VARCHAR(12) NOT NULL,
  question TEXT NOT NULL,
  keywords TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS interview_sessions (
  id INT AUTO_INCREMENT PRIMARY KEY,
  username VARCHAR(30) NOT NULL,
  type VARCHAR(12) NOT NULL,
  score DOUBLE NOT NULL,
  taken_at VARCHAR(25) NOT NULL,
  details TEXT,
  FOREIGN KEY (username) REFERENCES users(username) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS activity_log (
  id INT AUTO_INCREMENT PRIMARY KEY,
  username VARCHAR(30),
  action VARCHAR(40),
  details VARCHAR(200),
  logged_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_problems_type_diff ON problems(type, difficulty);
CREATE INDEX idx_submissions_user_prob ON submissions(username, problem_id);

CREATE OR REPLACE VIEW v_leaderboard AS
SELECT u.username, u.points, u.streak, COUNT(s.id) AS attempts,
       COALESCE(SUM(CASE WHEN s.correct = 1 THEN 1 ELSE 0 END), 0) AS solved
FROM users u
LEFT JOIN submissions s ON u.username = s.username
WHERE u.role = 'STUDENT'
GROUP BY u.username, u.points, u.streak
ORDER BY u.points DESC, u.username;

CREATE OR REPLACE VIEW v_problem_stats AS
SELECT p.id, p.title, p.type, p.topic, p.difficulty,
       COUNT(s.id) AS total_attempts,
       COALESCE(SUM(s.correct), 0) AS accepted_count,
       ROUND(COALESCE(SUM(s.correct) * 100.0 / NULLIF(COUNT(s.id), 0), 0), 1) AS acceptance_rate
FROM problems p
LEFT JOIN submissions s ON p.id = s.problem_id
GROUP BY p.id, p.title, p.type, p.topic, p.difficulty;

DROP TRIGGER IF EXISTS trg_log_submission;
DELIMITER //
CREATE TRIGGER trg_log_submission
AFTER INSERT ON submissions
FOR EACH ROW
BEGIN
  INSERT INTO activity_log (username, action, details)
  VALUES (NEW.username, 'SUBMISSION', CONCAT('Problem #', NEW.problem_id, ' -> ', NEW.status, ' (', NEW.passed_cases, '/', NEW.total_cases, ')'));
END //
DELIMITER ;

DROP PROCEDURE IF EXISTS sp_user_summary;
DELIMITER //
CREATE PROCEDURE sp_user_summary(IN p_username VARCHAR(30))
BEGIN
  SELECT u.username, u.points, u.streak,
         COUNT(DISTINCT CASE WHEN s.correct = 1 THEN s.problem_id END) AS solved_problems,
         COUNT(s.id) AS total_attempts,
         ROUND(COALESCE(SUM(s.correct) * 100.0 / NULLIF(COUNT(s.id), 0), 0), 1) AS accuracy_pct,
         (SELECT COUNT(*) FROM bookmarks b WHERE b.username = u.username) AS bookmark_count,
         (SELECT COUNT(*) FROM interview_sessions iv WHERE iv.username = u.username) AS interviews_taken,
         (SELECT ROUND(COALESCE(AVG(iv.score), 0), 1) FROM interview_sessions iv WHERE iv.username = u.username) AS avg_interview_score
  FROM users u
  LEFT JOIN submissions s ON u.username = s.username
  WHERE u.username = p_username
  GROUP BY u.username, u.points, u.streak;
END //
DELIMITER ;
