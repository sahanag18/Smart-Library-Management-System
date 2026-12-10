# Smart Library Management System - Viva Preparation

## Architecture
The application follows a four-layer flow:

```text
Swing interface
    -> Service layer
    -> DAO layer
    -> SQLite through JDBC
```

The GUI does not contain complex SQL operations. It calls service methods.
Services validate business rules. DAOs execute SQL using `PreparedStatement`.

## Important Classes

### DatabaseConnection
Creates JDBC connections to `jdbc:sqlite:smart_library.db` and enables SQLite
foreign-key enforcement.

### DatabaseInitializer
Creates tables and default data if they do not already exist. It also
idempotently repairs missing catalogue descriptions and generated cover
metadata while preserving existing non-empty values.

### User, Admin and Student
`User` is an abstract parent class containing shared account fields.
`Admin` and `Student` inherit from `User`. This models the two role types.

### Identifiable
This interface provides a common ID contract for database entities.

### DAO Classes
DAOs perform actual CRUD operations:
- `UserDAO`
- `StudentDAO`
- `BookDAO`
- `BorrowDAO`
- `FineDAO`
- `ReservationDAO`
- `NotificationDAO`
- `DigitalResourceDAO`
- `PurchaseCatalogueDAO`

### Service Classes
Services contain validation and business rules:
- authentication
- book operations
- student registration
- borrowing
- returning
- fines
- reports

### Exception Classes
Custom exceptions explain duplicate records, invalid operations and database
errors in simple application-level messages.

## Java Concepts

### Inheritance
`Admin` and `Student` extend `User`, so shared properties and methods remain in
one parent class.

### Polymorphism
The authentication DAO returns the appropriate concrete object for a role.
Code that accepts `User` can work with both `Admin` and `Student`.

### Interface
`Identifiable` allows entity classes to expose common ID behavior.

### Encapsulation
Model fields are private and accessed through getters and setters.

### Method Overloading
Borrowing and date utility methods provide overloaded entry points.

### Exception Handling
Try/catch/finally and try-with-resources handle database resources and
application errors. Transactions roll back failed operations.

### Generics
Collections such as `List<Book>`, `List<Student>` and `Map<String,Object>` are
generic, preventing accidental use of unrelated object types.

### SwingWorker
Login and registration use `SwingWorker` so database operations do not block
the Swing interface.

## JDBC and SQLite
JDBC provides the Java database API. `DriverManager.getConnection` opens the
SQLite connection. `PreparedStatement` protects against SQL injection and binds
parameters safely.

Digital resources and external purchase items use separate catalogue tables.
Opening a purchase item records the authenticated student and catalogue item in
`purchase_history` without changing physical library stock.

## Borrowing Process
The borrow transaction:
1. Checks the student is eligible.
2. Checks book availability.
3. Checks the student's five-book limit.
4. Inserts a `BORROWED` record.
5. Decreases available quantity.
6. Commits both changes.

If one step fails, the transaction is rolled back.

Active reservations use a database uniqueness rule. Reservation cancellation
and notification updates also require the authenticated student's ID, preventing
cross-student updates.

## Returning and Fines
The overdue days are the difference between the due date and return date.
The fine is five currency units per overdue day.

The return transaction:
1. Finds and validates the active borrow record.
2. Updates the record to `RETURNED`.
3. Restores available quantity.
4. Inserts a pending or paid fine record.
5. Commits the complete operation.

## Important Viva Questions

**Why use MVC-style packages?**  
They separate responsibilities and make the application easier to maintain.

**Why use a DAO layer?**  
The DAO isolates SQL and JDBC code from GUI and service logic.

**Why use PreparedStatement?**  
It binds values safely and is not vulnerable to normal SQL string injection.

**Why use transactions?**  
Borrowing and returning involve multiple database updates that must succeed or
fail together.

**Why use BCrypt?**  
It is an adaptive password hashing algorithm and does not store passwords
directly.

**Why enforce foreign keys?**  
It prevents orphaned student, borrow and fine records.

**How is role-based access implemented?**  
Authentication reads the `role` column and opens the matching dashboard.
