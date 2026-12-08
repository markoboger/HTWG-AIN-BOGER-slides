// Programming I — Lecture 20: Databases
// Running example: the Hochschule (Star Wars) — programs, courses with students, stored behind one repository trait.
// Two storages: a JSON file (document store, real) and SQLite (stub in this example).
// Run with: ./mill pr1.databases.run     (writes hochschule.json in the repository root)

package pr1.databases

import upickle.default.*

// --- Domain model (Lecture 19 data, extended with ids, semester and rooms as on the slides)

case class Program(id: Int, name: String, title: String) derives ReadWriter

case class Student(studentId: Int, name: String, program: String) derives ReadWriter

case class Room(name: String, seats: Int) derives ReadWriter

case class Course(id: Int, programId: Int, semester: String, title: String,
                  professor: String, ects: Int,
                  students: List[Student], rooms: List[Room]) derives ReadWriter

// --- The repository trait (slide "The Trait")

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

// --- Document store: one JSON file (slide "JsonFileRepository")

case class Hochschule(programs: List[Program], courses: List[Course]) derives ReadWriter

class JsonFileRepository(file: os.Path) extends HochschuleRepository:
  private def load: Hochschule =
    if os.exists(file) then read[Hochschule](os.read(file)) else Hochschule(Nil, Nil)
  private def save(hs: Hochschule): Unit = os.write.over(file, write(hs, indent = 2))

  def programs: List[Program] = load.programs
  def courses: List[Course] = load.courses
  def addProgram(p: Program): Unit = save(load.copy(programs = load.programs :+ p))
  def addCourse(c: Course): Unit = save(load.copy(courses = load.courses :+ c))

// --- Relational store: SQLite with ScalaSql — stub in this example.
// Same constructor as on the slides; the data is kept in memory so the report runs for both storages.

class SqlRepository(url: String) extends HochschuleRepository:
  private var programStore: List[Program] = Nil
  private var courseStore: List[Course] = Nil

  def programs: List[Program] = programStore
  def courses: List[Course] = courseStore
  def addProgram(p: Program): Unit = programStore = programStore :+ p
  def addCourse(c: Course): Unit = courseStore = courseStore :+ c

// --- Sample data: Lightsaber 101 (AIN) and Mathematik I (KIB), Yoda as professor

object SampleData:
  val ain = Program(1, "AIN", "Applied Computer Science")
  val kib = Program(2, "KIB", "Applied Artificial Intelligence")

  val luke   = Student(12345, "Luke Skywalker", "AIN")
  val mace   = Student(23456, "Mace Windu", "AIN")
  val obiwan = Student(34567, "Obi-Wan Kenobi", "KIB")
  val quigon = Student(45678, "Qui-Gon Jinn", "KIB")

  val lightsaber101 = Course(1, ain.id, "2026-WS", "Lightsaber 101", "Yoda", 6,
                             List(luke, mace), Nil)
  val mathematik1   = Course(2, kib.id, "2026-WS", "Mathematik I", "Yoda", 6,
                             List(obiwan, quigon), Nil)

  def fill(repo: HochschuleRepository, data: os.Path): Unit =
    if repo.programs.isEmpty then
      repo.addProgram(ain)
      repo.addProgram(kib)
    if repo.courses.isEmpty then
      repo.addCourse(lightsaber101)
      repo.addCourse(mathematik1)

// --- One report for every storage (slide "Using the Trait")

def report(repo: HochschuleRepository): Unit =
  println(s"  programs: ${repo.programs.map(_.name)}")
  println(s"  courses: ${repo.courses.map(c => s"${c.id} ${c.title} (${c.students.size} students)")}")
  println(s"  ects per program: ${repo.ectsPerProgram}")
  println(s"  course 2 students: ${repo.course(2).map(_.students.map(_.name))}")

@main def lecture20(): Unit =
  val data = os.pwd / "data"
  val jsonFile = os.pwd / "hochschule.json"
  os.remove(jsonFile) // start with an empty Hochschule on every run
  val repos = List(
    "JSON file" -> JsonFileRepository(jsonFile),
    "SQLite"    -> SqlRepository("jdbc:sqlite:hochschule.db"))
  for (name, repo) <- repos do
    SampleData.fill(repo, data)
    println(name)
    report(repo)
  println(s"same courses in both: ${repos(0)._2.courses == repos(1)._2.courses}")
  println(s"course 99: ${repos(0)._2.course(99)}")
  println(s"next course id: ${repos(0)._2.nextCourseId}")
