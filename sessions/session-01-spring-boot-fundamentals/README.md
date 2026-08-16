# Session 01 — Spring & Spring Boot Fundamentals

> **Duration:** ~2 hrs · **Syllabus:** Module 4.1–4.2 · **Type:** Concepts + first running app

## Objectives

By the end of this session, you will:
1. Explain what the Spring Framework is and the problem it solves (IoC / DI)
2. Understand the Spring container: beans, `ApplicationContext`, dependency injection
3. Explain why Spring Boot exists: auto-configuration and starter dependencies
4. Create your first Spring Boot application and understand `@SpringBootApplication`
5. See dependency injection working with your own eyes, not just in theory

## Outcomes

You will have a running Spring Boot application — the starting point of the **Student
Management System** you'll build for the rest of the workshop — with a REST endpoint served by
a controller that receives its dependencies from the Spring container instead of creating them
itself.

---

## 1. Why Spring? The problem it solves

Imagine a `HomeController` that needs a `GreetingService`. Without Spring, you'd write:

```java
public class HomeController {
    private final GreetingService greetingService = new EnglishGreetingService();
}
```

This looks harmless until:
- You want to swap `EnglishGreetingService` for a `HindiGreetingService` — you must edit and
  recompile `HomeController`.
- `EnglishGreetingService` itself needs other objects (a database connection, a config value) —
  now `HomeController` has to know how to build all of that too.
- You want to test `HomeController` in isolation, with a fake `GreetingService` — you can't,
  because it's hardwired to a concrete class.

Every class that builds its own dependencies becomes tightly coupled to *how* those dependencies
are constructed. In a real application with hundreds of classes, this turns into a tangle no one
can safely change.

**Spring's core idea:** classes should *declare* what they need (usually via their constructor),
and something else — a container — should be responsible for constructing objects and wiring
those dependencies together. This is called **Dependency Injection (DI)**, and the principle
behind it is **Inversion of Control (IoC)**: control over *object creation and wiring* is
inverted — it moves out of your classes and into the framework.

```java
public class HomeController {
    private final GreetingService greetingService; // declared, not constructed

    public HomeController(GreetingService greetingService) { // Spring supplies this
        this.greetingService = greetingService;
    }
}
```

Now `HomeController` doesn't know or care which `GreetingService` implementation it gets, how
it was built, or what *that* object needed. Swapping implementations, mocking dependencies in
tests, and managing object lifecycles all become the container's job.

### A brief history

Spring emerged in the early 2000s as a reaction to the heavy, XML-configuration-and-interfaces
ceremony of J2EE's EJB model. Rod Johnson's core insight — plain Java objects ("POJOs"), wired
together by a lightweight container via DI — became the **Spring Framework**. Over two decades
it grew into an umbrella of modules, and eventually **Spring Boot** (2014) was built on top of
it to eliminate the mountain of manual configuration Spring had accumulated by then.

## 2. The Spring container: beans and `ApplicationContext`

- A **bean** is simply an object whose lifecycle (creation, wiring, destruction) is managed by
  Spring instead of by your own code with `new`.
- The **`ApplicationContext`** is the container: it scans your code, creates beans, resolves
  which bean should be injected where, and hands out fully-wired objects on demand.
- Spring decides *which class* becomes a bean via **stereotype annotations** — `@Component`
  (generic), `@Service` (business logic), `@Repository` (data access), `@Controller` /
  `@RestController` (web layer). These are all specializations of `@Component`.
- Spring decides *where a bean is needed* by looking at constructor parameters (or, less
  preferably, `@Autowired` fields) and matching them by type.

You'll rarely call `ApplicationContext` methods directly in this workshop — Spring Boot manages
it for you. What matters is understanding that **annotations are declarations, not actions**:
`@Service` doesn't "run" anything, it tells the container "this class is available to be
injected elsewhere."

## 3. Spring Modules (overview)

The Spring Framework is really a family of modules, each solving one concern. You won't touch
most of these directly, but it helps to know what's under the hood:

| Module | Concern |
|---|---|
| **Spring Core** | The IoC container itself — beans, DI |
| **Spring MVC** | Web layer — controllers, routing (Session 06) |
| **Spring Data** | Repository abstractions over databases (Session 04) |
| **Spring Security** | Authentication & authorization (not covered in this workshop) |
| **Spring Boot** | Auto-configuration + starters wrapping all of the above |

## 4. Why Spring Boot?

Classic Spring required you to manually configure the `DispatcherServlet`, an embedded/external
server, a JSON converter, dozens of beans — all before writing a single line of business logic.
Spring Boot removes that ceremony via two mechanisms:

- **Starter dependencies** — a single dependency like `spring-boot-starter-web` pulls in
  everything needed for a web app (embedded Tomcat, Spring MVC, Jackson for JSON) with
  versions that are guaranteed to work together.
- **Auto-configuration** — at startup, Spring Boot inspects what's on your classpath and
  configures sensible defaults automatically. Starter Web on the classpath? It configures an
  embedded Tomcat server on port 8080 and a `DispatcherServlet` for you, with zero XML.

This is why a Spring Boot app can go from zero to a running web server in a handful of lines.

## 5. Explore the project structure

Open `project/` in IntelliJ IDEA (`File → Open`, select the `project` folder — the one
containing `pom.xml`). Let it import as a Maven project.

```
project/
├── pom.xml
└── src
    ├── main
    │   ├── java/com/workshop/studentmanagementsystem/
    │   │   ├── StudentManagementSystemApplication.java   ← entry point
    │   │   ├── controller/HomeController.java
    │   │   └── service/
    │   │       ├── GreetingService.java
    │   │       └── EnglishGreetingService.java
    │   └── resources/application.properties
    └── test/java/com/workshop/studentmanagementsystem/
        └── StudentManagementSystemApplicationTests.java
```

### `pom.xml`

Maven's project file. Note:
- `<parent>spring-boot-starter-parent</parent>` — provides dependency version management, so
  you never have to pick a Spring Boot-compatible version number yourself.
- `<dependency>spring-boot-starter-web</dependency>` — the one starter that gives you a
  full REST-capable web app.
- The `spring-boot-maven-plugin` — lets you run the app with `mvn spring-boot:run` and packages
  it into a single executable "fat JAR" containing an embedded server.

### `StudentManagementSystemApplication.java`

```java
@SpringBootApplication
public class StudentManagementSystemApplication {
    public static void main(String[] args) {
        SpringApplication.run(StudentManagementSystemApplication.class, args);
    }
}
```

`@SpringBootApplication` is itself a combination of three annotations:
- `@SpringBootConfiguration` — marks this class as a source of bean definitions.
- `@EnableAutoConfiguration` — turns on the auto-configuration mechanism from Section 4.
- `@ComponentScan` — tells Spring to scan this package and all sub-packages for
  `@Component`/`@Service`/`@Controller`-annotated classes and register them as beans. This is
  why `HomeController` and `EnglishGreetingService`, both under
  `com.workshop.studentmanagementsystem`, get picked up automatically.

### `GreetingService` / `EnglishGreetingService` — DI in action

```java
public interface GreetingService {
    String greet(String name);
}

@Service
public class EnglishGreetingService implements GreetingService {
    @Override
    public String greet(String name) {
        return "Hello, " + name + "! Welcome to the Student Management System.";
    }
}
```

`@Service` registers `EnglishGreetingService` as a bean, exposed under the `GreetingService`
type (since it implements that interface).

### `HomeController` — receiving the dependency

```java
@RestController
public class HomeController {
    private final GreetingService greetingService;

    public HomeController(GreetingService greetingService) {
        this.greetingService = greetingService;
    }

    @GetMapping("/")
    public String home(@RequestParam(defaultValue = "Student") String name) {
        return greetingService.greet(name);
    }
}
```

- `@RestController` registers this as a bean *and* tells Spring MVC that return values should
  be written directly to the HTTP response body (you'll cover this in depth in Session 02).
  Note that we don't build this by hand ourselves — Spring finds it via component scanning.
- The constructor asks for a `GreetingService`. Spring sees there's exactly one bean of that
  type (`EnglishGreetingService`) and injects it automatically. **You never wrote `new
  EnglishGreetingService()` anywhere** — that's IoC in practice.

## 6. Run it

In IntelliJ, open `StudentManagementSystemApplication.java` and click the green ▶ next to the
`main` method (or right-click → Run). Watch the Run panel — you should see Spring Boot's banner
and a line like:

```
Started StudentManagementSystemApplication in 0.8 seconds
```

That means the embedded Tomcat server is live on port 8080.

Open a browser (or use Postman) and visit:

```
http://localhost:8080/
```

You should see:

```
Hello, Student! Welcome to the Student Management System.
```

Now try:

```
http://localhost:8080/?name=YourName
```

```
Hello, YourName! Welcome to the Student Management System.
```

### Try the DI experiment

1. Create a second implementation, e.g. a `HindiGreetingService` also annotated `@Service`,
   implementing `GreetingService`, that returns a Hindi greeting instead.
2. Run the app again. You should get a **startup error**: Spring now finds *two* beans of type
   `GreetingService` and doesn't know which one to inject into `HomeController`.
3. Fix it by adding `@Primary` above one of the implementations, or by using
   `@Qualifier("hindiGreetingService")` in the `HomeController` constructor parameter.
4. Delete your experimental class once you've seen both the failure and the fix — we only need
   `EnglishGreetingService` going forward.

This is worth doing by hand: it's the clearest possible demonstration that Spring is resolving
dependencies *by type*, at startup, not by anything you wrote explicitly.

## 7. Command-line alternative

If you prefer the terminal over IntelliJ's run button:

```bash
cd project
mvn spring-boot:run
```

Stop it with `Ctrl+C`.

---

## Checklist before moving on

- [ ] You can explain IoC and DI in your own words, using the `HomeController` /
      `GreetingService` example
- [ ] You can name the two things `spring-boot-starter-web` + auto-configuration give you for
      free
- [ ] You ran the app and got a response from `http://localhost:8080/`
- [ ] You caused (and understood) a "multiple beans of the same type" error, then resolved it
- [ ] You can identify `@SpringBootApplication`, `@Service`, `@RestController` in the code and
      say what each one registers with the container

**Next:** [Session 02 — Building REST APIs, Part 1 →](../session-02-rest-apis-part1/README.md)
