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
# Lecture 21: HTTP Server

<p class="small">Clients, servers and HTTP: a REST API for the Hochschule with Cask</p>

---

<!-- _class: inhalt -->

<style scoped>
section { font-size: 20px; }
</style>

# Goals

In this lecture you will learn

- how the **web** works: client, server, request, response
- the parts of **HTTP**: method, path, query, headers, body, status code
- what a **REST API** is and how to design one
- how to write an HTTP server in Scala with **Cask**
- how to return **JSON** and proper **status codes**
- how to test a server with **curl**

---

<!-- _class: kapitel -->

## 1
# How the Web Works

Clients, servers and HTTP

---

# URLs, Hosts and Ports

```text
http://localhost:8080/api/courses?programId=1
└┬─┘   └───┬───┘ └┬─┘└─────┬────┘ └────┬────┘
scheme    host   port     path       query
```

- **host**: which computer – `localhost` is your own machine
- **port**: which program on that computer – our server listens on **8080**
- Port 80 (`http`) and 443 (`https`) are the defaults browsers use
- `https`: the same HTTP, but encrypted (TLS)

---

# Client and Server

- The Hochschule data so far lives on **one** computer
- Students and professors want to see courses on their **phones** and upload course files
- → a **server** that keeps the data, **clients** that ask for it

```text
  phone / browser / curl                      Hochschule server
  ───────────────────────    request  ──▶    ─────────────────
                             ◀── response      HochschuleRepository
                                               hochschule.db
```

- The language they speak: **HTTP** (Hypertext Transfer Protocol)

---

# An HTTP Request

```text
POST /api/courses?programId=1&semester=2027-SS HTTP/1.1
Host: localhost:8080
Content-Type: application/x-www-form-urlencoded
Content-Length: 457

{
  "title": "Lightsaber 101",
  "professor": "Yoda",
  "ects": 6,
  "students": [ ...
```

- **Method**: what to do – `GET`, `POST`, `PUT`, `DELETE`
- **Path**: which resource – `/api/courses`
- **Query**: parameters after `?` – `programId=1&semester=2027-SS`
- **Headers**: metadata, then an empty line, then the **body**

---

# An HTTP Response

```text
HTTP/1.1 201 Created
Content-Type: application/json
Content-Length: 46

{"id":3,"title":"Lightsaber 101","students":4}
```

| Code | Meaning |
|---|---|
| `200 OK` | here is what you asked for |
| `201 Created` | a new resource was created |
| `301` / `303` | look somewhere else (redirect) |
| `404 Not Found` | no such resource |
| `500 Internal Server Error` | the server failed |

---

# HTTP Methods

| Method | Meaning | Idempotent? | Body? |
|---|---|---|---|
| `GET` | read a resource | yes | no |
| `POST` | create something / send data | no | yes |
| `PUT` | replace a resource | yes | yes |
| `DELETE` | remove a resource | yes | no |

- **Idempotent**: repeating the request has the same effect as sending it once
- Browsers send `GET` when you open a link and `POST` for most forms
- `GET` requests may be repeated, cached, bookmarked

---

<!-- _class: kapitel -->

## 2
# REST

Resources and URLs

---

# REST: Resources

- **REST** (Representational State Transfer): a style for web APIs
- Everything is a **resource** with a **URL**; the method says what to do
- Representation: usually **JSON**

| Request | Meaning |
|---|---|
| `GET /api/programs` | all programs |
| `GET /api/courses` | all courses |
| `GET /api/courses?programId=1` | courses of one program |
| `GET /api/courses/2` | one course |
| `POST /api/courses?programId=..&semester=..` | upload a course file, create a course |
| `GET /api/stats/ects-per-program` | statistics |

---

# Designing URLs

- **Nouns**, not verbs: `/api/courses`, not `/api/getCourses`
- **Plural** for collections, an id for one element: `/api/courses/2`
- **Query parameters** for filters: `?programId=1`
- `/api` prefix: separates machine-readable JSON from the HTML pages (Lecture 22)
- The **status code** carries the outcome – not a field in the JSON

---

<!-- _class: kapitel -->

## 3
# Cask

A simple HTTP server for Scala

---

# Cask

- Micro web framework by Li Haoyi – same family as os-lib, uPickle, ScalaSql
- Inspired by Python's Flask: a route is an **annotated method**
- Runs on Undertow, a fast Java web server

```scala
//> using dep com.lihaoyi::cask:0.11.3
```

```scala
mvn"com.lihaoyi::cask:0.11.3"     // Mill: build.mill
```

---

# Hello, Cask

```scala
//> using scala 3.9.0
//> using dep com.lihaoyi::cask:0.11.3

object Hello extends cask.MainRoutes:
  @cask.get("/")
  def hello() = "Hello, Padawans!"

  @cask.get("/greet/:name")
  def greet(name: String) = s"Greetings, $name!"

  initialize()
```

- `MainRoutes` provides a `main` method that starts the server on port **8080**
- `:name` in the path becomes a method **parameter**
- `initialize()` registers all annotated routes

---

# The Hochschule Server

```scala
object HochschuleServer extends cask.MainRoutes:
  override def host = "0.0.0.0"
  override def port = 8080

  val repo: HochschuleRepository = SqlRepository("jdbc:sqlite:hochschule.db")
  if repo.programs.isEmpty then SampleData.fill(repo, os.pwd / "data")

  def json[T: Writer](value: T, status: Int = 200) =
    cask.Response(writeJs(value), statusCode = status)
```

- The server uses the **trait** – swap in `JsonFileRepository` and nothing else changes
- `json` helper: any value with a uPickle `Writer` → JSON response with a status
- `0.0.0.0`: reachable from other devices in the network, not only localhost

---

# GET Routes

```scala
@cask.get("/api/programs")
def programs() = json(repo.programs)

@cask.get("/api/courses")
def courses(programId: Option[Int] = None) =
  json(repo.courses.filter(c => programId.forall(_ == c.programId)))
```

- Method parameters not in the path are **query parameters**
- `Option[Int] = None`: optional – `/api/courses` and `/api/courses?programId=1` both work
- Cask converts `"1"` to `Int` – or answers `400 Bad Request`

---

# Not Found: 404

```scala
@cask.get("/api/courses/:id")
def course(id: Int) = repo.course(id) match
  case Some(c) => json(c)
  case None    => json(ujson.Obj("error" -> s"no course $id"), 404)
```

```text
$ curl -i localhost:8080/api/courses/99
HTTP/1.1 404 Not Found
{"error":"no course 99"}
```

- `Option` from the repository → status code in HTTP
- `ujson.Obj`: build JSON directly, without a case class

---

# Upload: POST with a Body

```scala
@cask.post("/api/courses")
def upload(programId: Int, semester: String, format: String = "json",
           request: cask.Request) =
  val text = request.text()
  val parsed = if format == "csv" then files.Csv.parse(text.linesIterator.toSeq)
               else read[files.Course](text)
  val course = Course(repo.nextCourseId, programId, semester, parsed.title,
                      parsed.professor, parsed.ects, parsed.students, Nil)
  repo.addCourse(course)
  json(ujson.Obj("id" -> course.id, "title" -> course.title,
                 "students" -> course.students.size), 201)
```

- `request: cask.Request` gives access to the raw body
- The course file from Lecture 19 (title, professor, ECTS, students) gets an id, a program and a semester
- Parsers from Lecture 19, repository from Lecture 20 – **reused**, not rewritten

---

# Statistics

```scala
@cask.get("/api/stats/ects-per-program")
def ectsPerProgram() = json(repo.ectsPerProgram)

initialize()
```

```text
$ curl localhost:8080/api/stats/ects-per-program
{"AIN":6,"KIB":6}
```

- With SQLite behind it, the `JOIN … GROUP BY` from Lecture 20 runs in the database
- `Map[String, Int]` becomes a JSON object automatically

---

# JSON over HTTP

```text
$ curl -i localhost:8080/api/programs
HTTP/1.1 200 OK
Content-Type: application/json
Content-Length: 122

[{"id":1,"name":"AIN","title":"Applied Computer Science"},{"id":2,"name":"KIB","title":"Applied Artificial Intelligence"}]
```

- `writeJs` produces a `ujson.Value` – Cask sends it with `Content-Type: application/json`
- The **same** `derives ReadWriter` as for the file in Lecture 19
- Any client – JavaScript, Python, a phone app – can read it

---

<!-- _class: kapitel -->

## 4
# Testing with curl

The command line HTTP client

---

# Starting the Server

```bash
./mill hochschule.run
```

- The server keeps running – stop it with `Ctrl+C`
- Open `http://localhost:8080/api/programs` in the browser: you see JSON
- For `POST` and headers we need a better client: **curl**
- Alternatives: the REST Client extension in VS Code, Postman, Bruno

---

# curl: GET

```text
$ curl localhost:8080/api/programs
[{"id":1,"name":"AIN","title":"Applied Computer Science"},{"id":2,"name":"KIB","title":"Applied Artificial Intelligence"}]

$ curl "localhost:8080/api/courses?programId=1"
[{"id":1,"programId":1,"semester":"2026-WS","title":"Lightsaber 101","professor":"Yoda","ects":6,"students":[...
```

- `curl URL` sends a `GET` and prints the body
- `-i` shows status line and headers as well
- Quote URLs with `?` and `&` – otherwise the shell interprets them

---

# curl: Uploading a Course File

```text
$ curl -X POST --data-binary @data/course.json \
    "localhost:8080/api/courses?programId=1&semester=2027-SS"
{"id":3,"title":"Lightsaber 101","students":4}

$ curl -X POST --data-binary @data/students.csv \
    "localhost:8080/api/courses?programId=2&semester=2027-SS&format=csv"
{"id":4,"title":"Lightsaber 101","students":4}
```

- `--data-binary @file`: send the file unchanged as the body
- The new courses appear in `GET /api/courses` – and in `hochschule.db`

---

# Postman: the Same Requests with a GUI

- **Postman**: a desktop app to **build, send and save** HTTP requests – and to look at the response
- **Collections**: group requests, e.g. one collection "Hochschule API"
- **Environments**: variables such as `{{baseUrl}}` = `http://localhost:8080` – switch the server in one place

| curl | Postman |
|---|---|
| `curl "localhost:8080/api/courses?programId=1"` | `GET`, URL `{{baseUrl}}/api/courses`, tab **Params**: `programId` = `1` |
| `curl -X POST --data-binary @data/course.json "…/api/courses?programId=1&semester=2027-SS"` | `POST`, same URL, **Params**: `programId`, `semester`; tab **Body** → `raw` (JSON) or `binary` (select the file) |

- Postman can **import** a curl command: **Import** → paste the `curl …` text → request is created
- Same HTTP underneath: method, URL, query, headers, body

---

# Postman: the GUI at a Glance

![h:430](assets/pt21-postman.png)

- **Top:** method (`GET`), URL and **Send** – below: tabs **Params**, **Headers**, **Body**
- **Bottom:** the response – status `200 OK`, time, size and the JSON body (Pretty)

---

# What Can Go Wrong?

- Broken course file (`data/broken/course.json`, `"ects": "six"`) → exception in `read` → **500**
  - better: `Json.read`-style `Try`, answer **400 Bad Request** with a message
- Unknown program id → course is stored anyway
  - better: check `repo.program(programId)` first
- Missing parameter → Cask answers **400** by itself
- Logging every request helps to find problems (Lecture 16)

---

# Architecture of the Hochschule App

```text
src/main/scala/hochschule/
  model/  Program, Course, Student, Room          Lecture 19/20
  io/     Csv, Json                               Lecture 19
  repo/   HochschuleRepository, JsonFile…, Sql…   Lecture 20
  web/    HochschuleServer                        Lecture 21
```

- Each layer only uses the layers **below** it
- The web layer is thin: parse the request, call the repository, write JSON
- Next: JSON is for programs – people want **pages**

---

<!-- _class: inhalt -->

<style scoped>
section { font-size: 20px; }
</style>

# Summary

- HTTP: request (method, path, query, headers, body) and response (status, headers, body)
- Status codes: `200`, `201`, `404`, `400`, `500`
- REST: resources with URLs, nouns and plurals, the method says what to do
- Cask: `object … extends cask.MainRoutes`, `@cask.get`, `@cask.post`, `initialize()`
- Path parameters `:id`, query parameters as method parameters, `Option` for optional ones
- JSON responses with uPickle, status codes with `cask.Response`
- Upload: raw body with `request.text()`, parsed by our Lecture 19 code
- Test with **curl**: `-i`, `-X POST`, `--data-binary @file`

---

<!-- _class: aufgabe -->

# Task

- Model a domain of your own choice (a few case classes)
- Build a server on top of it and implement a REST API for your domain
- Your API must answer with error messages and status codes `400` and `404`
- Try out `GET`, `POST` and `PUT` (with curl or Postman)
- Optional: add `DELETE`

---

<!-- _class: abschluss -->

# Questions?

## Thank you!

marko.boger@htwg-konstanz.de
