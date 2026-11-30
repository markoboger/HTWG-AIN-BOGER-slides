// Reference solution for the Lecture 17 task: the university library (Hochschulbibliothek).
// Not shown on the slides. Run with: ./mill pr1.domainDrivenDesign.runMain pr1.ddd.exercise.universityLibrary

package pr1.ddd.exercise

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import scala.util.{Try, Success, Failure}

// --- Value objects: immutable, equal by value ---------------------------------

case class Isbn(value: String):                       // value object
  require(value.filter(_.isDigit).length == 13, s"not an ISBN-13: $value")

case class MatriculationNumber(value: Int):           // value object
  require(value > 0, "matriculation number must be positive")

case class Money(cents: Long):                        // value object
  def +(o: Money): Money = Money(cents + o.cents)
  def *(n: Long): Money = Money(cents * n)
  override def toString = "%d.%02d EUR".format(cents / 100, cents % 100)

case class CardId(value: String)                      // value object (library card)

enum Shelving:                                        // value object (closed set)
  case Lending, CourseReserve, ReadingRoom

case class Book(isbn: Isbn, title: String,            // value object (the title,
                shelving: Shelving)                   //  not a physical copy)

// --- Entities: equal by identity, not by attributes ---------------------------

class Copy(val barcode: String, val book: Book):      // entity
  override def equals(that: Any): Boolean = that match
    case c: Copy => c.barcode == barcode
    case _       => false
  override def hashCode: Int = barcode.hashCode
  override def toString = s"${book.title} [$barcode]"

trait Member:                                         // entity (common abstraction)
  def id: CardId
  def name: String
  def loanDays: Int
  override def equals(that: Any): Boolean = that match
    case m: Member => m.id == id
    case _         => false
  override def hashCode: Int = id.hashCode

class Student(val id: CardId, val name: String,
    val matNo: MatriculationNumber) extends Member:   // entity
  val loanDays = 28

class Staff(val id: CardId, val name: String) extends Member: // entity
  val loanDays = 90

class Librarian(val staffId: String, val name: String) // entity (library staff role)

case class Loan(copy: Copy, member: Member, loanDate: LocalDate,   // value object
    dueDate: LocalDate, processedBy: Librarian)
case class Reservation(isbn: Isbn, member: Member, date: LocalDate) // value object

// --- Rule violations as custom exceptions --------------------------------------

class AlreadyOnLoan(copy: Copy)
    extends IllegalStateException(s"$copy is already on loan")
class NotLendable(copy: Copy, reason: String)
    extends IllegalStateException(s"$copy cannot be lent: $reason")

// --- Aggregate root: the only way to change loans, reservations and holds ----

class Circulation(feePerDay: Money = Money(50)):      // aggregate root
  private var members      = Map.empty[CardId, Member]
  private var loans        = Map.empty[Copy, Loan]
  private var reservations = Vector.empty[Reservation]  // queue, oldest first
  private var holds        = Map.empty[Copy, Member]

  def register(m: Member): Unit = members = members + (m.id -> m)
  def findMember(id: CardId): Option[Member] = members.get(id)
  def loanOf(c: Copy): Option[Loan] = loans.get(c)
  def heldFor(c: Copy): Option[Member] = holds.get(c)
  def queue(isbn: Isbn): Vector[Member] =
    reservations.filter(_.isbn == isbn).map(_.member)

  def lend(c: Copy, m: Member, today: LocalDate, by: Librarian): Try[Loan] = Try {
    c.book.shelving match
      case Shelving.CourseReserve => throw NotLendable(c, "course reserve")
      case Shelving.ReadingRoom   => throw NotLendable(c, "reading room only")
      case Shelving.Lending       =>
    if loans.contains(c) then throw AlreadyOnLoan(c)
    heldFor(c).filter(_ != m).foreach { other =>
      throw NotLendable(c, s"held for ${other.name}")
    }
    val loan = Loan(c, m, today, today.plusDays(m.loanDays), by)
    loans = loans + (c -> loan)
    holds = holds - c
    loan
  }

  def reserve(isbn: Isbn, m: Member, today: LocalDate): Reservation =
    val r = Reservation(isbn, m, today)
    reservations = reservations :+ r
    r

  def giveBack(c: Copy, returned: LocalDate, by: Librarian): Option[Money] =
    loanOf(c).map { loan =>
      loans = loans - c
      reservations.find(_.isbn == c.book.isbn).foreach { first =>
        holds = holds + (c -> first.member)        // held for the first reservation
        reservations = reservations.filterNot(_ == first)
      }
      val late = ChronoUnit.DAYS.between(loan.dueDate, returned).max(0)
      feePerDay * late
    }

// --- Type class with given instances --------------------------------------------

trait Show[A]:                                        // type class
  def show(a: A): String

given Show[Member] with
  def show(m: Member) = s"${m.name} (${m.loanDays} days)"

given Show[Loan] with
  def show(l: Loan) =
    s"${l.copy} -> ${l.member.name}, due ${l.dueDate} (by ${l.processedBy.name})"

extension [A](a: A)(using s: Show[A]) def shown: String = s.show(a)

def describe(t: Try[Loan]): String = t match
  case Success(loan) => s"lent: ${loan.shown}"
  case Failure(e)    => s"refused: ${e.getMessage}"

@main def universityLibrary(): Unit =
  val ada: Member = Student(CardId("S-1815"), "Ada Lovelace", MatriculationNumber(1815))
  val babbage: Member = Staff(CardId("M-1791"), "Charles Babbage")
  val desk = Librarian("L-01", "Mary Somerville")
  val circulation = Circulation()
  circulation.register(ada); circulation.register(babbage)

  val ddd   = Book(Isbn("978-0321125217"), "Domain-Driven Design", Shelving.Lending)
  val scala = Book(Isbn("978-0-00-000001-0"), "Programming in Scala", Shelving.CourseReserve)
  val duden = Book(Isbn("978-0-00-000002-0"), "Duden", Shelving.ReadingRoom)
  // (the last two ISBNs are made-up examples)
  val ddd1 = Copy("B-0001", ddd); val ddd2 = Copy("B-0002", ddd)
  val today = LocalDate.of(2026, 11, 30)

  println(circulation.findMember(CardId("S-1815")).map(_.shown)) // Some(Ada Lovelace (28 days))
  println(circulation.findMember(CardId("X-0000")))              // None
  println(babbage.shown)                                         // Charles Babbage (90 days)

  println(describe(circulation.lend(ddd1, ada, today, desk)))     // Success
  println(describe(circulation.lend(ddd1, babbage, today, desk))) // Failure: AlreadyOnLoan
  println(circulation.reserve(ddd.isbn, babbage, today).member.name) // Charles Babbage
  println(circulation.giveBack(ddd1, today.plusDays(31), desk))   // Some(1.50 EUR)
  println(circulation.heldFor(ddd1).map(_.name))                  // Some(Charles Babbage)
  println(describe(circulation.lend(ddd1, ada, today.plusDays(31), desk)))     // held
  println(describe(circulation.lend(ddd1, babbage, today.plusDays(31), desk))) // Success
  println(describe(circulation.lend(ddd2, ada, today.plusDays(31), desk)))     // 2nd copy
  println(describe(circulation.lend(Copy("B-0100", scala), ada, today, desk))) // reserve
  println(describe(circulation.lend(Copy("B-0200", duden), ada, today, desk))) // reading room

  println(ada == Student(CardId("S-1815"), "Ada King", MatriculationNumber(1815))) // true
  println(ddd1 == ddd2)   // false: same book, different copies
