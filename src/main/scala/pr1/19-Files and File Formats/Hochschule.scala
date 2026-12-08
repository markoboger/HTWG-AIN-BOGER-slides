// Programming I — Lecture 19: Files and File Formats
// Running example: a Star Wars-themed Hochschule — only tiny data (students, one course), so the formats are the focus.
// The full domain model (Professor, Room, ...) comes in later lectures.
// JSON: uPickle. CSV, YAML and XML: short hand-written writers and parsers, no extra library.
// Run with: ./mill pr1.filesAndFormats.run     (writes and reads the files in ./data)

package pr1.files

import upickle.default.*

import scala.util.{Failure, Try}

case class Student(studentId: Int, name: String, program: String) derives ReadWriter

case class Course(title: String, professor: String, ects: Int, students: List[Student])
    derives ReadWriter

val luke    = Student(12345, "Luke Skywalker", "AIN")
val mace    = Student(23456, "Mace Windu", "AIN")
val obiwan  = Student(34567, "Obi-Wan Kenobi", "KIB")
val quigon  = Student(45678, "Qui-Gon Jinn", "KIB")

val pt1 = Course("Lightsaber 101", "Yoda", 6, List(luke, mace, obiwan, quigon))

// --- CSV: one header, one row per student; the course fields are repeated -----

object Csv:
  def header: String = "title,professor,ects,studentId,name,program"

  def line(c: Course, s: Student): String =
    s"${c.title},${c.professor},${c.ects},${s.studentId},${s.name},${s.program}"

  def write(course: Course, file: os.Path): Unit =
    val rows = header :: course.students.map(line(course, _))
    os.write.over(file, rows.mkString("\n") + "\n", createFolders = true)

  def parse(lines: Seq[String]): Course =
    val rows = lines.drop(1).filter(_.nonEmpty).map(_.split(",", -1)).toList
    val students = rows.map {
      case Array(_, _, _, id, name, program) => Student(id.trim.toInt, name.trim, program.trim)
      case other => throw IllegalArgumentException(s"expected 6 fields: ${other.mkString(",")}")
    }
    val first = rows.head
    Course(first(0).trim, first(1).trim, first(2).trim.toInt, students)

  def read(file: os.Path): Try[Course] = Try(parse(os.read.lines(file)))

// --- JSON: uPickle -----------------------------------------------------------

object Json:
  def write(course: Course, file: os.Path): Unit =
    os.write.over(file, upickle.default.write(course, indent = 2), createFolders = true)

  def read(file: os.Path): Try[Course] =
    Try(upickle.default.read[Course](os.read(file)))

// --- YAML: minimal document, parsed line by line -----------------------------

object Yaml:
  def render(c: Course): String =
    val head = s"title: ${c.title}\nprofessor: ${c.professor}\nects: ${c.ects}\nstudents:\n"
    val body = c.students.map { s =>
      s"  - studentId: ${s.studentId}\n    name: ${s.name}\n    program: ${s.program}\n"
    }.mkString
    head + body

  def write(course: Course, file: os.Path): Unit =
    os.write.over(file, render(course), createFolders = true)

  def field(lines: List[String], key: String): String =
    lines.find(l => l.startsWith(s"$key:") || l.startsWith(s"- $key:"))
      .map(l => l.substring(l.indexOf(':') + 1).trim)
      .getOrElse(throw IllegalArgumentException(s"missing $key"))

  def parse(text: String): Course =
    val lines = text.linesIterator.map(_.trim).filter(_.nonEmpty).toList
    val chunks = lines.dropWhile(_ != "students:").drop(1).foldLeft(List.empty[List[String]]) {
      (acc, line) =>
        if line.startsWith("- ") then List(line) :: acc
        else (acc.head :+ line) :: acc.tail
    }.reverse
    val students = chunks.map { chunk =>
      Student(field(chunk, "studentId").toInt, field(chunk, "name"), field(chunk, "program"))
    }
    Course(field(lines, "title"), field(lines, "professor"), field(lines, "ects").toInt, students)

  def read(file: os.Path): Try[Course] = Try(parse(os.read(file)))

// --- XML: minimal document, tags read with a regular expression --------------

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

@main def lecture19(): Unit =
  val data = os.pwd / "data"

  Csv.write(pt1, data / "students.csv")
  Json.write(pt1, data / "course.json")
  Yaml.write(pt1, data / "course.yaml")
  Xml.write(pt1, data / "course.xml")
  println(os.list(data).filter(os.isFile).map(_.last).sorted.mkString(", "))

  println(Csv.read(data / "students.csv"))
  println(Json.read(data / "course.json"))
  println(Yaml.read(data / "course.yaml"))
  println(Xml.read(data / "course.xml"))

  println(s"CSV round trip ok:  ${Csv.read(data / "students.csv").toOption.contains(pt1)}")
  println(s"JSON round trip ok: ${Json.read(data / "course.json").toOption.contains(pt1)}")
  println(s"YAML round trip ok: ${Yaml.read(data / "course.yaml").toOption.contains(pt1)}")
  println(s"XML round trip ok:  ${Xml.read(data / "course.xml").toOption.contains(pt1)}")

  val broken = data / "broken"
  os.write.over(broken / "course.json", """{"title": "Lightsaber 101", "ects": "six"}""",
                createFolders = true)
  println(Json.read(broken / "course.json"))

  for file <- os.list(data).filter(os.isFile).sortBy(_.last) do
    val result = file.ext match
      case "csv"  => Csv.read(file).map(course => s"course ${course.title}")
      case "json" => Json.read(file).map(course => s"course ${course.title}")
      case "yaml" => Yaml.read(file).map(course => s"course ${course.title}")
      case "xml"  => Xml.read(file).map(course => s"course ${course.title}")
      case other  => Failure(IllegalArgumentException(s"unknown format: $other"))
    result.fold(
      err => println(s"${file.last}: FAILED (${err.getMessage})"),
      ok  => println(s"${file.last}: $ok"))
