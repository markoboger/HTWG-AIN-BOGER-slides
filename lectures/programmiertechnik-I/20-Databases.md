---
marp: true
theme: htwg-pt1
paginate: true
footer: "![](../../themes/htwgin40.png)&nbsp;&nbsp;Prof. Dr. Marko Boger, Prof. Dr. Pascal Laube"
_footer: ""
---

![bg](../../themes/htwgin-titel.png)

### Prof. Dr. Marko Boger, Prof. Dr. Pascal Laube
# Lecture 20: Databases

<p class="small">SQL and NoSQL databases: a look at both, and how they compare</p>

---

<!-- _class: inhalt -->

<style scoped>
section { font-size: 20px; }
</style>

# Goals

In this lecture you will learn

- why a single JSON file is not enough for real data
- the **repository pattern**: one trait, several implementations
- a **document store** (NoSQL style) built from our JSON file
- the **relational model**: tables, rows, keys, joins
- **SQL** basics: `CREATE`, `INSERT`, `SELECT`, `JOIN`, `GROUP BY`
- **functional relational mapping** with **ScalaSql** and SQLite
- how to test two implementations against each other

---

<!-- _class: kapitel -->

## 1
# Why a Database?

From files to data management

---

# The Problem with `hochschule.json`

- Every change **reads and rewrites** the whole file
- Two programs saving at the same time → one change is **lost**
- A crash in the middle of `write` → a **broken** file
- "All AIN students of all courses" → load **everything** into memory
- What we want:
  - change small parts, safely (**transactions**)
  - ask questions without loading everything (**queries**)
  - several users at once (**concurrency**)

---

# Database Systems

- A **database management system** (DBMS) stores data and answers queries
- **Relational** (SQL): data in tables – PostgreSQL, MySQL, Oracle, **SQLite**
- **NoSQL**: everything else – documents (MongoDB), key-value (Redis), graphs (Neo4j)
- **SQLite**: a whole SQL database in **one file**, no server needed
  - in every phone, every browser, many desktop apps
  - perfect for learning and for small applications
- We will keep **both** worlds – behind one interface

---

<!-- _class: kapitel -->

## 2
# The Repository Pattern

One interface, many storages

---

# Repository: the Idea

- The rest of the program should **not care** where data lives
- A **repository** offers domain operations: "all programs", "add a course"
- Storage details are hidden behind a **trait** (Lecture 17)

```text
          Lecture20 / web server (Lecture 21)
                        │
              HochschuleRepository   ← trait
                ┌───────┴────────┐
      JsonFileRepository    SqlRepository
       hochschule.json      hochschule.db
```

---

# The Trait

```scala
trait HochschuleRepository:
  def programs: List[Program]
  def addProgram(program: Program): Unit
  def courses: List[Course]
  def addCourse(course: Course): Unit

  def course(id: Int): Option[Course] = courses.find(_.id == id)
  def program(id: Int): Option[Program] = programs.find(_.id == id)
  def nextCourseId: Int = courses.map(_.id).maxOption.getOrElse(0) + 1

  def ectsPerProgram: Map[String, Int] =
    courses.groupMapReduce(c => program(c.programId).fold("?")(_.name))(_.ects)(_ + _)
```

- Four **abstract** methods – every storage must implement them
- The rest has a **default** built on top – may be overridden

---

# Option Instead of null

```scala
def course(id: Int): Option[Course] = courses.find(_.id == id)
```

```scala
repo.course(2).map(_.students.map(_.name))    // Some(List(Obi-Wan Kenobi, Qui-Gon Jinn))
repo.course(99)                               // None
```

- "Not found" is a normal answer, not an error
- `Option` makes it visible in the type (Lecture 15)
- In Lecture 21 `None` becomes **HTTP 404**

---

<!-- _class: kapitel -->

## 3
# A Document Store

NoSQL with a JSON file

---

# Documents

- A **document store** saves whole objects as documents – usually JSON
- No fixed schema, nested data is natural: a course **contains** its students and rooms
- Our version: the whole Hochschule is **one** document

```scala
case class Hochschule(programs: List[Program], courses: List[Course]) derives ReadWriter
```

- Real document databases (MongoDB, CouchDB) add indexes, queries and concurrency

---

# JsonFileRepository

```scala
class JsonFileRepository(file: os.Path) extends HochschuleRepository:
  private def load: Hochschule =
    if os.exists(file) then read[Hochschule](os.read(file)) else Hochschule(Nil, Nil)
  private def save(hs: Hochschule): Unit = os.write.over(file, write(hs, indent = 2))

  def programs: List[Program] = load.programs
  def courses: List[Course] = load.courses
  def addProgram(p: Program): Unit = save(load.copy(programs = load.programs :+ p))
  def addCourse(c: Course): Unit = save(load.copy(courses = load.courses :+ c))
```

- Ten lines – reuses os-lib and uPickle from Lecture 19
- `copy`: a new immutable `Hochschule` with one field changed

---

# Document-Oriented Databases

- **MongoDB** stores JSON documents in **collections** – one course is one document
- **Schema flexibility**: no fixed schema – documents in a collection may have different fields
- **Queries** reach into nested documents via **paths** written with dot notation

<div class="columns" style="gap: 1.2rem; align-items: start;">
<div>

```json
{ "id": 1, "programId": 1, "semester": "2026-WS",
  "title": "Lightsaber 101", "professor": "Yoda",
  "ects": 6,
  "students": [
    { "studentId": 12345, "name": "Luke Skywalker",
      "program": "AIN" },
    { "studentId": 23456, "name": "Mace Windu",
      "program": "AIN" },
    { "studentId": 34567, "name": "Obi-Wan Kenobi",
      "program": "KIB" },
    { "studentId": 45678, "name": "Qui-Gon Jinn",
      "program": "KIB" }
  ],
  "rooms": [] }
```

</div>
<div>

Collection `courses` in database `hochschule`

```javascript
db.courses.find(
  { "students.program": "AIN" })
```

- `"students.program"` is a **path**: the field `program` inside the embedded `students`
- Result: every course document with **at least one** AIN student

</div>
</div>

---

# Inserting and Finding Documents

Insert one course document into the collection `courses`:

```javascript
db.courses.insertOne({
  id: 2, programId: 2, semester: "2026-WS",
  title: "Mathematik I", professor: "Yoda", ects: 6,
  students: [
    { studentId: 34567, name: "Obi-Wan Kenobi", program: "KIB" },
    { studentId: 45678, name: "Qui-Gon Jinn",   program: "KIB" }
  ],
  rooms: []
})
```

Find documents with a **filter**; the second argument keeps only some fields:

```javascript
db.courses.find({ professor: "Yoda" }, { _id: 0, title: 1 })
// { title: 'Lightsaber 101' }
// { title: 'Mathematik I' }
```

- The filter is itself a document: `{ professor: "Yoda" }` means "professor equals Yoda"
- Every document gets an `_id` from MongoDB – our own `id` stays the course id

---

# Nested Fields and Indexes

**Dot notation** addresses fields inside embedded documents and arrays:

```javascript
db.courses.find({ "students.studentId": 12345 })  // courses of Luke Skywalker
db.courses.find({ "students.program": "KIB" })    // courses with KIB students
```

An **index** lets MongoDB find documents without reading the whole collection:

```javascript
db.courses.createIndex({ "students.program": 1 })
```

Change **one** document instead of rewriting the whole `hochschule.json`:

```javascript
db.courses.updateOne({ id: 1 },
  { $push: { rooms: { name: "O 205", seats: 40 } } })
```

- Compared with `JsonFileRepository`: **queries**, **indexes**, **concurrent access** and a **server**

---

# MongoDB from Scala

The **MongoDB Scala driver** talks to the server – behind the same repository trait:

```scala
import org.mongodb.scala.*
import scala.concurrent.Await
import scala.concurrent.duration.*

class MongoRepository(uri: String) extends HochschuleRepository:
  private val db = MongoClient(uri).getDatabase("hochschule")
  private val courseDocs = db.getCollection[Document]("courses")
  // programs, addProgram: the same pattern with a collection "programs"
  private def await[T](obs: Observable[T]): Seq[T] = Await.result(obs.collect().head(), 10.seconds)

  def addCourse(c: Course): Unit =
    await(courseDocs.insertOne(Document(write(c))))

  def courses: List[Course] =
    await(courseDocs.find()).map(d => read[Course](d.toJson())).toList
```

- `Document(write(c))`: uPickle turns the course into JSON, MongoDB stores it as a document
- The driver is **asynchronous** – `await` waits, so the repository methods return plain lists

---
# SQL – Basics

<style scoped>
.blk { display: grid; grid-template-columns: 1fr 1fr; gap: 0.7rem 1.1rem; margin-top: 0.2rem; font-size: 0.9em; }
.blk .b { align-self: start; }
.blk .b { background: #f1f8f7; border-left: 7px solid #009b91; border-radius: 12px; padding: 0.3rem 0.9rem 0.25rem; }
.blk h3 { margin: 0 0 0.15rem; font-size: 1.02em; color: #009b91; }
.blk ul { margin: 0.1rem 0 0.25rem; padding-left: 1.1em; }
.blk li { margin: 0.1rem 0; }
</style>

<div class="blk">
<div class="b" markdown="1">

### Origin

- From IBM's **System R** in the 1970s – first called **SEQUEL**, by Donald Chamberlin and Raymond Boyce
- Builds on **Edgar F. Codd**'s relational model (1970)
- Standardised by **ANSI** in 1986 and **ISO** in 1987

</div>
<div class="b" markdown="1">

### The Name

- **S**tructured **Q**uery **L**anguage
- A **declarative** language: you say **what** you want, not **how** to get it

</div>
<div class="b" markdown="1">

### What SQL Can Do

- **Query** data (`SELECT`), **insert** (`INSERT`), **change** (`UPDATE`), **delete** (`DELETE`)
- **Define** tables and schemas (DDL), **grant** rights (DCL)
- Group changes into **transactions**

</div>
<div class="b" markdown="1">

### Adoption

- Practically every relational database speaks SQL: MySQL, PostgreSQL, Oracle, SQL Server, SQLite
- Some NoSQL systems also offer SQL-like interfaces
- One of the most widely used programming languages worldwide

</div>
</div>

---

<!-- _class: kapitel -->

## 4
# The Relational Model

Tables, keys and SQL

---

# Tables

**program_row**

| id | name | title |
|---|---|---|
| 1 | AIN | Applied Computer Science |
| 2 | KIB | Applied Artificial Intelligence |

**course_row**

| id | program_id | semester | title | professor | ects |
|---|---|---|---|---|---|
| 1 | 1 | 2026-WS | Lightsaber 101 | Yoda | 6 |
| 2 | 2 | 2026-WS | Mathematik I | Yoda | 6 |

- `id`: **primary key**; `program_id`: **foreign key** pointing to a program

---

# Lists Become Tables

- A table cell holds a single value – no lists
- A course has **many** students and **many** rooms
- → separate tables that point back to the course

| course_id | student_id | name | program |
|---|---|---|---|
| 1 | 12345 | Luke Skywalker | AIN |
| 1 | 23456 | Mace Windu | AIN |
| 1 | 34567 | Obi-Wan Kenobi | KIB |
| 1 | 45678 | Qui-Gon Jinn | KIB |

- This is called **normalisation**
- Contrast: the document store keeps the students **inside** the course

---

# SQL: Creating Tables

```sql
CREATE TABLE IF NOT EXISTS program_row (id INTEGER PRIMARY KEY, name TEXT, title TEXT)
CREATE TABLE IF NOT EXISTS course_row (id INTEGER PRIMARY KEY, program_id INTEGER,
                                       semester TEXT, title TEXT, professor TEXT, ects INTEGER)
CREATE TABLE IF NOT EXISTS student_row (course_id INTEGER, student_id INTEGER,
                                        name TEXT, program TEXT)
CREATE TABLE IF NOT EXISTS room_row (course_id INTEGER, idx INTEGER,
                                     name TEXT, seats INTEGER)
```

- **SQL** (Structured Query Language): the language of relational databases
- Types in SQLite: `INTEGER`, `REAL`, `TEXT`, `BLOB`
- Semesters are stored as text: `2026-WS`

---

# SQL: Queries

```sql
INSERT INTO program_row (id, name, title) VALUES (1, 'AIN', 'Applied Computer Science');

SELECT title FROM program_row WHERE name = 'AIN';

SELECT program_row.name, SUM(course_row.ects)
FROM course_row JOIN program_row ON course_row.program_id = program_row.id
GROUP BY program_row.name;
```

- `JOIN`: combine rows of two tables where the keys match
- `GROUP BY` + `SUM`: one result row per program
- The database does the work – we only get the **answer**

---

# SQL as Strings: Dangerous

```scala
val sql = s"SELECT * FROM program_row WHERE name = '$name'"
```

- What if `name` is `x' OR '1'='1` ? → **SQL injection**
- Typos in table or column names show up only at **runtime**
- Results come back as untyped rows – we convert them by hand
- Better: let the **compiler** check our queries

---

# Documents or Tables?

| | MongoDB (documents) | Relational (tables) |
|---|---|---|
| Students of a course | **embedded** in the course document | own table `student_row` with `course_id` |
| Schema | flexible, per document | fixed, checked by the database |
| Queries into nested data | paths: `"students.program"` | `JOIN` of tables |
| Links between objects | copied into the document | **foreign keys** |

- Both can hide behind `HochschuleRepository` – the rest of the program does not change
- Next: **Scala SQL** – SQL from Scala, checked by the compiler

---
# Scala SQL

SQL from Scala, behind the same repository trait – as `MongoRepository` does for MongoDB:

<div class="columns" style="gap: 1.2rem; align-items: start;">
<div>

```scala
class SqlRepository(url: String)
    extends HochschuleRepository:
  // connects to SQLite via ScalaSql

  def addProgram(p: Program): Unit =
    client.transaction { db =>
      db.run(ProgramRow.insert.columns(
        _.id := p.id, _.name := p.name,
        _.title := p.title))
    }

  def programs: List[Program] =
    client.transaction { db =>
      db.run(ProgramRow.select)
        .map(r => Program(r.id, r.name, r.title))
        .toList
    }
```

</div>
<div>

- **ScalaSql** (Li Haoyi) writes queries as **Scala collection operations** – the compiler checks them, the SQL is generated
- No SQL built from strings → no SQL injection
- The **tables** (`program_row`, `course_row`, …) stay hidden behind the trait
- `report(repo)` runs unchanged with `SqlRepository`

</div>
</div>

- The next slides show ScalaSql step by step

---

<!-- _class: kapitel -->

## 5
# ScalaSql

Functional relational mapping

---

# ScalaSql

- Library by Li Haoyi – queries written as **Scala collection operations**
- **Functional relational mapping**: tables are case classes, queries are values
- Type-checked by the compiler, SQL is generated

```scala
//> using dep com.lihaoyi::scalasql:0.3.2
//> using dep org.xerial:sqlite-jdbc:3.53.4.0
```

```scala
"com.lihaoyi" %% "scalasql"    % "0.3.2",
"org.xerial"  %  "sqlite-jdbc" % "3.53.4.0"      // Java library: single %
```

- ScalaSql 0.3.2 needs **Scala 3.6.2 or newer** – fine with 3.9.0

---

# Tables as Case Classes

```scala
case class ProgramRow[T[_]](id: T[Int], name: T[String], title: T[String])
object ProgramRow extends Table[ProgramRow]

case class CourseRow[T[_]](id: T[Int], programId: T[Int], semester: T[String],
                           title: T[String], professor: T[String], ects: T[Int])
object CourseRow extends Table[CourseRow]
```

- `T[_]` is a **higher-kinded type parameter** (generics, Lecture 9/17)
  - in a query: `T` = `Expr` – a column expression
  - in a result: `T` = `Id` – a plain value
- Names are mapped: `CourseRow` → `course_row`, `programId` → `program_id`

---

# Connecting

```scala
class SqlRepository(url: String) extends HochschuleRepository:
  private val ds = org.sqlite.SQLiteDataSource()
  ds.setUrl(url)
  private val client = DbClient.DataSource(ds, config = new Config {})
  client.transaction(db => Schema.ddl.foreach(db.updateRaw(_)))
```

- `jdbc:sqlite:hochschule.db`: JDBC URL – SQLite database in a file
- `client.transaction { db => ... }`: all or nothing
- `updateRaw`: plain SQL for the `CREATE TABLE` statements

---

# Insert

```scala
def addProgram(p: Program): Unit = client.transaction { db =>
  db.run(ProgramRow.insert.columns(_.id := p.id, _.name := p.name, _.title := p.title))
}
```

- `ProgramRow.insert.columns(...)` builds an `INSERT` statement
- `_.name := p.name`: column gets a value – wrong type → compile error
- Values are passed as **parameters** – no SQL injection possible
- The name is stored as text: `AIN`

---

# Select

```scala
def programs: List[Program] = client.transaction { db =>
  db.run(ProgramRow.select).map(r => Program(r.id, r.name, r.title)).toList
}
```

```scala
db.run(ProgramRow.select.filter(_.name === "AIN").map(_.title))
```

- Looks like collection code (Lecture 12): `select`, `filter`, `map`, `sortBy`
- `===` instead of `==`: compares **in the database**
- Rows (`ProgramRow[Id]`) are converted into domain objects (`Program`)

---

# Reading a Course with Its Lists

```scala
def courses: List[Course] = client.transaction { db =>
  db.run(CourseRow.select.sortBy(_.id)).map { r =>
    val students = db.run(StudentRow.select.filter(_.courseId === r.id))
      .map(s => Student(s.studentId, s.name, s.program))
    val rooms = db.run(RoomRow.select.filter(_.courseId === r.id).sortBy(_.idx))
      .map(rm => Room(rm.name, rm.seats))
    Course(r.id, r.programId, r.semester, r.title, r.professor, r.ects,
           students.toList, rooms.toList)
  }.toList
}
```

- Three tables → one `Course` again
- One query per course: simple, but slow for many courses (the "N+1 problem")

---

# Join and Group By

```scala
override def ectsPerProgram: Map[String, Int] = client.transaction { db =>
  db.run(
    CourseRow.select
      .join(ProgramRow)(_.programId === _.id)
      .groupBy { case (_, program) => program.name } { rows => rows.sumBy(_._1.ects) }
  ).toMap
}
```

- Overrides the default from the trait – now the **database** sums up
- `join` gives pairs `(course, program)`, `groupBy` + `sumBy` aggregate

---

# The Generated SQL

```scala
db.renderSql(
  CourseRow.select.join(ProgramRow)(_.programId === _.id)
    .groupBy { case (_, program) => program.name } { rows => rows.sumBy(_._1.ects) })
```

```sql
SELECT program_row1.name AS res_0, SUM(course_row0.ects) AS res_1
FROM course_row course_row0
JOIN program_row program_row1 ON (course_row0.program_id = program_row1.id)
GROUP BY program_row1.name
```

- Exactly the SQL we wrote by hand – but checked by the compiler
- `sbt "runMain hochschule.showSql"` prints it

---

<!-- _class: kapitel -->

## 6
# Two Implementations, One Program

Swapping the storage

---

# Using the Trait

```scala
def report(repo: HochschuleRepository): Unit =
  println(s"  programs: ${repo.programs.map(_.name)}")
  println(s"  courses: ${repo.courses.map(c => s"${c.id} ${c.title} (${c.students.size} students)")}")
  println(s"  ects per program: ${repo.ectsPerProgram}")
  println(s"  course 2 students: ${repo.course(2).map(_.students.map(_.name))}")
```

```scala
val repos = List(
  "JSON file" -> JsonFileRepository(os.pwd / "hochschule.json"),
  "SQLite"    -> SqlRepository("jdbc:sqlite:hochschule.db"))
for (name, repo) <- repos do
  SampleData.fill(repo, data)
  println(name)
  report(repo)
```

---

# Same Answers

```text
JSON file
  programs: List(AIN, KIB)
  ects per program: Map(AIN -> 6, KIB -> 6)
  course 2 students: Some(List(Obi-Wan Kenobi, Qui-Gon Jinn))
SQLite
  programs: List(AIN, KIB)
  ects per program: Map(AIN -> 6, KIB -> 6)
  course 2 students: Some(List(Obi-Wan Kenobi, Qui-Gon Jinn))
same courses in both: true
```

- `report` does not know which storage it uses – **polymorphism**
- Comparing both implementations is a cheap but strong **test**

---

# SQL or Documents?

| | Relational (SQLite) | Document (JSON) |
|---|---|---|
| Schema | fixed, checked | free |
| Nested data | split into tables | natural |
| Queries | powerful (`JOIN`, `GROUP BY`) | in your own code |
| Concurrency, transactions | built in | do it yourself |
| Setup | driver, schema | none |

- No winner – it depends on the data and the questions
- The repository trait lets us **postpone** the decision

---

<!-- _class: inhalt -->

<style scoped>
section { font-size: 20px; }
</style>

# Summary

- Files reach their limits: concurrency, crashes, queries
- **Repository pattern**: a trait with domain operations, storage hidden behind it
- Document store: the Hochschule as one JSON document
- Relational model: tables, primary and foreign keys, normalisation
- SQL: `CREATE`, `INSERT`, `SELECT`, `JOIN`, `GROUP BY` – never build SQL from strings
- **ScalaSql**: tables as case classes `T[_]`, queries as collection operations, SQL generated
- Two implementations, one program – compare them to test

---

<!-- _class: aufgabe -->

# Task

- Check out `v20-db` and run `sbt "runMain hochschule.lecture20"`
- Add `ectsPerSemester` to the trait with a default implementation; override it in `SqlRepository`
- Write `coursesOfProgram(programId: Int): List[Course]` – in SQL with `filter`
- Open `hochschule.db` with the `sqlite3` tool and run the `JOIN` query by hand
- Bonus: read all students with **one** query instead of one per course

---

<!-- _class: abschluss -->

# Questions?

## Thank you!

marko.boger@htwg-konstanz.de
