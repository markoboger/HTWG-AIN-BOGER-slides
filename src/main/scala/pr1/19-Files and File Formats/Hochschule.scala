// Programming I — Lecture 19: Files and File Formats
// Running example: a Star Wars-themed Hochschule — only tiny data (students, one course), so the formats are the focus.
// The full domain model (Professor, Room, ...) comes in later lectures.
// JSON is real (uPickle). CSV, YAML and XML are stubs: same write/read shape, no real conversion.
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

// --- Stubs: write a placeholder with os-lib, read returns Failure (program keeps running) ---

object Csv:
  def write(students: List[Student], file: os.Path): Unit =
    os.write.over(file, "CSV stub – writing not implemented yet\n", createFolders = true)

  def read(file: os.Path): Try[List[Student]] =
    Failure(UnsupportedOperationException("CSV stub: not implemented yet"))

object Yaml:
  def write(course: Course, file: os.Path): Unit =
    os.write.over(file, "YAML stub – writing not implemented yet\n", createFolders = true)

  def read(file: os.Path): Try[Course] =
    Failure(UnsupportedOperationException("YAML stub: not implemented yet"))

object Xml:
  def write(course: Course, file: os.Path): Unit =
    os.write.over(file, "XML stub – writing not implemented yet\n", createFolders = true)

  def read(file: os.Path): Try[Course] =
    Failure(UnsupportedOperationException("XML stub: not implemented yet"))

// --- JSON: real, with uPickle ------------------------------------------------

object Json:
  def write(course: Course, file: os.Path): Unit =
    os.write.over(file, upickle.default.write(course, indent = 2), createFolders = true)

  def read(file: os.Path): Try[Course] =
    Try(upickle.default.read[Course](os.read(file)))

@main def lecture19(): Unit =
  val data = os.pwd / "data"

  Csv.write(pt1.students, data / "students.csv")
  Json.write(pt1, data / "course.json")
  Yaml.write(pt1, data / "course.yaml")
  Xml.write(pt1, data / "course.xml")
  println(os.list(data).filter(os.isFile).map(_.last).sorted.mkString(", "))

  println(Csv.read(data / "students.csv"))
  println(Json.read(data / "course.json"))
  println(Yaml.read(data / "course.yaml"))
  println(Xml.read(data / "course.xml"))

  println(s"JSON round trip ok: ${Json.read(data / "course.json").toOption.contains(pt1)}")
  println("CSV, YAML, XML: stubs – no round trip")

  val broken = data / "broken"
  os.write.over(broken / "course.json", """{"title": "Lightsaber 101", "ects": "six"}""",
                createFolders = true)
  println(Json.read(broken / "course.json"))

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
