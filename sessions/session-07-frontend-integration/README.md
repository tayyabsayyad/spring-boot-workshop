# Session 07 — Frontend Integration with HTML/CSS/JS + Fetch API

> **Duration:** ~2 hrs · **Syllabus:** Module 6.4 · **Type:** Concepts + hands-on

## Objectives

By the end of this session, you will:
1. Understand the difference between a server-rendered page (Session 06) and a client-rendered
   one driven by JavaScript
2. Use the Fetch API to call your own REST endpoints from the browser
3. Render JSON data into the DOM without any templating engine
4. Wire up create/edit/delete entirely in JavaScript, reusing the API from Sessions 02–05
5. Understand same-origin requests, and why this setup needs no CORS configuration

## Outcomes

A third way to use the Student Management System, at `http://localhost:8080/app/index.html`:
a plain static HTML page with no Thymeleaf, no server-side rendering at all, that fetches JSON
from `/api/students` and builds the entire UI with JavaScript. Same backend, same validation
rules, same database — a completely different client.

---

## 1. Three clients, one backend

By this point the Student Management System has three front ends, and it's worth being
explicit about how they differ:

| Route | Built in | How it gets data |
|---|---|---|
| `/students` | Session 06 | Server renders HTML with Thymeleaf; browser just displays it |
| `/api/students` | Sessions 02–05 | Raw JSON, meant for Postman/curl/other programs |
| `/app/index.html` | **This session** | Browser loads a static HTML shell, then JavaScript fetches JSON and builds the page client-side |

All three ultimately go through the exact same `StudentController` → `StudentService` →
`StudentRepository` chain. Nothing on the backend changes this session — everything we add is a
static HTML/CSS/JS file that lives in `src/main/resources/static/app/`, which Spring Boot
serves as-is (the same mechanism that's been serving `students.css` since Session 06).

## 2. Where these files live and why `/app/`

```
src/main/resources/static/app/
├── index.html
├── app.css
└── app.js
```

Anything under `src/main/resources/static/` is served verbatim at the matching URL —
`static/app/index.html` becomes `http://localhost:8080/app/index.html`. We didn't reuse `/` for
this because `HomeController` (Session 01) already claims `GET /` for its greeting endpoint —
an explicit `@RequestMapping` always wins over static file serving, so a `static/index.html`
at the root would never actually be reached. Keeping this frontend under its own `/app/` path
avoids that collision entirely.

## 3. The Fetch API — talking to your own backend from JavaScript

`fetch(url)` sends an HTTP request from the browser and returns a `Promise` that resolves to a
`Response`. Combined with `async`/`await`, calling your API reads almost like calling a local
function:

```javascript
async function loadStudents() {
    const response = await fetch('/api/students');
    const students = await response.json();
    renderStudents(students);
}
```

- `fetch('/api/students')` defaults to a `GET` request.
- `response.json()` parses the response body as JSON — also a `Promise`, so it needs `await`
  too.
- Because `/app/index.html` and `/api/students` are served by the **same** Spring Boot app on
  the same origin (`http://localhost:8080`), this is a same-origin request — no special headers
  or server configuration needed. If this HTML file were instead hosted somewhere else (a CDN,
  a different port during development, etc.), the server would need to opt in via **CORS**
  (Cross-Origin Resource Sharing) headers before the browser would allow the request — worth
  knowing exists, out of scope to configure in this workshop since we don't need it here.

## 4. Rendering JSON into the DOM

No templating engine this time — we build HTML strings directly and insert them:

```javascript
function renderStudents(students) {
    studentsBody.innerHTML = '';
    students.forEach(student => {
        const row = document.createElement('tr');
        row.innerHTML = `
            <td>${student.id}</td>
            <td>${student.name}</td>
            ...
            <button data-action="edit" data-id="${student.id}">Edit</button>
            <button data-action="delete" data-id="${student.id}">Delete</button>
        `;
        studentsBody.appendChild(row);
    });
}
```

Compare this to Thymeleaf's `th:each` from Session 06 — same underlying idea (loop over data,
produce one row per item), but here the loop and the string-building both happen in JavaScript,
in the browser, *after* the page has already loaded — not on the server before the page is
sent.

## 5. Create and update through the same form

One `<form>` handles both "add" and "edit," distinguished by a hidden `student-id` field —
exactly the same idea as Session 06's shared `form.html`, just implemented in JavaScript instead
of Thymeleaf:

```javascript
async function handleSubmit(event) {
    event.preventDefault();
    const student = { name: nameField.value, email: emailField.value, course: courseField.value };

    const id = idField.value;
    const url = id ? `${API_URL}/${id}` : API_URL;
    const method = id ? 'PUT' : 'POST';

    const response = await fetch(url, {
        method,
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(student)
    });

    if (response.ok) {
        resetForm();
        await loadStudents();
        return;
    }

    if (response.status === 400) {
        const error = await response.json();
        showFieldErrors(error.fieldErrors);   // reuses Session 05's ErrorResponse shape
    }
}
```

- An empty `student-id` means "create" (`POST`); a populated one means "editing that id"
  (`PUT`) — this mirrors exactly the REST semantics from Session 03.
- `JSON.stringify(student)` turns the JS object into a JSON string for the request body — the
  client-side equivalent of what `@RequestBody` deserializes on the server.
- On a `400`, we read `error.fieldErrors` — this is the **exact same JSON shape**
  `GlobalExceptionHandler` (Session 05) produces for a failed `@Valid` check on the REST API.
  We display each message next to its matching input using the field name as a lookup key
  (`document.getElementById('name-error')`, etc.) — client-side validation *display*, but the
  actual validation rule still lives only on the server, in one place, exactly as intended.

## 6. Delete, with a confirmation

```javascript
async function deleteStudent(id) {
    if (!confirm('Delete this student?')) {
        return;
    }
    const response = await fetch(`${API_URL}/${id}`, { method: 'DELETE' });
    if (response.ok) {
        await loadStudents();
    }
}
```

`confirm()` is a built-in browser dialog — the JavaScript equivalent of Session 06's
`onclick="return confirm(...)"`. Note `fetch(..., { method: 'DELETE' })` — this is something a
plain HTML `<form>` genuinely cannot do (forms only support `GET`/`POST`), which is exactly why
Session 06's delete button had to be a same-page `POST` form instead. JavaScript's Fetch API can
issue any HTTP method directly.

## 7. Run it

Start the app, then open `http://localhost:8080/app/index.html` in a browser. Open the
**Developer Tools → Network tab** first so you can watch each `fetch` call happen as you use the
page:

1. The table populates on load — watch for the `GET /api/students` request.
2. Add a student — watch the `POST` request and its `201` response.
3. Submit the form with an empty name — watch the `400` response body, and confirm the error
   text appears next to the Name field.
4. Click **Edit** on a row — watch the `GET /api/students/{id}` request populate the form, then
   submit a change — watch the `PUT` request.
5. Click **Delete** — confirm the dialog, watch the `DELETE` request and its `204` response.

Then open `/students` (Session 06) in another tab and refresh it — confirm changes made from the
JS frontend show up there too. Same database, three doors in.

## 8. Exercise

Add a **loading state**: disable the submit button and change its text to `"Saving..."` at the
start of `handleSubmit`, re-enabling it in a `finally` block so it resets whether the request
succeeds or fails. This is the same pattern you'll reach for in any real frontend — network
requests aren't instant, and users need feedback while they're pending.

---

## Checklist before moving on

- [ ] `http://localhost:8080/app/index.html` loads and lists students without Postman or curl
- [ ] You can explain why this frontend lives at `/app/` instead of `/`
- [ ] Add, edit, and delete all work end-to-end through the browser UI
- [ ] A validation failure shows the server's actual error message next to the right field
- [ ] You can explain what `async`/`await` and `response.json()` are doing in `app.js`
- [ ] You can explain why this setup doesn't need CORS configuration, and when it would

**Next:** [Session 08 — Capstone: Polish, Test, and Publish to GitHub →](../session-08-capstone/README.md)
