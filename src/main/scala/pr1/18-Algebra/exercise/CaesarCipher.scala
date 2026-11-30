// Reference solution for the Lecture 18 task: the Caesar cipher.
// Not shown on the slides. Run with: ./mill pr1.algebra.runMain pr1.algebra.exercise.caesarCipher

package pr1.algebra.exercise

import spire.algebra.AdditiveGroup
import spire.implicits.*

// --- 1. Mod26: the numbers 0..25 with addition modulo 26 ----------------------

case class Mod26 private (value: Int)

object Mod26:
  def apply(n: Int): Mod26 = new Mod26(((n % 26) + 26) % 26)   // always 0..25

  given AdditiveGroup[Mod26] with
    def zero: Mod26 = Mod26(0)
    def plus(x: Mod26, y: Mod26): Mod26 = Mod26(x.value + y.value)
    def negate(x: Mod26): Mod26 = Mod26(-x.value)

// --- 2. encrypt and decrypt, using only the group operations -------------------

def toMod26(c: Char): Mod26 = Mod26(c - 'A')                   // A = 0, ..., Z = 25
def toChar(m: Mod26): Char = ('A' + m.value).toChar

def shift(msg: String, k: Mod26): String =
  msg.map(c => if c.isLetter then toChar(toMod26(c.toUpper) + k) else c)

def encrypt(msg: String, k: Mod26): String = shift(msg, k)     // add k
def decrypt(msg: String, k: Mod26): String = shift(msg, -k)    // add the inverse -k

// --- 3. and 4. Encrypt HELLO SCALA, decrypt it, check the law ------------------

@main def caesarCipher(): Unit =
  val k = Mod26(3)
  val secret = encrypt("HELLO SCALA", k)
  println(s"encrypt(\"HELLO SCALA\", 3) = $secret")             // KHOOR VFDOD
  println(s"decrypt(\"$secret\", 3) = ${decrypt(secret, k)}")   // HELLO SCALA

  // Law: decrypt(encrypt(m, k), k) == m, for several messages and shifts
  val messages = List("HELLO SCALA", "ALGEBRA", "XYZ", "ATTACK AT DAWN")
  val shifts   = List(0, 1, 3, 13, 25, 26, 100).map(Mod26(_))
  val lawHolds =
    for m <- messages; s <- shifts
    yield decrypt(encrypt(m, s), s) == m
  println(s"law holds for all ${lawHolds.size} cases: ${lawHolds.forall(identity)}")

  // Group laws of Mod26 itself
  val all = (0 until 26).map(Mod26(_))
  println(s"x + (-x) == 0 for all x: ${all.forall(x => x + (-x) == Mod26(0))}")
