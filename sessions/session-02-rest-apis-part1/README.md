# Session 02 — Building REST APIs, Part 1 (GET/POST)

> **Duration:** ~2 hrs · **Syllabus:** Module 5.1–5.4 · **Type:** Concepts + hands-on

## Objectives

By the end of this session, you will:
1. Explain what an API is, and what makes an API "RESTful"
2. Understand HTTP methods and how they map to CRUD-style actions
3. Understand resource-based URIs and statelessness
4. Build real `GET` and `POST` endpoints backed by a service layer
5. Understand the difference between `@PathVariable`, `@RequestParam`, and `@RequestBody`
6. Test your API with Postman and `curl`

## Outcomes

The Student Management System gains its first real resource: `/api/students`. You can list
all students, fetch one by id, and create new ones — all backed by an in-memory `StudentService`
that later sessions will upgrade without touching the controller.

---

## 1. What is an API?

An **API (Application Programming Interface)** is a contract that lets one piece of software
ask another to do something, without needing to know how it's implemented internally. A
**web API** does this over HTTP: a client (browser, mobile app, Postman, another server) sends
an HTTP request to a URL, and the server sends back a response — usually JSON.

## 2. REST: an architectural style, not a protocol

**REST (REpresentational State Transfer)** is a set of conventions for designing web APIs
around **resources** (nouns, like "a student" or "a list of students") rather than actions
(verbs, like "getStudentById"). Key principles:

- **Resource-based URIs** — a resource gets a URL, e.g. `/api/students` (the collection) and
  `/api/students/3` (one specific student). Notice there's no verb in the URL — the *HTTP
  method* supplies the verb.
- **Statelessness** — every request contains everything the server needs to process it. The
  server doesn't remember anything about the client between requests (no server-side session
  tied to "what you did last request").
- **Uniform interface** — the same small set of HTTP methods is used consistently across every
  resource in the API, instead of each resource inventing its own action names.

### REST vs. SOAP (briefly)

SOAP is an older, stricter web-service protocol built on XML, with a rigid contract (WSDL) and
built-in support for things like formal transactions. REST is lighter-weight, uses whatever
HTTP already gives you (methods, status codes, headers), and typically exchanges JSON. Nearly
all modern public APIs (and everything in this workshop) are REST, not SOAP.

## 3. HTTP methods for this session

| Method | Meaning | Maps to |
|---|---|---|
| `GET` | Retrieve a resource (safe — never changes data) | Read |
| `POST` | Create a new resource | Create |

*(`PUT` and `DELETE` — Update and Delete — are Session 03.)*

### A preview of status codes

Every HTTP response carries a **status code** telling the client what happened:
- `200 OK` — success, here's your data
- `201 Created` — success, and a new resource now exists
- `404 Not Found` — no resource at that URI
- `400 Bad Request` / `500 Internal Server Error` — something went wrong

Right now, our controller methods just `return` a plain object, and Spring Boot defaults to
`200 OK` for every response — even `POST`, which *should* return `201 Created`, and even a
"student not found" lookup, which *should* return `404`. You'll see this gap yourself in the
exercises below. We fix it properly in **Session 03** using `ResponseEntity`. For this session,
focus on getting `GET`/`POST` working — status-code correctness comes next.

## 4. Look at the new code

### `model/Student.java`

A plain Java object (POJO) — just fields, a constructor, getters and setters. No framework
annotations at all yet. Spring's JSON library (Jackson, pulled in by `spring-boot-starter-web`)
uses the getters/setters via reflection to convert `Student` objects to and from JSON
automatically — that's why we never write JSON-parsing code ourselves.

### `service/StudentService.java` + `StudentServiceImpl.java`

Same interface/implementation pattern as `GreetingService` in Session 01 — a deliberate choice.
`StudentServiceImpl` currently stores students in a `Map<Long, Student>` in memory (seeded with
two students on startup, so `GET` has something to show immediately). **In Session 04, we swap
this implementation for one backed by Spring Data JPA and a real H2 database — and because the
controller only depends on the `StudentService` *interface*, it won't need to change at all.**
This is DI paying off in practice, not just in theory.

### `controller/StudentController.java`

```java
@RestController
@RequestMapping("/api/students")
public class StudentController {

    private final StudentService studentService;

    public StudentController(StudentService studentService) {
        this.studentService = studentService;
    }

    @GetMapping
    public List<Student> getAllStudents() {
        return studentService.getAllStudents();
    }

    @GetMapping("/{id}")
    public Student getStudentById(@PathVariable Long id) {
        return studentService.getStudentById(id);
    }

    @PostMapping
    public Student addStudent(@RequestBody Student student) {
        return studentService.addStudent(student);
    }
}
```

Things to notice:
- `@RequestMapping("/api/students")` on the class sets a **base path** — every method's mapping
  is appended to it. So `@GetMapping` alone means `GET /api/students`.
- `@PathVariable Long id` — extracts `3` out of the URL `/api/students/3` and converts it to a
  `Long`. Use this for **identifying which resource** you mean.
- `@RequestBody Student student` — deserializes the JSON in the request body into a `Student`
  object. Use this for **sending data to create/update a resource**.
- We haven't used `@RequestParam` yet (that's for optional query-string values like
  `?course=IT` for filtering) — you already saw it in Session 01's `HomeController`. You'll use
  it again when we add filtering/search in a later session.

| Annotation | Where the value comes from | Example |
|---|---|---|
| `@PathVariable` | Part of the URL path | `/api/students/{id}` → `3` |
| `@RequestParam` | Query string | `/api/students?course=IT` → `course=IT` |
| `@RequestBody` | The request's JSON body | `{"name": "...", ...}` |

## 5. Run it

Start the app (IntelliJ's ▶ on `StudentManagementSystemApplication`, or `mvn spring-boot:run`
from `project/`).

### Test with `curl`

```bash
# List all students
curl http://localhost:8080/api/students

# Get one student by id
curl http://localhost:8080/api/students/1

# Try a non-existent id — notice you still get 200 OK with an empty body.
# This is the gap Session 03 fixes.
curl -i http://localhost:8080/api/students/999

# Create a new student
curl -X POST http://localhost:8080/api/students \
  -H "Content-Type: application/json" \
  -d '{"name":"Priya Nair","email":"priya.nair@example.com","course":"Computer Science"}'

# Confirm it was added
curl http://localhost:8080/api/students
```

### Test with Postman

1. Open Postman, click **New → HTTP Request**.
2. **GET all students:** method `GET`, URL `http://localhost:8080/api/students`, click **Send**.
   You should see a JSON array with Aditi and Rohan.
3. **GET one student:** change the URL to `http://localhost:8080/api/students/1`, **Send**.
4. **POST a new student:**
   - Method `POST`, URL `http://localhost:8080/api/students`.
   - Go to the **Body** tab → select **raw** → change the dropdown to **JSON**.
   - Enter:
     ```json
     {
       "name": "Priya Nair",
       "email": "priya.nair@example.com",
       "course": "Computer Science"
     }
     ```
   - Click **Send**. You should get the same object back, now with an `id` assigned.
5. Re-run the **GET all students** request — your new student should be in the list.

> **Tip:** Save these three requests into a Postman Collection called "Student Management
> System" — you'll keep adding to it as the API grows in later sessions.

## 6. Exercise

Add a fourth field to `Student` — e.g. `enrollmentYear` (an `int`). Update the constructor,
getters, and setters. Restart the app and confirm:
- The seeded students in `StudentServiceImpl` now need a value for the new field too (add one).
- A `POST` request that includes `"enrollmentYear": 2026` in its JSON body correctly stores and
  returns it.

This is worth doing by hand to see how little code changes: Jackson picks up new fields
automatically from the POJO — no manual JSON mapping required.

---

## Checklist before moving on

- [ ] You can explain the difference between an API and a REST API
- [ ] You can state what `@PathVariable`, `@RequestParam`, and `@RequestBody` are each for
- [ ] `GET /api/students` and `GET /api/students/{id}` work in Postman or curl
- [ ] `POST /api/students` creates a new student and returns it with an assigned `id`
- [ ] You observed that a lookup for a non-existent id still returns `200 OK` — and understand
      why that's a problem we'll fix next session

**Next:** [Session 03 — Building REST APIs, Part 2 (PUT/DELETE, status codes) →](../session-03-rest-apis-part2/README.md)
