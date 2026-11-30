// Programming I — Lecture 17: Domain-Driven Design
// Loan with default parameters, Catalog with varargs, and the LoanDesk aggregate (Try-based).

package pr1.ddd

import scala.util.{Try, Success, Failure}

case class Loan(item: Item, member: Member,
                days: Int = 28, renewals: Int = 0, express: Boolean = false)

class Catalog(name: String, items: Item*):
  def size: Int           = items.length
  def titles: Seq[String] = items.map(_.title)

def totalFee(fees: Money*): Money =
  fees.foldLeft(Money(0))(_ + _)

class AlreadyOnLoan(title: String)
    extends IllegalStateException(s"$title is already on loan")

class LoanDesk:
  private var loans = Map.empty[Isbn, Loan]

  def lend(item: Item, m: Member): Try[Loan] = Try {
    if loans.contains(item.isbn) then throw AlreadyOnLoan(item.title)
    val l = Loan(item, m, days = item.loanDays)
    loans = loans + (item.isbn -> l)
    l
  }

  def openLoans: Int = loans.size

def describeLoan(t: Try[Loan]): String = t match
  case Success(loan) => s"lent to ${loan.member.name}"
  case Failure(e)    => s"refused: ${e.getMessage}"
