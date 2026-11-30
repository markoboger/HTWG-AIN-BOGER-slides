// Programming I — Lecture 17: Domain-Driven Design
// Scala concepts before the domain model: class, case class, trait, type class.

package pr1.ddd.basics

// --- Class
class Member(val id: Int, var name: String):
  def greet: String = s"Hello, $name"

// --- Trait
trait Describable:
  def title: String                      // abstract
  def describe: String = s"«$title»"     // concrete

// --- Case class (mixing in the trait)
case class Book(title: String, isbn: String)
    extends Describable

case class Dvd(title: String) extends Describable

// --- Type class
trait Show[A]:
  def show(a: A): String

given Show[Book] with
  def show(b: Book) = s"${b.title} (ISBN ${b.isbn})"

def printAll[A](xs: List[A])(using s: Show[A]): Unit =
  xs.foreach(x => println(s.show(x)))

extension [A](a: A)(using s: Show[A])
  def shown: String = s.show(a)

@main def basics(): Unit =
  val ada = Member(1, "Ada Lovelace")
  ada.name = "Ada King"
  println(ada.greet)
  println(Member(1, "Ada Lovelace") == Member(1, "Ada Lovelace"))
  val ddd = Book("Domain-Driven Design", "9780321125217")
  println(ddd == Book("Domain-Driven Design", "9780321125217"))
  println(ddd.copy(title = "DDD"))
  ddd match
    case Book(t, _) => println(t)
  println(List(ddd, Dvd("Metropolis")).map(_.describe))
  printAll(List(ddd))
  println(ddd.shown)
