# Session 05 — Validation & Global Exception Handling

> **Duration:** ~1.5 hrs · **Syllabus:** Module 5.5 · **Type:** Concepts + hands-on

## Objectives

By the end of this session, you will:
1. Understand why scattering `if (x == null) return ResponseEntity.notFound()...` across every
   controller method doesn't scale
2. Use Bean Validation annotations (`@NotBlank`, `@Email`) to reject bad input automatically
3. Write a custom, meaningful exception (`StudentNotFoundException`)
4. Centralize all error handling in one place with `@RestControllerAdvice`
5. Return a consistent, structured JSON error body for every failure case

## Outcomes

`StudentController` no longer contains a single `null` check or manual `.notFound().build()`
call — every "this went wrong" case is handled once, in one file, and every error response
(missing student, invalid input) now has the same predictable JSON shape instead of an empty
`404` body.

---

## 1. The problem with Session 03's approach

Look back at `updateStudent` from Session 03:

```java
@PutMapping("/{id}")
public ResponseEntity<Student> updateStudent(@PathVariable Long id, @RequestBody Student student) {
    Student updated = studentService.updateStudent(id, student);
    if (updated == null) {
        return ResponseEntity.notFound().build();
    }
    return ResponseEntity.ok(updated);
}
```

This works, but every method that can fail repeats the same `if (... == null) return
notFound()` shape. Worse: a client that sends `{"name": ""}` with no `email` at all currently
sails straight through — nothing stops bad data from reaching the database. As the API grows,
this ad-hoc error handling multiplies and drifts out of sync (some endpoints check for null,
others forget to; error bodies are empty, giving the client no explanation).

Spring's answer to both problems: **Bean Validation** for rejecting bad input declaratively,
and **`@RestControllerAdvice`** for handling all exceptions from one central place.

## 2. Bean Validation — declaring the rules on the data itself

Add `spring-boot-starter-validation` (already in `pom.xml`), then annotate the entity with
constraints from `jakarta.validation.constraints`:

```java
@Entity
public class Student {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Name is required")
    private String name;

    @NotBlank(message = "Email is required")
    @Email(message = "Email must be a valid email address")
    private String email;

    @NotBlank(message = "Course is required")
    private String course;
    // ...
}
```

- `@NotBlank` — must be non-null and contain at least one non-whitespace character.
- `@Email` — must look like a valid email address.
- The `message` attribute is what gets reported back to the client when the rule fails — write
  these for a human, not for a developer.

These rules only take effect where you tell Spring to check them — which is `@Valid`:

```java
@PostMapping
public ResponseEntity<Student> addStudent(@Valid @RequestBody Student student) {
    ...
}
```

`@Valid` tells Spring MVC: after deserializing the request body into a `Student`, run all its
Bean Validation constraints *before* the method body executes. If any fail, Spring throws a
`MethodArgumentNotValidException` and **your method body never runs at all** — the invalid
`Student` object never reaches `studentService.addStudent(...)`. We added `@Valid` to both
`addStudent` and `updateStudent` (create and replace are the two places a client sends us a
full `Student` payload).

## 3. A custom exception instead of returning `null`

Returning `null` to signal "not found" works, but it's easy to forget a null-check and it
carries no information about *why*. Instead, we throw a dedicated exception:

```java
package com.workshop.studentmanagementsystem.exception;

public class StudentNotFoundException extends RuntimeException {
    public StudentNotFoundException(Long id) {
        super("Student not found with id: " + id);
    }
}
```

It extends `RuntimeException` (unchecked) — callers aren't forced to `catch` it or declare
`throws`, which matters because `StudentService`'s interface methods shouldn't have to
advertise every possible failure in their signatures. `StudentServiceImpl` now throws it
instead of returning `null`/`false`:

```java
@Override
public Student getStudentById(Long id) {
    return studentRepository.findById(id)
            .orElseThrow(() -> new StudentNotFoundException(id));
}

@Override
public Student updateStudent(Long id, Student student) {
    if (!studentRepository.existsById(id)) {
        throw new StudentNotFoundException(id);
    }
    student.setId(id);
    return studentRepository.save(student);
}

@Override
public void deleteStudent(Long id) {
    if (!studentRepository.existsById(id)) {
        throw new StudentNotFoundException(id);
    }
    studentRepository.deleteById(id);
}
```

Note `Optional.orElseThrow(...)` — a cleaner alternative to the `findById(id).orElse(null)`
from Session 04 that we flagged as temporary back then.

## 4. `@RestControllerAdvice` — one place for every error response

An **advice** class intercepts exceptions thrown by *any* controller in the application, so you
write the "what does an error response look like" logic exactly once:

```java
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(StudentNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleStudentNotFound(StudentNotFoundException ex) {
        ErrorResponse error = new ErrorResponse(HttpStatus.NOT_FOUND.value(), ex.getMessage());
        return new ResponseEntity<>(error, HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> fieldErrors = new HashMap<>();
        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.put(fieldError.getField(), fieldError.getDefaultMessage());
        }
        ErrorResponse error = new ErrorResponse(HttpStatus.BAD_REQUEST.value(), "Validation failed", fieldErrors);
        return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
    }
}
```

- `@ExceptionHandler(StudentNotFoundException.class)` — whenever *any* controller method throws
  a `StudentNotFoundException` (uncaught), this method runs instead of the default "500 with a
  stack trace" behavior, producing a `404` with a real message.
- `@ExceptionHandler(MethodArgumentNotValidException.class)` — this is the exception `@Valid`
  throws when validation fails. We pull every field's error message out of
  `ex.getBindingResult().getFieldErrors()` into a `Map<String, String>`, so the client learns
  exactly which fields were wrong and why.
- Both handlers return the same `ErrorResponse` shape (`timestamp`, `status`, `message`, and an
  optional `fieldErrors` map) — a predictable envelope every error from this API now uses.

`StudentController` shrinks accordingly — compare to Session 03: no more `if (updated == null)`,
no more manually building `ResponseEntity.notFound()`. Each method does exactly one thing:

```java
@GetMapping("/{id}")
public ResponseEntity<Student> getStudentById(@PathVariable Long id) {
    return ResponseEntity.ok(studentService.getStudentById(id));
}
```

If `getStudentById` throws, that method's `return` line never finishes — Spring catches the
exception on its way out and routes it to `GlobalExceptionHandler` before it ever reaches the
client as a raw stack trace.

## 5. Run it and see both failure modes

```bash
# 404 — student doesn't exist
curl -i http://localhost:8080/api/students/999

# 400 — missing/invalid fields
curl -i -X POST http://localhost:8080/api/students \
  -H "Content-Type: application/json" \
  -d '{"name":"","email":"not-an-email","course":""}'
```

The first should return:
```json
{"timestamp":"...","status":404,"message":"Student not found with id: 999","fieldErrors":null}
```

The second should return `400` with `fieldErrors` populated for `name`, `email`, and `course` —
try tweaking the request body field by field and watch which errors disappear.

Then re-run every request from Sessions 02–04 with **valid** data — behavior for the success
paths is unchanged; only the failure paths got better.

## 6. Exercise

Add a `@Min(0)` / `@Max(4)` pair of constraints (from `jakarta.validation.constraints`) to a
new `gpa` field on `Student` (type `double`), update the constructor accordingly, and confirm:
- A `POST` with `"gpa": 5.0` returns `400` with a field error for `gpa`.
- A `POST` with `"gpa": 3.7` succeeds.

---

## Checklist before moving on

- [ ] `StudentController` has no manual null checks or `ResponseEntity.notFound()` calls left
- [ ] `GET /api/students/{id}` for a missing id returns `404` with a structured JSON error body
- [ ] `POST`/`PUT` with invalid data returns `400` with per-field error messages
- [ ] You can explain what `@Valid` does and when `MethodArgumentNotValidException` gets thrown
- [ ] You can explain what `@RestControllerAdvice` + `@ExceptionHandler` do together

**Next:** [Session 06 — Spring MVC & Server-Side Views with Thymeleaf →](../session-06-spring-mvc-thymeleaf/README.md)
