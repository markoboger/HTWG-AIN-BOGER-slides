// Programming I — Lecture 19: Files and File Formats
// Running example: a Star Wars-themed Hochschule — only tiny data (students, one course), so the formats are the focus.
// The full domain model (Professor, Room, ...) comes in later lectures.
// Run with: ./mill pr1.filesAndFormats.run     (writes and reads the files in ./data)

package pr1.files

import org.virtuslab.yaml.*
import upickle.default.*

import scala.util.Try
import scala.xml.{Elem, Node as XmlNode, Text, XML, PrettyPrinter, Null, TopScope, UnprefixedAttribute}

case class Student(matrikel: Int, name: String, program: String)
    derives ReadWriter, YamlCodec

case class Course(title: String, professor: String, ects: Int, students: List[Student])
    derives ReadWriter, YamlCodec

val luke    = Student(12345, "Luke Skywalker", "AIN")
val mace    = Student(23456, "Mace Windu", "AIN")
val obiwan  = Student(34567, "Obi-Wan Kenobi", "KIB")
val quigon  = Student(45678, "Qui-Gon Jinn", "KIB")

val pt1 = Course("Programmiertechnik I", "Yoda", 6, List(luke, mace, obiwan, quigon))

// --- Writing: CSV by hand, JSON with uPickle, YAML with scala-yaml, XML with scala-xml

object Csv:
  def header: String = "matrikel,name,program"

  def line(s: Student): String = s"${s.matrikel},${s.name},${s.program}"

  def write(students: List[Student], file: os.Path): Unit =
    os.write.over(file, (header :: students.map(line)).mkString("\n") + "\n", createFolders = true)

  def parse(lines: Seq[String]): List[Student] =
    lines.drop(1).map(_.split(",")).collect {
      case Array(matrikel, name, program) => Student(matrikel.trim.toInt, name.trim, program.trim)
    }.toList

  def read(file: os.Path): Try[List[Student]] = Try(parse(os.read.lines(file)))

object Json:
  def write(course: Course, file: os.Path): Unit =
    os.write.over(file, upickle.default.write(course, indent = 2), createFolders = true)

  def read(file: os.Path): Try[Course] =
    Try(upickle.default.read[Course](os.read(file)))

object Yaml:
  def write(course: Course, file: os.Path): Unit =
    os.write.over(file, course.asYaml, createFolders = true)

  def read(file: os.Path): Either[YamlError, Course] =
    os.read(file).as[Course]

// Scala 3 has no XML literals, so a small element helper plus toXml builds the tree.
object Xml:
  def el(name: String, kids: XmlNode*): Elem =
    Elem(null, name, Null, TopScope, true, kids*)

  def el(name: String, attr: (String, String), kids: XmlNode*): Elem =
    Elem(null, name, UnprefixedAttribute(attr._1, attr._2, Null), TopScope, true, kids*)

  def toXml(s: Student): Elem =
    el("student", "matrikel" -> s.matrikel.toString,
      el("name", Text(s.name)),
      el("program", Text(s.program)))

  def toXml(c: Course): Elem =
    el("course",
      el("title", Text(c.title)),
      el("professor", Text(c.professor)),
      el("ects", Text(c.ects.toString)),
      el("students", c.students.map(toXml)*))

  def write(course: Course, file: os.Path): Unit =
    val body = PrettyPrinter(width = 80, step = 2).format(toXml(course))
    os.write.over(file, """<?xml version="1.0" encoding="UTF-8"?>""" + "\n" + body + "\n",
                  createFolders = true)

  def parse(xml: String): Course =
    val doc = XML.loadString(xml)
    val students = (doc \\ "student").map { s =>
      Student((s \@ "matrikel").toInt, (s \ "name").text, (s \ "program").text)
    }.toList
    Course((doc \ "title").text, (doc \ "professor").text, (doc \ "ects").text.toInt, students)

  def read(file: os.Path): Try[Course] = Try(parse(os.read(file)))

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

  println(s"CSV round trip ok:  ${Csv.read(data / "students.csv").toOption.contains(pt1.students)}")
  println(s"JSON round trip ok: ${Json.read(data / "course.json").toOption.contains(pt1)}")
  println(s"YAML round trip ok: ${Yaml.read(data / "course.yaml").toOption.contains(pt1)}")
  println(s"XML round trip ok:  ${Xml.read(data / "course.xml").toOption.contains(pt1)}")

  val broken = data / "broken"
  os.write.over(broken / "students.csv", "matrikel,name,program\n12a45,Bob,AIN\n", createFolders = true)
  os.write.over(broken / "course.json", """{"title": "Programmiertechnik I", "ects": "six"}""")
  os.write.over(broken / "course.yaml", "title: Programmiertechnik I\nects: [6\n")
  os.write.over(broken / "course.xml", "<course><title>Programmiertechnik I</title>")

  println(Csv.read(broken / "students.csv"))
  println(Json.read(broken / "course.json"))
  println(Yaml.read(broken / "course.yaml"))
  println(Xml.read(broken / "course.xml"))

  for file <- os.list(data).filter(os.isFile).sortBy(_.last) do
    val result = file.ext match
      case "csv"  => Csv.read(file).map(students => s"${students.size} students")
      case "json" => Json.read(file).map(course => s"course ${course.title}")
      case "yaml" => Yaml.read(file).toTry.map(course => s"course ${course.title}")
      case "xml"  => Xml.read(file).map(course => s"course ${course.title}")
      case other  => scala.util.Failure(IllegalArgumentException(s"unknown format: $other"))
    result.fold(
      err => println(s"${file.last}: FAILED (${err.getMessage})"),
      ok  => println(s"${file.last}: $ok"))
