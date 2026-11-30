// Programming I — Lecture 17: Domain-Driven Design
// A session with the library model: runs the examples from the slides.

package pr1.ddd

val ddd  = Book("Domain-Driven Design", Isbn("9780321125217"), "Eric Evans", Genre.Science)
val momo = Book("Momo", Isbn("9780000000002"), "Michael Ende", Genre.Children) // example ISBN
val film = Dvd("Metropolis", Isbn("9780000000019"), 120)                       // example ISBN, minutes
val mag  = Magazine("c't", Isbn("9771234567003"))
val ada  = Member(1, "Ada Lovelace")
val ada2 = Member(2, "Ada Lovelace")

@main def library(): Unit =
  println(Isbn("9780321125217") == Isbn("9780321125217"))
  println(Member(1, "Ada Byron") == Member(1, "Ada Lovelace"))
  val items: List[Item] = List(ddd, film)
  items.foreach(i => println(i.describe))
  println(label(OnLoan(ada, 28)))
  mag.reserve(ada)
  println(mag.nextInLine.map(_.name))
  println(mag.feeFor(14))
  printAll(List(ddd, momo))
  println(describe(ddd))
  val repo = InMemoryRepository[Isbn, Item]()
  repo.save(ddd.isbn, ddd)
  println(repo.find(ddd.isbn).map(_.title))
  println(longest(List(ddd, film)).map(_.title))
  val shelf: Shelf[Item] = Shelf[Book]("SE", List(ddd))
  println(shelf.titles)
  println(Loan(ddd, ada))
  println(Catalog("Main", ddd, film, mag).size)
  println(totalFee(List(Money(1), Money(2))*))
  val desk = LoanDesk()
  println(desk.lend(ddd, ada))
  println(desk.lend(ddd, ada2))
  println(desk.openLoans)
  // Success and Failure
  val desk2 = LoanDesk()
  println(describeLoan(desk2.lend(ddd, ada)))
  val again = desk2.lend(ddd, ada2)
  println(again)
  println(describeLoan(again))
  println(again.map(_.days).getOrElse(0))
  println(again.map(_.days).recover { case _: AlreadyOnLoan => 0 })
