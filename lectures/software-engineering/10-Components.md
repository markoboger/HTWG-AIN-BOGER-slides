---
marp: true
theme: htwg-pt1
paginate: true
_paginate: false
footer: "![](../../themes/htwgin40.png)&nbsp;&nbsp;Prof. Dr. Marko Boger"
_footer: ""
style: |
  /* Deck-local: keep column figures at their intrinsic aspect ratio.
     Default/theme `img { max-width: 100% }` plus Marp `![h:N]` (fixed height)
     squashes an image when the computed width exceeds the column.
     Honor the Marp h: value as max-height so stacked figures do not grow. */
  .columns img {
    width: auto !important;
    height: auto !important;
    max-width: 100%;
    object-fit: contain;
  }
  .columns img[style*="height:143px"] { max-height: 143px; }
  .columns img[style*="height:215px"] { max-height: 215px; }
  .columns img[style*="height:430px"] { max-height: 430px; }
  .columns img[style*="height:470px"] { max-height: 470px; }
---

![bg](../../themes/htwgin-titel.png)

### Prof. Dr. Marko Boger
## Software Engineering
# Lecture 10: Components

---

# Definitions of Software Architecture

- Software Architecture is the structure of the components of a program/system, their interrelationships, and principles and guidelines governing their design and evolution over time.
  - Garlan and Perry, 1995
- The software architecture of a program or computing system is the structure or structures of the system, which comprise software components, the externally visible properties of those elements, and the relationships among them.
  - From Software Architecture in Practice (2nd ed.): Bass, Clements, Kazman; Addison-Wesley 2003
- Architecture is [..] the fundamental organization of a system, embodied in its components, their relationships to each other and the environment, and the principles governing its design and evolution.
  - From ANSI/IEEE Standard 1471-2000

---

# What are Components

<div class="columns" style="grid-template-columns: 1.2fr 1fr; align-items: start;">
<div>

- A software component is a software element, that conforms to a component model and can be composed with other components  according to a composition standard and executed without changes

</div>
<div>

![h:143](assets/se10-s04-1.png)

![h:143](assets/se10-s04-2.jpg)

![h:143](assets/se10-s04-3.jpg)

</div>
</div>

---

# The Metaphor

- Components are like parts of a prefabricated house
  - Clear dependencies
  - Build them up from bottom to top
  - Connect them in a simple, fast and reliable way
  - Reuse them in different contexts
  - Reduce development cost and time
  - Reduce complexity
- Components are even better than parts of prefabricated houses
  - We want to be able to replace components with a better or adapted version at any later time

---

# The Counterpart Metaphor

<div class="columns" style="grid-template-columns: 1.2fr 1fr; align-items: start;">
<div>

- Components need to be composable and decomposable
- In construction the decomposition is not as important
  - So often there are huge interdependencies
  - In Software these would be entanglements

</div>
<div>

![h:215](assets/se10-s06-1.png)

![h:215](assets/se10-s06-2.png)

</div>
</div>

---

# Components in Java

- So, how do we define a component in Java?
  - Does the language provide a keyword?
  - Does the language provide a different construct or concept?

---

# Components vs Packages

<div class="columns" style="grid-template-columns: 1fr 1fr;">
<div>

- Components should be
  - Modular
  - Cohesive
  - Reusable
  - Replaceable

- Packages do not have to be
  - Modular
  - Cohesive
  - Reusable
  - Replaceable
- But they can be!

</div>
<div>

- Packages
  - Organizes Types into namespaces
  - Grouped by
    - Category or
    - Functionality

</div>
</div>

---

# Components in Java

- There is no keyword for Components in Java
- In fact it is hard to see a Component in Java
- We need a higher level of abstraction to see and argue about Components
- Let's look at UML

---

# Component Diagram

<div class="columns" style="grid-template-columns: 1.2fr 1fr; align-items: start;">
<div>

- UML 2 has a diagram type for Components
- Components can
  - have Ports
  - provide Interfaces
  - require Interfaces

</div>
<div>

![h:215](assets/se10-s10-1.png)

![h:215](assets/se10-s10-2.png)

</div>
</div>

---

# Component Diagram

<div class="columns" style="grid-template-columns: 1.2fr 1fr; align-items: start;">
<div>

- Class Diagram

</div>
<div>

![h:430](assets/se10-s11-1.png)

</div>
</div>

---

# Ports

<div class="columns" style="grid-template-columns: 1.2fr 1fr; align-items: start;">
<div>

- A Port is a distinct interaction point of the component
- It is implemented by a Class
  - Port classes are public, all other should be package-private
  - often using a Facade Pattern
- The Port Class
  - provides Interfaces to the outside or
  - funnels requests from within to the outside
- The Ports encapsulate the component

</div>
<div>

![h:430](assets/se10-s12-1.png)

</div>
</div>

---

# The Current Situation

<div class="columns" style="grid-template-columns: 1.2fr 1fr; align-items: start;">
<div>

- We want to introduce Interfaces
- If we extract the Interface by refactoring „extract Interface“
  - All dependencies to Grid and Cell are through Interfaces
- This is not quite what we wanted

</div>
<div>

![h:215](assets/se10-s13-1.png)

![h:215](assets/se10-s13-2.png)

</div>
</div>

---

# What we want

<div class="columns" style="grid-template-columns: 1.2fr 1fr; align-items: start;">
<div>

- A Component
  - Stable to the outside
  - Flexible to the inside
  - With a minimal Interface

</div>
<div>

![h:430](assets/se10-s14-1.png)

</div>
</div>

---

# Starting Point

<div style="text-align:center;">

![h:470](assets/se10-s15-1.png)

</div>

---

# Interfaces

<div class="columns" style="grid-template-columns: 1.2fr 1fr; align-items: start;">
<div>

- Interfaces provide a stable connection point to a higher layer
- Interfaces need to remain stable
- The implementation underneath may change
- Dependency Inversion Principle

</div>
<div>

![h:430](assets/se10-s16-1.jpg)

</div>
</div>

---

# Interfaces

- A key mechanism for components is to separate them with Interfaces.
  - Every access or interaction between components must be done through an interface
  - The interfaces should be small and tailored to different users
    - Interface Segregation Principle
  - The interface encapsulates units of code that could be replaced by a different version later on
  - The interface of the component will have to remain stable, so make them clean, clear  and concise
  - Interfaces should be documented very well

---

# Introducing Interfaces

<div style="text-align:center;">

![h:470](assets/se10-s18-1.png)

</div>

---

# Component Structure

<div style="text-align:center;">

![h:470](assets/se10-s19-1.png)

</div>

---

# Endpoint

<div style="text-align:center;">

![h:470](assets/se10-s20-1.png)

</div>

---

# From Start to End

<div class="columns" style="grid-template-columns: 1.2fr 1fr; align-items: start;">
<div>

- Direct dependency on implementation

- Dependency only to Abstractions
- Implementation can change

</div>
<div>

![h:430](assets/se10-s21-1.png)

</div>
</div>

---

# How to Cut the Components

- Contain Cohesion into Components
- Allow orchestration of Components
- Minimize communication between Components
- Minimize dependencies between Components
- Layer Components
- Use Components inside Components
- Make Components testable

---

# Testing Components

<div class="columns" style="grid-template-columns: 1.2fr 1fr; align-items: start;">
<div>

- Isolate the component from its dependencies using Test Doubles

</div>
<div>

![h:430](assets/se10-s23-1.png)

</div>
</div>

---

# Test Doubles

<div class="columns" style="grid-template-columns: 1.2fr 1fr; align-items: start;">
<div>

- Components can be simulated during testing using Test Doubles
- Dummies have no implementation, but compile
- Stubs return a hard coded response
- Spies count the number of calls
- Fakes are implementations, but<br>not the real thing
- Mocks are simulations of an<br>implementation

</div>
<div>

![h:430](assets/se10-s24-1.png)

</div>
</div>

---

<!-- _class: inhalt -->

# ScalaMock

- A **native** mocking framework for Scala, with first-class **Scala 3** support
- Provides `MockFactory` to mix into a test class
- Core expectation syntax: `expects` and `returns`

```scala
adder.add.expects(2, 3).returns(5)
```

- Pairs with ScalaTest's `AnyWordSpec` and its `"should … in"` structure

---

<!-- _class: inhalt -->

<style scoped>
pre, code { font-variant-ligatures: none; font-feature-settings: "liga" 0, "calt" 0; }
pre { font-size: 13px; line-height: 1.18; margin: 0.25em 0; }
p, ul { margin: 0.25em 0; }
</style>

# Mixing in MockFactory

`libraryDependencies += "org.scalamock" %% "scalamock-scalatest" % "7.6.3" % Test`

Mix `MockFactory` into an `AnyWordSpec`. Expectations are checked automatically when the test ends.

```scala
import org.scalamock.scalatest.MockFactory
import org.scalatest.wordspec.AnyWordSpec
import org.scalatest.matchers.should.Matchers

trait Adder:
  def add(a: Int, b: Int): Int

class AdderSpec extends AnyWordSpec, Matchers, MockFactory:
  "Adder" should {
    "return the stubbed sum" in {
      val adder = mock[Adder]
      adder.add.expects(2, 3).returns(5)
      adder.add(2, 3) shouldBe 5
    }
  }
```
---

<!-- _class: inhalt -->

<style scoped>
h1 { margin: 0 0 0.15em; }
pre, code { font-variant-ligatures: none; font-feature-settings: "liga" 0, "calt" 0; }
pre { font-size: 12px; line-height: 1.14; margin: 0.15em 0; }
p { margin: 0.2em 0; }
</style>

# Mocking a Port with ScalaMock

The `Controller` depends only on the `Grid` port, so the test injects a mock.

```scala
trait Grid:
  def get(row: Int, col: Int): Char
  def set(row: Int, col: Int, stone: Char): Unit
  def reset: Unit

class Controller(grid: Grid):
  def put(row: Int, col: Int, stone: Char): Char =
    grid.set(row, col, stone)
    grid.get(row, col)

class ControllerSpec extends AnyWordSpec, Matchers, MockFactory:
  "Controller" should {
    "write a stone and not reset the grid" in {
      val grid = mock[Grid]
      grid.set.expects(0, 0, 'X').once()
      grid.get.expects(0, *).returns('X').once()
      (() => grid.reset).expects().never()
      Controller(grid).put(0, 0, 'X') shouldBe 'X'
    }
  }
```

`once` / `never` / `*` set call count and arguments.

Nullary methods use `(() => grid.reset)`.

---

<!-- _class: inhalt -->

<style scoped>
p, ul { margin: 0.28em 0; }
li { margin: 0.08em 0; }
pre, code { font-variant-ligatures: none; font-feature-settings: "liga" 0, "calt" 0; }
pre { font-size: 15px; line-height: 1.2; margin: 0.3em 0; }
</style>

# Alternative: mockito-scala

- A Scala wrapper around **Java Mockito** — not a native Scala mock library
- Revived as **2.0.0** on 29 May 2025; **Scala 3 since 2.2.0** (14 April 2026)
- For this course we use **ScalaMock**: native Scala 3 macros, type-safe `expects` / `returns`, and `MockFactory` checks expectations automatically — no `when` / `verify` and no Java reflection API

```scala
// ScalaMock                          // mockito-scala (idiomatic)
grid.get.expects(0, *).returns('X')   // grid.get(0, *) shouldReturn 'X'
(() => grid.reset).expects().never()  // grid.reset wasNever called
```

---

<!-- _class: aufgabe -->

# Task 10: Introduce Interfaces and Components

- Cut your application into Components
- Encapsulate every Component with Interfaces
- Make sure only the Interfaces are accessed
- Cut all access to the inner workings of the Component
- Build the mocks with ScalaMock

---

<!-- _class: abschluss -->

# Questions?

## Thank you!

marko.boger@htwg-konstanz.de
