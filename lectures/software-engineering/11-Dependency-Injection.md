---
marp: true
theme: htwg-pt1
paginate: true
_paginate: false
footer: "![](../../themes/htwgin40.png)&nbsp;&nbsp;Prof. Dr. Marko Boger"
_footer: ""
---

![bg](../../themes/htwgin-titel.png)

### Prof. Dr. Marko Boger
## Software Engineering
# Lecture 11: Dependency Injection

---

# Direct Dependency

<div class="columns" style="grid-template-columns: 1.2fr 1fr; align-items: start;">
<div>

- Class A directly depends on Class B. Component Y cannot be exchanged without changing Class A/Component X.

</div>
<div>

![h:430](assets/SE11-slide02-direct-dependency.drawio.svg)

</div>
</div>

---

# Dependency on Interface

<div class="columns" style="grid-template-columns: 1.2fr 1fr; align-items: start;">
<div>

- Now Class A depends on the Interface of B. But to create an instance of B it still needs to call `new ClassB` directly.

</div>
<div>

![h:430](assets/SE11-slide03-dependency-on-interface.drawio.svg)

</div>
</div>

---

# Implementation Package

<div class="columns" style="grid-template-columns: 1.2fr 1fr; align-items: start;">
<div>

- Now the implementation can be exchanged, but in Class A the import path still has to be changed.

</div>
<div>

![h:430](assets/SE11-slide04-implementation-package.drawio.svg)

</div>
</div>

---

# Factory

- The dependency can be delegated to a Factory. This can be placed in Component X or Y.

<div style="text-align:center;">

![h:400](assets/SE11-slide05-factory.drawio.svg)

</div>

---

# Dependencies in Constructors only

<div class="columns" style="grid-template-columns: 1.2fr 1fr; align-items: start;">
<div>

- If all dependencies are parameters of the constructor and the creation is always done in a higher level Context the implementation can easily be exchanged in the Context. This is already a very clean situation.

</div>
<div>

![h:430](assets/SE11-slide06-constructor-injection.drawio.svg)

</div>
</div>

---

# Dependency Injection

<div class="columns" style="grid-template-columns: 1.2fr 1fr; align-items: start;">
<div>

- If we can get the new instance from a high level configuration, there would only be one place in which all implementation exchanges would take place. This is a pattern called Dependency Injection. It works best if dependencies are only in the Constructors.

</div>
<div>

![h:430](assets/SE11-slide07-dependency-injection.drawio.svg)

</div>
</div>

---

# Binding to a Factory

<div class="columns" style="grid-template-columns: 1.2fr 1fr; align-items: start;">
<div>

- The configuration can also bind InterfaceB to the ClassBFactory instead of binding it directly to ClassB.

</div>
<div>

![h:430](assets/SE11-slide08-bind-to-factory.drawio.svg)

</div>
</div>

---

# DI Frameworks

- DI Frameworks can make use of the DI Pattern and make the introduction simple. They essentially work by providing Factories on the fly.
- They need to know the dependency hierarchy from a configuration and often work with annotations.
- Examples of DI Frameworks include
  - Google Guice
  - Spring DI
  - Pico Container

---

# Google Guice

- Google Guice is a lightweight DI Framework.
- it is written in Java
- configuration is done in Java
- Compiler can find errors in the configuration

---

# Scala Guice

- Scala Guice is a wrapper for Google Guice that keeps the nature of it but adds Scala syntax.
- Version 7.0.0 natively supports **Scala 3** (using compile-time macros for `TypeLiteral`, so `classOf[...]` is no longer needed).
- Import it in `build.sbt`:
```scala
libraryDependencies += "net.codingwell" %% "scala-guice" % "7.0.0"
```

---

# Defining the Interfaces

<style scoped>
pre { font-size: 14px; }
</style>

```scala
import com.google.inject.{AbstractModule, Guice, Inject}
import net.codingwell.scalaguice.ScalaModule

trait Payment {
  def pay: Unit
}

class PaymentInCash extends Payment {
  override def pay: Unit = println("I am paying with cash")
}

class PaymentWithCard extends Payment {
  override def pay: Unit = println("Here is my credit card")
}

class Order @Inject() (payment: Payment) {
  def handleOrder: Unit = {
    payment.pay
  }
}
```

---

# Creating the Instance

<style scoped>
pre { font-size: 15px; }
</style>

```scala
class OrderModule extends AbstractModule with ScalaModule {
  override def configure(): Unit = {
    bind[Payment].to[PaymentWithCard]
  }
}

import net.codingwell.scalaguice.InjectorExtensions.*

object OrderServer {
  def main(args: Array[String]): Unit = {
    val injector = Guice.createInjector(new OrderModule())

    val orderService = injector.instance[Order]
    orderService.handleOrder
  }
}
```

---

# Guice in Scala 3

<style scoped>
pre { font-size: 15px; }
</style>

- With `scala-guice` 7.0.0, `ScalaModule` and `InjectorExtensions.*` work natively in Scala 3 — **`classOf[...]` is no longer needed** (unlike early Scala 3 with plain Java Guice):
```scala
import com.google.inject.{AbstractModule, Guice}
import net.codingwell.scalaguice.ScalaModule
import net.codingwell.scalaguice.InjectorExtensions.*

// Module with bindings
class WizardModule extends AbstractModule with ScalaModule {
  override def configure(): Unit = {
    bind[IController].to[baseImplementation.Controller]
    bind[FileIO].to[xmlIO.FileIOXML]
    bind[IPlayer].to[Player]
  }
}

// Creating and using the injector
class Controller() extends IController {
  val injector = Guice.createInjector(new WizardModule)
  val fileIo = injector.instance[FileIO]
}
```

- Place the module with the bindings (here `WizardModule`) next to the file with the `main` method.

---

# Given/Using for DI in Scala 3

- A new mechanism in Scala 3 makes DI even simpler.

- The implementations for interfaces can be “given” on module level
```scala
object Default {
  given  IController = Controller()
}
```

- And then be used inside the module
```scala
import de.htwg.se.wizard.controller.modules.Default.{given}

class TUI(using controller: IController) extends UI {
```

---

<!-- _class: kapitel -->

## Architecture Tests
# ArchUnit

Making architecture rules executable

---

# Conventions Nobody Checks

- Our DI rules so far are **conventions**:
  - Depend on the interface, not on the implementation
  - Keep implementation packages hidden from other components
  - Only the composition root creates the instances
- The compiler does not check them. A single wrong `import` is enough to break them.
- Code reviews miss it, and the architecture erodes slowly.
- **Idea:** write the rules as tests. A violation fails `sbt test` and the build.

---

# What is ArchUnit?

<style scoped>
pre { font-size: 22px; }
</style>

- A library by TNG Technology Consulting (`com.tngtech.archunit`) to test architecture with unit tests
- It reads the compiled **bytecode**, so it works for Scala as well as Java
- Rules are plain code in a test framework, here ScalaTest (recall lecture 05)

**Build dependency** (`build.sbt`), current versions:
```scala
libraryDependencies ++= Seq(
  "com.tngtech.archunit" %  "archunit"  % "1.5.1"  % Test,
  "org.scalatest"        %% "scalatest" % "3.2.19" % Test
)
```

---

# Importing the Classes

<style scoped>
pre { font-size: 20px; }
</style>

```scala
import com.tngtech.archunit.core.domain.JavaClasses
import com.tngtech.archunit.core.importer.{ClassFileImporter, ImportOption}
import org.scalatest.wordspec.AnyWordSpec

class ArchitectureSpec extends AnyWordSpec:

  val classes: JavaClasses = new ClassFileImporter()
    .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
    .importPackages("de.htwg.se.chess")
```

- `importPackages` scans the classpath for the package and all subpackages
- `DO_NOT_INCLUDE_TESTS` keeps your test classes out of the analysis
- Importing is the slow part: do it **once** per suite, not per rule

---

# Anatomy of a Rule

<style scoped>
pre { font-size: 22px; }
</style>

```scala
noClasses().that().resideInAPackage("..model..")
  .should().dependOnClassesThat().resideInAPackage("..controller..")
  .check(classes)
```

- It reads like a sentence: *no classes that reside in model should depend on classes that reside in controller*
- `.check(classes)` throws an `AssertionError` with all violations, so the test fails
- Package patterns: `..model..` = any package with a segment `model`, `(*)` = capture one segment
- A name without dots, like `"de.htwg.se.chess"`, matches exactly that package

---

# Our Example: Chess in MVC

<style scoped>
pre { font-size: 19px; }
</style>

<div class="columns" style="grid-template-columns: 1fr 1fr; align-items: start;">
<div>

```text
de.htwg.se.chess
  ChessApp           composition root
  aview/             Tui, Gui
  controller/        IController
    impl/            Controller
  model/             Board, Piece
  util/              Observer
```

</div>
<div>

- The generic principle is **View**. In our projects the view package is named **`aview`**, so that it sorts alphabetically first among the folders
- **View** (`aview`) uses the Controller only
- **Controller** uses the Model
- **Model** knows nobody above
- **util** (Observer) is used by all
- `controller.impl` is created only in `ChessApp` (given `IController`)

</div>
</div>

---

# MVC Rules: Dependencies

<style scoped>
pre { font-size: 17px; }
</style>

```scala
"The model" should {
  "not depend on controller or view" in {
    noClasses().that().resideInAPackage("..model..")
      .should().dependOnClassesThat()
      .resideInAnyPackage("..controller..", "..aview..")
      .check(classes)
  }
}

"The controller" should {
  "not depend on the view" in {
    noClasses().that().resideInAPackage("..controller..")
      .should().dependOnClassesThat().resideInAPackage("..aview..")
      .check(classes)
  }
}
```

- Same rules as in lecture 05. In this project the view package is called `aview`, so we match `..aview..`

---

# MVC Rules: Layered Architecture

<style scoped>
pre { font-size: 18px; }
</style>

```scala
import com.tngtech.archunit.library.Architectures.layeredArchitecture

"The MVC layers" should {
  "only be accessed from above" in {
    layeredArchitecture().consideringOnlyDependenciesInLayers()
      .layer("View").definedBy("..aview..")
      .layer("Controller").definedBy("..controller..")
      .layer("Model").definedBy("..model..")
      .whereLayer("View").mayNotBeAccessedByAnyLayer()
      .whereLayer("Controller").mayOnlyBeAccessedByLayers("View")
      .whereLayer("Model").mayOnlyBeAccessedByLayers("Controller")
      .check(classes)
  }
}
```

- Strict: the View may only access the Controller, the Controller may only access the Model, and the Model reaches nothing above it. All access to the Model goes through the Controller
- `consideringOnlyDependenciesInLayers` ignores `util` and `ChessApp`, which belong to no layer

---

# Cycles and Hidden Implementations

<style scoped>
pre { font-size: 18px; }
</style>

**No cycles** between the packages of our application:
```scala
import com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices

slices().matching("de.htwg.se.chess.(*)..").should().beFreeOfCycles().check(classes)
```

**DI rule:** only the composition root may use the implementation package:
```scala
noClasses()
  .that().resideOutsideOfPackages("..controller.impl..", "de.htwg.se.chess")
  .should().dependOnClassesThat().resideInAPackage("..controller.impl..")
  .check(classes)
```

- Everyone else, like the Tui, has to use `IController` and receives the instance by injection

---

# When a Rule Fails

<style scoped>
pre { font-size: 14px; }
</style>

A `Gui` class that reads the model directly, run with `sbt test`:
```text
Architecture Violation [Priority: MEDIUM] - Rule 'Layered architecture considering only dependencies in layers, consisting of
layer 'View' ('..aview..')
layer 'Controller' ('..controller..')
layer 'Model' ('..model..')
where layer 'View' may not be accessed by any layer
where layer 'Controller' may only be accessed by layers ['View']
where layer 'Model' may only be accessed by layers ['Controller']' was violated (3 times):
Method <de.htwg.se.chess.aview.Gui.empty()> calls method <de.htwg.se.chess.model.Board$.empty()> in (Gui.scala:8)
Method <de.htwg.se.chess.aview.Gui.empty()> gets field <de.htwg.se.chess.model.Board$.MODULE$> in (Gui.scala:8)
Method <de.htwg.se.chess.aview.Gui.empty()> has return type <de.htwg.se.chess.model.Board> in (Gui.scala:0)
```

- The report names the rule, the offending class, the line and the kind of dependency
- One Scala line (`Board.empty`) produces three violations

---

# ArchUnit on Scala: Caveats

<style scoped>
li { font-size: 0.85em; }
</style>

- ArchUnit sees **bytecode**, not Scala source:
  - A companion `object Board` is a class `Board$` with an **empty simple name**. Match by package, or by the full name
  - Top-level definitions land in generated classes like `ChessApp$package$`
  - Compiler-generated classes and lambdas appear as dependencies, too
  - Scala annotations (`StaticAnnotation`) are invisible, Java annotations are visible
- **Typos in package names:** `..view..` does not match the package `aview`, so the rule would check nothing. ArchUnit refuses and fails with:
```text
Rule 'no classes that reside in a package '..view..' should depend on classes
that reside in a package '..model..'' failed to check any classes.
```
- Exclude test classes, otherwise your specs are analysed as well

---

<!-- _class: kapitel -->

## ArchUnit for Scala 3
# ArcSpec

My own project: not yet publicly available

---

# ArcSpec: ArchUnit in Scala 3

<style scoped>
li { font-size: 0.95em; }
</style>

- A thin Scala 3 layer over ArchUnit 1.5.1, developed by me
- It only **builds ArchUnit's own rule objects**. ArchUnit imports the classes, checks the rules and writes the same violation messages
- Scala 3 features: `opaque type` package patterns (`pkg"..model.."`), `given`/`using` for the imported classes, `enum`, layers as values
- Rules are written in Scala 3 and read like sentences: `noClasses.in(pkg"..model..") should dependOn(pkg"..aview..")`
- Invalid rules do not compile: a double negation, a plain `String` where a package pattern is expected, or a layer name that does not exist
- **Status: not yet publicly available and not yet published on Maven Central.** Until then, build it yourself from the repository

---

# ArcSpec: Clone and Build the JARs

<style scoped>
pre { font-size: 17px; }
</style>

Clone the repository and build both modules:
```bash
git clone https://gitlab.com/marko.boger/arcspec.git
cd arcspec
sbt "core/package" "scalatest/package"
```

Two JARs are created (the version is a snapshot generated from git):
```text
core/target/scala-3.3.9/arcspec-core_3-<version>.jar
scalatest/target/scala-3.3.9/arcspec-scalatest_3-<version>.jar
```

- `core` is the DSL, `scalatest` adds the ScalaTest integration (`ArcSpec`, `verify`, `.holds`)
- The JARs do not contain ArchUnit or ScalaTest, so your project declares them itself
- Alternatively, `sbt publishLocal` installs both modules into `~/.ivy2/local`

---

# ArcSpec: Use It in Your Own Project

<style scoped>
pre { font-size: 16px; }
</style>

**Way 1: unmanaged JARs.** Copy both JARs into a `lib/` folder of your project. sbt puts every JAR in `lib/` on the classpath:
```text
your-project/
  build.sbt
  lib/
    arcspec-core_3.jar
    arcspec-scalatest_3.jar
```

`build.sbt`:
```scala
libraryDependencies ++= Seq(
  "com.tngtech.archunit" %  "archunit"  % "1.5.1"  % Test,
  "org.scalatest"        %% "scalatest" % "3.2.19" % Test
)
```

**Way 2: `publishLocal`.** Add the local version to `libraryDependencies`:
```scala
"io.gitlab.marko.boger" %% "arcspec-core"      % "<version>" % Test,
"io.gitlab.marko.boger" %% "arcspec-scalatest" % "<version>" % Test
```

---

# ArcSpec: The MVC Check

<style scoped>
pre { font-size: 14px; }
</style>

```scala
import arcspec.*
import arcspec.scalatest.ArcSpec
import java.nio.file.Path
import org.scalatest.wordspec.AnyWordSpec

class ArchitectureArcSpec extends AnyWordSpec, ArcSpec:

  given Scope = Scope.fromPaths(Path.of("target/scala-3.3.9/classes"))

  private val view       = Layer("View", pkg"..aview..")
  private val controller = Layer("Controller", pkg"..controller..")
  private val model      = Layer("Model", pkg"..model..")

  "The model" should {
    "not depend on controller or view" in {
      verify(noClasses.in(pkg"..model..") should dependOn(packages(pkg"..controller..", pkg"..aview..")))
    }
  }

  "The MVC layers" should {
    "only be accessed from above" in {
      verify(
        layered(view, controller, model)
          .consideringOnlyDependenciesInLayers
          .where(view).mayNotBeAccessedByAnyLayer
          .where(controller).mayOnlyBeAccessedBy(view)
          .where(model).mayOnlyBeAccessedBy(controller))
    }
  }
```

---

<!-- _class: aufgabe -->

# Task: Use Dependency Injection

- Define a Module
- Bind your Interfaces of your Components to Instances here
- Create an Injector in your main
- Create Instances of your Components
- Inject your Component Instances into the other Components

---

<!-- _class: aufgabe -->

# Task: Check Your Architecture

<style scoped>
li, p { font-size: 18px; }
</style>

**a) MVC**
- Check the MVC architecture of your game with ArchUnit **or** ArcSpec: Model does not depend on Controller or View, Controller does not depend on View
- Layered rule: View only accesses Controller, Controller only accesses Model, all Model access goes through the Controller. No package cycles

**b) Components**
- All functionality lives in components, e.g. `controller` and `fileio`. Each component has an outward-facing **interface package** and an inner **`impl`** package
- Only interface packages may be imported from outside. Each interface provides a **factory** for accessing the implementation
- Hints: for each component `c`, no class outside `..c..` may depend on `..c.impl..` (the factory in the interface package is inside `..c..`, so it is allowed). The factory is a method of the interface's companion object in the interface package

- Break a rule on purpose, read the report, then fix it

---

<!-- _class: abschluss -->

# Questions?

## Thank you!

marko.boger@htwg-konstanz.de
