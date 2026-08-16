# Session 08 — Capstone: Polish, Test, and Publish to GitHub

> **Duration:** ~1.5 hrs · **Syllabus:** Course Outcome CO6 · **Type:** Capstone

## Objectives

By the end of this session, you will:
1. Replace manual curl/Postman checks with a real automated test suite
2. Tie together everything built since Session 01 into one coherent home page
3. (Optional) Containerize the application with Docker
4. Document the project the way any real GitHub repository should be documented
5. Publish your finished workshop repository to GitHub

## Outcomes

The Student Management System is "done": tested automatically, discoverable from a single home
page instead of three URLs you have to already know, documented for a stranger reading the repo
for the first time, and pushed to your own GitHub account as a portfolio piece.

---

## 1. Recap: what you built

| Session | Added |
|---|---|
| 01 | Spring Boot fundamentals, IoC/DI, a running app |
| 02 | `GET`/`POST` REST endpoints, in-memory storage |
| 03 | `PUT`/`DELETE`, proper HTTP status codes via `ResponseEntity` |
| 04 | Spring Data JPA + H2 — real persistence, zero controller changes |
| 05 | Bean Validation + centralized exception handling |
| 06 | A Thymeleaf server-rendered UI at `/students` |
| 07 | A JavaScript/Fetch UI at `/app/index.html` |

Every layer — model, repository, service, controller — was written once and reused by all three
front ends. That reuse is the payoff of the dependency-injection-based design from Session 01.

## 2. Automated tests

Every session so far, you verified behavior by hand — curl, Postman, a browser. That doesn't
scale, and it proves nothing to the *next* person who changes this code. `StudentControllerTest`
(new this session) automates the exact checks you've been doing manually since Session 02:

```java
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class StudentControllerTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void creatingAndFetchingAStudentRoundTrips() {
        Student newStudent = new Student(null, "Test Student", "test.student@example.com", "Testing 101");

        ResponseEntity<Student> createResponse = restTemplate.postForEntity("/api/students", newStudent, Student.class);
        assertThat(createResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        ...
    }
    // ... invalid input -> 400, unknown id -> 404, update + delete
}
```

- `@SpringBootTest(webEnvironment = RANDOM_PORT)` starts the **real application** — real
  `DispatcherServlet`, real embedded Tomcat on a free port, real H2 database — and
  `TestRestTemplate` is a client Spring Boot auto-configures specifically to call it. This is an
  **integration test**: it exercises the whole stack (controller → service → repository →
  database) in one go, not a single class in isolation.
- Each test creates its *own* student rather than assuming specific ids exist — tests that
  depend on execution order or leftover state from other tests are a common source of "works on
  my machine" flakiness. Notice none of these tests assume the seeded Aditi/Rohan records are
  present, or that a particular id is free.
- The invalid-input test (`creatingStudentWithInvalidDataReturns400WithFieldErrors`) and the
  unknown-id test (`gettingUnknownStudentReturns404`) automate exactly what you checked by hand
  with curl in Sessions 03 and 05.

Run the whole suite:

```bash
cd project
mvn test
```

You should see `Tests run: 6, Failures: 0, Errors: 0` across the two test classes (the original
`StudentManagementSystemApplicationTests` context-load check from Session 01, plus the five new
ones).

## 3. Polish: one home page instead of three URLs

Since Session 07, reaching this app meant already knowing to type `/students`, `/app/index.html`,
or `/api/students` — nothing tied them together. `HomeController`'s `/` route, unchanged since
Session 01's "Hello, World," gets upgraded from a plain-text greeting into a real Thymeleaf home
page:

```java
@Controller
public class HomeController {

    private final GreetingService greetingService;

    public HomeController(GreetingService greetingService) {
        this.greetingService = greetingService;
    }

    @GetMapping("/")
    public String home(@RequestParam(defaultValue = "Student") String name, Model model) {
        model.addAttribute("greeting", greetingService.greet(name));
        return "index";
    }

}
```

Notice what *didn't* need to change: `GreetingService` (Session 01) is still injected and still
does its one job — producing a greeting string. Only `HomeController` changed, from
`@RestController` returning a raw string to `@Controller` returning a view name, and `index.html`
(new) links out to every interface you built: `/students`, `/app/index.html`, `/api/students`,
and `/h2-console`. Run the app and open `http://localhost:8080/` to see it.

## 4. (Optional) Containerize with Docker

Docker wasn't part of the Session 00 prerequisites, so treat this section as a bonus if you have
it installed ([get Docker Desktop](https://www.docker.com/products/docker-desktop/) if you want
to try it) — everything else in this workshop works without it.

`project/Dockerfile` is a two-stage build: the first stage compiles the jar with Maven, the
second copies just the built jar into a slim JRE-only image (no Maven, no source code, no build
cache in the final image):

```dockerfile
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B dependency:go-offline
COPY src ./src
RUN mvn -B clean package -DskipTests

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/student-management-system-0.0.1-SNAPSHOT.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
```

Build and run it:

```bash
cd project
docker build -t student-management-system .
docker run -p 8080:8080 student-management-system
```

Visit `http://localhost:8080/` exactly as before — from inside the container, it's the same
application. (The H2 database is still in-memory, so data resets every time the container
restarts, same as running it locally.)

## 5. Document it: `project/README.md`

A repository without a README is unusable to anyone who isn't you, three months from now
included. `project/README.md` (new this session) documents the finished project the way a real
GitHub repo should: what it is, how to run it, every endpoint, how to test it, how to
containerize it, and the source layout. Skim it now — this is what a recruiter, a teammate, or
future-you opens first.

## 6. Publish to GitHub

This entire repository — every session's README plus the `project/` folder, with a full commit
history and a `session-XX-complete` tag after each session — is what you're publishing.

1. On GitHub, create a new **empty** repository (no README/license/`.gitignore` — you already
   have all of those). Copy its URL.
2. Connect your local repo to it and push everything, tags included:
   ```bash
   git remote add origin <your-repository-url>
   git push -u origin main
   git push --tags
   ```
3. On GitHub, confirm: the code is there, the commit history shows eight sessions' worth of
   incremental progress, and the tags (`session-01-complete` through `session-08-complete`) are
   visible under the repo's **Tags** page.

That commit history *is* the portfolio piece — it shows not just a finished app, but how it was
built, one working, tested increment at a time.

---

## Checklist — you're done when

- [ ] `mvn test` passes (`StudentManagementSystemApplicationTests` + `StudentControllerTest`)
- [ ] `http://localhost:8080/` shows a real home page linking to all three UIs and the H2 console
- [ ] `project/README.md` accurately describes how to run, use, and test the project
- [ ] (Optional) `docker build` and `docker run` work and the app is reachable at `:8080`
- [ ] Your repository is pushed to GitHub with its full commit history and all
      `session-XX-complete` tags visible

**Congratulations** — you've built a full-stack Java application from a single `@RestController`
to a tested, documented, three-frontend, database-backed system, session by session.
