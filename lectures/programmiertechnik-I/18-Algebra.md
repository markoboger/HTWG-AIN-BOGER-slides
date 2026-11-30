---
marp: true
theme: htwg-pt1
paginate: true
footer: "![](../../themes/htwgin40.png)&nbsp;&nbsp;Prof. Dr. Marko Boger, Prof. Dr. Pascal Laube"
_footer: ""
---

![bg](../../themes/htwgin-titel.png)

### Prof. Dr. Marko Boger, Prof. Dr. Pascal Laube
## Programmiertechnik I
# Lecture 18: Algebra

Mathematics as a domain: algebraic structures from semigroup to field, expressed as type classes with laws in Scala and Spire.

---

<!-- _class: inhalt -->

<style scoped>
section { font-size: 19px; }
</style>

# Goals

In this lecture you will learn

- three further **domains** after the library of Lecture 17: biology, chemistry and business
- how **mathematics** itself can be the domain of a program, expressed with a **Scala** library (Spire)
- the family tree of **algebraic structures**: semigroup, monoid, group, ring, field
- how to add a **library** to a Scala project: Mill, `mvnDeps`, Maven Central
- how Scala expresses algebra: **type classes**, `given` instances, syntax, **laws**
- how to write **generic code** that works for every monoid, ring or field
- three examples: **RGB colors**, **complex numbers**, **matrices**

Supporting literature:

- Spire documentation and source: github.com/typelevel/spire
- Typelevel algebra: github.com/typelevel/algebra
- Learn Scala 3 the Fast Way, chapters 69–75

---

<style scoped>
section { font-size: 19px; padding-top: 32px; }
.columns img { max-height: 360px; }
</style>

# Further Domain Examples

Lecture 17 modelled a **library**. Before we take mathematics as a domain and add the Scala library Spire, here are three further domains: biology, chemistry and business. For each domain, a prose slide first introduces the terms; the slide after it shows a short description, a class diagram and a Scala sketch.

The libraries that fit these domains (BioJava, CDK, JavaMoney) are **Java** libraries; in Mill you add them with a single `:`. Spire, later in this lecture, is a **Scala** library — that is why it uses `::`.

![h:340](assets/pt18-uml-legend.png)

---

<style scoped>
section { font-size: 20px; padding-top: 30px; }
p { margin: 0 0 14px 0; line-height: 1.4; }
</style>

# Biology: The Domain (1/2)

Biology studies living things, called organisms. Every organism carries genes: stretches of DNA that encode its traits, such as the ability to photosynthesize or to swim. Parents pass their genes on to their offspring, so traits are inherited along a lineage, and organisms that share an ancestor share many traits.

Over millions of years lineages split again and again, so all life forms one tree of life with a common ancestry. At its root lie three domains of life. **Bacteria** are single cells without a nucleus (prokaryotes). **Archaea** are prokaryotes too, but a separate lineage with their own cell chemistry; many are known from extreme places such as hot springs. **Eukarya** have cells with a nucleus; they include plants, animals, fungi and algae. In our model the three are subclasses of the abstract class **LifeDomain**.

To name organisms, biologists use a taxonomy: a hierarchy of ranks from domain, kingdom, phylum, class, order and family down to genus and species. A species gets a two-part scientific name, the genus followed by the epithet, for example *Chlamydomonas reinhardtii*.

---

<style scoped>
section { font-size: 20px; padding-top: 30px; }
p { margin: 0 0 14px 0; line-height: 1.4; }
</style>

# Biology: The Domain (2/2)

A research collection stores samples of organisms. Each sample is a **Specimen** with its own id and label; two specimens stay different even if they carry the same label. Every specimen is associated with exactly one **LifeDomain**, and many specimens share the same domain.

A specimen is composed of exactly one **Taxonomy**, which in turn is composed of a **ScientificName** (genus and epithet) and is associated with one **Rank**. A species is not modelled as a subclass of a genus: ranks are data, not a class hierarchy, so the specimen simply has a taxonomy.

**Chlamydomonas** is a single-celled green alga and a well-known model organism in research; in our model it is a special kind of specimen (inheritance). It photosynthesizes, and it is motile: able to move on its own, by swimming with two flagella. So it realizes the traits **Photosynthetic** and **Motile**. Such abilities cut across the tree of life (photosynthesis occurs in bacteria as well as in plants), so they are traits, not branches of the class hierarchy. Note that genes passed from parents to offspring are not the same as inheritance between classes.

---


<style scoped>
section { font-size: 16px; padding-top: 26px; padding-bottom: 36px; }
pre { font-size: 11px; }
.columns {
  gap: 10px;
  grid-template-columns: 1.45fr 0.55fr;
  align-items: start;
}
.columns img { max-height: 500px; }
</style>

# Biology

A research collection records specimens, their scientific name and domain of life. Abilities such as photosynthesis cut across the tree of life.

<div class="columns">
<div>

![h:455](assets/pt18-uml-biology.png)

</div>
<div>

```scala
sealed abstract class LifeDomain
case object Bacteria extends LifeDomain
case object Archaea  extends LifeDomain
case object Eukarya  extends LifeDomain

enum Rank:
  case Domain, Kingdom, Family, Genus, Species

case class ScientificName(genus: String,
    epithet: String):
  override def toString = s"$genus $epithet"

case class Taxonomy(rank: Rank,
    name: ScientificName)

trait Photosynthetic:
  def pigments: List[String]
  def photosynthesize(light: Double): Double =
    light * pigments.size * 0.1

trait Motile:
  def locomotion: String
  def move(): String = s"swims with $locomotion"

class Specimen(val id: String, var label: String,
    val lifeDomain: LifeDomain,
    val taxonomy: Taxonomy)           // has-a

class Chlamydomonas(id: String, label: String)
    extends Specimen(id, label, Eukarya,
      Taxonomy(Rank.Species, ScientificName(
        "Chlamydomonas", "reinhardtii")))
    with Photosynthetic with Motile:
  def pigments   = List("chlorophyll a", "b")
  def locomotion = "two flagella"

val c = Chlamydomonas("S-17", "pond sample")
c.move()               // swims with two flagella
c.photosynthesize(10)  // 2.0
```

</div>
</div>

---

<style scoped>
section { font-size: 20px; padding-top: 30px; }
p { margin: 0 0 14px 0; line-height: 1.4; }
</style>

# Chemistry: The Domain (1/2)

Chemistry studies substances and how they change. All matter is made of atoms. Each atom belongs to an element, such as hydrogen (H), carbon (C) or oxygen (O), identified by its atomic number: the number of protons in its nucleus. The valence of an element tells how many bonds one of its atoms usually forms: hydrogen forms one, oxygen two, carbon four.

Atoms join into a molecule through bonds, in which neighbouring atoms share electrons. A single bond shares one pair of electrons, a double bond two pairs and a triple bond three pairs. In aromatic rings such as benzene, the electrons are spread evenly around the ring, so each bond lies between single and double.

A water molecule, H₂O, has one oxygen atom joined to two hydrogen atoms by single bonds; the valence of oxygen, two, is satisfied.

---

<style scoped>
section { font-size: 20px; padding-top: 30px; }
p { margin: 0 0 14px 0; line-height: 1.4; }
</style>

# Chemistry: The Domain (2/2)

A compound such as water consists of molecules with atoms of different elements; its atoms are firmly bound and can only be separated by a reaction. A mixture such as air, mostly nitrogen and oxygen molecules, simply puts substances together in some proportion; its parts keep their identity and can be separated physically, for example by distillation.

In a reaction, substances transform: bonds of the reactants break and new bonds form the products, as in 2 H₂ + O₂ → 2 H₂O. Atoms are neither created nor destroyed, so every element appears equally often on both sides: the equation is balanced.

In our model a **Molecule** is composed of one or more **Atom** objects and zero or more **Bond** objects and is valid only if all valences hold. Each atom is associated with one **Element**; each bond connects two atoms and has one **BondOrder**. A **Reaction** is associated with its reactant and product molecules. A **Mixture** aggregates molecules with their proportions: the molecules exist without it, and a mixture is not a molecule, so there is no inheritance.

---


<style scoped>
section { font-size: 16px; padding-top: 26px; padding-bottom: 36px; }
pre { font-size: 11px; }
.columns {
  gap: 10px;
  grid-template-columns: 1.45fr 0.55fr;
  align-items: start;
}
.columns img { max-height: 500px; }
</style>

# Chemistry

A laboratory describes molecules (atoms and bonds) and reactions (reactants and products). A molecule is valid only if valences hold; a mixture has molecules, it is not a molecule.

<div class="columns">
<div>

![h:455](assets/pt18-uml-chemistry.png)

</div>
<div>

```scala
case class Element(symbol: String,
    atomicNumber: Int, valence: Int)
case class AtomId(n: Int)
case class Atom(id: AtomId, element: Element)

enum BondOrder(val pairs: Int):
  case Single   extends BondOrder(1)
  case Double   extends BondOrder(2)
  case Triple   extends BondOrder(3)
  case Aromatic extends BondOrder(1) // simplified
case class Bond(left: AtomId, right: AtomId,
    order: BondOrder)

class Molecule(val id: String,
    val atoms: List[Atom], val bonds: List[Bond]):
  require(valencesHold, s"$id: valences violated")
  private def bondsAt(a: Atom) = bonds.filter(b =>
    b.left == a.id || b.right == a.id)
  private def valencesHold = atoms.forall(a =>
    bondsAt(a).map(_.order.pairs).sum
      <= a.element.valence)
  def formula: String = atoms
    .groupBy(_.element.symbol).toList.sortBy(_._1)
    .map((s, as) =>
      if as.size == 1 then s else s"$s${as.size}")
    .mkString
class Reaction(val id: String,
    val reactants: List[Molecule],
    val products: List[Molecule]):
  private def count(ms: List[Molecule]) =
    ms.flatMap(_.atoms).groupBy(_.element)
      .map((e, as) => e -> as.size)
  def isBalanced =
    count(reactants) == count(products)
class Mixture(
    val parts: List[(Molecule, Double)]):
  def molecules = parts.map(_._1)     // has-a

Reaction("r1", List(h2, h2, o2),
  List(water, water)).isBalanced   // true
```

</div>
</div>

---

<style scoped>
section { font-size: 20px; padding-top: 30px; }
p { margin: 0 0 14px 0; line-height: 1.4; }
</style>

# Business: The Domain

A trading company sells goods. A **Customer** places zero or more orders; each **Order** belongs to exactly one customer. An order is composed of one or more **OrderLine** objects (article, quantity, unit price). Its **OrderStatus** moves from Draft to Submitted or Cancelled; once submitted, the order must not change. Each order has one **PaymentMethod**: SEPA transfer, credit card or cash. Prices and totals are **Money**, an amount in cents together with a currency.

An **Invoice** refers to exactly one order through an association: an invoice is not a special kind of order, so it does not extend it. Invoices are posted to the **Ledger**, which is composed of **JournalEntry** objects; every entry must balance debit and credit.

---


<style scoped>
section { font-size: 16px; padding-top: 26px; padding-bottom: 36px; }
pre { font-size: 11px; }
.columns {
  gap: 10px;
  grid-template-columns: 1.45fr 0.55fr;
  align-items: start;
}
.columns img { max-height: 500px; }
</style>

# Business

A trading company takes customer orders, issues invoices and posts payments to the ledger. After submit, an order must not change. An invoice refers to an order; it does not extend it.

<div class="columns">
<div>

![h:455](assets/pt18-uml-business.png)

</div>
<div>

```scala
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
```

</div>
</div>

---

<!-- _class: kapitel -->

## 1
# Mathematics as a Domain

Structures, operations and laws

---

# Mathematics Is a Domain Too

- Lecture 17: we modelled a **library** with traits, inheritance and generics
- The domain slides above used the same building blocks in **biology**, **chemistry** and **business**
- Those domains have mature **Java** libraries; now the domain is **mathematics**, and we add a **Scala** library
- The "domain experts" are mathematicians
- Their **ubiquitous language**: semigroup, monoid, group, ring, field
- The model already exists – mathematicians have refined it for 200 years
- An algebraic structure = a **set** + **operations** + **laws**
- We do not invent the model, we **express** it in Scala

---

<style scoped>
table { font-size: 17px; }
th, td { padding: 3px 10px; }
</style>

# Same Pattern Everywhere

| Values | Operation | Neutral element | Examples |
|---|---|---|---|
| `Int` | `+` | `0` | `2 + 3 = 5`, `0 + 7 = 7` |
| `Int` | `*` | `1` | `2 * 3 = 6`, `1 * 7 = 7` |
| `String` | `+` | `""` | `"ab" + "c" = "abc"`, `"" + "x" = "x"` |
| `List[A]` | `++` | `Nil` | `List(1) ++ List(2, 3) = List(1, 2, 3)`, `Nil ++ List(4) = List(4)` |
| `Boolean` | `&&` | `true` | `true && false = false`, `true && b = b` |
| colors | mix | black | red mix blue = `RGB(255,0,255)`; `RGB(200,0,0)` mix `RGB(100,0,0)` = `RGB(255,0,0)` (clamped); black mix c = c |

- Different types, **same shape**: combine two values, there is a neutral one
- Mathematics gives this shape a name: **monoid**
- Name the shape once → write code once for all of them

---

# Semigroup and Monoid

- **Semigroup**: a set with a binary operation `combine` that is **associative**

  `(a |+| b) |+| c  ==  a |+| (b |+| c)`

- **Monoid**: a semigroup with a **neutral element** `empty`

  `empty |+| a  ==  a  ==  a |+| empty`

- **Commutative** (`CMonoid`): additionally `a |+| b == b |+| a`
  - examples: $\{\mathbb{N}, +\}$, $\{\mathbb{Z}, +\}$, $\{\mathbb{Q}, +\}$, $\{\mathbb{R}, +\}$
  - $\{\mathbb{Z}, +\}$, $\{\mathbb{Q}, +\}$, $\{\mathbb{R}, +\}$ are even abelian groups; $\{\mathbb{N}, +\}$ is **not** a group: $-n \notin \mathbb{N}$
- Associativity is what allows us to **split** work: sum the halves in parallel, then combine

---

# Group and Abelian Group

- **Group**: a monoid where every element has an **inverse**

  `a |+| a.inverse  ==  empty`

- `Int` with `+` is a group: inverse of `a` is `-a`
- `String` with `+` is **not** a group: there is no "anti-string"
- **Abelian group** (`AbGroup`): a commutative group
  - named after Niels Henrik Abel
  - examples: $\{\mathbb{Z}, +\}$, $\{\mathbb{Q}, +\}$, $\{\mathbb{R}, +\}$
  - $\{\mathbb{N}, +\}$ is **not** a group: $-n \notin \mathbb{N}$ – only a commutative monoid
- Groups allow **undo**: every step can be reversed

---

# Two Operations: Rings and Fields (Körper)

- Numbers have **two** operations: `+` and `*`
- **Semiring**: `+` is a commutative monoid, `*` is a semigroup, `*` distributes over `+`
- **Rig**: semiring with a `one` (ring without **n**egatives)
- **Rng**: semiring with negation (ring without **i**dentity)
- **Ring**: both – `Int`, `BigInt`, matrices
- **Commutative ring** (`CRing`): `a * b == b * a`
- **Field**: commutative ring where every non-zero element has a **reciprocal**
  - `Double`, `Rational`, `Complex` – you can divide

---

<style scoped>
section { font-size: 18px; padding-top: 26px; }
p { margin: 0 0 11px 0; line-height: 1.35; }
</style>

# The Algebraic Family Tree: The Domain

In Spire every algebraic structure is a type class, and the tree between them is pure inheritance. A **Semigroup** combines two values associatively, a **Monoid** adds a neutral element, a **Group** adds inverses, and an **AbGroup** is a commutative group. The same chain exists for `+` and for `*`: **AdditiveSemigroup**, **AdditiveMonoid**, **AdditiveCMonoid** (commutative), **AdditiveGroup**, **AdditiveAbGroup**, and **MultiplicativeSemigroup**, **MultiplicativeMonoid**, **MultiplicativeGroup**, **MultiplicativeAbGroup**.

Structures with two operations inherit from both sides (multiple inheritance of traits). A **Semiring** is an additive commutative monoid and a multiplicative semigroup. A **Rig** adds a `one`, a **Rng** adds negation, and a **Ring** is both. Below it, a **CRing** is commutative, a **GCDRing** knows `gcd` and `lcm`, a **EuclideanRing** divides with remainder, and a **DivisionRing** has reciprocals. A **Field** inherits from **EuclideanRing**, **DivisionRing** and **MultiplicativeAbGroup**.

Our examples are given instances (realization): **RGB** is an **AdditiveCMonoid**, **Matrix** is a **Ring**, and **Complex** is a **Field**. Matrix and Complex are generic in their element type `A` and are associated with the instance they need for it: `Ring[A]` or `Field[A]`.

---

<style scoped>
section { font-size: 16px; padding-top: 20px; padding-bottom: 30px; }
h1 { margin: 0 0 6px 0; }
pre { font-size: 11px; }
.columns {
  gap: 10px;
  grid-template-columns: 1.45fr 0.55fr;
  align-items: start;
}
.columns img { max-height: 610px; }
</style>

# The Algebraic Family Tree in Spire

<div class="columns">
<div>

![h:610](assets/pt18-uml-algebra.png)

</div>
<div>

```scala
// Spire's type classes (simplified):
trait Monoid[A] extends Semigroup[A]:
  def empty: A
trait Group[A] extends Monoid[A]:
  def inverse(a: A): A
trait Rig[A] extends Semiring[A]
  with MultiplicativeMonoid[A]
trait Rng[A] extends Semiring[A]
  with AdditiveAbGroup[A]
trait Ring[A] extends Rig[A] with Rng[A]
trait Field[A] extends EuclideanRing[A]
  with DivisionRing[A]
  with MultiplicativeAbGroup[A]

// Our given instances (chapter 4):
case class RGB(r: Int, g: Int, b: Int)
object RGB:
  given AdditiveCMonoid[RGB] with
    def zero = RGB(0, 0, 0)
    def plus(x: RGB, y: RGB) = ...

case class Matrix[A](a: A, b: A, c: A, d: A)
object Matrix:
  given [A](using R: Ring[A])
    : Ring[Matrix[A]] with ...

// Spire already provides Field[Complex[Double]]
val z = Complex(1.0, 2.0)
val w = Complex(3.0, -1.0)

sum(List(red, green, blue))  // RGB(255,255,255)
power(Matrix(1, 1, 1, 0), 10)
                         // Matrix(89,55,55,34)
z * w                    // (5.0 + 5.0i)
```

Checked against Spire 0.18.0 with the compiler.

</div>
</div>

---

<!-- _class: kapitel -->

## 2
# Adding a Library

Using code that others have written

---

# Libraries and Maven Central

- Nobody writes everything alone – Spire already models algebra
- Libraries are published as **JAR files** with a coordinate:

  `groupId : artifactId : version` → `org.typelevel : spire : 0.18.0`

- **Maven Central** (central.sonatype.com) is the main public repository for the JVM
- Build tools download the JAR and all its **dependencies** automatically
- Spire itself depends on `algebra` and `cats-kernel` – you get them for free

---

<style scoped>
section { font-size: 20px; }
pre { font-size: 15px; }
</style>

# Mill: `mvnDeps`

In `build.mill`:

```scala
package build
import mill.*, scalalib.*

object algebra extends ScalaModule:
  def scalaVersion = "3.9.0"
  def mvnDeps = Seq(mvn"org.typelevel::spire:0.18.0")
```

- Then `./mill algebra.compile` downloads Spire and its dependencies
- Tests live in their own module – there is no test scope on a dependency:

```scala
object test extends ScalaTests, TestModule.Munit:
  def mvnDeps = Seq(mvn"org.scalameta::munit:1.1.1")
```

---

# `::` versus `:`

- Scala libraries are compiled **separately for each Scala version**
- The artifact name carries a suffix: `spire_3`, `spire_2.13`

```scala
mvn"org.typelevel::spire:0.18.0"
// is the same as (with Scala 3)
mvn"org.typelevel:spire_3:0.18.0"
```

- `::`: Mill adds the Scala suffix for you – use it for **Scala** libraries
- `:`: name used as it is – use it for **Java** libraries

```scala
mvn"com.google.guava:guava:33.0.0-jre"
```

---

# Compile, Test and Run

Once `build.mill` is in place:

| Command | What it does |
|---|---|
| `./mill algebra.compile` | download dependencies and compile |
| `./mill algebra.test` | run the tests |
| `./mill algebra.run` | run the main class |
| `./mill algebra.runMain hello` | run a specific main method |

- Mill reads the module `algebra` from `build.mill`
- The line `//| mill-version: 1.3.1` at the top of `build.mill` pins the Mill version
- Same pattern as in the course repository

---

# Finding the Current Version

- Search on **central.sonatype.com** or **mvnrepository.com** for the artifact
- Or look at the project's GitHub **releases**
- Prefer **stable** versions: avoid `-M1` (milestone), `-RC1` (release candidate), `-SNAPSHOT`
- Spire: latest stable release is **0.18.0** – used throughout this lecture
- Keep versions up to date, but update **deliberately** and run the tests
- Spire builds on Typelevel **algebra** / **cats-kernel**; no release since 0.18.0 (2022), kept up to date mainly by bots (dependency updates)

---

<!-- _class: kapitel -->

## 3
# Algebra in Scala

Type classes, instances, syntax and laws

---

# Type Classes

- A **type class** describes an ability that a type *can have* – like `Show[A]` in Lecture 17
- In Spire every structure is a type class:

```scala
trait Monoid[A] extends Semigroup[A]:
  def empty: A
  def combine(x: A, y: A): A

trait AdditiveMonoid[A] extends AdditiveSemigroup[A]:
  def zero: A
  def plus(x: A, y: A): A
  extension (x: A) def +(y: A): A = plus(x, y)   // x + y
```

- `Int` knows nothing about `Monoid` – the instance is defined **outside** of `Int`
- Compare: `Magazine extends Reservable` (is-a) vs. `given Show[Book]` (has an instance) – both Lecture 17

---

# `given` Instances

- An **instance** says: *this type is a monoid, and this is how*

```scala
given Monoid[String] with
  def empty = ""
  def combine(x: String, y: String) = x + y
```

- As in Lecture 17: the compiler finds a `given` **by its type** when a `using` parameter needs one
- Spire already provides instances for `Int`, `Long`, `Double`, `BigInt`, `Rational`, `Complex`, `String`, `List`, ...
- We only write instances for **our own** types

---

# Syntax: `import spire.implicits.*`

```scala
import spire.algebra.*
import spire.math.Rational
import spire.implicits.*

3 |+| 4                            // 7
Rational(1, 3) + Rational(1, 6)    // 1/2
```

- `spire.implicits.*` brings **all** instances and all operators into scope
- More selective: `spire.syntax.ring.*`, `spire.std.int.*`, ...
- `|+|` is the generic semigroup operation, `+` and `*` come from the additive / multiplicative type classes

---

# Generic Code: Context Bounds

```scala
def sum[A: AdditiveMonoid](xs: List[A]): A =
  xs.foldLeft(AdditiveMonoid[A].zero)(_ + _)

sum(List(1, 2, 3))                        // 6
sum(List(1.5, 2.5))                       // 4.0
sum(List(Rational(1, 2), Rational(1, 3))) // 5/6
```

- `[A: AdditiveMonoid]`: context bound (Lecture 17) – *A may be any type that has an additive monoid*
- One function, every numeric type – and later colors, complex numbers, matrices
- `AdditiveMonoid[A]` fetches the instance – like `summon[AdditiveMonoid[A]]` in Lecture 17

---

# More Generic Functions

```scala
def combineAll[A: Monoid](xs: List[A]): A =
  xs.foldLeft(Monoid[A].empty)(_ |+| _)

def power[A: MultiplicativeMonoid](a: A, n: Int): A =
  (1 to n).foldLeft(MultiplicativeMonoid[A].one)((acc, _) => acc * a)
```

```scala
combineAll(List("ab", "cd"))            // abcd
combineAll(List(List(1), List(2, 3)))   // List(1, 2, 3)
power(2, 10)                            // 1024
```

- Ask for the **weakest** structure you need: `power` only needs `*` and `one`
- Weaker requirement → more types can use the function

---

# Laws

- A type class is more than its methods: instances must obey the **laws**
- The compiler checks the types – **not** the laws
- Example law for every monoid:

```scala
def associative[A: Semigroup](a: A, b: A, c: A): Boolean =
  ((a |+| b) |+| c) == (a |+| (b |+| c))
```

- Generic code **relies** on the laws (e.g. `sum` may regroup for parallelism)
- Libraries test laws with property-based testing (`discipline`, ScalaCheck)
- Breaking a law = a subtle bug that no compiler finds

---

<!-- _class: kapitel -->

## 4
# Examples

Colors, complex numbers, matrices

---

# Colors as RGB

- A color is three channels, each `0` to `255`
- Mixing light adds the channels – too much light **saturates** at 255

```scala
case class RGB(r: Int, g: Int, b: Int)

object RGB:
  private def clamp(x: Int) = math.min(255, x)
  given AdditiveCMonoid[RGB] with
    def zero = RGB(0, 0, 0)                        // black
    def plus(x: RGB, y: RGB) =
      RGB(clamp(x.r + y.r), clamp(x.g + y.g), clamp(x.b + y.b))
```

- RGB is a **value object** (Lecture 17) with an algebraic structure

---

# Mixing Colors

```scala
val red   = RGB(255, 0, 0)
val green = RGB(0, 255, 0)
val grey  = RGB(200, 200, 200)

red + green                             // RGB(255,255,0)  yellow
grey + grey                             // RGB(255,255,255)
sum(List(red, green, RGB(0, 0, 255)))   // RGB(255,255,255) white
(red + grey) + grey == red + (grey + grey)   // true
```

- Our generic `sum` works for colors **without any change**
- Clamped addition is still associative and commutative, black is neutral

---

# Why RGB Is Not a Group

- A group needs an **inverse**: `c + (-c) == zero`
- With clamping: `grey + grey == white == white + grey`
  - information is lost – there is no way back
- So we declare `AdditiveCMonoid`, **not** `AdditiveAbGroup`
- Choosing the structure is a **modelling decision**
  - claim too much → laws are broken, generic code goes wrong
  - claim too little → useful functions are not available
- Without clamping (e.g. `Double` channels, negative allowed) RGB would be an abelian group – even a **vector space** over `Double`

---

# Complex Numbers

- Spire provides `spire.math.Complex[A]` – a **field** if `A` is one

```scala
import spire.math.Complex

val z = Complex(1.0, 2.0)
val w = Complex(3.0, -1.0)

z + w              // (4.0 + 1.0i)
z * w              // (5.0 + 5.0i)
z.conjugate        // (1.0 + -2.0i)
z.abs              // 2.23606797749979
Complex.i[Double] * Complex.i[Double]   // (-1.0 + 0.0i)
```

- `i * i == -1` – the defining property of complex numbers

---

# Complex Numbers in Generic Code

```scala
sum(List(z, w))    // (4.0 + 1.0i)
z / w              // (0.1 + 0.7000000000000001i)
```

- `sum` was written for `AdditiveMonoid` – `Complex` is a `Field`, hence also an `AdditiveMonoid`
- Division works because a field has reciprocals
- Floating point: `0.7000000000000001` – `Double` is only an **approximate** field
- Exact alternative: `Complex[Rational]`

---

# Matrices: Not in Spire

- Spire has `Complex`, `Rational`, `Polynomial`, `Quaternion`, `Interval`, … but **no matrix type**
- So we model our own – a 2×2 matrix over any ring `A`

```scala
case class Matrix[A](a: A, b: A, c: A, d: A)
```

$$\begin{pmatrix} a & b \\ c & d \end{pmatrix}$$

- Generic in the element type: `Matrix[Int]`, `Matrix[Rational]`, `Matrix[Complex[Double]]`
- If `A` is a ring, then `Matrix[A]` is a ring too

---

# A Ring Instance for Matrices

```scala
object Matrix:
  given [A](using R: Ring[A]): Ring[Matrix[A]] with
    def zero = Matrix(R.zero, R.zero, R.zero, R.zero)
    def one  = Matrix(R.one, R.zero, R.zero, R.one)
    def plus(x: Matrix[A], y: Matrix[A]) =
      Matrix(x.a + y.a, x.b + y.b, x.c + y.c, x.d + y.d)
    def negate(x: Matrix[A]) = Matrix(-x.a, -x.b, -x.c, -x.d)
    def times(x: Matrix[A], y: Matrix[A]) = Matrix(
      x.a * y.a + x.b * y.c, x.a * y.b + x.b * y.d,
      x.c * y.a + x.d * y.c, x.c * y.b + x.d * y.d)
```

- A **conditional instance**: given a ring for `A`, we get a ring for `Matrix[A]`
- `(using R: Ring[A])`: a `using` parameter as in Lecture 17 – here inside a `given`

---

# Matrices Are Not Commutative

```scala
val m = Matrix(1, 2, 3, 4)
val n = Matrix(0, 1, 1, 0)

m * n          // Matrix(2,1,4,3)
n * m          // Matrix(3,4,1,2)
m * n == n * m // false
sum(List(m, n))   // Matrix(1,3,4,4)
```

- So `Matrix` is a `Ring`, but **not** a `CRing` – and not a `Field`
- The tree tells us exactly which generic functions we may use

---

<style scoped>
p, ul, pre { font-size: 0.9em; }
</style>

# Fibonacci with Matrix Powers

The Fibonacci numbers can be calculated with matrix powers.

$$\begin{pmatrix} 1 & 1 \\ 1 & 0 \end{pmatrix}^n = \begin{pmatrix} F_{n+1} & F_n \\ F_n & F_{n-1} \end{pmatrix}$$

$$n = 3:\quad \begin{pmatrix} 1 & 1 \\ 1 & 0 \end{pmatrix}^3 = \begin{pmatrix} 2 & 1 \\ 1 & 1 \end{pmatrix} \begin{pmatrix} 1 & 1 \\ 1 & 0 \end{pmatrix} = \begin{pmatrix} 3 & 2 \\ 2 & 1 \end{pmatrix} = \begin{pmatrix} F_4 & F_3 \\ F_3 & F_2 \end{pmatrix},\quad F_3 = 2$$

```scala
val fib = Matrix(1, 1, 1, 0)
power(fib, 10)    // Matrix(89,55,55,34)
```

- Our generic `power` from chapter 3 – written for any `MultiplicativeMonoid`
- Works for `Int`, `Complex` and now matrices
- With repeated squaring, `power` needs only *log n* multiplications

---

# Matrices of Complex Numbers

```scala
val mc = Matrix(z, w, w, z)
mc * Ring[Matrix[Complex[Double]]].one == mc   // true
```

- `Complex[Double]` is a field → a ring → `Matrix[Complex[Double]]` is a ring
- Instances **compose**: the compiler builds the ring for us
- Same for `Matrix[Rational]`, `Matrix[Matrix[Int]]`, …
- Domain modelling (Lecture 17) + algebra = small, reusable, law-abiding building blocks

---


# Two More Examples

- **2D transformations:** a point $(x, y)$ is a vector; rotating it by the angle $\varphi$ multiplies it with $\begin{pmatrix} \cos\varphi & -\sin\varphi \\ \sin\varphi & \cos\varphi \end{pmatrix}$, scaling by $s$ with $\begin{pmatrix} s & 0 \\ 0 & s \end{pmatrix}$
- Doing two transformations one after the other is matrix multiplication – a monoid with the identity matrix, but not commutative
- **Caesar cipher:** letters are numbers in $\mathbb{Z}_{26}$ (A = 0, …, Z = 25)
- Encrypting adds the shift $k$ modulo 26, decrypting adds the inverse $-k$ – an additive group: `"HELLO"` with $k = 3$ becomes `"KHOOR"`

---

<!-- _class: inhalt -->

<style scoped>
section { font-size: 20px; }
</style>

# Summary

- Further domains first: biology, chemistry, business; then mathematics with the Scala library Spire
- Mathematics is a domain with a ready-made, precise model
- Structures: semigroup → monoid → group; semiring → rig / rng → ring → field
- Libraries: `def mvnDeps = Seq(mvn"org.typelevel::spire:0.18.0")`; `::` for Scala, `:` for Java
- Commands: `./mill algebra.compile`, `.test`, `.run`; artifacts come from Maven Central
- Algebra in Scala: **type classes**, `given` instances, `spire.implicits.*`
- Generic code with context bounds: `def sum[A: AdditiveMonoid]`
- Instances must obey the **laws** – the compiler does not check them
- RGB with clamping: commutative monoid, not a group
- `Complex`: a field; our `Matrix`: a ring, but not commutative

---


<!-- _class: aufgabe -->

<style scoped>
section { font-size: 22px; }
</style>

# Task

**Exercise: the Caesar cipher**

1. Model `Mod26` as a case class and give it an `AdditiveGroup` instance (`zero`, `plus`, `negate`)
2. Write `encrypt(msg: String, k: Mod26)` and `decrypt(msg: String, k: Mod26)` using only the group operations
3. Encrypt `"HELLO SCALA"` with shift 3, then decrypt it again
4. Check the law: `decrypt(encrypt(m, k), k) == m` for several messages and shifts

- Reading: Learn Scala 3, Chapters 69–75 – work through them as code tasks

---

<!-- _class: abschluss -->

# Questions?

## Thank you!

marko.boger@htwg-konstanz.de
