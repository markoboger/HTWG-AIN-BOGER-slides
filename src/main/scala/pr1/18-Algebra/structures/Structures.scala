// Programming I — Lecture 18: Algebra
// The algebraic family tree in Spire, and the RGB, Matrix and Complex instances from the slides.

package pr1.algebra.structures

import spire.algebra.*
import spire.implicits.*
import spire.math.{Complex, Rational}

// Spire's type classes as shown on the slide (simplified; the real
// definitions live in Spire / Typelevel algebra, so this is a comment):
// trait Monoid[A] extends Semigroup[A]:
//   def empty: A
// trait Group[A] extends Monoid[A]:
//   def inverse(a: A): A
// trait Rig[A] extends Semiring[A]
//   with MultiplicativeMonoid[A]
// trait Rng[A] extends Semiring[A]
//   with AdditiveAbGroup[A]
// trait Ring[A] extends Rig[A] with Rng[A]
// trait Field[A] extends EuclideanRing[A]
//   with DivisionRing[A]
//   with MultiplicativeAbGroup[A]

// The tree is inheritance between Spire's type classes; these
// assignments only compile because every arrow of the diagram holds:
def tree[A](f: Field[A], r: Ring[A], s: Semiring[A]): Unit =
  val _: EuclideanRing[A]           = f
  val _: DivisionRing[A]            = f
  val _: MultiplicativeAbGroup[A]   = f
  val _: GCDRing[A]                 = summon[EuclideanRing[A]](using f)
  val _: CRing[A]                   = summon[GCDRing[A]](using f)
  val _: Ring[A]                    = summon[CRing[A]](using f)
  val _: Rig[A]                     = r
  val _: Rng[A]                     = r
  val _: AdditiveAbGroup[A]         = r
  val _: MultiplicativeMonoid[A]    = r
  val _: AdditiveCMonoid[A]         = s
  val _: MultiplicativeSemigroup[A] = s
def chains[A](g: AbGroup[A], a: AdditiveAbGroup[A],
    m: MultiplicativeAbGroup[A]): Unit =
  val _: Monoid[A] = g; val _: Semigroup[A] = g
  val _: AdditiveGroup[A] = a; val _: AdditiveCMonoid[A] = a
  val _: AdditiveSemigroup[A] = a
  val _: MultiplicativeGroup[A] = m; val _: MultiplicativeMonoid[A] = m

val complexIsAField: Field[Complex[Double]] = summon  // provided by Spire

case class RGB(r: Int, g: Int, b: Int)
object RGB:
  private def clamp(x: Int) = math.min(255, x)
  given AdditiveCMonoid[RGB] with
    def zero = RGB(0, 0, 0)                        // black
    def plus(x: RGB, y: RGB) =
      RGB(clamp(x.r + y.r), clamp(x.g + y.g), clamp(x.b + y.b))

case class Matrix[A](a: A, b: A, c: A, d: A)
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

def sum[A: AdditiveMonoid](xs: List[A]): A =
  xs.foldLeft(AdditiveMonoid[A].zero)(_ + _)

def power[A: MultiplicativeMonoid](a: A, n: Int): A =
  (1 to n).foldLeft(MultiplicativeMonoid[A].one)((acc, _) => acc * a)

@main def structures(): Unit =
  val red   = RGB(255, 0, 0)
  val green = RGB(0, 255, 0)
  val blue  = RGB(0, 0, 255)
  println(sum(List(red, green, blue)))
  val z = Complex(1.0, 2.0)
  val w = Complex(3.0, -1.0)
  println(s"${z * w}  ${sum(List(z, w))}")
  println(power(Matrix(1, 1, 1, 0), 10))
  val m = Matrix(1, 2, 3, 4)
  val n = Matrix(0, 1, 1, 0)
  println(s"${m * n} vs ${n * m}")
  println(Rational(1, 3) + Rational(1, 6))
