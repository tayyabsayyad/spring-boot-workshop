# Full Stack Java with Spring Boot — Hands-On Workshop

A beginner-friendly, hands-on workshop that takes you from "What is Spring?" to a working
full-stack web application — built step by step in **IntelliJ IDEA**.

This workshop is aligned to the **25IT3VSEC01 – Full Stack Java Development** syllabus
(Modules 4, 5 & 6: Spring Boot Fundamentals, RESTful API Development, and Spring MVC & Full
Stack Integration), and its practical experiments (#7–#11).

## Who this is for

You should already be comfortable with:
- Core Java: classes, objects, OOP (inheritance, polymorphism, abstraction)
- Collections (`ArrayList`, `HashMap`) and exception handling
- Basic SQL (`SELECT`, `INSERT`, `UPDATE`, `DELETE`)

You do **not** need any prior Spring, REST API, or frontend experience — every concept is
explained from scratch.

## What you'll build

One project, built incrementally across sessions: a **Student Management System** —
a full-stack app where you can add, view, update, and delete student records through
a REST API backed by a database, with both a server-rendered UI (Thymeleaf) and a
JavaScript frontend consuming the same API.

## How this workshop is organized

| Folder | What's in it |
|---|---|
| `sessions/session-XX-.../README.md` | Concepts, objectives, outcomes, and step-by-step instructions for that session |
| `project/` | The single running Spring Boot project you build up session by session |

The `project/` folder evolves as you progress. After each session, the finished code for
that session is committed and **tagged** in git (e.g. `session-01-complete`), so if you fall
behind or want to compare your code, you can check out any session's finished state:

```bash
git tag                              # list all session checkpoints
git checkout session-03-complete     # see the project exactly as it stood after Session 3
git checkout main                    # come back to the latest code
```

## Sessions

| # | Session | Duration | Syllabus Mapping |
|---|---|---|---|
| [00](sessions/session-00-environment-setup/README.md) | Environment Setup | ~1 hr | Prerequisite |
| [01](sessions/session-01-spring-boot-fundamentals/README.md) | Spring & Spring Boot Fundamentals | ~2 hrs | Module 4.1–4.2 |
| [02](sessions/session-02-rest-apis-part1/README.md) | Building REST APIs — Part 1 (GET/POST) | ~2 hrs | Module 5.1–5.4 |
| [03](sessions/session-03-rest-apis-part2/README.md) | Building REST APIs — Part 2 (PUT/DELETE, status codes) | ~2 hrs | Module 4.3, 5.2–5.5 |
| [04](sessions/session-04-data-persistence-jpa/README.md) | Data Persistence with Spring Data JPA & H2 | ~2.5 hrs | Module 4.4–4.5 |
| [05](sessions/session-05-validation-exception-handling/README.md) | Validation & Global Exception Handling | ~1.5 hrs | Module 5.5 |
| [06](sessions/session-06-spring-mvc-thymeleaf/README.md) | Spring MVC & Server-Side Views with Thymeleaf | ~2 hrs | Module 6.1–6.3 |
| [07](sessions/session-07-frontend-integration/README.md) | Frontend Integration with HTML/CSS/JS + Fetch API | ~2 hrs | Module 6.4 |
| [08](sessions/session-08-capstone/README.md) | Capstone — Polish, Test, and Publish to GitHub | ~1.5 hrs | Course Outcome CO6 |

Start at Session 00 and work through them in order — each session builds directly on the
project state left by the previous one.

## Prerequisites checklist (covered in Session 00)

- [ ] JDK 17 or later installed
- [ ] IntelliJ IDEA (Community or Ultimate) installed
- [ ] Git installed and a GitHub account
- [ ] Postman (or IntelliJ's built-in HTTP Client) installed

## Reference

- Text: *Spring in Action* by Craig Walls · *Beginning Spring Boot 2.0* by K. Siva Prasad Reddy
- Docs: https://docs.spring.io/spring-boot/index.html · https://docs.spring.io/spring-framework
