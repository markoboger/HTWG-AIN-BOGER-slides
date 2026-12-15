---
marp: true
theme: htwg-pt1
paginate: true
footer: "![](../../themes/htwgin40.png)&nbsp;&nbsp;Prof. Dr. Marko Boger, Prof. Dr. Pascal Laube"
_footer: ""
---

![bg](../../themes/htwgin-titel.png)

### Prof. Dr. Marko Boger, Prof. Dr. Pascal Laube
## Programmiertechnik I
# Lecture 22: HTML

<p class="small">From JSON to pages: HTML, forms and Cask for the Hochschule</p>

---

<!-- _class: inhalt -->

<style scoped>
section { font-size: 20px; }
</style>

# Goals

In this lecture you will learn

- what **HTML** is and how a document is structured
- **semantic** elements: `header`, `nav`, `main`, `article`, `section`
- links, lists and **tables**
- **forms**: text, date, select and **file upload**
- drawing a bar chart with inline **SVG**
- how Cask serves HTML pages and handles a form upload
- why building HTML from **strings** is a bad idea

---

<!-- _class: kapitel -->

## 1
# HTML Basics

Documents for people

---

# From JSON to Pages

- Lecture 21: the server answers with **JSON** – good for programs
- People use a **browser** – it understands **HTML**
- HTML = HyperText Markup Language
  - a tree of **elements**, written as **tags** – like XML (Lecture 19)
  - the browser turns the tree into a page
- Same server, new routes: `/` instead of `/api/courses`

---

# A Minimal Document

```html
<!doctype html>
<html lang="en">
<head>
  <meta charset="utf-8">
  <title>Courses</title>
</head>
<body>
  <h1>Hochschule</h1>
  <p>Our courses and students.</p>
</body>
</html>
```

- `head`: information **about** the page (title, encoding, stylesheets)
- `body`: what you **see**
- `lang` and `charset`: language and encoding – important for “Übung” and “–”

---

# Elements and Attributes

```html
<a href="/courses/1">Lightsaber 101</a>
<input id="title" name="title" required>
<img src="yoda.jpg" alt="Professor Yoda">
```

- An element: opening tag, content, closing tag
- **Attributes** in the opening tag: `href`, `id`, `name`
- **Void** elements have no content and no closing tag: `input`, `img`, `meta`, `br`
- Boolean attributes: `required` – present means true

---

# Text Elements

<style scoped>table { font-size: 0.8em; }</style>

| Element | Meaning |
|---|---|
| `<h1>` … `<h6>` | headings, `h1` is the most important |
| `<p>` | paragraph |
| `<a href="…">` | link |
| `<ul>`, `<ol>`, `<li>` | unordered / ordered list, list item |
| `<strong>`, `<em>` | important, emphasised |
| `<img src="…" alt="…">` | image with a text alternative |
| `<nav>` | navigation area: the main links of a page |
| `<main>` | the central content of the page, once per page |
| `<article>` | self-contained content, e.g. a blog post, a comment – or a course |

- Choose elements by **meaning**, not by looks – the looks come in Lecture 23

---

# Semantic Structure

```html
<body>
<header><h1>Hochschule</h1>
  <nav><a href="/">Courses</a> | <a href="/courses/new">New course</a></nav>
</header>
<main>
  <article>
    <h2>Lightsaber 101</h2>
    <section><h3>Students</h3> ... </section>
  </article>
</main>
</body>
```

- `nav`, `main` and `article` from the previous slide build the page frame
- Screen readers, search engines and CSS all use this structure

---

<!-- _class: kapitel -->

## 2
# Pages from Scala

The overview page

---

# The Page Frame

```scala
def page(title: String, body: String): String =
  s"""<!doctype html>
     |<html lang="en">
     |<head><meta charset="utf-8"><title>$title</title></head>
     |<body>
     |<header><h1>Hochschule</h1>
     |  <nav><a href="/">Courses</a> | <a href="/courses/new">New course</a></nav>
     |</header>
     |<main>$body</main>
     |</body>
     |</html>""".stripMargin
```

- One function for the frame of **every** page
- `s"""…"""` with `|` and `stripMargin`: multi-line string interpolation

---

# Tables

```html
<table>
  <thead><tr><th>Semester</th><th>Course</th><th>Program</th><th>ECTS</th></tr></thead>
  <tbody>
    <tr><td>2026-WS</td><td><a href="/courses/1">Lightsaber 101</a></td>
        <td>AIN</td><td>6</td></tr>
  </tbody>
</table>
```

- `table` → `thead` / `tbody` → `tr` (row) → `th` (header cell) / `td` (data cell)
- Tables are for **tabular data** – not for page layout

---

# The Overview in Scala

```scala
def courseRow(c: Course, program: String): String =
  s"""<tr><td>${c.semester}</td><td><a href="/courses/${c.id}">${c.title}</a></td>
     |<td>$program</td><td>${c.ects}</td></tr>""".stripMargin

def overview(rows: List[(Course, String)]): String =
  page("Courses", s"""<h2>Courses</h2>
    |<table>
    |  <thead><tr><th>Semester</th><th>Course</th><th>Program</th><th>ECTS</th></tr></thead>
    |  <tbody>${rows.map(courseRow).mkString("\n")}</tbody>
    |</table>""".stripMargin)
```

- One row per course: `rows.map(courseRow).mkString`
- The program is shown by **name** (AIN, KIB), not by its `programId`

---

# Serving HTML with Cask

```scala
def html(content: String, status: Int = 200) =
  cask.Response(content, statusCode = status,
                headers = Seq("Content-Type" -> "text/html; charset=utf-8"))

def programName(id: Int): String = repo.program(id).fold("?")(_.name)

@cask.get("/")
def index() = html(RawHtml.overview(repo.courses.map(c => (c, programName(c.programId)))))
```

- The **Content-Type** header tells the browser: this is HTML, in UTF-8
- Same server object as in Lecture 21 – JSON routes and HTML routes side by side

---

<style scoped>
section { padding-top: 30px; }
</style>

# The Result

![h:520](assets/pt22-overview.png)

---

<!-- _class: kapitel -->

## 3
# The Detail Page

Lists, sections and SVG

---

# Course Detail

```scala
def detail(c: Course, program: String, all: List[Course]): String =
  val students = c.students.map(s => s"<li>${s.name} (${s.program})</li>").mkString
  val rooms = c.rooms.map(r => s"<tr><td>${r.name}</td><td>${r.seats}</td></tr>").mkString
  page(c.title, s"""<article>
    |<h2>${c.title}</h2>
    |<p>${c.semester} · $program · ${c.professor} · ${c.ects} ECTS</p>
    |<section><h3>Students</h3><ul>$students</ul></section>
    |<section><h3>Rooms</h3>
    |<table><thead><tr><th>Room</th><th>Seats</th></tr></thead>
    |<tbody>$rooms</tbody></table></section>
    |<section><h3>Students per course</h3>${sizeSvg(all)}</section>
    |</article>""".stripMargin)
```

---

# The Route: 200 or 404

```scala
@cask.get("/courses/:id")
def coursePage(id: Int) = repo.course(id) match
  case Some(c) => html(RawHtml.detail(c, programName(c.programId), repo.courses))
  case None    => html(RawHtml.page("Not found", s"<p>No course $id</p>"), 404)
```

- Exactly like the JSON route `/api/courses/:id` – only the representation differs
- A 404 page is still a full HTML page

---

# SVG: Vector Graphics in HTML

```html
<svg viewBox="0 0 380 200" width="380" height="200">
  <rect x="20"  y="100" width="70" height="100" fill="navy"/>
  <rect x="110" y="100" width="70" height="100" fill="navy"/>
  <rect x="200" y="0"   width="70" height="200" fill="navy"/>
  <rect x="290" y="0"   width="70" height="200" fill="navy"/>
</svg>
```

- **SVG** (Scalable Vector Graphics): XML for drawings, can be written **inside** HTML
- `viewBox`: the coordinate system – x to the right, **y downwards**
- `rect`: a rectangle from its top-left corner `x`, `y` with `width` and `height` – one bar per course
- A chart without a chart library

---

# From Numbers to Pixels

```scala
def sizeSvg(courses: List[Course], h: Int = 200, barW: Int = 70, gap: Int = 20): String =
  val w = courses.size * (barW + gap) + gap
  val most = courses.map(_.students.size).maxOption.getOrElse(1).max(1)
  val perStudent = h / most
  val bars = courses.zipWithIndex.map { (c, i) =>
    val height = c.students.size * perStudent
    s"""<rect x="${gap + i * (barW + gap)}" y="${h - height}" width="$barW" height="$height" fill="navy"/>"""
  }.mkString("\n  ")
  s"""<svg viewBox="0 0 $w $h" width="$w" height="$h">
     |  $bars
     |</svg>""".stripMargin
```

- Number of students → bar height; `y = h - height` because SVG's y axis points **down**
- One `perStudent` scale for all bars keeps the proportions

---

<style scoped>
section { padding-top: 30px; }
</style>

# The Detail Page

![h:520](assets/pt22-detail.png)

---

<style scoped>
section { padding-top: 30px; }
</style>

# Inspecting the Page in the Browser

![h:360](assets/pt22-devtools.png)

- **Inspect** (right-click or `F12`): the browser shows the page as a **tree** of elements – `header`, `main`, `section`, `footer`
- `<div>`: a neutral **block** that groups elements (one per line) – `<span>`: a neutral **inline** wrapper for a piece of text
- `id="courses"`: a **unique name** for one element – CSS will select it later with `#courses`

---

<!-- _class: kapitel -->

## 4
# Forms

Sending data to the server

---

# A Form with File Upload

```html
<form method="post" action="/courses" enctype="multipart/form-data">
  <label for="semester">Semester</label>
  <input id="semester" name="semester" required>
  <label for="programId">Program</label>
  <select id="programId" name="programId">$options</select>
  <label for="file">Course file (JSON or CSV)</label>
  <input id="file" name="file" type="file" accept=".json,.csv" required>
  <button type="submit">Save</button>
</form>
```

---

# Form Elements

| Element | Purpose |
|---|---|
| `<form method action>` | where and how to send the data |
| `<label for="id">` | caption, clicking it focuses the field |
| `<input type="text\|date\|number\|file">` | input fields |
| `<select>` + `<option value>` | choice from a list |
| `<button type="submit">` | sends the form |

- `name`: the **key** under which the value is sent
- `required`, `accept`: the browser checks before sending
- `enctype="multipart/form-data"`: needed for **files**

---

# The Select Box

```scala
def form(programs: List[Program]): String =
  val options = programs.map(p => s"""<option value="${p.id}">${p.name}</option>""").mkString
  page("New course", s"""<h2>New course</h2>
    |<form method="post" action="/courses" enctype="multipart/form-data">
    // ... fields as on the previous slide ...
```

```scala
@cask.get("/courses/new")
def newCourse() = html(RawHtml.form(repo.programs))
```

- The options come from the **repository**: a new program appears automatically
- The user sees the name (AIN), the server receives the **id**

---

<style scoped>
section { padding-top: 30px; }
</style>

# The Form

![h:500](assets/pt22-form.png)

---

# Receiving the Upload

```scala
@cask.postForm("/courses")
def createCourse(semester: String, programId: Int, file: cask.FormFile) =
  val path = os.Path(file.filePath.get)
  val text = os.read(path)
  val parsed = if file.fileName.endsWith(".csv") then files.Csv.parse(text.linesIterator.toSeq)
               else read[files.Course](text)
  val course = Course(repo.nextCourseId, programId, semester, parsed.title,
                      parsed.professor, parsed.ects, parsed.students, Nil)
  repo.addCourse(course)
  cask.Redirect(s"/courses/${course.id}")
```

- `@cask.postForm`: the parameters are the form fields, by `name`
- `cask.FormFile`: the uploaded file, saved to a temporary path
- **Redirect** to the new course – reloading the page does not upload twice

---

# Testing the Form with curl

```text
$ curl -i -F semester=2027-SS -F programId=1 \
       -F file=@data/course.json localhost:8080/courses
HTTP/1.1 301 Moved Permanently
Location: /courses/3

$ curl -s localhost:8080/courses/3 | grep "<h2"
<h2>Lightsaber 101</h2>
```

- `-F key=value`: a form field, `-F key=@file`: a file – sent as `multipart/form-data`
- Same request the browser sends when you press *Save*
- Note: Cask's `Redirect` answers `301`; strictly, *303 See Other* is the right code after a `POST`

---

<!-- _class: kapitel -->

## 5
# The Problem with Strings

Why this will not scale

---

# Let's Name a Course …

```text
$ curl -F semester=2027-SS -F programId=1 \
       -F file=@data/tricky.json localhost:8080/courses
# tricky.json: "title": "<i>Tricky</i> & <b>bold</b>"

$ curl -s localhost:8080/ | grep Tricky
<tr><td>2027-SS</td><td><a href="/courses/4"><i>Tricky</i> & <b>bold</b></a></td>
```

- The title is inserted **as HTML** – the browser shows italic and bold
- With `<script>…</script>` an attacker runs code in every visitor's browser
- This is **Cross-Site Scripting (XSS)** – one of the most common security bugs

---

# More Problems

- **Escaping**: `<`, `>`, `&`, `"` must become `&lt;`, `&gt;`, `&amp;`, `&quot;` – everywhere, by hand
- **No checks**: a missing `</td>` or a typo `<tabel>` compiles fine
- **No structure**: HTML is just text – the compiler cannot help
- **Copies**: header and navigation must be the same on every page
- **Ugly**: the pages work, but look like 1995

---

<!-- _class: inhalt -->

<style scoped>
section { font-size: 20px; }
</style>

# Summary

- HTML: a tree of elements with attributes; `head` describes, `body` shows
- Semantic elements: `header`, `nav`, `main`, `article`, `section`
- Tables for tabular data: `table`, `thead`, `tbody`, `tr`, `th`, `td`
- Inline **SVG**: `rect` elements draw a bar chart
- Forms: `form`, `label`, `input`, `select`, `button`; files need `multipart/form-data`
- Cask: `Content-Type: text/html`, `@cask.postForm`, `cask.FormFile`, `cask.Redirect`
- HTML from strings works, but is unsafe (XSS) and unchecked

---

<!-- _class: aufgabe -->

# Task

- Start the server (`./mill hochschule.run`), open `http://localhost:8080`
- Upload a course file through the form in the browser
- Add a page `/programs` with a table of all programs and their total ECTS
- Add a form *New program* (`name`, `title`)
- Check your pages with the W3C validator (validator.w3.org)
- Bonus: write `escape(s: String): String` and use it for the course title

---

<!-- _class: abschluss -->

# Questions?

## Thank you!

marko.boger@htwg-konstanz.de
