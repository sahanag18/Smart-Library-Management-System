# Smart Library Management System

## Introduction

Smart Library Management System is a desktop Java Swing application for
managing a library catalog, student accounts, book borrowing, returns,
overdue fines and reports. It uses JDBC and SQLite for persistent storage.

## Objectives

- Provide separate administrator and student workflows.
- Use SQLite to retain books, users, students and transactions.
- Prevent duplicate accounts and duplicate ISBN records.
- Record borrowing and returning as database transactions.
- Calculate overdue fines automatically.
- Provide searchable tables and CSV report export.

## Technologies

- Java 17 bytecode
- Java Swing and AWT
- SQLite JDBC
- jBCrypt password hashing
- FlatLaf modern Swing theme
- Apache Maven
- JUnit 5
- Windows Maven Wrapper

## Main Features

- Splash screen and login screen.
- Password show/hide control.
- Student registration.
- Administrator dashboard.
- Student dashboard.
- Book add, edit, search and delete operations.
- Student search, edit and delete operations.
- Available-book issue workflow.
- Administrator "Return a Book" workflow with active-loan search by student
  name, student ID, or book title.
- Borrowing history search and filtering.
- Pending and paid fine management.
- Database-backed reports.
- CSV export.
- Administrator password change.
- Student reservations and database-backed notifications.
- Authorized digital-resource catalogue.
- Separate external purchase catalogue with purchase history.
- Secure logout.

## Project Architecture

```text
Swing GUI
   |
   v
Service classes
   |
   v
DAO classes
   |
   v
JDBC
   |
   v
SQLite: smart_library.db
```

The GUI calls service classes. Services contain validation and business logic.
DAOs use `PreparedStatement` operations and SQLite transactions.

## Database

The database file is `smart_library.db` in the project root.

Tables:

- `users`
- `students`
- `books`
- `borrow_records`
- `fine_records`
- `categories`
- `reservations`
- `notifications`
- `library_settings`
- `digital_resources`
- `purchase_catalogue`
- `purchase_history`

Database relationships:

- `students.user_id` references `users.id`.
- `borrow_records.student_id` references `students.id`.
- `borrow_records.book_id` references `books.id`.
- `fine_records.borrow_record_id` references `borrow_records.id`.
- `fine_records.student_id` references `students.id`.
- `reservations.student_id` and `reservations.book_id` reference the owning
  student and catalogue book.
- `purchase_history` records the authenticated student and purchase catalogue
  item for each external purchase action.

Foreign-key enforcement is enabled for every JDBC connection.

## Requirements

- Windows 10 or 11.
- Java 17 or newer.
- The included JDK is in `oracleJdk-27`.
- Maven is optional because `mvnw.cmd` is included.

## Build

Open PowerShell in the project directory:

```powershell
Set-Location "C:\Users\User\Desktop\JAVA miniproject"
$env:JAVA_HOME=(Resolve-Path ".\oracleJdk-27").Path
$env:Path="$env:JAVA_HOME\bin;$env:Path"
.\mvnw.cmd clean package
```

Build result:

- The executable JAR is stored under `target`.
- JUnit tests run during the Maven package lifecycle.

## Run on Windows

Preferred command:

```bat
run.bat
```

Or run from PowerShell:

```powershell
Set-Location "C:\Users\User\Desktop\JAVA miniproject"
& ".\oracleJdk-27\bin\java.exe" -jar ".\target\smart-library-management-system-1.0.0-jar-with-dependencies.jar"
```

The splash screen appears briefly before the login screen.

## Default Login

Administrator:

```text
Username: admin
Password: admin123
```

Student:

```text
Username: student
Password: student123
```

Passwords are stored as BCrypt hashes, not plaintext.

## Manual Demonstration

1. Login as the administrator.
2. Open the dashboard and confirm database totals.
3. Add, edit, search and delete a test book.
4. Register or update a student.
5. Issue an available book.
6. Confirm that available quantity decreases.
7. Return the book.
8. Confirm available quantity is restored.
9. If overdue, verify fine calculation.
10. Record fine payment.
11. Open borrowing history and reports.
12. Export a CSV report.
13. Logout and login as the seed student.
14. Verify the student dashboard, borrowed books, history, reservations,
    notifications and profile.
15. Open an authorized digital resource.
16. Open a purchase catalogue item and verify purchase history persistence.
17. Close and restart the application to verify persistence.

## Testing

Run all tests:

```powershell
.\mvnw.cmd clean test
```

Run the complete package build:

```powershell
.\mvnw.cmd clean package
```

Test coverage includes authentication, password hashing, book CRUD, student
CRUD, book issuing and returning, fine calculations, duplicate records,
invalid dates, duplicate returns, reservation ownership, notification
ownership, catalogue category/search coverage, digital resources and purchase
history.

The current catalogue contains 65 books. Database initialization repairs only
missing descriptions/generated cover metadata and known corrupted Kannada seed
labels; existing records and user-entered metadata are preserved.

The automated GUI smoke test verifies that the main frames and panels can be
constructed. Manual clicking of every Swing control should still be performed
on the demonstration machine before presentation.

## Java Concepts Demonstrated

- Classes, objects, constructors and access modifiers.
- Encapsulation and method overloading.
- Abstract `User` parent class.
- `Admin` and `Student` inheritance.
- Runtime polymorphism.
- `Identifiable` interface.
- Generics and enumerations.
- Custom exceptions.
- Try/catch/finally and try-with-resources.
- Database transactions.
- Swing workers for login and registration operations.

## 📸 Application Screenshots

### Login Page
![Login Page](screenshots/SL%20login%20page.png)

### Student Dashboard
![Student Dashboard](screenshots/SL%20Dashboard.png)

### Digital Library
![Digital Library](screenshots/SL%20Digital%20Library.png)

### Browse Books
![Browse Books](screenshots/SL%20Browsing%20page.png)

### Borrowed Books
![Borrowed Books](screenshots/SL%20Borrowed%20books.png)

### Purchased Books
![Purchased Books](screenshots/SL%20Purchased%20books.png)

### Reservation Page
![Reservation Page](screenshots/SL%20Reservation.png)

### Profile Page
![Profile Page](screenshots/SL%20Profile%20page.png)