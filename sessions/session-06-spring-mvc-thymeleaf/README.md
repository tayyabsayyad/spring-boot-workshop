# Session 06 — Spring MVC & Server-Side Views with Thymeleaf

> **Duration:** ~2 hrs · **Syllabus:** Module 6.1–6.3 · **Type:** Concepts + hands-on

## Objectives

By the end of this session, you will:
1. Understand the Model-View-Controller pattern and why it separates concerns the way it does
2. Understand how Spring MVC's `DispatcherServlet` routes a request to a controller and a view
3. Tell the difference between `@RestController` (Session 01+) and `@Controller` + a view name
4. Render server-side HTML with Thymeleaf, driven by data from a `Model`
5. Handle HTML form submissions with `@ModelAttribute`, and re-display validation errors inline

## Outcomes

A second, human-facing way to use the Student Management System: browsing to
`http://localhost:8080/students` shows a real webpage — a table of students with Add/Edit/Delete
— built entirely with server-rendered HTML, no JavaScript. It reuses the exact same
`StudentService` (and the exact same `@NotBlank`/`@Email` validation rules) as the JSON API from
Sessions 02–05, proving the service layer really doesn't care who's calling it.

---

## 1. MVC: three responsibilities, three separate pieces

**Model-View-Controller** splits an application into three concerns that are easy to muddle
together if you don't separate them deliberately:

- **Model** — the data. In our case, `Student` objects and the `List<Student>` the service
  hands back — the same model classes we've used since Session 02.
- **View** — how the data is *presented*. A Thymeleaf HTML template that turns a list of
  students into a `<table>`.
- **Controller** — the traffic director. Receives the HTTP request, asks the service for data,
  puts it where the view can find it, and decides which view to render.

The benefit: the same `Student` model and `StudentService` back both a JSON API (Sessions
02–05) and this session's HTML pages, without either caring about the other. Change the HTML
layout and the API is unaffected; change the service's business logic and both consumers get
the fix.

## 2. Spring MVC fundamentals

Every request to a Spring web app — REST or view-based — passes through the same front
controller: the **`DispatcherServlet`**, auto-configured for you since Session 01 the moment
`spring-boot-starter-web` was on the classpath. It looks at the URL and HTTP method, finds the
matching `@RequestMapping`-annotated method (across every `@Controller` and `@RestController`
in the app), and invokes it.

The difference we care about this session:

| | `@RestController` (Sessions 01–05) | `@Controller` (this session) |
|---|---|---|
| Return value | The response body itself (Jackson serializes it to JSON) | A **view name** (a `String`) |
| What the client gets | JSON | Rendered HTML |
| Example return | `return studentService.getAllStudents();` | `return "students/list";` |

When a `@Controller` method returns `"students/list"`, Spring's **view resolver** (configured
automatically once `spring-boot-starter-thymeleaf` is on the classpath) maps that name to
`src/main/resources/templates/students/list.html` and renders it — that mapping (name →
`templates/` + name + `.html`) is Thymeleaf's default convention, so you never configure it by
hand for a project this size.

## 3. Getting data into the view: `Model`

```java
@GetMapping
public String listStudents(Model model) {
    model.addAttribute("students", studentService.getAllStudents());
    return "students/list";
}
```

`Model` is a simple key-value bag Spring hands you as a method parameter. Whatever you
`addAttribute` here becomes available inside the Thymeleaf template under that same name — the
template below reads `${students}` because that's the key we chose.

## 4. The list view — `templates/students/list.html`

```html
<table>
    <tbody>
    <tr th:each="student : ${students}">
        <td th:text="${student.id}">1</td>
        <td th:text="${student.name}">Name</td>
        <td>
            <a class="button" th:href="@{/students/{id}/edit(id=${student.id})}">Edit</a>
            <form th:action="@{/students/{id}/delete(id=${student.id})}" method="post">
                <button type="submit">Delete</button>
            </form>
        </td>
    </tr>
    </tbody>
</table>
```

Key Thymeleaf attributes (all prefixed `th:`, processed server-side before the HTML is sent):
- `th:each="student : ${students}"` — loops over the list, repeating this `<tr>` once per
  student. This is why the raw `.html` file itself has no visible rows — Thymeleaf generates
  them at render time.
- `th:text="${student.name}"` — replaces the element's text content with that expression's
  value. Note `student.name` calls `student.getName()` under the hood — Thymeleaf uses the same
  property/getter convention Jackson used for JSON.
- `th:href="@{/students/{id}/edit(id=${student.id})}"` — `@{...}` builds a URL, substituting
  the `{id}` path segment with `student.id`'s value.
- The **Delete** button is a `<form method="post">`, not a link. Plain HTML links can only issue
  `GET` requests — deleting data on a `GET` would mean a search-engine crawler or a browser
  prefetch could delete records just by following a link. A `<form method="post">` avoids that
  entirely without needing any JavaScript.

Because `list.html` is a real, syntactically valid HTML file (Thymeleaf attributes are just
extra HTML attributes browsers ignore), you can open it directly in a browser and see reasonable
placeholder content (`1`, `Name`) even before Spring touches it — this is one of Thymeleaf's
selling points over JSP.

## 5. Handling forms — `@ModelAttribute`, `@Valid`, and `BindingResult`

```java
@GetMapping("/new")
public String newStudentForm(Model model) {
    model.addAttribute("student", new Student());
    return "students/form";
}

@PostMapping
public String createStudent(@Valid @ModelAttribute("student") Student student, BindingResult bindingResult) {
    if (bindingResult.hasErrors()) {
        return "students/form";
    }
    studentService.addStudent(student);
    return "redirect:/students";
}
```

- The `GET` handler puts an **empty** `Student` in the model before the form is ever shown —
  the form template binds its inputs to this object's fields.
- `@ModelAttribute("student") Student student` on the `POST` handler does the reverse: it takes
  the submitted form fields (`name`, `email`, `course` — matched by field name) and populates a
  new `Student` object from them.
- `@Valid` runs the same `@NotBlank`/`@Email` constraints from Session 05 against that object.
- **Crucially**, adding a `BindingResult` parameter *immediately after* the `@Valid` object
  changes what happens on failure: instead of throwing `MethodArgumentNotValidException` (which
  is what happened with `@RequestBody` in the REST controller), Spring instead **populates
  `bindingResult` and lets your method run**. This lets us re-render the form with the errors
  inline, which is what a human filling out a form actually wants — a JSON error blob (like
  `GlobalExceptionHandler` returns for the REST API) would be a poor experience here.
- `return "redirect:/students";` — a **redirect**, not a rendered view. After a successful
  `POST`, we send the browser a `302` back to the `GET /students` list page instead of rendering
  HTML directly from the `POST` handler. This is the **Post-Redirect-Get** pattern: without it,
  refreshing the page after submitting a form would resubmit it (and create a duplicate
  student).

## 6. The form view — shared by create and edit

```html
<form th:action="${student.id} != null ? @{/students/{id}/edit(id=${student.id})} : @{/students}"
      th:object="${student}" method="post">

    <label for="name">Name</label>
    <input type="text" id="name" th:field="*{name}">
    <span class="error" th:if="${#fields.hasErrors('name')}" th:errors="*{name}"></span>
    ...
</form>
```

- `th:object="${student}"` sets the "current object" for this form, so every `*{...}`
  expression inside it (shorthand for `${student.xxx}`) refers to its fields.
- `th:field="*{name}"` does three things at once: sets the input's `name` attribute to `name`
  (so form submission matches `@ModelAttribute` binding), sets its `id`, and pre-fills its
  `value` from `student.getName()` — which is exactly how the edit form arrives pre-populated
  with the existing student's data.
- `th:if="${#fields.hasErrors('name')}"` + `th:errors="*{name}"` — after a failed validation
  round-trip, `bindingResult` (from the controller) is what Thymeleaf's `#fields` helper reads
  from; this shows the exact `message` you wrote on the `@NotBlank`/`@Email` annotation back in
  Session 05, right under the offending field.
- One template, two modes: `${student.id} != null` distinguishes "editing an existing student"
  (id already set, loaded from the database) from "creating a new one" (id still `null`), and
  picks the right form target accordingly.

## 7. Run it

Start the app and open `http://localhost:8080/students` in a browser (not Postman this time —
this is a real page). Try:
1. **Add Student** — fill the form, submit, confirm you land back on the list with your new row.
2. Click **Add Student** again and submit with an empty name — confirm the form re-appears with
   a red error message under the Name field, and your other input values are preserved.
3. **Edit** an existing student — confirm the form arrives pre-filled — change a value, save,
   confirm the list reflects it.
4. **Delete** a student — confirm the browser's confirm dialog, and confirm the row disappears.

> **Note:** if you navigate directly to an edit URL for an id that doesn't exist (e.g.
> `/students/999/edit`), you'll get the same raw JSON error response Session 05's
> `GlobalExceptionHandler` produces for the REST API — because that handler applies to *every*
> controller in the app, not just `@RestController`s. A polished app would render a proper HTML
> error page for browser-facing routes instead; we're leaving that as-is for now since it's a
> corner case outside this session's focus.

## 8. Exercise

Add a course **filter** to the list page: a small `<form method="get">` at the top of
`list.html` with a text input named `course`, submitting back to `GET /students`. Update
`listStudents` to accept `@RequestParam(required = false) String course`, and — using the
`findByCourse` repository method you may have added in Session 04's exercise (or adding it now)
— show only matching students when the parameter is present, all students otherwise.

---

## Checklist before moving on

- [ ] You can explain Model, View, and Controller in terms of this project's own files
- [ ] You can say what a `@Controller` method returning a `String` actually returns to the
      browser, versus what a `@RestController` method returns
- [ ] `GET /students`, `/students/new`, and `/students/{id}/edit` all render correctly
- [ ] Submitting the form with invalid data re-shows the form with inline error messages
- [ ] You can explain why the create/update handlers `redirect:` instead of returning a view
      directly, and why Delete uses a `<form>` instead of a link

**Next:** [Session 07 — Frontend Integration with HTML/CSS/JS + Fetch API →](../session-07-frontend-integration/README.md)
