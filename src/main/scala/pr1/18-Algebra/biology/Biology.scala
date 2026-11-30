// Programming I — Lecture 18: Algebra
// Biology domain from the slides: LifeDomain, Taxonomy, Specimen, Chlamydomonas.

package pr1.algebra.biology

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

@main def biology(): Unit =
  val c = Chlamydomonas("S-17", "pond sample")
  println(c.taxonomy.name)        // Chlamydomonas reinhardtii
  println(c.move())               // swims with two flagella
  println(c.photosynthesize(10))  // 2.0
