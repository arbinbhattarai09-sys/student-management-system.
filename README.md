# Student Management System

A desktop app built with Java Swing and MySQL for managing students, courses, grades, GPA and attendance.

Java Programming individual project by Bhattarai Arbin, Sejong University.

## Features
- Login with three roles: admin, teacher and student
- Add, view, update, delete, search and sort students and courses
- Enroll students, give grades and calculate GPA on the 4.5 scale
- Transcript view and CSV export
- Attendance: mark Present, Late or Absent and see each student's attendance %
- Student portal with a student's own grades, GPA and attendance
- Dashboard with totals and charts, plus dark mode
- Security: hashed passwords (PBKDF2), PreparedStatement for every query, and a 30-second lock after 5 wrong logins

## Built with
Java 21, Swing, FlatLaf, MySQL and JDBC, using the DAO pattern.

## How to run
1. Start MySQL and create the `sms` database with the project's tables.
2. Create a `db.properties` file in the project folder with `db.url`, `db.user` and `db.password` for your MySQL.
3. Open the folder in VS Code and run `Main.java`.
