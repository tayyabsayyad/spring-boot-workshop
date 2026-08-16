# Session 04 — Data Persistence with Spring Data JPA & H2

> **Duration:** ~2.5 hrs · **Syllabus:** Module 4.4–4.5 · **Type:** Concepts + hands-on

## Objectives

By the end of this session, you will:
1. Understand what an ORM is and the problem it solves
2. Set up an embedded H2 database
3. Turn `Student` into a real database-backed entity with `@Entity`, `@Id`, `@GeneratedValue`
4. Use `JpaRepository` to get full CRUD with (almost) no code
5. Understand `application.properties` configuration for a datasource and JPA
6. Inspect the actual database via the H2 web console

## Outcomes

`/api/students` now reads from and writes to a real (in-memory) relational database instead of
a `Map`. Every endpoint behaves identically from the outside — because `StudentController` and
the `StudentService` interface never changed. Only `StudentServiceImpl`'s storage mechanism
did. That's the payoff of the DI-based design from Sessions 01–03.

---

## 1. What is an ORM, and why do we want one?

Without an ORM, talking to a database from Java means writing raw JDBC: opening a `Connection`,
writing SQL strings by hand, mapping each `ResultSet` row into an object field by field, closing
resources carefully to avoid leaks. It works, but it's repetitive and error-prone, and every
entity needs the same boilerplate rewritten.

An **ORM (Object-Relational Mapper)** bridges the gap between Java objects and relational
database tables: you describe the mapping once (which class → which table, which field → which
column), and the ORM generates the SQL for you. **Hibernate** is the ORM Spring Boot uses by
default. **JPA (Jakarta Persistence API)** is the *standard interface* Hibernate implements —
you code against JPA's annotations and interfaces, and Hibernate does the actual work
underneath. **Spring Data JPA** is a further layer on top of JPA that eliminates almost all the
remaining boilerplate — that's what we're using here.

## 2. H2: an embedded database for development

**H2** is a lightweight, pure-Java database that can run **in-memory** — no separate database
server to install or manage. It's ideal for learning and for tests: the schema resets every
time the app restarts, so you always start from a known state. (In a real production app you'd
point the same JPA setup at PostgreSQL or MySQL instead — the `@Entity`/`JpaRepository` code
wouldn't change, only the datasource configuration would.)

## 3. New dependencies (`pom.xml`)

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-jpa</artifactId>
</dependency>

<dependency>
    <groupId>com.h2database</groupId>
    <artifactId>h2</artifactId>
    <scope>runtime</scope>
</dependency>
```

`spring-boot-starter-data-jpa` pulls in Hibernate, Spring Data JPA, and JDBC infrastructure.
The H2 driver is `runtime`-scoped: our code never imports H2 classes directly — Spring just
needs the driver on the classpath at runtime to connect to `jdbc:h2:mem:...`.

## 4. Configuration (`application.properties`)

```properties
# H2 in-memory database
spring.datasource.url=jdbc:h2:mem:studentdb
spring.datasource.driver-class-name=org.h2.Driver
spring.datasource.username=sa
spring.datasource.password=

# H2 web console, for inspecting the database while the app runs
spring.h2.console.enabled=true
spring.h2.console.path=/h2-console

# Let Hibernate create/update tables from our @Entity classes, and log the SQL it runs
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true
```

- `spring.datasource.*` — tells Spring Boot's auto-configuration how to connect: which JDBC
  URL, driver, username/password. This is the "Spring Boot Application Configuration" from
  Module 4.5 in practice — properties are how you configure auto-configured beans without
  writing any Java.
- `spring.jpa.hibernate.ddl-auto=update` — Hibernate inspects your `@Entity` classes and
  creates/updates matching tables automatically. Convenient for learning; in real production
  systems this is usually `validate` or `none`, with schema changes managed by a dedicated
  migration tool instead.
- `spring.jpa.show-sql=true` — prints every SQL statement Hibernate generates to the console.
  Leave this on for now — watching the generated SQL is how you build intuition for what the
  ORM is actually doing.

> **`application.yml` alternative:** the same settings can be written as YAML instead of
> properties — some teams prefer it for nested config:
> ```yaml
> spring:
>   datasource:
>     url: jdbc:h2:mem:studentdb
>   jpa:
>     hibernate:
>       ddl-auto: update
> ```
> Spring Boot supports both formats; **pick one per project**, don't mix `application.properties`
> and `application.yml` for the same keys. This workshop uses `.properties` throughout.

## 5. `Student` becomes a JPA entity

```java
@Entity
public class Student {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private String email;
    private String course;
    // constructors, getters, setters unchanged
}
```

- `@Entity` tells JPA "this class maps to a database table." By default, the table name is the
  class name (`student`) and each field maps to a column of the same name — no extra
  configuration needed for a class this simple.
- `@Id` marks the primary key field.
- `@GeneratedValue(strategy = GenerationType.IDENTITY)` delegates id generation to the
  database itself (an auto-increment column) — this replaces the `AtomicLong` counter we were
  managing by hand in `StudentServiceImpl` since Session 02.

## 6. `StudentRepository` — CRUD with an interface and no implementation

```java
public interface StudentRepository extends JpaRepository<Student, Long> {
}
```

That's the entire file. By extending `JpaRepository<Student, Long>` (entity type, id type),
Spring Data JPA generates an implementation at startup with `findAll()`, `findById(id)`,
`save(entity)`, `deleteById(id)`, `existsById(id)`, `count()`, and more — all backed by real
SQL against the `student` table. You never write an implementation class; Spring builds one
via a dynamic proxy based on the interface signature.

## 7. `StudentServiceImpl` — swapping storage, keeping the contract

Compare this to the `Map`-based version from Sessions 02–03:

```java
@Service
public class StudentServiceImpl implements StudentService {

    private final StudentRepository studentRepository;

    public StudentServiceImpl(StudentRepository studentRepository) {
        this.studentRepository = studentRepository;
        if (studentRepository.count() == 0) {
            addStudent(new Student(null, "Aditi Sharma", "aditi.sharma@example.com", "Computer Engineering"));
            addStudent(new Student(null, "Rohan Mehta", "rohan.mehta@example.com", "Information Technology"));
        }
    }

    @Override
    public List<Student> getAllStudents() {
        return studentRepository.findAll();
    }

    @Override
    public Student getStudentById(Long id) {
        return studentRepository.findById(id).orElse(null);
    }

    @Override
    public Student addStudent(Student student) {
        return studentRepository.save(student);
    }

    @Override
    public Student updateStudent(Long id, Student student) {
        if (!studentRepository.existsById(id)) {
            return null;
        }
        student.setId(id);
        return studentRepository.save(student);
    }

    @Override
    public boolean deleteStudent(Long id) {
        if (!studentRepository.existsById(id)) {
            return false;
        }
        studentRepository.deleteById(id);
        return true;
    }

}
```

Notice what **didn't** change: the `StudentService` interface, and every method signature. Only
the field (`StudentRepository` instead of a `Map`) and each method body changed. This is exactly
what the Session 02 README promised — `StudentController` depends on the `StudentService`
*interface*, so it needed zero changes for this entire session. `findById(id).orElse(null)`
also deserves a note: `JpaRepository.findById` returns an `Optional<Student>` (forcing you to
think about the "not found" case at the type level); we unwrap it to `null` here only to keep
`StudentService`'s existing method signature — you'll see a cleaner way to handle this in
Session 05 when we introduce proper exception handling.

## 8. Run it and watch the SQL

Start the app and look at the console output. Before anything else runs, you should see
Hibernate create the table:

```
Hibernate:
    create table student (
        id bigint generated by default as identity,
        course varchar(255),
        email varchar(255),
        name varchar(255),
        primary key (id)
    )
```

Then re-run every request from Sessions 02–03 (`GET`, `POST`, `PUT`, `DELETE` on
`/api/students`) — they should behave **identically to before**, but now watch the console:
every request logs the actual `select`/`insert`/`update`/`delete` SQL Hibernate ran.

## 9. Inspect the database with the H2 console

1. With the app running, open `http://localhost:8080/h2-console` in a browser.
2. On the login screen, set **JDBC URL** to `jdbc:h2:mem:studentdb` (must match
   `spring.datasource.url` exactly), username `sa`, password blank.
3. Click **Connect**.
4. In the left tree, click on the `STUDENT` table, then run:
   ```sql
   SELECT * FROM STUDENT;
   ```
   You should see the same rows your API is returning as JSON — same data, two different views
   of it.

> Because the database is in-memory, this data disappears every time you stop the app. That's
> expected, and fine for this workshop.

## 10. Exercise

Add a `findByCourse(String course)` method to `StudentRepository`:

```java
List<Student> findByCourse(String course);
```

Spring Data JPA generates the implementation purely from the method name — no SQL, no
`@Query`, nothing. Wire up a temporary `@GetMapping("/api/students/by-course")` (using
`@RequestParam String course`, from Session 02) in `StudentController` that calls it, test it
with a course value you know exists, then remove the temporary endpoint once you've seen it
work — we'll build proper filtering later in the workshop.

---

## Checklist before moving on

- [ ] You can explain what an ORM does and how JPA/Hibernate/Spring Data JPA relate to each other
- [ ] `Student` is annotated `@Entity` with `@Id` and `@GeneratedValue`
- [ ] `StudentRepository extends JpaRepository<Student, Long>` and you never wrote an
      implementation for it
- [ ] All of Sessions 02–03's `GET`/`POST`/`PUT`/`DELETE` requests still work, now against H2
- [ ] You can view the `STUDENT` table's contents through the H2 console
- [ ] You can explain why `StudentController` needed zero changes this session

**Next:** [Session 05 — Validation & Global Exception Handling →](../session-05-validation-exception-handling/README.md)
