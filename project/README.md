# Student Management System

A full-stack Spring Boot application for managing student records — a REST API backed by
Spring Data JPA and H2, with both a server-rendered UI (Thymeleaf) and a JavaScript frontend
(Fetch API) consuming the same API.

Built incrementally as part of a hands-on [Spring Boot workshop](../README.md) — see
[`../sessions/`](../sessions/) for the session-by-session build log, or check out any
`session-XX-complete` git tag to see the project exactly as it stood after that session.

## Tech stack

- Java 17, Spring Boot 3
- Spring Web (REST), Spring MVC (Thymeleaf views)
- Spring Data JPA + H2 (in-memory database)
- Bean Validation (`spring-boot-starter-validation`)
- Maven

## Running it

```bash
mvn spring-boot:run
```

or run `StudentManagementSystemApplication` directly from your IDE. The app starts on
`http://localhost:8080`.

## Using it

| What | Where |
|---|---|
| Home page (links to everything below) | `http://localhost:8080/` |
| Server-rendered UI (Thymeleaf) | `http://localhost:8080/students` |
| Client-rendered UI (Fetch API) | `http://localhost:8080/app/index.html` |
| REST API | `http://localhost:8080/api/students` |
| H2 database console | `http://localhost:8080/h2-console` (JDBC URL: `jdbc:h2:mem:studentdb`, user `sa`, blank password) |

### REST API

| Method | URL | Description |
|---|---|---|
| `GET` | `/api/students` | List all students |
| `GET` | `/api/students/{id}` | Get one student |
| `POST` | `/api/students` | Create a student |
| `PUT` | `/api/students/{id}` | Update a student |
| `DELETE` | `/api/students/{id}` | Delete a student |

A `Student` looks like:

```json
{
  "id": 1,
  "name": "Aditi Sharma",
  "email": "aditi.sharma@example.com",
  "course": "Computer Engineering"
}
```

`name` and `course` must be non-blank; `email` must be a valid email address. Invalid input
returns `400` with a `fieldErrors` map; an unknown `id` returns `404` — both with a JSON body
describing what went wrong.

## Running the tests

```bash
mvn test
```

`StudentControllerTest` exercises the full API against a real (in-memory H2) database:
create/read/update/delete, validation failures, and not-found handling.

## Running it in Docker

```bash
docker build -t student-management-system .
docker run -p 8080:8080 student-management-system
```

The image is a multi-stage build: Maven compiles and packages the jar in the first stage, and
only the resulting jar plus a JRE ship in the final image.

## Project structure

```
src/main/java/com/workshop/studentmanagementsystem/
├── controller/     REST + MVC controllers
├── service/        Business logic (interface + implementation)
├── repository/     Spring Data JPA repository
├── model/          JPA entities
└── exception/      Custom exceptions + centralized error handling

src/main/resources/
├── templates/      Thymeleaf views
├── static/         CSS, and the plain JS frontend under static/app/
└── application.properties
```
