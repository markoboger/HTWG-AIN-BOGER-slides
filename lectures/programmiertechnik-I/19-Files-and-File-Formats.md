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
# Lecture 19: Files and File Formats

<p class="small">Running example: the Hochschule (Star Wars) · os-lib, uPickle, scala-yaml, scala-xml</p>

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
- how to **write** the same data as CSV, JSON, YAML and XML
- how to **parse** the four formats again – and handle broken files with `Try` (Lecture 15)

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
case class Student(matrikel: Int, name: String, program: String)

case class Course(title: String, professor: String, ects: Int, students: List[Student])
```

- The **Hochschule** from earlier semesters: `Professor`, `Student`, `Course`, `Room`
- Today a **Star Wars** theme, as in earlier lectures: the students are Padawans, the professor is **Yoda**
- Today only the **smallest model** that shows the formats: students and one course
- The full domain model comes in a later lecture
- Data used on the next slides:
  - **Luke Skywalker** (12345, AIN), **Mace Windu** (23456, AIN),
    **Obi-Wan Kenobi** (34567, KIB), **Qui-Gon Jinn** (45678, KIB)
  - the course **Programmiertechnik I**, Yoda, 6 ECTS

---

# CSV

```text
matrikel,name,program
12345,Luke Skywalker,AIN
23456,Mace Windu,AIN
34567,Obi-Wan Kenobi,KIB
45678,Qui-Gon Jinn,KIB
```

- The first row is the **header**, defining the columns
- Each following row is one record – here one **student**
- Spreadsheets (Excel, Numbers) open and save CSV
- Pitfalls: commas inside values (`Skywalker, Luke`), `;` instead of `,`, decimal comma

---

# JSON

```json
{
  "title": "Programmiertechnik I",
  "professor": "Yoda",
  "ects": 6,
  "students": [
    { "matrikel": 12345, "name": "Luke Skywalker", "program": "AIN" },
    { "matrikel": 23456, "name": "Mace Windu", "program": "AIN" },
    { "matrikel": 34567, "name": "Obi-Wan Kenobi", "program": "KIB" },
    { "matrikel": 45678, "name": "Qui-Gon Jinn", "program": "KIB" }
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
title: Programmiertechnik I
professor: Yoda
ects: 6          # a comment
students:
  - matrikel: 12345
    name: Luke Skywalker
    program: AIN
  - matrikel: 23456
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
  <title>Programmiertechnik I</title>
  <professor>Yoda</professor>
  <ects>6</ects>
  <students>
    <student matrikel="12345">
      <name>Luke Skywalker</name>
      <program>AIN</program>
    </student>
  </students>
</course>
```

- **Tags** with opening and closing elements, nested as a tree
- **Attributes** inside the opening tag: `matrikel="12345"`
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
    mvn"com.lihaoyi::upickle:4.4.3",             // JSON
    mvn"org.virtuslab::scala-yaml:0.3.3",        // YAML
    mvn"org.scala-lang.modules::scala-xml:2.5.0" // XML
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
| CSV | header line + one line per student | plain Scala |
| JSON | `write(course, indent = 2)` | uPickle |
| YAML | `course.asYaml` | scala-yaml |
| XML | `PrettyPrinter(80, 2).format(toXml(course))` | scala-xml |

- Step 1: turn the data into a **String** in the target format
- Step 2: `os.write.over` puts the String into a file
- Same data, same two steps – only `render` differs

---

# Writing CSV

```scala
object Csv:
  def header: String = "matrikel,name,program"

  def line(s: Student): String = s"${s.matrikel},${s.name},${s.program}"

  def write(students: List[Student], file: os.Path): Unit =
    os.write.over(file, (header :: students.map(line)).mkString("\n") + "\n",
                  createFolders = true)
```

```text
matrikel,name,program
12345,Luke Skywalker,AIN
```

- `header :: students.map(line)`: the header row first, then one line per student
- `mkString("\n")` joins the lines; a final `"\n"` ends the last line

---

# uPickle: JSON for Case Classes

```scala
//> using dep com.lihaoyi::upickle:4.4.3
```

```scala
import upickle.default.*

case class Student(matrikel: Int, name: String, program: String) derives ReadWriter

write(Student(12345, "Luke Skywalker", "AIN"))
// {"matrikel":12345,"name":"Luke Skywalker","program":"AIN"}
```

- uPickle is by **Li Haoyi**, like os-lib
- `derives ReadWriter` as introduced in Lecture 17 – here it pays off: no conversion code by hand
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
  "title": "Programmiertechnik I",
  "professor": "Yoda",
  "ects": 6,
  "students": [ { "matrikel": 12345, ... } ]
}
```

- `indent = 2`: readable output instead of one long line

---

# scala-yaml: YAML for Case Classes

```scala
//> using dep org.virtuslab::scala-yaml:0.3.3
```

```scala
import org.virtuslab.yaml.*

case class Student(matrikel: Int, name: String, program: String)
    derives ReadWriter, YamlCodec

object Yaml:
  def write(course: Course, file: os.Path): Unit =
    os.write.over(file, course.asYaml, createFolders = true)
```

- **scala-yaml** (VirtusLab): a Scala 3 library, same idea as uPickle
- `derives YamlCodec` generates the conversion from and to YAML
- `course.asYaml` returns the YAML text as a `String`

---

<style scoped>
section { font-size: 20px; }
pre { font-size: 15px; }
</style>

# Writing XML

```scala
//> using dep org.scala-lang.modules::scala-xml:2.5.0
```

```scala
import scala.xml.*

def el(name: String, kids: Node*): Elem =
  Elem(null, name, Null, TopScope, true, kids*)

def el(name: String, attr: (String, String), kids: Node*): Elem =
  Elem(null, name, UnprefixedAttribute(attr._1, attr._2, Null), TopScope, true, kids*)

def toXml(s: Student): Elem =
  el("student", "matrikel" -> s.matrikel.toString,
    el("name", Text(s.name)), el("program", Text(s.program)))
```

- Scala 3 has **no XML literals**, so a small `el` helper builds the tree
- `toXml` for `Course` nests these the same way; then `os.write.over` as before

---

# The Four Files

```scala
@main def lecture19(): Unit =
  val data = os.pwd / "data"

  Csv.write(pt1.students, data / "students.csv")
  Json.write(pt1, data / "course.json")
  Yaml.write(pt1, data / "course.yaml")
  Xml.write(pt1, data / "course.xml")

  println(os.list(data).filter(os.isFile).map(_.last).sorted.mkString(", "))
  // course.json, course.xml, course.yaml, students.csv
```

- `pt1`: the `Course` with Luke, Mace, Obi-Wan and Qui-Gon
- Four formats written with the same two steps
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
  def parse(lines: Seq[String]): List[Student] =
    lines.drop(1).map(_.split(",")).collect {
      case Array(matrikel, name, program) =>
        Student(matrikel.trim.toInt, name.trim, program.trim)
    }.toList

  def read(file: os.Path): Try[List[Student]] = Try(parse(os.read.lines(file)))
```

- `drop(1)` skips the header
- `collect` with a **pattern** keeps only rows with exactly three fields (Lecture 9)
- `Try` turns a `NumberFormatException` into a `Failure` (Lecture 15)

---

# Parsing JSON

```scala
object Json:
  def read(file: os.Path): Try[Course] =
    Try(upickle.default.read[Course](os.read(file)))
```

```scala
Json.read(data / "course.json")
// Success(Course(Programmiertechnik I,Yoda,6,List(Student(12345,Luke Skywalker,AIN), ...)))
```

- `read[Course](text)`: the type parameter says **what** to parse
- The same `derives ReadWriter` that writes JSON also reads it
- No parsing code by hand – a missing or wrong field becomes an exception

---

# Parsing YAML

```scala
object Yaml:
  def read(file: os.Path): Either[YamlError, Course] =
    os.read(file).as[Course]
```

```scala
Yaml.read(data / "course.yaml")
// Right(Course(Programmiertechnik I,Yoda,6,List(Student(12345,Luke Skywalker,AIN), ...)))
```

- `text.as[Course]` parses YAML into a `Course`
- scala-yaml returns an **`Either`**: `Left(error)` or `Right(value)` – no exception
- `.toTry` converts it to a `Try` if you want the same style as before

---

<style scoped>
section { font-size: 20px; }
pre { font-size: 15px; }
</style>

# Parsing XML

```scala
object Xml:
  def parse(xml: String): Course =
    val doc = XML.loadString(xml)
    val students = (doc \\ "student").map { s =>
      Student((s \@ "matrikel").toInt, (s \ "name").text, (s \ "program").text)
    }.toList
    Course((doc \ "title").text, (doc \ "professor").text,
           (doc \ "ects").text.toInt, students)

  def read(file: os.Path): Try[Course] = Try(parse(os.read(file)))
```

| Expression | Meaning |
|---|---|
| `XML.loadString(s)` | parse a string into a tree |
| `doc \\ "student"` | all `student` elements, at any depth |
| `s \ "name"` | direct children named `name` |
| `s \@ "matrikel"` | value of the attribute `matrikel` |

---

# Broken Files

```scala
Csv.read(broken / "students.csv")      // matrikel "12a45"
// Failure(java.lang.NumberFormatException: For input string: "12a45")

Json.read(broken / "course.json")      // "ects": "six"
// Failure(upickle.core.TraceVisitor$TraceException: $['ects'])

Yaml.read(broken / "course.yaml")      // ects: [6   (bracket never closed)
// Left(org.virtuslab.yaml.ParseError$ExpectedTokenKind: Expected FlowSequenceEnd ...)

Xml.read(broken / "course.xml")        // <course><title>...  (tag never closed)
// Failure(org.xml.sax.SAXParseException: XML document structures must start and end ...)
```

- Real files are often broken: wrong number, missing field, cut off
- `Try` and `Either` keep the program running and tell us **which** file failed
- Never let one bad file crash the whole import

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
    case "yaml" => Yaml.read(file).toTry.map(course => s"course ${course.title}")
    case "xml"  => Xml.read(file).map(course => s"course ${course.title}")
    case other  => Failure(IllegalArgumentException(s"unknown format: $other"))
  result.fold(
    err => println(s"${file.last}: FAILED (${err.getMessage})"),
    ok  => println(s"${file.last}: $ok"))
```

```text
course.json: course Programmiertechnik I
course.xml: course Programmiertechnik I
course.yaml: course Programmiertechnik I
students.csv: 4 students
```

- The file **extension** decides which parser is used; `fold`: one function for `Failure`, one for `Success`

---

# Round Trip

```scala
println(s"CSV round trip ok:  ${Csv.read(data / "students.csv").toOption.contains(pt1.students)}")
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
  build.mill                Scala 3.9.0, os-lib, upickle, scala-yaml, scala-xml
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
- Mill: `mvnDeps` with os-lib, uPickle, scala-yaml and scala-xml
- os-lib: `os.Path`, `os.read`, `os.write.over`, `os.list`
- Writing: turn the data into a `String` – CSV by hand, `write` (uPickle), `asYaml` (scala-yaml), `toXml` (scala-xml) – then `os.write.over`
- Parsing: CSV with `split` + pattern matching, `read[Course]`, `as[Course]`, and `\\` / `\@` for XML
- `derives ReadWriter` and `derives YamlCodec`: no conversion code by hand
- `Try` and `Either` for broken files; a round trip tests every format

---

<!-- _class: aufgabe -->

# Task

- Run `./mill pr1.filesAndFormats.run` and open the four files in `data/`
- Add a case class `Room(name: String, seats: Int)` with three rooms
- Write the rooms as `rooms.csv`, `rooms.json`, `rooms.yaml` and `rooms.xml`
- Read them back and check the **round trip**
- Make the CSV parser accept `;` as separator as well
- Bonus: extend the folder import – print a **summary** of how many files were read and how many failed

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
