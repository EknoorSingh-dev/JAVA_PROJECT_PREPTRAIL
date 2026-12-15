# PrepTrail

Java console application for placement preparation with MySQL (JDBC), practice problems (MCQ, Java coding judge, aptitude), timed mock interviews, progress reports, and resume analysis.

## Setup

1. Install JDK 17+ and MySQL 8.
2. Run `schema.sql` and `seed.sql` in MySQL Workbench.
3. Update `db.properties` with your MySQL username and password.
4. Run `run.bat` (Windows) or `./run.sh` (Linux/Mac).

## Demo Logins

- Admin: `admin` / `admin123`
- Student: `student1` / `student123`, `student2` / `student123`

## Features

- Student and Admin Login
- Practice Problems (MCQ, Coding and Aptitude)
- Problem Filtering and Sorting
- Mock Interview System
- Resume Analysis
- Student Progress Tracking
- Bookmarks and Leaderboard
- Multithreaded Evaluation
- MySQL Database Integration

## Technologies Used

- Java
- JDBC
- MySQL
- Object-Oriented Programming
- Multithreading

## Project Structure

- app: Main application and console modules
- dao: Database operations
- model: Application data classes
- service: Business logic
- exceptions: Custom exceptions
- threads: Multithreading implementation
- util: Utility classes
- strategy: Scoring strategies
- comparators: Sorting logic
