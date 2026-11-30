// Programming I — Lecture 18: Algebra
// Chemistry domain from the slides: Element, Atom, Bond, Molecule, Reaction, Mixture.

package pr1.algebra.chemistry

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

val H = Element("H", 1, 1)
val N = Element("N", 7, 3)
val O = Element("O", 8, 2)

def atoms(es: Element*): List[Atom] =
  es.toList.zipWithIndex.map((e, i) => Atom(AtomId(i + 1), e))
def bond(l: Int, r: Int, o: BondOrder = BondOrder.Single) =
  Bond(AtomId(l), AtomId(r), o)

val h2    = Molecule("H2", atoms(H, H), List(bond(1, 2)))
val o2    = Molecule("O2", atoms(O, O), List(bond(1, 2, BondOrder.Double)))
val n2    = Molecule("N2", atoms(N, N), List(bond(1, 2, BondOrder.Triple)))
val water = Molecule("H2O", atoms(O, H, H), List(bond(1, 2), bond(1, 3)))

@main def chemistry(): Unit =
  println(List(h2, o2, n2, water).map(_.formula))
  val r = Reaction("r1", List(h2, h2, o2), List(water, water))
  println(s"2 H2 + O2 -> 2 H2O balanced: ${r.isBalanced}")
  val air = Mixture(List(n2 -> 0.78, o2 -> 0.21))
  println(s"air: ${air.molecules.map(_.formula)}")
  val broken = scala.util.Try(
    Molecule("H3", atoms(H, H, H), List(bond(1, 2), bond(1, 3))))
  println(broken.failed.map(_.getMessage).getOrElse("valid"))
