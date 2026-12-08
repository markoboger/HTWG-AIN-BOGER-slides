---
marp: true
theme: htwg-pt1
paginate: true
footer: "![](../../themes/htwgin40.png)&nbsp;&nbsp;Prof. Dr. Marko Boger, Prof. Dr. Pascal Laube"
_footer: ""
---

![bg](../../themes/htwgin-titel.png)

### Prof. Dr. Marko Boger, Prof. Dr. Pascal Laube
# Lecture 19: Files and File Formats

<p class="small">Running example: the Hochschule (Star Wars) · os-lib, uPickle (JSON)</p>

---

<!-- _class: inhalt -->

<style scoped>
section { font-size: 20px; }
</style>

# Goals

In this lecture you will learn

- the four common **text formats** CSV, JSON, YAML and XML – and when to use which
- the **running example** for the next lectures: the Hochschule – starting with tiny data
- how to add libraries to a project with **Mill**
- how to read, write and list files with **os-lib**
- how to **write** and **parse** JSON with **uPickle**
- how to **write** and **parse** CSV, YAML and XML by hand – same `write` / `read` shape

---

<!-- _class: kapitel -->

## 1
# File Formats

CSV, JSON, YAML and XML

---

# File Formats

When writing data to a file, it makes sense to use a standard format:

- **CSV** (Comma-Separated Values): tabular data, fields separated by commas. Simple, widely supported, no nesting
- **JSON** (JavaScript Object Notation): objects and arrays. Human-readable, nested data, the standard of the web
- **YAML** (YAML Ain't Markup Language): indentation-based, used for configuration files
- **XML** (Extensible Markup Language): tags define the structure. Verbose but flexible, can be validated against a grammar

- All four are **text**: you can open them in any editor
- We look at each format with the same small piece of data

---

# Our Example: The Hochschule

```scala
case class Student(studentId: Int, name: String, program: String)

case class Course(title: String, professor: String, ects: Int, students: List[Student])
```

- The **Hochschule** from earlier semesters: `Professor`, `Student`, `Course`, `Room`
- Today a **Star Wars** theme, as in earlier lectures: the students are Padawans, the professor is **Yoda**
- Today only the **smallest model** that shows the formats: students and one course
- The full domain model comes in a later lecture
- Data used on the next slides:
  - **Luke Skywalker** (12345, AIN), **Mace Windu** (23456, AIN),
    **Obi-Wan Kenobi** (34567, KIB), **Qui-Gon Jinn** (45678, KIB)
  - the course **Lightsaber 101**, Yoda, 6 ECTS

---

# CSV

```text
title,professor,ects,studentId,name,program
Lightsaber 101,Yoda,6,12345,Luke Skywalker,AIN
Lightsaber 101,Yoda,6,23456,Mace Windu,AIN
Lightsaber 101,Yoda,6,34567,Obi-Wan Kenobi,KIB
Lightsaber 101,Yoda,6,45678,Qui-Gon Jinn,KIB
```

- The first row is the **header**, defining the columns
- Each following row is one record – here one **student**, with the course fields repeated
- Spreadsheets (Excel, Numbers) open and save CSV
- Pitfalls: commas inside values (`Skywalker, Luke`), `;` instead of `,`, decimal comma

---

# JSON

```json
{
  "title": "Lightsaber 101",
  "professor": "Yoda",
  "ects": 6,
  "students": [
    { "studentId": 12345, "name": "Luke Skywalker", "program": "AIN" },
    { "studentId": 23456, "name": "Mace Windu", "program": "AIN" },
    { "studentId": 34567, "name": "Obi-Wan Kenobi", "program": "KIB" },
    { "studentId": 45678, "name": "Qui-Gon Jinn", "program": "KIB" }
  ]
}
```

- Objects `{}` with key-value pairs, arrays `[]`
- Values: string, number, boolean, `null`, object, array
- The standard for **data exchange** on the web (Lecture 21)

---

# YAML

<div class="columns" style="grid-template-columns: 1fr 1fr; align-items: start;">
<div markdown="1">

```yaml
title: Lightsaber 101
professor: Yoda
ects: 6          # a comment
students:
  - studentId: 12345
    name: Luke Skywalker
    program: AIN
  - studentId: 23456
    name: Mace Windu
    program: AIN
```

</div>
<div markdown="1">

- **Indentation** (2 spaces) defines structure
- `key: value` pairs form maps
- `-` creates a sequence
- `#` is a comment
- Basic types: string, number, boolean, map, sequence
- Typical use: **configuration** (CI pipelines, Docker Compose)
- A superset of JSON: the same data, less punctuation

</div>
</div>

---

# XML

```xml
<?xml version="1.0" encoding="UTF-8"?>
<course>
  <title>Lightsaber 101</title>
  <professor>Yoda</professor>
  <ects>6</ects>
  <students>
    <student studentId="12345">
      <name>Luke Skywalker</name>
      <program>AIN</program>
    </student>
  </students>
</course>
```

- **Tags** with opening and closing elements, nested as a tree
- **Attributes** inside the opening tag: `studentId="12345"`
- The declaration `<?xml ...?>` names version and encoding
- Grammars (XSD) allow validation – used for large, automated processing

---

# Use Cases

| Format | Typical use | In the Hochschule |
|---|---|---|
| CSV | spreadsheets, simple exports | list of students, exported from a campus system |
| JSON | web APIs, data exchange, documents | a course with its students, REST API (Lecture 21) |
| YAML | configuration | course settings, timetable configuration |
| XML | documents, standards with a grammar | a course with its students; HTML (Lecture 22) |

- You rarely choose freely: the **other side** (device, service, tool) decides
- Rule of thumb: **read** what you get, **write** JSON

---

<!-- _class: kapitel -->

## 2
# Working with Files

os-lib and Mill

---

# Files: Why a Library?

- Java offers `java.io.File` and `java.nio.file.Files` – powerful, but verbose
- **os-lib** (Li Haoyi) wraps them in a small, Scala-friendly API
- Paths are **values** of type `os.Path`, not strings

```scala
//> using scala 3.9.0
//> using dep com.lihaoyi::os-lib:0.11.8
```

```scala
mvn"com.lihaoyi::os-lib:0.11.8"     // Mill: build.mill
```

---

<style scoped>
section { font-size: 20px; }
pre { font-size: 15px; }
</style>

# Mill: Adding the Libraries

In `build.mill` – as in Lecture 18:

```scala
package build
import mill.*, scalalib.*

object files extends ScalaModule:
  def scalaVersion = "3.9.0"
  def mvnDeps = Seq(
    mvn"com.lihaoyi::os-lib:0.11.8",             // files and paths
    mvn"com.lihaoyi::upickle:4.4.3"              // JSON
  )
```

- `::` for **Scala** libraries – Mill adds the suffix `_3` for you
- `./mill files.compile` downloads the libraries from Maven Central
- `./mill files.run` runs the `@main` method
- In the course repository the module is `pr1.filesAndFormats`: `./mill pr1.filesAndFormats.run`

---

# Paths

```scala
val data     = os.pwd / "data"              // current directory + "data"
val students = data / "students.csv"

students.last      // "students.csv"
students.ext       // "csv"
students / os.up   // back to data
os.home            // your home directory
```

- Separators differ: Unix/Linux/macOS `data/students.csv`, Windows `data\students.csv` – in a string literal `"data\\students.csv"` (hence the double backslash)
- Hard-coded separators or `+` concatenation break on the other system – let the library build the path:

```scala
java.nio.file.Paths.get("data", "students.csv")         // plain Java
"data" + java.io.File.separator + "students.csv"        // works, but clumsy
os.pwd / "data" / "students.csv"                        // os-lib: right separator per OS
```

---

# Reading, Writing, Listing

```scala
os.read(file)                       // whole file as String
os.read.lines(file)                 // IndexedSeq[String]
os.write.over(file, "text")         // create or overwrite
os.exists(file)                     // Boolean
os.remove(file)
os.list(data)                       // all entries of a directory
```

- One function per task, all in the `os` object
- `os.write` fails if the file exists – `os.write.over` replaces it
- `createFolders = true` creates missing folders on the way
- Errors are **exceptions** → wrap in `Try` when the file may be broken

---

<!-- _class: kapitel -->

## 3
# Writing Files

The same data as CSV, JSON, YAML and XML

---

# Writing: One Pattern for All Formats

```scala
def write(data: A, file: os.Path): Unit =
  os.write.over(file, render(data), createFolders = true)
```

| Format | `render(data)` | Library |
|---|---|---|
| CSV | header line + one row per student | plain Scala |
| JSON | `write(course, indent = 2)` | uPickle |
| YAML | `key: value` lines, `-` for students | plain Scala |
| XML | tags built as a `String` | plain Scala |

- Step 1: turn the data into a **String** in the target format
- Step 2: `os.write.over` puts the String into a file
- Same two steps for all four formats – only `render` differs

---

# Writing CSV

```scala
object Csv:
  def header: String = "title,professor,ects,studentId,name,program"

  def line(c: Course, s: Student): String =
    s"${c.title},${c.professor},${c.ects},${s.studentId},${s.name},${s.program}"

  def write(course: Course, file: os.Path): Unit =
    val rows = header :: course.students.map(line(course, _))
    os.write.over(file, rows.mkString("\n") + "\n", createFolders = true)
```

- Same shape as `Json.write`: `write(course, file)` and `os.write.over`
- CSV is a table, so the course fields are **repeated** on every student row


---

# `derives`: A Generated Type Class Instance

```scala
import upickle.default.*

case class Point(x: Int, y: Int) derives ReadWriter

write(Point(1, 2))                 // {"x":1,"y":2}
read[Point]("""{"x":1,"y":2}""")    // Point(1,2)
```

- `derives` tells the **compiler** to generate a type class instance for the case class, at compile time – here uPickle's `ReadWriter`
- The generated instance converts the case class **to** JSON (`write`) and **back** (`read`)
- Without `derives` you would write that conversion by hand
- Nested case classes and lists work as long as each case class has its own `derives`

---

# uPickle: JSON for Case Classes

```scala
//> using dep com.lihaoyi::upickle:4.4.3
```

```scala
import upickle.default.*

case class Student(studentId: Int, name: String, program: String) derives ReadWriter

write(Student(12345, "Luke Skywalker", "AIN"))
// {"studentId":12345,"name":"Luke Skywalker","program":"AIN"}
```

- uPickle is by **Li Haoyi**, like os-lib
- `derives ReadWriter` (previous slide): here it pays off – no conversion code by hand
- Field names become JSON keys
- Nested case classes and lists work as well: `Course` contains `List[Student]`

---

# Writing JSON

```scala
case class Course(title: String, professor: String, ects: Int, students: List[Student])
    derives ReadWriter

object Json:
  def write(course: Course, file: os.Path): Unit =
    os.write.over(file, upickle.default.write(course, indent = 2), createFolders = true)
```

```json
{
  "title": "Lightsaber 101",
  "professor": "Yoda",
  "ects": 6,
  "students": [ { "studentId": 12345, ... } ]
}
```

- `indent = 2`: readable output instead of one long line

---

# Writing YAML

```scala
object Yaml:
  def render(c: Course): String =
    val head = s"title: ${c.title}\nprofessor: ${c.professor}\nects: ${c.ects}\nstudents:\n"
    val body = c.students.map { s =>
      s"  - studentId: ${s.studentId}\n    name: ${s.name}\n    program: ${s.program}\n"
    }.mkString
    head + body

  def write(course: Course, file: os.Path): Unit =
    os.write.over(file, render(course), createFolders = true)
```

- Same shape as `Json.write`: build a `String`, then `os.write.over`
- No YAML library – the document is written by hand
- Indentation: two spaces, `-` starts each student


---

<style scoped>
pre { font-size: 13px; }
</style>

# Writing XML

```scala
object Xml:
  def render(c: Course): String =
    val students = c.students.map { s =>
      s"""    <student studentId="${s.studentId}">
         |      <name>${s.name}</name>
         |      <program>${s.program}</program>
         |    </student>""".stripMargin
    }.mkString("\n")
    s"""<course>
       |  <title>${c.title}</title>
       |  <professor>${c.professor}</professor>
       |  <ects>${c.ects}</ects>
       |  <students>
       |$students
       |  </students>
       |</course>
       |""".stripMargin

  def write(course: Course, file: os.Path): Unit =
    os.write.over(file, render(course), createFolders = true)
```

- Same shape as `Json.write`: build a `String`, then `os.write.over`
- Scala 3 has no XML literals – the tags are written as text, no XML library


---

# The Four Files

```scala
@main def lecture19(): Unit =
  val data = os.pwd / "data"

  Csv.write(pt1, data / "students.csv")
  Json.write(pt1, data / "course.json")
  Yaml.write(pt1, data / "course.yaml")
  Xml.write(pt1, data / "course.xml")

  println(os.list(data).filter(os.isFile).map(_.last).sorted.mkString(", "))
  // course.json, course.xml, course.yaml, students.csv
```

- `pt1`: the `Course` with Luke, Mace, Obi-Wan and Qui-Gon
- All four formats write the same course, each in its own syntax
- Run it: `./mill pr1.filesAndFormats.run`

---

<!-- _class: kapitel -->

## 4
# Parsing Files

From text back to case classes

---

# Parsing CSV

```scala
object Csv:
  def parse(lines: Seq[String]): Course =
    val rows = lines.drop(1).filter(_.nonEmpty).map(_.split(",", -1)).toList
    val students = rows.map {
      case Array(_, _, _, id, name, program) =>
        Student(id.trim.toInt, name.trim, program.trim)
    }
    val first = rows.head
    Course(first(0).trim, first(1).trim, first(2).trim.toInt, students)

  def read(file: os.Path): Try[Course] = Try(parse(os.read.lines(file)))
```

- `drop(1)` skips the header; `split(",", -1)` keeps empty fields
- The pattern keeps rows with exactly six fields (Lecture 9)
- Same `read` signature as JSON: `Try[Course]`


---

# Parsing JSON

```scala
object Json:
  def read(file: os.Path): Try[Course] =
    Try(upickle.default.read[Course](os.read(file)))
```

```scala
Json.read(data / "course.json")
// Success(Course(Lightsaber 101,Yoda,6,List(Student(12345,Luke Skywalker,AIN), ...)))
```

- `read[Course](text)`: the type parameter says **what** to parse
- The same `derives ReadWriter` that writes JSON also reads it
- No parsing code by hand – a missing or wrong field becomes an exception

---

<style scoped>
pre { font-size: 15px; }
</style>

# Parsing YAML

```scala
object Yaml:
  def field(lines: List[String], key: String): String =
    lines.find(l => l.startsWith(s"$key:") || l.startsWith(s"- $key:"))
      .map(l => l.substring(l.indexOf(':') + 1).trim)
      .getOrElse(throw IllegalArgumentException(s"missing $key"))

  def parse(text: String): Course =
    val lines = text.linesIterator.map(_.trim).filter(_.nonEmpty).toList
    val chunks = lines.dropWhile(_ != "students:").drop(1)
      .foldLeft(List.empty[List[String]]) { (acc, line) =>
        if line.startsWith("- ") then List(line) :: acc
        else (acc.head :+ line) :: acc.tail
      }.reverse
    val students = chunks.map { c =>
      Student(field(c, "studentId").toInt, field(c, "name"), field(c, "program"))
    }
    Course(field(lines, "title"), field(lines, "professor"),
           field(lines, "ects").toInt, students)

  def read(file: os.Path): Try[Course] = Try(parse(os.read(file)))
```

- `field` takes the text after `key:`; a new student starts at `- `
- Same `read` signature as JSON: `Try[Course]`


---

# Parsing XML

```scala
object Xml:
  def tag(xml: String, name: String): String =
    val open = s"<$name>"
    val close = s"</$name>"
    val start = xml.indexOf(open)
    val end = xml.indexOf(close, start + open.length)
    if start < 0 || end < 0 then throw IllegalArgumentException(s"missing <$name>")
    xml.substring(start + open.length, end).trim

  def parse(xml: String): Course =
    val students = """<student studentId="([^"]+)">([\s\S]*?)</student>""".r
      .findAllMatchIn(xml).map { m =>
        Student(m.group(1).toInt, tag(m.group(2), "name"), tag(m.group(2), "program"))
      }.toList
    Course(tag(xml, "title"), tag(xml, "professor"), tag(xml, "ects").toInt, students)

  def read(file: os.Path): Try[Course] = Try(parse(os.read(file)))
```

- `tag` returns the text between `<name>` and `</name>`
- The regular expression finds each `<student …>` and captures `studentId`
- Same `read` signature as JSON: `Try[Course]` – no XML library


---

# Broken Files

```scala
Json.read(broken / "course.json")      // "ects": "six"
// Failure(upickle.core.TraceVisitor$TraceException: $['ects'])
```

- Real files are often broken: wrong number, missing field, cut off
- uPickle names the **path** of the wrong value: `$['ects']`
- `Try` keeps the program running and tells us **which** file failed
- The same `Try` wraps the hand-written CSV, YAML and XML parsers

---

<style scoped>
section { font-size: 20px; }
pre { font-size: 15px; }
</style>

# Importing a Whole Folder

```scala
for file <- os.list(data).filter(os.isFile).sortBy(_.last) do
  val result = file.ext match
    case "csv"  => Csv.read(file).map(students => s"${students.size} students")
    case "json" => Json.read(file).map(course => s"course ${course.title}")
    case "yaml" => Yaml.read(file).map(course => s"course ${course.title}")
    case "xml"  => Xml.read(file).map(course => s"course ${course.title}")
    case other  => Failure(IllegalArgumentException(s"unknown format: $other"))
  result.fold(
    err => println(s"${file.last}: FAILED (${err.getMessage})"),
    ok  => println(s"${file.last}: $ok"))
```

```text
course.json: course Lightsaber 101
course.xml: course Lightsaber 101
course.yaml: course Lightsaber 101
students.csv: course Lightsaber 101
```

- The file **extension** decides which reader is used; `fold`: one function for `Failure`, one for `Success`

---

# Round Trip

```scala
println(s"CSV round trip ok:  ${Csv.read(data / "students.csv").toOption.contains(pt1)}")
println(s"JSON round trip ok: ${Json.read(data / "course.json").toOption.contains(pt1)}")
println(s"YAML round trip ok: ${Yaml.read(data / "course.yaml").toOption.contains(pt1)}")
println(s"XML round trip ok:  ${Xml.read(data / "course.xml").toOption.contains(pt1)}")
```

```text
CSV round trip ok:  true
JSON round trip ok: true
YAML round trip ok: true
XML round trip ok:  true
```

- **Write, then read**: you get the same data back – case classes compare by value (Lecture 8)
- A simple, convincing test for every storage format

---

# Project Layout

```text
hochschule/
  build.mill                Scala 3.9.0, os-lib, upickle
  data/                     students.csv, course.json, course.yaml, course.xml
  src/main/scala/pr1/files/
    Hochschule.scala        Student, Course, Csv, Json, Yaml, Xml, lecture19
```

- Code in the course repository: `src/main/scala/pr1/19-Files and File Formats/`
- One object per format (`Csv`, `Json`, `Yaml`, `Xml`), each with `write` and `read`
- The model (`Student`, `Course`) knows nothing about files – the formats know the model

---

# Outlook: Is a File Enough?

- Every change **reads and rewrites** the whole `course.json`
- 10,000 students? Two people saving at the same time?
- "All AIN students of all courses" – must load **everything**
- Next lecture: **databases** – data management with queries, instead of one file

---

<!-- _class: inhalt -->

<style scoped>
section { font-size: 20px; }
</style>

# Summary

- Four text formats: **CSV** for tables, **JSON** for exchange, **YAML** for configuration, **XML** for documents
- Running example: the Hochschule – first only `Student` and `Course`
- Mill: `mvnDeps` with os-lib and uPickle
- os-lib: `os.Path`, `os.read`, `os.write.over`, `os.list`
- JSON: `write` and `read[Course]` with uPickle, `derives ReadWriter`
- CSV, YAML and XML: hand-written, same shape – `write(course, file)` and `read(file): Try[Course]`
- `Try` for broken files; a round trip tests every format

---

<!-- _class: aufgabe -->

# Task

- Run `./mill pr1.filesAndFormats.run` and open the four files in `data/`
- Add a case class `Room(name: String, seats: Int)` with three rooms
- Write the rooms as `rooms.csv`, `rooms.json`, `rooms.yaml` and `rooms.xml`
- Read them back and check the **round trip**
- Bonus: make the CSV parser accept `;` as separator as well

---

<style scoped>
table { font-size: 0.72em; }
th, td { padding: 4px 12px; white-space: nowrap; }
</style>

# Project Ideas

Examples for your own project. Your own idea in the same style is just as welcome:

| # | Project | Domain model | File format |
|---|---|---|---|
| 1 | Calendar (recurring events) | `Calendar`, `Event`, `Recurrence` (enum) | iCalendar `.ics` |
| 2 | Appointments (consultation hours) | `Slot`, `Booking`, `Person` | CSV |
| 3 | CD collection | `Album`, `Artist`, `Track` | XML |
| 4 | Shared flat expenses (who owes whom) | `Flatmate`, `Expense`, `Share` | CSV |
| 5 | Gym log (machines, sets, reps) | `Machine`, `Exercise`, `WorkoutSet` | JSON |
| 6 | Recipe book | `Recipe`, `Ingredient`, `Unit` (enum) | YAML |
| 7 | Library (lending) | `Book`, `Member`, `Loan` | JSON |
| 8 | Vehicle logbook (rides, fuel) | `Vehicle`, `Ride`, `Refuel` | CSV |
| 9 | Phone book | `Contact`, `PhoneNumber`, `Address` | vCard `.vcf` or CSV |

- Same size for your own idea: 2–3 case classes, one import and one storage format

---

<!-- _class: abschluss -->

# Questions?

## Thank you!

marko.boger@htwg-konstanz.de
