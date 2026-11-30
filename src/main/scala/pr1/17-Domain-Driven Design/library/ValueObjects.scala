// Programming I — Lecture 17: Domain-Driven Design
// Value objects from the slides: Isbn, Money, Genre, Format.

package pr1.ddd

case class Isbn(value: String) derives CanEqual:
  require(value.length == 13, "ISBN must have 13 digits")

case class Money(cents: Long):
  def +(o: Money) = Money(cents + o.cents)
  def *(n: Int)   = Money(cents * n)

enum Genre derives CanEqual:
  case Novel, Science, Children

enum Format derives CanEqual:
  case Paper, Ebook
