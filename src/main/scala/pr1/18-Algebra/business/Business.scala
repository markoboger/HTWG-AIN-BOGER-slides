// Programming I — Lecture 18: Algebra
// Business domain from the slides: Customer, Order, OrderLine, Invoice, Ledger.

package pr1.algebra.business

case class Money(cents: Long,
    currency: String = "EUR"):
  def +(o: Money) = copy(cents = cents + o.cents)
  def *(n: Int)   = copy(cents = cents * n)
case class Customer(id: String, name: String)
case class OrderLine(sku: String, qty: Int,
    unitPrice: Money):
  def total: Money = unitPrice * qty
enum OrderStatus:
  case Draft, Submitted, Cancelled
enum PaymentMethod:
  case SepaTransfer(iban: String)
  case CreditCard(lastFour: String)
  case Cash

class Order(val id: String,
    val customerId: String,
    val payment: PaymentMethod):
  import OrderStatus.*
  private var lines  = Vector.empty[OrderLine]
  private var status = Draft
  def add(l: OrderLine): Either[String, Order] =
    if status != Draft then
      Left(s"$id is $status")
    else { lines = lines :+ l; Right(this) }
  def submit: Either[String, Order] =
    if lines.isEmpty then Left(s"$id is empty")
    else { status = Submitted; Right(this) }
  def total: Money =
    lines.map(_.total).reduce(_ + _)

class Invoice(val id: String, val order: Order):
  def amount: Money = order.total   // refers to

case class JournalEntry(debit: Money,
    credit: Money):
  def isBalanced: Boolean = debit == credit
class Ledger:
  private var entries = Vector.empty[JournalEntry]
  def book(e: JournalEntry)
      : Either[String, Unit] =
    if !e.isBalanced then Left("debit != credit")
    else { entries = entries :+ e; Right(()) }

@main def business(): Unit =
  val ada   = Customer("C-1", "Ada Lovelace")
  val order = Order("O-1", ada.id, PaymentMethod.Cash)
  val result = for
    o <- order.add(OrderLine("pen", 3, Money(150)))
    o <- o.submit
  yield o
  println(result.map(_.total))
  println(order.add(OrderLine("ink", 1, Money(500))))
  val inv    = Invoice("I-1", order)
  val ledger = Ledger()
  println(ledger.book(JournalEntry(inv.amount, inv.amount)))
  println(ledger.book(JournalEntry(inv.amount, Money(0))))
