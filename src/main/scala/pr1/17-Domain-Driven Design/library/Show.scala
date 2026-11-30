// Programming I — Lecture 17: Domain-Driven Design
// given / using from the slides: the type class Show with instances for Book and Genre.

package pr1.ddd

trait Show[A]:                     // a type class: "values of A can be shown"
  def show(a: A): String

given Show[Book] with              // the instance for Book
  def show(b: Book) = s"${b.title} (${b.genre})"

given Show[Genre] with             // the instance for Genre
  def show(g: Genre) = g.toString.toLowerCase

def printAll[A](xs: List[A])(using s: Show[A]): Unit =
  xs.foreach(x => println(s.show(x)))

def describe[A: Show](a: A): String = summon[Show[A]].show(a)
