// Programming I — Lecture 17: Domain-Driven Design
// Inheritance and traits from the slides: Item, Book, Dvd, Magazine, LoanState, Reservable, Priced.

package pr1.ddd

abstract class Item(val title: String,
                    val isbn: Isbn):
  def loanDays: Int                // abstract
  def describe: String =           // concrete
    s"$title ($loanDays days)"
  override def toString = getClass.getSimpleName

// The slides show Book once with an author (inheritance) and once with a genre (derives); here it has both.
class Book(title: String, isbn: Isbn,
           val author: String, val genre: Genre = Genre.Novel)
    extends Item(title, isbn):
  def loanDays = 28

class Dvd(title: String, isbn: Isbn, val minutes: Int)
    extends Item(title, isbn):
  def loanDays = 7
  override def describe = s"DVD: ${super.describe}"

sealed trait LoanState
case object Available                    extends LoanState
case class  OnLoan(to: Member, days: Int) extends LoanState
case object Lost                         extends LoanState

def label(s: LoanState): String = s match
  case Available    => "available"
  case OnLoan(m, d) => s"on loan to ${m.name} for $d days"
  case Lost         => "lost"

trait Reservable:
  private var queue = List.empty[Member]
  def reserve(m: Member): Unit = queue = queue :+ m
  def nextInLine: Option[Member] = queue.headOption

trait Priced:
  def fee: Money                                   // abstract
  def feeFor(days: Int): Money = fee * days        // concrete

class Magazine(title: String, isbn: Isbn)
    extends Item(title, isbn) with Reservable with Priced:
  def loanDays = 14
  def fee      = Money(20)

def reserveAll(things: List[Reservable], m: Member): Unit =
  things.foreach(_.reserve(m))

def totalCost(things: List[Priced], days: Int): Money =
  things.map(_.feeFor(days)).foldLeft(Money(0))(_ + _)
