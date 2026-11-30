// Programming I — Lecture 17: Domain-Driven Design
// Generic types from the slides: Repository, InMemoryRepository, upper bounds, Shelf.

package pr1.ddd

trait Repository[K, T]:
  def save(key: K, t: T): Unit
  def find(key: K): Option[T]
  def all: List[T]

class InMemoryRepository[K, T] extends Repository[K, T]:
  private var store = Map.empty[K, T]
  def save(key: K, t: T): Unit = store = store + (key -> t)
  def find(key: K): Option[T]  = store.get(key)
  def all: List[T]             = store.values.toList

def longest[T <: Item](items: List[T]): Option[T] =
  items.maxByOption(_.loanDays)

case class Shelf[+T <: Item](label: String, items: List[T]):
  def titles: List[String] = items.map(_.title)
