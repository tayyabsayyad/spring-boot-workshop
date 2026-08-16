# Session 03 — Building REST APIs, Part 2 (PUT/DELETE, status codes)

> **Duration:** ~2 hrs · **Syllabus:** Module 4.3, 5.2–5.5 · **Type:** Concepts + hands-on

## Objectives

By the end of this session, you will:
1. Add `PUT` and `DELETE` to complete full CRUD on `/api/students`
2. Understand HTTP status codes properly, not just `200` for everything
3. Use `ResponseEntity<T>` to control status code, body, and headers explicitly
4. Understand idempotency, and why it matters for `PUT`/`DELETE` vs `POST`
5. Return a proper `Location` header from `POST`, per REST convention

## Outcomes

`/api/students` becomes a complete CRUD API: `GET`, `POST`, `PUT`, `DELETE`. Every response now
carries the status code that actually matches what happened — `201` on create, `404` when a
student doesn't exist, `204` on successful delete — closing the gap Session 02 left open.

---

## 1. Recap: the gap from Session 02

Last session, every controller method just did `return someObject;`, and Spring Boot always
answered with `200 OK` — even for a `POST` that created something (should be `201 Created`),
and even for a lookup on an id that doesn't exist (should be `404 Not Found`). A REST client
can't distinguish "found nothing" from "found an empty result" if both say `200`. We fix that
now.

## 2. HTTP status codes, properly

Status codes are grouped by their first digit:

| Range | Meaning | Examples we use |
|---|---|---|
| `2xx` | Success | `200 OK`, `201 Created`, `204 No Content` |
| `4xx` | Client made a bad request | `400 Bad Request`, `404 Not Found` |
| `5xx` | Server-side failure | `500 Internal Server Error` |

For this session specifically:

| Code | When we return it |
|---|---|
| `200 OK` | `GET`/`PUT` succeeded, here's the (possibly updated) resource |
| `201 Created` | `POST` succeeded, a new resource now exists |
| `204 No Content` | `DELETE` succeeded, nothing meaningful to return |
| `404 Not Found` | The `{id}` in the URL doesn't correspond to any student |

`400` and `500` come up properly once we add validation and centralized exception handling in
Session 05 — for now, `404` is the one you'll implement by hand, everywhere a lookup can fail.

## 3. Idempotency — why `PUT` and `DELETE` behave differently from `POST`

An operation is **idempotent** if doing it once has the same end-state as doing it many times.

- `GET` is idempotent (and safe — it never changes anything).
- `PUT /api/students/1` with the same body, sent 5 times, leaves student 1 in exactly the same
  state as sending it once. **Idempotent.**
- `DELETE /api/students/1`, sent 5 times, leaves student 1 deleted either way (the 2nd–5th
  calls just report "not found"). **Idempotent.**
- `POST /api/students` with the same body, sent 5 times, creates **5 different students** with
  5 different ids. **Not idempotent.**

This is *why* REST uses `PUT` for "replace this specific resource" (you name the id in the URL)
and `POST` for "create a new resource in this collection" (the server assigns the id) — it's
not an arbitrary convention, it follows directly from what each method guarantees.

## 4. `ResponseEntity<T>` — controlling the whole response

Until now, controller methods returned a plain `Student` or `List<Student>`, and Spring
serialized it straight to JSON with a `200`. `ResponseEntity<T>` wraps your body together with
an explicit status code (and optionally headers), so you say exactly what the HTTP response
should look like:

```java
@GetMapping("/{id}")
public ResponseEntity<Student> getStudentById(@PathVariable Long id) {
    Student student = studentService.getStudentById(id);
    if (student == null) {
        return ResponseEntity.notFound().build();       // 404, empty body
    }
    return ResponseEntity.ok(student);                    // 200, body = student
}
```

## 5. Look at the updated `StudentController`

```java
@PostMapping
public ResponseEntity<Student> addStudent(@RequestBody Student student) {
    Student created = studentService.addStudent(student);
    URI location = ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(created.getId())
            .toUri();
    return ResponseEntity.created(location).body(created);   // 201 + Location header
}

@PutMapping("/{id}")
public ResponseEntity<Student> updateStudent(@PathVariable Long id, @RequestBody Student student) {
    Student updated = studentService.updateStudent(id, student);
    if (updated == null) {
        return ResponseEntity.notFound().build();             // 404
    }
    return ResponseEntity.ok(updated);                        // 200
}

@DeleteMapping("/{id}")
public ResponseEntity<Void> deleteStudent(@PathVariable Long id) {
    boolean deleted = studentService.deleteStudent(id);
    if (!deleted) {
        return ResponseEntity.notFound().build();             // 404
    }
    return ResponseEntity.noContent().build();                // 204, empty body
}
```

- `ResponseEntity.created(location)` sets status `201` **and** the `Location` header — per REST
  convention, a successful `POST` should tell the client the URL of the resource it just
  created. `ServletUriComponentsBuilder.fromCurrentRequest()` builds that URL from the current
  request path (`/api/students`) plus the new id.
- `ResponseEntity<Void>` on `deleteStudent` — the generic type is the body type; `Void` means
  "there is deliberately no body," which matches `204 No Content`.
- `StudentService` gained `updateStudent(id, student)` and `deleteStudent(id)`, following the
  same pattern as `addStudent` — `updateStudent` returns `null` if the id isn't found (so the
  controller knows to answer `404`), `deleteStudent` returns a `boolean` for the same reason.

## 6. Run it and test the full CRUD cycle

Start the app, then work through this sequence with Postman or `curl` — notice the status code
at each step (`curl -i` prints response headers, including the status line):

```bash
# 1. Confirm current state
curl http://localhost:8080/api/students

# 2. Create a student — expect 201 and a Location header
curl -i -X POST http://localhost:8080/api/students \
  -H "Content-Type: application/json" \
  -d '{"name":"Priya Nair","email":"priya.nair@example.com","course":"Computer Science"}'

# 3. Update student 1 — expect 200
curl -i -X PUT http://localhost:8080/api/students/1 \
  -H "Content-Type: application/json" \
  -d '{"name":"Aditi Sharma Updated","email":"aditi.updated@example.com","course":"Computer Engineering"}'

# 4. Update a non-existent student — expect 404
curl -i -X PUT http://localhost:8080/api/students/999 \
  -H "Content-Type: application/json" \
  -d '{"name":"Nobody","email":"nobody@example.com","course":"None"}'

# 5. Delete student 2 — expect 204, empty body
curl -i -X DELETE http://localhost:8080/api/students/2

# 6. Delete it again — expect 404, it's already gone
curl -i -X DELETE http://localhost:8080/api/students/2

# 7. Confirm final state
curl http://localhost:8080/api/students
```

In Postman, add `PUT` and `DELETE` requests to the collection you started in Session 02. For
each, check the **status line at the top of the response panel**, not just the body — that's
the part this session is actually about.

## 7. Exercise

Write a small Postman **test script** (Tests tab) for the `GET /api/students/{id}` request
that asserts the status code:

```javascript
pm.test("Status code is 200", function () {
    pm.response.to.have.status(200);
});
```

Duplicate the request with an id you know doesn't exist (e.g. `999`), and change its test to
assert `404` instead. Run both — this is the same idea behind automated API test suites, just
by hand for now.

---

## Checklist before moving on

- [ ] `POST /api/students` returns `201` with a `Location` header pointing at the new resource
- [ ] `PUT /api/students/{id}` returns `200` when the student exists, `404` when it doesn't
- [ ] `DELETE /api/students/{id}` returns `204` on success, `404` on a repeat delete
- [ ] You can explain idempotency and why `POST` doesn't have it but `PUT`/`DELETE` do
- [ ] You can explain what `ResponseEntity<T>` gives you that returning `T` directly doesn't

**Next:** [Session 04 — Data Persistence with Spring Data JPA & H2 →](../session-04-data-persistence-jpa/README.md)
