// Programming I — Lecture 17: Domain-Driven Design
// Entity from the slides: a member is identified by its id, not by its name.

package pr1.ddd

class Member(val id: Int, var name: String):
  override def equals(o: Any) = o match
    case m: Member => m.id == id
    case _         => false
  override def hashCode = id.hashCode
  override def toString = "Member"
